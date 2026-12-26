package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClockStyle
import com.example.data.DockStyle
import com.example.data.HomeFolder
import com.example.data.HomeShortcut
import com.example.data.IconFinishStyle
import com.example.data.IconShapeStyle
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherThemePreset
import com.example.data.PinnedShortcut
import com.example.data.PinnedShortcutStorage
import com.example.data.PlacedWidget
import com.example.data.SystemLauncherRepository
import com.example.data.ThemeCatalog
import com.example.data.ThemeCategory
import com.example.data.WidgetType
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val dockApps: List<InstalledApp>
        get() {
            if (installedApps.isEmpty()) return emptyList()
            if (!config.hasSeededDefaultDock && config.pinnedPackages.isEmpty()) {
                return pickPreferredDefaultApps(installedApps.filter { it.shortcut == null }, maxCount = 5)
            }
            return config.pinnedPackages
                .take(5)
                .mapNotNull { entry ->
                    // Match exact component uniqueKey first so apps sharing a package (e.g., Dialer & Contacts) stay distinct.
                    installedApps.firstOrNull { it.uniqueKey == entry }
                        ?: if ('/' !in entry) {
                            installedApps.firstOrNull { it.shortcut == null && it.packageName == entry }
                        } else {
                            null
                        }
                }
                .distinctBy { it.uniqueKey }
        }

    val recentApps: List<InstalledApp>
        get() {
            if (installedApps.isEmpty() || config.recentAppKeys.isEmpty()) return emptyList()
            return config.recentAppKeys
                .mapNotNull { key -> installedApps.firstOrNull { it.uniqueKey == key } }
                .distinctBy { it.uniqueKey }
                .take(4)
        }

    val homeApps: List<InstalledApp>
        get() = dockApps

    val gridApps: List<InstalledApp>
        get() {
            val dockKeys = dockApps.map { it.uniqueKey }.toSet()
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
    private val launcherApps: LauncherApps? = application.getSystemService(LauncherApps::class.java)

    private var rawInstalledApps: List<InstalledApp> = emptyList()
    private var lastLoadedShortcutKeys: List<String> = emptyList()
    private var refreshDebounceJob: Job? = null
    private val prefsMutex = Mutex()

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private fun scheduleRefresh(delayMs: Long = 350L) {
        refreshDebounceJob?.cancel()
        refreshDebounceJob = viewModelScope.launch {
            delay(delayMs)
            refreshSystemState()
        }
    }

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scheduleRefresh()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scheduleRefresh()
        }

        override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) {
            viewModelScope.launch {
                val currentPinned = _uiState.value.config.pinnedShortcuts
                if (currentPinned.none { it.sourcePackage == packageName }) return@launch
                var updatedAny = false
                val updated = currentPinned.map { sc ->
                    if (sc.isLegacy || sc.sourcePackage != packageName) return@map sc
                    val match = shortcuts.firstOrNull { it.id == sc.shortcutId } ?: return@map sc
                    val nextLabel = match.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: match.longLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: sc.label
                    if (nextLabel != sc.label) {
                        updatedAny = true
                        sc.copy(label = nextLabel)
                    } else {
                        sc
                    }
                }
                if (updatedAny) {
                    updateConfig { it.copy(pinnedShortcuts = updated) }
                } else {
                    rebuildMergedApps(_uiState.value.config.pinnedShortcuts)
                }
            }
        }
    }

    init {
        runCatching {
            launcherApps?.registerCallback(launcherAppsCallback, Handler(Looper.getMainLooper()))
        }
        viewModelScope.launch {
            prefsRepo.configFlow.collect { config ->
                val shortcutKeys = config.pinnedShortcuts.map { "${it.id}:${it.label}:${it.iconPath}" }
                _uiState.update { it.copy(config = config) }
                if (shortcutKeys != lastLoadedShortcutKeys && rawInstalledApps.isNotEmpty()) {
                    rebuildMergedApps(config.pinnedShortcuts)
                }
            }
        }
        refreshSystemState()
    }

    override fun onCleared() {
        runCatching { launcherApps?.unregisterCallback(launcherAppsCallback) }
        super.onCleared()
    }

    private fun rebuildMergedApps(pinnedShortcuts: List<PinnedShortcut>) {
        viewModelScope.launch {
            runCatching {
                val shortcutKeys = pinnedShortcuts.map { "${it.id}:${it.label}:${it.iconPath}" }
                val shortcutApps = systemRepo.loadPinnedShortcutApps(pinnedShortcuts)
                val merged = (rawInstalledApps + shortcutApps).sortedBy { it.label.lowercase() }
                val iconMap = com.example.ui.components.buildPolarizIconMap(rawInstalledApps)
                lastLoadedShortcutKeys = shortcutKeys
                _uiState.update {
                    it.copy(
                        installedApps = merged,
                        polarizIconMap = iconMap,
                        isLoadingApps = false,
                        isDefaultLauncher = runCatching { systemRepo.isDefaultHomeLauncher() }.getOrDefault(it.isDefaultLauncher),
                    )
                }
            }.onFailure {
                _uiState.update { state -> state.copy(isLoadingApps = false) }
            }
        }
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            runCatching {
                val isDefault = runCatching { systemRepo.isDefaultHomeLauncher() }.getOrDefault(_uiState.value.isDefaultLauncher)
                _uiState.update { it.copy(isDefaultLauncher = isDefault, isLoadingApps = it.installedApps.isEmpty()) }
                rawInstalledApps = systemRepo.loadInstalledApps()
                rebuildMergedApps(_uiState.value.config.pinnedShortcuts)
            }.onFailure {
                _uiState.update { state -> state.copy(isLoadingApps = false) }
            }
        }
    }

    fun launchApp(app: InstalledApp) {
        val launched = systemRepo.launchApp(app)
        if (launched) {
            updateConfig { current ->
                val nextRecent = (listOf(app.uniqueKey) + current.recentAppKeys.filterNot { it == app.uniqueKey }).take(10)
                current.copy(recentAppKeys = nextRecent)
            }
        }
    }

    fun openAppInfo(packageName: String) {
        systemRepo.openAppInfo(packageName)
    }

    fun uninstallApp(app: InstalledApp) {
        val shortcut = app.shortcut
        if (shortcut != null) {
            deletePinnedShortcut(shortcut)
            return
        }
        if (app.isSystemApp) return
        systemRepo.uninstallApp(app.packageName)
    }

    private fun deletePinnedShortcut(shortcut: PinnedShortcut) {
        viewModelScope.launch(Dispatchers.IO) {
            PinnedShortcutStorage.deleteIcon(shortcut.iconPath)
        }
        updateConfig { current ->
            current.copy(
                pinnedShortcuts = current.pinnedShortcuts.filterNot { it.id == shortcut.id },
                homeShortcuts = current.homeShortcuts.filterNot { it.uniqueKey == shortcut.uniqueKey },
                pinnedPackages = current.pinnedPackages.filterNot { it == shortcut.uniqueKey },
                homeFolders = current.homeFolders.map { folder ->
                    folder.copy(appKeys = folder.appKeys.filterNot { it == shortcut.uniqueKey })
                },
                recentAppKeys = current.recentAppKeys.filterNot { it == shortcut.uniqueKey },
            )
        }
    }

    fun shareApp(app: InstalledApp) {
        systemRepo.shareApp(app)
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
                existingHasSeededDefaultDock = current.hasSeededDefaultDock,
                existingPinnedShortcuts = current.pinnedShortcuts,
                existingHomeFolders = current.homeFolders,
                existingRecentAppKeys = current.recentAppKeys,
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

    private fun dockEntryKey(app: InstalledApp): String = app.uniqueKey

    fun togglePinned(app: InstalledApp) {
        val currentDock = _uiState.value.dockApps.map(::dockEntryKey).distinct()
        val key = dockEntryKey(app)
        val isCurrentlyInDock = key in currentDock
        if (isCurrentlyInDock) {
            val next = currentDock.filterNot { it == key }
            updateConfig {
                it.copy(
                    pinnedPackages = next,
                    hasSeededDefaultDock = true,
                )
            }
        } else {
            if (currentDock.size >= 5) return
            val next = (currentDock + key).distinct().take(5)
            updateConfig {
                it.copy(
                    pinnedPackages = next,
                    hasSeededDefaultDock = true,
                )
            }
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
        val maxRows = HOME_EXTRA_ROWS
        val safeCol = targetCol.coerceIn(0, cols - 1)
        val safeRow = targetRow.coerceIn(0, maxRows - 1)

        updateConfig { current ->
            val mutable = current.homeShortcuts.toMutableList()
            val folders = current.homeFolders.toMutableList()
            val occupantFolderIndex = folders.indexOfFirst {
                it.page == safePage && it.col == safeCol && it.row == safeRow
            }
            val occupantIndex = mutable.indexOfFirst {
                it.page == safePage && it.col == safeCol && it.row == safeRow &&
                    it.uniqueKey != app.uniqueKey
            }

            if (sourceShortcut != null) {
                val srcIndex = mutable.indexOfFirst { it.uniqueKey == sourceShortcut.uniqueKey }
                if (occupantFolderIndex >= 0 && srcIndex >= 0) {
                    val folder = folders[occupantFolderIndex]
                    folders[occupantFolderIndex] = folder.copy(
                        page = sourceShortcut.page,
                        col = sourceShortcut.col,
                        row = sourceShortcut.row,
                    )
                    mutable[srcIndex] = sourceShortcut.copy(
                        page = safePage,
                        col = safeCol,
                        row = safeRow,
                    )
                } else if (occupantIndex >= 0 && srcIndex >= 0) {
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
                // Dragged or added from App Menu or Dock
                mutable.removeAll { it.uniqueKey == app.uniqueKey }
                val slotOccupied = mutable.any {
                    it.page == safePage && it.col == safeCol && it.row == safeRow
                } || folders.any {
                    it.page == safePage && it.col == safeCol && it.row == safeRow
                }
                val (finalPage, finalCol, finalRow) = if (!slotOccupied) {
                    Triple(safePage, safeCol, safeRow)
                } else {
                    findNearestFreeSlot(mutable, folders, safePage, safeCol, safeRow, cols)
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
                (folders.maxOfOrNull { it.page } ?: 0) + 1,
            ).coerceIn(1, MAX_HOME_PAGES)
            current.copy(homeShortcuts = mutable, homeFolders = folders, homePageCount = maxUsedPage)
        }
    }

    fun createHomeFolder(
        page: Int,
        preferredCol: Int? = null,
        preferredRow: Int? = null,
        name: String = "Folder",
    ): String {
        val current = _uiState.value.config
        val cols = current.gridColumns.coerceIn(4, 5)
        val safePage = page.coerceIn(0, MAX_HOME_PAGES - 1)
        val targetCol = (preferredCol ?: 0).coerceIn(0, cols - 1)
        val targetRow = (preferredRow ?: 0).coerceIn(0, HOME_EXTRA_ROWS - 1)
        val slotTaken = current.homeShortcuts.any { it.page == safePage && it.col == targetCol && it.row == targetRow } ||
            current.homeFolders.any { it.page == safePage && it.col == targetCol && it.row == targetRow }
        val (finalPage, finalCol, finalRow) = if (!slotTaken) {
            Triple(safePage, targetCol, targetRow)
        } else {
            findNearestFreeSlot(current.homeShortcuts, current.homeFolders, safePage, targetCol, targetRow, cols)
        }
        val newId = "folder_${UUID.randomUUID().toString().take(8)}"
        val safeFolder = HomeFolder(
            id = newId,
            name = name.trim().ifBlank { "Folder" },
            page = finalPage,
            col = finalCol,
            row = finalRow,
            appKeys = emptyList(),
        )
        updateConfig { cfg ->
            val maxPage = maxOf(cfg.homePageCount, finalPage + 1).coerceIn(1, MAX_HOME_PAGES)
            cfg.copy(
                homeFolders = cfg.homeFolders + safeFolder,
                homePageCount = maxPage,
            )
        }
        return newId
    }

    fun renameHomeFolder(folderId: String, newName: String) {
        val trimmed = newName.trim().ifBlank { "Folder" }
        updateConfig { current ->
            current.copy(
                homeFolders = current.homeFolders.map { folder ->
                    if (folder.id == folderId) folder.copy(name = trimmed) else folder
                },
            )
        }
    }

    fun setHomeFolderApps(folderId: String, appKeys: List<String>) {
        val cleanKeys = appKeys.distinct()
        updateConfig { current ->
            current.copy(
                homeFolders = current.homeFolders.map { folder ->
                    if (folder.id == folderId) folder.copy(appKeys = cleanKeys) else folder
                },
            )
        }
    }

    fun addAppToHomeFolder(
        app: InstalledApp,
        folderId: String,
        sourceShortcut: HomeShortcut?,
        removeFromDock: Boolean = false,
    ) {
        updateConfig { current ->
            val updatedFolders = current.homeFolders.map { folder ->
                if (folder.id == folderId) {
                    if (app.uniqueKey in folder.appKeys) folder
                    else folder.copy(appKeys = folder.appKeys + app.uniqueKey)
                } else {
                    folder
                }
            }
            val updatedShortcuts = if (sourceShortcut != null) {
                current.homeShortcuts.filterNot { it.uniqueKey == sourceShortcut.uniqueKey }
            } else {
                current.homeShortcuts
            }
            val updatedDock = if (removeFromDock) {
                val entry = dockEntryKey(app)
                current.pinnedPackages.filterNot { it == entry || (app.shortcut == null && it == app.packageName && '/' !in it) }
            } else {
                current.pinnedPackages
            }
            current.copy(
                homeFolders = updatedFolders,
                homeShortcuts = updatedShortcuts,
                pinnedPackages = updatedDock,
                hasSeededDefaultDock = if (removeFromDock) true else current.hasSeededDefaultDock,
            )
        }
    }

    fun removeAppFromFolder(folderId: String, appUniqueKey: String) {
        updateConfig { current ->
            current.copy(
                homeFolders = current.homeFolders.map { folder ->
                    if (folder.id == folderId) {
                        folder.copy(appKeys = folder.appKeys.filterNot { it == appUniqueKey })
                    } else {
                        folder
                    }
                },
            )
        }
    }

    fun moveAppFromFolderToHome(folderId: String, app: InstalledApp, preferredPage: Int) {
        updateConfig { current ->
            val cols = current.gridColumns.coerceIn(4, 5)
            val updatedFolders = current.homeFolders.map { folder ->
                if (folder.id == folderId) {
                    folder.copy(appKeys = folder.appKeys.filterNot { it == app.uniqueKey })
                } else {
                    folder
                }
            }
            val mutableShortcuts = current.homeShortcuts.filterNot { it.uniqueKey == app.uniqueKey }.toMutableList()
            val (page, col, row) = findNearestFreeSlot(
                shortcuts = mutableShortcuts,
                folders = updatedFolders,
                startPage = preferredPage.coerceAtLeast(0),
                preferredCol = 0,
                preferredRow = 0,
                cols = cols,
            )
            mutableShortcuts.add(
                HomeShortcut(
                    packageName = app.packageName,
                    activityName = app.activityName,
                    page = page,
                    col = col,
                    row = row,
                ),
            )
            current.copy(
                homeFolders = updatedFolders,
                homeShortcuts = mutableShortcuts,
                homePageCount = maxOf(current.homePageCount, page + 1).coerceIn(1, MAX_HOME_PAGES),
            )
        }
    }

    fun moveHomeFolder(
        folderId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
    ) {
        val cols = _uiState.value.config.gridColumns.coerceIn(4, 5)
        val safePage = targetPage.coerceAtLeast(0)
        val safeCol = targetCol.coerceIn(0, cols - 1)
        val safeRow = targetRow.coerceIn(0, HOME_EXTRA_ROWS - 1)

        updateConfig { current ->
            val folders = current.homeFolders.toMutableList()
            val shortcuts = current.homeShortcuts.toMutableList()
            val srcIdx = folders.indexOfFirst { it.id == folderId }
            if (srcIdx < 0) return@updateConfig current
            val srcFolder = folders[srcIdx]

            val occupantFolderIdx = folders.indexOfFirst {
                it.id != folderId && it.page == safePage && it.col == safeCol && it.row == safeRow
            }
            val occupantShortcutIdx = shortcuts.indexOfFirst {
                it.page == safePage && it.col == safeCol && it.row == safeRow
            }

            if (occupantFolderIdx >= 0) {
                val other = folders[occupantFolderIdx]
                folders[occupantFolderIdx] = other.copy(page = srcFolder.page, col = srcFolder.col, row = srcFolder.row)
            } else if (occupantShortcutIdx >= 0) {
                val other = shortcuts[occupantShortcutIdx]
                shortcuts[occupantShortcutIdx] = other.copy(page = srcFolder.page, col = srcFolder.col, row = srcFolder.row)
            }

            folders[srcIdx] = srcFolder.copy(page = safePage, col = safeCol, row = safeRow)
            val maxPage = maxOf(
                current.homePageCount,
                (folders.maxOfOrNull { it.page } ?: 0) + 1,
                (shortcuts.maxOfOrNull { it.page } ?: 0) + 1,
            ).coerceIn(1, MAX_HOME_PAGES)
            current.copy(homeFolders = folders, homeShortcuts = shortcuts, homePageCount = maxPage)
        }
    }

    fun removeHomeFolder(folderId: String) {
        updateConfig { current ->
            current.copy(homeFolders = current.homeFolders.filterNot { it.id == folderId })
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
            val shiftedFolders = current.homeFolders
                .filterNot { it.page == pageIndex }
                .map { folder ->
                    if (folder.page > pageIndex) folder.copy(page = folder.page - 1)
                    else folder
                }
            val shiftedWidgets = current.placedWidgets
                .filterNot { it.page == pageIndex }
                .map { w -> if (w.page > pageIndex) w.copy(page = w.page - 1) else w }
            current.copy(
                homeShortcuts = shifted,
                homeFolders = shiftedFolders,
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
            val clampedRows = spanRows.coerceIn(1, 3)
            val initialHeight = when (clampedRows) {
                1 -> 92f
                3 -> 220f
                else -> 152f
            }
            val newWidget = PlacedWidget(
                id = "sys_$appWidgetId",
                type = WidgetType.SYSTEM,
                page = safePage,
                appWidgetId = appWidgetId,
                spanRows = clampedRows,
                providerPackage = providerPackage,
                providerClass = providerClass,
                widthFraction = 1f,
                heightDp = initialHeight,
                offsetXFraction = 0f,
                offsetYFraction = 0f,
            )
            current.copy(
                placedWidgets = current.placedWidgets.filterNot { it.id == newWidget.id } + newWidget,
                homePageCount = maxOf(current.homePageCount, safePage + 1).coerceIn(1, MAX_HOME_PAGES),
                hasSeededDefaultWidgets = true,
            )
        }
        postFeedback("Widget added to page ${page + 1}")
    }

    fun updateWidgetTransform(
        widgetId: String,
        widthFraction: Float,
        heightDp: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
    ) {
        updateConfig { current ->
            current.copy(
                placedWidgets = current.placedWidgets.map { w ->
                    if (w.id == widgetId) {
                        val safeW = widthFraction.coerceIn(0.4f, 1f)
                        w.copy(
                            widthFraction = safeW,
                            heightDp = heightDp.coerceIn(64f, 420f),
                            offsetXFraction = offsetXFraction.coerceIn(0f, (1f - safeW).coerceAtLeast(0f)),
                            offsetYFraction = offsetYFraction.coerceIn(0f, 0.88f),
                        )
                    } else {
                        w
                    }
                },
            )
        }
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
        val currentVisible = _uiState.value.dockApps.map(::dockEntryKey).distinct().toMutableList()
        if (currentVisible.isEmpty()) return
        val fromIndex = currentVisible.indexOf(dockEntryKey(app))
        if (fromIndex < 0) return
        val clampedTarget = targetIndex.coerceIn(0, currentVisible.lastIndex)
        if (fromIndex == clampedTarget) return
        val moved = currentVisible.removeAt(fromIndex)
        currentVisible.add(clampedTarget, moved)
        updateConfig {
            it.copy(
                pinnedPackages = currentVisible.take(5),
                hasSeededDefaultDock = true,
            )
        }
    }

    fun dropAppOnDock(app: InstalledApp, targetIndex: Int, sourceShortcut: HomeShortcut?) {
        val currentDock = _uiState.value.dockApps.map(::dockEntryKey).distinct().toMutableList()
        val key = dockEntryKey(app)
        currentDock.remove(key)
        val insertAt = targetIndex.coerceIn(0, currentDock.size.coerceAtMost(4))
        currentDock.add(insertAt, key)
        val cappedDock = currentDock.take(5)
        updateConfig { current ->
            val updatedShortcuts = if (sourceShortcut != null) {
                current.homeShortcuts.filterNot { it.uniqueKey == sourceShortcut.uniqueKey }
            } else {
                current.homeShortcuts
            }
            current.copy(
                pinnedPackages = cappedDock,
                homeShortcuts = updatedShortcuts,
                hasSeededDefaultDock = true,
            )
        }
    }

    fun moveDockAppToHome(
        app: InstalledApp,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
    ) {
        val currentDock = _uiState.value.dockApps.map(::dockEntryKey).distinct()
        val nextPinned = currentDock.filterNot { it == dockEntryKey(app) }
        updateConfig {
            it.copy(
                pinnedPackages = nextPinned,
                hasSeededDefaultDock = true,
            )
        }
        placeHomeShortcut(app, targetPage, targetCol, targetRow, sourceShortcut = null)
    }

    fun removeDockApp(app: InstalledApp) {
        val currentDock = _uiState.value.dockApps.map(::dockEntryKey).distinct()
        val nextPinned = currentDock.filterNot { it == dockEntryKey(app) }
        updateConfig {
            it.copy(
                pinnedPackages = nextPinned,
                hasSeededDefaultDock = true,
            )
        }
    }

    fun addAppToHomePage(app: InstalledApp, preferredPage: Int) {
        val cols = _uiState.value.config.gridColumns.coerceIn(4, 5)
        val current = _uiState.value.config.homeShortcuts
        val folders = _uiState.value.config.homeFolders
        val existing = current.firstOrNull { it.uniqueKey == app.uniqueKey }
        if (existing != null) return
        val (page, col, row) = findNearestFreeSlot(current, folders, preferredPage.coerceAtLeast(0), 0, 0, cols)
        placeHomeShortcut(app, page, col, row, sourceShortcut = null)
    }

    fun removeHomeShortcut(shortcut: HomeShortcut, appLabel: String? = null) {
        updateConfig { current ->
            current.copy(homeShortcuts = current.homeShortcuts.filterNot { it.uniqueKey == shortcut.uniqueKey })
        }
    }

    private fun findNearestFreeSlot(
        shortcuts: List<HomeShortcut>,
        folders: List<HomeFolder>,
        startPage: Int,
        preferredCol: Int,
        preferredRow: Int,
        cols: Int,
    ): Triple<Int, Int, Int> {
        for (page in startPage..(startPage + 4)) {
            val rows = HOME_EXTRA_ROWS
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
                val takenByShortcut = shortcuts.any { it.page == page && it.col == c && it.row == r }
                val takenByFolder = folders.any { it.page == page && it.col == c && it.row == r }
                if (!takenByShortcut && !takenByFolder) {
                    return Triple(page, c, r)
                }
            }
        }
        return Triple((startPage + 1).coerceAtMost(MAX_HOME_PAGES - 1), 0, 0)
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
            prefsMutex.withLock {
                prefsRepo.saveConfig(next)
            }
        }
    }
}
