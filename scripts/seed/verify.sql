-- =====================================================================
-- 种子数据核对脚本 —— 导入 01~08 后在 zxhx 库执行
-- 使用：mysql -u<user> -p zxhx < verify.sql
-- 通过标准：
--   第一节（行数核对）：所有行 ok=1（共 45 表 982 行）
--   第二/三节（引用与业务核对）：所有行 bad=0
-- =====================================================================

-- ----------------------------
-- 一、行数核对（45 表，期望合计 982 行）
-- ----------------------------
SELECT 'sys_role' AS tbl, COUNT(*) AS cnt, 4 AS expected, IF(COUNT(*)=4,1,0) AS ok FROM sys_role UNION ALL
SELECT 'sys_user', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM sys_user UNION ALL
SELECT 'sys_user_role', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM sys_user_role UNION ALL
SELECT 'sys_menu', COUNT(*), 62, IF(COUNT(*)=62,1,0) FROM sys_menu UNION ALL
SELECT 'sys_role_menu', COUNT(*), 96, IF(COUNT(*)=96,1,0) FROM sys_role_menu UNION ALL
SELECT 'sys_setting', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM sys_setting UNION ALL
SELECT 'ai_function_config', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM ai_function_config UNION ALL
SELECT 'ai_prompt_version', COUNT(*), 5, IF(COUNT(*)=5,1,0) FROM ai_prompt_version UNION ALL
SELECT 'ai_score_dimension', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM ai_score_dimension UNION ALL
SELECT 'subject', COUNT(*), 3, IF(COUNT(*)=3,1,0) FROM subject UNION ALL
SELECT 'stage', COUNT(*), 7, IF(COUNT(*)=7,1,0) FROM stage UNION ALL
SELECT 'knowledge_point', COUNT(*), 28, IF(COUNT(*)=28,1,0) FROM knowledge_point UNION ALL
SELECT 'bilibili_video', COUNT(*), 27, IF(COUNT(*)=27,1,0) FROM bilibili_video UNION ALL
SELECT 'course', COUNT(*), 16, IF(COUNT(*)=16,1,0) FROM course UNION ALL
SELECT 'course_knowledge_rel', COUNT(*), 25, IF(COUNT(*)=25,1,0) FROM course_knowledge_rel UNION ALL
SELECT 'route', COUNT(*), 3, IF(COUNT(*)=3,1,0) FROM route UNION ALL
SELECT 'route_stage', COUNT(*), 7, IF(COUNT(*)=7,1,0) FROM route_stage UNION ALL
SELECT 'question', COUNT(*), 48, IF(COUNT(*)=48,1,0) FROM question UNION ALL
SELECT 'question_version', COUNT(*), 50, IF(COUNT(*)=50,1,0) FROM question_version UNION ALL
SELECT 'question_option', COUNT(*), 110, IF(COUNT(*)=110,1,0) FROM question_option UNION ALL
SELECT 'question_scoring_point', COUNT(*), 60, IF(COUNT(*)=60,1,0) FROM question_scoring_point UNION ALL
SELECT 'question_knowledge_rel', COUNT(*), 50, IF(COUNT(*)=50,1,0) FROM question_knowledge_rel UNION ALL
SELECT 'interview_template', COUNT(*), 5, IF(COUNT(*)=5,1,0) FROM interview_template UNION ALL
SELECT 'interview_template_dimension', COUNT(*), 13, IF(COUNT(*)=13,1,0) FROM interview_template_dimension UNION ALL
SELECT 'interview_template_scope', COUNT(*), 5, IF(COUNT(*)=5,1,0) FROM interview_template_scope UNION ALL
SELECT 'student', COUNT(*), 3, IF(COUNT(*)=3,1,0) FROM student UNION ALL
SELECT 'student_route_rel', COUNT(*), 5, IF(COUNT(*)=5,1,0) FROM student_route_rel UNION ALL
SELECT 'course_progress', COUNT(*), 7, IF(COUNT(*)=7,1,0) FROM course_progress UNION ALL
SELECT 'practice_session', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM practice_session UNION ALL
SELECT 'practice_session_question', COUNT(*), 21, IF(COUNT(*)=21,1,0) FROM practice_session_question UNION ALL
SELECT 'practice_answer', COUNT(*), 21, IF(COUNT(*)=21,1,0) FROM practice_answer UNION ALL
SELECT 'wrong_question', COUNT(*), 7, IF(COUNT(*)=7,1,0) FROM wrong_question UNION ALL
SELECT 'interview_session', COUNT(*), 4, IF(COUNT(*)=4,1,0) FROM interview_session UNION ALL
SELECT 'interview_question', COUNT(*), 25, IF(COUNT(*)=25,1,0) FROM interview_question UNION ALL
SELECT 'interview_question_dim_score', COUNT(*), 74, IF(COUNT(*)=74,1,0) FROM interview_question_dim_score UNION ALL
SELECT 'interview_message', COUNT(*), 78, IF(COUNT(*)=78,1,0) FROM interview_message UNION ALL
SELECT 'interview_report', COUNT(*), 3, IF(COUNT(*)=3,1,0) FROM interview_report UNION ALL
SELECT 'report_dimension_score', COUNT(*), 10, IF(COUNT(*)=10,1,0) FROM report_dimension_score UNION ALL
SELECT 'report_advice', COUNT(*), 13, IF(COUNT(*)=13,1,0) FROM report_advice UNION ALL
SELECT 'report_knowledge_gap', COUNT(*), 6, IF(COUNT(*)=6,1,0) FROM report_knowledge_gap UNION ALL
SELECT 'report_recommendation', COUNT(*), 7, IF(COUNT(*)=7,1,0) FROM report_recommendation UNION ALL
SELECT 'appeal', COUNT(*), 2, IF(COUNT(*)=2,1,0) FROM appeal UNION ALL
SELECT 'sys_oper_log', COUNT(*), 12, IF(COUNT(*)=12,1,0) FROM sys_oper_log UNION ALL
SELECT 'ai_call_log', COUNT(*), 12, IF(COUNT(*)=12,1,0) FROM ai_call_log UNION ALL
SELECT 'user_behavior_log', COUNT(*), 24, IF(COUNT(*)=24,1,0) FROM user_behavior_log;

-- ----------------------------
-- 二、逻辑外键孤儿检查（bad 必须全为 0）
-- ----------------------------
SELECT 'q_current_version' AS chk,
       (SELECT COUNT(*) FROM question q LEFT JOIN question_version v ON v.id=q.current_version_id
        WHERE q.current_version_id IS NOT NULL AND v.id IS NULL) AS bad UNION ALL
SELECT 'qv_question',
       (SELECT COUNT(*) FROM question_version v LEFT JOIN question q ON q.id=v.question_id WHERE q.id IS NULL) UNION ALL
SELECT 'qo_version',
       (SELECT COUNT(*) FROM question_option o LEFT JOIN question_version v ON v.id=o.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'qsp_version',
       (SELECT COUNT(*) FROM question_scoring_point p LEFT JOIN question_version v ON v.id=p.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'qkr_version',
       (SELECT COUNT(*) FROM question_knowledge_rel r LEFT JOIN question_version v ON v.id=r.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'qkr_kp',
       (SELECT COUNT(*) FROM question_knowledge_rel r LEFT JOIN knowledge_point k ON k.id=r.knowledge_point_id WHERE k.id IS NULL) UNION ALL
SELECT 'ckr_course',
       (SELECT COUNT(*) FROM course_knowledge_rel r LEFT JOIN course c ON c.id=r.course_id WHERE c.id IS NULL) UNION ALL
SELECT 'ckr_kp',
       (SELECT COUNT(*) FROM course_knowledge_rel r LEFT JOIN knowledge_point k ON k.id=r.knowledge_point_id WHERE k.id IS NULL) UNION ALL
SELECT 'rs_route',
       (SELECT COUNT(*) FROM route_stage r LEFT JOIN route t ON t.id=r.route_id WHERE t.id IS NULL) UNION ALL
SELECT 'rs_stage',
       (SELECT COUNT(*) FROM route_stage r LEFT JOIN stage s ON s.id=r.stage_id WHERE s.id IS NULL) UNION ALL
SELECT 'srr_student',
       (SELECT COUNT(*) FROM student_route_rel r LEFT JOIN student s ON s.id=r.student_id WHERE s.id IS NULL) UNION ALL
SELECT 'srr_route',
       (SELECT COUNT(*) FROM student_route_rel r LEFT JOIN route t ON t.id=r.route_id WHERE t.id IS NULL) UNION ALL
SELECT 'cp_student',
       (SELECT COUNT(*) FROM course_progress p LEFT JOIN student s ON s.id=p.student_id WHERE s.id IS NULL) UNION ALL
SELECT 'cp_course',
       (SELECT COUNT(*) FROM course_progress p LEFT JOIN course c ON c.id=p.course_id WHERE c.id IS NULL) UNION ALL
SELECT 'ps_student',
       (SELECT COUNT(*) FROM practice_session s LEFT JOIN student t ON t.id=s.student_id WHERE t.id IS NULL) UNION ALL
SELECT 'psq_session',
       (SELECT COUNT(*) FROM practice_session_question q LEFT JOIN practice_session s ON s.id=q.session_id WHERE s.id IS NULL) UNION ALL
SELECT 'psq_question',
       (SELECT COUNT(*) FROM practice_session_question q LEFT JOIN question t ON t.id=q.question_id WHERE t.id IS NULL) UNION ALL
SELECT 'psq_version',
       (SELECT COUNT(*) FROM practice_session_question q LEFT JOIN question_version v ON v.id=q.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'pa_session_question',
       (SELECT COUNT(*) FROM practice_answer a LEFT JOIN practice_session_question q ON q.id=a.session_question_id WHERE q.id IS NULL) UNION ALL
SELECT 'pa_version',
       (SELECT COUNT(*) FROM practice_answer a LEFT JOIN question_version v ON v.id=a.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'wq_student',
       (SELECT COUNT(*) FROM wrong_question w LEFT JOIN student s ON s.id=w.student_id WHERE s.id IS NULL) UNION ALL
SELECT 'wq_question',
       (SELECT COUNT(*) FROM wrong_question w LEFT JOIN question q ON q.id=w.question_id WHERE q.id IS NULL) UNION ALL
SELECT 'itd_template',
       (SELECT COUNT(*) FROM interview_template_dimension d LEFT JOIN interview_template t ON t.id=d.template_id WHERE t.id IS NULL) UNION ALL
SELECT 'itd_dimension',
       (SELECT COUNT(*) FROM interview_template_dimension d LEFT JOIN ai_score_dimension a ON a.id=d.dimension_id WHERE a.id IS NULL) UNION ALL
SELECT 'its_template',
       (SELECT COUNT(*) FROM interview_template_scope s LEFT JOIN interview_template t ON t.id=s.template_id WHERE t.id IS NULL) UNION ALL
SELECT 'its_kp',
       (SELECT COUNT(*) FROM interview_template_scope s LEFT JOIN knowledge_point k ON k.id=s.knowledge_point_id WHERE k.id IS NULL) UNION ALL
SELECT 'isn_template',
       (SELECT COUNT(*) FROM interview_session s LEFT JOIN interview_template t ON t.id=s.template_id WHERE t.id IS NULL) UNION ALL
SELECT 'iq_session',
       (SELECT COUNT(*) FROM interview_question q LEFT JOIN interview_session s ON s.id=q.session_id WHERE s.id IS NULL) UNION ALL
SELECT 'iq_version',
       (SELECT COUNT(*) FROM interview_question q LEFT JOIN question_version v ON v.id=q.question_version_id WHERE v.id IS NULL) UNION ALL
SELECT 'iqds_question',
       (SELECT COUNT(*) FROM interview_question_dim_score d LEFT JOIN interview_question q ON q.id=d.interview_question_id WHERE q.id IS NULL) UNION ALL
SELECT 'im_session',
       (SELECT COUNT(*) FROM interview_message m LEFT JOIN interview_session s ON s.id=m.session_id WHERE s.id IS NULL) UNION ALL
SELECT 'ir_session',
       (SELECT COUNT(*) FROM interview_report r LEFT JOIN interview_session s ON s.id=r.session_id WHERE s.id IS NULL) UNION ALL
SELECT 'rds_report',
       (SELECT COUNT(*) FROM report_dimension_score d LEFT JOIN interview_report r ON r.id=d.report_id WHERE r.id IS NULL) UNION ALL
SELECT 'ra_report',
       (SELECT COUNT(*) FROM report_advice a LEFT JOIN interview_report r ON r.id=a.report_id WHERE r.id IS NULL) UNION ALL
SELECT 'rkg_report',
       (SELECT COUNT(*) FROM report_knowledge_gap g LEFT JOIN interview_report r ON r.id=g.report_id WHERE r.id IS NULL) UNION ALL
SELECT 'rkg_kp',
       (SELECT COUNT(*) FROM report_knowledge_gap g LEFT JOIN knowledge_point k ON k.id=g.knowledge_point_id
        WHERE g.knowledge_point_id IS NOT NULL AND k.id IS NULL) UNION ALL
SELECT 'rr_report',
       (SELECT COUNT(*) FROM report_recommendation r LEFT JOIN interview_report t ON t.id=r.report_id WHERE t.id IS NULL) UNION ALL
SELECT 'rr_target_course',
       (SELECT COUNT(*) FROM report_recommendation r LEFT JOIN course c ON c.id=r.target_id
        WHERE r.target_type='course' AND r.target_id IS NOT NULL AND c.id IS NULL) UNION ALL
SELECT 'rr_target_route',
       (SELECT COUNT(*) FROM report_recommendation r LEFT JOIN route t ON t.id=r.target_id
        WHERE r.target_type='route' AND r.target_id IS NOT NULL AND t.id IS NULL) UNION ALL
SELECT 'rr_target_kp',
       (SELECT COUNT(*) FROM report_recommendation r LEFT JOIN knowledge_point k ON k.id=r.target_id
        WHERE r.target_type='knowledge' AND r.target_id IS NOT NULL AND k.id IS NULL) UNION ALL
SELECT 'sur_user',
       (SELECT COUNT(*) FROM sys_user_role r LEFT JOIN sys_user u ON u.id=r.user_id WHERE u.id IS NULL) UNION ALL
SELECT 'sur_role',
       (SELECT COUNT(*) FROM sys_user_role r LEFT JOIN sys_role s ON s.id=r.role_id WHERE s.id IS NULL) UNION ALL
SELECT 'srm_role',
       (SELECT COUNT(*) FROM sys_role_menu r LEFT JOIN sys_role s ON s.id=r.role_id WHERE s.id IS NULL) UNION ALL
SELECT 'srm_menu',
       (SELECT COUNT(*) FROM sys_role_menu r LEFT JOIN sys_menu m ON m.id=r.menu_id WHERE m.id IS NULL) UNION ALL
SELECT 'acl_prompt',
       (SELECT COUNT(*) FROM ai_call_log l LEFT JOIN ai_prompt_version v ON v.id=l.prompt_version_id
        WHERE l.prompt_version_id IS NOT NULL AND v.id IS NULL) UNION ALL
SELECT 'appeal_interview_src',
       (SELECT COUNT(*) FROM appeal a LEFT JOIN interview_question q ON q.id=a.source_id
        WHERE a.source_type='interview' AND q.id IS NULL) UNION ALL
SELECT 'appeal_practice_src',
       (SELECT COUNT(*) FROM appeal a LEFT JOIN practice_answer p ON p.id=a.source_id
        WHERE a.source_type='practice' AND p.id IS NULL) UNION ALL
SELECT 'ubl_student',
       (SELECT COUNT(*) FROM user_behavior_log l LEFT JOIN student s ON s.id=l.student_id WHERE s.id IS NULL);

-- ----------------------------
-- 三、业务一致性核对（bad 必须全为 0）
-- ----------------------------
SELECT 'overall_score_mismatch' AS chk,
       (SELECT COUNT(*) FROM interview_report r
        JOIN (SELECT session_id, ROUND(AVG(score)*10,2) AS calc FROM interview_question GROUP BY session_id) q
          ON q.session_id=r.session_id
        WHERE q.calc<>r.overall_score) AS bad UNION ALL
SELECT 'dim_score_mismatch',
       (SELECT COUNT(*) FROM report_dimension_score d
        JOIN interview_report r ON r.id=d.report_id
        JOIN (SELECT iq.session_id, x.dimension_name, ROUND(AVG(x.dim_score)*10,2) AS calc
              FROM interview_question_dim_score x JOIN interview_question iq ON iq.id=x.interview_question_id
              GROUP BY iq.session_id, x.dimension_name) a
          ON a.session_id=r.session_id AND a.dimension_name=d.dimension_name
        WHERE a.calc<>d.dimension_score) UNION ALL
SELECT 'report_answered_mismatch',
       (SELECT COUNT(*) FROM interview_report r
        JOIN (SELECT session_id, SUM(is_answered) AS ans, COUNT(*) AS tot FROM interview_question GROUP BY session_id) q
          ON q.session_id=r.session_id
        WHERE r.answered_count<>q.ans OR r.total_count<>q.tot) UNION ALL
SELECT 'practice_score_sum_mismatch',
       (SELECT COUNT(*) FROM practice_session s
        JOIN (SELECT session_id, ROUND(SUM(score),1) AS v FROM practice_answer GROUP BY session_id) a
          ON a.session_id=s.id
        WHERE a.v<>s.total_score) UNION ALL
SELECT 'practice_correct_count_mismatch',
       (SELECT COUNT(*) FROM practice_session s
        JOIN (SELECT session_id, SUM(score>=6) AS v FROM practice_answer GROUP BY session_id) a
          ON a.session_id=s.id
        WHERE a.v<>s.correct_count) UNION ALL
SELECT 'appeal_rescored_link',
       (SELECT COUNT(*) FROM appeal ap
        JOIN interview_question iq ON iq.id=ap.source_id AND ap.source_type='interview'
        JOIN interview_report r ON r.session_id=iq.session_id
        WHERE ap.review_result='rescored' AND r.is_rescored<>1) UNION ALL
SELECT 'wq_mastered_streak',
       (SELECT COUNT(*) FROM wrong_question WHERE mastery_status='mastered' AND correct_streak<3);
