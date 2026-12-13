#!/usr/bin/env bash
# ============================================================
# SkillRoute dev fallback (02 D13: start.sh, no Docker needed)
# Starts server / agent / web as background processes with logs in deploy/logs/
# Middleware (MySQL/Redis/Milvus) stays remote @192.168.100.128
# Usage: bash deploy/start.sh   (stop: deploy/stop.sh or kill pids below)
# ============================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOG_DIR="$ROOT/deploy/logs"
mkdir -p "$LOG_DIR"

# ---- 1. prerequisite checks ----
for cmd in java mvn node uv; do
    command -v "$cmd" >/dev/null 2>&1 || { echo "[ERROR] $cmd not found in PATH"; exit 1; }
done
[ -f "$ROOT/deploy/.env" ] || { echo "[ERROR] deploy/.env missing - cp deploy/.env.example deploy/.env first"; exit 1; }

# ---- 2. port occupancy pre-check (warn only) ----
for port in 8080 8000 5173; do
    if command -v ss >/dev/null 2>&1; then
        ss -ltn 2>/dev/null | grep -q ":$port " && echo "[WARN] port $port already in use"
    fi
done

# ---- 3. launch 3 services (background, logs in deploy/logs/) ----
# server: Spring Boot @8080 (loads deploy/.env via DotEnvEnvironmentPostProcessor)
(cd "$ROOT/server" && mvn spring-boot:run) >"$LOG_DIR/server.log" 2>&1 &
echo "server pid=$! log=$LOG_DIR/server.log"

# agent: uvicorn @8000 (UV_NATIVE_TLS=1: known local uv TLS issue)
(cd "$ROOT/agent" && UV_NATIVE_TLS=1 uv run uvicorn app.main:app --host 127.0.0.1 --port 8000) \
    >"$LOG_DIR/agent.log" 2>&1 &
echo "agent pid=$! log=$LOG_DIR/agent.log"

# web: vite dev @5173 (proxies /api to localhost:8080)
(cd "$ROOT/web" && npm run dev) >"$LOG_DIR/web.log" 2>&1 &
echo "web pid=$! log=$LOG_DIR/web.log"

echo "[OK] launched: server:8080 / agent:8000 / web:5173"
echo "     middleware: MySQL 3307 / Redis 6379 / Milvus 19530 @192.168.100.128"
echo "     stop: pkill -f 'spring-boot:run'; pkill -f 'uvicorn app.main'; pkill -f vite"
