package com.pk3ju.nothinglauncher.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.pk3ju.nothinglauncher.data.BuiltInWidgetType
import com.pk3ju.nothinglauncher.data.IconCache
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

const val APPWIDGET_HOST_ID = 2048

interface WidgetHostController {
    val appWidgetHost: AppWidgetHost
    fun requestBindWidget(
        provider: AppWidgetProviderInfo,
        onCommitted: (appWidgetId: Int, provider: AppWidgetProviderInfo) -> Unit
    )
    fun reconfigureWidget(appWidgetId: Int)
    fun deleteWidgetId(appWidgetId: Int)
}

/**
 * Custom FrameLayout wrapper that blocks child AppWidgetHostView touches whenever
 * the launcher is in Edit Mode or Resize Mode so moving/resizing never triggers widget clicks.
 */
private class TouchShieldFrameLayout(context: Context) : FrameLayout(context) {
    var blockChildTouches: Boolean = false

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        return blockChildTouches || super.onInterceptTouchEvent(ev)
    }
}

/**
 * Renders a bound third-party Android AppWidgetHostView at the exact allocated grid size,
 * updating AppWidget options dynamically whenever the user resizes the widget.
 */
@Composable
fun ExternalWidgetCard(
    appWidgetId: Int,
    appWidgetHost: AppWidgetHost,
    widthDp: Dp,
    heightDp: Dp,
    blockTouches: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val info = remember(appWidgetId) {
        try {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
        } catch (_: Exception) {
            null
        }
    }

    if (info == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(NothingTheme.colors.surface)
                .border(1.dp, NothingTheme.colors.hairline, RoundedCornerShape(22.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "WIDGET UNAVAILABLE",
                color = NothingTheme.colors.muted,
                fontSize = 10.sp,
                fontFamily = NothingDotFont
            )
        }
        return
    }

    val wDpInt = widthDp.value.roundToInt().coerceAtLeast(48)
    val hDpInt = heightDp.value.roundToInt().coerceAtLeast(48)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                TouchShieldFrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    blockChildTouches = blockTouches
                    try {
                        val hostView: AppWidgetHostView = appWidgetHost.createView(ctx, appWidgetId, info)
                        hostView.setAppWidget(appWidgetId, info)
                        hostView.layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                        hostView.setPadding(0, 0, 0, 0)
                        applyWidgetSize(hostView, wDpInt, hDpInt)
                        addView(hostView)
                    } catch (_: Exception) {
                    }
                }
            },
            update = { container ->
                container.blockChildTouches = blockTouches
                val hostView = container.getChildAt(0) as? AppWidgetHostView
                if (hostView != null) {
                    applyWidgetSize(hostView, wDpInt, hDpInt)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun applyWidgetSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
    try {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(options, listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
        }
    } catch (_: Exception) {
    }
}

fun calculateRecommendedSpans(
    info: AppWidgetProviderInfo,
    maxCols: Int,
    maxRows: Int
): Pair<Int, Int> {
    val rawW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
        info.targetCellWidth
    } else {
        ceil((info.minWidth + 30) / 70.0).toInt().coerceAtLeast(1)
    }
    val rawH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
        info.targetCellHeight
    } else {
        ceil((info.minHeight + 30) / 70.0).toInt().coerceAtLeast(1)
    }
    return rawW.coerceIn(1, maxCols) to rawH.coerceIn(1, maxRows)
}

private data class ExternalWidgetGroup(
    val packageName: String,
    val appLabel: String,
    val widgets: List<ExternalWidgetEntry>
)

private data class ExternalWidgetEntry(
    val provider: AppWidgetProviderInfo,
    val label: String,
    val spanCols: Int,
    val spanRows: Int
)

/**
 * Unified Nothing OS + Third-Party App Widget Picker with Search, Grouped Apps, and Visual Previews.
 */
@Composable
fun UnifiedWidgetPickerDialog(
    gridColumns: Int,
    gridRows: Int,
    onSelectBuiltIn: (BuiltInWidgetType) -> Unit,
    onSelectExternal: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Nothing (26), 1 = App Widgets
    var searchQuery by remember { mutableStateOf("") }
    var appGroups by remember { mutableStateOf<List<ExternalWidgetGroup>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    val expandedPackages = remember { mutableStateMapOf<String, Boolean>() }

    // Load all installed 3rd-party widget providers asynchronously
    LaunchedEffect(gridColumns, gridRows) {
        appGroups = withContext(Dispatchers.IO) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val pm = context.packageManager
                val providers = manager.installedProviders
                val byPkg = providers.groupBy { it.provider.packageName }
                byPkg.mapNotNull { (pkg, list) ->
                    try {
                        val appLabel = try {
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        } catch (_: Exception) {
                            pkg
                        }
                        val entries = list.mapNotNull { info ->
                            try {
                                val label = info.loadLabel(pm).orEmpty().ifBlank { appLabel }
                                val (sc, sr) = calculateRecommendedSpans(info, gridColumns, gridRows)
                                ExternalWidgetEntry(info, label, sc, sr)
                            } catch (_: Exception) {
                                null
                            }
                        }.sortedBy { it.label.lowercase() }
                        if (entries.isEmpty()) null else ExternalWidgetGroup(pkg, appLabel, entries)
                    } catch (_: Exception) {
                        null
                    }
                }.sortedBy { it.appLabel.lowercase() }
            } catch (_: Exception) {
                emptyList()
            }
        }
        // Auto-expand the first 2 app groups so previews are immediately visible
        appGroups.take(2).forEach { expandedPackages[it.packageName] = true }
        isLoadingApps = false
    }

    val filteredBuiltIn = remember(searchQuery) {
        val q = searchQuery.trim()
        val list = if (q.isEmpty()) BuiltInWidgetType.entries else BuiltInWidgetType.entries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
        list.groupBy { it.category }
    }

    val filteredAppGroups = remember(appGroups, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) appGroups
        else appGroups.mapNotNull { group ->
            if (group.appLabel.contains(q, ignoreCase = true)) group
            else {
                val matching = group.widgets.filter { it.label.contains(q, ignoreCase = true) }
                if (matching.isEmpty()) null else group.copy(widgets = matching)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = NothingTheme.colors.background,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.86f)
                .border(1.dp, NothingTheme.colors.hairline, RoundedCornerShape(28.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "WIDGETS",
                            color = NothingTheme.colors.onSurface,
                            fontSize = 18.sp,
                            fontFamily = NothingDotFont,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Tap any widget to add to current page",
                            color = NothingTheme.colors.muted,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NothingTheme.colors.surfaceElevated)
                            .clickable { onDismiss() }
                    ) {
                        Icon(Icons.Default.Close, "Close", tint = NothingTheme.colors.onSurface, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Tab Switcher: Nothing (26) | App Widgets
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WidgetTabPill(
                        label = "Nothing (${BuiltInWidgetType.entries.size})",
                        selected = activeTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 0 }
                    )
                    WidgetTabPill(
                        label = "App Widgets (${appGroups.sumOf { it.widgets.size }})",
                        selected = activeTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 1 }
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Search bar
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    cursorBrush = SolidColor(NothingPalette.Red),
                    textStyle = TextStyle(color = NothingTheme.colors.onSurface, fontSize = 14.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(NothingTheme.colors.surfaceElevated)
                        .padding(horizontal = 14.dp),
                    decorationBox = { inner ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Default.Search, null, tint = NothingTheme.colors.muted, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search widgets...", color = NothingTheme.colors.muted, fontSize = 13.sp)
                                }
                                inner()
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    Icons.Default.Close,
                                    "Clear",
                                    tint = NothingTheme.colors.muted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))

                if (activeTab == 0) {
                    // Built-in 26 Nothing OS Widgets
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        filteredBuiltIn.forEach { (category, list) ->
                            item(key = "cat_$category") {
                                Text(
                                    text = category,
                                    color = NothingPalette.Red,
                                    fontSize = 11.sp,
                                    fontFamily = NothingDotFont,
                                    letterSpacing = 1.6.sp,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }
                            items(list.chunked(2), key = { pair -> pair.joinToString("_") { it.name } }) { rowPair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowPair.forEach { wt ->
                                        BuiltInWidgetPreviewTile(
                                            type = wt,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onSelectBuiltIn(wt) }
                                        )
                                    }
                                    if (rowPair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Third-Party Android App Widgets with Visual Previews!
                    if (isLoadingApps) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Text("LOADING APP WIDGETS...", color = NothingTheme.colors.muted, fontSize = 12.sp, fontFamily = NothingDotFont)
                        }
                    } else if (filteredAppGroups.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Text("No matching app widgets found.", color = NothingTheme.colors.muted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredAppGroups, key = { it.packageName }) { group ->
                                val isExpanded = searchQuery.isNotBlank() || (expandedPackages[group.packageName] == true)
                                ExternalAppWidgetGroupCard(
                                    group = group,
                                    expanded = isExpanded,
                                    onToggleExpand = {
                                        expandedPackages[group.packageName] = !isExpanded
                                    },
                                    onSelectWidget = { provider ->
                                        onSelectExternal(provider)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) NothingPalette.Red else NothingTheme.colors.surfaceElevated)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) NothingTheme.colors.onRed else NothingTheme.colors.onSurface,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BuiltInWidgetPreviewTile(
    type: BuiltInWidgetType,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(NothingTheme.colors.surface)
            .border(1.dp, NothingTheme.colors.hairline, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NothingTheme.colors.surfaceElevated)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${type.defaultColSpan}×${type.defaultRowSpan}",
                    color = NothingTheme.colors.onSurface,
                    fontSize = 10.sp,
                    fontFamily = NothingDotFont
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(NothingPalette.Red)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = type.title,
            color = NothingTheme.colors.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = type.subtitle,
            color = NothingTheme.colors.muted,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun ExternalAppWidgetGroupCard(
    group: ExternalWidgetGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectWidget: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    var appIcon by remember(group.packageName) { mutableStateOf<Bitmap?>(IconCache.get(group.packageName, false)) }

    LaunchedEffect(group.packageName) {
        if (appIcon == null) {
            appIcon = IconCache.load(context, group.packageName, false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NothingTheme.colors.surface)
            .border(1.dp, NothingTheme.colors.hairline, RoundedCornerShape(22.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(NothingTheme.colors.surfaceElevated)
            ) {
                val bmp = appIcon
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = group.appLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Widgets, null, tint = NothingTheme.colors.muted, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.appLabel,
                    color = NothingTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.widgets.size} widget${if (group.widgets.size == 1) "" else "s"}",
                    color = NothingTheme.colors.muted,
                    fontSize = 11.sp
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = NothingTheme.colors.muted,
                modifier = Modifier.size(20.dp)
            )
        }

        if (expanded) {
            HorizontalDivider(color = NothingTheme.colors.hairline)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(group.widgets, key = { it.provider.provider.flattenToShortString() }) { entry ->
                    ExternalWidgetPreviewCard(
                        entry = entry,
                        fallbackIcon = appIcon,
                        onClick = { onSelectWidget(entry.provider) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExternalWidgetPreviewCard(
    entry: ExternalWidgetEntry,
    fallbackIcon: Bitmap?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember(entry.provider.provider) { mutableStateOf<Bitmap?>(null) }
    val hasPreviewLayout = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && entry.provider.previewLayout != 0

    LaunchedEffect(entry.provider.provider) {
        previewBitmap = withContext(Dispatchers.IO) {
            try {
                val densityDpi = context.resources.displayMetrics.densityDpi
                val drawable = entry.provider.loadPreviewImage(context, densityDpi)
                    ?: entry.provider.loadIcon(context, densityDpi)
                if (drawable != null) {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceIn(96, 420) ?: 240
                    val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceIn(96, 260) ?: 160
                    drawable.toBitmap(w, h, Bitmap.Config.ARGB_8888)
                } else null
            } catch (_: Exception) {
                null
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NothingTheme.colors.surfaceDeep)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = entry.label,
                color = NothingTheme.colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${entry.spanCols}×${entry.spanRows}",
                color = NothingPalette.Red,
                fontSize = 10.sp,
                fontFamily = NothingDotFont
            )
        }

        Spacer(Modifier.height(8.dp))

        // Real visual preview box (supports previewImage drawable, Android 12+ previewLayout, or app icon fallback)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(NothingTheme.colors.surfaceElevated)
                .padding(8.dp)
        ) {
            val bmp = previewBitmap
            when {
                bmp != null -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = entry.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                hasPreviewLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    AndroidView(
                        factory = { ctx ->
                            TouchShieldFrameLayout(ctx).apply {
                                blockChildTouches = true
                                try {
                                    val rv = android.widget.RemoteViews(
                                        entry.provider.provider.packageName,
                                        entry.provider.previewLayout
                                    )
                                    val inflated = rv.apply(ctx, this)
                                    addView(inflated)
                                } catch (_: Exception) {
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                fallbackIcon != null -> {
                    Image(
                        bitmap = fallbackIcon.asImageBitmap(),
                        contentDescription = entry.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(48.dp)
                    )
                }
                else -> {
                    Icon(Icons.Default.Widgets, null, tint = NothingTheme.colors.muted, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
