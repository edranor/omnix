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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.presentation.AddToThemeViewModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog allowing users to add or assign one or multiple catalog reference items to an existing
 * or newly created theme / topic.
 *
 * @param referenceItemIds The identifiers of the reference items to add.
 * @param initialThemeId Optional identifier of the theme to pre-select.
 * @param onDismiss Callback invoked when the user cancels or dismisses the dialog.
 * @param onSuccess Callback invoked when items are successfully added, passing the theme name.
 * @param viewModel Injected [AddToThemeViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToThemeDialog(
    referenceItemIds: List<String>,
    initialThemeId: String? = null,
    onDismiss: () -> Unit,
    onSuccess: (themeName: String) -> Unit,
    viewModel: AddToThemeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val availableThemes = state.availableThemes
    val selectedThemeId = state.selectedThemeId
    val isCreatingNewTheme = state.isCreatingNewTheme

    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var parentDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(initialThemeId) {
        viewModel.loadThemes(initialThemeId)
    }

    val itemCount = referenceItemIds.size
    val titleText = if (itemCount > 1) "Add $itemCount Items to Theme" else "Add Item to Theme"

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(520.dp)
                    .heightIn(max = 680.dp)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Assign catalog collectible(s) to a topic or theme",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (availableThemes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = !isCreatingNewTheme,
                                onClick = { viewModel.setIsCreatingNewTheme(false) },
                                label = { Text("Existing Theme") },
                            )
                            FilterChip(
                                selected = isCreatingNewTheme,
                                onClick = { viewModel.setIsCreatingNewTheme(true) },
                                label = { Text("+ New Theme") },
                            )
                        }
                    }

                    if (!isCreatingNewTheme && availableThemes.isNotEmpty()) {
                        val currentSelectedTheme =
                            availableThemes.find { it.id == selectedThemeId } ?: availableThemes.firstOrNull()

                        DesktopDropdownField(
                            label = "Select Theme",
                            value = currentSelectedTheme?.name ?: "Select Theme",
                            expanded = themeDropdownExpanded,
                            onExpandedChange = { themeDropdownExpanded = it },
                        ) {
                            availableThemes.forEach { theme ->
                                DropdownMenuItem(
                                    text = {
                                        val parent = availableThemes.find { it.id == theme.parentThemeId }
                                        val label = if (parent != null) "${parent.name} → ${theme.name}" else theme.name
                                        Text(label)
                                    },
                                    onClick = {
                                        viewModel.selectTheme(theme.id)
                                        themeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    } else {
                        DesktopFormField(
                            label = "Theme Name *",
                            value = state.newThemeName,
                            onValueChange = { viewModel.setNewThemeName(it) },
                            placeholder = "e.g., Aviation, Space Exploration, Fauna",
                            singleLine = true,
                        )

                        val parentThemes = availableThemes.filter { it.parentThemeId == null }
                        val currentParent = parentThemes.find { it.id == state.newThemeParentId }

                        DesktopDropdownField(
                            label = "Parent Theme (Optional)",
                            value = currentParent?.name ?: "(None - Root Theme)",
                            expanded = parentDropdownExpanded,
                            onExpandedChange = { parentDropdownExpanded = it },
                        ) {
                            DropdownMenuItem(
                                text = { Text("(None - Root Theme)") },
                                onClick = {
                                    viewModel.setNewThemeParentId(null)
                                    parentDropdownExpanded = false
                                },
                            )
                            parentThemes.forEach { parent ->
                                DropdownMenuItem(
                                    text = { Text(parent.name) },
                                    onClick = {
                                        viewModel.setNewThemeParentId(parent.id)
                                        parentDropdownExpanded = false
                                    },
                                )
                            }
                        }

                        DesktopFormField(
                            label = "Description (Optional)",
                            value = state.newThemeDescription,
                            onValueChange = { viewModel.setNewThemeDescription(it) },
                            placeholder = "Notes on the thematic scope...",
                            singleLine = false,
                        )
                    }

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Footer Actions
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !state.isLoading,
                    ) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = {
                            viewModel.saveItemsToTheme(
                                referenceItemIds = referenceItemIds,
                                onSuccess = onSuccess,
                            )
                        },
                        enabled =
                            !state.isLoading && (
                                (!isCreatingNewTheme && selectedThemeId != null) ||
                                    (isCreatingNewTheme && state.newThemeName.isNotBlank())
                            ),
                    ) {
                        Text(if (state.isLoading) "Saving..." else "Save")
                    }
                }
            }
        }
    }
}
