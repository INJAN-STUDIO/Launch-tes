package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.parseHexColor
import com.example.ui.LauncherViewModel
import com.example.ui.screens.HomeLauncherScreen
import com.example.ui.screens.StudioCustomizerScreen
import com.example.ui.screens.SystemSetupScreen
import com.example.ui.screens.ThemesGalleryScreen
import com.example.ui.theme.AtelierTheme

const val ROUTE_HOME = "home"
const val ROUTE_THEMES = "themes"
const val ROUTE_STUDIO = "studio"
const val ROUTE_SYSTEM = "system"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val topDestinations = listOf(
    NavDestination(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(ROUTE_THEMES, R.string.nav_themes, Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_themes"),
    NavDestination(ROUTE_STUDIO, R.string.nav_studio, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_studio"),
    NavDestination(ROUTE_SYSTEM, R.string.nav_system, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_system"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtelierApp()
        }
    }
}

@Composable
private fun AtelierApp(
    viewModel: LauncherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val config = uiState.config
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val secondary = remember(config.secondaryHex) { parseHexColor(config.secondaryHex) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }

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

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AtelierTheme(
        darkTheme = if (currentRoute == ROUTE_HOME) config.isDark else config.isDark,
        accentColor = accent,
        secondaryColor = secondary,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val isHome = currentRoute == ROUTE_HOME

            if (useRail) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                ) { _ ->
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.tag),
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AtelierNavHost(
                                navController = navController,
                                uiState = uiState,
                                bottomBarPadding = PaddingValues(bottom = 0.dp),
                                viewModel = viewModel,
                                onNavigate = ::navigateTo,
                                onRequestDefaultHome = {
                                    viewModel.buildDefaultHomeIntent()?.let { homeRoleLauncher.launch(it) }
                                },
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = if (isHome) {
                                if (config.isDark) Color(0xCC111318) else Color(0xDDF4F1EA)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            tonalElevation = if (isHome) 0.dp else 3.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = if (isHome) {
                                            if (config.isDark) Color(0xFFF6F3EE) else Color(0xFF15171A)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag(dest.tag),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    AtelierNavHost(
                        navController = navController,
                        uiState = uiState,
                        bottomBarPadding = innerPadding,
                        viewModel = viewModel,
                        onNavigate = ::navigateTo,
                        onRequestDefaultHome = {
                            viewModel.buildDefaultHomeIntent()?.let { homeRoleLauncher.launch(it) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AtelierNavHost(
    navController: androidx.navigation.NavHostController,
    uiState: com.example.ui.LauncherUiState,
    bottomBarPadding: PaddingValues,
    viewModel: LauncherViewModel,
    onNavigate: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        modifier = Modifier.padding(top = 0.dp),
    ) {
        composable(ROUTE_HOME) {
            HomeLauncherScreen(
                uiState = uiState,
                bottomBarPadding = bottomBarPadding,
                onLaunchApp = viewModel::launchApp,
                onTogglePin = viewModel::togglePinned,
                onOpenAppInfo = viewModel::openAppInfo,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onOpenStudio = { onNavigate(ROUTE_STUDIO) },
            )
        }
        composable(ROUTE_THEMES) {
            ThemesGalleryScreen(
                uiState = uiState,
                bottomBarPadding = bottomBarPadding,
                onSelectCategory = viewModel::selectCategory,
                onApplyPreset = viewModel::applyThemePreset,
                onPreviewPreset = viewModel::openPresetPreview,
                onOpenStudio = { onNavigate(ROUTE_STUDIO) },
                onApplySystemWallpaper = viewModel::applyCurrentWallpaperToSystem,
            )
        }
        composable(ROUTE_STUDIO) {
            StudioCustomizerScreen(
                uiState = uiState,
                bottomBarPadding = bottomBarPadding,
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
                onViewHome = { onNavigate(ROUTE_HOME) },
            )
        }
        composable(ROUTE_SYSTEM) {
            SystemSetupScreen(
                uiState = uiState,
                bottomBarPadding = bottomBarPadding,
                onOpenThemes = { onNavigate(ROUTE_THEMES) },
                onRequestDefaultHome = onRequestDefaultHome,
                onOpenHomeSettings = viewModel::openHomeSettings,
                onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                onRefreshApps = viewModel::refreshSystemState,
                onResetTheme = viewModel::resetToDefault,
            )
        }
    }
}
