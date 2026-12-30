-- =====================================================================
-- V3：状态/结果字段数字化（03 §7 数字口径，2026-12-30 拍板）
-- 范围：status 族 26 列 + result 族 2 列 = 27 表 28 列 17 组
-- 规则：每组独立编号、从 1 连续、只追加不重排（见 03 §7）
-- 顺序铁律：先 UPDATE 字符串→数字串，再 ALTER 改列类型（直接 ALTER 会把
--          'draft' 隐式转成 0，必须避免）
-- 预检（已人工执行，全绿）：28 列 DISTINCT 值均在映射表内；
--          experiment/eval_set/eval_task/ai_assist_task 为空表；
--          appeal.review_result 1 行 NULL 1 行 rescored
-- =====================================================================

-- ---------------------------------------------------------------------
-- 第一步：存量数据 字符串 → 数字串（列仍为 VARCHAR）
-- ---------------------------------------------------------------------

-- 组1 内容状态 ContentStatus：1=草稿 2=已发布 3=已下线
UPDATE subject      SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;
UPDATE stage        SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;
UPDATE course       SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;
UPDATE knowledge_point SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;
UPDATE route        SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;
UPDATE interview_template SET status = CASE status WHEN 'draft' THEN '1' WHEN 'published' THEN '2' WHEN 'offline' THEN '3' END;

-- 组2 启用状态 EnableStatus：1=正常 2=禁用
UPDATE student           SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;
UPDATE sys_user          SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;
UPDATE sys_role          SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;
UPDATE sys_menu          SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;
UPDATE ai_score_dimension SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;
UPDATE eval_set          SET status = CASE status WHEN 'active' THEN '1' WHEN 'disabled' THEN '2' END;

-- 组3 题目状态 QuestionStatus：1=草稿 2=待审核 3=已驳回 4=已上架 5=已下架
UPDATE question_version SET status = CASE status WHEN 'draft' THEN '1' WHEN 'pending' THEN '2' WHEN 'rejected' THEN '3' WHEN 'onshelf' THEN '4' WHEN 'offshelf' THEN '5' END;

-- 组4 视频状态 VideoStatus：1=正常 2=已失效
UPDATE bilibili_video SET video_status = CASE video_status WHEN 'normal' THEN '1' WHEN 'invalid' THEN '2' END;

-- 组5 在学状态 RouteJoinStatus：1=在学 2=已退出
UPDATE student_route_rel SET status = CASE status WHEN 'joined' THEN '1' WHEN 'exited' THEN '2' END;

-- 组6 课程学习状态 CourseProgressStatus：1=已开始 2=已学完
UPDATE course_progress SET status = CASE status WHEN 'started' THEN '1' WHEN 'completed' THEN '2' END;

-- 组7 练习状态 PracticeSessionStatus：1=进行中 2=已完成 3=提前结束
UPDATE practice_session SET status = CASE status WHEN 'in_progress' THEN '1' WHEN 'completed' THEN '2' WHEN 'abandoned' THEN '3' END;

-- 组8 判分状态 GradingStatus：1=评分中 2=已判分 3=判分失败
UPDATE practice_answer    SET grading_status = CASE grading_status WHEN 'pending' THEN '1' WHEN 'graded' THEN '2' WHEN 'failed' THEN '3' END;
UPDATE interview_question SET scoring_status = CASE scoring_status WHEN 'pending' THEN '1' WHEN 'graded' THEN '2' WHEN 'failed' THEN '3' END;

-- 组9 掌握状态 MasteryStatus：1=薄弱 2=已掌握
UPDATE wrong_question SET mastery_status = CASE mastery_status WHEN 'weak' THEN '1' WHEN 'mastered' THEN '2' END;

-- 组10 会话状态 InterviewSessionStatus：1=进行中 2=已完成 3=已终止
UPDATE interview_session SET status = CASE status WHEN 'in_progress' THEN '1' WHEN 'completed' THEN '2' WHEN 'terminated' THEN '3' END;

-- 组11 申诉状态 AppealStatus：1=待复核 2=已复核
UPDATE appeal SET status = CASE status WHEN 'pending' THEN '1' WHEN 'reviewed' THEN '2' END;

-- 组12 AI辅助状态 AiAssistStatus：1=待处理 2=已确认 3=已驳回
UPDATE ai_assist_task SET status = CASE status WHEN 'pending' THEN '1' WHEN 'confirmed' THEN '2' WHEN 'rejected' THEN '3' END;

-- 组13 实验状态 ExperimentStatus：1=草稿 2=启用 3=已关闭
UPDATE experiment SET status = CASE status WHEN 'draft' THEN '1' WHEN 'active' THEN '2' WHEN 'closed' THEN '3' END;

-- 组14 评测任务状态 EvalTaskStatus：1=执行中 2=已完成 3=失败
UPDATE eval_task SET status = CASE status WHEN 'running' THEN '1' WHEN 'completed' THEN '2' WHEN 'failed' THEN '3' END;

-- 组15 执行结果 ExecStatus：1=成功 2=失败
UPDATE sys_oper_log SET exec_status = CASE exec_status WHEN 'success' THEN '1' WHEN 'failure' THEN '2' END;

-- 组16 申诉结果 AppealResult：1=维持 2=已改分（可空，NULL 保留）
UPDATE appeal SET review_result = CASE review_result WHEN 'maintained' THEN '1' WHEN 'rescored' THEN '2' ELSE NULL END;

-- 组17 AI调用结果 AiCallResult：1=成功 2=失败 3=超时 4=拒绝执行 5=Mock
UPDATE ai_call_log SET result = CASE result WHEN 'success' THEN '1' WHEN 'failure' THEN '2' WHEN 'timeout' THEN '3' WHEN 'rejected' THEN '4' WHEN 'mock' THEN '5' END;

-- ---------------------------------------------------------------------
-- 第二步：列类型 VARCHAR(20) → TINYINT + 默认值 + 注释（默认值逐列对齐 V1 语义）
-- ---------------------------------------------------------------------

-- 组1 内容状态（默认 1=草稿）
ALTER TABLE subject      MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';
ALTER TABLE stage        MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';
ALTER TABLE course       MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';
ALTER TABLE knowledge_point MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';
ALTER TABLE route        MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';
ALTER TABLE interview_template MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=已发布 3=已下线';

-- 组2 启用状态（默认 1=正常）
ALTER TABLE student           MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=正常 2=已禁用（禁用 token 立即失效）';
ALTER TABLE sys_user          MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=正常 2=已禁用';
ALTER TABLE sys_role          MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=正常 2=停用';
ALTER TABLE sys_menu          MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=正常 2=停用';
ALTER TABLE ai_score_dimension MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=正常 2=停用';
ALTER TABLE eval_set          MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=可用 2=停用';

-- 组3 题目状态（默认 1=草稿；审核一步制：通过即上架）
ALTER TABLE question_version MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=待审核 3=已驳回 4=已上架 5=已下架（审核一步制）';

-- 组4 视频状态（默认 1=正常；失效前台隐藏、后台标红）
ALTER TABLE bilibili_video MODIFY video_status TINYINT NOT NULL DEFAULT 1 COMMENT '视频状态：1=正常 2=已失效（失效前台隐藏、后台标红）';

-- 组5 在学状态（默认 1=在学；退出进度保留可重新加入）
ALTER TABLE student_route_rel MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '在学状态：1=在学（已加入，可多条） 2=已退出（进度保留，可重新加入）';

-- 组6 课程学习状态（默认 1=已开始）
ALTER TABLE course_progress MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '学习状态：1=已开始（点击跳转记录） 2=已学完（手动标记）';

-- 组7 练习状态（默认 1=进行中；已作答保留计入统计）
ALTER TABLE practice_session MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=进行中 2=已完成 3=提前结束（已作答保留计入统计）';

-- 组8 判分状态（practice_answer 默认 2=已判分【对齐 V1 'graded'】；interview_question 默认 1=评分中）
ALTER TABLE practice_answer    MODIFY grading_status TINYINT NOT NULL DEFAULT 2 COMMENT '判分状态：1=评分中 2=已判分 3=判分失败（可手动重试）';
ALTER TABLE interview_question MODIFY scoring_status TINYINT NOT NULL DEFAULT 1 COMMENT '判分状态：1=评分中 2=已判分 3=判分失败（可手动重试）';

-- 组9 掌握状态（默认 1=薄弱；连对 3 次自动流转）
ALTER TABLE wrong_question MODIFY mastery_status TINYINT NOT NULL DEFAULT 1 COMMENT '掌握状态：1=薄弱 2=已掌握（连对 3 次自动流转）';

-- 组10 会话状态（默认 1=进行中）
ALTER TABLE interview_session MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '会话状态：1=进行中 2=已完成 3=已终止（提前结束/异常终止）';

-- 组11 申诉状态（默认 1=待复核）
ALTER TABLE appeal MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=待复核 2=已复核';

-- 组12 AI辅助状态（默认 1=待处理）
ALTER TABLE ai_assist_task MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '处理状态：1=待人工处理 2=已确认（出题草稿转题目走审核） 3=已驳回';

-- 组13 实验状态（默认 1=草稿）
ALTER TABLE experiment MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=草稿 2=启用 3=已关闭';

-- 组14 评测任务状态（默认 1=执行中）
ALTER TABLE eval_task MODIFY status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1=执行中 2=已完成 3=失败';

-- 组15 执行结果（默认 1=成功）
ALTER TABLE sys_oper_log MODIFY exec_status TINYINT NOT NULL DEFAULT 1 COMMENT '执行结果：1=成功 2=失败';

-- 组16 申诉结果（可空，NULL 保留；复核后回填）
ALTER TABLE appeal MODIFY review_result TINYINT DEFAULT NULL COMMENT '复核结果：1=维持原判分 2=已改分（status=已复核时必填）';

-- 组17 AI调用结果（NOT NULL 无默认，对齐 V1）
ALTER TABLE ai_call_log MODIFY result TINYINT NOT NULL COMMENT '结果：1=成功 2=失败 3=超时 4=拒绝执行（注入防护） 5=Mock降级';
