CREATE TABLE csv_previews (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES staff_accounts ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    rows_json text NOT NULL
);
CREATE INDEX idx_csv_previews_expiry ON csv_previews(expires_at);
