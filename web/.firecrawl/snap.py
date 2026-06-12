from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    ctx = browser.new_context(viewport={"width": 1920, "height": 1080}, device_scale_factor=1)
    page = ctx.new_page()
    page.goto("http://127.0.0.1:3000/", wait_until="networkidle", timeout=15000)
    page.wait_for_timeout(1200)
    page.screenshot(path="G:/ai-data-trade/web/.firecrawl/home-after.png", full_page=False)
    print("ok")
    browser.close()
