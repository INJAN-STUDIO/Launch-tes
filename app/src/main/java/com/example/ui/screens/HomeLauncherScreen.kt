package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DockStyle
import com.example.data.InstalledApp
import com.example.data.ThemeCatalog
import com.example.data.parseHexColor
import com.example.ui.LauncherUiState
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.ThemedClockWidget
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.wallpaperUsesLightForeground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeLauncherScreen(
    uiState: LauncherUiState,
    bottomBarPadding: PaddingValues,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val lightFg = remember(config) { wallpaperUsesLightForeground(config) }
    val fg = if (lightFg) Color(0xFFF6F3EE) else Color(0xFF15171A)
    val accent = parseHexColor(config.accentHex)
    val activePreset = remember(config.activeThemeId) { ThemeCatalog.presetById(config.activeThemeId) }

    var showDrawer by remember { mutableStateOf(false) }
    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        WallpaperBackdrop(config = config, modifier = Modifier.fillMaxSize())

        // Soft bottom legibility scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            (if (lightFg) Color.Black else Color.White).copy(alpha = 0.22f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = bottomBarPadding.calculateBottomPadding())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top bar: active theme badge + quick studio trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val chipBg = if (lightFg) Color.Black.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.6f)
                val chipBorder = if (lightFg) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.1f)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chipBg)
                        .border(1.dp, chipBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = activePreset.name.uppercase(Locale.getDefault()),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                        color = fg,
                    )
                }

                Surface(
                    onClick = onOpenStudio,
                    shape = CircleShape,
                    color = chipBg,
                    modifier = Modifier
                        .testTag("home_studio_button")
                        .border(1.dp, chipBorder, CircleShape),
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.home_customize),
                            tint = fg,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_customize),
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Hero live clock widget
            ThemedClockWidget(
                config = config,
                lightForeground = lightFg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_clock_widget"),
            )

            Spacer(modifier = Modifier.weight(1f))

            // Home apps grid (real installed apps queried via targeted <queries>)
            if (uiState.isLoadingApps) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                }
            } else if (uiState.gridApps.isNotEmpty()) {
                val rows = uiState.gridApps.chunked(config.gridColumns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowApps.forEach { app ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { actionApp = app },
                                        )
                                        .padding(vertical = 6.dp, horizontal = 2.dp)
                                        .testTag("home_app_${app.packageName}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ThemedAppIcon(
                                        app = app,
                                        config = config,
                                        iconSize = config.iconSizeDp.dp,
                                        lightForeground = lightFg,
                                        showLabel = config.showLabels,
                                    )
                                }
                            }
                            repeat(config.gridColumns - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (lightFg) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = accent,
                        )
                        Text(
                            text = "No external launchable apps reported on this device profile yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Search / App drawer pill trigger
            val searchBg = if (lightFg) Color.Black.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.72f)
            val searchBorder = if (lightFg) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f)
            Surface(
                onClick = { showDrawer = true },
                shape = CircleShape,
                color = searchBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .border(1.dp, searchBorder, CircleShape)
                    .testTag("home_search_drawer_pill"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.home_search_hint),
                            tint = fg.copy(alpha = 0.78f),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = fg.copy(alpha = 0.72f),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_all_apps),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = accent,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.drawer_title),
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom launcher dock
            val dockBg = when (config.dockStyle) {
                DockStyle.FLOATING_PILL -> if (lightFg) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                DockStyle.FROSTED_BAR -> if (lightFg) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.78f)
                DockStyle.MINIMAL -> Color.Transparent
            }
            val dockShape = when (config.dockStyle) {
                DockStyle.FLOATING_PILL -> RoundedCornerShape(30.dp)
                DockStyle.FROSTED_BAR -> RoundedCornerShape(22.dp)
                DockStyle.MINIMAL -> RoundedCornerShape(16.dp)
            }
            val dockBorder = when (config.dockStyle) {
                DockStyle.MINIMAL -> Color.Transparent
                else -> if (lightFg) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f)
            }

            if (uiState.dockApps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(dockShape)
                        .background(dockBg)
                        .then(
                            if (dockBorder != Color.Transparent) {
                                Modifier.border(1.dp, dockBorder, dockShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    uiState.dockApps.forEach { app ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { actionApp = app },
                                )
                                .padding(4.dp)
                                .testTag("dock_app_${app.packageName}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemedAppIcon(
                                app = app,
                                config = config,
                                iconSize = (config.iconSizeDp - 2f).coerceAtLeast(44f).dp,
                                lightForeground = lightFg,
                                showLabel = false,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Full searchable App Drawer modal sheet
    if (showDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showDrawer = false
                onSearchQueryChange("")
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp, max = 660.dp)
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.drawer_title),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.drawer_apps_count, uiState.installedApps.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            showDrawer = false
                            onSearchQueryChange("")
                        },
                        modifier = Modifier.testTag("drawer_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.home_search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = uiState.searchQuery.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("drawer_clear_search"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_search_input"),
                )

                Spacer(modifier = Modifier.height(16.dp))

                val drawerApps = uiState.filteredDrawerApps
                if (drawerApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.drawer_empty_search, uiState.searchQuery),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    val drawerLightFg = config.isDark
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(drawerApps, key = { it.uniqueKey }) { app ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = {
                                            showDrawer = false
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { actionApp = app },
                                    )
                                    .padding(vertical = 6.dp, horizontal = 2.dp)
                                    .testTag("drawer_app_${app.packageName}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ThemedAppIcon(
                                    app = app,
                                    config = config,
                                    iconSize = 50.dp,
                                    lightForeground = drawerLightFg,
                                    showLabel = false,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Long-press quick actions sheet (Pin/Unpin, Open, App Info)
    val selected = actionApp
    if (selected != null) {
        val isPinned = uiState.homeApps.any { it.packageName == selected.packageName }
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
                        iconSize = 48.dp,
                        lightForeground = config.isDark,
                        showLabel = false,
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
                    leadingContent = {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            actionApp = null
                            onLaunchApp(selected)
                        }
                        .testTag("app_action_open"),
                )
                ListItem(
                    headlineContent = {
                        Text(
                            if (isPinned) stringResource(R.string.action_unpin) + " from Home"
                            else stringResource(R.string.action_pin) + " to Home",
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
                    leadingContent = {
                        Icon(Icons.Outlined.Info, contentDescription = null)
                    },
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
