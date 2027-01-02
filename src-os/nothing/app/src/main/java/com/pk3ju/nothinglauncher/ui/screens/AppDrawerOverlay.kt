package com.pk3ju.nothinglauncher.ui.screens

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch

/**
 * Nothing OS App Drawer:
 * - Pure #000000 background (or clean white in Light mode).
 * - Default mode with vertical A-Z letter fast-scroll bar along the right edge + optional App Suggestions.
 * - Optional Smart (Beta) mode grouping installed apps into rounded category folder cards.
 * - Bottom-anchored Nothing Search pill with optional auto-focus ("Swipe up to start search").
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    isDrawerOpen: Boolean = true,
    forceFocusSearch: Boolean = false,
    pickModeLabel: String?,
    onToggleViewMode: (Boolean) -> Unit,
    onToggleSortMode: (String) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onAddToHome: (String) -> Unit,
    onToggleDock: (pkg: String, currentlyInDock: Boolean) -> Unit = { _, _ -> },
    onPickApp: (String) -> Unit,
    onHeaderDragDelta: (Float) -> Unit,
    onHeaderDragEnd: (velocityY: Float) -> Unit,
    onOpenDrawerSettings: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = NothingTheme.colors
    val scope = rememberCoroutineScope()
    val drawerMonochrome = !settings.iconsHomeOnly && settings.monochromeIcons
    val drawerIconStyle = if (settings.iconsHomeOnly) LauncherPrefs.ICON_STYLE_SYSTEM else settings.iconStyleMode
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var expandedCategory by remember { mutableStateOf<Pair<String, List<AppInfo>>?>(null) }
    var activeFastLetter by remember { mutableStateOf<String?>(null) }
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
        expandedCategory = null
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
    LaunchedEffect(isDrawerOpen, settings.swipeUpToSearch, forceFocusSearch) {
        if (isDrawerOpen && (settings.swipeUpToSearch || forceFocusSearch) && pickModeLabel == null) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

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
        val showSuggestions = settings.showAppSuggestions && query.isBlank() && pickModeLabel == null && !settings.smartDrawerMode
        val suggestedApps = remember(apps, settings.appUsageCounts, drawerColumns, showSuggestions) {
            if (!showSuggestions) emptyList()
            else apps.sortedWith(
                compareByDescending<AppInfo> { settings.appUsageCounts[it.packageName] ?: 0 }
                    .thenBy { it.label.lowercase() }
            ).take(drawerColumns)
        }
        val showSmartFolders = settings.smartDrawerMode && query.isBlank() && pickModeLabel == null
        val smartCategories = remember(filteredApps, showSmartFolders) {
            if (!showSmartFolders) emptyList() else groupAppsBySmartCategory(filteredApps)
        }
        val showAlphaBar = !showSmartFolders && query.isBlank() && filteredApps.isNotEmpty()
        val alphaLetters = remember { ('A'..'Z').map { it.toString() } + "#" }

        fun jumpToLetter(letter: String) {
            val targetIdx = if (letter == "#") {
                filteredApps.indexOfFirst { it.label.firstOrNull()?.isLetter() != true }
            } else {
                filteredApps.indexOfFirst { it.label.startsWith(letter, ignoreCase = true) }
            }
            if (targetIdx >= 0) {
                scope.launch {
                    if (settings.drawerGridMode) {
                        gridState.scrollToItem(targetIdx)
                    } else {
                        listState.scrollToItem(targetIdx)
                    }
                }
            }
        }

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

            // Top-Anchored Nothing Search Pill (#161616 fill, 1dp #333333 border)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (colors.isLight) colors.surface else androidx.compose.ui.graphics.Color(0xFF161616))
                    .border(
                        1.dp,
                        if (colors.isLight) colors.hairline else androidx.compose.ui.graphics.Color(0xFF333333),
                        RoundedCornerShape(24.dp)
                    )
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
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.red),
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxWidth()) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search apps",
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
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "App Drawer settings",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                closeCleanly()
                                onOpenDrawerSettings()
                            }
                    )
                }
            }

            // Optional App Suggestions Pill directly below Search Bar
            if (suggestedApps.isNotEmpty()) {
                SuggestedAppsStrip(
                    apps = suggestedApps,
                    settings = settings,
                    iconSize = ((if (isTablet) 46.dp else 44.dp) * settings.iconScale).coerceIn(36.dp, 54.dp),
                    onLaunch = { pkg ->
                        onLaunchPackage(pkg)
                        closeCleanly()
                    },
                    onLongClick = { app -> selectedApp = app }
                )
            }

            // Scrollable App Grid / List / Smart Categories + Right A-Z Letter Fast-Scroll Bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(nestedPullToClose)
            ) {
                if (showSmartFolders) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isTablet) 3 else 2),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(smartCategories, key = { it.first }) { (catName, catApps) ->
                            SmartCategoryFolderCard(
                                title = catName,
                                apps = catApps,
                                settings = settings,
                                onLaunchApp = { pkg ->
                                    onLaunchPackage(pkg)
                                    closeCleanly()
                                },
                                onExpandCategory = { expandedCategory = catName to catApps }
                            )
                        }
                    }
                } else if (settings.drawerGridMode) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(drawerColumns),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 16.dp,
                            end = if (showAlphaBar) 24.dp else 0.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = drawerMonochrome,
                                iconStyleMode = drawerIconStyle,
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
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 16.dp,
                            end = if (showAlphaBar) 24.dp else 0.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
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
                                    monochrome = drawerMonochrome,
                                    iconStyleMode = drawerIconStyle,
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

                // Vertical A-Z Letter Fast-Scroll Bar along right edge
                if (showAlphaBar) {
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(22.dp)
                            .padding(vertical = 6.dp)
                            .pointerInput(filteredApps, settings.drawerGridMode, suggestedApps.size) {
                                fun pickLetterAt(y: Float) {
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val idx = ((y / h) * alphaLetters.size).toInt().coerceIn(0, alphaLetters.lastIndex)
                                    val letter = alphaLetters[idx]
                                    if (activeFastLetter != letter) {
                                        activeFastLetter = letter
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    jumpToLetter(letter)
                                }
                                detectTapGestures { offset ->
                                    pickLetterAt(offset.y)
                                    activeFastLetter = null
                                }
                            }
                            .pointerInput(filteredApps, settings.drawerGridMode, suggestedApps.size) {
                                fun pickLetterAt(y: Float) {
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val idx = ((y / h) * alphaLetters.size).toInt().coerceIn(0, alphaLetters.lastIndex)
                                    val letter = alphaLetters[idx]
                                    if (activeFastLetter != letter) {
                                        activeFastLetter = letter
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    jumpToLetter(letter)
                                }
                                detectVerticalDragGestures(
                                    onDragStart = { offset -> pickLetterAt(offset.y) },
                                    onDragEnd = { activeFastLetter = null },
                                    onDragCancel = { activeFastLetter = null }
                                ) { change, _ ->
                                    change.consume()
                                    pickLetterAt(change.position.y)
                                }
                            }
                    ) {
                        alphaLetters.forEach { letter ->
                            val isSel = activeFastLetter == letter
                            Text(
                                text = letter,
                                color = if (isSel) colors.onSurface else colors.muted.copy(alpha = 0.65f),
                                fontSize = if (isSel) 11.sp else 9.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }

                    activeFastLetter?.let { curLetter ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 36.dp)
                                .size(54.dp)
                                .clip(RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50, bottomEndPercent = 12))
                                .background(colors.surface)
                                .border(1.dp, colors.hairline, RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50, bottomEndPercent = 12))
                        ) {
                            Text(
                                text = curLetter,
                                color = colors.onSurface,
                                fontSize = 22.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        val isBuiltIn = AppRepository.isBuiltIn(app.packageName)
        val inDock = app.packageName in settings.dockPackages
        val canAddToDock = settings.dockPackages.size < settings.dockSlots
        DrawerAppActionsDialog(
            app = app,
            isBuiltIn = isBuiltIn,
            inDock = inDock,
            canAddToDock = canAddToDock,
            onAddToHome = {
                onAddToHome(app.packageName)
                selectedApp = null
                closeCleanly()
            },
            onToggleDock = {
                onToggleDock(app.packageName, inDock)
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

    expandedCategory?.let { (catTitle, catApps) ->
        Dialog(onDismissRequest = { expandedCategory = null }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = catTitle,
                            color = colors.onSurface,
                            fontSize = 18.sp,
                            fontFamily = NothingDotFont
                        )
                        Text(
                            text = "${catApps.size}",
                            color = colors.muted,
                            fontSize = 12.sp,
                            fontFamily = NothingDotFont
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(catApps, key = { it.packageName }) { app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = drawerMonochrome,
                                iconStyleMode = drawerIconStyle,
                                circleShape = settings.circleIcons,
                                showLabel = true,
                                iconSize = 48.dp,
                                onClick = {
                                    expandedCategory = null
                                    onLaunchPackage(app.packageName)
                                    closeCleanly()
                                },
                                onLongClick = { selectedApp = app }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerAppActionsDialog(
    app: AppInfo,
    isBuiltIn: Boolean,
    inDock: Boolean,
    canAddToDock: Boolean,
    onAddToHome: () -> Unit,
    onToggleDock: () -> Unit,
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
                if (inDock || canAddToDock) {
                    TextButton(onClick = onToggleDock, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (inDock) "Remove from dock" else "Add to dock",
                            color = colors.onSurface,
                            fontFamily = NothingSansFont,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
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

@Composable
private fun SuggestedAppsStrip(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    iconSize: androidx.compose.ui.unit.Dp,
    onLaunch: (String) -> Unit,
    onLongClick: (AppInfo) -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (colors.isLight) colors.surface else androidx.compose.ui.graphics.Color(0xFF161616))
            .border(
                1.dp,
                if (colors.isLight) colors.hairline else androidx.compose.ui.graphics.Color(0xFF2A2A2A),
                RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        apps.forEach { app ->
            NothingAppIcon(
                app = app,
                monochrome = !settings.iconsHomeOnly && settings.monochromeIcons,
                iconStyleMode = if (settings.iconsHomeOnly) LauncherPrefs.ICON_STYLE_SYSTEM else settings.iconStyleMode,
                circleShape = settings.circleIcons,
                showLabel = true,
                iconSize = iconSize,
                onClick = { onLaunch(app.packageName) },
                onLongClick = { onLongClick(app) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SmartCategoryFolderCard(
    title: String,
    apps: List<AppInfo>,
    settings: LauncherSettings,
    onLaunchApp: (String) -> Unit,
    onExpandCategory: () -> Unit
) {
    val colors = NothingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
            .clickable(onClick = onExpandCategory)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 13.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${apps.size}",
                color = colors.muted,
                fontSize = 11.sp,
                fontFamily = NothingDotFont
            )
        }
        Spacer(Modifier.height(10.dp))
        val preview = apps.take(4)
        val rows = preview.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowApps ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowApps.forEach { app ->
                        NothingAppIcon(
                            app = app,
                            monochrome = !settings.iconsHomeOnly && settings.monochromeIcons,
                            iconStyleMode = if (settings.iconsHomeOnly) LauncherPrefs.ICON_STYLE_SYSTEM else settings.iconStyleMode,
                            circleShape = settings.circleIcons,
                            showLabel = false,
                            iconSize = 46.dp,
                            onClick = { onLaunchApp(app.packageName) },
                            onLongClick = onExpandCategory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowApps.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (rows.size == 1) {
                Spacer(Modifier.height(46.dp))
            }
        }
    }
}

private fun groupAppsBySmartCategory(apps: List<AppInfo>): List<Pair<String, List<AppInfo>>> {
    val buckets = linkedMapOf<String, MutableList<AppInfo>>()
    fun addTo(cat: String, app: AppInfo) {
        buckets.getOrPut(cat) { mutableListOf() }.add(app)
    }
    for (app in apps) {
        if (AppRepository.isBuiltIn(app.packageName)) {
            addTo("Nothing", app)
            continue
        }
        val pkg = app.packageName.lowercase()
        val lbl = app.label.lowercase()
        val catName = when (app.category) {
            ApplicationInfo.CATEGORY_GAME -> "Games"
            ApplicationInfo.CATEGORY_SOCIAL -> "Social"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO -> "Media"
            ApplicationInfo.CATEGORY_IMAGE -> "Photo & Video"
            ApplicationInfo.CATEGORY_NEWS,
            ApplicationInfo.CATEGORY_MAPS -> "Info & Travel"
            else -> when {
                "whatsapp" in pkg || "telegram" in pkg || "discord" in pkg || "instagram" in pkg ||
                    "facebook" in pkg || "messenger" in pkg || "snapchat" in pkg || "signal" in pkg ||
                    "twitter" in pkg || "reddit" in pkg || "threads" in pkg -> "Social"
                "spotify" in pkg || "music" in pkg || "youtube" in pkg || "netflix" in pkg ||
                    "twitch" in pkg || "vlc" in pkg || "player" in pkg -> "Media"
                "camera" in pkg || "gallery" in pkg || "photos" in pkg || "photo" in lbl -> "Photo & Video"
                "chrome" in pkg || "browser" in pkg || "gmail" in pkg || "mail" in pkg ||
                    "calendar" in pkg || "docs" in pkg || "drive" in pkg || "notes" in pkg ||
                    "keep" in pkg || "office" in pkg -> "Productivity"
                "game" in pkg || "game" in lbl -> "Games"
                "maps" in pkg || "uber" in pkg || "news" in pkg || "weather" in pkg -> "Info & Travel"
                "settings" in pkg || "clock" in pkg || "calc" in pkg || "files" in pkg ||
                    "contacts" in pkg || "phone" in pkg || "dialer" in pkg -> "Utilities"
                else -> "Other"
            }
        }
        addTo(catName, app)
    }
    val order = listOf("Nothing", "Social", "Media", "Productivity", "Photo & Video", "Games", "Info & Travel", "Utilities", "Other")
    return order.mapNotNull { name -> buckets[name]?.let { name to it } }
}
