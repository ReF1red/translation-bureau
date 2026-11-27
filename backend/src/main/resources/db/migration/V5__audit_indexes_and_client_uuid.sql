ALTER TABLE clients ADD COLUMN public_id uuid NOT NULL DEFAULT gen_random_uuid() UNIQUE;
CREATE INDEX idx_audit_created_at ON audit_events(created_at);
CREATE INDEX idx_audit_correlation_id ON audit_events(correlation_id);
