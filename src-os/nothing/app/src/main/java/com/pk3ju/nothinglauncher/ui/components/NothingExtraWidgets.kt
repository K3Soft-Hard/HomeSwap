package com.pk3ju.nothinglauncher.ui.components

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val ExtraTileBg: Color @Composable get() = NothingTheme.colors.surface
private val ExtraChipBg: Color @Composable get() = NothingTheme.colors.surfaceElevated

@Composable
private fun rememberNowTicker(intervalMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(intervalMs)
        }
    }
    return now
}

// 1. Split Flip Clock
@Composable
fun FlipClockWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberNowTicker(1000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val hh = "%02d".format(cal.get(Calendar.HOUR_OF_DAY))
    val mm = "%02d".format(cal.get(Calendar.MINUTE))
    val blink = (cal.get(Calendar.SECOND) % 2) == 0

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openClock(context) }
            .padding(10.dp)
    ) {
        FlipPanel(text = hh, modifier = Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (blink) NothingPalette.Red else c.muted.copy(alpha = 0.35f)))
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (blink) NothingPalette.Red else c.muted.copy(alpha = 0.35f)))
        }
        FlipPanel(text = mm, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FlipPanel(text: String, modifier: Modifier = Modifier) {
    val c = NothingTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(NothingTheme.colors.surfaceDeep)
    ) {
        Text(
            text = text,
            color = c.onSurface,
            fontSize = 28.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(ExtraTileBg)
        )
    }
}

// 2. Typographic Word Clock
@Composable
fun WordClockWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberNowTicker(15_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val min = cal.get(Calendar.MINUTE)
    val nextHour = if (hour12 == 12) 1 else hour12 + 1
    val hourWords = arrayOf("", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN", "TWELVE")
    val phrase = when {
        min < 5 -> "IT IS\n${hourWords[hour12]}\nO'CLOCK"
        min < 13 -> "TEN PAST\n${hourWords[hour12]}"
        min < 20 -> "QUARTER\nPAST\n${hourWords[hour12]}"
        min < 27 -> "TWENTY\nPAST\n${hourWords[hour12]}"
        min < 35 -> "HALF PAST\n${hourWords[hour12]}"
        min < 43 -> "TWENTY TO\n${hourWords[nextHour]}"
        min < 52 -> "QUARTER\nTO\n${hourWords[nextHour]}"
        else -> "NEARLY\n${hourWords[nextHour]}"
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openClock(context) }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("WORD TIME", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
        }
        Text(
            text = phrase,
            color = c.onSurface,
            fontSize = 18.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp
        )
    }
}

// 3. Mon-Sun Week Strip
@Composable
fun WeekStripWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberNowTicker(60_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val todayDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // 0=Mon..6=Sun
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    val startOfWeek = remember(now) {
        (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -todayDow) }
    }

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openCalendar(context) }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        repeat(7) { idx ->
            val dCal = (startOfWeek.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
            val dayNum = dCal.get(Calendar.DAY_OF_MONTH)
            val isToday = idx == todayDow
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isToday) NothingPalette.Red else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = labels[idx],
                    color = if (isToday) c.onRed else c.muted,
                    fontSize = 10.sp,
                    fontFamily = NothingDotFont
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = dayNum.toString(),
                    color = c.onSurface,
                    fontSize = 13.sp,
                    fontFamily = NothingDotFont,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// 4. Dot-Matrix BCD Binary Clock
@Composable
fun BinaryClockWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberNowTicker(1000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val digits = listOf(
        cal.get(Calendar.HOUR_OF_DAY) / 10,
        cal.get(Calendar.HOUR_OF_DAY) % 10,
        cal.get(Calendar.MINUTE) / 10,
        cal.get(Calendar.MINUTE) % 10,
        cal.get(Calendar.SECOND) / 10,
        cal.get(Calendar.SECOND) % 10
    )

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openClock(context) }
            .padding(12.dp)
    ) {
        Text("BCD MATRIX", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.3.sp)
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            digits.forEachIndexed { colIdx, value ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (bit in 3 downTo 0) {
                        val on = ((value shr bit) and 1) == 1
                        val color = when {
                            on && colIdx >= 4 -> NothingPalette.Red
                            on -> c.onSurface
                            else -> NothingTheme.colors.surfaceElevated
                        }
                        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                    }
                }
            }
        }
    }
}

// 5. Week Progress
@Composable
fun WeekProgressWidget() {
    val c = NothingTheme.colors
    val now = rememberNowTicker(60_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // 0..6
    val frac = ((dow + cal.get(Calendar.HOUR_OF_DAY) / 24f) / 7f).coerceIn(0f, 1f)
    ProgressDotCard(title = "WEEK", percent = (frac * 100).roundToInt(), filledDots = (frac * 7).roundToInt(), totalDots = 7)
}

// 6. Month Progress
@Composable
fun MonthProgressWidget() {
    val c = NothingTheme.colors
    val now = rememberNowTicker(60_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
    val frac = (day.toFloat() / maxDays.toFloat()).coerceIn(0f, 1f)
    ProgressDotCard(title = "MONTH", percent = (frac * 100).roundToInt(), filledDots = (frac * 10).roundToInt(), totalDots = 10)
}

@Composable
private fun ProgressDotCard(title: String, percent: Int, filledDots: Int, totalDots: Int) {
    val c = NothingTheme.colors
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(title, color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Text("$percent%", color = c.onSurface, fontSize = 15.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            repeat(totalDots) { idx ->
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (idx < filledDots) NothingPalette.Red else NothingTheme.colors.surfaceElevated)
                )
            }
        }
    }
}

// 7. Interactive 7-Day Habit Streak Tracker
@Composable
fun HabitStreakWidget(habitMask: Int, onToggleDay: (Int) -> Unit) {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val count = (0..6).count { ((habitMask shr it) and 1) == 1 }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("STREAK", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.3.sp)
            Text("$count/7", color = NothingPalette.Red, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { idx, label ->
                val done = ((habitMask shr idx) and 1) == 1
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (done) NothingPalette.Red else ExtraChipBg)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDay(idx)
                        }
                ) {
                    Text(label, color = if (done) c.onRed else c.onSurface, fontSize = 9.sp, fontFamily = NothingDotFont)
                }
            }
        }
    }
}

// 8. Interactive Hydration 8-Cup Tracker
@Composable
fun WaterTrackerWidget(cups: Int, onSetCups: (Int) -> Unit) {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSetCups(if (cups >= 8) 0 else cups + 1)
            }
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("WATER", color = c.muted, fontSize = 10.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Text("$cups/8", color = c.onSurface, fontSize = 14.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            repeat(8) { idx ->
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (idx < cups) c.onSurface else NothingTheme.colors.surfaceElevated)
                )
            }
        }
    }
}

// 9. Interactive 5-Dot Daily Mood Selector
@Composable
fun MoodDotsWidget(moodIndex: Int, onSetMood: (Int) -> Unit) {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val labels = listOf("LOW", "TIRED", "OK", "GOOD", "PEAK")
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(13.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("MOOD", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Text(labels[moodIndex.coerceIn(0, 4)], color = c.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            repeat(5) { idx ->
                val active = idx == moodIndex
                Box(
                    Modifier
                        .size(if (active) 20.dp else 16.dp)
                        .clip(CircleShape)
                        .background(if (active) NothingPalette.Red else ExtraChipBg)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetMood(idx)
                        }
                )
            }
        }
    }
}

// 10. Weekend Countdown
@Composable
fun WeekendCountdownWidget() {
    val c = NothingTheme.colors
    val now = rememberNowTicker(60_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val daysLeft = when (dow) {
        Calendar.SATURDAY, Calendar.SUNDAY -> 0
        else -> Calendar.SATURDAY - dow
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Text("WEEKEND", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
        Text(
            text = if (daysLeft == 0) "NOW" else "${daysLeft}D LEFT",
            color = if (daysLeft == 0) NothingPalette.Red else c.onSurface,
            fontSize = 20.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
    }
}

// 11. Interactive 4-4-4-4 Box Breathing Guide
@Composable
fun BreatheBoxWidget() {
    val c = NothingTheme.colors
    var running by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) } // 0=INHALE, 1=HOLD, 2=EXHALE, 3=HOLD
    val phases = listOf("INHALE", "HOLD", "EXHALE", "HOLD")

    LaunchedEffect(running) {
        while (running) {
            delay(4000L)
            phaseIndex = (phaseIndex + 1) % 4
        }
    }

    val targetScale = when {
        !running -> 0.45f
        phaseIndex == 0 || phaseIndex == 1 -> 0.92f
        else -> 0.38f
    }
    val animRadius by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 3600),
        label = "breatheRadius"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { running = !running }
            .padding(12.dp)
    ) {
        Text(
            text = if (running) phases[phaseIndex] else "BREATHE",
            color = if (running) NothingPalette.Red else c.muted,
            fontSize = 10.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.4.sp
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension * 0.44f
                drawCircle(c.onSurface.copy(alpha = 0.14f), maxR, style = Stroke(width = 1.5.dp.toPx()))
                drawCircle(
                    color = if (running) NothingPalette.Red.copy(alpha = 0.85f) else c.onSurface.copy(alpha = 0.5f),
                    radius = maxR * animRadius
                )
            }
        }
        Text(
            text = if (running) "4-4-4-4" else "TAP TO START",
            color = c.muted,
            fontSize = 9.sp,
            fontFamily = NothingDotFont
        )
    }
}

// 12. Live Accelerometer Spirit Level
@Composable
fun BubbleLevelWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var tiltX by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                tiltX = (tiltX * 0.8f) + (event.values[0] * 0.2f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && accel != null) {
            try {
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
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

    val deg = (tiltX * 9f).roundToInt().coerceIn(-90, 90)
    val isLevel = abs(deg) <= 2

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("LEVEL", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Text("${deg}°", color = if (isLevel) NothingPalette.Red else c.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            drawLine(c.onSurface.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2.dp.toPx())
            drawLine(c.onSurface.copy(alpha = 0.5f), Offset(size.width / 2f, 2f), Offset(size.width / 2f, size.height - 2f), strokeWidth = 1.5.dp.toPx())
            val norm = (tiltX / 9.8f).coerceIn(-1f, 1f)
            val bx = (size.width / 2f) - norm * (size.width * 0.42f)
            drawCircle(if (isLevel) NothingPalette.Red else c.onSurface, radius = 7.dp.toPx(), center = Offset(bx, cy))
        }
    }
}

// 13. Live Ambient Light Sensor Lux Meter
@Composable
fun LightMeterWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var lux by remember { mutableFloatStateOf(-1f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val light = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                lux = event.values[0]
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && light != null) {
            try {
                sm.registerListener(listener, light, SensorManager.SENSOR_DELAY_NORMAL)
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

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Text("LUX", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
        Text(
            text = if (lux >= 0f) "${lux.roundToInt()} lx" else "N/A",
            color = c.onSurface,
            fontSize = 18.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

// 14. Live Hardware Step Counter / Pedometer
@Composable
fun StepCounterWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var steps by remember { mutableIntStateOf(0) }
    var available by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val stepSensor = sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        available = stepSensor != null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                steps = event.values[0].roundToInt()
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && stepSensor != null) {
            try {
                sm.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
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

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("STEPS", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (available) NothingPalette.Red else c.muted))
        }
        Text(
            text = if (available) steps.toString() else "--",
            color = c.onSurface,
            fontSize = 20.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
    }
}

// 15. Dot-Matrix Tap-to-Roll Die (1-6)
@Composable
fun DiceRollerWidget() {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var value by remember { mutableIntStateOf(5) }
    val spin = remember { androidx.compose.animation.core.Animatable(0f) }
    val bounce = remember { androidx.compose.animation.core.Animatable(1f) }
    val pips = remember(value) {
        when (value) {
            1 -> listOf(4)
            2 -> listOf(0, 8)
            3 -> listOf(0, 4, 8)
            4 -> listOf(0, 2, 6, 8)
            5 -> listOf(0, 2, 4, 6, 8)
            else -> listOf(0, 2, 3, 5, 6, 8)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                value = Random.nextInt(1, 7)
                scope.launch {
                    launch {
                        spin.animateTo(
                            spin.value + 360f,
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.58f, stiffness = 360f)
                        )
                    }
                    bounce.animateTo(0.86f, androidx.compose.animation.core.tween(60))
                    bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 420f))
                }
            }
            .padding(14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.graphicsLayer { rotationZ = spin.value }
        ) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 0..2) {
                        val idx = r * 3 + col
                        val lit = idx in pips
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        lit && idx == 4 -> NothingPalette.Red
                                        lit -> c.onSurface
                                        else -> NothingTheme.colors.surfaceElevated
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

// 16. Minimal Nothing Motto / Daily Quote
@Composable
fun DailyQuoteWidget() {
    val c = NothingTheme.colors
    val quotes = remember {
        listOf(
            "MAKE TECH FUN AGAIN.",
            "LESS NOISE. MORE FOCUS.",
            "PURE INSTINCT.",
            "DESIGN WITH INTENT.",
            "STAY PRESENT.",
            "SIMPLE. FAST. CLEAN.",
            "BUILD SOMETHING REAL.",
            "EVERY DOT COUNTS."
        )
    }
    var idx by remember { mutableIntStateOf(0) }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { idx = (idx + 1) % quotes.size }
            .padding(14.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
        Text(
            text = quotes[idx],
            color = c.onSurface,
            fontSize = 13.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// 17. Interactive Coin Flip
@Composable
fun CoinFlipWidget() {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var heads by remember { mutableStateOf(true) }
    val flipY = remember { androidx.compose.animation.core.Animatable(0f) }
    val bounce = remember { androidx.compose.animation.core.Animatable(1f) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = flipY.value
                cameraDistance = 12f * density
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .clip(CircleShape)
            .background(ExtraTileBg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                heads = Random.nextBoolean()
                scope.launch {
                    launch {
                        flipY.animateTo(
                            flipY.value + 360f,
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 320f)
                        )
                    }
                    bounce.animateTo(0.88f, androidx.compose.animation.core.tween(60))
                    bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 420f))
                }
            }
            .padding(8.dp)
    ) {
        Text(
            text = if (heads) "H" else "T",
            color = if (heads) c.onSurface else NothingPalette.Red,
            fontSize = 24.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (heads) "HEADS" else "TAILS",
            color = c.muted,
            fontSize = 8.sp,
            fontFamily = NothingDotFont
        )
    }
}

// 18. Decision Orb (YES / NO)
@Composable
fun DecisionDotWidget() {
    val c = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var answer by remember { mutableStateOf("ASK") }
    val pulse = remember { androidx.compose.animation.core.Animatable(1f) }
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (answer == "YES") NothingPalette.Red else ExtraTileBg,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "decisionBg"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .clip(CircleShape)
            .background(bg)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                answer = if (Random.nextBoolean()) "YES" else "NO"
                scope.launch {
                    pulse.animateTo(0.86f, androidx.compose.animation.core.tween(60))
                    pulse.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 420f))
                }
            }
    ) {
        Text(
            text = answer,
            color = if (answer == "YES") c.onRed else c.onSurface,
            fontSize = 15.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
    }
}

// 19. Live Morse Code Time
@Composable
fun MorseClockWidget() {
    val c = NothingTheme.colors
    val now = rememberNowTicker(15_000L)
    val cal = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val digits = "%02d%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val morseMap = remember {
        mapOf(
            '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
            '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
        )
    }
    val morseStr = "${morseMap[digits[0]]} ${morseMap[digits[1]]} · ${morseMap[digits[2]]} ${morseMap[digits[3]]}"

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Text("MORSE ${digits.substring(0, 2)}:${digits.substring(2)}", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
        Text(
            text = morseStr,
            color = c.onSurface,
            fontSize = 12.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// 20. Brightness Readout & Display Shortcut
@Composable
fun BrightnessCardWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val pct = remember {
        try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            ((raw / 255f) * 100f).roundToInt().coerceIn(0, 100)
        } catch (_: Exception) {
            50
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable {
                try {
                    context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
                } catch (_: Exception) {
                }
            }
            .padding(horizontal = 14.dp)
    ) {
        Icon(Icons.Default.Brightness6, "Display", tint = c.onSurface, modifier = Modifier.size(20.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("DISPLAY", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont)
            Text("$pct%", color = c.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
        }
    }
}

// 21. Next Scheduled System Alarm
@Composable
fun AlarmShortcutWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    val now = rememberNowTicker(60_000L)
    val alarmText = remember(now) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val next = am?.nextAlarmClock?.triggerTime
            if (next != null && next > 0L) {
                SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(next)).uppercase()
            } else "NO ALARM"
        } catch (_: Exception) {
            "NO ALARM"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openClock(context) }
            .padding(horizontal = 14.dp)
    ) {
        Icon(Icons.Default.Alarm, "Alarm", tint = if (alarmText != "NO ALARM") NothingPalette.Red else c.muted, modifier = Modifier.size(20.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("NEXT ALARM", color = c.muted, fontSize = 8.sp, fontFamily = NothingDotFont)
            Text(alarmText, color = c.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

// 22. Quick Settings Control Trio (Torch + Wi-Fi + Sound)
@Composable
fun QuickSettingsRowWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(if (torchOn) NothingPalette.Red else ExtraChipBg)
                .clickable {
                    val next = !torchOn
                    if (SafeIntents.toggleTorch(context, next)) torchOn = next
                }
        ) {
            Icon(
                if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                "Torch",
                tint = if (torchOn) c.onRed else c.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(ExtraChipBg)
                .clickable { SafeIntents.openWifiSettings(context) }
        ) {
            Icon(Icons.Default.Wifi, "Wi-Fi", tint = c.onSurface, modifier = Modifier.size(20.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(ExtraChipBg)
                .clickable { SafeIntents.openSoundSettings(context) }
        ) {
            Icon(Icons.Default.NotificationsActive, "Sound", tint = c.onSurface, modifier = Modifier.size(20.dp))
        }
    }
}

// 23. Nothing Dot-Matrix Search Pill Widget
@Composable
fun SearchPillWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(ExtraTileBg)
            .clickable { SafeIntents.openGoogleSearch(context) }
            .padding(horizontal = 18.dp)
    ) {
        Icon(Icons.Default.Search, "Search", tint = NothingPalette.Red, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text("SEARCH WEB", color = c.muted, fontSize = 12.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
    }
}

// 24. Live Battery Temperature & Voltage Widget
@Composable
fun BatteryTempWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var tempC by remember { mutableFloatStateOf(0f) }
    var voltageV by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val t = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                val v = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                tempC = t / 10f
                voltageV = v / 1000f
            }
        }
        try {
            val sticky = ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            if (sticky != null) {
                tempC = sticky.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                voltageV = sticky.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f
            }
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(ExtraTileBg)
            .padding(14.dp)
    ) {
        Text("THERMAL", color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "%.1f°C".format(tempC),
                color = if (tempC >= 40f) NothingPalette.Red else c.onSurface,
                fontSize = 18.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "%.2fV".format(voltageV),
                color = c.muted,
                fontSize = 11.sp,
                fontFamily = NothingDotFont
            )
        }
    }
}
