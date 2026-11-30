# Dashboard metric definitions

Every number on the dashboard comes from live data (`DashboardService` → `DashboardDao`).
Reports must use exactly the same definitions so the two never disagree.

**Business day** — a calendar day in `SUAM_TIMEZONE` (default `America/Toronto`). A sale at 11:40 PM Toronto time belongs to that Toronto day, regardless of server or UTC time.

**Completed sale** — `sales.status = 'COMPLETED'`. Cancelled sales are excluded from every revenue and unit figure (FR-006) but still appear in Recent Sales, marked *Cancelled*.

| Card | Definition |
|---|---|
| **Sales Today** | Sum of `total_amount` of completed sales on the selected business day. |
| ↳ change % | `(selected day − previous day) ÷ previous day × 100`, one decimal. Hidden when the previous day had no sales (no baseline). When the selected day is today, today is still in progress. |
| ↳ sparkline | Daily revenue for the 7 days ending on the selected day. |
| **Items Sold** | Sum of `sale_items.quantity` across completed sales on the selected day. Same change % and sparkline rules. |
| **Total Products** | Count of products where `active = true`. |
| **Low Stock Items** | Active products where `0 < stock_quantity ≤ reorder_level`. The subtitle shows out-of-stock products separately. |
| **Recent Sales** | The 5 most recent sales (any status) created before the end of the selected day. |
| **Low Stock Alerts** | Active products where `stock_quantity ≤ reorder_level`. Products that still have stock are listed first (lowest first), then out-of-stock ones. Top 4, plus a link showing how many are out of stock. |
| **Sales This Week** | Completed-sale revenue per day, Monday → Sunday of the selected day's week. Change % compares with the full previous Monday → Sunday. Days after today are drawn empty. |
| **Inventory Summary** | Active products split into **In stock** (`stock > reorder_level`), **Low stock** (`0 < stock ≤ reorder_level`) and **Out of stock** (`stock = 0`). The three always add up to Total Products. |
| **Notification bell** | Low stock + out of stock count. |

Stock figures (Total Products, Low Stock, Inventory Summary, alerts) always show the **current** position, even when an earlier date is selected — historical stock snapshots are a future report.

## Reports

Reports use the same definitions as the dashboard (completed sales only, business days in `SUAM_TIMEZONE`).

| Figure | Definition |
|---|---|
| **Revenue** | Sum of `total_amount` of completed sales in the range (inclusive). |
| **Sales / Avg per sale** | Count of completed sales; revenue ÷ count. |
| **Units sold** | Sum of `sale_items.quantity` on completed sales. |
| **Cancelled** | Sales in the range now marked cancelled, and their original value. |
| **Best sellers** | Products ranked by units sold, then revenue. |
| **By category / payment / team member** | Completed revenue grouped by product category, payment method, or the user who processed the sale. Share % = group ÷ total. |
| **Stock by category** | Active products, units on hand and retail value (`stock × selling price`) right now. Purchase cost isn't stored on products, so this is retail value, not cost. |

Ranges longer than 92 days are charted by week. Custom ranges are capped at one year.
