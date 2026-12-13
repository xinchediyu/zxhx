# 智能体服务镜像（02 D22：uv sync --frozen 按锁文件精准锁定依赖）
# 构建上下文 = agent/（deploy/docker-compose.yml 中 context: ../agent）
# 依赖锁定见 deploy/DEPENDENCIES.md §2（Python 3.12 / uv 0.11.7 / uv.lock）

FROM python:3.12-slim
ENV TZ=Asia/Shanghai \
    UV_LINK_MODE=copy
# uv 固定 0.11.7（与本机/DEPENDENCIES 同版；官方推荐的 uv 官方镜像 COPY 方式）
COPY --from=ghcr.io/astral-sh/uv:0.11.7 /uv /usr/local/bin/uv

WORKDIR /app
COPY pyproject.toml uv.lock .python-version ./
COPY app ./app
# 按 uv.lock 精准安装（--no-dev：容器不装 pytest/httpx 开发组）
RUN uv sync --frozen --no-dev

EXPOSE 8000
# --no-sync：运行时不再触碰已冻结的依赖环境
CMD ["uv", "run", "--no-sync", "uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
