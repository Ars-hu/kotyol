from datetime import datetime, timezone
from flask_sqlalchemy import SQLAlchemy
from flask_login import UserMixin
from werkzeug.security import generate_password_hash, check_password_hash

db = SQLAlchemy()


def utcnow():
    return datetime.now(timezone.utc)


class User(UserMixin, db.Model):
    __tablename__ = "users"

    id = db.Column(db.Integer, primary_key=True)
    username = db.Column(db.String(64), unique=True, nullable=False, index=True)
    password_hash = db.Column(db.String(256), nullable=False)
    is_admin = db.Column(db.Boolean, default=False, nullable=False)
    created_at = db.Column(db.DateTime, default=utcnow, nullable=False)

    def set_password(self, password: str) -> None:
        self.password_hash = generate_password_hash(password)

    def check_password(self, password: str) -> bool:
        return check_password_hash(self.password_hash, password)


class BoilerConfig(db.Model):
    """Singleton configuration row synced with ESP32."""
    __tablename__ = "boiler_config"

    id = db.Column(db.Integer, primary_key=True)
    # Hysteresis bounds (default 5.0 - 8.0 C)
    temp_min = db.Column(db.Float, default=5.0, nullable=False)
    temp_max = db.Column(db.Float, default=8.0, nullable=False)
    overheat_limit = db.Column(db.Float, default=93.0, nullable=False)

    # Hourly 5-min forced run
    hourly_enabled = db.Column(db.Boolean, default=True, nullable=False)
    hourly_minutes = db.Column(db.Integer, default=5, nullable=False)
    alerts_enabled = db.Column(db.Boolean, default=True, nullable=False)

    # Direct user override: "auto" | "force_on" | "force_off"
    manual_override = db.Column(db.String(16), default="auto", nullable=False)

    # Live ESP32 reported state
    last_temp = db.Column(db.Float, nullable=True)
    boiler_on = db.Column(db.Boolean, default=False, nullable=False)
    overheat_active = db.Column(db.Boolean, default=False, nullable=False)
    hourly_active = db.Column(db.Boolean, default=False, nullable=False)
    active_reason = db.Column(db.String(32), default="unknown", nullable=False)
    last_seen = db.Column(db.DateTime, nullable=True)
    updated_at = db.Column(db.DateTime, default=utcnow, onupdate=utcnow, nullable=False)
    updated_by = db.Column(db.String(64), default="system", nullable=False)

    # Pending action logged only after ESP32 syncs
    pending_action = db.Column(db.String(128), nullable=True)
    pending_actor = db.Column(db.String(64), nullable=True)
    pending_source = db.Column(db.String(16), nullable=True)


class Telemetry(db.Model):
    __tablename__ = "telemetry"

    id = db.Column(db.Integer, primary_key=True)
    timestamp = db.Column(db.DateTime, default=utcnow, nullable=False, index=True)
    temperature = db.Column(db.Float, nullable=False)
    boiler_on = db.Column(db.Boolean, nullable=False)
    overheat_active = db.Column(db.Boolean, default=False, nullable=False)
    hourly_active = db.Column(db.Boolean, default=False, nullable=False)
    reason = db.Column(db.String(32), nullable=False)


class AuditLog(db.Model):
    __tablename__ = "audit_logs"

    id = db.Column(db.Integer, primary_key=True)
    timestamp = db.Column(db.DateTime, default=utcnow, nullable=False, index=True)
    actor = db.Column(db.String(64), nullable=False)
    source = db.Column(db.String(16), nullable=False)  # web | telegram | system
    action = db.Column(db.String(128), nullable=False)


class TelegramSession(db.Model):
    __tablename__ = "telegram_sessions"

    chat_id = db.Column(db.String(64), primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    username = db.Column(db.String(64), nullable=False)
    created_at = db.Column(db.DateTime, default=utcnow, nullable=False)
