package com.pk3ju.nothinglauncher.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.GlyphDesign
import com.pk3ju.nothinglauncher.data.GlyphFrame
import com.pk3ju.nothinglauncher.data.GlyphMatrixMath
import com.pk3ju.nothinglauncher.data.GlyphMode
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingHeaderFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Pure monochrome white Glyph Matrix renderer (used by Home Widget & Glyph Hub).
 * Flat #000000/#141414 aesthetic, white-only dots inside the matrix.
 */
@Composable
fun GlyphMatrixCanvas(
    design: GlyphDesign,
    frameIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val context = LocalContext.current

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(design.mode) {
        if (design.mode == GlyphMode.TIME_BASED) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    var batteryPct by remember { mutableIntStateOf(85) }
    var isCharging by remember { mutableStateOf(false) }
    LaunchedEffect(design.mode) {
        if (design.mode == GlyphMode.BATTERY_BASED) {
            while (true) {
                runCatching {
                    val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                    if (intent != null) {
                        val level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, 85)
                        val scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                        val status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
                        batteryPct = (level * 100 / scale).coerceIn(0, 100)
                        isCharging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                            status == android.os.BatteryManager.BATTERY_STATUS_FULL
                    }
                }
                delay(15_000L)
            }
        }
    }

    val frame = when (design.mode) {
        GlyphMode.TIME_BASED -> GlyphMatrixMath.renderTimeFrame(
            width = design.width,
            height = design.height,
            accentRed = false,
            timeMillis = nowMillis
        )
        GlyphMode.BATTERY_BASED -> GlyphMatrixMath.renderBatteryFrame(
            width = design.width,
            height = design.height,
            batteryPct = batteryPct,
            isCharging = isCharging,
            accentRed = false
        )
        else -> {
            val safeIdx = frameIndex.coerceIn(0, (design.frames.size - 1).coerceAtLeast(0))
            design.frames.getOrNull(safeIdx) ?: GlyphFrame(List(design.width * design.height) { 0 })
        }
    }

    val offColor = if (colors.isLight) Color(0xFFE4E4E7) else Color(0xFF222222)
    val litColor = if (colors.isLight) Color(0xFF141414) else NothingPalette.White

    Canvas(modifier = modifier) {
        val w = design.width.coerceAtLeast(1)
        val h = design.height.coerceAtLeast(1)
        val cell = minOf(size.width / w, size.height / h)
        val offsetX = (size.width - cell * w) / 2f
        val offsetY = (size.height - cell * h) / 2f
        val dotR = cell * 0.36f

        for (row in 0 until h) {
            for (col in 0 until w) {
                if (!GlyphMatrixMath.isInsideMask(col, row, w, h, design.maskCircular)) continue
                val mag = abs(frame.pixels.getOrElse(row * w + col) { 0 }).coerceIn(0, 255)
                val dotColor = if (mag == 0) {
                    offColor
                } else {
                    val alpha = (0.20f + 0.80f * (mag / 255f)).coerceIn(0.2f, 1f)
                    litColor.copy(alpha = alpha)
                }
                drawCircle(
                    color = dotColor,
                    radius = dotR,
                    center = Offset(
                        x = offsetX + (col + 0.5f) * cell,
                        y = offsetY + (row + 0.5f) * cell
                    )
                )
            }
        }
    }
}

private enum class GlyphHubTab { SETTINGS, TOYS, STUDIO }

@Composable
fun GlyphEditorOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val colors = NothingTheme.colors

    var activeTab by remember { mutableStateOf(GlyphHubTab.TOYS) }
    var showTimerSubpage by remember { mutableStateOf(false) }

    // Live timer state
    var timerRunning by remember { mutableStateOf(false) }
    var timerRemainingSec by remember(settings.glyphTimerMinutes) { mutableIntStateOf(settings.glyphTimerMinutes * 60) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec = (timerRemainingSec - 1).coerceAtLeast(0)
            if (timerRemainingSec == 0) timerRunning = false
        }
    }

    // Simple Studio state
    var draft by remember(settings.activeGlyphDesignId) {
        mutableStateOf(settings.activeGlyphDesign)
    }
    var selectedFrameIdx by remember(draft.id) { mutableIntStateOf(0) }
    var brushValue by remember { mutableIntStateOf(255) } // 255=White, 110=Dim, 0=Erase
    var isPlaying by remember(draft.id) { mutableStateOf(draft.mode == GlyphMode.ANIMATION) }

    BackHandler {
        if (showTimerSubpage) showTimerSubpage = false else onClose()
    }

    LaunchedEffect(isPlaying, draft.mode, draft.fps, draft.frames.size) {
        if (isPlaying && draft.frames.size > 1) {
            while (true) {
                delay((1000L / draft.fps.coerceIn(1, 15)).coerceAtLeast(60L))
                selectedFrameIdx = (selectedFrameIdx + 1) % draft.frames.size
            }
        }
    }

    fun updateCurrentFrame(transform: (MutableList<Int>) -> Unit) {
        val safeIdx = selectedFrameIdx.coerceIn(0, (draft.frames.size - 1).coerceAtLeast(0))
        val curFrame = draft.frames.getOrNull(safeIdx) ?: GlyphFrame(List(draft.width * draft.height) { 0 })
        val nextPixels = curFrame.pixels.toMutableList()
        while (nextPixels.size < draft.width * draft.height) nextPixels.add(0)
        transform(nextPixels)
        val nextFrames = draft.frames.toMutableList()
        if (nextFrames.isEmpty()) nextFrames.add(GlyphFrame(nextPixels)) else nextFrames[safeIdx] = GlyphFrame(nextPixels)
        draft = draft.copy(frames = nextFrames)
    }

    fun paintAt(x: Float, y: Float, canvasSizePx: Float) {
        if (draft.mode == GlyphMode.TIME_BASED || draft.mode == GlyphMode.BATTERY_BASED) return
        val w = draft.width
        val h = draft.height
        val cell = canvasSizePx / maxOf(w, h)
        val col = (x / cell).toInt().coerceIn(0, w - 1)
        val row = (y / cell).toInt().coerceIn(0, h - 1)
        if (!GlyphMatrixMath.isInsideMask(col, row, w, h, draft.maskCircular)) return
        updateCurrentFrame { pix -> pix[row * w + col] = brushValue }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        if (showTimerSubpage) {
            // === GLYPH TIMER SUBPAGE ===
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable { showTimerSubpage = false }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Glyph Timer",
                    color = colors.onSurface,
                    fontSize = 34.sp,
                    fontFamily = NothingHeaderFont,
                    fontWeight = FontWeight.Normal
                )
                Spacer(Modifier.height(18.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0A0A0A))
                        .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                ) {
                    val totalSec = (settings.glyphTimerMinutes * 60).coerceAtLeast(1)
                    val progress = timerRemainingSec.toFloat() / totalSec.toFloat()
                    GlyphTimerPhoneBackPreview(progress = progress)
                }

                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Set Glyph Timer", color = colors.onSurface, fontSize = 16.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                            val mm = timerRemainingSec / 60
                            val ss = timerRemainingSec % 60
                            Text(
                                text = if (timerRunning) "Running · %02d:%02d".format(mm, ss) else "Last set to ${settings.glyphTimerMinutes} min 0 sec",
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.red)
                                    .clickable {
                                        if (timerRemainingSec == 0) timerRemainingSec = settings.glyphTimerMinutes * 60
                                        timerRunning = !timerRunning
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(if (timerRunning) "Pause" else "Start", color = colors.onRed, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable {
                                        timerRunning = false
                                        timerRemainingSec = settings.glyphTimerMinutes * 60
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Reset", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1, 3, 5, 10, 15, 30).forEach { mins ->
                            val sel = settings.glyphTimerMinutes == mins
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) colors.onSurface else colors.surfaceElevated)
                                    .clickable {
                                        timerRunning = false
                                        prefs.setGlyphTimerMinutes(mins)
                                        timerRemainingSec = mins * 60
                                    }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text("${mins}m", color = if (sel) colors.background else colors.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Replace Glyph with Timer", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont)
                            Text("Show timer countdown on Glyph widget", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                        }
                        Switch(
                            checked = settings.glyphShowTimer,
                            onCheckedChange = prefs::setGlyphShowTimer,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mute alarm sound", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont)
                            Text("Silent alarm when timer ends", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                        }
                        Switch(
                            checked = settings.glyphTimerMuteAlarm,
                            onCheckedChange = prefs::setGlyphTimerMuteAlarm,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                        )
                    }
                }
            }
        } else {
            // === MAIN GLYPH HUB (SETTINGS | TOYS | STUDIO) ===
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .clickable(onClick = onClose)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = when (activeTab) {
                                GlyphHubTab.SETTINGS -> "Glyph Settings"
                                GlyphHubTab.TOYS -> "Glyph Toys"
                                GlyphHubTab.STUDIO -> "Draw & Animate"
                            },
                            color = colors.onSurface,
                            fontSize = 24.sp,
                            fontFamily = NothingHeaderFont
                        )
                    }
                    if (activeTab == GlyphHubTab.STUDIO) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.red)
                                .clickable {
                                    prefs.saveGlyphDesign(draft, setActive = true)
                                    Toast.makeText(context, "Saved \"${draft.name}\"", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Check, "Save", tint = colors.onRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SAVE", color = colors.onRed, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (activeTab) {
                        GlyphHubTab.SETTINGS -> {
                            // === REAL GLYPH WIDGET TOGGLES ONLY ===
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(144.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.surface)
                                        .clickable { prefs.setGlyphShowTimer(!settings.glyphShowTimer) }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Timer, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                        Switch(
                                            checked = settings.glyphShowTimer,
                                            onCheckedChange = prefs::setGlyphShowTimer,
                                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                        )
                                    }
                                    Column {
                                        Text("Replace with Timer", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                        Text("Show timer on Glyph widget", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(144.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.surface)
                                        .clickable { showTimerSubpage = true }
                                        .padding(16.dp)
                                ) {
                                    Icon(Icons.Default.Timer, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("Glyph timer", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                        Text("${settings.glyphTimerMinutes}m visual countdown", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            Text("Widget Tap Action", color = colors.muted, fontSize = 13.sp, fontFamily = NothingSansFont)
                            Spacer(Modifier.height(10.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surface)
                                    .padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.TouchApp, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("When tapping Glyph widget", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    listOf(
                                        LauncherPrefs.GLYPH_TAP_EDITOR to "Open Glyph",
                                        LauncherPrefs.GLYPH_TAP_NEXT to "Next Toy",
                                        LauncherPrefs.GLYPH_TAP_PLAY_PAUSE to "Play / Pause",
                                        LauncherPrefs.GLYPH_TAP_TIMER to "Toggle Timer"
                                    ).forEach { (actionKey, label) ->
                                        val selected = settings.glyphTapAction == actionKey
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (selected) colors.onSurface else colors.surfaceElevated)
                                                .clickable { prefs.setGlyphTapAction(actionKey) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) colors.background else colors.onSurface,
                                                fontSize = 12.sp,
                                                fontFamily = NothingSansFont,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Icon(Icons.Default.Info, null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Hold any Glyph widget on your home screen to pick a specific saved Glyph or animation for that widget.",
                                    color = colors.muted,
                                    fontSize = 12.sp,
                                    fontFamily = NothingSansFont
                                )
                            }
                        }

                        GlyphHubTab.TOYS -> {
                            // === 1:1 GLYPH TOYS CAROUSEL ===
                            val activeToy = settings.activeGlyphDesign
                            var toyFrameIdx by remember(activeToy.id) { mutableIntStateOf(0) }
                            LaunchedEffect(activeToy.id, activeToy.mode, activeToy.fps, activeToy.frames.size) {
                                if (activeToy.mode == GlyphMode.ANIMATION && activeToy.frames.size > 1) {
                                    while (true) {
                                        delay((1000L / activeToy.fps.coerceIn(1, 15)).coerceAtLeast(60L))
                                        toyFrameIdx = (toyFrameIdx + 1) % activeToy.frames.size
                                    }
                                } else {
                                    toyFrameIdx = 0
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color(0xFF090909))
                                    .border(1.dp, colors.hairline, RoundedCornerShape(28.dp))
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(210.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                        .border(1.5.dp, colors.onSurface.copy(alpha = 0.25f), CircleShape)
                                        .padding(14.dp)
                                ) {
                                    GlyphMatrixCanvas(
                                        design = activeToy,
                                        frameIndex = toyFrameIdx,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = activeToy.name,
                                color = colors.onSurface,
                                fontSize = 22.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            val toyDesc = when (activeToy.id) {
                                "preset_time" -> "A clock inspired by retro 7-segment displays."
                                "preset_bottle" -> "Spin the bottle dot-matrix toy."
                                "preset_battery" -> "Live circular battery level indicator."
                                "preset_stopwatch" -> "Animated dot-matrix countdown & sweep."
                                "preset_pulse" -> "Concentric Glyph pulse animation."
                                "preset_heart" -> "Minimal monochrome dot-matrix heart."
                                else -> if (activeToy.mode == GlyphMode.ANIMATION) {
                                    "${activeToy.frames.size} frames · ${activeToy.fps} FPS custom animation"
                                } else {
                                    "Custom 17×17 dot-matrix Glyph"
                                }
                            }
                            Text(
                                text = toyDesc,
                                color = colors.muted,
                                fontSize = 13.sp,
                                fontFamily = NothingSansFont,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(22.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp)
                            ) {
                                settings.glyphDesigns.forEach { toy ->
                                    val isSelected = toy.id == activeToy.id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0C0C0C))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) colors.onSurface else colors.hairline,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                prefs.setActiveGlyphDesign(toy.id)
                                                draft = toy
                                                selectedFrameIdx = 0
                                            }
                                            .padding(10.dp)
                                    ) {
                                        GlyphMatrixCanvas(
                                            design = toy,
                                            frameIndex = 0,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }

                        GlyphHubTab.STUDIO -> {
                            // === SIMPLE DRAW & FRAME-BY-FRAME ANIMATE STUDIO ===
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                settings.glyphDesigns.forEach { item ->
                                    val selected = item.id == draft.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (selected) colors.onSurface else colors.surface)
                                            .clickable {
                                                draft = item
                                                selectedFrameIdx = 0
                                                isPlaying = item.mode == GlyphMode.ANIMATION
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(item.name, color = if (selected) colors.background else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
                                        .clickable {
                                            val newD = GlyphDesign(name = "Custom ${settings.glyphDesigns.size + 1}")
                                            draft = newD
                                            selectedFrameIdx = 0
                                            isPlaying = false
                                            prefs.saveGlyphDesign(newD, setActive = true)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text("+ New", color = colors.red, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                }
                                if (settings.glyphDesigns.size > 1) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(colors.surface)
                                            .clickable {
                                                val id = draft.id
                                                prefs.deleteGlyphDesign(id)
                                                settings.glyphDesigns.firstOrNull { it.id != id }?.let { draft = it }
                                            }
                                    ) { Icon(Icons.Default.DeleteOutline, "Delete", tint = colors.red, modifier = Modifier.size(16.dp)) }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surface)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                BasicTextField(
                                    value = draft.name,
                                    onValueChange = { draft = draft.copy(name = it.take(28)) },
                                    singleLine = true,
                                    cursorBrush = SolidColor(colors.red),
                                    textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingHeaderFont),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            // Interactive White-Only Dot Matrix Canvas
                            BoxWithConstraints(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A0A0A))
                                    .border(1.dp, colors.hairline, CircleShape)
                                    .padding(14.dp)
                            ) {
                                val sidePx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                GlyphMatrixCanvas(
                                    design = draft,
                                    frameIndex = selectedFrameIdx,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(draft.id, draft.width, draft.height, draft.maskCircular, draft.mode, selectedFrameIdx, brushValue) {
                                            detectTapGestures { offset -> paintAt(offset.x, offset.y, sidePx) }
                                        }
                                        .pointerInput(draft.id, draft.width, draft.height, draft.maskCircular, draft.mode, selectedFrameIdx, brushValue) {
                                            detectDragGestures { change, _ ->
                                                change.consume()
                                                paintAt(change.position.x, change.position.y, sidePx)
                                            }
                                        }
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            // Simple Mode Switcher (Draw | Animate | Clock | Battery)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    GlyphMode.STATIC to "Draw",
                                    GlyphMode.ANIMATION to "Animate",
                                    GlyphMode.TIME_BASED to "Clock",
                                    GlyphMode.BATTERY_BASED to "Battery"
                                ).forEach { (m, label) ->
                                    val active = draft.mode == m || (m == GlyphMode.STATIC && draft.mode == GlyphMode.CUSTOM_PREBUILT)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) colors.onSurface else colors.surface)
                                            .clickable {
                                                isPlaying = m == GlyphMode.ANIMATION
                                                draft = draft.copy(mode = m)
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(label, color = if (active) colors.background else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            if (draft.mode != GlyphMode.TIME_BASED && draft.mode != GlyphMode.BATTERY_BASED) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(255 to "White", 110 to "Dim", 0 to "Erase").forEach { (valInt, label) ->
                                        val active = brushValue == valInt
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (active) colors.onSurface else colors.surface)
                                                .clickable { brushValue = valInt }
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Text(label, color = if (active) colors.background else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.surface)
                                            .clickable { updateCurrentFrame { pix -> for (i in pix.indices) pix[i] = 0 } }
                                            .padding(vertical = 8.dp)
                                    ) { Text("Clear", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont) }
                                }
                            }

                            // Simple Frame-by-Frame Animation Timeline
                            if (draft.mode == GlyphMode.ANIMATION) {
                                Spacer(Modifier.height(12.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(colors.surface)
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "FRAME ${selectedFrameIdx + 1} / ${draft.frames.size} · ${draft.fps} FPS",
                                            color = colors.onSurface,
                                            fontSize = 12.sp,
                                            fontFamily = NothingDotFont
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceElevated)
                                                    .clickable { isPlaying = !isPlaying }
                                            ) {
                                                Icon(
                                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    "Play",
                                                    tint = colors.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(colors.surfaceElevated)
                                                    .clickable {
                                                        val next = if (draft.fps >= 15) 1 else draft.fps + 2
                                                        draft = draft.copy(fps = next.coerceIn(1, 15))
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("${draft.fps} FPS", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        draft.frames.forEachIndexed { idx, _ ->
                                            val sel = idx == selectedFrameIdx
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (sel) colors.red else colors.surfaceElevated)
                                                    .clickable {
                                                        isPlaying = false
                                                        selectedFrameIdx = idx
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("F${idx + 1}", color = if (sel) colors.onRed else colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceElevated)
                                                .clickable {
                                                    val blank = GlyphFrame(List(draft.width * draft.height) { 0 })
                                                    draft = draft.copy(frames = draft.frames + blank)
                                                    selectedFrameIdx = draft.frames.size - 1
                                                    isPlaying = false
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) { Text("+ Frame", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont) }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceElevated)
                                                .clickable {
                                                    val cur = draft.frames.getOrNull(selectedFrameIdx)
                                                        ?: GlyphFrame(List(draft.width * draft.height) { 0 })
                                                    draft = draft.copy(frames = draft.frames + cur.copy(pixels = cur.pixels.toList()))
                                                    selectedFrameIdx = draft.frames.size - 1
                                                    isPlaying = false
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) { Text("Dup", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont) }
                                        if (draft.frames.size > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(colors.surfaceElevated)
                                                    .clickable {
                                                        val next = draft.frames.toMutableList().apply { removeAt(selectedFrameIdx.coerceIn(0, lastIndex)) }
                                                        draft = draft.copy(frames = next)
                                                        selectedFrameIdx = selectedFrameIdx.coerceIn(0, next.lastIndex)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Del", color = colors.red, fontSize = 11.sp, fontFamily = NothingSansFont) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // Bottom Floating Pill Navigation
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = colors.surface,
                        modifier = Modifier.border(1.dp, colors.hairline, RoundedCornerShape(28.dp))
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(6.dp)
                        ) {
                            listOf(
                                GlyphHubTab.SETTINGS to "Settings",
                                GlyphHubTab.TOYS to "Toys",
                                GlyphHubTab.STUDIO to "Studio"
                            ).forEach { (tab, label) ->
                                val selected = activeTab == tab
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(if (selected) colors.surfaceElevated else Color.Transparent)
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 18.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.onSurface else colors.muted,
                                        fontSize = 13.sp,
                                        fontFamily = NothingSansFont,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun GlyphTimerPhoneBackPreview(progress: Float) {
    Canvas(modifier = Modifier.size(180.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color(0xFF1A1A1A),
            topLeft = Offset(w * 0.08f, h * 0.05f),
            size = Size(w * 0.84f, h * 0.90f),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF2B2B2B),
            topLeft = Offset(w * 0.08f, h * 0.05f),
            size = Size(w * 0.84f, h * 0.90f),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        val matrixCx = w * 0.72f
        val matrixCy = h * 0.30f
        val matrixR = w * 0.16f
        drawCircle(color = Color(0xFF101010), radius = matrixR, center = Offset(matrixCx, matrixCy))
        drawCircle(color = Color(0xFF2E2E2E), radius = matrixR, center = Offset(matrixCx, matrixCy), style = Stroke(width = 1.dp.toPx()))

        val dotCount = 7
        val activeDots = (progress * dotCount).toInt().coerceIn(0, dotCount)
        val topY = matrixCy - matrixR * 0.58f
        val stepY = (matrixR * 1.16f) / (dotCount - 1)
        for (i in 0 until dotCount) {
            val fromBottom = dotCount - 1 - i
            val lit = fromBottom < activeDots
            drawCircle(
                color = if (lit) NothingPalette.White else Color(0xFF333333),
                radius = 2.dp.toPx(),
                center = Offset(matrixCx, topY + i * stepY)
            )
        }

        drawCircle(color = Color(0xFF252525), radius = w * 0.12f, center = Offset(w * 0.45f, h * 0.28f))
        drawCircle(color = Color(0xFF151515), radius = w * 0.06f, center = Offset(w * 0.45f, h * 0.28f))
        drawCircle(color = Color(0xFF232323), radius = w * 0.10f, center = Offset(w * 0.25f, h * 0.56f))
        drawCircle(color = Color(0xFF232323), radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.56f))
    }
}
