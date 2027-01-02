package com.pk3ju.nothinglauncher.ui.components

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.foundation.border
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.pk3ju.nothinglauncher.data.BuiltInWidgetType
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val TileBg: Color @Composable get() = NothingTheme.colors.surface
private val SubChipBg: Color @Composable get() = NothingTheme.colors.surfaceElevated

/**
 * Dispatcher for all 56 self-contained Nothing OS widgets.
 * Every widget fills its grid cell bounds cleanly and adapts to any resized span.
 */
@Composable
fun RenderBuiltInWidget(
    type: BuiltInWidgetType,
    settings: LauncherSettings,
    widgetId: String = "",
    onEditQuickNote: () -> Unit,
    onToggleChecklist: (Int) -> Unit,
    onSetWaterCups: (Int) -> Unit = {},
    onToggleHabitDay: (Int) -> Unit = {},
    onSetMoodIndex: (Int) -> Unit = {},
    onOpenWeather: () -> Unit = {},
    onOpenEssential: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenGlyphEditor: () -> Unit = {},
    onGlyphWidgetTap: (widgetId: String, currentDesign: com.pk3ju.nothinglauncher.data.GlyphDesign) -> Unit = { _, _ -> onOpenGlyphEditor() },
    onExpandWidget: (BuiltInWidgetType, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (type) {
            // TIME & CLOCKS (10)
            BuiltInWidgetType.DOT_CLOCK -> DotClockWidget()
            BuiltInWidgetType.ANALOG_CLOCK -> AnalogClockWidget()
            BuiltInWidgetType.DUAL_CLOCK -> WorldClockWidget()
            BuiltInWidgetType.FLIP_CLOCK -> FlipClockWidget()
            BuiltInWidgetType.WORD_CLOCK -> WordClockWidget()
            BuiltInWidgetType.SECONDS_CIRCLE -> SecondsCircleWidget()
            BuiltInWidgetType.DATE_CARD -> DateCardWidget()
            BuiltInWidgetType.CALENDAR_MONTH -> CalendarMonthWidget()
            BuiltInWidgetType.WEEK_STRIP -> WeekStripWidget()
            BuiltInWidgetType.BINARY_CLOCK -> BinaryClockWidget()

            // WEATHER & ESSENTIAL (4)
            BuiltInWidgetType.WEATHER_CARD -> WeatherCardWidget(onOpenWeather)
            BuiltInWidgetType.WEATHER_FORECAST -> WeatherForecastWidget(onOpenWeather)
            BuiltInWidgetType.ESSENTIAL_TODAY -> EssentialTodayWidget(onOpenEssential)
            BuiltInWidgetType.MOON_PHASE -> MoonPhaseWidget()

            // PROGRESS & TRACKERS (8)
            BuiltInWidgetType.DAY_PROGRESS -> DayProgressWidget()
            BuiltInWidgetType.WEEK_PROGRESS -> WeekProgressWidget()
            BuiltInWidgetType.MONTH_PROGRESS -> MonthProgressWidget()
            BuiltInWidgetType.YEAR_PROGRESS -> YearProgressWidget()
            BuiltInWidgetType.HABIT_STREAK -> HabitStreakWidget(settings.habitMask, onToggleHabitDay)
            BuiltInWidgetType.WATER_TRACKER -> WaterTrackerWidget(settings.waterCups, onSetWaterCups)
            BuiltInWidgetType.MOOD_DOTS -> MoodDotsWidget(settings.moodIndex, onSetMoodIndex)
            BuiltInWidgetType.WEEKEND_COUNTDOWN -> WeekendCountdownWidget()

            // TOOLS & SENSORS (10)
            BuiltInWidgetType.STOPWATCH -> StopwatchWidget(widgetId) { onExpandWidget(BuiltInWidgetType.STOPWATCH, widgetId) }
            BuiltInWidgetType.COUNTDOWN -> CountdownWidget(widgetId) { onExpandWidget(BuiltInWidgetType.COUNTDOWN, widgetId) }
            BuiltInWidgetType.POMODORO -> PomodoroWidget(widgetId) { onExpandWidget(BuiltInWidgetType.POMODORO, widgetId) }
            BuiltInWidgetType.BREATHE_BOX -> BreatheBoxWidget()
            BuiltInWidgetType.COMPASS -> LiveCompassWidget()
            BuiltInWidgetType.BUBBLE_LEVEL -> BubbleLevelWidget()
            BuiltInWidgetType.LIGHT_METER -> LightMeterWidget()
            BuiltInWidgetType.STEP_COUNTER -> StepCounterWidget()
            BuiltInWidgetType.COUNTER -> TallyCounterWidget()
            BuiltInWidgetType.DICE_ROLLER -> DiceRollerWidget()

            // NOTES & PLAYFUL (6)
            BuiltInWidgetType.QUICK_NOTE -> QuickNoteCardWidget(settings.quickNoteText, onEditQuickNote)
            BuiltInWidgetType.CHECKLIST -> MiniChecklistWidget(settings.checklistLabels, settings.checklistStates, onToggleChecklist)
            BuiltInWidgetType.DAILY_QUOTE -> DailyQuoteWidget()
            BuiltInWidgetType.COIN_FLIP -> CoinFlipWidget()
            BuiltInWidgetType.DECISION_DOT -> DecisionDotWidget()
            BuiltInWidgetType.MORSE_CLOCK -> MorseClockWidget()

            // CONTROLS & SHORTCUTS (11)
            BuiltInWidgetType.TORCH_PILL -> TorchPillWidget()
            BuiltInWidgetType.WIFI_TILE -> QuickTileWidget(Icons.Default.Wifi, "WI-FI") { SafeIntents.openWifiSettings(it) }
            BuiltInWidgetType.BLUETOOTH_TILE -> QuickTileWidget(Icons.Default.Bluetooth, "BT") { SafeIntents.openBluetoothSettings(it) }
            BuiltInWidgetType.SOUND_TILE -> SoundModeWidget()
            BuiltInWidgetType.VOLUME_WIDGET -> VolumeControlWidget()
            BuiltInWidgetType.BRIGHTNESS_CARD -> BrightnessCardWidget()
            BuiltInWidgetType.CAMERA_PILL -> CameraGalleryPillWidget()
            BuiltInWidgetType.ALARM_SHORTCUT -> AlarmShortcutWidget()
            BuiltInWidgetType.QUICK_SETTINGS_ROW -> QuickSettingsRowWidget()
            BuiltInWidgetType.SEARCH_PILL -> SearchPillWidget()
            BuiltInWidgetType.NOTHING_APPS_PILL -> NothingAppsPillWidget(onOpenWeather, onOpenEssential, onOpenSettings)

            // SYSTEM & DEVICE (7)
            BuiltInWidgetType.BATTERY_BAR -> BatteryBarWidget()
            BuiltInWidgetType.BATTERY_RING -> BatteryRingWidget()
            BuiltInWidgetType.BATTERY_TEMP -> BatteryTempWidget()
            BuiltInWidgetType.STORAGE_BAR -> StorageWidget()
            BuiltInWidgetType.RAM_BAR -> RamWidget()
            BuiltInWidgetType.UPTIME_CARD -> UptimeWidget()
            BuiltInWidgetType.NETWORK_STATUS -> NetworkStatusWidget()
            BuiltInWidgetType.GLYPH_MATRIX -> GlyphMatrixWidget(
                widgetId = widgetId,
                settings = settings,
                onTap = onGlyphWidgetTap
            )
        }
    }
}

// 1. DOT_CLOCK (adapts cleanly to 1x1 square, 2x1 compact, or 2x2+ full)
@Composable
private fun DotClockWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberLiveClock()
    val hourStr = SimpleDateFormat("HH", Locale.getDefault()).format(Date(now.timeInMillis))
    val minStr = SimpleDateFormat("mm", Locale.getDefault()).format(Date(now.timeInMillis))
    val timeStr = "$hourStr:$minStr"
    val dayStr = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()
    val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable { SafeIntents.openClock(context) }
            .padding(10.dp)
    ) {
        val compactSquare = maxWidth < 115.dp && maxHeight < 115.dp
        val compactStrip = maxHeight < 115.dp && maxWidth >= 115.dp

        if (compactSquare) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(hourStr, color = c.onSurface, fontSize = 20.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
                Text(minStr, color = NothingPalette.Red, fontSize = 20.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
            }
        } else if (compactStrip) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
            ) {
                Text(timeStr, color = c.onSurface, fontSize = 24.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.End) {
                    Text(dayStr.take(3), color = NothingPalette.Red, fontSize = 10.sp, fontFamily = NothingDotFont)
                    Text(dateStr, color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont)
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize().padding(4.dp)
            ) {
                Column {
                    Text(dayStr, color = c.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp, maxLines = 1)
                    Text(dateStr, color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp, maxLines = 1)
                }
                DotMatrixDisplay(
                    text = timeStr,
                    dotColor = c.onSurface,
                    accentColor = NothingPalette.Red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(NothingPalette.Red))
                    Spacer(Modifier.width(6.dp))
                    Text("NOTHING OS", color = c.muted, fontSize = 8.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
                }
            }
        }
    }
}

// 2. ANALOG_CLOCK
@Composable
private fun AnalogClockWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberLiveClock()
    val hours = now.get(Calendar.HOUR)
    val minutes = now.get(Calendar.MINUTE)
    val seconds = now.get(Calendar.SECOND)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(TileBg)
            .clickable { SafeIntents.openClock(context) }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f

            for (i in 0 until 60) {
                val angle = Math.toRadians((i * 6 - 90).toDouble())
                val isHour = i % 5 == 0
                val outerR = r - 2f
                val innerR = if (isHour) r - 11f else r - 6f
                drawLine(
                    color = if (isHour) c.onSurface else c.muted.copy(alpha = 0.55f),
                    start = Offset(cx + (innerR * cos(angle)).toFloat(), cy + (innerR * sin(angle)).toFloat()),
                    end = Offset(cx + (outerR * cos(angle)).toFloat(), cy + (outerR * sin(angle)).toFloat()),
                    strokeWidth = if (isHour) 2.4f else 1.2f,
                    cap = StrokeCap.Round
                )
            }
            val hourAngle = Math.toRadians(((hours + minutes / 60f) * 30f - 90f).toDouble())
            drawLine(
                color = c.onSurface,
                start = Offset(cx - (r * 0.14f * cos(hourAngle)).toFloat(), cy - (r * 0.14f * sin(hourAngle)).toFloat()),
                end = Offset(cx + (r * 0.44f * cos(hourAngle)).toFloat(), cy + (r * 0.44f * sin(hourAngle)).toFloat()),
                strokeWidth = 4.4f,
                cap = StrokeCap.Round
            )
            val minAngle = Math.toRadians((minutes * 6f - 90f).toDouble())
            drawLine(
                color = c.onSurface,
                start = Offset(cx - (r * 0.16f * cos(minAngle)).toFloat(), cy - (r * 0.16f * sin(minAngle)).toFloat()),
                end = Offset(cx + (r * 0.68f * cos(minAngle)).toFloat(), cy + (r * 0.68f * sin(minAngle)).toFloat()),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            val secAngle = Math.toRadians((seconds * 6f - 90f).toDouble())
            drawLine(
                color = NothingPalette.Red,
                start = Offset(cx - (r * 0.14f * cos(secAngle)).toFloat(), cy - (r * 0.14f * sin(secAngle)).toFloat()),
                end = Offset(cx + (r * 0.78f * cos(secAngle)).toFloat(), cy + (r * 0.78f * sin(secAngle)).toFloat()),
                strokeWidth = 1.9f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = NothingPalette.Red,
                radius = 4.4f,
                center = Offset(cx + (r * 0.62f * cos(secAngle)).toFloat(), cy + (r * 0.62f * sin(secAngle)).toFloat())
            )
            drawCircle(color = NothingPalette.Red, radius = 3.2f, center = Offset(cx, cy))
        }
    }
}

// 3. DATE_CARD
@Composable
private fun DateCardWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberLiveClock(60_000L)
    val dayNum = SimpleDateFormat("dd", Locale.getDefault()).format(Date(now.timeInMillis))
    val month = SimpleDateFormat("MMM", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()
    val weekday = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable { SafeIntents.openCalendar(context) }
            .padding(14.dp)
    ) {
        Text(month, color = NothingPalette.Red, fontSize = 11.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
        Text(dayNum, color = c.onSurface, fontSize = 42.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Light)
        Text(weekday, color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
    }
}

// 4. CALENDAR_MONTH (adapts to 1x1 square date, 2x1 compact strip, or full month grid)
@Composable
private fun CalendarMonthWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberLiveClock(60_000L)
    val today = now.get(Calendar.DAY_OF_MONTH)
    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()
    val shortMonth = SimpleDateFormat("MMM", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()
    val shortDay = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(now.timeInMillis)).uppercase()

    val firstOfMonth = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val startOffset = (firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = buildList {
        repeat(startOffset) { add(0) }
        for (d in 1..daysInMonth) add(d)
    }
    val weeks = cells.chunked(7)

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable { SafeIntents.openCalendar(context) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        val compactSquare = maxWidth < 120.dp && maxHeight < 120.dp
        val compactStrip = maxHeight < 125.dp

        if (compactSquare) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(shortDay, color = NothingPalette.Red, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.sp)
                Text(today.toString(), color = c.onSurface, fontSize = 26.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
            }
        } else if (compactStrip) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
            ) {
                Column {
                    Text(shortDay, color = NothingPalette.Red, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
                    Text("$shortMonth ${now.get(Calendar.YEAR)}", color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont)
                }
                Text(today.toString(), color = c.onSurface, fontSize = 30.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = monthTitle,
                        color = c.onSurface,
                        fontSize = 11.sp,
                        fontFamily = NothingDotFont,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
                }

                Spacer(Modifier.height(2.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            color = c.muted,
                            fontSize = 9.sp,
                            fontFamily = NothingDotFont,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    weeks.take(6).forEach { week ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            for (i in 0 until 7) {
                                val day = week.getOrElse(i) { 0 }
                                val isToday = day == today
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (day > 0) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (isToday) NothingPalette.Red else Color.Transparent)
                                        ) {
                                            Text(
                                                text = day.toString(),
                                                color = if (isToday) c.onRed else c.onSurface,
                                                fontSize = 10.sp,
                                                fontFamily = NothingDotFont,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 5. WORLD_CLOCK
@Composable
private fun WorldClockWidget() {
    val c = NothingTheme.colors
    val now = rememberLiveClock(15_000L)
    val utcFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val tykFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("Asia/Tokyo") } }
    val d = Date(now.timeInMillis)

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("UTC", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
            Text(utcFmt.format(d), color = c.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Medium)
        }
        Box(Modifier.width(1.dp).height(26.dp).background(SubChipBg))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TYO", color = NothingPalette.Red, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
            Text(tykFmt.format(d), color = c.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Medium)
        }
    }
}

// 6. SECONDS_CIRCLE
@Composable
private fun SecondsCircleWidget() {
    val c = NothingTheme.colors
    val now = rememberLiveClock()
    val sec = SimpleDateFormat("ss", Locale.getDefault()).format(Date(now.timeInMillis))
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(TileBg)
            .padding(8.dp)
    ) {
        Text("SEC", color = NothingPalette.Red, fontSize = 8.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
        Text(sec, color = c.onSurface, fontSize = 22.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
    }
}

// 7. DAY_PROGRESS
@Composable
private fun DayProgressWidget() {
    val c = NothingTheme.colors
    val now = rememberLiveClock(30_000L)
    val mins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val pct = ((mins * 100f) / 1440f).roundToInt().coerceIn(0, 100)
    DotProgressCard(label = "DAY", percent = pct, accent = c.onSurface)
}

// 8. YEAR_PROGRESS
@Composable
private fun YearProgressWidget() {
    val c = NothingTheme.colors
    val now = rememberLiveClock(60_000L)
    val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
    val maxDays = now.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(365)
    val pct = ((dayOfYear * 100f) / maxDays).roundToInt().coerceIn(0, 100)
    DotProgressCard(label = "YR D$dayOfYear", percent = pct, accent = NothingPalette.Red)
}

// 9. STOPWATCH (tap to expand into animated Nothing OS modal popup)
@Composable
private fun StopwatchWidget(widgetId: String = "", onExpand: () -> Unit = {}) {
    val c = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.stopwatch(widgetId) }

    LaunchedEffect(state.running) {
        var last = SystemClock.elapsedRealtime()
        while (state.running) {
            delay(100L)
            val now = SystemClock.elapsedRealtime()
            state.elapsedMs += (now - last)
            last = now
        }
    }

    val secs = (state.elapsedMs / 1000) % 60
    val mins = (state.elapsedMs / 60000) % 60
    val tenths = (state.elapsedMs / 100) % 10
    val formatted = String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable(onClick = onExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (state.running) c.red else c.muted)
                )
                Spacer(Modifier.width(6.dp))
                Text("STOPWATCH", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(formatted, color = c.onSurface, fontSize = 20.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = if (state.running) "LIVE" else "TAP",
            color = if (state.running) c.red else c.muted,
            fontSize = 9.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.sp
        )
    }
}

// 10. COUNTDOWN (tap to expand into animated Nothing OS modal popup)
@Composable
private fun CountdownWidget(widgetId: String = "", onExpand: () -> Unit = {}) {
    val c = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.countdown(widgetId) }

    LaunchedEffect(state.running) {
        while (state.running && state.remainingSec > 0) {
            delay(1000L)
            state.remainingSec = (state.remainingSec - 1).coerceAtLeast(0)
            if (state.remainingSec == 0) state.running = false
        }
    }

    val m = state.remainingSec / 60
    val s = state.remainingSec % 60
    val progress = if (state.totalSec > 0) state.remainingSec.toFloat() / state.totalSec.toFloat() else 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable(onClick = onExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (state.running) c.red else c.muted)
                )
                Spacer(Modifier.width(6.dp))
                Text("TIMER", color = c.red, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "%02d:%02d", m, s),
                color = c.onSurface,
                fontSize = 20.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(c.surfaceElevated, -90f, 360f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                drawArc(c.red, -90f, 360f * progress, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

// 11. POMODORO (tap to expand into animated Nothing OS modal popup)
@Composable
private fun PomodoroWidget(widgetId: String = "", onExpand: () -> Unit = {}) {
    val c = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.pomodoro(widgetId) }

    LaunchedEffect(state.running) {
        while (state.running && state.remainingSec > 0) {
            delay(1000L)
            state.remainingSec = (state.remainingSec - 1).coerceAtLeast(0)
            if (state.remainingSec == 0) state.running = false
        }
    }

    val progress = if (state.totalSec > 0) state.remainingSec.toFloat() / state.totalSec.toFloat() else 0f
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable(onClick = onExpand)
            .padding(14.dp)
    ) {
        Text(
            text = "FOCUS ${state.totalSec / 60}M",
            color = if (state.running) c.red else c.muted,
            fontSize = 9.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.3.sp
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(c.surfaceElevated, -90f, 360f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                drawArc(c.red, -90f, 360f * progress, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", state.remainingSec / 60, state.remainingSec % 60),
                color = c.onSurface,
                fontSize = 13.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = if (state.running) "ACTIVE" else "TAP TO SET",
            color = c.muted,
            fontSize = 8.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.sp
        )
    }
}

// 12. COMPASS (Live Magnetic Heading via SensorManager!)
@Composable
private fun LiveCompassWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var azimuthDeg by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            private val rotMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    try {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        azimuthDeg = (deg + 360f) % 360f
                    } catch (_: Exception) {
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && rotSensor != null) {
            try {
                sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Exception) {
            }
        }
        onDispose {
            try {
                sm?.unregisterListener(listener)
            } catch (_: Exception) {
            }
        }
    }

    val headingInt = azimuthDeg.roundToInt() % 360
    val cardinal = when {
        headingInt < 23 || headingInt >= 338 -> "N"
        headingInt < 68 -> "NE"
        headingInt < 113 -> "E"
        headingInt < 158 -> "SE"
        headingInt < 203 -> "S"
        headingInt < 248 -> "SW"
        headingInt < 293 -> "W"
        else -> "NW"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(TileBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f

            // Rotating tick ring
            for (i in 0 until 36) {
                val deg = i * 10f - azimuthDeg - 90f
                val rad = Math.toRadians(deg.toDouble())
                val isNorth = i == 0
                val isCardinal = i % 9 == 0
                val outerR = r - 2f
                val innerR = when {
                    isNorth -> r - 14f
                    isCardinal -> r - 10f
                    else -> r - 6f
                }
                drawLine(
                    color = when {
                        isNorth -> NothingPalette.Red
                        isCardinal -> c.onSurface
                        else -> c.muted.copy(alpha = 0.45f)
                    },
                    start = Offset(cx + (innerR * cos(rad)).toFloat(), cy + (innerR * sin(rad)).toFloat()),
                    end = Offset(cx + (outerR * cos(rad)).toFloat(), cy + (outerR * sin(rad)).toFloat()),
                    strokeWidth = if (isNorth) 3.4f else if (isCardinal) 2.2f else 1.1f,
                    cap = StrokeCap.Round
                )
            }
            // Fixed top lubber marker (red dot)
            drawCircle(color = NothingPalette.Red, radius = 3.5f, center = Offset(cx, 6f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(cardinal, color = NothingPalette.Red, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
            Text("${headingInt}°", color = c.onSurface, fontSize = 20.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
        }
    }
}

// 13. COUNTER
@Composable
private fun TallyCounterWidget() {
    val c = NothingTheme.colors
    var count by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .padding(horizontal = 12.dp)
    ) {
        MiniRoundBtn(Icons.Default.Remove, active = false) {
            count = (count - 1).coerceAtLeast(0)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { count = 0 }) {
            Text("COUNT", color = c.muted, fontSize = 8.sp, fontFamily = NothingDotFont)
            Text(count.toString(), color = c.onSurface, fontSize = 20.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
        MiniRoundBtn(Icons.Default.Add, active = true) {
            count++
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

// 14. QUICK_NOTE
@Composable
private fun QuickNoteCardWidget(noteText: String, onEdit: () -> Unit) {
    val c = NothingTheme.colors
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .clickable { onEdit() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(NothingPalette.Red))
            Spacer(Modifier.width(6.dp))
            Text("NOTE", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(noteText, color = c.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// 15. CHECKLIST
@Composable
private fun MiniChecklistWidget(
    labels: List<String>,
    states: List<Boolean>,
    onToggle: (Int) -> Unit
) {
    val c = NothingTheme.colors
    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .padding(14.dp)
    ) {
        Text("TASKS", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
        labels.indices.forEach { i ->
            val checked = states.getOrElse(i) { false }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(i) }
                    .padding(vertical = 2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (checked) NothingPalette.Red else SubChipBg)
                ) {
                    if (checked) {
                        Icon(Icons.Default.Check, null, tint = c.onSurface, modifier = Modifier.size(11.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = labels[i],
                    color = if (checked) c.muted else c.onSurface,
                    fontSize = 11.sp,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// 16. TORCH_PILL (adapts to 1x1 circle/square or 2x1+ pill)
@Composable
private fun TorchPillWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var torchOn by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else if (torchOn) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "torchScale"
    )
    val bg by animateColorAsState(
        targetValue = if (torchOn) NothingPalette.Red else TileBg,
        animationSpec = tween(220),
        label = "torchBg"
    )
    val fg by animateColorAsState(
        targetValue = if (torchOn) c.onRed else c.onSurface,
        animationSpec = tween(220),
        label = "torchFg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (torchOn) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "torchIconScale"
    )

    androidx.compose.foundation.layout.BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(32.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = !torchOn
                if (SafeIntents.toggleTorch(context, next)) torchOn = next
            }
            .padding(horizontal = 10.dp)
    ) {
        val compact = maxWidth < 115.dp
        if (compact) {
            AnimatedContent(
                targetState = torchOn,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "torchIcon"
            ) { on ->
                Icon(
                    imageVector = if (on) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = "Torch",
                    tint = fg,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = "Torch",
                    tint = fg,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                )
                Spacer(Modifier.width(8.dp))
                AnimatedContent(
                    targetState = torchOn,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "torchLabel"
                ) { on ->
                    Text(
                        text = if (on) "ON" else "Torch",
                        color = fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// 17 & 18. WIFI_TILE / BLUETOOTH_TILE
@Composable
private fun QuickTileWidget(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: (Context) -> Unit
) {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "quickTileScale"
    )
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(TileBg)
            .clickable(interactionSource = interaction, indication = null) { onClick(context) }
    ) {
        Icon(icon, label, tint = c.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = c.muted, fontSize = 8.sp, fontFamily = NothingDotFont)
    }
}

// 19. SOUND_TILE
@Composable
private fun SoundModeWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL) }
    LaunchedEffect(Unit) {
        while (true) {
            mode = try {
                (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.ringerMode
                    ?: AudioManager.RINGER_MODE_NORMAL
            } catch (_: Exception) {
                AudioManager.RINGER_MODE_NORMAL
            }
            delay(3_000L)
        }
    }
    val (icon, label, isSilent) = when (mode) {
        AudioManager.RINGER_MODE_SILENT -> Triple(Icons.Default.NotificationsOff, "SILENT", true)
        AudioManager.RINGER_MODE_VIBRATE -> Triple(Icons.Default.Vibration, "VIB", false)
        else -> Triple(Icons.Default.NotificationsActive, "RING", false)
    }
    val bg by animateColorAsState(
        targetValue = if (isSilent) NothingPalette.Red else TileBg,
        animationSpec = tween(220),
        label = "soundBg"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "soundScale"
    )
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null) { SafeIntents.openSoundSettings(context) }
    ) {
        Icon(icon, label, tint = c.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = c.onSurface, fontSize = 8.sp, fontFamily = NothingDotFont)
    }
}

// 20. VOLUME_WIDGET
@Composable
private fun VolumeControlWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val am = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var volPct by remember { mutableIntStateOf(readMediaVolumePct(am)) }

    DisposableEffect(context, am) {
        val refresh = { volPct = readMediaVolumePct(am) }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        try {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Exception) {
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refresh()
            }
        }
        try {
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        } catch (_: Exception) {
        }
        refresh()
        onDispose {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            try { context.contentResolver.unregisterContentObserver(observer) } catch (_: Exception) {}
        }
    }

    fun stepVolume(deltaSign: Int) {
        if (am == null) return
        try {
            val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                am.getStreamMinVolume(AudioManager.STREAM_MUSIC)
            } else {
                0
            }
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val step = (maxVol / 15).coerceAtLeast(1)
            val target = (curVol + deltaSign * step).coerceIn(minVol, maxVol)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            volPct = readMediaVolumePct(am)
        } catch (_: Exception) {
            try {
                val dir = if (deltaSign > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
                volPct = readMediaVolumePct(am)
            } catch (_: Exception) {
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .padding(horizontal = 10.dp)
    ) {
        MiniRoundBtn(Icons.Default.Remove, active = false) { stepVolume(-1) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            context.startActivity(Intent(Settings.Panel.ACTION_VOLUME).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            })
                        } else {
                            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                        }
                        volPct = readMediaVolumePct(am)
                    } catch (_: Exception) {
                    }
                }
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(Icons.Default.VolumeUp, "Volume", tint = if (volPct == 0) NothingPalette.Red else c.muted, modifier = Modifier.size(14.dp))
            Text("$volPct%", color = c.onSurface, fontSize = 13.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
        }
        MiniRoundBtn(Icons.Default.Add, active = true) { stepVolume(1) }
    }
}

// 21. CAMERA_PILL
@Composable
private fun CameraGalleryPillWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(30.dp))
            .background(TileBg)
            .padding(horizontal = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SubChipBg)
                .clickable {
                    try {
                        context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    } catch (_: Exception) {
                    }
                }
        ) {
            Icon(Icons.Default.CameraAlt, "Camera", tint = c.onSurface, modifier = Modifier.size(18.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SubChipBg)
                .clickable {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    } catch (_: Exception) {
                    }
                }
        ) {
            Icon(Icons.Default.PhotoLibrary, "Gallery", tint = c.onSurface, modifier = Modifier.size(18.dp))
        }
    }
}

// 22. BATTERY_BAR
@Composable
private fun BatteryBarWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val battery = rememberLiveBattery(context)
    val accent = if (battery.isCharging || battery.level <= 20) NothingPalette.Red else c.onSurface
    DotProgressCard(
        label = if (battery.isCharging) "CHG" else "BAT",
        percent = battery.level,
        accent = accent
    )
}

// 23. BATTERY_RING
@Composable
private fun BatteryRingWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val battery = rememberLiveBattery(context)
    val accent = if (battery.isCharging || battery.level <= 20) NothingPalette.Red else c.onSurface
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(TileBg)
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(c.surfaceElevated, -90f, 360f, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            drawArc(accent, -90f, 360f * (battery.level / 100f), false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        }
        Text("${battery.level}%", color = c.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
    }
}

// 24. STORAGE_BAR
@Composable
private fun StorageWidget() {
    val c = NothingTheme.colors
    var pct by remember { mutableIntStateOf(readStoragePct()) }
    LaunchedEffect(Unit) {
        while (true) {
            pct = readStoragePct()
            delay(30_000L)
        }
    }
    DotProgressCard(label = "DISK", percent = pct, accent = if (pct >= 85) NothingPalette.Red else c.onSurface)
}

// 25. RAM_BAR
@Composable
private fun RamWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var pct by remember { mutableIntStateOf(readRamPct(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            pct = readRamPct(context)
            delay(10_000L)
        }
    }
    DotProgressCard(label = "RAM", percent = pct, accent = if (pct >= 85) NothingPalette.Red else c.onSurface)
}

// 26. UPTIME_CARD
@Composable
private fun UptimeWidget() {
    val c = NothingTheme.colors
    var uptimeStr by remember { mutableStateOf(formatUptime()) }
    LaunchedEffect(Unit) {
        while (true) {
            uptimeStr = formatUptime()
            delay(30_000L)
        }
    }
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(TileBg)
            .padding(horizontal = 16.dp)
    ) {
        Text("UPTIME", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(2.dp))
        Text(uptimeStr, color = c.onSurface, fontSize = 15.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
    }
}

// --- Shared helpers ---

@Composable
private fun DotProgressCard(label: String, percent: Int, accent: Color) {
    val c = NothingTheme.colors
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(30.dp))
            .background(TileBg)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.sp)
            Text("$percent%", color = c.onSurface, fontSize = 13.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            val filled = ((percent + 5) / 10).coerceIn(0, 10)
            for (i in 0 until 10) {
                Box(Modifier.size(5.5.dp).clip(CircleShape).background(if (i < filled) accent else SubChipBg))
            }
        }
    }
}

@Composable
private fun MiniRoundBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val c = NothingTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) NothingPalette.Red else SubChipBg)
            .clickable { onClick() }
    ) {
        Icon(icon, null, tint = c.onSurface, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DotMatrixDisplay(
    text: String,
    dotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val c = NothingTheme.colors
    Canvas(modifier = modifier) {
        val chars = text.toList()
        if (chars.isEmpty()) return@Canvas
        val colsPerChar = 5
        val gapCols = 1
        val rows = 7
        val totalCols = chars.sumOf { if (it == ':') 2 else colsPerChar } + (chars.size - 1) * gapCols
        val step = minOf(size.width / totalCols.toFloat(), size.height / rows.toFloat())
        val dotRadius = step * 0.37f
        val startY = (size.height - rows * step) / 2f

        var colOffset = 0
        for (ch in chars) {
            val pattern = DOT_GLYPHS[ch]
            val charWidth = if (ch == ':') 2 else colsPerChar
            if (pattern != null) {
                for (r in 0 until rows) {
                    val rowStr = pattern[r]
                    for (c in rowStr.indices) {
                        if (rowStr[c] == '#') {
                            drawCircle(
                                color = if (ch == ':') accentColor else dotColor,
                                radius = dotRadius,
                                center = Offset((colOffset + c + 0.5f) * step, startY + (r + 0.5f) * step)
                            )
                        }
                    }
                }
            }
            colOffset += charWidth + gapCols
        }
    }
}

@Composable
private fun rememberLiveClock(intervalMs: Long = 1_000L): Calendar {
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            now = Calendar.getInstance()
            delay(intervalMs)
        }
    }
    return now
}

private data class BatteryState(val level: Int, val isCharging: Boolean)

@Composable
private fun rememberLiveBattery(context: Context): BatteryState {
    var battery by remember { mutableStateOf(readBatteryState(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent?.let { battery = parseBatteryIntent(it) }
            }
        }
        try {
            ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }
    return battery
}

private fun readBatteryState(context: Context): BatteryState {
    return try {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        intent?.let { parseBatteryIntent(it) } ?: BatteryState(0, false)
    } catch (_: Exception) {
        BatteryState(0, false)
    }
}

private fun parseBatteryIntent(intent: Intent): BatteryState {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val pct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(pct, charging)
}

private fun readMediaVolumePct(am: AudioManager?): Int {
    if (am == null) return 0
    return try {
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        ((cur * 100f) / max).roundToInt().coerceIn(0, 100)
    } catch (_: Exception) {
        0
    }
}

private fun readStoragePct(): Int {
    return try {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        (((total - stat.availableBytes) * 100L) / total).toInt().coerceIn(0, 100)
    } catch (_: Exception) {
        0
    }
}

private fun readRamPct(context: Context): Int {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val total = mi.totalMem.coerceAtLeast(1L)
        (((total - mi.availMem) * 100L) / total).toInt().coerceIn(0, 100)
    } catch (_: Exception) {
        0
    }
}

private fun formatUptime(): String {
    val totalMin = SystemClock.elapsedRealtime() / 60_000L
    val days = totalMin / (60 * 24)
    val hours = (totalMin / 60) % 24
    val mins = totalMin % 60
    return if (days > 0) "${days}d ${hours}h" else "${hours}h ${mins}m"
}

private val DOT_GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf(" ### ", "#   #", "#  ##", "# # #", "##  #", "#   #", " ### "),
    '1' to listOf("  #  ", " ##  ", "  #  ", "  #  ", "  #  ", "  #  ", " ### "),
    '2' to listOf(" ### ", "#   #", "    #", "  ## ", " #   ", "#    ", "#####"),
    '3' to listOf(" ### ", "#   #", "    #", "  ## ", "    #", "#   #", " ### "),
    '4' to listOf("   # ", "  ## ", " # # ", "#  # ", "#####", "   # ", "   # "),
    '5' to listOf("#####", "#    ", "#### ", "    #", "    #", "#   #", " ### "),
    '6' to listOf(" ### ", "#    ", "#### ", "#   #", "#   #", "#   #", " ### "),
    '7' to listOf("#####", "    #", "   # ", "  #  ", " #   ", " #   ", " #   "),
    '8' to listOf(" ### ", "#   #", "#   #", " ### ", "#   #", "#   #", " ### "),
    '9' to listOf(" ### ", "#   #", "#   #", " ####", "    #", "   # ", " ##  "),
    ':' to listOf("  ", " #", "  ", "  ", "  ", " #", "  ")
)

@Composable
private fun GlyphMatrixWidget(
    widgetId: String,
    settings: LauncherSettings,
    onTap: (String, com.pk3ju.nothinglauncher.data.GlyphDesign) -> Unit
) {
    val c = NothingTheme.colors
    val design = settings.designForWidget(widgetId)
    var frameIdx by remember(design.id) { mutableIntStateOf(0) }
    var paused by remember(widgetId) { mutableStateOf(false) }

    // Live timer countdown when glyphShowTimer is enabled
    var timerSec by remember(settings.glyphTimerSeconds, settings.glyphShowTimer, settings.glyphTimerNonce) {
        mutableIntStateOf(settings.glyphTimerSeconds)
    }
    LaunchedEffect(settings.glyphShowTimer) {
        if (!settings.glyphShowTimer) {
            paused = false
        }
    }
    LaunchedEffect(settings.glyphShowTimer, settings.glyphTimerSeconds, settings.glyphTimerNonce, paused) {
        if (settings.glyphShowTimer && !paused) {
            while (timerSec > 0) {
                kotlinx.coroutines.delay(1000L)
                timerSec = (timerSec - 1).coerceAtLeast(0)
            }
        }
    }

    LaunchedEffect(design.id, design.mode, design.fps, design.frames.size, paused, settings.glyphShowTimer) {
        if (!settings.glyphShowTimer && !paused && design.mode == com.pk3ju.nothinglauncher.data.GlyphMode.ANIMATION && design.frames.size > 1) {
            while (true) {
                kotlinx.coroutines.delay((1000L / design.fps.coerceIn(1, 15)).coerceAtLeast(60L))
                frameIdx = (frameIdx + 1) % design.frames.size
            }
        } else {
            frameIdx = 0
        }
    }

    val shape = if (design.maskCircular) CircleShape else RoundedCornerShape(24.dp)
    androidx.compose.foundation.layout.BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(if (c.isLight) c.surface else Color(0xFF141414))
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, shape) else Modifier)
            .clickable {
                if (settings.glyphTapAction == com.pk3ju.nothinglauncher.data.LauncherPrefs.GLYPH_TAP_PLAY_PAUSE) {
                    paused = !paused
                } else {
                    onTap(widgetId, design)
                }
            }
            .padding(8.dp)
    ) {
        val side = minOf(maxWidth, maxHeight)
        if (settings.glyphShowTimer) {
            val total = settings.glyphTimerSeconds.coerceAtLeast(1)
            val timerDesign = remember(timerSec, total) {
                com.pk3ju.nothinglauncher.data.GlyphDesign(
                    id = "live_timer",
                    name = "Timer",
                    mode = com.pk3ju.nothinglauncher.data.GlyphMode.STATIC,
                    frames = listOf(
                        com.pk3ju.nothinglauncher.data.GlyphMatrixMath.renderTimerFrame(17, 17, timerSec, total)
                    )
                )
            }
            com.pk3ju.nothinglauncher.ui.screens.GlyphMatrixCanvas(
                design = timerDesign,
                frameIndex = 0,
                modifier = Modifier.size(side)
            )
        } else {
            com.pk3ju.nothinglauncher.ui.screens.GlyphMatrixCanvas(
                design = design,
                frameIndex = frameIdx,
                modifier = Modifier.size(side)
            )
        }
    }
}
