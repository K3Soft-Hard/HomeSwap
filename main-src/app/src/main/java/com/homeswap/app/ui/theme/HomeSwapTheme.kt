package com.homeswap.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OledColors {
    val PitchBlack = Color(0xFF000000)
    val SurfaceCard = Color(0xFF141414)
    val SurfaceElevated = Color(0xFF1C1C1C)
    val HairlineBorder = Color(0xFF2A2A2A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9E9E9E)
    val TextMuted = Color(0xFF6E6E6E)
    val StatusActive = Color(0xFF4CAF50)
    val StatusInstalled = Color(0xFFE0E0E0)
    val StatusNotInstalled = Color(0xFF6E6E6E)
    val WarningAmber = Color(0xFFFFB74D)
    val ErrorRed = Color(0xFFEF5350)
}

private val OledDarkColorScheme = darkColorScheme(
    primary = OledColors.TextPrimary,
    onPrimary = OledColors.PitchBlack,
    secondary = OledColors.StatusInstalled,
    onSecondary = OledColors.PitchBlack,
    background = OledColors.PitchBlack,
    onBackground = OledColors.TextPrimary,
    surface = OledColors.SurfaceCard,
    onSurface = OledColors.TextPrimary,
    surfaceVariant = OledColors.SurfaceElevated,
    onSurfaceVariant = OledColors.TextSecondary,
    outline = OledColors.HairlineBorder,
    error = OledColors.ErrorRed,
    onError = OledColors.PitchBlack
)

@Composable
fun HomeSwapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OledDarkColorScheme,
        content = content
    )
}
