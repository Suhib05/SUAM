# Security foundation & test plan

## Controls in place

| Area | Implementation | Code |
|---|---|---|
| Password storage | BCrypt, cost 12 by default (`SUAM_BCRYPT_COST`, 10–15 allowed). Salt embedded in the hash; no salt column; never decrypted. | `util/PasswordHasher` |
| Password policy | 12–72 characters, at least one letter and one number. | `util/Validator` |
| Account enumeration | One generic failure message; unknown emails still run a BCrypt check so timing matches. | `service/AuthService` |
| Brute force | 5 failures / 15 min locks the account (any IP); 20 failures / 15 min blocks the IP. Locked accounts are refused even with the right password. Expired entries are swept regularly so the in-memory maps can't grow without bound. | `util/LoginRateLimiter`, `util/RateLimiter` |
| Session fixation | `request.changeSessionId()` immediately after successful login; CSRF token rotated. | `controller/LoginServlet` |
| Session cookie | Name `SUAMSESSION`, `HttpOnly`, `SameSite=Lax`, cookie-only tracking. `Secure` is added automatically over HTTPS. | `web.xml`, `META-INF/context.xml` |
| Inactivity timeout | 20 minutes. | `web.xml` |
| Logout | POST only, CSRF-protected, invalidates the server-side session. | `controller/LogoutServlet` |
| Forced logout | Each request re-checks `users.active`, `session_version` **and the role** stored in the session against the database. Changing a password, deactivating someone, or changing their role bumps the version, so every existing session for that person ends on its next request. | `filter/AuthenticationFilter`, `AuthService.isSessionStillValid`, `UserDao.updatePassword / updateDetails / setActive` |
| Authorization | Route rules checked server-side for every request (Staff → 403 on admin routes). Hidden menu items are cosmetic only. | `filter/AuthenticationFilter` |
| CSRF | Per-session synchronizer token required on every non-GET request. | `filter/CsrfFilter` |
| SQL injection | Only `PreparedStatement` with bound parameters; no string-built SQL from input. | `dao/*` |
| XSS | All user data rendered with `<c:out>` / `fn:escapeXml`; scriptlets disabled in JSPs; strict Content-Security-Policy (no inline script or style). | views, `SecurityHeadersFilter` |
| Security headers | CSP, `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`, HSTS over HTTPS, `Cache-Control: no-store` on pages. | `filter/SecurityHeadersFilter` |
| Error handling | Generic error page for 403/404/405/500/exceptions — no stack traces or SQL. | `web.xml`, `errors/error.jsp` |
| Secrets | DB credentials from environment variables only; `.env` git-ignored. | `config/AppConfig` |
| Least-privilege DB | App connects as `suam_app`: `NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS`, no DDL, no `TRUNCATE`, and no `DELETE` anywhere except draft purchase-order lines. History tables are `SELECT, INSERT` only. See the table below. | `database/02_grants.sql`, `database/06_least_privilege.sql` |
| Audit trail | Login success/failure/blocked, logout, setup, access denied, CSRF rejection. Append-only table enforced by trigger. Emails masked in failure rows; never logs passwords, hashes, session ids or tokens. | `dao/AuditLogDao` |
| Account requests | Public sign-up creates an inactive, *pending* account; only an Admin can approve it and choose the role. The response never reveals whether an email is already registered. 5 requests / 15 min per IP. | `service/AccountService` |
| Password reset | 256-bit random token, only its SHA-256 stored, single use (atomic `UPDATE … RETURNING`), 30-minute expiry, earlier links voided when a new one is issued. Same response whether or not the email exists; mail sent on a background thread so timing doesn't leak either. Links are built from `SUAM_BASE_URL`, never the request's Host header. Completing a reset signs out every session. | `AccountService`, `dao/PasswordResetDao`, `util/Tokens` |
| Invitations | Admins never choose or see a user's password: new accounts get a random one plus a set-password link. | `service/UserAdminService` |
| Admin safety | Can't deactivate yourself; can't remove or demote the last active Admin. | `UserAdminService` |
| Live dashboard | Polls only while the tab is visible and the person has interacted in the last 20 minutes, so polling never keeps an abandoned session alive. Toast text is inserted with `textContent` (no HTML). | `assets/js/suam.js` |
| Checkout integrity | One transaction per sale: products are locked (`SELECT … FOR UPDATE`, in id order so two tills can't deadlock), price / active flag / stock re-checked, then sale, lines, stock and ledger written together. The cart in the session holds only ids and quantities — prices always come from the database. | `service/SaleService`, `dao/SaleDao` |
| Stock rules | Adjustments and cancellations lock the product row; stock can never go below zero (checked in code and by a `CHECK` constraint). Receiving can't exceed what is outstanding on a PO line. Lines can only be added to or removed from a **draft** order — enforced inside the SQL statement itself, so a concurrent "mark as ordered" can't slip a change through. | `InventoryService`, `PurchaseOrderService`, `PurchaseOrderDao` |
| Transactions | Every multi-step write runs in one transaction and rolls back on **any** throwable (SQL errors, runtime exceptions and `Error`s), so a failure half-way can never be committed when the connection is returned to the pool. | `config/Tx` |
| CSV injection | Exported cells starting with `= + - @` are prefixed with `'` so spreadsheets don't execute them. | `util/Csv` |
| Role coverage | Staff: dashboard, checkout, sales history, customers, viewing products and stock. Admin only: stock adjustments, cancelling sales, suppliers, purchase orders, reports & exports, users, audit log. Enforced by route rules **and** re-checked inside each service method. | `AuthenticationFilter`, services |
| Container | The Docker image runs Tomcat as a non-root user with the sample apps removed. | `Dockerfile` |
| First admin | No default password ships. `/setup` exists only while there is no active admin, and an advisory lock prevents two setups racing. | `controller/SetupServlet`, `UserDao.insertInitialAdmin` |

## Database permissions (`suam_app`)

| Tables | Granted | Not granted |
|---|---|---|
| `users`, `categories`, `products`, `customers`, `suppliers`, `sales`, `purchase_orders`, `password_reset_tokens`, `app_settings` | `SELECT, INSERT, UPDATE` | `DELETE`, `TRUNCATE` |
| `purchase_order_items` | `SELECT, INSERT, UPDATE, DELETE` (draft lines only, enforced in SQL) | `TRUNCATE` |
| `sale_items`, `purchase_order_receipts`, `purchase_order_receipt_items` | `SELECT, INSERT` | `UPDATE`, `DELETE` |
| `inventory_transactions`, `audit_logs` | `SELECT, INSERT` (plus triggers that reject `UPDATE`/`DELETE` for everyone) | `UPDATE`, `DELETE` |
| Sequences | `USAGE, SELECT` | — |
| Schema | `USAGE` | `CREATE` |

Existing installs: run `psql -U postgres -d suam_db -f database/06_least_privilege.sql` once. It is safe to re-run.

## Five priority security tests

Each test exercises the real code path; none of them just asserts `true`.

| ID | Scenario | Expected | Automated by |
|---|---|---|---|
| ST-011 | Valid credentials after repeated failures | Login refused with the rate-limit message | Unit: `LoginRateLimiterTest.st011_lockedAccountRefusesEvenTheCorrectPassword`. End-to-end: `scripts/e2e.sh` — 5 wrong passwords, then the right one → HTTP 429 and "Too many failed". |
| ST-020 | Session after password change | Existing sessions invalidated | Unit: `SessionSecurityTest` (filter redirects to `/login?expired` and invalidates the session). Integration: `SessionInvalidationIT` against PostgreSQL. End-to-end: a second signed-in session is bounced after the password change. |
| ST-022 | IDOR / privilege escalation via URL | Access denied, attempt audited | Unit: `SessionSecurityTest` (six Admin-only paths as Staff → 403, each written to the audit log), `AuthenticationFilterTest`, `UserAdminSessionTest` (Staff can't call admin service methods; profile edits only touch the signed-in user). End-to-end: Staff requests to admin URLs return 403, and an `id` smuggled into the profile form is ignored. |
| ST-028 | Stored XSS payload | Rendered as text, never executes | Integration: `SecurityIT` (payload stored verbatim, so escaping is the view's job). End-to-end: a customer named `<script>alert(1)</script>` appears on the page only as `&lt;script&gt;…`. CSP would block it even if escaping failed. |
| ST-031 | SQL injection | No unauthorized access, no error leak | Unit: `DashboardServletTest`. Integration: `SecurityIT` (injection strings in search and login are treated as data). End-to-end: injection in the search box and URL returns a normal page. |

Also covered: the role-change logout (`SessionSecurityTest`, `UserAdminSessionTest`, `SessionInvalidationIT`), CSRF rejection, session-fixation (cookie value changes at login), logout, and that `suam_app` cannot delete or rewrite history (`SecurityIT`).

### How to run them

| Layer | Command | Needs |
|---|---|---|
| Unit | `mvn test` | nothing |
| Integration | `SUAM_IT=1 SUAM_DB_USER=suam_app SUAM_DB_PASSWORD=… mvn verify` | a database built from scripts 00–06 (tests create their own users/products) |
| End-to-end | `bash scripts/e2e.sh` | SUAM running at `http://localhost:8080/suam` on a **fresh** database, `psql` on the PATH (`PGHOST`/`PGUSER`/`PGPASSWORD`) |

CI runs all three on every push.

## Dependencies

| Component | Version | Notes |
|---|---|---|
| Tomcat (cargo / Docker) | 10.1.62 | Newest 10.1 release at the time of this review. **CVE-2026-133325** (critical) is still open in 10.1.62, but it only affects cluster communication using TLS 1.3 with TLS-PSK. SUAM doesn't configure clustering. Upgrade to 10.1.63 when it is released. |
| PostgreSQL JDBC | 42.7.15 | Fixes the CVE-2026-1348xx series that affects ≤ 42.7.14. |
| HikariCP | 6.3.2 | 7.x exists; kept on 6.x to avoid an untested major upgrade. |
| Angus Mail | 2.0.4 | Latest. |
| jBCrypt | 0.4 | No known open CVE (CVE-2015-0886 was fixed in 0.4), but the project is unmaintained. Planned replacement: Spring Security Crypto's `BCryptPasswordEncoder` (hash-compatible). |

A newer version is not proof of safety. CI runs OSV-Scanner against `pom.xml`, and Dependabot opens weekly update PRs. Check the latest scan before a release.

## Before production

- Serve over HTTPS and set `<secure>true</secure>` in `web.xml` `cookie-config`.
- If behind a reverse proxy, configure Tomcat's `RemoteIpValve` so rate limiting sees real client IPs.
- Replace `org.mindrot:jbcrypt:0.4` (unmaintained) with a maintained BCrypt implementation.
- Rate limits live in memory, per server. If you run more than one instance, move them to a shared store such as Redis or the database.
- Rotate the dev-only passwords used in `docker-compose.yml` and CI. They are placeholders for local use and must never be used on a real server.
