# SUAM — Entity Relationship Diagram

**15 tables.** Sources of truth:

| Script | Tables |
|---|---|
| [`01_schema.sql`](../database/01_schema.sql) | 13 — `users`, `categories`, `products`, `customers`, `suppliers`, `sales`, `sale_items`, `purchase_orders`, `purchase_order_items`, `purchase_order_receipts`, `purchase_order_receipt_items`, `inventory_transactions`, `audit_logs` |
| [`05_accounts.sql`](../database/05_accounts.sql) | 2 — `password_reset_tokens`, `app_settings` (and four account-request columns on `users`) |

Check on any install: `SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public';` → **15**.

```mermaid
erDiagram
    USERS ||--o{ SALES : "processes"
    USERS ||--o{ INVENTORY_TRANSACTIONS : "records"
    USERS ||--o{ PURCHASE_ORDERS : "creates"
    USERS ||--o{ PURCHASE_ORDER_RECEIPTS : "receives"
    USERS |o--o{ AUDIT_LOGS : "performs"

    CATEGORIES ||--o{ PRODUCTS : "groups"
    CUSTOMERS |o--o{ SALES : "buys (optional)"
    SALES ||--|{ SALE_ITEMS : "contains"
    PRODUCTS ||--o{ SALE_ITEMS : "sold as"

    SUPPLIERS ||--o{ PURCHASE_ORDERS : "supplies"
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_ITEMS : "lines"
    PRODUCTS ||--o{ PURCHASE_ORDER_ITEMS : "ordered as"
    PURCHASE_ORDERS ||--o{ PURCHASE_ORDER_RECEIPTS : "delivered in"
    PURCHASE_ORDER_RECEIPTS ||--|{ PURCHASE_ORDER_RECEIPT_ITEMS : "contains"
    PURCHASE_ORDER_ITEMS ||--o{ PURCHASE_ORDER_RECEIPT_ITEMS : "received via"

    PRODUCTS ||--o{ INVENTORY_TRANSACTIONS : "moves"

    USERS ||--o{ PASSWORD_RESET_TOKENS : "requests (cascade delete)"
    USERS |o--o{ APP_SETTINGS : "last updated"
    USERS |o--o{ USERS : "approved by"

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash "BCrypt only"
        varchar role "ADMIN | STAFF"
        boolean active
        int session_version "bump = log out everywhere"
        boolean pending "account request awaiting approval"
        timestamptz requested_at
        bigint approved_by FK "nullable"
        timestamptz approved_at
    }
    CATEGORIES {
        bigint id PK
        varchar name UK "case-insensitive"
        boolean active
    }
    PRODUCTS {
        bigint id PK
        varchar sku UK
        varchar name
        bigint category_id FK
        numeric price ">= 0"
        int stock_quantity ">= 0"
        int reorder_level ">= 0"
        boolean active
    }
    CUSTOMERS {
        bigint id PK
        varchar full_name
        varchar email UK "nullable"
        varchar phone
    }
    SUPPLIERS {
        bigint id PK
        varchar company_name
        varchar contact_name
        boolean active
    }
    SALES {
        bigint id PK "starts at 10001 → S-10001"
        bigint customer_id FK "nullable = walk-in"
        bigint processed_by FK
        numeric total_amount
        char currency "CAD"
        varchar payment_method "CASH | CARD | OTHER"
        varchar status "COMPLETED | CANCELLED"
        timestamptz created_at
    }
    SALE_ITEMS {
        bigint id PK
        bigint sale_id FK
        bigint product_id FK
        int quantity "> 0"
        numeric unit_price "price at time of sale"
        numeric line_total "= qty × price"
    }
    PURCHASE_ORDERS {
        bigint id PK
        bigint supplier_id FK
        bigint created_by FK
        varchar status "DRAFT … RECEIVED | CANCELLED"
        date order_date
        numeric total_amount
    }
    PURCHASE_ORDER_ITEMS {
        bigint id PK
        bigint purchase_order_id FK
        bigint product_id FK
        int quantity_ordered "> 0"
        int quantity_received "<= ordered"
        numeric unit_cost
    }
    PURCHASE_ORDER_RECEIPTS {
        bigint id PK
        bigint purchase_order_id FK
        bigint received_by FK
        timestamptz received_at
    }
    PURCHASE_ORDER_RECEIPT_ITEMS {
        bigint id PK
        bigint receipt_id FK
        bigint purchase_order_item_id FK
        int quantity_received "> 0"
    }
    INVENTORY_TRANSACTIONS {
        bigint id PK
        bigint product_id FK
        varchar transaction_type "STOCK_IN | SALE | ADJUSTMENT | SALE_REVERSAL"
        int quantity_change "!= 0"
        int previous_quantity
        int new_quantity "= previous + change"
        bigint user_id FK
        timestamptz created_at
    }
    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK "nullable"
        varchar action
        varchar entity_type
        bigint entity_id
        varchar ip_address
        timestamptz created_at
    }
    PASSWORD_RESET_TOKENS {
        bigint id PK
        bigint user_id FK "ON DELETE CASCADE"
        char token_hash UK "SHA-256 of the emailed token"
        timestamptz expires_at "30 minutes"
        timestamptz used_at "single use"
        varchar requested_ip
        timestamptz created_at
    }
    APP_SETTINGS {
        varchar key PK "business_name, receipt_footer…"
        varchar value
        bigint updated_by FK "nullable"
        timestamptz updated_at
    }
```

## Rules enforced by the database

| Rule | How |
|---|---|
| Unique email, SKU, category name | Unique indexes (case-insensitive for SKU / category / customer email) |
| No negative prices, stock or reorder levels | `CHECK` constraints |
| Ledger arithmetic always balances | `CHECK (previous_quantity + quantity_change = new_quantity)` |
| Movement direction matches its type | `SALE` must be negative, `STOCK_IN` / `SALE_REVERSAL` positive |
| Cannot receive more than was ordered | `CHECK (quantity_received <= quantity_ordered)` |
| Sale line totals are exact | `CHECK (line_total = quantity * unit_price)` |
| A cancelled sale records who and when | `sales_cancel_consistency` check |
| History is never deleted | `ON DELETE RESTRICT` on every business foreign key (only reset tokens cascade with their user) |
| A pending request can't be active | `CHECK (NOT (pending AND active))` |
| Audit log and stock ledger are append-only | Triggers block `UPDATE`/`DELETE`; app role only has `SELECT, INSERT` |
| The app can't delete business records | `suam_app` has no `DELETE` anywhere except draft purchase-order lines; no `TRUNCATE`, DDL or superuser ([`06_least_privilege.sql`](../database/06_least_privilege.sql)) |
| Money | `NUMERIC(12,2)`, currency stored explicitly |
| Time | `TIMESTAMPTZ` everywhere; "days" are computed in `SUAM_TIMEZONE` |

Run [`database/04_consistency_checks.sql`](../database/04_consistency_checks.sql) any time — every query must return zero rows.
