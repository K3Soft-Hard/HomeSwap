package com.pk3ju.nothinglauncher.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPillSwitch
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme

/**
 * Nothing OS Themes screen:
 * - Top: 2 side-by-side live preview cards showing Home screen (widgets, icons, bottom search bar).
 * - Middle: 3-option segmented pill selector: Lucent, Classic, Dynamic.
 * - Bottom: Rounded container with Dark theme toggle, Colour (Red, Amber, Blue),
 *   and "Apply icons to Home screen only" toggle.
 */
@Composable
fun ThemesOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    customBitmap: Bitmap?,
    onBack: () -> Unit
) {
    val colors = NothingTheme.colors
    val cardBg = if (colors.isLight) colors.surface else Color(0xFF141414)
    val cardBorder = if (colors.isLight) colors.hairline else Color(0xFF2C2C2C)

    BackHandler(onBack = onBack)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top back arrow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, cardBorder, CircleShape)
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Large NDot header
            Text(
                text = "Themes",
                color = colors.onSurface,
                fontSize = 32.sp,
                fontFamily = NothingDotFont,
                modifier = Modifier.padding(top = 14.dp, bottom = 18.dp, start = 4.dp)
            )

            // 1. Top: 2 side-by-side live preview cards showing Home screen (widgets, icons, search bar)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeLivePreviewCard(
                    label = "Home screen",
                    settings = settings,
                    customBitmap = customBitmap,
                    isDrawerPreview = false,
                    modifier = Modifier.weight(1f)
                )
                ThemeLivePreviewCard(
                    label = if (settings.iconsHomeOnly) "Drawer (Original)" else "App drawer",
                    settings = settings,
                    customBitmap = customBitmap,
                    isDrawerPreview = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            // 2. Middle: 3-option segmented pill selector (Lucent / Classic / Dynamic)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(cardBg)
                    .border(1.dp, cardBorder, CircleShape)
                    .padding(5.dp)
            ) {
                listOf(
                    LauncherPrefs.THEME_STYLE_LUCENT to "Lucent",
                    LauncherPrefs.THEME_STYLE_CLASSIC to "Classic",
                    LauncherPrefs.THEME_STYLE_DYNAMIC to "Dynamic"
                ).forEach { (styleKey, label) ->
                    val selected = settings.themeSurfaceStyle == styleKey
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                        label = "segScale"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) colors.onSurface else Color.Transparent,
                        label = "segBg"
                    )
                    val textCol by animateColorAsState(
                        targetValue = if (selected) colors.background else colors.muted,
                        label = "segTxt"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { prefs.setThemeSurfaceStyle(styleKey) }
                            .padding(vertical = 11.dp)
                    ) {
                        Text(
                            text = label,
                            color = textCol,
                            fontSize = 13.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 3. Bottom rows inside a clean rounded container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
            ) {
                // Dark theme toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { prefs.setLightTheme(!settings.isLightTheme) }
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "Dark theme",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    NothingPillSwitch(
                        checked = !settings.isLightTheme,
                        onCheckedChange = { prefs.setLightTheme(!it) },
                        monochrome = true
                    )
                }

                HorizontalDivider(color = cardBorder, thickness = 1.dp)

                // Colour (3 selectable circular accent dots: Nothing Red, Amber/Orange, Blue)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "Colour",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            LauncherPrefs.ACCENT_RED to Color(0xFFD71921),
                            LauncherPrefs.ACCENT_AMBER to Color(0xFFF59E0B),
                            LauncherPrefs.ACCENT_BLUE to Color(0xFF3B82F6)
                        ).forEach { (accentKey, dotColor) ->
                            val selected = settings.themeAccentColor == accentKey
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.onSurface else cardBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { prefs.setThemeAccentColor(accentKey) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = cardBorder, thickness = 1.dp)

                // Apply icons to Home screen only
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { prefs.setIconsHomeOnly(!settings.iconsHomeOnly) }
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "Apply icons to Home screen only",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    NothingPillSwitch(
                        checked = settings.iconsHomeOnly,
                        onCheckedChange = { prefs.setIconsHomeOnly(it) },
                        monochrome = true
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    label: String,
    settings: LauncherSettings,
    customBitmap: Bitmap?,
    isDrawerPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val accentColor = when (settings.themeAccentColor) {
        LauncherPrefs.ACCENT_AMBER -> Color(0xFFF59E0B)
        LauncherPrefs.ACCENT_BLUE -> Color(0xFF3B82F6)
        else -> Color(0xFFD71921)
    }

    val widgetFill = when (settings.themeSurfaceStyle) {
        LauncherPrefs.THEME_STYLE_LUCENT -> if (settings.isLightTheme) Color(0xA6FFFFFF) else Color(0xA6181818)
        LauncherPrefs.THEME_STYLE_DYNAMIC -> if (settings.isLightTheme) Color(0xFFEAF0F6) else Color(0xFF1C232D)
        else -> if (settings.isLightTheme) Color(0xFFFFFFFF) else Color(0xFF1A1A1E)
    }
    val iconFill = if (settings.themeSurfaceStyle == LauncherPrefs.THEME_STYLE_LUCENT) {
        if (settings.isLightTheme) Color(0xB8FFFFFF) else Color(0xB8181818)
    } else {
        widgetFill
    }
    val widgetBorder = if (settings.isLightTheme) Color(0x33000000) else Color(0x4DFFFFFF)
    val showColoredIcons = isDrawerPreview && settings.iconsHomeOnly
    val sampleOriginalColors = listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.58f)
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, colors.onSurface.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
        ) {
            // Live wallpaper backdrop
            HomeWallpaperPreviewBackdrop(
                preset = settings.wallpaperPreset,
                isLight = settings.isLightTheme,
                customBitmap = customBitmap,
                atmosphere = settings.wallpaperAtmosphere,
                glass = settings.wallpaperGlass
            )

            if (isDrawerPreview) {
                // Mini Drawer preview
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.drawerBg.copy(alpha = 0.88f))
                        .padding(10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Top mini search pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(CircleShape)
                                .background(widgetFill)
                                .border(0.75.dp, widgetBorder, CircleShape)
                                .padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Search, null, tint = colors.muted, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Search", color = colors.muted, fontSize = 8.sp, fontFamily = NothingSansFont)
                        }

                        // Mini 4x3 icon grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { row ->
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    repeat(4) { col ->
                                        val idx = (row * 4 + col) % sampleOriginalColors.size
                                        val iconBg = if (showColoredIcons) sampleOriginalColors[idx] else iconFill
                                        val dotTint = if (showColoredIcons) Color.White else if (idx == 0) accentColor else colors.onSurface.copy(alpha = 0.8f)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(iconBg)
                                                .border(0.5.dp, widgetBorder, CircleShape)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(dotTint)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                    }
                }
            } else {
                // Mini Home Screen preview (widgets + icons + bottom search bar)
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    // Mini widgets row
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
                                .border(0.75.dp, widgetBorder, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = "12:30",
                                color = colors.onSurface,
                                fontSize = 11.sp,
                                fontFamily = NothingDotFont,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(widgetFill)
                                .border(0.75.dp, widgetBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text("84%", color = colors.onSurface, fontSize = 9.sp, fontFamily = NothingDotFont)
                            }
                        }
                    }

                    // Mini icons + bottom search bar
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            repeat(4) { i ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(iconFill)
                                        .border(0.5.dp, widgetBorder, CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (i == 1) accentColor else colors.onSurface.copy(alpha = 0.85f))
                                    )
                                }
                            }
                        }

                        // Bottom search pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(CircleShape)
                                .background(widgetFill)
                                .border(0.75.dp, widgetBorder, CircleShape)
                                .padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Search, null, tint = accentColor, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (settings.searchBarMode == LauncherPrefs.SEARCH_MODE_GOOGLE) "Google" else "Search",
                                color = colors.muted,
                                fontSize = 8.sp,
                                fontFamily = NothingSansFont
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = colors.muted,
            fontSize = 12.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium
        )
    }
}
