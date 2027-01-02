<div align="center">

<img src="app/static/favicon.svg" width="84" alt="Газовый котёл ESP32" />

# 🔥 ESP32 Gas Boiler Controller — Газовый котёл

**Автономная система удалённого мониторинга и управления газовым котлом**  
ESP32 gas boiler controller with pumps, thermostat hysteresis, DS18B20 temperature sensor, DS3231 RTC, Flask web dashboard (Material 3 Expressive), Docker, Telegram bot and Android Kotlin app.

![Python](https://img.shields.io/badge/Python-3.12-3776AB?style=flat-square&logo=python&logoColor=white)
![Flask](https://img.shields.io/badge/Flask-3.1-000000?style=flat-square&logo=flask&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white)
![ESP32](https://img.shields.io/badge/ESP32-Arduino-E7352C?style=flat-square&logo=espressif&logoColor=white)
![Android](https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white)
![Release](https://img.shields.io/badge/Release-v1.2.2-a8c7fa?style=flat-square)

[📥 Скачать Android APK (v1.2.2)](https://github.com/Ars-hu/esp32-gas-boiler-controller/releases/tag/v1.2.2) · [🚀 Быстрый запуск](#-быстрый-запуск-в-docker) · [📡 API](#-http-api) · [🔌 Библиотеки ESP32](#-библиотеки-для-прошивки-esp32)

</div>

---

## 📸 Внешний вид

<div align="center">

<img src="docs/web-ui.jpg" alt="Web UI — Газовый котёл ESP32" width="100%" />

<sub><b>Web UI (Material 3 Expressive)</b> — равномерная ось времени, зоны нагрева и обрывов связи, чёрточки на осях, M3-переключатели и журнал действий</sub>

<br /><br />

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/android-home.jpg" alt="Android — Главная" width="230" />
      <br /><sub><b>Главная</b> — KPI и управление сразу без прокрутки</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/android-chart.jpg" alt="Android — График" width="230" />
      <br /><sub><b>График</b> — HD-зум, прицел и строка замера снизу</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/android-stats.jpg" alt="Android — Сводка" width="230" />
      <br /><sub><b>Сводка</b> — часы, пуски, газ, ₽ и месяц по дням</sub>
    </td>
  </tr>
</table>

<br />

<img src="docs/widget.png" alt="Виджет 4×2 — Газовый котёл ESP32" width="380" />
<br /><sub><b>Виджет 4×2</b> — живой график за 6 ч, дельта, расход за сегодня (~₽), гистерезис и статус ESP32</sub>

</div>

---

## 🏗 Архитектура

Вся логика включения/выключения котла выполняется **автономно на ESP32** (последние настройки сохраняются в энергонезависимой памяти NVS `Preferences`). Сервер, сайт, бот и Android-приложение отвечают за сбор статистики, уведомления и изменение настроек — при потере интернета или падении VPS котёл продолжает штатную работу.

```mermaid
flowchart LR
    ESP["ESP32 + DS18B20 + RTC DS3231\n(автономная логика + NVS)"]
    SRV["Flask + Gunicorn (gthread 32)\nSQLite (WAL)"]
    WEB["Web UI\n(Material 3 Expressive)"]
    TG["Telegram-бот\n(inline-панель + алерты)"]
    AND["Android-приложение\n(Kotlin + Compose + виджет 4×2)"]

    ESP -- "POST /api/esp/sync\n(X-ESP-Token)" --> SRV
    SRV -- "настройки и команды" --> ESP
    WEB <--> SRV
    TG <--> SRV
    AND <--> SRV
```

---

## ⚡ Приоритет логики на ESP32

Каждый уровень сверху имеет **абсолютный приоритет** над нижним:

| Приоритет | Уровень | Поведение |
| :---: | :--- | :--- |
| **1** | **Перегрев** (`T ≥ 93.0 °C`) | Принудительное аварийное выключение |
| **2** | **Прямая команда** (`force_on` / `force_off`) | Абсолютное ручное управление с сайта, из ТГ или Android |
| **3** | **Почасовой прогрев** | Включение каждый час на **5 минут** по аппаратным часам `RTC_DS3231` |
| **4** | **Гистерезис** | Поддержание температуры (по умолчанию `5.0 – 8.0 °C`, настраивается удалённо) |

> После выключения котла насосы (`RELAY_NASOS_KOTEL`, `RELAY_NASOS_TP`) продолжают циркуляцию ещё **1 минуту** (выбег насосов).

---

## ✨ Возможности

### 🌐 Web UI (Material 3 Expressive)
- **Публичный доступ к мониторингу** (без входа): температура, состояние котла, бейдж причины/режима, индикация онлайна/оффлайна ESP32, выровненный список приоритетов.
- **Равномерный график температуры (`Chart.js`)**:
  - режимы `6ч`, `24ч`, `3д` и выбор любой даты строго **`00:00 – 23:59`** по локальному времени;
  - **зум колёсиком мыши** (с debounce-догрузкой **`HD`** до шага `5 с`), перетаскивание мышью и сброс двойным кликом;
  - реальные красные зоны потери связи (`Нет связи`), зелёные зоны нагрева (`Нагрев`), плавное усреднение бакетов, промежуточные чёрточки на осях `X`/`Y`, двухстрочные подписи дат на `3д`;
  - кликабельная легенда для скрытия/показа любого слоя.
- **Сводка работы**: режимы `24ч` / `День` / `7д` / `Месяц`, наработка, пуски, оценка расхода газа (`м³`) и стоимости (`₽`) с редактируемыми `м³/ч` и `₽/м³`, месячный столбчатый график с `‹ Месяц ›`, переключением `Часы` / `Пуски` / `₽` и фиксированной строкой данных под полосами.
- **Авторизованное управление**: анимированный переключатель `Авто` / `Вкл` / `Выкл`, кастомные степперы `±0.5 °C`, M3-тумблеры почасового прогрева и Telegram-уведомлений, **автосохранение без лишней кнопки**.
- **Журнал действий**: в лог попадают только команды, реально подтверждённые контроллером при синхронизации.
- **Шрифт `Onest`**, адаптивная мобильная вёрстка и векторная иконка `favicon.svg`.

### 🤖 Telegram-бот
- Единая **inline-панель** с редактированием сообщения на месте (без спама в чате):
  - `/start`, `/status`, `/menu` — интерактивная панель (просмотр доступен всем);
  - `/login <логин> <пароль>` / `/logout` — авторизация по тем же учётным записям, что и на сайте;
  - `/set <min> <max>` — ручной ввод гистерезиса;
  - кнопки `Авто` / `Вкл` / `Выкл`, `Мин ±0.5`, `Макс ±0.5`, `Почасовой: ВКЛ/ВЫКЛ`, `Уведомления: ВКЛ/ВЫКЛ`, `🔄 Обновить`.
- **Подтверждение применения**: после команды бот ждёт следующего синка от ESP32 и сообщает, что контроллер реально применил настройки (или предупреждает, если ESP32 оффлайн).
- **Уведомления с антиспамом (кулдаун 15 мин)**:
  - ручной режим (`force_on` / `force_off`) при температуре `< 3 °C` или `> 50 °C`;
  - перегрев, критически высокая температура (`≥ 75 °C`), угроза замерзания (`≤ 1 °C`), потеря связи с ESP32 более 2 минут.

### 📱 Android-приложение (`android/`)
- Нативный **Kotlin + Jetpack Compose** (Material 3 Expressive, не WebView), минимальный Android `8.0` (`minSdk 26`, `targetSdk 35`).
- **3 вкладки в плавающей капсульной панели**: **Главная** (KPI + управление), **График** (полноэкранный график), **Сводка** (статистика и месячные полосы) с spring-анимациями и иконками `LocalFireDepartment`, `AreaChart`, `Leaderboard`.
- **Постоянное уведомление** в шторке (опрос каждые 15 с) + высокоприоритетные алерты + автозапуск после перезагрузки телефона.
- **Продвинутый график**:
  - pinch-to-zoom двумя пальцами с **динамической `HD`-догрузкой** точек (вплоть до шага **5 сек**);
  - вертикальная сетка по ровному локальному времени, промежуточные чёрточки на осях, кликабельная легенда (`Температура` / `Нагрев` / `Нет связи`);
  - фиксированная панель замера **под графиком** с кнопками `‹` / `›` / `×`, удержанием (`320 мс`) с вибрацией и режимом `Замер`.
- **Сводка работы**: `24ч` / `День` / `7д` / `Месяц`, наработка, пуски, газ (`м³`), стоимость (`₽`), месячный график (`‹ Месяц ›`, `Часы` / `Пуски` / `₽`), мгновенный локальный скраб пальцем с виброоткликом, кнопки `‹` / `›` и переход `График →`.
- **Настройки**: смена URL сервера + ползунок **масштаба интерфейса (`75%–130%`)** с живым предпросмотром (как яркость в Xiaomi).
- **Виджет `4×2`** в стиле Google Finance: живой плавный график за 6 часов, крупная температура, дельта, расход за сегодня (`~₽`), статус котла и ESP32.

### Summary (EN)
Self-hosted **ESP32 heating controller** for remote gas boiler control and telemetry:
- Autonomous **thermostat hysteresis** (`DS18B20`) with overheat shutoff and hourly warm-up schedule via `DS3231 RTC`
- Relay & SSR outputs for boiler contactor and **heating pump control** (1-minute post-run circulation)
- **Telegram boiler control** via inline keyboard, authentication, sync confirmation, and anti-spam emergency alerts
- **Flask + Docker** backend with SQLite WAL, `GROUP BY` time-bucket aggregation, and automatic 1-minute downsampling after 7 days
- Native **Android boiler app** (Kotlin + Jetpack Compose) with ongoing notification, pinch-to-zoom HD chart, and 4×2 home screen widget

---

## 📡 HTTP API

| Метод | Путь | Авторизация | Назначение |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/esp/sync` | `X-ESP-Token` | Приём телеметрии от ESP32 и отдача актуальных настроек |
| `GET` | `/api/status` | публичный | Текущее состояние, температура, онлайн-статус, настройки |
| `GET` | `/api/telemetry` | публичный | История для графика (`?hours=`, `?date=&tz=`, `?start=&end=`, `&uniform=1`) |
| `GET` | `/api/stats` | публичный | Сводка наработки, пусков, газа и стоимости (`?tz=&date=&month=YYYY-MM`) |
| `POST` | `/api/auth/login` | — | JSON-авторизация (используется Android-приложением) |
| `POST` | `/api/auth/logout` | session | Выход |
| `POST` | `/api/control` | session | Изменение `manual_override`, `temp_min`, `temp_max`, `hourly_enabled`, `alerts_enabled`, `gas_m3_per_hour`, `gas_tariff` |

---

## 🚀 Быстрый запуск в Docker

```bash
cp .env.example .env
# Заполните SECRET_KEY, ESP_API_TOKEN и TELEGRAM_BOT_TOKEN в .env
docker compose up -d --build
```

По умолчанию сервер слушает порт `80` (внутри контейнера `5000`), база SQLite хранится в volume `boiler_data`.  
Учётная запись администратора по умолчанию: **`admin` / `admin123`** (создаётся при первом запуске — **смените пароль после входа**).

## 🛠 Запуск без Docker (systemd / локально)

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
gunicorn -w 1 --worker-class gthread --threads 32 --timeout 30 --keep-alive 2 -b 0.0.0.0:5000 run:app
```

> Используйте **`-w 1 --worker-class gthread --threads 32`**: один процесс исключает дублирование Telegram polling, а 32 потока защищают сервер от блокировки медленными соединениями.

---

## 🔌 Библиотеки для прошивки ESP32

Исходный код прошивки: [`esp32_boiler_firmware/esp32_boiler_firmware.ino`](esp32_boiler_firmware/esp32_boiler_firmware.ino).

### Нужно установить через Library Manager (или скачать с GitHub)

| Библиотека | Автор | GitHub репозиторий | Назначение |
| :--- | :--- | :--- | :--- |
| **ArduinoJson** | Benoit Blanchon | [bblanchon/ArduinoJson](https://github.com/bblanchon/ArduinoJson) | Сериализация и парсинг JSON для `/api/esp/sync` |
| **OneWire** | Paul Stoffregen | [PaulStoffregen/OneWire](https://github.com/PaulStoffregen/OneWire) | Шина 1-Wire для датчика температуры |
| **DallasTemperature** | Miles Burton | [milesburton/Arduino-Temperature-Control-Library](https://github.com/milesburton/Arduino-Temperature-Control-Library) | Чтение температуры с датчика `DS18B20` |
| **RTClib** | Adafruit | [adafruit/RTClib](https://github.com/adafruit/RTClib) | Работа с аппаратным модулем времени `DS3231` |
| **LCDI2C_Multilingual** | Loc P. Le | [locple/LCDI2C_Multilingual](https://github.com/locple/LCDI2C_Multilingual) | Вывод на I2C-дисплей `20×4` |

### Встроенные в ядро `arduino-esp32` (качать не нужно)
`Wire.h` · `WiFi.h` · `WiFiClientSecure.h` · `HTTPClient.h` · `Preferences.h`  
Ядро платы: [espressif/arduino-esp32](https://github.com/espressif/arduino-esp32)

### Распиновка ESP32

| Пин | Макрос | Подключение |
| :---: | :--- | :--- |
| `GPIO 4` | `ONE_WIRE_BUS` | Датчик температуры `DS18B20` |
| `GPIO 12 / 13 / 15` | `SSR1_PIN / SSR2_PIN / SSR3_PIN` | Твердотельные реле (active `HIGH`) |
| `GPIO 25` | `RELAY_CONTACTOR` | Основной контактор (active `LOW`) |
| `GPIO 26` | `RELAY_NASOS_KOTEL` | Насос котла (выбег 1 мин, active `LOW`) |
| `GPIO 27` | `RELAY_NASOS_TP` | Насос тёплого пола (выбег 1 мин, active `LOW`) |
| `GPIO 14` | `RELAY_ZZZ` | Резервное реле (active `LOW`) |
| `GPIO 21 / 22` | `I2C SDA / SCL` | Дисплей `LCD 20×4 (0x27)` и `RTC DS3231` |

Перед прошивкой задайте `WIFI_SSID`, `WIFI_PASSWORD`, `SERVER_URL` (`http://<IP_СЕРВЕРА>/api/esp/sync`) и `ESP_API_TOKEN`.

---

## 📁 Структура репозитория

```text
├── app/
│   ├── __init__.py          # Фабрика Flask + Jinja-фильтр pretty_action
│   ├── models.py            # SQLAlchemy-модели (User, BoilerConfig, Telemetry, AuditLog, TelegramSession)
│   ├── routes_api.py        # REST API, SQLite GROUP BY бакеты, 5s кэш, HD-диапазоны, tz
│   ├── routes_auth.py       # Веб-авторизация
│   ├── routes_web.py        # Главная страница
│   ├── alerts.py            # Telegram-алерты (async) с кулдауном 15 мин
│   ├── retention.py         # Даунсэмплинг телеметрии старше 7 дней до 1-мин средних
│   ├── telegram_bot.py      # Интерактивная inline-панель + offline_watcher
│   ├── static/favicon.svg   # Иконка сайта
│   └── templates/           # Material 3 Expressive шаблоны (dashboard.html, login.html)
├── android/                 # Kotlin + Jetpack Compose приложение и виджет 4×2
├── esp32_boiler_firmware/   # Автономная прошивка ESP32 (.ino)
├── config.py                # Конфигурация (из переменных окружения)
├── Dockerfile               # Сборка контейнера (python:3.12-slim + gthread)
├── docker-compose.yml       # Compose с persistent volume для SQLite
└── run.py                   # Точка входа (load_dotenv → create_app)
```
