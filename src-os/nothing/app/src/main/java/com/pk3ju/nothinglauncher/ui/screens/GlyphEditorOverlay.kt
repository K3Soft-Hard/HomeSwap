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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.window.Dialog
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.GlyphDesign
import com.pk3ju.nothinglauncher.data.GlyphFrame
import com.pk3ju.nothinglauncher.data.GlyphMatrixMath
import com.pk3ju.nothinglauncher.data.GlyphMode
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.components.NothingAppIcon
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

private enum class GlyphHubTab { SETTINGS, TOYS }

@Composable
fun GlyphEditorOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    allApps: List<AppInfo> = emptyList(),
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val colors = NothingTheme.colors

    var activeTab by remember { mutableStateOf(GlyphHubTab.TOYS) }
    var showTimerSubpage by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    // Custom editor modal state (non-null when creating or editing a custom Glyph)
    var editingDraft by remember { mutableStateOf<GlyphDesign?>(null) }
    var selectedFrameIdx by remember(editingDraft?.id) { mutableIntStateOf(0) }
    var brushValue by remember { mutableIntStateOf(255) } // 255=White, 110=Dim, 0=Erase
    var isPlaying by remember(editingDraft?.id) { mutableStateOf(false) }

    // Live timer state (custom H:M:S)
    var timerRunning by remember { mutableStateOf(false) }
    var timerRemainingSec by remember(settings.glyphTimerSeconds) { mutableIntStateOf(settings.glyphTimerSeconds) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec = (timerRemainingSec - 1).coerceAtLeast(0)
            if (timerRemainingSec == 0) timerRunning = false
        }
    }

    BackHandler {
        when {
            showAppPicker -> showAppPicker = false
            editingDraft != null -> editingDraft = null
            showTimerSubpage -> showTimerSubpage = false
            else -> onClose()
        }
    }

    val curEditing = editingDraft
    LaunchedEffect(isPlaying, curEditing?.id, curEditing?.mode, curEditing?.fps, curEditing?.frames?.size) {
        if (curEditing != null && isPlaying && curEditing.frames.size > 1) {
            while (true) {
                delay((1000L / curEditing.fps.coerceIn(1, 15)).coerceAtLeast(60L))
                selectedFrameIdx = (selectedFrameIdx + 1) % curEditing.frames.size
            }
        }
    }

    fun updateCurrentFrame(transform: (MutableList<Int>) -> Unit) {
        val d = editingDraft ?: return
        val safeIdx = selectedFrameIdx.coerceIn(0, (d.frames.size - 1).coerceAtLeast(0))
        val curFrame = d.frames.getOrNull(safeIdx) ?: GlyphFrame(List(d.width * d.height) { 0 })
        val nextPixels = curFrame.pixels.toMutableList()
        while (nextPixels.size < d.width * d.height) nextPixels.add(0)
        transform(nextPixels)
        val nextFrames = d.frames.toMutableList()
        if (nextFrames.isEmpty()) nextFrames.add(GlyphFrame(nextPixels)) else nextFrames[safeIdx] = GlyphFrame(nextPixels)
        editingDraft = d.copy(frames = nextFrames)
    }

    fun paintAt(x: Float, y: Float, canvasSizePx: Float) {
        val d = editingDraft ?: return
        val w = d.width
        val h = d.height
        val cell = canvasSizePx / maxOf(w, h)
        val col = (x / cell).toInt().coerceIn(0, w - 1)
        val row = (y / cell).toInt().coerceIn(0, h - 1)
        if (!GlyphMatrixMath.isInsideMask(col, row, w, h, d.maskCircular)) return
        updateCurrentFrame { pix -> pix[row * w + col] = brushValue }
    }

    var showEmojiDialog by remember { mutableStateOf(false) }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val d = editingDraft
        if (uri != null && d != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                val converted = GlyphMatrixMath.convertBitmapToGlyph(
                    bitmap = bmp,
                    width = d.width,
                    height = d.height,
                    maskCircular = d.maskCircular
                )
                bmp.recycle()
                isPlaying = false
                updateCurrentFrame { pix ->
                    for (i in pix.indices) pix[i] = converted.pixels.getOrElse(i) { 0 }
                }
                Toast.makeText(context, "PNG applied to frame ${selectedFrameIdx + 1}", Toast.LENGTH_SHORT).show()
            } ?: Toast.makeText(context, "Could not decode image", Toast.LENGTH_SHORT).show()
        }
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
        if (curEditing != null) {
            // === CUSTOM-ONLY DRAW & ANIMATE EDITOR ===
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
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
                                .clickable { editingDraft = null }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Custom Glyph", color = colors.onSurface, fontSize = 22.sp, fontFamily = NothingHeaderFont)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.red)
                            .clickable {
                                prefs.saveGlyphDesign(curEditing, setActive = true)
                                Toast.makeText(context, "Saved \"${curEditing.name}\"", Toast.LENGTH_SHORT).show()
                                editingDraft = null
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, "Save", tint = colors.onRed, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SAVE", color = colors.onRed, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = curEditing.name,
                        onValueChange = { editingDraft = curEditing.copy(name = it.take(28)) },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingHeaderFont),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))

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
                        design = curEditing,
                        frameIndex = selectedFrameIdx,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(curEditing.id, selectedFrameIdx, brushValue) {
                                detectTapGestures { offset -> paintAt(offset.x, offset.y, sidePx) }
                            }
                            .pointerInput(curEditing.id, selectedFrameIdx, brushValue) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    paintAt(change.position.x, change.position.y, sidePx)
                                }
                            }
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Draw vs Animate only (Clock and Battery are System toys!)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(GlyphMode.STATIC to "Draw", GlyphMode.ANIMATION to "Animate").forEach { (m, label) ->
                        val active = curEditing.mode == m
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) colors.onSurface else colors.surface)
                                .clickable {
                                    isPlaying = m == GlyphMode.ANIMATION
                                    editingDraft = curEditing.copy(mode = m)
                                }
                                .padding(vertical = 9.dp)
                        ) {
                            Text(label, color = if (active) colors.background else colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .clickable { imagePickerLauncher.launch("image/*") }
                            .padding(vertical = 9.dp)
                    ) {
                        Text(
                            text = if (curEditing.mode == GlyphMode.ANIMATION) "From PNG (F${selectedFrameIdx + 1})" else "From PNG",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .clickable { showEmojiDialog = true }
                            .padding(vertical = 9.dp)
                    ) {
                        Text(
                            text = if (curEditing.mode == GlyphMode.ANIMATION) "Emoji (F${selectedFrameIdx + 1})" else "Emoji",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (showEmojiDialog) {
                    var emojiInput by remember { mutableStateOf("⚡") }
                    var invertEmoji by remember { mutableStateOf(false) }
                    val previewFrame = remember(emojiInput, invertEmoji, curEditing.width, curEditing.height, curEditing.maskCircular) {
                        GlyphMatrixMath.convertEmojiToGlyph(
                            emoji = emojiInput,
                            width = curEditing.width,
                            height = curEditing.height,
                            maskCircular = curEditing.maskCircular,
                            invert = invertEmoji
                        )
                    }
                    val previewDesign = remember(previewFrame, curEditing.width, curEditing.height, curEditing.maskCircular) {
                        curEditing.copy(
                            mode = GlyphMode.STATIC,
                            frames = listOf(previewFrame)
                        )
                    }
                    Dialog(onDismissRequest = { showEmojiDialog = false }) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = colors.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(
                                    text = "Emoji to Glyph",
                                    color = colors.onSurface,
                                    fontSize = 18.sp,
                                    fontFamily = NothingHeaderFont,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Type or paste any emoji to render onto the current frame",
                                    color = colors.muted,
                                    fontSize = 12.sp,
                                    fontFamily = NothingSansFont,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(14.dp))

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(150.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                        .border(1.dp, colors.hairline, CircleShape)
                                        .padding(12.dp)
                                ) {
                                    GlyphMatrixCanvas(
                                        design = previewDesign,
                                        frameIndex = 0,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceElevated)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    BasicTextField(
                                        value = emojiInput,
                                        onValueChange = { emojiInput = it.take(4) },
                                        singleLine = true,
                                        cursorBrush = SolidColor(colors.red),
                                        textStyle = TextStyle(
                                            color = colors.onSurface,
                                            fontSize = 22.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Invert brightness", color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont)
                                    Switch(
                                        checked = invertEmoji,
                                        onCheckedChange = { invertEmoji = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onRed, checkedTrackColor = colors.red)
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(colors.surfaceElevated)
                                            .clickable { showEmojiDialog = false }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text("Cancel", color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(colors.red)
                                            .clickable {
                                                isPlaying = false
                                                updateCurrentFrame { pix ->
                                                    for (i in pix.indices) pix[i] = previewFrame.pixels.getOrElse(i) { 0 }
                                                }
                                                showEmojiDialog = false
                                            }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text("Apply", color = colors.onRed, fontSize = 13.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (curEditing.mode == GlyphMode.ANIMATION) {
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
                                text = "FRAME ${selectedFrameIdx + 1} / ${curEditing.frames.size} · ${curEditing.fps} FPS",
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
                                            val next = if (curEditing.fps >= 15) 1 else curEditing.fps + 2
                                            editingDraft = curEditing.copy(fps = next.coerceIn(1, 15))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("${curEditing.fps} FPS", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont)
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
                            curEditing.frames.forEachIndexed { idx, _ ->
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
                                        val blank = GlyphFrame(List(curEditing.width * curEditing.height) { 0 })
                                        editingDraft = curEditing.copy(frames = curEditing.frames + blank)
                                        selectedFrameIdx = curEditing.frames.size
                                        isPlaying = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+ Frame", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable {
                                        val cur = curEditing.frames.getOrNull(selectedFrameIdx)
                                            ?: GlyphFrame(List(curEditing.width * curEditing.height) { 0 })
                                        editingDraft = curEditing.copy(frames = curEditing.frames + cur.copy(pixels = cur.pixels.toList()))
                                        selectedFrameIdx = curEditing.frames.size
                                        isPlaying = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Dup", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont) }
                            if (curEditing.frames.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceElevated)
                                        .clickable {
                                            val next = curEditing.frames.toMutableList().apply { removeAt(selectedFrameIdx.coerceIn(0, lastIndex)) }
                                            editingDraft = curEditing.copy(frames = next)
                                            selectedFrameIdx = selectedFrameIdx.coerceIn(0, next.lastIndex)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Del", color = colors.red, fontSize = 11.sp, fontFamily = NothingSansFont) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        var showScrollTextDialog by remember { mutableStateOf(false) }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceElevated)
                                .clickable { showScrollTextDialog = true }
                                .padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = "Scroll Text",
                                color = colors.onSurface,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (showScrollTextDialog) {
                            var textInput by remember { mutableStateOf("NOTHING") }
                            Dialog(onDismissRequest = { showScrollTextDialog = false }) {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = colors.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
                                ) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Text(
                                            text = "Scroll Text",
                                            color = colors.onSurface,
                                            fontSize = 18.sp,
                                            fontFamily = NothingHeaderFont
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Generates scrolling dot-matrix frames across the Glyph",
                                            color = colors.muted,
                                            fontSize = 12.sp,
                                            fontFamily = NothingSansFont
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.surfaceElevated)
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            BasicTextField(
                                                value = textInput,
                                                onValueChange = { textInput = it.take(24) },
                                                singleLine = true,
                                                cursorBrush = SolidColor(colors.red),
                                                textStyle = TextStyle(
                                                    color = colors.onSurface,
                                                    fontSize = 16.sp,
                                                    fontFamily = NothingDotFont
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Spacer(Modifier.height(16.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(colors.surfaceElevated)
                                                    .clickable { showScrollTextDialog = false }
                                                    .padding(vertical = 11.dp)
                                            ) {
                                                Text("Cancel", color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont)
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(colors.red)
                                                    .clickable {
                                                        val frames = GlyphMatrixMath.generateScrollingTextFrames(
                                                            text = textInput,
                                                            width = curEditing.width,
                                                            height = curEditing.height,
                                                            maskCircular = curEditing.maskCircular
                                                        )
                                                        editingDraft = curEditing.copy(
                                                            frames = frames,
                                                            fps = curEditing.fps.coerceAtLeast(8)
                                                        )
                                                        selectedFrameIdx = 0
                                                        isPlaying = true
                                                        showScrollTextDialog = false
                                                    }
                                                    .padding(vertical = 11.dp)
                                            ) {
                                                Text("Generate", color = colors.onRed, fontSize = 13.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        } else if (showTimerSubpage) {
            // === GLYPH TIMER SUBPAGE (CUSTOM H : M : S) ===
            val totalSec = settings.glyphTimerSeconds
            val hours = totalSec / 3600
            val mins = (totalSec % 3600) / 60
            val secs = totalSec % 60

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
                Spacer(Modifier.height(16.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0A0A0A))
                        .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                ) {
                    val progress = timerRemainingSec.toFloat() / totalSec.coerceAtLeast(1).toFloat()
                    GlyphTimerPhoneBackPreview(progress = progress)
                }

                Spacer(Modifier.height(16.dp))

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
                            val rh = timerRemainingSec / 3600
                            val rm = (timerRemainingSec % 3600) / 60
                            val rs = timerRemainingSec % 60
                            Text(
                                text = if (timerRunning) {
                                    "Running · %02d:%02d:%02d".format(rh, rm, rs)
                                } else {
                                    "Set to %02d:%02d:%02d".format(hours, mins, secs)
                                },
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
                                        if (timerRemainingSec == 0) timerRemainingSec = settings.glyphTimerSeconds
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
                                        timerRemainingSec = settings.glyphTimerSeconds
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Reset", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Custom Hours / Minutes / Seconds Steppers
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TimerUnitStepper(
                            label = "HR",
                            value = hours,
                            onInc = {
                                timerRunning = false
                                val next = (((hours + 1) % 24) * 3600 + mins * 60 + secs).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            onDec = {
                                timerRunning = false
                                val next = (((hours + 23) % 24) * 3600 + mins * 60 + secs).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimerUnitStepper(
                            label = "MIN",
                            value = mins,
                            onInc = {
                                timerRunning = false
                                val next = (hours * 3600 + ((mins + 1) % 60) * 60 + secs).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            onDec = {
                                timerRunning = false
                                val next = (hours * 3600 + ((mins + 59) % 60) * 60 + secs).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimerUnitStepper(
                            label = "SEC",
                            value = secs,
                            onInc = {
                                timerRunning = false
                                val next = (hours * 3600 + mins * 60 + ((secs + 5) % 60)).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            onDec = {
                                timerRunning = false
                                val next = (hours * 3600 + mins * 60 + ((secs + 55) % 60)).coerceAtLeast(1)
                                prefs.setGlyphTimerSeconds(next)
                                timerRemainingSec = next
                            },
                            modifier = Modifier.weight(1f)
                        )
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
            // === 2-SCREEN GLYPH HUB (SETTINGS | TOYS) ===
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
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
                            text = if (activeTab == GlyphHubTab.SETTINGS) "Glyph Settings" else "Glyph Toys",
                            color = colors.onSurface,
                            fontSize = 24.sp,
                            fontFamily = NothingHeaderFont
                        )
                    }
                    if (activeTab == GlyphHubTab.TOYS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.red)
                                .clickable {
                                    editingDraft = GlyphDesign(
                                        name = "Custom ${settings.glyphDesigns.count { !it.id.startsWith("preset_") } + 1}"
                                    )
                                    selectedFrameIdx = 0
                                    isPlaying = false
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, "Create", tint = colors.onRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create", color = colors.onRed, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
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
                            Text(
                                text = "TAP ACTION",
                                color = colors.muted,
                                fontSize = 11.sp,
                                fontFamily = NothingDotFont,
                                letterSpacing = 1.2.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                            Spacer(Modifier.height(6.dp))

                            data class TapOption(
                                val key: String,
                                val title: String,
                                val subtitle: String,
                                val icon: androidx.compose.ui.graphics.vector.ImageVector
                            )
                            val options = listOf(
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_NONE,
                                    "None",
                                    "Do nothing when tapped",
                                    Icons.Default.Close
                                ),
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_EDITOR,
                                    "Open Glyph",
                                    "Open Glyph Matrix hub",
                                    Icons.Default.Edit
                                ),
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_NEXT,
                                    "Next Toy",
                                    "Cycle to next saved Glyph",
                                    Icons.Default.TouchApp
                                ),
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_TIMER,
                                    "Set Countdown",
                                    if (settings.glyphShowTimer) {
                                        val h = settings.glyphTimerSeconds / 3600
                                        val m = (settings.glyphTimerSeconds % 3600) / 60
                                        val s = settings.glyphTimerSeconds % 60
                                        "Active · %02d:%02d:%02d".format(h, m, s)
                                    } else {
                                        "Open custom countdown timer UI"
                                    },
                                    Icons.Default.Timer
                                ),
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_PLAY_PAUSE,
                                    "Play / Pause",
                                    "Pause or resume animated Glyph",
                                    Icons.Default.PlayArrow
                                ),
                                TapOption(
                                    LauncherPrefs.GLYPH_TAP_APP,
                                    "Open App",
                                    allApps.firstOrNull { it.packageName == settings.glyphTapAppPackage }?.label
                                        ?: "Choose an app to launch",
                                    Icons.Default.TouchApp
                                )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surface)
                            ) {
                                options.forEachIndexed { idx, opt ->
                                    val selected = settings.glyphTapAction == opt.key
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                prefs.setGlyphTapAction(opt.key)
                                                if (opt.key == LauncherPrefs.GLYPH_TAP_APP) {
                                                    showAppPicker = true
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) colors.red.copy(alpha = 0.16f) else colors.surfaceElevated)
                                        ) {
                                            Icon(
                                                imageVector = opt.icon,
                                                contentDescription = null,
                                                tint = if (selected) colors.red else colors.onSurface,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = opt.title,
                                                color = colors.onSurface,
                                                fontSize = 15.sp,
                                                fontFamily = NothingSansFont,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = opt.subtitle,
                                                color = colors.muted,
                                                fontSize = 12.sp,
                                                fontFamily = NothingSansFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) colors.red else colors.surfaceElevated)
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = colors.onRed,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (idx < options.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .height(1.dp)
                                                .background(colors.hairline)
                                        )
                                    }
                                }
                            }
                        }

                        GlyphHubTab.TOYS -> {
                            val activeToy = settings.activeGlyphDesign
                            val isCustomToy = !activeToy.id.startsWith("preset_")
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
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color(0xFF090909))
                                    .border(1.dp, colors.hairline, RoundedCornerShape(28.dp))
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(204.dp)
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

                            Spacer(Modifier.height(18.dp))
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
                                "preset_time" -> "System · Retro dot-matrix clock"
                                "preset_bottle" -> "System · Spin the bottle dot-matrix toy"
                                "preset_battery" -> "System · Live circular battery level"
                                "preset_stopwatch" -> "System · Animated dot-matrix countdown"
                                "preset_pulse" -> "System · Concentric Glyph pulse animation"
                                "preset_heart" -> "System · Minimal dot-matrix heart"
                                "preset_smile" -> "System · Minimal dot-matrix smile"
                                else -> if (activeToy.mode == GlyphMode.ANIMATION) {
                                    "Custom · ${activeToy.frames.size} frames · ${activeToy.fps} FPS"
                                } else {
                                    "Custom · 17×17 dot-matrix Glyph"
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

                            // Edit & Delete ONLY for custom toys (never for System toys!)
                            if (isCustomToy) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.surface)
                                            .clickable {
                                                editingDraft = activeToy
                                                selectedFrameIdx = 0
                                                isPlaying = activeToy.mode == GlyphMode.ANIMATION
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, "Edit", tint = colors.onSurface, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Edit", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.surface)
                                            .clickable {
                                                prefs.deleteGlyphDesign(activeToy.id)
                                                Toast.makeText(context, "Deleted \"${activeToy.name}\"", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, "Delete", tint = colors.red, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Delete", color = colors.red, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))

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
                                            .clickable { prefs.setActiveGlyphDesign(toy.id) }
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
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // 2-Screen Bottom Floating Pill Navigation (Settings | Toys)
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
                                GlyphHubTab.TOYS to "Toys"
                            ).forEach { (tab, label) ->
                                val selected = activeTab == tab
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(if (selected) colors.surfaceElevated else Color.Transparent)
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 24.dp, vertical = 9.dp)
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

        if (showAppPicker) {
            Dialog(onDismissRequest = { showAppPicker = false }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Pick App for Tap Action", color = colors.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont)
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allApps, key = { it.packageName }) { app ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            prefs.setGlyphTapAppPackage(app.packageName)
                                            showAppPicker = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    NothingAppIcon(
                                        app = app,
                                        monochrome = settings.monochromeIcons,
                                        iconStyleMode = settings.iconStyleMode,
                                        circleShape = settings.circleIcons,
                                        showLabel = false,
                                        iconSize = 36.dp,
                                        interactive = false
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(app.label, color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingSansFont)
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
private fun TimerUnitStepper(
    label: String,
    value: Int,
    onInc: () -> Unit,
    onDec: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .padding(vertical = 8.dp)
    ) {
        Text(label, color = colors.muted, fontSize = 10.sp, fontFamily = NothingDotFont)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "+",
            color = colors.onSurface,
            fontSize = 18.sp,
            fontFamily = NothingDotFont,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onInc)
                .padding(horizontal = 14.dp, vertical = 2.dp)
        )
        Text(
            text = "%02d".format(value),
            color = colors.onSurface,
            fontSize = 22.sp,
            fontFamily = NothingDotFont,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "−",
            color = colors.onSurface,
            fontSize = 18.sp,
            fontFamily = NothingDotFont,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDec)
                .padding(horizontal = 14.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun GlyphTimerPhoneBackPreview(progress: Float) {
    Canvas(modifier = Modifier.size(165.dp)) {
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

@Composable
fun GlyphCountdownDialog(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    var totalSec by remember(settings.glyphTimerSeconds) {
        mutableIntStateOf(settings.glyphTimerSeconds.coerceAtLeast(1))
    }
    val hours = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Glyph Countdown",
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontFamily = NothingHeaderFont
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Set custom time for the Glyph widget",
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimerUnitStepper(
                        label = "HR",
                        value = hours,
                        onInc = { totalSec = (((hours + 1) % 24) * 3600 + mins * 60 + secs).coerceAtLeast(1) },
                        onDec = { totalSec = (((hours + 23) % 24) * 3600 + mins * 60 + secs).coerceAtLeast(1) },
                        modifier = Modifier.weight(1f)
                    )
                    TimerUnitStepper(
                        label = "MIN",
                        value = mins,
                        onInc = { totalSec = (hours * 3600 + ((mins + 1) % 60) * 60 + secs).coerceAtLeast(1) },
                        onDec = { totalSec = (hours * 3600 + ((mins + 59) % 60) * 60 + secs).coerceAtLeast(1) },
                        modifier = Modifier.weight(1f)
                    )
                    TimerUnitStepper(
                        label = "SEC",
                        value = secs,
                        onInc = { totalSec = (hours * 3600 + mins * 60 + ((secs + 5) % 60)).coerceAtLeast(1) },
                        onDec = { totalSec = (hours * 3600 + mins * 60 + ((secs + 55) % 60)).coerceAtLeast(1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (settings.glyphShowTimer) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceElevated)
                                .clickable {
                                    prefs.setGlyphShowTimer(false)
                                    onDismiss()
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                text = "Turn Off",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.red)
                            .clickable {
                                prefs.setGlyphTimerSeconds(totalSec)
                                prefs.setGlyphShowTimer(true)
                                onDismiss()
                            }
                            .padding(vertical = 11.dp)
                    ) {
                        Text(
                            text = "Start on Widget",
                            color = colors.onRed,
                            fontSize = 13.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
