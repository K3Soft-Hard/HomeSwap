package com.pk3ju.nothinglauncher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.components.NothingAppIcon
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingHeaderFont
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme

/**
 * Nothing OS 4.1 App Drawer:
 * - Clean full-height scrollable app grid/list (no A-Z sidebar).
 * - Bottom-anchored Nothing Search pill (matching Nothing OS 4.1 1:1) with magnifying glass left,
 *   centered Search, and 3-dot overflow menu right.
 * - Finger-following pull-down-to-close from the top handle or top of the scrolled list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    pickModeLabel: String?,
    onToggleViewMode: (Boolean) -> Unit,
    onToggleSortMode: (String) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onAddToHome: (String) -> Unit,
    onPickApp: (String) -> Unit,
    onHeaderDragDelta: (Float) -> Unit,
    onHeaderDragEnd: (velocityY: Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = NothingTheme.colors
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    val filteredApps = remember(apps, query, settings.drawerSortMode, settings.appUsageCounts) {
        val base = if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
        if (settings.drawerSortMode == LauncherPrefs.DRAWER_SORT_MOST_USED) {
            base.sortedWith(
                compareByDescending<AppInfo> { settings.appUsageCounts[it.packageName] ?: 0 }
                    .thenBy { it.label.lowercase() }
            )
        } else {
            base
        }
    }

    val closeCleanly: () -> Unit = {
        query = ""
        onDismiss()
    }

    val nestedPullToClose = remember(settings.drawerGridMode) {
        object : NestedScrollConnection {
            private var pullingDownDrawer = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullingDownDrawer && available.y < 0f) {
                    onHeaderDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = if (settings.drawerGridMode) {
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                } else {
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                }
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    pullingDownDrawer = true
                    onHeaderDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullingDownDrawer) {
                    pullingDownDrawer = false
                    onHeaderDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val searchFocusRequester = remember { FocusRequester() }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(colors.drawerBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        val isTablet = maxWidth >= 600.dp
        val drawerColumns = if (isTablet) {
            maxOf(settings.gridColumns, (maxWidth.value / 104f).toInt().coerceIn(5, 8))
        } else {
            settings.gridColumns.coerceIn(4, 5)
        }
        val horizontalPad = if (isTablet) 32.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = horizontalPad)
        ) {
            // Minimal swipe-down pill handle at top
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var lastDelta = 0f
                        detectVerticalDragGestures(
                            onDragStart = { lastDelta = 0f },
                            onDragEnd = { onHeaderDragEnd(lastDelta * 40f) },
                            onDragCancel = { onHeaderDragEnd(0f) }
                        ) { change, delta ->
                            change.consume()
                            lastDelta = delta
                            onHeaderDragDelta(delta)
                        }
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { closeCleanly() }
                        .padding(top = 12.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = 0.28f))
                    )
                }

                if (pickModeLabel != null) {
                    Text(
                        text = pickModeLabel.uppercase(),
                        color = colors.red,
                        fontSize = 11.sp,
                        fontFamily = NothingDotFont,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
                    )
                }
            }

            // Scrollable App Grid / List
            Box(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(nestedPullToClose)
            ) {
                if (settings.drawerGridMode) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(drawerColumns),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = settings.monochromeIcons,
                                iconStyleMode = settings.iconStyleMode,
                                circleShape = settings.circleIcons,
                                showLabel = true,
                                iconSize = ((if (isTablet) 52.dp else if (drawerColumns >= 5) 48.dp else 54.dp) * settings.iconScale).coerceIn(40.dp, 64.dp),
                                onClick = {
                                    if (pickModeLabel != null) {
                                        onPickApp(app.packageName)
                                        closeCleanly()
                                    } else {
                                        onLaunchPackage(app.packageName)
                                        closeCleanly()
                                    }
                                },
                                onLongClick = {
                                    if (pickModeLabel == null) selectedApp = app
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (pickModeLabel != null) {
                                                onPickApp(app.packageName)
                                                closeCleanly()
                                            } else {
                                                onLaunchPackage(app.packageName)
                                                closeCleanly()
                                            }
                                        },
                                        onLongClick = {
                                            if (pickModeLabel == null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedApp = app
                                            }
                                        }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                NothingAppIcon(
                                    app = app,
                                    monochrome = settings.monochromeIcons,
                                    iconStyleMode = settings.iconStyleMode,
                                    circleShape = settings.circleIcons,
                                    showLabel = false,
                                    iconSize = 46.dp,
                                    interactive = false
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = app.label,
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontFamily = NothingSansFont,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-Anchored Nothing OS 4.1 Search Pill (1:1 clean layout: magnifying glass, centered Search, 3-dot menu)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 14.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(25.dp)) else Modifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        searchFocusRequester.requestFocus()
                    }
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = colors.muted,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.red),
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search",
                                    color = colors.muted,
                                    fontSize = 15.sp,
                                    fontFamily = NothingSansFont
                                )
                            }
                            inner()
                        }
                    }
                )
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" }
                    )
                } else {
                    Box {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Drawer options",
                            tint = colors.muted,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { menuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (settings.drawerGridMode) "List view" else "Grid view",
                                        color = colors.onSurface,
                                        fontFamily = NothingSansFont
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (settings.drawerGridMode) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                        null,
                                        tint = colors.onSurface
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleViewMode(!settings.drawerGridMode)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (settings.drawerSortMode == LauncherPrefs.DRAWER_SORT_MOST_USED) {
                                            "Sort: A–Z"
                                        } else {
                                            "Sort: Most used"
                                        },
                                        color = colors.onSurface,
                                        fontFamily = NothingSansFont
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    val next = if (settings.drawerSortMode == LauncherPrefs.DRAWER_SORT_MOST_USED) {
                                        LauncherPrefs.DRAWER_SORT_ALPHA
                                    } else {
                                        LauncherPrefs.DRAWER_SORT_MOST_USED
                                    }
                                    onToggleSortMode(next)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Nothing Settings",
                                        color = colors.onSurface,
                                        fontFamily = NothingSansFont
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onLaunchPackage(AppRepository.NOTHING_SETTINGS_PACKAGE)
                                    closeCleanly()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        val isBuiltIn = AppRepository.isBuiltIn(app.packageName)
        DrawerAppActionsDialog(
            app = app,
            isBuiltIn = isBuiltIn,
            onAddToHome = {
                onAddToHome(app.packageName)
                selectedApp = null
                closeCleanly()
            },
            onAppInfo = {
                SafeIntents.openAppInfo(context, app.packageName)
                selectedApp = null
            },
            onUninstall = {
                SafeIntents.uninstallApp(context, app.packageName)
                selectedApp = null
            },
            onDismiss = { selectedApp = null }
        )
    }
}

@Composable
private fun DrawerAppActionsDialog(
    app: AppInfo,
    isBuiltIn: Boolean,
    onAddToHome: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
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
                Text(
                    text = app.label,
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontFamily = NothingHeaderFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.hairline)
                TextButton(onClick = onAddToHome, modifier = Modifier.fillMaxWidth()) {
                    Text("Add to home screen", color = colors.onSurface, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                }
                if (!isBuiltIn) {
                    TextButton(onClick = onAppInfo, modifier = Modifier.fillMaxWidth()) {
                        Text("App info", color = colors.onSurface, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(onClick = onUninstall, modifier = Modifier.fillMaxWidth()) {
                        Text("Uninstall", color = colors.red, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel", color = colors.muted, fontFamily = NothingSansFont, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
