package org.homeswap.trebuchet.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Single built-in LineageOS / Trebuchet-style rendered wallpaper:
 * Smooth diagonal sweep from deep charcoal-slate in the upper-left,
 * across a soft luminous cyan-teal band in the upper-right/center,
 * fading into deep muted teal at the bottom.
 */
@Composable
fun TrebuchetWallpaper(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Base vertical deep teal-slate gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF111C1E),
                    0.45f to Color(0xFF1B5358),
                    0.78f to Color(0xFF184A4F),
                    1.00f to Color(0xFF112023),
                ),
            ),
        )

        // Diagonal luminous cyan-teal sweep (matching classic LineageOS Trebuchet wallpaper)
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF10191B).copy(alpha = 0.92f),
                    0.28f to Color(0xFF122326).copy(alpha = 0.72f),
                    0.52f to Color(0xFF3E9499).copy(alpha = 0.80f),
                    0.72f to Color(0xFF56ABB0).copy(alpha = 0.76f),
                    1.00f to Color(0xFF1E5E63).copy(alpha = 0.45f),
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 1.05f, h * 0.58f),
            ),
        )

        // Soft ambient radial highlight in upper-right cyan band
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF6EC0C4).copy(alpha = 0.34f),
                    Color(0xFF2B7A80).copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.78f, h * 0.24f),
                radius = maxOf(w, h) * 0.52f,
            ),
            center = Offset(w * 0.78f, h * 0.24f),
            radius = maxOf(w, h) * 0.52f,
        )

        // Soft bottom vignette for crisp dock & white icon label legibility
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.55f to Color.Transparent,
                    0.82f to Color(0xFF102427).copy(alpha = 0.45f),
                    1.00f to Color(0xFF0C1618).copy(alpha = 0.82f),
                ),
            ),
        )
    }
}
