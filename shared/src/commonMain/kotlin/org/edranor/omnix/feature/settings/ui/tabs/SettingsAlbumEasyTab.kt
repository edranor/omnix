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

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.AlbumEasyCustomFontsSettingsPanel
import org.edranor.omnix.theme.Dimens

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
                    text = "AlbumEasy Settings",
                    style = MaterialTheme.typography.titleMedium,
                )

                Text(
                    text = "AlbumEasy Executable Path",
                    style = MaterialTheme.typography.labelMedium,
                )
                val albumEasyPath = state.albumEasyPath
                OutlinedTextField(
                    value = albumEasyPath,
                    onValueChange = onUpdateAlbumEasyPath,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSelectFile?.invoke("Select AlbumEasy Executable", albumEasyPath) { newPath ->
                                    onUpdateAlbumEasyPath(newPath)
                                }
                            },
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = "Browse AlbumEasy Location",
                            )
                        }
                    },
                )

                Text(
                    text = "AlbumEasy Output Directory",
                    style = MaterialTheme.typography.labelMedium,
                )
                val albumEasyOutputLocation = state.albumEasyOutputLocation
                OutlinedTextField(
                    value = albumEasyOutputLocation,
                    placeholder = { Text("Default (Generated Reports: Documents/Omnix/Data/Generated)") },
                    onValueChange = onUpdateAlbumEasyOutputLocation,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (onSelectDirectory != null) {
                            IconButton(
                                onClick = {
                                    onSelectDirectory(
                                        "Select AlbumEasy Output Directory",
                                        albumEasyOutputLocation,
                                    ) { newPath ->
                                        onUpdateAlbumEasyOutputLocation(newPath)
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    contentDescription = "Browse AlbumEasy Output Directory",
                                )
                            }
                        }
                    },
                )

                Text(
                    text = "Templates Directory",
                    style = MaterialTheme.typography.labelMedium,
                )
                val templatesLocation = state.templatesLocation
                val displayTemplatesPath = templatesLocation.ifEmpty { "Default (Documents/Omnix/Config/Templates)" }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.small,
                            )
                            .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTemplatesPath,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Configured in Settings > Locations",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onNavigateToLocations) {
                        Text("Change")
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
