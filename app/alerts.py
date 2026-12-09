import time
from datetime import timedelta, timezone
import telebot
from .models import TelegramSession, utcnow

# Cooldown (seconds) per alert key to prevent spam on 5s syncs
_ALERT_COOLDOWN_SEC = 900  # 15 minutes
_last_sent: dict[str, float] = {}


def _can_send(key: str) -> bool:
    now = time.time()
    prev = _last_sent.get(key, 0.0)
    if now - prev >= _ALERT_COOLDOWN_SEC:
        _last_sent[key] = now
        return True
    return False


def send_telegram_alert(app, text: str) -> None:
    token = app.config.get("TELEGRAM_BOT_TOKEN")
    if not token:
        return

    chat_ids = set(app.config.get("TELEGRAM_ALLOWED_CHAT_IDS") or [])
    for sess in TelegramSession.query.all():
        chat_ids.add(str(sess.chat_id))

    if not chat_ids:
        return

    bot = telebot.TeleBot(token, parse_mode="HTML")
    for cid in chat_ids:
        try:
            bot.send_message(cid, text)
        except Exception:
            pass


def check_and_send_alerts(app, cfg) -> None:
    if not cfg.alerts_enabled:
        return
    temp = cfg.last_temp
    if temp is None:
        return

    # 1. Overheat emergency
    if cfg.overheat_active or temp >= cfg.overheat_limit:
        if _can_send("overheat"):
            send_telegram_alert(
                app,
                f"🚨 <b>АВАРИЯ: ПЕРЕГРЕВ КОТЛА!</b>\nТемпература: <b>{temp:.1f} °C</b> (лимит {cfg.overheat_limit} °C). Котёл отключён.",
            )

    # 2. Extreme high / freeze emergencies
    if temp >= 75.0 and not cfg.overheat_active:
        if _can_send("high_temp"):
            send_telegram_alert(
                app,
                f"🔥 <b>Критически высокая температура:</b> <b>{temp:.1f} °C</b>!",
            )
    elif temp <= 1.0:
        if _can_send("freeze"):
            send_telegram_alert(
                app,
                f"🥶 <b>АВАРИЯ: УГРОЗА ЗАМЕРЗАНИЯ!</b>\nТемпература: <b>{temp:.1f} °C</b>!",
            )

    # 3. Manual override (force_on / force_off) with temp < 3 or > 50
    if cfg.manual_override in ("force_on", "force_off"):
        mode_name = "принудительно ВКЛЮЧЁН" if cfg.manual_override == "force_on" else "принудительно ВЫКЛЮЧЕН"
        if temp < 3.0:
            if _can_send(f"manual_low_{cfg.manual_override}"):
                send_telegram_alert(
                    app,
                    f"⚠️ <b>Внимание:</b> котёл {mode_name}, а температура упала до <b>{temp:.1f} °C</b> (&lt; 3 °C)!",
                )
        elif temp > 50.0:
            if _can_send(f"manual_high_{cfg.manual_override}"):
                send_telegram_alert(
                    app,
                    f"⚠️ <b>Внимание:</b> котёл {mode_name}, а температура поднялась до <b>{temp:.1f} °C</b> (&gt; 50 °C)!",
                )


def check_offline_alert(app, cfg) -> None:
    if not cfg.alerts_enabled or not cfg.last_seen:
        return
    last_seen = cfg.last_seen
    if last_seen.tzinfo is None:
        last_seen = last_seen.replace(tzinfo=timezone.utc)
    offline_for = utcnow() - last_seen
    if offline_for > timedelta(minutes=2):
        if _can_send("esp_offline"):
            send_telegram_alert(
                app,
                "📡 <b>Авария связи:</b> ESP32 не выходит на связь более 2 минут (работает автономно).",
            )
    else:
        # Reset offline cooldown once ESP32 is back online
        _last_sent.pop("esp_offline", None)
