package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HomeShortcut
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.ui.components.PolarizGlyphSpec
import com.example.ui.components.ThemedAppIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppQuickActionsSheet(
    app: InstalledApp,
    config: LauncherConfig,
    polarizSpec: PolarizGlyphSpec?,
    isPinnedToDock: Boolean,
    placedShortcut: HomeShortcut?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onAddToHome: () -> Unit,
    onRemoveFromHome: (HomeShortcut) -> Unit,
    onShare: () -> Unit,
    onUninstall: () -> Unit,
    onOpenAppInfo: () -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ThemedAppIcon(
                    app = app,
                    config = config,
                    iconSize = 52.dp,
                    lightForeground = true,
                    showLabel = false,
                    polarizSpec = polarizSpec,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (app.shortcut != null) "Web shortcut · ${app.packageName}" else app.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ListItem(
                headlineContent = { Text(if (app.shortcut != null) "Open shortcut" else "Open app") },
                leadingContent = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onOpen()
                    }
                    .testTag("app_action_open"),
            )

            if (placedShortcut != null) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_remove_from_home)) },
                    leadingContent = { Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onRemoveFromHome(placedShortcut)
                        }
                        .testTag("app_action_remove_home"),
                )
            } else {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_add_to_home)) },
                    leadingContent = { Icon(Icons.Outlined.AddToHomeScreen, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onAddToHome()
                        }
                        .testTag("app_action_add_home"),
                )
            }

            ListItem(
                headlineContent = {
                    Text(
                        if (isPinnedToDock) stringResource(R.string.action_unpin) + " from Dock"
                        else stringResource(R.string.action_pin) + " to Dock",
                    )
                },
                leadingContent = {
                    Icon(
                        if (isPinnedToDock) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onTogglePin()
                        onDismiss()
                    }
                    .testTag("app_action_pin"),
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.action_share)) },
                leadingContent = { Icon(Icons.Outlined.Share, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onShare()
                    }
                    .testTag("app_action_share"),
            )

            if (!app.isSystemApp || app.shortcut != null) {
                ListItem(
                    headlineContent = {
                        Text(
                            text = if (app.shortcut != null) {
                                stringResource(R.string.action_delete_shortcut)
                            } else {
                                stringResource(R.string.action_uninstall)
                            },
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
                            onDismiss()
                            onUninstall()
                        }
                        .testTag("app_action_uninstall"),
                )
            }

            if (app.shortcut == null) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.action_app_info)) },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onOpenAppInfo()
                        }
                        .testTag("app_action_info"),
                )
            }
        }
    }
}
