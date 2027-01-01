package org.homeswap.pixel.ui.theme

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
import org.homeswap.pixel.data.AccentPreset
import org.homeswap.pixel.data.ThemeMode

private val PixelLightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = Color(0xFF1F1F1F),
    background = Color(0xFFEFF4F9),
    onBackground = Color(0xFF1F1F1F),
    surface = Color(0xFFEFF4F9),
    onSurface = Color(0xFF1F1F1F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF4F9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE3E8EE),
    onSurfaceVariant = Color(0xFF444746),
)

private val PixelDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFC4C7C5),
    onSecondary = Color(0xFF2D312F),
    secondaryContainer = Color(0xFF333537),
    onSecondaryContainer = Color(0xFFE3E3E3),
    background = Color(0xFF131314),
    onBackground = Color(0xFFE3E3E3),
    surface = Color(0xFF131314),
    onSurface = Color(0xFFE3E3E3),
    surfaceContainerLowest = Color(0xFF1A1B1E),
    surfaceContainerLow = Color(0xFF131314),
    surfaceContainer = Color(0xFF1E1F22),
    surfaceContainerHigh = Color(0xFF282A2D),
    onSurfaceVariant = Color(0xFFC4C7C5),
)

@Composable
fun isEffectiveDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

@Composable
fun PixelHomeTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    accentPreset: AccentPreset = AccentPreset.PIXEL_BLUE,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isEffectiveDarkTheme(themeMode)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val accent = Color(accentPreset.colorHex)
            if (isDark) {
                val primaryTint = lerp(accent, Color.White, 0.45f)
                val containerTint = lerp(accent, Color(0xFF131314), 0.65f)
                PixelDarkColorScheme.copy(
                    primary = primaryTint,
                    primaryContainer = containerTint,
                    onPrimaryContainer = lerp(accent, Color.White, 0.85f),
                )
            } else {
                val containerTint = lerp(accent, Color.White, 0.78f)
                PixelLightColorScheme.copy(
                    primary = accent,
                    primaryContainer = containerTint,
                    onPrimaryContainer = lerp(accent, Color.Black, 0.65f),
                )
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

fun pixelDrawerSurfaceColor(
    themeMode: ThemeMode,
    isDark: Boolean,
    colorScheme: ColorScheme,
): Color {
    val base = if (isDark) {
        lerp(Color(0xFF131314), colorScheme.surfaceContainerLowest, 0.35f)
    } else {
        lerp(Color(0xFFF1F3F4), colorScheme.surfaceContainerLowest, 0.40f)
    }
    return base.copy(alpha = 0.90f)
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

fun accentedMonochromeFilter(enabled: Boolean, accent: Color): ColorFilter? {
    if (!enabled) return null
    return highContrastTintFilter(accent)
}

@Composable
fun pixelMenuColors(themeMode: ThemeMode): Pair<Color, Color> {
    val isDark = isEffectiveDarkTheme(themeMode)
    return if (isDark) {
        val darkAccentBg = lerp(MaterialTheme.colorScheme.primary, Color(0xFF101319), 0.78f)
        darkAccentBg to Color.White
    } else {
        Color.White to Color(0xFF111315)
    }
}
