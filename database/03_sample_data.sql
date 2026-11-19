-- =====================================================================
--  SUAM sample data (development / demo only — never run in production)
--      psql -U postgres -d suam_db -f database/03_sample_data.sql
--
--  Creates a clothing-store catalogue, customers, suppliers and ~2 weeks of
--  sales. Every stock change goes through inventory_transactions, so
--  products.stock_quantity always equals the ledger (see 04_consistency_checks.sql).
--
--  Sales are attributed to an INACTIVE "Sample Data" user that cannot log in.
--  Your real administrator is created on first launch at /suam/setup.
-- =====================================================================

BEGIN;

-- Inactive seed user. '!' is not a valid BCrypt hash, so login is impossible.
INSERT INTO users (full_name, email, password_hash, role, active)
VALUES ('Sample Data', 'sample-data@suam.local', '!', 'STAFF', FALSE);

INSERT INTO categories (name, description) VALUES
    ('Blazers',     'Tailored jackets and blazers'),
    ('Shirts',      'Dress and casual shirts'),
    ('Jeans',       'Denim in all fits'),
    ('Hoodies',     'Hoodies and sweatshirts'),
    ('T-Shirts',    'Everyday tees'),
    ('Dresses',     'Day and evening dresses'),
    ('Outerwear',   'Coats and jackets'),
    ('Accessories', 'Belts, scarves, hats and bags');

-- name, sku, category, price, opening stock, reorder level
INSERT INTO products (sku, name, category_id, price, stock_quantity, reorder_level, description)
SELECT p.sku, p.name, c.id, p.price, p.stock, p.reorder, p.descr
FROM (VALUES
    ('BLZ-001', 'Classic Blazer (Navy)',        'Blazers',     129.00, 17, 5,  'Single-breasted wool-blend blazer'),
    ('BLZ-002', 'Classic Blazer (Charcoal)',    'Blazers',     129.00, 21, 5,  'Single-breasted wool-blend blazer'),
    ('BLZ-003', 'Linen Blazer (Sand)',          'Blazers',     145.00, 12,  4,  'Unlined summer linen blazer'),
    ('SHI-010', 'Oxford Shirt (Blue)',          'Shirts',       49.00, 43, 10, 'Button-down oxford cloth'),
    ('SHI-011', 'Oxford Shirt (White)',         'Shirts',       49.00, 41, 10, 'Button-down oxford cloth'),
    ('SHI-014', 'Linen Shirt (White)',          'Shirts',       59.00, 19, 8,  'Relaxed-fit linen shirt'),
    ('SHI-015', 'Linen Shirt (Olive)',          'Shirts',       59.00, 25, 8,  'Relaxed-fit linen shirt'),
    ('SHI-020', 'Flannel Shirt (Red Check)',    'Shirts',       45.00, 0,  6,  'Brushed cotton flannel'),
    ('JNS-008', 'Straight Jeans (Blue)',        'Jeans',        79.00, 23, 8,  'Mid-rise straight leg'),
    ('JNS-009', 'Straight Jeans (Black)',       'Jeans',        79.00, 33, 8,  'Mid-rise straight leg'),
    ('JNS-012', 'Slim Jeans (Indigo)',          'Jeans',        85.00, 38, 8,  'Stretch slim fit'),
    ('JNS-015', 'Wide-Leg Jeans (Light Wash)',  'Jeans',        89.00, 15, 6,  'High-rise wide leg'),
    ('HOD-004', 'Hoodie (Sand)',                'Hoodies',      65.00, 31, 8,  'Heavyweight fleece hoodie'),
    ('HOD-006', 'Hoodie (Olive)',               'Hoodies',      65.00, 20, 8,  'Heavyweight fleece hoodie'),
    ('HOD-007', 'Zip Hoodie (Charcoal)',        'Hoodies',      72.00, 0,  6,  'Full-zip fleece hoodie'),
    ('SWT-001', 'Crewneck Sweatshirt (Cream)',  'Hoodies',      58.00, 27, 6,  'Loopback cotton crewneck'),
    ('TEE-001', 'Essential Tee (White)',        'T-Shirts',     19.00, 83, 20, 'Organic cotton crew tee'),
    ('TEE-002', 'Essential Tee (Black)',        'T-Shirts',     19.00, 78, 20, 'Organic cotton crew tee'),
    ('TEE-003', 'Essential Tee (Olive)',        'T-Shirts',     19.00, 48, 15, 'Organic cotton crew tee'),
    ('TEE-010', 'Pocket Tee (Walnut)',          'T-Shirts',     24.00, 33, 10, 'Garment-dyed pocket tee'),
    ('TEE-011', 'Long Sleeve Tee (Sand)',       'T-Shirts',     29.00, 29, 10, 'Midweight long sleeve'),
    ('DRS-001', 'Wrap Dress (Olive)',           'Dresses',      95.00, 13, 4,  'Midi wrap dress'),
    ('DRS-002', 'Linen Midi Dress (Natural)',   'Dresses',     110.00, 11,  4,  'Sleeveless linen midi'),
    ('DRS-005', 'Knit Dress (Black)',           'Dresses',      89.00, 0,  4,  'Ribbed knit dress'),
    ('OUT-001', 'Wool Coat (Camel)',            'Outerwear',   249.00, 10,  3,  'Double-faced wool coat'),
    ('OUT-002', 'Field Jacket (Olive)',         'Outerwear',   159.00, 14, 4,  'Waxed cotton field jacket'),
    ('OUT-003', 'Puffer Jacket (Black)',        'Outerwear',   189.00, 18, 5,  'Recycled-fill puffer'),
    ('ACC-001', 'Leather Belt (Walnut)',        'Accessories',  39.00, 28, 8,  'Full-grain leather belt'),
    ('ACC-002', 'Wool Scarf (Sand)',            'Accessories',  35.00, 23, 6,  'Merino wool scarf'),
    ('ACC-003', 'Canvas Tote (Natural)',        'Accessories',  29.00, 36, 8,  'Heavy canvas tote bag'),
    ('ACC-004', 'Beanie (Olive)',               'Accessories',  22.00, 9,  6,  'Ribbed knit beanie'),
    ('ACC-005', 'Baseball Cap (Navy)',          'Accessories',  25.00, 22, 6,  'Washed cotton cap')
) AS p(sku, name, category, price, stock, reorder, descr)
JOIN categories c ON c.name = p.category;

INSERT INTO customers (full_name, email, phone) VALUES
    ('Layla Ahmed',   'layla.ahmed@example.com',   '416-555-0101'),
    ('Omar Khaled',   'omar.khaled@example.com',   '416-555-0102'),
    ('Noor Hassan',   'noor.hassan@example.com',   '647-555-0103'),
    ('Ahmed Saleh',   'ahmed.saleh@example.com',   '647-555-0104'),
    ('Sara Imad',     'sara.imad@example.com',     '905-555-0105'),
    ('Daniel Moreau', 'daniel.moreau@example.com', '416-555-0106'),
    ('Priya Nair',    'priya.nair@example.com',    '647-555-0107'),
    ('Lucas Chen',    'lucas.chen@example.com',    '905-555-0108'),
    ('Maya Haddad',   'maya.haddad@example.com',   '416-555-0109'),
    ('Ethan Brooks',  'ethan.brooks@example.com',  '647-555-0110');

INSERT INTO suppliers (company_name, contact_name, email, phone, address) VALUES
    ('Northline Textiles',   'Grace Martin',  'orders@northline.example',  '416-555-0201', '120 King St W, Toronto, ON'),
    ('Maple Denim Co.',      'Ryan Patel',    'sales@mapledenim.example',  '514-555-0202', '45 Rue Peel, Montréal, QC'),
    ('Olive & Oak Apparel',  'Hana Yusuf',    'hello@oliveoak.example',    '604-555-0203', '88 Water St, Vancouver, BC'),
    ('Harbour Accessories',  'Tom Gallagher', 'trade@harbour.example',     '902-555-0204', '12 Lower Water St, Halifax, NS');

-- Opening balances go through the ledger like every other stock change.
INSERT INTO inventory_transactions
    (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
     reference_type, user_id, notes, created_at)
SELECT p.id, 'STOCK_IN', p.stock_quantity, 0, p.stock_quantity,
       'OPENING', u.id, 'Opening balance', now() - interval '30 days'
FROM products p
CROSS JOIN (SELECT id FROM users WHERE email = 'sample-data@suam.local') u
WHERE p.stock_quantity > 0;

-- ~2 weeks of sales, generated the same way the checkout service will do it:
-- validate stock, insert sale + lines, deduct stock, write SALE movements.
DO $$
DECLARE
    tz          CONSTANT TEXT := 'America/Toronto';
    seed_user   BIGINT;
    today_local DATE := (now() AT TIME ZONE tz)::date;
    d           DATE;
    n_sales     INT;
    s           INT;
    sale_at     TIMESTAMPTZ;
    v_sale_id   BIGINT;
    v_customer  BIGINT;
    n_lines     INT;
    l           INT;
    prod        RECORD;
    qty         INT;
    total       NUMERIC(12,2);
    times       TIMESTAMPTZ[];
BEGIN
    PERFORM setseed(0.42);
    SELECT id INTO seed_user FROM users WHERE email = 'sample-data@suam.local';

    FOR d IN SELECT generate_series(today_local - 13, today_local, interval '1 day')::date LOOP
        -- busier weekends
        n_sales := CASE WHEN extract(isodow FROM d) IN (6, 7) THEN 9 + floor(random() * 5)
                        ELSE 5 + floor(random() * 5) END;
        -- sorted times keep the stock ledger in chronological order
        SELECT array_agg(t ORDER BY t) INTO times
        FROM (SELECT ((d + time '09:30') + random() * interval '11 hours') AT TIME ZONE tz AS t
              FROM generate_series(1, n_sales)) x;
        FOR s IN 1..n_sales LOOP
            sale_at := times[s];
            CONTINUE WHEN sale_at > now();   -- no sales in the future

            v_customer := CASE WHEN random() < 0.7
                               THEN (SELECT id FROM customers ORDER BY random() LIMIT 1) END;

            INSERT INTO sales (customer_id, processed_by, total_amount, payment_method, created_at)
            VALUES (v_customer, seed_user, 0,
                    (ARRAY['CASH','CARD','CARD','CARD'])[1 + floor(random() * 4)::int], sale_at)
            RETURNING id INTO v_sale_id;

            total   := 0;
            n_lines := 1 + floor(random() * 3);
            FOR l IN 1..n_lines LOOP
                SELECT * INTO prod FROM products
                WHERE stock_quantity > 0
                  AND id NOT IN (SELECT product_id FROM sale_items WHERE sale_id = v_sale_id)
                ORDER BY random() LIMIT 1
                FOR UPDATE;
                EXIT WHEN NOT FOUND;

                qty := LEAST(prod.stock_quantity, 1 + (random() < 0.25)::int);

                INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, line_total)
                VALUES (v_sale_id, prod.id, qty, prod.price, qty * prod.price);

                UPDATE products SET stock_quantity = stock_quantity - qty WHERE id = prod.id;

                INSERT INTO inventory_transactions
                    (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
                     reference_type, reference_id, user_id, created_at)
                VALUES (prod.id, 'SALE', -qty, prod.stock_quantity, prod.stock_quantity - qty,
                        'SALE', v_sale_id, seed_user, sale_at);

                total := total + qty * prod.price;
            END LOOP;

            UPDATE sales SET total_amount = total WHERE id = v_sale_id;
        END LOOP;
    END LOOP;

    -- Remove any empty sale (possible only if stock ran out entirely).
    DELETE FROM sales s0 WHERE NOT EXISTS (SELECT 1 FROM sale_items si WHERE si.sale_id = s0.id);
END $$;

-- One cancelled sale, reversed the same way FR-022 requires:
-- status flips, stock returns, SALE_REVERSAL rows are appended, nothing is deleted.
DO $$
DECLARE
    seed_user BIGINT;
    v_sale    BIGINT;
    item      RECORD;
    cur_qty   INT;
BEGIN
    SELECT id INTO seed_user FROM users WHERE email = 'sample-data@suam.local';
    SELECT id INTO v_sale FROM sales
    WHERE created_at < now() - interval '3 days' ORDER BY created_at DESC LIMIT 1;

    FOR item IN SELECT product_id, quantity FROM sale_items WHERE sale_id = v_sale LOOP
        SELECT stock_quantity INTO cur_qty FROM products WHERE id = item.product_id FOR UPDATE;
        UPDATE products SET stock_quantity = cur_qty + item.quantity WHERE id = item.product_id;
        INSERT INTO inventory_transactions
            (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
             reference_type, reference_id, user_id, notes)
        VALUES (item.product_id, 'SALE_REVERSAL', item.quantity, cur_qty, cur_qty + item.quantity,
                'SALE', v_sale, seed_user, 'Sample cancelled sale');
    END LOOP;

    UPDATE sales SET status = 'CANCELLED', cancelled_at = now(), cancelled_by = seed_user,
                     notes = 'Customer changed their mind'
    WHERE id = v_sale;
END $$;

-- A purchase order that is partially received (exercises the receipt tables).
DO $$
DECLARE
    seed_user BIGINT;
    v_po      BIGINT;
    v_receipt BIGINT;
    line      RECORD;
    cur_qty   INT;
BEGIN
    SELECT id INTO seed_user FROM users WHERE email = 'sample-data@suam.local';

    INSERT INTO purchase_orders (supplier_id, created_by, status, order_date, expected_date, notes)
    SELECT id, seed_user, 'ORDERED', current_date - 6, current_date + 4, 'Restock basics'
    FROM suppliers WHERE company_name = 'Olive & Oak Apparel'
    RETURNING id INTO v_po;

    INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity_ordered, unit_cost)
    SELECT v_po, p.id, x.qty, x.cost
    FROM (VALUES ('HOD-007', 20, 31.00), ('SHI-020', 24, 19.50), ('TEE-003', 40, 7.25)) AS x(sku, qty, cost)
    JOIN products p ON p.sku = x.sku;

    UPDATE purchase_orders
    SET total_amount = (SELECT sum(quantity_ordered * unit_cost) FROM purchase_order_items WHERE purchase_order_id = v_po)
    WHERE id = v_po;

    -- First delivery: only the tees arrived, 25 of 40.
    INSERT INTO purchase_order_receipts (purchase_order_id, received_by, received_at, notes)
    VALUES (v_po, seed_user, now(), 'Partial delivery — tees only')
    RETURNING id INTO v_receipt;

    FOR line IN
        SELECT poi.id, poi.product_id FROM purchase_order_items poi
        JOIN products p ON p.id = poi.product_id
        WHERE poi.purchase_order_id = v_po AND p.sku = 'TEE-003'
    LOOP
        INSERT INTO purchase_order_receipt_items (receipt_id, purchase_order_item_id, quantity_received)
        VALUES (v_receipt, line.id, 25);
        UPDATE purchase_order_items SET quantity_received = quantity_received + 25 WHERE id = line.id;

        SELECT stock_quantity INTO cur_qty FROM products WHERE id = line.product_id FOR UPDATE;
        UPDATE products SET stock_quantity = cur_qty + 25 WHERE id = line.product_id;
        INSERT INTO inventory_transactions
            (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
             reference_type, reference_id, user_id, notes, created_at)
        VALUES (line.product_id, 'STOCK_IN', 25, cur_qty, cur_qty + 25,
                'PO_RECEIPT', v_receipt, seed_user, 'PO ' || v_po, now());
    END LOOP;

    UPDATE purchase_orders SET status = 'PARTIALLY_RECEIVED' WHERE id = v_po;
END $$;

COMMIT;
