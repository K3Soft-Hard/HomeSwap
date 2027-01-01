package org.homeswap.pixel.ui.drawer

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.homeswap.pixel.data.AppEntry
import org.homeswap.pixel.data.ThemeMode
import org.homeswap.pixel.ui.components.AppIconTile
import org.homeswap.pixel.ui.icons.PixelIcons
import org.homeswap.pixel.ui.theme.isEffectiveDarkTheme
import org.homeswap.pixel.ui.theme.pixelDrawerSurfaceColor
import org.homeswap.pixel.ui.theme.pixelMenuColors
import org.homeswap.pixel.util.SafeIntents

@Composable
fun AppDrawerOverlay(
    apps: List<AppEntry>,
    gridColumns: Int,
    themeMode: ThemeMode,
    themedIcons: Boolean,
    drawerProgress: Float,
    focusSearchOnOpen: Boolean,
    onSwipeProgressDelta: (Float) -> Unit,
    onSwipeEnd: (Float) -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onPinToHome: (AppEntry) -> Unit,
    onPinToDock: (AppEntry) -> Unit,
    onRecordAppLaunch: (AppEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = isEffectiveDarkTheme(themeMode)
    val targetSurface = pixelDrawerSurfaceColor(themeMode, isDark, MaterialTheme.colorScheme)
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
            // Pixel Search Pill Header (swipe down to dismiss, Search apps + Google queries)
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
                        .height(52.dp),
                    shape = RoundedCornerShape(28.dp),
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
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 16.sp,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val q = searchQuery.trim()
                                        if (filteredApps.size == 1) {
                                            val sole = filteredApps.first()
                                            when {
                                                sole.isBuiltInSettings -> {
                                                    searchQuery = ""
                                                    onOpenSettings()
                                                }
                                                sole.isBuiltInWeather -> {
                                                    searchQuery = ""
                                                    onOpenWeather()
                                                }
                                                sole.isBuiltInSongSearch -> {
                                                    searchQuery = ""
                                                    SafeIntents.openSongSearch(context)
                                                }
                                                else -> {
                                                    onRecordAppLaunch(sole)
                                                    SafeIntents.launchApp(context, sole.packageName, sole.activityName)
                                                }
                                            }
                                        } else if (q.isNotEmpty()) {
                                            SafeIntents.openGoogleSearchQuery(context, q)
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
                                    modifier = Modifier.size(20.dp),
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
                val scope = rememberCoroutineScope()
                var activeFastLetter by remember { mutableStateOf<String?>(null) }
                var dragThumbFraction by remember { mutableFloatStateOf(0f) }
                var railHeightPx by remember { mutableFloatStateOf(1f) }
                val lettersIndex = remember(filteredApps) {
                    val map = linkedMapOf<String, Int>()
                    filteredApps.forEachIndexed { idx, app ->
                        val ch = app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                        val key = if (ch[0] in 'A'..'Z') ch else "#"
                        map.putIfAbsent(key, idx)
                    }
                    map.entries.toList()
                }
                val listScrollFraction by remember(filteredApps.size, effectiveColumns) {
                    derivedStateOf {
                        val totalItems = filteredApps.size.coerceAtLeast(1)
                        val visibleInfo = gridState.layoutInfo.visibleItemsInfo
                        if (visibleInfo.isEmpty() || totalItems <= effectiveColumns) {
                            0f
                        } else {
                            val maxIdx = (totalItems - visibleInfo.size).coerceAtLeast(1)
                            (gridState.firstVisibleItemIndex.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
                val thumbFraction = if (activeFastLetter != null) dragThumbFraction else listScrollFraction

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(effectiveColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(drawerNestedScroll),
                        contentPadding = PaddingValues(start = 12.dp, end = 22.dp, top = 8.dp, bottom = 16.dp + navBottom),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filteredApps, key = { it.key }) { app ->
                            AppIconTile(
                                app = app,
                                showLabel = true,
                                themedIcons = themedIcons,
                                onWallpaper = false,
                                iconSize = if (gridColumns >= 5) 50.dp else 56.dp,
                                onClick = {
                                    when {
                                        app.isBuiltInSettings -> {
                                            searchQuery = ""
                                            onOpenSettings()
                                        }
                                        app.isBuiltInWeather -> {
                                            searchQuery = ""
                                            onOpenWeather()
                                        }
                                        app.isBuiltInSongSearch -> {
                                            searchQuery = ""
                                            SafeIntents.openSongSearch(context)
                                        }
                                        else -> {
                                            onRecordAppLaunch(app)
                                            SafeIntents.launchApp(context, app.packageName, app.activityName)
                                        }
                                    }
                                },
                                onLongClick = {
                                    selectedAppForMenu = app
                                },
                            )
                        }

                        if (searchQuery.isNotBlank()) {
                            item(key = "google_search_suggestions", span = { GridItemSpan(maxLineSpan) }) {
                                val trimmedQuery = searchQuery.trim()
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Web suggestions",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                        DrawerActionOption(
                                            icon = PixelIcons.Search,
                                            label = "Search Google for \"$trimmedQuery\"",
                                            fgColor = MaterialTheme.colorScheme.onSurface,
                                            onClick = { SafeIntents.openGoogleSearchQuery(context, trimmedQuery) },
                                        )
                                        DrawerActionOption(
                                            icon = PixelIcons.Mic,
                                            label = "Voice search",
                                            fgColor = MaterialTheme.colorScheme.onSurface,
                                            onClick = { SafeIntents.openGoogleVoiceSearch(context) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Single compact moving small pill scrollbar + alphabetical jump bubble (no extra static bar)
                    if (searchQuery.isBlank() && lettersIndex.size > 4) {
                        val thumbHeightDp = 42.dp
                        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
                        val thumbOffsetY = ((railHeightPx - thumbHeightPx).coerceAtLeast(0f) * thumbFraction).roundToInt()

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .padding(end = 3.dp, top = 12.dp, bottom = 20.dp + navBottom)
                                .width(20.dp)
                                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(lettersIndex) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset ->
                                            val frac = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                            dragThumbFraction = frac
                                            val idx = (frac * lettersIndex.size).toInt().coerceIn(0, lettersIndex.lastIndex)
                                            val entry = lettersIndex[idx]
                                            activeFastLetter = entry.key
                                            scope.launch { gridState.scrollToItem(entry.value) }
                                        },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            val frac = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                            dragThumbFraction = frac
                                            val idx = (frac * lettersIndex.size).toInt().coerceIn(0, lettersIndex.lastIndex)
                                            val entry = lettersIndex[idx]
                                            activeFastLetter = entry.key
                                            scope.launch { gridState.scrollToItem(entry.value) }
                                        },
                                        onDragEnd = { activeFastLetter = null },
                                        onDragCancel = { activeFastLetter = null },
                                    )
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset { IntOffset(0, thumbOffsetY) }
                                    .padding(end = 2.dp)
                                    .width(if (activeFastLetter != null) 6.dp else 4.dp)
                                    .height(thumbHeightDp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeFastLetter != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
                                    ),
                            )
                        }

                        if (activeFastLetter != null) {
                            val bubbleOffsetY = (thumbOffsetY - with(density) { 10.dp.toPx() }).roundToInt().coerceAtLeast(0)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 36.dp, top = 12.dp)
                                    .offset { IntOffset(0, bubbleOffsetY) }
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeFastLetter.orEmpty(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Pixel Floating Long-Press Card (Light = black on white, Dark = white on dark accent)
    val menuApp = selectedAppForMenu
    if (menuApp != null) {
        val (menuBg, menuFg) = pixelMenuColors(themeMode)
        val shortcuts = remember(menuApp.packageName) {
            if (menuApp.isBuiltIn) emptyList() else org.homeswap.pixel.data.AppRepository.getAppShortcuts(context, menuApp.packageName)
        }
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
                                    org.homeswap.pixel.data.AppRepository.startShortcut(context, sc)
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
