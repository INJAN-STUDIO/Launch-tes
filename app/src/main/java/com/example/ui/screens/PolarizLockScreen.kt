package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherConfig
import com.example.data.parseHexColor
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.rememberCurrentClock
import com.example.ui.components.wallpaperUsesLightForeground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun PolarizLockScreen(
    config: LauncherConfig,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lightFg = remember(config) { wallpaperUsesLightForeground(config) }
    val fg = if (lightFg) Color(0xFFF5F9FF) else Color(0xFF132238)
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }
    val (hour, minute, _) = rememberCurrentClock()
    val fullDate = remember(hour, minute) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    }

    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }

    // Gentle floating chevron breathe animation
    val infiniteTransition = rememberInfiniteTransition(label = "lock_chevron")
    val chevronOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chevron_float",
    )

    val unlockProgress = (abs(dragOffsetY.value).coerceAtMost(280f) / 280f)

    LaunchedEffect(Unit) {
        dragOffsetY.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        val next = (dragOffsetY.value + dragAmount).coerceAtMost(0f)
                        scope.launch {
                            dragOffsetY.snapTo(next)
                        }
                    },
                    onDragEnd = {
                        if (dragOffsetY.value < -150f) {
                            onUnlock()
                        } else {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    },
                )
            }
            .graphicsLayer {
                translationY = dragOffsetY.value * 0.55f
                alpha = 1f - (unlockProgress * 0.72f)
                val scale = 1f - (unlockProgress * 0.04f)
                scaleX = scale
                scaleY = scale
            }
            .testTag("polariz_lock_screen"),
    ) {
        WallpaperBackdrop(
            config = config,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle vertical vignette for crisp clock contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A182D).copy(alpha = if (lightFg) 0.24f else 0.04f),
                            Color.Transparent,
                            Color(0xFF0A182D).copy(alpha = if (lightFg) 0.34f else 0.08f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            // Frosted Polariz Glass oversized lock clock card
            val cardShape = RoundedCornerShape(30.dp)
            Column(
                modifier = Modifier
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            colors = if (lightFg) {
                                listOf(
                                    Color(0xFF6B9DD6).copy(alpha = 0.40f),
                                    Color(0xFF284D7D).copy(alpha = 0.52f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.74f),
                                    Color(0xFFDCEAF8).copy(alpha = 0.62f),
                                )
                            },
                        ),
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            colors = if (lightFg) {
                                listOf(
                                    Color(0xFFEAF5FF).copy(alpha = 0.72f),
                                    Color(0xFF8CC4F0).copy(alpha = 0.24f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.90f),
                                    Color(0xFF7CA4CC).copy(alpha = 0.32f),
                                )
                            },
                        ),
                        shape = cardShape,
                    )
                    .padding(horizontal = 36.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = fullDate.uppercase(Locale.getDefault()),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium,
                    color = accent,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$hour:$minute",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    letterSpacing = (-3).sp,
                    fontWeight = FontWeight.Medium,
                    color = fg,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Frosted swipe-up-to-unlock cue (also tappable for accessibility)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onUnlock,
                    )
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .testTag("lock_screen_unlock_trigger"),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer { translationY = chevronOffset }
                        .clip(CircleShape)
                        .background(
                            (if (lightFg) Color.White else Color.Black).copy(alpha = 0.16f),
                        )
                        .border(
                            1.dp,
                            (if (lightFg) Color.White else Color.Black).copy(alpha = 0.42f),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (unlockProgress > 0.35f) Icons.Rounded.LockOpen else Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Swipe up to unlock",
                        tint = fg,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Text(
                    text = "Swipe up to unlock",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = fg.copy(alpha = 0.88f),
                    modifier = Modifier.alpha(1f - unlockProgress),
                )

                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.55f)),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
