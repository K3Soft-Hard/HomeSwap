package com.pk3ju.nothinglauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.R

/**
 * Authentic Nothing OS Typography:
 * - NothingDotFont: Bundled OFL Doto rounded dot-matrix font (ROND=100) matching Nothing Ndot.
 * - NothingSansFont: Bundled OFL Space Grotesk geometric sans-serif matching Nothing NType.
 */
@OptIn(ExperimentalTextApi::class)
val NothingDotFont: FontFamily = FontFamily(
    Font(
        resId = R.font.nothing_dot,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.nothing_dot,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.nothing_dot,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.nothing_dot,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(800),
            FontVariation.Setting("ROND", 100f)
        )
    )
)

@OptIn(ExperimentalTextApi::class)
val NothingSansFont: FontFamily = FontFamily(
    Font(
        resId = R.font.nothing_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.nothing_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.nothing_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.nothing_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val NothingHeaderFont: FontFamily = FontFamily(
    Font(
        resId = R.font.nothing_serif,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.nothing_serif,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.nothing_serif,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

@Immutable
data class NothingColors(
    val isLight: Boolean,
    val isBwScheme: Boolean = false,
    val background: Color,
    val drawerBg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceDeep: Color,
    val hairline: Color,
    val onSurface: Color,
    val muted: Color,
    val iconContainer: Color,
    val red: Color = Color(0xFFD71921),
    val onRed: Color = Color(0xFFFFFFFF)
)

val DarkNothingColors = NothingColors(
    isLight = false,
    isBwScheme = false,
    background = Color(0xFF000000),
    drawerBg = Color(0xF60A0A0C),
    surface = Color(0xFF1A1A1A),
    surfaceElevated = Color(0xFF262629),
    surfaceDeep = Color(0xFF101013),
    hairline = Color(0xFF2E2E34),
    onSurface = Color(0xFFFFFFFF),
    muted = Color(0xFF8E8E93),
    iconContainer = Color(0xFF1A1A1A)
)

val LightNothingColors = NothingColors(
    isLight = true,
    isBwScheme = false,
    background = Color(0xFFF2F2F5),
    drawerBg = Color(0xF7F5F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE7E7ED),
    surfaceDeep = Color(0xFFECECF2),
    hairline = Color(0xFFDDDDE4),
    onSurface = Color(0xFF111114),
    muted = Color(0xFF63636A),
    iconContainer = Color(0xFFE5E5EC)
)

val LocalNothingColors = staticCompositionLocalOf { DarkNothingColors }

object NothingTheme {
    val colors: NothingColors
        @Composable get() = LocalNothingColors.current
}

/**
 * Legacy/constant references plus accent red. Prefer [NothingTheme.colors] for theme-adaptive UI.
 */
object NothingPalette {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceElevated = Color(0xFF242424)
    val Hairline = Color(0xFF2C2C2E)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFF8E8E93)
    val Red = Color(0xFFD71921)
}

private fun nothingTypographyFor(c: NothingColors) = Typography(
    displayLarge = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        letterSpacing = 1.6.sp,
        color = c.onSurface
    ),
    headlineLarge = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        letterSpacing = 0.8.sp,
        color = c.onSurface
    ),
    headlineMedium = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        letterSpacing = 1.0.sp,
        color = c.onSurface
    ),
    titleLarge = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = 0.8.sp,
        color = c.onSurface
    ),
    titleMedium = TextStyle(
        fontFamily = NothingSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = c.onSurface
    ),
    bodyLarge = TextStyle(
        fontFamily = NothingSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = c.onSurface
    ),
    bodyMedium = TextStyle(
        fontFamily = NothingSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = c.muted
    ),
    bodySmall = TextStyle(
        fontFamily = NothingSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = c.muted
    ),
    labelLarge = TextStyle(
        fontFamily = NothingSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = c.onSurface
    ),
    labelMedium = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.1.sp,
        color = c.muted
    ),
    labelSmall = TextStyle(
        fontFamily = NothingDotFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp,
        color = c.muted
    )
)

@Composable
fun NothingOsTheme(
    isLightTheme: Boolean = false,
    isBwColorScheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseColors = if (isLightTheme) LightNothingColors else DarkNothingColors
    val colors = if (isBwColorScheme) {
        baseColors.copy(
            isBwScheme = true,
            red = if (isLightTheme) Color(0xFF111114) else Color(0xFFFFFFFF),
            onRed = if (isLightTheme) Color(0xFFFFFFFF) else Color(0xFF000000)
        )
    } else {
        baseColors
    }
    val m3Scheme = if (isLightTheme) {
        lightColorScheme(
            primary = colors.red,
            onPrimary = colors.onRed,
            background = colors.background,
            onBackground = colors.onSurface,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.muted,
            outline = colors.hairline
        )
    } else {
        darkColorScheme(
            primary = colors.red,
            onPrimary = colors.onRed,
            background = colors.background,
            onBackground = colors.onSurface,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.muted,
            outline = colors.hairline
        )
    }

    CompositionLocalProvider(LocalNothingColors provides colors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = nothingTypographyFor(colors),
            content = content
        )
    }
}
