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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.QuickPricingFilter
import org.edranor.omnix.feature.valuation.domain.QuickPricingSort
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.presentation.QuickPricingGridState
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.ui.components.OmnixDropdownMenu
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar
import kotlin.math.abs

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
            val triageListState = rememberLazyListState()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = triageListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                ) {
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
                OmnixVerticalScrollbar(
                    listState = triageListState,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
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

        val rulesListState = rememberLazyListState()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = rulesListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
            ) {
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
                    if (applicable.size > 100) {
                        item(key = "apply_truncated") {
                            Text(
                                text = "… and ${applicable.size - 100} more applicable item(s) not shown (all ${applicable.size} will be updated).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp),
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
                    if (skipped.size > 50) {
                        item(key = "skip_truncated") {
                            Text(
                                text = "… and ${skipped.size - 50} more skipped item(s) not shown.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            OmnixVerticalScrollbar(
                listState = rulesListState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod", "LongParameterList")
internal fun QuickPricingGridTab(
    state: ValuationToolsUiState,
    onSearchChange: (query: String, categoryId: String?, countryId: String?) -> Unit,
    onUpdateGridState: ((QuickPricingGridState) -> QuickPricingGridState) -> Unit,
    fetchSuggestions: suspend (String, String) -> List<String>,
    fetchMatchCount: suspend (String) -> Long,
    onSaveBaseline: (referenceItemId: String, marketState: String, value: Double, currency: String, source: String) -> Unit,
    onSaveBaselinesBatch: (List<CatalogBaselineModel>) -> Unit,
    onDeleteBaseline: (baselineId: String, referenceItemId: String) -> Unit,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onOpenReferenceItem: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    var searchModeRawText by remember { mutableStateOf(false) }
    var showAdvancedSearch by remember { mutableStateOf(false) }
    var pendingTargetChange by remember { mutableStateOf<(() -> Unit)?>(null) }
    var countrySearch by remember { mutableStateOf("") }

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showPublisherMenu by remember { mutableStateOf(false) }
    var showEditionMenu by remember { mutableStateOf(false) }
    var showStateMenu by remember { mutableStateOf(false) }
    var showCurrencyMenu by remember { mutableStateOf(false) }

    val grid = state.quickPricingGrid
    val ownedOnly = grid.ownedOnly
    val missingBaselineOnly = grid.missingBaselineOnly
    val sortBy = grid.sortBy
    val targetState = grid.targetState
    val selectedPublisherId = grid.selectedPublisherId
    val selectedEditionYear = if (grid.editionYearInitialized) grid.selectedEditionYear else state.currentYear
    val activeCurrency = grid.selectedCurrencyCode?.takeIf { it.isNotBlank() } ?: state.baseCurrency
    val draftValues = grid.draftValues

    val editionYears = remember(state.currentYear) { (state.currentYear downTo 1990).toList() }
    val sortedCurrencies =
        remember(state.currencies, state.baseCurrency) {
            state.currencies.map { it.code.uppercase() }.ifEmpty { listOf(state.baseCurrency.uppercase()) }.distinct().sorted()
        }
    val selectedPublisher =
        remember(state.publishers, selectedPublisherId) {
            state.publishers.firstOrNull { it.id == selectedPublisherId } ?: state.publishers.firstOrNull()
        }
    val catalogSource =
        remember(selectedPublisher, selectedEditionYear) {
            val pubName = selectedPublisher?.name?.trim().orEmpty()
            when {
                pubName.isNotBlank() && selectedEditionYear != null -> "$pubName $selectedEditionYear"
                pubName.isNotBlank() -> pubName
                selectedEditionYear != null -> "Catalog $selectedEditionYear"
                else -> ""
            }
        }
    val activeStateLabel = MarketStates.displayName(targetState.ifBlank { "used" })

    val searchQuery = state.quickPricingQuery
    val selectedCategoryId = state.quickPricingCategoryId
    val selectedCountryId = state.quickPricingCountryId
    val searchChips = remember(searchQuery) { QueryChipHelper.parseSearchChips(searchQuery) }
    val dynamicDetailFields =
        remember(state.referenceItems, selectedCategoryId) {
            state.referenceItems
                .asSequence()
                .filter { selectedCategoryId == null || it.categoryId?.value == selectedCategoryId }
                .flatMap { it.details.keys.asSequence() }
                .distinct()
                .sorted()
                .toList()
        }

    val sortedCountries =
        remember(state.countries) {
            state.countries.sortedBy { it.name.lowercase() }
        }
    val filteredCountries =
        remember(sortedCountries, countrySearch) {
            val q = countrySearch.trim()
            if (q.isBlank()) {
                sortedCountries
            } else {
                sortedCountries.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.code?.contains(q, ignoreCase = true) == true
                }
            }
        }

    val postFilter =
        remember(ownedOnly, missingBaselineOnly, targetState, catalogSource, sortBy) {
            QuickPricingFilter(
                ownedOnly = ownedOnly,
                missingBaselineOnly = missingBaselineOnly,
                targetMarketState = targetState,
                targetCatalogSource = catalogSource.ifBlank { null },
                sortBy = sortBy,
            )
        }

    var displayLimit by remember(
        searchQuery,
        selectedCategoryId,
        selectedCountryId,
        ownedOnly,
        missingBaselineOnly,
        sortBy,
    ) {
        mutableStateOf(250)
    }

    val allMatchingRefs =
        remember(state.quickPricingResults, postFilter, state.ownedReferenceItemIds, state.baselinesByRefId) {
            ValuationTriageEngine.filterQuickPricingItems(
                referenceItems = state.quickPricingResults,
                filter = postFilter,
                ownedReferenceItemIds = state.ownedReferenceItemIds,
                baselinesByRefId = state.baselinesByRefId,
            )
        }
    val displayedRefs = remember(allMatchingRefs, displayLimit) { allMatchingRefs.take(displayLimit) }
    val hasActiveFilters =
        searchQuery.isNotBlank() ||
            selectedCategoryId != null ||
            selectedCountryId != null ||
            ownedOnly ||
            missingBaselineOnly

    val pendingBatchBaselines =
        remember(draftValues, state.baselinesByRefId, targetState, catalogSource, activeCurrency) {
            if (catalogSource.isBlank()) {
                emptyList()
            } else {
                draftValues.entries.mapNotNull { (refId, rawText) ->
                    val parsed = rawText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 } ?: return@mapNotNull null
                    val existingBaseline =
                        state.baselinesByRefId[refId]
                            ?.firstOrNull {
                                it.marketState.equals(targetState, ignoreCase = true) &&
                                    it.catalogSource.equals(catalogSource, ignoreCase = true)
                            }
                    val unchanged =
                        existingBaseline != null &&
                            abs(existingBaseline.catalogValue - parsed) < 0.005 &&
                            existingBaseline.currencyCode.equals(activeCurrency, ignoreCase = true)
                    if (unchanged) return@mapNotNull null
                    CatalogBaselineModel(
                        referenceItemId = refId,
                        marketState = targetState.ifBlank { "used" },
                        catalogValue = parsed,
                        currencyCode = activeCurrency,
                        catalogSource = catalogSource.trim(),
                    )
                }
            }
        }

    fun requestTargetChange(apply: () -> Unit) {
        if (pendingBatchBaselines.isNotEmpty()) {
            pendingTargetChange = apply
        } else {
            apply()
        }
    }

    val menuItemPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Catalog/Inventory-style Search Bar with Search Builder button and visual query chips
        CatalogSearchBar(
            searchQuery = searchQuery,
            searchChips = searchChips,
            searchModeRawText = searchModeRawText,
            onSearchModeRawTextChange = { searchModeRawText = it },
            onSearchQueryChange = { newQuery -> onSearchChange(newQuery, selectedCategoryId, selectedCountryId) },
            onShowAdvancedSearch = { showAdvancedSearch = true },
            onClose = { onSearchChange("", selectedCategoryId, selectedCountryId) },
        )

        // Strip 1: Filter & Sort Controls (what items you are viewing)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                val catLabel =
                    state.categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "All Categories"
                OutlinedButton(
                    onClick = { showCategoryMenu = true },
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(catLabel)
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Filter by category")
                }
                OmnixDropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false },
                    modifier = Modifier.widthIn(min = 220.dp, max = 340.dp).heightIn(max = 360.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text("All Categories") },
                        contentPadding = menuItemPadding,
                        leadingIcon =
                            if (selectedCategoryId == null) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                        onClick = {
                            showCategoryMenu = false
                            onSearchChange(searchQuery, null, selectedCountryId)
                        },
                    )
                    state.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            contentPadding = menuItemPadding,
                            leadingIcon =
                                if (selectedCategoryId == cat.id) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    null
                                },
                            onClick = {
                                showCategoryMenu = false
                                onSearchChange(searchQuery, cat.id, selectedCountryId)
                            },
                        )
                    }
                }
            }

            Box {
                val countryLabel =
                    sortedCountries.firstOrNull { it.id == selectedCountryId }?.name ?: "All Countries"
                OutlinedButton(
                    onClick = { showCountryMenu = true },
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(countryLabel)
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Filter by country")
                }
                OmnixDropdownMenu(
                    expanded = showCountryMenu,
                    onDismissRequest = {
                        showCountryMenu = false
                        countrySearch = ""
                    },
                    modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).heightIn(max = 380.dp),
                ) {
                    OutlinedTextField(
                        value = countrySearch,
                        onValueChange = { countrySearch = it },
                        placeholder = { Text("Search countries...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    if (countrySearch.isBlank()) {
                        DropdownMenuItem(
                            text = { Text("All Countries") },
                            contentPadding = menuItemPadding,
                            leadingIcon =
                                if (selectedCountryId == null) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    null
                                },
                            onClick = {
                                showCountryMenu = false
                                countrySearch = ""
                                onSearchChange(searchQuery, selectedCategoryId, null)
                            },
                        )
                    }
                    if (filteredCountries.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No matching countries") },
                            contentPadding = menuItemPadding,
                            enabled = false,
                            onClick = {},
                        )
                    } else {
                        filteredCountries.forEach { country ->
                            DropdownMenuItem(
                                text = { Text(country.name) },
                                contentPadding = menuItemPadding,
                                leadingIcon =
                                    if (selectedCountryId == country.id) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    showCountryMenu = false
                                    countrySearch = ""
                                    onSearchChange(searchQuery, selectedCategoryId, country.id)
                                },
                            )
                        }
                    }
                }
            }

            Box {
                OutlinedButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("Sort: ${sortBy.displayLabel}")
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Sort items")
                }
                OmnixDropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    modifier = Modifier.widthIn(min = 200.dp, max = 260.dp).heightIn(max = 360.dp),
                ) {
                    QuickPricingSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.displayLabel) },
                            contentPadding = menuItemPadding,
                            leadingIcon =
                                if (sortBy == option) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    null
                                },
                            onClick = {
                                onUpdateGridState { it.copy(sortBy = option) }
                                showSortMenu = false
                            },
                        )
                    }
                }
            }

            FilterChip(
                selected = ownedOnly,
                onClick = { onUpdateGridState { it.copy(ownedOnly = !it.ownedOnly) } },
                label = { Text("Owned Only (${state.ownedReferenceItemIds.size})") },
            )

            FilterChip(
                selected = missingBaselineOnly,
                onClick = { onUpdateGridState { it.copy(missingBaselineOnly = !it.missingBaselineOnly) } },
                label = { Text("Missing Baseline") },
            )

            if (hasActiveFilters) {
                TextButton(
                    onClick = {
                        onUpdateGridState { it.copy(ownedOnly = false, missingBaselineOnly = false) }
                        onSearchChange("", null, null)
                    },
                ) {
                    Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear Filters")
                }
            }

            Text(
                text =
                    when {
                        state.isSearchingQuickPricing -> "Searching..."
                        allMatchingRefs.size > displayedRefs.size -> "Showing ${displayedRefs.size} of ${allMatchingRefs.size} items"
                        else -> "${allMatchingRefs.size} item(s)"
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Strip 2: Save-Target Bar (what Publisher / Edition / State baselines are written to)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Saving catalog baselines as:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Box {
                    val publisherLabel = selectedPublisher?.name ?: "Select Publisher"
                    OutlinedButton(
                        onClick = { showPublisherMenu = true },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("Publisher: $publisherLabel")
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select catalog publisher")
                    }
                    OmnixDropdownMenu(
                        expanded = showPublisherMenu,
                        onDismissRequest = { showPublisherMenu = false },
                        modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).heightIn(max = 360.dp),
                    ) {
                        if (state.publishers.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No publishers in Reference Data") },
                                contentPadding = menuItemPadding,
                                enabled = false,
                                onClick = { showPublisherMenu = false },
                            )
                        } else {
                            state.publishers.forEach { pub ->
                                val label =
                                    if (pub.code.isNotBlank() && !pub.code.equals(pub.name, ignoreCase = true)) {
                                        "${pub.name} (${pub.code})"
                                    } else {
                                        pub.name
                                    }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    contentPadding = menuItemPadding,
                                    leadingIcon =
                                        if (selectedPublisher?.id == pub.id) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else {
                                            null
                                        },
                                    onClick = {
                                        showPublisherMenu = false
                                        if (selectedPublisher?.id != pub.id) {
                                            requestTargetChange {
                                                onUpdateGridState { it.copy(selectedPublisherId = pub.id, draftValues = emptyMap()) }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Box {
                    val editionLabel = selectedEditionYear?.toString() ?: "Undated"
                    OutlinedButton(
                        onClick = { showEditionMenu = true },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("Edition: $editionLabel")
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select catalog edition year")
                    }
                    OmnixDropdownMenu(
                        expanded = showEditionMenu,
                        onDismissRequest = { showEditionMenu = false },
                        modifier = Modifier.widthIn(min = 160.dp, max = 220.dp).heightIn(max = 360.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Undated") },
                            contentPadding = menuItemPadding,
                            leadingIcon =
                                if (selectedEditionYear == null) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    null
                                },
                            onClick = {
                                showEditionMenu = false
                                if (selectedEditionYear != null) {
                                    requestTargetChange {
                                        onUpdateGridState {
                                            it.copy(
                                                selectedEditionYear = null,
                                                editionYearInitialized = true,
                                                draftValues = emptyMap(),
                                            )
                                        }
                                    }
                                }
                            },
                        )
                        editionYears.forEach { year ->
                            DropdownMenuItem(
                                text = { Text(year.toString()) },
                                contentPadding = menuItemPadding,
                                leadingIcon =
                                    if (selectedEditionYear == year) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    showEditionMenu = false
                                    if (selectedEditionYear != year) {
                                        requestTargetChange {
                                            onUpdateGridState {
                                                it.copy(
                                                    selectedEditionYear = year,
                                                    editionYearInitialized = true,
                                                    draftValues = emptyMap(),
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { showStateMenu = true },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("State: ${MarketStates.displayName(targetState.ifBlank { "used" })}")
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select market state")
                    }
                    OmnixDropdownMenu(
                        expanded = showStateMenu,
                        onDismissRequest = { showStateMenu = false },
                        modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).heightIn(max = 360.dp),
                    ) {
                        MarketStates.ALL_PRESETS.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text("$label ($code)") },
                                contentPadding = menuItemPadding,
                                leadingIcon =
                                    if (targetState.equals(code, ignoreCase = true)) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    showStateMenu = false
                                    if (!targetState.equals(code, ignoreCase = true)) {
                                        requestTargetChange {
                                            onUpdateGridState { it.copy(targetState = code, draftValues = emptyMap()) }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { showCurrencyMenu = true },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("Currency: $activeCurrency")
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select catalog currency")
                    }
                    OmnixDropdownMenu(
                        expanded = showCurrencyMenu,
                        onDismissRequest = { showCurrencyMenu = false },
                        modifier = Modifier.widthIn(min = 160.dp, max = 220.dp).heightIn(max = 360.dp),
                    ) {
                        sortedCurrencies.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code) },
                                contentPadding = menuItemPadding,
                                leadingIcon =
                                    if (activeCurrency.equals(code, ignoreCase = true)) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    showCurrencyMenu = false
                                    if (!activeCurrency.equals(code, ignoreCase = true)) {
                                        requestTargetChange {
                                            onUpdateGridState { it.copy(selectedCurrencyCode = code, draftValues = emptyMap()) }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                if (pendingBatchBaselines.isNotEmpty()) {
                    Button(
                        onClick = { onSaveBaselinesBatch(pendingBatchBaselines) },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save All Modified (${pendingBatchBaselines.size})")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Reference Item (press Enter in price box to save & advance)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Catalog Value ($catalogSource • $activeStateLabel • $activeCurrency)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
        }
        HorizontalDivider()

        if (displayedRefs.isEmpty()) {
            Text(
                text = if (state.isSearchingQuickPricing) "Searching catalog..." else "No catalog items match your current filters.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                ) {
                    itemsIndexed(displayedRefs, key = { _, ref -> ref.id }) { index, ref ->
                        val rowFocusRequester = remember(ref.id) { FocusRequester() }
                        DisposableEffect(ref.id) {
                            rowFocusRequesters[ref.id] = rowFocusRequester
                            onDispose { rowFocusRequesters.remove(ref.id) }
                        }

                        val allItemBaselines = state.baselinesByRefId[ref.id].orEmpty()
                        val existing =
                            allItemBaselines.firstOrNull {
                                it.marketState.equals(targetState, ignoreCase = true) &&
                                    it.catalogSource.equals(catalogSource, ignoreCase = true)
                            }
                        val otherBaselines =
                            remember(allItemBaselines, existing?.id, targetState) {
                                allItemBaselines
                                    .filter { it.id != existing?.id }
                                    .sortedWith(
                                        compareByDescending<CatalogBaselineModel> {
                                            it.marketState.equals(targetState, ignoreCase = true)
                                        }.thenByDescending { it.catalogSource },
                                    )
                            }
                        val savedFormatted = existing?.catalogValue?.let { formatTwoDecimals(it) }.orEmpty()
                        val valStr = draftValues[ref.id] ?: savedFormatted
                        val parsedVal = valStr.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                        val isInvalidInput = valStr.isNotBlank() && parsedVal == null
                        val isDirty =
                            parsedVal != null &&
                                (
                                    existing == null ||
                                        abs(existing.catalogValue - parsedVal) >= 0.005 ||
                                        !existing.currencyCode.equals(activeCurrency, ignoreCase = true)
                                )
                        val isSavedAndClean =
                            existing != null &&
                                !isDirty &&
                                valStr == savedFormatted &&
                                existing.currencyCode.equals(activeCurrency, ignoreCase = true)

                        fun commitRow() {
                            val parsed = parsedVal ?: return
                            if (!isDirty || catalogSource.isBlank()) return
                            onSaveBaseline(ref.id, targetState.ifBlank { "used" }, parsed, activeCurrency, catalogSource.trim())
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CatalogItemImage(
                                item = ref,
                                onLoadImageBlob = onLoadImageBlob,
                                modifier = Modifier.size(40.dp),
                                targetSize = 128,
                                enableHoverZoom = false,
                                enableLightbox = true,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val titleText = ref.displayTitle.ifBlank { "Untitled Item" }
                                Text(
                                    text = "${ref.catalogCode?.takeIf { it.isNotBlank() }?.let { "[$it] " }.orEmpty()}$titleText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${ref.countryName.orEmpty()} ${ref.issueYear?.toString().orEmpty()}".trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (otherBaselines.isNotEmpty()) {
                                    val summary =
                                        otherBaselines.take(3).joinToString(" • ") { b ->
                                            val statePrefix =
                                                if (b.marketState.equals(targetState, ignoreCase = true)) {
                                                    b.catalogSource
                                                } else {
                                                    "${MarketStates.displayName(b.marketState)} (${b.catalogSource})"
                                                }
                                            "$statePrefix ${b.currencyCode} ${formatTwoDecimals(b.catalogValue)}"
                                        }
                                    val moreSuffix = if (otherBaselines.size > 3) " +${otherBaselines.size - 3}" else ""
                                    Text(
                                        text = "Other: $summary$moreSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = { onOpenReferenceItem(ref.id) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = "Inspect reference item",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            OutlinedTextField(
                                value = valStr,
                                onValueChange = { newVal ->
                                    onUpdateGridState { it.copy(draftValues = it.draftValues + (ref.id to newVal)) }
                                },
                                label = { Text("Catalog ($activeCurrency)") },
                                isError = isInvalidInput,
                                singleLine = true,
                                keyboardOptions =
                                    KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next,
                                    ),
                                keyboardActions =
                                    KeyboardActions(
                                        onNext = {
                                            commitRow()
                                            val nextId = displayedRefs.getOrNull(index + 1)?.id
                                            if (nextId != null) {
                                                rowFocusRequesters[nextId]?.requestFocus()
                                            }
                                        },
                                        onDone = { commitRow() },
                                    ),
                                trailingIcon =
                                    if (isSavedAndClean) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "Saved",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                modifier = Modifier.width(160.dp).focusRequester(rowFocusRequester),
                            )
                            FilledTonalButton(
                                enabled = isDirty && catalogSource.isNotBlank(),
                                onClick = { commitRow() },
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "Save baseline", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                enabled = existing != null,
                                onClick = { existing?.let { onDeleteBaseline(it.id, ref.id) } },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete saved baseline",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    if (allMatchingRefs.size > displayedRefs.size) {
                        item(key = "load_more_quick_pricing") {
                            val remaining = allMatchingRefs.size - displayedRefs.size
                            val nextBatch = remaining.coerceAtMost(250)
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OutlinedButton(onClick = { displayLimit += 250 }) {
                                    Text("Load More (+$nextBatch of $remaining remaining)")
                                }
                            }
                        }
                    }
                }
                OmnixVerticalScrollbar(
                    listState = listState,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }

    if (showAdvancedSearch) {
        AdvancedSearchDialog(
            initialQuery = searchQuery,
            onDismissRequest = { showAdvancedSearch = false },
            onApplyQuery = { queryStr ->
                showAdvancedSearch = false
                onSearchChange(queryStr, selectedCategoryId, selectedCountryId)
            },
            fetchSuggestions = fetchSuggestions,
            fetchMatchCount = fetchMatchCount,
            dynamicDetailFields = dynamicDetailFields,
            showInventoryFields = false,
        )
    }

    pendingTargetChange?.let { applyChange ->
        AlertDialog(
            onDismissRequest = { pendingTargetChange = null },
            title = { Text("Unsaved Catalog Prices") },
            text = {
                Text(
                    "You have ${pendingBatchBaselines.size} unsaved catalog price(s) for " +
                        "$catalogSource ($activeStateLabel, $activeCurrency). Save them before switching?",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBaselinesBatch(pendingBatchBaselines)
                        pendingTargetChange = null
                        applyChange()
                    },
                ) {
                    Text("Save & Switch")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { pendingTargetChange = null }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            pendingTargetChange = null
                            applyChange()
                        },
                    ) {
                        Text("Discard & Switch")
                    }
                }
            },
        )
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
    var showStateMenu by remember { mutableStateOf(false) }
    var priorityStr by remember { mutableStateOf("10") }
    val menuItemPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val stateLabel =
                            if (marketState.isBlank()) {
                                "State: All States"
                            } else {
                                "State: ${MarketStates.displayName(marketState)}"
                            }
                        OutlinedButton(
                            onClick = { showStateMenu = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Text(stateLabel)
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select market state")
                        }
                        OmnixDropdownMenu(
                            expanded = showStateMenu,
                            onDismissRequest = { showStateMenu = false },
                            modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).heightIn(max = 360.dp),
                        ) {
                            DropdownMenuItem(
                                text = { Text("All States") },
                                contentPadding = menuItemPadding,
                                leadingIcon =
                                    if (marketState.isBlank()) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    marketState = ""
                                    showStateMenu = false
                                },
                            )
                            MarketStates.ALL_PRESETS.forEach { (code, label) ->
                                DropdownMenuItem(
                                    text = { Text("$label ($code)") },
                                    contentPadding = menuItemPadding,
                                    leadingIcon =
                                        if (marketState.equals(code, ignoreCase = true)) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else {
                                            null
                                        },
                                    onClick = {
                                        marketState = code
                                        showStateMenu = false
                                    },
                                )
                            }
                        }
                    }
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
