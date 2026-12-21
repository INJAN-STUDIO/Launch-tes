package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClockStyle
import com.example.data.DockStyle
import com.example.data.HomeShortcut
import com.example.data.IconFinishStyle
import com.example.data.IconShapeStyle
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherThemePreset
import com.example.data.PlacedWidget
import com.example.data.SystemLauncherRepository
import com.example.data.ThemeCatalog
import com.example.data.ThemeCategory
import com.example.data.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LauncherUiState(
    val config: LauncherConfig = LauncherConfig(),
    val installedApps: List<InstalledApp> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isDefaultLauncher: Boolean = false,
    val selectedCategory: ThemeCategory = ThemeCategory.ALL,
    val searchQuery: String = "",
    val isApplyingWallpaper: Boolean = false,
    val wallpaperAppliedOnce: Boolean = false,
    val feedbackMessage: String? = null,
    val previewPreset: LauncherThemePreset? = null,
    val polarizIconMap: Map<String, com.example.ui.components.PolarizGlyphSpec> = emptyMap(),
) {
    val homeApps: List<InstalledApp>
        get() {
            if (installedApps.isEmpty()) return emptyList()
            val pinned = config.pinnedPackages.mapNotNull { pkg ->
                installedApps.firstOrNull { it.packageName == pkg }
            }
            if (pinned.isNotEmpty()) return pinned
            return pickPreferredDefaultApps(installedApps, maxCount = 12)
        }

    val dockApps: List<InstalledApp>
        get() {
            val base = homeApps
            return base.take(5)
        }

    val gridApps: List<InstalledApp>
        get() {
            val dockKeys = dockApps.map { it.uniqueKey }.toSet()
            val remaining = homeApps.filterNot { it.uniqueKey in dockKeys }
            if (remaining.isNotEmpty()) return remaining.take(config.gridColumns * 2)
            return installedApps.filterNot { it.uniqueKey in dockKeys }.take(config.gridColumns * 2)
        }

    val filteredDrawerApps: List<InstalledApp>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return installedApps
            return installedApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }

    val filteredPresets: List<LauncherThemePreset>
        get() = if (selectedCategory == ThemeCategory.ALL) {
            ThemeCatalog.presets
        } else {
            ThemeCatalog.presets.filter { selectedCategory in it.categories }
        }
}

private fun pickPreferredDefaultApps(apps: List<InstalledApp>, maxCount: Int): List<InstalledApp> {
    val keywords = listOf(
        "phone", "dialer", "message", "sms", "mms", "camera", "chrome", "browser",
        "gallery", "photos", "calendar", "clock", "alarm", "settings", "maps",
        "contacts", "files", "music", "mail", "gmail", "calculator", "play store",
    )
    val prioritized = mutableListOf<InstalledApp>()
    val used = mutableSetOf<String>()
    for (kw in keywords) {
        val match = apps.firstOrNull {
            it.uniqueKey !in used &&
                (it.label.lowercase().contains(kw) || it.packageName.lowercase().contains(kw))
        }
        if (match != null) {
            prioritized.add(match)
            used.add(match.uniqueKey)
        }
        if (prioritized.size >= maxCount) return prioritized
    }
    for (app in apps) {
        if (app.uniqueKey !in used) {
            prioritized.add(app)
            used.add(app.uniqueKey)
        }
        if (prioritized.size >= maxCount) break
    }
    return prioritized
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val systemRepo = SystemLauncherRepository(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.configFlow.collect { config ->
                _uiState.update { it.copy(config = config) }
            }
        }
        refreshSystemState()
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            val isDefault = systemRepo.isDefaultHomeLauncher()
            _uiState.update { it.copy(isDefaultLauncher = isDefault, isLoadingApps = it.installedApps.isEmpty()) }
            val apps = systemRepo.loadInstalledApps()
            val iconMap = com.example.ui.components.buildPolarizIconMap(apps)
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    polarizIconMap = iconMap,
                    isLoadingApps = false,
                    isDefaultLauncher = systemRepo.isDefaultHomeLauncher(),
                )
            }
        }
    }

    fun launchApp(app: InstalledApp) {
        val launched = systemRepo.launchApp(app)
        if (!launched) {
            postFeedback("Unable to open ${app.label}")
        }
    }

    fun openAppInfo(packageName: String) {
        systemRepo.openAppInfo(packageName)
    }

    fun uninstallApp(app: InstalledApp) {
        if (app.isSystemApp) {
            postFeedback("${app.label} is a system app — open App info to disable it")
            return
        }
        val started = systemRepo.uninstallApp(app.packageName)
        if (!started) {
            postFeedback("Unable to uninstall ${app.label}")
        }
    }

    fun shareApp(app: InstalledApp) {
        val started = systemRepo.shareApp(app)
        if (!started) {
            postFeedback("Unable to share ${app.label}")
        }
    }

    fun buildDefaultHomeIntent(): Intent? = systemRepo.buildDefaultHomeRequestIntent()

    fun openHomeSettings() {
        systemRepo.openHomeSettings()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: ThemeCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun openPresetPreview(preset: LauncherThemePreset?) {
        _uiState.update { it.copy(previewPreset = preset) }
    }

    fun applyThemePreset(preset: LauncherThemePreset) {
        updateConfig { current ->
            ThemeCatalog.configFromPreset(
                preset = preset,
                existingPinned = current.pinnedPackages,
                existingHomeShortcuts = current.homeShortcuts,
                existingHomePageCount = current.homePageCount,
                existingPlacedWidgets = current.placedWidgets,
            )
        }
        _uiState.update { it.copy(previewPreset = null) }
        postFeedback("${preset.name} applied")
    }

    fun selectWallpaper(wallpaperId: String) {
        val asset = ThemeCatalog.wallpaperById(wallpaperId)
        val isDarkWallpaper = when (asset) {
            is com.example.data.WallpaperAsset.DrawableAsset -> asset.isDarkBackdrop
            is com.example.data.WallpaperAsset.GradientAsset -> asset.isDarkBackdrop
        }
        updateConfig {
            it.copy(
                wallpaperId = wallpaperId,
                customWallpaperUri = null,
                isDark = isDarkWallpaper,
            )
        }
    }

    fun setCustomWallpaperPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                systemRepo.copyPhotoToInternalWallpaper(uri)
            }
            if (savedUri != null) {
                updateConfig {
                    it.copy(
                        customWallpaperUri = savedUri,
                        wallpaperDim = it.wallpaperDim.coerceAtLeast(0.24f),
                    )
                }
                postFeedback("Custom wallpaper applied")
            } else {
                postFeedback("Could not import photo")
            }
        }
    }

    fun setWallpaperDim(dim: Float) {
        updateConfig { it.copy(wallpaperDim = dim.coerceIn(0f, 0.72f)) }
    }

    fun setIconShape(shape: IconShapeStyle) {
        updateConfig { it.copy(iconShape = shape) }
    }

    fun setIconFinish(finish: IconFinishStyle) {
        updateConfig { it.copy(iconFinish = finish) }
    }

    fun setIconSize(sizeDp: Float) {
        updateConfig { it.copy(iconSizeDp = sizeDp.coerceIn(46f, 68f)) }
    }

    fun setClockStyle(style: ClockStyle) {
        updateConfig { it.copy(clockStyle = style) }
    }

    fun setGridColumns(columns: Int) {
        updateConfig { it.copy(gridColumns = columns.coerceIn(4, 5)) }
    }

    fun setShowLabels(show: Boolean) {
        updateConfig { it.copy(showLabels = show) }
    }

    fun setDockStyle(style: DockStyle) {
        updateConfig { it.copy(dockStyle = style) }
    }

    fun setAccentHex(hex: String) {
        updateConfig { it.copy(accentHex = hex) }
    }

    fun togglePinned(app: InstalledApp) {
        val currentPinned = _uiState.value.homeApps.map { it.packageName }.toMutableList()
        val wasPinned = currentPinned.contains(app.packageName) &&
            _uiState.value.config.pinnedPackages.contains(app.packageName)
        if (_uiState.value.config.pinnedPackages.isEmpty()) {
            // Seed from currently shown apps before mutating so user feels predictable pinning
            val next = if (app.packageName in currentPinned) {
                currentPinned.filterNot { it == app.packageName }
            } else {
                listOf(app.packageName) + currentPinned.take(11)
            }
            updateConfig { it.copy(pinnedPackages = next.distinct()) }
            postFeedback(if (app.packageName in next) "Pinned ${app.label}" else "Unpinned ${app.label}")
        } else {
            val next = if (wasPinned) {
                _uiState.value.config.pinnedPackages.filterNot { it == app.packageName }
            } else {
                _uiState.value.config.pinnedPackages + app.packageName
            }
            updateConfig { it.copy(pinnedPackages = next.distinct()) }
            postFeedback(if (wasPinned) "Unpinned ${app.label}" else "Pinned ${app.label}")
        }
    }

    fun placeHomeShortcut(
        app: InstalledApp,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        sourceShortcut: HomeShortcut?,
    ) {
        val cols = _uiState.value.config.gridColumns.coerceIn(4, 5)
        val safePage = targetPage.coerceAtLeast(0)
        val maxRows = if (safePage == 0) HOME_PAGE0_ROWS else HOME_EXTRA_ROWS
        val safeCol = targetCol.coerceIn(0, cols - 1)
        val safeRow = targetRow.coerceIn(0, maxRows - 1)

        updateConfig { current ->
            val mutable = current.homeShortcuts.toMutableList()
            val occupantIndex = mutable.indexOfFirst {
                it.page == safePage && it.col == safeCol && it.row == safeRow &&
                    it.uniqueKey != app.uniqueKey
            }

            if (sourceShortcut != null) {
                val srcIndex = mutable.indexOfFirst { it.uniqueKey == sourceShortcut.uniqueKey }
                if (occupantIndex >= 0 && srcIndex >= 0) {
                    // Swap the two shortcuts cleanly
                    val occupant = mutable[occupantIndex]
                    mutable[occupantIndex] = occupant.copy(
                        page = sourceShortcut.page,
                        col = sourceShortcut.col,
                        row = sourceShortcut.row,
                    )
                    mutable[srcIndex] = sourceShortcut.copy(
                        page = safePage,
                        col = safeCol,
                        row = safeRow,
                    )
                } else {
                    mutable.removeAll { it.uniqueKey == sourceShortcut.uniqueKey }
                    mutable.add(
                        HomeShortcut(
                            packageName = app.packageName,
                            activityName = app.activityName,
                            page = safePage,
                            col = safeCol,
                            row = safeRow,
                        ),
                    )
                }
            } else {
                // Dragged or added from App Menu
                mutable.removeAll { it.uniqueKey == app.uniqueKey }
                val slotOccupied = mutable.any {
                    it.page == safePage && it.col == safeCol && it.row == safeRow
                }
                val (finalPage, finalCol, finalRow) = if (!slotOccupied) {
                    Triple(safePage, safeCol, safeRow)
                } else {
                    findNearestFreeSlot(mutable, safePage, safeCol, safeRow, cols)
                }
                mutable.add(
                    HomeShortcut(
                        packageName = app.packageName,
                        activityName = app.activityName,
                        page = finalPage,
                        col = finalCol,
                        row = finalRow,
                    ),
                )
            }
            val maxUsedPage = maxOf(
                current.homePageCount,
                (mutable.maxOfOrNull { it.page } ?: 0) + 1,
            ).coerceIn(1, MAX_HOME_PAGES)
            current.copy(homeShortcuts = mutable, homePageCount = maxUsedPage)
        }
        if (sourceShortcut == null) {
            postFeedback("Placed ${app.label} on Home page ${safePage + 1}")
        }
    }

    fun addHomePage(): Int {
        var newPageIndex = _uiState.value.config.homePageCount
        updateConfig { current ->
            val nextCount = (current.homePageCount + 1).coerceIn(1, MAX_HOME_PAGES)
            newPageIndex = nextCount - 1
            current.copy(homePageCount = nextCount)
        }
        return newPageIndex
    }

    fun removeHomePage(pageIndex: Int) {
        if (pageIndex <= 0) return
        val currentCount = _uiState.value.config.homePageCount
        if (currentCount <= 1 || pageIndex >= currentCount) return
        updateConfig { current ->
            val shifted = current.homeShortcuts
                .filterNot { it.page == pageIndex }
                .map { shortcut ->
                    if (shortcut.page > pageIndex) shortcut.copy(page = shortcut.page - 1)
                    else shortcut
                }
            val shiftedWidgets = current.placedWidgets
                .filterNot { it.page == pageIndex }
                .map { w -> if (w.page > pageIndex) w.copy(page = w.page - 1) else w }
            current.copy(
                homeShortcuts = shifted,
                placedWidgets = shiftedWidgets,
                homePageCount = (current.homePageCount - 1).coerceAtLeast(1),
            )
        }
        postFeedback("Removed page ${pageIndex + 1}")
    }

    fun addPolarizClockWidget(page: Int) {
        updateConfig { current ->
            if (current.placedWidgets.any { it.type == WidgetType.POLARIZ_CLOCK }) {
                return@updateConfig current
            }
            val safePage = page.coerceIn(0, (current.homePageCount - 1).coerceAtLeast(0))
            current.copy(
                placedWidgets = current.placedWidgets + PlacedWidget.polarizClock(safePage),
                hasSeededDefaultWidgets = true,
            )
        }
        postFeedback("Added Polariz Clock widget")
    }

    fun addSystemWidget(
        appWidgetId: Int,
        page: Int,
        providerPackage: String,
        providerClass: String,
        spanRows: Int,
    ) {
        updateConfig { current ->
            val safePage = page.coerceAtLeast(0)
            val newWidget = PlacedWidget(
                id = "sys_$appWidgetId",
                type = WidgetType.SYSTEM,
                page = safePage,
                appWidgetId = appWidgetId,
                spanRows = spanRows.coerceIn(1, 3),
                providerPackage = providerPackage,
                providerClass = providerClass,
            )
            current.copy(
                placedWidgets = current.placedWidgets.filterNot { it.id == newWidget.id } + newWidget,
                homePageCount = maxOf(current.homePageCount, safePage + 1).coerceIn(1, MAX_HOME_PAGES),
                hasSeededDefaultWidgets = true,
            )
        }
        postFeedback("Widget added to page ${page + 1}")
    }

    fun removeWidget(widget: PlacedWidget) {
        updateConfig { current ->
            current.copy(
                placedWidgets = current.placedWidgets.filterNot { it.id == widget.id },
                hasSeededDefaultWidgets = true,
            )
        }
        postFeedback(
            if (widget.type == WidgetType.POLARIZ_CLOCK) "Clock widget removed"
            else "Widget removed",
        )
    }

    fun moveWidgetToPage(widget: PlacedWidget, targetPage: Int) {
        val safePage = targetPage.coerceIn(0, MAX_HOME_PAGES - 1)
        updateConfig { current ->
            current.copy(
                placedWidgets = current.placedWidgets.map {
                    if (it.id == widget.id) it.copy(page = safePage) else it
                },
                homePageCount = maxOf(current.homePageCount, safePage + 1).coerceIn(1, MAX_HOME_PAGES),
            )
        }
        postFeedback("Moved widget to page ${safePage + 1}")
    }

    fun reorderDockApp(app: InstalledApp, targetIndex: Int) {
        val currentVisible = _uiState.value.dockApps.map { it.packageName }.toMutableList()
        val extraPinned = _uiState.value.homeApps.map { it.packageName }
            .filterNot { it in currentVisible }
        if (currentVisible.isEmpty()) return
        val fromIndex = currentVisible.indexOf(app.packageName)
        if (fromIndex < 0) return
        val clampedTarget = targetIndex.coerceIn(0, currentVisible.lastIndex)
        if (fromIndex == clampedTarget) return
        val moved = currentVisible.removeAt(fromIndex)
        currentVisible.add(clampedTarget, moved)
        updateConfig { it.copy(pinnedPackages = (currentVisible + extraPinned).distinct()) }
    }

    fun dropAppOnDock(app: InstalledApp, targetIndex: Int, sourceShortcut: HomeShortcut?) {
        val currentDock = _uiState.value.dockApps.map { it.packageName }.toMutableList()
        val extraPinned = _uiState.value.homeApps.map { it.packageName }
            .filterNot { it in currentDock }
        currentDock.remove(app.packageName)
        val insertAt = targetIndex.coerceIn(0, currentDock.size.coerceAtMost(4))
        currentDock.add(insertAt, app.packageName)
        val cappedDock = currentDock.take(5)
        updateConfig { current ->
            val updatedShortcuts = if (sourceShortcut != null) {
                current.homeShortcuts.filterNot { it.uniqueKey == sourceShortcut.uniqueKey }
            } else {
                current.homeShortcuts
            }
            current.copy(
                pinnedPackages = (cappedDock + extraPinned.filterNot { it in cappedDock }).distinct(),
                homeShortcuts = updatedShortcuts,
            )
        }
        postFeedback("Added ${app.label} to Dock")
    }

    fun moveDockAppToHome(
        app: InstalledApp,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
    ) {
        val currentDock = _uiState.value.dockApps.map { it.packageName }
        val nextPinned = currentDock.filterNot { it == app.packageName } +
            _uiState.value.homeApps.map { it.packageName }.filterNot { it in currentDock || it == app.packageName }
        updateConfig { it.copy(pinnedPackages = nextPinned.distinct()) }
        placeHomeShortcut(app, targetPage, targetCol, targetRow, sourceShortcut = null)
    }

    fun removeDockApp(app: InstalledApp) {
        val currentDock = _uiState.value.dockApps.map { it.packageName }
        val nextPinned = currentDock.filterNot { it == app.packageName } +
            _uiState.value.homeApps.map { it.packageName }.filterNot { it in currentDock || it == app.packageName }
        updateConfig { it.copy(pinnedPackages = nextPinned.distinct()) }
        postFeedback("Removed ${app.label} from Dock")
    }

    fun addAppToHomePage(app: InstalledApp, preferredPage: Int) {
        val cols = _uiState.value.config.gridColumns.coerceIn(4, 5)
        val current = _uiState.value.config.homeShortcuts
        val existing = current.firstOrNull { it.uniqueKey == app.uniqueKey }
        if (existing != null) {
            postFeedback("${app.label} is already on Home page ${existing.page + 1}")
            return
        }
        val (page, col, row) = findNearestFreeSlot(current, preferredPage.coerceAtLeast(0), 0, 0, cols)
        placeHomeShortcut(app, page, col, row, sourceShortcut = null)
    }

    fun removeHomeShortcut(shortcut: HomeShortcut, appLabel: String? = null) {
        updateConfig { current ->
            current.copy(homeShortcuts = current.homeShortcuts.filterNot { it.uniqueKey == shortcut.uniqueKey })
        }
        if (appLabel != null) {
            postFeedback("Removed $appLabel from Home")
        }
    }

    private fun findNearestFreeSlot(
        shortcuts: List<HomeShortcut>,
        startPage: Int,
        preferredCol: Int,
        preferredRow: Int,
        cols: Int,
    ): Triple<Int, Int, Int> {
        for (page in startPage..(startPage + 4)) {
            val rows = if (page == 0) HOME_PAGE0_ROWS else HOME_EXTRA_ROWS
            val candidates = buildList {
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        add(c to r)
                    }
                }
            }.sortedBy { (c, r) ->
                if (page == startPage) {
                    kotlin.math.abs(c - preferredCol) + kotlin.math.abs(r - preferredRow)
                } else {
                    r * cols + c
                }
            }
            for ((c, r) in candidates) {
                if (shortcuts.none { it.page == page && it.col == c && it.row == r }) {
                    return Triple(page, c, r)
                }
            }
        }
        return Triple(startPage + 1, 0, 0)
    }

    companion object {
        const val HOME_PAGE0_ROWS = 4
        const val HOME_EXTRA_ROWS = 6
        const val MAX_HOME_PAGES = 6
    }

    fun applyCurrentWallpaperToSystem() {
        val snapshot = _uiState.value.config
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingWallpaper = true) }
            val success = systemRepo.applySystemWallpaper(snapshot)
            _uiState.update {
                it.copy(
                    isApplyingWallpaper = false,
                    wallpaperAppliedOnce = it.wallpaperAppliedOnce || success,
                )
            }
            postFeedback(if (success) "System wallpaper updated" else "Could not update wallpaper")
        }
    }

    fun resetToDefault() {
        viewModelScope.launch {
            prefsRepo.reset()
            _uiState.update { it.copy(wallpaperAppliedOnce = false) }
            postFeedback("Theme reset to Polariz Glass")
        }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun postFeedback(message: String) {
        _uiState.update { it.copy(feedbackMessage = message) }
    }

    private fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        val next = transform(_uiState.value.config)
        _uiState.update { it.copy(config = next) }
        viewModelScope.launch {
            prefsRepo.saveConfig(next)
        }
    }
}
