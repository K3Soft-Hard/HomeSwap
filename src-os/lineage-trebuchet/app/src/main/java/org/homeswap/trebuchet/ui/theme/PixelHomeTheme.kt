package org.homeswap.trebuchet.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

private val TrebuchetLightColorScheme = lightColorScheme(
    primary = Color(0xFF167C80),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBCECEB),
    onPrimaryContainer = Color(0xFF002021),
    secondary = Color(0xFF4A6363),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E8),
    onSecondaryContainer = Color(0xFF051F20),
    background = Color(0xFFF4FAF9),
    onBackground = Color(0xFF161D1D),
    surface = Color(0xFFF4FAF9),
    onSurface = Color(0xFF161D1D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF5F4),
    surfaceContainer = Color(0xFFE8F0EF),
    surfaceContainerHigh = Color(0xFFE0EAE9),
    onSurfaceVariant = Color(0xFF3F4949),
)

private val TrebuchetDarkColorScheme = darkColorScheme(
    primary = Color(0xFF66D3D7),
    onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF004F52),
    onPrimaryContainer = Color(0xFFBCECEB),
    secondary = Color(0xFFB0CCCC),
    onSecondary = Color(0xFF1B3435),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E8),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFDEE4E3),
    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFDEE4E3),
    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF161D1D),
    surfaceContainer = Color(0xFF1A2121),
    surfaceContainerHigh = Color(0xFF242B2C),
    onSurfaceVariant = Color(0xFFBEC9C8),
)

@Composable
fun PixelHomeTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> TrebuchetDarkColorScheme
        else -> TrebuchetLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

/**
 * Icon-only themed colors:
 * - On default Trebuchet wallpaper: darker cyan container + lighter cyan glyph tint
 * - When a custom wallpaper is active on Android 12+: uses wallpaper-derived Material You tones
 */
@Composable
fun themedIconColors(hasCustomWallpaper: Boolean): Pair<Color, Color> {
    return if (hasCustomWallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        // Darker cyan background + lighter cyan icon tint matching Trebuchet default wallpaper
        Color(0xFF0E3E42) to Color(0xFF80DEE2)
    }
}

fun pixelDrawerSurfaceColor(
    isDark: Boolean,
    colorScheme: ColorScheme,
): Color {
    val base = if (isDark) {
        lerp(Color(0xFF0E1415), colorScheme.surfaceContainerLowest, 0.35f)
    } else {
        lerp(Color(0xFFF1F5F5), colorScheme.surfaceContainerLowest, 0.40f)
    }
    return base.copy(alpha = 0.92f)
}

fun highContrastTintFilter(accent: Color): ColorFilter {
    val r = accent.red
    val g = accent.green
    val b = accent.blue
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.238f * r, 0.801f * r, 0.081f * r, 0f, -15f * r,
                0.238f * g, 0.801f * g, 0.081f * g, 0f, -15f * g,
                0.238f * b, 0.801f * b, 0.081f * b, 0f, -15f * b,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

@Composable
fun pixelMenuColors(): Pair<Color, Color> {
    val isDark = isSystemInDarkTheme()
    return if (isDark) {
        val darkBg = lerp(MaterialTheme.colorScheme.primary, Color(0xFF101819), 0.80f)
        darkBg to Color.White
    } else {
        Color.White to Color(0xFF111617)
    }
}
