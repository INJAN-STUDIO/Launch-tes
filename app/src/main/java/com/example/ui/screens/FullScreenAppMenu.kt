package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstalledApp
import com.example.ui.LauncherUiState
import com.example.ui.components.ThemedAppIcon
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import com.example.ui.theme.PolarizWhite
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun FullScreenAppMenu(
    uiState: LauncherUiState,
    isDraggingOut: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressMenuApp: (InstalledApp) -> Unit,
    onStartDragFromMenu: (InstalledApp, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    onOpenSettings: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val dismissOffsetY = remember { Animatable(0f) }

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A1D36).copy(alpha = 0.78f),
            Color(0xFF102847).copy(alpha = 0.84f),
        ),
    )
    val menuIconSize = (uiState.config.iconSizeDp + 4f).coerceIn(56f, 66f).dp
    val cols = uiState.config.gridColumns.coerceIn(4, 5)

    // Keep composed while dragging out so the active pointerInput gesture never cancels!
    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = if (isDraggingOut) 0f else 1f
                translationY = if (isDraggingOut) 0f else dismissOffsetY.value.coerceAtLeast(0f)
            }
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 16.dp)
            .testTag("polariz_app_menu_panel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        // Swipe-down handle at the very top edge to dismiss smoothly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (dismissOffsetY.value + dragAmount).coerceAtLeast(0f)
                            scope.launch { dismissOffsetY.snapTo(next) }
                        },
                        onDragEnd = {
                            if (dismissOffsetY.value > 110f) {
                                focusManager.clearFocus()
                                onDismiss()
                            } else {
                                scope.launch {
                                    dismissOffsetY.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { dismissOffsetY.animateTo(0f) }
                        },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        focusManager.clearFocus()
                        onDismiss()
                    },
                )
                .testTag("drawer_close_button"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.54f)),
            )
        }

        // Top search bar + compact settings gear button (no bottom dock!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_search_hint),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 15.sp,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(PolarizCyan),
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = PolarizWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input"),
                    )
                }
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("drawer_clear_search"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    onOpenSettings("themes")
                },
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                    .testTag("menu_shortcut_settings"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.home_customize),
                    tint = PolarizWhite,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Full-screen app grid with an inline scrolling Recent apps dock at the top
        val recentApps = uiState.recentApps
        val apps = uiState.filteredDrawerApps
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Apps,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.drawer_empty_search, uiState.searchQuery),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(cols),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
                userScrollEnabled = !isDraggingOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (uiState.searchQuery.isBlank() && recentApps.isNotEmpty()) {
                    item(
                        key = "recent_apps_dock",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF6B9DD6).copy(alpha = 0.28f),
                                            Color(0xFF1E3F6B).copy(alpha = 0.42f),
                                        ),
                                    ),
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.46f),
                                            Color.White.copy(alpha = 0.14f),
                                        ),
                                    ),
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("drawer_recent_dock"),
                        ) {
                            Text(
                                text = stringResource(R.string.drawer_recent_title).uppercase(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 9.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PolarizCyan.copy(alpha = 0.88f),
                                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp),
                            )
                            val recentIconSize = (uiState.config.iconSizeDp - 12f).coerceIn(38f, 44f).dp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(4) { index ->
                                    val recentApp = recentApps.getOrNull(index)
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (recentApp != null) {
                                            androidx.compose.runtime.key(recentApp.uniqueKey) {
                                                DraggableMenuAppTile(
                                                    app = recentApp,
                                                    uiState = uiState,
                                                    iconSize = recentIconSize,
                                                    showLabel = false,
                                                    tileVerticalPadding = 0.dp,
                                                    onLaunch = {
                                                        focusManager.clearFocus()
                                                        onLaunchApp(recentApp)
                                                    },
                                                    onLongPressOnly = {
                                                        focusManager.clearFocus()
                                                        onLongPressMenuApp(recentApp)
                                                    },
                                                    onStartDrag = { rootPos ->
                                                        focusManager.clearFocus()
                                                        onStartDragFromMenu(recentApp, rootPos)
                                                    },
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
                }

                items(apps, key = { it.uniqueKey }) { app ->
                    DraggableMenuAppTile(
                        app = app,
                        uiState = uiState,
                        iconSize = menuIconSize,
                        onLaunch = {
                            focusManager.clearFocus()
                            onLaunchApp(app)
                        },
                        onLongPressOnly = {
                            focusManager.clearFocus()
                            onLongPressMenuApp(app)
                        },
                        onStartDrag = { rootPos ->
                            focusManager.clearFocus()
                            onStartDragFromMenu(app, rootPos)
                        },
                        onUpdateDrag = onUpdateDrag,
                        onEndDrag = onEndDrag,
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableMenuAppTile(
    app: InstalledApp,
    uiState: LauncherUiState,
    iconSize: androidx.compose.ui.unit.Dp,
    onLaunch: () -> Unit,
    onLongPressOnly: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    showLabel: Boolean = uiState.config.showLabels,
    tileVerticalPadding: androidx.compose.ui.unit.Dp = 4.dp,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "menu_tile_press",
    )

    Box(
        modifier = Modifier
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(app.uniqueKey) {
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

                    // Long-press fired!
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
            .heightIn(min = 48.dp)
            .padding(vertical = tileVerticalPadding)
            .testTag("drawer_app_${app.packageName}"),
        contentAlignment = Alignment.Center,
    ) {
        ThemedAppIcon(
            app = app,
            config = uiState.config,
            iconSize = iconSize,
            lightForeground = true,
            showLabel = showLabel,
            polarizSpec = uiState.polarizIconMap[app.uniqueKey],
        )
    }
}
