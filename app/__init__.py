from flask import Flask
from flask_login import LoginManager
from config import Config
from .models import User, db
from .routes_api import api_bp
from .routes_auth import auth_bp
from .routes_web import web_bp
from .telegram_bot import start_telegram_bot


def create_app(config_class=Config) -> Flask:
    app = Flask(__name__)
    app.config.from_object(config_class)

    db.init_app(app)

    login_manager = LoginManager()
    login_manager.login_view = "auth.login"
    login_manager.init_app(app)

    @login_manager.user_loader
    def load_user(user_id):
        return db.session.get(User, int(user_id))

    app.register_blueprint(api_bp)
    app.register_blueprint(auth_bp)
    app.register_blueprint(web_bp)

    @app.template_filter("pretty_action")
    def pretty_action(action: str) -> str:
        parts = []
        for chunk in (action or "").split(","):
            item = chunk.strip()
            if item == "override=auto":
                parts.append("Режим: Авто")
            elif item == "override=force_on":
                parts.append("Принудительно ВКЛ")
            elif item == "override=force_off":
                parts.append("Принудительно ВЫКЛ")
            elif item.startswith("hysteresis="):
                rng = item.split("=", 1)[1].replace("..", "–")
                parts.append(f"Гистерезис: {rng} °C")
            elif item == "hourly_enabled=True":
                parts.append("Почасовой прогрев: ВКЛ")
            elif item == "hourly_enabled=False":
                parts.append("Почасовой прогрев: ВЫКЛ")
            elif item == "alerts_enabled=True":
                parts.append("Уведомления: ВКЛ")
            elif item == "alerts_enabled=False":
                parts.append("Уведомления: ВЫКЛ")
            elif item:
                parts.append(item)
        return ", ".join(parts)

    with app.app_context():
        db.create_all()
        if not User.query.filter_by(username="admin").first():
            admin = User(username="admin", is_admin=True)
            admin.set_password("admin123")
            db.session.add(admin)
            db.session.commit()

    start_telegram_bot(app)
    return app
