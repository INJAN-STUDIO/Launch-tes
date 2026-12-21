package com.example.ui.screens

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import com.example.data.DockStyle
import com.example.data.HomeShortcut
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.parseHexColor
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.components.PolarizGlyphSpec
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.ThemedClockWidget
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.wallpaperUsesLightForeground
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ActiveDrag(
    val app: InstalledApp,
    val sourceShortcut: HomeShortcut?,
    val pointerInRoot: Offset,
    val hoverPage: Int,
    val hoverCol: Int,
    val hoverRow: Int,
    val isOverGrid: Boolean,
    val isOverRemove: Boolean,
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeLauncherScreen(
    uiState: LauncherUiState,
    homePressSignal: Int = 0,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit,
    onShareApp: (InstalledApp) -> Unit,
    onPlaceShortcut: (InstalledApp, Int, Int, Int, HomeShortcut?) -> Unit,
    onAddAppToHome: (InstalledApp, Int) -> Unit,
    onRemoveShortcut: (HomeShortcut, String?) -> Unit,
    onAddHomePage: () -> Int,
    onRemoveHomePage: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val lightFg = remember(config) { wallpaperUsesLightForeground(config) }
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var showAppMenu by remember { mutableStateOf(false) }
    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }
    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var showPageOptionsSheet by remember { mutableStateOf(false) }
    var confirmRemovePageIndex by remember { mutableStateOf<Int?>(null) }

    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    var rootWidthPx by remember { mutableStateOf(0f) }
    var removeZoneRect by remember { mutableStateOf<Rect?>(null) }
    val pageGridBounds = remember { mutableStateMapOf<Int, Rect>() }

    val cols = config.gridColumns.coerceIn(4, 5)
    val maxShortcutPage = config.homeShortcuts.maxOfOrNull { it.page } ?: 0
    val basePageCount = maxOf(config.homePageCount, maxShortcutPage + 1)
        .coerceIn(1, LauncherViewModel.MAX_HOME_PAGES)
    // Expose one trailing drop page only while actively dragging so users can create pages by dragging right
    val pageCount = if (activeDrag != null && basePageCount < LauncherViewModel.MAX_HOME_PAGES) {
        basePageCount + 1
    } else {
        basePageCount
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    fun requestRemovePage(pageIndex: Int) {
        if (pageIndex <= 0 || basePageCount <= 1) return
        val hasApps = config.homeShortcuts.any { it.page == pageIndex }
        if (hasApps) {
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

    val isDraggingFromMenu = activeDrag != null && activeDrag?.sourceShortcut == null

    fun resolveDragTarget(rawRootPos: Offset, current: ActiveDrag): ActiveDrag {
        val page = pagerState.currentPage.coerceIn(0, pageCount - 1)
        val rows = if (page == 0) LauncherViewModel.HOME_PAGE0_ROWS else LauncherViewModel.HOME_EXTRA_ROWS
        val isOverRemove = current.sourceShortcut != null &&
            removeZoneRect?.inflate(24f)?.contains(rawRootPos) == true
        val gridRect = pageGridBounds[page]
        if (gridRect != null && !isOverRemove) {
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
                isOverGrid = true,
                isOverRemove = false,
            )
        }
        return current.copy(
            pointerInRoot = rawRootPos,
            hoverPage = page,
            isOverGrid = false,
            isOverRemove = isOverRemove,
        )
    }

    fun startDrag(app: InstalledApp, sourceShortcut: HomeShortcut?, rootPos: Offset) {
        if (sourceShortcut == null) {
            // Smoothly reveal the Home screen right underneath the finger without
            // clearing searchQuery yet (clearing it mid-drag could recycle the tile).
            showAppMenu = false
        }
        val initial = ActiveDrag(
            app = app,
            sourceShortcut = sourceShortcut,
            pointerInRoot = rootPos,
            hoverPage = pagerState.currentPage,
            hoverCol = 0,
            hoverRow = 0,
            isOverGrid = false,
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
        if (drag.sourceShortcut == null && uiState.searchQuery.isNotEmpty()) {
            onSearchQueryChange("")
        }
        if (drag.isOverRemove && drag.sourceShortcut != null) {
            onRemoveShortcut(drag.sourceShortcut, drag.app.label)
        } else {
            onPlaceShortcut(
                drag.app,
                drag.hoverPage,
                drag.hoverCol,
                drag.hoverRow,
                drag.sourceShortcut,
            )
        }
    }

    // Edge-dwell auto page switching while dragging an app toward left/right edge
    val edgeMarginPx = with(density) { 46.dp.toPx() }
    val dragPointerX = activeDrag?.pointerInRoot?.x
    val isDraggingNow = activeDrag != null
    LaunchedEffect(isDraggingNow, dragPointerX?.let { if (it < edgeMarginPx) -1 else if (rootWidthPx > 0f && it > rootWidthPx - edgeMarginPx) 1 else 0 }) {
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

    // Fluid spring transitions for wallpaper depth when App Menu is open
    val blurRadius by animateDpAsState(
        targetValue = if (showAppMenu) 22.dp else 0.dp,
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
            val wasMenuOrOverlayOpen = showAppMenu || actionApp != null || showPageOptionsSheet || confirmRemovePageIndex != null
            focusManager.clearFocus()
            showAppMenu = false
            actionApp = null
            showPageOptionsSheet = false
            confirmRemovePageIndex = null
            activeDrag = null
            if (uiState.searchQuery.isNotEmpty()) {
                onSearchQueryChange("")
            }
            if (!wasMenuOrOverlayOpen && pagerState.currentPage != 0) {
                pagerState.animateScrollToPage(0)
            }
        }
    }

    BackHandler(enabled = showAppMenu) {
        showAppMenu = false
        onSearchQueryChange("")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootPosition = coords.positionInRoot()
                rootWidthPx = coords.size.width.toFloat()
            }
            .pointerInput(showAppMenu, activeDrag != null) {
                if (showAppMenu || activeDrag != null) return@pointerInput
                val longPressMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPos = down.position
                    val startTime = System.currentTimeMillis()
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        // If held long enough for a drag/long-press, never trigger swipe-up app menu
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
        // Serene full-bleed wallpaper with fluid zoom + soft frost when App Menu opens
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

        // Multi-page Home Screen + Fixed Floating Dock
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = homeContentAlpha }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top-right "Remove from Home" drop zone while dragging an existing Home shortcut
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val showRemovePill = activeDrag?.sourceShortcut != null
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
                userScrollEnabled = activeDrag == null,
                beyondViewportPageCount = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_pager"),
            ) { page ->
                val pageShortcuts = remember(config.homeShortcuts, page) {
                    config.homeShortcuts.filter { it.page == page }
                }
                val rows = if (page == 0) LauncherViewModel.HOME_PAGE0_ROWS else LauncherViewModel.HOME_EXTRA_ROWS

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (page == 0) {
                        ThemedClockWidget(
                            config = config,
                            lightForeground = lightFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp)
                                .testTag("home_clock_widget"),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                pageGridBounds[page] = coords.boundsInRoot()
                            },
                    ) {
                        HomeDropGrid(
                            page = page,
                            cols = cols,
                            rows = rows,
                            shortcuts = pageShortcuts,
                            installedApps = uiState.installedApps,
                            polarizIconMap = uiState.polarizIconMap,
                            config = config,
                            lightForeground = lightFg,
                            accent = accent,
                            activeDrag = activeDrag,
                            onLaunchApp = onLaunchApp,
                            onLongPressOnly = { app -> actionApp = app },
                            onStartDrag = ::startDrag,
                            onUpdateDrag = ::updateDrag,
                            onEndDrag = ::finishDrag,
                        )

                        // Subtle onboarding hint + Remove page action on empty extra pages
                        if (page > 0 && pageShortcuts.isEmpty() && activeDrag == null) {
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
                    }
                }
            }

            // Subtle multi-page dot indicators + tap for App Menu / long-press for Page Options
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { showAppMenu = true },
                        onLongClick = { showPageOptionsSheet = true },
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

            // Pure apps-only Polariz Glass floating dock
            HomeFloatingDock(
                dockApps = uiState.dockApps,
                config = config,
                polarizIconMap = uiState.polarizIconMap,
                lightFg = lightFg,
                accent = accent,
                onLaunchApp = onLaunchApp,
                onLongPressApp = { actionApp = it },
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Full-Screen Keyboard-Safe App Menu (stays composed invisibly while dragging out!)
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
                    startDrag(app = app, sourceShortcut = null, rootPos = rootPos)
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

        // Floating dragged icon preview directly beneath the user's finger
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
                ThemedAppIcon(
                    app = drag.app,
                    config = config,
                    iconSize = iconSize,
                    lightForeground = lightFg,
                    showLabel = false,
                    polarizSpec = uiState.polarizIconMap[drag.app.uniqueKey],
                )
            }
        }
    }

    // Long-press quick actions bottom sheet
    val selected = actionApp
    if (selected != null) {
        val isPinned = uiState.dockApps.any { it.packageName == selected.packageName }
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

    // Long-press page indicator options (Add / Remove Home page)
    if (showPageOptionsSheet) {
        val currentPage = pagerState.currentPage
        ModalBottomSheet(
            onDismissRequest = { showPageOptionsSheet = false },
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
    installedApps: List<InstalledApp>,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    config: LauncherConfig,
    lightForeground: Boolean,
    accent: Color,
    activeDrag: ActiveDrag?,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressOnly: (InstalledApp) -> Unit,
    onStartDrag: (InstalledApp, HomeShortcut, Offset) -> Unit,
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
                    val shortcut = shortcuts.firstOrNull { it.col.coerceIn(0, cols - 1) == col && it.row == row }
                    val app = shortcut?.let { s -> installedApps.firstOrNull { it.uniqueKey == s.uniqueKey } }
                    val isHovered = activeDrag != null &&
                        activeDrag.isOverGrid &&
                        activeDrag.hoverPage == page &&
                        activeDrag.hoverCol == col &&
                        activeDrag.hoverRow == row
                    val isSourceBeingDragged = activeDrag?.sourceShortcut?.uniqueKey != null &&
                        activeDrag.sourceShortcut.uniqueKey == shortcut?.uniqueKey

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
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (shortcut != null && app != null) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFloatingDock(
    dockApps: List<InstalledApp>,
    config: LauncherConfig,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    lightFg: Boolean,
    accent: Color,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
) {
    if (dockApps.isEmpty()) return

    val dockShape = when (config.dockStyle) {
        DockStyle.FLOATING_PILL -> RoundedCornerShape(24.dp)
        DockStyle.FROSTED_BAR -> RoundedCornerShape(18.dp)
        DockStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val dockBgBrush = when (config.dockStyle) {
        DockStyle.MINIMAL -> SolidColor(Color.Transparent)
        DockStyle.FLOATING_PILL -> Brush.verticalGradient(
            colors = if (lightFg) {
                listOf(
                    Color(0xFF6B9DD6).copy(alpha = 0.44f),
                    Color(0xFF2D568A).copy(alpha = 0.56f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color(0xFFDCEAF8).copy(alpha = 0.60f),
                )
            },
        )
        DockStyle.FROSTED_BAR -> Brush.verticalGradient(
            colors = if (lightFg) {
                listOf(
                    Color(0xFF1D3E6B).copy(alpha = 0.72f),
                    Color(0xFF112645).copy(alpha = 0.80f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.86f),
                    Color(0xFFD5E4F3).copy(alpha = 0.78f),
                )
            },
        )
    }
    val dockRimBrush = when (config.dockStyle) {
        DockStyle.MINIMAL -> SolidColor(Color.Transparent)
        else -> Brush.verticalGradient(
            colors = if (lightFg) {
                listOf(
                    Color(0xFFEAF5FF).copy(alpha = 0.72f),
                    Color(0xFF8CC4F0).copy(alpha = 0.30f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFF7CA4CC).copy(alpha = 0.30f),
                )
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(dockShape)
            .background(dockBgBrush)
            .then(
                if (config.dockStyle != DockStyle.MINIMAL) {
                    Modifier.border(1.2.dp, dockRimBrush, dockShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("home_floating_dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dockApps.forEach { app ->
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (pressed) 0.86f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "dock_press_scale",
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                    )
                    .testTag("dock_app_${app.packageName}"),
            ) {
                ThemedAppIcon(
                    app = app,
                    config = config,
                    iconSize = (config.iconSizeDp - 16f).coerceIn(38f, 44f).dp,
                    lightForeground = lightFg,
                    showLabel = false,
                    polarizSpec = polarizIconMap[app.uniqueKey],
                )
            }
        }
    }
}
