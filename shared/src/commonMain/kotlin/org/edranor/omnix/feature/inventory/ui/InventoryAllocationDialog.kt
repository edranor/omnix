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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.window.DialogProperties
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
 * @param onViewInInventory Optional callback to navigate to the inventory item view.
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
    onViewInInventory: ((String) -> Unit)? = null,
    viewModel: InventoryAllocationViewModel = koinViewModel<InventoryAllocationViewModel>(),
) {
    val state = viewModel.state.collectAsState()
    val conditions = state.value.conditions
    val locations = state.value.locations

    var selectedStatus by remember(initialStatus) { mutableStateOf(initialStatus) }
    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var currency by remember { mutableStateOf(state.value.baseCurrency) }
    var userModifiedCurrency by remember(inventoryItemId) { mutableStateOf(false) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var costAdditionalStr by remember { mutableStateOf("") }
    var originalPurchasePriceStr by remember { mutableStateOf("") }
    var originalCurrencyStr by remember { mutableStateOf("") }
    var acquisitionDateStr by remember { mutableStateOf("") }
    var currentValueStr by remember { mutableStateOf("") }
    var acquiredFromStr by remember { mutableStateOf("") }
    var soldPriceStr by remember { mutableStateOf("") }
    var soldDateStr by remember { mutableStateOf("") }
    var soldToStr by remember { mutableStateOf("") }
    var dispositionNotesStr by remember { mutableStateOf("") }
    var certServiceStr by remember { mutableStateOf("") }
    var certNumberStr by remember { mutableStateOf("") }
    var certGradeStr by remember { mutableStateOf("") }
    var certUrlStr by remember { mutableStateOf("") }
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

    LaunchedEffect(state.value.baseCurrency, state.value.currencies) {
        if (inventoryItemId == null && !userModifiedCurrency) {
            val effectiveBase =
                state.value.baseCurrency.takeIf { it.isNotBlank() }
                    ?: state.value.currencies.firstOrNull()
            if (effectiveBase != null) {
                currency = effectiveBase
            }
        }
    }

    LaunchedEffect(state.value.editingItem, inventoryItemId) {
        val item = state.value.editingItem
        if (item != null && item.id == inventoryItemId && !initializedFromEdit) {
            selectedStatus = if (initialStatus != item.status) initialStatus else item.status
            selectedConditionId = item.conditionId
            currency = item.financialDetails?.currency ?: state.value.baseCurrency
            purchasePriceStr = item.financialDetails?.purchasePrice?.toString() ?: ""
            costAdditionalStr = item.financialDetails?.costAdditional?.takeIf { it > 0.0 }?.toString() ?: ""
            originalPurchasePriceStr = item.financialDetails?.originalPurchasePrice?.toString() ?: ""
            originalCurrencyStr = item.financialDetails?.originalCurrency ?: ""
            acquisitionDateStr = item.acquisitionDate ?: ""
            currentValueStr = item.financialDetails?.currentValue?.toString() ?: ""
            acquiredFromStr = item.acquiredFrom ?: ""
            soldPriceStr = item.financialDetails?.soldPrice?.toString() ?: ""
            soldDateStr = item.soldDate ?: ""
            soldToStr = item.soldTo ?: ""
            dispositionNotesStr = item.dispositionNotes ?: ""

            certServiceStr = item.certification?.service ?: ""
            certNumberStr = item.certification?.certNumber ?: ""
            certGradeStr = item.certification?.grade ?: ""
            certUrlStr = item.certification?.url ?: ""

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
    val tabs =
        buildList {
            add("Details")
            add("Financials")
            add("Certification")
            add("Item Photos (${state.value.itemImages.size})")
            if (inventoryItemId != null) {
                val notesLabel = if (state.value.notes.isNotEmpty()) "Notes (${state.value.notes.size})" else "Notes"
                add(notesLabel)
            }
        }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(min = 720.dp, max = 1100.dp),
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
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(500.dp),
            ) {
                val isPhotosTab = selectedTabIndex == 3
                val isNotesTab = inventoryItemId != null && selectedTabIndex == 4
                if (isPhotosTab) {
                    InventorySpecimenPhotosSection(
                        state = state.value,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (isNotesTab) {
                    org.edranor.omnix.feature.notes.ui.NotesTimelineSection(
                        notes = state.value.notes,
                        targetItemId = inventoryItemId ?: "",
                        onSaveNote = { viewModel.processIntent(InventoryAllocationIntent.SaveNote(it)) },
                        onDeleteNote = { viewModel.processIntent(InventoryAllocationIntent.DeleteNote(it)) },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        when (selectedTabIndex) {
                            0 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                ) {
                                    InventoryStatusDropdown(
                                        selectedStatus = selectedStatus,
                                        onStatusSelected = { selectedStatus = it },
                                        modifier = Modifier.weight(1f),
                                    )

                                    InventoryConditionDropdown(
                                        conditions = conditions,
                                        selectedConditionId = selectedConditionId,
                                        onConditionSelected = { selectedConditionId = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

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
                            }
                            1 -> {
                                val isDisposed = selectedStatus == InventoryStatus.SOLD || selectedStatus == InventoryStatus.TRADED
                                InventoryFinancialsSection(
                                    selectedStatus = selectedStatus,
                                    purchasePriceStr = purchasePriceStr,
                                    onPurchasePriceChange = { purchasePriceStr = it },
                                    currentValueStr = currentValueStr,
                                    onCurrentValueChange = { currentValueStr = it },
                                    acquiredFromStr = acquiredFromStr,
                                    onAcquiredFromChange = { acquiredFromStr = it },
                                    isDisposed = isDisposed,
                                    currency = currency,
                                    onCurrencyChange = {
                                        currency = it
                                        userModifiedCurrency = true
                                    },
                                    currencies = state.value.currencies,
                                    costAdditionalStr = costAdditionalStr,
                                    onCostAdditionalChange = { costAdditionalStr = it },
                                    originalPurchasePriceStr = originalPurchasePriceStr,
                                    onOriginalPurchasePriceChange = { originalPurchasePriceStr = it },
                                    originalCurrencyStr = originalCurrencyStr,
                                    onOriginalCurrencyChange = { originalCurrencyStr = it },
                                    acquisitionDateStr = acquisitionDateStr,
                                    onAcquisitionDateChange = { acquisitionDateStr = it },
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
                                        costAdditionalStr = costAdditionalStr,
                                        soldToStr = soldToStr,
                                        onSoldToChange = { soldToStr = it },
                                    )
                                }
                            }
                            2 -> {
                                InventoryCertificationSection(
                                    certService = certServiceStr,
                                    onCertServiceChange = { certServiceStr = it },
                                    certNumber = certNumberStr,
                                    onCertNumberChange = { certNumberStr = it },
                                    certGrade = certGradeStr,
                                    onCertGradeChange = { certGradeStr = it },
                                    certUrl = certUrlStr,
                                    onCertUrlChange = { certUrlStr = it },
                                    certificationServices = state.value.certificationServices,
                                )
                            }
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
            }
        },
        confirmButton = {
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
                    val costAdd = costAdditionalStr.toDoubleOrNull()
                    val origPrice = originalPurchasePriceStr.toDoubleOrNull()
                    val origCurr = originalCurrencyStr.takeIf { it.isNotBlank() }
                    val acqDate = acquisitionDateStr.takeIf { it.isNotBlank() }
                    val currVal = currentValueStr.toDoubleOrNull()
                    val acqFrom = acquiredFromStr.takeIf { it.isNotBlank() }
                    val soldVal = soldPriceStr.toDoubleOrNull()
                    val sDate = soldDateStr.takeIf { it.isNotBlank() }
                    val sTo = soldToStr.takeIf { it.isNotBlank() }
                    val dispNotes = dispositionNotesStr.takeIf { it.isNotBlank() }
                    val cService = certServiceStr.takeIf { it.isNotBlank() }
                    val cNumber = certNumberStr.takeIf { it.isNotBlank() }
                    val cGrade = certGradeStr.takeIf { it.isNotBlank() }
                    val cUrl = certUrlStr.takeIf { it.isNotBlank() }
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
                                    acquisitionDate = acqDate,
                                    customAttributesMap = dynamicValues.toMap(),
                                    locationQuantities = locationQuantities,
                                    currentValue = currVal,
                                    acquiredFrom = acqFrom,
                                    soldPrice = soldVal,
                                    soldDate = sDate,
                                    dispositionNotes = dispNotes,
                                    currency = currency,
                                    costAdditional = costAdd,
                                    originalPurchasePrice = origPrice,
                                    originalCurrency = origCurr,
                                    soldTo = sTo,
                                    certService = cService,
                                    certNumber = cNumber,
                                    certGrade = cGrade,
                                    certUrl = cUrl,
                                ),
                            )
                        } else {
                            viewModel.processIntent(
                                InventoryAllocationIntent.AllocateItem(
                                    referenceItemId = referenceItemId,
                                    status = selectedStatus,
                                    conditionId = selectedConditionId,
                                    purchasePrice = price,
                                    acquisitionDate = acqDate,
                                    customAttributesMap = dynamicValues.toMap(),
                                    locationQuantities = locationQuantities,
                                    currentValue = currVal,
                                    acquiredFrom = acqFrom,
                                    soldPrice = soldVal,
                                    soldDate = sDate,
                                    dispositionNotes = dispNotes,
                                    currency = currency,
                                    costAdditional = costAdd,
                                    originalPurchasePrice = origPrice,
                                    originalCurrency = origCurr,
                                    soldTo = sTo,
                                    certService = cService,
                                    certNumber = cNumber,
                                    certGrade = cGrade,
                                    certUrl = cUrl,
                                ),
                            )
                        }
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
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
                if (onViewInInventory != null && !inventoryItemId.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onViewInInventory(inventoryItemId)
                        },
                    ) {
                        Text("View in Inventory")
                    }
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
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
    val titleText =
        when {
            inventoryItemId != null -> "Edit Inventory Item"
            selectedStatus == InventoryStatus.WANTED -> "Add to Wishlist"
            else -> "Add to Collection"
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(titleText)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryStatusDropdown(
    selectedStatus: InventoryStatus,
    onStatusSelected: (InventoryStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var statusExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = statusExpanded,
        onExpandedChange = { statusExpanded = !statusExpanded },
        modifier = modifier,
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
    modifier: Modifier = Modifier,
) {
    var conditionExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = conditionExpanded,
        onExpandedChange = { conditionExpanded = !conditionExpanded },
        modifier = modifier,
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
