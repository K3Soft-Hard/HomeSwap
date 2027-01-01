package org.homeswap.pixel.ui.widgets

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.AlarmClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import org.homeswap.pixel.data.LauncherSettings
import org.homeswap.pixel.data.LocalWidgetSpec
import org.homeswap.pixel.data.LocalWidgetType
import org.homeswap.pixel.data.WidgetAccentToken
import org.homeswap.pixel.ui.icons.PixelIcons
import org.homeswap.pixel.ui.theme.isEffectiveDarkTheme

private data class WidgetCardPalette(
    val container: Color,
    val onContainer: Color,
    val muted: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val buttonBg: Color,
    val buttonFg: Color,
)

@Composable
private fun rememberWidgetPalette(
    token: WidgetAccentToken,
    settings: LauncherSettings,
): WidgetCardPalette {
    val isDark = isEffectiveDarkTheme(settings.themeMode)
    val cs = MaterialTheme.colorScheme
    return when (token) {
        WidgetAccentToken.PRIMARY -> WidgetCardPalette(
            container = cs.primaryContainer,
            onContainer = cs.onPrimaryContainer,
            muted = cs.onPrimaryContainer.copy(alpha = 0.78f),
            badgeBg = cs.primary.copy(alpha = 0.18f),
            badgeFg = cs.onPrimaryContainer,
            buttonBg = cs.primary,
            buttonFg = cs.onPrimary,
        )
        WidgetAccentToken.BLUE -> if (isDark) {
            WidgetCardPalette(
                container = Color(0xFF284C82),
                onContainer = Color(0xFFEAF2FF),
                muted = Color(0xFFBFD7FF),
                badgeBg = Color(0xFF426CB0),
                badgeFg = Color(0xFFFFFFFF),
                buttonBg = Color(0xFFA8C7FA),
                buttonFg = Color(0xFF062E6F),
            )
        } else {
            WidgetCardPalette(
                container = Color(0xFFD3E3FD),
                onContainer = Color(0xFF041E49),
                muted = Color(0xFF1E4482),
                badgeBg = Color(0xFFA8C7FA),
                badgeFg = Color(0xFF041E49),
                buttonBg = Color(0xFF1A73E8),
                buttonFg = Color.White,
            )
        }
        WidgetAccentToken.RED -> if (isDark) {
            WidgetCardPalette(
                container = Color(0xFF6B282A),
                onContainer = Color(0xFFFFECEA),
                muted = Color(0xFFFFC9C5),
                badgeBg = Color(0xFF8C3B3E),
                badgeFg = Color(0xFFFFFFFF),
                buttonBg = Color(0xFFF28B82),
                buttonFg = Color(0xFF530F0E),
            )
        } else {
            WidgetCardPalette(
                container = Color(0xFFFFDAD6),
                onContainer = Color(0xFF410002),
                muted = Color(0xFF7A1C1A),
                badgeBg = Color(0xFFF7B7B2),
                badgeFg = Color(0xFF410002),
                buttonBg = Color(0xFFD93025),
                buttonFg = Color.White,
            )
        }
        WidgetAccentToken.GREEN -> if (isDark) {
            WidgetCardPalette(
                container = Color(0xFF1E4F30),
                onContainer = Color(0xFFE3FBE9),
                muted = Color(0xFFB5E8C5),
                badgeBg = Color(0xFF2D6D44),
                badgeFg = Color(0xFFFFFFFF),
                buttonBg = Color(0xFF81C995),
                buttonFg = Color(0xFF052E14),
            )
        } else {
            WidgetCardPalette(
                container = Color(0xFFC4EED0),
                onContainer = Color(0xFF072711),
                muted = Color(0xFF165229),
                badgeBg = Color(0xFF9CDAA9),
                badgeFg = Color(0xFF072711),
                buttonBg = Color(0xFF1E8E3E),
                buttonFg = Color.White,
            )
        }
        WidgetAccentToken.MONO -> if (isDark) {
            WidgetCardPalette(
                container = Color(0xFF232528),
                onContainer = Color(0xFFF1F3F4),
                muted = Color(0xFFBDC1C6),
                badgeBg = Color(0xFF3A3D42),
                badgeFg = Color(0xFFF1F3F4),
                buttonBg = Color(0xFFE8EAED),
                buttonFg = Color(0xFF1F1F1F),
            )
        } else {
            WidgetCardPalette(
                container = Color(0xFFE8EAED),
                onContainer = Color(0xFF1F1F1F),
                muted = Color(0xFF5F6368),
                badgeBg = Color(0xFFD2D5DA),
                badgeFg = Color(0xFF1F1F1F),
                buttonBg = Color(0xFF202124),
                buttonFg = Color.White,
            )
        }
    }
}

@Composable
fun LocalWidgetView(
    spec: LocalWidgetSpec,
    settings: LauncherSettings,
    isEditMode: Boolean,
    onAdjustHabit: (specId: String, delta: Int) -> Unit,
    onOpenWeather: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberWidgetPalette(spec.accentToken, settings)

    if (spec.type == LocalWidgetType.COUNTDOWN && spec.spanX <= 2) {
        CountdownScallopedWidget(spec = spec, palette = palette, modifier = modifier)
        return
    }
    if (spec.type == LocalWidgetType.WEATHER && spec.spanX <= 2) {
        WeatherScallopedLocalWidget(
            spec = spec,
            settings = settings,
            palette = palette,
            interactive = !isEditMode,
            onOpenWeather = onOpenWeather,
            modifier = modifier,
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp),
        shape = RoundedCornerShape(28.dp),
        color = palette.container,
    ) {
        when (spec.type) {
            LocalWidgetType.COUNTDOWN -> CountdownCardWidget(spec, palette)
            LocalWidgetType.WEATHER -> WeatherLocalWidget(spec, settings, palette, !isEditMode, onOpenWeather)
            LocalWidgetType.HABIT_COUNTER -> HabitCounterLocalWidget(spec, palette, !isEditMode, onAdjustHabit)
            LocalWidgetType.NOTE_CARD -> NoteCardLocalWidget(spec, palette)
            LocalWidgetType.BATTERY_ALARM -> BatteryAlarmLocalWidget(spec, palette, !isEditMode)
            LocalWidgetType.WORLD_CLOCK -> WorldClockLocalWidget(spec, palette)
        }
    }
}

// Expressive Pixel Scalloped Circle Countdown (matches IMG_603ed577 Holidays countdown & Movie release)
@Composable
private fun CountdownScallopedWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val targetDate = remember(spec.targetDateIso) {
        spec.targetDateIso?.let { iso ->
            runCatching { LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }
    }
    val daysDiff = remember(today, targetDate) {
        targetDate?.let { ChronoUnit.DAYS.between(today, it) }
    }
    val bigText = when {
        daysDiff == null -> "--"
        daysDiff == 0L -> "Today"
        daysDiff > 0L -> "${daysDiff}d"
        else -> "${-daysDiff}d"
    }
    val dateLabel = remember(targetDate) {
        targetDate?.format(DateTimeFormatter.ofPattern("MMM d")) ?: "Countdown"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val lobes = 8
            val steps = 160
            val path = Path()
            for (i in 0 until steps) {
                val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                val rad = r * (0.945f + 0.050f * cos(lobes * a).toFloat())
                val x = cx + rad * cos(a).toFloat()
                val y = cy + rad * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = palette.container)
        }
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PixelIcons.Calendar,
                    contentDescription = null,
                    tint = palette.badgeFg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = bigText,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.8).sp,
                color = palette.onContainer,
                maxLines = 1,
            )
            Text(
                text = spec.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = palette.onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CountdownCardWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
) {
    val today = LocalDate.now()
    val targetDate = remember(spec.targetDateIso) {
        spec.targetDateIso?.let { iso ->
            runCatching { LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }
    }
    val daysDiff = remember(today, targetDate) {
        targetDate?.let { ChronoUnit.DAYS.between(today, it) }
    }
    val bigText = when {
        daysDiff == null -> "--"
        daysDiff == 0L -> "Today"
        daysDiff > 0L -> "$daysDiff"
        else -> "${-daysDiff}"
    }
    val unitLabel = when {
        daysDiff == null -> ""
        daysDiff == 0L -> ""
        daysDiff == 1L -> "day left"
        daysDiff > 1L -> "days left"
        else -> "days ago"
    }
    val dateLabel = remember(targetDate) {
        targetDate?.format(DateTimeFormatter.ofPattern("EEE, MMM d")) ?: (spec.subtitle ?: "Tap to set date")
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PixelIcons.Calendar,
                        contentDescription = null,
                        tint = palette.badgeFg,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = palette.onContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
            Text(
                text = bigText,
                fontSize = 36.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-1.2).sp,
                color = palette.onContainer,
                maxLines = 1,
            )
            if (unitLabel.isNotEmpty()) {
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeatherScallopedLocalWidget(
    spec: LocalWidgetSpec,
    settings: LauncherSettings,
    palette: WidgetCardPalette,
    interactive: Boolean,
    onOpenWeather: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveWeather = rememberLiveWidgetWeather(settings)
    val tempText = liveWeather?.let { "${it.temp}°" } ?: "--°"
    val cityText = spec.subtitle?.takeIf { it.isNotBlank() }
        ?: settings.weatherCity.ifBlank { spec.title }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CircleShape)
            .clickable(enabled = interactive, onClick = onOpenWeather),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val lobes = 10
            val path = Path()
            for (i in 0 until lobes * 4) {
                val a = (i.toFloat() / (lobes * 4)) * (2.0 * Math.PI)
                val rad = r * (0.91f + 0.075f * cos(lobes * a).toFloat())
                val x = cx + rad * cos(a).toFloat()
                val y = cy + rad * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = palette.container)
        }
        Text(
            text = tempText,
            fontSize = 34.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-1.2).sp,
            color = palette.onContainer,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = PixelIcons.Sun,
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = cityText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeatherLocalWidget(
    spec: LocalWidgetSpec,
    settings: LauncherSettings,
    palette: WidgetCardPalette,
    interactive: Boolean,
    onOpenWeather: () -> Unit,
) {
    val liveWeather = rememberLiveWidgetWeather(settings)
    val tempText = liveWeather?.let { "${it.temp}°" } ?: "--°"
    val conditionText = liveWeather?.condition ?: "Open Weather"
    val cityText = spec.subtitle?.takeIf { it.isNotBlank() }
        ?: settings.weatherCity.ifBlank { "Weather" }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = interactive) { onOpenWeather() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cityText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = palette.onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = conditionText,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = PixelIcons.Sun,
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = tempText,
                fontSize = 36.sp,
                fontWeight = FontWeight.Light,
                color = palette.onContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HabitCounterLocalWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
    interactive: Boolean,
    onAdjustHabit: (String, Int) -> Unit,
) {
    val goal = spec.habitGoal?.coerceAtLeast(1)
    val progress = if (goal != null) (spec.habitCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = spec.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = palette.onContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg)
                    .clickable(enabled = interactive) { onAdjustHabit(spec.id, -1) },
                contentAlignment = Alignment.Center,
            ) {
                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.badgeFg)
            }

            Text(
                text = if (goal != null) "${spec.habitCount}/$goal" else "${spec.habitCount}",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onContainer,
                maxLines = 1,
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.buttonBg)
                    .clickable(enabled = interactive) { onAdjustHabit(spec.id, 1) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.buttonFg)
            }
        }

        if (goal != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = palette.buttonBg,
                trackColor = palette.badgeBg,
            )
        } else {
            Text(
                text = spec.subtitle ?: "Tap + to count",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NoteCardLocalWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PixelIcons.Edit,
                    contentDescription = null,
                    tint = palette.badgeFg,
                    modifier = Modifier.size(13.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            val dateStr = remember(spec.createdAtEpochMs) {
                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(spec.createdAtEpochMs))
            }
            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelMedium,
                color = palette.muted,
                maxLines = 1,
            )
        }
        Text(
            text = spec.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = palette.onContainer,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (!spec.subtitle.isNullOrBlank()) {
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryAlarmLocalWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
    interactive: Boolean,
) {
    val context = LocalContext.current
    val batteryInfo = remember {
        runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        }.getOrDefault(-1 to false)
    }
    val nextAlarm = remember {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val info = am?.nextAlarmClock
            if (info != null) {
                SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(info.triggerTime))
            } else {
                "No alarm"
            }
        }.getOrDefault("No alarm")
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = interactive) {
                runCatching {
                    context.startActivity(
                        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PixelIcons.Battery,
                    contentDescription = null,
                    tint = palette.badgeFg,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                val pctStr = if (batteryInfo.first >= 0) "${batteryInfo.first}%" else "--%"
                val chargeSuffix = if (batteryInfo.second) " · Charging" else ""
                Text(
                    text = "$pctStr$chargeSuffix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onContainer,
                    maxLines = 1,
                )
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(palette.badgeBg)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = nextAlarm,
                style = MaterialTheme.typography.labelMedium,
                color = palette.badgeFg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WorldClockLocalWidget(
    spec: LocalWidgetSpec,
    palette: WidgetCardPalette,
) {
    val city = spec.subtitle?.takeIf { it.isNotBlank() } ?: "Manila"
    val zoneId = remember(city) { resolveZoneForCity(city) }
    val zdt = remember(zoneId) { java.time.ZonedDateTime.now(zoneId) }
    val localNow = remember { java.time.ZonedDateTime.now() }
    val timeText = remember(zdt) {
        zdt.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
    }
    val amPm = remember(zdt) {
        zdt.format(DateTimeFormatter.ofPattern("a", Locale.getDefault())).lowercase()
    }
    val offsetHours = remember(zdt, localNow) {
        val diff = (zdt.offset.totalSeconds - localNow.offset.totalSeconds) / 3600
        when {
            diff == 0 -> "Same time"
            diff > 0 -> "+$diff hrs"
            else -> "$diff hrs"
        }
    }
    val dayWord = remember(zdt, localNow) {
        when {
            zdt.toLocalDate().isAfter(localNow.toLocalDate()) -> "Tomorrow"
            zdt.toLocalDate().isBefore(localNow.toLocalDate()) -> "Yesterday"
            else -> "Today"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = PixelIcons.Clock,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = spec.title.ifBlank { "World clock" },
                style = MaterialTheme.typography.labelLarge,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column {
            Text(
                text = city,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = palette.onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onContainer,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = amPm,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = "$dayWord · $offsetHours",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 1,
            )
        }
    }
}

private fun resolveZoneForCity(city: String): java.time.ZoneId {
    val key = city.trim().lowercase()
    val map = mapOf(
        "manila" to "Asia/Manila",
        "tokyo" to "Asia/Tokyo",
        "london" to "Europe/London",
        "new york" to "America/New_York",
        "nyc" to "America/New_York",
        "los angeles" to "America/Los_Angeles",
        "la" to "America/Los_Angeles",
        "san francisco" to "America/Los_Angeles",
        "paris" to "Europe/Paris",
        "berlin" to "Europe/Berlin",
        "bratislava" to "Europe/Bratislava",
        "prague" to "Europe/Prague",
        "vienna" to "Europe/Vienna",
        "sydney" to "Australia/Sydney",
        "dubai" to "Asia/Dubai",
        "singapore" to "Asia/Singapore",
        "seoul" to "Asia/Seoul",
        "toronto" to "America/Toronto",
        "chicago" to "America/Chicago",
        "madrid" to "Europe/Madrid",
        "rome" to "Europe/Rome",
        "amsterdam" to "Europe/Amsterdam",
    )
    val zoneName = map[key]
    if (zoneName != null) {
        return runCatching { java.time.ZoneId.of(zoneName) }.getOrDefault(java.time.ZoneId.systemDefault())
    }
    return java.time.ZoneId.getAvailableZoneIds()
        .firstOrNull { it.substringAfterLast('/').replace('_', ' ').equals(key, ignoreCase = true) }
        ?.let { runCatching { java.time.ZoneId.of(it) }.getOrNull() }
        ?: java.time.ZoneId.systemDefault()
}
