package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R

object ThemeCatalog {

    val wallpapers: List<WallpaperAsset> = listOf(
        WallpaperAsset.DrawableAsset(
            id = "wall_obsidian",
            title = "Obsidian Silk",
            resId = R.drawable.img_wall_obsidian,
            isDarkBackdrop = true,
        ),
        WallpaperAsset.DrawableAsset(
            id = "wall_solstice",
            title = "Solstice Plaster",
            resId = R.drawable.img_wall_solstice,
            isDarkBackdrop = true,
        ),
        WallpaperAsset.DrawableAsset(
            id = "wall_botanical",
            title = "Misty Sage",
            resId = R.drawable.img_wall_botanical,
            isDarkBackdrop = false,
        ),
        WallpaperAsset.DrawableAsset(
            id = "wall_cobalt",
            title = "Cobalt Prism",
            resId = R.drawable.img_wall_cobalt,
            isDarkBackdrop = true,
        ),
        WallpaperAsset.GradientAsset(
            id = "wall_paper_mono",
            title = "Warm Paper",
            topColor = Color(0xFFF6F2EA),
            midColor = Color(0xFFEDE7DC),
            bottomColor = Color(0xFFE0D8C8),
            isDarkBackdrop = false,
        ),
        WallpaperAsset.GradientAsset(
            id = "wall_midnight_slate",
            title = "Midnight Slate",
            topColor = Color(0xFF0A0D14),
            midColor = Color(0xFF141B29),
            bottomColor = Color(0xFF1D2433),
            isDarkBackdrop = true,
        ),
    )

    val presets: List<LauncherThemePreset> = listOf(
        LauncherThemePreset(
            id = "obsidian",
            name = "Obsidian",
            tagline = "Sculptural dark silk with brushed titanium warmth",
            categories = setOf(ThemeCategory.ALL, ThemeCategory.DARK, ThemeCategory.MINIMAL),
            isDark = true,
            wallpaperId = "wall_obsidian",
            accentHex = "#F2CC8F",
            secondaryHex = "#81B29A",
            iconShape = IconShapeStyle.SQUIRCLE,
            iconFinish = IconFinishStyle.GLASS,
            clockStyle = ClockStyle.EDITORIAL,
            dockStyle = DockStyle.FLOATING_PILL,
            wallpaperDim = 0.22f,
            gridColumns = 4,
            showLabels = true,
            iconSizeDp = 54f,
            previewSwatches = listOf("#0E1014", "#F2CC8F", "#81B29A", "#F4F1EA"),
        ),
        LauncherThemePreset(
            id = "solstice",
            name = "Solstice",
            tagline = "Warm sunlit terracotta with crisp editorial spacing",
            categories = setOf(ThemeCategory.ALL, ThemeCategory.LIGHT, ThemeCategory.MINIMAL),
            isDark = true,
            wallpaperId = "wall_solstice",
            accentHex = "#F2B89B",
            secondaryHex = "#E07A5F",
            iconShape = IconShapeStyle.ROUNDED,
            iconFinish = IconFinishStyle.ORIGINAL,
            clockStyle = ClockStyle.STACKED,
            dockStyle = DockStyle.FROSTED_BAR,
            wallpaperDim = 0.28f,
            gridColumns = 4,
            showLabels = true,
            iconSizeDp = 52f,
            previewSwatches = listOf("#C87A56", "#F2B89B", "#3B2418", "#FAF1E6"),
        ),
        LauncherThemePreset(
            id = "botanical",
            name = "Botanical",
            tagline = "Calm eucalyptus mist with soft monochrome circles",
            categories = setOf(ThemeCategory.ALL, ThemeCategory.LIGHT, ThemeCategory.GLASS),
            isDark = false,
            wallpaperId = "wall_botanical",
            accentHex = "#2F5E4E",
            secondaryHex = "#628E7D",
            iconShape = IconShapeStyle.CIRCLE,
            iconFinish = IconFinishStyle.SOFT_TINT,
            clockStyle = ClockStyle.GLASS_PILL,
            dockStyle = DockStyle.FLOATING_PILL,
            wallpaperDim = 0.14f,
            gridColumns = 4,
            showLabels = true,
            iconSizeDp = 54f,
            previewSwatches = listOf("#CFE0D5", "#2F5E4E", "#628E7D", "#1E2F28"),
        ),
        LauncherThemePreset(
            id = "cobalt_glass",
            name = "Cobalt Glass",
            tagline = "Ultramarine frosted arches with luminous glass icons",
            categories = setOf(ThemeCategory.ALL, ThemeCategory.DARK, ThemeCategory.GLASS),
            isDark = true,
            wallpaperId = "wall_cobalt",
            accentHex = "#7AA2FF",
            secondaryHex = "#FF9E8A",
            iconShape = IconShapeStyle.TEARDROP,
            iconFinish = IconFinishStyle.GLASS,
            clockStyle = ClockStyle.EDITORIAL,
            dockStyle = DockStyle.FLOATING_PILL,
            wallpaperDim = 0.20f,
            gridColumns = 4,
            showLabels = false,
            iconSizeDp = 56f,
            previewSwatches = listOf("#0C205A", "#7AA2FF", "#FF9E8A", "#C4F0F7"),
        ),
        LauncherThemePreset(
            id = "paper_mono",
            name = "Paper Mono",
            tagline = "Gallery paper & crisp ink with zero visual clutter",
            categories = setOf(ThemeCategory.ALL, ThemeCategory.LIGHT, ThemeCategory.MINIMAL),
            isDark = false,
            wallpaperId = "wall_paper_mono",
            accentHex = "#1A1B1E",
            secondaryHex = "#C45B42",
            iconShape = IconShapeStyle.SHARP,
            iconFinish = IconFinishStyle.MONOCHROME,
            clockStyle = ClockStyle.MONO,
            dockStyle = DockStyle.MINIMAL,
            wallpaperDim = 0.0f,
            gridColumns = 5,
            showLabels = true,
            iconSizeDp = 48f,
            previewSwatches = listOf("#F6F2EA", "#1A1B1E", "#C45B42", "#9A9385"),
        ),
    )

    val accentSwatches: List<Pair<String, String>> = listOf(
        "Champagne" to "#F2CC8F",
        "Terracotta" to "#E07A5F",
        "Sage" to "#81B29A",
        "Cobalt" to "#7AA2FF",
        "Forest" to "#2F5E4E",
        "Coral" to "#FF8E7E",
        "Slate" to "#A7B6CC",
        "Ink" to "#1A1B1E",
    )

    fun wallpaperById(id: String): WallpaperAsset =
        wallpapers.firstOrNull { it.id == id } ?: wallpapers.first()

    fun presetById(id: String): LauncherThemePreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    fun configFromPreset(preset: LauncherThemePreset, existingPinned: List<String>): LauncherConfig =
        LauncherConfig(
            activeThemeId = preset.id,
            wallpaperId = preset.wallpaperId,
            customWallpaperUri = null,
            wallpaperDim = preset.wallpaperDim,
            iconShape = preset.iconShape,
            iconFinish = preset.iconFinish,
            iconSizeDp = preset.iconSizeDp,
            clockStyle = preset.clockStyle,
            gridColumns = preset.gridColumns,
            showLabels = preset.showLabels,
            dockStyle = preset.dockStyle,
            accentHex = preset.accentHex,
            secondaryHex = preset.secondaryHex,
            isDark = preset.isDark,
            pinnedPackages = existingPinned,
        )
}
