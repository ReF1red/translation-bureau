ALTER TABLE clients ADD COLUMN active boolean NOT NULL DEFAULT true;

ALTER TABLE translation_orders
    ADD COLUMN public_id uuid NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    ADD COLUMN order_number varchar(40),
    ADD COLUMN urgent boolean NOT NULL DEFAULT false,
    ADD COLUMN archived boolean NOT NULL DEFAULT false,
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN updated_at timestamp;

UPDATE translation_orders SET order_number = 'TR-' || id, updated_at = created_at;
CREATE SEQUENCE bureau_order_number;
SELECT setval('bureau_order_number', COALESCE(max(id), 0) + 1, false) FROM translation_orders;
ALTER TABLE translation_orders
    ALTER COLUMN order_number SET DEFAULT ('TR-' || nextval('bureau_order_number')),
    ALTER COLUMN order_number SET NOT NULL,
    ADD UNIQUE (order_number),
    ALTER COLUMN updated_at SET DEFAULT CURRENT_TIMESTAMP,
    ALTER COLUMN updated_at SET NOT NULL;
CREATE INDEX idx_orders_status ON translation_orders(status);
CREATE INDEX idx_orders_deadline ON translation_orders(deadline);
CREATE TABLE order_tags (
    order_id bigint NOT NULL REFERENCES translation_orders ON DELETE CASCADE,
    tag varchar(64) NOT NULL CHECK (btrim(tag) <> ''),
    PRIMARY KEY (order_id, tag)
);
CREATE INDEX idx_order_tags_tag ON order_tags(tag);
