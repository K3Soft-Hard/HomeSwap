package org.homeswap.trebuchet.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import org.homeswap.trebuchet.data.AppEntry
import org.homeswap.trebuchet.data.AppRepository
import org.homeswap.trebuchet.ui.components.AppIconTile
import org.homeswap.trebuchet.ui.icons.PixelIcons
import org.homeswap.trebuchet.ui.theme.pixelDrawerSurfaceColor
import org.homeswap.trebuchet.ui.theme.pixelMenuColors
import org.homeswap.trebuchet.util.SafeIntents

@Composable
fun AppDrawerOverlay(
    apps: List<AppEntry>,
    gridColumns: Int,
    showLabels: Boolean,
    themedIcons: Boolean,
    hasCustomWallpaper: Boolean,
    lockedApps: Set<String>,
    drawerProgress: Float,
    focusSearchOnOpen: Boolean,
    onSwipeProgressDelta: (Float) -> Unit,
    onSwipeEnd: (Float) -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onPinToHome: (AppEntry) -> Unit,
    onPinToDock: (AppEntry) -> Unit,
    onToggleHideApp: (AppEntry) -> Unit,
    onToggleLockApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = isSystemInDarkTheme()
    val targetSurface = pixelDrawerSurfaceColor(isDark, MaterialTheme.colorScheme)
    val progress = drawerProgress.coerceIn(0f, 1f)
    val scrimColor = targetSurface.copy(alpha = targetSurface.alpha * progress)

    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    LaunchedEffect(focusSearchOnOpen, progress >= 0.98f) {
        if (focusSearchOnOpen && progress >= 0.98f) {
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) {
            apps
        } else {
            val q = searchQuery.trim().lowercase()
            apps.filter { it.label.lowercase().contains(q) }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(scrimColor),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTablet = maxWidth >= 600.dp
        val effectiveColumns = if (isTablet) maxOf(gridColumns, 6).coerceAtMost(9) else gridColumns.coerceIn(4, 9)
        val slideOffsetPx = with(density) { 48.dp.toPx() }
        val contentProgress = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isTablet) 780.dp else 560.dp)
                .statusBarsPadding()
                .imePadding()
                .graphicsLayer {
                    translationY = (1f - contentProgress) * slideOffsetPx
                    alpha = contentProgress
                },
        ) {
            // Fast local app search bar (no alphabet fast-scroll bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var lastDragDelta = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                lastDragDelta = dragAmount
                                onSwipeProgressDelta(-dragAmount)
                            },
                            onDragEnd = {
                                if (progress < 0.72f || lastDragDelta > 16f) {
                                    searchQuery = ""
                                }
                                onSwipeEnd(lastDragDelta)
                            },
                            onDragCancel = { onSwipeEnd(0f) },
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = PixelIcons.Search,
                            contentDescription = "Search apps",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (filteredApps.size == 1) {
                                            val sole = filteredApps.first()
                                            if (sole.isBuiltInSettings) {
                                                searchQuery = ""
                                                onOpenSettings()
                                            } else {
                                                onLaunchApp(sole)
                                            }
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = PixelIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredApps.isEmpty() && searchQuery.isBlank()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Loading apps…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No apps found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val latestProgress by rememberUpdatedState(progress)
                val drawerNestedScroll = remember(gridState) {
                    object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                        private var draggingDrawer = false
                        override fun onPreScroll(
                            available: androidx.compose.ui.geometry.Offset,
                            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                        ): androidx.compose.ui.geometry.Offset {
                            if (draggingDrawer && available.y < 0f && latestProgress >= 0.999f) {
                                draggingDrawer = false
                                return androidx.compose.ui.geometry.Offset.Zero
                            }
                            val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                            if ((atTop && available.y > 0f) || draggingDrawer) {
                                draggingDrawer = true
                                onSwipeProgressDelta(-available.y)
                                return androidx.compose.ui.geometry.Offset(0f, available.y)
                            }
                            return androidx.compose.ui.geometry.Offset.Zero
                        }

                        override suspend fun onPostFling(
                            consumed: androidx.compose.ui.unit.Velocity,
                            available: androidx.compose.ui.unit.Velocity,
                        ): androidx.compose.ui.unit.Velocity {
                            if (draggingDrawer) {
                                draggingDrawer = false
                                onSwipeEnd(-available.y / 60f)
                            }
                            return androidx.compose.ui.unit.Velocity.Zero
                        }
                    }
                }
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(effectiveColumns),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(drawerNestedScroll),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp + navBottom),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filteredApps, key = { it.key }) { app ->
                        AppIconTile(
                            app = app,
                            showLabel = showLabels,
                            themedIcons = themedIcons,
                            onWallpaper = false,
                            hasCustomWallpaper = hasCustomWallpaper,
                            iconSize = if (gridColumns >= 5) 50.dp else 56.dp,
                            isLocked = app.key in lockedApps,
                            onClick = {
                                if (app.isBuiltInSettings) {
                                    searchQuery = ""
                                    onOpenSettings()
                                } else {
                                    onLaunchApp(app)
                                }
                            },
                            onLongClick = {
                                selectedAppForMenu = app
                            },
                        )
                    }
                }
            }
        }
    }

    val menuApp = selectedAppForMenu
    if (menuApp != null) {
        val (menuBg, menuFg) = pixelMenuColors()
        val shortcuts = remember(menuApp.packageName) {
            if (menuApp.isBuiltIn) emptyList() else AppRepository.getAppShortcuts(context, menuApp.packageName)
        }
        val isLocked = menuApp.key in lockedApps
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { selectedAppForMenu = null },
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .width(256.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(24.dp),
                color = menuBg.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)) {
                    Text(
                        text = menuApp.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = menuFg.copy(alpha = 0.72f),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    DrawerActionOption(
                        icon = PixelIcons.Pin,
                        label = "Add to home",
                        fgColor = menuFg,
                        onClick = {
                            onPinToHome(menuApp)
                            selectedAppForMenu = null
                        },
                    )
                    DrawerActionOption(
                        icon = PixelIcons.Grid,
                        label = "Pin to dock",
                        fgColor = menuFg,
                        onClick = {
                            onPinToDock(menuApp)
                            selectedAppForMenu = null
                        },
                    )
                    if (!menuApp.isBuiltIn) {
                        DrawerActionOption(
                            icon = PixelIcons.Lock,
                            label = if (isLocked) "Unlock app" else "Lock app",
                            fgColor = menuFg,
                            onClick = {
                                onToggleLockApp(menuApp)
                                selectedAppForMenu = null
                            },
                        )
                        DrawerActionOption(
                            icon = PixelIcons.VisibilityOff,
                            label = "Hide app",
                            fgColor = menuFg,
                            onClick = {
                                onToggleHideApp(menuApp)
                                selectedAppForMenu = null
                            },
                        )
                        DrawerActionOption(
                            icon = PixelIcons.Info,
                            label = "App info",
                            fgColor = menuFg,
                            onClick = {
                                selectedAppForMenu = null
                                SafeIntents.openAppInfo(context, menuApp.packageName)
                            },
                        )
                        DrawerActionOption(
                            icon = PixelIcons.Delete,
                            label = "Uninstall",
                            fgColor = menuFg,
                            onClick = {
                                selectedAppForMenu = null
                                SafeIntents.uninstallApp(context, menuApp.packageName)
                            },
                        )
                    }
                    if (shortcuts.isNotEmpty()) {
                        HorizontalDivider(
                            color = menuFg.copy(alpha = 0.16f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        shortcuts.forEach { sc ->
                            val scLabel = sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: "Shortcut"
                            DrawerActionOption(
                                icon = PixelIcons.Add,
                                label = scLabel,
                                fgColor = menuFg,
                                onClick = {
                                    selectedAppForMenu = null
                                    AppRepository.startShortcut(context, sc)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerActionOption(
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
