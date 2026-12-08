#include <Wire.h>
#include <LCDI2C_Multilingual.h>
#include <OneWire.h>
#include <DallasTemperature.h>
#include <RTClib.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <HTTPClient.h>
#include <Preferences.h>
#include <ArduinoJson.h>

// ============================================
// НАСТРОЙКИ
// ============================================
#define WIFI_SSID "ВАШ_WIFI_SSID"
#define WIFI_PASSWORD "ВАШ_WIFI_ПАРОЛЬ"

// URL вашего Flask-сервера (HTTP или HTTPS)
#define SERVER_URL "https://your-domain.com/api/esp/sync"
#define ESP_API_TOKEN "esp32-secret-token-change-me"

// ============================================
// ПИНЫ И КОНСТАНТЫ
// ============================================
#define ONE_WIRE_BUS 4
#define SSR1_PIN 12
#define SSR2_PIN 13
#define SSR3_PIN 15
#define RELAY_CONTACTOR 25
#define RELAY_NASOS_KOTEL 26
#define RELAY_NASOS_TP 27
#define RELAY_ZZZ 14

// ============================================
// ОБЪЕКТЫ
// ============================================
LCDI2C_Russian lcd(0x27, 20, 4);
OneWire oneWire(ONE_WIRE_BUS);
DallasTemperature sensors(&oneWire);
RTC_DS3231 rtc;
Preferences prefs;

// ============================================
// СОСТОЯНИЕ И НАСТРОЙКИ (СОХРАНЯЮТСЯ В NVS)
// ============================================
float tempMin = 5.0;
float tempMax = 8.0;
float overheatLimit = 93.0;
bool hourlyEnabled = true;
int hourlyMinutes = 5;
String manualOverride = "auto"; // "auto" | "force_on" | "force_off"

float currentTemp = 0.0;
bool boilerOn = false;
bool overheatActive = false;
bool hourlyActive = false;
String activeReason = "init";
bool serverOnline = false;

unsigned long lastSyncMs = 0;
const unsigned long SYNC_INTERVAL_MS = 5000;
unsigned long lastLogicMs = 0;
const unsigned long LOGIC_INTERVAL_MS = 1000;
unsigned long lastWiFiCheckMs = 0;
const unsigned long WIFI_CHECK_MS = 30000;

// Выбег насосов после выключения котла (1 минута)
const unsigned long PUMP_POST_RUN_MS = 60000UL;
unsigned long pumpPostRunUntil = 0;
bool prevBoilerOn = false;

void applyBoilerOutput(bool on) {
  if (prevBoilerOn && !on) {
    pumpPostRunUntil = millis() + PUMP_POST_RUN_MS;
  }
  prevBoilerOn = on;
  boilerOn = on;

  // Нагрев: SSR (HIGH = вкл) + контактор (LOW = вкл)
  digitalWrite(SSR1_PIN, on ? HIGH : LOW);
  digitalWrite(SSR2_PIN, on ? HIGH : LOW);
  digitalWrite(SSR3_PIN, on ? HIGH : LOW);
  digitalWrite(RELAY_CONTACTOR, on ? LOW : HIGH);

  // Насосы: работают при включённом котле И ещё 2 минуты после выключения
  bool pumpsOn = on || ((long)(pumpPostRunUntil - millis()) > 0);
  digitalWrite(RELAY_NASOS_KOTEL, pumpsOn ? LOW : HIGH);
  digitalWrite(RELAY_NASOS_TP, pumpsOn ? LOW : HIGH);
}

void loadSettings() {
  prefs.begin("boiler", true);
  tempMin = prefs.getFloat("t_min", 5.0);
  tempMax = prefs.getFloat("t_max", 8.0);
  overheatLimit = prefs.getFloat("ovh", 93.0);
  hourlyEnabled = prefs.getBool("hr_en", true);
  hourlyMinutes = prefs.getInt("hr_min", 5);
  manualOverride = prefs.getString("man", "auto");
  prefs.end();
}

void saveSettings() {
  prefs.begin("boiler", false);
  prefs.putFloat("t_min", tempMin);
  prefs.putFloat("t_max", tempMax);
  prefs.putFloat("ovh", overheatLimit);
  prefs.putBool("hr_en", hourlyEnabled);
  prefs.putInt("hr_min", hourlyMinutes);
  prefs.putString("man", manualOverride);
  prefs.end();
}

void evaluateControlLogic() {
  sensors.requestTemperatures();
  float t = sensors.getTempCByIndex(0);
  if (t != DEVICE_DISCONNECTED_C && t > -55.0 && t < 125.0) {
    currentTemp = t;
  }

  DateTime now = rtc.now();
  overheatActive = (currentTemp >= overheatLimit);
  hourlyActive = (hourlyEnabled && now.minute() < hourlyMinutes);

  // Приоритет:
  // 1. Перегрев -> 2. Прямая команда -> 3. Почасовой прогрев -> 4. Гистерезис
  bool targetOn = boilerOn;

  if (overheatActive) {
    targetOn = false;
    activeReason = "overheat";
  } else if (manualOverride == "force_on") {
    targetOn = true;
    activeReason = "manual_on";
  } else if (manualOverride == "force_off") {
    targetOn = false;
    activeReason = "manual_off";
  } else if (hourlyActive) {
    targetOn = true;
    activeReason = "hourly_5m";
  } else {
    if (currentTemp <= tempMin) {
      targetOn = true;
    } else if (currentTemp >= tempMax) {
      targetOn = false;
    }
    activeReason = "hysteresis";
  }

  applyBoilerOutput(targetOn);
}

void syncWithServer() {
  if (WiFi.status() != WL_CONNECTED) {
    serverOnline = false;
    return;
  }

  HTTPClient http;
  WiFiClientSecure client;
  client.setInsecure(); // Для self-signed или без CA; для продакшена лучше указать root CA

  if (String(SERVER_URL).startsWith("https://")) {
    http.begin(client, SERVER_URL);
  } else {
    http.begin(SERVER_URL);
  }

  http.setTimeout(4000);
  http.addHeader("Content-Type", "application/json");
  http.addHeader("X-ESP-Token", ESP_API_TOKEN);

  StaticJsonDocument<256> reqDoc;
  reqDoc["temperature"] = currentTemp;
  reqDoc["boiler_on"] = boilerOn;
  reqDoc["overheat_active"] = overheatActive;
  reqDoc["hourly_active"] = hourlyActive;
  reqDoc["reason"] = activeReason;

  String body;
  serializeJson(reqDoc, body);

  int code = http.POST(body);
  if (code == 200) {
    serverOnline = true;
    String resp = http.getString();
    StaticJsonDocument<512> respDoc;
    if (!deserializeJson(respDoc, resp)) {
      float newMin = respDoc["temp_min"] | tempMin;
      float newMax = respDoc["temp_max"] | tempMax;
      float newOvh = respDoc["overheat_limit"] | overheatLimit;
      bool newHrEn = respDoc["hourly_enabled"] | hourlyEnabled;
      int newHrMin = respDoc["hourly_minutes"] | hourlyMinutes;
      String newMan = respDoc["manual_override"] | manualOverride;

      bool changed = (newMin != tempMin || newMax != tempMax || newOvh != overheatLimit ||
                      newHrEn != hourlyEnabled || newHrMin != hourlyMinutes || newMan != manualOverride);
      if (changed) {
        tempMin = newMin;
        tempMax = newMax;
        overheatLimit = newOvh;
        hourlyEnabled = newHrEn;
        hourlyMinutes = newHrMin;
        manualOverride = newMan;
        saveSettings();
      }
    }
  } else {
    serverOnline = false;
  }
  http.end();
}

void updateLCD() {
  lcd.setCursor(0, 0);
  lcd.printf("T:%.1fC [%s]   ", currentTemp, boilerOn ? "ON " : "OFF");
  lcd.setCursor(0, 1);
  lcd.printf("Hyst:%.1f-%.1fC    ", tempMin, tempMax);
  lcd.setCursor(0, 2);
  lcd.printf("Mode:%-14s", activeReason.c_str());
  lcd.setCursor(0, 3);
  lcd.printf("WiFi:%s Srv:%s  ",
             WiFi.status() == WL_CONNECTED ? "OK" : "NO",
             serverOnline ? "OK" : "OFF");
}

void setup() {
  Serial.begin(115200);
  Wire.begin();
  lcd.init();
  lcd.backlight();
  lcd.clear();
  lcd.print("Gas Boiler ESP32");

  sensors.begin();
  if (!rtc.begin()) {
    lcd.setCursor(0, 1);
    lcd.print("RTC Error!");
    while (1) delay(1000);
  }

  pinMode(SSR1_PIN, OUTPUT);
  pinMode(SSR2_PIN, OUTPUT);
  pinMode(SSR3_PIN, OUTPUT);
  pinMode(RELAY_CONTACTOR, OUTPUT);
  pinMode(RELAY_NASOS_KOTEL, OUTPUT);
  pinMode(RELAY_NASOS_TP, OUTPUT);
  pinMode(RELAY_ZZZ, OUTPUT);
  digitalWrite(RELAY_ZZZ, HIGH);
  applyBoilerOutput(false);

  loadSettings();

  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  int tries = 0;
  while (WiFi.status() != WL_CONNECTED && tries < 20) {
    delay(300);
    tries++;
  }
}

void loop() {
  unsigned long nowMs = millis();

  if (nowMs - lastWiFiCheckMs >= WIFI_CHECK_MS) {
    lastWiFiCheckMs = nowMs;
    if (WiFi.status() != WL_CONNECTED) {
      WiFi.reconnect();
    }
  }

  if (nowMs - lastLogicMs >= LOGIC_INTERVAL_MS) {
    lastLogicMs = nowMs;
    evaluateControlLogic();
    updateLCD();
  }

  if (nowMs - lastSyncMs >= SYNC_INTERVAL_MS) {
    lastSyncMs = nowMs;
    syncWithServer();
  }
}
