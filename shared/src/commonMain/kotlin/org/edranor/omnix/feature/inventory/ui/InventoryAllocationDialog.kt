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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAllocationDialog(
    referenceItemId: String,
    initialStatus: InventoryStatus,
    onDismiss: () -> Unit,
    viewModel: InventoryAllocationViewModel = koinViewModel<InventoryAllocationViewModel>(),
) {
    val conditions by viewModel.conditions.collectAsState()
    val locations by viewModel.locations.collectAsState()

    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var purchasePriceStr by remember { mutableStateOf("") }
    var quantityStr by remember { mutableStateOf("1") }
    var selectedLocationId by remember { mutableStateOf<String?>(null) }
    var conditionExpanded by remember { mutableStateOf(false) }
    var locationExpanded by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialStatus == InventoryStatus.WANTED) "Add to Wishlist" else "Add to Collection")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                // Condition Dropdown
                ExposedDropdownMenuBox(
                    expanded = conditionExpanded,
                    onExpandedChange = { conditionExpanded = !conditionExpanded },
                ) {
                    OutlinedTextField(
                        value = conditions.find { it.id == selectedConditionId }?.description ?: "Select Condition",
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
                        viewModel.allocateItem(
                            referenceItemId = referenceItemId,
                            status = initialStatus,
                            conditionId = selectedConditionId,
                            purchasePrice = price,
                            acquisitionDate = null,
                            customAttributes = "{}",
                            locationQuantities = locationQuantities,
                        )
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
