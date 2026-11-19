-- =====================================================================
--  Data consistency checks. Every query should return ZERO rows.
--      psql -U postgres -d suam_db -f database/04_consistency_checks.sql
-- =====================================================================

\echo '1) Product stock that does not match the inventory ledger'
SELECT p.id, p.sku, p.stock_quantity, COALESCE(SUM(t.quantity_change), 0) AS ledger_total
FROM products p
LEFT JOIN inventory_transactions t ON t.product_id = p.id
GROUP BY p.id
HAVING p.stock_quantity <> COALESCE(SUM(t.quantity_change), 0);

\echo '2) Sales whose total does not equal the sum of their lines'
SELECT s.id, s.total_amount, SUM(si.line_total) AS lines_total
FROM sales s JOIN sale_items si ON si.sale_id = s.id
GROUP BY s.id
HAVING s.total_amount <> SUM(si.line_total);

\echo '3) Cancelled sales whose stock was not fully reversed'
SELECT s.id, si.product_id, si.quantity,
       COALESCE((SELECT SUM(t.quantity_change) FROM inventory_transactions t
                 WHERE t.reference_type = 'SALE' AND t.reference_id = s.id
                   AND t.product_id = si.product_id
                   AND t.transaction_type = 'SALE_REVERSAL'), 0) AS reversed
FROM sales s JOIN sale_items si ON si.sale_id = s.id
WHERE s.status = 'CANCELLED'
  AND si.quantity <> COALESCE((SELECT SUM(t.quantity_change) FROM inventory_transactions t
                 WHERE t.reference_type = 'SALE' AND t.reference_id = s.id
                   AND t.product_id = si.product_id
                   AND t.transaction_type = 'SALE_REVERSAL'), 0);

\echo '4) Purchase-order lines whose received quantity disagrees with their receipts'
SELECT poi.id, poi.quantity_received, COALESCE(SUM(ri.quantity_received), 0) AS from_receipts
FROM purchase_order_items poi
LEFT JOIN purchase_order_receipt_items ri ON ri.purchase_order_item_id = poi.id
GROUP BY poi.id
HAVING poi.quantity_received <> COALESCE(SUM(ri.quantity_received), 0);
