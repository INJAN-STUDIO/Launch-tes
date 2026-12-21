package com.example.ui.screens

import android.appwidget.AppWidgetHost
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HomeFolder
import com.example.data.HomeShortcut
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.PlacedWidget
import com.example.data.WidgetType
import com.example.data.parseHexColor
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.components.ExpandedFolderOverlay
import com.example.ui.components.FolderActionsSheet
import com.example.ui.components.FolderAppPickerSheet
import com.example.ui.components.HomeFloatingDock
import com.example.ui.components.HomeFolderIcon
import com.example.ui.components.PolarizGlyphSpec
import com.example.ui.components.ResizableMovableWidgetBox
import com.example.ui.components.SystemWidgetCard
import com.example.ui.components.SystemWidgetOption
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.ThemedClockWidget
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.WidgetActionsSheet
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.components.loadInstalledSystemWidgets
import com.example.ui.components.wallpaperUsesLightForeground
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DragSource {
    APP_MENU,
    HOME_GRID,
    HOME_FOLDER,
    DOCK,
}

private data class ActiveDrag(
    val app: InstalledApp?,
    val folder: HomeFolder?,
    val source: DragSource,
    val sourceShortcut: HomeShortcut?,
    val pointerInRoot: Offset,
    val hoverPage: Int,
    val hoverCol: Int,
    val hoverRow: Int,
    val hoverDockIndex: Int,
    val isOverGrid: Boolean,
    val isOverDock: Boolean,
    val isOverRemove: Boolean,
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeLauncherScreen(
    uiState: LauncherUiState,
    homePressSignal: Int = 0,
    appWidgetHost: AppWidgetHost? = null,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit,
    onShareApp: (InstalledApp) -> Unit,
    onPlaceShortcut: (InstalledApp, Int, Int, Int, HomeShortcut?) -> Unit,
    onAddAppToHome: (InstalledApp, Int) -> Unit,
    onRemoveShortcut: (HomeShortcut, String?) -> Unit,
    onReorderDockApp: (InstalledApp, Int) -> Unit,
    onDropAppOnDock: (InstalledApp, Int, HomeShortcut?) -> Unit,
    onMoveDockAppToHome: (InstalledApp, Int, Int, Int) -> Unit,
    onRemoveDockApp: (InstalledApp) -> Unit,
    onAddHomePage: () -> Int,
    onRemoveHomePage: (Int) -> Unit,
    onCreateFolder: (Int, Int?, Int?, String) -> String,
    onRenameFolder: (String, String) -> Unit,
    onSetFolderApps: (String, List<String>) -> Unit,
    onAddAppToFolder: (InstalledApp, String, HomeShortcut?, Boolean) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onMoveAppFromFolderToHome: (String, InstalledApp, Int) -> Unit,
    onMoveFolder: (String, Int, Int, Int) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onAddClockWidget: (Int) -> Unit,
    onRequestAddSystemWidget: (SystemWidgetOption, Int) -> Unit,
    onRemoveWidget: (PlacedWidget) -> Unit,
    onMoveWidgetToPage: (PlacedWidget, Int) -> Unit,
    onUpdateWidgetTransform: (String, Float, Float, Float, Float) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val lightFg = remember(config) { wallpaperUsesLightForeground(config) }
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val density = LocalDensity.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showAppMenu by remember { mutableStateOf(false) }
    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }
    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var showPageOptionsSheet by remember { mutableStateOf(false) }
    var longPressedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var confirmRemovePageIndex by remember { mutableStateOf<Int?>(null) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var selectedWidget by remember { mutableStateOf<PlacedWidget?>(null) }
    var editingWidgetId by remember { mutableStateOf<String?>(null) }
    var systemWidgetOptions by remember { mutableStateOf<List<SystemWidgetOption>>(emptyList()) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var startRenamingFolder by remember { mutableStateOf(false) }
    var folderPickerId by remember { mutableStateOf<String?>(null) }
    var folderActionsTarget by remember { mutableStateOf<HomeFolder?>(null) }

    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    var rootWidthPx by remember { mutableStateOf(0f) }
    var removeZoneRect by remember { mutableStateOf<Rect?>(null) }
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    val pageGridBounds = remember { mutableStateMapOf<Int, Rect>() }

    val cols = config.gridColumns.coerceIn(4, 5)
    val maxShortcutPage = config.homeShortcuts.maxOfOrNull { it.page } ?: 0
    val maxFolderPage = config.homeFolders.maxOfOrNull { it.page } ?: 0
    val maxWidgetPage = config.placedWidgets.maxOfOrNull { it.page } ?: 0
    val basePageCount = maxOf(config.homePageCount, maxShortcutPage + 1, maxFolderPage + 1, maxWidgetPage + 1)
        .coerceIn(1, LauncherViewModel.MAX_HOME_PAGES)
    val pageCount = if (activeDrag != null && basePageCount < LauncherViewModel.MAX_HOME_PAGES) {
        basePageCount + 1
    } else {
        basePageCount
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    // Load real installed system widgets lazily when the picker opens
    LaunchedEffect(showWidgetPicker) {
        if (showWidgetPicker) {
            systemWidgetOptions = loadInstalledSystemWidgets(context)
        }
    }

    fun rowsForPage(@Suppress("UNUSED_PARAMETER") page: Int): Int {
        return LauncherViewModel.HOME_EXTRA_ROWS
    }

    fun requestRemovePage(pageIndex: Int) {
        if (pageIndex <= 0 || basePageCount <= 1) return
        val hasItems = config.homeShortcuts.any { it.page == pageIndex } ||
            config.homeFolders.any { it.page == pageIndex } ||
            config.placedWidgets.any { it.page == pageIndex }
        if (hasItems) {
            confirmRemovePageIndex = pageIndex
        } else {
            scope.launch {
                val target = (pageIndex - 1).coerceAtLeast(0)
                if (pagerState.currentPage == pageIndex) {
                    pagerState.animateScrollToPage(target)
                }
                onRemoveHomePage(pageIndex)
            }
        }
    }

    val isDraggingFromMenu = activeDrag?.source == DragSource.APP_MENU

    fun resolveDragTarget(rawRootPos: Offset, current: ActiveDrag): ActiveDrag {
        val page = pagerState.currentPage.coerceIn(0, pageCount - 1)
        val rows = rowsForPage(page)
        val canRemove = current.source == DragSource.HOME_GRID ||
            current.source == DragSource.HOME_FOLDER ||
            current.source == DragSource.DOCK
        val isOverRemove = canRemove && removeZoneRect?.inflate(24f)?.contains(rawRootPos) == true
        val dockRect = dockBounds
        val isOverDock = current.folder == null && !isOverRemove && dockRect?.inflate(14f)?.contains(rawRootPos) == true
        val hoverDockIndex = if (isOverDock && dockRect != null) {
            val slotCount = uiState.dockApps.size.coerceAtLeast(1)
            val relX = (rawRootPos.x - dockRect.left).coerceIn(0f, dockRect.width - 1f)
            ((relX / dockRect.width.coerceAtLeast(1f)) * slotCount)
                .toInt()
                .coerceIn(0, (slotCount - 1).coerceAtLeast(0))
        } else {
            0
        }
        val gridRect = pageGridBounds[page]
        if (!isOverRemove && !isOverDock && gridRect != null && gridRect.inflate(16f).contains(rawRootPos)) {
            val clampedX = rawRootPos.x.coerceIn(gridRect.left, gridRect.right - 1f)
            val clampedY = rawRootPos.y.coerceIn(gridRect.top, gridRect.bottom - 1f)
            val col = (((clampedX - gridRect.left) / gridRect.width.coerceAtLeast(1f)) * cols)
                .toInt()
                .coerceIn(0, cols - 1)
            val row = (((clampedY - gridRect.top) / gridRect.height.coerceAtLeast(1f)) * rows)
                .toInt()
                .coerceIn(0, rows - 1)
            return current.copy(
                pointerInRoot = rawRootPos,
                hoverPage = page,
                hoverCol = col,
                hoverRow = row,
                hoverDockIndex = hoverDockIndex,
                isOverGrid = true,
                isOverDock = false,
                isOverRemove = false,
            )
        }
        return current.copy(
            pointerInRoot = rawRootPos,
            hoverPage = page,
            hoverDockIndex = hoverDockIndex,
            isOverGrid = false,
            isOverDock = isOverDock,
            isOverRemove = isOverRemove,
        )
    }

    fun startDrag(
        app: InstalledApp,
        source: DragSource,
        sourceShortcut: HomeShortcut?,
        rootPos: Offset,
    ) {
        if (source == DragSource.APP_MENU) {
            showAppMenu = false
        }
        val initial = ActiveDrag(
            app = app,
            folder = null,
            source = source,
            sourceShortcut = sourceShortcut,
            pointerInRoot = rootPos,
            hoverPage = pagerState.currentPage,
            hoverCol = 0,
            hoverRow = 0,
            hoverDockIndex = 0,
            isOverGrid = false,
            isOverDock = false,
            isOverRemove = false,
        )
        activeDrag = resolveDragTarget(rootPos, initial)
    }

    fun startFolderDrag(
        folder: HomeFolder,
        rootPos: Offset,
    ) {
        val initial = ActiveDrag(
            app = null,
            folder = folder,
            source = DragSource.HOME_FOLDER,
            sourceShortcut = null,
            pointerInRoot = rootPos,
            hoverPage = pagerState.currentPage,
            hoverCol = folder.col,
            hoverRow = folder.row,
            hoverDockIndex = 0,
            isOverGrid = false,
            isOverDock = false,
            isOverRemove = false,
        )
        activeDrag = resolveDragTarget(rootPos, initial)
    }

    fun updateDrag(rootPos: Offset) {
        val current = activeDrag ?: return
        activeDrag = resolveDragTarget(rootPos, current)
    }

    fun finishDrag() {
        val drag = activeDrag ?: return
        activeDrag = null
        if (drag.source == DragSource.APP_MENU && uiState.searchQuery.isNotEmpty()) {
            onSearchQueryChange("")
        }
        val draggedFolder = drag.folder
        if (draggedFolder != null) {
            when {
                drag.isOverRemove -> onRemoveFolder(draggedFolder.id)
                drag.isOverGrid -> onMoveFolder(draggedFolder.id, drag.hoverPage, drag.hoverCol, drag.hoverRow)
            }
            return
        }
        val draggedApp = drag.app ?: return
        val hoverFolder = if (drag.isOverGrid) {
            config.homeFolders.firstOrNull {
                it.page == drag.hoverPage && it.col == drag.hoverCol && it.row == drag.hoverRow
            }
        } else {
            null
        }
        when {
            drag.isOverRemove && drag.source == DragSource.HOME_GRID && drag.sourceShortcut != null -> {
                onRemoveShortcut(drag.sourceShortcut, draggedApp.label)
            }
            drag.isOverRemove && drag.source == DragSource.DOCK -> {
                onRemoveDockApp(draggedApp)
            }
            drag.isOverDock && drag.source == DragSource.DOCK -> {
                onReorderDockApp(draggedApp, drag.hoverDockIndex)
            }
            drag.isOverDock -> {
                onDropAppOnDock(draggedApp, drag.hoverDockIndex, drag.sourceShortcut)
            }
            hoverFolder != null -> {
                onAddAppToFolder(
                    draggedApp,
                    hoverFolder.id,
                    drag.sourceShortcut,
                    drag.source == DragSource.DOCK,
                )
            }
            drag.isOverGrid && drag.source == DragSource.DOCK -> {
                onMoveDockAppToHome(draggedApp, drag.hoverPage, drag.hoverCol, drag.hoverRow)
            }
            drag.isOverGrid -> {
                onPlaceShortcut(
                    draggedApp,
                    drag.hoverPage,
                    drag.hoverCol,
                    drag.hoverRow,
                    drag.sourceShortcut,
                )
            }
        }
    }

    // Edge-dwell auto page switching while dragging toward left/right screen edge
    val edgeMarginPx = with(density) { 46.dp.toPx() }
    val dragPointerX = activeDrag?.pointerInRoot?.x
    val isDraggingNow = activeDrag != null
    LaunchedEffect(
        isDraggingNow,
        dragPointerX?.let {
            if (it < edgeMarginPx) -1 else if (rootWidthPx > 0f && it > rootWidthPx - edgeMarginPx) 1 else 0
        },
    ) {
        val drag = activeDrag ?: return@LaunchedEffect
        val dir = when {
            drag.pointerInRoot.x < edgeMarginPx -> -1
            rootWidthPx > 0f && drag.pointerInRoot.x > rootWidthPx - edgeMarginPx -> 1
            else -> 0
        }
        if (dir == 0) return@LaunchedEffect
        val target = (pagerState.currentPage + dir).coerceIn(0, pageCount - 1)
        if (target != pagerState.currentPage) {
            delay(420L)
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
            activeDrag?.let { current ->
                activeDrag = resolveDragTarget(current.pointerInRoot, current)
            }
        }
    }

    val blurRadius by animateDpAsState(
        targetValue = if (showAppMenu || openFolderId != null) 22.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "home_blur",
    )
    val backdropScale by animateFloatAsState(
        targetValue = if (showAppMenu) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "backdrop_scale",
    )
    val homeContentAlpha by animateFloatAsState(
        targetValue = if (showAppMenu) 0f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "home_content_alpha",
    )

    LaunchedEffect(homePressSignal) {
        if (homePressSignal > 0) {
            val wasMenuOrOverlayOpen = showAppMenu ||
                actionApp != null ||
                showPageOptionsSheet ||
                confirmRemovePageIndex != null ||
                showWidgetPicker ||
                selectedWidget != null ||
                editingWidgetId != null ||
                openFolderId != null ||
                folderPickerId != null ||
                folderActionsTarget != null
            focusManager.clearFocus()
            showAppMenu = false
            actionApp = null
            showPageOptionsSheet = false
            longPressedCell = null
            confirmRemovePageIndex = null
            showWidgetPicker = false
            selectedWidget = null
            editingWidgetId = null
            openFolderId = null
            startRenamingFolder = false
            folderPickerId = null
            folderActionsTarget = null
            activeDrag = null
            if (uiState.searchQuery.isNotEmpty()) {
                onSearchQueryChange("")
            }
            if (!wasMenuOrOverlayOpen && pagerState.currentPage != 0) {
                pagerState.animateScrollToPage(0)
            }
        }
    }

    BackHandler(enabled = showAppMenu || editingWidgetId != null || openFolderId != null) {
        when {
            openFolderId != null -> {
                openFolderId = null
                startRenamingFolder = false
            }
            editingWidgetId != null -> editingWidgetId = null
            else -> {
                showAppMenu = false
                onSearchQueryChange("")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootPosition = coords.positionInRoot()
                rootWidthPx = coords.size.width.toFloat()
            }
            .pointerInput(showAppMenu, activeDrag != null, editingWidgetId != null, openFolderId != null) {
                if (showAppMenu || activeDrag != null || editingWidgetId != null || openFolderId != null) return@pointerInput
                val longPressMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPos = down.position
                    val startTime = System.currentTimeMillis()
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (System.currentTimeMillis() - startTime >= longPressMs) break
                        val dx = change.position.x - downPos.x
                        val dy = change.position.y - downPos.y
                        if (dy < -95f && abs(dy) > abs(dx) * 1.6f) {
                            showAppMenu = true
                            break
                        }
                    }
                }
            },
    ) {
        WallpaperBackdrop(
            config = config,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale
                    scaleY = backdropScale
                }
                .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = homeContentAlpha }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top-right "Remove" drop zone when dragging an app/folder, or "Done" pill when resizing/moving a widget
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val showRemovePill = activeDrag?.source == DragSource.HOME_GRID ||
                    activeDrag?.source == DragSource.HOME_FOLDER ||
                    activeDrag?.source == DragSource.DOCK
                androidx.compose.animation.AnimatedVisibility(
                    visible = editingWidgetId != null && !showRemovePill,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f),
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(PolarizCyan)
                            .clickable { editingWidgetId = null }
                            .padding(horizontal = 22.dp)
                            .testTag("widget_edit_done_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.action_done),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A1D36),
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showRemovePill,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f),
                ) {
                    val overRemove = activeDrag?.isOverRemove == true
                    Row(
                        modifier = Modifier
                            .onGloballyPositioned { removeZoneRect = it.boundsInRoot() }
                            .clip(CircleShape)
                            .background(
                                if (overRemove) Color(0xFFD9304F).copy(alpha = 0.90f)
                                else Color(0xFF10243F).copy(alpha = 0.72f),
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (overRemove) Color.White else Color.White.copy(alpha = 0.45f),
                                shape = CircleShape,
                            )
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .testTag("home_drag_remove_zone"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_drop_remove),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Swipeable multi-page Home workspace
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeDrag == null && editingWidgetId == null && openFolderId == null,
                beyondViewportPageCount = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_pager"),
            ) { page ->
                val pageWidgets = remember(config.placedWidgets, page) {
                    config.placedWidgets.filter { it.page == page }
                }
                val pageShortcuts = remember(config.homeShortcuts, page) {
                    config.homeShortcuts.filter { it.page == page }
                }
                val pageFolders = remember(config.homeFolders, page) {
                    config.homeFolders.filter { it.page == page }
                }
                val rows = rowsForPage(page)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        .onGloballyPositioned { coords ->
                            pageGridBounds[page] = coords.boundsInRoot()
                        },
                ) {
                    val containerWPx = constraints.maxWidth.toFloat()
                    val containerHPx = constraints.maxHeight.toFloat()

                    // Layer 1: Full app & folder drop grid across the page
                    HomeDropGrid(
                        page = page,
                        cols = cols,
                        rows = rows,
                        shortcuts = pageShortcuts,
                        folders = pageFolders,
                        installedApps = uiState.installedApps,
                        polarizIconMap = uiState.polarizIconMap,
                        config = config,
                        lightForeground = lightFg,
                        accent = accent,
                        activeDrag = activeDrag,
                        onLaunchApp = onLaunchApp,
                        onLongPressOnly = { app ->
                            if (editingWidgetId != null) editingWidgetId = null
                            else actionApp = app
                        },
                        onOpenFolder = { folder ->
                            if (editingWidgetId != null) {
                                editingWidgetId = null
                            } else {
                                startRenamingFolder = false
                                openFolderId = folder.id
                            }
                        },
                        onLongPressFolderOnly = { folder ->
                            if (editingWidgetId != null) editingWidgetId = null
                            else folderActionsTarget = folder
                        },
                        onLongPressEmptySpace = { col, row ->
                            if (editingWidgetId != null) {
                                editingWidgetId = null
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                longPressedCell = col to row
                                showPageOptionsSheet = true
                            }
                        },
                        onStartDrag = { app, shortcut, rootPos ->
                            editingWidgetId = null
                            startDrag(app, DragSource.HOME_GRID, shortcut, rootPos)
                        },
                        onStartDragFolder = { folder, rootPos ->
                            editingWidgetId = null
                            startFolderDrag(folder, rootPos)
                        },
                        onUpdateDrag = ::updateDrag,
                        onEndDrag = ::finishDrag,
                    )

                    // Subtle hint + Remove page action on empty extra pages
                    if (page > 0 && pageShortcuts.isEmpty() && pageFolders.isEmpty() && pageWidgets.isEmpty() && activeDrag == null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF142D4E).copy(alpha = 0.44f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 24.dp, vertical = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_empty_page_hint),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(R.string.home_empty_page_sub),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                                        .clickable { requestRemovePage(page) }
                                        .padding(horizontal = 18.dp, vertical = 10.dp)
                                        .testTag("home_remove_page_button_$page"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.home_remove_page),
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    // Tap anywhere outside the active widget to lock in its position and size
                    if (editingWidgetId != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                ) { editingWidgetId = null },
                        )
                    }

                    // Layer 2: Freely movable & resizable widgets (Clock & Android system widgets)
                    pageWidgets.forEach { widget ->
                        ResizableMovableWidgetBox(
                            widget = widget,
                            containerWidthPx = containerWPx,
                            containerHeightPx = containerHPx,
                            isEditing = editingWidgetId == widget.id,
                            onTransformCommit = { wFrac, hDp, xFrac, yFrac ->
                                onUpdateWidgetTransform(widget.id, wFrac, hDp, xFrac, yFrac)
                            },
                        ) { widthDp, heightDp ->
                            when (widget.type) {
                                WidgetType.POLARIZ_CLOCK -> {
                                    ThemedClockWidget(
                                        config = config,
                                        lightForeground = lightFg,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .combinedClickable(
                                                onClick = {},
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedWidget = widget
                                                },
                                            )
                                            .testTag("home_clock_widget"),
                                    )
                                }
                                WidgetType.SYSTEM -> {
                                    SystemWidgetCard(
                                        widget = widget,
                                        appWidgetHost = appWidgetHost,
                                        onOpenOptions = { selectedWidget = widget },
                                        widthDp = widthDp,
                                        heightDp = heightDp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Multi-page dot indicators + tap for App Menu / long-press for Home Options
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { showAppMenu = true },
                        onLongClick = {
                            longPressedCell = null
                            showPageOptionsSheet = true
                        },
                    )
                    .padding(horizontal = 18.dp)
                    .testTag("home_pull_menu_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(pageCount) { index ->
                    val selected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 20.dp else 6.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "page_dot_w",
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) accent
                                else (if (lightFg) Color.White else Color(0xFF15253B)).copy(alpha = 0.42f),
                            ),
                    )
                }
            }

            // Sleek low-profile Polariz Glass floating dock with full drag-and-drop support
            HomeFloatingDock(
                dockApps = uiState.dockApps,
                config = config,
                polarizIconMap = uiState.polarizIconMap,
                lightFg = lightFg,
                isDraggingAny = activeDrag != null,
                draggingDockKey = if (activeDrag?.source == DragSource.DOCK) activeDrag?.app?.uniqueKey else null,
                hoverDockIndex = if (activeDrag?.isOverDock == true) activeDrag?.hoverDockIndex else null,
                onDockBoundsChanged = { dockBounds = it },
                onLaunchApp = onLaunchApp,
                onLongPressApp = { actionApp = it },
                onStartDragFromDock = { app, rootPos ->
                    startDrag(app, DragSource.DOCK, null, rootPos)
                },
                onUpdateDrag = ::updateDrag,
                onEndDrag = ::finishDrag,
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Full-Screen Keyboard-Safe App Menu (stays composed invisibly while dragging out)
        AnimatedVisibility(
            visible = showAppMenu || isDraggingFromMenu,
            enter = slideInVertically(
                initialOffsetY = { (it * 0.25f).toInt() },
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(animationSpec = tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { (it * 0.25f).toInt() },
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
            ) + fadeOut(animationSpec = tween(160)),
        ) {
            FullScreenAppMenu(
                uiState = uiState,
                isDraggingOut = isDraggingFromMenu,
                onSearchQueryChange = onSearchQueryChange,
                onLaunchApp = { app ->
                    showAppMenu = false
                    onSearchQueryChange("")
                    onLaunchApp(app)
                },
                onLongPressMenuApp = { app -> actionApp = app },
                onStartDragFromMenu = { app, rootPos ->
                    startDrag(app, DragSource.APP_MENU, null, rootPos)
                },
                onUpdateDrag = ::updateDrag,
                onEndDrag = ::finishDrag,
                onOpenSettings = { tab ->
                    showAppMenu = false
                    onSearchQueryChange("")
                    onOpenSettings(tab)
                },
                onDismiss = {
                    showAppMenu = false
                    onSearchQueryChange("")
                },
            )
        }

        // Expanded Polariz Glass Folder Overlay
        val openedFolder = openFolderId?.let { id -> config.homeFolders.firstOrNull { it.id == id } }
        androidx.compose.animation.AnimatedVisibility(
            visible = openedFolder != null,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f),
        ) {
            if (openedFolder != null) {
                val resolvedApps = remember(openedFolder.appKeys, uiState.installedApps) {
                    openedFolder.appKeys.mapNotNull { key ->
                        uiState.installedApps.firstOrNull { it.uniqueKey == key }
                    }
                }
                ExpandedFolderOverlay(
                    folder = openedFolder,
                    folderApps = resolvedApps,
                    config = config,
                    polarizIconMap = uiState.polarizIconMap,
                    startRenaming = startRenamingFolder,
                    onRename = { newName ->
                        onRenameFolder(openedFolder.id, newName)
                        startRenamingFolder = false
                    },
                    onLaunchApp = { app ->
                        openFolderId = null
                        startRenamingFolder = false
                        onLaunchApp(app)
                    },
                    onRemoveAppFromFolder = { app ->
                        onRemoveAppFromFolder(openedFolder.id, app.uniqueKey)
                    },
                    onMoveAppToHome = { app ->
                        openFolderId = null
                        onMoveAppFromFolderToHome(openedFolder.id, app, pagerState.currentPage)
                    },
                    onOpenAddApps = { folderPickerId = openedFolder.id },
                    onDeleteFolder = {
                        openFolderId = null
                        startRenamingFolder = false
                        onRemoveFolder(openedFolder.id)
                    },
                    onDismiss = {
                        openFolderId = null
                        startRenamingFolder = false
                    },
                )
            }
        }

        // Floating dragged icon or folder preview directly beneath the user's finger
        val drag = activeDrag
        if (drag != null) {
            val iconSize = config.iconSizeDp.coerceIn(52f, 64f).dp
            val iconPx = with(density) { iconSize.toPx() }
            val localX = (drag.pointerInRoot.x - rootPosition.x) - (iconPx / 2f)
            val localY = (drag.pointerInRoot.y - rootPosition.y) - (iconPx * 0.8f)

            Box(
                modifier = Modifier
                    .offset { IntOffset(localX.roundToInt(), localY.roundToInt()) }
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        alpha = if (drag.isOverRemove) 0.55f else 0.96f
                    }
                    .testTag("home_floating_drag_icon"),
            ) {
                val dragFolder = drag.folder
                val dragApp = drag.app
                if (dragFolder != null) {
                    val folderApps = dragFolder.appKeys.mapNotNull { key ->
                        uiState.installedApps.firstOrNull { it.uniqueKey == key }
                    }
                    HomeFolderIcon(
                        folder = dragFolder,
                        folderApps = folderApps,
                        config = config,
                        iconSize = iconSize,
                        lightForeground = lightFg,
                        showLabel = false,
                        polarizIconMap = uiState.polarizIconMap,
                    )
                } else if (dragApp != null) {
                    ThemedAppIcon(
                        app = dragApp,
                        config = config,
                        iconSize = iconSize,
                        lightForeground = lightFg,
                        showLabel = false,
                        polarizSpec = uiState.polarizIconMap[dragApp.uniqueKey],
                    )
                }
            }
        }
    }

    // Long-press app quick actions bottom sheet
    val selected = actionApp
    if (selected != null) {
        val isPinned = uiState.dockApps.any {
            if (selected.shortcut != null) it.uniqueKey == selected.uniqueKey
            else it.shortcut == null && it.packageName == selected.packageName
        }
        val placedShortcut = config.homeShortcuts.firstOrNull { it.uniqueKey == selected.uniqueKey }
        AppQuickActionsSheet(
            app = selected,
            config = config,
            polarizSpec = uiState.polarizIconMap[selected.uniqueKey],
            isPinnedToDock = isPinned,
            placedShortcut = placedShortcut,
            onDismiss = { actionApp = null },
            onOpen = {
                showAppMenu = false
                onLaunchApp(selected)
            },
            onTogglePin = { onTogglePin(selected) },
            onAddToHome = {
                showAppMenu = false
                onAddAppToHome(selected, pagerState.currentPage)
            },
            onRemoveFromHome = { shortcut -> onRemoveShortcut(shortcut, selected.label) },
            onShare = { onShareApp(selected) },
            onUninstall = { onUninstallApp(selected) },
            onOpenAppInfo = { onOpenAppInfo(selected.packageName) },
        )
    }

    // Long-press Home empty space / page dots options (Create folder, Add widget, Add/Remove page, Appearance)
    if (showPageOptionsSheet) {
        val currentPage = pagerState.currentPage
        val defaultFolderName = stringResource(R.string.home_folder_default_name)
        ModalBottomSheet(
            onDismissRequest = {
                showPageOptionsSheet = false
                longPressedCell = null
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_page_options_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_create_folder)) },
                    leadingContent = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            showPageOptionsSheet = false
                            val cell = longPressedCell
                            longPressedCell = null
                            val newId = onCreateFolder(currentPage, cell?.first, cell?.second, defaultFolderName)
                            openFolderId = newId
                            startRenamingFolder = false
                            folderPickerId = newId
                        }
                        .testTag("home_page_action_create_folder"),
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_add_widget)) },
                    leadingContent = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            showPageOptionsSheet = false
                            longPressedCell = null
                            showWidgetPicker = true
                        }
                        .testTag("home_page_action_add_widget"),
                )
                if (basePageCount < LauncherViewModel.MAX_HOME_PAGES) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.home_add_page)) },
                        leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clickable {
                                showPageOptionsSheet = false
                                val newIdx = onAddHomePage()
                                scope.launch {
                                    pagerState.animateScrollToPage(newIdx)
                                }
                            }
                            .testTag("home_page_action_add"),
                    )
                }
                if (currentPage > 0 && basePageCount > 1) {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.home_remove_page),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clickable {
                                showPageOptionsSheet = false
                                requestRemovePage(currentPage)
                            }
                            .testTag("home_page_action_remove"),
                    )
                }
                ListItem(
                    headlineContent = { Text(stringResource(R.string.studio_title)) },
                    leadingContent = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            showPageOptionsSheet = false
                            onOpenSettings("studio")
                        }
                        .testTag("home_page_action_studio"),
                )
            }
        }
    }

    if (showWidgetPicker) {
        val hasClock = config.placedWidgets.any { it.type == WidgetType.POLARIZ_CLOCK }
        WidgetPickerSheet(
            systemWidgets = systemWidgetOptions,
            hasClockWidget = hasClock,
            onAddClockWidget = { onAddClockWidget(pagerState.currentPage) },
            onSelectSystemWidget = { option ->
                onRequestAddSystemWidget(option, pagerState.currentPage)
            },
            onDismiss = { showWidgetPicker = false },
        )
    }

    val widgetForActions = selectedWidget
    if (widgetForActions != null) {
        WidgetActionsSheet(
            widget = widgetForActions,
            onDismiss = { selectedWidget = null },
            onMoveAndResize = { editingWidgetId = widgetForActions.id },
            onMoveToPage = { targetPage ->
                onMoveWidgetToPage(widgetForActions, targetPage)
                scope.launch {
                    pagerState.animateScrollToPage(targetPage.coerceIn(0, LauncherViewModel.MAX_HOME_PAGES - 1))
                }
            },
            onCustomizeClock = { onOpenSettings("studio") },
            onRemove = {
                if (editingWidgetId == widgetForActions.id) editingWidgetId = null
                onRemoveWidget(widgetForActions)
            },
        )
    }

    val folderForActions = folderActionsTarget
    if (folderForActions != null) {
        FolderActionsSheet(
            folder = folderForActions,
            onDismiss = { folderActionsTarget = null },
            onOpen = {
                startRenamingFolder = false
                openFolderId = folderForActions.id
            },
            onAddApps = {
                startRenamingFolder = false
                openFolderId = folderForActions.id
                folderPickerId = folderForActions.id
            },
            onRename = {
                startRenamingFolder = true
                openFolderId = folderForActions.id
            },
            onDelete = {
                if (openFolderId == folderForActions.id) openFolderId = null
                onRemoveFolder(folderForActions.id)
            },
        )
    }

    val folderForPicker = folderPickerId?.let { id -> config.homeFolders.firstOrNull { it.id == id } }
    if (folderForPicker != null) {
        FolderAppPickerSheet(
            folder = folderForPicker,
            installedApps = uiState.installedApps,
            config = config,
            polarizIconMap = uiState.polarizIconMap,
            onConfirmSelection = { keys -> onSetFolderApps(folderForPicker.id, keys) },
            onDismiss = { folderPickerId = null },
        )
    }

    val pendingRemovePage = confirmRemovePageIndex
    if (pendingRemovePage != null) {
        AlertDialog(
            onDismissRequest = { confirmRemovePageIndex = null },
            title = { Text(stringResource(R.string.home_remove_page_confirm_title, pendingRemovePage + 1)) },
            text = { Text(stringResource(R.string.home_remove_page_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemovePageIndex = null
                        scope.launch {
                            val target = (pendingRemovePage - 1).coerceAtLeast(0)
                            if (pagerState.currentPage == pendingRemovePage) {
                                pagerState.animateScrollToPage(target)
                            }
                            onRemoveHomePage(pendingRemovePage)
                        }
                    },
                    modifier = Modifier.testTag("home_remove_page_confirm"),
                ) {
                    Text(
                        text = stringResource(R.string.home_drop_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmRemovePageIndex = null },
                    modifier = Modifier.testTag("home_remove_page_cancel"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun HomeDropGrid(
    page: Int,
    cols: Int,
    rows: Int,
    shortcuts: List<HomeShortcut>,
    folders: List<HomeFolder>,
    installedApps: List<InstalledApp>,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    config: LauncherConfig,
    lightForeground: Boolean,
    accent: Color,
    activeDrag: ActiveDrag?,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressOnly: (InstalledApp) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onLongPressFolderOnly: (HomeFolder) -> Unit,
    onLongPressEmptySpace: (Int, Int) -> Unit,
    onStartDrag: (InstalledApp, HomeShortcut, Offset) -> Unit,
    onStartDragFolder: (HomeFolder, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val showGridGuides = activeDrag != null
    val iconSize = config.iconSizeDp.coerceIn(50f, 62f).dp

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (col in 0 until cols) {
                    val folder = folders.firstOrNull {
                        it.col.coerceIn(0, cols - 1) == col && it.row.coerceIn(0, rows - 1) == row
                    }
                    val shortcut = if (folder == null) {
                        shortcuts.firstOrNull {
                            it.col.coerceIn(0, cols - 1) == col && it.row.coerceIn(0, rows - 1) == row
                        }
                    } else {
                        null
                    }
                    val app = shortcut?.let { s -> installedApps.firstOrNull { it.uniqueKey == s.uniqueKey } }
                    val isHovered = activeDrag != null &&
                        activeDrag.isOverGrid &&
                        activeDrag.hoverPage == page &&
                        activeDrag.hoverCol == col &&
                        activeDrag.hoverRow == row
                    val isSourceBeingDragged = (activeDrag?.source == DragSource.HOME_GRID &&
                        activeDrag.sourceShortcut?.uniqueKey == shortcut?.uniqueKey &&
                        shortcut != null) ||
                        (activeDrag?.source == DragSource.HOME_FOLDER &&
                            activeDrag.folder?.id == folder?.id &&
                            folder != null)
                    val isFolderDropTarget = isHovered && folder != null && activeDrag?.app != null

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .then(
                                when {
                                    isHovered -> Modifier
                                        .background(accent.copy(alpha = 0.28f))
                                        .border(1.5.dp, PolarizCyan, RoundedCornerShape(18.dp))
                                    showGridGuides -> Modifier
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                                    else -> Modifier
                                },
                            )
                            .then(
                                if (shortcut == null && folder == null && activeDrag == null) {
                                    Modifier.pointerInput(page, col, row) {
                                        detectTapGestures(
                                            onLongPress = { onLongPressEmptySpace(col, row) },
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (folder != null) {
                            val resolvedFolderApps = folder.appKeys.mapNotNull { key ->
                                installedApps.firstOrNull { it.uniqueKey == key }
                            }
                            DraggableHomeFolderCell(
                                folder = folder,
                                folderApps = resolvedFolderApps,
                                config = config,
                                iconSize = iconSize,
                                lightForeground = lightForeground,
                                polarizIconMap = polarizIconMap,
                                isPickedUp = isSourceBeingDragged,
                                isDropTarget = isFolderDropTarget,
                                onOpen = { onOpenFolder(folder) },
                                onLongPressOnly = { onLongPressFolderOnly(folder) },
                                onStartDrag = { rootPos -> onStartDragFolder(folder, rootPos) },
                                onUpdateDrag = onUpdateDrag,
                                onEndDrag = onEndDrag,
                            )
                        } else if (shortcut != null && app != null) {
                            DraggableHomeAppCell(
                                app = app,
                                shortcut = shortcut,
                                config = config,
                                iconSize = iconSize,
                                lightForeground = lightForeground,
                                polarizSpec = polarizIconMap[app.uniqueKey],
                                isPickedUp = isSourceBeingDragged,
                                onLaunch = { onLaunchApp(app) },
                                onLongPressOnly = { onLongPressOnly(app) },
                                onStartDrag = { rootPos -> onStartDrag(app, shortcut, rootPos) },
                                onUpdateDrag = onUpdateDrag,
                                onEndDrag = onEndDrag,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableHomeAppCell(
    app: InstalledApp,
    shortcut: HomeShortcut,
    config: LauncherConfig,
    iconSize: Dp,
    lightForeground: Boolean,
    polarizSpec: PolarizGlyphSpec?,
    isPickedUp: Boolean,
    onLaunch: () -> Unit,
    onLongPressOnly: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "home_cell_press",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                alpha = if (isPickedUp) 0f else 1f
                scaleX = pressScale
                scaleY = pressScale
            }
            .pointerInput(shortcut.uniqueKey) {
                val slop = viewConfiguration.touchSlop
                val longPressMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    pressed = true
                    var movedBeforeLongPress = false
                    var releasedEarly = false

                    val timedOut = withTimeoutOrNull(longPressMs) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                releasedEarly = true
                                break
                            }
                            if ((change.position - downPos).getDistance() > slop) {
                                movedBeforeLongPress = true
                                break
                            }
                        }
                    }

                    if (releasedEarly && timedOut != null) {
                        pressed = false
                        onLaunch()
                        return@awaitEachGesture
                    }

                    if (movedBeforeLongPress) {
                        pressed = false
                        return@awaitEachGesture
                    }

                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    var dragStarted = false
                    var lastLocalPos = downPos

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            lastLocalPos = change.position
                            if (!change.pressed) {
                                pressed = false
                                if (dragStarted) {
                                    dragStarted = false
                                    change.consume()
                                    onEndDrag()
                                } else {
                                    onLongPressOnly()
                                }
                                break
                            }
                            val dist = (change.position - downPos).getDistance()
                            val currentCoords = coords
                            if (!dragStarted && dist > slop * 0.55f && currentCoords != null && currentCoords.isAttached) {
                                dragStarted = true
                                pressed = false
                                change.consume()
                                onStartDrag(currentCoords.localToRoot(change.position))
                            } else if (dragStarted && currentCoords != null && currentCoords.isAttached) {
                                change.consume()
                                onUpdateDrag(currentCoords.localToRoot(change.position))
                            }
                        }
                    } finally {
                        pressed = false
                        if (dragStarted) {
                            val currentCoords = coords
                            if (currentCoords != null && currentCoords.isAttached) {
                                onUpdateDrag(currentCoords.localToRoot(lastLocalPos))
                            }
                            onEndDrag()
                        }
                    }
                }
            }
            .testTag("home_shortcut_${app.packageName}"),
        contentAlignment = Alignment.Center,
    ) {
        ThemedAppIcon(
            app = app,
            config = config,
            iconSize = iconSize,
            lightForeground = lightForeground,
            showLabel = config.showLabels,
            polarizSpec = polarizSpec,
        )
    }
}

@Composable
private fun DraggableHomeFolderCell(
    folder: HomeFolder,
    folderApps: List<InstalledApp>,
    config: LauncherConfig,
    iconSize: Dp,
    lightForeground: Boolean,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    isPickedUp: Boolean,
    isDropTarget: Boolean,
    onOpen: () -> Unit,
    onLongPressOnly: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "home_folder_press",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                alpha = if (isPickedUp) 0f else 1f
                scaleX = pressScale
                scaleY = pressScale
            }
            .pointerInput(folder.id) {
                val slop = viewConfiguration.touchSlop
                val longPressMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    pressed = true
                    var movedBeforeLongPress = false
                    var releasedEarly = false

                    val timedOut = withTimeoutOrNull(longPressMs) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                releasedEarly = true
                                break
                            }
                            if ((change.position - downPos).getDistance() > slop) {
                                movedBeforeLongPress = true
                                break
                            }
                        }
                    }

                    if (releasedEarly && timedOut != null) {
                        pressed = false
                        onOpen()
                        return@awaitEachGesture
                    }

                    if (movedBeforeLongPress) {
                        pressed = false
                        return@awaitEachGesture
                    }

                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    var dragStarted = false
                    var lastLocalPos = downPos

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            lastLocalPos = change.position
                            if (!change.pressed) {
                                pressed = false
                                if (dragStarted) {
                                    dragStarted = false
                                    change.consume()
                                    onEndDrag()
                                } else {
                                    onLongPressOnly()
                                }
                                break
                            }
                            val dist = (change.position - downPos).getDistance()
                            val currentCoords = coords
                            if (!dragStarted && dist > slop * 0.55f && currentCoords != null && currentCoords.isAttached) {
                                dragStarted = true
                                pressed = false
                                change.consume()
                                onStartDrag(currentCoords.localToRoot(change.position))
                            } else if (dragStarted && currentCoords != null && currentCoords.isAttached) {
                                change.consume()
                                onUpdateDrag(currentCoords.localToRoot(change.position))
                            }
                        }
                    } finally {
                        pressed = false
                        if (dragStarted) {
                            val currentCoords = coords
                            if (currentCoords != null && currentCoords.isAttached) {
                                onUpdateDrag(currentCoords.localToRoot(lastLocalPos))
                            }
                            onEndDrag()
                        }
                    }
                }
            }
            .testTag("home_folder_${folder.id}"),
        contentAlignment = Alignment.Center,
    ) {
        HomeFolderIcon(
            folder = folder,
            folderApps = folderApps,
            config = config,
            iconSize = iconSize,
            lightForeground = lightForeground,
            showLabel = config.showLabels,
            polarizIconMap = polarizIconMap,
            isDropTarget = isDropTarget,
        )
    }
}

