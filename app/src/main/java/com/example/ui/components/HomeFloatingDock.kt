package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DockStyle
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.ui.theme.PolarizCyan
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun HomeFloatingDock(
    dockApps: List<InstalledApp>,
    config: LauncherConfig,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    lightFg: Boolean,
    isDraggingAny: Boolean,
    draggingDockKey: String?,
    hoverDockIndex: Int?,
    onDockBoundsChanged: (Rect) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onStartDragFromDock: (InstalledApp, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (dockApps.isEmpty() && !isDraggingAny) return

    val dockShape = when (config.dockStyle) {
        DockStyle.FLOATING_PILL -> RoundedCornerShape(24.dp)
        DockStyle.FROSTED_BAR -> RoundedCornerShape(18.dp)
        DockStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val dockBgBrush = when (config.dockStyle) {
        DockStyle.MINIMAL -> if (isDraggingAny) {
            SolidColor(Color.White.copy(alpha = 0.08f))
        } else {
            SolidColor(Color.Transparent)
        }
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
    val dockRimBrush = when {
        hoverDockIndex != null -> SolidColor(PolarizCyan.copy(alpha = 0.85f))
        config.dockStyle == DockStyle.MINIMAL -> SolidColor(Color.Transparent)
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

    val dockIconSize = (config.iconSizeDp - 4f).coerceIn(46f, 54f).dp
    val showBorder = config.dockStyle != DockStyle.MINIMAL || hoverDockIndex != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp)
            .onGloballyPositioned { onDockBoundsChanged(it.boundsInRoot()) }
            .clip(dockShape)
            .background(dockBgBrush)
            .then(
                if (showBorder) {
                    Modifier.border(if (hoverDockIndex != null) 1.5.dp else 1.2.dp, dockRimBrush, dockShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("home_floating_dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dockApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (hoverDockIndex != null) PolarizCyan.copy(alpha = 0.25f)
                        else Color.White.copy(alpha = 0.08f),
                    ),
            )
        } else {
            dockApps.forEachIndexed { index, app ->
                val isSlotHovered = hoverDockIndex == index
                val isPickedUp = draggingDockKey == app.uniqueKey

                androidx.compose.runtime.key(app.uniqueKey) {
                    DraggableDockAppItem(
                        app = app,
                        config = config,
                        iconSize = dockIconSize,
                        lightFg = lightFg,
                        polarizSpec = polarizIconMap[app.uniqueKey],
                        isPickedUp = isPickedUp,
                        isSlotHovered = isSlotHovered,
                        onLaunch = { onLaunchApp(app) },
                        onLongPressOnly = { onLongPressApp(app) },
                        onStartDrag = { rootPos -> onStartDragFromDock(app, rootPos) },
                        onUpdateDrag = onUpdateDrag,
                        onEndDrag = onEndDrag,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableDockAppItem(
    app: InstalledApp,
    config: LauncherConfig,
    iconSize: Dp,
    lightFg: Boolean,
    polarizSpec: PolarizGlyphSpec?,
    isPickedUp: Boolean,
    isSlotHovered: Boolean,
    onLaunch: () -> Unit,
    onLongPressOnly: () -> Unit,
    onStartDrag: (Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    modifier: Modifier = Modifier,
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
        label = "dock_press_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 58.dp)
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (isPickedUp) 0.18f else 1f
            }
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isSlotHovered) {
                    Modifier
                        .background(PolarizCyan.copy(alpha = 0.24f))
                        .border(1.2.dp, PolarizCyan, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            )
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
                            if (!dragStarted && dist > slop * 0.5f && currentCoords != null && currentCoords.isAttached) {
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
            .testTag("dock_app_${app.packageName}"),
    ) {
        ThemedAppIcon(
            app = app,
            config = config,
            iconSize = iconSize,
            lightForeground = lightFg,
            showLabel = false,
            polarizSpec = polarizSpec,
        )
    }
}
