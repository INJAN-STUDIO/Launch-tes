package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.atelierDataStore: DataStore<Preferences> by preferencesDataStore(name = "polariz_atelier_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_FINISH = stringPreferencesKey("icon_finish")
        val ICON_SIZE_DP = floatPreferencesKey("icon_size_dp")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val SECONDARY_HEX = stringPreferencesKey("secondary_hex")
        val IS_DARK = booleanPreferencesKey("is_dark")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages")
        val HOME_SHORTCUTS = stringPreferencesKey("home_shortcuts")
        val HOME_PAGE_COUNT = intPreferencesKey("home_page_count")
        val PLACED_WIDGETS = stringPreferencesKey("placed_widgets")
        val DEFAULT_WIDGETS_SEEDED = booleanPreferencesKey("default_widgets_seeded")
    }

    val configFlow: Flow<LauncherConfig> = context.atelierDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val defaultPreset = ThemeCatalog.presets.first()
            LauncherConfig(
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: defaultPreset.id,
                wallpaperId = prefs[Keys.WALLPAPER_ID] ?: defaultPreset.wallpaperId,
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
                wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: defaultPreset.wallpaperDim,
                iconShape = prefs[Keys.ICON_SHAPE]?.let { runCatching { IconShapeStyle.valueOf(it) }.getOrNull() }
                    ?: defaultPreset.iconShape,
                iconFinish = prefs[Keys.ICON_FINISH]?.let { runCatching { IconFinishStyle.valueOf(it) }.getOrNull() }
                    ?: defaultPreset.iconFinish,
                iconSizeDp = prefs[Keys.ICON_SIZE_DP] ?: defaultPreset.iconSizeDp,
                clockStyle = prefs[Keys.CLOCK_STYLE]?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() }
                    ?: defaultPreset.clockStyle,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: defaultPreset.gridColumns).coerceIn(4, 5),
                showLabels = prefs[Keys.SHOW_LABELS] ?: defaultPreset.showLabels,
                dockStyle = prefs[Keys.DOCK_STYLE]?.let { runCatching { DockStyle.valueOf(it) }.getOrNull() }
                    ?: defaultPreset.dockStyle,
                accentHex = prefs[Keys.ACCENT_HEX] ?: defaultPreset.accentHex,
                secondaryHex = prefs[Keys.SECONDARY_HEX] ?: defaultPreset.secondaryHex,
                isDark = prefs[Keys.IS_DARK] ?: defaultPreset.isDark,
                pinnedPackages = prefs[Keys.PINNED_PACKAGES]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                homeShortcuts = decodeShortcuts(prefs[Keys.HOME_SHORTCUTS]),
                homePageCount = (prefs[Keys.HOME_PAGE_COUNT] ?: 2).coerceIn(1, 6),
                placedWidgets = if (prefs[Keys.DEFAULT_WIDGETS_SEEDED] == true) {
                    decodeWidgets(prefs[Keys.PLACED_WIDGETS])
                } else {
                    listOf(PlacedWidget.polarizClock(0))
                },
                hasSeededDefaultWidgets = prefs[Keys.DEFAULT_WIDGETS_SEEDED] ?: true,
            )
        }

    suspend fun saveConfig(config: LauncherConfig) {
        context.atelierDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_THEME_ID] = config.activeThemeId
            prefs[Keys.WALLPAPER_ID] = config.wallpaperId
            if (config.customWallpaperUri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            } else {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = config.customWallpaperUri
            }
            prefs[Keys.WALLPAPER_DIM] = config.wallpaperDim
            prefs[Keys.ICON_SHAPE] = config.iconShape.name
            prefs[Keys.ICON_FINISH] = config.iconFinish.name
            prefs[Keys.ICON_SIZE_DP] = config.iconSizeDp
            prefs[Keys.CLOCK_STYLE] = config.clockStyle.name
            prefs[Keys.GRID_COLUMNS] = config.gridColumns
            prefs[Keys.SHOW_LABELS] = config.showLabels
            prefs[Keys.DOCK_STYLE] = config.dockStyle.name
            prefs[Keys.ACCENT_HEX] = config.accentHex
            prefs[Keys.SECONDARY_HEX] = config.secondaryHex
            prefs[Keys.IS_DARK] = config.isDark
            prefs[Keys.PINNED_PACKAGES] = config.pinnedPackages.joinToString(",")
            prefs[Keys.HOME_SHORTCUTS] = encodeShortcuts(config.homeShortcuts)
            prefs[Keys.HOME_PAGE_COUNT] = config.homePageCount.coerceIn(1, 6)
            prefs[Keys.PLACED_WIDGETS] = encodeWidgets(config.placedWidgets)
            prefs[Keys.DEFAULT_WIDGETS_SEEDED] = true
        }
    }

    suspend fun reset() {
        context.atelierDataStore.edit { it.clear() }
    }

    private fun encodeShortcuts(shortcuts: List<HomeShortcut>): String =
        shortcuts.joinToString("\n") { "${it.packageName}|${it.activityName}|${it.page}|${it.col}|${it.row}" }

    private fun decodeShortcuts(raw: String?): List<HomeShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size != 5) return@mapNotNull null
                val page = parts[2].toIntOrNull() ?: return@mapNotNull null
                val col = parts[3].toIntOrNull() ?: return@mapNotNull null
                val row = parts[4].toIntOrNull() ?: return@mapNotNull null
                HomeShortcut(
                    packageName = parts[0],
                    activityName = parts[1],
                    page = page.coerceAtLeast(0),
                    col = col.coerceAtLeast(0),
                    row = row.coerceAtLeast(0),
                )
            }
            .distinctBy { it.uniqueKey }
            .toList()
    }

    private fun encodeWidgets(widgets: List<PlacedWidget>): String =
        widgets.joinToString("\n") {
            "${it.id}|${it.type.name}|${it.page}|${it.appWidgetId}|${it.spanRows}|${it.providerPackage}|${it.providerClass}"
        }

    private fun decodeWidgets(raw: String?): List<PlacedWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 5) return@mapNotNull null
                val type = runCatching { WidgetType.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
                val page = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
                val appWidgetId = parts[3].toIntOrNull() ?: -1
                val spanRows = parts[4].toIntOrNull()?.coerceIn(1, 4) ?: 2
                PlacedWidget(
                    id = parts[0],
                    type = type,
                    page = page,
                    appWidgetId = appWidgetId,
                    spanRows = spanRows,
                    providerPackage = parts.getOrNull(5).orEmpty(),
                    providerClass = parts.getOrNull(6).orEmpty(),
                )
            }
            .distinctBy { it.id }
            .toList()
    }
}
