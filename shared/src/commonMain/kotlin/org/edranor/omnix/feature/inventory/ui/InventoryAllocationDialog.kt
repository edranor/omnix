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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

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
    var statusExpanded by remember { mutableStateOf(false) }

    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var currentValueStr by remember { mutableStateOf("") }
    var acquiredFromStr by remember { mutableStateOf("") }
    var soldPriceStr by remember { mutableStateOf("") }
    var soldDateStr by remember { mutableStateOf("") }
    var dispositionNotesStr by remember { mutableStateOf("") }
    var quantityStr by remember { mutableStateOf("1") }
    var selectedLocationId by remember { mutableStateOf<String?>(null) }
    var conditionExpanded by remember { mutableStateOf(false) }
    var locationExpanded by remember { mutableStateOf(false) }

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
            if (initialStatus != item.status) {
                selectedStatus = initialStatus
            } else {
                selectedStatus = item.status
            }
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
            if (inventoryItemId != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Edit Inventory Item")
                    Spacer(Modifier.height(Dimens.paddingSmall))
                    PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                        tabs.forEachIndexed { index, tabTitle ->
                            Tab(
                                selected = selectedTabIndex == index,
                                onClick = { selectedTabIndex = index },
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
        },
        text = {
            if (inventoryItemId != null && selectedTabIndex == 1) {
                Column(
                    modifier = Modifier.fillMaxWidth().height(480.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    val catalogItem = state.value.catalogItem
                    val refImagePath = catalogItem?.primaryImage?.takeIf { it.isNotBlank() } ?: catalogItem?.images?.firstOrNull { it.isNotBlank() }
                    if (catalogItem != null && refImagePath != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                ) {
                                    org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                        item = catalogItem,
                                        imagePath = refImagePath,
                                        onLoadImageBlob = viewModel::loadImageBlob,
                                        enableHoverZoom = false,
                                        enableLightbox = true,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Catalog Reference Photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        catalogItem.title ?: "Official Stock Image",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "Click to inspect standard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        org.edranor.omnix.feature.catalog.ui.EditImagesTab(
                            itemImages = state.value.itemImages,
                            onAddImage = { imageData ->
                                viewModel.processIntent(InventoryAllocationIntent.AddImage(imageData))
                            },
                            onSetPrimaryImage = { imageId ->
                                viewModel.processIntent(InventoryAllocationIntent.SetPrimaryImage(imageId))
                            },
                            onDeleteImage = { imageId ->
                                viewModel.processIntent(InventoryAllocationIntent.DeleteImage(imageId))
                            },
                            onCaptionChange = { imageId, caption ->
                                viewModel.processIntent(InventoryAllocationIntent.UpdateImageCaption(imageId, caption))
                            },
                            onReorderImages = { ids ->
                                viewModel.processIntent(InventoryAllocationIntent.ReorderImages(ids))
                            },
                            imageBackground = "white",
                        )
                    }
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    // Status Dropdown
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
                                Modifier.menuAnchor(
                                    androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    true,
                                ).fillMaxWidth(),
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
                                        selectedStatus = status
                                        statusExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    // Condition Dropdown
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
                                Modifier.menuAnchor(
                                    androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    true,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = conditionExpanded,
                            onDismissRequest = { conditionExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    selectedConditionId = null
                                    conditionExpanded = false
                                },
                            )
                            conditions.forEach { condition ->
                                DropdownMenuItem(
                                    text = { Text(condition.description ?: condition.code) },
                                    onClick = {
                                        selectedConditionId = condition.id
                                        conditionExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    val coreExcluded =
                        setOf(
                            "condition",
                            "condition_code",
                            "condition code",
                            "condition_name",
                            "condition name",
                            "condition_description",
                            "location",
                            "quantity",
                            "qty",
                            "inventory_status",
                            "status",
                            "purchase_price",
                            "price",
                            "acquisition_date",
                            "date",
                            "current_value",
                            "current value",
                            "acquired_from",
                            "acquired from",
                            "vendor",
                            "source",
                            "sold_price",
                            "sold price",
                            "sold_date",
                            "sold date",
                            "disposition_notes",
                            "disposition notes",
                            "realized_gain_loss",
                            "unrealized_gain_loss",
                        )

                    val dynamicSchemaFields =
                        state.value.inventorySchema.filter { field ->
                            val mapping = field.core_mapping?.lowercase()?.trim()
                            val name = field.name.lowercase().trim()
                            mapping !in coreExcluded && name !in coreExcluded
                        }

                    dynamicSchemaFields.forEach { field ->
                        val currentValue =
                            dynamicValues[field.name]
                                ?: dynamicValues.entries.firstOrNull { it.key.equals(field.name, ignoreCase = true) }?.value
                        when (field.type) {
                            org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST -> {
                                var expanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = expanded,
                                    onExpandedChange = { expanded = !expanded },
                                ) {
                                    OutlinedTextField(
                                        value = currentValue ?: "Select ${field.label ?: field.name}",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(field.label ?: field.name) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                        modifier =
                                            Modifier.menuAnchor(
                                                androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                true,
                                            ).fillMaxWidth(),
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("None") },
                                            onClick = {
                                                val existingKey =
                                                    dynamicValues.keys.firstOrNull {
                                                        it.equals(
                                                            field.name,
                                                            ignoreCase = true,
                                                        )
                                                    }
                                                if (existingKey != null) {
                                                    dynamicValues.remove(existingKey)
                                                }
                                                expanded = false
                                            },
                                        )
                                        field.allowed_values?.forEach { value ->
                                            DropdownMenuItem(
                                                text = { Text(value) },
                                                onClick = {
                                                    val existingKey =
                                                        dynamicValues.keys.firstOrNull {
                                                            it.equals(
                                                                field.name,
                                                                ignoreCase = true,
                                                            )
                                                        }
                                                    if (existingKey != null && existingKey != field.name) {
                                                        dynamicValues.remove(existingKey)
                                                    }
                                                    dynamicValues[field.name] = value
                                                    expanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                OutlinedTextField(
                                    value = currentValue ?: "",
                                    onValueChange = { newValue ->
                                        val existingKey = dynamicValues.keys.firstOrNull { it.equals(field.name, ignoreCase = true) }
                                        if (existingKey != null && existingKey != field.name) {
                                            dynamicValues.remove(existingKey)
                                        }
                                        dynamicValues[field.name] = newValue
                                    },
                                    label = { Text(field.label ?: field.name) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // If adding to collection, ask for Location and Quantity
                    val isDisposed = selectedStatus == InventoryStatus.SOLD || selectedStatus == InventoryStatus.TRADED
                    val isLocationRequired = selectedStatus != InventoryStatus.WANTED && !isDisposed
                    val isLocationSelected = !selectedLocationId.isNullOrBlank()

                    if (selectedStatus != InventoryStatus.WANTED) {
                        ExposedDropdownMenuBox(
                            expanded = locationExpanded,
                            onExpandedChange = { locationExpanded = !locationExpanded },
                        ) {
                            OutlinedTextField(
                                value = locations.find { it.id == selectedLocationId }?.let { it.fullPath ?: it.name } ?: "Select Location",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isLocationRequired) "Location *" else "Location (Optional)") },
                                isError = isLocationRequired && !isLocationSelected,
                                supportingText =
                                    if (isLocationRequired && !isLocationSelected) {
                                        { Text("Location is required") }
                                    } else {
                                        null
                                    },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                                modifier =
                                    Modifier.menuAnchor(
                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        true,
                                    ).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = locationExpanded,
                                onDismissRequest = { locationExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None") },
                                    onClick = {
                                        selectedLocationId = null
                                        locationExpanded = false
                                    },
                                )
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

                        val parsedQty = quantityStr.toIntOrNull()
                        val isQuantityValid =
                            if (selectedStatus != InventoryStatus.WANTED && !isDisposed) {
                                parsedQty != null && parsedQty > 0
                            } else if (isDisposed && isLocationSelected) {
                                parsedQty != null && parsedQty > 0
                            } else {
                                true
                            }

                        OutlinedTextField(
                            value = quantityStr,
                            onValueChange = { quantityStr = it },
                            label = { Text("Quantity") },
                            isError = !isQuantityValid,
                            supportingText =
                                if (!isQuantityValid) {
                                    { Text("Quantity must be greater than 0") }
                                } else {
                                    null
                                },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Financials (Purchase Price & Current Value)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        OutlinedTextField(
                            value = purchasePriceStr,
                            onValueChange = { purchasePriceStr = it },
                            label = { Text(if (selectedStatus == InventoryStatus.WANTED) "Max Price" else "Purchase Price") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )

                        OutlinedTextField(
                            value = currentValueStr,
                            onValueChange = { currentValueStr = it },
                            label = { Text("Current Value") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val purchaseVal = purchasePriceStr.toDoubleOrNull()
                    val currentVal = currentValueStr.toDoubleOrNull()
                    if (purchaseVal != null && currentVal != null && !isDisposed) {
                        val unrealized = currentVal - purchaseVal
                        val isGain = unrealized >= 0
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Unrealized Gain / Loss:",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    "${if (isGain) "+" else ""}${((unrealized * 100).roundToInt() / 100.0)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = acquiredFromStr,
                        onValueChange = { acquiredFromStr = it },
                        label = { Text("Acquired From (Vendor / Source)") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Realized Disposition Fields (SOLD / TRADED)
                    if (isDisposed) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            if (selectedStatus == InventoryStatus.TRADED) "Trade Disposition" else "Sale Disposition",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        OutlinedTextField(
                            value = soldPriceStr,
                            onValueChange = { soldPriceStr = it },
                            label = {
                                Text(
                                    if (selectedStatus == InventoryStatus.TRADED) "Trade Credit / Realized Value" else "Sold Price",
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val soldVal = soldPriceStr.toDoubleOrNull()
                        if (purchaseVal != null && soldVal != null) {
                            val realized = soldVal - purchaseVal
                            val isGain = realized >= 0
                            Surface(
                                color = if (isGain) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Realized Gain / Loss:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "${if (isGain) "+" else ""}${((realized * 100).roundToInt() / 100.0)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = soldDateStr,
                            onValueChange = { soldDateStr = it },
                            label = {
                                Text(
                                    if (selectedStatus == InventoryStatus.TRADED) "Trade Date (YYYY-MM-DD)" else "Sold Date (YYYY-MM-DD)",
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = dispositionNotesStr,
                            onValueChange = { dispositionNotesStr = it },
                            label = {
                                Text(
                                    if (selectedStatus == InventoryStatus.TRADED) "Trade Details / Counterparty" else "Buyer / Disposition Notes",
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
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
