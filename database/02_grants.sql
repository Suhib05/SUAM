-- =====================================================================
--  Least-privilege grants for the application login (suam_app).
--  Run as postgres after 01_schema.sql:
--      psql -U postgres -d suam_db -f database/02_grants.sql
--
--  Every grant below matches an operation the code actually performs.
--  History (sales, sale lines, deliveries, stock ledger, audit log) can never be deleted
--  by the application, and lines/receipts can't be rewritten after the fact.
-- =====================================================================

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO suam_app;

-- Start from nothing on the core tables, then grant exactly what is needed.
-- (05_accounts.sql grants its own two tables.)
REVOKE ALL ON
    users, categories, products, customers, suppliers, sales, sale_items,
    purchase_orders, purchase_order_items, purchase_order_receipts, purchase_order_receipt_items,
    inventory_transactions, audit_logs
FROM suam_app;

-- Master data and documents that change over time: read, create, update — never delete
-- (the app deactivates / cancels instead, so history stays intact).
GRANT SELECT, INSERT, UPDATE ON
    users, categories, products, customers, suppliers,
    sales,                       -- UPDATE: cancellation (status, cancelled_at, cancelled_by, notes)
    purchase_orders              -- UPDATE: status, header, totals
TO suam_app;

-- Purchase-order lines: UPDATE for quantity_received; DELETE only removes a line from a
-- DRAFT order (the DAO also requires quantity_received = 0).
GRANT SELECT, INSERT, UPDATE, DELETE ON purchase_order_items TO suam_app;

-- Written once, never changed: sale lines and delivery records.
GRANT SELECT, INSERT ON sale_items, purchase_order_receipts, purchase_order_receipt_items TO suam_app;

-- History tables: read and append only (triggers also block UPDATE/DELETE for everyone).
GRANT SELECT, INSERT ON inventory_transactions, audit_logs TO suam_app;

-- Identity columns need sequence access.
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO suam_app;
