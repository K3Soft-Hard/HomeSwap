package org.homeswap.pixel.ui.home

import android.app.Activity
import android.content.pm.ShortcutInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.homeswap.pixel.data.AccentPreset
import org.homeswap.pixel.data.AppEntry
import org.homeswap.pixel.data.AppHomeItem
import org.homeswap.pixel.data.AppRepository
import org.homeswap.pixel.data.AppWidgetHomeItem
import org.homeswap.pixel.data.BuiltInWidgetHomeItem
import org.homeswap.pixel.data.FolderHomeItem
import org.homeswap.pixel.data.HomeItem
import org.homeswap.pixel.data.LauncherPreferences
import org.homeswap.pixel.data.LauncherSettings
import org.homeswap.pixel.data.LocalWidgetHomeItem
import org.homeswap.pixel.data.LocalWidgetSpec
import org.homeswap.pixel.data.QuickSettingsCorner
import org.homeswap.pixel.data.QuickSettingsTriggerMode
import org.homeswap.pixel.ui.components.AppIconTile
import org.homeswap.pixel.ui.icons.PixelIcons
import org.homeswap.pixel.ui.theme.highContrastTintFilter
import org.homeswap.pixel.ui.theme.isEffectiveDarkTheme
import org.homeswap.pixel.ui.theme.pixelMenuColors
import org.homeswap.pixel.ui.widgets.BuiltInWidgetView
import org.homeswap.pixel.ui.widgets.LocalWidgetCreatorDialog
import org.homeswap.pixel.ui.widgets.LocalWidgetView
import org.homeswap.pixel.util.InstalledWidgetOption
import org.homeswap.pixel.util.LauncherWidgetHost
import org.homeswap.pixel.util.SafeIntents
import org.homeswap.pixel.util.WallpaperHelper
import org.homeswap.pixel.util.WidgetHostLongPressContainer

private enum class ResizeCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, TOP, BOTTOM, LEFT, RIGHT }

private data class ActiveTransform(
    val itemId: String,
    val isDragMove: Boolean,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
)

private data class SnapPreview(
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val isFolderMerge: Boolean,
    val mergeTargetId: String?,
)

private sealed interface PinnedMenuTarget {
    val isBottomHalf: Boolean
    val anchorXFraction: Float

    data class GridApp(
        val item: AppHomeItem,
        val app: AppEntry,
        override val isBottomHalf: Boolean,
        override val anchorXFraction: Float,
    ) : PinnedMenuTarget

    data class DockApp(
        val app: AppEntry,
        override val isBottomHalf: Boolean = true,
        override val anchorXFraction: Float = 0.5f,
    ) : PinnedMenuTarget
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    allApps: List<AppEntry>,
    settings: LauncherSettings,
    localSpecs: Map<String, LocalWidgetSpec>,
    launcherWidgetHost: LauncherWidgetHost,
    isEditMode: Boolean,
    onSetEditMode: (Boolean) -> Unit,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    onSwipeProgressDelta: (Float) -> Unit,
    onSwipeEnd: (velocityY: Float) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onQuickSettingsDragDelta: (Float) -> Unit,
    onQuickSettingsDragEnd: (Float) -> Unit,
    onSetCustomWallpaper: (String?) -> Unit,
    onSetDockGoogleWidgetId: (Int) -> Unit,
    onSaveCurrentWeatherLocation: (Double, Double) -> Unit,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onToggleThemedIcons: (Boolean) -> Unit,
    onSetAtAGlanceChoice: (useGoogle: Boolean) -> Unit,
    onAddAppWidget: (appWidgetId: Int, label: String, pkg: String, colSpan: Int, rowSpan: Int, page: Int) -> Unit,
    onAddBuiltInWidget: (widgetId: String, colSpan: Int, rowSpan: Int, page: Int) -> Unit,
    onAddLocalWidget: (LocalWidgetSpec, page: Int) -> Unit,
    onUpdateLocalWidget: (itemId: String, spec: LocalWidgetSpec) -> Unit,
    onAdjustHabit: (specId: String, delta: Int) -> Unit,
    onCommitTransform: (
        itemId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        targetColSpan: Int,
        targetRowSpan: Int,
        mergeTargetId: String?,
    ) -> Unit,
    onRemoveAppFromFolder: (folderId: String, appKey: String) -> Unit,
    onRenameFolder: (folderId: String, newTitle: String) -> Unit,
    onRemoveItem: (itemId: String) -> Unit,
    onPinHome: (AppEntry, page: Int) -> Unit,
    onReplaceHomeItem: (itemId: String, newKey: String) -> Unit,
    onUnpinDock: (AppEntry) -> Unit,
    onReplaceDock: (oldKey: String, newKey: String) -> Unit,
    onRecordAppLaunch: (appKey: String) -> Unit,
    onAddHomePage: () -> Int,
    onRemoveHomePage: (pageIndex: Int) -> Unit,
    onSetDefaultHomePage: (pageIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val weatherPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val loc = org.homeswap.pixel.ui.weather.getCoarseLocationSafely(context)
            if (loc != null) {
                onSaveCurrentWeatherLocation(loc.latitude, loc.longitude)
            }
        }
        onOpenWeather()
    }

    val handleOpenWeatherWithGps: () -> Unit = {
        if (settings.savedWeatherLocations.isEmpty()) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                weatherPermissionLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            } else {
                val loc = org.homeswap.pixel.ui.weather.getCoarseLocationSafely(context)
                if (loc != null) {
                    onSaveCurrentWeatherLocation(loc.latitude, loc.longitude)
                }
                onOpenWeather()
            }
        } else {
            onOpenWeather()
        }
    }

    DisposableEffect(launcherWidgetHost) {
        launcherWidgetHost.startListening()
        onDispose { launcherWidgetHost.stopListening() }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = WallpaperHelper.saveCustomWallpaperAsync(context, uri)
                if (savedPath != null) onSetCustomWallpaper(savedPath)
            }
        }
    }

    var pendingBindWidget by remember { mutableStateOf<Pair<Int, InstalledWidgetOption>?>(null) }
    var pendingBindPage by remember { mutableIntStateOf(0) }
    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = pendingBindWidget
        pendingBindWidget = null
        if (pending != null) {
            val (widgetId, option) = pending
            if (result.resultCode == Activity.RESULT_OK) {
                onAddAppWidget(widgetId, option.label, option.packageName, option.defaultColSpan, option.defaultRowSpan, pendingBindPage)
            } else {
                launcherWidgetHost.deleteId(widgetId)
            }
        }
    }

    var pendingDockWidgetId by remember { mutableIntStateOf(-1) }
    val dockWidgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val allocatedId = pendingDockWidgetId
        pendingDockWidgetId = -1
        if (allocatedId > 0) {
            if (result.resultCode == Activity.RESULT_OK) {
                onSetDockGoogleWidgetId(allocatedId)
            } else {
                launcherWidgetHost.deleteId(allocatedId)
            }
        }
    }

    val appsByKey = remember(allApps) { allApps.associateBy { it.key } }
    val pinnedDock = remember(settings.pinnedDockApps, appsByKey) {
        settings.pinnedDockApps.mapNotNull { appsByKey[it] }.take(5)
    }

    var menuTarget by remember { mutableStateOf<PinnedMenuTarget?>(null) }
    var widgetMenuTarget by remember { mutableStateOf<HomeItem?>(null) }
    var replaceTarget by remember { mutableStateOf<PinnedMenuTarget?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var showHomeOptionsSheet by remember { mutableStateOf(false) }
    var showWallpaperStyleSheet by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var showWidgetSheet by remember { mutableStateOf(false) }
    var editingLocalWidget by remember { mutableStateOf<Pair<String, LocalWidgetSpec>?>(null) }

    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var activeTransform by remember { mutableStateOf<ActiveTransform?>(null) }
    var snapPreview by remember { mutableStateOf<SnapPreview?>(null) }
    var isHoveringRemove by remember { mutableStateOf(false) }
    var edgeGlowSide by remember { mutableIntStateOf(0) }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            selectedItemId = null
            activeTransform = null
            snapPreview = null
            isHoveringRemove = false
            edgeGlowSide = 0
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val maxItemPage = remember(settings.homeItems) {
        settings.homeItems.maxOfOrNull { it.page } ?: 0
    }
    val pageCount = maxOf(settings.homePageCount, maxItemPage + 1, 1)
    val defaultPage = settings.defaultHomePage.coerceIn(0, pageCount - 1)
    val useLoop = settings.loopHomePages && pageCount > 1 && !isEditMode
    val virtualPageCount = if (useLoop) pageCount * 1000 else pageCount
    val pagerState = rememberPagerState(
        initialPage = if (useLoop) pageCount * 500 + defaultPage else defaultPage,
        pageCount = { virtualPageCount },
    )
    var rememberedRealPage by remember { mutableIntStateOf(defaultPage) }
    val currentRealPage = (pagerState.currentPage % pageCount).coerceIn(0, pageCount - 1)
    LaunchedEffect(pagerState.currentPage, pageCount) {
        rememberedRealPage = (pagerState.currentPage % pageCount).coerceIn(0, pageCount - 1)
    }
    LaunchedEffect(useLoop) {
        val keep = rememberedRealPage.coerceIn(0, pageCount - 1)
        val target = if (useLoop) pageCount * 500 + keep else keep
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(isEditMode, settings.quickSettingsEnabled, settings.quickSettingsSwipeAnywhere) {
                if (isEditMode) return@pointerInput
                var lastDragDelta = 0f
                var draggingQs: Boolean? = null
                detectVerticalDragGestures(
                    onDragStart = {
                        lastDragDelta = 0f
                        draggingQs = null
                    },
                    onVerticalDrag = { _, dragAmount ->
                        lastDragDelta = dragAmount
                        if (draggingQs == null) {
                            draggingQs = dragAmount > 0f &&
                                settings.quickSettingsEnabled &&
                                settings.quickSettingsSwipeAnywhere
                        }
                        if (draggingQs == true) {
                            onQuickSettingsDragDelta(dragAmount)
                        } else {
                            onSwipeProgressDelta(-dragAmount)
                        }
                    },
                    onDragEnd = {
                        if (draggingQs == true) {
                            onQuickSettingsDragEnd(lastDragDelta)
                        } else {
                            onSwipeEnd(lastDragDelta)
                        }
                        draggingQs = null
                    },
                    onDragCancel = {
                        if (draggingQs == true) {
                            onQuickSettingsDragEnd(0f)
                        } else {
                            onSwipeEnd(0f)
                        }
                        draggingQs = null
                    },
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val homeMaxWidth = maxWidth
        val isTablet = homeMaxWidth >= 600.dp
        val effectiveColumns = settings.gridColumns.coerceIn(4, 9)
        val effectiveRows = settings.gridRows.coerceIn(4, 8)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isTablet) 780.dp else 560.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = if (isTablet) 24.dp else 12.dp),
        ) {
            // Fixed-height 48dp top bar in Edit Mode so grid cellH never shifts
            if (isEditMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { showAddAppDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(PixelIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("App")
                            }
                            TextButton(
                                onClick = { showWidgetSheet = true },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(PixelIcons.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Widget")
                            }
                            TextButton(
                                onClick = { showWallpaperStyleSheet = true },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(PixelIcons.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Wall")
                            }
                        }
                        FilledTonalButton(
                            onClick = { onSetEditMode(false) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Icon(PixelIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Done")
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(10.dp))
            }

            if (settings.showAtAGlance) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 4.dp),
                ) {
                    BuiltInWidgetView(
                        widgetId = LauncherPreferences.WIDGET_AT_A_GLANCE,
                        settings = settings,
                        nowMs = nowMs,
                        isEditMode = isEditMode,
                        onOpenWeather = handleOpenWeatherWithGps,
                        onOpenDrawer = onOpenDrawer,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            // Paged 2D Home Grid (up to 9x8)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isEditMode && activeTransform == null,
                    modifier = Modifier.fillMaxSize(),
                ) { rawPage ->
                    val pageIndex = if (useLoop) rawPage % pageCount else rawPage
                    HomeGridPage(
                        pageIndex = pageIndex,
                        currentPagerPage = currentRealPage,
                        cols = effectiveColumns,
                        rows = effectiveRows,
                        items = settings.homeItems.filter { it.page == pageIndex },
                        appsByKey = appsByKey,
                        settings = settings,
                        launcherWidgetHost = launcherWidgetHost,
                        isEditMode = isEditMode,
                        isTablet = isTablet,
                        nowMs = nowMs,
                        selectedItemId = selectedItemId,
                        activeTransform = activeTransform,
                        snapPreview = snapPreview,
                        onSelectItem = { selectedItemId = it },
                        onTransformUpdate = { transform, preview, hoveringRemove, edgeSide ->
                            activeTransform = transform
                            snapPreview = preview
                            isHoveringRemove = hoveringRemove
                            edgeGlowSide = edgeSide
                        },
                        onTransformEnd = { item, finalPreview, hoveringRemove ->
                            if (hoveringRemove) {
                                onRemoveItem(item.id)
                            } else if (finalPreview != null) {
                                onCommitTransform(
                                    item.id,
                                    currentRealPage,
                                    finalPreview.col,
                                    finalPreview.row,
                                    finalPreview.colSpan,
                                    finalPreview.rowSpan,
                                    finalPreview.mergeTargetId,
                                )
                            }
                            activeTransform = null
                            snapPreview = null
                            isHoveringRemove = false
                            edgeGlowSide = 0
                        },
                        onAppClick = { app ->
                            when {
                                app.isBuiltInSettings -> onOpenSettings()
                                app.isBuiltInWeather -> handleOpenWeatherWithGps()
                                app.isBuiltInSongSearch -> SafeIntents.openSongSearch(context)
                                else -> {
                                    onRecordAppLaunch(app.key)
                                    SafeIntents.launchApp(context, app.packageName, app.activityName)
                                }
                            }
                        },
                        onAppLongClick = { appItem, app ->
                            menuTarget = PinnedMenuTarget.GridApp(
                                item = appItem,
                                app = app,
                                isBottomHalf = appItem.row >= effectiveRows / 2,
                                anchorXFraction = (appItem.col + 0.5f) / effectiveColumns,
                            )
                        },
                        onFolderClick = { folder -> openFolderId = folder.id },
                        onWidgetLongClick = { widgetItem ->
                            widgetMenuTarget = widgetItem
                        },
                        onEditTapApp = { appItem, app ->
                            menuTarget = PinnedMenuTarget.GridApp(
                                item = appItem,
                                app = app,
                                isBottomHalf = appItem.row >= effectiveRows / 2,
                                anchorXFraction = (appItem.col + 0.5f) / effectiveColumns,
                            )
                        },
                        onRemoveItem = onRemoveItem,
                        onOpenWeather = handleOpenWeatherWithGps,
                        onOpenDrawer = onOpenDrawer,
                        onOpenSettings = onOpenSettings,
                        localSpecs = localSpecs,
                        onAdjustHabit = onAdjustHabit,
                        onEmptyTap = { if (isEditMode) selectedItemId = null },
                        onEmptyLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showHomeOptionsSheet = true
                        },
                    )
                }

                LaunchedEffect(edgeGlowSide, activeTransform?.itemId) {
                    if (edgeGlowSide != 0 && activeTransform != null) {
                        delay(450L)
                        val targetPage = (pagerState.currentPage + edgeGlowSide).coerceIn(0, virtualPageCount - 1)
                        if (targetPage != pagerState.currentPage) {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                }

                if (edgeGlowSide != 0) {
                    Box(
                        modifier = Modifier
                            .align(if (edgeGlowSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight(0.6f)
                            .width(20.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (edgeGlowSide < 0) {
                                        listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), Color.Transparent)
                                    } else {
                                        listOf(Color.Transparent, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                    },
                                ),
                            ),
                    )
                }
            }

            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isDefaultHome = currentRealPage == defaultPage
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Page ${currentRealPage + 1}/$pageCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            TextButton(
                                onClick = { onSetDefaultHomePage(currentRealPage) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = PixelIcons.Home,
                                    contentDescription = "Set as Home",
                                    tint = if (isDefaultHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isDefaultHome) "Home" else "Set home",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDefaultHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            TextButton(
                                onClick = {
                                    val newPage = onAddHomePage()
                                    scope.launch {
                                        val target = if (useLoop) (pageCount + 1) * 500 + newPage else newPage
                                        pagerState.animateScrollToPage(target)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = PixelIcons.Add,
                                    contentDescription = "Add page",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(2.dp))
                                Text("Page", style = MaterialTheme.typography.labelMedium)
                            }
                            if (pageCount > 1) {
                                TextButton(
                                    onClick = {
                                        val removing = currentRealPage
                                        val nextTarget = (removing - 1).coerceAtLeast(0)
                                        onRemoveHomePage(removing)
                                        scope.launch {
                                            pagerState.scrollToPage(nextTarget)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Close,
                                        contentDescription = "Remove page",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        "Remove",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (pageCount > 1 && settings.showPageIndicator) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pageCount) { idx ->
                        val selected = currentRealPage == idx
                        val isHome = idx == defaultPage
                        if (isHome) {
                            Icon(
                                imageVector = PixelIcons.Home,
                                contentDescription = "Home page",
                                tint = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (selected) 11.dp else 9.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (selected) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) Color.White else Color.White.copy(alpha = 0.4f),
                                    ),
                            )
                        }
                    }
                }
            }

            // Bottom Dock row (pinned apps + optional suggested apps up to 5 total)
            val dockSlotsRemaining = (5 - pinnedDock.size).coerceAtLeast(0)
            val suggestedDock = remember(
                settings.dockSuggestionsEnabled,
                settings.dockSuggestionCount,
                settings.appLaunchCounts,
                pinnedDock,
                allApps,
            ) {
                if (!settings.dockSuggestionsEnabled || dockSlotsRemaining == 0) {
                    emptyList()
                } else {
                    val pinnedKeys = pinnedDock.map { it.key }.toSet()
                    val desiredCount = minOf(dockSlotsRemaining, settings.dockSuggestionCount.coerceIn(1, 5))
                    allApps
                        .asSequence()
                        .filter { !it.isBuiltIn && it.key !in pinnedKeys }
                        .sortedByDescending { settings.appLaunchCounts[it.key] ?: 0 }
                        .take(desiredCount)
                        .toList()
                }
            }
            val dockItems: List<Pair<AppEntry, Boolean>> = remember(pinnedDock, suggestedDock) {
                pinnedDock.map { it to false } + suggestedDock.map { it to true }
            }
            if (dockItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockItems.forEachIndexed { idx, (app, isSuggested) ->
                        Box(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isSuggested) {
                                            Modifier
                                                .padding(horizontal = 2.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                    RoundedCornerShape(18.dp),
                                                )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                AppIconTile(
                                    app = app,
                                    showLabel = false,
                                    themedIcons = settings.themedIcons,
                                    onWallpaper = true,
                                    iconSize = 54.dp,
                                    onClick = {
                                        if (isEditMode && !isSuggested) {
                                            menuTarget = PinnedMenuTarget.DockApp(app, true, (idx + 0.5f) / dockItems.size)
                                        } else {
                                            when {
                                                app.isBuiltInSettings -> onOpenSettings()
                                                app.isBuiltInWeather -> handleOpenWeatherWithGps()
                                                app.isBuiltInSongSearch -> SafeIntents.openSongSearch(context)
                                                else -> {
                                                    onRecordAppLaunch(app.key)
                                                    SafeIntents.launchApp(context, app.packageName, app.activityName)
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        if (!isSuggested) {
                                            menuTarget = PinnedMenuTarget.DockApp(app, true, (idx + 0.5f) / dockItems.size)
                                        }
                                    },
                                )
                            }
                            if (isEditMode && !isSuggested) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 4.dp, top = 2.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .clickable { onUnpinDock(app) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Close,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Pixel-style rounded search bar (System Google Search widget OR Gray Search pill)
            if (settings.showDockSearchBar) {
                val dockGoogleInfo = remember(settings.dockSearchOpensGoogle, settings.dockGoogleWidgetId) {
                    if (settings.dockSearchOpensGoogle && settings.dockGoogleWidgetId > 0) {
                        launcherWidgetHost.getProviderInfo(settings.dockGoogleWidgetId)
                    } else {
                        null
                    }
                }
                if (settings.dockSearchOpensGoogle && dockGoogleInfo != null) {
                    val barW = (minOf(homeMaxWidth, if (isTablet) 780.dp else 560.dp) - if (isTablet) 48.dp else 24.dp).value.toInt().coerceAtLeast(240)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .height(66.dp),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val container = WidgetHostLongPressContainer(ctx).apply {
                                    blockChildTouches = isEditMode
                                    onWidgetLongPress = {
                                        launcherWidgetHost.deleteId(settings.dockGoogleWidgetId)
                                        onSetDockGoogleWidgetId(-1)
                                    }
                                }
                                val hostView = launcherWidgetHost.createHostView(ctx, settings.dockGoogleWidgetId, dockGoogleInfo)
                                if (hostView != null) {
                                    container.addView(
                                        hostView,
                                        android.widget.FrameLayout.LayoutParams(
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                        ),
                                    )
                                }
                                container
                            },
                            update = { container ->
                                container.blockChildTouches = isEditMode
                                for (i in 0 until container.childCount) {
                                    val child = container.getChildAt(i)
                                    if (child is android.appwidget.AppWidgetHostView) {
                                        launcherWidgetHost.updateWidgetSize(child, barW, 66)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    val googleSearchProvider = remember(settings.dockSearchOpensGoogle) {
                        if (settings.dockSearchOpensGoogle) launcherWidgetHost.findGoogleSearchWidgetProvider() else null
                    }
                    val isDarkDock = org.homeswap.pixel.ui.theme.isEffectiveDarkTheme(settings.themeMode)
                    val pillBg = if (isDarkDock) Color(0xFF2D2F33) else Color(0xFFE3E5E9)
                    val pillFg = if (isDarkDock) Color(0xFFE4E6EB) else Color(0xFF202124)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                if (settings.dockSearchOpensGoogle) {
                                    val provider = googleSearchProvider ?: launcherWidgetHost.findGoogleSearchWidgetProvider()
                                    if (provider != null) {
                                        val newId = launcherWidgetHost.allocateId()
                                        if (launcherWidgetHost.tryBind(newId, provider)) {
                                            onSetDockGoogleWidgetId(newId)
                                        } else {
                                            pendingDockWidgetId = newId
                                            dockWidgetBindLauncher.launch(launcherWidgetHost.createBindIntent(newId, provider))
                                        }
                                    } else {
                                        SafeIntents.openGoogleSearch(context) { onOpenDrawer(true) }
                                    }
                                } else {
                                    onOpenDrawer(true)
                                }
                            },
                        shape = RoundedCornerShape(26.dp),
                        color = pillBg.copy(alpha = 0.90f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = PixelIcons.Search,
                                contentDescription = "Search",
                                tint = pillFg.copy(alpha = 0.80f),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = when {
                                    settings.dockSearchOpensGoogle && googleSearchProvider != null -> "Tap to display Google widget"
                                    else -> "Search"
                                },
                                color = pillFg.copy(alpha = 0.80f),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (settings.dockSearchOpensGoogle) {
                                IconButton(
                                    onClick = { SafeIntents.openGoogleVoiceSearch(context) },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Mic,
                                        contentDescription = "Voice search",
                                        tint = pillFg.copy(alpha = 0.80f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating "Drag here to remove" overlay
        AnimatedVisibility(
            visible = activeTransform?.isDragMove == true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp)
                .zIndex(20f),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isHoveringRemove) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = PixelIcons.Close,
                        contentDescription = null,
                        tint = if (isHoveringRemove) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isHoveringRemove) "Release to remove" else "Drag here to remove",
                        color = if (isHoveringRemove) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        // Hidden Quick Settings trigger box
        if (settings.quickSettingsEnabled && !isEditMode) {
            val boxW = settings.quickSettingsBoxSizeDp.dp
            val boxH = (settings.quickSettingsBoxSizeDp * 0.78f).dp
            val cornerAlignment = if (settings.quickSettingsCorner == QuickSettingsCorner.TOP_RIGHT) {
                Alignment.TopEnd
            } else {
                Alignment.TopStart
            }
            val triggerModifier = if (settings.quickSettingsTriggerMode == QuickSettingsTriggerMode.TAP) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenQuickSettings,
                )
            } else {
                Modifier.pointerInput(Unit) {
                    var lastDelta = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            lastDelta = dragAmount
                            onQuickSettingsDragDelta(dragAmount)
                        },
                        onDragEnd = { onQuickSettingsDragEnd(lastDelta) },
                        onDragCancel = { onQuickSettingsDragEnd(0f) },
                    )
                }
            }
            val maxOffsetX = (maxWidth - boxW).coerceAtLeast(0.dp)
            val maxOffsetY = (maxHeight * 0.55f).coerceAtLeast(0.dp)
            val offsetX = if (settings.quickSettingsCorner == QuickSettingsCorner.TOP_RIGHT) {
                -(maxOffsetX * settings.quickSettingsBoxOffsetX)
            } else {
                maxOffsetX * settings.quickSettingsBoxOffsetX
            }
            val offsetY = maxOffsetY * settings.quickSettingsBoxOffsetY
            Box(
                modifier = Modifier
                    .align(cornerAlignment)
                    .statusBarsPadding()
                    .offset(x = offsetX, y = offsetY)
                    .size(width = boxW, height = boxH)
                    .then(triggerModifier),
            )
        }
    }

    // 1:1 Pixel Folder Expand Overlay
    val activeFolder = openFolderId?.let { id ->
        settings.homeItems.firstOrNull { it.id == id } as? FolderHomeItem
    }
    AnimatedVisibility(
        visible = activeFolder != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize().zIndex(30f),
    ) {
        if (activeFolder != null) {
            var folderTitle by remember(activeFolder.id, activeFolder.title) { mutableStateOf(activeFolder.title) }
            var editingTitle by remember(activeFolder.id) { mutableStateOf(false) }
            val folderApps = remember(activeFolder.appKeys, appsByKey) {
                activeFolder.appKeys.mapNotNull { appsByKey[it] }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openFolderId = null },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 330.dp)
                        .padding(horizontal = 24.dp)
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.25f,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                            ),
                            exit = scaleOut(
                                targetScale = 0.25f,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                            ),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (editingTitle) {
                            BasicTextField(
                                value = folderTitle,
                                onValueChange = {
                                    folderTitle = it
                                    onRenameFolder(activeFolder.id, it)
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Text(
                                text = folderTitle,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { editingTitle = true }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(folderApps, key = { it.key }) { app ->
                                Box {
                                    AppIconTile(
                                        app = app,
                                        showLabel = true,
                                        themedIcons = settings.themedIcons,
                                        onWallpaper = false,
                                        iconSize = 56.dp,
                                        onClick = {
                                            openFolderId = null
                                            when {
                                                app.isBuiltInSettings -> onOpenSettings()
                                                app.isBuiltInWeather -> onOpenWeather()
                                                app.isBuiltInSongSearch -> SafeIntents.openSongSearch(context)
                                                else -> SafeIntents.launchApp(context, app.packageName, app.activityName)
                                            }
                                        },
                                        onLongClick = { onRemoveAppFromFolder(activeFolder.id, app.key) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 1:1 Pixel Empty Home Space Long-Press Menu (IMG_10d4c02e: Light = black on white, Dark = white on dark accent)
    val (menuBg, menuFg) = pixelMenuColors(settings.themeMode)
    AnimatedVisibility(
        visible = showHomeOptionsSheet,
        enter = scaleIn(initialScale = 0.88f, animationSpec = tween(160, easing = FastOutSlowInEasing)) +
            fadeIn(tween(160, easing = FastOutSlowInEasing)),
        exit = scaleOut(targetScale = 0.88f, animationSpec = tween(120)) + fadeOut(tween(120)),
        modifier = Modifier.fillMaxSize().zIndex(30f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.08f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showHomeOptionsSheet = false },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.width(232.dp),
                shape = RoundedCornerShape(24.dp),
                color = menuBg.copy(alpha = 0.96f),
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)) {
                    HomeMenuAction(
                        icon = PixelIcons.Palette,
                        label = "Wallpaper & style",
                        fgColor = menuFg,
                        onClick = {
                            showHomeOptionsSheet = false
                            showWallpaperStyleSheet = true
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.Widgets,
                        label = "Widgets",
                        fgColor = menuFg,
                        onClick = {
                            showHomeOptionsSheet = false
                            showWidgetSheet = true
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.Edit,
                        label = "Edit screens",
                        fgColor = menuFg,
                        onClick = {
                            showHomeOptionsSheet = false
                            onSetEditMode(true)
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.AppsGrid,
                        label = "Apps list",
                        fgColor = menuFg,
                        onClick = {
                            showHomeOptionsSheet = false
                            onOpenDrawer(false)
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.Settings,
                        label = "Home settings",
                        fgColor = menuFg,
                        onClick = {
                            showHomeOptionsSheet = false
                            onOpenSettings()
                        },
                    )
                }
            }
        }
    }

    // Pixel App Icon Floating Long-Press Card (anchored to icon X & top/bottom + real LauncherApps shortcuts)
    val activeMenu = menuTarget
    if (activeMenu != null) {
        val app = when (activeMenu) {
            is PinnedMenuTarget.GridApp -> activeMenu.app
            is PinnedMenuTarget.DockApp -> activeMenu.app
        }
        val shortcuts: List<ShortcutInfo> = remember(app.packageName) {
            if (app.isBuiltIn) emptyList() else AppRepository.getAppShortcuts(context, app.packageName)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(35f)
                .background(Color.Black.copy(alpha = 0.14f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { menuTarget = null },
                )
                .padding(vertical = 96.dp),
        ) {
            val menuW = 244.dp
            val margin = 12.dp
            val desiredX = maxWidth * activeMenu.anchorXFraction - (menuW / 2)
            val clampedX = desiredX.coerceIn(margin, (maxWidth - menuW - margin).coerceAtLeast(margin))
            Surface(
                modifier = Modifier
                    .align(if (activeMenu.isBottomHalf) Alignment.BottomStart else Alignment.TopStart)
                    .offset(x = clampedX)
                    .width(menuW)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(24.dp),
                color = menuBg.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)) {
                    if (!app.isBuiltIn) {
                        HomeMenuAction(
                            icon = PixelIcons.Info,
                            label = "App info",
                            fgColor = menuFg,
                            onClick = {
                                val pkg = app.packageName
                                menuTarget = null
                                SafeIntents.openAppInfo(context, pkg)
                            },
                        )
                    }
                    HomeMenuAction(
                        icon = PixelIcons.Close,
                        label = "Remove",
                        fgColor = menuFg,
                        onClick = {
                            when (activeMenu) {
                                is PinnedMenuTarget.GridApp -> onRemoveItem(activeMenu.item.id)
                                is PinnedMenuTarget.DockApp -> onUnpinDock(activeMenu.app)
                            }
                            menuTarget = null
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.Edit,
                        label = "Edit home",
                        fgColor = menuFg,
                        onClick = {
                            menuTarget = null
                            onSetEditMode(true)
                        },
                    )

                    if (shortcuts.isNotEmpty()) {
                        HorizontalDivider(
                            color = menuFg.copy(alpha = 0.16f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        shortcuts.forEach { sc ->
                            val scLabel = sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: "Shortcut"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        menuTarget = null
                                        AppRepository.startShortcut(context, sc)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = scLabel,
                                    color = menuFg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Widget Long-Press Floating Pill (Customize + Resize + Remove)
    val activeWidgetMenu = widgetMenuTarget
    if (activeWidgetMenu != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(35f)
                .background(Color.Black.copy(alpha = 0.16f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { widgetMenuTarget = null },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.width(230.dp),
                shape = RoundedCornerShape(24.dp),
                color = menuBg.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    if (activeWidgetMenu is LocalWidgetHomeItem) {
                        val existingSpec = localSpecs[activeWidgetMenu.specId]
                        if (existingSpec != null) {
                            HomeMenuAction(
                                icon = PixelIcons.Palette,
                                label = "Customize",
                                fgColor = menuFg,
                                onClick = {
                                    editingLocalWidget = activeWidgetMenu.id to existingSpec
                                    widgetMenuTarget = null
                                },
                            )
                        }
                    }
                    HomeMenuAction(
                        icon = PixelIcons.Edit,
                        label = "Resize",
                        fgColor = menuFg,
                        onClick = {
                            val id = activeWidgetMenu.id
                            widgetMenuTarget = null
                            onSetEditMode(true)
                            selectedItemId = id
                        },
                    )
                    HomeMenuAction(
                        icon = PixelIcons.Close,
                        label = "Remove",
                        fgColor = menuFg,
                        onClick = {
                            onRemoveItem(activeWidgetMenu.id)
                            widgetMenuTarget = null
                        },
                    )
                }
            }
        }
    }

    // Pin App dialog (from Edit Mode)
    if (showAddAppDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            title = { Text("Pin app to Home") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(allApps, key = { it.key }) { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onPinHome(candidate, currentRealPage)
                                    showAddAppDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = candidate.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text("Close") }
            },
        )
    }

    // Replace App Picker Dialog
    val activeReplace = replaceTarget
    if (activeReplace != null) {
        val currentLabel = when (activeReplace) {
            is PinnedMenuTarget.GridApp -> activeReplace.app.label
            is PinnedMenuTarget.DockApp -> activeReplace.app.label
        }
        AlertDialog(
            onDismissRequest = { replaceTarget = null },
            title = { Text("Replace $currentLabel") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(allApps, key = { it.key }) { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    when (activeReplace) {
                                        is PinnedMenuTarget.GridApp -> onReplaceHomeItem(activeReplace.item.id, candidate.key)
                                        is PinnedMenuTarget.DockApp -> onReplaceDock(activeReplace.app.key, candidate.key)
                                    }
                                    replaceTarget = null
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = candidate.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { replaceTarget = null }) { Text("Cancel") }
            },
        )
    }

    // REAL WIDGETS ONLY: Pixel ModalBottomSheet Widget Picker
    if (showWidgetSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var widgetQuery by remember { mutableStateOf("") }
        val installedWidgets = remember(showWidgetSheet, settings.gridColumns, settings.gridRows) {
            launcherWidgetHost.loadInstalledWidgets(settings.gridColumns, settings.gridRows)
        }
        val grouped = remember(installedWidgets, widgetQuery) {
            val filtered = if (widgetQuery.isBlank()) {
                installedWidgets
            } else {
                val q = widgetQuery.trim().lowercase()
                installedWidgets.filter {
                    it.appName.lowercase().contains(q) || it.label.lowercase().contains(q)
                }
            }
            filtered.groupBy { it.packageName to it.appName }
        }
        var expandedPkg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showWidgetSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(PixelIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (widgetQuery.isEmpty()) {
                                Text("Search widgets", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                            }
                            BasicTextField(
                                value = widgetQuery,
                                onValueChange = { widgetQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (widgetQuery.isBlank()) {
                        item(key = "hdr_create_custom") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        showWidgetSheet = false
                                        android.widget.Toast.makeText(context, "Currently not available", android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(PixelIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Create custom widget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Text("Currently not available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                    }
                    val pixelBuiltIns = listOf(
                        Triple(LauncherPreferences.WIDGET_WEATHER, "Pixel Weather" to "Responsive blob & pill weather", 2 to 2),
                        Triple(LauncherPreferences.WIDGET_CLOCK, "Digital Clock" to "Material You pill clock", 2 to 1),
                        Triple(LauncherPreferences.WIDGET_ANALOG_CLOCK, "Analog Clock" to "Scalloped Pixel clock face", 2 to 2),
                        Triple(LauncherPreferences.WIDGET_BATTERY, "Pixel Battery" to "Live battery level & charging", 2 to 1),
                        Triple(LauncherPreferences.WIDGET_NOW_PLAYING, "Now Playing" to "2×1 recognize bar · 1×1 history shortcut", 2 to 1),
                    ).filter { (_, meta, _) ->
                        widgetQuery.isBlank() ||
                            meta.first.lowercase().contains(widgetQuery.trim().lowercase()) ||
                            meta.second.lowercase().contains(widgetQuery.trim().lowercase()) ||
                            "pixel".contains(widgetQuery.trim().lowercase())
                    }
                    if (pixelBuiltIns.isNotEmpty()) {
                        val isPixelExpanded = expandedPkg == "__pixel_builtin__" || widgetQuery.isNotBlank()
                        item(key = "hdr_pixel_builtin") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        expandedPkg = if (expandedPkg == "__pixel_builtin__") null else "__pixel_builtin__"
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(PixelIcons.Grid, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Pixel & Weather", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                            Text("${pixelBuiltIns.size} widgets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(
                                            imageVector = if (isPixelExpanded) PixelIcons.ArrowUp else PixelIcons.ArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isPixelExpanded) {
                                        Spacer(Modifier.height(10.dp))
                                        pixelBuiltIns.forEach { (wId, meta, spans) ->
                                            val (wTitle, wDesc) = meta
                                            val (cSpan, rSpan) = spans
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable {
                                                        showWidgetSheet = false
                                                        onAddBuiltInWidget(wId, cSpan, rSpan, currentRealPage)
                                                    },
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(wTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                                        Text("$cSpan × $rSpan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                    Text(wDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (grouped.isEmpty() && pixelBuiltIns.isEmpty()) {
                        item {
                            Text(
                                "No installed widgets found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        grouped.forEach { (pkgPair, list) ->
                            val (pkg, appName) = pkgPair
                            val isExpanded = expandedPkg == pkg || widgetQuery.isNotBlank()
                            val appIcon = list.firstOrNull()?.appIcon
                            item(key = "hdr_$pkg") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            expandedPkg = if (expandedPkg == pkg) null else pkg
                                        },
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (appIcon != null) {
                                                Image(
                                                    bitmap = appIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(36.dp).clip(CircleShape),
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(PixelIcons.Grid, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                                Text("${list.size} widget${if (list.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) PixelIcons.ArrowUp else PixelIcons.ArrowDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (isExpanded) {
                                            Spacer(Modifier.height(10.dp))
                                            list.forEach { opt ->
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable {
                                                            showWidgetSheet = false
                                                            val appWidgetId = launcherWidgetHost.allocateId()
                                                            if (launcherWidgetHost.tryBind(appWidgetId, opt.info)) {
                                                                onAddAppWidget(
                                                                    appWidgetId,
                                                                    opt.label,
                                                                    opt.packageName,
                                                                    opt.defaultColSpan,
                                                                    opt.defaultRowSpan,
                                                                    currentRealPage,
                                                                )
                                                            } else {
                                                                pendingBindPage = currentRealPage
                                                                pendingBindWidget = appWidgetId to opt
                                                                widgetBindLauncher.launch(launcherWidgetHost.createBindIntent(appWidgetId, opt.info))
                                                            }
                                                        },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(opt.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                                            Text("${opt.defaultColSpan} × ${opt.defaultRowSpan}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                        }
                                                        if (opt.description.isNotBlank()) {
                                                            Text(opt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                                        }
                                                        if (opt.previewBitmap != null) {
                                                            Spacer(Modifier.height(8.dp))
                                                            Image(
                                                                bitmap = opt.previewBitmap,
                                                                contentDescription = opt.label,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.fillMaxWidth().heightIn(max = 110.dp),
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
            }
        }
    }

    if (showWallpaperStyleSheet) {
        WallpaperStyleSheet(
            settings = settings,
            onPickPhotoWallpaper = {
                wallpaperPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onSelectWallpaperPath = { path ->
                if (path == null) WallpaperHelper.clearCustomWallpaper(context)
                onSetCustomWallpaper(path)
            },
            onSelectAccentPreset = onSelectAccentPreset,
            onToggleThemedIcons = onToggleThemedIcons,
            onOpenHomeSettings = onOpenSettings,
            onDismiss = { showWallpaperStyleSheet = false },
        )
    }

    val activeEditLocal = editingLocalWidget
    if (activeEditLocal != null) {
        LocalWidgetCreatorDialog(
            settings = settings,
            initialSpec = activeEditLocal.second,
            onDismiss = {
                editingLocalWidget = null
            },
            onCreateWidget = { spec ->
                onUpdateLocalWidget(activeEditLocal.first, spec)
                editingLocalWidget = null
            },
        )
    }
}

@Composable
private fun HomeGridPage(
    pageIndex: Int,
    currentPagerPage: Int,
    cols: Int,
    rows: Int,
    items: List<HomeItem>,
    appsByKey: Map<String, AppEntry>,
    settings: LauncherSettings,
    launcherWidgetHost: LauncherWidgetHost,
    isEditMode: Boolean,
    isTablet: Boolean,
    nowMs: Long,
    selectedItemId: String?,
    activeTransform: ActiveTransform?,
    snapPreview: SnapPreview?,
    onSelectItem: (String?) -> Unit,
    onTransformUpdate: (ActiveTransform, SnapPreview, hoveringRemove: Boolean, edgeSide: Int) -> Unit,
    onTransformEnd: (HomeItem, SnapPreview?, hoveringRemove: Boolean) -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppHomeItem, AppEntry) -> Unit,
    onFolderClick: (FolderHomeItem) -> Unit,
    onWidgetLongClick: (HomeItem) -> Unit,
    onEditTapApp: (AppHomeItem, AppEntry) -> Unit,
    onRemoveItem: (String) -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDrawer: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    localSpecs: Map<String, LocalWidgetSpec>,
    onAdjustHabit: (String, Int) -> Unit,
    onEmptyTap: () -> Unit,
    onEmptyLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridW = with(density) { maxWidth.toPx() }
        val gridH = with(density) { maxHeight.toPx() }
        val cellW = (gridW / cols).coerceAtLeast(1f)
        val cellH = (gridH / rows).coerceAtLeast(1f)

        // Dynamic icon sizing up to 9x8 so icons never clip or overlap
        val cellMinDp = with(density) { minOf(cellW, cellH).toDp().value }
        val dynamicIconSize = (cellMinDp * (if (settings.showHomeLabels) 0.56f else 0.68f)).coerceIn(28f, 58f).dp

        val latestItems by rememberUpdatedState(items)
        val latestIsEditMode by rememberUpdatedState(isEditMode)
        val latestSelectedId by rememberUpdatedState(selectedItemId)
        val latestGridCols by rememberUpdatedState(cols)
        val latestGridRows by rememberUpdatedState(rows)
        val latestCellW by rememberUpdatedState(cellW)
        val latestCellH by rememberUpdatedState(cellH)
        val latestGridW by rememberUpdatedState(gridW)
        val latestGridH by rememberUpdatedState(gridH)
        val latestAppsByKey by rememberUpdatedState(appsByKey)
        val latestOnSelect by rememberUpdatedState(onSelectItem)
        val latestOnUpdate by rememberUpdatedState(onTransformUpdate)
        val latestOnEnd by rememberUpdatedState(onTransformEnd)
        val latestOnEditTapApp by rememberUpdatedState(onEditTapApp)
        val latestOnWidgetLongClick by rememberUpdatedState(onWidgetLongClick)
        val latestOnEmptyTap by rememberUpdatedState(onEmptyTap)
        val latestOnEmptyLongClick by rememberUpdatedState(onEmptyLongClick)

        val springSpec = remember { spring<Float>(dampingRatio = 0.78f, stiffness = 420f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val cornerHitRadius = with(density) { 24.dp.toPx() }
                    val edgeZonePx = with(density) { 24.dp.toPx() }
                    val removeThresholdY = with(density) { 36.dp.toPx() }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

                        val cW = latestCellW
                        val cH = latestCellH
                        val gW = latestGridW
                        val gH = latestGridH
                        val gCols = latestGridCols
                        val gRows = latestGridRows
                        val curItems = latestItems

                        var selected = if (latestIsEditMode) {
                            curItems.firstOrNull { it.id == latestSelectedId && it !is AppHomeItem }
                        } else {
                            null
                        }
                        var grabbedCorner: ResizeCorner? = null
                        fun hitResizeCorner(item: HomeItem): ResizeCorner? {
                            val l = item.col * cW
                            val t = item.row * cH
                            val r = l + item.colSpan * cW
                            val b = t + item.rowSpan * cH
                            return when {
                                hypot(down.position.x - l, down.position.y - t) <= cornerHitRadius -> ResizeCorner.TOP_LEFT
                                hypot(down.position.x - r, down.position.y - t) <= cornerHitRadius -> ResizeCorner.TOP_RIGHT
                                hypot(down.position.x - l, down.position.y - b) <= cornerHitRadius -> ResizeCorner.BOTTOM_LEFT
                                hypot(down.position.x - r, down.position.y - b) <= cornerHitRadius -> ResizeCorner.BOTTOM_RIGHT
                                else -> null
                            }
                        }
                        if (selected != null) {
                            grabbedCorner = hitResizeCorner(selected)
                        }
                        if (grabbedCorner == null && latestIsEditMode) {
                            for (candidate in curItems) {
                                if (candidate !is AppHomeItem) {
                                    val cHit = hitResizeCorner(candidate)
                                    if (cHit != null) {
                                        selected = candidate
                                        grabbedCorner = cHit
                                        latestOnSelect(candidate.id)
                                        break
                                    }
                                }
                            }
                        }

                        if (selected != null && grabbedCorner != null) {
                            down.consume()
                            var curL = selected.col * cW
                            var curT = selected.row * cH
                            var curR = curL + selected.colSpan * cW
                            var curB = curT + selected.rowSpan * cH
                            val minW = cW
                            val minH = cH
                            val maxW = gCols * cW
                            val maxH = gRows * cH

                            val initialPreview = SnapPreview(selected.col, selected.row, selected.colSpan, selected.rowSpan, false, null)

                            latestOnUpdate(
                                ActiveTransform(selected.id, false, curL, curT, curR - curL, curB - curT),
                                initialPreview,
                                false,
                                0,
                            )

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    val newCol = (curL / cW).roundToInt().coerceIn(0, gCols - 1)
                                    val newRow = (curT / cH).roundToInt().coerceIn(0, gRows - 1)
                                    val newW = ((curR - curL) / cW).roundToInt().coerceIn(1, gCols - newCol)
                                    val newH = ((curB - curT) / cH).roundToInt().coerceIn(1, gRows - newRow)
                                    latestOnEnd(selected, SnapPreview(newCol, newRow, newW, newH, false, null), false)
                                    break
                                }
                                val delta = change.positionChange()
                                change.consume()
                                val dx = delta.x
                                val dy = delta.y
                                when (grabbedCorner) {
                                    ResizeCorner.TOP_LEFT -> {
                                        curL = (curL + dx).coerceIn((curR - maxW).coerceAtLeast(0f), curR - minW)
                                        curT = (curT + dy).coerceIn((curB - maxH).coerceAtLeast(0f), curB - minH)
                                    }
                                    ResizeCorner.TOP_RIGHT -> {
                                        curR = (curR + dx).coerceIn(curL + minW, (curL + maxW).coerceAtMost(gW))
                                        curT = (curT + dy).coerceIn((curB - maxH).coerceAtLeast(0f), curB - minH)
                                    }
                                    ResizeCorner.BOTTOM_LEFT -> {
                                        curL = (curL + dx).coerceIn((curR - maxW).coerceAtLeast(0f), curR - minW)
                                        curB = (curB + dy).coerceIn(curT + minH, (curT + maxH).coerceAtMost(gH))
                                    }
                                    ResizeCorner.BOTTOM_RIGHT -> {
                                        curR = (curR + dx).coerceIn(curL + minW, (curL + maxW).coerceAtMost(gW))
                                        curB = (curB + dy).coerceIn(curT + minH, (curT + maxH).coerceAtMost(gH))
                                    }
                                    else -> Unit
                                }
                                latestOnUpdate(
                                    ActiveTransform(selected.id, false, curL, curT, curR - curL, curB - curT),
                                    initialPreview,
                                    false,
                                    0,
                                )
                            }
                            return@awaitEachGesture
                        }

                        val hitItem = curItems.firstOrNull { item ->
                            val l = item.col * cW
                            val t = item.row * cH
                            val r = l + item.colSpan * cW
                            val b = t + item.rowSpan * cH
                            down.position.x in l..r && down.position.y in t..b
                        }
                        if (hitItem == null) {
                            if (latestIsEditMode) {
                                latestOnEmptyTap()
                            } else {
                                var movedOrReleased = false
                                var preDrag = Offset.Zero
                                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            movedOrReleased = true
                                            break
                                        }
                                        preDrag += change.positionChange()
                                        if (preDrag.getDistance() > viewConfiguration.touchSlop) {
                                            movedOrReleased = true
                                            break
                                        }
                                    }
                                }
                                if (!movedOrReleased) {
                                    latestOnEmptyLongClick()
                                }
                            }
                            return@awaitEachGesture
                        }

                        val wasDirectLongPress: Boolean
                        if (!latestIsEditMode) {
                            var movedOrReleased = false
                            var preDrag = Offset.Zero
                            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        movedOrReleased = true
                                        break
                                    }
                                    preDrag += change.positionChange()
                                    if (preDrag.getDistance() > viewConfiguration.touchSlop) {
                                        movedOrReleased = true
                                        break
                                    }
                                }
                            }
                            if (movedOrReleased) {
                                return@awaitEachGesture
                            }
                            wasDirectLongPress = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnSelect(hitItem.id)
                            down.consume()
                        } else {
                            wasDirectLongPress = false
                            latestOnSelect(hitItem.id)
                            down.consume()
                        }

                        var curL = hitItem.col * cW
                        var curT = hitItem.row * cH
                        val itemW = hitItem.colSpan * cW
                        val itemH = hitItem.rowSpan * cH
                        var totalDrag = Offset.Zero
                        var startedDrag = false
                        var hoverRemove = false
                        var lastPreview: SnapPreview? = null

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (startedDrag) {
                                    latestOnEnd(hitItem, lastPreview, hoverRemove)
                                    if (wasDirectLongPress) latestOnSelect(null)
                                } else {
                                    if (wasDirectLongPress) latestOnSelect(null)
                                    if (hitItem is AppHomeItem) {
                                        val app = latestAppsByKey[hitItem.appKey]
                                        if (app != null) latestOnEditTapApp(hitItem, app)
                                    } else if (wasDirectLongPress) {
                                        latestOnWidgetLongClick(hitItem)
                                    }
                                }
                                break
                            }
                            val delta = change.positionChange()
                            totalDrag += delta
                            if (!startedDrag && totalDrag.getDistance() > viewConfiguration.touchSlop) {
                                startedDrag = true
                            }
                            if (wasDirectLongPress || latestIsEditMode) {
                                change.consume()
                            }
                            if (startedDrag) {
                                change.consume()
                                curL += delta.x
                                curT += delta.y
                                val centerX = curL + itemW / 2f
                                val centerY = curT + itemH / 2f
                                hoverRemove = change.position.y < removeThresholdY

                                val targetCol = (curL / cW).roundToInt().coerceIn(0, (gCols - hitItem.colSpan).coerceAtLeast(0))
                                val targetRow = (curT / cH).roundToInt().coerceIn(0, (gRows - hitItem.rowSpan).coerceAtLeast(0))

                                val mergeTarget = if (hitItem is AppHomeItem) {
                                    curItems.firstOrNull { other ->
                                        other.id != hitItem.id &&
                                            (other is AppHomeItem || other is FolderHomeItem) &&
                                            centerX in (other.col * cW)..((other.col + 1) * cW) &&
                                            centerY in (other.row * cH)..((other.row + 1) * cH)
                                    }
                                } else {
                                    null
                                }

                                val edgeSide = when {
                                    centerX < edgeZonePx -> -1
                                    centerX > gW - edgeZonePx -> 1
                                    else -> 0
                                }

                                val preview = SnapPreview(
                                    col = mergeTarget?.col ?: targetCol,
                                    row = mergeTarget?.row ?: targetRow,
                                    colSpan = hitItem.colSpan,
                                    rowSpan = hitItem.rowSpan,
                                    isFolderMerge = mergeTarget != null,
                                    mergeTargetId = mergeTarget?.id,
                                )
                                lastPreview = preview
                                latestOnUpdate(
                                    ActiveTransform(hitItem.id, true, curL, curT, itemW, itemH),
                                    preview,
                                    hoverRemove,
                                    edgeSide,
                                )
                            }
                        }
                    }
                },
        ) {
            if (isEditMode) {
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((c * cellW).roundToInt(), (r * cellH).roundToInt()) }
                                .size(with(density) { cellW.toDp() }, with(density) { cellH.toDp() })
                                .padding(3.dp)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                ),
                        )
                    }
                }
            }

            if (snapPreview != null && currentPagerPage == pageIndex && activeTransform != null) {
                val pLeft = snapPreview.col * cellW
                val pTop = snapPreview.row * cellH
                val pW = snapPreview.colSpan * cellW
                val pH = snapPreview.rowSpan * cellH
                Box(
                    modifier = Modifier
                        .zIndex(5f)
                        .offset { IntOffset(pLeft.roundToInt(), pTop.roundToInt()) }
                        .size(with(density) { pW.toDp() }, with(density) { pH.toDp() })
                        .padding(6.dp)
                        .clip(if (snapPreview.isFolderMerge) CircleShape else RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (snapPreview.isFolderMerge) 0.34f else 0.22f))
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = if (snapPreview.isFolderMerge) CircleShape else RoundedCornerShape(22.dp),
                        ),
                )
            }

            items.forEach { item ->
                key(item.id) {
                    val isTransforming = activeTransform?.itemId == item.id
                    val desiredLeft = if (isTransforming) activeTransform!!.leftPx else item.col * cellW
                    val desiredTop = if (isTransforming) activeTransform!!.topPx else item.row * cellH
                    val desiredWidth = if (isTransforming) activeTransform!!.widthPx else item.colSpan * cellW
                    val desiredHeight = if (isTransforming) activeTransform!!.heightPx else item.rowSpan * cellH

                    val animLeft by animateFloatAsState(
                        targetValue = desiredLeft,
                        animationSpec = if (isTransforming) snap() else springSpec,
                        label = "left_${item.id}",
                    )
                    val animTop by animateFloatAsState(
                        targetValue = desiredTop,
                        animationSpec = if (isTransforming) snap() else springSpec,
                        label = "top_${item.id}",
                    )
                    val animWidth by animateFloatAsState(
                        targetValue = desiredWidth,
                        animationSpec = if (isTransforming) snap() else springSpec,
                        label = "width_${item.id}",
                    )
                    val animHeight by animateFloatAsState(
                        targetValue = desiredHeight,
                        animationSpec = if (isTransforming) snap() else springSpec,
                        label = "height_${item.id}",
                    )

                    val isSelected = isEditMode && selectedItemId == item.id

                    Box(
                        modifier = Modifier
                            .zIndex(if (isTransforming) 15f else if (isSelected) 8f else 1f)
                            .offset { IntOffset(animLeft.roundToInt(), animTop.roundToInt()) }
                            .size(with(density) { animWidth.toDp() }, with(density) { animHeight.toDp() })
                            .padding(2.dp)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                        RoundedCornerShape(22.dp),
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        when (item) {
                            is AppHomeItem -> {
                                val app = appsByKey[item.appKey]
                                if (app != null) {
                                    AppIconTile(
                                        app = app,
                                        showLabel = settings.showHomeLabels,
                                        themedIcons = settings.themedIcons,
                                        onWallpaper = true,
                                        iconSize = dynamicIconSize,
                                        interactive = !isEditMode,
                                        enableLongClick = false,
                                        onClick = { onAppClick(app) },
                                        onLongClick = {},
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            is FolderHomeItem -> {
                                FolderGridTile(
                                    folder = item,
                                    appsByKey = appsByKey,
                                    showLabel = settings.showHomeLabels,
                                    themedIcons = settings.themedIcons,
                                    iconSize = dynamicIconSize,
                                    interactive = !isEditMode,
                                    onClick = { onFolderClick(item) },
                                    onLongClick = {},
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            is BuiltInWidgetHomeItem -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    BuiltInWidgetView(
                                        widgetId = item.widgetId,
                                        settings = settings,
                                        nowMs = nowMs,
                                        isEditMode = isEditMode,
                                        onOpenWeather = onOpenWeather,
                                        onOpenDrawer = onOpenDrawer,
                                        onOpenSettings = onOpenSettings,
                                    )
                                }
                            }
                            is LocalWidgetHomeItem -> {
                                val spec = localSpecs[item.specId]
                                if (spec != null) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LocalWidgetView(
                                            spec = spec,
                                            settings = settings,
                                            isEditMode = isEditMode,
                                            onAdjustHabit = onAdjustHabit,
                                            onOpenWeather = onOpenWeather,
                                        )
                                    }
                                }
                            }
                            is AppWidgetHomeItem -> {
                                val info = remember(item.appWidgetId) {
                                    launcherWidgetHost.getProviderInfo(item.appWidgetId)
                                }
                                if (info != null) {
                                    val widthDp = with(density) { animWidth.toDp().value.toInt() }
                                    val heightDp = with(density) { animHeight.toDp().value.toInt() }
                                    val widgetTextScale = if (isTablet) 1.08f else 1.0f
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        CompositionLocalProvider(
                                            LocalDensity provides Density(density.density, fontScale = density.fontScale * widgetTextScale),
                                        ) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    val container = WidgetHostLongPressContainer(ctx).apply {
                                                        blockChildTouches = isEditMode
                                                        onWidgetLongPress = { onWidgetLongClick(item) }
                                                    }
                                                    val hostView = launcherWidgetHost.createHostView(ctx, item.appWidgetId, info)
                                                    if (hostView != null) {
                                                        container.addView(
                                                            hostView,
                                                            android.widget.FrameLayout.LayoutParams(
                                                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                            ),
                                                        )
                                                    }
                                                    container
                                                },
                                                update = { container ->
                                                    container.blockChildTouches = isEditMode
                                                    container.onWidgetLongPress = { onWidgetLongClick(item) }
                                                    val spanKey = "${item.colSpan}x${item.rowSpan}"
                                                    if (container.tag != spanKey) {
                                                        container.tag = spanKey
                                                        val spanW = with(density) { (item.colSpan * cellW).toDp().value.toInt() }
                                                        val spanH = with(density) { (item.rowSpan * cellH).toDp().value.toInt() }
                                                        for (i in 0 until container.childCount) {
                                                            val child = container.getChildAt(i)
                                                            if (child is android.appwidget.AppWidgetHostView) {
                                                                try {
                                                                    child.updateAppWidgetSize(android.os.Bundle.EMPTY, spanW, spanH, spanW, spanH)
                                                                } catch (_: Throwable) {
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)),
                                            )
                                        }
                                        if (isEditMode) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {},
                                                    ),
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(item.providerLabel, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        if (isEditMode) {
                            if (!(isSelected && item !is AppHomeItem)) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .clickable { onRemoveItem(item.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Close,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }

                            if (item is AppWidgetHomeItem) {
                                val providerInfo = remember(item.appWidgetId) {
                                    launcherWidgetHost.getProviderInfo(item.appWidgetId)
                                }
                                if (providerInfo?.configure != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 2.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable {
                                                val act = context as? Activity
                                                if (act != null) {
                                                    launcherWidgetHost.launchConfigure(act, item.appWidgetId, 9001)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = PixelIcons.Settings,
                                            contentDescription = "Configure widget",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }

                            if (isSelected && item !is AppHomeItem) {
                                listOf(
                                    Alignment.TopStart,
                                    Alignment.TopEnd,
                                    Alignment.BottomStart,
                                    Alignment.BottomEnd,
                                ).forEach { cornerAlign ->
                                    Box(
                                        modifier = Modifier
                                            .align(cornerAlign)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(2.5.dp, Color.White, CircleShape),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderGridTile(
    folder: FolderHomeItem,
    appsByKey: Map<String, AppEntry>,
    showLabel: Boolean,
    themedIcons: Boolean,
    iconSize: Dp = 56.dp,
    interactive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.onPrimaryContainer
    val darkIconBg = MaterialTheme.colorScheme.primaryContainer
    val accentTint = remember(accent) { androidx.compose.ui.graphics.ColorFilter.tint(accent) }
    val fallbackFilter = remember(themedIcons, accent) {
        if (themedIcons) highContrastTintFilter(accent) else null
    }
    val previewApps = remember(folder.appKeys, appsByKey) {
        folder.appKeys.mapNotNull { appsByKey[it] }.take(4)
    }
    val miniSize = iconSize * 0.32f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (interactive) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier
                },
            )
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(CircleShape)
                .background(
                    if (themedIcons) darkIconBg else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
                )
                .border(
                    width = if (themedIcons) 0.dp else 1.dp,
                    color = if (themedIcons) Color.Transparent else Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                )
                .padding(iconSize * 0.14f),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (rowIdx in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (colIdx in 0..1) {
                            val app = previewApps.getOrNull(rowIdx * 2 + colIdx)
                            val mono = if (themedIcons) app?.monochromeIcon else null
                            val bmp = mono ?: app?.icon
                            val cf = when {
                                !themedIcons -> null
                                mono != null -> accentTint
                                else -> fallbackFilter
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    colorFilter = cf,
                                    modifier = Modifier.size(miniSize).clip(CircleShape),
                                )
                            } else {
                                Spacer(Modifier.size(miniSize))
                            }
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = folder.title,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GoogleGMark(
    monochrome: Boolean,
    monoTint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.21f
        val pad = strokeW / 2f
        val arcSize = androidx.compose.ui.geometry.Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(pad, pad)
        if (monochrome) {
            drawArc(
                color = monoTint,
                startAngle = -35f,
                sweepAngle = -295f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            drawLine(
                color = monoTint,
                start = Offset(size.width * 0.52f, size.height * 0.50f),
                end = Offset(size.width - pad * 0.5f, size.height * 0.50f),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt,
            )
        } else {
            // Red top arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -145f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 145f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 45f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Blue right arc + horizontal bar
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -5f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(size.width * 0.52f, size.height * 0.50f),
                end = Offset(size.width - pad * 0.4f, size.height * 0.50f),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt,
            )
        }
    }
}

@Composable
private fun HomeMenuAction(
    icon: ImageVector,
    label: String,
    fgColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = fgColor,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}
