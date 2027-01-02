package com.pk3ju.nothinglauncher.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.BuiltInWidgetType
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Shared live state for expandable interactive widgets (Timer, Focus/Pomodoro, Stopwatch)
 * so home screen widgets and their expanded modal popup stay 100% synchronized.
 */
class WidgetTimerState(initialTotalSec: Int) {
    var totalSec by mutableIntStateOf(initialTotalSec)
    var remainingSec by mutableIntStateOf(initialTotalSec)
    var running by mutableStateOf(false)
}

class WidgetStopwatchState {
    var elapsedMs by mutableLongStateOf(0L)
    var running by mutableStateOf(false)
}

object InteractiveWidgetRegistry {
    private val countdownStates = mutableStateMapOf<String, WidgetTimerState>()
    private val pomodoroStates = mutableStateMapOf<String, WidgetTimerState>()
    private val stopwatchStates = mutableStateMapOf<String, WidgetStopwatchState>()

    fun countdown(widgetId: String): WidgetTimerState {
        val key = widgetId.ifBlank { "default_countdown" }
        return countdownStates.getOrPut(key) { WidgetTimerState(300) }
    }

    fun pomodoro(widgetId: String): WidgetTimerState {
        val key = widgetId.ifBlank { "default_pomodoro" }
        return pomodoroStates.getOrPut(key) { WidgetTimerState(25 * 60) }
    }

    fun stopwatch(widgetId: String): WidgetStopwatchState {
        val key = widgetId.ifBlank { "default_stopwatch" }
        return stopwatchStates.getOrPut(key) { WidgetStopwatchState() }
    }
}

/**
 * Smoothly animated Nothing OS modal popup window for interactive built-in widgets.
 */
@Composable
fun ExpandableWidgetModal(
    visible: Boolean,
    widgetType: BuiltInWidgetType?,
    widgetId: String,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    val modalBg = if (colors.surfaceStyle == "lucent") {
        colors.surface
    } else if (colors.isLight) {
        colors.surface
    } else {
        Color(0xFF111111)
    }
    val modalBorder = if (colors.isLight) colors.hairline else Color(0xFF2E2E2E)

    AnimatedVisibility(
        visible = visible && widgetType != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp)
        ) {
            AnimatedVisibility(
                visible = visible && widgetType != null,
                enter = scaleIn(
                    initialScale = 0.82f,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(180)),
                exit = scaleOut(
                    targetScale = 0.86f,
                    animationSpec = tween(140)
                ) + fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(modalBg)
                        .border(1.dp, modalBorder, RoundedCornerShape(30.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(22.dp)
                ) {
                    when (widgetType) {
                        BuiltInWidgetType.COUNTDOWN -> CountdownModalContent(widgetId, onDismiss)
                        BuiltInWidgetType.POMODORO -> PomodoroModalContent(widgetId, onDismiss)
                        BuiltInWidgetType.STOPWATCH -> StopwatchModalContent(widgetId, onDismiss)
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownModalContent(widgetId: String, onDismiss: () -> Unit) {
    val colors = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.countdown(widgetId) }
    val mins = state.remainingSec / 60
    val secs = state.remainingSec % 60
    val progress = if (state.totalSec > 0) state.remainingSec.toFloat() / state.totalSec.toFloat() else 0f

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ModalHeader("TIMER", onDismiss)
        Spacer(Modifier.height(16.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(colors.surfaceElevated, -90f, 360f, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                drawArc(colors.red, -90f, 360f * progress, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                color = colors.onSurface,
                fontSize = 32.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(16.dp))

        // Quick preset durations
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(60 to "1M", 300 to "5M", 600 to "10M", 900 to "15M").forEach { (sec, label) ->
                val selected = state.totalSec == sec
                ModalPresetChip(
                    label = label,
                    selected = selected,
                    onClick = {
                        state.running = false
                        state.totalSec = sec
                        state.remainingSec = sec
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Fine -1m / +1m adjustment
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            ModalCircleButton(icon = Icons.Default.Remove, active = false) {
                val next = (state.totalSec - 60).coerceAtLeast(60)
                state.totalSec = next
                if (!state.running) state.remainingSec = next
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = "${state.totalSec / 60} MIN",
                color = colors.muted,
                fontSize = 12.sp,
                fontFamily = NothingDotFont,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.width(16.dp))
            ModalCircleButton(icon = Icons.Default.Add, active = false) {
                val next = (state.totalSec + 60).coerceAtMost(99 * 60)
                state.totalSec = next
                if (!state.running) state.remainingSec = next
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ModalActionPill(
                label = if (state.running) "Pause" else "Start",
                icon = if (state.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                primary = true,
                onClick = {
                    if (state.remainingSec == 0) state.remainingSec = state.totalSec
                    state.running = !state.running
                },
                modifier = Modifier.weight(1f)
            )
            ModalActionPill(
                label = "Reset",
                icon = Icons.Default.Refresh,
                primary = false,
                onClick = {
                    state.running = false
                    state.remainingSec = state.totalSec
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PomodoroModalContent(widgetId: String, onDismiss: () -> Unit) {
    val colors = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.pomodoro(widgetId) }
    val mins = state.remainingSec / 60
    val secs = state.remainingSec % 60
    val progress = if (state.totalSec > 0) state.remainingSec.toFloat() / state.totalSec.toFloat() else 0f

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ModalHeader("FOCUS", onDismiss)
        Spacer(Modifier.height(16.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(colors.surfaceElevated, -90f, 360f, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                drawArc(colors.red, -90f, 360f * progress, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                color = colors.onSurface,
                fontSize = 32.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(300 to "5M BREAK", 900 to "15M", 1500 to "25M", 2700 to "45M").forEach { (sec, label) ->
                ModalPresetChip(
                    label = label,
                    selected = state.totalSec == sec,
                    onClick = {
                        state.running = false
                        state.totalSec = sec
                        state.remainingSec = sec
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ModalActionPill(
                label = if (state.running) "Pause" else "Start",
                icon = if (state.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                primary = true,
                onClick = {
                    if (state.remainingSec == 0) state.remainingSec = state.totalSec
                    state.running = !state.running
                },
                modifier = Modifier.weight(1f)
            )
            ModalActionPill(
                label = "Reset",
                icon = Icons.Default.Refresh,
                primary = false,
                onClick = {
                    state.running = false
                    state.remainingSec = state.totalSec
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StopwatchModalContent(widgetId: String, onDismiss: () -> Unit) {
    val colors = NothingTheme.colors
    val state = remember(widgetId) { InteractiveWidgetRegistry.stopwatch(widgetId) }
    val secs = (state.elapsedMs / 1000) % 60
    val mins = (state.elapsedMs / 60000) % 60
    val tenths = (state.elapsedMs / 100) % 10

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ModalHeader("STOPWATCH", onDismiss)
        Spacer(Modifier.height(22.dp))

        Text(
            text = String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths),
            color = colors.onSurface,
            fontSize = 42.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (state.running) "RUNNING" else "PAUSED",
            color = if (state.running) colors.red else colors.muted,
            fontSize = 11.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.4.sp
        )

        Spacer(Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ModalActionPill(
                label = if (state.running) "Pause" else "Start",
                icon = if (state.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                primary = true,
                onClick = { state.running = !state.running },
                modifier = Modifier.weight(1f)
            )
            ModalActionPill(
                label = "Reset",
                icon = Icons.Default.Refresh,
                primary = false,
                onClick = {
                    state.running = false
                    state.elapsedMs = 0L
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModalHeader(title: String, onDismiss: () -> Unit) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            color = colors.onSurface,
            fontSize = 16.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.4.sp
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .clickable(onClick = onDismiss)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.onSurface, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ModalPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "chipScale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (selected) colors.onSurface else colors.surfaceElevated)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.background else colors.onSurface,
            fontSize = 11.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ModalCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "btnScale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (active) colors.red else colors.surfaceElevated)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Icon(icon, contentDescription = null, tint = if (active) colors.onRed else colors.onSurface, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ModalActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "pillScale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (primary) colors.red else colors.surfaceElevated)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 13.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (primary) colors.onRed else colors.onSurface, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (primary) colors.onRed else colors.onSurface,
            fontSize = 14.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.SemiBold
        )
    }
}
