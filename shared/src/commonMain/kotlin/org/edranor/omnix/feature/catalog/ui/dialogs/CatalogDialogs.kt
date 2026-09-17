package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.inventory.domain.LocationModel

@Composable
fun DeleteDatasetDialog(
    datasetToDelete: SavedDatasetModel?,
    onDismissRequest: () -> Unit,
    onDeleteConfirm: (SavedDatasetModel) -> Unit,
) {
    if (datasetToDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Delete Dataset") },
            text = { Text("Are you sure you want to delete '${datasetToDelete.name}'?") },
            confirmButton = {
                TextButton(
                    onClick = { onDeleteConfirm(datasetToDelete) },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun RenameDatasetDialog(
    datasetToRename: SavedDatasetModel?,
    onDismissRequest: () -> Unit,
    onRenameConfirm: (SavedDatasetModel, String) -> Unit,
) {
    var renameText by remember(datasetToRename) { mutableStateOf(datasetToRename?.name ?: "") }

    if (datasetToRename != null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Rename Dataset") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Dataset Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenameConfirm(datasetToRename, renameText.trim())
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ManageDatasetsDialog(
    showDialog: Boolean,
    savedDatasets: List<SavedDatasetModel>,
    onDismissRequest: () -> Unit,
    onRenameClick: (SavedDatasetModel) -> Unit,
    onDeleteClick: (SavedDatasetModel) -> Unit,
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Manage Datasets") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    if (savedDatasets.isEmpty()) {
                        Text("No saved datasets.")
                    } else {
                        savedDatasets.forEach { dataset ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(dataset.name, modifier = Modifier.weight(1f))
                                Row {
                                    IconButton(
                                        onClick = { onRenameClick(dataset) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Rename Dataset",
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteClick(dataset) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Dataset",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRequest) { Text("Close") }
            },
        )
    }
}

@Composable
fun BulkDeleteDialog(
    showDialog: Boolean,
    totalCount: Long,
    onDismissRequest: () -> Unit,
    onDeleteConfirm: () -> Unit,
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Delete Items") },
            text = {
                Text(
                    "You are about to delete ALL $totalCount items matching your current search/filter. This action cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDeleteConfirm,
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

/**
 * Confirmation dialog for bulk adding matching reference items to the user's inventory at a chosen location.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAddToInventoryDialog(
    showDialog: Boolean,
    totalCount: Long,
    locations: List<LocationModel>,
    onDismissRequest: () -> Unit,
    onConfirm: (locationId: String) -> Unit,
) {
    if (showDialog) {
        var selectedLocationId by remember(locations) {
            mutableStateOf(locations.firstOrNull()?.id)
        }
        var locationExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Add to Inventory") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Add all $totalCount matching items to your inventory.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Select destination location:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (locations.isEmpty()) {
                        Text(
                            "No locations available. Please create a location first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = locationExpanded,
                            onExpandedChange = { locationExpanded = !locationExpanded },
                        ) {
                            val selectedLoc = locations.find { it.id == selectedLocationId }
                            val displayText = selectedLoc?.fullPath ?: selectedLoc?.name ?: "Select Location"
                            OutlinedTextField(
                                value = displayText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Location *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                                modifier =
                                    Modifier
                                        .menuAnchor(
                                            androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                            true,
                                        ).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = locationExpanded,
                                onDismissRequest = { locationExpanded = false },
                            ) {
                                locations.forEach { location ->
                                    DropdownMenuItem(
                                        text = { Text(location.fullPath ?: location.name) },
                                        onClick = {
                                            selectedLocationId = location.id
                                            locationExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val locId = selectedLocationId
                        if (locId != null) {
                            onConfirm(locId)
                        }
                    },
                    enabled = selectedLocationId != null && locations.isNotEmpty(),
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

/**
 * Confirmation dialog for bulk adding matching reference items to the user's wanted wishlist.
 */
@Composable
fun BulkAddToWishlistDialog(
    showDialog: Boolean,
    totalCount: Long,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Add to Wishlist") },
            text = {
                Text("Add all $totalCount matching items to your wishlist?")
            },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}
