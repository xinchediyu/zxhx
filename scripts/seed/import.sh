#!/usr/bin/env bash
# =====================================================================
# 种子数据导入脚本（bash 版，与 import.bat 同源同逻辑）
# 作用：TRUNCATE 45 张种子表（幂等重跑）后按 01->08 顺序导入演示数据
# 用法：bash import.sh [host] [port] [user] [db]   （均可省略，默认值与 import.bat 一致）
#       密码通过环境变量 MYSQL_PWD 传入
# 注意：P1 表（user_memory/resume/experiment/experiment_group/eval_*/ai_assist_task）
#       不灌数据、不清空
# =====================================================================
set -euo pipefail

HOST="${1:-127.0.0.1}"
PORT="${2:-3306}"
USER="${3:-root}"
DB="${4:-zxhx}"

MYSQL_BIN="/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql"

if [[ -z "${MYSQL_PWD:-}" ]]; then
  echo "错误：请设置环境变量 MYSQL_PWD 后重跑。" >&2
  exit 1
fi

mysqlq() {
  "$MYSQL_BIN" -h"$HOST" -P"$PORT" -u"$USER" --default-character-set=utf8mb4 "$@"
}

cd "$(dirname "$0")"

echo "[1/3] 清空种子表（TRUNCATE 45 张）..."
mysqlq "$DB" -e "TRUNCATE TABLE sys_role; TRUNCATE TABLE sys_user; TRUNCATE TABLE sys_user_role; TRUNCATE TABLE sys_menu; TRUNCATE TABLE sys_role_menu; TRUNCATE TABLE sys_setting; TRUNCATE TABLE ai_function_config; TRUNCATE TABLE ai_prompt_version; TRUNCATE TABLE ai_score_dimension; TRUNCATE TABLE subject; TRUNCATE TABLE stage; TRUNCATE TABLE knowledge_point; TRUNCATE TABLE bilibili_video; TRUNCATE TABLE course; TRUNCATE TABLE course_knowledge_rel; TRUNCATE TABLE route; TRUNCATE TABLE route_stage; TRUNCATE TABLE question; TRUNCATE TABLE question_version; TRUNCATE TABLE question_option; TRUNCATE TABLE question_scoring_point; TRUNCATE TABLE question_knowledge_rel;"
mysqlq "$DB" -e "TRUNCATE TABLE interview_template; TRUNCATE TABLE interview_template_dimension; TRUNCATE TABLE interview_template_scope; TRUNCATE TABLE student; TRUNCATE TABLE student_route_rel; TRUNCATE TABLE course_progress; TRUNCATE TABLE practice_session; TRUNCATE TABLE practice_session_question; TRUNCATE TABLE practice_answer; TRUNCATE TABLE wrong_question; TRUNCATE TABLE interview_session; TRUNCATE TABLE interview_question; TRUNCATE TABLE interview_question_dim_score; TRUNCATE TABLE interview_message; TRUNCATE TABLE interview_report; TRUNCATE TABLE report_dimension_score; TRUNCATE TABLE report_advice; TRUNCATE TABLE report_knowledge_gap; TRUNCATE TABLE report_recommendation; TRUNCATE TABLE appeal; TRUNCATE TABLE sys_oper_log; TRUNCATE TABLE ai_call_log; TRUNCATE TABLE user_behavior_log;"

echo "[2/3] 导入种子数据 01-08..."
for f in 01_system 02_content 03_questions 04_interview_template 05_student 06_practice 07_interview_session 08_appeal_logs; do
  echo "  - $f.sql"
  mysqlq "$DB" < "$f.sql"
done

echo "[3/3] 执行 verify.sql 三节核对..."
mysqlq "$DB" < verify.sql
echo "全部 ok=1 且 bad=0 即通过。"
