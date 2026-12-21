package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClockStyle
import com.example.data.DockStyle
import com.example.data.IconFinishStyle
import com.example.data.IconShapeStyle
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherThemePreset
import com.example.data.SystemLauncherRepository
import com.example.data.ThemeCatalog
import com.example.data.ThemeCategory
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
            ThemeCatalog.configFromPreset(preset, existingPinned = current.pinnedPackages)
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

    fun setShowLockScreen(show: Boolean) {
        updateConfig { it.copy(showLockScreen = show) }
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
