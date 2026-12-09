import threading
import time
from datetime import timedelta, timezone
import telebot
from telebot.types import InlineKeyboardButton, InlineKeyboardMarkup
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


def _format_status(cfg, note: str = "") -> str:
    online = _is_esp_online(cfg)
    conn = "🟢 ESP32 онлайн" if online else "🔴 ESP32 ОФФЛАЙН"
    if cfg.last_seen:
        ls = cfg.last_seen.replace(tzinfo=timezone.utc) if cfg.last_seen.tzinfo is None else cfg.last_seen
        msk = ls + timedelta(hours=3)
        last_seen = msk.strftime("%d.%m %H:%M:%S")
    else:
        last_seen = "сигнала не было"
    temp = f"{cfg.last_temp:.1f} °C" if cfg.last_temp is not None else "--"
    state = "🔥 ВКЛЮЧЁН" if cfg.boiler_on else "❄️ ВЫКЛЮЧЕН"
    reasons = {
        "hysteresis": "Гистерезис",
        "hourly_5m": "Почасовой прогрев",
        "manual_on": "Принудительно ВКЛ",
        "manual_off": "Принудительно ВЫКЛ",
        "overheat": "Перегрев!",
    }
    modes = {"auto": "Авто", "force_on": "Ручной ВКЛ", "force_off": "Ручной ВЫКЛ"}
    hourly = "ВКЛ" if cfg.hourly_enabled else "ВЫКЛ"
    alerts = "ВКЛ" if cfg.alerts_enabled else "ВЫКЛ"

    text = (
        f"<b>Газовый котёл ESP32</b>\n"
        f"{conn} ({last_seen})\n\n"
        f"🌡 Температура: <b>{temp}</b>\n"
        f"⚙️ Котёл: <b>{state}</b>\n"
        f"📌 Причина: <b>{reasons.get(cfg.active_reason, cfg.active_reason)}</b>\n"
        f"🎛 Режим: <b>{modes.get(cfg.manual_override, cfg.manual_override)}</b>\n"
        f"🎯 Гистерезис: <b>{cfg.temp_min:.1f} – {cfg.temp_max:.1f} °C</b> (перегрев ≥ {cfg.overheat_limit:.0f} °C)\n"
        f"⏱ Почасовой (5 мин/ч): <b>{hourly}</b>\n"
        f"🔔 Уведомления: <b>{alerts}</b>\n"
        f"👤 Изменил: <code>{cfg.updated_by}</code>"
    )
    if note:
        text += f"\n\n<i>{note}</i>"
    return text


def _build_keyboard(cfg) -> InlineKeyboardMarkup:
    kb = InlineKeyboardMarkup()
    m = cfg.manual_override
    kb.row(
        InlineKeyboardButton(f"{'✅ ' if m == 'auto' else ''}Авто", callback_data="mode:auto"),
        InlineKeyboardButton(f"{'✅ ' if m == 'force_on' else ''}Вкл", callback_data="mode:force_on"),
        InlineKeyboardButton(f"{'✅ ' if m == 'force_off' else ''}Выкл", callback_data="mode:force_off"),
    )
    kb.row(
        InlineKeyboardButton(f"Мин − ({cfg.temp_min:.1f})", callback_data="hyst:min:-0.5"),
        InlineKeyboardButton("Мин +", callback_data="hyst:min:0.5"),
        InlineKeyboardButton(f"Макс − ({cfg.temp_max:.1f})", callback_data="hyst:max:-0.5"),
        InlineKeyboardButton("Макс +", callback_data="hyst:max:0.5"),
    )
    kb.row(
        InlineKeyboardButton(f"Почасовой: {'ВКЛ' if cfg.hourly_enabled else 'ВЫКЛ'}", callback_data="toggle:hourly"),
        InlineKeyboardButton(f"Уведомления: {'ВКЛ' if cfg.alerts_enabled else 'ВЫКЛ'}", callback_data="toggle:alerts"),
    )
    kb.row(InlineKeyboardButton("🔄 Обновить", callback_data="refresh"))
    return kb


def start_telegram_bot(app) -> None:
    token = app.config.get("TELEGRAM_BOT_TOKEN")
    if not token:
        return

    bot = telebot.TeleBot(token, parse_mode="HTML")

    def get_auth_user(chat_id):
        sess = db.session.get(TelegramSession, str(chat_id))
        return sess.username if sess else None

    def edit_panel(chat_id, msg_id, note: str = ""):
        with app.app_context():
            db.session.expire_all()
            cfg = get_or_create_config()
            try:
                bot.edit_message_text(
                    _format_status(cfg, note),
                    chat_id=chat_id,
                    message_id=msg_id,
                    reply_markup=_build_keyboard(cfg),
                )
            except Exception:
                pass

    def wait_and_update_panel(chat_id, msg_id, prev_seen):
        with app.app_context():
            cfg = get_or_create_config()
            if not _is_esp_online(cfg):
                edit_panel(chat_id, msg_id, "⚠️ Сохранено, но ESP32 оффлайн (применится при связи)")
                return

        deadline = time.time() + 7.0
        while time.time() < deadline:
            time.sleep(1.0)
            with app.app_context():
                db.session.expire_all()
                cfg = get_or_create_config()
                if cfg.last_seen and cfg.last_seen != prev_seen:
                    edit_panel(chat_id, msg_id, "✅ Контроллер подтвердил обновление")
                    return
        edit_panel(chat_id, msg_id, "⏳ Сохранено, контроллер ещё не ответил")

    @bot.message_handler(commands=["start", "status", "menu"])
    def cmd_panel(msg):
        with app.app_context():
            cfg = get_or_create_config()
            bot.send_message(msg.chat.id, _format_status(cfg), reply_markup=_build_keyboard(cfg))

    @bot.message_handler(commands=["help"])
    def cmd_help(msg):
        bot.reply_to(
            msg,
            "<b>Команды:</b>\n"
            "/status — панель управления с кнопками\n"
            "/login &lt;логин&gt; &lt;пароль&gt; — вход для управления\n"
            "/logout — выход\n"
            "/set 5 8 — задать гистерезис вручную",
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
            cfg = get_or_create_config()
            bot.send_message(msg.chat.id, _format_status(cfg, f"✅ Авторизован как {username}"), reply_markup=_build_keyboard(cfg))

    @bot.message_handler(commands=["logout"])
    def cmd_logout(msg):
        with app.app_context():
            sess = db.session.get(TelegramSession, str(msg.chat.id))
            if sess:
                db.session.delete(sess)
                db.session.commit()
        bot.reply_to(msg, "Вы вышли из аккаунта.")

    @bot.message_handler(commands=["set"])
    def cmd_set(msg):
        with app.app_context():
            actor = get_auth_user(msg.chat.id)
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
            sent = bot.send_message(msg.chat.id, _format_status(cfg, "⏳ Жду подтверждения ESP32..."), reply_markup=_build_keyboard(cfg))
        threading.Thread(target=wait_and_update_panel, args=(msg.chat.id, sent.message_id, prev_seen), daemon=True).start()

    @bot.callback_query_handler(func=lambda c: True)
    def on_callback(call):
        chat_id = call.message.chat.id
        msg_id = call.message.message_id
        data = call.data

        if data == "refresh":
            bot.answer_callback_query(call.id, "Обновлено")
            edit_panel(chat_id, msg_id)
            return

        with app.app_context():
            actor = get_auth_user(chat_id)
            if not actor:
                bot.answer_callback_query(call.id, "🔒 Сначала войдите: /login логин пароль", show_alert=True)
                return

            cfg = get_or_create_config()
            prev_seen = cfg.last_seen
            wait_esp = True

            if data.startswith("mode:"):
                mode = data.split(":", 1)[1]
                cfg.manual_override = mode
                cfg.pending_actor = actor
                cfg.pending_source = "telegram"
                cfg.pending_action = f"override={mode}"
            elif data.startswith("hyst:"):
                _, which, delta_s = data.split(":")
                delta = float(delta_s)
                t_min = cfg.temp_min + (delta if which == "min" else 0.0)
                t_max = cfg.temp_max + (delta if which == "max" else 0.0)
                t_min = round(t_min, 1)
                t_max = round(t_max, 1)
                if t_min >= t_max or t_min < 1.0 or t_max > 85.0:
                    bot.answer_callback_query(call.id, "Недопустимый диапазон (1 <= мин < макс <= 85)")
                    return
                cfg.temp_min = t_min
                cfg.temp_max = t_max
                cfg.pending_actor = actor
                cfg.pending_source = "telegram"
                cfg.pending_action = f"hysteresis={t_min}..{t_max}"
            elif data == "toggle:hourly":
                cfg.hourly_enabled = not cfg.hourly_enabled
                cfg.pending_actor = actor
                cfg.pending_source = "telegram"
                cfg.pending_action = f"hourly_enabled={cfg.hourly_enabled}"
            elif data == "toggle:alerts":
                cfg.alerts_enabled = not cfg.alerts_enabled
                db.session.add(AuditLog(actor=actor, source="telegram", action=f"alerts_enabled={cfg.alerts_enabled}"))
                wait_esp = False

            cfg.updated_by = f"tg:{actor}"
            db.session.commit()

        bot.answer_callback_query(call.id, "Принято")
        if wait_esp:
            edit_panel(chat_id, msg_id, "⏳ Жду подтверждения ESP32...")
            threading.Thread(target=wait_and_update_panel, args=(chat_id, msg_id, prev_seen), daemon=True).start()
        else:
            edit_panel(chat_id, msg_id)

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
