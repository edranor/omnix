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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.AlbumEasyCustomFontsSettingsPanel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings tab for configuring AlbumEasy integration, executable and output paths,
 * and custom font aliases for report generation.
 */
@Composable
fun SettingsAlbumEasyTab(
    state: SettingsViewState,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onNavigateToLocations: () -> Unit,
    onUpdateAlbumEasyPath: (String) -> Unit,
    onUpdateAlbumEasyOutputLocation: (String) -> Unit,
    onAddFont: (AlbumEasyCustomFont) -> Unit,
    onUpdateFont: (oldAlias: String, font: AlbumEasyCustomFont) -> Unit,
    onDeleteFont: (alias: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // AlbumEasy Integration & Paths Card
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
                        text = "AlbumEasy Integration",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Executable binary, output destination, and template assets for AlbumEasy report generation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Executable Row
                AlbumEasyPathRow(
                    title = "AlbumEasy Executable",
                    path = state.albumEasyPath,
                    defaultPath = "Not configured (Browse to locate albumeasy binary)",
                    onBrowse = {
                        onSelectFile?.invoke("Select AlbumEasy Executable", state.albumEasyPath) { newPath ->
                            onUpdateAlbumEasyPath(newPath)
                        }
                    },
                    onUpdatePath = onUpdateAlbumEasyPath,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Output Directory Row
                AlbumEasyPathRow(
                    title = "Output Directory",
                    path = state.albumEasyOutputLocation,
                    defaultPath = "Documents/Omnix/Data/Generated",
                    onBrowse = {
                        onSelectDirectory?.invoke("Select AlbumEasy Output Directory", state.albumEasyOutputLocation) { newPath ->
                            onUpdateAlbumEasyOutputLocation(newPath)
                        }
                    },
                    onUpdatePath = onUpdateAlbumEasyOutputLocation,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Templates Directory Link Row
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
                            text = "Templates Directory",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val templatesLocation = state.templatesLocation
                        val displayTemplatesPath = templatesLocation.ifEmpty { "Default (Documents/Omnix/Config/Templates)" }
                        Text(
                            text = displayTemplatesPath,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    TextButton(onClick = onNavigateToLocations) {
                        Text("Locations", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Navigate to Locations",
                            modifier = Modifier.size(16.dp),
                        )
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
private fun AlbumEasyPathRow(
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
                        text = "Enter the path or leave blank to reset to default:",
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
