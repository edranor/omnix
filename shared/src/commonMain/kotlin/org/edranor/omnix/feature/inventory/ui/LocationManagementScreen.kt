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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.LocationModel

/**
 * Editor component for viewing, creating, updating, and deleting physical inventory locations.
 *
 * @param locations The list of location models to display.
 * @param onAdd Callback invoked when creating a new location.
 * @param onEdit Callback invoked when updating an existing location.
 * @param onDelete Callback invoked when deleting a location.
 */
@Composable
fun LocationEditor(
    locations: List<LocationModel>,
    onAdd: (name: String, type: String, parentId: String?, categoryId: String?) -> Unit,
    onEdit: (id: String, name: String, type: String, parentId: String?, categoryId: String?) -> Unit,
    onDelete: (id: String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var locationToEdit by remember { mutableStateOf<LocationModel?>(null) }
    var locationToDelete by remember { mutableStateOf<LocationModel?>(null) }

    val columns =
        remember {
            listOf(
                org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Name", 2f) { Text(it.fullPath ?: it.name) },
                org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Category", 1.5f) {
                    Text(it.categoryName ?: it.categoryId ?: "Global")
                },
                org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Type", 1f) { Text(it.type) },
            )
        }

    org.edranor.omnix.ui.components.CrudListEditor(
        title = "Manage Locations",
        items = locations,
        columns = columns,
        onAddClick = { showAddDialog = true },
        onEditClick = { locationToEdit = it },
        onDeleteClick = { locationToDelete = it },
        dialogContent = {
            if (showAddDialog) {
                LocationDialog(
                    initialLocation = null,
                    availableLocations = locations,
                    onDismiss = { showAddDialog = false },
                    onSave = { name, type, parentId, categoryId ->
                        onAdd(name, type, parentId, categoryId)
                        showAddDialog = false
                    },
                )
            }

            val currentLocToEdit = locationToEdit
            if (currentLocToEdit != null) {
                val forbiddenIds =
                    remember(currentLocToEdit.id, locations) {
                        getDescendantLocationIds(currentLocToEdit.id, locations) + currentLocToEdit.id
                    }
                LocationDialog(
                    initialLocation = currentLocToEdit,
                    availableLocations = locations.filter { it.id !in forbiddenIds },
                    onDismiss = { locationToEdit = null },
                    onSave = { name, type, parentId, categoryId ->
                        onEdit(currentLocToEdit.id, name, type, parentId, categoryId)
                        locationToEdit = null
                    },
                )
            }

            val currentLocToDelete = locationToDelete
            if (currentLocToDelete != null) {
                AlertDialog(
                    onDismissRequest = { locationToDelete = null },
                    title = { Text("Delete Location") },
                    text = { Text("Are you sure you want to delete '${currentLocToDelete.name}'?") },
                    confirmButton = {
                        Button(onClick = {
                            onDelete(currentLocToDelete.id)
                            locationToDelete = null
                        }) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = { locationToDelete = null }) { Text("Cancel") }
                    },
                )
            }
        },
    )
}

private val LOCATION_TYPE_PRESETS = listOf("Album", "Page", "Binder", "Stockbook", "Box", "Shelf", "Safe")

/**
 * Dialog for creating or modifying a physical storage location.
 *
 * @param initialLocation The existing location being edited, or null when adding a new one.
 * @param availableLocations Candidate locations that can serve as the parent location.
 * @param onDismiss Callback invoked when dismissing the dialog without saving.
 * @param onSave Callback invoked when saving location changes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationDialog(
    initialLocation: LocationModel?,
    availableLocations: List<LocationModel> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, parentLocationId: String?, categoryId: String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialLocation?.name ?: "") }
    var type by remember { mutableStateOf(initialLocation?.type ?: "Album") }
    var parentLocationId by remember { mutableStateOf(initialLocation?.parentLocationId) }
    var categoryId by remember { mutableStateOf(initialLocation?.categoryId ?: "") }
    var parentDropdownExpanded by remember { mutableStateOf(false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }

    val typePresets = LOCATION_TYPE_PRESETS

    val selectedParent = availableLocations.find { it.id == parentLocationId }
    val parentDisplayText = selectedParent?.let { it.fullPath ?: it.name } ?: "None (Top Level)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialLocation == null) "Add Location" else "Edit Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Location Name (e.g. Album 1, Page 5)") },
                    modifier = Modifier.fillMaxWidth(),
                )

                ExposedDropdownMenuBox(
                    expanded = parentDropdownExpanded,
                    onExpandedChange = { parentDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = parentDisplayText,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Parent Location") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentDropdownExpanded) },
                        modifier =
                            Modifier.fillMaxWidth().menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            ),
                    )
                    ExposedDropdownMenu(
                        expanded = parentDropdownExpanded,
                        onDismissRequest = { parentDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Top Level)") },
                            onClick = {
                                parentLocationId = null
                                parentDropdownExpanded = false
                            },
                        )
                        availableLocations.forEach { loc ->
                            DropdownMenuItem(
                                text = { Text(loc.fullPath ?: loc.name) },
                                onClick = {
                                    parentLocationId = loc.id
                                    parentDropdownExpanded = false
                                },
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = typeDropdownExpanded,
                    onExpandedChange = { typeDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = type,
                        onValueChange = { type = it },
                        label = { Text("Location Type (e.g. Album, Page, Box)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExpanded) },
                        modifier =
                            Modifier.fillMaxWidth().menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                            ),
                    )
                    ExposedDropdownMenu(
                        expanded = typeDropdownExpanded,
                        onDismissRequest = { typeDropdownExpanded = false },
                    ) {
                        typePresets.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset) },
                                onClick = {
                                    type = preset
                                    typeDropdownExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = categoryId,
                    onValueChange = { categoryId = it },
                    label = { Text("Category ID (e.g. stamps, coins - optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.trim(), type.trim(), parentLocationId, categoryId.trim().ifBlank { null }) },
                enabled = name.isNotBlank() && type.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Recursively resolves all descendant location IDs for a given location to prevent circular parent-child hierarchies.
 */
internal fun getDescendantLocationIds(
    locationId: String,
    allLocations: List<LocationModel>,
): Set<String> {
    val descendants = mutableSetOf<String>()
    val queue = mutableListOf(locationId)
    while (queue.isNotEmpty()) {
        val currentId = queue.removeFirst()
        val directChildren = allLocations.filter { it.parentLocationId == currentId }.map { it.id }
        for (childId in directChildren) {
            if (descendants.add(childId)) {
                queue.add(childId)
            }
        }
    }
    return descendants
}
