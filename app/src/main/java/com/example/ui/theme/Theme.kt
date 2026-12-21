package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

val AtelierShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun buildDarkScheme(accent: Color, secondary: Color) = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.45f) PolarizInk else PolarizWhite,
    primaryContainer = accent.copy(alpha = 0.20f),
    onPrimaryContainer = accent,
    secondary = secondary,
    onSecondary = if (secondary.luminance() > 0.45f) PolarizInk else PolarizWhite,
    secondaryContainer = secondary.copy(alpha = 0.18f),
    onSecondaryContainer = secondary,
    tertiary = PolarizCyanDeep,
    onTertiary = PolarizInk,
    background = PolarizNavyBg,
    onBackground = PolarizWhite,
    surface = PolarizNavySurface,
    onSurface = PolarizWhite,
    surfaceVariant = PolarizNavyHigh,
    onSurfaceVariant = PolarizMuted,
    surfaceContainerLowest = Color(0xFF0B192E),
    surfaceContainerLow = PolarizNavySurface,
    surfaceContainer = PolarizNavyHigh,
    surfaceContainerHigh = PolarizNavyHighest,
    surfaceContainerHighest = Color(0xFF315688),
    outline = PolarizOutline,
    outlineVariant = PolarizOutlineVariant,
    error = ErrorCoral,
    onError = PolarizInk,
)

private fun buildLightScheme(accent: Color, secondary: Color) = lightColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) InkText else PaperWhite,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = accent,
    secondary = secondary,
    onSecondary = if (secondary.luminance() > 0.55f) InkText else PaperWhite,
    secondaryContainer = secondary.copy(alpha = 0.14f),
    onSecondaryContainer = InkText,
    tertiary = PolarizTealHeader,
    onTertiary = PaperWhite,
    background = AlabasterBg,
    onBackground = InkText,
    surface = AlabasterSurface,
    onSurface = InkText,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = Color(0xFFC0D1E0),
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant,
    error = Color(0xFFB3261E),
    onError = PaperWhite,
)

@Composable
fun AtelierTheme(
    darkTheme: Boolean = true,
    accentColor: Color = PolarizCyan,
    secondaryColor: Color = PolarizCyanDeep,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        buildDarkScheme(accent = accentColor, secondary = secondaryColor)
    } else {
        buildLightScheme(accent = accentColor, secondary = secondaryColor)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content,
    )
}
