/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import kotlin.math.roundToInt

/**
 * Settings tab for general application configuration including font scaling,
 * retroactive data formatting migrations, backup on exit, and external text editor path.
 */
@Composable
fun SettingsGeneralTab(
    state: SettingsViewState,
    onManageRules: () -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onUpdateFontScale: (Float) -> Unit,
    onReapplyFormattingRules: () -> Unit,
    onUpdateTextEditorPath: (String) -> Unit,
    onUpdateBackupOnExit: (Boolean) -> Unit,
    onUpdateApiServerEnabled: (Boolean) -> Unit = {},
    onUpdateApiServerPort: (Int) -> Unit = {},
    onRestartApiServer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Application & System Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Application & System",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Display scaling, external editor integration, and data safety backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Font Scale Row
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val fontScale = state.fontScaleMultiplier
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Display Font Scale",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${((fontScale * 10).roundToInt()) / 10f}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("A", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = fontScale,
                            onValueChange = onUpdateFontScale,
                            valueRange = 0.8f..1.5f,
                            steps = 6,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .padding(horizontal = Dimens.paddingMedium),
                        )
                        Text("A", style = MaterialTheme.typography.titleLarge)
                    }
                }

                if (onSelectFile != null) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp,
                    )

                    // External Text Editor Path Row
                    GeneralPathSettingRow(
                        title = "Text Editor Executable",
                        path = state.textEditorPath,
                        defaultPath = "Default system text editor",
                        onBrowse = {
                            onSelectFile("Select Text Editor Executable", state.textEditorPath) { newPath ->
                                onUpdateTextEditorPath(newPath)
                            }
                        },
                        onUpdatePath = onUpdateTextEditorPath,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Backup on Exit Row
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Backup on Exit",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Automatically create a timestamped backup copy whenever the application closes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.backupOnExit,
                        onCheckedChange = onUpdateBackupOnExit,
                    )
                }
            }
        }

        // Local API & Clipper Receiver Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Local API & Clipper Receiver",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Allows the Chrome Clipper extension, mobile camera bridge, and automation tools to communicate with Omnix.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Toggle Row
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Enable Local API Server",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Listens on 127.0.0.1 for incoming requests from browser extensions and local tools.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Switch(
                        checked = state.apiServerEnabled,
                        onCheckedChange = onUpdateApiServerEnabled,
                    )
                }

                if (state.apiServerEnabled) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        thickness = 1.dp,
                    )

                    var isEditingPort by remember { mutableStateOf(false) }
                    var portInput by remember(state.apiServerPort) { mutableStateOf(state.apiServerPort.toString()) }

                    // Port & Status Row
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Server Port & Status",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            val statusText =
                                when (state.apiServerStatus) {
                                    org.edranor.omnix.feature.api.ApiServerStatus.RUNNING ->
                                        "Active — Listening on http://127.0.0.1:${state.apiServerBoundPort}"
                                    org.edranor.omnix.feature.api.ApiServerStatus.STOPPED ->
                                        "Stopped"
                                    org.edranor.omnix.feature.api.ApiServerStatus.ERROR ->
                                        "Error: ${state.apiServerLastError ?: "Failed to bind to port ${state.apiServerPort}"}"
                                }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    when (state.apiServerStatus) {
                                        org.edranor.omnix.feature.api.ApiServerStatus.RUNNING -> MaterialTheme.colorScheme.primary
                                        org.edranor.omnix.feature.api.ApiServerStatus.ERROR -> MaterialTheme.colorScheme.error
                                        org.edranor.omnix.feature.api.ApiServerStatus.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            OutlinedButton(
                                onClick = { isEditingPort = true },
                                modifier = Modifier.height(36.dp),
                            ) {
                                Text("Port: ${state.apiServerPort}")
                            }

                            if (state.apiServerStatus == org.edranor.omnix.feature.api.ApiServerStatus.ERROR) {
                                TooltipIconButton(
                                    text = "Retry starting API server",
                                    onClick = onRestartApiServer,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Restart Server",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isEditingPort) {
                        AlertDialog(
                            onDismissRequest = { isEditingPort = false },
                            title = { Text("Configure API Server Port") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Enter TCP port number (1024 - 65535, default 8765):",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    OutlinedTextField(
                                        value = portInput,
                                        onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                                        singleLine = true,
                                        label = { Text("Port") },
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val parsed = portInput.toIntOrNull()
                                        if (parsed != null && parsed in 1024..65535) {
                                            onUpdateApiServerPort(parsed)
                                        }
                                        isEditingPort = false
                                    },
                                ) {
                                    Text("Save")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { isEditingPort = false }) {
                                    Text("Cancel")
                                }
                            },
                        )
                    }
                }
            }
        }

        // Data Formatting Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Data Formatting & Migrations",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Retroactively re-calculate computed fields (like Size) for all items in the database based on current import rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (state.isMigrating || state.migrationProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { state.migrationProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedButton(
                        onClick = onManageRules,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Manage Transformation Rules",
                            modifier = Modifier.padding(end = Dimens.paddingSmall),
                        )
                        Text("Manage Transformation Rules")
                    }

                    OutlinedButton(
                        onClick = onReapplyFormattingRules,
                        enabled = !state.isMigrating,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Re-apply Formatting Rules",
                            modifier = Modifier.padding(end = Dimens.paddingSmall),
                        )
                        Text("Re-apply Formatting Rules")
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralPathSettingRow(
    title: String,
    path: String,
    defaultPath: String,
    onBrowse: () -> Unit,
    onUpdatePath: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditingManualPath by remember { mutableStateOf(false) }
    var manualPathInput by remember { mutableStateOf(path) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            val displayPath = path.ifEmpty { defaultPath }
            Text(
                text = displayPath,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (path.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TooltipIconButton(
                text = "Edit $title path manually",
                onClick = {
                    manualPathInput = path
                    isEditingManualPath = true
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $title Path",
                    modifier = Modifier.size(18.dp),
                )
            }

            TooltipIconButton(
                text = "Browse $title",
                onClick = onBrowse,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = "Browse $title",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (isEditingManualPath) {
        AlertDialog(
            onDismissRequest = { isEditingManualPath = false },
            title = { Text("Edit $title") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter executable path or leave blank for default system editor:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = manualPathInput,
                        onValueChange = { manualPathInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(defaultPath) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions =
                            KeyboardActions(
                                onDone = {
                                    onUpdatePath(manualPathInput.trim())
                                    isEditingManualPath = false
                                },
                            ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdatePath(manualPathInput.trim())
                        isEditingManualPath = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingManualPath = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
