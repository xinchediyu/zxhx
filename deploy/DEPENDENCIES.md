# 依赖版本锁定清单（阶段 0 遗留 0.4 项 / 02 §2.3）

> 生成时间：2026-12-13（阶段 1 工程骨架）。
> 口径：大版本按 02 §2.1 定案锁定；小版本为开发启动时实际锁定值，**以本清单与锁文件为唯一准绳**，
> 升级小版本须同步更新本文件。Python 精确依赖以 `agent/uv.lock` 为准（容器 `uv sync --frozen` 复现，D22）；
> 前端精确依赖以 `web/package-lock.json` 为准。

## 1. 主服务 server/skillroute-server/（Java 17 + Spring Boot 3）

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | **17**（LTS，本机 17+35） | 02 定案大版本 |
| Maven | 3.9.12 | 构建工具 |
| Spring Boot | **3.3.5** | 主框架（Spring Framework 6.1.14 / Spring Security 6.3.4） |
| MyBatis-Plus | 3.5.9 + mybatis-plus-jsqlparser 3.5.9 | 分页插件自 3.5.9 起独立模块 |
| Flyway | 10.10.0（core + mysql） | 结构迁移 V1__init_schema.sql |
| mysql-connector-j | 8.3.0 | JDBC 驱动 |
| Knife4j | 4.5.0（knife4j-openapi3-jakarta-spring-boot-starter） | 接口文档 /doc.html |
| jjwt | 0.12.6 | 双端独立 JWT 签发/验签 |
| Apache POI | 5.2.5（poi-ooxml） | Excel 导入导出（批 2 B-B2-05~07，表头按列名识别） |
| aliyun-sdk-oss | 3.17.4 | 阿里云 OSS 文件存储（B 站封面转存 / 通用上传，2026-12-27） |

## 2. 智能体服务 agent/（Python 3.12 + FastAPI，锁文件 = agent/uv.lock）

| 组件 | 版本 | 说明 |
|---|---|---|
| Python | **3.12**（.python-version 钉） | 02 定案大版本，uv 自动安装 |
| uv | 0.11.7 | 包管理（D22） |
| fastapi | 0.168.0 | 内部 REST 承载 |
| uvicorn | 0.56.0 | ASGI 运行 |
| langchain / langgraph | 1.6.0 / 1.3.3 | 智能体编排（阶段 2 启用） |
| pymilvus / langchain-milvus | 3.0.4 / 0.4.0 | Milvus 集成（阶段 2 启用） |
| openai | 3.68.0 | 通义千问 OpenAI 兼容接入 |
| pydantic-settings | 2.16.4 | .env 配置加载 |
| pytest / httpx | 9.2.0 / 0.29.0 | 测试（02 测试选型） |

## 3. 前端 web/（Vue 3 + Vite，锁文件 = web/package-lock.json）

| 组件 | 版本 | 说明 |
|---|---|---|
| Node.js | 24.22.1（本机） | 运行环境 |
| npm | 11.19.1 | 包管理 |
| vue | 3.5.47 | 框架（组合式 API） |
| vite | 5.4.21 | 构建（@vitejs/plugin-vue 5.2.4） |
| element-plus | 2.14.9 | UI 库（双端共用） |
| pinia / vue-router | 2.3.1 / 4.6.5 | 状态 / 路由（hash 模式） |
| axios | 1.22.0 | 双实例（student/admin 会话分离） |
| echarts | 5.6.0 | 图表（报告/看板，阶段 2 启用） |

## 4. 中间件（<your_vm_ip>，连接信息见会话记忆 middleware-connections）

| 中间件 | 版本 | 说明 |
|---|---|---|
| MySQL | 8.0（deploy/docker-compose.yml 镜像 mysql:8） | 存储时区固定 UTC（D21） |
| Redis | 7（镜像 redis） | 会话/频控/配额/幂等/缓存 |
| Milvus | 独立部署（版本以服务器容器为准） | Standalone，阶段 2 RAG 启用 |

## 5. 容器镜像（deploy，阶段 1 收尾 Dockerfile / Compose 落地）

| 用途 | 镜像 | 说明 |
|---|---|---|
| server 构建 | `maven:3.9-eclipse-temurin-17` | Maven 多阶段打 jar（02 D13） |
| server 运行 | `eclipse-temurin:17-jre` | JRE 17 运行时，无 curl（healthcheck 走 bash /dev/tcp） |
| agent 基础 | `python:3.12-slim` + `ghcr.io/astral-sh/uv:0.11.7` | uv 固定 0.11.7，`uv sync --frozen`（D22） |
| web 构建 | `node:24` | npm ci + vite build（锁文件 web/package-lock.json） |
| web 运行 | `nginx:1.27-alpine` | 统一入口：静态托管 + /api、SSE 反代（deploy/nginx/default.conf 经 configs 挂载） |
| Milvus（profile，默认不启） | `milvusdb/milvus:${MILVUS_IMAGE_TAG:-v2.5}` | 现场已独立部署；阶段 4 与现场版本对齐后锁 tag |

## 6. 已知环境注记

- 本机 npm 缓存已从 `D:\Program Files\NodeJs\node_cache`（无写权限）迁至 `%LOCALAPPDATA%\npm-cache`；
- uv 下载 Python 3.12 需 `UV_NATIVE_TLS=1`（本机网络对 uv 默认 TLS 后端证书校验失败）；
- QWEN_API_KEY / JWT_SECRET / INTERNAL_TOKEN 等密钥只存 `deploy/.env`（不入仓）。
