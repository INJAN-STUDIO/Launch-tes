package com.example

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PlacedWidget
import com.example.data.WidgetType
import com.example.data.parseHexColor
import com.example.ui.LauncherViewModel
import com.example.ui.components.APPWIDGET_HOST_ID
import com.example.ui.components.PolarizAppWidgetHost
import com.example.ui.components.SystemWidgetOption
import com.example.ui.screens.HomeLauncherScreen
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

private data class PendingWidgetBind(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val targetPage: Int,
    val spanRows: Int,
)

class MainActivity : ComponentActivity() {
    private val homePressSignal = mutableIntStateOf(0)
    private var appWidgetHost: AppWidgetHost? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val host = runCatching { PolarizAppWidgetHost(applicationContext, APPWIDGET_HOST_ID) }.getOrNull()
        appWidgetHost = host
        setContent {
            PolarizAtelierApp(
                homePressSignal = homePressSignal.intValue,
                appWidgetHost = host,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost?.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost?.stopListening() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val isHomeOrMain = intent.action == Intent.ACTION_MAIN &&
            (intent.hasCategory(Intent.CATEGORY_HOME) || intent.hasCategory(Intent.CATEGORY_LAUNCHER))
        if (isHomeOrMain) {
            homePressSignal.intValue += 1
        }
    }
}

@Composable
private fun PolarizAtelierApp(
    homePressSignal: Int,
    appWidgetHost: AppWidgetHost?,
    viewModel: LauncherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val config = uiState.config
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val secondary = remember(config.secondaryHex) { parseHexColor(config.secondaryHex) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    var activeRoute by remember { mutableStateOf(ROUTE_HOME) }
    var pendingBind by remember { mutableStateOf<PendingWidgetBind?>(null) }

    val configureWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = pendingBind
        pendingBind = null
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                viewModel.addSystemWidget(
                    appWidgetId = pending.appWidgetId,
                    page = pending.targetPage,
                    providerPackage = pending.info.provider.packageName,
                    providerClass = pending.info.provider.className,
                    spanRows = pending.spanRows,
                )
            } else {
                runCatching { appWidgetHost?.deleteAppWidgetId(pending.appWidgetId) }
            }
        }
    }

    fun finalizeOrConfigureWidget(pending: PendingWidgetBind) {
        val configureComponent = pending.info.configure
        if (configureComponent != null) {
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
            }
            val launched = runCatching {
                configureWidgetLauncher.launch(cfgIntent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
        pendingBind = null
        viewModel.addSystemWidget(
            appWidgetId = pending.appWidgetId,
            page = pending.targetPage,
            providerPackage = pending.info.provider.packageName,
            providerClass = pending.info.provider.className,
            spanRows = pending.spanRows,
        )
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = pendingBind ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            finalizeOrConfigureWidget(pending)
        } else {
            runCatching { appWidgetHost?.deleteAppWidgetId(pending.appWidgetId) }
            pendingBind = null
        }
    }

    fun requestAddSystemWidget(option: SystemWidgetOption, targetPage: Int) {
        val host = appWidgetHost ?: return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val appWidgetId = runCatching { host.allocateAppWidgetId() }.getOrNull() ?: return
        val pending = PendingWidgetBind(
            appWidgetId = appWidgetId,
            info = option.info,
            targetPage = targetPage,
            spanRows = option.spanRows,
        )
        pendingBind = pending
        val alreadyAllowed = runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, option.info.provider)
        }.getOrDefault(false)
        if (alreadyAllowed) {
            finalizeOrConfigureWidget(pending)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, option.info.provider)
            }
            val launched = runCatching {
                bindWidgetLauncher.launch(bindIntent)
                true
            }.getOrDefault(false)
            if (!launched) {
                runCatching { host.deleteAppWidgetId(appWidgetId) }
                pendingBind = null
            }
        }
    }

    LaunchedEffect(homePressSignal) {
        if (homePressSignal > 0 && activeRoute != ROUTE_HOME) {
            activeRoute = ROUTE_HOME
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

    BackHandler(enabled = activeRoute != ROUTE_HOME) {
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
                            homePressSignal = homePressSignal,
                            appWidgetHost = appWidgetHost,
                            onLaunchApp = viewModel::launchApp,
                            onTogglePin = viewModel::togglePinned,
                            onOpenAppInfo = viewModel::openAppInfo,
                            onUninstallApp = viewModel::uninstallApp,
                            onShareApp = viewModel::shareApp,
                            onPlaceShortcut = viewModel::placeHomeShortcut,
                            onAddAppToHome = viewModel::addAppToHomePage,
                            onRemoveShortcut = viewModel::removeHomeShortcut,
                            onReorderDockApp = viewModel::reorderDockApp,
                            onDropAppOnDock = viewModel::dropAppOnDock,
                            onMoveDockAppToHome = viewModel::moveDockAppToHome,
                            onRemoveDockApp = viewModel::removeDockApp,
                            onAddHomePage = viewModel::addHomePage,
                            onRemoveHomePage = { pageIndex ->
                                config.placedWidgets
                                    .filter { it.page == pageIndex && it.type == WidgetType.SYSTEM && it.appWidgetId != -1 }
                                    .forEach { w -> runCatching { appWidgetHost?.deleteAppWidgetId(w.appWidgetId) } }
                                viewModel.removeHomePage(pageIndex)
                            },
                            onCreateFolder = viewModel::createHomeFolder,
                            onRenameFolder = viewModel::renameHomeFolder,
                            onSetFolderApps = viewModel::setHomeFolderApps,
                            onAddAppToFolder = viewModel::addAppToHomeFolder,
                            onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                            onMoveAppFromFolderToHome = viewModel::moveAppFromFolderToHome,
                            onMoveFolder = viewModel::moveHomeFolder,
                            onRemoveFolder = viewModel::removeHomeFolder,
                            onAddClockWidget = viewModel::addPolarizClockWidget,
                            onRequestAddSystemWidget = ::requestAddSystemWidget,
                            onRemoveWidget = { widget: PlacedWidget ->
                                if (widget.type == WidgetType.SYSTEM && widget.appWidgetId != -1) {
                                    runCatching { appWidgetHost?.deleteAppWidgetId(widget.appWidgetId) }
                                }
                                viewModel.removeWidget(widget)
                            },
                            onMoveWidgetToPage = viewModel::moveWidgetToPage,
                            onUpdateWidgetTransform = viewModel::updateWidgetTransform,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenSettings = { targetTab -> activeRoute = targetTab },
                        )
                    } else {
                        PolarizSettingsWindow(
                            activeTab = activeRoute,
                            uiState = uiState,
                            accentColor = accent,
                            viewModel = viewModel,
                            onSelectTab = { activeRoute = it },
                            onCloseToHome = { activeRoute = ROUTE_HOME },
                            onRequestDefaultHome = {
                                viewModel.buildDefaultHomeIntent()?.let { homeRoleLauncher.launch(it) }
                            },
                        )
                    }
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_icon),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(percent = 28))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(percent = 28)),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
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
