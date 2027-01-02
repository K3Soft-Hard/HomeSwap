package com.pk3ju.nothinglauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val onRed: Color = Color(0xFFFFFFFF),
    val surfaceStyle: String = "classic",
    val accentName: String = "red"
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
    themeSurfaceStyle: String = "classic",
    themeAccentColor: String = "red",
    dynamicTintColor: Color? = null,
    content: @Composable () -> Unit
) {
    val baseColors = if (isLightTheme) LightNothingColors else DarkNothingColors
    val styledBase = when (themeSurfaceStyle) {
        "lucent" -> if (isLightTheme) {
            baseColors.copy(
                surface = Color(0xCCFFFFFF),
                surfaceElevated = Color(0xD9F0F0F5),
                surfaceDeep = Color(0xC2ECECF2),
                hairline = Color(0x26000000),
                iconContainer = Color(0xCCFFFFFF),
                surfaceStyle = "lucent"
            )
        } else {
            baseColors.copy(
                surface = Color(0xC218181C),
                surfaceElevated = Color(0xD126262C),
                surfaceDeep = Color(0xC2101014),
                hairline = Color(0x33FFFFFF),
                iconContainer = Color(0xC218181C),
                surfaceStyle = "lucent"
            )
        }
        "dynamic" -> {
            val tint = dynamicTintColor ?: Color(0xFF28466B)
            val mixSurface = if (isLightTheme) {
                androidx.compose.ui.graphics.lerp(Color(0xFFFFFFFF), tint, 0.10f)
            } else {
                androidx.compose.ui.graphics.lerp(Color(0xFF14171D), tint, 0.22f)
            }
            val mixElevated = if (isLightTheme) {
                androidx.compose.ui.graphics.lerp(Color(0xFFE7E7ED), tint, 0.14f)
            } else {
                androidx.compose.ui.graphics.lerp(Color(0xFF222732), tint, 0.26f)
            }
            val mixHairline = if (isLightTheme) {
                androidx.compose.ui.graphics.lerp(Color(0xFFDDDDE4), tint, 0.20f)
            } else {
                androidx.compose.ui.graphics.lerp(Color(0xFF2E3440), tint, 0.30f)
            }
            baseColors.copy(
                surface = mixSurface,
                surfaceElevated = mixElevated,
                hairline = mixHairline,
                iconContainer = mixSurface,
                surfaceStyle = "dynamic"
            )
        }
        else -> baseColors.copy(surfaceStyle = "classic")
    }

    val accentColor = when (themeAccentColor) {
        "amber" -> Color(0xFFF59E0B)
        "blue" -> Color(0xFF3B82F6)
        else -> Color(0xFFD71921)
    }

    val colors = if (isBwColorScheme) {
        styledBase.copy(
            isBwScheme = true,
            red = if (isLightTheme) Color(0xFF111114) else Color(0xFFFFFFFF),
            onRed = if (isLightTheme) Color(0xFFFFFFFF) else Color(0xFF000000),
            accentName = themeAccentColor
        )
    } else {
        styledBase.copy(
            red = accentColor,
            onRed = if (themeAccentColor == "amber") Color(0xFF111114) else Color(0xFFFFFFFF),
            accentName = themeAccentColor
        )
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

@Composable
fun NothingPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    monochrome: Boolean = false
) {
    val colors = NothingTheme.colors
    val useMono = monochrome || colors.isBwScheme
    val trackColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (checked) {
            if (useMono) colors.onSurface else colors.red
        } else {
            if (useMono && !colors.isLight) Color(0xFF2A2A2A) else colors.surfaceElevated
        },
        label = "pillTrack"
    )
    val thumbColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (checked) {
            if (useMono) colors.background else colors.onRed
        } else {
            if (useMono) Color(0xFF888888) else colors.muted
        },
        label = "pillThumb"
    )
    val thumbOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        label = "pillOffset"
    )
    val borderColor = if (checked) {
        Color.Transparent
    } else if (useMono) {
        Color(0xFF555555)
    } else {
        colors.muted.copy(alpha = 0.45f)
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.2.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
