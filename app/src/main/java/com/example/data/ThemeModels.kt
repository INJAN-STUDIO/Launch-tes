package com.example.data

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

enum class IconShapeStyle(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    TEARDROP("Drop"),
    SHARP("Square"),
    ;

    fun toShape(): Shape = when (this) {
        SQUIRCLE -> RoundedCornerShape(percent = 30)
        CIRCLE -> CircleShape
        ROUNDED -> RoundedCornerShape(percent = 20)
        TEARDROP -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 14)
        SHARP -> RoundedCornerShape(6.dp)
    }
}

enum class IconFinishStyle(val label: String) {
    POLARIZ("Polariz"),
    ORIGINAL("Original"),
    MONOCHROME("Mono"),
    GLASS("Glass"),
    SOFT_TINT("Tinted"),
}

enum class ClockStyle(val label: String) {
    EDITORIAL("Editorial"),
    STACKED("Stacked"),
    MONO("Terminal"),
    GLASS_PILL("Glass Pill"),
}

enum class DockStyle(val label: String) {
    FLOATING_PILL("Pill"),
    FROSTED_BAR("Frosted"),
    MINIMAL("Minimal"),
}

enum class ThemeCategory(val label: String) {
    ALL("All"),
    DARK("Dark"),
    LIGHT("Light"),
    MINIMAL("Minimal"),
    GLASS("Glass"),
    VIBRANT("Vibrant"),
}

sealed interface WallpaperAsset {
    val id: String
    val title: String

    data class DrawableAsset(
        override val id: String,
        override val title: String,
        @DrawableRes val resId: Int,
        val isDarkBackdrop: Boolean,
    ) : WallpaperAsset

    data class GradientAsset(
        override val id: String,
        override val title: String,
        val topColor: Color,
        val midColor: Color,
        val bottomColor: Color,
        val isDarkBackdrop: Boolean,
    ) : WallpaperAsset
}

data class LauncherThemePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val categories: Set<ThemeCategory>,
    val isDark: Boolean,
    val wallpaperId: String,
    val accentHex: String,
    val secondaryHex: String,
    val iconShape: IconShapeStyle,
    val iconFinish: IconFinishStyle,
    val clockStyle: ClockStyle,
    val dockStyle: DockStyle,
    val wallpaperDim: Float,
    val gridColumns: Int,
    val showLabels: Boolean,
    val iconSizeDp: Float,
    val previewSwatches: List<String>,
)

data class HomeShortcut(
    val packageName: String,
    val activityName: String,
    val page: Int,
    val col: Int,
    val row: Int,
) {
    val uniqueKey: String get() = "$packageName/$activityName"
}

data class HomeFolder(
    val id: String,
    val name: String,
    val page: Int,
    val col: Int,
    val row: Int,
    val appKeys: List<String> = emptyList(),
)

enum class WidgetType {
    POLARIZ_CLOCK,
    SYSTEM,
}

data class PlacedWidget(
    val id: String,
    val type: WidgetType,
    val page: Int = 0,
    val appWidgetId: Int = -1,
    val spanRows: Int = 2,
    val providerPackage: String = "",
    val providerClass: String = "",
    val widthFraction: Float = 1f,
    val heightDp: Float = 152f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
) {
    companion object {
        const val POLARIZ_CLOCK_ID = "polariz_clock"

        fun polarizClock(page: Int = 0): PlacedWidget = PlacedWidget(
            id = POLARIZ_CLOCK_ID,
            type = WidgetType.POLARIZ_CLOCK,
            page = page,
            spanRows = 2,
            widthFraction = 1f,
            heightDp = 160f,
            offsetXFraction = 0f,
            offsetYFraction = 0f,
        )
    }
}

data class PinnedShortcut(
    val id: String,
    val sourcePackage: String,
    val shortcutId: String = "",
    val legacyIntentUri: String = "",
    val label: String,
    val iconPath: String = "",
    val isLegacy: Boolean = false,
) {
    val activityName: String get() = "shortcut:$id"
    val uniqueKey: String get() = "$sourcePackage/$activityName"
}

data class LauncherConfig(
    val activeThemeId: String = "polariz_glass",
    val wallpaperId: String = "wall_polariz",
    val customWallpaperUri: String? = null,
    val wallpaperDim: Float = 0.08f,
    val iconShape: IconShapeStyle = IconShapeStyle.ROUNDED,
    val iconFinish: IconFinishStyle = IconFinishStyle.POLARIZ,
    val iconSizeDp: Float = 58f,
    val clockStyle: ClockStyle = ClockStyle.GLASS_PILL,
    val gridColumns: Int = 4,
    val showLabels: Boolean = false,
    val dockStyle: DockStyle = DockStyle.FLOATING_PILL,
    val accentHex: String = "#82E4FA",
    val secondaryHex: String = "#146E8C",
    val isDark: Boolean = true,
    val pinnedPackages: List<String> = emptyList(),
    val homeShortcuts: List<HomeShortcut> = emptyList(),
    val homePageCount: Int = 2,
    val placedWidgets: List<PlacedWidget> = listOf(PlacedWidget.polarizClock(0)),
    val hasSeededDefaultWidgets: Boolean = true,
    val hasSeededDefaultDock: Boolean = false,
    val pinnedShortcuts: List<PinnedShortcut> = emptyList(),
    val homeFolders: List<HomeFolder> = emptyList(),
    val recentAppKeys: List<String> = emptyList(),
)

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
    val isSystemApp: Boolean = false,
    val shortcut: PinnedShortcut? = null,
) {
    val uniqueKey: String get() = "$packageName/$activityName"
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFFF2CC8F)): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: IllegalArgumentException) {
    fallback
}
