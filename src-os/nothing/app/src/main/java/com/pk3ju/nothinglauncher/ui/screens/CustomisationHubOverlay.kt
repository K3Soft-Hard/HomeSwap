package com.pk3ju.nothinglauncher.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont

/**
 * Nothing OS Customisation Hub ("Home screen" screen):
 * - Pure #000000 background.
 * - Top bar: Back arrow (left), "Home screen" (center), Dark/Light toggle (right).
 * - Live Preview Carousel: Centered 9:19.5 phone frame with realistic widgets/icons + subtle edge peeks.
 * - 3 Circular Action Buttons: Colours, Icon Pack, Layout + 2-dot page indicator.
 * - Bottom Wallpaper Picker Card: 4 portrait thumbnails + "More wallpapers" button.
 */
@Composable
fun CustomisationHubOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    customBitmap: Bitmap?,
    onOpenWallpaperStudio: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenLayoutSettings: () -> Unit = {},
    onPickCustomPhoto: () -> Unit,
    onBack: () -> Unit
) {
    var showIconPackDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val presets = remember {
        listOf(
            LauncherPrefs.WALLPAPER_GLASS,
            LauncherPrefs.WALLPAPER_DOTS,
            LauncherPrefs.WALLPAPER_OLED,
            LauncherPrefs.WALLPAPER_SYSTEM
        )
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // 1. Top Bar (56dp height, 16dp horizontal padding)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(24.dp)
                        .clickable(onClick = onBack)
                )
                Text(
                    text = "Home screen",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
                Icon(
                    imageVector = Icons.Default.Brightness4,
                    contentDescription = "Toggle Dark/Light theme",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(24.dp)
                        .clickable { prefs.setLightTheme(!settings.isLightTheme) }
                )
            }

            // 2. Live Preview Carousel (centered vertically in upper half with subtle edge peeks)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
            ) {
                // Left adjacent page peek (~35% opacity)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-72).dp)
                        .height(256.dp)
                        .aspectRatio(9f / 19.5f)
                        .alpha(0.35f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    BuiltInPresetThumbnail(LauncherPrefs.WALLPAPER_DOTS, customBitmap)
                }

                // Right adjacent page peek (~35% opacity)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 72.dp)
                        .height(256.dp)
                        .aspectRatio(9f / 19.5f)
                        .alpha(0.35f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    BuiltInPresetThumbnail(LauncherPrefs.WALLPAPER_GLASS, customBitmap)
                }

                // Center Active Home Screen Preview (9:19.5 phone frame)
                Box(
                    modifier = Modifier
                        .height(296.dp)
                        .aspectRatio(9f / 19.5f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    HomeWallpaperPreviewBackdrop(
                        preset = settings.wallpaperPreset,
                        isLight = settings.isLightTheme,
                        customBitmap = customBitmap,
                        atmosphere = settings.wallpaperAtmosphere,
                        glass = settings.wallpaperGlass
                    )
                    RealisticHomePreviewContent(settings = settings)
                }
            }

            // 3. 3 Circular Action Buttons Row (56dp circles, 26dp spacing) + 2-dot indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HubCircleAction(
                    icon = Icons.Default.Contrast,
                    label = "Colours",
                    onClick = onOpenThemes
                )
                HubCircleAction(
                    icon = Icons.Default.Category,
                    label = "Icon Pack",
                    onClick = { showIconPackDialog = true }
                )
                HubCircleAction(
                    icon = Icons.Default.Tag,
                    label = "Layout",
                    onClick = onOpenLayoutSettings
                )
            }

            Spacer(Modifier.height(14.dp))

            // Small 2-dot page indicator centered below the 3 buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF555555))
                )
            }

            Spacer(Modifier.height(16.dp))

            // 4. Bottom Wallpaper Picker Card (16dp horizontal margin, 28dp radius, #161616 fill)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF161616))
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEach { presetKey ->
                        val selected = settings.wallpaperPreset == presetKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.55f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color.White else Color(0xFF2C2C2C),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { prefs.setWallpaperPreset(presetKey) }
                        ) {
                            BuiltInPresetThumbnail(presetKey, customBitmap)
                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Icon(Icons.Default.Check, null, tint = Color.Black, modifier = Modifier.size(11.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Bottom centered "More wallpapers" button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenWallpaperStudio)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "More wallpapers",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (showIconPackDialog) {
        AlertDialog(
            onDismissRequest = { showIconPackDialog = false },
            containerColor = Color(0xFF161616),
            titleContentColor = Color.White,
            textContentColor = Color(0xFF8E8E93),
            title = {
                Text("Icon Pack", fontFamily = NothingDotFont, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(LauncherPrefs.ICON_STYLE_SYSTEM, "Original", Color(0xFF4285F4)),
                        Triple(LauncherPrefs.ICON_STYLE_NOTHING_BW, "B&W Nothing", Color.White),
                        Triple(LauncherPrefs.ICON_STYLE_NOTHING_RED, "B&W + Red", NothingPalette.Red)
                    ).forEach { (modeKey, label, dotColor) ->
                        val selected = settings.iconStyleMode == modeKey
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) Color(0xFF262629) else Color(0xFF1E1E20))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color(0xFF2C2C2C),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    prefs.setIconStyleMode(modeKey)
                                    showIconPackDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconPackDialog = false }) {
                    Text("Done", color = Color.White, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun HubCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E1E1E))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = NothingSansFont
        )
    }
}

@Composable
private fun RealisticHomePreviewContent(settings: LauncherSettings) {
    val accent = when (settings.themeAccentColor) {
        LauncherPrefs.ACCENT_AMBER -> Color(0xFFF59E0B)
        LauncherPrefs.ACCENT_BLUE -> Color(0xFF3B82F6)
        else -> NothingPalette.Red
    }
    val widgetFill = when (settings.themeSurfaceStyle) {
        LauncherPrefs.THEME_STYLE_LUCENT -> if (settings.isLightTheme) Color(0xA6FFFFFF) else Color(0xA6181818)
        LauncherPrefs.THEME_STYLE_DYNAMIC -> if (settings.isLightTheme) Color(0xFFEAF0F6) else Color(0xFF1C232D)
        else -> if (settings.isLightTheme) Color(0xFFFFFFFF) else Color(0xFF1A1A1E)
    }
    val textMain = if (settings.isLightTheme) Color(0xFF111114) else Color.White
    val textMuted = if (settings.isLightTheme) Color(0xFF63636A) else Color(0xFF9E9EA6)
    val borderCol = if (settings.isLightTheme) Color(0x33000000) else Color(0x40FFFFFF)

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        // Top mini widgets
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(widgetFill)
                        .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("10:08", color = textMain, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                        Text("SAT 2", color = textMuted, fontSize = 6.sp, fontFamily = NothingDotFont)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(widgetFill)
                        .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text("86%", color = textMain, fontSize = 9.sp, fontFamily = NothingDotFont)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(widgetFill)
                    .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CLEAR", color = textMain, fontSize = 7.sp, fontFamily = NothingDotFont)
                    Text("12°", color = accent, fontSize = 9.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom dock icons + search pill
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val sampleCols = listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335))
                repeat(4) { i ->
                    val isSys = settings.iconStyleMode == LauncherPrefs.ICON_STYLE_SYSTEM
                    val iconBg = if (isSys) sampleCols[i] else widgetFill
                    val dotCol = if (isSys) Color.White else if (i == 1 && settings.iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_RED) accent else textMain
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(iconBg)
                            .border(0.5.dp, borderCol, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotCol)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(CircleShape)
                    .background(widgetFill)
                    .border(0.75.dp, borderCol, CircleShape)
                    .padding(horizontal = 7.dp)
            ) {
                Icon(Icons.Default.Search, null, tint = textMain, modifier = Modifier.size(10.dp))
                Spacer(Modifier.width(4.dp))
                Text("Search", color = textMuted, fontSize = 7.sp, fontFamily = NothingSansFont)
            }
        }
    }
}

@Composable
private fun BuiltInPresetThumbnail(presetKey: String, customBitmap: Bitmap?) {
    when {
        presetKey == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null -> {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        presetKey == LauncherPrefs.WALLPAPER_GLASS -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF101824), Color(0xFF28466B), Color(0xFF0A0F17))))
            )
        }
        presetKey == LauncherPrefs.WALLPAPER_DOTS -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFF0D0D10))
                val step = 12.dp.toPx()
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawCircle(Color.White.copy(alpha = 0.22f), 1.2.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        presetKey == LauncherPrefs.WALLPAPER_SYSTEM -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F242D), Color(0xFF14171D))))
            ) {
                Text("SYS", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, fontFamily = NothingDotFont)
            }
        }
        else -> {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050507)))
        }
    }
}
