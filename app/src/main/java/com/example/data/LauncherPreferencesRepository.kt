package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.atelierDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "polariz_atelier_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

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
        val DEFAULT_DOCK_SEEDED = booleanPreferencesKey("default_dock_seeded")
        val PINNED_SHORTCUTS = stringPreferencesKey("pinned_shortcuts")
        val HOME_FOLDERS = stringPreferencesKey("home_folders")
        val RECENT_APP_KEYS = stringPreferencesKey("recent_app_keys")
    }

    val configFlow: Flow<LauncherConfig> = context.atelierDataStore.data
        .catch {
            emit(emptyPreferences())
        }
        .map { prefs ->
            val defaultPreset = ThemeCatalog.presets.first()
            val savedPinned = prefs[Keys.PINNED_PACKAGES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(5)
                ?: emptyList()
            val dockSeeded = prefs[Keys.DEFAULT_DOCK_SEEDED] ?: savedPinned.isNotEmpty()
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
                pinnedPackages = savedPinned,
                homeShortcuts = decodeShortcuts(prefs[Keys.HOME_SHORTCUTS]),
                homePageCount = (prefs[Keys.HOME_PAGE_COUNT] ?: 2).coerceIn(1, 6),
                placedWidgets = if (prefs[Keys.DEFAULT_WIDGETS_SEEDED] == true) {
                    decodeWidgets(prefs[Keys.PLACED_WIDGETS])
                } else {
                    listOf(PlacedWidget.polarizClock(0))
                },
                hasSeededDefaultWidgets = prefs[Keys.DEFAULT_WIDGETS_SEEDED] ?: true,
                hasSeededDefaultDock = dockSeeded,
                pinnedShortcuts = decodePinnedShortcuts(prefs[Keys.PINNED_SHORTCUTS]),
                homeFolders = decodeFolders(prefs[Keys.HOME_FOLDERS]),
                recentAppKeys = decodeRecentAppKeys(prefs[Keys.RECENT_APP_KEYS]),
            )
        }

    suspend fun saveConfig(config: LauncherConfig) {
        runCatching {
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
            prefs[Keys.PINNED_PACKAGES] = config.pinnedPackages.distinct().take(5).joinToString(",")
            prefs[Keys.HOME_SHORTCUTS] = encodeShortcuts(config.homeShortcuts)
            prefs[Keys.HOME_PAGE_COUNT] = config.homePageCount.coerceIn(1, 6)
            prefs[Keys.PLACED_WIDGETS] = encodeWidgets(config.placedWidgets)
            prefs[Keys.DEFAULT_WIDGETS_SEEDED] = true
            prefs[Keys.DEFAULT_DOCK_SEEDED] = config.hasSeededDefaultDock
            prefs[Keys.PINNED_SHORTCUTS] = encodePinnedShortcuts(config.pinnedShortcuts)
            prefs[Keys.HOME_FOLDERS] = encodeFolders(config.homeFolders)
            prefs[Keys.RECENT_APP_KEYS] = encodeRecentAppKeys(config.recentAppKeys)
            }
        }
    }

    /**
     * Atomically records a browser shortcut/PWA and places it on the first free
     * Home screen cell (expanding up to 6 pages if needed). Safe to call from
     * PinShortcutActivity or InstallShortcutReceiver while LauncherViewModel runs.
     */
    suspend fun addAndPlacePinnedShortcut(shortcut: PinnedShortcut) {
        runCatching {
            context.atelierDataStore.edit { prefs ->
            val currentPinned = decodePinnedShortcuts(prefs[Keys.PINNED_SHORTCUTS])
                .filterNot { it.id == shortcut.id }
            val nextPinned = currentPinned + shortcut

            val currentHome = decodeShortcuts(prefs[Keys.HOME_SHORTCUTS])
            val currentFolders = decodeFolders(prefs[Keys.HOME_FOLDERS])
            val alreadyOnHome = currentHome.any { it.uniqueKey == shortcut.uniqueKey }
            val cols = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5)
            val currentPageCount = (prefs[Keys.HOME_PAGE_COUNT] ?: 2).coerceIn(1, 6)

            val nextHome: List<HomeShortcut>
            val nextPageCount: Int
            if (alreadyOnHome) {
                nextHome = currentHome
                nextPageCount = currentPageCount
            } else {
                val (page, col, row) = PinnedShortcutStorage.findFirstFreeHomeSlot(
                    existing = currentHome,
                    existingFolders = currentFolders,
                    pageCount = currentPageCount,
                    cols = cols,
                )
                nextHome = currentHome + HomeShortcut(
                    packageName = shortcut.sourcePackage,
                    activityName = shortcut.activityName,
                    page = page,
                    col = col,
                    row = row,
                )
                nextPageCount = maxOf(currentPageCount, page + 1).coerceIn(1, 6)
            }

            prefs[Keys.PINNED_SHORTCUTS] = encodePinnedShortcuts(nextPinned)
            prefs[Keys.HOME_SHORTCUTS] = encodeShortcuts(nextHome)
            prefs[Keys.HOME_PAGE_COUNT] = nextPageCount
            }
        }
    }

    suspend fun reset() {
        runCatching {
            context.atelierDataStore.edit { it.clear() }
        }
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
            "${it.id}|${it.type.name}|${it.page}|${it.appWidgetId}|${it.spanRows}|${it.providerPackage}|${it.providerClass}|${it.widthFraction}|${it.heightDp}|${it.offsetXFraction}|${it.offsetYFraction}"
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
                val defaultHeight = when {
                    type == WidgetType.POLARIZ_CLOCK -> 160f
                    spanRows == 1 -> 92f
                    spanRows >= 3 -> 220f
                    else -> 152f
                }
                val widthFraction = parts.getOrNull(7)?.toFloatOrNull()?.coerceIn(0.4f, 1f) ?: 1f
                val heightDp = parts.getOrNull(8)?.toFloatOrNull()?.coerceIn(64f, 420f) ?: defaultHeight
                val offsetXFraction = parts.getOrNull(9)?.toFloatOrNull()?.coerceIn(0f, 0.6f) ?: 0f
                val offsetYFraction = parts.getOrNull(10)?.toFloatOrNull()?.coerceIn(0f, 0.88f) ?: 0f
                PlacedWidget(
                    id = parts[0],
                    type = type,
                    page = page,
                    appWidgetId = appWidgetId,
                    spanRows = spanRows,
                    providerPackage = parts.getOrNull(5).orEmpty(),
                    providerClass = parts.getOrNull(6).orEmpty(),
                    widthFraction = widthFraction,
                    heightDp = heightDp,
                    offsetXFraction = offsetXFraction,
                    offsetYFraction = offsetYFraction,
                )
            }
            .distinctBy { it.id }
            .toList()
    }

    private fun encodePinnedShortcuts(shortcuts: List<PinnedShortcut>): String =
        shortcuts.joinToString("\n") { sc ->
            listOf(
                sc.id,
                sc.sourcePackage,
                b64Encode(sc.shortcutId),
                b64Encode(sc.legacyIntentUri),
                b64Encode(sc.label),
                b64Encode(sc.iconPath),
                if (sc.isLegacy) "1" else "0",
            ).joinToString("|")
        }

    private fun decodePinnedShortcuts(raw: String?): List<PinnedShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 7) return@mapNotNull null
                val id = parts[0].takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val pkg = parts[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null
                PinnedShortcut(
                    id = id,
                    sourcePackage = pkg,
                    shortcutId = b64Decode(parts[2]),
                    legacyIntentUri = b64Decode(parts[3]),
                    label = b64Decode(parts[4]).ifBlank { "Web Shortcut" },
                    iconPath = b64Decode(parts[5]),
                    isLegacy = parts[6] == "1",
                )
            }
            .distinctBy { it.id }
            .toList()
    }

    private fun b64Encode(value: String): String =
        android.util.Base64.encodeToString(
            value.toByteArray(Charsets.UTF_8),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP,
        )

    private fun b64Decode(encoded: String): String = runCatching {
        if (encoded.isEmpty()) ""
        else String(
            android.util.Base64.decode(encoded, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP),
            Charsets.UTF_8,
        )
    }.getOrDefault("")

    private fun encodeFolders(folders: List<HomeFolder>): String =
        folders.joinToString("\n") { f ->
            val encodedApps = f.appKeys.joinToString(",") { b64Encode(it) }
            listOf(
                f.id,
                b64Encode(f.name),
                f.page.toString(),
                f.col.toString(),
                f.row.toString(),
                encodedApps,
            ).joinToString("|")
        }

    private fun decodeFolders(raw: String?): List<HomeFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 6) return@mapNotNull null
                val id = parts[0].takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val page = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                val col = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                val row = parts[4].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                val appKeys = parts[5]
                    .split(",")
                    .filter { it.isNotBlank() }
                    .map { b64Decode(it) }
                    .filter { it.isNotBlank() }
                    .distinct()
                HomeFolder(
                    id = id,
                    name = b64Decode(parts[1]).ifBlank { "Folder" },
                    page = page,
                    col = col,
                    row = row,
                    appKeys = appKeys,
                )
            }
            .distinctBy { it.id }
            .toList()
    }

    private fun encodeRecentAppKeys(keys: List<String>): String =
        keys.distinct().take(10).joinToString("\n") { b64Encode(it) }

    private fun decodeRecentAppKeys(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .map { b64Decode(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
            .toList()
    }
}
