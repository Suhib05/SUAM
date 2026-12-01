-- =====================================================================
--  SUAM migration 06 — tighten the app's database permissions.
--  For databases created before this release (fresh installs get the same result
--  from 00 + 02 + 05). Safe to run more than once:
--      psql -U postgres -d suam_db -f database/06_least_privilege.sql
-- =====================================================================
SET client_min_messages = warning;
BEGIN;

ALTER ROLE suam_app NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;

REVOKE ALL ON ALL TABLES IN SCHEMA public FROM suam_app;

GRANT SELECT, INSERT, UPDATE ON
    users, categories, products, customers, suppliers, sales, purchase_orders
TO suam_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON purchase_order_items TO suam_app;
GRANT SELECT, INSERT ON sale_items, purchase_order_receipts, purchase_order_receipt_items TO suam_app;
GRANT SELECT, INSERT ON inventory_transactions, audit_logs TO suam_app;
GRANT SELECT, INSERT, UPDATE ON password_reset_tokens, app_settings TO suam_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO suam_app;

COMMIT;
