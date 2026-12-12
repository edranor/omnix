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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.dialogs.EditPathSettingDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings tab for configuring default data and configuration file paths,
 * including databases, backups, imports, exports, reports, layouts, templates, and plugins.
 */
@Composable
@Suppress("LongParameterList")
fun SettingsLocationsTab(
    state: SettingsViewState,
    onSelectDirectory: (title: String, current: String, onSelected: (String) -> Unit) -> Unit,
    onUpdateDefaultDatabaseLocation: (String) -> Unit,
    onUpdateDefaultBackupLocation: (String) -> Unit,
    onUpdateDefaultImportLocation: (String) -> Unit,
    onUpdateCatalogScansLocation: (String) -> Unit = {},
    onUpdateCompsDownloadsLocation: (String) -> Unit = {},
    onUpdateDefaultExportLocation: (String) -> Unit,
    onUpdateEditorDocumentsLocation: (String) -> Unit,
    onUpdateAlbumEasyOutputLocation: (String) -> Unit,
    onUpdateDefaultLayoutsLocation: (String) -> Unit,
    onUpdateTemplatesLocation: (String) -> Unit,
    onUpdateReferenceDataLocation: (String) -> Unit,
    onUpdatePluginsLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Data Locations Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Data Locations",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Databases, backups, imports, catalog scans, exports, reports, and album pages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Databases Location",
                    path = state.defaultDatabaseLocation,
                    defaultPath = "Documents/Omnix/Data/Databases",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateDefaultDatabaseLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Backups Location",
                    path = state.defaultBackupLocation,
                    defaultPath = "Documents/Omnix/Data/Backups",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateDefaultBackupLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Incoming Imports Location",
                    path = state.defaultImportLocation,
                    defaultPath = "Documents/Omnix/Data/Imports",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateDefaultImportLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Destination Exports Location",
                    path = state.defaultExportLocation,
                    defaultPath = "Documents/Omnix/Data/Exports",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateDefaultExportLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Generated Reports Location",
                    path = state.editorDocumentsLocation,
                    defaultPath = "Documents/Omnix/Data/Generated",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateEditorDocumentsLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Generated Pages Location",
                    path = state.albumEasyOutputLocation,
                    defaultPath = "Documents/Omnix/Data/Generated",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateAlbumEasyOutputLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                WorkflowOverridesSection(
                    state = state,
                    onSelectDirectory = onSelectDirectory,
                    onUpdateCatalogScansLocation = onUpdateCatalogScansLocation,
                    onUpdateCompsDownloadsLocation = onUpdateCompsDownloadsLocation,
                )
            }
        }

        // Configuration Locations Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Configuration Locations",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "UI layouts, templates, reference data overrides, and plugins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "UI Layouts Location",
                    path = state.defaultLayoutsLocation,
                    defaultPath = "Documents/Omnix/Config/Layouts",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateDefaultLayoutsLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Templates Location",
                    path = state.templatesLocation,
                    defaultPath = "Documents/Omnix/Config/Templates",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateTemplatesLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Reference Data Location",
                    path = state.referenceDataLocation,
                    defaultPath = "Documents/Omnix/Config/ReferenceData",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateReferenceDataLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                LocationSettingRow(
                    title = "Plugins Location",
                    path = state.pluginsLocation,
                    defaultPath = "Documents/Omnix/Config/Plugins",
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdatePluginsLocation,
                )
            }
        }
    }
}

@Composable
private fun WorkflowOverridesSection(
    state: SettingsViewState,
    onSelectDirectory: (title: String, current: String, onSelected: (String) -> Unit) -> Unit,
    onUpdateCatalogScansLocation: (String) -> Unit,
    onUpdateCompsDownloadsLocation: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val customizedCount =
        listOf(state.catalogScansLocation, state.compsDownloadsLocation).count { it.isNotBlank() }
    val subtitle =
        if (customizedCount > 0) {
            "Optional per-workflow folders ($customizedCount customized)"
        } else {
            "Optional per-workflow folders (inheriting Incoming Imports)"
        }
    val importFallback = state.defaultImportLocation.ifEmpty { "Documents/Omnix/Data/Imports" }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Workflow Overrides",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse Workflow Overrides" else "Expand Workflow Overrides",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )
                LocationSettingRow(
                    title = "Catalog Scans Location",
                    path = state.catalogScansLocation,
                    defaultPath = importFallback,
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateCatalogScansLocation,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )
                LocationSettingRow(
                    title = "Market Comps / Downloads Location",
                    path = state.compsDownloadsLocation,
                    defaultPath = importFallback,
                    onSelectDirectory = onSelectDirectory,
                    onUpdatePath = onUpdateCompsDownloadsLocation,
                )
            }
        }
    }
}

@Composable
private fun LocationSettingRow(
    title: String,
    path: String,
    defaultPath: String,
    onSelectDirectory: (title: String, current: String, onSelected: (String) -> Unit) -> Unit,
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
            val displayPath = path.ifEmpty { "Default ($defaultPath)" }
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
                    manualPathInput = path.ifEmpty { defaultPath }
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
                text = "Browse folder for $title",
                onClick = {
                    onSelectDirectory("Select $title Location", path.ifEmpty { defaultPath }) { newPath ->
                        onUpdatePath(newPath)
                    }
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = "Browse $title Location",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (isEditingManualPath) {
        EditPathSettingDialog(
            title = "Edit $title Path",
            path = path,
            defaultPath = defaultPath,
            description = "Specify the filesystem directory for $title.",
            onBrowse = {
                onSelectDirectory("Select $title Location", path.ifEmpty { defaultPath }) { newPath ->
                    onUpdatePath(newPath)
                    isEditingManualPath = false
                }
            },
            onConfirm = {
                onUpdatePath(it)
                isEditingManualPath = false
            },
            onDismiss = { isEditingManualPath = false },
        )
    }
}
