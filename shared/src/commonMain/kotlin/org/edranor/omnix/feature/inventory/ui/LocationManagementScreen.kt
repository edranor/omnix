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

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
        listOf(
            org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Name", 2f) { Text(it.name) },
            org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Category", 1.5f) {
                Text(it.categoryName ?: it.categoryId ?: "Global")
            },
            org.edranor.omnix.ui.components.CrudColumn<LocationModel>("Type", 1f) { Text(it.type) },
        )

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
                    onDismiss = { showAddDialog = false },
                    onSave = { name, type, parentId, categoryId ->
                        onAdd(name, type, parentId, categoryId)
                        showAddDialog = false
                    },
                )
            }

            val currentLocToEdit = locationToEdit
            if (currentLocToEdit != null) {
                LocationDialog(
                    initialLocation = currentLocToEdit,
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

/**
 * Dialog for creating or modifying a physical storage location.
 *
 * @param initialLocation The existing location being edited, or null when adding a new one.
 * @param onDismiss Callback invoked when dismissing the dialog without saving.
 * @param onSave Callback invoked when saving location changes.
 */
@Composable
fun LocationDialog(
    initialLocation: LocationModel?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, parentLocationId: String?, categoryId: String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialLocation?.name ?: "") }
    var type by remember { mutableStateOf(initialLocation?.type ?: "Box") } // Default to "Box"
    var categoryId by remember { mutableStateOf(initialLocation?.categoryId ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialLocation == null) "Add Location" else "Edit Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Location Name (e.g. Album 1)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = type,
                    onValueChange = { type = it },
                    label = { Text("Location Type (e.g. Album, Box, Folder)") },
                    modifier = Modifier.fillMaxWidth(),
                )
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
                onClick = { onSave(name, type, null, categoryId.trim().ifBlank { null }) },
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
