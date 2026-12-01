#!/usr/bin/env bash
# =============================================================================
#  SUAM end-to-end checks against a RUNNING instance (Tomcat + PostgreSQL).
#  Used by the CI "e2e" job; you can also run it locally against a fresh database:
#
#      SUAM_BASE=http://localhost:8080/suam TOMCAT_LOG=tomcat.log PGDATABASE=suam_db bash scripts/e2e.sh
#
#  It drives the app exactly like a browser would (cookies, CSRF tokens, form posts)
#  and checks results both in the HTML and directly in the database.
#  Expects an EMPTY users table (first-run setup) and the sample data from 03_sample_data.sql.
# =============================================================================
set -uo pipefail

BASE=${SUAM_BASE:-http://localhost:8080/suam}
LOG=${TOMCAT_LOG:-tomcat.log}
WORK=$(mktemp -d)
PASS=0
FAIL=0

sql() { psql -d "${PGDATABASE:-suam_db}" -At -c "$1"; }
ok()  { echo "  ✔ $1"; PASS=$((PASS + 1)); }
bad() { echo "  ✘ $1"; FAIL=$((FAIL + 1)); }
check() { local d=$1; shift; if "$@"; then ok "$d"; else bad "$d  (status $(st), location $(loc))"; fi; }
section() { echo; echo "── $1"; }

# req JAR METHOD PATH [curl args…] → body in $WORK/body, headers in $WORK/headers, status in $WORK/status
req() {
  local jar="$WORK/$1.jar" method=$2 path=$3; shift 3
  curl -s -o "$WORK/body" -D "$WORK/headers" -w '%{http_code}' -b "$jar" -c "$jar" -X "$method" "$BASE$path" "$@" > "$WORK/status"
}
st()   { cat "$WORK/status" 2>/dev/null; }
loc()  { grep -i '^location:' "$WORK/headers" 2>/dev/null | tr -d '\r' | awk '{print $2}'; }
has()  { grep -qF -- "$1" "$WORK/body"; }
hasnt(){ ! grep -qF -- "$1" "$WORK/body"; }
is()   { [[ "$(st)" == "$1" ]]; }
goes() { [[ "$(st)" == "302" && "$(loc)" == *"$1"* ]]; }
cookie() { awk '$6=="SUAMSESSION"{print $7}' "$WORK/$1.jar" 2>/dev/null | tail -1; }

# Fetch PAGE to obtain the session's CSRF token, then POST to PATH with it.
post() {
  local jar=$1 path=$2 page=$3; shift 3
  req "$jar" GET "$page"
  local token
  token=$(grep -o 'name="_csrf" value="[^"]*"' "$WORK/body" | head -1 | sed 's/.*value="//; s/"$//')
  req "$jar" POST "$path" --data-urlencode "_csrf=$token" "$@"
}
login() { post "$1" /login /login --data-urlencode "email=$2" --data-urlencode "password=$3"; }

ADMIN=admin@suam.test
ADMIN_PW=Admin-Password-1
SECOND=second@suam.test
SECOND_PW=Second-Password-2

# -----------------------------------------------------------------------------
section "First run & security headers"
req anon GET /login
check "fresh install sends /login to first-run setup" goes /setup
req anon GET /login?x=1
check "Content-Security-Policy header present" grep -qi '^content-security-policy:' "$WORK/headers"
check "X-Frame-Options: DENY" grep -qi '^x-frame-options: DENY' "$WORK/headers"
post setup /setup /setup --data-urlencode "fullName=Suhib Amro" --data-urlencode "email=$ADMIN" \
     --data-urlencode "password=$ADMIN_PW" --data-urlencode "confirmPassword=$ADMIN_PW"
check "first administrator created" goes login?setupDone
req setup GET /setup
check "setup page is closed afterwards" goes /login

section "Login, cookies, session fixation"
req a GET /login
check "session cookie is HttpOnly + SameSite=Lax" bash -c "grep -i '^set-cookie: SUAMSESSION' '$WORK/headers' | grep -qi httponly && grep -i '^set-cookie: SUAMSESSION' '$WORK/headers' | grep -qi 'samesite=lax'"
before=$(cookie a)
login a "$ADMIN" "$ADMIN_PW"
check "admin can sign in" goes /dashboard
after=$(cookie a)
check "session id changes at login (fixation protection)" test -n "$before" -a -n "$after" -a "$before" != "$after"
req a GET /dashboard
check "dashboard renders" bash -c "[[ \$(cat $WORK/status) == 200 ]] && grep -q 'Good' '$WORK/body'"
login bad "$ADMIN" "wrong-password-1"
check "wrong password is rejected with 401" is 401

section "Request access → approval"
post b /register /register --data-urlencode "fullName=Second Admin" --data-urlencode "email=$SECOND" \
     --data-urlencode "password=$SECOND_PW" --data-urlencode "confirmPassword=$SECOND_PW"
check "access request accepted" has "Request sent"
login b "$SECOND" "$SECOND_PW"
check "pending account can't sign in yet" has "waiting for an administrator"
req a GET "/users?status=pending"
ID2=$(grep -o '/users/[0-9]*/approve' "$WORK/body" | head -1 | grep -o '[0-9]*')
check "admin sees the pending request" test -n "$ID2"
post a "/users/$ID2/approve" "/users?status=pending" --data-urlencode "role=ADMIN"
check "admin approves it as Admin" goes "/users?status=pending"
login b "$SECOND" "$SECOND_PW"
check "approved user signs in" goes /dashboard
req b GET /users
check "second admin can open User Management" is 200

section "Role change invalidates the old session (release fix)"
post a "/users/$ID2" "/users/$ID2" --data-urlencode "fullName=Second Admin" --data-urlencode "email=$SECOND" --data-urlencode "role=STAFF"
check "admin demotes the second admin to Staff" goes "/users/$ID2"
req b GET /users
check "old ADMIN session is thrown out (no admin page)" goes "login?expired"
req b GET /dashboard
check "…and stays signed out" goes /login
login b "$SECOND" "$SECOND_PW"
check "signs in again — now as Staff" goes /dashboard

section "ST-022 — modified IDs / admin routes as Staff"
ADMIN_ID=$(sql "SELECT id FROM users WHERE email = '$ADMIN'")
for p in /users "/users/$ADMIN_ID" /audit /reports /reports/sales.csv /suppliers /purchase-orders /inventory/adjust; do
  req b GET "$p"
  check "Staff GET $p → 403" is 403
done
post b "/users/$ADMIN_ID" /dashboard --data-urlencode "fullName=Hacked" --data-urlencode "email=$ADMIN" --data-urlencode "role=STAFF"
check "Staff POST /users/$ADMIN_ID → 403" is 403
post b /settings/profile /settings --data-urlencode "fullName=Second Staff" --data-urlencode "email=$SECOND" \
     --data-urlencode "id=$ADMIN_ID" --data-urlencode "userId=$ADMIN_ID"
check "profile update ignores a smuggled id …" goes /settings
check "… and the admin's record is untouched" test "$(sql "SELECT full_name || '/' || role FROM users WHERE id = $ADMIN_ID")" = "Suhib Amro/ADMIN"

section "CSRF"
req a POST /customers/new --data-urlencode "fullName=No Token"
check "POST without CSRF token → 403" is 403
check "…and nothing was created" test "$(sql "SELECT COUNT(*) FROM customers WHERE full_name = 'No Token'")" = "0"

section "ST-028 — stored XSS is encoded"
post a /customers/new /customers/new --data-urlencode "fullName=<script>alert('xss')</script> Mallory" --data-urlencode "email=mallory@evil.test"
CID=$(loc | grep -o '[0-9]*$')
check "customer with script payload saved" test -n "$CID"
for p in "/customers/$CID" "/customers?q=Mallory" "/search?q=Mallory"; do
  req a GET "$p"
  check "$p shows the payload as text" has "&lt;script&gt;alert("
  check "$p never emits a live <script>alert(" hasnt "<script>alert("
done

section "ST-031 — SQL injection"
users_before=$(sql "SELECT COUNT(*) FROM users")
req a GET "/customers?q=%27%20OR%20%271%27%3D%271"
check "customer search: injection matches nothing" has "<strong>0</strong> customers"
req a GET "/sales?q=1%27%3B%20DROP%20TABLE%20sales%3B--"
check "sales search: injection is just text" has "No sales found"
req a GET "/search?q=%25%27%20UNION%20SELECT%20password_hash%20FROM%20users%20--"
check "global search: UNION attempt finds nothing" has "Nothing found"
req a GET "/dashboard?date=1%27%20OR%20%271%27%3D%271"
check "malformed date parameter is ignored safely" is 200
login c "' OR '1'='1' --" "' OR '1'='1"
check "login form injection doesn't sign in" is 401
check "users table unchanged" test "$(sql "SELECT COUNT(*) FROM users")" = "$users_before"
check "sales table still exists" test -n "$(sql "SELECT COUNT(*) FROM sales")"

section "Inventory adjustment"
P=$(sql "SELECT id FROM products WHERE active AND sku = 'BLZ-002'")
s0=$(sql "SELECT stock_quantity FROM products WHERE id = $P")
post a /inventory/adjust "/inventory/adjust?product=$P" --data-urlencode "product=$P" --data-urlencode "mode=ADD" \
     --data-urlencode "quantity=5" --data-urlencode "reason=FOUND"
check "admin adds 5 found units" goes "/products/$P"
check "stock +5" test "$(sql "SELECT stock_quantity FROM products WHERE id = $P")" = "$((s0 + 5))"
check "ledger row records user, reason, before/after" test "$(sql "SELECT previous_quantity || '>' || new_quantity || '|' || (user_id = $ADMIN_ID) || '|' || (notes LIKE 'Found stock%') FROM inventory_transactions WHERE product_id = $P ORDER BY id DESC LIMIT 1")" = "$s0>$((s0 + 5))|true|true"
post a /inventory/adjust "/inventory/adjust?product=$P" --data-urlencode "product=$P" --data-urlencode "mode=REMOVE" \
     --data-urlencode "quantity=99999" --data-urlencode "reason=DAMAGED"
check "removing more than on hand is refused" has "below zero"
check "stock unchanged after refusal" test "$(sql "SELECT stock_quantity FROM products WHERE id = $P")" = "$((s0 + 5))"

section "Checkout as Staff"
T=$(sql "SELECT id FROM products WHERE sku = 'TEE-001'")
t0=$(sql "SELECT stock_quantity FROM products WHERE id = $T")
post b /sales/cart/add /sales/new --data-urlencode "sku=TEE-001"
check "scanning TEE-001 adds it to the cart" goes /sales/new
post b /sales/cart/update /sales/new --data-urlencode "go=checkout" --data-urlencode "payment=CARD" --data-urlencode "qty_$T=2"
SID=$(loc | grep -o 'sales/[0-9]*' | grep -o '[0-9]*')
check "sale completed" test -n "$SID"
check "stock −2" test "$(sql "SELECT stock_quantity FROM products WHERE id = $T")" = "$((t0 - 2))"
check "SALE ledger row for this sale" test "$(sql "SELECT SUM(quantity_change) FROM inventory_transactions WHERE reference_type = 'SALE' AND reference_id = $SID AND transaction_type = 'SALE'")" = "-2"
req b GET "/sales/$SID/receipt"
check "receipt renders with the sale number" has "S-$SID"
post b "/sales/$SID/cancel" "/sales/$SID" --data-urlencode "reason=staff try"
check "Staff cannot cancel a sale (403)" is 403

section "Cancellation restores stock exactly once"
post a "/sales/$SID/cancel" "/sales/$SID" --data-urlencode "reason=customer changed mind"
check "admin cancels" goes "/sales/$SID"
check "stock restored" test "$(sql "SELECT stock_quantity FROM products WHERE id = $T")" = "$t0"
post a "/sales/$SID/cancel" "/sales/$SID" --data-urlencode "reason=again"
check "second cancel changes nothing" test "$(sql "SELECT stock_quantity FROM products WHERE id = $T")" = "$t0"
check "exactly one reversal row" test "$(sql "SELECT COUNT(*) FROM inventory_transactions WHERE reference_id = $SID AND transaction_type = 'SALE_REVERSAL'")" = "1"
check "sale kept, marked cancelled" test "$(sql "SELECT status FROM sales WHERE id = $SID")" = "CANCELLED"

section "Purchase order: partial receiving"
SUP=$(sql "SELECT id FROM suppliers WHERE active ORDER BY id LIMIT 1")
post a /purchase-orders/new /purchase-orders/new --data-urlencode "supplier=$SUP"
PO=$(loc | grep -o '[0-9]*$')
check "draft PO created" test -n "$PO"
post a "/purchase-orders/$PO/lines" "/purchase-orders/$PO" --data-urlencode "product=$P" --data-urlencode "quantity=10" --data-urlencode "cost=5.00"
post a "/purchase-orders/$PO/order" "/purchase-orders/$PO"
check "PO placed" test "$(sql "SELECT status FROM purchase_orders WHERE id = $PO")" = "ORDERED"
req a GET "/purchase-orders/$PO"
LINE=$(grep -o 'name="recv_[0-9]*"' "$WORK/body" | head -1 | grep -o '[0-9]*')
p0=$(sql "SELECT stock_quantity FROM products WHERE id = $P")
post a "/purchase-orders/$PO/receive" "/purchase-orders/$PO" --data-urlencode "recv_$LINE=4"
check "4 of 10 received → PARTIALLY_RECEIVED" test "$(sql "SELECT status FROM purchase_orders WHERE id = $PO")" = "PARTIALLY_RECEIVED"
check "stock +4 only" test "$(sql "SELECT stock_quantity FROM products WHERE id = $P")" = "$((p0 + 4))"
post a "/purchase-orders/$PO/receive" "/purchase-orders/$PO" --data-urlencode "recv_$LINE=7"
check "over-receiving (7 > 6 outstanding) is refused" test "$(sql "SELECT stock_quantity FROM products WHERE id = $P")" = "$((p0 + 4))"
post a "/purchase-orders/$PO/receive" "/purchase-orders/$PO" --data-urlencode "recv_$LINE=6"
check "rest received → RECEIVED" test "$(sql "SELECT status FROM purchase_orders WHERE id = $PO")" = "RECEIVED"
check "stock +10 in total" test "$(sql "SELECT stock_quantity FROM products WHERE id = $P")" = "$((p0 + 10))"

section "Reports & CSV"
req a GET /reports
check "reports page renders" is 200
req a GET /reports/sales.csv
check "sales CSV downloads" bash -c "[[ \$(cat $WORK/status) == 200 ]] && grep -qi '^content-type: text/csv' '$WORK/headers' && grep -q 'Sale,Date,Time' '$WORK/body'"
req a GET /reports/inventory.csv
check "inventory CSV downloads" has "SKU,Product,Category"

section "ST-020 — password change ends other sessions"
login a2 "$ADMIN" "$ADMIN_PW"
check "admin signs in on a second device" goes /dashboard
NEW_ADMIN_PW=Admin-Password-2
post a /settings/password /settings --data-urlencode "currentPassword=$ADMIN_PW" \
     --data-urlencode "password=$NEW_ADMIN_PW" --data-urlencode "confirmPassword=$NEW_ADMIN_PW"
check "password changed" goes /settings
req a2 GET /dashboard
check "the other device is signed out" goes "login?expired"
req a GET /dashboard
check "the device that changed it stays signed in" is 200

section "Forgot password (dev mail → terminal)"
post d /forgot-password /forgot-password --data-urlencode "email=$SECOND"
check "same confirmation for any email" has "Check your email"
sleep 3
TOKEN=$(cat "$LOG" target/container.log 2>/dev/null | grep -o 'reset-password?token=[A-Za-z0-9_-]\{43\}' | tail -1 | cut -d= -f2)
check "reset link was 'emailed' (printed by the dev mailer)" test -n "$TOKEN"
req d GET "/reset-password?token=$TOKEN"
check "link opens the reset form" has "Set a new password"
post d /reset-password "/reset-password?token=$TOKEN" --data-urlencode "token=$TOKEN" \
     --data-urlencode "password=Second-Password-3" --data-urlencode "confirmPassword=Second-Password-3"
check "new password saved" goes "login?passwordReset"
req d GET "/reset-password?token=$TOKEN"
check "link can't be used twice" has "Link expired"
req b GET /dashboard
check "the reset signed out the old session" goes "login?expired"
login b2 "$SECOND" "Second-Password-3"
check "signs in with the new password" goes /dashboard

section "ST-011 — login rate limiting"
for i in 1 2 3 4 5; do login e "$SECOND" "wrong-$i-password"; done
login e "$SECOND" "Second-Password-3"
check "correct password refused after 5 failures (429)" is 429
check "…with the lockout message" has "Too many failed"

section "Logout & errors"
post a /logout /dashboard
check "logout redirects to sign-in" goes "login?loggedOut"
req a GET /dashboard
check "session is gone after logout" goes /login
req b2 GET /no-such-page
check "unknown page → 404" is 404
check "error page leaks no stack trace" bash -c "! grep -qE 'Exception|at com\.suam|\.java:' '$WORK/body'"

section "Database consistency"
check "every consistency check returns zero rows" test "$(psql -d "${PGDATABASE:-suam_db}" -f database/04_consistency_checks.sql | grep -c '(0 rows)')" = "4"

echo
echo "E2E: $PASS passed, $FAIL failed"
rm -rf "$WORK"
[[ $FAIL -eq 0 ]]
