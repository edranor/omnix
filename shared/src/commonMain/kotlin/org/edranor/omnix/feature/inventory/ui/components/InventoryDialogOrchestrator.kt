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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.AddToPageSetDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.catalog.ui.SaveDatasetDialog
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog

/**
 * Orchestrates dialog presentation and event handling for [InventoryListScreen].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryDialogOrchestrator(
    viewModel: InventoryListViewModel,
    allocationViewModel: InventoryAllocationViewModel?,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    savedDatasets: List<SavedDatasetModel>,
    locations: List<LocationModel>,
    searchQuery: String,
    sortQuery: String,
    totalCount: Long,
    dynamicDetails: List<String>,
    showSaveDatasetDialog: Boolean,
    onShowSaveDatasetDialogChange: (Boolean) -> Unit,
    datasetToDelete: SavedDatasetModel?,
    onDatasetToDeleteChange: (SavedDatasetModel?) -> Unit,
    datasetToRename: SavedDatasetModel?,
    onDatasetToRenameChange: (SavedDatasetModel?) -> Unit,
    showManageDatasetsDialog: Boolean,
    onShowManageDatasetsDialogChange: (Boolean) -> Unit,
    referenceItemIdForPageSet: String?,
    onReferenceItemIdForPageSetChange: (String?) -> Unit,
    bulkAddToPageSetReferenceItemIds: List<String>?,
    onBulkAddToPageSetReferenceItemIdsChange: (List<String>?) -> Unit,
    showAdvancedSearch: Boolean,
    onShowAdvancedSearchChange: (Boolean) -> Unit,
    showAdvancedSort: Boolean,
    onShowAdvancedSortChange: (Boolean) -> Unit,
    onShowSearchBarChange: (Boolean) -> Unit,
    onShowSortBarChange: (Boolean) -> Unit,
    editingInventoryItem: InventoryItemDetailsModel?,
    onEditingInventoryItemChange: (InventoryItemDetailsModel?) -> Unit,
    editingStatusOverride: InventoryStatus?,
    onEditingStatusOverrideChange: (InventoryStatus?) -> Unit,
    onViewItem: (String) -> Unit,
    showBulkStatusDialog: Boolean,
    onShowBulkStatusDialogChange: (Boolean) -> Unit,
    showBulkTransferLocationDialog: Boolean,
    onShowBulkTransferLocationDialogChange: (Boolean) -> Unit,
    showBulkDeleteDialog: Boolean,
    onShowBulkDeleteDialogChange: (Boolean) -> Unit,
) {
    if (showSaveDatasetDialog) {
        SaveDatasetDialog(
            existingDatasets = savedDatasets,
            hasActiveSort = sortQuery.isNotBlank(),
            onDismiss = { onShowSaveDatasetDialogChange(false) },
            onSaveNew = { name, includeSort ->
                viewModel.saveDataset(name, searchQuery, if (includeSort) sortQuery else null)
                coroutineScope.launch { snackbarHostState.showSnackbar("Dataset '$name' saved successfully") }
                onShowSaveDatasetDialogChange(false)
            },
            onUpdateExisting = { datasetId, includeSort ->
                viewModel.updateDataset(datasetId, searchQuery, if (includeSort) sortQuery else null)
                val name = savedDatasets.find { it.id == datasetId }?.name ?: "Dataset"
                coroutineScope.launch { snackbarHostState.showSnackbar("Dataset '$name' updated successfully") }
                onShowSaveDatasetDialogChange(false)
            },
        )
    }

    if (datasetToDelete != null) {
        AlertDialog(
            onDismissRequest = { onDatasetToDeleteChange(null) },
            title = { Text("Delete Dataset") },
            text = { Text("Are you sure you want to delete '${datasetToDelete.name}'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDataset(datasetToDelete.id)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Dataset deleted")
                        }
                        onDatasetToDeleteChange(null)
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { onDatasetToDeleteChange(null) }) { Text("Cancel") }
            },
        )
    }

    if (referenceItemIdForPageSet != null) {
        AddToPageSetDialog(
            referenceItemId = referenceItemIdForPageSet,
            onDismiss = { onReferenceItemIdForPageSetChange(null) },
            onSuccess = {
                onReferenceItemIdForPageSetChange(null)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Item added to page set")
                }
            },
        )
    }

    var renameText by remember(datasetToRename) { mutableStateOf(datasetToRename?.name ?: "") }
    if (datasetToRename != null) {
        AlertDialog(
            onDismissRequest = { onDatasetToRenameChange(null) },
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
                            viewModel.renameDataset(datasetToRename.id, renameText.trim())
                            onDatasetToRenameChange(null)
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { onDatasetToRenameChange(null) }) { Text("Cancel") }
            },
        )
    }

    if (showManageDatasetsDialog) {
        AlertDialog(
            onDismissRequest = { onShowManageDatasetsDialogChange(false) },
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
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(dataset.name, fontWeight = FontWeight.Bold)
                                    val typeText = if (dataset.target == "INVENTORY") "Inventory fields" else "Catalog fields"
                                    Text(
                                        typeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            renameText = dataset.name
                                            onDatasetToRenameChange(dataset)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Rename dataset",
                                        )
                                    }
                                    IconButton(onClick = { onDatasetToDeleteChange(dataset) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete dataset",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onShowManageDatasetsDialogChange(false) }) { Text("Close") }
            },
        )
    }

    if (showAdvancedSearch) {
        AdvancedSearchDialog(
            initialQuery = searchQuery,
            onDismissRequest = { onShowAdvancedSearchChange(false) },
            onApplyQuery = { queryStr ->
                viewModel.processIntent(
                    InventoryListViewModel.Intent.SetSearchQuery(queryStr),
                )
                onShowSearchBarChange(true)
            },
            fetchSuggestions = { field, query -> viewModel.getFieldSuggestions(field, query) },
            fetchMatchCount = { 0L },
            dynamicDetailFields = dynamicDetails,
            showInventoryFields = true,
        )
    }

    if (showAdvancedSort) {
        AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { onShowAdvancedSortChange(false) },
            onApplySort = { queryStr ->
                viewModel.processIntent(
                    InventoryListViewModel.Intent.SetSortQuery(queryStr),
                )
                onShowSortBarChange(true)
            },
            dynamicDetailFields = dynamicDetails,
            showInventoryFields = true,
        )
    }

    if (editingInventoryItem != null) {
        val refItemId = editingInventoryItem.referenceItem?.id ?: editingInventoryItem.inventoryItem.referenceItemId ?: ""
        val onDismissDialog = {
            onEditingInventoryItemChange(null)
            onEditingStatusOverrideChange(null)
            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
        }
        val onViewCatalogItemAction: (String) -> Unit = { refId ->
            onEditingInventoryItemChange(null)
            onEditingStatusOverrideChange(null)
            if (refId.isNotBlank()) {
                onViewItem(refId)
            }
        }
        val initialStatusForDialog = editingStatusOverride ?: editingInventoryItem.inventoryItem.status
        if (allocationViewModel != null) {
            InventoryAllocationDialog(
                referenceItemId = refItemId,
                inventoryItemId = editingInventoryItem.inventoryItem.id,
                initialStatus = initialStatusForDialog,
                onDismiss = onDismissDialog,
                onViewCatalogItem = onViewCatalogItemAction,
                viewModel = allocationViewModel,
            )
        } else {
            InventoryAllocationDialog(
                referenceItemId = refItemId,
                inventoryItemId = editingInventoryItem.inventoryItem.id,
                initialStatus = initialStatusForDialog,
                onDismiss = onDismissDialog,
                onViewCatalogItem = onViewCatalogItemAction,
            )
        }
    }

    if (showBulkStatusDialog) {
        var selectedBulkStatus by remember { mutableStateOf(InventoryStatus.OWNED) }
        AlertDialog(
            onDismissRequest = { onShowBulkStatusDialogChange(false) },
            title = { Text("Bulk Change Status") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Select a new status for all $totalCount matching items:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    InventoryStatus.entries.forEach { status ->
                        val statusLabel =
                            when (status) {
                                InventoryStatus.OWNED -> "Owned"
                                InventoryStatus.WANTED -> "Wanted"
                                InventoryStatus.SOLD -> "Sold"
                                InventoryStatus.TRADED -> "Traded"
                                InventoryStatus.IN_TRANSIT -> "In Transit"
                            }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = selectedBulkStatus == status,
                                        onClick = { selectedBulkStatus = status },
                                    ).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedBulkStatus == status,
                                onClick = { selectedBulkStatus = status },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(statusLabel)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onShowBulkStatusDialogChange(false)
                        viewModel.bulkUpdateStatus(selectedBulkStatus)
                    },
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowBulkStatusDialogChange(false) }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBulkTransferLocationDialog) {
        var locationExpanded by remember { mutableStateOf(false) }
        var selectedBulkLocationId by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { onShowBulkTransferLocationDialogChange(false) },
            title = { Text("Bulk Transfer Location") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Select destination location for all $totalCount matching items:",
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
                            OutlinedTextField(
                                value = locations.find { it.id == selectedBulkLocationId }?.name ?: "Select Location",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Location") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                                modifier =
                                    Modifier
                                        .menuAnchor(
                                            ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                            true,
                                        ).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = locationExpanded,
                                onDismissRequest = { locationExpanded = false },
                            ) {
                                locations.forEach { location ->
                                    DropdownMenuItem(
                                        text = { Text(location.name) },
                                        onClick = {
                                            selectedBulkLocationId = location.id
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
                Button(
                    onClick = {
                        val locId = selectedBulkLocationId
                        if (locId != null) {
                            onShowBulkTransferLocationDialogChange(false)
                            viewModel.bulkUpdateLocation(locId)
                        }
                    },
                    enabled = selectedBulkLocationId != null,
                ) {
                    Text("Transfer")
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowBulkTransferLocationDialogChange(false) }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (bulkAddToPageSetReferenceItemIds != null) {
        AddToPageSetDialog(
            referenceItemIds = bulkAddToPageSetReferenceItemIds,
            onDismiss = { onBulkAddToPageSetReferenceItemIdsChange(null) },
            onSuccess = {
                val count = bulkAddToPageSetReferenceItemIds.size
                onBulkAddToPageSetReferenceItemIdsChange(null)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("$count items added to page set")
                }
            },
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { onShowBulkDeleteDialogChange(false) },
            title = { Text("Remove All Matching Items") },
            text = {
                Text(
                    "Are you sure you want to remove all $totalCount matching items from your inventory/wishlist? " +
                        "This action cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onShowBulkDeleteDialogChange(false)
                        viewModel.deleteAllMatchingItems()
                    },
                ) {
                    Text("Remove All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowBulkDeleteDialogChange(false) }) {
                    Text("Cancel")
                }
            },
        )
    }
}
