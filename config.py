import os
from datetime import timedelta

class Config:
    SECRET_KEY = os.environ.get("SECRET_KEY", "change-me-in-production-boiler-secret")
    SQLALCHEMY_DATABASE_URI = os.environ.get("DATABASE_URL", "sqlite:///boiler.db")
    SQLALCHEMY_TRACK_MODIFICATIONS = False
    SQLALCHEMY_ENGINE_OPTIONS = {"connect_args": {"timeout": 15}}
    PERMANENT_SESSION_LIFETIME = timedelta(days=7)

    # ESP32 API shared token (set in env on VPS & ESP32)
    ESP_API_TOKEN = os.environ.get("ESP_API_TOKEN", "esp32-secret-token-change-me")

    # Telegram Bot
    TELEGRAM_BOT_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "")
    TELEGRAM_ALLOWED_CHAT_IDS = [
        x.strip() for x in os.environ.get("TELEGRAM_ALLOWED_CHAT_IDS", "").split(",") if x.strip()
    ]

    # Default hysteresis & safety
    DEFAULT_TEMP_MIN = 5.0
    DEFAULT_TEMP_MAX = 8.0
    DEFAULT_OVERHEAT_LIMIT = 93.0
    HOURLY_RUN_MINUTES = 5
