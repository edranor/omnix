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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.AlbumEasyCustomFontsSettingsPanel
import org.edranor.omnix.feature.settings.ui.dialogs.EditPathSettingDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton
import kotlin.math.roundToInt

/**
 * Settings tab for general application configuration including font scaling,
 * backup on exit, external text editor path, and custom page fonts.
 */
@Composable
fun SettingsGeneralTab(
    state: SettingsViewState,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onUpdateFontScale: (Float) -> Unit,
    onUpdateTextEditorPath: (String) -> Unit,
    onUpdateBackupOnExit: (Boolean) -> Unit,
    onUpdateNavigationShortcutsMode: (org.edranor.omnix.ui.navigation.NavigationShortcutsMode) -> Unit = {},
    onUpdateSyncDesktopAddress: (String) -> Unit = {},
    onUpdateSyncMobileKey: (String) -> Unit = {},
    onGenerateSyncMobileKey: () -> Unit = {},
    onUpdateLargeReportWarningEnabled: (Boolean) -> Unit = {},
    onUpdateLargeReportThreshold: (Int) -> Unit = {},
    onAddFont: (AlbumEasyCustomFont) -> Unit = {},
    onUpdateFont: (oldAlias: String, font: AlbumEasyCustomFont) -> Unit = { _, _ -> },
    onDeleteFont: (alias: String) -> Unit = {},
    modifier: Modifier = Modifier,
    onManageRules: () -> Unit = {},
    onReapplyFormattingRules: () -> Unit = {},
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

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Navigation Shortcuts Row
                var shortcutsDropdownExpanded by remember { mutableStateOf(false) }
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Navigation Shortcuts",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Shortcut keys to switch top-level screens (Catalog, Inventory, Sets, Page Sets, Reports).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        androidx.compose.foundation.layout.Box {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { shortcutsDropdownExpanded = true },
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(state.navigationShortcutsMode.displayName)
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = shortcutsDropdownExpanded,
                                onDismissRequest = { shortcutsDropdownExpanded = false },
                            ) {
                                org.edranor.omnix.ui.navigation.NavigationShortcutsMode.entries.forEach { mode ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(mode.displayName) },
                                        onClick = {
                                            onUpdateNavigationShortcutsMode(mode)
                                            shortcutsDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (state.navigationShortcutsMode != org.edranor.omnix.ui.navigation.NavigationShortcutsMode.DISABLED) {
                        Text(
                            text =
                                when (state.navigationShortcutsMode) {
                                    org.edranor.omnix.ui.navigation.NavigationShortcutsMode.BOTH ->
                                        "Active: F1/Ctrl+1 (Catalog) · F2/Ctrl+2 (Inventory) · F4/Ctrl+3 (Sets) · F5/Ctrl+4 (Page Sets) · F6/Ctrl+5 (Reports)"
                                    org.edranor.omnix.ui.navigation.NavigationShortcutsMode.STANDARD ->
                                        "Active: Ctrl+1 (Catalog) · Ctrl+2 (Inventory) · Ctrl+3 (Sets) · Ctrl+4 (Page Sets) · Ctrl+5 (Reports)"
                                    org.edranor.omnix.ui.navigation.NavigationShortcutsMode.FUNCTION_KEYS ->
                                        "Active: F1 (Catalog) · F2 (Inventory) · F4 (Sets) · F5 (Page Sets) · F6 (Reports)"
                                    org.edranor.omnix.ui.navigation.NavigationShortcutsMode.DISABLED -> ""
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                if (!supportsLocalApiServer) {
                    GeneralSyncAddressSettingRow(
                        address = state.syncDesktopAddress,
                        onUpdateAddress = onUpdateSyncDesktopAddress,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp,
                    )
                }

                GeneralSyncKeySettingRow(
                    key = state.syncMobileKey,
                    isServer = supportsLocalApiServer,
                    onUpdateKey = onUpdateSyncMobileKey,
                    onGenerateKey = onGenerateSyncMobileKey,
                )
            }
        }

        // Reports & Generation Card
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
                        text = "Reports & Generation",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Safety confirmation thresholds and performance limits for generating reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Warn on Large Reports Row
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
                            text = "Warn on Large Reports",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Require confirmation before generating reports with a large number of items to prevent long render times or memory pressure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.largeReportWarningEnabled,
                        onCheckedChange = onUpdateLargeReportWarningEnabled,
                    )
                }

                if (state.largeReportWarningEnabled) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp,
                    )

                    // Large Report Threshold Row
                    var thresholdDropdownExpanded by remember { mutableStateOf(false) }
                    val thresholdOptions = listOf(100, 250, 500, 1000, 2500, 5000)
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
                                text = "Large Report Item Threshold",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Prompt for confirmation when a report matches or exceeds this number of items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        androidx.compose.foundation.layout.Box {
                            OutlinedButton(
                                onClick = { thresholdDropdownExpanded = true },
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text("${state.largeReportThreshold} items")
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = thresholdDropdownExpanded,
                                onDismissRequest = { thresholdDropdownExpanded = false },
                            ) {
                                thresholdOptions.forEach { count ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("$count items") },
                                        onClick = {
                                            onUpdateLargeReportThreshold(count)
                                            thresholdDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AlbumEasyCustomFontsSettingsPanel(
            customFonts = state.albumEasyCustomFonts,
            onAddFont = onAddFont,
            onUpdateFont = onUpdateFont,
            onDeleteFont = onDeleteFont,
        )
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
        EditPathSettingDialog(
            title = "Edit $title",
            path = path,
            defaultPath = defaultPath,
            description = "Enter executable path or leave blank for default system editor.",
            onBrowse = {
                onBrowse()
                isEditingManualPath = false
            },
            onConfirm = {
                onUpdatePath(it)
                isEditingManualPath = false
            },
            onDismiss = { isEditingManualPath = false },
        )
    }
}

@Composable
private fun GeneralSyncAddressSettingRow(
    address: String,
    onUpdateAddress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditing by remember { mutableStateOf(false) }

    Row(
        modifier =
            modifier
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
                text = "Desktop Sync Address",
                style = MaterialTheme.typography.titleSmall,
            )
            val displayAddress = address.ifEmpty { "Not configured (e.g. 192.168.1.100:8765)" }
            Text(
                text = displayAddress,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (address.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        TooltipIconButton(
            text = "Edit Desktop Sync Address",
            onClick = { isEditing = true },
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit Desktop Sync Address",
                modifier = Modifier.size(18.dp),
            )
        }
    }

    if (isEditing) {
        EditSyncAddressDialog(
            initialAddress = address,
            onConfirm = {
                onUpdateAddress(it)
                isEditing = false
            },
            onDismiss = { isEditing = false },
        )
    }
}

@Composable
private fun EditSyncAddressDialog(
    initialAddress: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var addressInput by remember(initialAddress) { mutableStateOf(initialAddress) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 400.dp, max = 500.dp)
                    .fillMaxWidth(0.5f)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Edit Desktop Sync Address",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = "Enter the IP address and port of your desktop Omnix server (e.g. 192.168.1.100:8765) for Wi-Fi synchronization.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DesktopFormField(
                    label = "Desktop Address",
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    placeholder = "192.168.1.100:8765",
                    helperText = "LAN IP address and port shown in desktop Sync dialog",
                    focusRequester = focusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            onConfirm(addressInput.trim())
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralSyncKeySettingRow(
    key: String,
    isServer: Boolean,
    onUpdateKey: (String) -> Unit,
    onGenerateKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditing by remember { mutableStateOf(false) }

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
                text = if (isServer) "Permanent Mobile Sync Key" else "Sync Security Key",
                style = MaterialTheme.typography.titleSmall,
            )
            val displayValue =
                when {
                    key.isNotBlank() -> key
                    isServer -> "None (Temporary 10m tokens generated per session)"
                    else -> "None (Enter manually or scan desktop QR code)"
                }
            Text(
                text = displayValue,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (key.isNotEmpty()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isServer) {
                OutlinedButton(
                    onClick = onGenerateKey,
                    modifier = Modifier.height(32.dp),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = if (key.isBlank()) "Generate Key" else "Regenerate",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            TooltipIconButton(
                text = "Edit Sync Key",
                onClick = { isEditing = true },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit Sync Key",
                    modifier = Modifier.size(18.dp),
                )
            }

            if (key.isNotEmpty()) {
                TooltipIconButton(
                    text = "Clear Key",
                    onClick = { onUpdateKey("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear Sync Key",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    if (isEditing) {
        EditSyncKeyDialog(
            initialKey = key,
            onConfirm = {
                onUpdateKey(it)
                isEditing = false
            },
            onDismiss = { isEditing = false },
        )
    }
}

@Composable
private fun EditSyncKeyDialog(
    initialKey: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var keyInput by remember(initialKey) { mutableStateOf(initialKey) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 400.dp, max = 500.dp)
                    .fillMaxWidth(0.5f)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Edit Mobile Sync Key",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = "A shared security key allows seamless sync connections between this device and desktop without re-entering tokens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DesktopFormField(
                    label = "Sync Key",
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    placeholder = "e.g. MY-SECRET-KEY",
                    helperText = "Matches the permanent key configured on desktop or mobile",
                    focusRequester = focusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            onConfirm(keyInput.trim())
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
