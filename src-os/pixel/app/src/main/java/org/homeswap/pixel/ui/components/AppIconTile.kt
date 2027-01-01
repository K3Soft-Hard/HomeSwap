package org.homeswap.pixel.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import org.homeswap.pixel.data.AppEntry
import org.homeswap.pixel.ui.icons.PixelIcons
import org.homeswap.pixel.ui.theme.highContrastTintFilter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    showLabel: Boolean,
    themedIcons: Boolean,
    onWallpaper: Boolean,
    iconSize: Dp = 56.dp,
    interactive: Boolean = true,
    enableLongClick: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.onPrimaryContainer
    val darkIconBg = MaterialTheme.colorScheme.primaryContainer
    val accentTint = remember(accent) { androidx.compose.ui.graphics.ColorFilter.tint(accent) }
    val colorFilter = remember(themedIcons, accent) {
        if (themedIcons) highContrastTintFilter(accent) else null
    }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && interactive) 0.92f else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "icon_press_scale",
    )
    val labelColor = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface
    val labelStyle = if (onWallpaper) {
        TextStyle(
            color = labelColor,
            fontSize = 12.sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.65f),
                offset = Offset(0f, 1.5f),
                blurRadius = 4f,
            ),
        )
    } else {
        TextStyle(
            color = labelColor,
            fontSize = 12.sp,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (interactive) {
                    if (enableLongClick) {
                        Modifier.combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongClick()
                            },
                        )
                    } else {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                    }
                } else {
                    Modifier
                },
            )
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (app.isBuiltInSettings) {
            StylizedSettingsIcon(
                iconSize = iconSize,
                themedIcons = themedIcons,
                darkBgColor = darkIconBg,
                accentColor = accent,
            )
        } else if (app.isBuiltInWeather) {
            StylizedWeatherIcon(
                iconSize = iconSize,
                themedIcons = themedIcons,
                darkBgColor = darkIconBg,
                accentColor = accent,
            )
        } else if (app.isBuiltInSongSearch) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(if (themedIcons) darkIconBg else MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PixelIcons.MusicNote,
                    contentDescription = app.label,
                    tint = if (themedIcons) accent else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(iconSize * 0.52f),
                )
            }
        } else if (app.icon != null) {
            val monoBmp = if (themedIcons) app.monochromeIcon else null
            val bitmap = monoBmp ?: app.icon
            val effectiveFilter = when {
                !themedIcons -> null
                monoBmp != null -> accentTint
                else -> colorFilter
            }
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(if (themedIcons) darkIconBg else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = effectiveFilter,
                    modifier = Modifier
                        .size(if (themedIcons) iconSize * 0.86f else iconSize)
                        .clip(CircleShape),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(if (themedIcons) darkIconBg else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PixelIcons.Grid,
                    contentDescription = app.label,
                    tint = if (themedIcons) accent else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(iconSize * 0.48f),
                )
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StylizedSettingsIcon(
    iconSize: Dp,
    themedIcons: Boolean,
    darkBgColor: Color,
    accentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(iconSize)
            .clip(CircleShape)
            .background(if (themedIcons) darkBgColor else Color(0xFFF2F5FA)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(iconSize * 0.16f)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val lobes = 6
            val gearPath = Path()
            val steps = 96
            for (i in 0 until steps) {
                val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                val wave = cos(lobes * (a - Math.PI / 6.0)).toFloat().coerceIn(-0.65f, 0.85f)
                val rad = r * (0.83f + 0.14f * wave)
                val x = cx + rad * cos(a).toFloat()
                val y = cy + rad * sin(a).toFloat()
                if (i == 0) gearPath.moveTo(x, y) else gearPath.lineTo(x, y)
            }
            gearPath.close()
            if (themedIcons) {
                drawPath(path = gearPath, color = accentColor)
                drawCircle(color = darkBgColor, radius = r * 0.30f, center = Offset(cx, cy))
                drawCircle(color = accentColor, radius = r * 0.15f, center = Offset(cx, cy))
            } else {
                drawPath(
                    path = gearPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF00ACC1), Color(0xFF2979FF), Color(0xFF3949AB)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                )
                val hexPath = Path()
                val hexR = r * 0.50f
                for (k in 0 until 6) {
                    val a = Math.toRadians((k * 60 + 30).toDouble())
                    val x = cx + hexR * cos(a).toFloat()
                    val y = cy + hexR * sin(a).toFloat()
                    if (k == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
                }
                hexPath.close()
                drawPath(path = hexPath, color = Color(0xFFCFE8FC))
                drawPath(
                    path = hexPath,
                    color = Color(0xFFCFE8FC),
                    style = Stroke(width = r * 0.14f, join = StrokeJoin.Round),
                )
                drawCircle(
                    color = Color(0xFF102A5C),
                    radius = r * 0.22f,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
private fun StylizedWeatherIcon(
    iconSize: Dp,
    themedIcons: Boolean,
    darkBgColor: Color,
    accentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(iconSize)
            .clip(CircleShape)
            .background(if (themedIcons) darkBgColor else Color(0xFFEAF1FF)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(iconSize * 0.13f)) {
            val cx = size.width * 0.38f
            val cy = size.height * 0.42f
            val r = size.minDimension * 0.34f
            val lobes = 8
            val sunPath = Path()
            val steps = 96
            for (i in 0 until steps) {
                val a = (i.toFloat() / steps) * (2.0 * Math.PI)
                val rad = r * (0.88f + 0.10f * cos(lobes * a).toFloat())
                val x = cx + rad * cos(a).toFloat()
                val y = cy + rad * sin(a).toFloat()
                if (i == 0) sunPath.moveTo(x, y) else sunPath.lineTo(x, y)
            }
            sunPath.close()
            if (themedIcons) {
                drawPath(path = sunPath, color = accentColor.copy(alpha = 0.72f))
            } else {
                drawPath(
                    path = sunPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFD54F), Color(0xFFFF8A65)),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r),
                    ),
                )
                drawCircle(
                    color = Color(0xFFFFF176).copy(alpha = 0.45f),
                    radius = r * 0.50f,
                    center = Offset(cx, cy),
                )
            }
            val cloudColor = if (themedIcons) accentColor else Color.White
            drawCircle(color = cloudColor, radius = size.minDimension * 0.15f, center = Offset(size.width * 0.44f, size.height * 0.62f))
            drawCircle(color = cloudColor, radius = size.minDimension * 0.21f, center = Offset(size.width * 0.62f, size.height * 0.56f))
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(size.width * 0.29f, size.height * 0.57f),
                size = Size(size.width * 0.56f, size.height * 0.21f),
                cornerRadius = CornerRadius(size.minDimension * 0.11f, size.minDimension * 0.11f),
            )
            drawArc(
                color = (if (themedIcons) darkBgColor else Color(0xFF7BA7E8)).copy(alpha = 0.65f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(size.width * 0.26f, size.height * 0.68f),
                size = Size(size.width * 0.54f, size.height * 0.18f),
                style = Stroke(width = 2.6f),
            )
        }
    }
}
