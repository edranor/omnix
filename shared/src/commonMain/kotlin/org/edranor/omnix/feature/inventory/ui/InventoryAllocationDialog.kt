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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAllocationDialog(
    referenceItemId: String,
    inventoryItemId: String? = null,
    initialStatus: InventoryStatus,
    onDismiss: () -> Unit,
    viewModel: InventoryAllocationViewModel = koinViewModel<InventoryAllocationViewModel>(),
) {
    val state = viewModel.state.collectAsState()
    val conditions = state.value.conditions
    val locations = state.value.locations

    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var quantityStr by remember { mutableStateOf("1") }
    var selectedLocationId by remember { mutableStateOf<String?>(null) }
    var conditionExpanded by remember { mutableStateOf(false) }
    var locationExpanded by remember { mutableStateOf(false) }

    val dynamicValues = remember { mutableStateMapOf<String, String>() }
    var initializedFromEdit by remember { mutableStateOf(false) }

    LaunchedEffect(referenceItemId) {
        viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem(referenceItemId))
    }

    LaunchedEffect(inventoryItemId) {
        if (inventoryItemId != null) {
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(inventoryItemId))
        }
    }

    LaunchedEffect(state.value.editingItem) {
        val item = state.value.editingItem
        if (item != null && !initializedFromEdit) {
            selectedConditionId = item.conditionId
            purchasePriceStr = item.purchasePrice?.toString() ?: ""

            val attributesMap = viewModel.parseCustomAttributes(item.customAttributes)
            attributesMap.forEach { (k, v) -> dynamicValues[k] = v }

            val loc = item.locationQuantities.firstOrNull()
            selectedLocationId = loc?.locationId
            quantityStr = loc?.quantity?.toString() ?: "1"

            initializedFromEdit = true
        }
    }

    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (inventoryItemId != null) {
                    "Edit Inventory Item"
                } else if (initialStatus == InventoryStatus.WANTED) {
                    "Add to Wishlist"
                } else {
                    "Add to Collection"
                },
            )
        },
        text = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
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

                state.value.inventorySchema.forEach { field ->
                    when (field.type) {
                        org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST -> {
                            var expanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded },
                            ) {
                                OutlinedTextField(
                                    value = dynamicValues[field.name] ?: "Select ${field.label ?: field.name}",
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
                                            dynamicValues.remove(field.name)
                                            expanded = false
                                        },
                                    )
                                    field.allowed_values?.forEach { value ->
                                        DropdownMenuItem(
                                            text = { Text(value) },
                                            onClick = {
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
                                value = dynamicValues[field.name] ?: "",
                                onValueChange = { dynamicValues[field.name] = it },
                                label = { Text(field.label ?: field.name) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Price Input
                OutlinedTextField(
                    value = purchasePriceStr,
                    onValueChange = { purchasePriceStr = it },
                    label = { Text(if (initialStatus == InventoryStatus.WANTED) "Max Price" else "Purchase Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                // If adding to collection, ask for Location and Quantity
                if (initialStatus != InventoryStatus.WANTED) {
                    ExposedDropdownMenuBox(
                        expanded = locationExpanded,
                        onExpandedChange = { locationExpanded = !locationExpanded },
                    ) {
                        OutlinedTextField(
                            value = locations.find { it.id == selectedLocationId }?.name ?: "Select Location",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Location (Optional)") },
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
                                    text = { Text(location.name) },
                                    onClick = {
                                        selectedLocationId = location.id
                                        locationExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = quantityStr,
                        onValueChange = { quantityStr = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val price = purchasePriceStr.toDoubleOrNull()
                    val qty = quantityStr.toIntOrNull() ?: 1
                    val locationQuantities =
                        selectedLocationId?.let { locId ->
                            val selectedLocName = locations.find { it.id == locId }?.name
                            listOf(InventoryItemLocationQuantityModel(locId, selectedLocName, qty))
                        } ?: emptyList()

                    coroutineScope.launch {
                        if (inventoryItemId != null) {
                            viewModel.processIntent(
                                InventoryAllocationIntent.UpdateItem(
                                    inventoryItemId = inventoryItemId,
                                    referenceItemId = referenceItemId,
                                    status = state.value.editingItem?.status ?: initialStatus,
                                    conditionId = selectedConditionId,
                                    purchasePrice = price,
                                    acquisitionDate = null,
                                    customAttributesMap = dynamicValues.toMap(),
                                    locationQuantities = locationQuantities,
                                ),
                            )
                        } else {
                            viewModel.processIntent(
                                InventoryAllocationIntent.AllocateItem(
                                    referenceItemId = referenceItemId,
                                    status = initialStatus,
                                    conditionId = selectedConditionId,
                                    purchasePrice = price,
                                    acquisitionDate = null,
                                    customAttributesMap = dynamicValues.toMap(),
                                    locationQuantities = locationQuantities,
                                ),
                            )
                        }
                        onDismiss()
                    }
                },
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
