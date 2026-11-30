# Security foundation & test plan

## Controls in place

| Area | Implementation | Code |
|---|---|---|
| Password storage | BCrypt, cost 12 by default (`SUAM_BCRYPT_COST`, 10–15 allowed). Salt embedded in the hash; no salt column; never decrypted. | `util/PasswordHasher` |
| Password policy | 12–72 characters, at least one letter and one number. | `util/Validator` |
| Account enumeration | One generic failure message; unknown emails still run a BCrypt check so timing matches. | `service/AuthService` |
| Brute force | 5 failures / 15 min locks the account (any IP); 20 failures / 15 min blocks the IP. Locked accounts are refused even with the right password. | `util/LoginRateLimiter` |
| Session fixation | `request.changeSessionId()` immediately after successful login; CSRF token rotated. | `controller/LoginServlet` |
| Session cookie | Name `SUAMSESSION`, `HttpOnly`, `SameSite=Lax`, cookie-only tracking. `Secure` is added automatically over HTTPS. | `web.xml`, `META-INF/context.xml` |
| Inactivity timeout | 20 minutes. | `web.xml` |
| Logout | POST only, CSRF-protected, invalidates the server-side session. | `controller/LogoutServlet` |
| Forced logout | Each request re-checks `users.active` and `session_version`. Changing a password bumps the version → every other session ends. | `filter/AuthenticationFilter`, `UserDao.updatePassword` |
| Authorization | Route rules checked server-side for every request (Staff → 403 on admin routes). Hidden menu items are cosmetic only. | `filter/AuthenticationFilter` |
| CSRF | Per-session synchronizer token required on every non-GET request. | `filter/CsrfFilter` |
| SQL injection | Only `PreparedStatement` with bound parameters; no string-built SQL from input. | `dao/*` |
| XSS | All user data rendered with `<c:out>` / `fn:escapeXml`; scriptlets disabled in JSPs; strict Content-Security-Policy (no inline script or style). | views, `SecurityHeadersFilter` |
| Security headers | CSP, `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`, HSTS over HTTPS, `Cache-Control: no-store` on pages. | `filter/SecurityHeadersFilter` |
| Error handling | Generic error page for 403/404/405/500/exceptions — no stack traces or SQL. | `web.xml`, `errors/error.jsp` |
| Secrets | DB credentials from environment variables only; `.env` git-ignored. | `config/AppConfig` |
| Least-privilege DB | App connects as `suam_app` (no DDL). History tables are `SELECT, INSERT` only. | `database/02_grants.sql` |
| Audit trail | Login success/failure/blocked, logout, setup, access denied, CSRF rejection. Append-only table enforced by trigger. Emails masked in failure rows; never logs passwords, hashes, session ids or tokens. | `dao/AuditLogDao` |
| Account requests | Public sign-up creates an inactive, *pending* account; only an Admin can approve it and choose the role. The response never reveals whether an email is already registered. 5 requests / 15 min per IP. | `service/AccountService` |
| Password reset | 256-bit random token, only its SHA-256 stored, single use (atomic `UPDATE … RETURNING`), 30-minute expiry, earlier links voided when a new one is issued. Same response whether or not the email exists; mail sent on a background thread so timing doesn't leak either. Links are built from `SUAM_BASE_URL`, never the request's Host header. Completing a reset signs out every session. | `AccountService`, `dao/PasswordResetDao`, `util/Tokens` |
| Invitations | Admins never choose or see a user's password: new accounts get a random one plus a set-password link. | `service/UserAdminService` |
| Admin safety | Can't deactivate yourself; can't remove or demote the last active Admin. | `UserAdminService` |
| Live dashboard | Polls only while the tab is visible and the person has interacted in the last 20 minutes, so polling never keeps an abandoned session alive. Toast text is inserted with `textContent` (no HTML). | `assets/js/suam.js` |
| Checkout integrity | One transaction per sale: products are locked (`SELECT … FOR UPDATE`, in id order so two tills can't deadlock), price / active flag / stock re-checked, then sale, lines, stock and ledger written together. The cart in the session holds only ids and quantities — prices always come from the database. | `service/SaleService`, `dao/SaleDao` |
| Stock rules | Adjustments and cancellations lock the product row; stock can never go below zero (checked in code and by a `CHECK` constraint). Receiving can't exceed what is outstanding on a PO line. | `InventoryService`, `PurchaseOrderService` |
| CSV injection | Exported cells starting with `= + - @` are prefixed with `'` so spreadsheets don't execute them. | `util/Csv` |
| Role coverage | Staff: dashboard, checkout, sales history, customers, viewing products and stock. Admin only: stock adjustments, cancelling sales, suppliers, purchase orders, reports & exports, users, audit log. Enforced by route rules **and** re-checked inside each service method. | `AuthenticationFilter`, services |
| Container | The Docker image runs Tomcat as a non-root user with the sample apps removed. | `Dockerfile` |
| First admin | No default password ships. `/setup` exists only while there is no active admin, and an advisory lock prevents two setups racing. | `controller/SetupServlet`, `UserDao.insertInitialAdmin` |

## Five priority security tests

| ID | Scenario | Expected | How to run |
|---|---|---|---|
| ST-011 | Valid credentials after repeated failures | Login refused with the rate-limit message | Unit: `LoginRateLimiterTest`. Manual: 5 wrong passwords, then the right one → "Too many failed sign-in attempts". |
| ST-020 | Session after password change | Existing sessions invalidated | Sign in on two browsers; change password (User Management, week 3) — or run `UPDATE users SET session_version = session_version + 1 WHERE email = '…';` — the other browser's next click lands on the login page. |
| ST-022 | IDOR via URL parameter | Access denied | Unit: `AuthenticationFilterTest` (Staff → `/users/7/edit` = 403). Record-level checks are added per module as detail pages ship. |
| ST-028 | Stored XSS payload | Rendered as text, never executes | Create a customer named `<script>alert(1)</script>`; the dashboard shows the literal text. CSP would block it even if escaping failed. |
| ST-031 | SQL injection in URL | No unauthorized access | `/suam/dashboard?date=1' OR '1'='1` → falls back to today (`DashboardServletTest`); all DAOs use bound parameters. |

Next to add as features land: CSRF rejection test, session-fixation test (cookie value changes after login), logout test, dependency scanning (`mvn org.owasp:dependency-check-maven:check`).

## Before production

- Serve over HTTPS and set `<secure>true</secure>` in `web.xml` `cookie-config`.
- If behind a reverse proxy, configure Tomcat's `RemoteIpValve` so rate limiting sees real client IPs.
- Review `org.mindrot:jbcrypt:0.4` (unmaintained since 2015 but widely used); Spring Security Crypto's `BCryptPasswordEncoder` is a drop-in maintained alternative.
