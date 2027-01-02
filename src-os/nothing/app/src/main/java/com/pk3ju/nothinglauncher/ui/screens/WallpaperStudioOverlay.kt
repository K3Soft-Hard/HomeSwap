package com.pk3ju.nothinglauncher.ui.screens

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

private object SystemWallpaperCache {
    @Volatile
    var cachedBitmap: Bitmap? = null
}

/**
 * Safely loads the current system wallpaper drawable into a downscaled Bitmap
 * with peek/builtIn fallbacks and in-memory caching.
 */
@Composable
fun rememberSystemWallpaperBitmap(reloadKey: Any = Unit): Bitmap? {
    val context = LocalContext.current
    var bmp by remember { mutableStateOf(SystemWallpaperCache.cachedBitmap) }
    LaunchedEffect(context, reloadKey) {
        val loaded = withContext(Dispatchers.IO) {
            loadSystemWallpaperSafely(context)
        }
        if (loaded != null) {
            SystemWallpaperCache.cachedBitmap = loaded
            bmp = loaded
        }
    }
    return bmp
}

private fun loadSystemWallpaperSafely(context: Context): Bitmap? {
    val wm = try { WallpaperManager.getInstance(context) } catch (_: Exception) { return null }
    val drawable = try {
        wm.drawable
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    } ?: try {
        wm.peekDrawable()
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    } ?: try {
        wm.getBuiltInDrawable(720, 1280, true, 0.5f, 0.5f)
    } catch (_: Exception) {
        null
    } ?: return null

    return try {
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(720) ?: 540
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(1280) ?: 960
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(c)
        out
    } catch (_: Exception) {
        null
    }
}

/**
 * Fast downscaled 2-pass box blur that guarantees Atmosphere works at full brightness
 * on all Android versions (including API 29/30 where Compose Modifier.blur is a no-op).
 */
@Composable
fun rememberBlurredBitmap(source: Bitmap?, blurDp: Float): Bitmap? {
    var blurred by remember(source, blurDp) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(source, blurDp) {
        if (source == null || blurDp <= 0f) {
            blurred = null
            return@LaunchedEffect
        }
        blurred = withContext(Dispatchers.IO) {
            blurBitmapFast(source, radius = (blurDp / 3.5f).toInt().coerceIn(3, 18))
        }
    }
    return blurred
}

private fun blurBitmapFast(source: Bitmap, radius: Int): Bitmap? {
    return try {
        val targetW = 160
        val targetH = ((source.height.toFloat() / source.width.toFloat().coerceAtLeast(1f)) * targetW)
            .toInt().coerceIn(90, 320)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        val w = scaled.width
        val h = scaled.height
        val pix = IntArray(w * h)
        scaled.getPixels(pix, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        val div = radius * 2 + 1

        // Pass 1: Horizontal + Vertical box blur (repeated twice for smooth Gaussian feel)
        repeat(2) {
            for (y in 0 until h) {
                var rSum = 0; var gSum = 0; var bSum = 0
                val rowOff = y * w
                for (i in -radius..radius) {
                    val px = pix[rowOff + i.coerceIn(0, w - 1)]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = pix[rowOff + (x - radius).coerceIn(0, w - 1)]
                    val inPx = pix[rowOff + (x + radius + 1).coerceIn(0, w - 1)]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0
                for (i in -radius..radius) {
                    val px = temp[i.coerceIn(0, h - 1) * w + x]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pix[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                    val inPx = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
        }
        Bitmap.createBitmap(pix, w, h, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }
}

/**
 * Renders a wallpaper Bitmap with crop-clamped panning & zooming so dragging
 * aligns within the actual image bounds and never exposes black margins.
 */
@Composable
fun CroppableWallpaperImage(
    bitmap: Bitmap,
    blurDp: Float,
    wallpaperScale: Float,
    wallpaperOffsetX: Float,
    wallpaperOffsetY: Float,
    modifier: Modifier = Modifier
) {
    val blurredBmp = rememberBlurredBitmap(bitmap, blurDp)
    val displayBmp = if (blurDp > 0f && blurredBmp != null) blurredBmp else bitmap
    androidx.compose.foundation.layout.BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .then(if (blurDp > 0f && blurredBmp == null) Modifier.blur(blurDp.dp) else Modifier)
    ) {
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
        val coverScale = maxOf(boxW / bmpW, boxH / bmpH)
        val userZoom = wallpaperScale.coerceIn(1f, 3.5f)
        val renderedW = bmpW * coverScale * userZoom
        val renderedH = bmpH * coverScale * userZoom
        val maxPanX = ((renderedW - boxW) / 2f).coerceAtLeast(0f)
        val maxPanY = ((renderedH - boxH) / 2f).coerceAtLeast(0f)
        val tx = wallpaperOffsetX.coerceIn(-1f, 1f) * maxPanX
        val ty = wallpaperOffsetY.coerceIn(-1f, 1f) * maxPanY

        Image(
            bitmap = displayBmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = (renderedW / boxW).coerceAtLeast(1f)
                    scaleY = (renderedH / boxH).coerceAtLeast(1f)
                    translationX = tx
                    translationY = ty
                }
        )
    }
}

/**
 * Authentic Nothing OS "Set wallpaper on" / Adjust screen (Home screen only — no Lock screen option):
 * - Single centered "Home screen" live preview card with crisp 2dp white outline border.
 * - Supports pinch-to-zoom and drag/pan gestures for framing custom picked pictures.
 * - Two circular toggles below: "Atmosphere" (strong full-brightness blur) and "Glass" (soft subtle liquid glass).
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
    val sysBitmap = rememberSystemWallpaperBitmap()
    BackHandler(onBack = onBack)

    var scale by remember(settings.wallpaperScale) { mutableFloatStateOf(settings.wallpaperScale) }
    var offX by remember(settings.wallpaperOffsetX) { mutableFloatStateOf(settings.wallpaperOffsetX) }
    var offY by remember(settings.wallpaperOffsetY) { mutableFloatStateOf(settings.wallpaperOffsetY) }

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

            Spacer(Modifier.weight(0.45f))

            // Single centered "Home screen" preview card with pinch-to-zoom & drag/pan framing
            Box(
                modifier = Modifier
                    .width(214.dp)
                    .aspectRatio(0.47f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(2.dp, colors.onSurface, RoundedCornerShape(28.dp))
                    .pointerInput(settings.wallpaperPreset) {
                        if (settings.wallpaperPreset == LauncherPrefs.WALLPAPER_CUSTOM) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                val nextX = (offX + pan.x / (size.width * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                                val nextY = (offY + pan.y / (size.height * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                                scale = nextScale
                                offX = nextX
                                offY = nextY
                                prefs.setWallpaperTransform(nextScale, nextX, nextY)
                            }
                        }
                    }
            ) {
                HomeWallpaperPreviewBackdrop(
                    preset = settings.wallpaperPreset,
                    isLight = settings.isLightTheme,
                    customBitmap = customBitmap,
                    systemBitmap = sysBitmap,
                    atmosphere = settings.wallpaperAtmosphere,
                    glass = settings.wallpaperGlass,
                    wallpaperScale = scale,
                    wallpaperOffsetX = offX,
                    wallpaperOffsetY = offY
                )

                // Miniature Nothing OS home screen layout wireframe overlay
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Top widgets row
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

            Spacer(Modifier.height(12.dp))
            Text(
                text = if (settings.wallpaperPreset == LauncherPrefs.WALLPAPER_CUSTOM) {
                    "Pinch or drag to frame"
                } else {
                    "Home screen"
                },
                color = colors.muted,
                fontSize = 12.sp,
                fontFamily = NothingSansFont
            )

            Spacer(Modifier.weight(0.55f))

            // 2 circular icon toggles: Atmosphere (full-brightness blur) & Glass (soft liquid glass)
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
                    label = "Reset frame",
                    selected = false,
                    onClick = {
                        scale = 1f
                        offX = 0f
                        offY = 0f
                        prefs.setWallpaperTransform(1f, 0f, 0f)
                    },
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
    glass: Boolean,
    systemBitmap: Bitmap? = null,
    wallpaperScale: Float = 1f,
    wallpaperOffsetX: Float = 0f,
    wallpaperOffsetY: Float = 0f
) {
    val stripeWidthDp = 10f
    val oddStripesShape = remember(stripeWidthDp) { flutedOddStripesShape(stripeWidthDp) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: sharp (or full-brightness Atmosphere blur — NO darkening)
        PreviewWallpaperContent(
            preset = preset,
            isLight = isLight,
            customBitmap = customBitmap,
            systemBitmap = systemBitmap,
            blurDp = if (atmosphere) 28f else 0f,
            wallpaperScale = wallpaperScale,
            wallpaperOffsetX = wallpaperOffsetX,
            wallpaperOffsetY = wallpaperOffsetY
        )

        // Glass layer: alternating vertical fluted-glass stripes styled like soft, subtle liquid glass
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
                    systemBitmap = systemBitmap,
                    blurDp = if (atmosphere) 32f else 12f,
                    wallpaperScale = wallpaperScale,
                    wallpaperOffsetX = wallpaperOffsetX,
                    wallpaperOffsetY = wallpaperOffsetY
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.09f),
                                    Color.White.copy(alpha = 0.03f),
                                    Color.White.copy(alpha = 0.07f)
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
    systemBitmap: Bitmap?,
    blurDp: Float,
    wallpaperScale: Float,
    wallpaperOffsetX: Float,
    wallpaperOffsetY: Float
) {
    val mod = Modifier
        .fillMaxSize()
        .then(if (blurDp > 0f) Modifier.blur(blurDp.dp) else Modifier)

    when {
        preset == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null -> {
            CroppableWallpaperImage(
                bitmap = customBitmap,
                blurDp = blurDp,
                wallpaperScale = wallpaperScale,
                wallpaperOffsetX = wallpaperOffsetX,
                wallpaperOffsetY = wallpaperOffsetY
            )
        }
        preset == LauncherPrefs.WALLPAPER_SYSTEM && systemBitmap != null -> {
            CroppableWallpaperImage(
                bitmap = systemBitmap,
                blurDp = blurDp,
                wallpaperScale = 1f,
                wallpaperOffsetX = 0f,
                wallpaperOffsetY = 0f
            )
        }
        else -> {
            Canvas(modifier = mod) {
                when (preset) {
                    LauncherPrefs.WALLPAPER_OLED -> drawRect(Color(0xFF000000))
                    LauncherPrefs.WALLPAPER_DOTS -> {
                        drawRect(if (isLight) Color(0xFFF3F4F8) else Color(0xFF0D0D10))
                        val step = 12.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            var x = step
                            while (x < size.width) {
                                drawCircle(
                                    (if (isLight) Color.Black else Color.White).copy(alpha = 0.18f),
                                    1.2.dp.toPx(),
                                    Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }
                    else -> {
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
        val lineW = 0.75.dp.toPx()
        var x = 0f
        var idx = 0
        while (x < size.width) {
            val endX = (x + stripePx).coerceAtMost(size.width)
            if (idx % 2 == 1) {
                // Soft liquid-glass refraction highlight along stripe edge
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = lineW
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.12f),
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
