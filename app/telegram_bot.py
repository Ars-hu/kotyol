import threading
import time
from datetime import timedelta, timezone
import telebot
from .alerts import check_offline_alert
from .models import AuditLog, TelegramSession, User, db, utcnow
from .routes_api import get_or_create_config


def _is_esp_online(cfg) -> bool:
    if not cfg.last_seen:
        return False
    last_seen = cfg.last_seen
    if last_seen.tzinfo is None:
        last_seen = last_seen.replace(tzinfo=timezone.utc)
    return (utcnow() - last_seen) < timedelta(seconds=30)


def _format_status(cfg) -> str:
    online = _is_esp_online(cfg)
    conn = "🟢 ESP32 онлайн" if online else "🔴 ESP32 ОФФЛАЙН"
    last_seen = cfg.last_seen.strftime("%d.%m %H:%M:%S UTC") if cfg.last_seen else "сигнала не было"
    temp = f"{cfg.last_temp:.1f} °C" if cfg.last_temp is not None else "--"
    state = "🔥 ВКЛЮЧЁН" if cfg.boiler_on else "❄️ ВЫКЛЮЧЕН"
    hourly = "ВКЛ" if cfg.hourly_enabled else "ВЫКЛ"
    alerts = "ВКЛ" if cfg.alerts_enabled else "ВЫКЛ"
    return (
        f"{conn} ({last_seen})\n"
        f"Температура: <b>{temp}</b>\n"
        f"Котёл: <b>{state}</b>\n"
        f"Причина: <code>{cfg.active_reason}</code>\n"
        f"Режим: <code>{cfg.manual_override}</code>\n"
        f"Гистерезис: <b>{cfg.temp_min}–{cfg.temp_max} °C</b> (перегрев ≥ {cfg.overheat_limit} °C)\n"
        f"Почасовой (5 мин/ч): <b>{hourly}</b>\n"
        f"Уведомления: <b>{alerts}</b>\n"
        f"Изменил: <code>{cfg.updated_by}</code>"
    )


def start_telegram_bot(app) -> None:
    token = app.config.get("TELEGRAM_BOT_TOKEN")
    if not token:
        return

    bot = telebot.TeleBot(token, parse_mode="HTML")

    def get_auth_user(msg):
        sess = db.session.get(TelegramSession, str(msg.chat.id))
        return sess.username if sess else None

    def wait_esp_confirm(msg, prev_seen):
        with app.app_context():
            cfg = get_or_create_config()
            if not _is_esp_online(cfg):
                bot.send_message(
                    msg.chat.id,
                    "⚠️ Команда сохранена на сервере, но <b>ESP32 сейчас ОФФЛАЙН</b>.\n"
                    "Применится автоматически при выходе контроллера на связь.",
                )
                return

        deadline = time.time() + 7.0
        while time.time() < deadline:
            time.sleep(1.0)
            with app.app_context():
                db.session.expire_all()
                cfg = get_or_create_config()
                if cfg.last_seen and cfg.last_seen != prev_seen:
                    state = "🔥 ВКЛЮЧЁН" if cfg.boiler_on else "❄️ ВЫКЛЮЧЕН"
                    bot.send_message(
                        msg.chat.id,
                        f"✅ Контроллер подтвердил: котёл <b>{state}</b> (<code>{cfg.active_reason}</code>)",
                    )
                    return

        bot.send_message(
            msg.chat.id,
            "⏳ Команда сохранена, но контроллер не прислал подтверждение за 7 сек.",
        )

    @bot.message_handler(commands=["start", "help"])
    def cmd_help(msg):
        bot.reply_to(
            msg,
            "<b>Газовый котёл ESP32</b>\n"
            "/status — полное состояние и статус ESP32 (доступно всем)\n"
            "/login &lt;логин&gt; &lt;пароль&gt; — вход для управления\n"
            "/logout — выход\n\n"
            "<b>Управление (после /login):</b>\n"
            "/on — принудительно включить\n"
            "/off — принудительно выключить\n"
            "/auto — авто-режим\n"
            "/set 5 8 — задать гистерезис\n"
            "/hourly on|off — почасовой прогрев (5 мин/ч)\n"
            "/alerts on|off — уведомления об авариях и порогах",
        )

    @bot.message_handler(commands=["login"])
    def cmd_login(msg):
        parts = msg.text.split()
        if len(parts) != 3:
            bot.reply_to(msg, "Формат: <code>/login admin пароль</code>")
            return
        username, password = parts[1], parts[2]
        with app.app_context():
            user = User.query.filter_by(username=username).first()
            if not user or not user.check_password(password):
                bot.reply_to(msg, "❌ Неверный логин или пароль.")
                return
            sess = db.session.get(TelegramSession, str(msg.chat.id))
            if not sess:
                sess = TelegramSession(chat_id=str(msg.chat.id), user_id=user.id, username=user.username)
                db.session.add(sess)
            else:
                sess.user_id = user.id
                sess.username = user.username
            db.session.commit()
        bot.reply_to(msg, f"✅ Авторизован как <b>{username}</b>. Теперь доступно управление.")

    @bot.message_handler(commands=["logout"])
    def cmd_logout(msg):
        with app.app_context():
            sess = db.session.get(TelegramSession, str(msg.chat.id))
            if sess:
                db.session.delete(sess)
                db.session.commit()
        bot.reply_to(msg, "Вы вышли из аккаунта.")

    @bot.message_handler(commands=["status"])
    def cmd_status(msg):
        with app.app_context():
            cfg = get_or_create_config()
            bot.reply_to(msg, _format_status(cfg))

    @bot.message_handler(commands=["on", "off", "auto"])
    def cmd_mode(msg):
        with app.app_context():
            actor = get_auth_user(msg)
            if not actor:
                bot.reply_to(msg, "🔒 Сначала авторизуйтесь: <code>/login логин пароль</code>")
                return
            mapping = {"/on": "force_on", "/off": "force_off", "/auto": "auto"}
            mode = mapping[msg.text.split()[0].split("@")[0]]
            cfg = get_or_create_config()
            prev_seen = cfg.last_seen
            cfg.manual_override = mode
            cfg.updated_by = f"tg:{actor}"
            cfg.pending_actor = actor
            cfg.pending_source = "telegram"
            cfg.pending_action = f"override={mode}"
            db.session.commit()
        bot.reply_to(msg, f"Отправлена команда <code>{mode}</code>, жду подтверждения от ESP32...")
        wait_esp_confirm(msg, prev_seen)

    @bot.message_handler(commands=["set"])
    def cmd_set(msg):
        with app.app_context():
            actor = get_auth_user(msg)
            if not actor:
                bot.reply_to(msg, "🔒 Сначала авторизуйтесь: <code>/login логин пароль</code>")
                return
            parts = msg.text.split()
            if len(parts) != 3:
                bot.reply_to(msg, "Формат: <code>/set 5 8</code>")
                return
            try:
                t_min, t_max = float(parts[1]), float(parts[2])
                if t_min >= t_max or t_min < 1.0 or t_max > 85.0:
                    raise ValueError
            except ValueError:
                bot.reply_to(msg, "Некорректный диапазон (1 <= min < max <= 85).")
                return
            cfg = get_or_create_config()
            prev_seen = cfg.last_seen
            cfg.temp_min = t_min
            cfg.temp_max = t_max
            cfg.updated_by = f"tg:{actor}"
            cfg.pending_actor = actor
            cfg.pending_source = "telegram"
            cfg.pending_action = f"hysteresis={t_min}..{t_max}"
            db.session.commit()
        bot.reply_to(msg, f"Гистерезис обновлён: <b>{t_min}–{t_max} °C</b>, жду подтверждения...")
        wait_esp_confirm(msg, prev_seen)

    @bot.message_handler(commands=["hourly"])
    def cmd_hourly(msg):
        with app.app_context():
            actor = get_auth_user(msg)
            if not actor:
                bot.reply_to(msg, "🔒 Сначала авторизуйтесь: <code>/login логин пароль</code>")
                return
            parts = msg.text.split()
            if len(parts) != 2 or parts[1].lower() not in ("on", "off"):
                bot.reply_to(msg, "Формат: <code>/hourly on</code> или <code>/hourly off</code>")
                return
            enabled = parts[1].lower() == "on"
            cfg = get_or_create_config()
            prev_seen = cfg.last_seen
            cfg.hourly_enabled = enabled
            cfg.updated_by = f"tg:{actor}"
            cfg.pending_actor = actor
            cfg.pending_source = "telegram"
            cfg.pending_action = f"hourly_enabled={enabled}"
            db.session.commit()
        bot.reply_to(msg, f"Почасовой прогрев: <b>{'ВКЛ' if enabled else 'ВЫКЛ'}</b>, жду подтверждения...")
        wait_esp_confirm(msg, prev_seen)

    @bot.message_handler(commands=["alerts"])
    def cmd_alerts(msg):
        with app.app_context():
            actor = get_auth_user(msg)
            if not actor:
                bot.reply_to(msg, "🔒 Сначала авторизуйтесь: <code>/login логин пароль</code>")
                return
            parts = msg.text.split()
            if len(parts) != 2 or parts[1].lower() not in ("on", "off"):
                bot.reply_to(msg, "Формат: <code>/alerts on</code> или <code>/alerts off</code>")
                return
            enabled = parts[1].lower() == "on"
            cfg = get_or_create_config()
            cfg.alerts_enabled = enabled
            cfg.updated_by = f"tg:{actor}"
            db.session.add(AuditLog(actor=actor, source="telegram", action=f"alerts_enabled={enabled}"))
            db.session.commit()
        bot.reply_to(msg, f"Уведомления в Telegram: <b>{'ВКЛ' if enabled else 'ВЫКЛ'}</b>")

    def offline_watcher():
        while True:
            time.sleep(60)
            try:
                with app.app_context():
                    cfg = get_or_create_config()
                    check_offline_alert(app, cfg)
            except Exception:
                pass

    threading.Thread(target=offline_watcher, daemon=True).start()
    t = threading.Thread(target=bot.infinity_polling, kwargs={"skip_pending": True}, daemon=True)
    t.start()
