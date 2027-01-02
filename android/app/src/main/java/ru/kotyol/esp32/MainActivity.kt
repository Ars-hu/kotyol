package ru.kotyol.esp32

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AreaChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.rounded.AreaChart
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

// Dynamic palette accessors driven by LocalBoilerPalette (supports 6 themes + system auto)
private val BgDark: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.bg
private val SurfaceCard: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.card
private val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.high
private val PrimaryBlue: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.primary
private val OnPrimaryBlue: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.onPrimary
private val Emerald: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.emerald
private val Rose: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.rose
private val Amber: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.amber
private val OutlineSoft: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.outline
private val SubOutline: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.subOutline
private val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.textPrimary
private val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.textSecondary
private val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.textMuted
private val TextSubtle: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.textSubtle
private val TextDisabled: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.textDisabled
private val OnBadge: Color @Composable @ReadOnlyComposable get() = LocalBoilerPalette.current.onBadge

private val OnestFont = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold)
)

private val BaseTypography = Typography()
private val OnestTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = OnestFont),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = OnestFont),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = OnestFont),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = OnestFont),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = OnestFont),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = OnestFont),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = OnestFont),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = OnestFont),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = OnestFont),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = OnestFont),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = OnestFont),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = OnestFont),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = OnestFont),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = OnestFont),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = OnestFont)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BoilerMonitorService.start(this)
        setContent {
            BoilerAppRoot()
        }
    }
}

@Composable
fun BoilerAppRoot() {
    val ctx = LocalContext.current
    val view = LocalView.current
    val isSystemDark = isSystemInDarkTheme()
    var themeId by remember { mutableStateOf(AppPrefs.getThemeId(ctx)) }
    val palette = remember(themeId, isSystemDark) { resolveBoilerPalette(themeId, isSystemDark) }

    var uiScale by remember { mutableStateOf(AppPrefs.getUiScale(ctx)) }
    val scaleChannel = remember {
        kotlinx.coroutines.channels.Channel<Float>(kotlinx.coroutines.channels.Channel.CONFLATED)
    }
    var showSettings by remember { mutableStateOf(false) }
    var serverRefreshTick by remember { mutableStateOf(0) }
    val onOpenSettings = remember { { showSettings = true } }

    LaunchedEffect(Unit) {
        for (target in scaleChannel) {
            withFrameNanos { }
            if (abs(target - uiScale) >= 0.0015f) {
                uiScale = target
            }
        }
    }

    SideEffect {
        val win = (view.context as? ComponentActivity)?.window ?: return@SideEffect
        @Suppress("DEPRECATION")
        win.statusBarColor = palette.bg.toArgb()
        @Suppress("DEPRECATION")
        win.navigationBarColor = palette.bg.toArgb()
        val ctrl = WindowCompat.getInsetsController(win, view)
        ctrl.isAppearanceLightStatusBars = palette.isLight
        ctrl.isAppearanceLightNavigationBars = palette.isLight
    }

    val colorScheme = remember(palette) {
        if (palette.isLight) {
            lightColorScheme(
                background = palette.bg,
                surface = palette.card,
                surfaceVariant = palette.high,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                onSurfaceVariant = palette.textSecondary,
                primary = palette.primary,
                onPrimary = palette.onPrimary,
                outline = palette.outline
            )
        } else {
            darkColorScheme(
                background = palette.bg,
                surface = palette.card,
                surfaceVariant = palette.high,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                onSurfaceVariant = palette.textSecondary,
                primary = palette.primary,
                onPrimary = palette.onPrimary,
                outline = palette.outline
            )
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, uiScale) {
        Density(
            density = baseDensity.density * uiScale,
            fontScale = baseDensity.fontScale.coerceIn(0.85f, 1.15f)
        )
    }

    CompositionLocalProvider(LocalBoilerPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OnestTypography
        ) {
            Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
                // Real live density scaling (full-width responsive reflow, zero black margins);
                // SharedPreferences only commits on finger release.
                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    BoilerDashboardScreen(
                        onOpenSettings = onOpenSettings,
                        serverRefreshTick = serverRefreshTick
                    )
                }

                // Settings overlay lives OUTSIDE scaledDensity so the slider stays rock-steady under the thumb
                if (showSettings) {
                    SettingsOverlay(
                        initialUrl = AppPrefs.getServerUrl(ctx),
                        uiScale = uiScale,
                        themeId = themeId,
                        onThemeSelect = { nextTheme ->
                            themeId = nextTheme
                            AppPrefs.setThemeId(ctx, nextTheme)
                        },
                        onPreviewScaleChange = { next ->
                            scaleChannel.trySend(next)
                        },
                        onCommitScale = { next ->
                            scaleChannel.tryReceive()
                            uiScale = next
                            AppPrefs.setUiScale(ctx, next)
                        },
                        onSaveUrl = { url ->
                            AppPrefs.setServerUrl(ctx, url)
                            serverRefreshTick++
                            showSettings = false
                        },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoilerDashboardScreen(
    onOpenSettings: () -> Unit = {},
    serverRefreshTick: Int = 0
) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val api = remember { BoilerApi(ctx) }
    val pal = LocalBoilerPalette.current
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf<BoilerStatus?>(null) }
    var telemetry by remember { mutableStateOf<List<TelemetryPoint>>(emptyList()) }
    var overviewPoints by remember { mutableStateOf<List<TelemetryPoint>>(emptyList()) }
    var overviewLoaded by remember { mutableStateOf(false) }
    var logs by remember { mutableStateOf<List<AuditLogItem>>(emptyList()) }
    var historyStartMs by remember { mutableStateOf(System.currentTimeMillis() - 30L * 86400_000L) }
    var historyEndMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var stats by remember { mutableStateOf<BoilerStats?>(null) }
    var selectedStatPeriod by remember { mutableStateOf("last_24h") }
    var selectedStatsMonth by remember { mutableStateOf<String?>(null) }
    var selectedHours by remember { mutableStateOf<Int?>(24) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var tempMinInput by remember { mutableStateOf(5.0) }
    var tempMaxInput by remember { mutableStateOf(8.0) }
    var hourlyInput by remember { mutableStateOf(true) }
    var alertsInput by remember { mutableStateOf(true) }
    var modeInput by remember { mutableStateOf("auto") }
    var inputsInitialized by remember { mutableStateOf(false) }

    var showLoginDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) }
    var exitingTab by remember { mutableStateOf<Int?>(null) }
    var slideDir by remember { mutableIntStateOf(1) }
    val slideProgress = remember { Animatable(1f) }
    val indicatorPos = remember { Animatable(0f) }
    val tabScrollStates = remember { List(4) { ScrollState(0) } }
    var tabAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val alwaysAnimateScale = remember {
        object : androidx.compose.ui.MotionDurationScale {
            override val scaleFactor: Float = 1f
        }
    }
    fun goToTab(idx: Int) {
        if (idx == activeTab) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        tabAnimJob?.cancel()
        val from = activeTab
        slideDir = if (idx > from) 1 else -1
        exitingTab = from
        activeTab = idx
        tabAnimJob = scope.launch(alwaysAnimateScale) {
            slideProgress.snapTo(0f)
            // Compose & measure the target tab offscreen before frame 1 moves — prevents mid-glide stutter
            withFrameNanos { }
            val pillJob = launch {
                indicatorPos.animateTo(
                    targetValue = idx.toFloat(),
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
            }
            slideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            pillJob.join()
            exitingTab = null
        }
    }
    var scrubMode by remember { mutableStateOf(false) }
    var showTempLayer by remember { mutableStateOf(true) }
    var showHeatingLayer by remember { mutableStateOf(true) }
    var showOfflineLayer by remember { mutableStateOf(true) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun reloadLogs() {
        scope.launch {
            runCatching { api.fetchLogs(100) }.onSuccess { logs = it }
        }
    }

    fun prefetchOverview(startMs: Long, endMs: Long) {
        if (overviewLoaded || endMs <= startMs) return
        overviewLoaded = true
        scope.launch {
            runCatching {
                api.fetchTelemetryRange(
                    Instant.ofEpochMilli(startMs).toString(),
                    Instant.ofEpochMilli(endMs).toString()
                )
            }.onSuccess { pts ->
                if (pts.size >= 2) overviewPoints = pts
                else overviewLoaded = false
            }.onFailure {
                overviewLoaded = false
            }
        }
    }

    fun reloadAll() {
        scope.launch {
            runCatching { api.fetchStatus() }.onSuccess { s ->
                status = s
                val nowMs = System.currentTimeMillis()
                historyEndMs = nowMs
                s.earliestSeen?.let { iso ->
                    runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()?.let { es ->
                        historyStartMs = es
                        prefetchOverview(es, nowMs)
                    }
                }
                if (!inputsInitialized) {
                    tempMinInput = s.tempMin
                    tempMaxInput = s.tempMax
                    hourlyInput = s.hourlyEnabled
                    alertsInput = s.alertsEnabled
                    modeInput = s.manualOverride
                    inputsInitialized = true
                }
                errorMsg = null
            }.onFailure { errorMsg = "Нет связи с сервером" }

            runCatching { api.fetchTelemetry(selectedHours, selectedDate) }.onSuccess {
                telemetry = it
            }
        }
    }

    LaunchedEffect(activeTab, serverRefreshTick) {
        if (activeTab == 3) {
            while (true) {
                reloadLogs()
                delay(15_000)
            }
        }
    }

    fun reloadStats(dateOverride: String? = selectedDate, monthOverride: String? = selectedStatsMonth) {
        scope.launch {
            runCatching { api.fetchStats(dateOverride, monthOverride) }.onSuccess {
                stats = it
                if (selectedStatsMonth == null) selectedStatsMonth = it.selectedMonth
            }
        }
    }

    LaunchedEffect(selectedHours, selectedDate, serverRefreshTick) {
        while (true) {
            reloadAll()
            delay(5000)
        }
    }

    LaunchedEffect(selectedDate, selectedStatsMonth, serverRefreshTick) {
        while (true) {
            reloadStats(selectedDate, selectedStatsMonth)
            delay(30_000)
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgDark)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Газовый котёл",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val online = status?.online == true
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (online) Emerald.copy(alpha = 0.15f) else Rose.copy(alpha = 0.15f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (online) Emerald else Rose))
                        Text(
                            if (online) "Онлайн" else "Оффлайн",
                            fontSize = 11.sp,
                            color = if (online) Emerald else Rose,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = TextMuted)
                    }
                    val auth = status?.authenticated == true
                    Button(
                        onClick = {
                            if (auth) scope.launch { api.logout(); reloadAll() } else showLoginDialog = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (auth) SurfaceHigh else PrimaryBlue,
                            contentColor = if (auth) TextPrimary else OnPrimaryBlue
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (auth) "Выйти" else "Войти",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .padding(top = pad.calculateTopPadding())
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                val prev = exitingTab
                val tabsToRender = if (prev != null && prev != activeTab) listOf(prev, activeTab) else listOf(activeTab)
                tabsToRender.forEach { tab ->
                    key(tab) {
                        val isEntering = tab == activeTab
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val p = slideProgress.value
                                    val w = size.width
                                    translationX = if (prev == null) {
                                        0f
                                } else if (isEntering) {
                                    ((1f - p) * w * slideDir).roundToInt().toFloat()
                                } else {
                                    (-p * w * slideDir).roundToInt().toFloat()
                                }
                            }
                            .verticalScroll(tabScrollStates[tab])
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                if (status != null && status?.online == false) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Rose.copy(alpha = 0.12f))
                            .border(1.dp, Rose.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Нет связи с контроллером ESP32", color = pal.offlineText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Данные могут быть устаревшими — котёл работает автономно", color = Rose.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }
                }

                errorMsg?.let {
                    Text(it, color = Rose, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
                }

                when (tab) {
                    0 -> {
                        // KPI 2x2 matching widget hero typography & circular pastel badges
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            M3Card(Modifier.weight(1f).fillMaxHeight()) {
                                Text("ТЕМПЕРАТУРА", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                val lastT = status?.lastTemp
                                if (lastT != null) {
                                    val parts = String.format(java.util.Locale.US, "%.1f", lastT).split(".")
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            parts[0],
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                        Text(
                                            ".${parts.getOrElse(1) { "0" }} °C",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = PrimaryBlue.copy(alpha = 0.78f),
                                            modifier = Modifier.padding(bottom = 5.dp)
                                        )
                                    }
                                } else {
                                    Text("-- °C", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                                }
                            }
                            M3Card(Modifier.weight(1f).fillMaxHeight()) {
                                val on = status?.boilerOn == true
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                        Text("СОСТОЯНИЕ", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            if (on) "ВКЛ" else "ВЫКЛ",
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (on) Emerald else TextPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (on) Emerald else Rose),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (on) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = OnBadge,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                val reasonLabel = mapReason(status?.activeReason)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceHigh)
                                        .border(1.dp, SubOutline, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(reasonLabel, fontSize = 11.sp, color = if (on) Emerald else TextSecondary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            M3Card(Modifier.weight(1f).fillMaxHeight()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                        Text("ГИСТЕРЕЗИС", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(6.dp))
                                        val minT = status?.tempMin ?: 5.0
                                        val maxT = status?.tempMax ?: 8.0
                                        val minS = if (abs(minT - minT.toInt()) < 0.05) minT.toInt().toString() else "$minT"
                                        val maxS = if (abs(maxT - maxT.toInt()) < 0.05) maxT.toInt().toString() else "$maxT"
                                        Text(
                                            "$minS–$maxS °C",
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Amber,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = OnBadge,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("перегрев ≥ ${status?.overheatLimit?.toInt() ?: 93} °C", fontSize = 11.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            M3Card(Modifier.weight(1f).fillMaxHeight()) {
                                Text("ПРИОРИТЕТ", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                listOf("Перегрев", "Прямая команда", "Почасовой (5 мин)", "Гистерезис").forEachIndexed { idx, item ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${idx + 1}.", fontSize = 11.sp, color = TextSubtle, modifier = Modifier.width(14.dp))
                                        Text(item, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        // Control card right on Home tab — zero scrolling to switch boiler!
                        val isAuth = status?.authenticated == true
                        M3Card(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Управление", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                if (!isAuth) {
                                    Text("Нужен вход", fontSize = 11.sp, color = PrimaryBlue)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ModeSegmentedSelector(
                                current = modeInput,
                                enabled = isAuth,
                                onSelect = { mode ->
                                    modeInput = mode
                                    scope.launch {
                                        api.sendControl(manualOverride = mode).onSuccess { reloadAll() }
                                    }
                                }
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TempStepper("Мин. °C", tempMinInput, isAuth, Modifier.weight(1f)) { delta ->
                                    val next = round((tempMinInput + delta) * 10.0) / 10.0
                                    if (next >= 1.0 && next < tempMaxInput) {
                                        tempMinInput = next
                                        scope.launch { api.sendControl(tempMin = next, tempMax = tempMaxInput).onSuccess { reloadAll() } }
                                    }
                                }
                                TempStepper("Макс. °C", tempMaxInput, isAuth, Modifier.weight(1f)) { delta ->
                                    val next = round((tempMaxInput + delta) * 10.0) / 10.0
                                    if (next <= 85.0 && next > tempMinInput) {
                                        tempMaxInput = next
                                        scope.launch { api.sendControl(tempMin = tempMinInput, tempMax = next).onSuccess { reloadAll() } }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ToggleRow("Почасовой прогрев (5 мин/час)", hourlyInput, isAuth) { checked ->
                                hourlyInput = checked
                                scope.launch { api.sendControl(hourlyEnabled = checked).onSuccess { reloadAll() } }
                            }
                            Spacer(Modifier.height(8.dp))
                            ToggleRow("Уведомления", alertsInput, isAuth) { checked ->
                                alertsInput = checked
                                scope.launch { api.sendControl(alertsEnabled = checked).onSuccess { reloadAll() } }
                            }
                        }
                    }

                    1 -> {
                        // Compact live readout strip on Chart tab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(SurfaceCard)
                                .border(1.dp, OutlineSoft, RoundedCornerShape(22.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                status?.lastTemp?.let { String.format("%.1f °C", it) } ?: "-- °C",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                            val on = status?.boilerOn == true
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                Text(
                                    if (on) "ВКЛЮЧЁН" else "ВЫКЛЮЧЕН",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (on) Emerald else TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (on) Emerald.copy(alpha = 0.15f) else pal.badgeBgDim)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        mapReason(status?.activeReason),
                                        fontSize = 11.sp,
                                        color = if (on) Emerald else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Chart card
                        M3Card(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "График температуры",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (scrubMode) PrimaryBlue.copy(alpha = 0.22f) else SurfaceHigh)
                                            .border(
                                                1.dp,
                                                if (scrubMode) PrimaryBlue.copy(alpha = 0.5f) else OutlineSoft,
                                                CircleShape
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                scrubMode = !scrubMode
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.GpsFixed,
                                                contentDescription = "Режим прицела",
                                                tint = if (scrubMode) PrimaryBlue else TextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                "Замер",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (scrubMode) PrimaryBlue else TextSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    IconButton(onClick = { showDatePicker = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Дата", tint = PrimaryBlue)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LegendToggleChip("Температура", Emerald, showTempLayer) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showTempLayer = !showTempLayer
                                }
                                LegendToggleChip("Нагрев", Emerald, showHeatingLayer) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showHeatingLayer = !showHeatingLayer
                                }
                                LegendToggleChip("Нет связи", Rose, showOfflineLayer) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showOfflineLayer = !showOfflineLayer
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TemperatureChart(
                                points = telemetry,
                                overviewPoints = overviewPoints,
                                historyStartMs = historyStartMs,
                                historyEndMs = historyEndMs,
                                periodKey = "${selectedHours}_${selectedDate}",
                                selectedDateLabel = selectedDate,
                                scrubMode = scrubMode,
                                showTemp = showTempLayer,
                                showHeating = showHeatingLayer,
                                showOffline = showOfflineLayer,
                                onResetTo24h = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDate = null
                                    selectedHours = 24
                                },
                                onLoadRange = { startIso, endIso -> api.fetchTelemetryRange(startIso, endIso) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    2 -> {
                        // Runtime & gas summary card
                        RuntimeStatsCard(
                            stats = stats,
                            activePeriod = selectedStatPeriod,
                            isAuth = status?.authenticated == true,
                            onSelectPeriod = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStatPeriod = it
                            },
                            onShiftMonth = { delta ->
                                val base = selectedStatsMonth ?: stats?.selectedMonth ?: return@RuntimeStatsCard
                                val curYm = java.time.YearMonth.now()
                                val nextYm = runCatching { java.time.YearMonth.parse(base).plusMonths(delta.toLong()) }.getOrNull()
                                    ?: return@RuntimeStatsCard
                                if (nextYm.isAfter(curYm)) return@RuntimeStatsCard
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextKey = nextYm.toString()
                                selectedStatsMonth = nextKey
                                selectedStatPeriod = "month"
                                reloadStats(selectedDate, nextKey)
                            },
                            onSelectDay = { dateStr ->
                                // Keep summary scrubbing purely local; only sync when opening chart tab
                                selectedStatPeriod = "day"
                            },
                            onOpenDayChart = { dateStr ->
                                selectedDate = dateStr
                                selectedStatsMonth = dateStr.take(7)
                                selectedHours = null
                                selectedStatPeriod = "day"
                                goToTab(1)
                            },
                            onUpdateGas = { rate, tariff ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    api.sendControl(gasM3PerHour = rate, gasTariff = tariff)
                                        .onSuccess { reloadStats(selectedDate, selectedStatsMonth) }
                                }
                            }
                        )
                    }

                    else -> {
                        ActionsLogTab(
                            logs = logs,
                            onRefresh = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                reloadLogs()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(92.dp).navigationBarsPadding())
                    }
                }
            }
            }
            FloatingTabBar(
                activeTab = activeTab,
                indicatorPosition = { indicatorPos.value.coerceIn(0f, 3f) },
                onSelect = { next -> goToTab(next) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showLoginDialog) {
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var loginErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Вход в управление", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    loginErr?.let { Text(it, color = Rose, fontSize = 12.sp) }
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Логин") }, singleLine = true)
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Пароль") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            api.login(user, pass)
                                .onSuccess { showLoginDialog = false; reloadAll() }
                                .onFailure { loginErr = it.message }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = OnPrimaryBlue)
                ) { Text("Войти") }
            },
            dismissButton = {
                TextButton(onClick = { showLoginDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val dt = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
                        val picked = dt.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        selectedDate = picked
                        selectedStatsMonth = picked.take(7)
                        selectedHours = null
                    }
                    showDatePicker = false
                }) { Text("Выбрать") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
    initialUrl: String,
    uiScale: Float,
    themeId: String,
    onThemeSelect: (String) -> Unit,
    onPreviewScaleChange: (Float) -> Unit,
    onCommitScale: (Float) -> Unit,
    onSaveUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pal = LocalBoilerPalette.current
    var urlInput by remember { mutableStateOf(initialUrl) }
    var isDraggingScale by remember { mutableStateOf(false) }
    var sliderScale by remember { mutableStateOf(uiScale) }
    var snappedCenter by remember { mutableStateOf(abs(uiScale - 1.0f) < 0.005f) }
    LaunchedEffect(uiScale) {
        if (!isDraggingScale) sliderScale = uiScale
    }

    // Xiaomi-brightness behavior: fade out backdrop and dialog chrome while dragging scale slider
    val backdropAlpha by animateFloatAsState(
        targetValue = if (isDraggingScale) 0f else 0.58f,
        animationSpec = tween(160),
        label = "settingsBackdrop"
    )
    val chromeAlpha by animateFloatAsState(
        targetValue = if (isDraggingScale) 0f else 1f,
        animationSpec = tween(140),
        label = "settingsChrome"
    )
    val pillBgAlpha by animateFloatAsState(
        targetValue = if (isDraggingScale) 0.98f else 0f,
        animationSpec = tween(120),
        label = "sliderPillBg"
    )
    val percent = (sliderScale * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(pal.backdropColor.copy(alpha = backdropAlpha)) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isDraggingScale
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .clip(RoundedCornerShape(28.dp))
                .drawBehind {
                    drawRect(pal.card.copy(alpha = chromeAlpha))
                    val strokePx = 1.dp.toPx()
                    drawRoundRect(
                        color = pal.outline.copy(alpha = chromeAlpha * pal.outline.alpha),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                        style = Stroke(width = strokePx)
                    )
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Настройки",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.graphicsLayer { alpha = chromeAlpha }
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Адрес сервера") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha }
            )

            // Curated theme picker matching the clean minimalist pill style
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Тема оформления", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoilerThemeOptions.forEach { opt ->
                        val active = themeId == opt.id
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) PrimaryBlue.copy(alpha = 0.16f) else SurfaceHigh)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) PrimaryBlue else OutlineSoft,
                                    shape = CircleShape
                                )
                                .clickable(enabled = !isDraggingScale) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThemeSelect(opt.id)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(opt.swatchBg)
                                    .border(1.dp, OutlineSoft, CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.5f)
                                        .align(Alignment.CenterEnd)
                                        .background(opt.swatchAccent)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(opt.swatchDot)
                                )
                            }
                            Text(
                                opt.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) PrimaryBlue else TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Scale slider stays fully opaque in its own floating pill while everything else fades away
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .drawBehind {
                        if (pillBgAlpha > 0.01f) {
                            drawRect(pal.sliderPillBg.copy(alpha = pillBgAlpha))
                            drawRoundRect(
                                color = pal.primary.copy(alpha = pillBgAlpha * 0.55f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Масштаб интерфейса", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                    Text(
                        "$percent%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
                Slider(
                    value = sliderScale,
                    onValueChange = { raw ->
                        isDraggingScale = true
                        val clamped = raw.coerceIn(0.75f, 1.30f)
                        val nearOne = abs(clamped - 1.0f) < 0.014f
                        if (nearOne && !snappedCenter) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        snappedCenter = nearOne
                        val smooth = if (nearOne) 1.0f else clamped
                        sliderScale = smooth
                        onPreviewScaleChange(smooth)
                    },
                    onValueChangeFinished = {
                        isDraggingScale = false
                        val finalScale = if (abs(sliderScale - 1.0f) < 0.014f) 1.0f else (sliderScale * 100f).roundToInt() / 100f
                        sliderScale = finalScale
                        onCommitScale(finalScale)
                    },
                    valueRange = 0.75f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = PrimaryBlue,
                        activeTrackColor = PrimaryBlue,
                        inactiveTrackColor = SurfaceHigh
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = chromeAlpha },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Потяните ползунок для предпросмотра", fontSize = 11.sp, color = TextSubtle)
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sliderScale = 1.0f
                            onCommitScale(1.0f)
                        },
                        enabled = !isDraggingScale && abs(sliderScale - 1.0f) > 0.005f,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("100%", fontSize = 11.sp, color = if (abs(sliderScale - 1.0f) > 0.005f) PrimaryBlue else TextDisabled)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDraggingScale
                ) { Text("Закрыть") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSaveUrl(urlInput) },
                    enabled = !isDraggingScale,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = OnPrimaryBlue)
                ) { Text("Сохранить") }
            }
        }
    }
}

@Composable
fun M3Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(SurfaceCard)
            .border(1.dp, OutlineSoft, RoundedCornerShape(28.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun ModeSegmentedSelector(current: String, enabled: Boolean, onSelect: (String) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val modes = listOf("auto" to "Авто", "force_on" to "Вкл", "force_off" to "Выкл")
    val activeIdx = modes.indexOfFirst { it.first == current }.coerceAtLeast(0)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SurfaceHigh)
            .border(1.dp, OutlineSoft, CircleShape)
            .padding(4.dp)
    ) {
        val segWidth = maxWidth / 3f
        val offset by animateDpAsState(
            targetValue = segWidth * activeIdx,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "slider"
        )
        val sliderColor by animateColorAsState(
            targetValue = when (activeIdx) {
                1 -> Emerald.copy(alpha = 0.22f)
                2 -> Rose.copy(alpha = 0.22f)
                else -> PrimaryBlue.copy(alpha = 0.22f)
            },
            animationSpec = tween(250),
            label = "sliderColor"
        )
        Box(
            modifier = Modifier
                .offset(x = offset)
                .width(segWidth)
                .height(38.dp)
                .clip(CircleShape)
                .background(sliderColor)
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { i, (key, label) ->
                val activeColor = when (i) {
                    1 -> Emerald
                    2 -> Rose
                    else -> PrimaryBlue
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(CircleShape)
                        .clickable(enabled = enabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(key)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (i == activeIdx) activeColor else TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun TempStepper(label: String, value: Double, enabled: Boolean, modifier: Modifier = Modifier, onStep: (Double) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = modifier) {
        Text(label, fontSize = 12.sp, color = TextMuted)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceHigh)
                .border(1.dp, OutlineSoft, RoundedCornerShape(16.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStep(-0.5)
                },
                enabled = enabled,
                modifier = Modifier.size(32.dp)
            ) {
                Text("−", fontSize = 18.sp, color = TextPrimary)
            }
            Text(String.format("%.1f", value), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStep(0.5)
                },
                enabled = enabled,
                modifier = Modifier.size(32.dp)
            ) {
                Text("+", fontSize = 18.sp, color = TextPrimary)
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceHigh.copy(alpha = 0.7f))
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            title,
            fontSize = 13.sp,
            color = if (enabled) TextSecondary else TextMuted.copy(alpha = 0.7f),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnPrimaryBlue,
                checkedTrackColor = PrimaryBlue,
                checkedBorderColor = PrimaryBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceCard,
                uncheckedBorderColor = TextMuted,
                disabledCheckedThumbColor = OnPrimaryBlue.copy(alpha = 0.45f),
                disabledCheckedTrackColor = PrimaryBlue.copy(alpha = 0.35f),
                disabledCheckedBorderColor = PrimaryBlue.copy(alpha = 0.25f),
                disabledUncheckedThumbColor = TextDisabled,
                disabledUncheckedTrackColor = SurfaceCard.copy(alpha = 0.45f),
                disabledUncheckedBorderColor = OutlineSoft
            )
        )
    }
}

private fun pickNiceTimeStepMs(visSpanMs: Long, targetTicks: Int = 5): Long {
    val candidates = longArrayOf(
        60_000L, 2 * 60_000L, 5 * 60_000L, 10 * 60_000L, 15 * 60_000L, 30 * 60_000L,
        3_600_000L, 2 * 3_600_000L, 3 * 3_600_000L, 4 * 3_600_000L,
        6 * 3_600_000L, 12 * 3_600_000L, 24 * 3_600_000L
    )
    val ideal = (visSpanMs / targetTicks.coerceAtLeast(2)).coerceAtLeast(60_000L)
    return candidates.firstOrNull { it >= ideal } ?: candidates.last()
}

private fun computeTimeTicks(visStartMs: Long, visEndMs: Long, zone: ZoneId): List<Long> {
    val span = (visEndMs - visStartMs).coerceAtLeast(1L)
    val stepMs = pickNiceTimeStepMs(span, targetTicks = 4)
    val startDayStartMs = Instant.ofEpochMilli(visStartMs)
        .atZone(zone)
        .toLocalDate()
        .atStartOfDay(zone)
        .toInstant()
        .toEpochMilli()
    val offsetFromDay = (visStartMs - startDayStartMs).coerceAtLeast(0L)
    var tickMs = startDayStartMs + ((offsetFromDay + stepMs - 1) / stepMs) * stepMs
    val ticks = mutableListOf<Long>()
    while (tickMs <= visEndMs) {
        if (tickMs >= visStartMs) ticks.add(tickMs)
        tickMs += stepMs
    }
    if (ticks.isEmpty()) {
        ticks.add(visStartMs + span / 2L)
    }
    return ticks
}

@Composable
fun LegendToggleChip(label: String, color: Color, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) color.copy(alpha = 0.10f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (active) color else color.copy(alpha = 0.28f))
        )
        Text(
            label,
            fontSize = 11.sp,
            color = if (active) TextSecondary else TextSubtle,
            textDecoration = if (active) TextDecoration.None else TextDecoration.LineThrough,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun formatSpanRu(spanMs: Long): String {
    val hours = spanMs / 3_600_000.0
    return when {
        hours < 1.0 -> "${(spanMs / 60_000L).coerceAtLeast(1)} мин"
        hours < 48.0 -> if (hours < 10.0) String.format("%.1f ч", hours) else "${hours.roundToInt()} ч"
        else -> String.format("%.1f дн", hours / 24.0)
    }
}

@Composable
fun TemperatureChart(
    points: List<TelemetryPoint>,
    overviewPoints: List<TelemetryPoint> = emptyList(),
    historyStartMs: Long = 0L,
    historyEndMs: Long = 0L,
    periodKey: String = "",
    selectedDateLabel: String? = null,
    scrubMode: Boolean = false,
    showTemp: Boolean = true,
    showHeating: Boolean = true,
    showOffline: Boolean = true,
    onResetTo24h: () -> Unit = {},
    onLoadRange: (suspend (String, String) -> List<TelemetryPoint>)? = null,
    modifier: Modifier = Modifier
) {
    if (points.size < 2 && overviewPoints.size < 2) {
        Box(modifier.height(230.dp), contentAlignment = Alignment.Center) {
            Text("Нет данных за выбранный период", color = TextSubtle, fontSize = 12.sp)
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val ctx = LocalContext.current
    val chartTypeface = remember(ctx) { ResourcesCompat.getFont(ctx, R.font.onest_regular) }
    val density = LocalDensity.current
    val pal = LocalBoilerPalette.current
    val yTextPaint = remember(chartTypeface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = chartTypeface
            textAlign = android.graphics.Paint.Align.LEFT
        }
    }
    val xTextPaint = remember(chartTypeface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = chartTypeface
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val badgePaint = remember(chartTypeface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = chartTypeface
            textAlign = android.graphics.Paint.Align.LEFT
        }
    }
    val zone = remember { ZoneId.systemDefault() }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm").withZone(zone) }
    val timeSecFmt = remember { DateTimeFormatter.ofPattern("HH:mm:ss").withZone(zone) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd.MM").withZone(zone) }
    val fullFmt = remember { DateTimeFormatter.ofPattern("dd.MM, HH:mm").withZone(zone) }
    val fullSecFmt = remember { DateTimeFormatter.ofPattern("dd.MM, HH:mm:ss").withZone(zone) }

    val baseMapped = remember(points) {
        points.mapNotNull { p ->
            runCatching { Instant.parse(p.timestampIso).toEpochMilli() }.getOrNull()?.let { p to it }
        }
    }
    val overviewMapped = remember(overviewPoints) {
        overviewPoints.mapNotNull { p ->
            runCatching { Instant.parse(p.timestampIso).toEpochMilli() }.getOrNull()?.let { p to it }
        }
    }

    val baseStartMs = baseMapped.firstOrNull()?.second ?: overviewMapped.firstOrNull()?.second ?: 0L
    val baseEndMs = baseMapped.lastOrNull()?.second ?: overviewMapped.lastOrNull()?.second ?: (baseStartMs + 1L)
    val worldStartMs = minOf(if (historyStartMs > 0L) historyStartMs else baseStartMs, baseStartMs, overviewMapped.firstOrNull()?.second ?: baseStartMs)
    val worldEndMs = maxOf(if (historyEndMs > 0L) historyEndMs else baseEndMs, baseEndMs, overviewMapped.lastOrNull()?.second ?: baseEndMs)
    val worldSpanMs = (worldEndMs - worldStartMs).coerceAtLeast(300_000L)

    // Absolute epoch window: zoom in to 5 min or zoom out freely to the entire recorded DB history!
    var viewStartMs by remember(periodKey) { mutableStateOf(baseStartMs) }
    var viewEndMs by remember(periodKey) { mutableStateOf(baseEndMs) }
    var isCustomWindow by remember(periodKey) { mutableStateOf(false) }
    var selectedMs by remember(periodKey) { mutableStateOf<Long?>(null) }

    // Follow live 24h window when not zoomed/panned manually
    LaunchedEffect(baseStartMs, baseEndMs, isCustomWindow) {
        if (!isCustomWindow && baseEndMs > baseStartMs) {
            viewStartMs = baseStartMs
            viewEndMs = baseEndMs
        }
    }

    var detailMapped by remember(periodKey) { mutableStateOf<List<Pair<TelemetryPoint, Long>>>(emptyList()) }
    var detailStartMs by remember(periodKey) { mutableStateOf(0L) }
    var detailEndMs by remember(periodKey) { mutableStateOf(0L) }
    var isLoadingDetail by remember(periodKey) { mutableStateOf(false) }
    var lastFetchAtMs by remember(periodKey) { mutableStateOf(0L) }

    val visStartMs = viewStartMs.coerceIn(worldStartMs, (worldEndMs - 300_000L).coerceAtLeast(worldStartMs))
    val visEndMs = viewEndMs.coerceIn((visStartMs + 300_000L).coerceAtMost(worldEndMs), worldEndMs)
    val visSpanMs = (visEndMs - visStartMs).coerceAtLeast(1L)

    val hasSharpDetail = detailMapped.size >= 2 &&
        detailStartMs <= visStartMs &&
        detailEndMs >= visEndMs &&
        (detailEndMs - detailStartMs) <= visSpanMs * 2L

    // Throttled HD refetch (never starves during continuous pinch/pan!)
    LaunchedEffect(periodKey, visStartMs, visEndMs, isCustomWindow) {
        if (!isCustomWindow || onLoadRange == null) {
            isLoadingDetail = false
            return@LaunchedEffect
        }
        if (hasSharpDetail) {
            isLoadingDetail = false
            return@LaunchedEffect
        }
        val elapsed = System.currentTimeMillis() - lastFetchAtMs
        if (elapsed < 130L) delay(130L - elapsed)

        lastFetchAtMs = System.currentTimeMillis()
        val reqPad = (visSpanMs * 0.35).toLong()
        val reqStart = (visStartMs - reqPad).coerceAtLeast(worldStartMs)
        val reqEnd = (visEndMs + reqPad).coerceAtMost(worldEndMs)
        isLoadingDetail = true
        runCatching {
            onLoadRange(
                Instant.ofEpochMilli(reqStart).toString(),
                Instant.ofEpochMilli(reqEnd).toString()
            )
        }.onSuccess { fetched ->
            val mapped = fetched.mapNotNull { p ->
                runCatching { Instant.parse(p.timestampIso).toEpochMilli() }.getOrNull()?.let { p to it }
            }
            if (mapped.size >= 2) {
                detailMapped = mapped
                detailStartMs = reqStart
                detailEndMs = reqEnd
            }
        }
        isLoadingDetail = false
    }

    // Pick sharpest covering dataset (instant 0ms zoom-out via overviewPoints!)
    val chosenSource = remember(detailMapped, baseMapped, overviewMapped, detailStartMs, detailEndMs, baseStartMs, baseEndMs, visStartMs, visEndMs, visSpanMs) {
        when {
            detailMapped.size >= 2 && detailStartMs <= visStartMs && detailEndMs >= visEndMs &&
                (detailEndMs - detailStartMs) <= visSpanMs * 3L -> detailMapped
            baseMapped.size >= 2 && baseStartMs <= visStartMs && baseEndMs >= visEndMs -> baseMapped
            overviewMapped.size >= 2 -> overviewMapped
            else -> baseMapped
        }
    }

    val activePointsWithMs = remember(chosenSource, visStartMs, visEndMs) {
        if (chosenSource.isEmpty()) emptyList()
        else {
            val firstIdx = chosenSource.indexOfFirst { it.second >= visStartMs }.let {
                if (it == -1) 0 else (it - 1).coerceAtLeast(0)
            }
            val lastIdx = chosenSource.indexOfLast { it.second <= visEndMs }.let {
                if (it == -1) chosenSource.lastIndex else (it + 1).coerceAtMost(chosenSource.lastIndex)
            }
            val sliced = if (firstIdx <= lastIdx) chosenSource.subList(firstIdx, lastIdx + 1) else chosenSource
            // Guard against stretching 2 coarse points diagonally across the screen during deep zoom
            if (sliced.size >= 6 || !isCustomWindow) sliced else chosenSource
        }
    }

    val renderPoints = remember(activePointsWithMs) { activePointsWithMs.map { it.first } }
    val renderMs = remember(activePointsWithMs) { activePointsWithMs.map { it.second } }

    fun findClosestIdx(targetMs: Long, msList: List<Long>): Int {
        if (msList.isEmpty()) return 0
        var lo = 0
        var hi = msList.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (msList[mid] < targetMs) lo = mid + 1 else hi = mid
        }
        if (lo > 0 && abs(msList[lo - 1] - targetMs) < abs(msList[lo] - targetMs)) return lo - 1
        return lo
    }

    val selectedIdx = remember(selectedMs, renderMs) {
        selectedMs?.let { target ->
            if (renderMs.isEmpty()) null else findClosestIdx(target, renderMs)
        }
    }

    val latestRenderCount by rememberUpdatedState(renderPoints.size)
    val latestVisStartMs by rememberUpdatedState(visStartMs)
    val latestVisEndMs by rememberUpdatedState(visEndMs)
    val latestVisSpanMs by rememberUpdatedState(visSpanMs)
    val latestWorldStartMs by rememberUpdatedState(worldStartMs)
    val latestWorldEndMs by rememberUpdatedState(worldEndMs)
    val latestWorldSpanMs by rememberUpdatedState(worldSpanMs)
    val latestRenderMs by rememberUpdatedState(renderMs)
    val latestScrubMode by rememberUpdatedState(scrubMode)

    val visibleTemps = remember(activePointsWithMs, visStartMs, visEndMs) {
        activePointsWithMs.filter { it.second in visStartMs..visEndMs }.mapNotNull { it.first.temp }
            .ifEmpty { activePointsWithMs.mapNotNull { it.first.temp } }
    }
    val rawMin = visibleTemps.minOrNull() ?: 0.0
    val rawMax = visibleTemps.maxOrNull() ?: 1.0
    // Minimum ±0.25 °C pad prevents identical repeated Y-axis ticks on flat segments
    val pad = ((rawMax - rawMin) * 0.18).coerceAtLeast(0.25)
    val minT = rawMin - pad
    val maxT = rawMax + pad

    val visSpanHours = visSpanMs / 3_600_000.0
    val showDateOnly = visSpanHours > 96.0
    val showDateTime = visSpanHours > 26.0 && !showDateOnly
    val showSeconds = visSpanMs < 30 * 60_000L
    val timeTicks = remember(visStartMs, visEndMs, zone) { computeTimeTicks(visStartMs, visEndMs, zone) }
    val useDetail = hasSharpDetail

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(216.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    // Single tap pins crosshair cleanly anywhere in column; double tap zooms 4x / resets to 24h
                    .pointerInput(periodKey) {
                        detectTapGestures(
                            onTap = { offset ->
                                val msList = latestRenderMs
                                if (msList.size < 2) return@detectTapGestures
                                val leftPad = 46.dp.toPx()
                                val rightPad = 10.dp.toPx()
                                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val frac = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                                val targetMs = latestVisStartMs + (frac * latestVisSpanMs).toLong()
                                val idx = findClosestIdx(targetMs, msList)
                                selectedMs = msList[idx]
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDoubleTap = { offset ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val leftPad = 46.dp.toPx()
                                val rightPad = 10.dp.toPx()
                                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val anchor = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                                if (isCustomWindow) {
                                    isCustomWindow = false
                                    detailMapped = emptyList()
                                    onResetTo24h()
                                } else {
                                    val curSpan = latestVisSpanMs
                                    val targetSpan = (curSpan / 4L).coerceAtLeast(300_000L)
                                    val anchorMs = latestVisStartMs + (anchor * curSpan).toLong()
                                    val ns = (anchorMs - (anchor * targetSpan).toLong())
                                        .coerceIn(latestWorldStartMs, (latestWorldEndMs - targetSpan).coerceAtLeast(latestWorldStartMs))
                                    viewStartMs = ns
                                    viewEndMs = (ns + targetSpan).coerceAtMost(latestWorldEndMs)
                                    isCustomWindow = true
                                }
                            }
                        )
                    }
                    // Pinch-to-zoom (2 fingers across entire history), long-press precision scrub, scrubMode drag, or free pan
                    .pointerInput(periodKey) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val leftPad = 46.dp.toPx()
                            val rightPad = 10.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            var lastScrubIdx = -1

                            fun snapToX(x: Float) {
                                val msList = latestRenderMs
                                if (latestRenderCount >= 2 && msList.isNotEmpty()) {
                                    val frac = ((x - leftPad) / chartW).coerceIn(0f, 1f)
                                    val targetMs = latestVisStartMs + (frac * latestVisSpanMs).toLong()
                                    val idx = findClosestIdx(targetMs, msList)
                                    selectedMs = msList[idx]
                                    if (idx != lastScrubIdx) {
                                        lastScrubIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }

                            var isZooming = false
                            var isScrubbing = false
                            var isPanning = false

                            // Long-press triggers haptic precision scrub mode immediately
                            if (!latestScrubMode) {
                                val holdResult = withTimeoutOrNull(320L) {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val pressed = ev.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) return@withTimeoutOrNull "up"
                                        if (pressed.size >= 2) return@withTimeoutOrNull "pinch"
                                        val ch = pressed.first()
                                        if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                            return@withTimeoutOrNull "move"
                                        }
                                    }
                                }
                                if (holdResult == "up") return@awaitEachGesture
                                if (holdResult == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isScrubbing = true
                                    snapToX(down.position.x)
                                } else if (holdResult == "pinch") {
                                    isZooming = true
                                }
                            }

                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                if (pressed.size >= 2) {
                                    isZooming = true
                                    isScrubbing = false
                                    isPanning = false
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)
                                    val anchor = ((centroid.x - leftPad) / chartW).coerceIn(0f, 1f)

                                    val curStart = latestVisStartMs
                                    val curSpan = latestVisSpanMs.coerceAtLeast(300_000L)
                                    val newSpan = (curSpan / zoomChange).toLong().coerceIn(300_000L, latestWorldSpanMs)
                                    val anchorMs = curStart + (anchor * curSpan).toLong()
                                    val panMs = ((panChange.x / chartW) * newSpan).toLong()
                                    val newStart = (anchorMs - (anchor * newSpan).toLong() - panMs)
                                        .coerceIn(latestWorldStartMs, (latestWorldEndMs - newSpan).coerceAtLeast(latestWorldStartMs))

                                    viewStartMs = newStart
                                    viewEndMs = (newStart + newSpan).coerceAtMost(latestWorldEndMs)
                                    isCustomWindow = true
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (!isZooming) {
                                    val ch = pressed.first()
                                    val dx = ch.position.x - ch.previousPosition.x
                                    val dy = ch.position.y - ch.previousPosition.y
                                    if (!isPanning && !isScrubbing && (abs(dx) > 4f || abs(dy) > 4f)) {
                                        if (abs(dx) > abs(dy) * 1.05f) {
                                            if (latestScrubMode) {
                                                isScrubbing = true
                                            } else {
                                                isPanning = true
                                            }
                                        }
                                    }
                                    if (isScrubbing) {
                                        snapToX(ch.position.x)
                                        ch.consume()
                                    } else if (isPanning) {
                                        val curSpan = latestVisSpanMs
                                        val shiftMs = -((dx / chartW) * curSpan).toLong()
                                        val newStart = (latestVisStartMs + shiftMs)
                                            .coerceIn(latestWorldStartMs, (latestWorldEndMs - curSpan).coerceAtLeast(latestWorldStartMs))
                                        viewStartMs = newStart
                                        viewEndMs = (newStart + curSpan).coerceAtMost(latestWorldEndMs)
                                        isCustomWindow = true
                                        ch.consume()
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                val leftPad = 46.dp.toPx()
                val rightPad = 10.dp.toPx()
                val bottomPad = if (showDateTime) 34.dp.toPx() else 22.dp.toPx()
                val topPad = 8.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - bottomPad - topPad).coerceAtLeast(1f)
                val xOfMs = { ms: Long ->
                    leftPad + ((ms - visStartMs).toFloat() / visSpanMs.toFloat()) * chartW
                }
                val bucketPx = if (renderMs.size >= 2) {
                    val avgStepMs = ((renderMs.last() - renderMs.first()).toFloat() / (renderMs.size - 1)).coerceAtLeast(1f)
                    (avgStepMs / visSpanMs.toFloat()) * chartW
                } else {
                    2f
                }

                val mutedArgb = pal.textMuted.toArgb()
                yTextPaint.color = mutedArgb
                yTextPaint.textSize = 10.sp.toPx()
                xTextPaint.color = mutedArgb
                xTextPaint.textSize = 10.sp.toPx()
                badgePaint.color = pal.primary.copy(alpha = 0.92f).toArgb()
                badgePaint.textSize = 9.sp.toPx()

                // Axis hairlines
                drawLine(
                    color = pal.axisLine,
                    start = Offset(leftPad, topPad),
                    end = Offset(leftPad, topPad + chartH),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = pal.axisLine,
                    start = Offset(leftPad, topPad + chartH),
                    end = Offset(size.width - rightPad, topPad + chartH),
                    strokeWidth = 1.dp.toPx()
                )

                // Horizontal grid lines + Y-axis major & minor ticks ("чёрточки") + temperature labels
                val ySteps = 4
                for (i in 0..ySteps) {
                    val frac = i / ySteps.toFloat()
                    val y = topPad + chartH * (1f - frac)
                    drawLine(
                        color = pal.gridLine,
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    if (showTemp && visibleTemps.isNotEmpty()) {
                        // Major tick mark
                        drawLine(
                            color = pal.textMuted.copy(alpha = 0.6f),
                            start = Offset(leftPad - 5.dp.toPx(), y),
                            end = Offset(leftPad, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        val tempVal = minT + (maxT - minT) * frac
                        drawContext.canvas.nativeCanvas.drawText(
                            String.format("%.1f°", tempVal),
                            2.dp.toPx(),
                            y + 3.5.dp.toPx(),
                            yTextPaint
                        )
                        // Intermediate minor tick marks between major temperature lines (25%, 50%, 75%)
                        if (i < ySteps) {
                            val nextY = topPad + chartH * (1f - (i + 1) / ySteps.toFloat())
                            for (s in 1..3) {
                                val subY = y + (nextY - y) * s / 4f
                                val tickLen = if (s == 2) 4.dp.toPx() else 2.2.dp.toPx()
                                val tickAlpha = if (s == 2) 0.42f else 0.24f
                                drawLine(
                                    color = pal.textMuted.copy(alpha = tickAlpha),
                                    start = Offset(leftPad - tickLen, subY),
                                    end = Offset(leftPad, subY),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                    }
                }

                // Vertical time grid lines + major & halfway minor tick marks + centered labels
                val minLabelGapPx = if (showSeconds) 58.dp.toPx() else 44.dp.toPx()
                var lastDrawnLabelX = Float.NEGATIVE_INFINITY
                var prevTickX: Float? = null
                for (tickMs in timeTicks) {
                    val x = xOfMs(tickMs)
                    if (x < leftPad - 1f || x > size.width - rightPad + 1f) continue
                    drawLine(
                        color = pal.gridLine,
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + chartH),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = pal.textMuted.copy(alpha = 0.5f),
                        start = Offset(x, topPad + chartH),
                        end = Offset(x, topPad + chartH + 5.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                    prevTickX?.let { px ->
                        val midX = (px + x) / 2f
                        drawLine(
                            color = pal.textMuted.copy(alpha = 0.28f),
                            start = Offset(midX, topPad + chartH),
                            end = Offset(midX, topPad + chartH + 3.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    prevTickX = x
                    if (x - lastDrawnLabelX >= minLabelGapPx) {
                        val halfW = if (showSeconds) 24.dp.toPx() else 18.dp.toPx()
                        val drawX = x.coerceIn(leftPad + halfW * 0.4f, (size.width - rightPad - halfW * 0.4f).coerceAtLeast(leftPad))
                        val inst = Instant.ofEpochMilli(tickMs)
                        if (showDateOnly) {
                            drawContext.canvas.nativeCanvas.drawText(
                                dateFmt.format(inst), drawX, topPad + chartH + 16.dp.toPx(), xTextPaint
                            )
                        } else if (showDateTime) {
                            drawContext.canvas.nativeCanvas.drawText(
                                dateFmt.format(inst), drawX, topPad + chartH + 16.dp.toPx(), xTextPaint
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                timeFmt.format(inst), drawX, topPad + chartH + 29.dp.toPx(), xTextPaint
                            )
                        } else {
                            val fmt = if (showSeconds) timeSecFmt else timeFmt
                            drawContext.canvas.nativeCanvas.drawText(
                                fmt.format(inst), drawX, topPad + chartH + 16.dp.toPx(), xTextPaint
                            )
                        }
                        lastDrawnLabelX = drawX
                    }
                }

                clipRect(left = leftPad, top = topPad, right = size.width - rightPad, bottom = topPad + chartH) {
                    // Red offline background bands (exact real duration)
                    if (showOffline) {
                        var offStart: Int? = null
                        for (idx in renderPoints.indices) {
                            val isOff = renderPoints[idx].offline
                            if (isOff && offStart == null) {
                                offStart = idx
                            } else if (!isOff && offStart != null) {
                                val x0 = xOfMs(renderMs[offStart]) - bucketPx * 0.5f
                                val x1 = xOfMs(renderMs[idx]) - bucketPx * 0.5f
                                drawRect(
                                    color = pal.rose.copy(alpha = 0.28f),
                                    topLeft = Offset(x0, topPad),
                                    size = Size((x1 - x0).coerceAtLeast(1f), chartH)
                                )
                                offStart = null
                            }
                        }
                        if (offStart != null && renderPoints.isNotEmpty()) {
                            val x0 = xOfMs(renderMs[offStart]) - bucketPx * 0.5f
                            val x1 = xOfMs(renderMs.last()) + bucketPx * 0.5f
                            drawRect(
                                color = pal.rose.copy(alpha = 0.28f),
                                topLeft = Offset(x0, topPad),
                                size = Size((x1 - x0).coerceAtLeast(1f), chartH)
                            )
                        }
                    }

                    // Green heating background bands
                    if (showHeating) {
                        var runStart: Int? = null
                        for (idx in renderPoints.indices) {
                            val on = !renderPoints[idx].offline && renderPoints[idx].boilerOn
                            if (on && runStart == null) {
                                runStart = idx
                            } else if (!on && runStart != null) {
                                val x0 = xOfMs(renderMs[runStart]) - bucketPx * 0.5f
                                val x1 = xOfMs(renderMs[idx]) - bucketPx * 0.5f
                                drawRect(
                                    color = pal.emerald.copy(alpha = 0.14f),
                                    topLeft = Offset(x0, topPad),
                                    size = Size((x1 - x0).coerceAtLeast(1f), chartH)
                                )
                                runStart = null
                            }
                        }
                        if (runStart != null && renderPoints.isNotEmpty()) {
                            val x0 = xOfMs(renderMs[runStart]) - bucketPx * 0.5f
                            val x1 = xOfMs(renderMs.last()) + bucketPx * 0.5f
                            drawRect(
                                color = pal.emerald.copy(alpha = 0.14f),
                                topLeft = Offset(x0, topPad),
                                size = Size((x1 - x0).coerceAtLeast(1f), chartH)
                            )
                        }
                    }

                    // Smooth cubic Bezier curve styled exactly like the widget (mint/rose + dashed baseline + glowing terminal dot)
                    if (showTemp) {
                        val firstVisTemp = visibleTemps.firstOrNull()
                        val lastVisTemp = visibleTemps.lastOrNull()
                        val lastIsOn = renderPoints.lastOrNull { !it.offline }?.boilerOn == true
                        val curveColor = if (lastIsOn || (firstVisTemp != null && lastVisTemp != null && lastVisTemp >= firstVisTemp)) {
                            pal.emerald
                        } else {
                            pal.rose
                        }

                        if (firstVisTemp != null) {
                            val baseNorm = ((firstVisTemp - minT) / (maxT - minT)).toFloat().coerceIn(0f, 1f)
                            val baseY = topPad + chartH * (1f - baseNorm)
                            drawLine(
                                color = pal.axisLine,
                                start = Offset(leftPad, baseY),
                                end = Offset(size.width - rightPad, baseY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                            )
                        }

                        var latestDot: Offset? = null
                        val segment = mutableListOf<Offset>()
                        fun flushSegment() {
                            if (segment.isEmpty()) return
                            if (segment.size == 1) {
                                latestDot = segment.first()
                                drawCircle(color = curveColor, radius = 2.8.dp.toPx(), center = segment.first())
                            } else {
                                val linePath = Path()
                                val fillPath = Path()
                                segment.forEachIndexed { i, pt ->
                                    if (i == 0) {
                                        linePath.moveTo(pt.x, pt.y)
                                        fillPath.moveTo(pt.x, topPad + chartH)
                                        fillPath.lineTo(pt.x, pt.y)
                                    } else {
                                        val prev = segment[i - 1]
                                        val midX = (prev.x + pt.x) / 2f
                                        linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                        fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                    }
                                }
                                fillPath.lineTo(segment.last().x, topPad + chartH)
                                fillPath.close()
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        listOf(curveColor.copy(alpha = 0.30f), Color.Transparent),
                                        startY = topPad,
                                        endY = topPad + chartH
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = curveColor,
                                    style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round)
                                )
                                latestDot = segment.last()
                            }
                            segment.clear()
                        }

                        for (idx in renderPoints.indices) {
                            val p = renderPoints[idx]
                            val t = p.temp
                            if (p.offline || t == null) {
                                flushSegment()
                            } else {
                                val normY = ((t - minT) / (maxT - minT)).toFloat().coerceIn(0f, 1f)
                                val y = topPad + chartH * (1f - normY)
                                segment.add(Offset(xOfMs(renderMs[idx]), y))
                            }
                        }
                        flushSegment()

                        latestDot?.let { dot ->
                            drawCircle(color = curveColor.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = dot)
                            drawCircle(color = curveColor, radius = 4.2.dp.toPx(), center = dot)
                        }
                    }

                    // Crosshair for selected point (vertical + subtle horizontal line + glowing dot)
                    selectedIdx?.let { idx ->
                        if (idx in renderPoints.indices) {
                            val p = renderPoints[idx]
                            val px = xOfMs(renderMs[idx])
                            val lineCol = if (p.offline) pal.rose.copy(alpha = 0.7f) else pal.primary.copy(alpha = 0.6f)
                            drawLine(
                                color = lineCol,
                                start = Offset(px, topPad),
                                end = Offset(px, topPad + chartH),
                                strokeWidth = 1.25.dp.toPx()
                            )
                            p.temp?.let { t ->
                                if (showTemp && !p.offline) {
                                    val normY = ((t - minT) / (maxT - minT)).toFloat().coerceIn(0f, 1f)
                                    val py = topPad + chartH * (1f - normY)
                                    drawLine(
                                        color = pal.primary.copy(alpha = 0.22f),
                                        start = Offset(leftPad, py),
                                        end = Offset(size.width - rightPad, py),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawCircle(color = pal.primary.copy(alpha = 0.28f), radius = 9.dp.toPx(), center = Offset(px, py))
                                    drawCircle(color = pal.primary, radius = 5.dp.toPx(), center = Offset(px, py))
                                    drawCircle(color = pal.card, radius = 2.5.dp.toPx(), center = Offset(px, py))
                                }
                            }
                        }
                    }

                    // Crisp dashed midnight (00:00) day dividers + top translucent date badges
                    if (visSpanMs > 6 * 3_600_000L) {
                        var dayCursor = Instant.ofEpochMilli(visStartMs)
                            .atZone(zone)
                            .toLocalDate()
                            .plusDays(1)
                            .atStartOfDay(zone)
                            .toInstant()
                            .toEpochMilli()
                        var lastBadgeX = Float.NEGATIVE_INFINITY
                        while (dayCursor < visEndMs) {
                            val px = xOfMs(dayCursor)
                            drawLine(
                                color = pal.primary.copy(alpha = 0.26f),
                                start = Offset(px, topPad),
                                end = Offset(px, topPad + chartH),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )
                            if (px - lastBadgeX >= 42.dp.toPx() && px <= size.width - rightPad - 32.dp.toPx()) {
                                val lbl = dateFmt.format(Instant.ofEpochMilli(dayCursor))
                                val tw = badgePaint.measureText(lbl)
                                val bx = (px + 3.dp.toPx()).coerceAtMost(size.width - rightPad - tw - 8.dp.toPx())
                                drawRoundRect(
                                    color = pal.card.copy(alpha = 0.86f),
                                    topLeft = Offset(bx, topPad + 3.dp.toPx()),
                                    size = Size(tw + 8.dp.toPx(), 15.dp.toPx()),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    lbl,
                                    bx + 4.dp.toPx(),
                                    topPad + 13.5.dp.toPx(),
                                    badgePaint
                                )
                                lastBadgeX = px
                            }
                            dayCursor += 86_400_000L
                        }
                    }
                }
            }

            // Show compact span reset pill inside chart when scrolled/zoomed and readout bar is busy
            if ((isCustomWindow || selectedDateLabel != null) && selectedIdx != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 50.dp, top = 4.dp)
                        .clip(CircleShape)
                        .background(SurfaceHigh.copy(alpha = 0.92f))
                        .border(1.dp, OutlineSoft, CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isCustomWindow = false
                            detailMapped = emptyList()
                            onResetTo24h()
                        }
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    val suffix = when {
                        isLoadingDetail -> " …"
                        useDetail -> " · HD"
                        else -> ""
                    }
                    Text(
                        "${formatSpanRu(visSpanMs)}$suffix · к 24ч",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryBlue
                    )
                }
            }
        }

        // Fixed readout bar below chart for cleaner top alignment
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceHigh.copy(alpha = if (selectedIdx != null) 0.92f else 0.45f))
                .border(1.dp, if (selectedIdx != null) OutlineSoft else Color.Transparent, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedIdx != null && selectedIdx in renderPoints.indices) {
                val p = renderPoints[selectedIdx]
                val fmt = if (showSeconds) fullSecFmt else fullFmt
                val tStr = runCatching { fmt.format(Instant.ofEpochMilli(renderMs[selectedIdx])) }.getOrDefault("")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(tStr, fontSize = 11.sp, color = TextMuted)
                    if (p.offline || p.temp == null) {
                        Text("Нет связи", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Rose)
                    } else {
                        Text(
                            String.format("%.1f °C", p.temp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (p.boilerOn) Emerald.copy(alpha = 0.18f) else pal.badgeBgDim)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (p.boilerOn) "Вкл" else "Выкл",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (p.boilerOn) Emerald else TextMuted
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val nextIdx = (selectedIdx - 1).coerceAtLeast(0)
                            selectedMs = renderMs[nextIdx]
                        },
                        enabled = selectedIdx > 0,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Предыдущая точка",
                            tint = if (selectedIdx > 0) TextPrimary else TextDisabled,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextIdx = (selectedIdx + 1).coerceAtMost(renderMs.lastIndex)
                            selectedMs = renderMs[nextIdx]
                        },
                        enabled = selectedIdx < renderMs.lastIndex,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Следующая точка",
                            tint = if (selectedIdx < renderMs.lastIndex) TextPrimary else TextDisabled,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { selectedMs = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Скрыть замер",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Text(
                    if (scrubMode) "Проведи пальцем по графику для замера" else "Тап или удержание — точный замер",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (scrubMode) PrimaryBlue.copy(alpha = 0.9f) else TextSubtle,
                    modifier = Modifier.weight(1f)
                )
                if (isCustomWindow || selectedDateLabel != null) {
                    val suffix = when {
                        isLoadingDetail -> " …"
                        useDetail -> " · HD"
                        else -> ""
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryBlue.copy(alpha = 0.16f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isCustomWindow = false
                                detailMapped = emptyList()
                                selectedMs = null
                                onResetTo24h()
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${formatSpanRu(visSpanMs)}$suffix · к 24ч",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private fun formatBurnHours(hours: Double): String {
    val totalMins = (hours * 60.0).roundToInt().coerceAtLeast(0)
    val h = totalMins / 60
    val m = totalMins % 60
    return if (h == 0) "$m мин" else String.format("%d ч %02d м", h, m)
}

private data class NavTabItem(
    val idx: Int,
    val label: String,
    val activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun FloatingTabBar(
    activeTab: Int,
    indicatorPosition: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavTabItem(0, "Главная", Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
            NavTabItem(1, "График", Icons.Rounded.AreaChart, Icons.Outlined.AreaChart),
            NavTabItem(2, "Сводка", Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard),
            NavTabItem(3, "Действия", Icons.Rounded.History, Icons.Outlined.History)
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val pal = LocalBoilerPalette.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(34.dp))
                .background(pal.tabBarBg)
                .border(1.dp, pal.tabBarBorder, RoundedCornerShape(34.dp))
                .padding(6.dp)
        ) {
            val density = LocalDensity.current
            val tabWidth = maxWidth / items.size
            val tabWidthPx = with(density) { tabWidth.toPx() }
            // Pure GPU translation locked 1:1 to HorizontalPager scroll offset — zero layout passes, never teleports!
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .height(58.dp)
                    .graphicsLayer {
                        translationX = (indicatorPosition() * tabWidthPx).roundToInt().toFloat()
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(pal.tabPillBg)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    val selected = activeTab == item.idx
                    val tint by animateColorAsState(
                        targetValue = if (selected) pal.tabActiveFg else pal.tabInactiveFg,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "tabTint_${item.idx}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.07f else 0.96f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "tabScale_${item.idx}"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(item.idx) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            if (selected) item.activeIcon else item.inactiveIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            item.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuntimeStatsCard(
    stats: BoilerStats?,
    activePeriod: String,
    isAuth: Boolean,
    onSelectPeriod: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (String) -> Unit,
    onOpenDayChart: (String) -> Unit = {},
    onUpdateGas: (Double, Double) -> Unit
) {
    var showGasConfig by remember { mutableStateOf(false) }
    val pal = LocalBoilerPalette.current
    var barMetric by remember { mutableStateOf("burn_hours") }
    var rateText by remember(stats?.gasM3PerHour) { mutableStateOf(stats?.gasM3PerHour?.toString() ?: "1.8") }
    var tariffText by remember(stats?.gasTariff) { mutableStateOf(stats?.gasTariff?.toString() ?: "7.5") }

    // Local selection inside the loaded month makes bar scrubbing & arrow stepping instant (zero network calls)
    val daily = stats?.daily.orEmpty()
    var localDayDate by remember(stats?.selectedMonth) { mutableStateOf<String?>(null) }
    LaunchedEffect(stats?.selectedDate, stats?.selectedMonth) {
        val sd = stats?.selectedDate
        if (sd != null && daily.any { it.date == sd }) {
            localDayDate = sd
        } else if (localDayDate == null || daily.none { it.date == localDayDate }) {
            localDayDate = daily.lastOrNull { it.observedHours > 0.0 }?.date ?: daily.lastOrNull()?.date
        }
    }

    val activeBarIdx = daily.indexOfFirst { it.date == localDayDate }.takeIf { it >= 0 }
        ?: daily.indexOfLast { it.observedHours > 0.0 }.takeIf { it >= 0 }
    val activeBarDay = activeBarIdx?.let { daily.getOrNull(it) }

    val period = when (activePeriod) {
        "day" -> activeBarDay ?: stats?.day
        "week" -> stats?.week
        "month" -> stats?.month
        else -> stats?.last24h
    }

    M3Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Сводка работы",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceHigh)
                    .border(1.dp, OutlineSoft, CircleShape)
                    .clickable { showGasConfig = !showGasConfig }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                val badge = if (stats != null) "${stats.gasM3PerHour} м³/ч · ${stats.gasTariff} ₽" else "1.8 м³/ч · 7.5 ₽"
                Text(badge, fontSize = 11.sp, color = TextSecondary, maxLines = 1, softWrap = false)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(SurfaceHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val dayLabel = (if (activePeriod == "day") activeBarDay?.label else stats?.day?.label) ?: "День"
            val monthLabel = stats?.month?.label ?: "Месяц"
            listOf(
                "last_24h" to "24ч",
                "day" to dayLabel,
                "week" to "7д",
                "month" to monthLabel
            ).forEach { (key, label) ->
                val active = activePeriod == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (active) PrimaryBlue.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { onSelectPeriod(key) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium,
                        color = if (active) PrimaryBlue else TextSecondary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }

        if (showGasConfig) {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceHigh.copy(alpha = 0.78f))
                    .border(1.dp, OutlineSoft, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("м³/ч", fontSize = 11.sp) },
                        singleLine = true,
                        enabled = isAuth,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tariffText,
                        onValueChange = { tariffText = it },
                        label = { Text("₽/м³", fontSize = 11.sp) },
                        singleLine = true,
                        enabled = isAuth,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isAuth) "Сохраняется на сервере" else "Войдите, чтобы изменить",
                        fontSize = 11.sp,
                        color = if (isAuth) TextMuted else PrimaryBlue
                    )
                    if (isAuth) {
                        Button(
                            onClick = {
                                val r = rateText.replace(',', '.').toDoubleOrNull()
                                val t = tariffText.replace(',', '.').toDoubleOrNull()
                                if (r != null && r in 0.1..20.0 && t != null && t in 0.0..500.0) {
                                    onUpdateGas(r, t)
                                    showGasConfig = false
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = OnPrimaryBlue)
                        ) { Text("Применить", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "НАРАБОТКА",
                value = period?.let { formatBurnHours(it.burnHours) } ?: "--",
                sub = period?.let { String.format("%.1f%% времени", it.dutyPct) } ?: "--",
                valueColor = Emerald,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = "ПУСКИ",
                value = period?.starts?.toString() ?: "--",
                sub = "включений",
                valueColor = PrimaryBlue,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "РАСХОД ГАЗА",
                value = period?.let { String.format("~%.2f м³", it.gasM3) } ?: "--",
                sub = "оценка",
                valueColor = Amber,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = "СТОИМОСТЬ",
                value = period?.let { "~${it.costRub.roundToInt()} ₽" } ?: "--",
                sub = period?.let { String.format("%.1f ₽ расчёт", it.costRub) } ?: "--",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Spacer(Modifier.height(10.dp))
        val meta = if (period != null) {
            val tPart = if (period.avgTemp != null) {
                String.format("Средняя %.1f °C (%.1f–%.1f°)", period.avgTemp, period.minTemp ?: 0.0, period.maxTemp ?: 0.0)
            } else "Нет данных"
            val covPart = if (period.observedHours >= 48.0) {
                String.format("%.1f дн.", period.observedHours / 24.0)
            } else {
                String.format("%.1f ч", period.observedHours)
            }
            "${period.label} · $tPart · охват $covPart"
        } else {
            "Загрузка сводки..."
        }
        Text(meta, fontSize = 11.sp, color = TextMuted)

        if (daily.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = pal.gridLine)
            Spacer(Modifier.height(10.dp))

            // Month navigation + metric toggle (FlowRow prevents squishing on large scale/narrow screens)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceHigh)
                        .border(1.dp, OutlineSoft, CircleShape)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Предыдущий месяц",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        stats?.monthLabel ?: "--",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    val canNext = stats?.canNextMonth == true
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        enabled = canNext,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Следующий месяц",
                            tint = if (canNext) TextSecondary else TextDisabled,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceHigh)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("burn_hours" to "Часы", "starts" to "Пуски", "cost_rub" to "₽").forEach { (k, lbl) ->
                        val active = barMetric == k
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) PrimaryBlue.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { barMetric = k }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                lbl,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) PrimaryBlue else TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            val activeBarDate = if (activePeriod == "day") activeBarDay?.date else null

            MonthlyBarChart(
                daily = daily,
                metric = barMetric,
                selectedDate = activeBarDate,
                onSelectDay = { dateStr ->
                    localDayDate = dateStr
                    if (activePeriod != "day") onSelectDay(dateStr)
                },
                modifier = Modifier.fillMaxWidth().height(158.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceHigh.copy(alpha = 0.78f))
                    .border(1.dp, OutlineSoft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = {
                            val idx = ((activeBarIdx ?: 0) - 1).coerceAtLeast(0)
                            daily.getOrNull(idx)?.date?.let { dateStr ->
                                localDayDate = dateStr
                                if (activePeriod != "day") onSelectDay(dateStr)
                            }
                        },
                        enabled = (activeBarIdx ?: 0) > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Предыдущий день",
                            tint = if ((activeBarIdx ?: 0) > 0) TextPrimary else TextDisabled,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val cur = activeBarIdx ?: -1
                            val idx = (cur + 1).coerceAtMost(daily.lastIndex)
                            daily.getOrNull(idx)?.date?.let { dateStr ->
                                localDayDate = dateStr
                                if (activePeriod != "day") onSelectDay(dateStr)
                            }
                        },
                        enabled = activeBarIdx != null && activeBarIdx < daily.lastIndex,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Следующий день",
                            tint = if (activeBarIdx != null && activeBarIdx < daily.lastIndex) TextPrimary else TextDisabled,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (activeBarDay != null && activeBarDay.observedHours > 0.0) {
                            Text(
                                "${activeBarDay.label} · ${formatBurnHours(activeBarDay.burnHours)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "пусков: ${activeBarDay.starts} · ~${activeBarDay.costRub.roundToInt()} ₽",
                                fontSize = 10.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (activeBarDay != null) {
                            Text(
                                "${activeBarDay.label} · Нет данных",
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                "Проведите пальцем по полосам",
                                fontSize = 11.sp,
                                color = TextSubtle,
                                maxLines = 1
                            )
                        }
                    }
                }
                val canOpenChart = activeBarDay != null && activeBarDay.observedHours > 0.0
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (canOpenChart) PrimaryBlue.copy(alpha = 0.16f) else pal.badgeBgDim)
                        .clickable(enabled = canOpenChart) {
                            activeBarDay?.date?.let(onOpenDayChart)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "График",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canOpenChart) PrimaryBlue else TextSubtle,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Открыть график дня",
                        tint = if (canOpenChart) PrimaryBlue else TextSubtle,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(
    daily: List<PeriodStats>,
    metric: String,
    selectedDate: String?,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val ctx = LocalContext.current
    val barTypeface = remember(ctx) { ResourcesCompat.getFont(ctx, R.font.onest_regular) }
    val density = LocalDensity.current
    val pal = LocalBoilerPalette.current
    val yPaint = remember(barTypeface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = barTypeface
            textAlign = android.graphics.Paint.Align.LEFT
        }
    }
    val xPaint = remember(barTypeface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = barTypeface
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    fun valOf(d: PeriodStats): Double = when (metric) {
        "starts" -> d.starts.toDouble()
        "cost_rub" -> d.costRub
        else -> d.burnHours
    }
    fun fmtVal(v: Double): String = when (metric) {
        "starts" -> "${v.roundToInt()}"
        "cost_rub" -> "${v.roundToInt()}₽"
        else -> String.format("%.1fч", v)
    }
    val barColor = when (metric) {
        "starts" -> PrimaryBlue.copy(alpha = 0.80f)
        "cost_rub" -> Amber.copy(alpha = 0.82f)
        else -> Emerald.copy(alpha = 0.80f)
    }
    val rawMax = daily.maxOfOrNull { valOf(it) } ?: 1.0
    val yMax = when (metric) {
        "starts" -> rawMax.coerceAtLeast(2.0) * 1.12
        "cost_rub" -> rawMax.coerceAtLeast(10.0) * 1.12
        else -> rawMax.coerceAtLeast(0.5) * 1.12
    }
    val latestDaily by rememberUpdatedState(daily)
    var lastHapticIdx by remember { mutableStateOf(-1) }

    Canvas(
        modifier = modifier
            .pointerInput(daily.size, metric) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val leftPad = 36.dp.toPx()
                    val rightPad = 4.dp.toPx()
                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)

                    fun pickAt(x: Float, allowHaptic: Boolean) {
                        val list = latestDaily
                        if (list.isEmpty()) return
                        val frac = ((x - leftPad) / chartW).coerceIn(0f, 1f)
                        val idx = (frac * list.size).toInt().coerceIn(0, list.lastIndex)
                        if (idx != lastHapticIdx) {
                            lastHapticIdx = idx
                            if (allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            list[idx].date?.let(onSelectDay)
                        }
                    }

                    // Select immediately on press, then scrub smoothly across all days with haptic ticks
                    var isScrubbing = false
                    var moved = false
                    do {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.pressed } ?: break
                        val dx = ch.position.x - down.position.x
                        val dy = ch.position.y - down.position.y
                        if (!isScrubbing && (abs(dx) > 6f || abs(dy) > 6f)) {
                            moved = true
                            if (abs(dx) > abs(dy) * 0.9f) {
                                isScrubbing = true
                            }
                        }
                        if (isScrubbing) {
                            pickAt(ch.position.x, allowHaptic = true)
                            ch.consume()
                        }
                    } while (ev.changes.any { it.pressed })

                    if (!moved) {
                        val list = latestDaily
                        if (list.isNotEmpty()) {
                            val frac = ((down.position.x - leftPad) / chartW).coerceIn(0f, 1f)
                            val idx = (frac * list.size).toInt().coerceIn(0, list.lastIndex)
                            lastHapticIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            list[idx].date?.let(onSelectDay)
                        }
                    }
                }
            }
    ) {
        val leftPad = 36.dp.toPx()
        val rightPad = 4.dp.toPx()
        val topPad = 6.dp.toPx()
        val bottomPad = 18.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        yPaint.color = pal.textMuted.toArgb()
        yPaint.textSize = 9.sp.toPx()
        xPaint.textSize = 9.sp.toPx()

        // Subtle horizontal guides (0, mid, max)
        for (i in 0..2) {
            val frac = i / 2f
            val y = topPad + chartH * (1f - frac)
            drawLine(
                color = if (i == 0) pal.axisLine else pal.gridLine,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx()
            )
            if (i > 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    fmtVal(yMax * frac),
                    0f,
                    y + 3.dp.toPx(),
                    yPaint
                )
            }
        }

        val count = daily.size.coerceAtLeast(1)
        val slotW = chartW / count
        val barW = (slotW * 0.68f).coerceAtLeast(2.dp.toPx())
        val corner = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())

        daily.forEachIndexed { idx, d ->
            val v = valOf(d)
            val slotLeft = leftPad + slotW * idx
            val cx = slotLeft + slotW * 0.5f
            val x = cx - barW / 2f
            val isSel = selectedDate != null && d.date == selectedDate
            val hasData = d.observedHours > 0.0

            // Soft full-height selection band makes the active day impossible to miss while scrubbing
            if (isSel) {
                drawRoundRect(
                    color = pal.primary.copy(alpha = 0.14f),
                    topLeft = Offset(slotLeft - 1.dp.toPx(), topPad),
                    size = Size(slotW + 2.dp.toPx(), chartH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }

            val barH = if (v > 0.0) {
                ((v / yMax).toFloat() * chartH).coerceIn(3.dp.toPx(), chartH)
            } else {
                2.dp.toPx()
            }
            val topY = topPad + chartH - barH

            drawRoundRect(
                color = when {
                    isSel -> pal.primary
                    hasData && v > 0.0 -> barColor
                    hasData -> pal.axisLine
                    else -> pal.badgeBgDim
                },
                topLeft = Offset(x, topY),
                size = Size(barW, barH),
                cornerRadius = corner
            )

            // Sparse clean day labels: 1, 5, 10, 15, 20, 25, last day (skip 30 when 31 is adjacent)
            val dayNum = if (d.day > 0) d.day else idx + 1
            if (dayNum == 1 || (dayNum % 5 == 0 && idx < daily.lastIndex - 1) || idx == daily.lastIndex) {
                xPaint.color = if (isSel) pal.primary.toArgb() else pal.textMuted.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    dayNum.toString(),
                    cx,
                    topPad + chartH + 13.dp.toPx(),
                    xPaint
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceHigh)
            .border(1.dp, SubOutline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(sub, fontSize = 11.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ActionsLogTab(logs: List<AuditLogItem>, onRefresh: () -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm").withZone(zone) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("d MMMM", java.util.Locale("ru")).withZone(zone) }
    val today = remember { java.time.LocalDate.now(zone) }

    var visibleLimit by remember { mutableStateOf(30) }
    val visibleLogs = remember(logs, visibleLimit) { logs.take(visibleLimit) }
    val remaining = (logs.size - visibleLogs.size).coerceAtLeast(0)

    val grouped = remember(visibleLogs) {
        visibleLogs.map { item ->
            val inst = runCatching { Instant.parse(item.timestampIso) }.getOrNull()
            val ld = inst?.atZone(zone)?.toLocalDate()
            val dayTitle = when (ld) {
                today -> "Сегодня"
                today.minusDays(1) -> "Вчера"
                null -> "История"
                else -> dayFmt.format(inst)
            }
            val timeStr = inst?.let { timeFmt.format(it) } ?: "--:--"
            Triple(dayTitle, timeStr, item)
        }.groupBy { it.first }
    }

    M3Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Действия",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Подтверждённые команды контроллером",
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SurfaceHigh)
                    .border(1.dp, SubOutline, CircleShape)
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "Обновить",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Пока нет записей", fontSize = 13.sp, color = TextSubtle)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                grouped.forEach { (dayTitle, items) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            dayTitle.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        items.forEach { (_, timeStr, item) ->
                            val (badgeColor, badgeIcon) = when {
                                item.action.contains("force_on") -> Emerald to Icons.Rounded.PowerSettingsNew
                                item.action.contains("force_off") -> Rose to Icons.Rounded.PowerSettingsNew
                                item.action.contains("override=auto") -> PrimaryBlue to Icons.Rounded.LocalFireDepartment
                                item.action.contains("hysteresis") -> Amber to Icons.Rounded.Tune
                                item.action.contains("hourly_enabled") -> PrimaryBlue to Icons.Rounded.Schedule
                                item.action.contains("alerts_enabled") -> (if (item.action.contains("True")) Emerald else TextMuted) to Icons.Rounded.NotificationsActive
                                else -> PrimaryBlue to Icons.Rounded.History
                            }
                            val pal = LocalBoilerPalette.current
                            val isTg = item.source.equals("telegram", ignoreCase = true)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(SurfaceHigh)
                                    .border(1.dp, SubOutline, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor.copy(alpha = 0.16f))
                                        .border(1.dp, badgeColor.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        badgeIcon,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        item.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isTg) pal.tgBlue.copy(alpha = 0.16f) else PrimaryBlue.copy(alpha = 0.15f))
                                                .padding(horizontal = 7.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                if (isTg) "TG" else "Web",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isTg) pal.tgBlue else PrimaryBlue
                                            )
                                        }
                                        Text(
                                            item.actor,
                                            fontSize = 11.sp,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    timeStr,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                if (remaining > 0) {
                    TextButton(
                        onClick = { visibleLimit += 35 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceHigh)
                            .border(1.dp, SubOutline, RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            "Показать ещё ($remaining)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                    }
                }
            }
        }
    }
}

private fun mapReason(reason: String?): String = when (reason) {
    "hysteresis" -> "Гистерезис"
    "hourly_5m" -> "Почасовой (5 мин)"
    "manual_on" -> "Принудительно ВКЛ"
    "manual_off" -> "Принудительно ВЫКЛ"
    "overheat" -> "Перегрев!"
    else -> "Ожидание"
}
