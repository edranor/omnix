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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField

internal val QUICK_LOCATION_TYPE_PRESETS = listOf("Album", "Page", "Binder", "Stockbook", "Box", "Shelf", "Safe")

/**
 * Lightweight modal dialog for creating a new physical storage location inline from
 * inventory allocation dialogs without losing form state.
 *
 * @param showDialog Whether the dialog is currently visible.
 * @param availableLocations Existing locations that may be chosen as an optional parent.
 * @param onDismiss Callback invoked when the user cancels or dismisses the dialog.
 * @param onConfirm Callback invoked with trimmed name, type, and optional parentLocationId.
 */
@Composable
fun QuickAddLocationDialog(
    showDialog: Boolean,
    availableLocations: List<LocationModel>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, parentLocationId: String?) -> Unit,
) {
    if (!showDialog) return

    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Album") }
    var parentLocationId by remember { mutableStateOf<String?>(null) }
    var typeExpanded by remember { mutableStateOf(false) }
    var parentExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val selectedParent = availableLocations.find { it.id == parentLocationId }
    val parentDisplayText = selectedParent?.let { it.fullPath ?: it.name } ?: "None (Top Level)"
    val isNameValid = name.trim().isNotEmpty()

    AlertDialog(
        modifier = Modifier.widthIn(min = 400.dp, max = 520.dp),
        onDismissRequest = onDismiss,
        title = { Text("New Storage Location") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                DesktopFormField(
                    label = "Location Name *",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. Album 1, Duplicates Stockbook, Box A",
                    focusRequester = focusRequester,
                )

                DesktopDropdownField(
                    label = "Type",
                    value = type,
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it },
                ) {
                    QUICK_LOCATION_TYPE_PRESETS.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset) },
                            onClick = {
                                type = preset
                                typeExpanded = false
                            },
                        )
                    }
                }

                DesktopDropdownField(
                    label = "Parent Location",
                    value = parentDisplayText,
                    expanded = parentExpanded,
                    onExpandedChange = { parentExpanded = it },
                ) {
                    DropdownMenuItem(
                        text = { Text("None (Top Level)") },
                        onClick = {
                            parentLocationId = null
                            parentExpanded = false
                        },
                    )
                    availableLocations.forEach { loc ->
                        DropdownMenuItem(
                            text = { Text(loc.fullPath ?: loc.name) },
                            onClick = {
                                parentLocationId = loc.id
                                parentExpanded = false
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isNotEmpty()) {
                        onConfirm(trimmedName, type.trim().ifBlank { "Album" }, parentLocationId)
                    }
                },
                enabled = isNameValid,
            ) {
                Text("Add Location")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
