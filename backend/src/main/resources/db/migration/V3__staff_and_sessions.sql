CREATE TABLE roles (
    name varchar(20) PRIMARY KEY
);
INSERT INTO roles VALUES ('VIEWER'), ('MANAGER'), ('ADMIN');

CREATE TABLE staff_accounts (
    id uuid PRIMARY KEY,
    email varchar(254) NOT NULL UNIQUE CHECK (email = lower(btrim(email))),
    display_name varchar(100) NOT NULL,
    role varchar(20) NOT NULL REFERENCES roles(name),
    password_hash varchar(60) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    temporary_password boolean NOT NULL DEFAULT true,
    password_version bigint NOT NULL DEFAULT 0,
    failed_attempts integer NOT NULL DEFAULT 0,
    locked_until timestamptz
);
CREATE TABLE refresh_sessions (
    token_hash varchar(64) PRIMARY KEY,
    staff_id uuid NOT NULL REFERENCES staff_accounts ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);
CREATE INDEX idx_refresh_staff ON refresh_sessions(staff_id);

CREATE TABLE order_notes (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id bigint NOT NULL REFERENCES translation_orders ON DELETE CASCADE,
    author_id uuid NOT NULL REFERENCES staff_accounts,
    body text NOT NULL CHECK (btrim(body) <> ''),
    pinned boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_notes_order ON order_notes(order_id);
CREATE TABLE audit_events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    staff_id uuid REFERENCES staff_accounts,
    event_type varchar(50) NOT NULL,
    entity_type varchar(50),
    entity_id uuid,
    correlation_id varchar(64),
    description text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
