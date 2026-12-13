"""配置（02 §5 要点 7：密钥走环境变量；.env 分层加载，与 deploy/.env 同源）。"""

from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """环境变量：agent/.env（本地覆盖）→ deploy/.env（同源兜底，D15 共享 token）。"""

    model_config = SettingsConfigDict(
        env_file=(".env", "../deploy/.env"),
        env_file_encoding="utf-8",
        extra="ignore",
    )

    # 内部 REST 共享 token（X-Internal-Token）
    internal_token: str = ""

    # 通义千问（OpenAI 兼容接入，02 §2.1）
    qwen_api_key: str = ""
    qwen_base_url: str = "https://dashscope.aliyuncs.com/compatible-mode/v1"
    qwen_model: str = "qwen-plus"

    # Milvus（02 2026-12-11 改定）
    milvus_uri: str = "http://192.168.100.128:19530"


@lru_cache
def get_settings() -> Settings:
    return Settings()


settings = get_settings()
