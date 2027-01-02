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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.supportsLocalPlugins
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.QuickPricingFilter
import org.edranor.omnix.feature.valuation.domain.QuickPricingSort
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.presentation.QuickPricingGridState
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.feature.valuation.presentation.quickPricingDraftKey
import org.edranor.omnix.ui.components.OmnixDropdownMenu
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar

private const val QUICK_PRICING_PAGE_SIZE = 250
private const val MIN_EDITION_YEAR = 1990
private const val MAX_OTHER_BASELINES_SHOWN = 3
internal val VALUATION_MENU_ITEM_PADDING = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
internal val VALUATION_DROPDOWN_MAX_HEIGHT = 360.dp
private val SEARCHABLE_DROPDOWN_MAX_HEIGHT = 380.dp

/** Action callbacks for [QuickPricingGridTab]. */
internal data class QuickPricingGridCallbacks(
    val onSearchChange: (query: String, categoryId: String?, countryId: String?) -> Unit,
    val onUpdateGridState: ((QuickPricingGridState) -> QuickPricingGridState) -> Unit,
    val fetchSuggestions: suspend (String, String) -> List<String>,
    val fetchMatchCount: suspend (String) -> Long,
    val onSaveBaseline: (referenceItemId: String, marketState: String, value: Double, currency: String, source: String) -> Unit,
    val onSaveBaselinesBatch: (List<CatalogBaselineModel>) -> Unit,
    val onDeleteBaseline: (baselineId: String, referenceItemId: String, marketState: String) -> Unit,
    val onLoadImageBlob: suspend (String) -> ByteArray?,
    val onOpenReferenceItem: (String) -> Unit,
    val onSelectImportFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onReadImportFile: (suspend (String) -> String?)? = null,
    val onExtractBaselinesFromImage: (
        suspend (org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest) ->
        org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
    )? = null,
    val onFetchOpenCodeModels: (suspend (opencodeUrl: String) -> Result<List<String>>)? = null,
    val onBindCatalogPagePhotoBridge: (((bytes: ByteArray, filename: String) -> Unit) -> Unit)? = null,
    val onUnbindCatalogPagePhotoBridge: (() -> Unit)? = null,
    val onPreviewBaselineImport: (
        suspend (String, org.edranor.omnix.feature.valuation.domain.BaselineImportOptions) ->
        org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportPreview
    )? = null,
    val onCommitBaselineImport: ((List<org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow>) -> Unit)? = null,
    val onSaveBaselineImportPrefs: ((org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences) -> Unit)? = null,
    val onLaunchEbaySoldSearch: ((items: List<ReferenceItemModel>, preferredPublisherCode: String?) -> Unit)? = null,
)

/** Option entry rendered inside [SelectableDropdownPill]. */
internal data class DropdownOption<T>(
    val value: T,
    val label: String,
)

/**
 * Tab 3: Fast inline Quick-Pricing Grid for entering state catalog baselines from a desk catalog.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun QuickPricingGridTab(
    state: ValuationToolsUiState,
    callbacks: QuickPricingGridCallbacks,
) {
    val listState = rememberLazyListState()
    val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var searchModeRawText by remember { mutableStateOf(true) }
    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showImportBaselinesDialog by remember { mutableStateOf(false) }
    var pendingTargetChange by remember { mutableStateOf<(() -> Unit)?>(null) }

    val grid = state.quickPricingGrid
    val targetState = grid.targetState.ifBlank { ValuationTriageEngine.DEFAULT_MARKET_STATE }
    val secondaryTargetState =
        grid.secondaryTargetState
            .ifBlank {
                if (targetState.equals(ValuationTriageEngine.DEFAULT_MARKET_STATE, ignoreCase = true)) {
                    "mint_unhinged"
                } else {
                    ValuationTriageEngine.DEFAULT_MARKET_STATE
                }
            }
    val activeStates =
        remember(grid.sideBySideMode, targetState, secondaryTargetState) {
            if (grid.sideBySideMode && !secondaryTargetState.equals(targetState, ignoreCase = true)) {
                listOf(targetState, secondaryTargetState)
            } else {
                listOf(targetState)
            }
        }
    val selectedEditionYear = if (grid.editionYearInitialized) grid.selectedEditionYear else state.currentYear
    val activeCurrency = grid.selectedCurrencyCode?.takeIf { it.isNotBlank() } ?: state.baseCurrency
    val selectedPublisher =
        remember(state.publishers, grid.selectedPublisherId) {
            state.publishers.firstOrNull { it.id == grid.selectedPublisherId } ?: state.publishers.firstOrNull()
        }
    val catalogSource =
        remember(selectedPublisher, selectedEditionYear) {
            ValuationTriageEngine.formatCatalogSource(selectedPublisher?.name, selectedEditionYear)
        }
    val activeStateLabel = activeStates.joinToString(" & ") { MarketStates.displayName(it) }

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

    val postFilter =
        remember(grid.ownedOnly, grid.missingBaselineOnly, targetState, catalogSource, grid.sortBy) {
            QuickPricingFilter(
                ownedOnly = grid.ownedOnly,
                missingBaselineOnly = grid.missingBaselineOnly,
                targetMarketState = targetState,
                targetCatalogSource = catalogSource.ifBlank { null },
                sortBy = grid.sortBy,
            )
        }

    var displayLimit by remember(
        searchQuery,
        selectedCategoryId,
        selectedCountryId,
        grid.ownedOnly,
        grid.missingBaselineOnly,
        grid.sortBy,
    ) {
        mutableStateOf(QUICK_PRICING_PAGE_SIZE)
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

    val pendingBatchBaselines =
        remember(grid.draftValues, state.baselinesByRefId, activeStates, catalogSource, activeCurrency) {
            buildPendingBaselines(
                draftValues = grid.draftValues,
                baselinesByRefId = state.baselinesByRefId,
                activeStates = activeStates,
                catalogSource = catalogSource,
                activeCurrency = activeCurrency,
            )
        }

    fun requestTargetChange(apply: () -> Unit) {
        if (pendingBatchBaselines.isNotEmpty()) pendingTargetChange = apply else apply()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CatalogSearchBar(
            searchQuery = searchQuery,
            searchChips = searchChips,
            searchModeRawText = searchModeRawText,
            onSearchModeRawTextChange = { searchModeRawText = it },
            onSearchQueryChange = { newQuery -> callbacks.onSearchChange(newQuery, selectedCategoryId, selectedCountryId) },
            onShowAdvancedSearch = { showAdvancedSearch = true },
            onClose = { callbacks.onSearchChange("", selectedCategoryId, selectedCountryId) },
        )

        QuickPricingFilterStrip(
            state = state,
            displayedCount = displayedRefs.size,
            totalMatchingCount = allMatchingRefs.size,
            onSearchChange = callbacks.onSearchChange,
            onUpdateGridState = callbacks.onUpdateGridState,
        )

        QuickPricingTargetStrip(
            state = state,
            selectedPublisher = selectedPublisher,
            selectedEditionYear = selectedEditionYear,
            targetState = targetState,
            sideBySideMode = grid.sideBySideMode,
            secondaryTargetState = secondaryTargetState,
            activeCurrency = activeCurrency,
            pendingBatchBaselines = pendingBatchBaselines,
            onRequestTargetChange = ::requestTargetChange,
            onUpdateGridState = callbacks.onUpdateGridState,
            onSaveBaselinesBatch = callbacks.onSaveBaselinesBatch,
            onOpenImportDialog =
                if (callbacks.onPreviewBaselineImport != null && callbacks.onCommitBaselineImport != null) {
                    { showImportBaselinesDialog = true }
                } else {
                    null
                },
            onLaunchEbaySoldSearch =
                if (supportsLocalPlugins && callbacks.onLaunchEbaySoldSearch != null && allMatchingRefs.isNotEmpty()) {
                    { callbacks.onLaunchEbaySoldSearch.invoke(allMatchingRefs, selectedPublisher?.code) }
                } else {
                    null
                },
        )

        QuickPricingColumnHeader(
            catalogSource = catalogSource,
            activeStateLabel = activeStateLabel,
            activeCurrency = activeCurrency,
        )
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
                        QuickPricingRow(
                            ref = ref,
                            allItemBaselines = state.baselinesByRefId[ref.id].orEmpty(),
                            draftValues = grid.draftValues,
                            activeStates = activeStates,
                            catalogSource = catalogSource,
                            activeCurrency = activeCurrency,
                            rowFocusRequesters = rowFocusRequesters,
                            nextRefId = displayedRefs.getOrNull(index + 1)?.id,
                            callbacks = callbacks,
                        )
                    }
                    if (allMatchingRefs.size > displayedRefs.size) {
                        item(key = "load_more_quick_pricing") {
                            val remaining = allMatchingRefs.size - displayedRefs.size
                            val nextBatch = remaining.coerceAtMost(QUICK_PRICING_PAGE_SIZE)
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OutlinedButton(onClick = { displayLimit += QUICK_PRICING_PAGE_SIZE }) {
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

    if (showImportBaselinesDialog && callbacks.onPreviewBaselineImport != null && callbacks.onCommitBaselineImport != null) {
        CatalogBaselineImportDialog(
            state = state,
            initialCatalogSource = catalogSource,
            initialEditionYear = selectedEditionYear,
            initialCurrency = activeCurrency,
            callbacks =
                BaselineImportDialogCallbacks(
                    onSelectFile = callbacks.onSelectImportFile,
                    onReadFile = { path -> callbacks.onReadImportFile?.invoke(path) },
                    onExtractFromImage = callbacks.onExtractBaselinesFromImage,
                    onFetchOpenCodeModels = callbacks.onFetchOpenCodeModels,
                    onBindPhotoBridge = callbacks.onBindCatalogPagePhotoBridge,
                    onUnbindPhotoBridge = callbacks.onUnbindCatalogPagePhotoBridge,
                    onPreview = callbacks.onPreviewBaselineImport,
                    onCommit = callbacks.onCommitBaselineImport,
                    onSavePreferences = callbacks.onSaveBaselineImportPrefs,
                    onDismiss = { showImportBaselinesDialog = false },
                ),
        )
    }

    if (showAdvancedSearch) {
        AdvancedSearchDialog(
            initialQuery = searchQuery,
            onDismissRequest = { showAdvancedSearch = false },
            onApplyQuery = { queryStr ->
                showAdvancedSearch = false
                callbacks.onSearchChange(queryStr, selectedCategoryId, selectedCountryId)
            },
            fetchSuggestions = callbacks.fetchSuggestions,
            fetchMatchCount = callbacks.fetchMatchCount,
            dynamicDetailFields = dynamicDetailFields,
            showInventoryFields = false,
        )
    }

    pendingTargetChange?.let { applyChange ->
        UnsavedBaselinesDialog(
            pendingCount = pendingBatchBaselines.size,
            catalogSource = catalogSource,
            activeStateLabel = activeStateLabel,
            activeCurrency = activeCurrency,
            onSaveAndSwitch = {
                callbacks.onSaveBaselinesBatch(pendingBatchBaselines)
                pendingTargetChange = null
                applyChange()
            },
            onDiscardAndSwitch = {
                pendingTargetChange = null
                applyChange()
            },
            onDismiss = { pendingTargetChange = null },
        )
    }
}

private fun buildPendingBaselines(
    draftValues: Map<String, String>,
    baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
    activeStates: List<String>,
    catalogSource: String,
    activeCurrency: String,
): List<CatalogBaselineModel> {
    if (catalogSource.isBlank()) return emptyList()
    val allowedStates = activeStates.map { it.trim().lowercase() }.toSet()
    return draftValues.entries.mapNotNull { (compositeKey, rawText) ->
        val sepIndex = compositeKey.lastIndexOf('|')
        if (sepIndex <= 0) return@mapNotNull null
        val refId = compositeKey.substring(0, sepIndex)
        val marketState = compositeKey.substring(sepIndex + 1)
        if (marketState !in allowedStates) return@mapNotNull null
        val parsed = rawText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 } ?: return@mapNotNull null
        val existing =
            ValuationTriageEngine.findMatchingBaseline(
                baselines = baselinesByRefId[refId].orEmpty(),
                marketState = marketState,
                catalogSource = catalogSource,
            )
        if (!ValuationTriageEngine.isBaselineValueChanged(existing, parsed, activeCurrency)) {
            return@mapNotNull null
        }
        CatalogBaselineModel(
            referenceItemId = refId,
            marketState = marketState,
            catalogValue = parsed,
            currencyCode = activeCurrency,
            catalogSource = catalogSource.trim(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun QuickPricingFilterStrip(
    state: ValuationToolsUiState,
    displayedCount: Int,
    totalMatchingCount: Int,
    onSearchChange: (query: String, categoryId: String?, countryId: String?) -> Unit,
    onUpdateGridState: ((QuickPricingGridState) -> QuickPricingGridState) -> Unit,
) {
    val grid = state.quickPricingGrid
    val searchQuery = state.quickPricingQuery
    val selectedCategoryId = state.quickPricingCategoryId
    val selectedCountryId = state.quickPricingCountryId
    val sortedCountries = remember(state.countries) { state.countries.sortedBy { it.name.lowercase() } }
    val categoryOptions =
        remember(state.categories) {
            listOf(DropdownOption<String?>(null, "All Categories")) +
                state.categories.map { cat ->
                    DropdownOption<String?>(cat.id, cat.displayName?.takeIf { it.isNotBlank() } ?: cat.name)
                }
        }
    val sortOptions =
        remember {
            QuickPricingSort.entries.map { DropdownOption(it, it.displayLabel) }
        }
    val hasActiveFilters =
        searchQuery.isNotBlank() ||
            selectedCategoryId != null ||
            selectedCountryId != null ||
            grid.ownedOnly ||
            grid.missingBaselineOnly

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val activeCategory = state.categories.firstOrNull { it.id == selectedCategoryId }
        val catLabel = activeCategory?.displayName?.takeIf { it.isNotBlank() } ?: activeCategory?.name ?: "All Categories"
        SelectableDropdownPill(
            buttonLabel = catLabel,
            contentDescription = "Filter by category",
            options = categoryOptions,
            selectedValue = selectedCategoryId,
            onSelect = { catId -> onSearchChange(searchQuery, catId, selectedCountryId) },
        )

        SearchableCountryDropdownPill(
            countries = sortedCountries,
            selectedCountryId = selectedCountryId,
            onSelectCountry = { countryId -> onSearchChange(searchQuery, selectedCategoryId, countryId) },
        )

        SelectableDropdownPill(
            buttonLabel = "Sort: ${grid.sortBy.displayLabel}",
            contentDescription = "Sort items",
            options = sortOptions,
            selectedValue = grid.sortBy,
            minMenuWidth = 200.dp,
            maxMenuWidth = 260.dp,
            onSelect = { sort -> onUpdateGridState { it.copy(sortBy = sort) } },
        )

        FilterChip(
            selected = grid.ownedOnly,
            onClick = { onUpdateGridState { it.copy(ownedOnly = !it.ownedOnly) } },
            label = { Text("Owned Only (${state.ownedReferenceItemIds.size})") },
        )

        FilterChip(
            selected = grid.missingBaselineOnly,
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
                    totalMatchingCount > displayedCount -> "Showing $displayedCount of $totalMatchingCount items"
                    else -> "$totalMatchingCount item(s)"
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun QuickPricingTargetStrip(
    state: ValuationToolsUiState,
    selectedPublisher: PublisherModel?,
    selectedEditionYear: Int?,
    targetState: String,
    sideBySideMode: Boolean,
    secondaryTargetState: String,
    activeCurrency: String,
    pendingBatchBaselines: List<CatalogBaselineModel>,
    onRequestTargetChange: (() -> Unit) -> Unit,
    onUpdateGridState: ((QuickPricingGridState) -> QuickPricingGridState) -> Unit,
    onSaveBaselinesBatch: (List<CatalogBaselineModel>) -> Unit,
    onOpenImportDialog: (() -> Unit)? = null,
    onLaunchEbaySoldSearch: (() -> Unit)? = null,
) {
    val publisherOptions =
        remember(state.publishers) {
            state.publishers.map { pub ->
                val label =
                    if (pub.code.isNotBlank() && !pub.code.equals(pub.name, ignoreCase = true)) {
                        "${pub.name} (${pub.code})"
                    } else {
                        pub.name
                    }
                DropdownOption(pub.id, label)
            }
        }
    val editionOptions =
        remember(state.currentYear) {
            listOf(DropdownOption<Int?>(null, "Undated")) +
                (state.currentYear downTo MIN_EDITION_YEAR).map { DropdownOption<Int?>(it, it.toString()) }
        }
    val stateOptions =
        remember {
            MarketStates.ALL_PRESETS.map { (code, label) -> DropdownOption(code, "$label ($code)") }
        }
    val currencyOptions =
        remember(state.currencies, state.baseCurrency) {
            state.currencies
                .map { it.code.uppercase() }
                .ifEmpty { listOf(state.baseCurrency.uppercase()) }
                .distinct()
                .sorted()
                .map { DropdownOption(it, it) }
        }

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

            SelectableDropdownPill(
                buttonLabel = "Publisher: ${selectedPublisher?.name ?: "Select Publisher"}",
                contentDescription = "Select catalog publisher",
                options = publisherOptions,
                selectedValue = selectedPublisher?.id,
                emptyLabel = "No publishers in Reference Data",
                minMenuWidth = 240.dp,
                onSelect = { pubId ->
                    if (selectedPublisher?.id != pubId) {
                        onRequestTargetChange {
                            onUpdateGridState { it.copy(selectedPublisherId = pubId, draftValues = emptyMap()) }
                        }
                    }
                },
            )

            SelectableDropdownPill(
                buttonLabel = "Edition: ${selectedEditionYear?.toString() ?: "Undated"}",
                contentDescription = "Select catalog edition year",
                options = editionOptions,
                selectedValue = selectedEditionYear,
                minMenuWidth = 160.dp,
                maxMenuWidth = 220.dp,
                onSelect = { year ->
                    if (selectedEditionYear != year) {
                        onRequestTargetChange {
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

            SelectableDropdownPill(
                buttonLabel = "State: ${MarketStates.displayName(targetState)}",
                contentDescription = "Select market state",
                options = stateOptions,
                selectedValue = targetState,
                matchesSelected = { a, b -> a.equals(b, ignoreCase = true) },
                minMenuWidth = 240.dp,
                onSelect = { code ->
                    if (!targetState.equals(code, ignoreCase = true)) {
                        onRequestTargetChange {
                            onUpdateGridState { it.copy(targetState = code, draftValues = emptyMap()) }
                        }
                    }
                },
            )

            FilterChip(
                selected = sideBySideMode,
                onClick = {
                    val toggled = !sideBySideMode
                    val resolvedSecondary =
                        if (secondaryTargetState.equals(targetState, ignoreCase = true)) {
                            if (targetState.equals(ValuationTriageEngine.DEFAULT_MARKET_STATE, ignoreCase = true)) {
                                "mint_unhinged"
                            } else {
                                ValuationTriageEngine.DEFAULT_MARKET_STATE
                            }
                        } else {
                            secondaryTargetState
                        }
                    onUpdateGridState {
                        it.copy(sideBySideMode = toggled, secondaryTargetState = resolvedSecondary)
                    }
                },
                label = { Text("Side-by-Side") },
            )

            if (sideBySideMode) {
                SelectableDropdownPill(
                    buttonLabel = "2nd: ${MarketStates.displayName(secondaryTargetState)}",
                    contentDescription = "Select second market state",
                    options = stateOptions,
                    selectedValue = secondaryTargetState,
                    matchesSelected = { a, b -> a.equals(b, ignoreCase = true) },
                    minMenuWidth = 240.dp,
                    onSelect = { code ->
                        if (!secondaryTargetState.equals(code, ignoreCase = true)) {
                            onRequestTargetChange {
                                onUpdateGridState { it.copy(secondaryTargetState = code, draftValues = emptyMap()) }
                            }
                        }
                    },
                )
            }

            SelectableDropdownPill(
                buttonLabel = "Currency: $activeCurrency",
                contentDescription = "Select catalog currency",
                options = currencyOptions,
                selectedValue = activeCurrency,
                matchesSelected = { a, b -> a.equals(b, ignoreCase = true) },
                minMenuWidth = 160.dp,
                maxMenuWidth = 220.dp,
                onSelect = { code ->
                    if (!activeCurrency.equals(code, ignoreCase = true)) {
                        onRequestTargetChange {
                            onUpdateGridState { it.copy(selectedCurrencyCode = code, draftValues = emptyMap()) }
                        }
                    }
                },
            )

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
            if (onOpenImportDialog != null) {
                OutlinedButton(onClick = onOpenImportDialog) {
                    Text("Import / Scan Page")
                }
            }
            if (onLaunchEbaySoldSearch != null) {
                OutlinedButton(onClick = onLaunchEbaySoldSearch) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Search eBay Sold")
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun QuickPricingColumnHeader(
    catalogSource: String,
    activeStateLabel: String,
    activeCurrency: String,
) {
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
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun QuickPricingRow(
    ref: ReferenceItemModel,
    allItemBaselines: List<CatalogBaselineModel>,
    draftValues: Map<String, String>,
    activeStates: List<String>,
    catalogSource: String,
    activeCurrency: String,
    rowFocusRequesters: MutableMap<String, FocusRequester>,
    nextRefId: String?,
    callbacks: QuickPricingGridCallbacks,
) {
    val activeBaselineIds =
        remember(allItemBaselines, activeStates, catalogSource) {
            activeStates
                .mapNotNull { st ->
                    ValuationTriageEngine.findMatchingBaseline(allItemBaselines, st, catalogSource)?.id
                }.toSet()
        }
    val primaryState = activeStates.firstOrNull() ?: ValuationTriageEngine.DEFAULT_MARKET_STATE
    val otherBaselines =
        remember(allItemBaselines, activeBaselineIds, primaryState) {
            allItemBaselines
                .filter { it.id !in activeBaselineIds }
                .sortedWith(
                    compareByDescending<CatalogBaselineModel> {
                        it.marketState.equals(primaryState, ignoreCase = true)
                    }.thenByDescending { it.catalogSource },
                )
        }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CatalogItemImage(
            item = ref,
            onLoadImageBlob = callbacks.onLoadImageBlob,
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
                Text(
                    text = formatOtherBaselinesSummary(otherBaselines, primaryState),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { callbacks.onOpenReferenceItem(ref.id) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = "Inspect reference item",
                modifier = Modifier.size(18.dp),
            )
        }
        activeStates.forEachIndexed { stateIdx, stateCode ->
            val focusKey = quickPricingDraftKey(ref.id, stateCode)
            val nextFocusKey =
                if (stateIdx + 1 < activeStates.size) {
                    quickPricingDraftKey(ref.id, activeStates[stateIdx + 1])
                } else {
                    nextRefId?.let { quickPricingDraftKey(it, primaryState) }
                }
            val existing = ValuationTriageEngine.findMatchingBaseline(allItemBaselines, stateCode, catalogSource)
            BaselinePriceCell(
                focusKey = focusKey,
                fieldLabel =
                    if (activeStates.size > 1) {
                        "${MarketStates.displayName(stateCode)} ($activeCurrency)"
                    } else {
                        "Catalog ($activeCurrency)"
                    },
                existing = existing,
                draftValue = draftValues[focusKey],
                catalogSource = catalogSource,
                activeCurrency = activeCurrency,
                compact = activeStates.size > 1,
                rowFocusRequesters = rowFocusRequesters,
                nextFocusKey = nextFocusKey,
                onDraftChange = { newVal ->
                    callbacks.onUpdateGridState { it.copy(draftValues = it.draftValues + (focusKey to newVal)) }
                },
                onSave = { parsed ->
                    callbacks.onSaveBaseline(ref.id, stateCode, parsed, activeCurrency, catalogSource.trim())
                },
                onDelete = { baselineId ->
                    callbacks.onDeleteBaseline(baselineId, ref.id, stateCode)
                },
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun BaselinePriceCell(
    focusKey: String,
    fieldLabel: String,
    existing: CatalogBaselineModel?,
    draftValue: String?,
    catalogSource: String,
    activeCurrency: String,
    compact: Boolean,
    rowFocusRequesters: MutableMap<String, FocusRequester>,
    nextFocusKey: String?,
    onDraftChange: (String) -> Unit,
    onSave: (Double) -> Unit,
    onDelete: (String) -> Unit,
) {
    val cellFocusRequester = remember(focusKey) { FocusRequester() }
    DisposableEffect(focusKey) {
        rowFocusRequesters[focusKey] = cellFocusRequester
        onDispose { rowFocusRequesters.remove(focusKey) }
    }

    val savedFormatted = existing?.catalogValue?.let { formatTwoDecimals(it) }.orEmpty()
    val valStr = draftValue ?: savedFormatted
    val parsedVal = valStr.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
    val isInvalidInput = valStr.isNotBlank() && parsedVal == null
    val isDirty =
        parsedVal != null &&
            ValuationTriageEngine.isBaselineValueChanged(existing, parsedVal, activeCurrency)
    val isSavedAndClean =
        existing != null &&
            !isDirty &&
            valStr == savedFormatted &&
            existing.currencyCode.equals(activeCurrency, ignoreCase = true)

    fun commitCell() {
        val parsed = parsedVal ?: return
        if (!isDirty || catalogSource.isBlank()) return
        onSave(parsed)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = valStr,
            onValueChange = onDraftChange,
            label = { Text(fieldLabel, maxLines = 1) },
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
                        commitCell()
                        if (nextFocusKey != null) {
                            rowFocusRequesters[nextFocusKey]?.requestFocus()
                        }
                    },
                    onDone = { commitCell() },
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
            modifier = Modifier.width(if (compact) 140.dp else 160.dp).focusRequester(cellFocusRequester),
        )
        FilledTonalButton(
            enabled = isDirty && catalogSource.isNotBlank(),
            onClick = ::commitCell,
            contentPadding = if (compact) PaddingValues(horizontal = 8.dp) else PaddingValues(horizontal = 16.dp),
        ) {
            Icon(Icons.Outlined.Save, contentDescription = "Save baseline", modifier = Modifier.size(16.dp))
        }
        IconButton(
            enabled = existing != null,
            onClick = { existing?.let { onDelete(it.id) } },
            modifier = if (compact) Modifier.size(32.dp) else Modifier,
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Delete saved baseline",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatOtherBaselinesSummary(
    otherBaselines: List<CatalogBaselineModel>,
    targetState: String,
): String {
    val summary =
        otherBaselines.take(MAX_OTHER_BASELINES_SHOWN).joinToString(" • ") { b ->
            val label =
                if (b.marketState.equals(targetState, ignoreCase = true)) {
                    b.catalogSource
                } else {
                    "${MarketStates.displayName(b.marketState)} (${b.catalogSource})"
                }
            "$label ${b.currencyCode} ${formatTwoDecimals(b.catalogValue)}"
        }
    val remaining = otherBaselines.size - MAX_OTHER_BASELINES_SHOWN
    val suffix = if (remaining > 0) " +$remaining" else ""
    return "Other: $summary$suffix"
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun <T> SelectableDropdownPill(
    buttonLabel: String,
    contentDescription: String,
    options: List<DropdownOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier.height(40.dp),
    minMenuWidth: Dp = 220.dp,
    maxMenuWidth: Dp = 340.dp,
    emptyLabel: String? = null,
    matchesSelected: (T, T?) -> Boolean = { option, selected -> option == selected },
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = buttonModifier,
        ) {
            Text(buttonLabel)
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = contentDescription)
        }
        OmnixDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = minMenuWidth, max = maxMenuWidth).heightIn(max = VALUATION_DROPDOWN_MAX_HEIGHT),
        ) {
            if (options.isEmpty() && emptyLabel != null) {
                DropdownMenuItem(
                    text = { Text(emptyLabel) },
                    contentPadding = VALUATION_MENU_ITEM_PADDING,
                    enabled = false,
                    onClick = { expanded = false },
                )
            } else {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        contentPadding = VALUATION_MENU_ITEM_PADDING,
                        leadingIcon =
                            if (matchesSelected(option.value, selectedValue)) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                        onClick = {
                            expanded = false
                            onSelect(option.value)
                        },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun SearchableCountryDropdownPill(
    countries: List<CountryModel>,
    selectedCountryId: String?,
    onSelectCountry: (String?) -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier.height(40.dp),
) {
    var expanded by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    val filteredCountries =
        remember(countries, searchText) {
            val q = searchText.trim()
            if (q.isBlank()) {
                countries
            } else {
                countries.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.code?.contains(q, ignoreCase = true) == true
                }
            }
        }
    val countryLabel = countries.firstOrNull { it.id == selectedCountryId }?.name ?: "All Countries"

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = buttonModifier,
        ) {
            Text(countryLabel)
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Filter by country")
        }
        OmnixDropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                searchText = ""
            },
            modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).heightIn(max = SEARCHABLE_DROPDOWN_MAX_HEIGHT),
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search countries...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )
            if (searchText.isBlank()) {
                DropdownMenuItem(
                    text = { Text("All Countries") },
                    contentPadding = VALUATION_MENU_ITEM_PADDING,
                    leadingIcon =
                        if (selectedCountryId == null) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                    onClick = {
                        expanded = false
                        searchText = ""
                        onSelectCountry(null)
                    },
                )
            }
            if (filteredCountries.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No matching countries") },
                    contentPadding = VALUATION_MENU_ITEM_PADDING,
                    enabled = false,
                    onClick = {},
                )
            } else {
                filteredCountries.forEach { country ->
                    DropdownMenuItem(
                        text = { Text(country.name) },
                        contentPadding = VALUATION_MENU_ITEM_PADDING,
                        leadingIcon =
                            if (selectedCountryId == country.id) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                        onClick = {
                            expanded = false
                            searchText = ""
                            onSelectCountry(country.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun UnsavedBaselinesDialog(
    pendingCount: Int,
    catalogSource: String,
    activeStateLabel: String,
    activeCurrency: String,
    onSaveAndSwitch: () -> Unit,
    onDiscardAndSwitch: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unsaved Catalog Prices") },
        text = {
            Text(
                "You have $pendingCount unsaved catalog price(s) for " +
                    "$catalogSource ($activeStateLabel, $activeCurrency). Save them before switching?",
            )
        },
        confirmButton = {
            Button(onClick = onSaveAndSwitch) {
                Text("Save & Switch")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                TextButton(onClick = onDiscardAndSwitch) {
                    Text("Discard & Switch")
                }
            }
        },
    )
}
