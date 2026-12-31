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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.catalog.ui.components.CatalogNavigationSidebar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.applyCountryFilter
import org.edranor.omnix.ui.components.applySectionFilter
import org.edranor.omnix.ui.components.applySetFilter
import org.edranor.omnix.ui.components.clearSetFilter
import org.edranor.omnix.ui.components.combineQueryWithCascadingFilters
import org.edranor.omnix.ui.components.extractCountryToken
import org.edranor.omnix.ui.components.extractSectionToken
import org.edranor.omnix.ui.components.extractSetToken
import org.edranor.omnix.ui.components.findActiveCountry
import org.edranor.omnix.ui.components.findActiveCountryGroup
import org.edranor.omnix.ui.components.findActiveSection
import org.edranor.omnix.ui.components.findActiveSet
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.removeCascadingFilters
import org.edranor.omnix.ui.components.removeCountryFilter
import org.edranor.omnix.ui.components.removeSectionFilter

/**
 * Dialog allowing users to select items from their catalog or saved datasets to add to a report or page.
 *
 * @param savedDatasets Available saved datasets to filter items by.
 * @param searchQuery Current search text filter.
 * @param selectedDataset Active dataset model or null if all items are selected.
 * @param items List of reference items to display.
 * @param onSearchQueryChange Callback invoked when search query text changes.
 * @param onDatasetSelected Callback invoked when a saved dataset is selected from dropdown.
 * @param onAddSelected Callback invoked when user confirms adding selected items by their IDs.
 * @param onLoadImageBlob Optional loader for image thumbnail bytes.
 * @param onDismiss Callback invoked to close the dialog.
 * @param fetchSuggestions Optional provider for autocomplete search suggestions.
 * @param fetchMatchCount Optional provider for query result count.
 * @param dynamicDetailFields Dynamic detail fields available for search and sort builder.
 * @param sortQuery Current sort query string.
 * @param onSortQueryChange Callback invoked when sort query changes.
 * @param initialShowSortBar Whether the sort bar starts expanded.
 * @param initialShowSearchBar Whether the search bar starts expanded.
 * @param title Title displayed in the dialog header.
 * @param confirmButtonText Optional label text for the confirm action button.
 * @param collectibleSets Available collectible sets to filter items by.
 * @param countries Available countries for catalog navigation sidebar.
 * @param countryGroups Available country groups for catalog navigation sidebar.
 * @param catalogSections Available catalog sections for catalog navigation sidebar.
 * @param itemCountsByCountry Item counts keyed by country identifier.
 * @param itemCountsBySection Item counts keyed by section identifier.
 * @param itemCountsByCountryAndSection Item counts keyed by (country, section) pair.
 * @param totalItemsCount Total items in the catalog for the active category.
 * @param initialShowSidebar Whether the navigation sidebar starts expanded.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogPickerDialog(
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    selectedDataset: SavedDatasetModel?,
    items: List<ReferenceItemModel>,
    onSearchQueryChange: (String) -> Unit,
    onDatasetSelected: (SavedDatasetModel?) -> Unit,
    onAddSelected: (List<String>) -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDismiss: () -> Unit,
    fetchSuggestions: (suspend (String, String) -> List<String>)? = null,
    fetchMatchCount: (suspend (String) -> Long)? = null,
    dynamicDetailFields: List<String> = emptyList(),
    sortQuery: String = "",
    onSortQueryChange: (String) -> Unit = {},
    initialShowSortBar: Boolean = false,
    initialShowSearchBar: Boolean = true,
    title: String = "Select Items to Add",
    confirmButtonText: String? = null,
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<CountryGroupModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    itemCountsByCountry: Map<String?, Long> = emptyMap(),
    itemCountsBySection: Map<String, Long> = emptyMap(),
    itemCountsByCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    totalItemsCount: Long = 0L,
    initialShowSidebar: Boolean = true,
) {
    val selectedIds = remember { mutableStateListOf<String>() }
    var expanded by remember { mutableStateOf(false) }
    var setExpanded by remember { mutableStateOf(false) }
    val nonCascadingQuery = removeCascadingFilters(searchQuery)
    val currentDataset =
        if (nonCascadingQuery.isNotEmpty()) {
            savedDatasets.find { it.queryString == nonCascadingQuery }
        } else {
            null
        } ?: selectedDataset
    val currentDatasetName = currentDataset?.name ?: "All Items"
    val currentSet = findActiveSet(collectibleSets, searchQuery)
    val currentSetName = currentSet?.name ?: "All Sets"

    val activeCountry = remember(countries, searchQuery) { findActiveCountry(countries, searchQuery) }
    val activeCountryGroup = remember(countryGroups, searchQuery) { findActiveCountryGroup(countryGroups, searchQuery) }
    val activeSection = remember(catalogSections, searchQuery) { findActiveSection(catalogSections, searchQuery) }
    val selectedCountryId = activeCountry?.id
    val selectedCountryGroupId = activeCountryGroup?.id
    val selectedSectionId = activeSection?.id

    val hasSidebarData = countries.isNotEmpty() || catalogSections.isNotEmpty()
    var showSidebar by remember { mutableStateOf(initialShowSidebar && hasSidebarData) }

    val sectionResolutionEngine = remember { org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine() }
    val filteredSets =
        remember(
            collectibleSets,
            selectedCountryId,
            selectedCountryGroupId,
            selectedSectionId,
            activeCountry,
            activeCountryGroup,
            activeSection,
            catalogSections,
            countryGroups,
        ) {
            if (selectedCountryId == null && selectedCountryGroupId == null && selectedSectionId == null) {
                collectibleSets
            } else {
                val groupMemberIds = activeCountryGroup?.memberCountryIds?.toSet().orEmpty()
                collectibleSets.filter { set ->
                    val matchesCountry =
                        when {
                            selectedCountryId != null ->
                                set.countryId == selectedCountryId ||
                                    set.countryName.equals(activeCountry.name, ignoreCase = true)
                            selectedCountryGroupId != null ->
                                set.countryId in groupMemberIds
                            else -> true
                        }
                    val matchesSection =
                        selectedSectionId == null ||
                            set.sectionId == selectedSectionId ||
                            set.sectionName.equals(activeSection.name, ignoreCase = true) ||
                            sectionResolutionEngine.resolveSectionForSet(set, catalogSections, countryGroups)?.id == selectedSectionId
                    matchesCountry && matchesSection
                }
            }
        }

    var showSearchBar by remember { mutableStateOf(initialShowSearchBar) }
    var showSortBar by remember { mutableStateOf(initialShowSortBar) }
    var searchModeRawText by remember { mutableStateOf(true) }
    var sortModeRawText by remember { mutableStateOf(true) }
    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }
    val searchChips =
        remember(searchQuery) {
            val cleanQuery = removeCascadingFilters(searchQuery)
            QueryChipHelper.parseSearchChips(cleanQuery)
        }
    val sortChips =
        remember(sortQuery) {
            QueryChipHelper.parseSortChips(sortQuery)
        }
    val effectiveDynamicDetails =
        remember(items, dynamicDetailFields) {
            (dynamicDetailFields + items.flatMap { it.details.keys }).distinct().sorted()
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.92f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Close",
                            )
                        }
                        Text(title, style = MaterialTheme.typography.titleLarge)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasSidebarData) {
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = TooltipAnchorPosition.Above,
                                    ),
                                tooltip = { PlainTooltip { Text(if (showSidebar) "Hide Sidebar" else "Show Sidebar") } },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { showSidebar = !showSidebar }) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerticalSplit,
                                        contentDescription = "Toggle Sidebar",
                                        tint =
                                            if (showSidebar) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            }
                        }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Toggle Search Bar") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Toggle Search Bar",
                                )
                            }
                        }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Toggle Sort Bar") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSortBar = !showSortBar }) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapVert,
                                    contentDescription = "Toggle Sort Bar",
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Box {
                            val setButtonText =
                                if (filteredSets.isNotEmpty() && filteredSets.size < collectibleSets.size) {
                                    "Set: $currentSetName (${filteredSets.size})"
                                } else {
                                    "Set: $currentSetName"
                                }
                            OutlinedButton(
                                onClick = { setExpanded = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = setButtonText,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (setExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Select Set",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = setExpanded,
                                onDismissRequest = { setExpanded = false },
                                modifier = Modifier.widthIn(min = 360.dp, max = 520.dp),
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All Sets") },
                                    onClick = {
                                        setExpanded = false
                                        clearSetFilter(searchQuery, currentSet, onSearchQueryChange)
                                    },
                                )
                                val setsToDisplay = if (filteredSets.isNotEmpty()) filteredSets else collectibleSets
                                if (filteredSets.isEmpty() && collectibleSets.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "No sets in current section",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        enabled = false,
                                        onClick = {},
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                                setsToDisplay.forEach { set ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(set.name)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "(${set.memberItemsCount})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            setExpanded = false
                                            applySetFilter(searchQuery, set.name, onSearchQueryChange)
                                        },
                                    )
                                }
                                if (filteredSets.isNotEmpty() && filteredSets.size < collectibleSets.size) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Show All Sets (${collectibleSets.size})...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                        onClick = {
                                            setExpanded = false
                                            val clean = removeSectionFilter(removeCountryFilter(searchQuery))
                                            onSearchQueryChange(clean)
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Box {
                            OutlinedButton(
                                onClick = { expanded = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = "Filter: $currentDatasetName",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Select Filter",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("All Items") },
                                    onClick = {
                                        expanded = false
                                        onDatasetSelected(null)
                                    },
                                )
                                savedDatasets.forEach { ds ->
                                    DropdownMenuItem(
                                        text = { Text(ds.name) },
                                        onClick = {
                                            expanded = false
                                            onDatasetSelected(ds)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(visible = showSearchBar) {
                    val filterSearchQuery = removeCascadingFilters(searchQuery)
                    val setToken = extractSetToken(searchQuery)
                    val countryToken = extractCountryToken(searchQuery)
                    val sectionToken = extractSectionToken(searchQuery)
                    CatalogSearchBar(
                        searchQuery = filterSearchQuery,
                        searchChips = searchChips,
                        searchModeRawText = searchModeRawText,
                        onSearchModeRawTextChange = { searchModeRawText = it },
                        onSearchQueryChange = { newFilterQuery ->
                            val compositeQuery =
                                combineQueryWithCascadingFilters(
                                    filterQuery = newFilterQuery,
                                    countryToken = countryToken,
                                    sectionToken = sectionToken,
                                    setToken = setToken,
                                )
                            onSearchQueryChange(compositeQuery)
                        },
                        onShowAdvancedSearch = { showAdvancedSearch = true },
                        onClose = { showSearchBar = false },
                    )
                }

                AnimatedVisibility(visible = showSortBar) {
                    CatalogSortBar(
                        sortQuery = sortQuery,
                        sortChips = sortChips,
                        sortModeRawText = sortModeRawText,
                        onSortModeRawTextChange = { sortModeRawText = it },
                        onSortQueryChange = onSortQueryChange,
                        onShowAdvancedSort = { showAdvancedSort = true },
                        onClose = { showSortBar = false },
                    )
                }

                if (showAdvancedSearch) {
                    val nonCascadingQuery = removeCascadingFilters(searchQuery)
                    val setToken = extractSetToken(searchQuery)
                    val countryToken = extractCountryToken(searchQuery)
                    val sectionToken = extractSectionToken(searchQuery)
                    AdvancedSearchDialog(
                        initialQuery = nonCascadingQuery,
                        onDismissRequest = { showAdvancedSearch = false },
                        onApplyQuery = { queryStr ->
                            val compositeQuery =
                                combineQueryWithCascadingFilters(
                                    filterQuery = queryStr,
                                    countryToken = countryToken,
                                    sectionToken = sectionToken,
                                    setToken = setToken,
                                )
                            onSearchQueryChange(compositeQuery)
                            showAdvancedSearch = false
                        },
                        fetchSuggestions = fetchSuggestions,
                        fetchMatchCount = { query ->
                            val compositeQuery =
                                combineQueryWithCascadingFilters(
                                    filterQuery = query,
                                    countryToken = countryToken,
                                    sectionToken = sectionToken,
                                    setToken = setToken,
                                )
                            fetchMatchCount?.invoke(compositeQuery) ?: 0L
                        },
                        dynamicDetailFields = effectiveDynamicDetails,
                        showInventoryFields = false,
                        savedFilters = savedDatasets,
                    )
                }

                if (showAdvancedSort) {
                    AdvancedSortDialog(
                        initialSortQuery = sortQuery,
                        onDismissRequest = { showAdvancedSort = false },
                        onApplySort = { queryStr ->
                            onSortQueryChange(queryStr)
                            showAdvancedSort = false
                            showSortBar = true
                        },
                        dynamicDetailFields = effectiveDynamicDetails,
                    )
                }

                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (showSidebar && hasSidebarData) {
                        CatalogNavigationSidebar(
                            countries = countries,
                            countryGroups = countryGroups,
                            selectedCountryId = selectedCountryId,
                            selectedCountryGroupId = selectedCountryGroupId,
                            selectedSectionId = selectedSectionId,
                            allSections = catalogSections,
                            totalItemsCount = if (totalItemsCount > 0L) totalItemsCount else items.size.toLong(),
                            itemCountsByCountry = itemCountsByCountry,
                            itemCountsBySection = itemCountsBySection,
                            itemCountsByCountryAndSection = itemCountsByCountryAndSection,
                            onSelectAll = {
                                val clean = removeSectionFilter(removeCountryFilter(searchQuery))
                                onSearchQueryChange(clean)
                            },
                            onSelectCountry = { country ->
                                val clean = removeSectionFilter(removeCountryFilter(searchQuery))
                                applyCountryFilter(clean, country.name, onSearchQueryChange)
                            },
                            onSelectCountryGroup = { group ->
                                val clean = removeSectionFilter(removeCountryFilter(searchQuery))
                                val token = "country_group:\"${group.name}\""
                                val composite = if (clean.isBlank()) token else "$clean AND $token"
                                onSearchQueryChange(composite)
                            },
                            onSelectSection = { country, section ->
                                val clean = removeSectionFilter(searchQuery)
                                val withCountry =
                                    if (country != null && extractCountryToken(clean) == null) {
                                        val cToken = "country:\"${country.name}\""
                                        if (clean.isBlank()) cToken else "$clean AND $cToken"
                                    } else {
                                        clean
                                    }
                                applySectionFilter(withCountry, section.name, onSearchQueryChange)
                            },
                            onCloseSidebar = { showSidebar = false },
                            modifier = Modifier.width(260.dp).fillMaxHeight(),
                        )
                        VerticalDivider(
                            modifier = Modifier.fillMaxHeight(),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val gridState = rememberLazyGridState()
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 200.dp),
                            state = gridState,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .pageUpDownScroll(gridState, autoFocus = false),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(items) { item ->
                                val isSelected = selectedIds.contains(item.id)
                                Card(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (isSelected) selectedIds.remove(item.id) else selectedIds.add(item.id)
                                            },
                                    colors =
                                        CardDefaults.cardColors(
                                            containerColor =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                            item = item,
                                            modifier = Modifier.size(48.dp).padding(end = 8.dp),
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            val displayText = item.catalogCode?.takeIf { it.isNotBlank() } ?: item.displayTitle
                                            Text(displayText, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val formattedFaceValue =
                                                item.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" } ?: item.faceValue
                                            if (!formattedFaceValue.isNullOrBlank()) {
                                                Text(
                                                    formattedFaceValue,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            val issueDate = item.issueDate
                                            if (!issueDate.isNullOrBlank()) {
                                                Text(
                                                    issueDate,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            } else if (item.issueYear != null) {
                                                Text(
                                                    item.issueYear.toString(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (selectedIds.isNotEmpty()) {
                            Text(
                                text = "${selectedIds.size} item${if (selectedIds.size > 1) "s" else ""} selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(onClick = { selectedIds.clear() }) {
                                Text("Clear Selection")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val btnLabel = confirmButtonText ?: "Add"
                        Button(onClick = { onAddSelected(selectedIds) }, enabled = selectedIds.isNotEmpty()) {
                            Text("$btnLabel ${if (selectedIds.isNotEmpty()) "(${selectedIds.size})" else ""}")
                        }
                    }
                }
            }
        }
    }
}
