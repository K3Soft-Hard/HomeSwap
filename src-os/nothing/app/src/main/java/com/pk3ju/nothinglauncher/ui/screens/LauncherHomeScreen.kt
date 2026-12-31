package com.pk3ju.nothinglauncher.ui.screens

import android.appwidget.AppWidgetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.EssentialSpaceRepository
import com.pk3ju.nothinglauncher.data.HomeItem
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.data.WeatherRepository
import com.pk3ju.nothinglauncher.ui.components.ExpandedFolderDialog
import com.pk3ju.nothinglauncher.ui.components.NothingAppIcon
import com.pk3ju.nothinglauncher.ui.components.ResizableGridCanvas
import com.pk3ju.nothinglauncher.ui.components.SystemGoogleDockWidget
import com.pk3ju.nothinglauncher.ui.components.UnifiedWidgetPickerDialog
import com.pk3ju.nothinglauncher.ui.components.WidgetHostController
import com.pk3ju.nothinglauncher.ui.components.calculateRecommendedSpans
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val SheetSurface: Color @Composable get() = NothingTheme.colors.surface

@Composable
fun LauncherHomeScreen(
    prefs: LauncherPrefs,
    appRepository: AppRepository,
    widgetController: WidgetHostController
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings by prefs.settings.collectAsStateWithLifecycle()
    val allApps by appRepository.apps.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(
        initialPage = settings.mainPage.coerceIn(0, (settings.pageCount - 1).coerceAtLeast(0)),
        pageCount = { settings.pageCount }
    )

    var isEditMode by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var isDraggingGridItem by remember { mutableStateOf(false) }
    var isOverRemoveZone by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isWeatherOpen by remember { mutableStateOf(false) }
    var isEssentialOpen by remember { mutableStateOf(false) }
    var isWidgetPickerOpen by remember { mutableStateOf(false) }
    var isWallpaperQuickSheetOpen by remember { mutableStateOf(false) }
    var isNoteEditorOpen by remember { mutableStateOf(false) }
    var isGlyphEditorOpen by remember { mutableStateOf(false) }
    var isHomeMenuOpen by remember { mutableStateOf(false) }
    var expandedFolderId by remember { mutableStateOf<String?>(null) }
    var dockReplaceSlot by remember { mutableStateOf<Int?>(null) }

    // Seed initial multi-page Nothing OS layout on first launch
    LaunchedEffect(allApps) {
        if (allApps.isNotEmpty()) {
            prefs.seedDefaultLayoutIfNeeded(appRepository.pickDefaultFavorites(allApps, 20))
        }
    }

    // Keep live Weather & Essential Space widgets warm in the background
    LaunchedEffect(settings.weatherCity, settings.openWeatherApiKey, settings.weatherUseGps) {
        WeatherRepository.refresh(
            city = settings.weatherCity,
            openWeatherApiKey = settings.openWeatherApiKey,
            context = context,
            useGps = settings.weatherUseGps
        )
    }
    LaunchedEffect(Unit) {
        EssentialSpaceRepository.ensureLoaded(context)
    }

    var wallpaperBitmap by remember(settings.customWallpaperPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.customWallpaperPath) {
        wallpaperBitmap = withContext(Dispatchers.IO) {
            decodeSampledWallpaper(settings.customWallpaperPath)
        }
    }

    val quickWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    try {
                        context.filesDir.listFiles()?.forEach { file ->
                            if (file.name.startsWith("launcher_bg_")) file.delete()
                        }
                        val outFile = File(context.filesDir, "launcher_bg_${System.currentTimeMillis()}.img")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
                    } catch (_: Exception) {
                        null
                    }
                }
                if (savedPath != null) {
                    prefs.setCustomWallpaperPath(savedPath)
                    isWallpaperQuickSheetOpen = false
                }
            }
        }
    }

    val visibleApps = remember(allApps, settings.hiddenPackages) {
        allApps.filter { it.packageName !in settings.hiddenPackages }
    }
    val appsByPackage = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
    val dockApps = remember(settings.dockPackages, settings.dockSlots, appsByPackage) {
        settings.dockPackages.mapNotNull { appsByPackage[it] }.take(settings.dockSlots)
    }
    val expandedFolder = remember(expandedFolderId, settings.homeItems) {
        settings.homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == expandedFolderId }
    }
    val selectedHomeItem = remember(selectedItemId, settings.homeItems) {
        settings.homeItems.firstOrNull { it.id == selectedItemId }
    }

    fun launchAppOrBuiltIn(packageName: String) {
        when (packageName) {
            AppRepository.NOTHING_SETTINGS_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isSettingsOpen = true
            }
            AppRepository.NOTHING_WEATHER_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isWeatherOpen = true
            }
            AppRepository.ESSENTIAL_SPACE_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isEssentialOpen = true
            }
            AppRepository.NOTHING_GLYPH_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isGlyphEditorOpen = true
            }
            else -> SafeIntents.launchApp(context, packageName)
        }
    }

    fun deleteHomeItem(item: HomeItem) {
        if (item is HomeItem.ExternalWidget) {
            widgetController.deleteWidgetId(item.appWidgetId)
        }
        if (selectedItemId == item.id) selectedItemId = null
        prefs.removeItem(item.id)
    }

    val colors = NothingTheme.colors
    val isSystemWallpaper = settings.wallpaperPreset == LauncherPrefs.WALLPAPER_SYSTEM

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(if (isSystemWallpaper) Color.Transparent else colors.background)
    ) {
        val isTablet = maxWidth >= 600.dp
        val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        // Short 3-5 cm swipe commit threshold (~88.dp) so tablets don't need a full 15 cm drag!
        val swipeCommitPx = with(density) { 88.dp.toPx() }
        val dragGain = if (maxHeight > 700.dp) 1.6f else 1.25f

        val drawerOffsetY = remember { Animatable(screenHeightPx) }
        var drawerInitialized by remember { mutableStateOf(false) }

        LaunchedEffect(screenHeightPx) {
            if (!drawerInitialized) {
                drawerOffsetY.snapTo(screenHeightPx)
                drawerInitialized = true
            } else if (drawerOffsetY.value > screenHeightPx * 0.5f) {
                drawerOffsetY.snapTo(screenHeightPx)
            }
        }

        val isDrawerVisible = drawerOffsetY.value < screenHeightPx - 2f

        fun openDrawerAnimated() {
            scope.launch {
                drawerOffsetY.animateTo(
                    0f,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        fun closeDrawerAnimated() {
            dockReplaceSlot = null
            scope.launch {
                drawerOffsetY.animateTo(
                    screenHeightPx,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        val qsOffsetY = remember { Animatable(-screenHeightPx) }
        var isQsTargetOpen by remember { mutableStateOf(false) }
        val isQsVisible = qsOffsetY.value > -screenHeightPx + 1f

        LaunchedEffect(screenHeightPx) {
            qsOffsetY.snapTo(if (isQsTargetOpen) 0f else -screenHeightPx)
        }

        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        androidx.compose.runtime.DisposableEffect(lifecycleOwner, screenHeightPx) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                    event == androidx.lifecycle.Lifecycle.Event.ON_STOP
                ) {
                    scope.launch {
                        if (!isQsTargetOpen && qsOffsetY.value != -screenHeightPx) {
                            qsOffsetY.snapTo(-screenHeightPx)
                        } else if (isQsTargetOpen && qsOffsetY.value != 0f) {
                            qsOffsetY.snapTo(0f)
                        }
                        if (drawerOffsetY.value in 1f..(screenHeightPx - 1f)) {
                            drawerOffsetY.snapTo(screenHeightPx)
                        }
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        fun openQsAnimated() {
            isQsTargetOpen = true
            scope.launch {
                qsOffsetY.animateTo(
                    0f,
                    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        fun closeQsAnimated() {
            isQsTargetOpen = false
            scope.launch {
                qsOffsetY.animateTo(
                    -screenHeightPx,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        BackHandler(
            enabled = isEditMode ||
                selectedItemId != null ||
                isWidgetPickerOpen ||
                isWallpaperQuickSheetOpen ||
                isNoteEditorOpen ||
                isGlyphEditorOpen ||
                isSettingsOpen ||
                isWeatherOpen ||
                isEssentialOpen ||
                isQsVisible ||
                isDrawerVisible ||
                isHomeMenuOpen ||
                expandedFolderId != null ||
                pagerState.currentPage != settings.mainPage
        ) {
            when {
                isHomeMenuOpen -> isHomeMenuOpen = false
                expandedFolderId != null -> expandedFolderId = null
                isNoteEditorOpen -> isNoteEditorOpen = false
                isGlyphEditorOpen -> isGlyphEditorOpen = false
                isWallpaperQuickSheetOpen -> isWallpaperQuickSheetOpen = false
                isWidgetPickerOpen -> isWidgetPickerOpen = false
                isWeatherOpen -> isWeatherOpen = false
                isEssentialOpen -> isEssentialOpen = false
                isQsVisible -> closeQsAnimated()
                isSettingsOpen -> isSettingsOpen = false
                isDrawerVisible -> closeDrawerAnimated()
                selectedItemId != null -> selectedItemId = null
                isEditMode -> isEditMode = false
                pagerState.currentPage != settings.mainPage -> {
                    scope.launch { pagerState.animateScrollToPage(settings.mainPage) }
                }
            }
        }

        // Background Wallpaper Layer (supports System Wallpaper, Nothing Presets, and Launcher-Only Custom Photo)
        LauncherWallpaperLayer(
            preset = settings.wallpaperPreset,
            isLight = settings.isLightTheme,
            customBitmap = wallpaperBitmap,
            dimAlpha = settings.wallpaperDimAlpha
        )

        // Full-Screen Home Column (single clean gesture hierarchy)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .pointerInput(screenHeightPx, isEditMode, isDraggingGridItem, settings.quickSettingsEnabled, settings.quickSettingsAnywhere) {
                    var lastDelta = 0f
                    var dragMode = 0 // 0 = none, 1 = drawer, 2 = quick settings
                    detectVerticalDragGestures(
                        onDragStart = {
                            lastDelta = 0f
                            dragMode = 0
                        },
                        onDragEnd = {
                            if (!isEditMode && !isDraggingGridItem) {
                                if (dragMode == 2) {
                                    if (qsOffsetY.value > -screenHeightPx * 0.85f || lastDelta > 10f) {
                                        openQsAnimated()
                                    } else {
                                        closeQsAnimated()
                                    }
                                } else {
                                    val pulledDistance = screenHeightPx - drawerOffsetY.value
                                    if (pulledDistance >= swipeCommitPx || lastDelta < -10f) {
                                        openDrawerAnimated()
                                    } else {
                                        closeDrawerAnimated()
                                    }
                                }
                            }
                            dragMode = 0
                        },
                        onDragCancel = {
                            if (!isEditMode && !isDraggingGridItem) {
                                if (dragMode == 2) closeQsAnimated() else closeDrawerAnimated()
                            }
                            dragMode = 0
                        }
                    ) { _, delta ->
                        if (!isEditMode && !isDraggingGridItem) {
                            lastDelta = delta
                            if (dragMode == 0) {
                                dragMode = when {
                                    delta > 2f && settings.quickSettingsEnabled && settings.quickSettingsAnywhere &&
                                        drawerOffsetY.value >= screenHeightPx - 4f -> 2
                                    delta < -2f -> 1
                                    else -> 0
                                }
                            }
                            scope.launch {
                                if (dragMode == 2) {
                                    val nextQs = (qsOffsetY.value + delta * dragGain).coerceIn(-screenHeightPx, 0f)
                                    qsOffsetY.snapTo(nextQs)
                                } else if (dragMode == 1) {
                                    val next = (drawerOffsetY.value + delta * dragGain).coerceIn(0f, screenHeightPx)
                                    drawerOffsetY.snapTo(next)
                                }
                            }
                        }
                    }
                }
                .padding(horizontal = if (isTablet) (maxWidth * 0.045f).coerceIn(24.dp, 48.dp) else 14.dp)
        ) {
            // Fixed-height Top Bar in Edit Mode (height NEVER changes during drag/resize/select!)
            if (isEditMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (selectedHomeItem != null && !isDraggingGridItem) {
                        val canConfigureExternal = remember(selectedHomeItem) {
                            if (selectedHomeItem is HomeItem.ExternalWidget) {
                                try {
                                    AppWidgetManager.getInstance(context)
                                        .getAppWidgetInfo(selectedHomeItem.appWidgetId)?.configure != null
                                } catch (_: Exception) {
                                    false
                                }
                            } else false
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (canConfigureExternal && selectedHomeItem is HomeItem.ExternalWidget) {
                                    MiniEditPill(
                                        icon = Icons.Default.Tune,
                                        label = "CONFIG",
                                        active = false,
                                        onClick = { widgetController.reconfigureWidget(selectedHomeItem.appWidgetId) }
                                    )
                                }
                                if (settings.pageCount > 1 && pagerState.currentPage > 0) {
                                    MiniEditPill(
                                        icon = null,
                                        label = "‹ PG",
                                        active = false,
                                        onClick = {
                                            val target = pagerState.currentPage - 1
                                            prefs.moveItemToPage(selectedHomeItem.id, target)
                                            scope.launch { pagerState.animateScrollToPage(target) }
                                        }
                                    )
                                }
                                if (settings.pageCount > 1 && pagerState.currentPage < settings.pageCount - 1) {
                                    MiniEditPill(
                                        icon = null,
                                        label = "PG ›",
                                        active = false,
                                        onClick = {
                                            val target = pagerState.currentPage + 1
                                            prefs.moveItemToPage(selectedHomeItem.id, target)
                                            scope.launch { pagerState.animateScrollToPage(target) }
                                        }
                                    )
                                }
                                MiniEditPill(
                                    icon = Icons.Default.DeleteOutline,
                                    label = "REMOVE",
                                    active = false,
                                    onClick = { deleteHomeItem(selectedHomeItem) }
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(NothingPalette.Red)
                                    .clickable { selectedItemId = null }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, "Done", tint = NothingPalette.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("DONE", color = NothingPalette.White, fontSize = 10.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else if (!isDraggingGridItem) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val isMain = pagerState.currentPage == settings.mainPage
                                MiniEditPill(
                                    icon = Icons.Default.Home,
                                    label = if (isMain) "MAIN" else "SET MAIN",
                                    active = isMain,
                                    onClick = { prefs.setMainPage(pagerState.currentPage) }
                                )
                                MiniEditPill(
                                    icon = Icons.Default.Add,
                                    label = "PAGE",
                                    active = false,
                                    onClick = {
                                        prefs.addPage()
                                        scope.launch { pagerState.animateScrollToPage(settings.pageCount) }
                                    }
                                )
                                if (settings.pageCount > 1) {
                                    MiniEditPill(
                                        icon = Icons.Default.DeleteOutline,
                                        label = "DEL",
                                        active = false,
                                        onClick = {
                                            val removedIds = prefs.deletePage(pagerState.currentPage)
                                            removedIds.forEach { wid -> widgetController.deleteWidgetId(wid) }
                                        }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(NothingPalette.Red)
                                    .clickable {
                                        selectedItemId = null
                                        isEditMode = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, "Done", tint = NothingPalette.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("DONE", color = NothingPalette.White, fontSize = 10.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else if (selectedItemId != null) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(NothingPalette.Red)
                            .clickable { selectedItemId = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Check, "Done", tint = NothingPalette.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("DONE RESIZING", color = NothingPalette.White, fontSize = 10.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedItemId = null
                                    isHomeMenuOpen = true
                                }
                            )
                        }
                )
            }

            // Multi-Page HorizontalPager with Continuous Resize, Magnetic Drag & Cross-Page Flip
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isDraggingGridItem,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageItems = remember(settings.homeItems, settings.hiddenPackages, pageIndex) {
                    settings.homeItems.filter { item ->
                        item.page == pageIndex && (item !is HomeItem.App || item.packageName !in settings.hiddenPackages)
                    }
                }
                ResizableGridCanvas(
                    pageIndex = pageIndex,
                    pageCount = settings.pageCount,
                    items = pageItems,
                    appsByPackage = appsByPackage,
                    settings = settings,
                    isEditMode = isEditMode,
                    selectedItemId = selectedItemId,
                    appWidgetHost = widgetController.appWidgetHost,
                    onEmptySpaceLongPress = {
                        selectedItemId = null
                        isHomeMenuOpen = true
                    },
                    onSelectItem = { id -> selectedItemId = id },
                    onDragStateChanged = { dragging, overRemove ->
                        isDraggingGridItem = dragging
                        isOverRemoveZone = overRemove
                    },
                    onMoveOrMerge = { itemId, targetCol, targetRow, allowMerge ->
                        prefs.moveOrMergeItem(itemId, pageIndex, targetCol, targetRow, allowMerge)
                    },
                    onEdgePageFlip = { itemId, direction ->
                        val target = (pageIndex + direction).coerceIn(0, (settings.pageCount - 1).coerceAtLeast(0))
                        if (target != pageIndex) {
                            prefs.moveItemToPage(itemId, target)
                            selectedItemId = itemId
                            scope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                    onRemoveItem = { item -> deleteHomeItem(item) },
                    onResizeItem = { itemId, newCol, newRow, newW, newH ->
                        prefs.resizeItem(itemId, newCol, newRow, newW, newH)
                    },
                    onLaunchPackage = ::launchAppOrBuiltIn,
                    onItemHoldWithoutDrag = {},
                    onFolderClick = { folder -> expandedFolderId = folder.id },
                    onEditQuickNote = { isNoteEditorOpen = true },
                    onToggleChecklist = prefs::toggleChecklistItem,
                    onSetWaterCups = prefs::setWaterCups,
                    onToggleHabitDay = prefs::toggleHabitDay,
                    onSetMoodIndex = prefs::setMoodIndex,
                    onOpenWeather = { launchAppOrBuiltIn(AppRepository.NOTHING_WEATHER_PACKAGE) },
                    onOpenEssential = { launchAppOrBuiltIn(AppRepository.ESSENTIAL_SPACE_PACKAGE) },
                    onOpenSettings = { launchAppOrBuiltIn(AppRepository.NOTHING_SETTINGS_PACKAGE) },
                    onOpenGlyphEditor = { isGlyphEditorOpen = true }
                )
            }

            // Page Indicator Dots (long-pressing this strip opens Home Menu even on 100%-full pages!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedItemId = null
                                isHomeMenuOpen = true
                            }
                        )
                    }
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(settings.pageCount) { idx ->
                        val isCurrent = idx == pagerState.currentPage
                        val isMain = idx == settings.mainPage
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 8.dp else 5.5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent && isMain -> colors.red
                                        isCurrent -> colors.onSurface
                                        isMain -> colors.red.copy(alpha = 0.5f)
                                        else -> colors.onSurface.copy(alpha = 0.30f)
                                    }
                                )
                        )
                    }
                }
            }

            // Bottom Area: Home Edit Mode Action Pills OR Transparent Nothing OS Dock + System Google Widget
            if (isEditMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    HomeEditActionPill(Icons.Default.Image, "Wallpapers", Modifier.weight(1f)) {
                        isWallpaperQuickSheetOpen = true
                    }
                    HomeEditActionPill(Icons.Default.Widgets, "Widgets", Modifier.weight(1f)) {
                        isWidgetPickerOpen = true
                    }
                    HomeEditActionPill(Icons.Default.Settings, "Settings", Modifier.weight(1f)) {
                        isEditMode = false
                        selectedItemId = null
                        isSettingsOpen = true
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = if (isTablet) 680.dp else 480.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 14.dp)
                ) {
                    // Transparent Floating App Dock (zero background container!)
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        dockApps.forEachIndexed { slotIdx, app ->
                            val baseDockDp = if (settings.dockSlots >= 6) 50.dp else if (settings.dockSlots == 5) 54.dp else 58.dp
                            NothingAppIcon(
                                app = app,
                                monochrome = settings.monochromeIcons,
                                iconStyleMode = settings.iconStyleMode,
                                circleShape = settings.circleIcons,
                                showLabel = false,
                                iconSize = (baseDockDp * settings.dockScale * settings.iconScale).coerceIn(36.dp, 66.dp),
                                onClick = { launchAppOrBuiltIn(app.packageName) },
                                onLongClick = {
                                    dockReplaceSlot = slotIdx
                                    openDrawerAnimated()
                                }
                            )
                        }
                    }

                    // Real System Google Search Widget Below Dock Apps (if installed, with clean fallback)
                    if (settings.showDockSearchBar) {
                        Spacer(Modifier.height(10.dp))
                        SystemGoogleDockWidget(
                            savedWidgetId = settings.dockQsbWidgetId,
                            widgetController = widgetController,
                            onWidgetIdBound = prefs::setDockQsbWidgetId
                        )
                    }
                }
            }
        }

        // Floating Drag-to-Remove Drop Bar overlay (never changes grid height!)
        if (isDraggingGridItem) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(top = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isOverRemoveZone) colors.red else colors.surface.copy(alpha = 0.95f))
                        .border(
                            1.dp,
                            if (isOverRemoveZone) colors.onRed else colors.hairline,
                            RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 22.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove",
                        tint = if (isOverRemoveZone) colors.onRed else colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isOverRemoveZone) "RELEASE TO REMOVE" else "DRAG HERE TO REMOVE",
                        color = if (isOverRemoveZone) colors.onRed else colors.onSurface,
                        fontSize = 11.sp,
                        fontFamily = NothingDotFont,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Finger-Following App Drawer Sheet (clean Nothing OS 4.1 drawer)
        if (isDrawerVisible) {
            val progress = (1f - (drawerOffsetY.value / screenHeightPx)).coerceIn(0f, 1f)
            AppDrawerOverlay(
                apps = visibleApps,
                settings = settings,
                pickModeLabel = if (dockReplaceSlot != null) "Select dock app" else null,
                onToggleViewMode = prefs::setDrawerGridMode,
                onLaunchPackage = ::launchAppOrBuiltIn,
                onAddToHome = { pkg -> prefs.addAppToPage(pkg, pagerState.currentPage) },
                onPickApp = { pkg ->
                    val slot = dockReplaceSlot
                    if (slot != null) prefs.replaceDockApp(slot, pkg)
                },
                onHeaderDragDelta = { delta ->
                    scope.launch {
                        val next = (drawerOffsetY.value + delta * dragGain).coerceIn(0f, screenHeightPx)
                        drawerOffsetY.snapTo(next)
                    }
                },
                onHeaderDragEnd = { velocityY ->
                    if (drawerOffsetY.value >= swipeCommitPx || velocityY > 650f) {
                        closeDrawerAnimated()
                    } else {
                        openDrawerAnimated()
                    }
                },
                onDismiss = { closeDrawerAnimated() },
                modifier = Modifier
                    .offset { IntOffset(0, drawerOffsetY.value.roundToInt()) }
                    .alpha(0.35f + 0.65f * progress)
            )
        }

        // Optional Hidden Corner Trigger for Fake Quick Settings (strictly inside Home Screen)
        if (settings.quickSettingsEnabled &&
            !isEditMode &&
            !isSettingsOpen &&
            !isWeatherOpen &&
            !isEssentialOpen &&
            drawerOffsetY.value >= screenHeightPx * 0.98f
        ) {
            val boxW = 72.dp * settings.quickSettingsBoxScale
            val boxH = 48.dp * settings.quickSettingsBoxScale
            val triggerModifier = if (settings.quickSettingsTriggerMode == LauncherPrefs.QS_TRIGGER_SWIPE) {
                Modifier.pointerInput(screenHeightPx, settings.quickSettingsBoxX, settings.quickSettingsBoxY) {
                    var dragTotal = 0f
                    var lastDelta = 0f
                    detectDragGestures(
                        onDragStart = {
                            dragTotal = 0f
                            lastDelta = 0f
                        },
                        onDragEnd = {
                            if (dragTotal > screenHeightPx * 0.14f || lastDelta > 10f) {
                                openQsAnimated()
                            } else {
                                closeQsAnimated()
                            }
                        },
                        onDragCancel = { closeQsAnimated() }
                    ) { change, dragAmount ->
                        change.consume()
                        val delta = if (kotlin.math.abs(dragAmount.y) >= kotlin.math.abs(dragAmount.x)) {
                            dragAmount.y
                        } else {
                            kotlin.math.abs(dragAmount.x) * 0.85f
                        }
                        lastDelta = delta
                        dragTotal = (dragTotal + delta).coerceAtLeast(0f)
                        scope.launch {
                            qsOffsetY.snapTo((-screenHeightPx + dragTotal).coerceIn(-screenHeightPx, 0f))
                        }
                    }
                }
            } else {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    openQsAnimated()
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxWPx = with(density) { (maxWidth - boxW).coerceAtLeast(1.dp).toPx() }
                val maxHPx = with(density) { maxHeight.coerceAtLeast(1.dp).toPx() }
                val offX = (settings.quickSettingsBoxX * maxWPx).roundToInt()
                val offY = (settings.quickSettingsBoxY * maxHPx).roundToInt()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .offset { IntOffset(offX, offY) }
                        .size(width = boxW, height = boxH)
                        .then(triggerModifier)
                )
            }
        }

        // Fake Quick Settings Modal Overlay (follows finger live, strictly in-launcher)
        if (isQsVisible) {
            val qsProgress = ((qsOffsetY.value + screenHeightPx) / screenHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
            QuickSettingsOverlay(
                settings = settings,
                prefs = prefs,
                onOpenLauncherSettings = { isSettingsOpen = true },
                onOpenWeather = { isWeatherOpen = true },
                onOpenEssential = { isEssentialOpen = true },
                onEditQuickNote = { isNoteEditorOpen = true },
                onDragDelta = { delta ->
                    scope.launch {
                        qsOffsetY.snapTo((qsOffsetY.value + delta).coerceIn(-screenHeightPx, 0f))
                    }
                },
                onDragEnd = { velocityY ->
                    if (qsOffsetY.value < -screenHeightPx * 0.22f || velocityY < -600f) {
                        closeQsAnimated()
                    } else {
                        openQsAnimated()
                    }
                },
                onDismiss = { closeQsAnimated() },
                modifier = Modifier
                    .offset { IntOffset(0, qsOffsetY.value.roundToInt()) }
                    .alpha(0.35f + 0.65f * qsProgress)
            )
        }

        // 1. Authentic Nothing OS 4.1 Settings App Overlay
        AnimatedVisibility(
            visible = isSettingsOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + slideInVertically(tween(240)) { it / 16 },
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 16 }
        ) {
            SettingsOverlay(
                settings = settings,
                prefs = prefs,
                allApps = allApps,
                onEditHome = { isEditMode = true },
                onOpenWidgetSheet = { isWidgetPickerOpen = true },
                onOpenGlyphHub = {
                    isSettingsOpen = false
                    isGlyphEditorOpen = true
                },
                onResetLayout = {
                    settings.homeItems.filterIsInstance<HomeItem.ExternalWidget>().forEach { ext ->
                        widgetController.deleteWidgetId(ext.appWidgetId)
                    }
                    selectedItemId = null
                    prefs.resetHomeLayout(appRepository.pickDefaultFavorites(allApps, 20))
                },
                onBack = { isSettingsOpen = false }
            )
        }

        // 2. Nothing Weather App Overlay (OpenWeather + automatic Open-Meteo fallback)
        AnimatedVisibility(
            visible = isWeatherOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + slideInVertically(tween(240)) { it / 16 },
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 16 }
        ) {
            NothingWeatherOverlay(
                settings = settings,
                prefs = prefs,
                onBack = { isWeatherOpen = false }
            )
        }

        // 4. Essential Space App Overlay (Optional media permission + local ML Kit OCR)
        AnimatedVisibility(
            visible = isEssentialOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)) + slideInVertically(tween(240)) { it / 16 },
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)) + slideOutVertically(tween(180)) { it / 16 }
        ) {
            EssentialSpaceOverlay(onBack = { isEssentialOpen = false })
        }

        // Unified Nothing Widgets (56) + Third-Party App Widgets with Visual Previews
        if (isWidgetPickerOpen) {
            UnifiedWidgetPickerDialog(
                gridColumns = settings.gridColumns,
                gridRows = settings.gridRows,
                onSelectBuiltIn = { type ->
                    val newId = prefs.addBuiltInWidget(type, pagerState.currentPage)
                    isWidgetPickerOpen = false
                    if (newId != null && isEditMode) {
                        selectedItemId = newId
                    }
                },
                onSelectExternal = { provider ->
                    isWidgetPickerOpen = false
                    val targetPage = pagerState.currentPage
                    widgetController.requestBindWidget(provider) { appWidgetId, info ->
                        val (spanC, spanR) = calculateRecommendedSpans(
                            info,
                            settings.gridColumns,
                            settings.gridRows
                        )
                        val newId = prefs.addExternalWidget(appWidgetId, targetPage, spanC, spanR)
                        selectedItemId = newId
                    }
                },
                onDismiss = { isWidgetPickerOpen = false }
            )
        }

        // Quick Wallpaper Picker (System + Nothing Presets + Launcher-Only Custom Photo)
        if (isWallpaperQuickSheetOpen) {
            QuickWallpaperDialog(
                selectedPreset = settings.wallpaperPreset,
                onSelectPreset = { preset ->
                    prefs.setWallpaperPreset(preset)
                    isWallpaperQuickSheetOpen = false
                },
                onPickPhoto = {
                    try {
                        quickWallpaperPicker.launch(arrayOf("image/*"))
                    } catch (_: Exception) {
                    }
                },
                onDismiss = { isWallpaperQuickSheetOpen = false }
            )
        }

        // Quick Note Editor
        if (isNoteEditorOpen) {
            QuickNoteEditorDialog(
                initialText = if (settings.quickNoteText == "Tap to write a note") "" else settings.quickNoteText,
                onSave = { text ->
                    prefs.setQuickNoteText(text)
                    isNoteEditorOpen = false
                },
                onDismiss = { isNoteEditorOpen = false }
            )
        }

        if (isGlyphEditorOpen) {
            GlyphEditorOverlay(
                settings = settings,
                prefs = prefs,
                onClose = { isGlyphEditorOpen = false }
            )
        }

        // Expanded Nothing OS Folder Dialog
        expandedFolder?.let { folder ->
            ExpandedFolderDialog(
                folder = folder,
                appsByPackage = appsByPackage,
                settings = settings,
                onLaunchPackage = ::launchAppOrBuiltIn,
                onRename = { newTitle -> prefs.renameFolder(folder.id, newTitle) },
                onRemoveApp = { pkg -> prefs.removeAppFromFolder(folder.id, pkg) },
                onDismiss = { expandedFolderId = null }
            )
        }

        // Standard Home Menu opened by long-pressing empty home screen space
        if (isHomeMenuOpen) {
            val curPage = pagerState.currentPage
            val isMainPage = curPage == settings.mainPage
            val isCurPageEmpty = settings.homeItems.none { it.page == curPage }
            Dialog(onDismissRequest = { isHomeMenuOpen = false }) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "HOME MENU",
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontFamily = NothingDotFont,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HomeEditActionPill(Icons.Default.Widgets, "Widgets", Modifier.weight(1f)) {
                                isHomeMenuOpen = false
                                isWidgetPickerOpen = true
                            }
                            HomeEditActionPill(Icons.Default.Image, "Wallpaper", Modifier.weight(1f)) {
                                isHomeMenuOpen = false
                                isWallpaperQuickSheetOpen = true
                            }
                            HomeEditActionPill(Icons.Default.Settings, "Settings", Modifier.weight(1f)) {
                                isHomeMenuOpen = false
                                isSettingsOpen = true
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = colors.hairline)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Page ${curPage + 1} / ${settings.pageCount}" + if (isMainPage) " · Main" else "",
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isMainPage) {
                                    TextButton(onClick = { prefs.setMainPage(curPage) }) {
                                        Text("Set Main", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                                TextButton(onClick = {
                                    val newIdx = settings.pageCount
                                    prefs.addPage()
                                    isHomeMenuOpen = false
                                    scope.launch { pagerState.animateScrollToPage(newIdx) }
                                }) {
                                    Text("+ Page", color = colors.red, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                }
                                if (settings.pageCount > 1 && isCurPageEmpty) {
                                    TextButton(onClick = {
                                        val removedWidgetIds = prefs.deletePage(curPage)
                                        removedWidgetIds.forEach { widgetController.deleteWidgetId(it) }
                                        isHomeMenuOpen = false
                                        scope.launch {
                                            pagerState.animateScrollToPage((curPage - 1).coerceAtLeast(0))
                                        }
                                    }) {
                                        Text("Remove page", color = colors.red, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    }
                                }
                            }
                        }
                        TextButton(
                            onClick = { isHomeMenuOpen = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Close", color = colors.muted, fontFamily = NothingSansFont)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniEditPill(
    icon: ImageVector?,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) colors.red else colors.surface)
            .then(if (!active && colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(16.dp)) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(icon, label, tint = if (active) colors.onRed else colors.onSurface, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(label, color = if (active) colors.onRed else colors.onSurface, fontSize = 10.sp, fontFamily = NothingDotFont)
    }
}

@Composable
private fun HomeEditActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(22.dp)) else Modifier)
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Icon(icon, label, tint = colors.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun QuickWallpaperDialog(
    selectedPreset: String,
    onSelectPreset: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("WALLPAPER", color = colors.onSurface, fontSize = 18.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                Text("Use System wallpaper or launcher-only background", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        LauncherPrefs.WALLPAPER_SYSTEM to "System",
                        LauncherPrefs.WALLPAPER_GLASS to "Glass",
                        LauncherPrefs.WALLPAPER_DOTS to "Dots",
                        LauncherPrefs.WALLPAPER_OLED to if (colors.isLight) "White" else "Black"
                    ).forEach { (id, label) ->
                        val active = id == selectedPreset
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) colors.red else colors.surfaceElevated)
                                .clickable { onSelectPreset(id) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(label, color = if (active) colors.onRed else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surfaceElevated)
                        .clickable { onPickPhoto() }
                        .padding(vertical = 13.dp)
                ) {
                    Text("Pick custom photo (launcher-only)", color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont)
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) { Text("Close", color = colors.muted, fontFamily = NothingSansFont) }
                }
            }
        }
    }
}

@Composable
private fun QuickNoteEditorDialog(
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    var text by remember { mutableStateOf(initialText) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("QUICK NOTE", color = colors.onSurface, fontSize = 17.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= 120) text = it },
                    cursorBrush = SolidColor(colors.red),
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingDotFont),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text("Type a reminder...", color = colors.muted, fontSize = 14.sp, fontFamily = NothingSansFont)
                        inner()
                    }
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = colors.muted, fontFamily = NothingSansFont) }
                    TextButton(onClick = { onSave(text) }) { Text("Save", color = colors.red, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun LauncherWallpaperLayer(
    preset: String,
    isLight: Boolean,
    customBitmap: Bitmap?,
    dimAlpha: Float
) {
    when {
        preset == LauncherPrefs.WALLPAPER_SYSTEM -> {
            // Transparent so the real Android system / live wallpaper shines through!
            if (dimAlpha > 0f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
            }
        }
        preset == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null -> {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (dimAlpha > 0f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
            }
        }
        preset == LauncherPrefs.WALLPAPER_GLASS -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (isLight) {
                    // Authentic Nothing Light Ceramic Glass wallpaper
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFF5F5F8), Color(0xFFE5E6EC), Color(0xFFF1F1F5))))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFDCDDE6), Color.Transparent),
                            center = Offset(size.width * 0.62f, size.height * 0.36f),
                            radius = size.minDimension * 0.68f
                        ),
                        radius = size.minDimension * 0.68f,
                        center = Offset(size.width * 0.62f, size.height * 0.36f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFD2D4DF), Color(0xFFE8E9F0), Color.Transparent),
                            center = Offset(size.width * 0.32f, size.height * 0.72f),
                            radius = size.minDimension * 0.56f
                        ),
                        radius = size.minDimension * 0.56f,
                        center = Offset(size.width * 0.32f, size.height * 0.72f)
                    )
                } else {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1013), Color(0xFF1F2227), Color(0xFF0A0B0D))))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF5A5F68), Color(0xFF23262B), Color.Transparent),
                            center = Offset(size.width * 0.62f, size.height * 0.36f),
                            radius = size.minDimension * 0.68f
                        ),
                        radius = size.minDimension * 0.68f,
                        center = Offset(size.width * 0.62f, size.height * 0.36f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF42464E), Color(0xFF17191D), Color.Transparent),
                            center = Offset(size.width * 0.32f, size.height * 0.72f),
                            radius = size.minDimension * 0.56f
                        ),
                        radius = size.minDimension * 0.56f,
                        center = Offset(size.width * 0.32f, size.height * 0.72f)
                    )
                }
            }
        }
        preset == LauncherPrefs.WALLPAPER_DOTS -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = if (isLight) Color(0xFFF3F3F6) else Color(0xFF0B0B0D))
                val spacing = 22.dp.toPx()
                val dotRadius = 1.2.dp.toPx()
                val dotColor = if (isLight) Color.Black.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.08f)
                var y = spacing
                while (y < size.height) {
                    var x = spacing
                    while (x < size.width) {
                        drawCircle(dotColor, dotRadius, Offset(x, y))
                        x += spacing
                    }
                    y += spacing
                }
            }
        }
        else -> Box(Modifier.fillMaxSize().background(if (isLight) Color(0xFFF7F7FA) else NothingPalette.Black))
    }
}

private fun decodeSampledWallpaper(path: String?): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val maxDim = 1600
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (_: Exception) {
        null
    }
}
