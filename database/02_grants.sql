-- =====================================================================
--  Least-privilege grants for the application login (suam_app).
--  Run as postgres after 01_schema.sql:
--      psql -U postgres -d suam_db -f database/02_grants.sql
-- =====================================================================

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO suam_app;

-- Ordinary business tables: full DML (the app deactivates rather than deletes, but
-- DELETE is kept for things like removing a draft purchase-order line).
GRANT SELECT, INSERT, UPDATE, DELETE ON
    users, categories, products, customers, suppliers,
    sales, sale_items,
    purchase_orders, purchase_order_items,
    purchase_order_receipts, purchase_order_receipt_items
TO suam_app;

-- History tables: the app may only read and append.
GRANT SELECT, INSERT ON inventory_transactions, audit_logs TO suam_app;

-- Identity columns need sequence access.
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO suam_app;
