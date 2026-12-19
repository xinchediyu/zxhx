@echo off
rem ============================================================
rem SkillRoute dev fallback (02 D13: start.bat, no Docker needed)
rem Starts server / agent / web in 3 separate windows.
rem Middleware (MySQL/Redis/Milvus) stays remote @192.168.100.128
rem Usage: double-click, or run from any directory
rem ============================================================
setlocal
set "ROOT=%~dp0.."
rem uv TLS workaround (known local issue): set once here, child windows inherit it
set UV_NATIVE_TLS=1

rem ---- 1. prerequisite checks ----
where java  >nul 2>nul || (echo [ERROR] java not found in PATH & pause & exit /b 1)
where mvn  >nul 2>nul || (echo [ERROR] mvn not found in PATH & pause & exit /b 1)
where node >nul 2>nul || (echo [ERROR] node not found in PATH & pause & exit /b 1)
where uv   >nul 2>nul || (echo [ERROR] uv not found in PATH & pause & exit /b 1)

if not exist "%ROOT%\deploy\.env" (
    echo [ERROR] deploy\.env missing - copy deploy\.env.example to deploy\.env first
    pause & exit /b 1
)

rem ---- 2. port occupancy pre-check (warn only, do not kill) ----
netstat -ano | findstr /c:":8080 " | findstr "LISTENING" >nul && echo [WARN] port 8080 already in use
netstat -ano | findstr /c:":8000 " | findstr "LISTENING" >nul && echo [WARN] port 8000 already in use
netstat -ano | findstr /c:":5173 " | findstr "LISTENING" >nul && echo [WARN] port 5173 already in use

rem ---- 3. launch 3 services (each in its own window; Ctrl+C in window stops it) ----
rem NOTE: no nested quotes in cmd /k string (path has no spaces: d:\SkillRouteAI)
rem server: Spring Boot @8080 (loads deploy/.env via DotEnvEnvironmentPostProcessor)
start "zxhx-server" cmd /k "cd /d %ROOT%\server && mvn install -DskipTests -q && cd /d %ROOT%\server\skillroute-server && mvn spring-boot:run"

rem agent: uvicorn @8000 (UV_NATIVE_TLS=1 inherited from top of this script)
start "zxhx-agent" cmd /k "cd /d %ROOT%\agent && uv run uvicorn app.main:app --host 127.0.0.1 --port 8000"

rem web: vite dev @5173 (proxies /api to localhost:8080)
start "zxhx-web" cmd /k "cd /d %ROOT%\web && npm run dev"

echo.
echo [OK] 3 windows launched: server:8080 / agent:8000 / web:5173
echo      Middleware: MySQL 3307 / Redis 6379 / Milvus 19530 @192.168.100.128
echo      Verify: curl http://127.0.0.1:8080/doc.html  ^(server^)
echo               curl -H "X-Internal-Token: ^<token from deploy/.env^>" http://127.0.0.1:8000/api/internal/v1/health  ^(agent^)
echo               curl http://127.0.0.1:5173/  ^(web^)
ping -n 9 127.0.0.1 >nul
exit /b 0
