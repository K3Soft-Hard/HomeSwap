package com.pk3ju.nothinglauncher.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.pk3ju.nothinglauncher.data.GlyphJson
import com.pk3ju.nothinglauncher.data.GlyphMatrixMath
import com.pk3ju.nothinglauncher.data.GlyphMode
import com.pk3ju.nothinglauncher.data.GlyphProgramOp
import com.pk3ju.nothinglauncher.data.GlyphProgramStep
import com.pk3ju.nothinglauncher.data.GlyphProgrammer
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingHeaderFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

/**
 * Shared pure-Canvas Glyph Matrix renderer (used by both the Home Widget and the Glyph Hub).
 * Flat #000000/#141414 aesthetic, monochrome white + Nothing Red (#D71921), zero glow/gradients.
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
            accentRed = design.accentRed,
            timeMillis = nowMillis
        )
        GlyphMode.BATTERY_BASED -> GlyphMatrixMath.renderBatteryFrame(
            width = design.width,
            height = design.height,
            batteryPct = batteryPct,
            isCharging = isCharging,
            accentRed = design.accentRed
        )
        else -> {
            val safeIdx = frameIndex.coerceIn(0, (design.frames.size - 1).coerceAtLeast(0))
            design.frames.getOrNull(safeIdx) ?: GlyphFrame(List(design.width * design.height) { 0 })
        }
    }

    val offColor = if (colors.isLight) Color(0xFFE4E4E7) else Color(0xFF222222)
    val whiteColor = if (colors.isLight) Color(0xFF141414) else NothingPalette.White
    val redColor = NothingPalette.Red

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
                val raw = frame.pixels.getOrElse(row * w + col) { 0 }
                val isRed = raw < 0 || (raw > 0 && design.accentRed)
                val mag = abs(raw).coerceIn(0, 255)
                val dotColor = if (mag == 0) {
                    offColor
                } else {
                    val alpha = (0.20f + 0.80f * (mag / 255f)).coerceIn(0.2f, 1f)
                    (if (isRed) redColor else whiteColor).copy(alpha = alpha)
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
    val scope = rememberCoroutineScope()
    val colors = NothingTheme.colors

    var activeTab by remember { mutableStateOf(GlyphHubTab.TOYS) }
    var showTimerSubpage by remember { mutableStateOf(false) }

    // Live timer state (for Photo 1 Glyph Timer screen)
    var timerRunning by remember { mutableStateOf(false) }
    var timerRemainingSec by remember(settings.glyphTimerMinutes) { mutableIntStateOf(settings.glyphTimerMinutes * 60) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec = (timerRemainingSec - 1).coerceAtLeast(0)
            if (timerRemainingSec == 0) timerRunning = false
        }
    }

    // Studio & Editor state
    var draft by remember(settings.activeGlyphDesignId) {
        mutableStateOf(settings.activeGlyphDesign)
    }
    var selectedFrameIdx by remember(draft.id) { mutableIntStateOf(0) }
    var brushValue by remember { mutableIntStateOf(255) }
    var isPlaying by remember(draft.id) { mutableStateOf(draft.mode == GlyphMode.ANIMATION) }
    var imgContrast by remember { mutableFloatStateOf(1.4f) }
    var imgInvert by remember { mutableStateOf(false) }
    var lastImageBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    // Visual Glyph Programming Sequencer state
    var programSteps by remember {
        mutableStateOf(
            listOf(
                GlyphProgramStep(op = GlyphProgramOp.PULSE_OUT, accentRed = false),
                GlyphProgramStep(op = GlyphProgramOp.BLINK_CENTER, accentRed = true),
                GlyphProgramStep(op = GlyphProgramOp.SPIN_DOT, accentRed = false)
            )
        )
    }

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

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bmp != null) {
                    lastImageBitmap = bmp
                    val frame = GlyphMatrixMath.convertBitmapToGlyph(
                        bitmap = bmp,
                        width = draft.width,
                        height = draft.height,
                        maskCircular = draft.maskCircular,
                        contrast = imgContrast,
                        invert = imgInvert
                    )
                    draft = draft.copy(mode = GlyphMode.IMAGE_TO_GLYPH, frames = listOf(frame))
                    selectedFrameIdx = 0
                } else {
                    Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportDesignLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val json = GlyphJson.encodeDesign(draft)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(context, if (ok) "Exported glyph JSON" else "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importDesignLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    try {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: return@withContext null
                        GlyphJson.decodeDesign(text)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (decoded != null) {
                    val imported = decoded.copy(id = UUID.randomUUID().toString())
                    draft = imported
                    selectedFrameIdx = 0
                    prefs.saveGlyphDesign(imported, setActive = true)
                    Toast.makeText(context, "Imported \"${imported.name}\"", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid glyph JSON file", Toast.LENGTH_SHORT).show()
                }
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
            // === PHOTO 1: 1:1 GLYPH TIMER SUBPAGE ===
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

                // Phone (3) Camera-plate Card with Live Vertical Countdown Matrix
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

                // Set Glyph Timer Card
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
                            Text("Mute alarm sound", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont)
                            Text("Silent alarm when timer ends", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                        }
                        Switch(
                            checked = settings.glyphTimerMuteAlarm,
                            onCheckedChange = prefs::setGlyphTimerMuteAlarm,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Always open Glyph Timer pop-up", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont)
                            Text("Tapping on the Glyph Timer opens the countdown view", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                        }
                        Switch(
                            checked = settings.glyphTimerAutoPopup,
                            onCheckedChange = prefs::setGlyphTimerAutoPopup,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                        )
                    }
                }
            }
        } else {
            // === MAIN GLYPH HUB (PHOTOS 2 & 3 + STUDIO/PROGRAMMING) ===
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
                                GlyphHubTab.SETTINGS -> "Glyph Interface"
                                GlyphHubTab.TOYS -> "Glyph Toys"
                                GlyphHubTab.STUDIO -> "Glyph Studio"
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
                                    Toast.makeText(context, "Applied \"${draft.name}\"", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Check, "Apply", tint = colors.onRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("APPLY", color = colors.onRed, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (activeTab) {
                        GlyphHubTab.SETTINGS -> {
                            // === PHOTO 2: 1:1 GLYPH SETTINGS BENTO ===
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
                                        .clickable { prefs.setGlyphAlwaysOn(!settings.glyphAlwaysOn) }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Grain, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                        Switch(
                                            checked = settings.glyphAlwaysOn,
                                            onCheckedChange = prefs::setGlyphAlwaysOn,
                                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                        )
                                    }
                                    Column {
                                        Text("Always-on Glyph", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                        Text("Set a toy that is displayed", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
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
                                        Text("Visual countdown", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            Text("Triggers", color = colors.muted, fontSize = 13.sp, fontFamily = NothingSansFont)
                            Spacer(Modifier.height(10.dp))

                            // Flip to Glyph full card
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surface)
                                    .clickable { prefs.setGlyphFlipToMute(!settings.glyphFlipToMute) }
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Autorenew, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                    Switch(
                                        checked = settings.glyphFlipToMute,
                                        onCheckedChange = prefs::setGlyphFlipToMute,
                                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                    )
                                }
                                Column {
                                    Text("Flip to Glyph", color = colors.onSurface, fontSize = 16.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                    Text("Face down to mute", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(136.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.surface)
                                        .clickable { prefs.setGlyphVolumeIndicator(!settings.glyphVolumeIndicator) }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Tune, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                        Switch(
                                            checked = settings.glyphVolumeIndicator,
                                            onCheckedChange = prefs::setGlyphVolumeIndicator,
                                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                        )
                                    }
                                    Column {
                                        Text("Volume indicator", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                        Text("Lights up when you adjust", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(136.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.surface)
                                        .clickable { prefs.setGlyphProgress(!settings.glyphProgress) }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.SwapHoriz, null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                        Switch(
                                            checked = settings.glyphProgress,
                                            onCheckedChange = prefs::setGlyphProgress,
                                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                        )
                                    }
                                    Column {
                                        Text("Glyph progress", color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                                        Text("Track progress status", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.Info, null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "The Glyph Interface runs offline inside the launcher as an interactive dot-matrix toy, timer, and home screen widget.",
                                    color = colors.muted,
                                    fontSize = 12.sp,
                                    fontFamily = NothingSansFont
                                )
                            }
                        }

                        GlyphHubTab.TOYS -> {
                            // === PHOTO 3: 1:1 GLYPH TOYS CAROUSEL ===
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
                                "preset_heart" -> "Nothing Red dot-matrix heart."
                                else -> "Custom ${activeToy.width}×${activeToy.height} ${activeToy.mode.name.lowercase().replace('_', ' ')} toy."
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
                            // === STUDIO: DRAW + VISUAL GLYPH PROGRAMMING + IMAGE TO GLYPH ===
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
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                        .clickable {
                                            val slug = draft.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                                            exportDesignLauncher.launch("${slug.ifEmpty { "glyph" }}.json")
                                        }
                                ) { Icon(Icons.Default.FileUpload, "Export", tint = colors.onSurface, modifier = Modifier.size(16.dp)) }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                        .clickable { importDesignLauncher.launch(arrayOf("application/json", "*/*")) }
                                ) { Icon(Icons.Default.FileDownload, "Import", tint = colors.onSurface, modifier = Modifier.size(16.dp)) }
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

                            // Interactive Dot Canvas
                            BoxWithConstraints(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(if (draft.maskCircular) CircleShape else RoundedCornerShape(26.dp))
                                    .background(Color(0xFF0A0A0A))
                                    .border(1.dp, colors.hairline, if (draft.maskCircular) CircleShape else RoundedCornerShape(26.dp))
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

                            // Brush Tools
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                listOf(255 to "White", 110 to "Dim", -255 to "Red", 0 to "Erase").forEach { (valInt, label) ->
                                    val active = brushValue == valInt
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) (if (valInt < 0) colors.red else colors.onSurface) else colors.surface)
                                            .clickable { brushValue = valInt }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(label, color = if (active) (if (valInt < 0) colors.onRed else colors.background) else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surface)
                                        .clickable { updateCurrentFrame { pix -> for (i in pix.indices) pix[i] = 0 } }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) { Text("Clear", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont) }
                            }

                            Spacer(Modifier.height(14.dp))

                            // === VISUAL GLYPH PROGRAMMING SEQUENCER ===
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Code, null, tint = colors.red, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("ANIMATION PROGRAM", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, letterSpacing = 0.8.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.red)
                                            .clickable {
                                                val compiled = GlyphProgrammer.compile(
                                                    steps = programSteps,
                                                    width = draft.width,
                                                    height = draft.height,
                                                    maskCircular = draft.maskCircular
                                                )
                                                draft = draft.copy(mode = GlyphMode.ANIMATION, frames = compiled)
                                                selectedFrameIdx = 0
                                                isPlaying = true
                                                prefs.saveGlyphDesign(draft, setActive = true)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Run Program", color = colors.onRed, fontSize = 11.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                // Current program sequence blocks
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    programSteps.forEachIndexed { idx, step ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (step.accentRed) colors.red.copy(alpha = 0.2f) else colors.surfaceElevated)
                                                .border(1.dp, if (step.accentRed) colors.red else colors.hairline, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    programSteps = programSteps.toMutableList().apply {
                                                        this[idx] = step.copy(accentRed = !step.accentRed)
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("${idx + 1}. ${step.op.label}", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont)
                                            if (programSteps.size > 1) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(
                                                    Icons.Default.Close,
                                                    "Remove",
                                                    tint = colors.muted,
                                                    modifier = Modifier
                                                        .size(13.dp)
                                                        .clickable {
                                                            programSteps = programSteps.toMutableList().apply { removeAt(idx) }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                // Add block chips
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    GlyphProgramOp.entries.forEach { op ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.background)
                                                .clickable {
                                                    programSteps = programSteps + GlyphProgramStep(op = op)
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text("+ ${op.label}", color = colors.muted, fontSize = 11.sp, fontFamily = NothingSansFont)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Mode + Image-to-Glyph + Size
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                GlyphMode.entries.forEach { m ->
                                    val active = draft.mode == m
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) colors.onSurface else colors.surface)
                                            .clickable {
                                                isPlaying = m == GlyphMode.ANIMATION
                                                draft = draft.copy(mode = m)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(m.name.replace('_', ' '), color = if (active) colors.background else colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }

                            if (draft.mode == GlyphMode.IMAGE_TO_GLYPH) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.red)
                                            .clickable { imagePicker.launch("image/*") }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Image, null, tint = colors.onRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pick Image", color = colors.onRed, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (imgInvert) colors.onSurface else colors.surface)
                                            .clickable {
                                                imgInvert = !imgInvert
                                                lastImageBitmap?.let { bmp ->
                                                    val f = GlyphMatrixMath.convertBitmapToGlyph(bmp, draft.width, draft.height, draft.maskCircular, imgContrast, imgInvert)
                                                    draft = draft.copy(frames = listOf(f))
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) { Text("Invert", color = if (imgInvert) colors.background else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont) }
                                }
                            }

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
                                    Text("Matrix Size & FPS", color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(17, 25).forEach { sz ->
                                            val active = draft.width == sz
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (active) colors.onSurface else colors.surfaceElevated)
                                                    .clickable {
                                                        val resized = draft.frames.map { GlyphMatrixMath.resizeFrame(it, draft.width, draft.height, sz, sz) }
                                                        draft = draft.copy(width = sz, height = sz, frames = resized)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) { Text("${sz}×${sz}", color = if (active) colors.background else colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont) }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceElevated)
                                                .clickable {
                                                    val next = if (draft.fps >= 15) 1 else draft.fps + 2
                                                    draft = draft.copy(fps = next.coerceIn(1, 15))
                                                }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) { Text("${draft.fps}fps", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont) }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // === BOTTOM FLOATING PILL NAVIGATION (MATCHING PHOTO 2) ===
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
        // Subtle Nothing Phone (3) backplate silhouette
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
        // Top-right circular Glyph Matrix disc
        val matrixCx = w * 0.72f
        val matrixCy = h * 0.30f
        val matrixR = w * 0.16f
        drawCircle(color = Color(0xFF101010), radius = matrixR, center = Offset(matrixCx, matrixCy))
        drawCircle(color = Color(0xFF2E2E2E), radius = matrixR, center = Offset(matrixCx, matrixCy), style = Stroke(width = 1.dp.toPx()))

        // Vertical dot-matrix countdown line inside the circular Glyph disc (Photo 1)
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

        // Camera lenses & C-ring silhouettes
        drawCircle(color = Color(0xFF252525), radius = w * 0.12f, center = Offset(w * 0.45f, h * 0.28f))
        drawCircle(color = Color(0xFF151515), radius = w * 0.06f, center = Offset(w * 0.45f, h * 0.28f))
        drawCircle(color = Color(0xFF232323), radius = w * 0.10f, center = Offset(w * 0.25f, h * 0.56f))
        drawCircle(color = Color(0xFF232323), radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.56f))
    }
}
