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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic Nothing OS "Set wallpaper on" screen (Home screen only — no Lock screen option).
 * - Single centered "Home screen" live preview card with crisp 2dp white outline border.
 * - Two circular toggles below: "Atmosphere" (wave icon) and "Glass" (flower/prism icon).
 */
@Composable
fun WallpaperStudioOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    customBitmap: Bitmap?,
    onPickCustomPhoto: () -> Unit,
    onEditHomeLayout: () -> Unit,
    onBack: () -> Unit
) {
    val colors = NothingTheme.colors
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
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: Back arrow left, centered "Set wallpaper on" title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Set wallpaper on",
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.weight(0.55f))

            // Single centered "Home screen" preview card with crisp 2dp white outline border
            Box(
                modifier = Modifier
                    .width(214.dp)
                    .aspectRatio(0.47f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(2.dp, colors.onSurface, RoundedCornerShape(28.dp))
                    .clickable(onClick = onPickCustomPhoto)
            ) {
                HomeWallpaperPreviewBackdrop(
                    preset = settings.wallpaperPreset,
                    isLight = settings.isLightTheme,
                    customBitmap = customBitmap,
                    atmosphere = settings.wallpaperAtmosphere,
                    glass = settings.wallpaperGlass
                )

                // Miniature Nothing OS home screen layout wireframe overlay
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Top widgets row (Clock circle + Weather/Rec pills)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF141414).copy(alpha = 0.88f))
                        ) {
                            Text(
                                text = "MON 3",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 8.sp,
                                fontFamily = NothingDotFont
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF141414).copy(alpha = 0.88f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingPalette.Red.copy(alpha = 0.90f))
                            )
                        }
                    }

                    // Bottom app icons + dock dots
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1A1A).copy(alpha = 0.9f))
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E1E1E).copy(alpha = 0.92f))
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Home screen",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Normal
            )

            Spacer(Modifier.weight(0.65f))

            // 2 circular icon toggles: Atmosphere (wave) & Glass (flower/prism)
            Row(
                horizontalArrangement = Arrangement.spacedBy(56.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                WallpaperEffectCircleToggle(
                    title = "Atmosphere",
                    enabled = settings.wallpaperAtmosphere,
                    onClick = { prefs.setWallpaperAtmosphere(!settings.wallpaperAtmosphere) }
                ) { tint ->
                    AtmosphereWaveIcon(tint = tint, modifier = Modifier.size(24.dp))
                }

                WallpaperEffectCircleToggle(
                    title = "Glass",
                    enabled = settings.wallpaperGlass,
                    onClick = { prefs.setWallpaperGlass(!settings.wallpaperGlass) }
                ) { tint ->
                    GlassPrismIcon(tint = tint, modifier = Modifier.size(24.dp))
                }
            }

            // Subtle source & layout pills at bottom
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                WallpaperSourceChip(
                    icon = Icons.Default.Image,
                    label = "Pick photo",
                    selected = settings.wallpaperPreset == LauncherPrefs.WALLPAPER_CUSTOM,
                    onClick = onPickCustomPhoto,
                    modifier = Modifier.weight(1f)
                )
                WallpaperSourceChip(
                    icon = Icons.Default.Tune,
                    label = if (settings.wallpaperPreset == LauncherPrefs.WALLPAPER_SYSTEM) "System" else "Use system",
                    selected = settings.wallpaperPreset == LauncherPrefs.WALLPAPER_SYSTEM,
                    onClick = { prefs.setWallpaperPreset(LauncherPrefs.WALLPAPER_SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                WallpaperSourceChip(
                    icon = null,
                    label = "Edit grid",
                    selected = false,
                    onClick = {
                        onBack()
                        onEditHomeLayout()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WallpaperEffectCircleToggle(
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    iconContent: @Composable (Color) -> Unit
) {
    val colors = NothingTheme.colors
    val circleBg = if (enabled) colors.onSurface else colors.surfaceElevated
    val iconTint = if (enabled) colors.background else colors.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(circleBg)
        ) {
            iconContent(iconTint)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            color = colors.onSurface,
            fontSize = 13.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = if (enabled) "On" else "Off",
            color = colors.muted,
            fontSize = 12.sp,
            fontFamily = NothingSansFont
        )
    }
}

@Composable
private fun WallpaperSourceChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(if (selected) colors.onSurface else colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.background else colors.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = if (selected) colors.background else colors.onSurface,
            fontSize = 12.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AtmosphereWaveIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        listOf(0.28f, 0.50f, 0.72f).forEach { yFrac ->
            val y = h * yFrac
            val path = Path().apply {
                moveTo(w * 0.14f, y)
                cubicTo(w * 0.30f, y - h * 0.09f, w * 0.42f, y + h * 0.09f, w * 0.56f, y)
                cubicTo(w * 0.68f, y - h * 0.08f, w * 0.78f, y + h * 0.06f, w * 0.86f, y)
            }
            drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun GlassPrismIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val petalR = size.minDimension * 0.15f
        val ringR = size.minDimension * 0.25f
        val stroke = 1.6.dp.toPx()
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            drawCircle(
                color = tint,
                radius = petalR,
                center = Offset(cx + (ringR * cos(angle)).toFloat(), cy + (ringR * sin(angle)).toFloat()),
                style = Stroke(width = stroke)
            )
        }
        drawCircle(color = tint, radius = petalR * 0.65f, center = Offset(cx, cy), style = Stroke(width = stroke))
    }
}

@Composable
fun HomeWallpaperPreviewBackdrop(
    preset: String,
    isLight: Boolean,
    customBitmap: Bitmap?,
    atmosphere: Boolean,
    glass: Boolean
) {
    val stripeWidthDp = 10f
    val oddStripesShape = remember(stripeWidthDp) { flutedOddStripesShape(stripeWidthDp) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: sharp (or Atmosphere-blurred)
        PreviewWallpaperContent(
            preset = preset,
            isLight = isLight,
            customBitmap = customBitmap,
            blurDp = if (atmosphere) 24f else 0f
        )

        if (atmosphere) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF102033).copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.32f),
                                Color(0xFF0A1220).copy(alpha = 0.38f)
                            )
                        )
                    )
            )
        }

        // Glass layer: ONLY odd stripes are blurred + cool blue-tinted + 1dp boundary highlight; even stripes stay sharp
        if (glass) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(oddStripesShape)
            ) {
                PreviewWallpaperContent(
                    preset = preset,
                    isLight = isLight,
                    customBitmap = customBitmap,
                    blurDp = if (atmosphere) 30f else 20f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF1E4B7A).copy(alpha = 0.26f),
                                    Color(0xFF336BA3).copy(alpha = 0.20f),
                                    Color(0xFF0F2640).copy(alpha = 0.28f)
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
private fun PreviewWallpaperContent(
    preset: String,
    isLight: Boolean,
    customBitmap: Bitmap?,
    blurDp: Float
) {
    val mod = Modifier
        .fillMaxSize()
        .then(if (blurDp > 0f) Modifier.blur(blurDp.dp) else Modifier)

    if (preset == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = mod
        )
    } else {
        Canvas(modifier = mod) {
            if (isLight) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F4F8), Color(0xFFDDE1EC), Color(0xFFECEEF4))))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFC9D4EA), Color.Transparent),
                        center = Offset(size.width * 0.65f, size.height * 0.35f),
                        radius = size.minDimension * 0.7f
                    ),
                    radius = size.minDimension * 0.7f,
                    center = Offset(size.width * 0.65f, size.height * 0.35f)
                )
            } else {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1420), Color(0xFF1D2D44), Color(0xFF090D14))))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3E6396), Color(0xFF1B2B42), Color.Transparent),
                        center = Offset(size.width * 0.64f, size.height * 0.36f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.64f, size.height * 0.36f)
                )
            }
        }
    }
}

fun flutedOddStripesShape(stripeWidthDp: Float = 14f): androidx.compose.foundation.shape.GenericShape {
    return androidx.compose.foundation.shape.GenericShape { size, _ ->
        val stripePx = (stripeWidthDp * (size.width / 360f).coerceAtLeast(1f)).coerceAtLeast(14f)
        var x = 0f
        var idx = 0
        while (x < size.width) {
            val endX = (x + stripePx).coerceAtMost(size.width)
            if (idx % 2 == 1) {
                addRect(androidx.compose.ui.geometry.Rect(x, 0f, endX, size.height))
            }
            x += stripePx
            idx++
        }
    }
}

@Composable
fun FlutedGlassStripeHighlights(
    stripeWidthDp: Float = 14f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stripePx = (stripeWidthDp * (size.width / 360f).coerceAtLeast(1f)).coerceAtLeast(14f)
        val lineW = 1.dp.toPx()
        var x = 0f
        var idx = 0
        while (x < size.width) {
            val endX = (x + stripePx).coerceAtMost(size.width)
            if (idx % 2 == 1) {
                // Crisp 1dp highlight along the odd-stripe boundary
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = lineW
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.22f),
                    start = Offset(endX, 0f),
                    end = Offset(endX, size.height),
                    strokeWidth = lineW
                )
            }
            x += stripePx
            idx++
        }
    }
}
