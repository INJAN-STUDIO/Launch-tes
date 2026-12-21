package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.parseHexColor
import com.example.ui.LauncherViewModel
import com.example.ui.screens.HomeLauncherScreen
import com.example.ui.screens.PolarizLockScreen
import com.example.ui.screens.StudioCustomizerScreen
import com.example.ui.screens.SystemSetupScreen
import com.example.ui.screens.ThemesGalleryScreen
import com.example.ui.theme.AtelierTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import com.example.ui.theme.PolarizInk
import com.example.ui.theme.PolarizTealHeader
import com.example.ui.theme.SpaceGroteskFontFamily

const val ROUTE_HOME = "home"
const val ROUTE_THEMES = "themes"
const val ROUTE_STUDIO = "studio"
const val ROUTE_SYSTEM = "system"

private data class SettingsTab(
    val id: String,
    val label: String,
    val tag: String,
)

private val settingsTabs = listOf(
    SettingsTab(ROUTE_THEMES, "Global Theme", "tab_themes"),
    SettingsTab(ROUTE_STUDIO, "Appearance", "tab_studio"),
    SettingsTab(ROUTE_SYSTEM, "System", "tab_system"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PolarizAtelierApp()
        }
    }
}

@Composable
private fun PolarizAtelierApp(
    viewModel: LauncherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val config = uiState.config
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val secondary = remember(config.secondaryHex) { parseHexColor(config.secondaryHex) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeRoute by remember { mutableStateOf(ROUTE_HOME) }
    var isLocked by rememberSaveable { mutableStateOf(config.showLockScreen) }
    var appliedInitialLock by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(config.showLockScreen) {
        if (!appliedInitialLock) {
            isLocked = config.showLockScreen
            appliedInitialLock = true
        }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemState()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val message = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeFeedback()
    }

    BackHandler(enabled = activeRoute != ROUTE_HOME && !isLocked) {
        activeRoute = ROUTE_HOME
    }

    AtelierTheme(
        darkTheme = config.isDark,
        accentColor = accent,
        secondaryColor = secondary,
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = activeRoute == ROUTE_HOME,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                        )) togetherWith (fadeOut(tween(180)) + scaleOut(targetScale = 1.02f))
                    },
                    label = "polariz_root_switch",
                ) { isHome ->
                    if (isHome) {
                        HomeLauncherScreen(
                            uiState = uiState,
                            onLaunchApp = viewModel::launchApp,
                            onTogglePin = viewModel::togglePinned,
                            onOpenAppInfo = viewModel::openAppInfo,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenSettings = { targetTab -> activeRoute = targetTab },
                            onLockScreen = { isLocked = true },
                        )
                    } else {
                        PolarizSettingsWindow(
                            activeTab = activeRoute,
                            uiState = uiState,
                            accentColor = accent,
                            viewModel = viewModel,
                            onSelectTab = { activeRoute = it },
                            onCloseToHome = { activeRoute = ROUTE_HOME },
                            onPreviewLockScreen = {
                                activeRoute = ROUTE_HOME
                                isLocked = true
                            },
                            onRequestDefaultHome = {
                                viewModel.buildDefaultHomeIntent()?.let { homeRoleLauncher.launch(it) }
                            },
                        )
                    }
                }

                // Polariz Glass In-App Lock Screen overlay with fluid unlock slide
                AnimatedVisibility(
                    visible = isLocked,
                    enter = fadeIn(tween(280)),
                    exit = slideOutVertically(
                        targetOffsetY = { -it / 2 },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ) + fadeOut(tween(260)),
                ) {
                    PolarizLockScreen(
                        config = config,
                        onUnlock = { isLocked = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun PolarizSettingsWindow(
    activeTab: String,
    uiState: com.example.ui.LauncherUiState,
    accentColor: Color,
    viewModel: LauncherViewModel,
    onSelectTab: (String) -> Unit,
    onCloseToHome: () -> Unit,
    onPreviewLockScreen: () -> Unit,
    onRequestDefaultHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Signature Polariz Glacial Teal title header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PolarizTealHeader)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(PolarizCyan.copy(alpha = 0.85f)))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(PolarizCyan.copy(alpha = 0.60f)))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(PolarizCyan.copy(alpha = 0.40f)))
            }
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            IconButton(
                onClick = onCloseToHome,
                modifier = Modifier.testTag("settings_close_to_home"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = Color.White,
                )
            }
        }

        // Polariz Cyan pill tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            settingsTabs.forEach { tab ->
                val selected = activeTab == tab.id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) accentColor else MaterialTheme.colorScheme.surfaceContainer,
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelectTab(tab.id) }
                        .testTag(tab.tag),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) PolarizInk else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically { it / 24 }) togetherWith fadeOut(tween(150))
            },
            label = "settings_tab_switch",
            modifier = Modifier.weight(1f),
        ) { tab ->
            when (tab) {
                ROUTE_THEMES -> ThemesGalleryScreen(
                    uiState = uiState,
                    bottomBarPadding = PaddingValues(bottom = 0.dp),
                    onSelectCategory = viewModel::selectCategory,
                    onApplyPreset = viewModel::applyThemePreset,
                    onPreviewPreset = viewModel::openPresetPreview,
                    onOpenStudio = { onSelectTab(ROUTE_STUDIO) },
                    onApplySystemWallpaper = viewModel::applyCurrentWallpaperToSystem,
                )

                ROUTE_STUDIO -> StudioCustomizerScreen(
                    uiState = uiState,
                    bottomBarPadding = PaddingValues(bottom = 0.dp),
                    onSelectWallpaper = viewModel::selectWallpaper,
                    onPickCustomPhoto = viewModel::setCustomWallpaperPhoto,
                    onWallpaperDimChange = viewModel::setWallpaperDim,
                    onIconShapeChange = viewModel::setIconShape,
                    onIconFinishChange = viewModel::setIconFinish,
                    onIconSizeChange = viewModel::setIconSize,
                    onClockStyleChange = viewModel::setClockStyle,
                    onGridColumnsChange = viewModel::setGridColumns,
                    onShowLabelsChange = viewModel::setShowLabels,
                    onDockStyleChange = viewModel::setDockStyle,
                    onAccentHexChange = viewModel::setAccentHex,
                    onViewHome = onCloseToHome,
                )

                else -> SystemSetupScreen(
                    uiState = uiState,
                    bottomBarPadding = PaddingValues(bottom = 0.dp),
                    onOpenThemes = { onSelectTab(ROUTE_THEMES) },
                    onToggleLockScreen = viewModel::setShowLockScreen,
                    onPreviewLockScreen = onPreviewLockScreen,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onOpenHomeSettings = viewModel::openHomeSettings,
                    onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                    onRefreshApps = viewModel::refreshSystemState,
                    onResetTheme = viewModel::resetToDefault,
                )
            }
        }
    }
}
