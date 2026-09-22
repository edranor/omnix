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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog for creating, editing, or viewing inventory item allocations.
 *
 * @param referenceItemId ID of the catalog reference item to allocate or view.
 * @param inventoryItemId Optional ID of an existing inventory item if editing.
 * @param initialStatus Initial inventory status to pre-select.
 * @param onDismiss Callback invoked when the dialog is dismissed or canceled.
 * @param onViewCatalogItem Optional callback to navigate to the catalog item view.
 * @param viewModel ViewModel managing inventory allocation and editing state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAllocationDialog(
    referenceItemId: String,
    inventoryItemId: String? = null,
    initialStatus: InventoryStatus,
    onDismiss: () -> Unit,
    onViewCatalogItem: ((String) -> Unit)? = null,
    viewModel: InventoryAllocationViewModel = koinViewModel<InventoryAllocationViewModel>(),
) {
    val state = viewModel.state.collectAsState()
    val conditions = state.value.conditions
    val locations = state.value.locations

    var selectedStatus by remember(initialStatus) { mutableStateOf(initialStatus) }
    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var currentValueStr by remember { mutableStateOf("") }
    var acquiredFromStr by remember { mutableStateOf("") }
    var soldPriceStr by remember { mutableStateOf("") }
    var soldDateStr by remember { mutableStateOf("") }
    var dispositionNotesStr by remember { mutableStateOf("") }
    var quantityStr by remember { mutableStateOf("1") }
    var selectedLocationId by remember { mutableStateOf<String?>(null) }

    val dynamicValues = remember { mutableStateMapOf<String, String>() }
    var initializedFromEdit by remember(inventoryItemId) { mutableStateOf(false) }

    DisposableEffect(inventoryItemId) {
        onDispose {
            viewModel.processIntent(InventoryAllocationIntent.Reset)
        }
    }

    LaunchedEffect(referenceItemId) {
        viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem(referenceItemId))
    }

    LaunchedEffect(inventoryItemId) {
        if (inventoryItemId != null) {
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(inventoryItemId))
        }
    }

    LaunchedEffect(state.value.editingItem, inventoryItemId) {
        val item = state.value.editingItem
        if (item != null && item.id == inventoryItemId && !initializedFromEdit) {
            selectedStatus = if (initialStatus != item.status) initialStatus else item.status
            selectedConditionId = item.conditionId
            purchasePriceStr = item.purchasePrice?.toString() ?: ""
            currentValueStr = item.currentValue?.toString() ?: ""
            acquiredFromStr = item.acquiredFrom ?: ""
            soldPriceStr = item.soldPrice?.toString() ?: ""
            soldDateStr = item.soldDate ?: ""
            dispositionNotesStr = item.dispositionNotes ?: ""

            dynamicValues.clear()
            val attributesMap = viewModel.parseCustomAttributes(item.customAttributes)
            attributesMap.forEach { (k, v) -> dynamicValues[k] = v }

            val loc = item.locationQuantities.firstOrNull()
            selectedLocationId = loc?.locationId
            quantityStr = loc?.quantity?.toString() ?: "1"

            initializedFromEdit = true
        }
    }

    val saveCompleted = state.value.saveCompleted
    LaunchedEffect(saveCompleted) {
        if (saveCompleted) {
            onDismiss()
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Details", "Item Photos (${state.value.itemImages.size})")

    AlertDialog(
        modifier = if (inventoryItemId != null) Modifier.widthIn(min = 600.dp, max = 800.dp) else Modifier,
        onDismissRequest = onDismiss,
        title = {
            InventoryDialogTitle(
                inventoryItemId = inventoryItemId,
                selectedStatus = selectedStatus,
                selectedTabIndex = selectedTabIndex,
                tabs = tabs,
                onTabSelected = { selectedTabIndex = it },
            )
        },
        text = {
            if (inventoryItemId != null && selectedTabIndex == 1) {
                InventorySpecimenPhotosSection(state = state.value, viewModel = viewModel)
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    InventoryStatusDropdown(
                        selectedStatus = selectedStatus,
                        onStatusSelected = { selectedStatus = it },
                    )

                    InventoryConditionDropdown(
                        conditions = conditions,
                        selectedConditionId = selectedConditionId,
                        onConditionSelected = { selectedConditionId = it },
                    )

                    InventoryDynamicAttributesSection(
                        inventorySchema = state.value.inventorySchema,
                        dynamicValues = dynamicValues,
                    )

                    val isDisposed = selectedStatus == InventoryStatus.SOLD || selectedStatus == InventoryStatus.TRADED
                    val isLocationRequired = selectedStatus != InventoryStatus.WANTED && !isDisposed
                    val isLocationSelected = !selectedLocationId.isNullOrBlank()

                    if (selectedStatus != InventoryStatus.WANTED) {
                        val parsedQty = quantityStr.toIntOrNull()
                        val isQuantityValid =
                            if (selectedStatus != InventoryStatus.WANTED && !isDisposed) {
                                parsedQty != null && parsedQty > 0
                            } else if (isDisposed && isLocationSelected) {
                                parsedQty != null && parsedQty > 0
                            } else {
                                true
                            }

                        InventoryLocationQuantitySection(
                            locations = locations,
                            selectedLocationId = selectedLocationId,
                            onLocationSelected = { selectedLocationId = it },
                            isLocationRequired = isLocationRequired,
                            isLocationSelected = isLocationSelected,
                            quantityStr = quantityStr,
                            onQuantityChange = { quantityStr = it },
                            isQuantityValid = isQuantityValid,
                        )
                    }

                    InventoryFinancialsSection(
                        selectedStatus = selectedStatus,
                        purchasePriceStr = purchasePriceStr,
                        onPurchasePriceChange = { purchasePriceStr = it },
                        currentValueStr = currentValueStr,
                        onCurrentValueChange = { currentValueStr = it },
                        acquiredFromStr = acquiredFromStr,
                        onAcquiredFromChange = { acquiredFromStr = it },
                        isDisposed = isDisposed,
                    )

                    if (isDisposed) {
                        InventoryDispositionSection(
                            selectedStatus = selectedStatus,
                            purchasePriceStr = purchasePriceStr,
                            soldPriceStr = soldPriceStr,
                            onSoldPriceChange = { soldPriceStr = it },
                            soldDateStr = soldDateStr,
                            onSoldDateChange = { soldDateStr = it },
                            dispositionNotesStr = dispositionNotesStr,
                            onDispositionNotesChange = { dispositionNotesStr = it },
                        )
                    }

                    state.value.errorMessage?.let { errorMsg ->
                        Text(
                            text = errorMsg,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (inventoryItemId != null && selectedTabIndex == 1) {
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            } else {
                val isDisposed = selectedStatus == InventoryStatus.SOLD || selectedStatus == InventoryStatus.TRADED
                val isLocationRequired = selectedStatus != InventoryStatus.WANTED && !isDisposed
                val isLocationSelected = !selectedLocationId.isNullOrBlank()
                val parsedQty = quantityStr.toIntOrNull()
                val isQuantityValid =
                    if (selectedStatus != InventoryStatus.WANTED && !isDisposed) {
                        parsedQty != null && parsedQty > 0
                    } else if (isDisposed && isLocationSelected) {
                        parsedQty != null && parsedQty > 0
                    } else {
                        true
                    }
                val isSaveEnabled = (!isLocationRequired || isLocationSelected) && isQuantityValid

                TextButton(
                    enabled = isSaveEnabled,
                    onClick = {
                        val price = purchasePriceStr.toDoubleOrNull()
                        val currVal = currentValueStr.toDoubleOrNull()
                        val acqFrom = acquiredFromStr.takeIf { it.isNotBlank() }
                        val soldVal = soldPriceStr.toDoubleOrNull()
                        val sDate = soldDateStr.takeIf { it.isNotBlank() }
                        val dispNotes = dispositionNotesStr.takeIf { it.isNotBlank() }
                        val qty = quantityStr.toIntOrNull() ?: 1
                        val locationQuantities =
                            if (selectedStatus != InventoryStatus.WANTED) {
                                selectedLocationId?.let { locId ->
                                    val selectedLocName = locations.find { it.id == locId }?.name
                                    listOf(InventoryItemLocationQuantityModel(locId, selectedLocName, qty))
                                } ?: emptyList()
                            } else {
                                emptyList()
                            }

                        coroutineScope.launch {
                            if (inventoryItemId != null) {
                                viewModel.processIntent(
                                    InventoryAllocationIntent.UpdateItem(
                                        inventoryItemId = inventoryItemId,
                                        referenceItemId = referenceItemId,
                                        status = selectedStatus,
                                        conditionId = selectedConditionId,
                                        purchasePrice = price,
                                        acquisitionDate = state.value.editingItem?.acquisitionDate,
                                        customAttributesMap = dynamicValues.toMap(),
                                        locationQuantities = locationQuantities,
                                        currentValue = currVal,
                                        acquiredFrom = acqFrom,
                                        soldPrice = soldVal,
                                        soldDate = sDate,
                                        dispositionNotes = dispNotes,
                                    ),
                                )
                            } else {
                                viewModel.processIntent(
                                    InventoryAllocationIntent.AllocateItem(
                                        referenceItemId = referenceItemId,
                                        status = selectedStatus,
                                        conditionId = selectedConditionId,
                                        purchasePrice = price,
                                        acquisitionDate = null,
                                        customAttributesMap = dynamicValues.toMap(),
                                        locationQuantities = locationQuantities,
                                        currentValue = currVal,
                                        acquiredFrom = acqFrom,
                                        soldPrice = soldVal,
                                        soldDate = sDate,
                                        dispositionNotes = dispNotes,
                                    ),
                                )
                            }
                        }
                    },
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            if (inventoryItemId == null || selectedTabIndex == 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onViewCatalogItem != null && referenceItemId.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onViewCatalogItem(referenceItemId)
                            },
                        ) {
                            Text("View Catalog Item")
                        }
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        },
    )
}

@Composable
private fun InventoryDialogTitle(
    inventoryItemId: String?,
    selectedStatus: InventoryStatus,
    selectedTabIndex: Int,
    tabs: List<String>,
    onTabSelected: (Int) -> Unit,
) {
    if (inventoryItemId != null) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Edit Inventory Item")
            Spacer(Modifier.height(Dimens.paddingSmall))
            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                tabs.forEachIndexed { index, tabTitle ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { onTabSelected(index) },
                        text = { Text(tabTitle) },
                    )
                }
            }
        }
    } else if (selectedStatus == InventoryStatus.WANTED) {
        Text("Add to Wishlist")
    } else {
        Text("Add to Collection")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryStatusDropdown(
    selectedStatus: InventoryStatus,
    onStatusSelected: (InventoryStatus) -> Unit,
) {
    var statusExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = statusExpanded,
        onExpandedChange = { statusExpanded = !statusExpanded },
    ) {
        OutlinedTextField(
            value =
                when (selectedStatus) {
                    InventoryStatus.OWNED -> "Owned"
                    InventoryStatus.WANTED -> "Wanted"
                    InventoryStatus.SOLD -> "Sold"
                    InventoryStatus.TRADED -> "Traded"
                    InventoryStatus.IN_TRANSIT -> "In Transit"
                },
            onValueChange = {},
            readOnly = true,
            label = { Text("Status") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
            modifier =
                Modifier
                    .menuAnchor(
                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                        true,
                    )
                    .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = statusExpanded,
            onDismissRequest = { statusExpanded = false },
        ) {
            InventoryStatus.entries.forEach { status ->
                val label =
                    when (status) {
                        InventoryStatus.OWNED -> "Owned"
                        InventoryStatus.WANTED -> "Wanted"
                        InventoryStatus.SOLD -> "Sold"
                        InventoryStatus.TRADED -> "Traded"
                        InventoryStatus.IN_TRANSIT -> "In Transit"
                    }
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onStatusSelected(status)
                        statusExpanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryConditionDropdown(
    conditions: List<ConditionModel>,
    selectedConditionId: Long?,
    onConditionSelected: (Long?) -> Unit,
) {
    var conditionExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = conditionExpanded,
        onExpandedChange = { conditionExpanded = !conditionExpanded },
    ) {
        OutlinedTextField(
            value =
                conditions.find {
                    it.id == selectedConditionId
                }?.description ?: conditions.find { it.id == selectedConditionId }?.code ?: "Select Condition",
            onValueChange = {},
            readOnly = true,
            label = { Text("Condition (Optional)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionExpanded) },
            modifier =
                Modifier
                    .menuAnchor(
                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                        true,
                    )
                    .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = conditionExpanded,
            onDismissRequest = { conditionExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("None") },
                onClick = {
                    onConditionSelected(null)
                    conditionExpanded = false
                },
            )
            conditions.forEach { condition ->
                DropdownMenuItem(
                    text = { Text(condition.description ?: condition.code) },
                    onClick = {
                        onConditionSelected(condition.id)
                        conditionExpanded = false
                    },
                )
            }
        }
    }
}
