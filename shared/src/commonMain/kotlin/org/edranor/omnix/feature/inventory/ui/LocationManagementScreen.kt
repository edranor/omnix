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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader

/**
 * Editor component for viewing, creating, updating, and deleting physical inventory locations.
 *
 * @param locations The list of location models to display.
 * @param availableCategories The list of categories available for assignment.
 * @param onAdd Callback invoked when creating a new location.
 * @param onEdit Callback invoked when updating an existing location.
 * @param onDelete Callback invoked when deleting a location.
 */
@Composable
fun LocationEditor(
    locations: List<LocationModel>,
    availableCategories: List<CategoryModel> = emptyList(),
    onAdd: (name: String, type: String, parentId: String?, categoryId: String?) -> Unit,
    onEdit: (id: String, name: String, type: String, parentId: String?, categoryId: String?) -> Unit,
    onDelete: (id: String) -> Unit,
) {
    var showAddInspector by remember { mutableStateOf(false) }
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
        title = "Locations",
        items = locations,
        columns = columns,
        selectedItem = locationToEdit,
        onRowClick = {
            showAddInspector = false
            locationToEdit = it
        },
        onAddClick = {
            locationToEdit = null
            showAddInspector = true
        },
        onEditClick = {
            showAddInspector = false
            locationToEdit = it
        },
        onDeleteClick = { locationToDelete = it },
        inspectorWidth = 380.dp,
        inspectorContent =
            if (showAddInspector || locationToEdit != null) {
                {
                    val currentLocToEdit = locationToEdit
                    val forbiddenIds =
                        remember(currentLocToEdit?.id, locations) {
                            if (currentLocToEdit != null) {
                                getDescendantLocationIds(currentLocToEdit.id, locations) + currentLocToEdit.id
                            } else {
                                emptySet()
                            }
                        }
                    val availableParents =
                        remember(locations, forbiddenIds) {
                            locations.filter { it.id !in forbiddenIds }
                        }
                    LocationInspectorPane(
                        initialLocation = currentLocToEdit,
                        availableLocations = availableParents,
                        availableCategories = availableCategories,
                        onClose = {
                            showAddInspector = false
                            locationToEdit = null
                        },
                        onSave = { name, type, parentId, categoryId ->
                            if (currentLocToEdit == null) {
                                onAdd(name, type, parentId, categoryId)
                            } else {
                                onEdit(currentLocToEdit.id, name, type, parentId, categoryId)
                            }
                            showAddInspector = false
                            locationToEdit = null
                        },
                        onDelete =
                            if (currentLocToEdit != null) {
                                { locationToDelete = currentLocToEdit }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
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
 * Desktop side inspector pane for creating or modifying a physical storage location.
 *
 * @param initialLocation The existing location being edited, or null when adding a new one.
 * @param availableLocations Candidate locations that can serve as the parent location.
 * @param availableCategories Candidate categories that can be associated with the location.
 * @param onClose Callback invoked when closing without saving.
 * @param onSave Callback invoked when saving location changes.
 * @param onDelete Callback invoked when deleting the location.
 * @param modifier Modifier for styling.
 */
@Composable
fun LocationInspectorPane(
    initialLocation: LocationModel?,
    availableLocations: List<LocationModel> = emptyList(),
    availableCategories: List<CategoryModel> = emptyList(),
    onClose: () -> Unit,
    onSave: (name: String, type: String, parentLocationId: String?, categoryId: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var name by remember(initialLocation) { mutableStateOf(initialLocation?.name ?: "") }
    var type by remember(initialLocation) { mutableStateOf(initialLocation?.type ?: "Album") }
    var parentLocationId by remember(initialLocation) { mutableStateOf(initialLocation?.parentLocationId) }
    var categoryId by remember(initialLocation) { mutableStateOf(initialLocation?.categoryId) }
    var parentDropdownExpanded by remember { mutableStateOf(false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(initialLocation) {
        focusRequester.requestFocus()
    }

    val typePresets = LOCATION_TYPE_PRESETS
    val selectedParent = availableLocations.find { it.id == parentLocationId }
    val parentDisplayText = selectedParent?.let { it.fullPath ?: it.name } ?: "None (Top Level)"

    val selectedCategory = availableCategories.find { it.id == categoryId }
    val categoryDisplayText =
        selectedCategory?.name
            ?: initialLocation?.categoryName
            ?: (categoryId?.takeIf { it.isNotBlank() } ?: "None (Global)")

    val saveAction = {
        onSave(name.trim(), type.trim(), parentLocationId, categoryId?.trim()?.ifBlank { null })
    }

    Column(modifier = modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Locations",
            title = if (initialLocation == null) "New Location" else initialLocation.name,
            subtitle = if (initialLocation == null) "Define a physical storage location" else "Type: ${initialLocation.type}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            DesktopFormField(
                label = "Location Name *",
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. Album 1, Page 5, Box A",
                focusRequester = focusRequester,
            )

            DesktopDropdownField(
                label = "Parent Location",
                value = parentDisplayText,
                expanded = parentDropdownExpanded,
                onExpandedChange = { parentDropdownExpanded = it },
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

            DesktopDropdownField(
                label = "Location Type *",
                value = type,
                expanded = typeDropdownExpanded,
                onExpandedChange = { typeDropdownExpanded = it },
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

            DesktopDropdownField(
                label = "Category",
                value = categoryDisplayText,
                expanded = categoryDropdownExpanded,
                onExpandedChange = { categoryDropdownExpanded = it },
            ) {
                DropdownMenuItem(
                    text = { Text("None (Global)") },
                    onClick = {
                        categoryId = null
                        categoryDropdownExpanded = false
                    },
                )
                availableCategories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            categoryId = cat.id
                            categoryDropdownExpanded = false
                        },
                    )
                }
            }
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = saveAction,
            onDelete = onDelete,
            saveEnabled = name.isNotBlank() && type.isNotBlank(),
            saveText = if (initialLocation == null) "Add Location" else "Save Changes",
        )
    }
}

/**
 * Dialog for creating or modifying a physical storage location.
 *
 * @param initialLocation The existing location being edited, or null when adding a new one.
 * @param availableLocations Candidate locations that can serve as the parent location.
 * @param availableCategories Candidate categories that can be associated with the location.
 * @param onDismiss Callback invoked when dismissing the dialog without saving.
 * @param onSave Callback invoked when saving location changes.
 */
@Composable
fun LocationDialog(
    initialLocation: LocationModel?,
    availableLocations: List<LocationModel> = emptyList(),
    availableCategories: List<CategoryModel> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, parentLocationId: String?, categoryId: String?) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.width(420.dp).heightIn(max = 560.dp),
        ) {
            LocationInspectorPane(
                initialLocation = initialLocation,
                availableLocations = availableLocations,
                availableCategories = availableCategories,
                onClose = onDismiss,
                onSave = onSave,
            )
        }
    }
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
