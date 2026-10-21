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

package org.edranor.omnix.companion.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationItemInput
import org.edranor.omnix.feature.inventory.domain.LotAllocationMethod
import org.edranor.omnix.feature.inventory.domain.LotAllocationResult
import org.edranor.omnix.feature.inventory.domain.LotDispositionItemInput
import org.edranor.omnix.feature.inventory.domain.LotDispositionSummary
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.LotValuationEngine
import org.edranor.omnix.feature.referencedata.domain.ConditionModel

/**
 * Acquisition dialog for purchasing multiple items, a catalog set, or an auction/dealer lot
 * with pro-rata cost basis distribution.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionAcquireLotDialog(
    items: List<LotAllocationItemInput>,
    initialLotName: String = "",
    initialLotType: LotType = LotType.SET,
    catalogSetId: String? = null,
    conditions: List<ConditionModel> = emptyList(),
    locations: List<LocationModel> = emptyList(),
    initialLocationName: String? = null,
    currency: String = "",
    onConfirm: (
        lot: InventoryLotModel,
        itemAllocations: List<LotAllocationResult>,
        conditionId: Long?,
        locationName: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val resolvedCurrency = remember(currency) { currency.trim().ifEmpty { getDefaultSystemCurrency() } }
    val currencySymbol = remember(resolvedCurrency) { getCurrencySymbol(resolvedCurrency) }
    var lotNameStr by remember { mutableStateOf(initialLotName.ifBlank { "Lot ${getCurrentIsoDate()}" }) }
    var selectedLotType by remember { mutableStateOf(initialLotType) }
    var sellerStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf(getCurrentIsoDate()) }
    var priceStr by remember { mutableStateOf("") }
    var additionalCostStr by remember { mutableStateOf("") }
    var allocationMethod by remember { mutableStateOf(LotAllocationMethod.CATALOG_RATIO) }
    var selectedConditionId by remember { mutableStateOf<Long?>(null) }
    var conditionDropdownExpanded by remember { mutableStateOf(false) }
    var locationStr by remember { mutableStateOf(initialLocationName ?: "New Acquisitions") }
    var locationDropdownExpanded by remember { mutableStateOf(false) }
    var notesStr by remember { mutableStateOf("") }
    var showBreakdown by remember { mutableStateOf(true) }

    val totalPriceNum = priceStr.trim().toDoubleOrNull() ?: 0.0
    val additionalCostNum = additionalCostStr.trim().toDoubleOrNull() ?: 0.0

    val allocations =
        remember(totalPriceNum, additionalCostNum, items, allocationMethod) {
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = totalPriceNum,
                costAdditional = additionalCostNum,
                items = items,
                method = allocationMethod,
            )
        }

    val selectedConditionName =
        remember(selectedConditionId, conditions) {
            conditions.firstOrNull { it.id == selectedConditionId }?.let { "${it.code} - ${it.description ?: ""}" }
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header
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
                                    text = "Acquire Lot / Set",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${items.size} items included",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Lot Title
                    OutlinedTextField(
                        value = lotNameStr,
                        onValueChange = { lotNameStr = it },
                        label = { Text("Lot / Set Name") },
                        placeholder = { Text("e.g. 1935 Jubilee Complete, Spink Lot 101") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Lot Type Chips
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
                            label = { Text("Total Cost ($currencySymbol)") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )

                        OutlinedTextField(
                            value = additionalCostStr,
                            onValueChange = { additionalCostStr = it },
                            label = { Text("Fees / Shipping ($currencySymbol)") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Cost Allocation Strategy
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

                    // Seller & Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = sellerStr,
                            onValueChange = { sellerStr = it },
                            label = { Text("Seller / Auctioneer") },
                            placeholder = { Text("Dealer, Auction, etc.") },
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

                    // Condition Grade Dropdown
                    if (conditions.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = conditionDropdownExpanded,
                            onExpandedChange = { conditionDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = selectedConditionName ?: "Select condition grade (optional)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Default Condition Grade") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionDropdownExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                            )
                            ExposedDropdownMenu(
                                expanded = conditionDropdownExpanded,
                                onDismissRequest = { conditionDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None (Unassigned)") },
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

                    // Cost Allocation Breakdown Preview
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
                                    text = "Allocated Items Breakdown (${items.size})",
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
                                    items.take(8).forEach { item ->
                                        val alloc = allocations.firstOrNull { it.itemId == item.id }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${item.catalogCode?.let { "$it - " } ?: ""}${item.title ?: "Item"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "$currencySymbol${alloc?.totalCostBasis ?: 0.0}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (items.size > 8) {
                                        Text(
                                            text = "+ ${items.size - 8} more items...",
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
                                            text = "$currencySymbol${totalPriceNum + additionalCostNum}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Storage Location Dropdown
                    ExposedDropdownMenuBox(
                        expanded = locationDropdownExpanded,
                        onExpandedChange = { locationDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = locationStr,
                            onValueChange = { locationStr = it },
                            label = { Text("Storage Location") },
                            placeholder = { Text("e.g. New Acquisitions") },
                            singleLine = true,
                            trailingIcon = {
                                if (locations.isNotEmpty()) {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationDropdownExpanded)
                                }
                            },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )

                        if (locations.isNotEmpty()) {
                            ExposedDropdownMenu(
                                expanded = locationDropdownExpanded,
                                onDismissRequest = { locationDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Acquisitions (Default)") },
                                    onClick = {
                                        locationStr = "New Acquisitions"
                                        locationDropdownExpanded = false
                                    },
                                )
                                locations.forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text("${loc.name} (${loc.type})") },
                                        onClick = {
                                            locationStr = loc.name
                                            locationDropdownExpanded = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("None / Unassigned") },
                                    onClick = {
                                        locationStr = ""
                                        locationDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    // Notes
                    OutlinedTextField(
                        value = notesStr,
                        onValueChange = { notesStr = it },
                        label = { Text("Notes (Optional)") },
                        placeholder = { Text("e.g. Purchased at annual bourse, clean mint hinged") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val cleanLotName = lotNameStr.trim().ifBlank { "Lot ${getCurrentIsoDate()}" }
                                val cleanSeller = sellerStr.trim().takeIf { it.isNotBlank() }
                                val cleanDate = dateStr.trim().takeIf { it.isNotBlank() }
                                val cleanNotes = notesStr.trim().takeIf { it.isNotBlank() }
                                val cleanLocation = locationStr.trim().takeIf { it.isNotBlank() }

                                val lot =
                                    InventoryLotModel(
                                        id = generateUuidString(),
                                        name = cleanLotName,
                                        lotType = selectedLotType,
                                        seller = cleanSeller,
                                        acquisitionDate = cleanDate,
                                        acquisitionDateNum = cleanDate?.let { parseDateToNum(it) },
                                        totalCost = totalPriceNum,
                                        costAdditional = additionalCostNum,
                                        currency = resolvedCurrency,
                                        allocationMethod = allocationMethod,
                                        catalogSetId = catalogSetId,
                                        notes = cleanNotes,
                                    )

                                onConfirm(lot, allocations, selectedConditionId, cleanLocation)
                            },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Acquire Lot", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Disposition dialog for selling multiple items, a catalog set, or a lot together
 * with pro-rata proceeds allocation and aggregate gain/loss tracking.
 */
@Composable
fun CompanionDisposeLotDialog(
    items: List<LotDispositionItemInput>,
    currency: String = "",
    onConfirm: (totalProceeds: Double, buyer: String?, soldDate: String?, notes: String?, summary: LotDispositionSummary) -> Unit,
    onDismiss: () -> Unit,
) {
    val resolvedCurrency = remember(currency) { currency.trim().ifEmpty { getDefaultSystemCurrency() } }
    val currencySymbol = remember(resolvedCurrency) { getCurrencySymbol(resolvedCurrency) }
    var proceedsStr by remember { mutableStateOf("") }
    var buyerStr by remember { mutableStateOf("") }
    var soldDateStr by remember { mutableStateOf(getCurrentIsoDate()) }
    var allocationMethod by remember { mutableStateOf(LotAllocationMethod.CATALOG_RATIO) }
    var notesStr by remember { mutableStateOf("") }
    var showBreakdown by remember { mutableStateOf(true) }

    val proceedsNum = proceedsStr.trim().toDoubleOrNull() ?: 0.0

    val summary =
        remember(proceedsNum, items, allocationMethod) {
            LotValuationEngine.allocateDispositionProceeds(
                totalProceeds = proceedsNum,
                items = items,
                method = allocationMethod,
            )
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header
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
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = "Sell Lot / Set",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${items.size} items being sold",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Total Sale Proceeds
                    OutlinedTextField(
                        value = proceedsStr,
                        onValueChange = { proceedsStr = it },
                        label = { Text("Total Sale Proceeds ($currencySymbol)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Proceeds Allocation Strategy
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Proceeds Allocation Method",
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
                                label = { Text("Catalog / Cost Ratio") },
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

                    // Buyer & Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = buyerStr,
                            onValueChange = { buyerStr = it },
                            label = { Text("Buyer / Sold To") },
                            placeholder = { Text("Collector, Auction, etc.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )

                        OutlinedTextField(
                            value = soldDateStr,
                            onValueChange = { soldDateStr = it },
                            label = { Text("Sale Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Realized Gain / Loss Summary Card
                    val isGain = summary.netRealizedGainLoss >= 0
                    val gainColor = if (isGain) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isGain) Color(0xFF2E7D32).copy(alpha = 0.1f) else MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, gainColor.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Cost Basis",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "$currencySymbol${summary.totalCostBasis}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Proceeds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "$currencySymbol${summary.totalRealizedProceeds}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Net Gain/Loss",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val sign = if (isGain) "+" else ""
                                val pct = summary.percentageGainLoss?.let { " ($sign$it%)" } ?: ""
                                Text(
                                    text = "$sign$currencySymbol${summary.netRealizedGainLoss}$pct",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = gainColor,
                                )
                            }
                        }
                    }

                    // Item Proceeds Breakdown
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
                                    text = "Item Proceeds Breakdown (${items.size})",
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
                                    items.take(8).forEach { item ->
                                        val res = summary.items.firstOrNull { it.itemId == item.id }
                                        val itemGain = (res?.realizedGainLoss ?: 0.0) >= 0
                                        val itemGainColor = if (itemGain) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${item.catalogCode?.let { "$it - " } ?: ""}${item.title ?: "Item"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Sold: $currencySymbol${res?.allocatedSoldPrice ?: 0.0}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                val sign = if (itemGain) "+" else ""
                                                Text(
                                                    text = "$sign$currencySymbol${res?.realizedGainLoss ?: 0.0}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = itemGainColor,
                                                )
                                            }
                                        }
                                    }
                                    if (items.size > 8) {
                                        Text(
                                            text = "+ ${items.size - 8} more items...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Notes
                    OutlinedTextField(
                        value = notesStr,
                        onValueChange = { notesStr = it },
                        label = { Text("Disposition Notes (Optional)") },
                        placeholder = { Text("e.g. Sold as lot on eBay / bourse dealer sale") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val cleanBuyer = buyerStr.trim().takeIf { it.isNotBlank() }
                                val cleanDate = soldDateStr.trim().takeIf { it.isNotBlank() }
                                val cleanNotes = notesStr.trim().takeIf { it.isNotBlank() }
                                onConfirm(proceedsNum, cleanBuyer, cleanDate, cleanNotes, summary)
                            },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Sale", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
