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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState

/**
 * Tab 1: 80/20 Triage Queue surfacing unvalued high-cost, below-melt, stale, and bulk-floor candidates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun ValuationTriageTab(
    triageItems: List<TriageItem>,
    onApplyMeltFloor: (TriageItem) -> Unit,
    onOpenReferenceItem: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<TriageCategory?>(null) }
    val counts = remember(triageItems) { TriageCategory.entries.associateWith { c -> triageItems.count { it.category == c } } }
    val filtered =
        remember(triageItems, selectedCategory) {
            if (selectedCategory == null) triageItems else triageItems.filter { it.category == selectedCategory }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All (${triageItems.size})") },
            )
            TriageCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text("${cat.displayLabel} (${counts[cat] ?: 0})") },
                )
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = "No items require attention in this triage bucket.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { "${it.category.name}_${it.inventoryItemId}" }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.catalogCode?.let { "[$it] " }.orEmpty()}${item.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${item.category.displayLabel} • ${item.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.category == TriageCategory.BELOW_MELT && item.suggestedFloorValue != null) {
                                    FilledTonalButton(onClick = { onApplyMeltFloor(item) }) {
                                        Text("Apply Melt")
                                    }
                                }
                                TextButton(onClick = { onOpenReferenceItem(item.referenceItemId) }) {
                                    Text("Inspect")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 2: Realization % & Bulk-Floor Rules editor paired with a safe Pre-Flight Batch Apply preview.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
internal fun ValuationRulesBatchTab(
    state: ValuationToolsUiState,
    onSaveRule: (ValuationRuleModel) -> Unit,
    onDeleteRule: (String) -> Unit,
    onApplyAllApplicable: () -> Unit,
) {
    var showAddRule by remember { mutableStateOf(false) }
    val applicable = remember(state.batchPreviewItems) { state.batchPreviewItems.filter { it.isApplicable } }
    val skipped = remember(state.batchPreviewItems) { state.batchPreviewItems.filter { it.skippedReason != null } }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Valuation Rules (${state.rules.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { showAddRule = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rule")
                }
                Button(
                    enabled = applicable.isNotEmpty(),
                    onClick = onApplyAllApplicable,
                ) {
                    Text("Apply ${applicable.size} Updates")
                }
            }
        }

        if (state.protectedStorefrontCount > 0) {
            Text(
                text = "Safeguard active: ${state.protectedStorefrontCount} item(s) with ACTIVE/RESERVED/QUEUED Storefront listings and all locked items are automatically skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.rules, key = { it.id }) { rule ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            val detail =
                                when (rule.ruleType) {
                                    ValuationRuleType.CATALOG_PERCENTAGE ->
                                        "${((rule.multiplier ?: 0.0) * 100).toInt()}% of Catalog"
                                    ValuationRuleType.BULK_FLOOR ->
                                        "Bulk Floor: ${rule.currencyCode} ${formatTwoDecimals(rule.fixedFloorValue ?: 0.0)}"
                                }
                            Text(
                                text = "$detail • Priority ${rule.priority}${rule.marketState?.let {
                                    " • ${MarketStates.displayName(
                                        it,
                                    )}"
                                }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete rule")
                        }
                    }
                }
            }

            if (applicable.isNotEmpty() || skipped.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Pre-Flight Diff (${applicable.size} to update, ${skipped.size} protected/skipped)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                items(applicable.take(100), key = { "apply_${it.inventoryItemId}" }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${row.catalogCode?.let { "[$it] " }.orEmpty()}${row.title} (${row.ruleName.orEmpty()})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${row.oldValue?.let { formatTwoDecimals(it) } ?: "—"} → ${row.currencyCode} ${formatTwoDecimals(
                                row.newValue ?: 0.0,
                            )}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                items(skipped.take(50), key = { "skip_${it.inventoryItemId}" }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${row.catalogCode?.let { "[$it] " }.orEmpty()}${row.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Skipped: ${row.skippedReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showAddRule) {
        AddValuationRuleDialog(
            defaultCurrency = state.baseCurrency,
            onDismiss = { showAddRule = false },
            onSave = { rule ->
                onSaveRule(rule)
                showAddRule = false
            },
        )
    }
}

/**
 * Tab 3: Fast inline Quick-Pricing Grid for entering state catalog baselines from a desk catalog.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun QuickPricingGridTab(
    state: ValuationToolsUiState,
    onSaveBaseline: (referenceItemId: String, marketState: String, value: Double, currency: String, source: String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var targetState by remember { mutableStateOf("used") }
    var catalogSource by remember { mutableStateOf("Catalog 2026") }

    val filteredRefs =
        remember(state.referenceItems, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) {
                state.referenceItems.take(100)
            } else {
                state.referenceItems.filter {
                    it.title.orEmpty().lowercase().contains(q) ||
                        it.catalogCode?.lowercase()?.contains(q) == true ||
                        it.countryName?.lowercase()?.contains(q) == true ||
                        it.issueYear?.toString()?.contains(q) == true
                }.take(100)
            }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Filter items (title, code, country, year)") },
                singleLine = true,
                modifier = Modifier.weight(1.5f),
            )
            OutlinedTextField(
                value = catalogSource,
                onValueChange = { catalogSource = it },
                label = { Text("Catalog Source") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = targetState,
                onValueChange = { targetState = it.lowercase() },
                label = { Text("State (used/mnh/unc)") },
                singleLine = true,
                modifier = Modifier.width(160.dp),
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredRefs, key = { it.id }) { ref ->
                val existing =
                    state.baselinesByRefId[ref.id]
                        ?.firstOrNull { it.marketState.equals(targetState, ignoreCase = true) }
                var valStr by remember(ref.id, targetState, existing?.catalogValue) {
                    mutableStateOf(existing?.catalogValue?.let { formatTwoDecimals(it) }.orEmpty())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ref.catalogCode?.let { "[$it] " }.orEmpty()}${ref.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "${ref.countryName.orEmpty()} ${ref.issueYear?.toString().orEmpty()}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedTextField(
                        value = valStr,
                        onValueChange = { valStr = it },
                        label = { Text(state.baseCurrency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(120.dp),
                    )
                    FilledTonalButton(
                        enabled = valStr.toDoubleOrNull()?.let { it >= 0.0 } == true && catalogSource.isNotBlank(),
                        onClick = {
                            val parsed = valStr.toDoubleOrNull() ?: return@FilledTonalButton
                            onSaveBaseline(ref.id, targetState.ifBlank { "used" }, parsed, state.baseCurrency, catalogSource.trim())
                        },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = "Save baseline", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun AddValuationRuleDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (ValuationRuleModel) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf(ValuationRuleType.CATALOG_PERCENTAGE) }
    var pctStr by remember { mutableStateOf("35") }
    var floorStr by remember { mutableStateOf("0.05") }
    var thresholdStr by remember { mutableStateOf("1.00") }
    var marketState by remember { mutableStateOf("") }
    var priorityStr by remember { mutableStateOf("10") }

    val canSave =
        name.isNotBlank() &&
            when (ruleType) {
                ValuationRuleType.CATALOG_PERCENTAGE -> pctStr.toDoubleOrNull()?.let { it >= 0.0 } == true
                ValuationRuleType.BULK_FLOOR -> floorStr.toDoubleOrNull()?.let { it >= 0.0 } == true
            }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Valuation Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name (e.g. GB Classic 35%)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ruleType == ValuationRuleType.CATALOG_PERCENTAGE,
                        onClick = { ruleType = ValuationRuleType.CATALOG_PERCENTAGE },
                        label = { Text("% of Catalog") },
                    )
                    FilterChip(
                        selected = ruleType == ValuationRuleType.BULK_FLOOR,
                        onClick = { ruleType = ValuationRuleType.BULK_FLOOR },
                        label = { Text("Bulk Floor") },
                    )
                }
                if (ruleType == ValuationRuleType.CATALOG_PERCENTAGE) {
                    OutlinedTextField(
                        value = pctStr,
                        onValueChange = { pctStr = it },
                        label = { Text("Realization Percentage (e.g. 35)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = floorStr,
                            onValueChange = { floorStr = it },
                            label = { Text("Fixed Floor ($defaultCurrency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = thresholdStr,
                            onValueChange = { thresholdStr = it },
                            label = { Text("Max Catalog") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marketState,
                        onValueChange = { marketState = it.lowercase() },
                        label = { Text("Market State (blank = all)") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = priorityStr,
                        onValueChange = { priorityStr = it },
                        label = { Text("Priority") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        ValuationRuleModel(
                            name = name.trim(),
                            marketState = marketState.ifBlank { null },
                            ruleType = ruleType,
                            multiplier = if (ruleType == ValuationRuleType.CATALOG_PERCENTAGE) (pctStr.toDoubleOrNull() ?: 0.0) / 100.0 else null,
                            maxCatalogThreshold = if (ruleType == ValuationRuleType.BULK_FLOOR) thresholdStr.toDoubleOrNull() else null,
                            fixedFloorValue = if (ruleType == ValuationRuleType.BULK_FLOOR) floorStr.toDoubleOrNull() else null,
                            currencyCode = defaultCurrency,
                            priority = priorityStr.toIntOrNull() ?: 0,
                        ),
                    )
                },
            ) {
                Text("Save Rule")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
