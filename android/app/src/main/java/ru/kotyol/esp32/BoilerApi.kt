package ru.kotyol.esp32

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class BoilerStatus(
    val online: Boolean,
    val lastTemp: Double?,
    val boilerOn: Boolean,
    val overheatActive: Boolean,
    val hourlyActive: Boolean,
    val activeReason: String,
    val tempMin: Double,
    val tempMax: Double,
    val overheatLimit: Double,
    val hourlyEnabled: Boolean,
    val alertsEnabled: Boolean,
    val manualOverride: String,
    val lastSeen: String?,
    val authenticated: Boolean,
    val earliestSeen: String? = null
)

data class AuditLogItem(
    val id: Int,
    val timestampIso: String,
    val actor: String,
    val source: String,
    val action: String,
    val label: String
)

data class TelemetryPoint(
    val timestampIso: String,
    val temp: Double?,
    val boilerOn: Boolean,
    val offline: Boolean = false
)

data class PeriodStats(
    val label: String,
    val burnHours: Double,
    val observedHours: Double,
    val dutyPct: Double,
    val starts: Int,
    val avgTemp: Double?,
    val minTemp: Double?,
    val maxTemp: Double?,
    val gasM3: Double,
    val costRub: Double,
    val date: String? = null,
    val day: Int = 0
)

data class BoilerStats(
    val gasM3PerHour: Double,
    val gasTariff: Double,
    val selectedDate: String,
    val selectedMonth: String,
    val monthLabel: String,
    val canNextMonth: Boolean,
    val last24h: PeriodStats,
    val day: PeriodStats,
    val week: PeriodStats,
    val month: PeriodStats,
    val daily: List<PeriodStats>
)

object AppPrefs {
    private const val PREF_NAME = "kotyol_prefs"
    private const val KEY_URL = "server_url"
    private const val KEY_COOKIE = "session_cookie"
    private const val KEY_UI_SCALE = "ui_scale"
    private const val KEY_THEME_ID = "theme_id"
    const val DEFAULT_URL = "http://64.188.66.71"
    const val DEFAULT_UI_SCALE = 1.0f
    const val DEFAULT_THEME_ID = "obsidian"

    fun getServerUrl(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_URL, DEFAULT_URL)!!.trimEnd('/')

    fun setServerUrl(ctx: Context, url: String) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_URL, url.trim().trimEnd('/')).apply()
    }

    fun getSavedCookie(ctx: Context): String? =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_COOKIE, null)

    fun saveCookie(ctx: Context, value: String?) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_COOKIE, value).apply()
    }

    fun getUiScale(ctx: Context): Float =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_UI_SCALE, DEFAULT_UI_SCALE)
            .coerceIn(0.75f, 1.30f)

    fun setUiScale(ctx: Context, scale: Float) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_UI_SCALE, scale.coerceIn(0.75f, 1.30f)).apply()
    }

    fun getThemeId(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_ID, DEFAULT_THEME_ID) ?: DEFAULT_THEME_ID

    fun setThemeId(ctx: Context, themeId: String) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME_ID, themeId).apply()
    }
}

class BoilerApi(private val ctx: Context) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val cookieStore = ConcurrentHashMap<String, List<Cookie>>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookieStore[url.host] = cookies
                val session = cookies.firstOrNull { it.name == "session" || it.name == "remember_token" }
                if (session != null) {
                    AppPrefs.saveCookie(ctx, cookies.joinToString("; ") { "${it.name}=${it.value}" })
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val mem = cookieStore[url.host]
                if (!mem.isNullOrEmpty()) return mem
                val saved = AppPrefs.getSavedCookie(ctx) ?: return emptyList()
                return saved.split("; ").mapNotNull { pair ->
                    val parts = pair.split("=", limit = 2)
                    if (parts.size == 2) Cookie.Builder().domain(url.host).name(parts[0]).value(parts[1]).build() else null
                }
            }
        })
        .build()

    private fun baseUrl() = AppPrefs.getServerUrl(ctx)

    suspend fun fetchStatus(): BoilerStatus = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("${baseUrl()}/api/status").get().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: error("Empty response")
            val j = JSONObject(body)
            BoilerStatus(
                online = j.optBoolean("online", false),
                lastTemp = if (j.isNull("last_temp")) null else j.optDouble("last_temp"),
                boilerOn = j.optBoolean("boiler_on", false),
                overheatActive = j.optBoolean("overheat_active", false),
                hourlyActive = j.optBoolean("hourly_active", false),
                activeReason = j.optString("active_reason", "unknown"),
                tempMin = j.optDouble("temp_min", 5.0),
                tempMax = j.optDouble("temp_max", 8.0),
                overheatLimit = j.optDouble("overheat_limit", 93.0),
                hourlyEnabled = j.optBoolean("hourly_enabled", true),
                alertsEnabled = j.optBoolean("alerts_enabled", true),
                manualOverride = j.optString("manual_override", "auto"),
                lastSeen = if (j.isNull("last_seen")) null else j.optString("last_seen"),
                authenticated = j.optBoolean("authenticated", false),
                earliestSeen = if (j.isNull("earliest_seen")) null else j.optString("earliest_seen")
            )
        }
    }

    suspend fun fetchLogs(limit: Int = 100): List<AuditLogItem> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("${baseUrl()}/api/logs?limit=$limit").get().build()
        client.newCall(req).execute().use { resp ->
            val arr = JSONArray(resp.body?.string() ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AuditLogItem(
                    id = o.optInt("id", i),
                    timestampIso = o.optString("t", ""),
                    actor = o.optString("actor", "system"),
                    source = o.optString("source", "web"),
                    action = o.optString("action", ""),
                    label = o.optString("label", o.optString("action", ""))
                )
            }
        }
    }

    suspend fun fetchTelemetry(hours: Int? = 24, dateStr: String? = null): List<TelemetryPoint> =
        withContext(Dispatchers.IO) {
            val query = if (dateStr != null) {
                val tzMin = java.time.ZoneId.systemDefault().rules.getOffset(java.time.Instant.now()).totalSeconds / 60
                "date=$dateStr&uniform=1&tz=$tzMin"
            } else {
                "hours=${hours ?: 24}&uniform=1"
            }
            fetchTelemetryUrl("${baseUrl()}/api/telemetry?$query")
        }

    suspend fun fetchTelemetryRange(startIso: String, endIso: String): List<TelemetryPoint> =
        withContext(Dispatchers.IO) {
            val s = java.net.URLEncoder.encode(startIso, "UTF-8")
            val e = java.net.URLEncoder.encode(endIso, "UTF-8")
            fetchTelemetryUrl("${baseUrl()}/api/telemetry?start=$s&end=$e&uniform=1")
        }

    private fun fetchTelemetryUrl(url: String): List<TelemetryPoint> {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            val arr = JSONArray(resp.body?.string() ?: "[]")
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TelemetryPoint(
                    timestampIso = o.getString("t"),
                    temp = if (o.isNull("temp")) null else o.optDouble("temp"),
                    boilerOn = o.optBoolean("on", false),
                    offline = o.optBoolean("offline", false)
                )
            }
        }
    }

    suspend fun login(username: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("username", username).put("password", password).toString()
        val req = Request.Builder()
            .url("${baseUrl()}/api/auth/login")
            .post(payload.toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Неверный логин или пароль"))
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${baseUrl()}/api/auth/logout")
            .post("{}".toRequestBody(jsonMedia))
            .build()
        runCatching { client.newCall(req).execute().close() }
        AppPrefs.saveCookie(ctx, null)
        cookieStore.clear()
    }

    private fun parsePeriodStats(j: JSONObject): PeriodStats = PeriodStats(
        label = j.optString("label", ""),
        burnHours = j.optDouble("burn_hours", 0.0),
        observedHours = j.optDouble("observed_hours", 0.0),
        dutyPct = j.optDouble("duty_pct", 0.0),
        starts = j.optInt("starts", 0),
        avgTemp = if (j.isNull("avg_temp")) null else j.optDouble("avg_temp"),
        minTemp = if (j.isNull("min_temp")) null else j.optDouble("min_temp"),
        maxTemp = if (j.isNull("max_temp")) null else j.optDouble("max_temp"),
        gasM3 = j.optDouble("gas_m3", 0.0),
        costRub = j.optDouble("cost_rub", 0.0),
        date = if (j.has("date") && !j.isNull("date")) j.optString("date") else null,
        day = j.optInt("day", 0)
    )

    suspend fun fetchStats(dateStr: String? = null, monthStr: String? = null): BoilerStats = withContext(Dispatchers.IO) {
        val tzMin = java.time.ZoneId.systemDefault().rules.getOffset(java.time.Instant.now()).totalSeconds / 60
        val datePart = if (dateStr != null) "&date=$dateStr" else ""
        val monthPart = if (monthStr != null) "&month=$monthStr" else ""
        val req = Request.Builder().url("${baseUrl()}/api/stats?tz=$tzMin$datePart$monthPart").get().build()
        client.newCall(req).execute().use { resp ->
            val j = JSONObject(resp.body?.string() ?: error("Empty response"))
            val dailyArr = j.optJSONArray("daily") ?: JSONArray()
            BoilerStats(
                gasM3PerHour = j.optDouble("gas_m3_per_hour", 1.8),
                gasTariff = j.optDouble("gas_tariff", 7.5),
                selectedDate = j.optString("selected_date", ""),
                selectedMonth = j.optString("selected_month", ""),
                monthLabel = j.optString("month_label", ""),
                canNextMonth = j.optBoolean("can_next_month", false),
                last24h = parsePeriodStats(j.getJSONObject("last_24h")),
                day = parsePeriodStats(j.getJSONObject("day")),
                week = parsePeriodStats(j.getJSONObject("week")),
                month = parsePeriodStats(j.getJSONObject("month")),
                daily = List(dailyArr.length()) { i -> parsePeriodStats(dailyArr.getJSONObject(i)) }
            )
        }
    }

    suspend fun sendControl(
        manualOverride: String? = null,
        tempMin: Double? = null,
        tempMax: Double? = null,
        hourlyEnabled: Boolean? = null,
        alertsEnabled: Boolean? = null,
        gasM3PerHour: Double? = null,
        gasTariff: Double? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val j = JSONObject()
        manualOverride?.let { j.put("manual_override", it) }
        tempMin?.let { j.put("temp_min", it) }
        tempMax?.let { j.put("temp_max", it) }
        hourlyEnabled?.let { j.put("hourly_enabled", it) }
        alertsEnabled?.let { j.put("alerts_enabled", it) }
        gasM3PerHour?.let { j.put("gas_m3_per_hour", it) }
        gasTariff?.let { j.put("gas_tariff", it) }

        val req = Request.Builder()
            .url("${baseUrl()}/api/control")
            .post(j.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) Result.success(Unit)
            else {
                val err = runCatching { JSONObject(resp.body?.string() ?: "").optString("error") }.getOrNull()
                Result.failure(Exception(err?.ifBlank { null } ?: "Требуется авторизация"))
            }
        }
    }
}
