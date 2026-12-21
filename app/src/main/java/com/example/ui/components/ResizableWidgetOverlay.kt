package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.PlacedWidget
import com.example.ui.theme.PolarizCyan
import kotlin.math.roundToInt

/**
 * Renders a widget at its persisted free-floating position and size.
 * When [isEditing] is true, adds a crisp Polariz Cyan outline, drag-to-move
 * across the entire page, and 4 generous edge resize handles (left, right,
 * top, bottom) that commit updates on drag release for smooth 60–120fps feel.
 */
@Composable
fun ResizableMovableWidgetBox(
    widget: PlacedWidget,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isEditing: Boolean,
    onTransformCommit: (widthFraction: Float, heightDp: Float, offsetXFraction: Float, offsetYFraction: Float) -> Unit,
    content: @Composable (widthDp: Dp, heightDp: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val minWidthFraction = 0.40f
    val minHeightDp = 64f
    val maxHeightDp = 420f

    var widthFraction by remember(widget.id) { mutableFloatStateOf(widget.widthFraction.coerceIn(minWidthFraction, 1f)) }
    var heightDp by remember(widget.id) { mutableFloatStateOf(widget.heightDp.coerceIn(minHeightDp, maxHeightDp)) }
    var offsetXFraction by remember(widget.id) { mutableFloatStateOf(widget.offsetXFraction.coerceIn(0f, 1f - widthFraction)) }
    var offsetYFraction by remember(widget.id) { mutableFloatStateOf(widget.offsetYFraction.coerceIn(0f, 0.88f)) }

    // Keep synced when external state changes (e.g., reset or persisted reload)
    LaunchedEffect(widget.widthFraction, widget.heightDp, widget.offsetXFraction, widget.offsetYFraction) {
        if (!isEditing) {
            widthFraction = widget.widthFraction.coerceIn(minWidthFraction, 1f)
            heightDp = widget.heightDp.coerceIn(minHeightDp, maxHeightDp)
            offsetXFraction = widget.offsetXFraction.coerceIn(0f, (1f - widthFraction).coerceAtLeast(0f))
            offsetYFraction = widget.offsetYFraction.coerceIn(0f, 0.88f)
        }
    }

    val safeContainerW = containerWidthPx.coerceAtLeast(1f)
    val safeContainerH = containerHeightPx.coerceAtLeast(1f)
    val containerHDp = with(density) { safeContainerH.toDp().value }.coerceAtLeast(minHeightDp)

    val actualWidthPx = (safeContainerW * widthFraction).coerceIn(safeContainerW * minWidthFraction, safeContainerW)
    val clampedHeightDp = heightDp.coerceIn(minHeightDp, minOf(maxHeightDp, containerHDp))
    val actualHeightPx = with(density) { clampedHeightDp.dp.toPx() }
    val widthDp = with(density) { actualWidthPx.toDp() }

    val maxX = (safeContainerW - actualWidthPx).coerceAtLeast(0f)
    val maxY = (safeContainerH - actualHeightPx).coerceAtLeast(0f)
    val xPx = (offsetXFraction * safeContainerW).coerceIn(0f, maxX)
    val yPx = (offsetYFraction * safeContainerH).coerceIn(0f, maxY)

    fun commit() {
        val safeW = widthFraction.coerceIn(minWidthFraction, 1f)
        val safeX = offsetXFraction.coerceIn(0f, (1f - safeW).coerceAtLeast(0f))
        val maxYFrac = ((containerHDp - clampedHeightDp) / containerHDp).coerceIn(0f, 0.88f)
        val safeY = offsetYFraction.coerceIn(0f, maxYFrac)
        onTransformCommit(safeW, clampedHeightDp, safeX, safeY)
    }

    val handleReach = 24.dp // 48.dp touch target centered over the border edge

    Box(
        modifier = Modifier
            .zIndex(if (isEditing) 2f else 0f)
            .offset {
                IntOffset(
                    x = (xPx - if (isEditing) handleReach.toPx() else 0f).roundToInt(),
                    y = (yPx - if (isEditing) handleReach.toPx() else 0f).roundToInt(),
                )
            }
            .width(if (isEditing) widthDp + handleReach * 2 else widthDp)
            .height(if (isEditing) clampedHeightDp.dp + handleReach * 2 else clampedHeightDp.dp),
    ) {
        // Inner widget surface
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(widthDp)
                .height(clampedHeightDp.dp),
        ) {
            content(widthDp, clampedHeightDp.dp)

            if (isEditing) {
                // Full-body drag-to-move interceptor + luminous Polariz Cyan outline
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(PolarizCyan.copy(alpha = 0.08f))
                        .border(2.dp, PolarizCyan, RoundedCornerShape(22.dp))
                        .pointerInput(widget.id, safeContainerW, safeContainerH) {
                            detectDragGestures(
                                onDragEnd = { commit() },
                                onDragCancel = { commit() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val newXPx = (offsetXFraction * safeContainerW + dragAmount.x)
                                        .coerceIn(0f, (safeContainerW - safeContainerW * widthFraction).coerceAtLeast(0f))
                                    val curHPx = with(density) { heightDp.dp.toPx() }
                                    val newYPx = (offsetYFraction * safeContainerH + dragAmount.y)
                                        .coerceIn(0f, (safeContainerH - curHPx).coerceAtLeast(0f))
                                    offsetXFraction = newXPx / safeContainerW
                                    offsetYFraction = newYPx / safeContainerH
                                },
                            )
                        }
                        .testTag("widget_move_overlay_${widget.id}"),
                )
            }
        }

        if (isEditing) {
            // Left resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(48.dp)
                    .pointerInput(widget.id, safeContainerW) {
                        detectDragGestures(
                            onDragEnd = { commit() },
                            onDragCancel = { commit() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxFrac = dragAmount.x / safeContainerW
                                val rightEdge = (offsetXFraction + widthFraction).coerceAtMost(1f)
                                val nextLeft = (offsetXFraction + dxFrac)
                                    .coerceIn(0f, (rightEdge - minWidthFraction).coerceAtLeast(0f))
                                offsetXFraction = nextLeft
                                widthFraction = (rightEdge - nextLeft).coerceIn(minWidthFraction, 1f)
                            },
                        )
                    }
                    .testTag("widget_resize_left_${widget.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 10.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .border(1.5.dp, Color(0xFF0A1D36), CircleShape),
                )
            }

            // Right resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .pointerInput(widget.id, safeContainerW) {
                        detectDragGestures(
                            onDragEnd = { commit() },
                            onDragCancel = { commit() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxFrac = dragAmount.x / safeContainerW
                                val maxW = (1f - offsetXFraction).coerceAtLeast(minWidthFraction)
                                widthFraction = (widthFraction + dxFrac).coerceIn(minWidthFraction, maxW)
                            },
                        )
                    }
                    .testTag("widget_resize_right_${widget.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 10.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .border(1.5.dp, Color(0xFF0A1D36), CircleShape),
                )
            }

            // Top resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(48.dp)
                    .pointerInput(widget.id, safeContainerH) {
                        detectDragGestures(
                            onDragEnd = { commit() },
                            onDragCancel = { commit() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dDp = with(density) { dragAmount.y.toDp().value }
                                val bottomDp = ((offsetYFraction * containerHDp) + heightDp).coerceAtMost(containerHDp)
                                val nextTopDp = (offsetYFraction * containerHDp + dDp)
                                    .coerceIn(0f, (bottomDp - minHeightDp).coerceAtLeast(0f))
                                offsetYFraction = (nextTopDp / containerHDp).coerceIn(0f, 0.88f)
                                heightDp = (bottomDp - nextTopDp).coerceIn(minHeightDp, maxHeightDp)
                            },
                        )
                    }
                    .testTag("widget_resize_top_${widget.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 10.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .border(1.5.dp, Color(0xFF0A1D36), CircleShape),
                )
            }

            // Bottom resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(48.dp)
                    .pointerInput(widget.id, safeContainerH) {
                        detectDragGestures(
                            onDragEnd = { commit() },
                            onDragCancel = { commit() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dDp = with(density) { dragAmount.y.toDp().value }
                                val topDp = offsetYFraction * containerHDp
                                val maxAllowedH = minOf(maxHeightDp, (containerHDp - topDp).coerceAtLeast(minHeightDp))
                                heightDp = (heightDp + dDp).coerceIn(minHeightDp, maxAllowedH)
                            },
                        )
                    }
                    .testTag("widget_resize_bottom_${widget.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 10.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .border(1.5.dp, Color(0xFF0A1D36), CircleShape),
                )
            }
        }
    }
}
