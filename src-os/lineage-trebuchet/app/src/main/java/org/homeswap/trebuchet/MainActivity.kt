package org.homeswap.trebuchet

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.homeswap.trebuchet.data.AppEntry
import org.homeswap.trebuchet.data.AppRepository
import org.homeswap.trebuchet.data.AppWidgetHomeItem
import org.homeswap.trebuchet.data.LauncherPreferences
import org.homeswap.trebuchet.ui.drawer.AppDrawerOverlay
import org.homeswap.trebuchet.ui.home.HomeScreen
import org.homeswap.trebuchet.ui.home.TrebuchetWallpaper
import org.homeswap.trebuchet.ui.quicksettings.QuickSettingsOverlay
import org.homeswap.trebuchet.ui.settings.PixelSettingsHub
import org.homeswap.trebuchet.ui.theme.PixelHomeTheme
import org.homeswap.trebuchet.util.BiometricLockHelper
import org.homeswap.trebuchet.util.LauncherWidgetHost
import org.homeswap.trebuchet.util.SafeIntents
import org.homeswap.trebuchet.util.WallpaperHelper

class MainActivity : ComponentActivity() {

    private lateinit var preferences: LauncherPreferences
    private lateinit var appRepository: AppRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = LauncherPreferences(this)
        appRepository = AppRepository(this, lifecycleScope)

        setContent {
            DisposableEffect(Unit) {
                appRepository.start()
                onDispose { appRepository.stop() }
            }

            TrebuchetRoot(
                preferences = preferences,
                appRepository = appRepository,
            )
        }
    }
}

@Composable
private fun TrebuchetRoot(
    preferences: LauncherPreferences,
    appRepository: AppRepository,
) {
    val context = LocalContext.current
    val launcherWidgetHost = remember(context) { LauncherWidgetHost(context) }
    val settings by preferences.settings.collectAsState()
    val allApps by appRepository.apps.collectAsState()
    val isLoaded by appRepository.isLoaded.collectAsState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Populate clean default dock + home favorites on first launch or after Reset Home Layout
    LaunchedEffect(isLoaded, settings.hasInitializedDefaults, allApps) {
        if (isLoaded && !settings.hasInitializedDefaults && allApps.isNotEmpty()) {
            val realApps = allApps.filterNot { it.isBuiltInSettings }
            val dockDefaults = pickDefaultDockApps(realApps)
            val dockSet = dockDefaults.toSet()
            val homeDefaults = realApps
                .filterNot { it.key in dockSet }
                .take(settings.gridColumns * 2)
                .map { it.key }
            preferences.initializeDefaultLayoutIfNeeded(
                homeKeys = homeDefaults,
                dockKeys = dockDefaults,
            )
        }
    }

    LaunchedEffect(settings.allowHomeRotation) {
        (context as? Activity)?.requestedOrientation = if (settings.allowHomeRotation) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    var showSettings by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var focusDrawerSearch by remember { mutableStateOf(false) }
    var pendingCredentialAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val drawerProgress = remember { Animatable(0f) }
    val swipeRangePx = with(density) { 320.dp.toPx() }
    val commitThreshold = with(density) { 88.dp.toPx() } / swipeRangePx

    val biometricFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val action = pendingCredentialAction
        pendingCredentialAction = null
        if (result.resultCode == Activity.RESULT_OK) {
            action?.invoke()
        }
    }

    fun launchWithLockCheck(app: AppEntry) {
        if (app.key in settings.lockedApps) {
            val openAction = {
                SafeIntents.launchApp(context, app.packageName, app.activityName)
            }
            pendingCredentialAction = openAction
            BiometricLockHelper.authenticate(
                activity = context as? Activity,
                title = "Unlock ${app.label}",
                subtitle = "Verify identity to open ${app.label}",
                fallbackIntentLauncher = { intent -> biometricFallbackLauncher.launch(intent) },
                onSuccess = {
                    pendingCredentialAction = null
                    openAction()
                },
                onError = { pendingCredentialAction = null },
            )
        } else {
            SafeIntents.launchApp(context, app.packageName, app.activityName)
        }
    }

    fun toggleLockWithBiometricCheck(app: AppEntry) {
        if (app.key in settings.lockedApps) {
            val unlockAction = { preferences.toggleLockedApp(app.key) }
            pendingCredentialAction = unlockAction
            BiometricLockHelper.authenticate(
                activity = context as? Activity,
                title = "Unlock ${app.label}",
                subtitle = "Verify identity to remove app lock",
                fallbackIntentLauncher = { intent -> biometricFallbackLauncher.launch(intent) },
                onSuccess = {
                    pendingCredentialAction = null
                    unlockAction()
                },
                onError = { pendingCredentialAction = null },
            )
        } else {
            preferences.toggleLockedApp(app.key)
        }
    }

    PixelHomeTheme {
        val visibleApps = remember(allApps, settings.hiddenApps) {
            if (settings.hiddenApps.isEmpty()) allApps else allApps.filterNot { it.key in settings.hiddenApps }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(800f) }
            val qsOffsetY = remember(screenHeightPx) { Animatable(-screenHeightPx) }

            fun openDrawer(focusSearch: Boolean) {
                focusDrawerSearch = focusSearch
                scope.launch {
                    drawerProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                    )
                }
            }

            fun closeDrawer() {
                focusDrawerSearch = false
                scope.launch {
                    drawerProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                    )
                }
            }

            fun openQuickSettings() {
                scope.launch {
                    qsOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                }
            }

            fun closeQuickSettings() {
                scope.launch {
                    qsOffsetY.animateTo(-screenHeightPx, spring(stiffness = Spring.StiffnessMedium))
                }
            }

            BackHandler(enabled = true) {
                when {
                    qsOffsetY.value > -screenHeightPx + 12f -> closeQuickSettings()
                    showSettings -> showSettings = false
                    isEditMode -> isEditMode = false
                    drawerProgress.value > 0.01f -> closeDrawer()
                    else -> Unit
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (showSettings) {
                    PixelSettingsHub(
                        allApps = allApps,
                        settings = settings,
                        preferences = preferences,
                        onDeleteAppWidgetIds = { ids -> ids.forEach { launcherWidgetHost.deleteId(it) } },
                        onClose = { showSettings = false },
                    )
                } else {
                    val useSystemWallpaper = WallpaperHelper.isSystemWallpaper(settings.customWallpaperPath)
                    val customWallpaper = remember(settings.customWallpaperPath) {
                        WallpaperHelper.loadCustomWallpaper(settings.customWallpaperPath)
                    }
                    when {
                        useSystemWallpaper -> Unit
                        customWallpaper != null -> {
                            Image(
                                bitmap = customWallpaper,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> TrebuchetWallpaper()
                    }

                    HomeScreen(
                        allApps = visibleApps,
                        settings = settings,
                        launcherWidgetHost = launcherWidgetHost,
                        isEditMode = isEditMode,
                        onSetEditMode = { isEditMode = it },
                        onOpenDrawer = { focusSearch -> openDrawer(focusSearch) },
                        modifier = Modifier.graphicsLayer {
                            val p = drawerProgress.value.coerceIn(0f, 1f)
                            val homeP = (p / 0.4f).coerceIn(0f, 1f)
                            val s = 1f - 0.06f * homeP
                            scaleX = s
                            scaleY = s
                            alpha = 1f - homeP
                        },
                        onSwipeProgressDelta = { upDeltaPx ->
                            scope.launch {
                                val next = (drawerProgress.value + (upDeltaPx / swipeRangePx)).coerceIn(0f, 1f)
                                drawerProgress.snapTo(next)
                            }
                        },
                        onSwipeEnd = { lastDragDelta ->
                            val shouldOpen = when {
                                lastDragDelta < -14f -> true
                                lastDragDelta > 14f -> false
                                else -> drawerProgress.value >= commitThreshold
                            }
                            if (shouldOpen) {
                                openDrawer(focusSearch = false)
                            } else {
                                closeDrawer()
                            }
                        },
                        onOpenSettings = { showSettings = true },
                        onOpenQuickSettings = { openQuickSettings() },
                        onQuickSettingsDragDelta = { dragAmount ->
                            scope.launch {
                                val next = (qsOffsetY.value + dragAmount).coerceIn(-screenHeightPx, 0f)
                                qsOffsetY.snapTo(next)
                            }
                        },
                        onQuickSettingsDragEnd = { lastDelta ->
                            val shouldOpen = when {
                                lastDelta > 12f -> true
                                lastDelta < -12f -> false
                                else -> qsOffsetY.value > -screenHeightPx * 0.7f
                            }
                            if (shouldOpen) openQuickSettings() else closeQuickSettings()
                        },
                        onSetCustomWallpaper = { path -> preferences.setCustomWallpaperPath(path) },
                        onToggleThemedIcons = { enabled -> preferences.setThemedIcons(enabled) },
                        onAddAppWidget = { appWidgetId, label, pkg, colSpan, rowSpan, page ->
                            preferences.addAppWidgetItem(appWidgetId, label, pkg, colSpan, rowSpan, page)
                        },
                        onAddBuiltInWidget = { widgetId, colSpan, rowSpan, page ->
                            preferences.addBuiltInWidgetItem(widgetId, colSpan, rowSpan, page)
                        },
                        onCommitTransform = { itemId, page, col, row, colSpan, rowSpan, mergeTargetId ->
                            preferences.commitHomeItemTransform(itemId, page, col, row, colSpan, rowSpan, mergeTargetId)
                        },
                        onRemoveAppFromFolder = { folderId, appKey ->
                            preferences.removeAppFromFolder(folderId, appKey)
                        },
                        onRenameFolder = { folderId, title ->
                            preferences.renameFolder(folderId, title)
                        },
                        onRemoveItem = { itemId ->
                            val removed = preferences.removeHomeItem(itemId)
                            if (removed is AppWidgetHomeItem) {
                                launcherWidgetHost.deleteId(removed.appWidgetId)
                            }
                        },
                        onPinHome = { app, page -> preferences.pinToHome(app.key, page) },
                        onReplaceHomeItem = { itemId, newKey -> preferences.replaceHomeItemApp(itemId, newKey) },
                        onUnpinDock = { app -> preferences.unpinFromDock(app.key) },
                        onReplaceDock = { oldKey, newKey -> preferences.replaceDockApp(oldKey, newKey) },
                        onLaunchApp = { app -> launchWithLockCheck(app) },
                        onToggleHideApp = { app -> preferences.toggleHiddenApp(app.key) },
                        onToggleLockApp = { app -> toggleLockWithBiometricCheck(app) },
                        onAddHomePage = { preferences.addHomePage() },
                        onRemoveHomePage = { pageIdx ->
                            val removed = preferences.removeHomePage(pageIdx)
                            removed.filterIsInstance<AppWidgetHomeItem>().forEach { item ->
                                launcherWidgetHost.deleteId(item.appWidgetId)
                            }
                        },
                        onSetDefaultHomePage = { pageIdx -> preferences.setDefaultHomePage(pageIdx) },
                    )

                    if (drawerProgress.value > 0.005f) {
                        AppDrawerOverlay(
                            apps = visibleApps,
                            gridColumns = settings.gridColumns,
                            showLabels = settings.showHomeLabels,
                            themedIcons = settings.themedIcons,
                            hasCustomWallpaper = settings.customWallpaperPath != null,
                            lockedApps = settings.lockedApps,
                            drawerProgress = drawerProgress.value,
                            focusSearchOnOpen = focusDrawerSearch,
                            onSwipeProgressDelta = { upDeltaPx ->
                                scope.launch {
                                    val next = (drawerProgress.value + (upDeltaPx / swipeRangePx)).coerceIn(0f, 1f)
                                    drawerProgress.snapTo(next)
                                }
                            },
                            onSwipeEnd = { lastDragDelta ->
                                val shouldStayOpen = when {
                                    lastDragDelta < -14f -> true
                                    lastDragDelta > 14f -> false
                                    else -> drawerProgress.value >= 0.55f
                                }
                                if (shouldStayOpen) {
                                    openDrawer(focusSearch = false)
                                } else {
                                    closeDrawer()
                                }
                            },
                            onClose = { closeDrawer() },
                            onOpenSettings = {
                                closeDrawer()
                                showSettings = true
                            },
                            onLaunchApp = { app -> launchWithLockCheck(app) },
                            onPinToHome = { app -> preferences.pinToHome(app.key) },
                            onPinToDock = { app -> preferences.pinToDock(app.key) },
                            onToggleHideApp = { app -> preferences.toggleHiddenApp(app.key) },
                            onToggleLockApp = { app -> toggleLockWithBiometricCheck(app) },
                        )
                    }

                    if (qsOffsetY.value > -screenHeightPx + 4f) {
                        QuickSettingsOverlay(
                            settings = settings,
                            preferences = preferences,
                            qsOffsetY = qsOffsetY.value,
                            screenHeightPx = screenHeightPx,
                            onDragDelta = { dragAmount ->
                                scope.launch {
                                    val next = (qsOffsetY.value + dragAmount).coerceIn(-screenHeightPx, 0f)
                                    qsOffsetY.snapTo(next)
                                }
                            },
                            onDragEnd = { lastDelta ->
                                val shouldStayOpen = when {
                                    lastDelta > 12f -> true
                                    lastDelta < -12f -> false
                                    else -> qsOffsetY.value > -screenHeightPx * 0.4f
                                }
                                if (shouldStayOpen) openQuickSettings() else closeQuickSettings()
                            },
                            onDismiss = { closeQuickSettings() },
                            onOpenLauncherSettings = {
                                closeQuickSettings()
                                showSettings = true
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun pickDefaultDockApps(apps: List<AppEntry>): List<String> {
    val preferredKeywords = listOf("dialer", "phone", "messaging", "messages", "chrome", "browser", "camera", "photos")
    val picked = mutableListOf<String>()
    for (kw in preferredKeywords) {
        val match = apps.firstOrNull { app ->
            app.key !in picked && (
                app.packageName.contains(kw, ignoreCase = true) ||
                    app.label.contains(kw, ignoreCase = true)
                )
        }
        if (match != null) {
            picked.add(match.key)
            if (picked.size == 4) break
        }
    }
    for (app in apps) {
        if (picked.size >= 4) break
        if (app.key !in picked) picked.add(app.key)
    }
    return picked
}
