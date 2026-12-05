package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MgGlowTokens(
    val electricBlue: Color = MgElectricBlue,
    val cyanGlow: Color = MgCyanGlow,
    val royalIndigo: Color = MgRoyalIndigo,
    val neonPurple: Color = MgNeonPurple,
    val violetGlow: Color = MgVioletGlow,
    val glassSurface: Color = MgGlassCard,
    val glassSurfaceBright: Color = MgGlassCardBright,
    val subtleBorder: Color = MgOutlineSubtle,
    val glowBorder: Color = MgOutlineGlow,
    val success: Color = MgSuccess,
    val warning: Color = MgWarning,
    val youtubeAccent: Color = MgYouTubeRed,
    val textMuted: Color = MgTextMuted
) {
    val primaryGlowBrush: Brush
        get() = Brush.linearGradient(listOf(electricBlue, royalIndigo, neonPurple))

    val subtleBorderBrush: Brush
        get() = Brush.linearGradient(
            listOf(
                electricBlue.copy(alpha = 0.45f),
                neonPurple.copy(alpha = 0.45f)
            )
        )

    val orbHaloBrush: Brush
        get() = Brush.radialGradient(
            listOf(
                electricBlue.copy(alpha = 0.35f),
                neonPurple.copy(alpha = 0.22f),
                Color.Transparent
            )
        )
}

val LocalMgGlow = staticCompositionLocalOf { MgGlowTokens() }

private val MgDarkColorScheme = darkColorScheme(
    primary = MgElectricBlue,
    onPrimary = MgPitchBlack,
    primaryContainer = MgDeepBlueContainer,
    onPrimaryContainer = MgTextPrimary,
    secondary = MgNeonPurple,
    onSecondary = MgPitchBlack,
    secondaryContainer = MgDeepPurpleContainer,
    onSecondaryContainer = MgVioletGlow,
    tertiary = MgRoyalIndigo,
    onTertiary = MgTextPrimary,
    background = MgPitchBlack,
    onBackground = MgTextPrimary,
    surface = MgObsidianSurface,
    onSurface = MgTextPrimary,
    surfaceVariant = MgElevatedSurface,
    onSurfaceVariant = MgTextSecondary,
    surfaceContainerLowest = MgPitchBlack,
    surfaceContainerLow = MgObsidianSurface,
    surfaceContainer = MgElevatedSurface,
    surfaceContainerHigh = MgGlassCard,
    surfaceContainerHighest = MgGlassCardBright,
    outline = MgOutlineGlow,
    outlineVariant = MgOutlineSubtle,
    error = MgError,
    onError = MgPitchBlack
)

val MgShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MgAiTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMgGlow provides MgGlowTokens()) {
        MaterialTheme(
            colorScheme = MgDarkColorScheme,
            typography = MgTypography,
            shapes = MgShapes,
            content = content
        )
    }
}
