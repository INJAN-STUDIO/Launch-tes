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
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun buildDarkScheme(accent: Color, secondary: Color) = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.45f) ObsidianBg else IvoryText,
    primaryContainer = accent.copy(alpha = 0.2f),
    onPrimaryContainer = accent,
    secondary = secondary,
    onSecondary = if (secondary.luminance() > 0.45f) ObsidianBg else IvoryText,
    secondaryContainer = secondary.copy(alpha = 0.16f),
    onSecondaryContainer = secondary,
    tertiary = Champagne,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = IvoryMuted,
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF303646),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = ErrorCoral,
    onError = ObsidianBg,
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
    tertiary = Terracotta,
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
    surfaceContainerHighest = Color(0xFFD2CAB9),
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant,
    error = Color(0xFFB3261E),
    onError = PaperWhite,
)

@Composable
fun AtelierTheme(
    darkTheme: Boolean = true,
    accentColor: Color = Champagne,
    secondaryColor: Color = Sage,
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
