# -*- coding: utf-8 -*-
"""阶段1 跑通标准②：浏览器双端登录联调（web 5173 → vite proxy → server 8080）。"""
import sys
from playwright.sync_api import sync_playwright

BASE = "http://localhost:5173"
SHOT_DIR = "e2e_shots"

results = []


def check(name, ok, detail=""):
    results.append((name, ok, detail))
    print(f"{'PASS' if ok else 'FAIL'} | {name} | {detail}")


with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()
    errors = []
    page.on("pageerror", lambda e: errors.append(str(e)))

    # ---------- C 端学员登录 ----------
    page.goto(f"{BASE}/#/student/login")
    page.wait_for_load_state("networkidle")
    check("C端登录页渲染", page.locator("text=智学航线 · 学员登录").count() > 0)
    page.screenshot(path=f"{SHOT_DIR}/1-student-login.png")

    page.fill('input[placeholder="用户名"]', "stu_demo")
    page.fill('input[placeholder="密码"]', "123456")
    page.click('button:has-text("登 录")')
    page.wait_for_url("**/student/home", timeout=10000)
    page.wait_for_load_state("networkidle")
    check("C端登录跳转学员首页", "student/home" in page.url)
    # 首页应展示真实个人信息（经 /api/student/profile 受保护接口）
    page.wait_for_selector("text=用户名", timeout=10000)
    body = page.content()
    check("C端profile联调(显示stu_demo)", "stu_demo" in body)
    page.screenshot(path=f"{SHOT_DIR}/2-student-home.png")

    # 刷新保持登录（token 持久化 + 守卫放行）
    page.reload()
    page.wait_for_load_state("networkidle")
    check("C端刷新保持登录", "student/home" in page.url)

    # 登出
    page.click('button:has-text("退出登录")')
    page.wait_for_url("**/student/login", timeout=10000)
    check("C端登出回登录页", "student/login" in page.url)

    # 未登录访问受保护页 → 守卫拦截
    page.goto(f"{BASE}/#/student/home")
    page.wait_for_timeout(500)
    check("C端守卫拦截未登录", "student/login" in page.url)

    # ---------- B 端后台登录 ----------
    page.goto(f"{BASE}/#/admin/login")
    page.wait_for_load_state("networkidle")
    check("B端登录页渲染", page.locator("text=智学航线 · 后台登录").count() > 0)
    page.screenshot(path=f"{SHOT_DIR}/3-admin-login.png")

    page.fill('input[placeholder="账号"]', "admin")
    page.fill('input[placeholder="密码"]', "123456")
    page.click('button:has-text("登 录")')
    page.wait_for_url("**/admin/dashboard", timeout=10000)
    page.wait_for_load_state("networkidle")
    check("B端登录跳转后台首页", "admin/dashboard" in page.url)
    # 等 loadMe 完成：角色 el-tag 渲染 + 权限码非 0（昵称与角色名同值，须用结构等待）
    page.wait_for_selector(".el-tag", timeout=10000)
    page.wait_for_function(
        "() => !document.body.innerText.includes('权限码 0 个')", timeout=10000)
    body = page.content()
    check("B端me联调(角色tag渲染)", page.locator(".el-tag").count() > 0)
    check("B端权限码加载(>0)", "权限码 0 个" not in body)
    page.screenshot(path=f"{SHOT_DIR}/4-admin-dashboard.png")

    # 双端隔离：B 端 token 不影响 C 端守卫（C 端已登出，应拦截）
    page.goto(f"{BASE}/#/student/home")
    page.wait_for_timeout(500)
    check("双端隔离(B登录态下C守卫仍拦截)", "student/login" in page.url)

    check("无页面JS错误", len(errors) == 0, "; ".join(errors[:3]))
    browser.close()

fails = [r for r in results if not r[1]]
print(f"\n==== 结果：{len(results) - len(fails)}/{len(results)} 通过 ====")
sys.exit(1 if fails else 0)
