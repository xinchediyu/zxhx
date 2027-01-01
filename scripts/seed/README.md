# 演示种子数据（scripts/seed）

覆盖需求 §9.2 演示数据与验收 9.1-5 / 9.2：五类静态数据 + 演示剧本过程数据。
共 **45 张表 982 行**，显式固定 id 导入，与 `scripts/sql/schema.sql` 配套使用。
不入 Flyway 迁移链，仅供本地/演示环境导入。

## 文件清单（导入顺序）

| 文件 | 覆盖表 | 内容 |
|---|---|---|
| 01_system.sql | sys_role / sys_user / sys_user_role / sys_menu / sys_role_menu / sys_setting / ai_function_config / ai_prompt_version / ai_score_dimension | 后台角色账号、62 项菜单权限、AI 配置与提示词版本、4 个评分维度 |
| 02_content.sql | subject / stage / knowledge_point / bilibili_video / course / course_knowledge_rel / route / route_stage | 3 学科、7 阶段、28 知识点、27 个 B 站视频、16 课程、3 路线 |
| 03_questions.sql | question / question_version / question_option / question_scoring_point / question_knowledge_rel | 题目 48（练习 1-30 / 面试 31-48）、版本 50（含 v2 修改演示）、选项 110、要点 60、标签 50 |
| 04_interview_template.sql | interview_template / interview_template_dimension / interview_template_scope | 模板 5（t5 草稿）、维度快照 13、圈题 5 |
| 05_student.sql | student / student_route_rel / course_progress | 学员 3、在学关系 5（含 1 条 exited）、课程进度 7 |
| 06_practice.sql | practice_session / practice_session_question / practice_answer / wrong_question | 练习/考试/重做 4 场 21 题作答、错题本 7 条 |
| 07_interview_session.sql | interview_session / interview_question / interview_question_dim_score / interview_message / interview_report / report_dimension_score / report_advice / report_knowledge_gap / report_recommendation | 面试 4 场（A/B/C 完成 + D 断线进行中）、维度分矩阵 74、消息 78、报告全家桶 |
| 08_appeal_logs.sql | appeal / sys_oper_log / ai_call_log / user_behavior_log | 申诉 2（改分 1 + 待复核 1）、操作日志 12、AI 调用日志 12、行为埋点 24 |
| verify.sql | — | 行数 / 逻辑外键 / 业务一致性核对，导入后执行 |
| import.bat | — | TRUNCATE 45 表后按 01→08 导入（幂等重跑） |

**P1 表不灌数据**（也不清空）：user_memory / resume / experiment / experiment_group / eval_set / eval_set_item / eval_task / eval_task_result / ai_assist_task。

## 导入与复核

```bat
rem 密码通过环境变量传入，或运行后交互输入
set MYSQL_PWD=你的密码
import.bat 127.0.0.1 3306 root zxhx

rem 复核（全部 ok=1 且 bad=0 即通过）
mysql -h127.0.0.1 -P3306 -uroot -p zxhx < verify.sql
```

- 幂等：重跑 `import.bat` 先 TRUNCATE 全部 45 张种子表再插入，可反复执行。
- 时区口径：所有时间字段为 **UTC**（DATETIME(3)）。
- ⚠️ 本机（开发机）MySQL root 凭据报 ERROR 1045，**import.bat 未在本机实测**，请在可用凭据的开发/演示环境执行；如遇报错先核对库名 `zxhx`、账号权限与 MySQL 8.0 版本。

## 账号清单（密码统一 123456）

| 端 | 账号 | 角色/说明 |
|---|---|---|
| 后台 | admin | 超级管理员 |
| 后台 | ops | 运营（已置 must_change_password=1，登录后强制改密演示） |
| 后台 | reviewer | 审核员（题库审核、申诉复核） |
| 后台 | mentor | 导师（面试模板、报告导出） |
| 学员 | stu_demo (id=101) | 演示主学员，全部演示剧本主角 |
| 学员 | stu_wang (id=102) | 对照学员（退出路线、独立错题） |
| 学员 | stu_new (id=103) | 新学员（未完成引导 guide_completed=0） |

密码哈希为 BCrypt(123456)：`$2b$10$hQU1PdhfLbK7De9.ai6LGO9qAU0fm1tSdhOPYZm02s8jM4IkFkSrq`（已用 checkpw 验证通过）。

## 演示剧本速查

- **练习线（学员 101）**：S1 练习 6 题（多选答错 + 简答 3 次未过入本）→ S2 模拟考试到时自动交卷（q8 未作答计 0 入本）→ S3 练习（简答未过、困难单选答错入本）→ S4 错题重做全对，q3 连对 3 次流转 mastery_status=2 已掌握（q8 已纠正 2/3）。
- **面试 A 场（会话 1）**：Agent 中等 5 题 71 分 good，含 2 轮追问演示。
- **面试 B 场（会话 2）**：Agent 中等 10 题 82 分 good，trend=up 对比 A 场，报告四件套（优势/待提升/知识漏洞/推荐）文案对齐原型 mock；1 题超时未作答计 0。
- **面试 C 场（会话 3）**：Java 简单 5 题 67 分 pass，**申诉改分链路**：q44 低置信度判分 5.5 → 申诉（appeal id=1）→ 复核改分 6.5 → 报告重算 65→67（is_rescored=1，复核人 reviewer）。
- **面试 D 场（会话 4）**：进行中断线场景，已答 2 题停在第 3 题（含单题倒计时 question_deadline_at），演示断线恢复。
- **题库状态机**：q20 v2 待审核(2)（改后重审）/ q21 v2 已驳回(3)（驳回留痕）/ q22 已下架(5) / q23 草稿(1)（无当前版本）。
- **可观测**：ai_call_log 覆盖 result=1 成功 / 3 超时 / 4 拒绝(注入防护) / 5 Mock(降级) / 2 失败 五种结果；sys_oper_log 含 1 条导出失败。

## 与原型 mock 的差异（已拍板：业务自洽优先）

1. **题目状态**：mock 中错题关联题含非上架状态；本种子将错题关联题全部置 4（已上架），状态机演示改由 q20v2/q21v2/q22/q23 承担，避免"错题重做抽到未上架题"的矛盾。
2. **面试题池扩容**：模板 t3（Java 高频 8 题）题量超出原方案 q31-q45，故面试池扩至 **q31-q48**（q46-q48 为并发方向补足题）。
3. **模板 t4「Java 基础快测」** 为 C 场（Java 简单 5 题）演示新增，非原型 mock 清单项；t5 为草稿态演示。
4. **学员 id** 用 101-103（避开 sys_user 1-4），演示脚本统一以 101 主视角。

## 已知风险注记

- **B 站视频链接**：27 个 BV 号已于 2026-12-11 通过 view API 实测有效；其中 id=5（BV1n7411F74A）故意置 video_status=2（已失效）用于演示"视频失效标红"。B 站视频存在下架风险，若演示前发现链接失效，替换 `bilibili_video` 对应行即可。
- **密码哈希**：统一 BCrypt(123456)，仅演示用，正式环境严禁沿用。
- **AI 判分结果 JSON**（practice_answer.ai_result / interview_question.hit_points 等）为手工构造的演示口径，覆盖 hit/miss/confidence/comment 结构，供判分展示与申诉演示直接使用。
