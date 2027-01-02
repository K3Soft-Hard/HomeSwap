package com.pk3ju.nothinglauncher.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.IconCache
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlin.math.cos
import kotlin.math.sin

private val HighContrastMonoFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.238f, 0.801f, 0.081f, 0f, -15f,
            0.238f, 0.801f, 0.081f, 0f, -15f,
            0.238f, 0.801f, 0.081f, 0f, -15f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val HighContrastRedFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.238f * (215f / 255f), 0.801f * (215f / 255f), 0.081f * (215f / 255f), 0f, -15f * (215f / 255f),
            0.238f * (25f / 255f),  0.801f * (25f / 255f),  0.081f * (25f / 255f),  0f, -15f * (25f / 255f),
            0.238f * (33f / 255f),  0.801f * (33f / 255f),  0.081f * (33f / 255f),  0f, -15f * (33f / 255f),
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NothingAppIcon(
    app: AppInfo,
    monochrome: Boolean,
    circleShape: Boolean,
    showLabel: Boolean,
    iconStyleMode: String = if (monochrome) LauncherPrefs.ICON_STYLE_NOTHING_BW else LauncherPrefs.ICON_STYLE_SYSTEM,
    iconSize: Dp = 62.dp,
    labelColor: Color? = null,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = NothingTheme.colors
    val isBuiltIn = AppRepository.isBuiltIn(app.packageName)
    val isMono = iconStyleMode != LauncherPrefs.ICON_STYLE_SYSTEM
    val isRedAccent = iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_RED

    var bitmap by remember(app.packageName, isMono, colors.isLight) {
        mutableStateOf<Bitmap?>(
            if (isBuiltIn) null else IconCache.get(app.packageName, isMono, colors.isLight)
        )
    }

    LaunchedEffect(app.packageName, isMono, colors.isLight) {
        if (!isBuiltIn && bitmap == null) {
            bitmap = IconCache.load(context, app.packageName, isMono, colors.isLight)
        }
    }

    val shape = if (circleShape) CircleShape else RoundedCornerShape(18.dp)
    val containerBg = if (isMono || isBuiltIn) colors.iconContainer else Color.Transparent

    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (interactive && isPressed) 0.94f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.65f,
            stiffness = 500f
        ),
        label = "iconPressScale"
    )

    val clickMod = if (interactive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            onClick = onClick,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        )
    } else {
        Modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(16.dp))
            .then(clickMod)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .background(containerBg)
                .then(
                    if (colors.isLight && (isMono || isBuiltIn)) {
                        Modifier.border(0.75.dp, colors.hairline, shape)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isBuiltIn) {
                BuiltInNothingAppGlyph(
                    packageName = app.packageName,
                    redAccent = isRedAccent || iconStyleMode == LauncherPrefs.ICON_STYLE_SYSTEM,
                    allRed = isRedAccent,
                    fg = colors.onSurface,
                    accent = colors.red
                )
            } else {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = when {
                            isRedAccent -> HighContrastRedFilter
                            isMono -> HighContrastMonoFilter
                            else -> null
                        },
                        modifier = Modifier.size(if (isMono) iconSize * 0.86f else iconSize)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                color = labelColor ?: colors.onSurface,
                fontSize = 11.sp,
                fontFamily = NothingSansFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(iconSize + 14.dp)
            )
        }
    }
}

/**
 * Custom crisp dot-matrix vector icons for the 3 built-in Nothing apps:
 * - Nothing Settings (pure B&W dot gear in NOTHING_BW mode; white gear + red center dot in NOTHING_RED/System)
 * - Nothing Weather (white dot-matrix sun + red top ray accent)
 * - Essential Space (white 5-dot constellation + red top sparkle accent)
 */
@Composable
private fun BuiltInNothingAppGlyph(
    packageName: String,
    redAccent: Boolean,
    allRed: Boolean,
    fg: Color,
    accent: Color
) {
    val primary = if (allRed) accent else fg
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val m = size.minDimension

        when (packageName) {
            AppRepository.NOTHING_SETTINGS_PACKAGE -> {
                val rOuter = m * 0.29f
                val dotR = m * 0.056f
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    drawCircle(primary, radius = dotR, center = Offset(cx + (rOuter * cos(angle)).toFloat(), cy + (rOuter * sin(angle)).toFloat()))
                }
                val rMid = m * 0.165f
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0 + 22.5)
                    drawCircle(primary.copy(alpha = 0.72f), radius = dotR * 0.72f, center = Offset(cx + (rMid * cos(angle)).toFloat(), cy + (rMid * sin(angle)).toFloat()))
                }
                drawCircle(if (redAccent) accent else fg, radius = dotR * 1.15f, center = Offset(cx, cy))
            }

            AppRepository.NOTHING_WEATHER_PACKAGE -> {
                // Nothing OS Weather dot-matrix sun
                val coreStep = m * 0.095f
                val r = m * 0.046f
                for (row in -1..1) {
                    for (col in -1..1) {
                        drawCircle(primary, radius = r, center = Offset(cx + col * coreStep, cy + row * coreStep))
                    }
                }
                val rayR = m * 0.27f
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val isTop = i == 6
                    drawCircle(
                        color = if (isTop && redAccent) accent else primary.copy(alpha = 0.55f),
                        radius = r * 0.85f,
                        center = Offset(cx + (rayR * cos(a)).toFloat(), cy + (rayR * sin(a)).toFloat())
                    )
                }
            }

            AppRepository.ESSENTIAL_SPACE_PACKAGE -> {
                // Essential Space 5-dot asymmetric sparkle constellation (matching reference screenshot)
                val r = m * 0.062f
                val pts = listOf(
                    Offset(cx - m * 0.18f, cy - m * 0.02f) to false,
                    Offset(cx, cy - m * 0.19f) to true,
                    Offset(cx + m * 0.18f, cy - m * 0.02f) to false,
                    Offset(cx - m * 0.08f, cy + m * 0.16f) to false,
                    Offset(cx + m * 0.11f, cy + m * 0.16f) to false
                )
                pts.forEach { (pt, isTop) ->
                    drawCircle(
                        color = if (isTop && redAccent) accent else primary,
                        radius = if (isTop) r * 1.15f else r,
                        center = pt
                    )
                }
            }

            AppRepository.NOTHING_GLYPH_PACKAGE -> {
                val r = m * 0.044f
                val step = m * 0.125f
                for (row in -2..2) {
                    for (col in -2..2) {
                        if (kotlin.math.abs(row) == 2 && kotlin.math.abs(col) == 2) continue
                        val isCenter = row == 0 && col == 0
                        val isCross = kotlin.math.abs(row) + kotlin.math.abs(col) <= 1
                        drawCircle(
                            color = if (isCenter && redAccent) accent else if (isCross) primary else primary.copy(alpha = 0.45f),
                            radius = if (isCenter) r * 1.18f else r,
                            center = Offset(cx + col * step, cy + row * step)
                        )
                    }
                }
            }

            AppRepository.NOTHING_COMMUNITY_PACKAGE -> {
                // Dot-matrix speech/community bubble with red corner dot
                val r = m * 0.042f
                val step = m * 0.115f
                for (row in -2..1) {
                    for (col in -2..2) {
                        val isEdge = row == -2 || row == 1 || col == -2 || col == 2
                        if (isEdge) {
                            val isRedDot = row == -2 && col == 2 && redAccent
                            drawCircle(
                                color = if (isRedDot) accent else primary,
                                radius = if (isRedDot) r * 1.15f else r,
                                center = Offset(cx + col * step, cy + row * step)
                            )
                        }
                    }
                }
                // Speech tail bottom-left
                drawCircle(primary, radius = r, center = Offset(cx - step, cy + 2 * step))
                drawCircle(primary.copy(alpha = 0.65f), radius = r * 0.9f, center = Offset(cx - 1.6f * step, cy + 2.6f * step))
            }

            AppRepository.NOTHING_PLAYGROUND_PACKAGE -> {
                // Dot-matrix play triangle with red apex dot
                val r = m * 0.048f
                val step = m * 0.115f
                val pts = listOf(
                    Offset(cx - 1.4f * step, cy - 2f * step) to false,
                    Offset(cx - 1.4f * step, cy - 1f * step) to false,
                    Offset(cx - 1.4f * step, cy) to false,
                    Offset(cx - 1.4f * step, cy + 1f * step) to false,
                    Offset(cx - 1.4f * step, cy + 2f * step) to false,
                    Offset(cx - 0.2f * step, cy - 1.2f * step) to false,
                    Offset(cx - 0.2f * step, cy) to false,
                    Offset(cx - 0.2f * step, cy + 1.2f * step) to false,
                    Offset(cx + 1.0f * step, cy - 0.6f * step) to false,
                    Offset(cx + 1.0f * step, cy + 0.6f * step) to false,
                    Offset(cx + 2.1f * step, cy) to true
                )
                pts.forEach { (pt, isTip) ->
                    drawCircle(
                        color = if (isTip && redAccent) accent else primary,
                        radius = if (isTip) r * 1.15f else r,
                        center = pt
                    )
                }
            }
        }
    }
}
