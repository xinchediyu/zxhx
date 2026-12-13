-- =====================================================================
-- 种子数据 08/08 —— 申诉与可观测（申诉 / 操作日志 / AI 调用日志 / 行为埋点）
-- 覆盖表：appeal / sys_oper_log / ai_call_log / user_behavior_log
-- 口径：
--   appeal 2 条：①C 场 q44 申诉改分 5.5→6.5（reviewed/rescored，联动 interview_report 3 is_rescored=1）
--                ②练习简答待复核（pending，演示审核队列）
--   sys_oper_log 12 条覆盖 content/question/interview/student/appeal/system 六模块，含 1 条 failure；
--   ai_call_log 12 条覆盖 success/timeout/rejected/mock/failure 五种结果（提示词版本：grading 用 1/2，
--   interview_chat 用 3，report_gen 用 4，recommendation 用 5）；
--   user_behavior_log 24 条对齐演示时间线（learning/practice/exam/wrongbook/interview/report/appeal）。
-- ID：申诉 1-2 / 操作日志 1-12 / AI 调用 1-12 / 埋点 1-24
-- =====================================================================

-- ----------------------------
-- 申诉工单（2）
-- ----------------------------
INSERT INTO appeal (id, student_id, source_type, source_id, question_id, original_score, appeal_reason, status, review_result, final_score, review_reason, reviewer_id, reviewed_at, deleted, create_time, update_time) VALUES
(1, 101, 'interview', 19, 44, 5.5, '第 4 题我完整说明了并发容器的分段锁与弱一致性迭代，判 5.5 偏低，申请复核。', 'reviewed', 'rescored', 6.5, '复核确认要点覆盖过半（分段锁、弱一致迭代器），原判 5.5 低于应得，改判 6.5 并联动重算面试报告。', 3, '2026-12-05 06:30:00.000', 0, '2026-12-04 09:20:00.000', '2026-12-05 06:30:00.000'),
(2, 101, 'practice', 13, 16, 2.0, '简答题第 16 题我答了两类原因和排查方向，感觉给分偏低，希望人工再看一下。', 'pending', NULL, NULL, NULL, NULL, NULL, 0, '2026-12-09 03:10:00.000', '2026-12-09 03:10:00.000');

-- ----------------------------
-- 操作日志（12；只读留痕）
-- ----------------------------
INSERT INTO sys_oper_log (id, module, action, method, url, request_params, operator_type, operator_id, operator_name, ip, duration_ms, exec_status, error_msg, create_time) VALUES
(1,  'content',    'create',  'POST', '/api/admin/routes',                  '{"routeName":"Java 开发"}',                        'admin', 2, '运营专员',   '10.20.1.15', 85,    'success', NULL, '2026-11-15 02:10:00.000'),
(2,  'question',   'create',  'POST', '/api/admin/questions',               '{"title":"HashMap 扩容机制","type":"short_answer"}', 'admin', 2, '运营专员',   '10.20.1.15', 120,   'success', NULL, '2026-11-18 02:20:00.000'),
(3,  'content',    'update',  'PUT',  '/api/admin/courses/3',               '{"courseName":"RAG 检索增强实战"}',                'admin', 2, '运营专员',   '10.20.1.15', 60,    'success', NULL, '2026-11-19 06:00:00.000'),
(4,  'question',   'publish', 'PUT',  '/api/admin/questions/24/publish',    '{}',                                             'admin', 3, '审核员',     '10.20.1.20', 45,    'success', NULL, '2026-11-21 05:30:00.000'),
(5,  'interview',  'publish', 'PUT',  '/api/admin/interview-templates/1/publish', '{}',                                      'admin', 2, '运营专员',   '10.20.1.15', 70,    'success', NULL, '2026-11-24 03:30:00.000'),
(6,  'interview',  'create',  'POST', '/api/admin/interview-templates',     '{"templateName":"Agent 开发 · 工程落地深挖"}',     'admin', 4, '导师',       '10.20.1.30', 150,   'success', NULL, '2026-11-27 02:20:00.000'),
(7,  'student',    'reset',   'POST', '/api/admin/students/102/password',   '{"action":"reset"}',                             'admin', 1, '超级管理员', '10.20.1.10', 40,    'success', NULL, '2026-12-02 08:10:00.000'),
(8,  'appeal',     'review',  'PUT',  '/api/admin/appeals/1',               '{"reviewResult":"rescored","finalScore":6.5}',   'admin', 3, '审核员',     '10.20.1.20', 220,   'success', NULL, '2026-12-05 06:30:00.000'),
(9,  'question',   'update',  'PUT',  '/api/admin/questions/20/versions',   '{"action":"submit_v2"}',                         'admin', 2, '运营专员',   '10.20.1.15', 95,    'success', NULL, '2026-12-06 03:00:00.000'),
(10, 'question',   'audit',   'PUT',  '/api/admin/question-versions/50/audit', '{"result":"rejected"}',                       'admin', 3, '审核员',     '10.20.1.20', 130,   'success', NULL, '2026-12-07 06:00:00.000'),
(11, 'system',     'update',  'PUT',  '/api/admin/ai-config/grading',       '{"promptVersionId":2}',                          'admin', 1, '超级管理员', '10.20.1.10', 55,    'success', NULL, '2026-12-08 02:00:00.000'),
(12, 'system',     'export',  'GET',  '/api/admin/students/101/report/export', '{"reportId":2}',                             'admin', 4, '导师',       '10.20.1.30', 30050, 'failure', '导出超时：报表生成超过 30s 限制', '2026-12-09 07:00:00.000');

-- ----------------------------
-- AI 调用日志（12；覆盖 success/timeout/rejected/mock/failure 五种结果）
-- ----------------------------
INSERT INTO ai_call_log (id, function_code, action, model_name, prompt_version_id, duration_ms, result, retry_count, operator_type, operator_id, operator_name, related_type, related_id, error_msg, create_time) VALUES
(1,  'grading',        '判分',     'qwen-max', 1, 1180,  'success',  0, 'student', 101,  'stu_demo', 'answer',            4,  NULL, '2026-11-22 02:06:35.000'),
(2,  'grading',        '判分',     'qwen-max', 1, 10000, 'timeout',  1, 'student', 101,  'stu_demo', 'answer',            12, '两次调用均超 10s 阈值，降级按评分要点兜底判分', '2026-11-26 02:03:10.000'),
(3,  'interview_chat', '提问',     'qwen-max', 3, 1450,  'success',  0, 'student', 101,  'stu_demo', 'interview_session', 1,  NULL, '2026-11-23 11:40:10.000'),
(4,  'interview_chat', '追问',     'qwen-max', 3, 1320,  'success',  0, 'student', 101,  'stu_demo', 'interview_session', 1,  NULL, '2026-11-23 11:47:25.000'),
(5,  'grading',        '判分',     'qwen-max', 2, 10200, 'success',  1, 'student', 101,  'stu_demo', 'answer',            13, '首次调用超时，自动重试 1 次后成功', '2026-11-26 02:05:10.000'),
(6,  'interview_chat', '提问',     'qwen-max', 3, 1290,  'success',  0, 'student', 101,  'stu_demo', 'interview_session', 2,  NULL, '2026-11-26 12:15:20.000'),
(7,  'interview_chat', '追问',     'qwen-max', 3, 800,   'rejected', 0, 'student', 101,  'stu_demo', 'interview_session', 2,  '检测到提示词注入特征（诱导忽略系统指令），拒绝执行并留痕', '2026-11-26 12:33:40.000'),
(8,  'report_gen',     '生成报告', 'qwen-max', 4, 5600,  'success',  0, 'system',  NULL, 'system',   'report',            2,  NULL, '2026-11-26 12:48:02.000'),
(9,  'recommendation', '推荐',     'qwen-max', 5, 2100,  'success',  0, 'system',  NULL, 'system',   'report',            2,  NULL, '2026-11-26 12:48:10.000'),
(10, 'report_gen',     '生成报告', 'qwen-max', 4, 2150,  'success',  0, 'system',  NULL, 'system',   'report',            1,  NULL, '2026-11-23 11:58:35.000'),
(11, 'report_gen',     '生成报告', 'qwen-max', 4, 180,   'mock',     0, 'system',  NULL, 'system',   'report',            3,  '模型网关限流，Mock 降级生成报告骨架', '2026-11-20 13:18:05.000'),
(12, 'grading',        '判分',     'qwen-max', 2, 10000, 'failure',  1, 'student', 101,  'stu_demo', 'answer',            15, '模型返回 429 限流，重试 1 次后仍失败，按评分要点兜底判分', '2026-11-26 02:12:15.000');

-- ----------------------------
-- 行为埋点流水（24；时间对齐演示时间线，知识点标签为 JSON 数组）
-- ----------------------------
INSERT INTO user_behavior_log (id, student_id, behavior_type, ref_type, ref_id, knowledge_point_ids, create_time) VALUES
(1,  101, 'learning',  'course',            1,  '[201]',                   '2026-11-10 06:10:00.000'),
(2,  102, 'learning',  'course',            13, '[214]',                   '2026-11-12 03:40:00.000'),
(3,  101, 'learning',  'course',            2,  '[201,202]',               '2026-11-13 09:20:00.000'),
(4,  101, 'learning',  'course',            9,  '[207]',                   '2026-11-18 07:00:00.000'),
(5,  101, 'learning',  'course',            3,  '[204,205]',               '2026-11-20 11:00:00.000'),
(6,  101, 'interview', 'interview_session', 3,  '[215,216]',               '2026-11-20 13:02:00.000'),
(7,  101, 'report',    'interview_session', 3,  '[214]',                   '2026-11-20 13:18:00.000'),
(8,  102, 'practice',  NULL,                NULL, '[214]',                 '2026-11-20 07:25:00.000'),
(9,  102, 'wrongbook', NULL,                NULL, '[214]',                 '2026-11-20 07:30:00.000'),
(10, 101, 'practice',  'practice_session',  1,  '[201,202,203,204]',       '2026-11-22 02:00:00.000'),
(11, 101, 'wrongbook', 'practice_session',  1,  '[204]',                   '2026-11-22 02:20:00.000'),
(12, 101, 'interview', 'interview_session', 1,  '[201,202,204]',           '2026-11-23 11:40:00.000'),
(13, 101, 'report',    'interview_session', 1,  '[202,204]',               '2026-11-23 11:59:00.000'),
(14, 101, 'exam',      'practice_session',  2,  '[201,202,203,204]',       '2026-11-24 02:00:00.000'),
(15, 102, 'learning',  'course',            14, '[215]',                   '2026-11-25 13:30:00.000'),
(16, 101, 'practice',  'practice_session',  3,  '[203,205,208,209,213]',   '2026-11-26 02:00:00.000'),
(17, 101, 'interview', 'interview_session', 2,  '[201,202,204]',           '2026-11-26 12:15:00.000'),
(18, 101, 'report',    'interview_session', 2,  '[205,210,213]',           '2026-11-26 12:48:00.000'),
(19, 101, 'wrongbook', 'practice_session',  4,  '[203,204,207,211]',       '2026-11-28 06:00:00.000'),
(20, 103, 'learning',  'course',            1,  '[201]',                   '2026-12-01 02:40:00.000'),
(21, 101, 'appeal',    'appeal',            1,  '[215,216]',               '2026-12-04 09:20:00.000'),
(22, 101, 'report',    'interview_session', 3,  '[214]',                   '2026-12-05 06:35:00.000'),
(23, 101, 'appeal',    'appeal',            2,  '[213]',                   '2026-12-09 03:10:00.000'),
(24, 101, 'interview', 'interview_session', 4,  '[201,202,204]',           '2026-12-10 03:00:00.000');
