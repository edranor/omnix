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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.settings.ui.dialogs.EditCustomFontDialog
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings section for managing AlbumEasy custom TrueType font definitions.
 *
 * @param customFonts List of configured custom fonts.
 * @param onAddFont Callback to add a new custom font.
 * @param onUpdateFont Callback to update an existing custom font.
 * @param onDeleteFont Callback to delete a custom font by alias.
 */
@Composable
fun AlbumEasyCustomFontsSettingsPanel(
    customFonts: List<AlbumEasyCustomFont>,
    onAddFont: (AlbumEasyCustomFont) -> Unit,
    onUpdateFont: (oldAlias: String, font: AlbumEasyCustomFont) -> Unit,
    onDeleteFont: (alias: String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var fontToEdit by remember { mutableStateOf<AlbumEasyCustomFont?>(null) }
    var fontToDelete by remember { mutableStateOf<AlbumEasyCustomFont?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "AlbumEasy Custom Fonts",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Define TrueType fonts installed on your computer to use in AlbumEasy page templates (ALBUM_DEFINE_FONT) and text areas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Custom Font")
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    Text("Add Font")
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                thickness = 1.dp,
            )

            if (customFonts.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No custom fonts defined yet. Click 'Add Font' to configure system fonts for AlbumEasy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    customFonts.forEachIndexed { index, font ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .background(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = MaterialTheme.shapes.extraSmall,
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = font.alias,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = font.fontName,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "ALBUM_DEFINE_FONT (${font.alias} \"${font.fontName}\")",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TooltipIconButton(
                                    text = "Edit font ${font.alias}",
                                    onClick = { fontToEdit = font },
                                    modifier = Modifier.padding(0.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit ${font.alias}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TooltipIconButton(
                                    text = "Delete font ${font.alias}",
                                    onClick = { fontToDelete = font },
                                    modifier = Modifier.padding(0.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete ${font.alias}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (index < customFonts.size - 1) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                thickness = 1.dp,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        EditCustomFontDialog(
            font = null,
            existingFonts = customFonts,
            onConfirm = { newFont ->
                onAddFont(newFont)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }

    fontToEdit?.let { editingFont ->
        EditCustomFontDialog(
            font = editingFont,
            existingFonts = customFonts,
            onConfirm = { updatedFont ->
                onUpdateFont(editingFont.alias, updatedFont)
                fontToEdit = null
            },
            onDismiss = { fontToEdit = null },
        )
    }

    fontToDelete?.let { deletingFont ->
        AlertDialog(
            onDismissRequest = { fontToDelete = null },
            title = { Text("Delete Custom Font") },
            text = {
                Text("Are you sure you want to remove the custom font definition '${deletingFont.alias}' (${deletingFont.fontName})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFont(deletingFont.alias)
                        fontToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { fontToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
