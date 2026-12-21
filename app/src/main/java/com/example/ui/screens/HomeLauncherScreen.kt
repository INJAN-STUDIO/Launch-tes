package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DockStyle
import com.example.data.InstalledApp
import com.example.data.parseHexColor
import com.example.ui.LauncherUiState
import com.example.ui.components.PolarizCustomIconBadge
import com.example.ui.components.PolarizGlyphSpec
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.ThemedClockWidget
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.wallpaperUsesLightForeground
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import com.example.ui.theme.PolarizWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeLauncherScreen(
    uiState: LauncherUiState,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    onLockScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val lightFg = remember(config) { wallpaperUsesLightForeground(config) }
    val accent = remember(config.accentHex) { parseHexColor(config.accentHex) }

    var showAppMenu by remember { mutableStateOf(false) }
    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }
    var homeDragAccumulated by remember { mutableFloatStateOf(0f) }

    // Fluid spring transitions for background depth when App Menu opens
    val blurRadius by animateDpAsState(
        targetValue = if (showAppMenu) 20.dp else 0.dp,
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
        animationSpec = tween(durationMillis = 220),
        label = "home_content_alpha",
    )
    val homeContentScale by animateFloatAsState(
        targetValue = if (showAppMenu) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "home_content_scale",
    )

    BackHandler(enabled = showAppMenu) {
        showAppMenu = false
        onSearchQueryChange("")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(showAppMenu) {
                if (!showAppMenu) {
                    detectVerticalDragGestures(
                        onDragStart = { homeDragAccumulated = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            homeDragAccumulated += dragAmount
                            if (homeDragAccumulated < -56f) {
                                homeDragAccumulated = 0f
                                showAppMenu = true
                            }
                        },
                        onDragEnd = { homeDragAccumulated = 0f },
                    )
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

        // Subtle atmospheric dimming only while App Menu is open
        AnimatedVisibility(
            visible = showAppMenu,
            enter = fadeIn(animationSpec = tween(240)),
            exit = fadeOut(animationSpec = tween(200)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A172B).copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        showAppMenu = false
                        onSearchQueryChange("")
                    },
            )
        }

        // Ultra-clean minimal Home: frosted clock card + pure apps-only floating dock
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = homeContentAlpha
                    scaleX = homeContentScale
                    scaleY = homeContentScale
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            ThemedClockWidget(
                config = config,
                lightForeground = lightFg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_clock_widget"),
            )

            Spacer(modifier = Modifier.weight(1f))

            // Whisper-quiet pull-up cue above dock (also tappable for accessibility)
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .width(96.dp)
                    .clip(CircleShape)
                    .clickable { showAppMenu = true }
                    .testTag("home_pull_menu_trigger"),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            (if (lightFg) Color.White else Color(0xFF15253B)).copy(alpha = 0.48f),
                        ),
                )
            }

            // Pure apps-only Polariz Glass floating dock (no settings button bloat!)
            val dockShape = when (config.dockStyle) {
                DockStyle.FLOATING_PILL -> RoundedCornerShape(30.dp)
                DockStyle.FROSTED_BAR -> RoundedCornerShape(22.dp)
                DockStyle.MINIMAL -> RoundedCornerShape(18.dp)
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

            if (uiState.dockApps.isNotEmpty()) {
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
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("home_floating_dock"),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    uiState.dockApps.forEachIndexed { index, app ->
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

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { actionApp = app },
                                )
                                .padding(vertical = 4.dp)
                                .testTag("dock_app_${app.packageName}"),
                        ) {
                            ThemedAppIcon(
                                app = app,
                                config = config,
                                iconSize = config.iconSizeDp.coerceIn(50f, 60f).dp,
                                lightForeground = lightFg,
                                showLabel = false,
                                polarizSpec = uiState.polarizIconMap[app.uniqueKey],
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index < 2) accent.copy(alpha = 0.92f)
                                        else Color.White.copy(alpha = 0.0f),
                                    ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Fluid Swipe-Up Polariz Glass Icon-Grid App Menu Overlay
        AnimatedVisibility(
            visible = showAppMenu,
            enter = slideInVertically(
                initialOffsetY = { (it * 0.45f).toInt() },
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(animationSpec = tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { (it * 0.45f).toInt() },
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
            ) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(180),
            ) + fadeOut(animationSpec = tween(180)),
        ) {
            PolarizAppMenuOverlay(
                uiState = uiState,
                onSearchQueryChange = onSearchQueryChange,
                onLaunchApp = { app ->
                    showAppMenu = false
                    onSearchQueryChange("")
                    onLaunchApp(app)
                },
                onLongPressApp = { app -> actionApp = app },
                onOpenSettings = { tab ->
                    showAppMenu = false
                    onSearchQueryChange("")
                    onOpenSettings(tab)
                },
                onLockScreen = {
                    showAppMenu = false
                    onSearchQueryChange("")
                    onLockScreen()
                },
                onDismiss = {
                    showAppMenu = false
                    onSearchQueryChange("")
                },
            )
        }
    }

    // Long-press quick actions sheet (Open, Pin/Unpin to Dock, App Info)
    val selected = actionApp
    if (selected != null) {
        val isPinned = uiState.dockApps.any { it.packageName == selected.packageName }
        ModalBottomSheet(
            onDismissRequest = { actionApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ThemedAppIcon(
                        app = selected,
                        config = config,
                        iconSize = 52.dp,
                        lightForeground = true,
                        showLabel = false,
                        polarizSpec = uiState.polarizIconMap[selected.uniqueKey],
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected.label,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = selected.packageName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Open app") },
                    leadingContent = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            actionApp = null
                            showAppMenu = false
                            onLaunchApp(selected)
                        }
                        .testTag("app_action_open"),
                )
                ListItem(
                    headlineContent = {
                        Text(
                            if (isPinned) stringResource(R.string.action_unpin) + " from Dock"
                            else stringResource(R.string.action_pin) + " to Dock",
                        )
                    },
                    leadingContent = {
                        Icon(
                            if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onTogglePin(selected)
                            actionApp = null
                        }
                        .testTag("app_action_pin"),
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_app_info)) },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            actionApp = null
                            onOpenAppInfo(selected.packageName)
                        }
                        .testTag("app_action_info"),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PolarizAppMenuOverlay(
    uiState: LauncherUiState,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenSettings: (String) -> Unit,
    onLockScreen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dismissOffsetY = remember { Animatable(0f) }
    val panelShape = RoundedCornerShape(30.dp)
    val panelBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF5E90C8).copy(alpha = 0.62f),
            Color(0xFF284D7E).copy(alpha = 0.74f),
        ),
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFEAF5FF).copy(alpha = 0.78f),
            Color(0xFF8CC4F0).copy(alpha = 0.30f),
        ),
    )
    val menuIconSize = (uiState.config.iconSizeDp + 4f).coerceIn(56f, 66f).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 380.dp, max = 680.dp)
                .graphicsLayer {
                    translationY = dismissOffsetY.value.coerceAtLeast(0f)
                }
                .clip(panelShape)
                .background(panelBrush)
                .border(1.2.dp, rimBrush, panelShape)
                .padding(top = 8.dp, bottom = 14.dp, start = 16.dp, end = 16.dp)
                .testTag("polariz_app_menu_panel"),
        ) {
            // Interactive drag-down handle to dismiss smoothly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                val next = (dismissOffsetY.value + dragAmount).coerceAtLeast(0f)
                                scope.launch { dismissOffsetY.snapTo(next) }
                            },
                            onDragEnd = {
                                if (dismissOffsetY.value > 110f) {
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
                        onClick = onDismiss,
                    )
                    .testTag("drawer_close_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.64f)),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Pill search input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(20.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_search_hint),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 15.sp,
                            color = Color.White.copy(alpha = 0.72f),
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

            Spacer(modifier = Modifier.height(18.dp))

            // Clean airy icon-only 4-column grid (no text names underneath for a tidy look)
            val apps = uiState.filteredDrawerApps
            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.drawer_empty_search, uiState.searchQuery),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(uiState.config.gridColumns.coerceIn(4, 5)),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(bottom = 14.dp, top = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    items(apps, key = { it.uniqueKey }) { app ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed) 0.86f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "menu_icon_press",
                        )

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                                .padding(vertical = 4.dp)
                                .testTag("drawer_app_${app.packageName}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemedAppIcon(
                                app = app,
                                config = uiState.config,
                                iconSize = menuIconSize,
                                lightForeground = true,
                                showLabel = uiState.config.showLabels,
                                polarizSpec = uiState.polarizIconMap[app.uniqueKey],
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact tidy icon-only Polariz controls strip inside the App Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PolarizQuickIconButton(
                    spec = PolarizGlyphSpec(Icons.Outlined.Palette, Color(0xFF56B8FF), Color(0xFF2174E0)),
                    contentDescription = "Themes",
                    onClick = { onOpenSettings("themes") },
                    testTag = "menu_shortcut_themes",
                )
                PolarizQuickIconButton(
                    spec = PolarizGlyphSpec(Icons.Outlined.Tune, Color(0xFF8C66FF), Color(0xFF4F34CC)),
                    contentDescription = "Appearance",
                    onClick = { onOpenSettings("studio") },
                    testTag = "menu_shortcut_studio",
                )
                PolarizQuickIconButton(
                    spec = PolarizGlyphSpec(Icons.Outlined.Settings, Color(0xFF8DB7DE), Color(0xFF5A84B5)),
                    contentDescription = "Polariz Settings",
                    onClick = { onOpenSettings("system") },
                    testTag = "menu_shortcut_system",
                )
                PolarizQuickIconButton(
                    spec = PolarizGlyphSpec(Icons.Outlined.Lock, Color(0xFF39C7A6), Color(0xFF14858A)),
                    contentDescription = "Lock Screen",
                    onClick = onLockScreen,
                    testTag = "menu_shortcut_lock",
                )
            }
        }
    }
}

@Composable
private fun PolarizQuickIconButton(
    spec: PolarizGlyphSpec,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_icon_scale",
    )

    Box(
        modifier = Modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        PolarizCustomIconBadge(
            spec = spec,
            shape = RoundedCornerShape(14.dp),
            iconSize = 46.dp,
            contentDescription = contentDescription,
        )
    }
}
