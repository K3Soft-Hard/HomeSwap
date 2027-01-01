package org.homeswap.trebuchet.ui.quicksettings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.homeswap.trebuchet.data.LauncherPreferences
import org.homeswap.trebuchet.data.LauncherSettings
import org.homeswap.trebuchet.data.QuickPanelCategory
import org.homeswap.trebuchet.data.QuickPanelGridLogic
import org.homeswap.trebuchet.data.QuickPanelItem
import org.homeswap.trebuchet.data.QuickPanelType
import org.homeswap.trebuchet.data.QuickSettingsCorner
import org.homeswap.trebuchet.ui.icons.PixelIcons
import org.homeswap.trebuchet.util.SafeIntents

private enum class QsCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

private data class QsActiveTransform(
    val itemId: String,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
)

private data class QsSnapPreview(
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSettingsOverlay(
    settings: LauncherSettings,
    preferences: LauncherPreferences,
    qsOffsetY: Float,
    screenHeightPx: Float,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDismiss: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val audioManager = remember(context) {
        try {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        } catch (_: Throwable) {
            null
        }
    }
    var volumeFraction by remember { mutableFloatStateOf(0.5f) }
    var batteryPct by remember { mutableIntStateOf(100) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val isOpen = qsOffsetY > -screenHeightPx * 0.9f
    LaunchedEffect(isOpen) {
        if (isOpen) {
            nowMs = System.currentTimeMillis()
            try {
                if (audioManager != null) {
                    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    volumeFraction = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                }
                val bat = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (bat != null) {
                    val lvl = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scl = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    if (lvl >= 0 && scl > 0) batteryPct = (lvl * 100) / scl
                }
            } catch (_: Throwable) {
            }
        }
    }
    androidx.compose.runtime.DisposableEffect(isOpen, context) {
        if (!isOpen || audioManager == null) {
            onDispose { }
        } else {
            val syncVolume = {
                try {
                    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    volumeFraction = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                } catch (_: Throwable) {
                }
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    syncVolume()
                }
            }
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    syncVolume()
                }
            }
            try {
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                    ContextCompat.RECEIVER_EXPORTED,
                )
            } catch (_: Throwable) {
            }
            try {
                context.contentResolver.registerContentObserver(
                    Settings.System.CONTENT_URI,
                    true,
                    observer,
                )
            } catch (_: Throwable) {
            }
            onDispose {
                try {
                    context.unregisterReceiver(receiver)
                } catch (_: Throwable) {
                }
                try {
                    context.contentResolver.unregisterContentObserver(observer)
                } catch (_: Throwable) {
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeLabel = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateLabel = remember(nowMs) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs)) }

    var torchOn by remember { mutableStateOf(false) }
    var isEditingPanel by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var activeTransform by remember { mutableStateOf<QsActiveTransform?>(null) }
    var snapPreview by remember { mutableStateOf<QsSnapPreview?>(null) }

    val openProgress = (1f + (qsOffsetY / screenHeightPx.coerceAtLeast(1f))).coerceIn(0f, 1f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val tabletAnchor = if (settings.quickSettingsCorner == QuickSettingsCorner.TOP_LEFT) {
            Alignment.TopStart
        } else {
            Alignment.TopEnd
        }

        if (openProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f * openProgress))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            isEditingPanel = false
                            selectedItemId = null
                            onDismiss()
                        },
                    ),
            )
        }

        val useCompactTabletBox = isTablet && !isEditingPanel
        // Phone (or Tablet Edit Mode): Full shade; Tablet normal view: Compact floating menu anchored to corner
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useCompactTabletBox) Modifier.statusBarsPadding().padding(16.dp) else Modifier)
                .offset { IntOffset(0, qsOffsetY.roundToInt()) },
            contentAlignment = if (useCompactTabletBox) tabletAnchor else Alignment.TopCenter,
        ) {
            val containerShape = if (useCompactTabletBox) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp)
            val shadeModifier = if (useCompactTabletBox) {
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
            } else {
                Modifier.fillMaxSize()
            }

            Surface(
                modifier = shadeModifier
                    .clip(containerShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .pointerInput(isEditingPanel) {
                        if (isEditingPanel) return@pointerInput
                        var lastDelta = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                lastDelta = dragAmount
                                onDragDelta(dragAmount)
                            },
                            onDragEnd = { onDragEnd(lastDelta) },
                            onDragCancel = { onDragEnd(0f) },
                        )
                    },
                shape = containerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.97f),
                shadowElevation = if (useCompactTabletBox) 12.dp else 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!useCompactTabletBox) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (isEditingPanel) {
                        // IMG_aa5e61be Android 16 QPR1 Inline "Edit tiles" mode
                        Row(
                            modifier = Modifier
                                .then(if (isTablet) Modifier.widthIn(max = 600.dp) else Modifier)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    isEditingPanel = false
                                    selectedItemId = null
                                    activeTransform = null
                                    snapPreview = null
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            ) {
                                Icon(
                                    imageVector = PixelIcons.ArrowBack,
                                    contentDescription = "Done",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                val selId = selectedItemId
                                if (selId != null) {
                                    Button(
                                        onClick = {
                                            preferences.removeQuickPanelItem(selId)
                                            selectedItemId = null
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    ) {
                                        Text("Remove", fontWeight = FontWeight.Medium)
                                    }
                                } else {
                                    TextButton(onClick = { preferences.resetQuickPanelItems() }) {
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    } else {
                        // IMG_26256527 Compact Pixel Quick Settings Status Row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = dateLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = timeLabel,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Battery,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "$batteryPct%",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    val maxRowUsed = QuickPanelGridLogic.ROWS
                    val renderActiveGrid: @Composable (Modifier) -> Unit = { gridMod ->
                        BoxWithConstraints(
                            modifier = gridMod
                                .fillMaxWidth()
                                .then(
                                    if (isEditingPanel) {
                                        Modifier
                                            .height(380.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                                            .padding(6.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                        val gridW = with(density) { maxWidth.toPx() }
                        val gridH = with(density) { maxHeight.toPx() }
                        val cellW = (gridW / QuickPanelGridLogic.COLS).coerceAtLeast(1f)
                        val cellH = (gridH / maxRowUsed).coerceAtLeast(1f)

                        val latestItems by rememberUpdatedState(settings.quickPanelItems)
                        val latestEditing by rememberUpdatedState(isEditingPanel)
                        val latestSelectedId by rememberUpdatedState(selectedItemId)
                        val latestCellW by rememberUpdatedState(cellW)
                        val latestCellH by rememberUpdatedState(cellH)
                        val latestGridW by rememberUpdatedState(gridW)
                        val latestGridH by rememberUpdatedState(gridH)
                        val latestMaxRows by rememberUpdatedState(maxRowUsed)
                        val springSpec = remember { spring<Float>(dampingRatio = 0.78f, stiffness = 420f) }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    val cornerRadius = with(density) { 26.dp.toPx() }
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial,
                                        )
                                        if (!latestEditing) return@awaitEachGesture

                                        val cW = latestCellW
                                        val cH = latestCellH
                                        val gW = latestGridW
                                        val gH = latestGridH
                                        val curItems = latestItems

                                        fun hitCorner(item: QuickPanelItem): QsCorner? {
                                            val l = item.col * cW
                                            val t = item.row * cH
                                            val r = l + item.colSpan * cW
                                            val b = t + item.rowSpan * cH
                                            return when {
                                                hypot(down.position.x - l, down.position.y - t) <= cornerRadius -> QsCorner.TOP_LEFT
                                                hypot(down.position.x - r, down.position.y - t) <= cornerRadius -> QsCorner.TOP_RIGHT
                                                hypot(down.position.x - l, down.position.y - b) <= cornerRadius -> QsCorner.BOTTOM_LEFT
                                                hypot(down.position.x - r, down.position.y - b) <= cornerRadius -> QsCorner.BOTTOM_RIGHT
                                                else -> null
                                            }
                                        }

                                        var selected = curItems.firstOrNull { it.id == latestSelectedId }
                                        var grabbedCorner: QsCorner? = selected?.let { hitCorner(it) }
                                        if (grabbedCorner == null) {
                                            for (candidate in curItems) {
                                                val c = hitCorner(candidate)
                                                if (c != null) {
                                                    selected = candidate
                                                    grabbedCorner = c
                                                    selectedItemId = candidate.id
                                                    break
                                                }
                                            }
                                        }

                                        if (selected != null && grabbedCorner != null) {
                                            down.consume()
                                            var curL = selected.col * cW
                                            var curT = selected.row * cH
                                            var curR = curL + selected.colSpan * cW
                                            var curB = curT + selected.rowSpan * cH
                                            val maxW = QuickPanelGridLogic.COLS * cW
                                            val maxH = 2f * cH
                                            var lastSnap = QsSnapPreview(selected.col, selected.row, selected.colSpan, selected.rowSpan)
                                            snapPreview = lastSnap
                                            activeTransform = QsActiveTransform(selected.id, curL, curT, curR - curL, curB - curT)

                                            while (true) {
                                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    preferences.commitQuickPanelTransform(
                                                        selected.id,
                                                        lastSnap.col,
                                                        lastSnap.row,
                                                        lastSnap.colSpan,
                                                        lastSnap.rowSpan,
                                                    )
                                                    activeTransform = null
                                                    snapPreview = null
                                                    break
                                                }
                                                val delta = change.positionChange()
                                                change.consume()
                                                val dx = delta.x
                                                val dy = delta.y
                                                when (grabbedCorner) {
                                                    QsCorner.TOP_LEFT -> {
                                                        curL = (curL + dx).coerceIn((curR - maxW).coerceAtLeast(0f), curR - cW)
                                                        curT = (curT + dy).coerceIn((curB - maxH).coerceAtLeast(0f), curB - cH)
                                                    }
                                                    QsCorner.TOP_RIGHT -> {
                                                        curR = (curR + dx).coerceIn(curL + cW, (curL + maxW).coerceAtMost(gW))
                                                        curT = (curT + dy).coerceIn((curB - maxH).coerceAtLeast(0f), curB - cH)
                                                    }
                                                    QsCorner.BOTTOM_LEFT -> {
                                                        curL = (curL + dx).coerceIn((curR - maxW).coerceAtLeast(0f), curR - cW)
                                                        curB = (curB + dy).coerceIn(curT + cH, (curT + maxH).coerceAtMost(gH))
                                                    }
                                                    QsCorner.BOTTOM_RIGHT -> {
                                                        curR = (curR + dx).coerceIn(curL + cW, (curL + maxW).coerceAtMost(gW))
                                                        curB = (curB + dy).coerceIn(curT + cH, (curT + maxH).coerceAtMost(gH))
                                                    }
                                                }
                                                val nc = (curL / cW).roundToInt().coerceIn(0, QuickPanelGridLogic.COLS - 1)
                                                val nr = (curT / cH).roundToInt().coerceIn(0, latestMaxRows - 1)
                                                val nw = ((curR - curL) / cW).roundToInt().coerceIn(1, QuickPanelGridLogic.COLS - nc)
                                                val nh = ((curB - curT) / cH).roundToInt().coerceIn(1, (2).coerceAtMost(latestMaxRows - nr))
                                                lastSnap = QsSnapPreview(nc, nr, nw, nh)
                                                snapPreview = lastSnap
                                                activeTransform = QsActiveTransform(selected.id, curL, curT, curR - curL, curB - curT)
                                            }
                                            return@awaitEachGesture
                                        }

                                        val hit = curItems.firstOrNull { item ->
                                            val l = item.col * cW
                                            val t = item.row * cH
                                            val r = l + item.colSpan * cW
                                            val b = t + item.rowSpan * cH
                                            down.position.x in l..r && down.position.y in t..b
                                        }
                                        if (hit == null) {
                                            selectedItemId = null
                                            return@awaitEachGesture
                                        }
                                        val alreadySelected = (hit.id == latestSelectedId)
                                        if (alreadySelected) {
                                            down.consume()
                                        }

                                        var curL = hit.col * cW
                                        var curT = hit.row * cH
                                        val wPx = hit.colSpan * cW
                                        val hPx = hit.rowSpan * cH
                                        var totalDrag = Offset.Zero
                                        var started = false
                                        var lastSnap = QsSnapPreview(hit.col, hit.row, hit.colSpan, hit.rowSpan)

                                        while (true) {
                                            val event = awaitPointerEvent(
                                                if (alreadySelected) androidx.compose.ui.input.pointer.PointerEventPass.Initial
                                                else androidx.compose.ui.input.pointer.PointerEventPass.Main,
                                            )
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) {
                                                if (!started && !change.isConsumed) {
                                                    selectedItemId = hit.id
                                                } else if (started) {
                                                    preferences.commitQuickPanelTransform(
                                                        hit.id,
                                                        lastSnap.col,
                                                        lastSnap.row,
                                                        lastSnap.colSpan,
                                                        lastSnap.rowSpan,
                                                    )
                                                }
                                                activeTransform = null
                                                snapPreview = null
                                                break
                                            }
                                            if (!alreadySelected) {
                                                totalDrag += change.positionChange()
                                                if (totalDrag.getDistance() > viewConfiguration.touchSlop) {
                                                    // Let LazyColumn handle scroll on unselected tiles
                                                    break
                                                }
                                                continue
                                            }
                                            val delta = change.positionChange()
                                            totalDrag += delta
                                            if (!started && totalDrag.getDistance() > viewConfiguration.touchSlop) {
                                                started = true
                                            }
                                            if (started) {
                                                change.consume()
                                                curL = (curL + delta.x).coerceIn(0f, (gW - wPx).coerceAtLeast(0f))
                                                curT = (curT + delta.y).coerceIn(0f, (gH - hPx).coerceAtLeast(0f))
                                                val nc = (curL / cW).roundToInt().coerceIn(0, QuickPanelGridLogic.COLS - hit.colSpan)
                                                val nr = (curT / cH).roundToInt().coerceIn(0, (latestMaxRows - hit.rowSpan).coerceAtLeast(0))
                                                lastSnap = QsSnapPreview(nc, nr, hit.colSpan, hit.rowSpan)
                                                snapPreview = lastSnap
                                                activeTransform = QsActiveTransform(hit.id, curL, curT, wPx, hPx)
                                            }
                                        }
                                    }
                                },
                        ) {
                            if (snapPreview != null && activeTransform != null) {
                                val p = snapPreview!!
                                Box(
                                    modifier = Modifier
                                        .zIndex(3f)
                                        .offset { IntOffset((p.col * cellW).roundToInt(), (p.row * cellH).roundToInt()) }
                                        .size(
                                            with(density) { (p.colSpan * cellW).toDp() },
                                            with(density) { (p.rowSpan * cellH).toDp() },
                                        )
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)),
                                )
                            }

                            settings.quickPanelItems.forEach { item ->
                                key(item.id) {
                                    val isTransforming = activeTransform?.itemId == item.id
                                    val dL = if (isTransforming) activeTransform!!.leftPx else item.col * cellW
                                    val dT = if (isTransforming) activeTransform!!.topPx else item.row * cellH
                                    val dW = if (isTransforming) activeTransform!!.widthPx else item.colSpan * cellW
                                    val dH = if (isTransforming) activeTransform!!.heightPx else item.rowSpan * cellH

                                    val aL by animateFloatAsState(dL, if (isTransforming) snap() else springSpec, label = "ql_${item.id}")
                                    val aT by animateFloatAsState(dT, if (isTransforming) snap() else springSpec, label = "qt_${item.id}")
                                    val aW by animateFloatAsState(dW, if (isTransforming) snap() else springSpec, label = "qw_${item.id}")
                                    val aH by animateFloatAsState(dH, if (isTransforming) snap() else springSpec, label = "qh_${item.id}")
                                    val isSelected = isEditingPanel && selectedItemId == item.id

                                    Box(
                                        modifier = Modifier
                                            .zIndex(if (isTransforming) 10f else if (isSelected) 6f else 1f)
                                            .offset { IntOffset(aL.roundToInt(), aT.roundToInt()) }
                                            .size(with(density) { aW.toDp() }, with(density) { aH.toDp() })
                                            .padding(4.dp)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(26.dp))
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        QuickPanelTileContent(
                                            item = item,
                                            isEditing = isEditingPanel,
                                            torchOn = torchOn,
                                            volumeFraction = volumeFraction,
                                            onVolumeChange = { fraction ->
                                                volumeFraction = fraction
                                                try {
                                                    if (audioManager != null) {
                                                        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction * max).roundToInt(), 0)
                                                    }
                                                } catch (_: Throwable) {
                                                }
                                            },
                                            onAction = {
                                                when (item.type) {
                                                    QuickPanelType.WIFI -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS, "Internet") }
                                                    QuickPanelType.BLUETOOTH -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth") }
                                                    QuickPanelType.AIRPLANE -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Airplane mode") }
                                                    QuickPanelType.HOTSPOT -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_WIRELESS_SETTINGS, "Hotspot") }
                                                    QuickPanelType.DATA_SAVER -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_DATA_USAGE_SETTINGS, "Data Saver") }
                                                    QuickPanelType.DISPLAY, QuickPanelType.DARK_THEME -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS, "Display") }
                                                    QuickPanelType.NIGHT_LIGHT -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_NIGHT_DISPLAY_SETTINGS, "Night Light") }
                                                    QuickPanelType.LOCATION -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location") }
                                                    QuickPanelType.FLASHLIGHT -> {
                                                        val nextTorch = !torchOn
                                                        if (setTorchEnabled(context, nextTorch)) torchOn = nextTorch
                                                    }
                                                    QuickPanelType.SOUND -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_SOUND_SETTINGS, "Sound") }
                                                    QuickPanelType.BATTERY_SAVER -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, "Battery Saver") }
                                                    QuickPanelType.ALARM -> { onDismiss(); SafeIntents.safeStartActivity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), "Alarm") }
                                                    QuickPanelType.PHONE_SETTINGS -> { onDismiss(); SafeIntents.openSystemSettings(context, Settings.ACTION_SETTINGS, "Settings") }
                                                    QuickPanelType.HOMESWAP -> {
                                                        onDismiss()
                                                        val pkg = SafeIntents.findHomeSwapPackage(context)
                                                        if (pkg != null) {
                                                            SafeIntents.launchApp(context, pkg, "")
                                                        } else {
                                                            android.widget.Toast.makeText(context, "HomeSwap is not installed", android.widget.Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    QuickPanelType.VOLUME -> Unit
                                                }
                                            },
                                        )

                                        if (isSelected) {
                                            listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd).forEach { align ->
                                                Box(
                                                    modifier = Modifier
                                                        .align(align)
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                        .border(1.5.dp, Color.White, CircleShape),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    if (isEditingPanel) {
                        // IMG_aa5e61be Full-screen scrollable edit mode (active grid + categorized addable tiles)
                        Spacer(Modifier.height(10.dp))
                        val activeTypes = remember(settings.quickPanelItems) {
                            settings.quickPanelItems.map { it.type }.toSet()
                        }
                        LazyColumn(
                            modifier = Modifier
                                .then(if (isTablet) Modifier.widthIn(max = 600.dp) else Modifier)
                                .fillMaxWidth()
                                .weight(1f),
                            userScrollEnabled = activeTransform == null,
                            contentPadding = PaddingValues(bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "edit_header") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Edit tiles",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Select tiles to rearrange and resize",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            item(key = "edit_active_grid") {
                                renderActiveGrid(Modifier)
                            }
                            QuickPanelCategory.entries.forEach { cat ->
                                val catTiles = QuickPanelType.entries.filter { it.category == cat }
                                item(key = "edit_cat_${cat.name}") {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = iconForCategory(cat),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = cat.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                catTiles.chunked(4).forEach { rowTiles ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        rowTiles.forEach { type ->
                                                            val isAdded = type in activeTypes
                                                            Column(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .clip(RoundedCornerShape(16.dp))
                                                                    .clickable { preferences.addQuickPanelItem(type) }
                                                                    .padding(vertical = 4.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                            ) {
                                                                Box(modifier = Modifier.size(52.dp)) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxSize()
                                                                            .clip(CircleShape)
                                                                            .background(
                                                                                if (isAdded) MaterialTheme.colorScheme.surfaceContainerHigh
                                                                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                                            ),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = iconForTileType(type),
                                                                            contentDescription = type.label,
                                                                            tint = if (isAdded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.size(22.dp),
                                                                        )
                                                                    }
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .align(Alignment.TopEnd)
                                                                            .size(18.dp)
                                                                            .clip(CircleShape)
                                                                            .background(MaterialTheme.colorScheme.primary),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = PixelIcons.Add,
                                                                            contentDescription = "Add",
                                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                                            modifier = Modifier.size(12.dp),
                                                                        )
                                                                    }
                                                                }
                                                                Spacer(Modifier.height(4.dp))
                                                                Text(
                                                                    text = type.label,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    textAlign = TextAlign.Center,
                                                                )
                                                            }
                                                        }
                                                        repeat(4 - rowTiles.size) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        renderActiveGrid(Modifier.weight(1f))
                        // IMG_26256527 Bottom Bar: status pill + circular Device Settings + circular Edit Pencil
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenLauncherSettings()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Trebuchet",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = PixelIcons.ArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            isEditingPanel = true
                                            selectedItemId = null
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Edit,
                                        contentDescription = "Edit Quick Settings",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .clickable {
                                            onDismiss()
                                            SafeIntents.openSystemSettings(context, Settings.ACTION_SETTINGS, "Settings")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Settings,
                                        contentDescription = "Device Settings",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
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

private fun iconForCategory(cat: QuickPanelCategory): ImageVector = when (cat) {
    QuickPanelCategory.CONNECTIVITY -> PixelIcons.Wifi
    QuickPanelCategory.DISPLAY -> PixelIcons.Display
    QuickPanelCategory.PRIVACY -> PixelIcons.Info
    QuickPanelCategory.ACCESSIBILITY -> PixelIcons.Info
    QuickPanelCategory.UTILITIES -> PixelIcons.Settings
}

private fun iconForTileType(type: QuickPanelType): ImageVector = when (type) {
    QuickPanelType.WIFI, QuickPanelType.HOTSPOT, QuickPanelType.DATA_SAVER -> PixelIcons.Wifi
    QuickPanelType.BLUETOOTH -> PixelIcons.Bluetooth
    QuickPanelType.AIRPLANE -> PixelIcons.Sun
    QuickPanelType.FLASHLIGHT -> PixelIcons.Flashlight
    QuickPanelType.SOUND, QuickPanelType.VOLUME -> PixelIcons.Volume
    QuickPanelType.DISPLAY, QuickPanelType.DARK_THEME, QuickPanelType.NIGHT_LIGHT -> PixelIcons.Display
    QuickPanelType.LOCATION -> PixelIcons.Location
    QuickPanelType.BATTERY_SAVER -> PixelIcons.Battery
    QuickPanelType.ALARM -> PixelIcons.Clock
    QuickPanelType.PHONE_SETTINGS -> PixelIcons.Settings
    QuickPanelType.HOMESWAP -> PixelIcons.SwapArrows
}

@Composable
private fun QuickPanelTileContent(
    item: QuickPanelItem,
    isEditing: Boolean,
    torchOn: Boolean,
    volumeFraction: Float,
    onVolumeChange: (Float) -> Unit,
    onAction: () -> Unit,
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val activeBg = if (isDark) Color.White else Color(0xFF5F6368)
    val onActiveFg = if (isDark) Color(0xFF111617) else Color.White

    if (item.type == QuickPanelType.VOLUME) {
        val activeColor = activeBg
        val onActiveColor = onActiveFg
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (!isEditing) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                onVolumeChange((down.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    onVolumeChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(volumeFraction.coerceIn(0.16f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(activeColor),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = PixelIcons.Volume,
                    contentDescription = "Media Volume",
                    tint = onActiveColor,
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .size(20.dp),
                )
            }
        }
        return
    }

    val icon = iconForTileType(item.type)
    val isActive = when (item.type) {
        QuickPanelType.WIFI, QuickPanelType.BLUETOOTH -> true
        QuickPanelType.FLASHLIGHT -> torchOn
        else -> false
    }

    val bgColor = if (isActive) activeBg else MaterialTheme.colorScheme.surfaceContainerHigh
    val fgColor = if (isActive) onActiveFg else MaterialTheme.colorScheme.onSurface
    val subColor = if (isActive) onActiveFg.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val isIconOnly = item.colSpan == 1 && item.rowSpan == 1
    val shape = when {
        isIconOnly && isActive -> RoundedCornerShape(20.dp)
        isIconOnly -> CircleShape
        else -> RoundedCornerShape(28.dp)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .then(if (!isEditing) Modifier.clickable(onClick = onAction) else Modifier),
        shape = shape,
        color = bgColor,
    ) {
        if (isIconOnly) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = item.type.label, tint = fgColor, modifier = Modifier.size(22.dp))
            }
        } else if (item.rowSpan >= 2) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(24.dp))
                Column {
                    Text(item.type.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = fgColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (isActive) "On" else "Tap", style = MaterialTheme.typography.labelSmall, color = subColor, maxLines = 1)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.type.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = fgColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.type != QuickPanelType.HOMESWAP) {
                        Text(if (isActive) "On" else "Off", style = MaterialTheme.typography.labelSmall, color = subColor, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun setTorchEnabled(context: Context, enabled: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val cameraId = cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(cameraId, enabled)
        true
    } catch (_: Throwable) {
        false
    }
}

@Composable
fun QuickSettingsEditorDialog(
    settings: LauncherSettings,
    preferences: LauncherPreferences,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Panel") },
        text = { Text("Use the Edit (pencil) button inside Quick Settings to drag, resize, add, or remove tiles.") },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        },
    )
}
