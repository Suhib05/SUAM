-- =====================================================================
--  SUAM Business Management Platform — PostgreSQL schema
--  13 tables: 12 core business tables + audit_logs
--
--  Run against an empty database:
--      psql -U postgres -d suam_db -f database/01_schema.sql
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------------
-- 1. users
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name        VARCHAR(120)  NOT NULL,
    email            VARCHAR(254)  NOT NULL,
    password_hash    VARCHAR(100)  NOT NULL,           -- BCrypt string only, salt is embedded
    role             VARCHAR(10)   NOT NULL CHECK (role IN ('ADMIN', 'STAFF')),
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    session_version  INTEGER       NOT NULL DEFAULT 0,  -- bump to invalidate every existing session
    last_login_at    TIMESTAMPTZ,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT users_email_format CHECK (email = lower(email) AND position('@' IN email) > 1)
);
CREATE UNIQUE INDEX users_email_uq ON users (email);

-- ---------------------------------------------------------------------
-- 2. categories
-- ---------------------------------------------------------------------
CREATE TABLE categories (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(80)  NOT NULL,
    description  VARCHAR(255),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX categories_name_uq ON categories (lower(name));

-- ---------------------------------------------------------------------
-- 3. products
-- ---------------------------------------------------------------------
CREATE TABLE products (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku             VARCHAR(40)    NOT NULL,
    name            VARCHAR(150)   NOT NULL,
    description     TEXT,
    category_id     BIGINT         NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    price           NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    stock_quantity  INTEGER        NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    reorder_level   INTEGER        NOT NULL DEFAULT 5 CHECK (reorder_level >= 0),
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX products_sku_uq       ON products (upper(sku));
CREATE INDEX        products_name_idx     ON products (lower(name));
CREATE INDEX        products_category_idx ON products (category_id);
CREATE INDEX        products_low_stock_idx ON products (stock_quantity, reorder_level) WHERE active;

-- ---------------------------------------------------------------------
-- 4. customers
-- ---------------------------------------------------------------------
CREATE TABLE customers (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(120) NOT NULL,
    email       VARCHAR(254),
    phone       VARCHAR(30),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX customers_email_uq ON customers (lower(email)) WHERE email IS NOT NULL;
CREATE INDEX        customers_name_idx ON customers (lower(full_name));

-- ---------------------------------------------------------------------
-- 5. suppliers
-- ---------------------------------------------------------------------
CREATE TABLE suppliers (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_name  VARCHAR(150) NOT NULL,
    contact_name  VARCHAR(120),
    email         VARCHAR(254),
    phone         VARCHAR(30),
    address       VARCHAR(255),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX suppliers_name_idx ON suppliers (lower(company_name));

-- ---------------------------------------------------------------------
-- 6. sales
-- ---------------------------------------------------------------------
CREATE TABLE sales (
    id              BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 10001) PRIMARY KEY,
    customer_id     BIGINT         REFERENCES customers (id) ON DELETE RESTRICT,  -- optional (walk-in)
    processed_by    BIGINT         NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    total_amount    NUMERIC(12, 2) NOT NULL CHECK (total_amount >= 0),
    currency        CHAR(3)        NOT NULL DEFAULT 'CAD',
    payment_method  VARCHAR(10)    NOT NULL DEFAULT 'CASH' CHECK (payment_method IN ('CASH', 'CARD', 'OTHER')),
    status          VARCHAR(10)    NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'CANCELLED')),
    notes           VARCHAR(255),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    cancelled_at    TIMESTAMPTZ,
    cancelled_by    BIGINT         REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT sales_cancel_consistency CHECK (
        (status = 'CANCELLED') = (cancelled_at IS NOT NULL AND cancelled_by IS NOT NULL)
    )
);
CREATE INDEX sales_created_at_idx ON sales (created_at DESC);
CREATE INDEX sales_customer_idx   ON sales (customer_id, created_at DESC);

-- ---------------------------------------------------------------------
-- 7. sale_items
-- ---------------------------------------------------------------------
CREATE TABLE sale_items (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_id     BIGINT         NOT NULL REFERENCES sales (id) ON DELETE RESTRICT,
    product_id  BIGINT         NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity    INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price  NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),   -- price at time of sale
    line_total  NUMERIC(12, 2) NOT NULL,
    CONSTRAINT sale_items_line_total CHECK (line_total = quantity * unit_price),
    CONSTRAINT sale_items_unique_product UNIQUE (sale_id, product_id)
);
CREATE INDEX sale_items_product_idx ON sale_items (product_id);

-- ---------------------------------------------------------------------
-- 8. purchase_orders
-- ---------------------------------------------------------------------
CREATE TABLE purchase_orders (
    id             BIGINT GENERATED ALWAYS AS IDENTITY (START WITH 5001) PRIMARY KEY,
    supplier_id    BIGINT         NOT NULL REFERENCES suppliers (id) ON DELETE RESTRICT,
    created_by     BIGINT         NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status         VARCHAR(20)    NOT NULL DEFAULT 'DRAFT'
                   CHECK (status IN ('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    order_date     DATE,
    expected_date  DATE,
    total_amount   NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    currency       CHAR(3)        NOT NULL DEFAULT 'CAD',
    notes          VARCHAR(255),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX purchase_orders_supplier_idx ON purchase_orders (supplier_id, created_at DESC);
CREATE INDEX purchase_orders_status_idx   ON purchase_orders (status);

-- ---------------------------------------------------------------------
-- 9. purchase_order_items
-- ---------------------------------------------------------------------
CREATE TABLE purchase_order_items (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_order_id  BIGINT         NOT NULL REFERENCES purchase_orders (id) ON DELETE RESTRICT,
    product_id         BIGINT         NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    quantity_ordered   INTEGER        NOT NULL CHECK (quantity_ordered > 0),
    quantity_received  INTEGER        NOT NULL DEFAULT 0 CHECK (quantity_received >= 0),
    unit_cost          NUMERIC(12, 2) NOT NULL CHECK (unit_cost >= 0),
    CONSTRAINT po_items_not_over_received CHECK (quantity_received <= quantity_ordered),
    CONSTRAINT po_items_unique_product UNIQUE (purchase_order_id, product_id)
);
CREATE INDEX po_items_product_idx ON purchase_order_items (product_id);

-- ---------------------------------------------------------------------
-- 10. purchase_order_receipts  (one row per delivery)
-- ---------------------------------------------------------------------
CREATE TABLE purchase_order_receipts (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_order_id  BIGINT       NOT NULL REFERENCES purchase_orders (id) ON DELETE RESTRICT,
    received_by        BIGINT       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    received_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    notes              VARCHAR(255)
);
CREATE INDEX po_receipts_po_idx ON purchase_order_receipts (purchase_order_id, received_at);

-- ---------------------------------------------------------------------
-- 11. purchase_order_receipt_items
-- ---------------------------------------------------------------------
CREATE TABLE purchase_order_receipt_items (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    receipt_id              BIGINT  NOT NULL REFERENCES purchase_order_receipts (id) ON DELETE RESTRICT,
    purchase_order_item_id  BIGINT  NOT NULL REFERENCES purchase_order_items (id) ON DELETE RESTRICT,
    quantity_received       INTEGER NOT NULL CHECK (quantity_received > 0),
    CONSTRAINT receipt_items_unique_line UNIQUE (receipt_id, purchase_order_item_id)
);
CREATE INDEX receipt_items_po_item_idx ON purchase_order_receipt_items (purchase_order_item_id);

-- ---------------------------------------------------------------------
-- 12. inventory_transactions  (append-only stock ledger)
-- ---------------------------------------------------------------------
CREATE TABLE inventory_transactions (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id         BIGINT       NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    transaction_type   VARCHAR(15)  NOT NULL
                       CHECK (transaction_type IN ('STOCK_IN', 'SALE', 'ADJUSTMENT', 'SALE_REVERSAL')),
    quantity_change    INTEGER      NOT NULL CHECK (quantity_change <> 0),
    previous_quantity  INTEGER      NOT NULL CHECK (previous_quantity >= 0),
    new_quantity       INTEGER      NOT NULL CHECK (new_quantity >= 0),
    reference_type     VARCHAR(20)  CHECK (reference_type IN ('SALE', 'PO_RECEIPT', 'MANUAL', 'OPENING')),
    reference_id       BIGINT,
    user_id            BIGINT       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    notes              VARCHAR(255),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT inv_tx_balance CHECK (previous_quantity + quantity_change = new_quantity),
    CONSTRAINT inv_tx_direction CHECK (
        (transaction_type IN ('STOCK_IN', 'SALE_REVERSAL') AND quantity_change > 0) OR
        (transaction_type = 'SALE' AND quantity_change < 0) OR
        (transaction_type = 'ADJUSTMENT')
    )
);
CREATE INDEX inv_tx_product_date_idx ON inventory_transactions (product_id, created_at DESC);
CREATE INDEX inv_tx_date_idx         ON inventory_transactions (created_at DESC);
CREATE INDEX inv_tx_type_idx         ON inventory_transactions (transaction_type);

-- ---------------------------------------------------------------------
-- 13. audit_logs  (security / admin audit trail)
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT       REFERENCES users (id) ON DELETE RESTRICT,  -- NULL for anonymous events
    action       VARCHAR(50)  NOT NULL,
    entity_type  VARCHAR(40),
    entity_id    BIGINT,
    details      VARCHAR(500),
    ip_address   VARCHAR(45),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX audit_logs_date_idx   ON audit_logs (created_at DESC);
CREATE INDEX audit_logs_user_idx   ON audit_logs (user_id, created_at DESC);
CREATE INDEX audit_logs_entity_idx ON audit_logs (entity_type, entity_id);

-- Audit and ledger rows are history: block UPDATE and DELETE for everyone.
CREATE FUNCTION suam_block_history_change() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION '% rows are append-only', TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_logs_append_only
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION suam_block_history_change();

CREATE TRIGGER inventory_transactions_append_only
    BEFORE UPDATE OR DELETE ON inventory_transactions
    FOR EACH ROW EXECUTE FUNCTION suam_block_history_change();

-- Keep updated_at honest.
CREATE FUNCTION suam_touch_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER users_touch           BEFORE UPDATE ON users           FOR EACH ROW EXECUTE FUNCTION suam_touch_updated_at();
CREATE TRIGGER products_touch        BEFORE UPDATE ON products        FOR EACH ROW EXECUTE FUNCTION suam_touch_updated_at();
CREATE TRIGGER customers_touch       BEFORE UPDATE ON customers       FOR EACH ROW EXECUTE FUNCTION suam_touch_updated_at();
CREATE TRIGGER suppliers_touch       BEFORE UPDATE ON suppliers       FOR EACH ROW EXECUTE FUNCTION suam_touch_updated_at();
CREATE TRIGGER purchase_orders_touch BEFORE UPDATE ON purchase_orders FOR EACH ROW EXECUTE FUNCTION suam_touch_updated_at();

COMMIT;
