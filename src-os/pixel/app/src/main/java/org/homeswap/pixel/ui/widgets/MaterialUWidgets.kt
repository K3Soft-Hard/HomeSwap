package org.homeswap.pixel.ui.widgets

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import org.homeswap.pixel.data.LauncherPreferences
import org.homeswap.pixel.data.LauncherSettings
import org.homeswap.pixel.ui.icons.PixelIcons
import org.homeswap.pixel.util.SafeIntents

data class BuiltInWidgetSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
)

val ALL_BUILTIN_WIDGETS: List<BuiltInWidgetSpec> = listOf(
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_CLOCK, "Digital Clock", "Material You time & day", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_ANALOG_CLOCK, "Pixel Analog Clock", "Classic Material You dial", 2, 2),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_WEATHER, "Pixel Weather", "Responsive blob & pill weather", 2, 2),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_BATTERY, "Battery", "Charge level & status", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_NOW_PLAYING, "Now Playing", "2×1 recognize bar · 1×1 history shortcut", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_CALENDAR, "Calendar Date", "Month & day tile", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_WORLD_CLOCK, "World Clock", "Local & UTC time", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_SEARCH_BAR, "Pixel Search", "Quick app search pill", 4, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_QUICK_NOTES, "Quick Note", "Pinned focus reminder", 2, 2),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_STORAGE, "Device Storage", "Available internal space", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_SCREEN_TIME, "Focus Timer", "25m Pomodoro session", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_QUICK_SETTINGS_CARD, "Quick Controls", "Wi-Fi, Bluetooth & Settings", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_STOPWATCH, "Stopwatch", "Tap to start or reset", 2, 1),
    BuiltInWidgetSpec(LauncherPreferences.WIDGET_DAILY_QUOTE, "Daily Glance", "Minimal Pixel tip & greeting", 4, 1),
)

data class WidgetWeatherSnapshot(
    val temp: Int,
    val high: Int,
    val low: Int,
    val condition: String,
)

private object WidgetWeatherMemory {
    var cachedKey: String = ""
    var cachedAtMs: Long = 0L
    var snapshot: WidgetWeatherSnapshot? = null
}

@Composable
internal fun rememberLiveWidgetWeather(settings: LauncherSettings): WidgetWeatherSnapshot? {
    val loc = settings.savedWeatherLocations.getOrNull(settings.selectedWeatherLocationIndex)
    var snap by remember { mutableStateOf(WidgetWeatherMemory.snapshot) }
    val key = if (loc != null) "${loc.latitude}_${loc.longitude}_${settings.weatherUseCelsius}" else ""

    LaunchedEffect(key) {
        if (loc == null) {
            snap = null
            return@LaunchedEffect
        }
        val fresh = WidgetWeatherMemory.cachedKey == key &&
            (System.currentTimeMillis() - WidgetWeatherMemory.cachedAtMs) < 20 * 60_000L &&
            WidgetWeatherMemory.snapshot != null
        if (fresh) {
            snap = WidgetWeatherMemory.snapshot
            return@LaunchedEffect
        }
        try {
            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val unit = if (settings.weatherUseCelsius) "celsius" else "fahrenheit"
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                    "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min" +
                    "&timezone=auto&forecast_days=1&temperature_unit=$unit"
                val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val root = org.json.JSONObject(body)
                val cur = root.getJSONObject("current")
                val daily = root.getJSONObject("daily")
                val temp = kotlin.math.round(cur.optDouble("temperature_2m")).toInt()
                val code = cur.optInt("weather_code", 0)
                val hi = kotlin.math.round(daily.getJSONArray("temperature_2m_max").optDouble(0, temp.toDouble())).toInt()
                val lo = kotlin.math.round(daily.getJSONArray("temperature_2m_min").optDouble(0, temp.toDouble())).toInt()
                val cond = when (code) {
                    0 -> "Clear"
                    1, 2 -> "Partly cloudy"
                    3 -> "Cloudy"
                    45, 48 -> "Fog"
                    51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Rain"
                    71, 73, 75, 85, 86 -> "Snow"
                    95, 96, 99 -> "Storm"
                    else -> "Cloudy"
                }
                WidgetWeatherSnapshot(temp, hi, lo, cond)
            }
            WidgetWeatherMemory.cachedKey = key
            WidgetWeatherMemory.cachedAtMs = System.currentTimeMillis()
            WidgetWeatherMemory.snapshot = loaded
            snap = loaded
        } catch (_: Throwable) {
        }
    }
    return snap
}

@Composable
fun BuiltInWidgetView(
    widgetId: String,
    settings: LauncherSettings,
    nowMs: Long,
    isEditMode: Boolean,
    onOpenWeather: () -> Unit,
    onOpenDrawer: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveWeather = rememberLiveWidgetWeather(settings)
    Box(modifier = modifier.fillMaxSize()) {
        when (widgetId) {
            LauncherPreferences.WIDGET_AT_A_GLANCE -> AtAGlanceWidget(
                city = settings.weatherCity,
                useCelsius = settings.weatherUseCelsius,
                liveWeather = liveWeather,
                nowMs = nowMs,
                enabled = !isEditMode,
                onOpenWeather = onOpenWeather,
            )
            LauncherPreferences.WIDGET_CLOCK -> ClockWidgetCard(nowMs = nowMs, enabled = !isEditMode)
            LauncherPreferences.WIDGET_ANALOG_CLOCK -> AnalogClockWidgetCard(nowMs = nowMs, enabled = !isEditMode)
            LauncherPreferences.WIDGET_WEATHER,
            LauncherPreferences.WIDGET_WEATHER_FORECAST,
            -> ResponsiveWeatherWidget(
                useCelsius = settings.weatherUseCelsius,
                liveWeather = liveWeather,
                enabled = !isEditMode,
                onClick = onOpenWeather,
            )
            LauncherPreferences.WIDGET_BATTERY -> BatteryWidgetCard(enabled = !isEditMode)
            LauncherPreferences.WIDGET_CALENDAR -> CalendarWidgetCard(nowMs = nowMs, enabled = !isEditMode)
            LauncherPreferences.WIDGET_WORLD_CLOCK -> WorldClockWidgetCard(nowMs = nowMs, enabled = !isEditMode)
            LauncherPreferences.WIDGET_SEARCH_BAR -> SearchWidgetCard(enabled = !isEditMode, onClick = { onOpenDrawer(true) })
            LauncherPreferences.WIDGET_QUICK_NOTES -> QuickNotesWidgetCard(enabled = !isEditMode)
            LauncherPreferences.WIDGET_STORAGE -> StorageWidgetCard(enabled = !isEditMode)
            LauncherPreferences.WIDGET_SCREEN_TIME -> FocusTimerWidgetCard(enabled = !isEditMode)
            LauncherPreferences.WIDGET_QUICK_SETTINGS_CARD -> QuickControlsWidgetCard(
                enabled = !isEditMode,
                onOpenSettings = onOpenSettings,
            )
            LauncherPreferences.WIDGET_STOPWATCH -> StopwatchWidgetCard(enabled = !isEditMode)
            LauncherPreferences.WIDGET_DAILY_QUOTE -> DailyGlanceWidgetCard(nowMs = nowMs, enabled = !isEditMode)
            LauncherPreferences.WIDGET_NOW_PLAYING -> NowPlayingWidgetCard(enabled = !isEditMode)
            else -> ClockWidgetCard(nowMs = nowMs, enabled = !isEditMode)
        }
    }
}

@Composable
private fun AtAGlanceWidget(
    city: String,
    useCelsius: Boolean,
    liveWeather: WidgetWeatherSnapshot?,
    nowMs: Long,
    enabled: Boolean,
    onOpenWeather: () -> Unit,
) {
    val context = LocalContext.current
    val dateLabel = remember(nowMs) {
        try {
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            ""
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dateLabel,
            style = TextStyle(
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.35f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 3f,
                ),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { SafeIntents.openCalendar(context) }
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { onOpenWeather() }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = PixelIcons.Sun,
                contentDescription = "Weather",
                tint = Color(0xFFFDD835),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            val unit = if (useCelsius) "°C" else "°F"
            val subText = when {
                liveWeather != null -> "${liveWeather.temp}$unit · ${liveWeather.condition}"
                city.isNotBlank() -> "$city · Weather"
                else -> "Tap to enable GPS"
            }
            Text(
                text = subText,
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 14.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.35f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 3f,
                    ),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ClockWidgetCard(nowMs: Long, enabled: Boolean) {
    val context = LocalContext.current
    val timeText = remember(nowMs) {
        try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            "--:--"
        }
    }
    val subText = remember(nowMs) {
        try {
            SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            ""
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                SafeIntents.safeStartActivity(
                    context,
                    Intent(AlarmClock.ACTION_SHOW_ALARMS),
                    "Unable to open Clock",
                )
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
        tonalElevation = 0.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            val timeSp = (minOf(maxHeight.value * 0.42f, maxWidth.value * 0.24f)).coerceIn(18f, 34f).sp
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PixelIcons.Clock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = timeText,
                    fontSize = timeSp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    letterSpacing = (-1).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AnalogClockWidgetCard(nowMs: Long, enabled: Boolean) {
    val context = LocalContext.current
    val cal = remember(nowMs) {
        java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    }
    val hour = cal.get(java.util.Calendar.HOUR)
    val minute = cal.get(java.util.Calendar.MINUTE)
    val dialBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f)
    val handColor = MaterialTheme.colorScheme.onPrimaryContainer
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .clickable(enabled = enabled) {
                SafeIntents.safeStartActivity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), "Unable to open Clock")
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f
            val lobes = 12
            val steps = 160
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0 until steps) {
                val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                val rad = r * (0.945f + 0.050f * cos(lobes * a).toFloat())
                val x = cx + rad * cos(a).toFloat()
                val y = cy + rad * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = dialBg)

            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30 - 90).toDouble())
                val dotR = r * 0.78f
                drawCircle(
                    color = handColor.copy(alpha = 0.35f),
                    radius = if (i % 3 == 0) 3.5f else 2f,
                    center = Offset(cx + (dotR * cos(angle)).toFloat(), cy + (dotR * sin(angle)).toFloat()),
                )
            }
            val hAngle = Math.toRadians((((hour + minute / 60f) * 30f) - 90f).toDouble())
            drawLine(
                color = handColor,
                start = Offset(cx, cy),
                end = Offset(cx + (r * 0.46f * cos(hAngle)).toFloat(), cy + (r * 0.46f * sin(hAngle)).toFloat()),
                strokeWidth = (r * 0.09f).coerceIn(5f, 11f),
                cap = StrokeCap.Round,
            )
            val mAngle = Math.toRadians(((minute * 6f) - 90f).toDouble())
            drawLine(
                color = accentColor,
                start = Offset(cx, cy),
                end = Offset(cx + (r * 0.68f * cos(mAngle)).toFloat(), cy + (r * 0.68f * sin(mAngle)).toFloat()),
                strokeWidth = (r * 0.06f).coerceIn(3.5f, 7f),
                cap = StrokeCap.Round,
            )
            drawCircle(color = accentColor, radius = (r * 0.06f).coerceIn(4f, 7f), center = Offset(cx, cy))
        }
    }
}

// Single Responsive Pixel Weather Widget: wide pill (>= 210.dp) <-> compact centered tilted-blob (< 210.dp)
@Composable
private fun ResponsiveWeatherWidget(
    useCelsius: Boolean,
    liveWeather: WidgetWeatherSnapshot?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val unit = if (useCelsius) "°C" else "°F"
    val bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f)
    val fgColor = MaterialTheme.colorScheme.onPrimaryContainer

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val isWidePill = maxWidth >= 190.dp && maxWidth > maxHeight * 1.35f
        val isBigCircle = maxWidth >= 145.dp && maxHeight >= 145.dp
        if (isWidePill) {
            val badgeSize = (maxHeight * 0.72f).coerceIn(36.dp, 60.dp)
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (liveWeather != null) "Today ${liveWeather.high}° / ${liveWeather.low}°" else "Pixel Weather",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = PixelIcons.Cloud,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = liveWeather?.condition ?: "Tap to enable GPS",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.size(badgeSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension / 2f
                            val lobes = 8
                            val steps = 160
                            val path = androidx.compose.ui.graphics.Path()
                            for (i in 0 until steps) {
                                val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                                val rad = r * (0.945f + 0.050f * cos(lobes * a).toFloat())
                                val x = cx + rad * cos(a).toFloat()
                                val y = cy + rad * sin(a).toFloat()
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            path.close()
                            drawPath(path, color = bgColor)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                PixelIcons.Cloud,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size((badgeSize * 0.28f).coerceIn(11.dp, 16.dp)),
                            )
                            Text(
                                text = if (liveWeather != null) "${liveWeather.temp}$unit" else "--",
                                color = fgColor,
                                fontSize = (badgeSize.value * 0.21f).coerceIn(9f, 12f).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } else if (isBigCircle) {
            val blobSize = minOf(maxWidth, maxHeight)
            val blobDp = blobSize.value
            val tempSp = (blobDp * 0.25f).coerceIn(18f, 34f).sp
            val iconBoxSize = (blobDp * 0.24f).coerceIn(18f, 32f).dp
            val topPad = (blobDp * 0.16f).coerceIn(10f, 22f).dp
            val innerCornerPad = (blobDp * 0.22f).coerceIn(16f, 34f).dp

            Box(
                modifier = Modifier
                    .size(blobSize)
                    .padding(4.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f
                    val lobes = 8
                    val steps = 160
                    val tiltRad = Math.toRadians(-12.0)
                    val path = androidx.compose.ui.graphics.Path()
                    for (i in 0 until steps) {
                        val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                        val rad = r * (0.945f + 0.050f * cos(lobes * (a + tiltRad)).toFloat())
                        val x = cx + rad * cos(a).toFloat()
                        val y = cy + rad * sin(a).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, color = bgColor)
                }
                Text(
                    text = if (liveWeather != null) "${liveWeather.temp}°" else "--°",
                    fontSize = tempSp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.8).sp,
                    color = fgColor,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topPad),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = (blobDp * 0.16f).coerceIn(12f, 24f).dp)
                        .size(iconBoxSize),
                ) {
                    Icon(
                        imageVector = PixelIcons.Sun,
                        contentDescription = "Weather",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(iconBoxSize * 0.65f).align(Alignment.TopStart),
                    )
                    Icon(
                        imageVector = PixelIcons.Cloud,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(iconBoxSize * 0.70f).align(Alignment.BottomEnd),
                    )
                }
            }
        } else {
            // 3rd state: 45-degree rotated pill for compact 1x1 / small sizes
            val cellMin = minOf(maxWidth, maxHeight)
            val pillWidth = (cellMin * 0.88f).coerceIn(50.dp, 108.dp)
            val pillHeight = (pillWidth * 0.50f).coerceIn(28.dp, 54.dp)
            val tempSp = (pillHeight.value * 0.38f).coerceIn(11f, 18f).sp
            val iconSize = (pillHeight * 0.42f).coerceIn(12.dp, 22.dp)

            Surface(
                modifier = Modifier
                    .width(pillWidth)
                    .height(pillHeight)
                    .graphicsLayer { rotationZ = -45f },
                shape = CircleShape,
                color = bgColor,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = (pillHeight * 0.24f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .graphicsLayer { rotationZ = 45f },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PixelIcons.Sun,
                            contentDescription = "Weather",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(iconSize * 0.68f).align(Alignment.TopStart),
                        )
                        Icon(
                            imageVector = PixelIcons.Cloud,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(iconSize * 0.72f).align(Alignment.BottomEnd),
                        )
                    }
                    Text(
                        text = if (liveWeather != null) "${liveWeather.temp}°" else "--°",
                        fontSize = tempSp,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer { rotationZ = 45f },
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryWidgetCard(enabled: Boolean) {
    val context = LocalContext.current
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (intent != null) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    if (level >= 0 && scale > 0) {
                        batteryPct = (level * 100) / scale
                    }
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                }
            } catch (_: Throwable) {
            }
            delay(30_000L)
        }
    }

    val containerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f)
    val contentFg = MaterialTheme.colorScheme.onPrimaryContainer
    val accentBg = MaterialTheme.colorScheme.primary
    val accentFg = MaterialTheme.colorScheme.onPrimary

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                SafeIntents.openSystemSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, "Battery")
            },
        shape = RoundedCornerShape(28.dp),
        color = containerBg,
        tonalElevation = 0.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            val boxMaxWidth = maxWidth
            val isCompact = boxMaxWidth < 120.dp && maxHeight < 120.dp
            val pctSp = (minOf(maxHeight.value * 0.36f, boxMaxWidth.value * 0.24f)).coerceIn(18f, 34f).sp
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 24.dp else 30.dp)
                            .clip(CircleShape)
                            .background(accentBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PixelIcons.Battery,
                            contentDescription = "Battery",
                            tint = accentFg,
                            modifier = Modifier.size(if (isCompact) 14.dp else 17.dp),
                        )
                    }
                    if (!isCompact && boxMaxWidth >= 140.dp) {
                        Text(
                            text = if (isCharging) "Charging" else "Device",
                            style = MaterialTheme.typography.labelMedium,
                            color = contentFg.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "$batteryPct%",
                        fontSize = pctSp,
                        fontWeight = FontWeight.Medium,
                        color = contentFg,
                        maxLines = 1,
                    )
                    if (!isCompact) {
                        LinearProgressIndicator(
                            progress = { (batteryPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = accentBg,
                            trackColor = contentFg.copy(alpha = 0.16f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingWidgetCard(enabled: Boolean) {
    val context = LocalContext.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val isBar = maxWidth >= 150.dp && maxWidth > maxHeight * 1.25f
        if (isBar) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(enabled = enabled) { SafeIntents.openSongSearch(context) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = PixelIcons.MusicNote,
                    contentDescription = "Tap to recognize",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Tap to recognize",
                    style = MaterialTheme.typography.titleSmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            val iconSize = (minOf(maxWidth, maxHeight) * 0.62f).coerceIn(36.dp, 56.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = enabled) { SafeIntents.openSongSearchHistory(context) }
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PixelIcons.MusicNote,
                        contentDescription = "Now Playing history",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconSize * 0.52f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Now Playing",
                    fontSize = 11.sp,
                    color = Color.White,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CalendarWidgetCard(nowMs: Long, enabled: Boolean) {
    val context = LocalContext.current
    val monthLabel = remember(nowMs) {
        try {
            SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            ""
        }
    }
    val dayNum = remember(nowMs) {
        try {
            SimpleDateFormat("d", Locale.getDefault()).format(Date(nowMs))
        } catch (_: Throwable) {
            ""
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) { SafeIntents.openCalendar(context) },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = PixelIcons.Calendar,
                    contentDescription = "Calendar",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = dayNum,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun WorldClockWidgetCard(nowMs: Long, enabled: Boolean) {
    val context = LocalContext.current
    val utcTime = remember(nowMs) {
        try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(nowMs))
        } catch (_: Throwable) {
            "--:--"
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                SafeIntents.safeStartActivity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), "Unable to open Clock")
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("UTC", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(utcTime, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SearchWidgetCard(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(PixelIcons.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text("Search apps & widgets", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickNotesWidgetCard(enabled: Boolean) {
    var noteIdx by remember { mutableIntStateOf(0) }
    val notes = remember {
        listOf(
            "Tap to cycle reminder",
            "Check today's calendar",
            "Stay hydrated & focused",
            "Zero-root Pixel Home",
        )
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) { noteIdx = (noteIdx + 1) % notes.size },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PixelIcons.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quick Note", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Text(
                text = notes[noteIdx],
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StorageWidgetCard(enabled: Boolean) {
    val context = LocalContext.current
    val (freeGb, progress) = remember {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toFloat().coerceAtLeast(1f)
            val avail = stat.availableBytes.toFloat()
            val usedFraction = ((total - avail) / total).coerceIn(0f, 1f)
            val free = (avail / (1024f * 1024f * 1024f)).toInt()
            free to usedFraction
        } catch (_: Throwable) {
            0 to 0.5f
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                SafeIntents.openSystemSettings(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "Storage")
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Storage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$freeGb GB free", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            )
        }
    }
}

@Composable
private fun FocusTimerWidgetCard(enabled: Boolean) {
    var running by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    LaunchedEffect(running) {
        while (running && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (remainingSec == 0) running = false
    }
    val mins = remainingSec / 60
    val secs = remainingSec % 60
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                if (remainingSec == 0) remainingSec = 25 * 60
                running = !running
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (running) "Focus · Tap to pause" else "Focus Timer",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
            )
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun QuickControlsWidgetCard(enabled: Boolean, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(enabled = enabled) { SafeIntents.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS, "Wi-Fi") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(PixelIcons.Wifi, contentDescription = "Wi-Fi", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable(enabled = enabled) { SafeIntents.openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(PixelIcons.Bluetooth, contentDescription = "Bluetooth", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .clickable(enabled = enabled, onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PixelIcons.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun StopwatchWidgetCard(enabled: Boolean) {
    var running by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            elapsedSec += 1
        }
    }
    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {
                if (!running && elapsedSec > 0) {
                    elapsedSec = 0
                } else {
                    running = !running
                }
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (running) "Stopwatch · Running" else if (elapsedSec > 0) "Tap to reset" else "Stopwatch",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
            )
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun DailyGlanceWidgetCard(nowMs: Long, enabled: Boolean) {
    val hour = remember(nowMs) {
        java.util.Calendar.getInstance().apply { timeInMillis = nowMs }.get(java.util.Calendar.HOUR_OF_DAY)
    }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled) {},
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(greeting, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("Pixel Home · Clean & fast", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(PixelIcons.Sun, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
    }
}
