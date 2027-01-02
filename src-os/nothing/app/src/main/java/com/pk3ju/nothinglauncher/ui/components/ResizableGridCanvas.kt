package com.pk3ju.nothinglauncher.ui.components

import android.appwidget.AppWidgetHost
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.BuiltInWidgetType
import com.pk3ju.nothinglauncher.data.GlyphDesign
import com.pk3ju.nothinglauncher.data.GridMath
import com.pk3ju.nothinglauncher.data.HomeItem
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class ResizeCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

private data class ActiveTransform(
    val itemId: String,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val isDragMove: Boolean,
    val activeCorner: ResizeCorner? = null
)

private data class SnapPreview(
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val isFolderMerge: Boolean,
    val isValid: Boolean
)

/**
 * Single-DragLayer Fixed-Coordinate 2D Launcher Grid (AOSP Launcher3 / Lawnchair model):
 * - pointerInput is keyed ONLY on [pageIndex] so layout recompositions NEVER cancel an active
 *   drag or resize gesture mid-flight! All dynamic geometry & callbacks are read via rememberUpdatedState.
 * - Continuous 1:1 finger tracking during move & 4-corner resize; snaps ONLY upon release with
 *   smooth spring physics + Launcher3 push-aside collision reflow.
 * - Edge-hold cross-page drag: holding any dragged item at the left/right screen edge flips pages.
 */
@Composable
fun ResizableGridCanvas(
    pageIndex: Int,
    pageCount: Int,
    items: List<HomeItem>,
    appsByPackage: Map<String, AppInfo>,
    settings: LauncherSettings,
    isEditMode: Boolean,
    selectedItemId: String?,
    appWidgetHost: AppWidgetHost,
    onEmptySpaceLongPress: () -> Unit,
    onSelectItem: (String?) -> Unit,
    onDragStateChanged: (isDragging: Boolean, overRemoveZone: Boolean) -> Unit,
    onMoveOrMerge: (itemId: String, targetCol: Int, targetRow: Int, allowFolderMerge: Boolean) -> Unit,
    onEdgePageFlip: (itemId: String, direction: Int) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onResizeItem: (itemId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onItemHoldWithoutDrag: (HomeItem) -> Unit,
    onFolderClick: (HomeItem.Folder) -> Unit,
    onEditQuickNote: () -> Unit,
    onToggleChecklist: (Int) -> Unit,
    onSetWaterCups: (Int) -> Unit,
    onToggleHabitDay: (Int) -> Unit,
    onSetMoodIndex: (Int) -> Unit,
    onOpenWeather: () -> Unit = {},
    onOpenEssential: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenGlyphEditor: () -> Unit = {},
    onGlyphWidgetTap: (String, GlyphDesign) -> Unit = { _, _ -> onOpenGlyphEditor() },
    onSetWidgetGlyph: (String, String) -> Unit = { _, _ -> },
    onExpandWidget: (BuiltInWidgetType, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val colors = NothingTheme.colors
    val cols = settings.gridColumns
    val rows = settings.gridRows
    val dragThresholdPx = with(density) { 8.dp.toPx() }
    val cornerRadiusPx = with(density) { 32.dp.toPx() }
    val edgeZonePx = with(density) { 26.dp.toPx() }

    val latestItems by rememberUpdatedState(items)
    val latestEditMode by rememberUpdatedState(isEditMode)
    val latestSelectedId by rememberUpdatedState(selectedItemId)
    val latestCols by rememberUpdatedState(cols)
    val latestRows by rememberUpdatedState(rows)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestOnEmptySpaceLongPress by rememberUpdatedState(onEmptySpaceLongPress)
    val latestOnSelectItem by rememberUpdatedState(onSelectItem)
    val latestOnDragStateChanged by rememberUpdatedState(onDragStateChanged)
    val latestOnMoveOrMerge by rememberUpdatedState(onMoveOrMerge)
    val latestOnEdgePageFlip by rememberUpdatedState(onEdgePageFlip)
    val latestOnRemoveItem by rememberUpdatedState(onRemoveItem)
    val latestOnResizeItem by rememberUpdatedState(onResizeItem)
    val latestOnLaunchPackage by rememberUpdatedState(onLaunchPackage)
    val latestOnItemHoldWithoutDrag by rememberUpdatedState(onItemHoldWithoutDrag)
    val latestOnFolderClick by rememberUpdatedState(onFolderClick)

    val context = LocalContext.current
    var activeTransform by remember(pageIndex) { mutableStateOf<ActiveTransform?>(null) }
    var snapPreview by remember(pageIndex) { mutableStateOf<SnapPreview?>(null) }
    var edgeHoldDir by remember(pageIndex) { mutableIntStateOf(0) }
    var popupItem by remember(pageIndex) { mutableStateOf<HomeItem?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val gridHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cellW = (gridWidthPx / cols).coerceAtLeast(1f)
        val cellH = (gridHeightPx / rows).coerceAtLeast(1f)
        val cellWDp = with(density) { cellW.toDp() }
        val cellHDp = with(density) { cellH.toDp() }

        // Keep live geometry inside rememberUpdatedState so pointerInput NEVER restarts mid-gesture!
        val latestGridW by rememberUpdatedState(gridWidthPx)
        val latestGridH by rememberUpdatedState(gridHeightPx)
        val latestCellW by rememberUpdatedState(cellW)
        val latestCellH by rememberUpdatedState(cellH)

        // Launcher3 DeviceProfile balanced icon sizing for both tablets and phones
        val balancedIconDp = ((minOf(cellWDp, cellHDp) * (if (settings.showLabels) 0.56f else 0.64f)) * settings.iconScale)
            .coerceIn(40.dp, 66.dp)

        fun findCornerHit(pos: Offset): Pair<HomeItem, ResizeCorner>? {
            val curItems = latestItems
            val cw = latestCellW
            val ch = latestCellH
            val selId = latestSelectedId
            val prioritized = if (latestEditMode) {
                buildList {
                    curItems.firstOrNull { it.id == selId && it !is HomeItem.App }?.let { add(it) }
                    curItems.filter { it.id != selId && it !is HomeItem.App }.forEach { add(it) }
                }
            } else {
                curItems.filter { it.id == selId && it !is HomeItem.App }
            }
            for (item in prioritized) {
                val left = item.col * cw
                val top = item.row * ch
                val right = (item.col + item.colSpan) * cw
                val bottom = (item.row + item.rowSpan) * ch
                val maxR = minOf(cornerRadiusPx, (right - left) * 0.38f, (bottom - top) * 0.38f)
                val corners = listOf(
                    ResizeCorner.TOP_LEFT to Offset(left, top),
                    ResizeCorner.TOP_RIGHT to Offset(right, top),
                    ResizeCorner.BOTTOM_LEFT to Offset(left, bottom),
                    ResizeCorner.BOTTOM_RIGHT to Offset(right, bottom)
                )
                for ((corner, pt) in corners) {
                    if (hypot(pos.x - pt.x, pos.y - pt.y) <= maxR) {
                        return item to corner
                    }
                }
            }
            return null
        }

        fun findItemHit(pos: Offset): HomeItem? {
            val curItems = latestItems
            val cw = latestCellW
            val ch = latestCellH
            return curItems.lastOrNull { item ->
                val left = item.col * cw
                val top = item.row * ch
                val right = (item.col + item.colSpan) * cw
                val bottom = (item.row + item.rowSpan) * ch
                pos.x in left..right && pos.y in top..bottom
            }
        }

        fun computeMoveSnap(item: HomeItem, liveLeft: Float, liveTop: Float): SnapPreview {
            val curItems = latestItems
            val cw = latestCellW
            val ch = latestCellH
            val cCount = latestCols
            val rCount = latestRows
            val wPx = item.colSpan * cw
            val hPx = item.rowSpan * ch
            val centerX = liveLeft + wPx * 0.5f
            val centerY = liveTop + hPx * 0.5f

            // Inner-zone folder merge check for 1x1 app icon over another App or Folder
            if (item is HomeItem.App && item.colSpan == 1 && item.rowSpan == 1) {
                val centerCol = (centerX / cw).toInt().coerceIn(0, cCount - 1)
                val centerRow = (centerY / ch).toInt().coerceIn(0, rCount - 1)
                val occ = GridMath.findItemAt(curItems, pageIndex, centerCol, centerRow, ignoreItemId = item.id)
                if (occ != null && ((occ is HomeItem.App && occ.packageName != item.packageName) || occ is HomeItem.Folder)) {
                    val occCenterX = (occ.col + occ.colSpan * 0.5f) * cw
                    val occCenterY = (occ.row + occ.rowSpan * 0.5f) * ch
                    val mergeRadius = minOf(cw, ch) * 0.42f
                    if (hypot(centerX - occCenterX, centerY - occCenterY) <= mergeRadius) {
                        return SnapPreview(occ.col, occ.row, occ.colSpan, occ.rowSpan, isFolderMerge = true, isValid = true)
                    }
                }
            }

            val desiredCol = (liveLeft / cw).roundToInt().coerceIn(0, (cCount - item.colSpan).coerceAtLeast(0))
            val desiredRow = (liveTop / ch).roundToInt().coerceIn(0, (rCount - item.rowSpan).coerceAtLeast(0))

            // Check if exact target works directly OR via push-aside reflow
            val canPlaceAtDesired = GridMath.resolvePlacementWithPush(
                allItems = curItems,
                movingItem = item,
                targetPage = pageIndex,
                targetCol = desiredCol,
                targetRow = desiredRow,
                targetColSpan = item.colSpan,
                targetRowSpan = item.rowSpan,
                gridCols = cCount,
                gridRows = rCount
            ) != null

            if (canPlaceAtDesired) {
                return SnapPreview(desiredCol, desiredRow, item.colSpan, item.rowSpan, isFolderMerge = false, isValid = true)
            }

            val nearest = GridMath.findNearestFreeSpot(
                items = curItems,
                page = pageIndex,
                desiredCol = desiredCol,
                desiredRow = desiredRow,
                colSpan = item.colSpan,
                rowSpan = item.rowSpan,
                gridCols = cCount,
                gridRows = rCount,
                ignoreItemId = item.id
            )
            return if (nearest != null) {
                SnapPreview(nearest.first, nearest.second, item.colSpan, item.rowSpan, isFolderMerge = false, isValid = true)
            } else {
                SnapPreview(item.col, item.row, item.colSpan, item.rowSpan, isFolderMerge = false, isValid = false)
            }
        }

        fun computeResizeSnap(item: HomeItem, liveLeft: Float, liveTop: Float, liveRight: Float, liveBottom: Float): SnapPreview {
            val cw = latestCellW
            val ch = latestCellH
            val cCount = latestCols
            val rCount = latestRows
            val minW = if (item is HomeItem.BuiltInWidget) item.widgetType.minColSpan else 1
            val minH = if (item is HomeItem.BuiltInWidget) item.widgetType.minRowSpan else 1

            var startCol = (liveLeft / cw).roundToInt().coerceIn(0, cCount - minW)
            val endCol = (liveRight / cw).roundToInt().coerceIn(startCol + minW, cCount)
            var startRow = (liveTop / ch).roundToInt().coerceIn(0, rCount - minH)
            val endRow = (liveBottom / ch).roundToInt().coerceIn(startRow + minH, rCount)

            val spanW = (endCol - startCol).coerceIn(minW, cCount)
            val spanH = (endRow - startRow).coerceIn(minH, rCount)
            startCol = startCol.coerceIn(0, cCount - spanW)
            startRow = startRow.coerceIn(0, rCount - spanH)

            val canResize = GridMath.resolvePlacementWithPush(
                allItems = latestItems,
                movingItem = item,
                targetPage = pageIndex,
                targetCol = startCol,
                targetRow = startRow,
                targetColSpan = spanW,
                targetRowSpan = spanH,
                gridCols = cCount,
                gridRows = rCount
            ) != null

            return SnapPreview(startCol, startRow, spanW, spanH, isFolderMerge = false, isValid = canResize)
        }

        // Fixed-coordinate Parent DragLayer keyed ONLY on pageIndex (NEVER cancels mid-drag!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(pageIndex) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downPos = down.position
                        val editMode = latestEditMode
                        val cw = latestCellW
                        val ch = latestCellH
                        val gw = latestGridW
                        val gh = latestGridH

                        // === 1. ACTIVE RESIZE OR EDIT MODE: CORNER RESIZE HIT ===
                        if (editMode || latestSelectedId != null) {
                            val cornerHit = findCornerHit(downPos)
                            if (cornerHit != null) {
                                val (item, corner) = cornerHit
                                down.consume()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnSelectItem(item.id)
                                latestOnDragStateChanged(true, false)

                                val baseLeft = item.col * cw
                                val baseTop = item.row * ch
                                val baseRight = (item.col + item.colSpan) * cw
                                val baseBottom = (item.row + item.rowSpan) * ch
                                val minW = (if (item is HomeItem.BuiltInWidget) item.widgetType.minColSpan else 1) * cw * 0.85f
                                val minH = (if (item is HomeItem.BuiltInWidget) item.widgetType.minRowSpan else 1) * ch * 0.85f

                                var liveLeft = baseLeft
                                var liveTop = baseTop
                                var liveRight = baseRight
                                var liveBottom = baseBottom
                                var lastPreview = computeResizeSnap(item, liveLeft, liveTop, liveRight, liveBottom)

                                activeTransform = ActiveTransform(
                                    itemId = item.id,
                                    leftPx = liveLeft,
                                    topPx = liveTop,
                                    widthPx = liveRight - liveLeft,
                                    heightPx = liveBottom - liveTop,
                                    isDragMove = false,
                                    activeCorner = corner
                                )
                                snapPreview = lastPreview

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        change.consume()
                                        if (change.changedToUpIgnoreConsumed()) break

                                        val px = change.position.x
                                        val py = change.position.y

                                        when (corner) {
                                            ResizeCorner.TOP_LEFT -> {
                                                liveLeft = px.coerceIn(0f, baseRight - minW)
                                                liveTop = py.coerceIn(0f, baseBottom - minH)
                                            }
                                            ResizeCorner.TOP_RIGHT -> {
                                                liveRight = px.coerceIn(baseLeft + minW, gw)
                                                liveTop = py.coerceIn(0f, baseBottom - minH)
                                            }
                                            ResizeCorner.BOTTOM_LEFT -> {
                                                liveLeft = px.coerceIn(0f, baseRight - minW)
                                                liveBottom = py.coerceIn(baseTop + minH, gh)
                                            }
                                            ResizeCorner.BOTTOM_RIGHT -> {
                                                liveRight = px.coerceIn(baseLeft + minW, gw)
                                                liveBottom = py.coerceIn(baseTop + minH, gh)
                                            }
                                        }

                                        // Continuous 1:1 pixel stretch right to finger (snaps ONLY on release!)
                                        activeTransform = ActiveTransform(
                                            itemId = item.id,
                                            leftPx = liveLeft,
                                            topPx = liveTop,
                                            widthPx = liveRight - liveLeft,
                                            heightPx = liveBottom - liveTop,
                                            isDragMove = false,
                                            activeCorner = corner
                                        )

                                        val nextPreview = computeResizeSnap(item, liveLeft, liveTop, liveRight, liveBottom)
                                        if (nextPreview != lastPreview) {
                                            lastPreview = nextPreview
                                            snapPreview = nextPreview
                                        }
                                    }

                                    if (lastPreview.isValid) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnResizeItem(item.id, lastPreview.col, lastPreview.row, lastPreview.colSpan, lastPreview.rowSpan)
                                    }
                                } finally {
                                    activeTransform = null
                                    snapPreview = null
                                    latestOnDragStateChanged(false, false)
                                }
                                return@awaitEachGesture
                            }
                        }

                        // === 2. FIND ITEM UNDER FINGER ===
                        val hitItem = findItemHit(downPos)

                        // === 3. EMPTY SPACE GESTURE (Tap exits resize, Long-press opens Home Menu) ===
                        if (hitItem == null) {
                            var lifted = false
                            var moved = false
                            val heldLong = withTimeoutOrNull(320L) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.changedToUpIgnoreConsumed()) {
                                        lifted = true
                                        break
                                    }
                                    if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > touchSlop) {
                                        moved = true
                                        break
                                    }
                                }
                                false
                            } == null

                            if (lifted && (editMode || latestSelectedId != null)) {
                                latestOnSelectItem(null)
                            } else if (heldLong && !lifted && !moved) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnSelectItem(null)
                                latestOnEmptySpaceLongPress()
                            }
                            return@awaitEachGesture
                        }

                        // === 4. DIRECT LONG-PRESS DRAG FOR ANY ITEM (App, Folder, or Widget) ===
                        if (editMode) {
                            // Consume immediately so zero widget clicks fire in Edit Mode!
                            down.consume()
                        }

                        val holdMs = if (editMode) 110L else 250L
                        var lifted = false
                        var movedBeforeHold = false
                        var curPos = downPos

                        val holdExpired = withTimeoutOrNull(holdMs) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (editMode) change.consume()
                                curPos = change.position
                                if (change.changedToUpIgnoreConsumed()) {
                                    lifted = true
                                    break
                                }
                                if (hypot(curPos.x - downPos.x, curPos.y - downPos.y) > touchSlop) {
                                    movedBeforeHold = true
                                    break
                                }
                            }
                            false
                        } == null

                        // Short tap before hold timeout
                        if (lifted) {
                            if (editMode) {
                                latestOnSelectItem(if (latestSelectedId == hitItem.id) null else hitItem.id)
                            } else {
                                if (latestSelectedId != null && latestSelectedId != hitItem.id) {
                                    latestOnSelectItem(null)
                                }
                                when (hitItem) {
                                    is HomeItem.App -> latestOnLaunchPackage(hitItem.packageName)
                                    is HomeItem.Folder -> latestOnFolderClick(hitItem)
                                    else -> {}
                                }
                            }
                            return@awaitEachGesture
                        }

                        // Fast swipe yields cleanly to HorizontalPager / App Drawer!
                        if (movedBeforeHold && !editMode) {
                            return@awaitEachGesture
                        }

                        // === DIRECT LIFT ONTO FINGER (Fixed-coordinate 1:1 tracking!) ===
                        if (holdExpired || (editMode && movedBeforeHold)) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!editMode && latestSelectedId != hitItem.id) {
                                latestOnSelectItem(null)
                            }
                            latestOnDragStateChanged(true, false)

                            val startLeft = hitItem.col * cw
                            val startTop = hitItem.row * ch
                            val itemW = hitItem.colSpan * cw
                            val itemH = hitItem.rowSpan * ch
                            val grabOffsetX = downPos.x - startLeft
                            val grabOffsetY = downPos.y - startTop

                            var liveLeft = curPos.x - grabOffsetX
                            var liveTop = curPos.y - grabOffsetY
                            var overRemove = false
                            var lastPreview = computeMoveSnap(hitItem, liveLeft, liveTop)
                            var edgeDir = 0
                            var edgeEnterMs = 0L
                            var flippedPage = false

                            activeTransform = ActiveTransform(
                                itemId = hitItem.id,
                                leftPx = liveLeft,
                                topPx = liveTop,
                                widthPx = itemW,
                                heightPx = itemH,
                                isDragMove = true
                            )
                            snapPreview = lastPreview

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    change.consume()
                                    curPos = change.position
                                    if (change.changedToUpIgnoreConsumed()) break

                                    liveLeft = curPos.x - grabOffsetX
                                    liveTop = curPos.y - grabOffsetY

                                    activeTransform = ActiveTransform(
                                        itemId = hitItem.id,
                                        leftPx = liveLeft,
                                        topPx = liveTop,
                                        widthPx = itemW,
                                        heightPx = itemH,
                                        isDragMove = true
                                    )

                                    val nowOverRemove = curPos.y < 14f || liveTop < -ch * 0.35f
                                    if (nowOverRemove != overRemove) {
                                        overRemove = nowOverRemove
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnDragStateChanged(true, overRemove)
                                    }

                                    if (overRemove) {
                                        snapPreview = null
                                        edgeDir = 0
                                        edgeEnterMs = 0L
                                        edgeHoldDir = 0
                                    } else {
                                        // Cross-page edge-hold detection (left/right edge of grid)
                                        val curEdge = when {
                                            curPos.x <= edgeZonePx && pageIndex > 0 -> -1
                                            curPos.x >= gw - edgeZonePx && (pageIndex < latestPageCount - 1 || latestPageCount < 10) -> 1
                                            else -> 0
                                        }
                                        if (curEdge != 0) {
                                            val nowMs = System.currentTimeMillis()
                                            if (curEdge != edgeDir) {
                                                edgeDir = curEdge
                                                edgeEnterMs = nowMs
                                                edgeHoldDir = curEdge
                                            } else if (nowMs - edgeEnterMs >= 420L) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                flippedPage = true
                                                latestOnEdgePageFlip(hitItem.id, curEdge)
                                                break
                                            }
                                        } else if (edgeDir != 0) {
                                            edgeDir = 0
                                            edgeEnterMs = 0L
                                            edgeHoldDir = 0
                                        }

                                        val nextPreview = computeMoveSnap(hitItem, liveLeft, liveTop)
                                        if (nextPreview != lastPreview) {
                                            lastPreview = nextPreview
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        snapPreview = nextPreview
                                    }
                                }

                                if (!flippedPage) {
                                    val totalDist = hypot(curPos.x - downPos.x, curPos.y - downPos.y)
                                    if (overRemove) {
                                        latestOnSelectItem(null)
                                        latestOnRemoveItem(hitItem)
                                    } else if (totalDist >= dragThresholdPx) {
                                        if (lastPreview.isValid) {
                                            latestOnMoveOrMerge(
                                                hitItem.id,
                                                lastPreview.col,
                                                lastPreview.row,
                                                lastPreview.isFolderMerge
                                            )
                                        }
                                    } else if (!editMode) {
                                        popupItem = hitItem
                                        latestOnItemHoldWithoutDrag(hitItem)
                                    }
                                }
                            } finally {
                                activeTransform = null
                                snapPreview = null
                                edgeHoldDir = 0
                                latestOnDragStateChanged(false, false)
                            }
                        }
                    }
                }
        ) {
            // 1. Background dot grid, magnetic snap highlight, & edge page-flip indicator
            if (isEditMode || snapPreview != null || edgeHoldDir != 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            drawCircle(
                                color = colors.onSurface.copy(alpha = if (snapPreview != null) 0.28f else 0.18f),
                                radius = 2.dp.toPx(),
                                center = Offset(c * cellW, r * cellH)
                            )
                        }
                    }

                    if (edgeHoldDir == -1) {
                        drawRoundRect(
                            color = NothingPalette.Red.copy(alpha = 0.55f),
                            topLeft = Offset(0f, size.height * 0.15f),
                            size = Size(6.dp.toPx(), size.height * 0.70f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    } else if (edgeHoldDir == 1) {
                        drawRoundRect(
                            color = NothingPalette.Red.copy(alpha = 0.55f),
                            topLeft = Offset(size.width - 6.dp.toPx(), size.height * 0.15f),
                            size = Size(6.dp.toPx(), size.height * 0.70f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val preview = snapPreview
                    if (preview != null) {
                        val pad = 5.dp.toPx()
                        val left = preview.col * cellW + pad
                        val top = preview.row * cellH + pad
                        val w = (preview.colSpan * cellW - pad * 2).coerceAtLeast(8f)
                        val h = (preview.rowSpan * cellH - pad * 2).coerceAtLeast(8f)

                        if (preview.isFolderMerge) {
                            val radius = minOf(w, h) * 0.46f
                            val center = Offset(left + w / 2f, top + h / 2f)
                            drawCircle(NothingPalette.Red.copy(alpha = 0.24f), radius, center)
                            drawCircle(NothingPalette.Red, radius, center, style = Stroke(width = 2.5.dp.toPx()))
                        } else {
                            val corner = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                            val fill = if (preview.isValid) colors.onSurface.copy(alpha = 0.14f) else NothingPalette.Red.copy(alpha = 0.20f)
                            val stroke = if (preview.isValid) NothingPalette.Red.copy(alpha = 0.9f) else colors.onSurface.copy(alpha = 0.45f)
                            drawRoundRect(fill, Offset(left, top), Size(w, h), corner)
                            drawRoundRect(
                                stroke,
                                Offset(left, top),
                                Size(w, h),
                                corner,
                                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                            )
                        }
                    }
                }
            }

            val widgetDensity = remember(density, settings.widgetTextScale) {
                Density(
                    density = density.density,
                    fontScale = (density.fontScale * settings.widgetTextScale).coerceIn(0.75f, 1.85f)
                )
            }

            // 2. Render every item with race-free snap()/spring() bounds!
            items.forEach { item ->
                key(item.id) {
                    val transform = activeTransform?.takeIf { it.itemId == item.id }
                    val isTransforming = transform != null
                    val isDraggingThis = transform?.isDragMove == true
                    val isResizingThis = transform != null && !transform.isDragMove

                    val desiredLeft = transform?.leftPx ?: (item.col * cellW)
                    val desiredTop = transform?.topPx ?: (item.row * cellH)
                    val desiredW = transform?.widthPx ?: (item.colSpan * cellW)
                    val desiredH = transform?.heightPx ?: (item.rowSpan * cellH)

                    val animSpec = if (isTransforming) snap<Float>() else spring(dampingRatio = 0.78f, stiffness = 420f)
                    val renderLeft by animateFloatAsState(desiredLeft, animSpec, label = "left")
                    val renderTop by animateFloatAsState(desiredTop, animSpec, label = "top")
                    val renderW by animateFloatAsState(desiredW, animSpec, label = "width")
                    val renderH by animateFloatAsState(desiredH, animSpec, label = "height")

                    val liftScale by animateFloatAsState(
                        targetValue = if (isDraggingThis) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                        label = "scale"
                    )
                    val appearScale = remember(item.id) { androidx.compose.animation.core.Animatable(0.86f) }
                    LaunchedEffect(item.id) {
                        appearScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 440f))
                    }

                    val isResizable = item !is HomeItem.App
                    val isSelected = selectedItemId == item.id
                    val showCorners = isResizable && (isSelected || isEditMode) && !isDraggingThis

                    val currentWDp = with(density) { renderW.coerceAtLeast(cellW * 0.55f).toDp() }
                    val currentHDp = with(density) { renderH.coerceAtLeast(cellH * 0.55f).toDp() }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset(renderLeft.roundToInt(), renderTop.roundToInt()) }
                            .width(currentWDp)
                            .height(currentHDp)
                            .zIndex(if (isTransforming) 40f else if (isSelected) 20f else 1f)
                            .scale(liftScale * appearScale.value)
                            .padding(5.dp)
                    ) {
                        when (item) {
                            is HomeItem.App -> {
                                val app = appsByPackage[item.packageName]
                                if (app != null) {
                                    NothingAppIcon(
                                        app = app,
                                        monochrome = settings.monochromeIcons,
                                        iconStyleMode = settings.iconStyleMode,
                                        circleShape = settings.circleIcons,
                                        showLabel = settings.showLabels,
                                        iconSize = balancedIconDp,
                                        interactive = false
                                    )
                                }
                            }

                            is HomeItem.Folder -> {
                                NothingFolderTile(
                                    folder = item,
                                    appsByPackage = appsByPackage,
                                    settings = settings,
                                    iconSize = balancedIconDp,
                                    interactive = false
                                )
                            }

                            is HomeItem.BuiltInWidget -> {
                                CompositionLocalProvider(LocalDensity provides widgetDensity) {
                                    RenderBuiltInWidget(
                                        type = item.widgetType,
                                        settings = settings,
                                        widgetId = item.id,
                                        onEditQuickNote = { if (!isEditMode && !isTransforming && !isSelected) onEditQuickNote() },
                                        onToggleChecklist = { idx -> if (!isEditMode && !isTransforming && !isSelected) onToggleChecklist(idx) },
                                        onSetWaterCups = { cups -> if (!isEditMode && !isTransforming && !isSelected) onSetWaterCups(cups) },
                                        onToggleHabitDay = { day -> if (!isEditMode && !isTransforming && !isSelected) onToggleHabitDay(day) },
                                        onSetMoodIndex = { idx -> if (!isEditMode && !isTransforming && !isSelected) onSetMoodIndex(idx) },
                                        onOpenWeather = { if (!isEditMode && !isTransforming && !isSelected) onOpenWeather() },
                                        onOpenEssential = { if (!isEditMode && !isTransforming && !isSelected) onOpenEssential() },
                                        onOpenSettings = { if (!isEditMode && !isTransforming && !isSelected) onOpenSettings() },
                                        onOpenGlyphEditor = { if (!isEditMode && !isTransforming && !isSelected) onOpenGlyphEditor() },
                                        onGlyphWidgetTap = { wId, d -> if (!isEditMode && !isTransforming && !isSelected) onGlyphWidgetTap(wId, d) },
                                        onExpandWidget = { wType, wId -> if (!isEditMode && !isTransforming && !isSelected) onExpandWidget(wType, wId) }
                                    )
                                }
                            }

                            is HomeItem.ExternalWidget -> {
                                ExternalWidgetCard(
                                    appWidgetId = item.appWidgetId,
                                    appWidgetHost = appWidgetHost,
                                    widthDp = (currentWDp - 10.dp).coerceAtLeast(48.dp),
                                    heightDp = (currentHDp - 10.dp).coerceAtLeast(48.dp),
                                    blockTouches = isEditMode || isTransforming || (isSelected && isResizable)
                                )
                            }
                        }

                        if (showCorners || isResizingThis) {
                            HighlightedCornerFrame(
                                isFocused = isSelected || isResizingThis,
                                activeCorner = transform?.activeCorner
                            )
                        }
                    }
                }
            }

            // 3. Compact Floating Popup Menu right above the held item (when released without dragging < 8.dp)
            val activePopup = popupItem?.let { p -> latestItems.firstOrNull { it.id == p.id } ?: p }
            if (activePopup != null && activeTransform == null) {
                val popupW = 196.dp
                val popupWPx = with(density) { popupW.toPx() }
                val marginPx = with(density) { 8.dp.toPx() }
                val estPopupHPx = with(density) { 148.dp.toPx() }

                val itemCenterX = (activePopup.col + activePopup.colSpan * 0.5f) * cellW
                val popupX = (itemCenterX - popupWPx / 2f)
                    .coerceIn(marginPx, (gridWidthPx - popupWPx - marginPx).coerceAtLeast(marginPx))

                val aboveTop = activePopup.row * cellH - estPopupHPx - marginPx
                val belowTop = (activePopup.row + activePopup.rowSpan) * cellH + marginPx
                val popupY = (if (aboveTop >= marginPx) aboveTop else belowTop)
                    .coerceIn(marginPx, (gridHeightPx - estPopupHPx - marginPx).coerceAtLeast(marginPx))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(59f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { popupItem = null }
                )

                val itemTitle = when (activePopup) {
                    is HomeItem.App -> appsByPackage[activePopup.packageName]?.label ?: activePopup.packageName
                    is HomeItem.Folder -> activePopup.title.ifBlank { "Folder" }
                    is HomeItem.BuiltInWidget -> activePopup.widgetType.title
                    is HomeItem.ExternalWidget -> "Widget"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .offset { IntOffset(popupX.roundToInt(), popupY.roundToInt()) }
                        .width(popupW)
                        .zIndex(60f)
                        .border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = itemTitle,
                            color = colors.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingDotFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = colors.hairline)
                        when (activePopup) {
                            is HomeItem.App -> {
                                if (!AppRepository.isBuiltIn(activePopup.packageName)) {
                                    Text(
                                        text = "App info",
                                        color = colors.onSurface,
                                        fontSize = 13.sp,
                                        fontFamily = NothingSansFont,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                popupItem = null
                                                SafeIntents.openAppInfo(context, activePopup.packageName)
                                            }
                                            .padding(vertical = 8.dp)
                                    )
                                    HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                                }
                            }
                            is HomeItem.Folder -> {
                                Text(
                                    text = "Rename",
                                    color = colors.onSurface,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            popupItem = null
                                            latestOnFolderClick(activePopup)
                                        }
                                        .padding(vertical = 8.dp)
                                )
                                HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                                Text(
                                    text = "Resize",
                                    color = colors.onSurface,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            popupItem = null
                                            latestOnSelectItem(activePopup.id)
                                        }
                                        .padding(vertical = 8.dp)
                                )
                                HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                            }
                            is HomeItem.BuiltInWidget, is HomeItem.ExternalWidget -> {
                                if (activePopup is HomeItem.BuiltInWidget && activePopup.widgetType == BuiltInWidgetType.GLYPH_MATRIX) {
                                    val curWidgetGlyphId = settings.designForWidget(activePopup.id).id
                                    Text(
                                        text = "Select Glyph",
                                        color = colors.muted,
                                        fontSize = 11.sp,
                                        fontFamily = NothingSansFont,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(bottom = 6.dp)
                                    ) {
                                        settings.glyphDesigns.forEach { g ->
                                            val sel = g.id == curWidgetGlyphId
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (sel) colors.onSurface else colors.surfaceElevated)
                                                    .clickable {
                                                        onSetWidgetGlyph(activePopup.id, g.id)
                                                        popupItem = null
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = g.name,
                                                    color = if (sel) colors.background else colors.onSurface,
                                                    fontSize = 11.sp,
                                                    fontFamily = NothingSansFont,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                                    Text(
                                        text = "Edit Glyph",
                                        color = colors.onSurface,
                                        fontSize = 13.sp,
                                        fontFamily = NothingSansFont,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                popupItem = null
                                                onOpenGlyphEditor()
                                            }
                                            .padding(vertical = 8.dp)
                                    )
                                    HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                                }
                                Text(
                                    text = "Resize",
                                    color = colors.onSurface,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            popupItem = null
                                            latestOnSelectItem(activePopup.id)
                                        }
                                        .padding(vertical = 8.dp)
                                )
                                HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
                            }
                        }
                        Text(
                            text = "Remove",
                            color = colors.red,
                            fontSize = 13.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    popupItem = null
                                    latestOnSelectItem(null)
                                    latestOnRemoveItem(activePopup)
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedCornerFrame(
    isFocused: Boolean,
    activeCorner: ResizeCorner?
) {
    val colors = NothingTheme.colors
    val borderColor = if (isFocused) colors.red else colors.onSurface.copy(alpha = 0.44f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(if (isFocused) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = if (isFocused) 3.8.dp.toPx() else 2.6.dp.toPx()
            val len = if (isFocused) 18.dp.toPx() else 12.dp.toPx()
            val inset = 2.dp.toPx()

            fun drawBracket(x: Float, y: Float, dx: Float, dy: Float, active: Boolean) {
                val color = if (active) colors.red else colors.onSurface
                drawLine(color, Offset(x, y), Offset(x + dx * len, y), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(x, y), Offset(x, y + dy * len), strokeWidth = stroke, cap = StrokeCap.Round)
            }

            drawBracket(inset, inset, 1f, 1f, activeCorner == ResizeCorner.TOP_LEFT)
            drawBracket(size.width - inset, inset, -1f, 1f, activeCorner == ResizeCorner.TOP_RIGHT)
            drawBracket(inset, size.height - inset, 1f, -1f, activeCorner == ResizeCorner.BOTTOM_LEFT)
            drawBracket(size.width - inset, size.height - inset, -1f, -1f, activeCorner == ResizeCorner.BOTTOM_RIGHT)
        }

        listOf(
            Alignment.TopStart to ResizeCorner.TOP_LEFT,
            Alignment.TopEnd to ResizeCorner.TOP_RIGHT,
            Alignment.BottomStart to ResizeCorner.BOTTOM_LEFT,
            Alignment.BottomEnd to ResizeCorner.BOTTOM_RIGHT
        ).forEach { (align, corner) ->
            val isThisActive = activeCorner == corner
            val dotSize = when {
                isThisActive -> 20.dp
                isFocused -> 15.dp
                else -> 11.dp
            }
            Box(
                modifier = Modifier
                    .align(align)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(if (isFocused || isThisActive) colors.red else colors.surfaceElevated)
                    .border(2.dp, colors.onSurface, CircleShape)
            )
        }
    }
}
