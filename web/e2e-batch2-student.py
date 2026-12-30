# -*- coding: utf-8 -*-
"""批 2 E2E · 学员端核心链路（访客浏览 → 登录加入 → 课程标记 → 首页登录态）"""
import sys
import time
from playwright.sync_api import sync_playwright

BASE = "http://localhost:5173"
PASS, FAIL = [], []


def check(name, cond, detail=""):
    if cond:
        PASS.append(name)
        print(f"  PASS | {name}")
    else:
        FAIL.append(f"{name} {detail}")
        print(f"  FAIL | {name} {detail}")


def run():
    with sync_playwright() as p:
        browser = p.chromium.launch(headless=True)
        page = browser.new_page(viewport={"width": 1366, "height": 900})

        # ---- 1. 访客首页 ----
        print("== 1. 访客首页 ==")
        page.goto(f"{BASE}/#/student/home")
        page.wait_for_load_state("networkidle")
        check("访客 Hero 文案", page.locator("text=规划你的学习航线").count() > 0)
        check("访客注册 CTA", page.locator("text=立即注册").count() > 0)
        check("锁定卡 ×2", page.locator("text=登录后可见").count() >= 2)
        check("公开路线卡", page.locator(".route-card").count() >= 1,
              f"count={page.locator('.route-card').count()}")
        page.screenshot(path="/tmp/e2e_home_guest.png", full_page=True)

        # ---- 2. 访客路线列表 + 加入引导登录 ----
        print("== 2. 访客路线列表 ==")
        page.goto(f"{BASE}/#/student/routes")
        page.wait_for_load_state("networkidle")
        page.wait_for_selector(".route-card", timeout=8000)
        check("访客 notice", page.locator("text=访客只读").count() > 0)
        route_cards = page.locator(".route-card").count()
        check("路线卡渲染", route_cards >= 1, f"count={route_cards}")
        page.locator(".route-join-btn").first.click()
        page.wait_for_timeout(900)
        check("访客加入引导登录", "/student/login" in page.url, f"url={page.url}")
        page.screenshot(path="/tmp/e2e_routes_guest.png", full_page=True)

        # ---- 3. 注册新学员（即登录态） ----
        print("== 3. 注册学员 ==")
        username = f"it_e2e_{int(time.time())}"
        page.goto(f"{BASE}/#/student/register")
        page.wait_for_load_state("networkidle")
        inputs = page.locator("input")
        inputs.nth(0).fill(username)
        inputs.nth(1).fill("Passw0rd!")
        inputs.nth(2).fill("Passw0rd!")  # 确认密码
        page.locator("input[type=checkbox]").first.check(force=True)
        page.locator("button[type=submit]").click()
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(1200)
        check("注册登录跳转", "/student/home" in page.url, f"url={page.url}")

        # ---- 4. 登录态首页 ----
        print("== 4. 登录态首页 ==")
        page.goto(f"{BASE}/#/student/home")
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(500)
        check("Hero 登录态文案", page.locator("text=继续你的学习航线").count() > 0)
        check("学习甲板", page.locator("text=你的学习甲板").count() > 0)
        check("轻推荐区块", page.locator("text=轻推荐").count() > 0)
        page.screenshot(path="/tmp/e2e_home_login.png", full_page=True)

        # ---- 5. 加入路线 ----
        print("== 5. 加入路线 ==")
        page.goto(f"{BASE}/#/student/routes")
        page.wait_for_load_state("networkidle")
        page.locator(".route-join-btn").first.click()
        page.wait_for_timeout(900)
        check("加入成功徽章", page.locator("text=✓ 在学中").count() > 0)
        check("在学计数徽章", page.locator("text=在学 1 条路线").count() > 0)
        page.screenshot(path="/tmp/e2e_routes_joined.png", full_page=True)

        # ---- 6. 路线详情 ----
        print("== 6. 路线详情 ==")
        page.locator("text=查看路线详情").first.click()
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(600)
        check("Hero 路线名", page.locator(".rd-title").count() == 1)
        check("在学中状态", page.locator("text=✓ 在学中").count() > 0)
        check("阶段卡", page.locator(".stage-card").count() >= 1,
              f"count={page.locator('.stage-card').count()}")
        course_rows = page.locator(".course-row").count()
        check("课程行", course_rows >= 1, f"count={course_rows}")
        page.screenshot(path="/tmp/e2e_route_detail.png", full_page=True)

        # ---- 7. 课程详情 + 标记学完 ----
        print("== 7. 课程详情 ==")
        page.locator(".course-row").first.click()
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(900)
        check("课程头卡", page.locator(".cd-title").count() == 1)
        check("去 B 站按钮", page.locator("text=去 B 站观看").count() > 0)
        check("失效口径提示", page.locator("text=失效隐藏口径").count() > 0)
        page.screenshot(path="/tmp/e2e_course_detail.png", full_page=True)

        mark_btn = page.locator("button:has-text('标记已学完')")
        if mark_btn.count() and mark_btn.first.is_enabled():
            mark_btn.first.click()
            page.wait_for_timeout(1200)
            check("标记学完", page.locator("button:has-text('已标记学完')").count() > 0)
        else:
            check("标记学完（已完结态）",
                  page.locator("button:has-text('已标记学完')").count() > 0)

        # ---- 8. 退出登录 → 回访客态 ----
        print("== 8. 退出登录 ==")
        page.goto(f"{BASE}/#/student/home")
        page.wait_for_load_state("networkidle")
        page.locator(".st-avatar").click()
        page.wait_for_timeout(300)
        page.locator("text=退出登录").last.click()
        page.wait_for_timeout(400)
        try:
            page.locator(".el-message-box button:has-text('退出')").click(timeout=3000)
        except Exception:
            pass
        page.wait_for_timeout(900)
        check("退出回访客", page.locator("text=规划你的学习航线").count() > 0,
              f"url={page.url}")

        browser.close()

    print(f"\n学员端 E2E：PASS={len(PASS)} FAIL={len(FAIL)}")
    for f in FAIL:
        print(f"  ✗ {f}")
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(run())
