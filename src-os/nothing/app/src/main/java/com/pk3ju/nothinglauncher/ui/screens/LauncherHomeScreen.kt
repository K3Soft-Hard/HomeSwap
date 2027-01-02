package com.pk3ju.nothinglauncher.ui.screens

import android.appwidget.AppWidgetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.draw.blur
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.filled.Search
import com.pk3ju.nothinglauncher.data.BuiltInWidgetType
import com.pk3ju.nothinglauncher.ui.components.ExpandableWidgetModal
import kotlinx.coroutines.delay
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

    val safePageCount = settings.pageCount.coerceAtLeast(1)
    val isLooping = settings.loopHomePages && safePageCount > 1
    val pagerState = androidx.compose.runtime.key(isLooping) {
        rememberPagerState(
            initialPage = if (isLooping) {
                safePageCount * 500 + settings.mainPage.coerceIn(0, safePageCount - 1)
            } else {
                settings.mainPage.coerceIn(0, safePageCount - 1)
            },
            pageCount = { if (isLooping) safePageCount * 1000 else safePageCount }
        )
    }
    val currentLogicalPage = pagerState.currentPage % safePageCount

    suspend fun animateToLogicalPage(targetLogical: Int) {
        val clamped = targetLogical.coerceIn(0, safePageCount - 1)
        if (!isLooping) {
            pagerState.animateScrollToPage(clamped)
        } else {
            val cur = pagerState.currentPage
            val curMod = cur % safePageCount
            var delta = clamped - curMod
            if (delta > safePageCount / 2) delta -= safePageCount
            if (delta < -safePageCount / 2) delta += safePageCount
            pagerState.animateScrollToPage((cur + delta).coerceIn(0, safePageCount * 1000 - 1))
        }
    }

    var isEditMode by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var isDraggingGridItem by remember { mutableStateOf(false) }
    var isOverRemoveZone by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isWeatherOpen by remember { mutableStateOf(false) }
    var isEssentialOpen by remember { mutableStateOf(false) }
    var isWidgetPickerOpen by remember { mutableStateOf(false) }
    var isWallpaperQuickSheetOpen by remember { mutableStateOf(false) }
    var showHomeLongPressMenu by remember { mutableStateOf(false) }
    var isWallpaperStudioOpen by remember { mutableStateOf(false) }
    var isCustomisationHubOpen by remember { mutableStateOf(false) }
    var isThemesOpen by remember { mutableStateOf(false) }
    var settingsInitialSection by remember { mutableStateOf("hub") }
    var drawerForceSearch by remember { mutableStateOf(false) }
    var expandedWidgetPair by remember { mutableStateOf<Pair<BuiltInWidgetType, String>?>(null) }
    var isNoteEditorOpen by remember { mutableStateOf(false) }
    var isGlyphEditorOpen by remember { mutableStateOf(false) }
    var isGlyphTimerDialogOpen by remember { mutableStateOf(false) }
    var isCommunityOpen by remember { mutableStateOf(false) }
    var isPlaygroundOpen by remember { mutableStateOf(false) }
    var pendingDeletePage by remember { mutableStateOf<Int?>(null) }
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
        DeviceMediaCache.getOrLoad(context, limit = 32)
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
        prefs.incrementAppUsage(packageName)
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
            AppRepository.NOTHING_COMMUNITY_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isCommunityOpen = true
            }
            AppRepository.NOTHING_PLAYGROUND_PACKAGE -> {
                isEditMode = false
                selectedItemId = null
                isPlaygroundOpen = true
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

        fun openDrawerWithSearch() {
            drawerForceSearch = true
            openDrawerAnimated()
        }

        fun closeDrawerAnimated() {
            dockReplaceSlot = null
            drawerForceSearch = false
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
                showHomeLongPressMenu ||
                isWallpaperStudioOpen ||
                isCustomisationHubOpen ||
                isThemesOpen ||
                expandedWidgetPair != null ||
                selectedItemId != null ||
                isWidgetPickerOpen ||
                isWallpaperQuickSheetOpen ||
                isNoteEditorOpen ||
                isGlyphEditorOpen ||
                isGlyphTimerDialogOpen ||
                isCommunityOpen ||
                isPlaygroundOpen ||
                isSettingsOpen ||
                isWeatherOpen ||
                isEssentialOpen ||
                isQsVisible ||
                isDrawerVisible ||
                pendingDeletePage != null ||
                expandedFolderId != null ||
                currentLogicalPage != settings.mainPage
        ) {
            when {
                pendingDeletePage != null -> pendingDeletePage = null
                expandedWidgetPair != null -> expandedWidgetPair = null
                expandedFolderId != null -> expandedFolderId = null
                isNoteEditorOpen -> isNoteEditorOpen = false
                isGlyphTimerDialogOpen -> isGlyphTimerDialogOpen = false
                isGlyphEditorOpen -> isGlyphEditorOpen = false
                isCommunityOpen -> isCommunityOpen = false
                isPlaygroundOpen -> isPlaygroundOpen = false
                isThemesOpen -> isThemesOpen = false
                isWallpaperStudioOpen -> isWallpaperStudioOpen = false
                isCustomisationHubOpen -> isCustomisationHubOpen = false
                isWallpaperQuickSheetOpen -> isWallpaperQuickSheetOpen = false
                isWidgetPickerOpen -> isWidgetPickerOpen = false
                isWeatherOpen -> isWeatherOpen = false
                isEssentialOpen -> isEssentialOpen = false
                isQsVisible -> closeQsAnimated()
                isSettingsOpen -> isSettingsOpen = false
                isDrawerVisible -> closeDrawerAnimated()
                showHomeLongPressMenu -> showHomeLongPressMenu = false
                selectedItemId != null -> selectedItemId = null
                isEditMode -> isEditMode = false
                currentLogicalPage != settings.mainPage -> {
                    scope.launch { animateToLogicalPage(settings.mainPage) }
                }
            }
        }

        // Background Wallpaper Layer (supports System Wallpaper, Nothing Presets, Atmosphere blur, and Glass fluted effect)
        LauncherWallpaperLayer(
            preset = settings.wallpaperPreset,
            isLight = settings.isLightTheme,
            customBitmap = wallpaperBitmap,
            dimAlpha = settings.wallpaperDimAlpha,
            atmosphere = settings.wallpaperAtmosphere,
            glass = settings.wallpaperGlass,
            wallpaperScale = settings.wallpaperScale,
            wallpaperOffsetX = settings.wallpaperOffsetX,
            wallpaperOffsetY = settings.wallpaperOffsetY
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
                                if (settings.pageCount > 1 && (isLooping || currentLogicalPage > 0)) {
                                    MiniEditPill(
                                        icon = null,
                                        label = "‹ PG",
                                        active = false,
                                        onClick = {
                                            val target = (currentLogicalPage - 1 + safePageCount) % safePageCount
                                            prefs.moveItemToPage(selectedHomeItem.id, target)
                                            scope.launch { animateToLogicalPage(target) }
                                        }
                                    )
                                }
                                if (settings.pageCount > 1 && (isLooping || currentLogicalPage < settings.pageCount - 1)) {
                                    MiniEditPill(
                                        icon = null,
                                        label = "PG ›",
                                        active = false,
                                        onClick = {
                                            val target = (currentLogicalPage + 1) % safePageCount
                                            prefs.moveItemToPage(selectedHomeItem.id, target)
                                            scope.launch { animateToLogicalPage(target) }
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
                                val isMain = currentLogicalPage == settings.mainPage
                                MiniEditPill(
                                    icon = Icons.Default.Home,
                                    label = if (isMain) "MAIN" else "SET MAIN",
                                    active = isMain,
                                    onClick = { prefs.setMainPage(currentLogicalPage) }
                                )
                                MiniEditPill(
                                    icon = Icons.Default.Add,
                                    label = "PAGE",
                                    active = false,
                                    onClick = {
                                        val newPageIdx = settings.pageCount
                                        prefs.addPage()
                                        scope.launch { animateToLogicalPage(newPageIdx) }
                                    }
                                )
                                val canDeletePage = settings.pageCount > 1
                                MiniEditPill(
                                    icon = Icons.Default.DeleteOutline,
                                    label = "Delete",
                                    active = false,
                                    onClick = {
                                        if (canDeletePage) {
                                            pendingDeletePage = currentLogicalPage
                                        }
                                    }
                                )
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
                                    isEditMode = true
                                }
                            )
                        }
                )
            }

            // Multi-Page HorizontalPager with Zoom-Out Frame in Edit Mode + Direct Drag & Resize
            val homeZoomScale by animateFloatAsState(
                targetValue = if (isEditMode) 0.90f else 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                label = "homeZoom"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = homeZoomScale
                        scaleY = homeZoomScale
                    }
                    .then(
                        if (isEditMode) {
                            Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                                .background(colors.onSurface.copy(alpha = 0.03f))
                        } else {
                            Modifier
                        }
                    )
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isDraggingGridItem,
                    modifier = Modifier.fillMaxSize()
                ) { virtualPage ->
                    val pageIndex = virtualPage % safePageCount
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
                            if (isEditMode) {
                                isEditMode = false
                            } else {
                                showHomeLongPressMenu = true
                            }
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
                            if (direction > 0 && pageIndex == settings.pageCount - 1 && !isLooping && settings.pageCount < 10) {
                                val newPageIdx = settings.pageCount
                                prefs.addPage()
                                prefs.moveItemToPage(itemId, newPageIdx)
                                selectedItemId = itemId
                                scope.launch { pagerState.animateScrollToPage(newPageIdx) }
                            } else {
                                val target = if (isLooping) {
                                    (pageIndex + direction + safePageCount) % safePageCount
                                } else {
                                    (pageIndex + direction).coerceIn(0, (settings.pageCount - 1).coerceAtLeast(0))
                                }
                                if (target != pageIndex) {
                                    prefs.moveItemToPage(itemId, target)
                                    selectedItemId = itemId
                                    scope.launch {
                                        val nextVirtual = (virtualPage + direction).coerceIn(0, (if (isLooping) safePageCount * 1000 else safePageCount) - 1)
                                        pagerState.animateScrollToPage(nextVirtual)
                                    }
                                }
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
                        onOpenGlyphEditor = { isGlyphEditorOpen = true },
                        onGlyphWidgetTap = { widgetId, curDesign ->
                            when (settings.glyphTapAction) {
                                LauncherPrefs.GLYPH_TAP_NONE -> Unit
                                LauncherPrefs.GLYPH_TAP_NEXT -> {
                                    val list = settings.glyphDesigns
                                    if (list.isNotEmpty()) {
                                        val idx = list.indexOfFirst { it.id == curDesign.id }
                                        val next = list[(idx + 1) % list.size]
                                        prefs.setWidgetGlyph(widgetId, next.id)
                                    }
                                }
                                LauncherPrefs.GLYPH_TAP_TIMER -> isGlyphTimerDialogOpen = true
                                LauncherPrefs.GLYPH_TAP_APP -> {
                                    if (settings.glyphTapAppPackage.isNotBlank()) {
                                        launchAppOrBuiltIn(settings.glyphTapAppPackage)
                                    } else {
                                        isGlyphEditorOpen = true
                                    }
                                }
                                else -> isGlyphEditorOpen = true
                            }
                        },
                        onSetWidgetGlyph = prefs::setWidgetGlyph,
                        onExpandWidget = { wType, wId -> expandedWidgetPair = wType to wId }
                    )
                }
            }

            // Page Indicator Dots (long-pressing this strip toggles zoomed-out Edit Frame even on full pages!)
            if (settings.showPageIndicator || isEditMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedItemId = null
                                    isEditMode = !isEditMode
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
                            val isCurrent = idx == currentLogicalPage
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
            } else {
                Spacer(modifier = Modifier.height(8.dp))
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
                    var dockActionSlotApp by remember { mutableStateOf<Pair<Int, AppInfo>?>(null) }
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        val baseDockDp = if (settings.dockSlots >= 6) 50.dp else if (settings.dockSlots == 5) 54.dp else 58.dp
                        val dockIconSize = (baseDockDp * settings.dockScale * settings.iconScale).coerceIn(36.dp, 66.dp)
                        dockApps.forEachIndexed { slotIdx, app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = settings.monochromeIcons,
                                iconStyleMode = settings.iconStyleMode,
                                circleShape = settings.circleIcons,
                                showLabel = false,
                                iconSize = dockIconSize,
                                onClick = { launchAppOrBuiltIn(app.packageName) },
                                onLongClick = { dockActionSlotApp = slotIdx to app }
                            )
                        }
                        if (isEditMode && dockApps.size < settings.dockSlots) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(dockIconSize)
                                    .clip(CircleShape)
                                    .background(colors.surface.copy(alpha = 0.7f))
                                    .border(1.dp, colors.hairline, CircleShape)
                                    .clickable {
                                        dockReplaceSlot = dockApps.size
                                        openDrawerAnimated()
                                    }
                            ) {
                                Icon(Icons.Default.Add, "Add to dock", tint = colors.onSurface, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    dockActionSlotApp?.let { (slotIdx, dApp) ->
                        AlertDialog(
                            onDismissRequest = { dockActionSlotApp = null },
                            containerColor = colors.surface,
                            titleContentColor = colors.onSurface,
                            title = {
                                Text(
                                    text = dApp.label,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp
                                )
                            },
                            text = {
                                Column {
                                    TextButton(
                                        onClick = {
                                            dockActionSlotApp = null
                                            dockReplaceSlot = slotIdx
                                            openDrawerAnimated()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Replace dock app", color = colors.onSurface, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                                    }
                                    TextButton(
                                        onClick = {
                                            dockActionSlotApp = null
                                            prefs.removeFromDock(dApp.packageName)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Remove from dock", color = colors.red, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                                    }
                                    if (!AppRepository.isBuiltIn(dApp.packageName)) {
                                        TextButton(
                                            onClick = {
                                                dockActionSlotApp = null
                                                SafeIntents.openAppInfo(context, dApp.packageName)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("App info", color = colors.onSurface, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { dockActionSlotApp = null }) {
                                    Text("Cancel", color = colors.muted, fontFamily = NothingSansFont)
                                }
                            }
                        )
                    }

                    // Dock Search Bar: App search (Nothing magnifying glass pill) or Google search
                    if (settings.showDockSearchBar) {
                        Spacer(Modifier.height(10.dp))
                        if (settings.searchBarMode == LauncherPrefs.SEARCH_MODE_GOOGLE) {
                            SystemGoogleDockWidget(
                                savedWidgetId = settings.dockQsbWidgetId,
                                widgetController = widgetController,
                                onWidgetIdBound = prefs::setDockQsbWidgetId
                            )
                        } else {
                            NothingDockAppSearchPill(
                                onClick = { openDrawerWithSearch() }
                            )
                        }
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
                isDrawerOpen = isDrawerVisible,
                forceFocusSearch = drawerForceSearch,
                pickModeLabel = if (dockReplaceSlot != null) "Select dock app" else null,
                onToggleViewMode = prefs::setDrawerGridMode,
                onToggleSortMode = prefs::setDrawerSortMode,
                onLaunchPackage = ::launchAppOrBuiltIn,
                onAddToHome = { pkg -> prefs.addAppToPage(pkg, currentLogicalPage) },
                onToggleDock = { pkg, inDock ->
                    if (inDock) prefs.removeFromDock(pkg) else prefs.addToDock(pkg, appsByPackage.keys)
                },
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
                onOpenDrawerSettings = {
                    settingsInitialSection = "app_drawer"
                    isSettingsOpen = true
                },
                onDismiss = { closeDrawerAnimated() },
                modifier = Modifier
                    .offset { IntOffset(0, drawerOffsetY.value.roundToInt()) }
                    .graphicsLayer {
                        val s = 0.96f + 0.04f * progress
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + 0.65f * progress
                    }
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
                onOpenGlyph = { isGlyphEditorOpen = true },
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

        // Authentic Nothing OS Hold-to-Edit Menu: 3 separate stacked full-pill dark buttons over dimmed home screen
        AnimatedVisibility(
            visible = showHomeLongPressMenu,
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showHomeLongPressMenu = false }
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    HomeLongPressPillButton(
                        icon = Icons.Default.Tune,
                        label = "Home settings",
                        staggerIndex = 0,
                        onClick = {
                            showHomeLongPressMenu = false
                            isSettingsOpen = true
                        }
                    )
                    HomeLongPressPillButton(
                        icon = Icons.Default.Widgets,
                        label = "Widgets",
                        staggerIndex = 1,
                        onClick = {
                            showHomeLongPressMenu = false
                            isWidgetPickerOpen = true
                        }
                    )
                    HomeLongPressPillButton(
                        icon = Icons.Default.Image,
                        label = "Customisation",
                        staggerIndex = 2,
                        onClick = {
                            showHomeLongPressMenu = false
                            isCustomisationHubOpen = true
                        }
                    )
                    HomeLongPressPillButton(
                        icon = Icons.Default.CenterFocusWeak,
                        label = "Arrange",
                        staggerIndex = 3,
                        onClick = {
                            showHomeLongPressMenu = false
                            isEditMode = true
                        }
                    )
                }
            }
        }

        // Customisation Hub screen (Home screen customisation)
        AnimatedVisibility(
            visible = isCustomisationHubOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)) + slideInVertically(tween(220)) { it / 16 },
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)) + slideOutVertically(tween(160)) { it / 16 }
        ) {
            CustomisationHubOverlay(
                settings = settings,
                prefs = prefs,
                customBitmap = wallpaperBitmap,
                onOpenWallpaperStudio = { isWallpaperStudioOpen = true },
                onOpenThemes = { isThemesOpen = true },
                onOpenLayoutSettings = {
                    settingsInitialSection = "launcher"
                    isSettingsOpen = true
                },
                onPickCustomPhoto = { quickWallpaperPicker.launch(arrayOf("image/*")) },
                onBack = { isCustomisationHubOpen = false }
            )
        }

        // Dedicated Themes screen (Lucent / Classic / Dynamic, Dark theme, Colour, Home-only icons)
        AnimatedVisibility(
            visible = isThemesOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)) + slideInVertically(tween(220)) { it / 16 },
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)) + slideOutVertically(tween(160)) { it / 16 }
        ) {
            ThemesOverlay(
                settings = settings,
                prefs = prefs,
                customBitmap = wallpaperBitmap,
                onBack = { isThemesOpen = false }
            )
        }

        // Expandable Animated Widget Modal (Timer, Focus/Pomodoro, Stopwatch)
        ExpandableWidgetModal(
            visible = expandedWidgetPair != null,
            widgetType = expandedWidgetPair?.first,
            widgetId = expandedWidgetPair?.second.orEmpty(),
            onDismiss = { expandedWidgetPair = null }
        )

        // Dedicated "Set wallpaper on" screen (Home screen only, Atmosphere & Glass toggles)
        AnimatedVisibility(
            visible = isWallpaperStudioOpen,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)) + slideInVertically(tween(220)) { it / 16 },
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)) + slideOutVertically(tween(160)) { it / 16 }
        ) {
            WallpaperStudioOverlay(
                settings = settings,
                prefs = prefs,
                customBitmap = wallpaperBitmap,
                onPickCustomPhoto = { quickWallpaperPicker.launch(arrayOf("image/*")) },
                onEditHomeLayout = { isEditMode = true },
                onBack = { isWallpaperStudioOpen = false }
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
                initialSection = settingsInitialSection,
                onEditHome = { isEditMode = true },
                onOpenWidgetSheet = { isWidgetPickerOpen = true },
                onOpenGlyphHub = {
                    isSettingsOpen = false
                    settingsInitialSection = "hub"
                    isGlyphEditorOpen = true
                },
                onResetLayout = {
                    settings.homeItems.filterIsInstance<HomeItem.ExternalWidget>().forEach { ext ->
                        widgetController.deleteWidgetId(ext.appWidgetId)
                    }
                    selectedItemId = null
                    prefs.resetHomeLayout(appRepository.pickDefaultFavorites(allApps, 20))
                },
                onBack = {
                    isSettingsOpen = false
                    settingsInitialSection = "hub"
                }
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
                    val newId = prefs.addBuiltInWidget(type, currentLogicalPage)
                    isWidgetPickerOpen = false
                    if (newId != null && isEditMode) {
                        selectedItemId = newId
                    }
                },
                onSelectExternal = { provider ->
                    isWidgetPickerOpen = false
                    val targetPage = currentLogicalPage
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
                allApps = allApps,
                onClose = { isGlyphEditorOpen = false }
            )
        }

        if (isGlyphTimerDialogOpen) {
            GlyphCountdownDialog(
                settings = settings,
                prefs = prefs,
                onDismiss = { isGlyphTimerDialogOpen = false }
            )
        }

        if (isCommunityOpen) {
            InLauncherWebAppOverlay(
                title = "Community",
                url = "https://nothing.community",
                onClose = { isCommunityOpen = false }
            )
        }

        if (isPlaygroundOpen) {
            InLauncherWebAppOverlay(
                title = "Playground",
                url = "https://playground.nothing.tech",
                onClose = { isPlaygroundOpen = false }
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

        // Confirmation Dialog before deleting a Home Screen page
        val delPageIdx = pendingDeletePage
        if (delPageIdx != null) {
            val itemCountOnPage = settings.homeItems.count { it.page == delPageIdx }
            AlertDialog(
                onDismissRequest = { pendingDeletePage = null },
                containerColor = colors.surface,
                titleContentColor = colors.onSurface,
                textContentColor = colors.muted,
                title = {
                    Text(
                        text = "Delete page ${delPageIdx + 1}?",
                        fontFamily = NothingDotFont,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Text(
                        text = if (itemCountOnPage > 0) {
                            "This page has $itemCountOnPage item(s). Deleting it will remove them from your home screen."
                        } else {
                            "Remove this empty home screen page?"
                        },
                        fontFamily = NothingSansFont,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDeletePage = null
                            val removedIds = prefs.deletePage(delPageIdx)
                            removedIds.forEach { wid -> widgetController.deleteWidgetId(wid) }
                            val targetPage = (delPageIdx - 1).coerceAtLeast(0)
                            scope.launch { animateToLogicalPage(targetPage) }
                        }
                    ) {
                        Text("Delete", color = colors.red, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeletePage = null }) {
                        Text("Cancel", color = colors.muted, fontFamily = NothingSansFont)
                    }
                }
            )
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
private fun NothingDockAppSearchPill(
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "dockSearchScale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 18.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search apps",
            tint = colors.onSurface,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Search",
            color = colors.muted,
            fontSize = 14.sp,
            fontFamily = NothingSansFont
        )
    }
}

@Composable
private fun HomeLongPressPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    staggerIndex: Int = 0,
    onClick: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(staggerIndex * 36L)
        visible = true
    }
    val enterScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "pillEnterScale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(160),
        label = "pillEnterAlpha"
    )
    val enterOffsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "pillEnterY"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "pillPressScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = enterScale * pressScale
                scaleY = enterScale * pressScale
                alpha = enterAlpha
                translationY = enterOffsetY
            }
            .clip(CircleShape)
            .background(Color(0xFF181818))
            .border(1.dp, Color(0xFF2C2C2C), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 20.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(20.dp)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun LauncherWallpaperLayer(
    preset: String,
    isLight: Boolean,
    customBitmap: Bitmap?,
    dimAlpha: Float,
    atmosphere: Boolean = false,
    glass: Boolean = false,
    wallpaperScale: Float = 1f,
    wallpaperOffsetX: Float = 0f,
    wallpaperOffsetY: Float = 0f
) {
    val stripeWidthDp = 14f
    val oddStripesShape = remember(stripeWidthDp) { flutedOddStripesShape(stripeWidthDp) }
    val sysBitmap = if (preset == LauncherPrefs.WALLPAPER_SYSTEM && (atmosphere || glass)) {
        rememberSystemWallpaperBitmap(atmosphere || glass)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: sharp (or full-brightness Atmosphere blur — NO darkening)
        LauncherWallpaperContent(
            preset = preset,
            isLight = isLight,
            customBitmap = customBitmap,
            systemBitmap = sysBitmap,
            dimAlpha = dimAlpha,
            blurDp = if (atmosphere) 28f else 0f,
            wallpaperScale = wallpaperScale,
            wallpaperOffsetX = wallpaperOffsetX,
            wallpaperOffsetY = wallpaperOffsetY
        )

        // Glass layer: alternating vertical fluted-glass stripes styled like soft, subtle liquid glass
        if (glass) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(oddStripesShape)
            ) {
                LauncherWallpaperContent(
                    preset = preset,
                    isLight = isLight,
                    customBitmap = customBitmap,
                    systemBitmap = sysBitmap,
                    dimAlpha = dimAlpha,
                    blurDp = if (atmosphere) 32f else 12f,
                    wallpaperScale = wallpaperScale,
                    wallpaperOffsetX = wallpaperOffsetX,
                    wallpaperOffsetY = wallpaperOffsetY
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            )
                        )
                )
            }
            FlutedGlassStripeHighlights(
                stripeWidthDp = stripeWidthDp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LauncherWallpaperContent(
    preset: String,
    isLight: Boolean,
    customBitmap: Bitmap?,
    systemBitmap: Bitmap? = null,
    dimAlpha: Float,
    blurDp: Float,
    wallpaperScale: Float = 1f,
    wallpaperOffsetX: Float = 0f,
    wallpaperOffsetY: Float = 0f
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (blurDp > 0f) Modifier.blur(blurDp.dp) else Modifier)
    ) {
        when {
            preset == LauncherPrefs.WALLPAPER_SYSTEM -> {
                if (systemBitmap != null && blurDp > 0f) {
                    CroppableWallpaperImage(
                        bitmap = systemBitmap,
                        blurDp = blurDp,
                        wallpaperScale = 1f,
                        wallpaperOffsetX = 0f,
                        wallpaperOffsetY = 0f
                    )
                }
                if (dimAlpha > 0f) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
                }
            }
            preset == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null -> {
                CroppableWallpaperImage(
                    bitmap = customBitmap,
                    blurDp = blurDp,
                    wallpaperScale = wallpaperScale,
                    wallpaperOffsetX = wallpaperOffsetX,
                    wallpaperOffsetY = wallpaperOffsetY
                )
                if (dimAlpha > 0f) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
                }
            }
            preset == LauncherPrefs.WALLPAPER_GLASS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isLight) {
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

@Composable
private fun InLauncherWebAppOverlay(
    title: String,
    url: String,
    onClose: () -> Unit
) {
    val colors = NothingTheme.colors
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val handleBack: () -> Unit = {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    BackHandler(onBack = handleBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(colors.background)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = handleBack)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    color = colors.onSurface,
                    fontSize = 14.sp,
                    fontFamily = NothingDotFont
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable(onClick = onClose)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = colors.hairline)

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    this.settings.javaScriptEnabled = true
                    this.settings.domStorageEnabled = true
                    this.settings.loadWithOverviewMode = true
                    this.settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false
                    }
                    loadUrl(url)
                    webViewRef = this
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}
