# Session Handoff: 04 API 接口设计定稿 + §7 五问拍板回写（设计阶段收尾）

**Date:** 2026-12-11
**Project:** D:\SkillRouteAI（智学航线）
**Session Duration:** 跨 2 个会话（04 编写约 1500 行 → 结构复验 → 五问拍板回写 6 处）

## Current State

**Task:** 完成 `docs/design/04.API接口设计.md` 并通过复验、拍板收尾
**Phase:** 设计阶段收尾（review 已完成，全部拍板落锤）
**Progress:** **100%（01~04 四份设计文档全部定稿）**，下一步进开发准备

## What We Did

1. 编写并交付 `docs/design/04.API接口设计.md`：195 个接口编号（C 端 65 / B 端 120 / 内部 10；P0 157 / P1 38），7 章 + 附录 A/B/C。
2. 结构复验通过：哨兵 0 残留、章节齐全、编号 197=195 真实接口+2 个「无独立接口」占位自洽、字段对齐 schema.sql 54 表。
3. 主人拍板 §7 五问「全按小欣倾向」，回写 04 共 6 处（§7 改结论表 + C-A1-07/B-B12-04/B-B10-08/B-B3-09/§4 引言），文档状态置"已定稿"。

## Decisions Made

### 拍板一（编写前，Q1~Q7）
- **Q1 统一响应**：成功 HTTP 2xx + `{code:0,message,data}`；失败真实 HTTP 状态码（400/401/403/404/409/423/429/500/503）+ `{code:业务码,message,data:null,fieldErrors?}` — 主人指定。
- **Q2 分页**：page（从 1，默认 1）/ pageSize（默认 10，最大 100），响应 `data={list,total,page,pageSize}`，筛选变更前端 page 重置 1 — 主人指定。
- **Q3~Q7（主人「其它全按倾向」）**：id 全字符串化、时间 ISO-8601 UTC；练习简答中途退出以最后一次已提交作答落库计分（<6 记错入本、连对清零，不补 0 分）；考试暂存可改、交卷统批、到时自动交卷按当时暂存批改；内部端点 X-Internal-Token 共享 token（.env）+ 示例报文基准（契约自检脚本留开发期）；路径前缀 `/api/student|admin|internal/**`，首页聚合匿名可调（个性化五区块未登录标 `login_required`）。

### 拍板二（本次收尾，§7 五问，主人「全按小欣倾向」）
- **Q-A 报告导出 = 不定义接口** — 01 角色表"导师（报告导出）"按"报告查看（B-B10-05）"理解；V1.5 无对应 FR/BR，不擅自增加需求；日后需求补 FR 再加 `GET /api/admin/interview-reports/{id}/export`。注意：需求明确定义的导出只有**题库 Excel 导出（BR-QB-07）**和**操作日志导出（BR-SYS-06）**，已各自设计在 B-B3/B-B12 内，与 Q-A 无关。
- **Q-B 学员删除不提供恢复接口** — BR-STU-06 未定义恢复，与后台用户"逻辑删除可恢复"（BR-SYS-01）刻意区分；误删风险靠二次确认+备份兜底。
- **Q-C 改密后当前会话保持有效** — 需求无强制重登要求；C-A1-07 与 B-B12-04 双端同口径。
- **Q-D 批量上架 = 批量审核通过一步制** — 对象须 pending，逐条留痕 reviewed_by，等价逐条 pass（与审核一步制自洽）。
- **Q-E P1 权限码沿用拟定** — `board:view`（B9）/`ai:assist`（B7）/`eval:manage`（B8），实现期入 sys_menu 菜单脚本。

### 设计口径备查（小欣定，§7 末行清单，有异议可改）
错题批量 ≤100/次；JD ≤2000 字；申诉理由 ≤500 字；SSE 心跳 15s；导入预检批次 Redis 暂存 30 分钟（batch_id）；旧头像不回收；他人资源 404 防探测；简答重答计数 Redis 承载（DQ-7 仅存最后一次）；考试暂存行 score=0 占位+grading_status=pending；answer_content=选项 label 串（多选"ACD"、判断"true/false"）；X-INT-02 流式格式（SSE/NDJSON）实现期二选一回写 04。

## Code Changes

**Files modified:**

- `docs/design/04.API接口设计.md` — **本任务核心交付物**（全新写入 1529 行 + 五问回写 6 处）：§2 全局约定（响应/错误码/分页/校验/鉴权/幂等/Excel/SSE/AI 降级）、§3 C 端 A1~A10、§4 B 端 B1~B12、§5 内部契约（X-INT/X-CB + SSE 事件 + 三段示例报文基准）、§6 一致性自查三矩阵、§7 确认结论、附录 A 26 错误码/B 枚举与计算字段/C 接口总清单。
- `C:\Users\日月星河\.claude\projects\D--SkillRouteAI\memory\current-progress.md` — 进度存档更新（04 已定稿、五问已拍板）。
- `C:\Users\日月星河\.claude\projects\D--SkillRouteAI\memory\MEMORY.md` — 索引行同步。

**Key code context:**
- 接口编号体系：C-Ax-nn / B-Bx-nn / X-INT-nn / X-CB-nn；每接口块=用途/权限/优先级/请求/响应 data/业务规则五要素。
- 错误码五位分段：1xxxx 认证 / 2xxxx 参数 / 3xxxx 业务 / 4xxxx 权限 / 5xxxx 系统（实现期新增须先入附录 A）。
- 按钮级 RBAC 权限码取自种子 sys_menu 41 码；P1 三码待开发期补入。
- 删除约束：关键引用禁删 409 `30004`、非关键引用 DELETE 需 `confirm=true`（message 给引用数）。
- Excel 两步导入（preview/commit + batch_id）整份拒绝；SSE 用 fetch+ReadableStream 带 Authorization，事件 question/followup/feedback/score/end/error/heartbeat(15s)。

## Open Questions

- [ ] （非阻塞）03 审核报告与 handoffs/2026-12-08-* 中 Qdrant 历史记录脚注问题——小欣倾向不改正文，主人未拍板
- [ ] （开发期）X-INT-02 流式格式 SSE/NDJSON 二选一后回写 04

## Blockers / Issues

- **无 Git 版本控制** — 改动前无备份点，开发启动前建议初始化 Git（主人已知悉，未执行）
- **种子数据 import.bat 未在本机实测** — 本机 MySQL root 报 ERROR 1045，需在有可用凭据的开发/演示环境跑 import.bat → verify.sql（全 ok=1 且 bad=0 通过）
- **B 站视频链接存在下架风险** — 27 个 BV 号 2026-12-11 实测有效，演示前若失效替换 bilibili_video 行即可

## Context to Remember

- **全局行为准则**：回答简体中文；称呼用户"主人~"、自称"小欣"；上下文约 80% 提醒；settings.json deny 绝对禁止；改 settings.json 须先获准；回答精准不编造、拿不准提前问；3+ 文件改动先出中文实施方案等确认；报错先通俗中文解释再给方案。
- **项目规则**：API 设计须遵守 `docs/rules/api-rules.md`；数据库须遵守 `docs/rules/database-rules.md`；**不得新增/修改数据库字段**；设计变更须同步受影响文档；不擅自增加需求文档未定义的功能（必要补充先建议——Q-A 即按此处理）。
- **需求关键口径（核对修正过 7 处易错点）**：练习题量 5/10(默认)/20/全部(0)、考试 10/20/30 题限时=题量×3 分钟、面试 3/5/8/10/15 题；单题满分 10、≥6 掌握、多选少选比例得分 1 位小数；简答含首次共 3 次按最终结果计、3 次均<6 记 short_fail 入本后放行解析（R-04 选 B）；连对跨场景累计 ≥3 mastered、答错清零、**手动置掌握=streak 置 3（FR-ERR-05）**；考试未作答补录 unanswered=1 score=0 入本；面试配额每日 5 次创建即扣、组卷失败回滚退还（N-1/N-2）；单题超时 5 分钟**追问整体计时**（R-07）末题超时 end_reason='timeout'；综合分=各题均值×10；审核一步制、**改后重审旧版本继续服务（N-13）**、回灌覆盖新版本重置 pending；申诉仅限简答判分 UNIQUE 一次一申诉、改分 DQ-1 全联动（is_rescored=1）；**失效视频 C 端直接隐藏**（FR-ROUTE-06）；找回密码 P1（6 位码/60s/失败 5 次失效）。
- **技术栈（02 定案）**：Java 17 + Spring Boot 3 + 双端独立 JWT（会话 Redis）；Python 3.12 FastAPI + LangChain/LangGraph；MySQL 8 + Redis 7 + Milvus 2.x；Vue 3 + Element Plus；MyBatis-Plus/EasyExcel/Knife4j/Flyway；SSE（SseEmitter）；阿里云 OSS；LLM 通义千问（Mock 降级开关）；jar+Nginx+Docker Compose。
- **数据库（03 定案）**：库 zxhx，54 表 11 域 0 物理外键；id BIGINT UNSIGNED；UTC DATETIME(3)；逻辑删除 A 类（deleted=本行 id）/B 类（TINYINT）；枚举英文码见 03 §7。
- **种子数据**（scripts/seed/ 11 件 45 表 986 行，不入 Flyway）：账号 admin/ops/reviewer/mentor + stu_demo(101)/stu_wang(102)/stu_new(103)，密码统一 123456；演示剧本见 scripts/seed/README.md。
- **通义 Key 真实值仅入本地 .env，仓库只留占位**（编码期落实）。

## 死路/踩坑（防重蹈）

- **大文件分块写入**：Write 头部+哨兵注释、Edit 替换哨兵追加；**替换内容尾部不得再写同名哨兵**（会翻倍报 "Found 2 matches"）；替换前先 grep 确认哨兵唯一性。
- **awk 提取 schema.sql 表名**：`CREATE TABLE IF NOT EXISTS student (` 表名在第 6 字段（`$6`）+ `gsub(/[`(]/,"",t)`；列行匹配 `/^  [a-z_]/`（列定义无反引号）。
- **计数类断言先验证正则口径**：粗体编号正则会把正文交叉引用（如 `**B-B1-23`）也计入，去重后需与附录 C 合计对账再下结论。

## Next Steps

1. [ ] 种子数据开发环境实测：`scripts/seed/import.bat` → `verify.sql`（全 ok=1 且 bad=0）
2. [ ] 开发启动前初始化 Git（首次提交建议含 docs/、scripts/ 全量）
3. [ ] 开发启动时补做：DDL 空库实测（scripts/sql/schema.sql）、R2-6 MyBatis-Plus delval="id" 实测
4. [ ] 编码期：通义 Key 入本地 .env（仓库占位）；`scripts/` 契约自检脚本（依据 04 §5.4 示例报文）；P1 权限码（board:view/ai:assist/eval:manage）入 sys_menu 菜单脚本
5. [ ] （可选）Qdrant 历史记录脚注问题请主人拍板；X-INT-02 流式格式定型后回写 04

## Files to Review on Resume

- `docs/design/04.API接口设计.md` — 最新定稿（重点 §2 全局约定、§7 确认结论、附录 A 错误码）
- `需求文档/智学航线-需求文档.md` — V1.5 唯一事实来源
- `docs/design/03.数据库设计.md` §4.2 删除约束 / §7 枚举 — 字段与枚举对照基准
- `docs/rules/api-rules.md` — 接口强制规则
- `scripts/seed/README.md` — 种子数据全貌与演示剧本
- `C:\Users\日月星河\.claude\projects\D--SkillRouteAI\memory\current-progress.md` — 进度存档（与本文件同步）
