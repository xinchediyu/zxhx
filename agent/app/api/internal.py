"""内部 REST 端点（04 §5：/api/internal/**，仅 Compose 内网，共享 token 鉴权）。

骨架仅 health 探测（阶段 1 联调用）；X-INT-01~09 生成端点随阶段 2 各批次补充，
契约基准 = 04 §5.2/§5.4。
"""

from fastapi import APIRouter

router = APIRouter(prefix="/api/internal/v1")


@router.get("/health")
def health() -> dict:
    """健康探测：验证共享 token 链路与服务存活（非 04 业务端点）。"""
    return {
        "code": 0,
        "message": "success",
        "data": {"status": "up", "service": "skillroute-agent", "version": "0.1.0"},
    }
