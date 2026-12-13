"""内部 REST 健康端点契约测试（04 §5.1 共享 token 口径 + §2.1 统一响应）。"""

from fastapi.testclient import TestClient

from app.config import settings
from app.main import app

client = TestClient(app)


def test_health_without_token_returns_401() -> None:
    resp = client.get("/api/internal/v1/health")
    assert resp.status_code == 401
    body = resp.json()
    assert body["code"] == 10001
    assert body["data"] is None


def test_health_with_wrong_token_returns_401() -> None:
    resp = client.get(
        "/api/internal/v1/health",
        headers={"X-Internal-Token": "wrong-token"},
    )
    assert resp.status_code == 401


def test_health_with_valid_token_returns_contract_shape() -> None:
    assert settings.internal_token, "internal_token 未从 deploy/.env 读到（检查运行目录）"
    resp = client.get(
        "/api/internal/v1/health",
        headers={"X-Internal-Token": settings.internal_token},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["code"] == 0
    assert body["message"] == "success"
    assert body["data"]["status"] == "up"
    assert body["data"]["service"] == "skillroute-agent"
