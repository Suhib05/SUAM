-- =====================================================================
--  SUAM migration 05 — account requests, password resets, business settings
--  Run as postgres after 01–04 (safe to run on an existing database):
--      psql -U postgres -d suam_db -f database/05_accounts.sql
-- =====================================================================

SET client_min_messages = warning;

BEGIN;

-- Account requests: someone signs up → pending (inactive) until an Admin approves.
ALTER TABLE users ADD COLUMN IF NOT EXISTS pending      BOOLEAN     NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS requested_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN IF NOT EXISTS approved_by  BIGINT      REFERENCES users (id) ON DELETE RESTRICT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS approved_at  TIMESTAMPTZ;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_pending_inactive;
ALTER TABLE users ADD CONSTRAINT users_pending_inactive CHECK (NOT (pending AND active));
CREATE INDEX IF NOT EXISTS users_pending_idx ON users (requested_at) WHERE pending;

-- Password reset links. Only a SHA-256 hash of the token is stored, so a database
-- leak cannot be used to reset anyone's password.
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash    CHAR(64)     NOT NULL,
    expires_at    TIMESTAMPTZ  NOT NULL,
    used_at       TIMESTAMPTZ,
    requested_ip  VARCHAR(45),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS reset_tokens_hash_uq ON password_reset_tokens (token_hash);
CREATE INDEX IF NOT EXISTS reset_tokens_user_idx ON password_reset_tokens (user_id, created_at DESC);

-- Business details shown on receipts and in Settings (key/value, Admin-editable).
CREATE TABLE IF NOT EXISTS app_settings (
    key         VARCHAR(40)  PRIMARY KEY,
    value       VARCHAR(500) NOT NULL DEFAULT '',
    updated_by  BIGINT       REFERENCES users (id) ON DELETE RESTRICT,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
INSERT INTO app_settings (key, value) VALUES
    ('business_name',    'SUAM Clothing Co.'),
    ('business_address', '120 King St W, Toronto, ON'),
    ('business_phone',   '416-555-0100'),
    ('business_email',   'hello@suam.example'),
    ('receipt_footer',   'Thank you for shopping with us! Returns accepted within 30 days with receipt.')
ON CONFLICT (key) DO NOTHING;

GRANT SELECT, INSERT, UPDATE ON password_reset_tokens TO suam_app;   -- UPDATE: used_at only
GRANT SELECT, INSERT, UPDATE ON app_settings TO suam_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO suam_app;

COMMIT;
