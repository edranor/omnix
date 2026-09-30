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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.theme.Dimens

/**
 * Settings tab for configuring default data and configuration file paths,
 * including databases, backups, imports, exports, reports, layouts, templates, and plugins.
 */
@Composable
fun SettingsLocationsTab(
    state: SettingsViewState,
    onSelectDirectory: (title: String, current: String, onSelected: (String) -> Unit) -> Unit,
    onUpdateDefaultDatabaseLocation: (String) -> Unit,
    onUpdateDefaultBackupLocation: (String) -> Unit,
    onUpdateBackupOnExit: (Boolean) -> Unit,
    onUpdateDefaultImportLocation: (String) -> Unit,
    onUpdateDefaultExportLocation: (String) -> Unit,
    onUpdateEditorDocumentsLocation: (String) -> Unit,
    onUpdateDefaultLayoutsLocation: (String) -> Unit,
    onUpdateTemplatesLocation: (String) -> Unit,
    onUpdateReferenceDataLocation: (String) -> Unit,
    onUpdatePluginsLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Data Locations Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Text(
                    text = "Data Locations",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Locations for databases, backups, import/export files, and generated reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "Databases Location",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                )
                val dbLocation = state.defaultDatabaseLocation
                OutlinedTextField(
                    value = dbLocation.ifEmpty { "Default (Documents/Omnix/Data/Databases)" },
                    onValueChange = onUpdateDefaultDatabaseLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Databases Location", dbLocation) { newPath ->
                                    onUpdateDefaultDatabaseLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Databases Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Backups Location",
                    style = MaterialTheme.typography.labelMedium,
                )
                val backupLocation = state.defaultBackupLocation
                OutlinedTextField(
                    value = backupLocation.ifEmpty { "Default (Documents/Omnix/Data/Backups)" },
                    onValueChange = onUpdateDefaultBackupLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Backups Location", backupLocation) { newPath ->
                                    onUpdateDefaultBackupLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Backups Location",
                            )
                        }
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingSmall),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = Dimens.paddingMedium)) {
                        Text(
                            text = "Backup on Exit",
                            style = MaterialTheme.typography.bodyMedium,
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

                Text(
                    text = "Import Location (Incoming Files)",
                    style = MaterialTheme.typography.labelMedium,
                )
                val importLocation = state.defaultImportLocation
                OutlinedTextField(
                    value = importLocation.ifEmpty { "Default (Documents/Omnix/Data/Imports)" },
                    onValueChange = onUpdateDefaultImportLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Import Location", importLocation) { newPath ->
                                    onUpdateDefaultImportLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Import Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Export Location (Destination)",
                    style = MaterialTheme.typography.labelMedium,
                )
                val exportLocation = state.defaultExportLocation
                OutlinedTextField(
                    value = exportLocation.ifEmpty { "Default (Documents/Omnix/Data/Exports)" },
                    onValueChange = onUpdateDefaultExportLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Export Location", exportLocation) { newPath ->
                                    onUpdateDefaultExportLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Export Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Generated Reports Location",
                    style = MaterialTheme.typography.labelMedium,
                )
                val editorDocumentsLocation = state.editorDocumentsLocation
                OutlinedTextField(
                    value = editorDocumentsLocation.ifEmpty { "Default (Documents/Omnix/Data/Generated)" },
                    onValueChange = onUpdateEditorDocumentsLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Generated Reports Location", editorDocumentsLocation) { newPath ->
                                    onUpdateEditorDocumentsLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Generated Reports Location",
                            )
                        }
                    },
                )
            }
        }

        // Configuration Locations Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Text(
                    text = "Configuration Locations",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Locations for UI layouts, templates, reference data overrides, and plugins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "UI Layouts Location",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                )
                val defaultLayoutsLocation = state.defaultLayoutsLocation
                OutlinedTextField(
                    value = defaultLayoutsLocation.ifEmpty { "Default (Documents/Omnix/Config/Layouts)" },
                    onValueChange = onUpdateDefaultLayoutsLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Default UI Layouts Location", defaultLayoutsLocation) { newPath ->
                                    onUpdateDefaultLayoutsLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse UI Layouts Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Templates Location",
                    style = MaterialTheme.typography.labelMedium,
                )
                val templatesLocation = state.templatesLocation
                OutlinedTextField(
                    value = templatesLocation.ifEmpty { "Default (Documents/Omnix/Config/Templates)" },
                    onValueChange = onUpdateTemplatesLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Templates Location", templatesLocation) { newPath ->
                                    onUpdateTemplatesLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Templates Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Reference Data Location",
                    style = MaterialTheme.typography.labelMedium,
                )
                val referenceDataLocation = state.referenceDataLocation
                OutlinedTextField(
                    value = referenceDataLocation.ifEmpty { "Default (Documents/Omnix/Config/ReferenceData)" },
                    onValueChange = onUpdateReferenceDataLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Reference Data Location", referenceDataLocation) { newPath ->
                                    onUpdateReferenceDataLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Reference Data Location",
                            )
                        }
                    },
                )

                Text(
                    text = "Plugins Location",
                    style = MaterialTheme.typography.labelMedium,
                )
                val pluginsLocation = state.pluginsLocation
                OutlinedTextField(
                    value = pluginsLocation.ifEmpty { "Default (Documents/Omnix/Config/Plugins)" },
                    onValueChange = onUpdatePluginsLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectDirectory("Select Plugins Location", pluginsLocation) { newPath ->
                                    onUpdatePluginsLocation(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse Plugins Location",
                            )
                        }
                    },
                )
            }
        }
    }
}
