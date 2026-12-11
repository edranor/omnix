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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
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
import org.edranor.omnix.feature.inventory.ui.dialogs.AcquireInventoryLotDialog
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts
import org.edranor.omnix.ui.components.removeCascadingFilters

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
    showAcquireLotDialog: Boolean = false,
    onShowAcquireLotDialogChange: (Boolean) -> Unit = {},
    selectedSet: CollectibleSetModel? = null,
    conditions: List<ConditionModel> = emptyList(),
    onOpenValuationAssistant: ((categoryId: String?, inventoryItemId: String?) -> Unit)? = null,
) {
    if (showSaveDatasetDialog) {
        SaveDatasetDialog(
            existingDatasets = savedDatasets,
            hasActiveSort = sortQuery.isNotBlank(),
            onDismiss = { onShowSaveDatasetDialogChange(false) },
            onSaveNew = { name, includeSort ->
                val filterQuery = removeCascadingFilters(searchQuery)
                viewModel.saveDataset(name, filterQuery, if (includeSort) sortQuery else null)
                coroutineScope.launch { snackbarHostState.showSnackbar("Filter '$name' saved successfully") }
                onShowSaveDatasetDialogChange(false)
            },
            onUpdateExisting = { datasetId, includeSort ->
                val filterQuery = removeCascadingFilters(searchQuery)
                viewModel.updateDataset(datasetId, filterQuery, if (includeSort) sortQuery else null)
                val name = savedDatasets.find { it.id == datasetId }?.name ?: "Filter"
                coroutineScope.launch { snackbarHostState.showSnackbar("Filter '$name' updated successfully") }
                onShowSaveDatasetDialogChange(false)
            },
            currentQuery = removeCascadingFilters(searchQuery),
            sortQuery = sortQuery.takeIf { it.isNotBlank() },
        )
    }

    if (datasetToDelete != null) {
        val onConfirmDelete = {
            viewModel.deleteDataset(datasetToDelete.id)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Dataset deleted")
            }
            onDatasetToDeleteChange(null)
        }
        AlertDialog(
            onDismissRequest = { onDatasetToDeleteChange(null) },
            modifier =
                Modifier.dialogKeyboardShortcuts(
                    onDismiss = { onDatasetToDeleteChange(null) },
                    onConfirm = onConfirmDelete,
                ),
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("Delete Dataset") },
            text = { Text("Are you sure you want to delete '${datasetToDelete.name}'?") },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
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
        val onSaveRename = {
            if (renameText.isNotBlank()) {
                viewModel.renameDataset(datasetToRename.id, renameText.trim())
                onDatasetToRenameChange(null)
            }
        }
        AlertDialog(
            onDismissRequest = { onDatasetToRenameChange(null) },
            modifier =
                Modifier.dialogKeyboardShortcuts(
                    onDismiss = { onDatasetToRenameChange(null) },
                    onConfirm = onSaveRename,
                ),
            shape = RoundedCornerShape(16.dp),
            title = { Text("Rename Dataset") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Dataset Name") },
                    singleLine = true,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                    onSaveRename()
                                    true
                                } else {
                                    false
                                }
                            },
                )
            },
            confirmButton = {
                Button(
                    onClick = onSaveRename,
                    enabled = renameText.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { onDatasetToRenameChange(null) }) { Text("Cancel") }
            },
        )
    }

    val inventoryDatasetExportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetExportLauncher { success, path ->
            if (success && path != null) {
                val fileName = path.substringAfterLast('/').substringAfterLast('\\')
                coroutineScope.launch { snackbarHostState.showSnackbar("Datasets exported to $fileName") }
            }
        }
    val inventoryDatasetImportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetImportLauncher { content ->
            if (content != null) {
                coroutineScope.launch {
                    val count = viewModel.importDatasetsJson(content)
                    snackbarHostState.showSnackbar("Imported $count datasets")
                }
            }
        }

    org.edranor.omnix.feature.catalog.ui.dialogs.ManageDatasetsDialog(
        showDialog = showManageDatasetsDialog,
        savedDatasets = savedDatasets,
        onDismissRequest = { onShowManageDatasetsDialogChange(false) },
        onRenameClick = { dataset ->
            renameText = dataset.name
            onDatasetToRenameChange(dataset)
        },
        onDeleteClick = { dataset -> onDatasetToDeleteChange(dataset) },
        onExportClick = { selectedIds ->
            coroutineScope.launch {
                val json = viewModel.exportDatasetsJson(selectedIds)
                val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                val fileName =
                    if (selectedIds != null && selectedIds.size == 1) {
                        val singleDs = savedDatasets.find { it.id in selectedIds }
                        val sanitized = singleDs?.name?.replace(" ", "_")?.replace(Regex("[^a-zA-Z0-9_-]"), "") ?: "single"
                        "omnix_inventory_dataset_${sanitized}_$timestamp.json"
                    } else {
                        "omnix_inventory_datasets_$timestamp.json"
                    }
                inventoryDatasetExportLauncher(json, fileName)
            }
        },
        onImportClick = {
            inventoryDatasetImportLauncher()
        },
    )

    if (showAdvancedSearch) {
        val nonCascadingQuery = removeCascadingFilters(searchQuery)
        AdvancedSearchDialog(
            initialQuery = nonCascadingQuery,
            onDismissRequest = { onShowAdvancedSearchChange(false) },
            onApplyQuery = { queryStr ->
                viewModel.processIntent(
                    InventoryListViewModel.Intent.SetSearchQuery(queryStr),
                )
                onShowSearchBarChange(true)
            },
            fetchSuggestions = { field, query -> viewModel.getFieldSuggestions(field, query) },
            fetchMatchCount = { query -> viewModel.getMatchCount(query) },
            dynamicDetailFields = dynamicDetails,
            showInventoryFields = true,
            savedFilters = savedDatasets,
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
        val onOpenValuationAction: ((String?, String?) -> Unit)? =
            onOpenValuationAssistant?.let { openAssistant ->
                { catId, invId ->
                    onEditingInventoryItemChange(null)
                    onEditingStatusOverrideChange(null)
                    openAssistant(catId, invId)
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
                onOpenValuationAssistant = onOpenValuationAction,
                viewModel = allocationViewModel,
            )
        } else {
            InventoryAllocationDialog(
                referenceItemId = refItemId,
                inventoryItemId = editingInventoryItem.inventoryItem.id,
                initialStatus = initialStatusForDialog,
                onDismiss = onDismissDialog,
                onViewCatalogItem = onViewCatalogItemAction,
                onOpenValuationAssistant = onOpenValuationAction,
            )
        }
    }

    if (showBulkStatusDialog) {
        var selectedBulkStatus by remember { mutableStateOf(InventoryStatus.OWNED) }
        val onConfirmStatus = {
            onShowBulkStatusDialogChange(false)
            viewModel.bulkUpdateStatus(selectedBulkStatus)
        }
        AlertDialog(
            onDismissRequest = { onShowBulkStatusDialogChange(false) },
            modifier =
                Modifier.dialogKeyboardShortcuts(
                    onDismiss = { onShowBulkStatusDialogChange(false) },
                    onConfirm = onConfirmStatus,
                ),
            shape = RoundedCornerShape(16.dp),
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
                                InventoryStatus.FOR_SALE -> "For Sale"
                                InventoryStatus.SOLD -> "Sold"
                                InventoryStatus.TRADED -> "Traded"
                                InventoryStatus.IN_TRANSIT -> "In Transit"
                                InventoryStatus.DISPOSAL -> "Disposal"
                                InventoryStatus.FOR_SALE_INVALID -> "For Sale (Invalid)"
                                InventoryStatus.RESERVED -> "Reserved"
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
                    onClick = onConfirmStatus,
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
        val onConfirmTransfer = {
            val locId = selectedBulkLocationId
            if (locId != null) {
                onShowBulkTransferLocationDialogChange(false)
                viewModel.bulkUpdateLocation(locId)
            }
        }
        AlertDialog(
            onDismissRequest = { onShowBulkTransferLocationDialogChange(false) },
            modifier =
                Modifier.dialogKeyboardShortcuts(
                    onDismiss = { onShowBulkTransferLocationDialogChange(false) },
                    onConfirm = {
                        if (selectedBulkLocationId != null) {
                            onConfirmTransfer()
                        }
                    },
                ),
            shape = RoundedCornerShape(16.dp),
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
                    onClick = onConfirmTransfer,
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
        val onConfirmBulkDelete = {
            onShowBulkDeleteDialogChange(false)
            viewModel.deleteAllMatchingItems()
        }
        AlertDialog(
            onDismissRequest = { onShowBulkDeleteDialogChange(false) },
            modifier =
                Modifier.dialogKeyboardShortcuts(
                    onDismiss = { onShowBulkDeleteDialogChange(false) },
                    onConfirm = onConfirmBulkDelete,
                ),
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("Remove All Matching Items") },
            text = {
                Text(
                    "Are you sure you want to remove all $totalCount matching items from your inventory/wishlist? " +
                        "This action cannot be undone.",
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmBulkDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove All")
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowBulkDeleteDialogChange(false) }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAcquireLotDialog) {
        var matchingItemsForLot by remember { mutableStateOf<List<InventoryItemDetailsModel>?>(null) }

        androidx.compose.runtime.LaunchedEffect(Unit) {
            val items = viewModel.getAllMatchingItems()
            matchingItemsForLot = items
            if (items.isEmpty()) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("No matching items found in the current view to acquire.")
                }
                onShowAcquireLotDialogChange(false)
            }
        }

        val items = matchingItemsForLot
        if (items != null && items.isNotEmpty()) {
            AcquireInventoryLotDialog(
                items = items,
                selectedSet = selectedSet,
                locations = locations,
                conditions = conditions,
                onDismissRequest = { onShowAcquireLotDialogChange(false) },
                onConfirm = { lot, itemAllocations, locationId, conditionId ->
                    onShowAcquireLotDialogChange(false)
                    viewModel.acquireItemsAsLot(
                        lot = lot,
                        itemAllocations = itemAllocations,
                        conditionId = conditionId,
                        locationId = locationId,
                    )
                },
            )
        }
    }
}
