from flask import Blueprint, render_template
from flask_login import current_user
from .models import AuditLog
from .routes_api import get_or_create_config

web_bp = Blueprint("web", __name__)


@web_bp.route("/")
def index():
    cfg = get_or_create_config()
    logs = AuditLog.query.order_by(AuditLog.timestamp.desc()).limit(100).all()
    return render_template("dashboard.html", cfg=cfg, logs=logs, user=current_user)
