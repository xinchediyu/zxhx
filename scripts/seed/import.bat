@echo off
chcp 65001 >nul 2>&1
REM =====================================================================
REM 种子数据导入脚本（Windows 批处理）
REM 作用：TRUNCATE 45 张种子表（幂等重跑）后按 01->08 顺序导入演示数据
REM 用法：import.bat [host] [port] [user] [db]   （均可省略，默认值见下方）
REM       密码通过环境变量 MYSQL_PWD 传入；未设置时交互输入
REM 注意：需本机/开发环境可用的 MySQL 8.0 凭据；P1 表（user_memory/resume/
REM       experiment/experiment_group/eval_*/ai_assist_task）不灌数据、不清空
REM =====================================================================
setlocal enabledelayedexpansion

set HOST=%1
if "%HOST%"=="" set HOST=127.0.0.1
set PORT=%2
if "%PORT%"=="" set PORT=3306
set USER=%3
if "%USER%"=="" set USER=root
set DB=%4
if "%DB%"=="" set DB=zxhx

if "%MYSQL_PWD%"=="" (
  set /p MYSQL_PWD=请输入 %USER%@%HOST% 的 MySQL 密码：
)

set MYSQL_CMD=mysql -h%HOST% -P%PORT% -u%USER% --default-character-set=utf8mb4 %DB%
set SCRIPT_DIR=%~dp0

echo [1/3] 清空种子表（TRUNCATE 45 张）...
%MYSQL_CMD% -e "TRUNCATE TABLE sys_role; TRUNCATE TABLE sys_user; TRUNCATE TABLE sys_user_role; TRUNCATE TABLE sys_menu; TRUNCATE TABLE sys_role_menu; TRUNCATE TABLE sys_setting; TRUNCATE TABLE ai_function_config; TRUNCATE TABLE ai_prompt_version; TRUNCATE TABLE ai_score_dimension; TRUNCATE TABLE subject; TRUNCATE TABLE stage; TRUNCATE TABLE knowledge_point; TRUNCATE TABLE bilibili_video; TRUNCATE TABLE course; TRUNCATE TABLE course_knowledge_rel; TRUNCATE TABLE route; TRUNCATE TABLE route_stage; TRUNCATE TABLE question; TRUNCATE TABLE question_version; TRUNCATE TABLE question_option; TRUNCATE TABLE question_scoring_point; TRUNCATE TABLE question_knowledge_rel;"
if errorlevel 1 goto :fail
%MYSQL_CMD% -e "TRUNCATE TABLE interview_template; TRUNCATE TABLE interview_template_dimension; TRUNCATE TABLE interview_template_scope; TRUNCATE TABLE student; TRUNCATE TABLE student_route_rel; TRUNCATE TABLE course_progress; TRUNCATE TABLE practice_session; TRUNCATE TABLE practice_session_question; TRUNCATE TABLE practice_answer; TRUNCATE TABLE wrong_question; TRUNCATE TABLE interview_session; TRUNCATE TABLE interview_question; TRUNCATE TABLE interview_question_dim_score; TRUNCATE TABLE interview_message; TRUNCATE TABLE interview_report; TRUNCATE TABLE report_dimension_score; TRUNCATE TABLE report_advice; TRUNCATE TABLE report_knowledge_gap; TRUNCATE TABLE report_recommendation; TRUNCATE TABLE appeal; TRUNCATE TABLE sys_oper_log; TRUNCATE TABLE ai_call_log; TRUNCATE TABLE user_behavior_log;"
if errorlevel 1 goto :fail

echo [2/3] 导入种子数据 01-08...
for %%F in (01_system 02_content 03_questions 04_interview_template 05_student 06_practice 07_interview_session 08_appeal_logs) do (
  echo   - %%F.sql
  %MYSQL_CMD% < "%SCRIPT_DIR%%%F.sql"
  if errorlevel 1 (
    set FAILED_FILE=%%F.sql
    goto :fail
  )
)

echo [3/3] 导入完成，请执行 verify.sql 复核：
echo   %MYSQL_CMD% ^< "%SCRIPT_DIR%verify.sql"
echo 全部 ok=1 且 bad=0 即通过。
pause
exit /b 0

:fail
echo.
echo 导入失败%FAILED_FILE%（请检查凭据/库名/MySQL 版本 8.0）。已导入部分可通过重跑本脚本幂等覆盖。
pause
exit /b 1
