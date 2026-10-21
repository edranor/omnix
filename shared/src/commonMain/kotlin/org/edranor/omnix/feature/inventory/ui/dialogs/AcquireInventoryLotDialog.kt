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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.inventory.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationItemInput
import org.edranor.omnix.feature.inventory.domain.LotAllocationMethod
import org.edranor.omnix.feature.inventory.domain.LotAllocationResult
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.LotValuationEngine
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

/**
 * Dialog for purchasing multiple inventory items (or a selected collectible set) as a lump-sum lot,
 * with pro-rata cost basis distribution across items and creation of an [InventoryLotModel].
 *
 * @param items Matching inventory items available for acquisition.
 * @param selectedSet Optional collectible set currently filtered in the inventory view.
 * @param locations Available physical storage locations.
 * @param conditions Available condition grades.
 * @param onDismissRequest Callback invoked when the user dismisses the dialog.
 * @param onConfirm Callback invoked with the created lot, allocated item values, location, and condition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcquireInventoryLotDialog(
    items: List<InventoryItemDetailsModel>,
    selectedSet: CollectibleSetModel? = null,
    locations: List<LocationModel> = emptyList(),
    conditions: List<ConditionModel> = emptyList(),
    onDismissRequest: () -> Unit,
    onConfirm: (
        lot: InventoryLotModel,
        itemAllocations: List<LotAllocationResult>,
        locationId: String?,
        conditionId: Long?,
    ) -> Unit,
) {
    val wantedItems = remember(items) { items.filter { it.inventoryItem.status == InventoryStatus.WANTED } }
    val ownedItems = remember(items) { items.filter { it.inventoryItem.status != InventoryStatus.WANTED } }
    val hasMixedStatus = wantedItems.isNotEmpty() && ownedItems.isNotEmpty()

    var acquireWantedOnly by remember(items) { mutableStateOf(wantedItems.isNotEmpty()) }
    val targetItems =
        remember(acquireWantedOnly, items, wantedItems) {
            if (acquireWantedOnly && wantedItems.isNotEmpty()) wantedItems else items
        }

    val defaultLotName =
        remember(selectedSet) {
            selectedSet?.name?.takeIf { it.isNotBlank() } ?: "Lot ${getCurrentIsoDate()}"
        }
    var lotNameStr by remember(defaultLotName) { mutableStateOf(defaultLotName) }
    var selectedLotType by remember(selectedSet) {
        mutableStateOf(if (selectedSet != null) LotType.SET else LotType.DEALER)
    }

    var priceStr by remember(selectedSet) {
        mutableStateOf(selectedSet?.latestValuationPrice?.let { if (it > 0.0) "$it" else "" } ?: "")
    }
    var additionalCostStr by remember { mutableStateOf("") }
    var allocationMethod by remember { mutableStateOf(LotAllocationMethod.CATALOG_RATIO) }

    var selectedLocationId by remember(locations) { mutableStateOf(locations.firstOrNull()?.id) }
    var locationDropdownExpanded by remember { mutableStateOf(false) }

    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var conditionDropdownExpanded by remember { mutableStateOf(false) }

    var sellerStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(getCurrentIsoDate()) }
    var notesStr by remember { mutableStateOf("") }
    var showBreakdown by remember { mutableStateOf(true) }

    val totalPriceNum = priceStr.trim().toDoubleOrNull() ?: 0.0
    val additionalCostNum = additionalCostStr.trim().toDoubleOrNull() ?: 0.0
    val isPriceValid = priceStr.isBlank() || (priceStr.toDoubleOrNull()?.let { it >= 0.0 } == true)
    val isAdditionalCostValid = additionalCostStr.isBlank() || (additionalCostStr.toDoubleOrNull()?.let { it >= 0.0 } == true)
    val isFormValid = isPriceValid && isAdditionalCostValid && targetItems.isNotEmpty()

    val allocationInputs =
        remember(targetItems) {
            targetItems.map { itm ->
                LotAllocationItemInput(
                    id = itm.inventoryItem.id,
                    title = itm.referenceItem?.title ?: "Item",
                    catalogCode = itm.referenceItem?.catalogCode,
                    catalogPrice = itm.currentValue ?: itm.referenceItem?.details?.get("CatalogPrice")?.toDoubleOrNull(),
                    faceValue = itm.referenceItem?.faceValueNum,
                )
            }
        }

    val allocations =
        remember(totalPriceNum, additionalCostNum, allocationInputs, allocationMethod) {
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = totalPriceNum,
                costAdditional = additionalCostNum,
                items = allocationInputs,
                method = allocationMethod,
            )
        }

    val scrollState = rememberScrollState()

    val handleConfirm = {
        if (isFormValid) {
            val lot =
                InventoryLotModel(
                    id = generateUuidString(),
                    name = lotNameStr.trim().ifBlank { defaultLotName },
                    lotType = selectedLotType,
                    seller = sellerStr.trim().takeIf { it.isNotBlank() },
                    acquisitionDate = dateStr.trim().takeIf { it.isNotBlank() },
                    acquisitionDateNum = parseDateToNum(dateStr.trim()),
                    totalCost = totalPriceNum,
                    costAdditional = additionalCostNum,
                    currency = "USD",
                    allocationMethod = allocationMethod,
                    catalogSetId = selectedSet?.id,
                    catalogSetName = selectedSet?.name,
                    notes = notesStr.trim().takeIf { it.isNotBlank() },
                )
            onConfirm(lot, allocations, selectedLocationId, selectedConditionId)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier =
            Modifier
                .widthIn(min = 520.dp, max = 640.dp)
                .dialogKeyboardShortcuts(
                    onDismiss = onDismissRequest,
                    onConfirm = handleConfirm,
                ),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column {
                        Text(
                            text = if (selectedSet != null) "Acquire Set as Lot: ${selectedSet.name}" else "Purchase Items as Lot",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${targetItems.size} items to acquire (${items.size} matching in view)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDismissRequest, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Mixed Status Scope Toggle
                if (hasMixedStatus) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Scope: View contains ${wantedItems.size} Wanted and ${ownedItems.size} Owned/Other items.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = acquireWantedOnly,
                                    onClick = { acquireWantedOnly = true },
                                    label = { Text("Wanted Only (${wantedItems.size})") },
                                    modifier = Modifier.weight(1f),
                                )
                                FilterChip(
                                    selected = !acquireWantedOnly,
                                    onClick = { acquireWantedOnly = false },
                                    label = { Text("All Items (${items.size})") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Lot Name
                OutlinedTextField(
                    value = lotNameStr,
                    onValueChange = { lotNameStr = it },
                    label = { Text("Lot / Set Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Lot Classification
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Lot Classification",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LotType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedLotType == type,
                                onClick = { selectedLotType = type },
                                label = { Text(type.name, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                // Price & Additional Costs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Total Cost ($)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        isError = !isPriceValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedTextField(
                        value = additionalCostStr,
                        onValueChange = { additionalCostStr = it },
                        label = { Text("Fees / Shipping ($)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        isError = !isAdditionalCostValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Allocation Method
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Cost Allocation Method",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = allocationMethod == LotAllocationMethod.CATALOG_RATIO,
                            onClick = { allocationMethod = LotAllocationMethod.CATALOG_RATIO },
                            label = { Text("Catalog Ratio") },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = allocationMethod == LotAllocationMethod.EQUAL_SPLIT,
                            onClick = { allocationMethod = LotAllocationMethod.EQUAL_SPLIT },
                            label = { Text("Equal Split") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Target Storage Location Dropdown
                if (locations.isNotEmpty()) {
                    val selectedLocName = locations.firstOrNull { it.id == selectedLocationId }?.name ?: "None"
                    ExposedDropdownMenuBox(
                        expanded = locationDropdownExpanded,
                        onExpandedChange = { locationDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedLocName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assign Storage Location (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = locationDropdownExpanded,
                            onDismissRequest = { locationDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (Keep Current)") },
                                onClick = {
                                    selectedLocationId = null
                                    locationDropdownExpanded = false
                                },
                            )
                            locations.forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text(loc.name) },
                                    onClick = {
                                        selectedLocationId = loc.id
                                        locationDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Target Condition Grade Dropdown
                if (conditions.isNotEmpty()) {
                    val selectedCondName =
                        conditions.firstOrNull { it.id == selectedConditionId }?.let { "${it.code} - ${it.description ?: ""}" }
                            ?: "None (Keep Current)"
                    ExposedDropdownMenuBox(
                        expanded = conditionDropdownExpanded,
                        onExpandedChange = { conditionDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedCondName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assign Condition Grade (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = conditionDropdownExpanded,
                            onDismissRequest = { conditionDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (Keep Current)") },
                                onClick = {
                                    selectedConditionId = null
                                    conditionDropdownExpanded = false
                                },
                            )
                            conditions.forEach { cond ->
                                DropdownMenuItem(
                                    text = { Text("${cond.code} - ${cond.description ?: ""}") },
                                    onClick = {
                                        selectedConditionId = cond.id
                                        conditionDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Seller & Acquisition Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = sellerStr,
                        onValueChange = { sellerStr = it },
                        label = { Text("Seller / Dealer") },
                        placeholder = { Text("Provenance / Source") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Acquisition Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Allocation Breakdown Preview
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showBreakdown = !showBreakdown },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Allocated Items Breakdown (${targetItems.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = if (showBreakdown) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        AnimatedVisibility(visible = showBreakdown) {
                            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                targetItems.take(8).forEach { item ->
                                    val alloc = allocations.firstOrNull { it.itemId == item.inventoryItem.id }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val displayCode = item.referenceItem?.catalogCode
                                        val displayTitle = item.referenceItem?.title ?: "Item"
                                        Text(
                                            text = "${displayCode?.let { "$it - " } ?: ""}$displayTitle",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "$${alloc?.totalCostBasis ?: 0.0}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                if (targetItems.size > 8) {
                                    Text(
                                        text = "+ ${targetItems.size - 8} more items...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Total Cost Basis", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "$${totalPriceNum + additionalCostNum}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleConfirm,
                enabled = isFormValid,
            ) {
                Text("Acquire Lot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
