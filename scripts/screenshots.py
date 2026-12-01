"""Capture real screenshots of a running SUAM for the README (used by the CI e2e job).

    pip install playwright && playwright install chromium
    SUAM_BASE=http://localhost:8080/suam SUAM_EMAIL=… SUAM_PASSWORD=… python scripts/screenshots.py
"""
import os
from playwright.sync_api import sync_playwright

BASE = os.environ.get("SUAM_BASE", "http://localhost:8080/suam")
EMAIL = os.environ["SUAM_EMAIL"]
PASSWORD = os.environ["SUAM_PASSWORD"]
OUT = os.environ.get("SCREENSHOT_DIR", "docs/screenshots")
os.makedirs(OUT, exist_ok=True)

PAGES = [
    ("dashboard", "/dashboard"),
    ("checkout", "/sales/new?q=tee"),
    ("sales", "/sales"),
    ("inventory", "/inventory"),
    ("products", "/products"),
    ("purchase-orders", "/purchase-orders?status=all"),
    ("reports", "/reports?range=30d"),
    ("customers", "/customers?sort=spent"),
    ("users", "/users"),
    ("audit-log", "/audit"),
    ("settings", "/settings"),
]

with sync_playwright() as p:
    # CHROME_PATH lets you use an installed Chrome instead of "playwright install chromium"
    browser = p.chromium.launch(executable_path=os.environ.get("CHROME_PATH") or None)
    page = browser.new_page(viewport={"width": 1600, "height": 1000}, device_scale_factor=1)
    page.goto(BASE + "/login")
    page.screenshot(path=f"{OUT}/login.png")
    page.fill("input[name=email]", EMAIL)
    page.fill("input[name=password]", PASSWORD)
    page.click("button[type=submit]")
    page.wait_for_url("**/dashboard")
    for name, path in PAGES:
        page.goto(BASE + path)
        page.wait_for_load_state("networkidle")
        page.screenshot(path=f"{OUT}/{name}.png", full_page=(name not in ("dashboard", "checkout")))
        print("saved", name)
    browser.close()
