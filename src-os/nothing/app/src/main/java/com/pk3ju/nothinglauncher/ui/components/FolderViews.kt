package com.pk3ju.nothinglauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.HomeItem
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlin.math.ceil

/**
 * Nothing OS Folder Tile — dynamically scales preview app icons to fit the folder bounds
 * and app count cleanly across both phones and tablets (1×1, 2×1, 2×2+).
 */
@Composable
fun NothingFolderTile(
    folder: HomeItem.Folder,
    appsByPackage: Map<String, AppInfo>,
    settings: LauncherSettings,
    iconSize: Dp = 56.dp,
    interactive: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val apps = remember(folder.packages, appsByPackage) {
        folder.packages.mapNotNull { appsByPackage[it] }
    }
    val isOneByOne = folder.colSpan == 1 && folder.rowSpan == 1
    val shape = when {
        isOneByOne && settings.circleIcons -> CircleShape
        isOneByOne -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(24.dp)
    }

    if (isOneByOne) {
        val gap = 2.dp
        val miniIconSize = if (settings.circleIcons) {
            ((iconSize * 0.78f - gap) / 2f).coerceIn(12.dp, 28.dp)
        } else {
            ((iconSize * 0.84f - gap) / 2f).coerceIn(12.dp, 30.dp)
        }
        val previewApps = apps.take(4)
        val rows = previewApps.chunked(2)

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(iconSize)
                .clip(shape)
                .background(colors.surface)
                .then(if (colors.isLight) Modifier.border(0.75.dp, colors.hairline, shape) else Modifier)
                .then(if (interactive) Modifier.clickable { onClick() } else Modifier)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { rowApps ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowApps.forEach { app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = settings.monochromeIcons,
                                iconStyleMode = settings.iconStyleMode,
                                circleShape = settings.circleIcons,
                                showLabel = false,
                                iconSize = miniIconSize,
                                interactive = false
                            )
                        }
                    }
                }
            }
        }
    } else {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .clip(shape)
                .background(colors.surface)
                .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, shape) else Modifier)
                .then(if (interactive) Modifier.clickable { onClick() } else Modifier)
                .padding(8.dp)
        ) {
            val isVerticalStrip = folder.colSpan == 1 && folder.rowSpan >= 2
            val isHorizontalStrip = folder.rowSpan == 1 && folder.colSpan >= 2
            val previewApps = if (isVerticalStrip) apps.take(3) else if (isHorizontalStrip) apps.take(4) else apps.take(9)
            val effectiveCount = previewApps.size.coerceAtLeast(1)

            val cols = when {
                isVerticalStrip -> 1
                isHorizontalStrip -> effectiveCount.coerceAtMost(4)
                effectiveCount == 1 -> 1
                effectiveCount <= 4 -> 2
                else -> 3
            }
            val rowCount = ceil(effectiveCount / cols.toFloat()).toInt().coerceAtLeast(1)
            val gap = 4.dp

            val availW = (maxWidth - gap * (cols - 1)).coerceAtLeast(16.dp)
            val availH = (maxHeight - gap * (rowCount - 1)).coerceAtLeast(16.dp)
            val cellIconSize = (minOf(availW / cols, availH / rowCount) * 0.94f).coerceIn(20.dp, 72.dp)
            val rows = previewApps.chunked(cols)

            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { rowApps ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowApps.forEach { app ->
                            NothingAppIcon(
                                app = app,
                                monochrome = settings.monochromeIcons,
                                iconStyleMode = settings.iconStyleMode,
                                circleShape = settings.circleIcons,
                                showLabel = false,
                                iconSize = cellIconSize,
                                interactive = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expanded Nothing OS Folder popup dialog — theme-adaptive with Nothing dot-matrix title.
 */
@Composable
fun ExpandedFolderDialog(
    folder: HomeItem.Folder,
    appsByPackage: Map<String, AppInfo>,
    settings: LauncherSettings,
    onLaunchPackage: (String) -> Unit,
    onRename: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    var titleText by remember(folder.id, folder.title) { mutableStateOf(folder.title) }
    var editingItems by remember { mutableStateOf(false) }

    val apps = remember(folder.packages, appsByPackage) {
        folder.packages.mapNotNull { appsByPackage[it] }
    }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(folder.id) { appeared = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "folderScale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(160),
        label = "folderAlpha"
    )

    Dialog(onDismissRequest = {
        if (titleText != folder.title) onRename(titleText)
        onDismiss()
    }) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = dialogScale
                    scaleY = dialogScale
                    alpha = dialogAlpha
                }
                .border(1.dp, colors.hairline, RoundedCornerShape(28.dp))
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BasicTextField(
                        value = titleText,
                        onValueChange = { if (it.length <= 24) titleText = it },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(
                            color = colors.onSurface,
                            fontSize = 20.sp,
                            fontFamily = NothingDotFont,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { editingItems = !editingItems }) {
                        Text(
                            text = if (editingItems) "DONE" else "EDIT",
                            color = if (editingItems) colors.red else colors.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingDotFont
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val rows = apps.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    rows.forEach { rowApps ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowApps.forEach { app ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box {
                                        NothingAppIcon(
                                            app = app,
                                            monochrome = settings.monochromeIcons,
                                            iconStyleMode = settings.iconStyleMode,
                                            circleShape = settings.circleIcons,
                                            showLabel = true,
                                            iconSize = 56.dp,
                                            onClick = {
                                                if (!editingItems) {
                                                    onLaunchPackage(app.packageName)
                                                    onDismiss()
                                                }
                                            },
                                            onLongClick = { editingItems = true }
                                        )
                                        if (editingItems) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.red)
                                                    .clickable { onRemoveApp(app.packageName) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove from folder",
                                                    tint = colors.onRed,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = {
                        if (titleText != folder.title) onRename(titleText)
                        onDismiss()
                    }) {
                        Text("CLOSE", color = colors.muted, fontFamily = NothingDotFont, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
