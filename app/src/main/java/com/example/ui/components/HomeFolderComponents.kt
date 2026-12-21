package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HomeFolder
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import com.example.ui.theme.PolarizInk
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun HomeFolderIcon(
    folder: HomeFolder,
    folderApps: List<InstalledApp>,
    config: LauncherConfig,
    iconSize: Dp,
    lightForeground: Boolean,
    showLabel: Boolean,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    isDropTarget: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = config.iconShape.toShape()
    val scale by animateFloatAsState(
        targetValue = if (isDropTarget) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "folder_drop_scale",
    )

    val containerBg = if (lightForeground) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF6B9DD6).copy(alpha = 0.48f),
                Color(0xFF284F80).copy(alpha = 0.62f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.74f),
                Color(0xFFD6E6F6).copy(alpha = 0.64f),
            ),
        )
    }
    val rimColor = if (isDropTarget) {
        PolarizCyan
    } else if (lightForeground) {
        Color.White.copy(alpha = 0.56f)
    } else {
        Color(0xFF4A73AB).copy(alpha = 0.38f)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(containerBg)
                .border(
                    width = if (isDropTarget) 2.dp else 1.dp,
                    color = rimColor,
                    shape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(iconSize * 0.12f),
                contentAlignment = Alignment.Center,
            ) {
                val previewApps = folderApps.take(4)
                if (previewApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = folder.name,
                        tint = if (lightForeground) Color.White.copy(alpha = 0.85f) else Color(0xFF15253B),
                        modifier = Modifier.size(iconSize * 0.46f),
                    )
                } else {
                    val miniSize = iconSize * 0.34f
                    val gap = iconSize * 0.06f
                    Column(
                        verticalArrangement = Arrangement.spacedBy(gap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            MiniFolderAppSlot(
                                app = previewApps.getOrNull(0),
                                config = config,
                                size = miniSize,
                                lightForeground = lightForeground,
                                polarizIconMap = polarizIconMap,
                            )
                            MiniFolderAppSlot(
                                app = previewApps.getOrNull(1),
                                config = config,
                                size = miniSize,
                                lightForeground = lightForeground,
                                polarizIconMap = polarizIconMap,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            MiniFolderAppSlot(
                                app = previewApps.getOrNull(2),
                                config = config,
                                size = miniSize,
                                lightForeground = lightForeground,
                                polarizIconMap = polarizIconMap,
                            )
                            MiniFolderAppSlot(
                                app = previewApps.getOrNull(3),
                                config = config,
                                size = miniSize,
                                lightForeground = lightForeground,
                                polarizIconMap = polarizIconMap,
                            )
                        }
                    }
                }
            }

            PolarizIconGlossOverlay(
                shape = shape,
                intensity = 0.86f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = folder.name,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (lightForeground) Color(0xFFF5F2EC) else Color(0xFF16181D),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MiniFolderAppSlot(
    app: InstalledApp?,
    config: LauncherConfig,
    size: Dp,
    lightForeground: Boolean,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
) {
    if (app != null) {
        ThemedAppIcon(
            app = app,
            config = config,
            iconSize = size,
            lightForeground = lightForeground,
            showLabel = false,
            polarizSpec = polarizIconMap[app.uniqueKey],
        )
    } else {
        Box(modifier = Modifier.size(size))
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExpandedFolderOverlay(
    folder: HomeFolder,
    folderApps: List<InstalledApp>,
    config: LauncherConfig,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    startRenaming: Boolean = false,
    onRename: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveAppFromFolder: (InstalledApp) -> Unit,
    onMoveAppToHome: (InstalledApp) -> Unit,
    onOpenAddApps: () -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var isEditingName by remember(folder.id, startRenaming) { mutableStateOf(startRenaming) }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var selectedFolderApp by remember { mutableStateOf<InstalledApp?>(null) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditingName) {
        if (isEditingName) {
            focusRequester.requestFocus()
        }
    }

    BackHandler {
        if (isEditingName) {
            onRename(draftName)
            isEditingName = false
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06101F).copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (isEditingName) {
                    onRename(draftName)
                    isEditingName = false
                } else {
                    onDismiss()
                }
            }
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF284F82).copy(alpha = 0.90f),
                            Color(0xFF102440).copy(alpha = 0.94f),
                        ),
                    ),
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.18f),
                        ),
                    ),
                    shape = RoundedCornerShape(30.dp),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume outside-close taps on card */ }
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .testTag("expanded_folder_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Folder title header + rename toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isEditingName) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, PolarizCyan.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        BasicTextField(
                            value = draftName,
                            onValueChange = { if (it.length <= 28) draftName = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(PolarizCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onRename(draftName)
                                    isEditingName = false
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("folder_name_input"),
                        )
                    }
                    IconButton(
                        onClick = {
                            onRename(draftName)
                            isEditingName = false
                        },
                        modifier = Modifier.testTag("folder_name_save"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_done),
                            tint = PolarizCyan,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                draftName = folder.name
                                isEditingName = true
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("folder_title_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = folder.name,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.home_folder_rename),
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (folderApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable { onOpenAddApps() }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = PolarizCyan,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_folder_empty),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 330.dp),
                ) {
                    items(folderApps, key = { it.uniqueKey }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedFolderApp = app
                                    },
                                )
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("folder_app_${app.packageName}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ThemedAppIcon(
                                app = app,
                                config = config,
                                iconSize = 54.dp,
                                lightForeground = true,
                                showLabel = false,
                                polarizSpec = polarizIconMap[app.uniqueKey],
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .clickable { onOpenAddApps() }
                        .padding(horizontal = 20.dp)
                        .testTag("folder_add_apps_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = PolarizInk,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_folder_add_apps),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PolarizInk,
                    )
                }

                IconButton(
                    onClick = onDeleteFolder,
                    modifier = Modifier.testTag("folder_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.home_folder_delete),
                        tint = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }

    val appForAction = selectedFolderApp
    if (appForAction != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedFolderApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = appForAction.label,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Open") },
                    leadingContent = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        selectedFolderApp = null
                        onLaunchApp(appForAction)
                    },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_folder_move_to_home)) },
                    leadingContent = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        selectedFolderApp = null
                        onMoveAppToHome(appForAction)
                    },
                )
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.home_folder_remove_app),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        selectedFolderApp = null
                        onRemoveAppFromFolder(appForAction)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderActionsSheet(
    folder: HomeFolder,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onAddApps: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CreateNewFolder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_folder_open)) },
                leadingContent = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable {
                    onDismiss()
                    onOpen()
                },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_folder_add_apps)) },
                leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable {
                    onDismiss()
                    onAddApps()
                },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_folder_rename)) },
                leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable {
                    onDismiss()
                    onRename()
                },
            )
            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.home_folder_delete),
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
                modifier = Modifier.clickable {
                    onDismiss()
                    onDelete()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderAppPickerSheet(
    folder: HomeFolder,
    installedApps: List<InstalledApp>,
    config: LauncherConfig,
    polarizIconMap: Map<String, PolarizGlyphSpec>,
    onConfirmSelection: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val selectedKeys = remember(folder.id, folder.appKeys) {
        mutableStateListOf<String>().apply { addAll(folder.appKeys) }
    }
    val filteredApps = remember(installedApps, search) {
        val q = search.trim()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.contains(q, ignoreCase = true) ||
                it.packageName.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 560.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_folder_add_apps),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${folder.name} · ${selectedKeys.size} selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(PolarizCyan)
                        .clickable {
                            onConfirmSelection(selectedKeys.toList())
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp)
                        .testTag("folder_picker_done"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_done),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PolarizInk,
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.home_folder_search_apps)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PolarizCyan,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(filteredApps, key = { it.uniqueKey }) { app ->
                    val checked = app.uniqueKey in selectedKeys
                    ListItem(
                        headlineContent = {
                            Text(
                                text = app.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = {
                            ThemedAppIcon(
                                app = app,
                                config = config,
                                iconSize = 40.dp,
                                lightForeground = true,
                                showLabel = false,
                                polarizSpec = polarizIconMap[app.uniqueKey],
                            )
                        },
                        trailingContent = {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (app.uniqueKey !in selectedKeys) selectedKeys.add(app.uniqueKey)
                                    } else {
                                        selectedKeys.remove(app.uniqueKey)
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = PolarizCyan,
                                    checkmarkColor = PolarizInk,
                                ),
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clickable {
                                if (checked) selectedKeys.remove(app.uniqueKey)
                                else selectedKeys.add(app.uniqueKey)
                            }
                            .testTag("folder_picker_row_${app.packageName}"),
                    )
                }
            }
        }
    }
}
