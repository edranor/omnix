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

package org.edranor.omnix.companion.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.edranor.omnix.companion.domain.CompanionOwnershipInfo
import org.edranor.omnix.companion.domain.CompanionOwnershipStatus
import org.edranor.omnix.companion.domain.resolveOwnershipInfo
import org.edranor.omnix.companion.ui.dialogs.CompanionAcquireItemDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionAcquireLotDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionCountryPickerDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionSearchBuilderDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionSectionPickerDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionSetPickerDialog
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.presentation.CatalogIntent
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.formatPrice
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LotAllocationItemInput
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Single-column bourse touch browsing and search tab in Omnix Companion.
 *
 * @param viewModel Injected [CatalogViewModel] providing items and query filtering.
 * @param onSelectItem Callback invoked when a user taps a reference item card.
 * @param referenceItemsRepository Repository to query real-time inventory ownership.
 * @param inventoryRepository Optional repository for inventory and lot transactions.
 * @param collectibleSetRepository Optional repository for collectible set details.
 * @param conditionsRepository Optional repository for reference conditions.
 * @param settingsRepository Optional repository for device and acquisition settings.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionCatalogTab(
    viewModel: CatalogViewModel,
    onSelectItem: (ReferenceItemModel) -> Unit,
    referenceItemsRepository: ReferenceItemsRepository? = getKoin().getOrNull(),
    inventoryRepository: InventoryRepository? = getKoin().getOrNull(),
    collectibleSetRepository: CollectibleSetRepository? = getKoin().getOrNull(),
    conditionsRepository: ConditionsRepository? = getKoin().getOrNull(),
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val collectibleSets by viewModel.collectibleSets.collectAsState()
    val items = state.items ?: emptyList()
    val totalItems = state.totalItems
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val availableLocations by (inventoryRepository?.getAllLocationViews() ?: emptyFlow()).collectAsState(emptyList())
    val defaultLocationName by (settingsRepository?.defaultAcquisitionLocation ?: MutableStateFlow(SettingsRepository.DEFAULT_ACQUISITION_LOCATION)).collectAsState()

    var conditions by remember { mutableStateOf<List<ConditionModel>>(emptyList()) }
    val baseCurrency by (inventoryRepository?.getBaseCurrency()?.collectAsState(initial = null) ?: remember { mutableStateOf(null) })
    val effectiveCurrency = remember(baseCurrency) { baseCurrency?.ifBlank { null } ?: getDefaultSystemCurrency() }
    LaunchedEffect(Unit) {
        conditions = conditionsRepository?.getAllConditions()?.firstOrNull() ?: emptyList()
    }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showSectionPicker by remember { mutableStateOf(false) }
    var showSetPicker by remember { mutableStateOf(false) }
    var showSearchBuilder by remember { mutableStateOf(false) }
    var showAcquireSetDialog by remember { mutableStateOf(false) }
    var setItemsToAcquire by remember { mutableStateOf<List<LotAllocationItemInput>>(emptyList()) }
    var acquiringItem by remember { mutableStateOf<ReferenceItemModel?>(null) }

    val sectionResolutionEngine = remember { SectionResolutionEngine() }
    val sectionsForResolution =
        remember(state.allSections, state.catalogSections) {
            if (state.allSections.isNotEmpty()) state.allSections else state.catalogSections
        }
    val filteredSets =
        remember(collectibleSets, state.selectedCountryId, state.selectedSectionId, sectionsForResolution, state.countryGroups) {
            collectibleSets.filter { set ->
                val matchesCountry =
                    state.selectedCountryId == null ||
                        set.countryId == state.selectedCountryId ||
                        (
                            set.countryId == null &&
                                set.sectionId != null &&
                                sectionsForResolution.any { sec ->
                                    sec.id == set.sectionId && sec.countryId == state.selectedCountryId
                                }
                        )
                val matchesSection =
                    state.selectedSectionId == null ||
                        run {
                            val resolved = sectionResolutionEngine.resolveSectionForSet(set, sectionsForResolution, state.countryGroups)
                            resolved?.id == state.selectedSectionId || set.sectionId == state.selectedSectionId
                        }
                matchesCountry && matchesSection
            }
        }

    val selectedCountry =
        remember(state.countries, state.selectedCountryId) {
            state.countries.find { it.id == state.selectedCountryId }
        }
    val selectedSection =
        remember(state.catalogSections, state.selectedSectionId) {
            state.catalogSections.find { it.id == state.selectedSectionId }
        }
    val selectedSet =
        remember(filteredSets, state.selectedSetId) {
            filteredSets.find { it.id == state.selectedSetId }
        }

    LaunchedEffect(state.selectedSetId, collectibleSets, filteredSets) {
        if (state.selectedSetId != null && collectibleSets.isNotEmpty() && filteredSets.none { it.id == state.selectedSetId }) {
            viewModel.processIntent(CatalogIntent.SelectSet(null))
        }
    }

    val isFiltered =
        state.selectedCountryId != null ||
            state.selectedSectionId != null ||
            state.selectedSetId != null ||
            state.filterMissingFromCollection ||
            state.searchQuery.isNotBlank()

    // Detect when scrolling near the bottom to trigger next page load
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItemCount = listState.layoutInfo.totalItemsCount
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItemCount > 0 && lastVisibleIndex >= totalItemCount - 5
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && items.size < totalItems) {
            viewModel.processIntent(CatalogIntent.SetPage(state.currentPage + 1))
        }
    }

    val activeFilterLabels =
        remember(
            state.searchQuery,
            selectedCountry,
            selectedSection,
            selectedSet,
            state.filterMissingFromCollection,
        ) {
            buildList {
                if (state.searchQuery.isNotBlank()) add("\"${state.searchQuery}\"")
                selectedCountry?.let { c ->
                    add(c.code?.takeIf { it.isNotBlank() } ?: c.effectiveDisplayName)
                }
                selectedSection?.let { s ->
                    add(s.displayName?.takeIf { it.isNotBlank() } ?: s.name)
                }
                selectedSet?.let { s ->
                    add(s.name)
                }
                if (state.filterMissingFromCollection) {
                    add("Missing ★")
                }
            }
        }
    val hasActiveFilters = activeFilterLabels.isNotEmpty()

    var isFiltersExpanded by remember { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = Dimens.paddingMedium)) {
        // Accordion Header Bar
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { isFiltersExpanded = !isFiltersExpanded },
            shape = RoundedCornerShape(10.dp),
            color =
                if (hasActiveFilters) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
            border =
                BorderStroke(
                    1.dp,
                    if (hasActiveFilters) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (hasActiveFilters) Icons.Outlined.FilterList else Icons.Outlined.Search,
                        contentDescription = null,
                        tint = if (hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (hasActiveFilters) activeFilterLabels.joinToString(" • ") else "Search & Filter Catalog",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (hasActiveFilters) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasActiveFilters) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (totalItems == 1L) "1 item" else "$totalItems items",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (isFiltersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isFiltersExpanded) "Collapse filters" else "Expand filters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Accordion Content: Search Input and Filter Chips
        AnimatedVisibility(
            visible = isFiltersExpanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                // Fast touch compact search input
                Surface(
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(top = 2.dp, bottom = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.processIntent(CatalogIntent.SetSearchQuery(it)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { innerTextField ->
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search catalog (code, year, title...)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            },
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.processIntent(CatalogIntent.SetSearchQuery("")) },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { showSearchBuilder = true },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Search Builder",
                                modifier = Modifier.size(18.dp),
                                tint = if (state.searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Touch Filter Chips: Category, Country, Section, Set, Missing Only
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Category Filter Chip (shown when multi-category database)
                    if (state.categories.size > 1) {
                        val activeCategory = state.categories.find { it.id == state.activeCategoryId }
                        FilterChip(
                            selected = true,
                            onClick = { showCategoryPicker = true },
                            label = {
                                Text(
                                    text = activeCategory?.displayName ?: activeCategory?.name ?: "Category",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 110.dp),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Layers,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }

                    // Country Filter Chip
                    val isCountryActive = selectedCountry != null
                    FilterChip(
                        selected = isCountryActive,
                        onClick = { showCountryPicker = true },
                        label = {
                            Text(
                                text = selectedCountry?.code?.takeIf { it.isNotBlank() } ?: selectedCountry?.effectiveDisplayName ?: "Country",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 90.dp),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        trailingIcon = {
                            if (isCountryActive) {
                                Box(
                                    modifier =
                                        Modifier.size(24.dp).clickable {
                                            viewModel.processIntent(CatalogIntent.SelectCountry(null))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear country filter",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )

                    // Section Filter Chip
                    val isSectionActive = selectedSection != null
                    FilterChip(
                        selected = isSectionActive,
                        onClick = { showSectionPicker = true },
                        label = {
                            Text(
                                text = selectedSection?.displayName?.takeIf { it.isNotBlank() } ?: selectedSection?.name ?: "Section",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 110.dp),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        trailingIcon = {
                            if (isSectionActive) {
                                Box(
                                    modifier =
                                        Modifier.size(24.dp).clickable {
                                            viewModel.processIntent(CatalogIntent.SelectSection(null))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear section filter",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )

                    // Set Filter Chip
                    val isSetActive = selectedSet != null
                    FilterChip(
                        selected = isSetActive,
                        onClick = { showSetPicker = true },
                        label = {
                            Text(
                                text = selectedSet?.name ?: "Set",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 110.dp),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CollectionsBookmark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        trailingIcon = {
                            if (isSetActive) {
                                Box(
                                    modifier =
                                        Modifier.size(24.dp).clickable {
                                            viewModel.processIntent(CatalogIntent.SelectSet(null))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear set filter",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )

                    // Missing Only Toggle Icon Button (compact 32dp icon button, saves space)
                    val isMissing = state.filterMissingFromCollection
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (isMissing) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.5f,
                                )
                            },
                        border =
                            BorderStroke(
                                1.dp,
                                if (isMissing) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = 0.6f,
                                    )
                                },
                            ),
                        modifier =
                            Modifier
                                .size(32.dp)
                                .clickable {
                                    viewModel.processIntent(CatalogIntent.SetFilterMissingFromCollection(!isMissing))
                                },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMissing) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Missing Only",
                                tint = if (isMissing) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Summary bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (totalItems == 1L) "1 item found" else "$totalItems items found",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isFiltered) {
                            Text(
                                text = "Reset Filters",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                                modifier =
                                    Modifier.clickable {
                                        viewModel.processIntent(CatalogIntent.SetSearchQuery(""))
                                        viewModel.processIntent(CatalogIntent.SelectCountry(null))
                                        viewModel.processIntent(CatalogIntent.SelectSection(null))
                                        viewModel.processIntent(CatalogIntent.SelectSet(null))
                                        viewModel.processIntent(CatalogIntent.SetFilterMissingFromCollection(false))
                                    }.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    state.categories.firstOrNull { it.id == state.activeCategoryId }?.let { cat ->
                        Text(
                            text = cat.displayName ?: cat.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier =
                                if (state.categories.size > 1) {
                                    Modifier.clickable { showCategoryPicker = true }.padding(horizontal = 4.dp, vertical = 2.dp)
                                } else {
                                    Modifier
                                },
                        )
                    }
                }
            }
        }

        if (selectedSet != null && items.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedSet.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${items.size} items in set",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val memberItems = collectibleSetRepository?.getSetItems(selectedSet.id)?.firstOrNull()
                                val inputs =
                                    if (!memberItems.isNullOrEmpty()) {
                                        memberItems.map { mi ->
                                            LotAllocationItemInput(
                                                id = mi.referenceItemId,
                                                title = mi.title,
                                                catalogCode = mi.catalogCode,
                                                catalogPrice = mi.catalogPrice,
                                                faceValue = mi.faceValueNum,
                                            )
                                        }
                                    } else {
                                        items.map { itm ->
                                            LotAllocationItemInput(
                                                id = itm.id,
                                                title = itm.title,
                                                catalogCode = itm.catalogCode,
                                                catalogPrice = null,
                                                faceValue = itm.faceValueNum,
                                            )
                                        }
                                    }
                                setItemsToAcquire = inputs
                                showAcquireSetDialog = true
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Acquire Set", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

        // Catalog items list
        if (state.items == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        if (state.searchQuery.isNotBlank()) {
                            "No catalog items match \"${state.searchQuery}\""
                        } else {
                            "No catalog items found in the current collection snapshot."
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                items(
                    items = items,
                    key = { it.id },
                ) { item ->
                    CompanionCatalogItemCard(
                        item = item,
                        viewModel = viewModel,
                        referenceItemsRepository = referenceItemsRepository,
                        onClick = { onSelectItem(item) },
                        onAddWanted = {
                            scope.launch {
                                val newId = "inv_" + generateUuidString()
                                val newItem =
                                    InventoryItemModel(
                                        id = newId,
                                        referenceItemId = item.id,
                                        conditionId = null,
                                        status = InventoryStatus.WANTED,
                                        customAttributes = "{}",
                                    )
                                inventoryRepository?.insertInventoryItem(newItem)
                                val result =
                                    snackbarHostState.showSnackbar(
                                        message = "Added \"${item.title}\" to Want List",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short,
                                    )
                                if (result == SnackbarResult.ActionPerformed) {
                                    inventoryRepository?.deleteInventoryItem(newId)
                                }
                            }
                        },
                        onAcquire = {
                            acquiringItem = item
                        },
                    )
                }

                if (items.size < totalItems) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }

        if (showCategoryPicker && state.categories.size > 1) {
            AlertDialog(
                onDismissRequest = { showCategoryPicker = false },
                title = { Text("Select Category") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    ) {
                        state.categories.forEach { cat ->
                            val isSelected = cat.id == state.activeCategoryId
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.processIntent(CatalogIntent.SetActiveCategory(cat.id))
                                            showCategoryPicker = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = cat.displayName ?: cat.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCategoryPicker = false }) {
                        Text("Close")
                    }
                },
            )
        }

        if (showCountryPicker) {
            CompanionCountryPickerDialog(
                countries = state.countries,
                selectedCountryId = state.selectedCountryId,
                itemCounts = state.itemCountsByCountry,
                onSelectCountry = { country ->
                    viewModel.processIntent(CatalogIntent.SelectCountry(country))
                },
                onDismissRequest = { showCountryPicker = false },
            )
        }

        if (showSectionPicker) {
            CompanionSectionPickerDialog(
                sections = state.catalogSections,
                selectedSectionId = state.selectedSectionId,
                itemCounts = state.itemCountsBySection,
                onSelectSection = { section ->
                    viewModel.processIntent(CatalogIntent.SelectSection(section))
                },
                onDismissRequest = { showSectionPicker = false },
            )
        }

        if (showSetPicker) {
            CompanionSetPickerDialog(
                sets = filteredSets,
                selectedSetId = state.selectedSetId,
                onSelectSet = { set ->
                    viewModel.processIntent(CatalogIntent.SelectSet(set))
                },
                onDismissRequest = { showSetPicker = false },
                activeCountryName = selectedCountry?.effectiveDisplayName,
                activeSectionName = selectedSection?.displayName?.takeIf { it.isNotBlank() } ?: selectedSection?.name,
            )
        }

        if (showSearchBuilder) {
            CompanionSearchBuilderDialog(
                initialQuery = state.searchQuery,
                dynamicDetails = state.dynamicDetails,
                onApplyQuery = { query ->
                    viewModel.processIntent(CatalogIntent.SetSearchQuery(query))
                },
                onDismiss = { showSearchBuilder = false },
                fetchMatchCount = { query -> viewModel.getMatchCount(query) },
            )
        }

        if (showAcquireSetDialog && setItemsToAcquire.isNotEmpty()) {
            CompanionAcquireLotDialog(
                items = setItemsToAcquire,
                initialLotName = selectedSet?.name ?: "Set",
                initialLotType = LotType.SET,
                catalogSetId = selectedSet?.id,
                conditions = conditions,
                locations = availableLocations,
                initialLocationName = defaultLocationName,
                currency = effectiveCurrency,
                onConfirm = { lot, itemAllocations, conditionId, locationName ->
                    scope.launch {
                        val locQuantities =
                            if (!locationName.isNullOrBlank() && !locationName.equals("None", ignoreCase = true)) {
                                val locId = inventoryRepository?.ensureLocationExists(name = locationName, type = "Storage")
                                locId?.let {
                                    listOf(
                                        InventoryItemLocationQuantityModel(
                                            locationId = it,
                                            locationName = locationName,
                                            quantity = 1,
                                        ),
                                    )
                                } ?: emptyList()
                            } else {
                                emptyList()
                            }

                        inventoryRepository?.insertInventoryLot(lot)
                        val newItems: List<InventoryItemModel> =
                            itemAllocations.map { alloc ->
                                InventoryItemModel(
                                    id = generateUuidString(),
                                    lotId = lot.id,
                                    referenceItemId = alloc.itemId,
                                    status = InventoryStatus.OWNED,
                                    conditionId = conditionId,
                                    customAttributes = "{}",
                                    locationQuantities = locQuantities,
                                    acquisitionDate = lot.acquisitionDate,
                                    acquisitionDateNum = lot.acquisitionDateNum,
                                    acquiredFrom = lot.seller,
                                    financialDetails =
                                        FinancialDetails(
                                            currency = lot.currency,
                                            purchasePrice = alloc.allocatedPurchasePrice,
                                            costAdditional = alloc.allocatedAdditionalCost,
                                        ),
                                )
                            }
                        inventoryRepository?.insertInventoryItems(newItems)
                        showAcquireSetDialog = false
                        snackbarHostState.showSnackbar(
                            message = "Acquired \"${lot.name}\" (${newItems.size} items added to collection)",
                            duration = SnackbarDuration.Short,
                        )
                    }
                },
                onDismiss = { showAcquireSetDialog = false },
            )
        }

        acquiringItem?.let { item ->
            CompanionAcquireItemDialog(
                itemTitle = item.displayTitle,
                catalogCode = item.catalogCode,
                conditions = conditions,
                locations = availableLocations,
                initialLocationName = defaultLocationName,
                currency = effectiveCurrency,
                onConfirm = { price, seller, date, conditionId, locationName ->
                    scope.launch {
                        val locQuantities =
                            if (!locationName.isNullOrBlank() && !locationName.equals("None", ignoreCase = true)) {
                                val locId = inventoryRepository?.ensureLocationExists(name = locationName, type = "Storage")
                                locId?.let {
                                    listOf(
                                        InventoryItemLocationQuantityModel(
                                            locationId = it,
                                            locationName = locationName,
                                            quantity = 1,
                                        ),
                                    )
                                } ?: emptyList()
                            } else {
                                emptyList()
                            }

                        val newId = "inv_" + generateUuidString()
                        val newItem =
                            InventoryItemModel(
                                id = newId,
                                referenceItemId = item.id,
                                conditionId = conditionId,
                                status = InventoryStatus.OWNED,
                                customAttributes = "{}",
                                locationQuantities = locQuantities,
                                acquisitionDate = date,
                                acquisitionDateNum = date?.let { parseDateToNum(it) },
                                acquiredFrom = seller,
                                financialDetails =
                                    FinancialDetails(
                                        purchasePrice = price,
                                        currency = effectiveCurrency,
                                    ),
                            )
                        inventoryRepository?.insertInventoryItem(newItem)
                        acquiringItem = null
                        val result =
                            snackbarHostState.showSnackbar(
                                message = "Acquired \"${item.title}\"",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short,
                            )
                        if (result == SnackbarResult.ActionPerformed) {
                            inventoryRepository?.deleteInventoryItem(newId)
                        }
                    }
                },
                onDismiss = { acquiringItem = null },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/**
 * Mobile touch card displaying a catalog item with thumbnail, metadata, and ownership badge.
 */
@Composable
private fun CompanionCatalogItemCard(
    item: ReferenceItemModel,
    viewModel: CatalogViewModel,
    referenceItemsRepository: ReferenceItemsRepository?,
    onClick: () -> Unit,
    onAddWanted: () -> Unit,
    onAcquire: () -> Unit,
) {
    var ownershipInfo by remember(item.id) {
        mutableStateOf(CompanionOwnershipInfo(status = CompanionOwnershipStatus.NOT_OWNED))
    }

    LaunchedEffect(item.id, referenceItemsRepository) {
        if (referenceItemsRepository != null) {
            referenceItemsRepository.getInventorySummaryForReferenceItem(item.id).collect { summaries ->
                ownershipInfo = resolveOwnershipInfo(summaries)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Thumbnail image
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(72.dp),
                tonalElevation = 1.dp,
            ) {
                CatalogItemImage(
                    item = item,
                    onLoadImageBlob = viewModel::loadImageBlob,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Details and ownership
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Title and year
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    item.issueYear?.let { year ->
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }

                // Catalog code & country
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.catalogCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item.countryName?.let { country ->
                        Text(
                            text = country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }

                // Face value / denomination if present
                item.faceValue?.let { fv ->
                    Text(
                        text = fv,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Ownership badge and quick actions
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompanionOwnershipBadge(ownership = ownershipInfo)

                    when (ownershipInfo.status) {
                        CompanionOwnershipStatus.NOT_OWNED -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { onAddWanted() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.StarBorder,
                                        contentDescription = "Add to Want List",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "+ Want",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        CompanionOwnershipStatus.WANTED -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable { onAcquire() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Acquire",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "Acquire",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                        else -> {
                            // Owned, For Sale, Sold: tapping the card views full specimen details
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders a color-coded chip indicating ownership status (Owned, Wanted, or Not Owned).
 */
@Composable
fun CompanionOwnershipBadge(
    ownership: CompanionOwnershipInfo,
    modifier: Modifier = Modifier,
) {
    val style =
        when (ownership.status) {
            CompanionOwnershipStatus.OWNED -> {
                val label =
                    if (ownership.quantity > 1) {
                        "Owned (${ownership.quantity})"
                    } else {
                        "Owned"
                    } + (ownership.condition?.let { " • $it" } ?: "")
                OwnershipBadgeStyle(
                    bgColor = Color(0xFF2E7D32).copy(alpha = 0.15f),
                    textColor = Color(0xFF2E7D32),
                    text = label,
                    icon = Icons.Outlined.Check,
                )
            }
            CompanionOwnershipStatus.FOR_SALE -> {
                val label = if (ownership.quantity > 1) "Disposal (${ownership.quantity})" else "Disposal"
                OwnershipBadgeStyle(
                    bgColor = Color(0xFFE65100).copy(alpha = 0.15f),
                    textColor = Color(0xFFE65100),
                    text = label,
                    icon = Icons.Outlined.Sell,
                )
            }
            CompanionOwnershipStatus.WANTED -> {
                OwnershipBadgeStyle(
                    bgColor = Color(0xFFF57F17).copy(alpha = 0.15f),
                    textColor = Color(0xFFF57F17),
                    text = "Wanted",
                    icon = Icons.Outlined.Star,
                )
            }
            CompanionOwnershipStatus.SOLD -> {
                val label = "Sold" + (ownership.soldPrice?.let { " • ${formatPrice(it, "$")}" } ?: "")
                OwnershipBadgeStyle(
                    bgColor = Color(0xFF7B1FA2).copy(alpha = 0.15f),
                    textColor = Color(0xFF7B1FA2),
                    text = label,
                    icon = Icons.Outlined.Payments,
                )
            }
            CompanionOwnershipStatus.NOT_OWNED -> {
                OwnershipBadgeStyle(
                    bgColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = "Not Owned",
                    icon = null,
                )
            }
        }

    Surface(
        modifier = modifier.padding(top = 2.dp),
        shape = RoundedCornerShape(6.dp),
        color = style.bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            style.icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = style.textColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = style.text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Medium,
                color = style.textColor,
            )
        }
    }
}

private data class OwnershipBadgeStyle(
    val bgColor: Color,
    val textColor: Color,
    val text: String,
    val icon: ImageVector?,
)
