"""FastAPI 应用入口（02 第 12 项：内部 REST 承载 + 异步流式）。"""

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.api.internal import router as internal_router
from app.config import settings


def create_app() -> FastAPI:
    app = FastAPI(
        title="智学航线智能体服务",
        description="SkillRoute AI 智能体服务（X1）：内部 REST 仅 Compose 内网暴露（04 §5）",
        version="0.1.0",
        docs_url=None,       # 内部服务不对外暴露文档（部署面最小化，R9）
        redoc_url=None,
        openapi_url=None,
    )

    @app.middleware("http")
    async def internal_token_guard(request: Request, call_next):
        """共享 token 鉴权（04 §5.1）：/api/internal/** 缺失或不匹配 → 401。"""
        if request.url.path.startswith("/api/internal/"):
            token = request.headers.get("X-Internal-Token")
            if not token or token != settings.internal_token:
                return JSONResponse(
                    status_code=401,
                    content={"code": 10001, "message": "未授权：内部共享 token 缺失或不匹配", "data": None},
                )
        return await call_next(request)

    app.include_router(internal_router)
    return app


app = create_app()
