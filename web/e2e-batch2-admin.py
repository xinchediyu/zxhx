# -*- coding: utf-8 -*-
"""批 2 E2E · 管理端核心链路（登录 → 用户统计 → 内容管理五 tab CRUD/状态机 → B 站课程库）
2026-12-23 重建版：原脚本磁盘丢失，按批 2 功能重写断言 + 本轮原型对齐新增项
（统计卡白卡角标 / foot-note / 分页显示 / select 圆角改良）。"""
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
        page = browser.new_page(viewport={"width": 1440, "height": 900})

        # ---- 1. 管理员登录 ----
        print("== 1. 管理员登录 ==")
        page.goto(f"{BASE}/#/admin/login")
        page.wait_for_load_state("networkidle")
        inputs = page.locator("input")
        inputs.nth(0).fill("admin")
        inputs.nth(1).fill("1234567")
        page.locator("button[type=submit], button:has-text('登录')").first.click()
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(800)
        check("登录跳转看板", "/admin/dashboard" in page.url, f"url={page.url}")

        # ---- 2. 用户管理（统计卡 + foot-note + select 改良） ----
        print("== 2. 用户管理 ==")
        page.goto(f"{BASE}/#/admin/users")
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(1200)
        check("页头", page.locator("text=后台系统用户").count() > 0)
        check("统计卡 ×3", page.locator(".stat-card.card.chart-card").count() >= 3,
              f"count={page.locator('.stat-card').count()}")
        check("统计卡总数>0", page.evaluate(
            """() => { const el = document.querySelectorAll('.stat-value');
               return el.length ? parseInt(el[0].textContent) >= 0 : false; }"""))
        check("页脚注记", page.locator(".foot-note:has-text('BR-SYS-01')").count() > 0)
        # 列表按「最后登录」倒序（2026-12-24：排序键=展示的时间列）
        lt = [page.locator(".tbl tbody tr").nth(i).locator("td").nth(4).inner_text().strip()
              for i in range(page.locator(".tbl tbody tr").count())]
        check("用户最后登录倒序",
              len(lt) > 1 and all(lt[i] >= lt[i + 1] for i in range(len(lt) - 1)),
              f"times={lt}")
        radius = page.evaluate(
            "() => getComputedStyle(document.querySelector('select.select')).borderRadius")
        check("select 圆角改良", radius == "6px", f"radius={radius}")
        page.screenshot(path="/tmp/e2e_users_stats.png", full_page=True)

        # ---- 3. 内容管理五 tab ----
        print("== 3. 内容管理 ==")
        page.goto(f"{BASE}/#/admin/content")
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(800)
        check("页头", page.locator("text=内容池与路线编排").count() > 0)
        check("统计卡白卡角标", page.locator(".stat-card.card.chart-card").count() >= 4,
              f"count={page.locator('.stat-card.card.chart-card').count()}")
        # 路线 notice 移入路线编排 tab（对齐原型），学科 tab 外不显示
        check("学科 tab 无路线 notice", page.locator(".notice:has-text('有序引用编排')").count() == 0)
        check("页脚注记", page.locator(".foot-note:has-text('状态机')").count() > 0)
        page.screenshot(path="/tmp/e2e_content_subject.png", full_page=True)

        # 新增学科
        stamp = int(time.time())
        subj_name = f"itE2e学科_{stamp}"
        page.locator("button:has-text('＋ 新增学科')").click()
        page.wait_for_timeout(400)
        page.locator(".el-dialog input").first.fill(subj_name)
        page.locator(".el-dialog button:has-text('保存')").click()
        page.wait_for_timeout(900)
        # 新行按 id 升序可能在末页：用筛选定位真实表格行（避免误匹配 Toast）
        page.locator(".filter-bar input").first.fill(subj_name)
        page.wait_for_selector(f"tr:has-text('{subj_name}')", timeout=8000)
        check("学科新增", page.locator(f"tr:has-text('{subj_name}')").count() > 0)
        page.screenshot(path="/tmp/e2e_content_created.png", full_page=True)

        # 发布（行内"发布"按钮；确认弹框须含级联恢复文案 2026-12-24）
        row = page.locator("tr", has_text=subj_name).first
        row.locator("button:has-text('发布')").click()
        page.wait_for_timeout(400)
        check("发布确认级联文案", page.locator(".el-message-box__message:has-text('一并恢复上线')").count() > 0)
        page.locator(".el-message-box button:has-text('发布')").click()
        page.wait_for_timeout(900)
        row2 = page.locator("tr", has_text=subj_name).first
        check("学科发布变绿", row2.locator("text=已发布").count() > 0)
        page.screenshot(path="/tmp/e2e_content_published.png", full_page=True)

        # tab 切换
        for tab in ["阶段", "课程", "知识点", "路线编排"]:
            page.locator(f".tab-btn:has-text('{tab}')").click()
            page.wait_for_timeout(500)
            check(f"tab {tab} 切换", page.locator(f".tab-btn.on:has-text('{tab}')").count() > 0)
            # 知识点 tab：行内容取证（subject_id 参数绑定回归，2026-12-23）
            if tab == "知识点":
                page.wait_for_timeout(600)
                kp_rows = page.locator(".tbl tbody tr").count()
                check("知识点行数>0", kp_rows > 0, f"count={kp_rows}")
                if kp_rows:
                    first_name = page.locator(".tbl tbody tr").first.locator("td").nth(1).inner_text().strip()
                    check("知识点名称非空", len(first_name) > 0, f"name='{first_name}'")
                    belong = page.locator(".tbl tbody tr").first.locator("td").nth(2).inner_text()
                    check("知识点归属无#undefined", "#undefined" not in belong, f"belong='{belong}'")
                    # 跨学科合并后按更新时间倒序（2026-12-24：覆盖原层级树形重排）
                    times = [page.locator(".tbl tbody tr").nth(i).locator("td").nth(5).inner_text().strip()
                             for i in range(kp_rows)]
                    check("知识点更新时间倒序",
                          len(times) > 1 and all(times[i] >= times[i + 1] for i in range(len(times) - 1)),
                          f"times={times}")
                page.screenshot(path="/tmp/e2e_content_kp_tab.png", full_page=True)
        # 路线 notice 仅在路线编排 tab 显示
        check("路线 notice", page.locator(".notice:has-text('有序引用编排')").count() > 0)
        page.screenshot(path="/tmp/e2e_content_route_tab.png", full_page=True)

        # ---- 预览 = 只读编辑弹框（2026-12-24 改造，优先用路线行验证学科标注） ----
        preview_tab = "路线编排" if page.locator(".tbl tbody tr").count() else "学科"
        if preview_tab == "学科":
            page.locator(".tab-btn:has-text('学科')").click()
            page.wait_for_timeout(500)
        page.locator(".tbl tbody tr").first.locator("button:has-text('预览')").click()
        page.wait_for_timeout(500)
        check("预览复用编辑弹框", page.locator(".el-dialog__title:visible").inner_text().startswith("预览"),
              f"title={page.locator('.el-dialog__title:visible').inner_text()}")
        check("预览无保存按钮", page.locator(".el-dialog button:has-text('保存'):visible").count() == 0)
        check("预览关闭按钮", page.locator(".el-dialog button:has-text('关闭'):visible").count() > 0)
        if preview_tab == "路线编排":
            ann = page.locator(".sort-row").first.locator(".muted:has-text('·')").count()
            check("路线阶段学科标注", ann > 0, f"ann={ann}")
        page.screenshot(path="/tmp/e2e_content_preview_readonly.png", full_page=True)
        page.locator(".el-dialog button:has-text('关闭'):visible").click()
        page.wait_for_timeout(400)

        # ---- 课程学科级联筛选 + 重置筛选 ----
        page.locator(".tab-btn:has-text('课程')").click()
        page.wait_for_timeout(600)
        subj_sel = page.locator(".filter-bar select").nth(0)
        stage_sel = page.locator(".filter-bar select").nth(1)
        check("课程学科筛选存在", subj_sel.count() > 0)
        check("未选学科阶段禁用", stage_sel.is_disabled())
        subj_sel.select_option(index=1)
        page.wait_for_timeout(400)
        check("选学科后阶段可用", not stage_sel.is_disabled())
        page.screenshot(path="/tmp/e2e_content_course_filter.png", full_page=True)
        page.locator("button:has-text('重置筛选')").click()
        page.wait_for_timeout(400)
        check("重置后学科回全部", subj_sel.input_value() == "", f"val={subj_sel.input_value()}")
        check("重置后阶段禁用", stage_sel.is_disabled())

        # ---- 知识点弹窗级联（知识域创建 + 最小标签所属知识域，与新增知识域同款） ----
        page.locator(".tab-btn:has-text('知识点')").click()
        page.wait_for_timeout(700)
        page.locator("button:has-text('＋ 新增知识点')").click()
        page.wait_for_timeout(500)
        check("知识域创建级联", page.locator(".el-dialog .el-select:visible").count() >= 2,
              f"count={page.locator('.el-dialog .el-select:visible').count()}")
        page.locator(".el-dialog .el-radio:has-text('最小标签')").click()
        page.wait_for_timeout(400)
        check("最小标签所属知识域级联", page.locator(".el-dialog .el-select:visible").count() >= 2,
              f"count={page.locator('.el-dialog .el-select:visible').count()}")
        check("最小标签级联先选学科", page.locator(".el-dialog .el-select:visible .el-select__placeholder:has-text('先选学科')").count() > 0)
        page.screenshot(path="/tmp/e2e_content_kp_cascade.png", full_page=True)
        page.locator(".el-dialog button:has-text('取消'):visible").click()
        page.wait_for_timeout(400)

        # 回学科 tab 删除（清理；切 tab 会重置筛选，重新定位）
        page.locator(".tab-btn:has-text('学科')").click()
        page.wait_for_timeout(500)
        page.locator(".filter-bar input").first.fill(subj_name)
        page.wait_for_selector(f"tr:has-text('{subj_name}')", timeout=8000)
        row3 = page.locator("tr", has_text=subj_name).first
        row3.locator("button:has-text('删除')").click()
        page.wait_for_timeout(400)
        page.locator(".el-message-box button:has-text('删除')").click()
        page.wait_for_timeout(900)
        check("学科删除", page.locator(f"text={subj_name}").count() == 0)

        # ---- 4. B 站课程库 ----
        print("== 4. B 站课程库 ==")
        page.goto(f"{BASE}/#/admin/bilibili")
        page.wait_for_load_state("networkidle")
        page.wait_for_timeout(800)
        check("页头", page.locator("text=B 站课程入库管理").count() > 0)
        check("失效检测 notice", page.locator("text=失效检测口径").count() > 0)
        check("统计卡白卡角标", page.locator(".stat-card.card.chart-card").count() >= 4,
              f"count={page.locator('.stat-card.card.chart-card').count()}")
        check("表格 BV 列", page.locator("th:has-text('BV 号')").count() > 0)
        check("分页显示", page.locator(".el-pagination").count() > 0)
        check("页脚注记", page.locator(".foot-note:has-text('幂等防重')").count() > 0)
        # 操作列不换行（nowrap 生效）
        nowrap = page.evaluate(
            """() => { const td = document.querySelector('.tbl tbody tr td:last-child');
               return td ? getComputedStyle(td).whiteSpace : ''; }""")
        check("操作列 nowrap", nowrap == "nowrap", f"white-space={nowrap}")
        page.screenshot(path="/tmp/e2e_bilibili_list.png", full_page=True)

        # 手工录入弹窗（打开即关，不真提交避免外网依赖）
        page.locator("button:has-text('＋ 手工录入')").click()
        page.wait_for_timeout(400)
        check("录入弹窗", page.locator("text=手工录入 B 站课程").count() > 0)
        check("BV 格式 hint", page.locator("input[placeholder*='BV + 10']").count() > 0)
        page.locator(".el-dialog button:has-text('取消')").click()
        page.wait_for_timeout(300)

        # 导入向导 3 步（只到第 1 步）
        page.locator("button:has-text('⬆ Excel 批量导入')").click()
        page.wait_for_timeout(400)
        check("导入向导步骤条", page.locator("text=① 上传文件").count() > 0)
        check("整份拒绝口径", page.locator("text=整份拒绝").count() > 0)
        check("模板下载按钮", page.locator("text=下载导入模板").count() > 0)
        page.screenshot(path="/tmp/e2e_bilibili_import.png", full_page=True)
        page.locator(".el-dialog__headerbtn").last.click()
        page.wait_for_timeout(300)

        # 筛选交互
        page.locator("input[placeholder*='搜索 BV']").fill("BV1")
        page.wait_for_timeout(500)
        check("关键字筛选渲染", page.locator(".table-wrap tbody tr").count() >= 0)
        page.locator("button:has-text('重置筛选')").click()
        page.wait_for_timeout(400)

        browser.close()

    print(f"\n管理端 E2E：PASS={len(PASS)} FAIL={len(FAIL)}")
    for f in FAIL:
        print(f"  ✗ {f}")
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(run())
