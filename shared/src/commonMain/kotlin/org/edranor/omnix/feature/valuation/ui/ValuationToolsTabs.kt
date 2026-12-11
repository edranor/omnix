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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.domain.BatchRulePreviewItem
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar

private const val MAX_PREVIEW_APPLICABLE = 100
private const val MAX_PREVIEW_SKIPPED = 50

/** Action callbacks for [ValuationTriageTab]. */
internal data class TriageCallbacks(
    val onApplyMeltFloor: (TriageItem) -> Unit,
    val onApplyAllMeltFloors: () -> Unit,
    val onApplyBulkFloorToCandidates: (floorValue: Double, currencyCode: String, notes: String?) -> Unit = { _, _, _ -> },
    val onSetInlineValue: (TriageItem, Double) -> Unit,
    val onMarkReviewed: (TriageItem) -> Unit,
    val onOpenRulesTab: () -> Unit,
    val onOpenReferenceItem: (String) -> Unit,
)

/**
 * Tab 1: Needs Attention queue surfacing unvalued high-cost, below-melt, stale, and bulk-floor candidates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun ValuationTriageTab(
    triageItems: List<TriageItem>,
    callbacks: TriageCallbacks,
    baseCurrency: String = "USD",
    rules: List<ValuationRuleModel> = emptyList(),
) {
    var selectedCategory by remember { mutableStateOf<TriageCategory?>(null) }
    var showBulkFloorDialog by remember { mutableStateOf(false) }
    val counts = remember(triageItems) { TriageCategory.entries.associateWith { c -> triageItems.count { it.category == c } } }
    val meltCount = counts[TriageCategory.BELOW_MELT] ?: 0
    val bulkCount = counts[TriageCategory.BULK_CANDIDATE] ?: 0
    val bulkFloorRules = remember(rules) { rules.filter { it.ruleType == ValuationRuleType.BULK_FLOOR } }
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
            itemVerticalAlignment = Alignment.CenterVertically,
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
            if (meltCount > 1) {
                FilledTonalButton(onClick = callbacks.onApplyAllMeltFloors) {
                    Text("Apply All Melt Floors ($meltCount)")
                }
            }
            if (bulkCount > 0) {
                FilledTonalButton(onClick = { showBulkFloorDialog = true }) {
                    Text("Apply Bulk Floor ($bulkCount)")
                }
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = "No items require attention in this category.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val triageListState = rememberLazyListState()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = triageListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                ) {
                    items(filtered, key = { "${it.category.name}_${it.inventoryItemId}" }) { item ->
                        TriageItemCard(item = item, callbacks = callbacks)
                    }
                }
                OmnixVerticalScrollbar(
                    listState = triageListState,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }

    if (showBulkFloorDialog && bulkCount > 0) {
        ApplyBulkFloorCandidatesDialog(
            candidateCount = bulkCount,
            defaultCurrency = baseCurrency,
            bulkFloorRules = bulkFloorRules,
            onDismiss = { showBulkFloorDialog = false },
            onApply = { floor, currency, notes ->
                showBulkFloorDialog = false
                callbacks.onApplyBulkFloorToCandidates(floor, currency, notes)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ApplyBulkFloorCandidatesDialog(
    candidateCount: Int,
    defaultCurrency: String,
    bulkFloorRules: List<ValuationRuleModel>,
    onDismiss: () -> Unit,
    onApply: (floorValue: Double, currencyCode: String, notes: String?) -> Unit,
) {
    val defaultRule = bulkFloorRules.firstOrNull()
    var floorStr by remember(defaultRule) {
        mutableStateOf(defaultRule?.fixedFloorValue?.let { formatTwoDecimals(it) } ?: "0.05")
    }
    var currency by remember(defaultRule, defaultCurrency) {
        mutableStateOf(defaultRule?.currencyCode?.ifBlank { defaultCurrency } ?: defaultCurrency)
    }
    var selectedRuleName by remember(defaultRule) { mutableStateOf(defaultRule?.name) }
    val parsedFloor =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(floorStr)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apply Bulk Floor ($candidateCount)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                        "Set a fixed resale floor for $candidateCount unvalued bulk candidate" +
                            "${if (candidateCount == 1) "" else "s"}. Locked items and active Storefront listings are skipped automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (bulkFloorRules.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        bulkFloorRules.forEach { rule ->
                            val value = rule.fixedFloorValue ?: return@forEach
                            val ruleCurrency = rule.currencyCode.ifBlank { defaultCurrency }
                            FilterChip(
                                selected = selectedRuleName == rule.name && parsedFloor == value,
                                onClick = {
                                    floorStr = formatTwoDecimals(value)
                                    currency = ruleCurrency
                                    selectedRuleName = rule.name
                                },
                                label = { Text("${rule.name} ($ruleCurrency ${formatTwoDecimals(value)})") },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = floorStr,
                    onValueChange = {
                        floorStr = it
                        selectedRuleName = null
                    },
                    label = { Text("Fixed Bulk Floor ($currency)") },
                    isError = floorStr.isNotBlank() && parsedFloor == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = parsedFloor != null,
                onClick = {
                    val amount = parsedFloor ?: return@Button
                    val notes = selectedRuleName?.let { "Bulk floor rule: $it" }
                    onApply(amount, currency, notes)
                },
            ) {
                Text("Apply to $candidateCount Item${if (candidateCount == 1) "" else "s"}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TriageItemCard(
    item: TriageItem,
    callbacks: TriageCallbacks,
) {
    var inlineValueStr by remember(item.inventoryItemId, item.category) {
        val seed =
            if (item.category == TriageCategory.LOW_CONFIDENCE) item.currentValue else item.purchasePrice
        mutableStateOf(seed?.let { formatTwoDecimals(it) }.orEmpty())
    }
    val parsedInline = inlineValueStr.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            when (item.category) {
                TriageCategory.HIGH_VALUE_UNVALUED,
                TriageCategory.LOW_CONFIDENCE,
                -> {
                    OutlinedTextField(
                        value = inlineValueStr,
                        onValueChange = { inlineValueStr = it },
                        label = { Text(item.currencyCode) },
                        isError = inlineValueStr.isNotBlank() && parsedInline == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(120.dp),
                    )
                    FilledTonalButton(
                        enabled = parsedInline != null,
                        onClick = { parsedInline?.let { callbacks.onSetInlineValue(item, it) } },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = "Save valuation", modifier = Modifier.size(16.dp))
                    }
                }
                TriageCategory.BELOW_MELT -> {
                    if (item.suggestedFloorValue != null) {
                        FilledTonalButton(onClick = { callbacks.onApplyMeltFloor(item) }) {
                            Text("Apply Melt")
                        }
                    }
                }
                TriageCategory.STALE_REVIEW -> {
                    FilledTonalButton(onClick = { callbacks.onMarkReviewed(item) }) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Still Valid")
                    }
                }
                TriageCategory.BULK_CANDIDATE -> {
                    OutlinedButton(onClick = callbacks.onOpenRulesTab) {
                        Text("Open Rules")
                    }
                }
            }
            TextButton(onClick = { callbacks.onOpenReferenceItem(item.referenceItemId) }) {
                Text("Inspect")
            }
        }
    }
}

/**
 * Tab 2: Realization % & Bulk-Floor Rules editor paired with a safe Pre-Flight Batch Apply preview.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun ValuationRulesBatchTab(
    state: ValuationToolsUiState,
    onSaveRule: (ValuationRuleModel) -> Unit,
    onDeleteRule: (String) -> Unit,
    onApplySelected: (Set<String>) -> Unit,
) {
    var editingRule by remember { mutableStateOf<ValuationRuleModel?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }
    val applicable = remember(state.batchPreviewItems) { state.batchPreviewItems.filter { it.isApplicable } }
    val skipped = remember(state.batchPreviewItems) { state.batchPreviewItems.filter { it.skippedReason != null } }
    var deselectedIds by remember(applicable) { mutableStateOf<Set<String>>(emptySet()) }
    val selectedIds =
        remember(applicable, deselectedIds) {
            applicable.map { it.inventoryItemId }.filter { it !in deselectedIds }.toSet()
        }
    val categoryNames = remember(state.categories) { state.categories.associate { it.id to it.name } }
    val countryNames = remember(state.countries) { state.countries.associate { it.id to it.name } }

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
                FilledTonalButton(
                    onClick = {
                        editingRule = null
                        showRuleDialog = true
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rule")
                }
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { onApplySelected(selectedIds) },
                ) {
                    Text("Apply ${selectedIds.size} Updates")
                }
            }
        }

        val dbDef = state.replacementSettings.databaseDefault
        val dbSummary = dbDef.formatSummary(state.baseCurrency, formatTwoDecimals(dbDef.floor))
        val overrideCount = state.replacementSettings.categoryOverrides.size
        val overrideNote =
            if (overrideCount > 0) " • $overrideCount category override${if (overrideCount == 1) "" else "s"}" else ""
        Text(
            text =
                "Replacement defaults: $dbSummary$overrideNote " +
                    "(Reference Data → Valuation Defaults). Batch rules update Resale values and keep manual Replacement overrides intact.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.protectedStorefrontCount > 0) {
            Text(
                text = "Safeguard active: ${state.protectedStorefrontCount} item(s) with ACTIVE/RESERVED/QUEUED Storefront listings and all locked items are automatically skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        val rulesListState = rememberLazyListState()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = rulesListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
            ) {
                items(state.rules, key = { it.id }) { rule ->
                    ValuationRuleCard(
                        rule = rule,
                        categoryName = rule.categoryId?.let { categoryNames[it] },
                        countryName = rule.countryId?.let { countryNames[it] },
                        replacementSettings = state.replacementSettings,
                        onEdit = {
                            editingRule = rule
                            showRuleDialog = true
                        },
                        onDelete = { onDeleteRule(rule.id) },
                    )
                }

                if (applicable.isNotEmpty() || skipped.isNotEmpty()) {
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Pre-Flight Diff (${selectedIds.size}/${applicable.size} selected, ${skipped.size} protected/skipped)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (applicable.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        deselectedIds =
                                            if (deselectedIds.isEmpty()) {
                                                applicable.map { it.inventoryItemId }.toSet()
                                            } else {
                                                emptySet()
                                            }
                                    },
                                ) {
                                    Text(if (deselectedIds.isEmpty()) "Deselect All" else "Select All")
                                }
                            }
                        }
                    }
                    items(applicable.take(MAX_PREVIEW_APPLICABLE), key = { "apply_${it.inventoryItemId}" }) { row ->
                        val isChecked = row.inventoryItemId !in deselectedIds
                        ApplicablePreviewRow(
                            row = row,
                            checked = isChecked,
                            onToggle = { checked ->
                                deselectedIds =
                                    if (checked) {
                                        deselectedIds - row.inventoryItemId
                                    } else {
                                        deselectedIds + row.inventoryItemId
                                    }
                            },
                        )
                    }
                    if (applicable.size > MAX_PREVIEW_APPLICABLE) {
                        item(key = "apply_truncated") {
                            Text(
                                text = "… and ${applicable.size - MAX_PREVIEW_APPLICABLE} more applicable item(s) not shown (${selectedIds.size} total selected).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                    items(skipped.take(MAX_PREVIEW_SKIPPED), key = { "skip_${it.inventoryItemId}" }) { row ->
                        SkippedPreviewRow(row)
                    }
                    if (skipped.size > MAX_PREVIEW_SKIPPED) {
                        item(key = "skip_truncated") {
                            Text(
                                text = "… and ${skipped.size - MAX_PREVIEW_SKIPPED} more skipped item(s) not shown.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                } else {
                    item(key = "empty_preview_hint") {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        val hintText =
                            if (state.rules.isEmpty()) {
                                "No valuation rules yet. Click Add Rule to create a % of Catalog or Bulk Floor rule—matching items will preview here before you apply."
                            } else {
                                "No owned items currently match your rules with a value change. Check that rule scope (Category, Country, Year, Market State) matches your inventory—and for Bulk Floor rules, leave Max Catalog blank to match items without a catalog baseline."
                            }
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
            OmnixVerticalScrollbar(
                listState = rulesListState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }

    if (showRuleDialog) {
        AddEditValuationRuleDialog(
            existingRule = editingRule,
            defaultCurrency = state.baseCurrency,
            categories = state.categories,
            countries = state.countries,
            publishers = state.publishers,
            replacementSettings = state.replacementSettings,
            onDismiss = {
                showRuleDialog = false
                editingRule = null
            },
            onSave = { rule ->
                onSaveRule(rule)
                showRuleDialog = false
                editingRule = null
            },
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ValuationRuleCard(
    rule: ValuationRuleModel,
    categoryName: String?,
    countryName: String?,
    replacementSettings: org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val detail =
        when (rule.ruleType) {
            ValuationRuleType.CATALOG_PERCENTAGE ->
                "${((rule.multiplier ?: 0.0) * 100).toInt()}% of Catalog"
            ValuationRuleType.BULK_FLOOR ->
                "Bulk Floor: ${rule.currencyCode} ${formatTwoDecimals(rule.fixedFloorValue ?: 0.0)}"
        }
    val eff = replacementSettings.effectiveFor(rule.categoryId)
    val replacementDetail =
        when (rule.ruleType) {
            ValuationRuleType.CATALOG_PERCENTAGE -> {
                if (eff.useCatalogBaseline) {
                    val pctStr =
                        if (eff.catalogPercent % 1.0 == 0.0) {
                            "${eff.catalogPercent.toLong()}%"
                        } else {
                            "${eff.catalogPercent}%"
                        }
                    "Repl: max($pctStr Cat, ${eff.multiplier}×)"
                } else {
                    "Repl: ${eff.multiplier}× Resale"
                }
            }
            ValuationRuleType.BULK_FLOOR -> {
                val bulkFloor = rule.fixedFloorValue ?: 0.0
                val derivedRepl = eff.deriveFromResale(bulkFloor)
                "Est. Repl: ${rule.currencyCode} ${formatTwoDecimals(derivedRepl)}"
            }
        }
    val yearRangeLabel =
        when {
            rule.yearFrom != null && rule.yearTo != null -> "${rule.yearFrom}–${rule.yearTo}"
            rule.yearFrom != null -> "${rule.yearFrom}+"
            rule.yearTo != null -> "≤${rule.yearTo}"
            else -> null
        }
    val scopeParts =
        listOfNotNull(
            detail,
            replacementDetail,
            "Priority ${rule.priority}",
            categoryName,
            countryName,
            yearRangeLabel,
            rule.marketState?.let { MarketStates.displayName(it) },
            rule.sourceBaselineState?.let { "From ${MarketStates.displayName(it)} baseline" },
            rule.catalogSourceFilter?.let { "Catalog: $it" },
        )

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
                Text(
                    text = scopeParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit rule")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete rule")
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ApplicablePreviewRow(
    row: BatchRulePreviewItem,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Text(
            text = "${row.catalogCode?.let { "[$it] " }.orEmpty()}${row.title} (${row.ruleName.orEmpty()})",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        val oldStr = row.oldValue?.let { formatTwoDecimals(it) } ?: "—"
        val newStr = formatTwoDecimals(row.newValue ?: 0.0)
        val replHint = row.projectedReplacementValue?.let { " (Repl: ${formatTwoDecimals(it)})" }.orEmpty()
        Text(
            text = "$oldStr → ${row.currencyCode} $newStr$replHint",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SkippedPreviewRow(row: BatchRulePreviewItem) {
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

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
private fun AddEditValuationRuleDialog(
    existingRule: ValuationRuleModel?,
    defaultCurrency: String,
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel>,
    replacementSettings: org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings,
    onDismiss: () -> Unit,
    onSave: (ValuationRuleModel) -> Unit,
) {
    var name by remember(existingRule) { mutableStateOf(existingRule?.name.orEmpty()) }
    var ruleType by remember(existingRule) { mutableStateOf(existingRule?.ruleType ?: ValuationRuleType.CATALOG_PERCENTAGE) }
    var pctStr by remember(existingRule) {
        mutableStateOf(existingRule?.multiplier?.let { (it * 100.0).toInt().toString() } ?: "35")
    }
    var floorStr by remember(existingRule) {
        mutableStateOf(existingRule?.fixedFloorValue?.let { formatTwoDecimals(it) } ?: "0.05")
    }
    var thresholdStr by remember(existingRule) {
        mutableStateOf(existingRule?.maxCatalogThreshold?.let { formatTwoDecimals(it) }.orEmpty())
    }
    var categoryId by remember(existingRule) { mutableStateOf(existingRule?.categoryId) }
    var countryId by remember(existingRule) { mutableStateOf(existingRule?.countryId) }
    var yearFromStr by remember(existingRule) { mutableStateOf(existingRule?.yearFrom?.toString().orEmpty()) }
    var yearToStr by remember(existingRule) { mutableStateOf(existingRule?.yearTo?.toString().orEmpty()) }
    var marketState by remember(existingRule) { mutableStateOf(existingRule?.marketState.orEmpty()) }
    var sourceBaselineState by remember(existingRule) { mutableStateOf(existingRule?.sourceBaselineState.orEmpty()) }
    var catalogSourceFilter by remember(existingRule) { mutableStateOf(existingRule?.catalogSourceFilter.orEmpty()) }
    var priorityStr by remember(existingRule) { mutableStateOf((existingRule?.priority ?: 10).toString()) }
    var priorityManuallyEdited by remember(existingRule) { mutableStateOf(existingRule != null) }

    val sortedCountries = remember(countries) { countries.sortedBy { it.name.lowercase() } }
    val stateOptions =
        remember {
            listOf(DropdownOption("", "All States")) +
                MarketStates.ALL_PRESETS.map { (code, label) -> DropdownOption(code, "$label ($code)") }
        }
    val sourceBaselineOptions =
        remember {
            listOf(DropdownOption("", "Same as item state")) +
                MarketStates.ALL_PRESETS.map { (code, label) -> DropdownOption(code, "$label ($code)") }
        }
    val catalogFilterOptions =
        remember(publishers) {
            listOf(DropdownOption("", "Any Catalog")) +
                publishers
                    .sortedBy { it.name.lowercase() }
                    .map { pub -> DropdownOption(pub.name, pub.name) }
        }
    val yearFromParsed = yearFromStr.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    val yearToParsed = yearToStr.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    val yearRangeValid =
        (yearFromStr.isBlank() || yearFromParsed != null) &&
            (yearToStr.isBlank() || yearToParsed != null) &&
            (yearFromParsed == null || yearToParsed == null || yearFromParsed <= yearToParsed)

    val canSave =
        name.isNotBlank() &&
            yearRangeValid &&
            when (ruleType) {
                ValuationRuleType.CATALOG_PERCENTAGE -> pctStr.toDoubleOrNull()?.let { it >= 0.0 } == true
                ValuationRuleType.BULK_FLOOR -> floorStr.toDoubleOrNull()?.let { it >= 0.0 } == true
            }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRule == null) "Add Valuation Rule" else "Edit Valuation Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name (e.g. GB Classic 35%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ruleType == ValuationRuleType.CATALOG_PERCENTAGE,
                        onClick = {
                            ruleType = ValuationRuleType.CATALOG_PERCENTAGE
                            if (!priorityManuallyEdited) priorityStr = "10"
                        },
                        label = { Text("% of Catalog") },
                    )
                    FilterChip(
                        selected = ruleType == ValuationRuleType.BULK_FLOOR,
                        onClick = {
                            ruleType = ValuationRuleType.BULK_FLOOR
                            if (!priorityManuallyEdited) {
                                priorityStr = if (thresholdStr.isBlank()) "1" else "20"
                            }
                        },
                        label = { Text("Bulk Floor") },
                    )
                }
                if (ruleType == ValuationRuleType.CATALOG_PERCENTAGE) {
                    OutlinedTextField(
                        value = pctStr,
                        onValueChange = { pctStr = it },
                        label = { Text("Realization Percentage (e.g. 35)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = floorStr,
                            onValueChange = { floorStr = it },
                            label = { Text("Fixed Floor ($defaultCurrency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = thresholdStr,
                            onValueChange = {
                                thresholdStr = it
                                if (!priorityManuallyEdited) {
                                    priorityStr = if (it.isBlank()) "1" else "20"
                                }
                            },
                            label = { Text("Max Catalog (optional)") },
                            placeholder = { Text("Any (incl. unpriced)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = "Leave Max Catalog blank to also match items without a catalog baseline. Setting a cap restricts this rule to items with a baseline ≤ that value.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val parsedBulkFloor =
                        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
                            floorStr,
                        )
                    if (parsedBulkFloor != null) {
                        val eff = replacementSettings.effectiveFor(categoryId)
                        val derivedRepl = eff.deriveFromResale(parsedBulkFloor)
                        val catName = categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name }
                        val sourceLabel =
                            if (categoryId != null && categoryId in replacementSettings.categoryOverrides && catName != null) {
                                "$catName override: ${eff.multiplier}× / ${formatTwoDecimals(eff.floor)} floor"
                            } else {
                                "DB default: ${eff.multiplier}× / ${formatTwoDecimals(eff.floor)} floor"
                            }
                        val derivedStr = formatTwoDecimals(derivedRepl)
                        Text(
                            text = "Derived replacement (without baseline/override): $defaultCurrency $derivedStr ($sourceLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                RuleScopeSelectors(
                    categories = categories,
                    countries = sortedCountries,
                    categoryId = categoryId,
                    countryId = countryId,
                    yearFromStr = yearFromStr,
                    yearToStr = yearToStr,
                    yearFromParsed = yearFromParsed,
                    yearToParsed = yearToParsed,
                    yearRangeValid = yearRangeValid,
                    onCategoryChange = { categoryId = it },
                    onCountryChange = { countryId = it },
                    onYearFromChange = { yearFromStr = it },
                    onYearToChange = { yearToStr = it },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val stateLabel =
                        if (marketState.isBlank()) "State: All States" else "State: ${MarketStates.displayName(marketState)}"
                    SelectableDropdownPill(
                        buttonLabel = stateLabel,
                        contentDescription = "Select market state",
                        options = stateOptions,
                        selectedValue = marketState,
                        matchesSelected = { option, selected -> option.equals(selected, ignoreCase = true) },
                        modifier = Modifier.weight(1f),
                        buttonModifier = Modifier.fillMaxWidth().height(56.dp),
                        minMenuWidth = 240.dp,
                        onSelect = { marketState = it },
                    )
                    OutlinedTextField(
                        value = priorityStr,
                        onValueChange = {
                            priorityStr = it
                            priorityManuallyEdited = true
                        },
                        label = { Text("Priority") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val sourceLabel =
                        if (sourceBaselineState.isBlank()) {
                            "Baseline: Same State"
                        } else {
                            "Baseline: ${MarketStates.displayName(sourceBaselineState)}"
                        }
                    SelectableDropdownPill(
                        buttonLabel = sourceLabel,
                        contentDescription = "Select source baseline state",
                        options = sourceBaselineOptions,
                        selectedValue = sourceBaselineState,
                        matchesSelected = { option, selected -> option.equals(selected, ignoreCase = true) },
                        modifier = Modifier.weight(1f),
                        buttonModifier = Modifier.fillMaxWidth().height(56.dp),
                        minMenuWidth = 240.dp,
                        onSelect = { sourceBaselineState = it },
                    )
                    val catalogLabel =
                        if (catalogSourceFilter.isBlank()) "Catalog: Any" else "Catalog: $catalogSourceFilter"
                    SelectableDropdownPill(
                        buttonLabel = catalogLabel,
                        contentDescription = "Select catalog publisher filter",
                        options = catalogFilterOptions,
                        selectedValue = catalogSourceFilter,
                        matchesSelected = { option, selected -> option.equals(selected, ignoreCase = true) },
                        modifier = Modifier.weight(1f),
                        buttonModifier = Modifier.fillMaxWidth().height(56.dp),
                        minMenuWidth = 220.dp,
                        onSelect = { catalogSourceFilter = it },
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
                            id = existingRule?.id.orEmpty(),
                            name = name.trim(),
                            categoryId = categoryId,
                            countryId = countryId,
                            yearFrom = yearFromParsed,
                            yearTo = yearToParsed,
                            marketState = marketState.ifBlank { null },
                            sourceBaselineState = sourceBaselineState.ifBlank { null },
                            catalogSourceFilter = catalogSourceFilter.ifBlank { null },
                            ruleType = ruleType,
                            multiplier = if (ruleType == ValuationRuleType.CATALOG_PERCENTAGE) (pctStr.toDoubleOrNull() ?: 0.0) / 100.0 else null,
                            maxCatalogThreshold = if (ruleType == ValuationRuleType.BULK_FLOOR) thresholdStr.toDoubleOrNull() else null,
                            fixedFloorValue = if (ruleType == ValuationRuleType.BULK_FLOOR) floorStr.toDoubleOrNull() else null,
                            currencyCode = existingRule?.currencyCode ?: defaultCurrency,
                            priority = priorityStr.toIntOrNull() ?: 0,
                            createdAt = existingRule?.createdAt,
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

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun RuleScopeSelectors(
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    categoryId: String?,
    countryId: String?,
    yearFromStr: String,
    yearToStr: String,
    yearFromParsed: Int?,
    yearToParsed: Int?,
    yearRangeValid: Boolean,
    onCategoryChange: (String?) -> Unit,
    onCountryChange: (String?) -> Unit,
    onYearFromChange: (String) -> Unit,
    onYearToChange: (String) -> Unit,
) {
    val categoryOptions =
        remember(categories) {
            listOf(DropdownOption<String?>(null, "All Categories")) +
                categories.map { DropdownOption<String?>(it.id, it.name) }
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val catLabel = categories.firstOrNull { it.id == categoryId }?.name ?: "All Categories"
        SelectableDropdownPill(
            buttonLabel = catLabel,
            contentDescription = "Scope rule to category",
            options = categoryOptions,
            selectedValue = categoryId,
            modifier = Modifier.weight(1f),
            buttonModifier = Modifier.fillMaxWidth().height(48.dp),
            onSelect = onCategoryChange,
        )
        SearchableCountryDropdownPill(
            countries = countries,
            selectedCountryId = countryId,
            onSelectCountry = onCountryChange,
            modifier = Modifier.weight(1f),
            buttonModifier = Modifier.fillMaxWidth().height(48.dp),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = yearFromStr,
            onValueChange = onYearFromChange,
            label = { Text("Year From") },
            isError = yearFromStr.isNotBlank() && yearFromParsed == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = yearToStr,
            onValueChange = onYearToChange,
            label = { Text("Year To") },
            isError = (yearToStr.isNotBlank() && yearToParsed == null) || !yearRangeValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
    }
}
