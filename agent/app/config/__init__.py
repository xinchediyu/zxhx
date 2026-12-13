"""配置包入口：导出 settings 单例，使 `from app.config import settings` 取到实例而非模块。"""

from app.config.settings import Settings, get_settings, settings

__all__ = ["Settings", "get_settings", "settings"]
