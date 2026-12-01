<p align="center">
  <img src="src/main/webapp/assets/images/suam-logo-horizontal.svg" alt="SUAM" width="300">
</p>

<h3 align="center">Business Management Platform</h3>

<p align="center">
  Products · Inventory · Sales · Customers · Suppliers · Purchase Orders · Reports<br>
  Java 21 · Jakarta Servlets &amp; JSP · JDBC · PostgreSQL · Tomcat 10.1 · Maven
</p>

<p align="center">
  <a href="../../actions/workflows/ci.yml"><img src="../../actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <img src="https://img.shields.io/badge/Java-21-596344" alt="Java 21">
  <img src="https://img.shields.io/badge/Tomcat-10.1-9A704C" alt="Tomcat 10.1">
  <img src="https://img.shields.io/badge/PostgreSQL-16-343B2A" alt="PostgreSQL">
</p>

---

SUAM is a web-based business management platform for small and medium-sized retail businesses, starting with clothing stores. It keeps the catalogue, stock, sales, customers, suppliers and purchasing in one place, with **transaction-safe inventory** and a **security-first** foundation — built with plain Jakarta Servlets, JSP and JDBC, no frameworks.

## Try it in one command

```bash
docker compose up --build
```

| | |
|---|---|
| **SUAM** | http://localhost:8080/suam — the first visit asks you to create the administrator |
| **Test inbox** | http://localhost:8025 — password-reset, invitation and approval emails arrive here |

The demo starts with a clothing-store catalogue, customers, suppliers and two weeks of sales.

## Features

**Operations**
- **Live dashboard** — KPI cards with sparklines, recent sales, low-stock alerts, weekly chart, inventory donut and quick actions. Refreshes itself every few seconds and pops up a notification for each new sale or low-stock product ([metric definitions](docs/METRICS.md))
- **Checkout** — scan or type a SKU, search by name, edit quantities, attach or create a customer, pay by card/cash/other. Stock is checked and deducted in one database transaction with row locks, so two tills can never sell the last item twice
- **Printable receipts** — 80 mm thermal-printer friendly, with the business details from Settings
- **Sales history** — filters by date, status, customer or sale number; Admins can cancel a sale, which returns the stock and records a reversal (nothing is ever deleted)
- **Inventory** — stock levels with visual meters, low/out filters, adjustments with a required reason (count, damage, loss, found…), and the full movement ledger
- **Products & categories** — search, filters, sorting, pagination, create / edit / deactivate, per-product stock history
- **Customers** — directory with lifetime value, order count, last purchase and full purchase history
- **Suppliers** — directory with open orders and total ordered
- **Purchase orders** — Draft → Ordered → Partially received → Received. Record each delivery as it arrives; only units actually received add stock
- **Reports** — revenue, sales, units and cancellations for any range, daily chart, best sellers, by category / payment / team member, stock value by category, **CSV export**
- **Global search** — products, customers, sales and suppliers from the top bar

**Accounts & security**
- "Create an account" requests that an Admin approves (choosing Admin or Staff); invitations where the user sets their own password
- "Forgot password" with single-use, 30-minute, hashed email links
- User Management, per-user activity timeline, and an append-only **audit log** viewer
- BCrypt, login rate limiting, session-fixation protection, CSRF tokens, strict CSP, role checks on every request and in every service — see [docs/SECURITY.md](docs/SECURITY.md)

**Engineering**
- 15-table PostgreSQL schema whose constraints keep stock and money consistent: stock can't go negative, ledger rows must balance, and history tables reject UPDATE/DELETE
- The app logs in as a least-privilege database role. It isn't a superuser, can't run DDL or TRUNCATE, and can't DELETE business records
- Three test layers: unit tests, integration tests against real PostgreSQL (including 8 tills racing for the last 5 units), and an end-to-end script that drives the running app over HTTP
- GitHub Actions runs all three on every push, plus schema and consistency checks, a Docker build, an OSV dependency scan and screenshots of the running app. Dependabot opens weekly update PRs

## Screenshots

Real screenshots of SUAM running on Tomcat 10.1 with the sample data. More are in [docs/screenshots](docs/screenshots).

| Dashboard | Checkout |
|---|---|
| ![Dashboard](docs/screenshots/dashboard.png) | ![Checkout](docs/screenshots/checkout.png) |
| **Inventory** | **Reports** |
| ![Inventory](docs/screenshots/inventory.png) | ![Reports](docs/screenshots/reports.png) |

To regenerate the screenshots with the app running locally:

```bash
pip install playwright && python -m playwright install chromium
SUAM_EMAIL=you@example.com SUAM_PASSWORD='your-password' python scripts/screenshots.py   # writes docs/screenshots/*.png
# already have Chrome? skip the install and add CHROME_PATH=/path/to/chrome
```

## Tech stack

| Layer | Technology |
|---|---|
| Presentation | JSP + JSTL, HTML5, CSS (custom properties), a little vanilla JS |
| Controllers | Jakarta Servlets 6 |
| Business logic | Service classes |
| Persistence | DAO + JDBC `PreparedStatement`, HikariCP pool |
| Database | PostgreSQL 14+ |
| Runtime | Apache Tomcat 10.1, Java 21 |
| Build / tests | Maven, JUnit 5 (Surefire unit tests, Failsafe integration tests), bash + curl end-to-end, Playwright screenshots |

## Architecture

```
Browser ──HTTP──▶ Tomcat 10.1
                   │
                   ├─ SecurityHeadersFilter   CSP, X-Frame-Options, no-store…
                   ├─ AuthenticationFilter    signed in? session still valid (active, version, role)? route allowed for role?
                   ├─ CsrfFilter              token on every POST
                   │
                   ▼
                 Servlets (controller/)  ──▶  Services (service/)  ──▶  DAOs (dao/)  ──JDBC──▶  PostgreSQL
                   │  parse + validate          business rules,          PreparedStatement      constraints,
                   ▼                            role re-checks,          only                   triggers,
                 JSP views (WEB-INF/views)      Tx.run(...) transactions                        least-privilege role
```

- **Layered, with no framework.** Servlets parse the request, services hold the rules and open transactions, and DAOs hold the SQL. Views can only be reached through a servlet.
- **Defense in depth.** Every role check runs twice, once in the filter for the URL and again inside the service method. The database also enforces the critical invariants itself, so a bug in Java can't make stock negative or erase history.
- **Concurrency.** Checkout, cancellation, adjustments and receiving lock product rows with `SELECT … FOR UPDATE`, always in id order to avoid deadlocks, and commit stock, sale and ledger rows together.

## Project structure

```
suam/
├── database/
│   ├── 00_create_database.sql      # role + database (run once as postgres)
│   ├── 01_schema.sql               # 13 tables, constraints, indexes, triggers
│   ├── 02_grants.sql               # least-privilege grants for the app user
│   ├── 03_sample_data.sql          # demo catalogue + 2 weeks of sales (dev only)
│   ├── 04_consistency_checks.sql   # every query should return 0 rows
│   ├── 05_accounts.sql             # account requests, password resets, business settings (+2 tables → 15)
│   └── 06_least_privilege.sql      # final permission set for the app role (safe to re-run)
├── docker/initdb/                  # first-start database setup for docker compose
├── .github/workflows/ci.yml        # build, unit/integration/e2e tests, schema checks, Docker, OSV scan
├── .github/dependabot.yml          # weekly dependency update PRs
├── scripts/e2e.sh                  # end-to-end checks against a running SUAM
├── scripts/screenshots.py          # Playwright screenshots → docs/screenshots
├── docs/                           # ERD, metric definitions, security plan
└── src/
  ├── test/java/com/suam/            # unit tests; it/ = integration tests (*IT, need PostgreSQL)
  └── main/
    ├── java/com/suam/
    │   ├── config/      # env-based config, connection pool, wiring
    │   ├── controller/  # servlets
    │   ├── service/     # business rules
    │   ├── dao/         # SQL
    │   ├── dto/ model/  # data carriers
    │   ├── filter/      # security headers, authentication/authorization, CSRF
    │   ├── util/        # BCrypt, rate limiter, CSRF tokens, validation
    │   └── exception/
    └── webapp/
        ├── assets/{css,js,images}
        └── WEB-INF/
            ├── views/   # JSPs (only reachable through controllers)
            ├── tags/    # icon + logo tag files
            └── web.xml
```

## Getting started

Prefer Docker? See [Try it in one command](#try-it-in-one-command). The steps below run SUAM directly on your machine.

### 1. Prerequisites

- **JDK 21** — `java -version`
- **Maven 3.9+** — `mvn -v`
- **PostgreSQL 14+** — `psql --version`
- **VS Code** with the recommended extensions (VS Code will offer them when you open the folder)
- Tomcat 10.1 is optional — Maven can download and run it for you (step 4)

### 2. Create the database

From the project folder (use your own strong password instead of `choose-a-strong-password`):

```bash
psql -U postgres -v app_password='choose-a-strong-password' -f database/00_create_database.sql
psql -U postgres -d suam_db -f database/01_schema.sql
psql -U postgres -d suam_db -f database/02_grants.sql
psql -U postgres -d suam_db -f database/03_sample_data.sql      # optional demo data
psql -U postgres -d suam_db -f database/04_consistency_checks.sql
psql -U postgres -d suam_db -f database/05_accounts.sql         # account requests, password resets, business settings
psql -U postgres -d suam_db -f database/06_least_privilege.sql  # final permissions for the app login
```

You should now have 15 tables (`\dt` in psql), and every query in `04_consistency_checks.sql` should print `(0 rows)`.

> **Upgrading an existing database?** Run `05_accounts.sql` (if you haven't yet) and `06_least_privilege.sql`. Both are safe to re-run and leave your data alone. 06 removes permissions the app never needed, such as `DELETE` on sales.

> On Windows, if `psql` isn't found, use the full path, e.g. `"C:\Program Files\PostgreSQL\16\bin\psql.exe"`.

### 3. Configure environment variables

Credentials are never stored in the code. Copy `.env.example` to `.env` (git-ignored) and set `SUAM_DB_PASSWORD` to the password from step 2.

**macOS / Linux**

```bash
cp .env.example .env          # then edit .env
set -a; source .env; set +a
```

**Windows (PowerShell)**

```powershell
Copy-Item .env.example .env   # then edit .env
Get-Content .env | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object {
  $k, $v = $_ -split '=', 2; Set-Item -Path "env:$k" -Value $v }
```

| Variable | Default | Purpose |
|---|---|---|
| `SUAM_DB_URL` | `jdbc:postgresql://localhost:5432/suam_db` | JDBC URL |
| `SUAM_DB_USER` | `suam_app` | Database login |
| `SUAM_DB_PASSWORD` | *(required)* | Database password |
| `SUAM_TIMEZONE` | `America/Toronto` | Business day boundaries |
| `SUAM_CURRENCY` | `CAD` | Display currency |
| `SUAM_BCRYPT_COST` | `12` | BCrypt work factor (10–15) |
| `SUAM_BASE_URL` | `http://localhost:8080/suam` | Used to build links in emails (never taken from the request) |
| `SUAM_SMTP_HOST` | *(unset)* | e.g. `smtp.gmail.com`. **Unset = development mode:** emails are printed in the terminal instead of sent |
| `SUAM_SMTP_PORT` | `587` | STARTTLS port |
| `SUAM_SMTP_USER` / `SUAM_SMTP_PASSWORD` | *(unset)* | SMTP login. For Gmail, use an [App Password](https://support.google.com/accounts/answer/185833), not your normal password |
| `SUAM_MAIL_FROM` | SMTP user | Sender shown on emails |

### 4. Build and run

**Option A — let Maven run Tomcat (easiest)**

```bash
mvn package cargo:run
```

**Option B — your own Tomcat 10.1**

```bash
mvn package
cp target/suam.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh      # Windows: %CATALINA_HOME%\bin\startup.bat
```

Start Tomcat from the same terminal where you loaded the environment variables (or set them in `$CATALINA_HOME/bin/setenv.sh` / `setenv.bat`).

### 5. First launch

Open **http://localhost:8080/suam**. On the very first visit you'll be sent to **/setup** to create the administrator account. After that, `/setup` is permanently disabled and you sign in normally.

### Run the tests

```bash
mvn test                       # unit tests, no database needed
mvn clean verify               # unit tests + WAR; integration tests are skipped unless SUAM_IT=1
```

**Integration tests** run against a real PostgreSQL built from scripts 00–06, using the restricted `suam_app` login. They create their own users and products, so you can point them at your dev database:

```bash
SUAM_IT=1 SUAM_DB_USER=suam_app SUAM_DB_PASSWORD='your-app-password' mvn verify
```

```powershell
$env:SUAM_IT="1"; $env:SUAM_DB_USER="suam_app"; $env:SUAM_DB_PASSWORD="your-app-password"; mvn verify
```

**End-to-end** (`scripts/e2e.sh`, bash) drives a running SUAM with curl: setup, logins, roles, CSRF, checkout, cancel, purchase-order receiving, CSV export, password reset and the five priority security tests. It expects a **fresh** database (it creates the first admin), so run it in CI or against a throw-away database, not your real one.

## Security

Summary: BCrypt, rate-limited login, session fixation protection, CSRF tokens, a strict CSP, server-side role checks on every request and inside every service, sessions that end when a password, role or active flag changes, an append-only audit log, and a database role with least privilege. Details, the permission table and the five priority security tests are in [docs/SECURITY.md](docs/SECURITY.md).

Found a vulnerability? Please open a private security advisory on GitHub rather than a public issue.

## Known limitations

- Rate limiting is in memory, per server. It resets on restart and isn't shared between instances.
- One store, one currency, one time zone per installation.
- No returns or refunds flow yet. Cancelling a whole sale is the only reversal.
- Session cookies are `Secure` only when served over HTTPS. Production needs TLS in front of Tomcat.
- jBCrypt 0.4 works and has no known open CVE, but it is unmaintained.
- Tomcat 10.1.62 has one open CVE that only affects TLS-PSK cluster communication, which SUAM doesn't use. See [docs/SECURITY.md](docs/SECURITY.md#dependencies).

## Documentation

- [ERD and database rules](docs/ERD.md)
- [Dashboard metric definitions](docs/METRICS.md)
- [Security controls and priority security tests](docs/SECURITY.md)

## Roadmap

| | Module | Status |
|---|---|---|
| Week 1 | Environment, schema, security foundation, app shell, login, dashboard | ✅ Done |
| Week 1 | Foundation · Products & categories · Accounts · User management · Settings · Live dashboard | ✅ Done |
| Week 2 | Inventory adjustments & history · Checkout, sales history & printable receipts · Customers | ✅ Done |
| Week 3 | Suppliers · Purchase orders & partial receiving · Reports & CSV · Audit log · Search · Docker · CI | ✅ Done |

| Release | Security & quality hardening: role-change logout, least-privilege DB role, integration + e2e tests, dependency updates, CI scanning | ✅ Done |

### Future work

Returns and partial refunds · barcode scanning · PDF invoices · multiple store locations · payment gateway · shared (Redis/DB) rate limiting · TOTP two-factor login for Admins · mobile apps · multi-currency.

## Author

**Suhib Amro** — concept, product design and development.
