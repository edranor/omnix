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

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * Dialog enabling search, filtering, and selection of catalog items to add as set members.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
internal fun AddItemsToSetDialog(
    setName: String,
    targetCategoryId: String?,
    candidateItems: List<ReferenceItemModel>,
    isLoadingCandidates: Boolean,
    savedFilters: List<SavedDatasetModel>,
    existingMemberItemIds: Set<String>,
    onFilterChanged: (filterQuery: String?, sortQuery: String?) -> Unit,
    onAddSelected: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    fetchSuggestions: (suspend (String, String) -> List<String>)? = null,
    fetchMatchCount: (suspend (String) -> Long)? = null,
    dynamicDetailFields: List<String> = emptyList(),
) {
    var searchQuery by remember { mutableStateOf("") }
    var sortQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<SavedDatasetModel?>(null) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }

    var showSearchBar by remember { mutableStateOf(true) }
    var showSortBar by remember { mutableStateOf(false) }
    var searchModeRawText by remember { mutableStateOf(true) }
    var sortModeRawText by remember { mutableStateOf(true) }
    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }

    val selectedIds = remember { mutableStateListOf<String>() }

    val applicableSavedFilters =
        remember(savedFilters, targetCategoryId) {
            savedFilters.filter { it.categoryId.isBlank() || it.categoryId == targetCategoryId }
        }

    val searchChips =
        remember(searchQuery) {
            QueryChipHelper.parseSearchChips(searchQuery)
        }
    val sortChips =
        remember(sortQuery) {
            QueryChipHelper.parseSortChips(sortQuery)
        }
    val effectiveDynamicDetails =
        remember(candidateItems, dynamicDetailFields) {
            (dynamicDetailFields + candidateItems.flatMap { it.details.keys }).distinct().sorted()
        }

    val displayedCandidates =
        remember(candidateItems, existingMemberItemIds) {
            candidateItems.filter { it.id !in existingMemberItemIds }
        }

    val selectedCount = selectedIds.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.90f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Close",
                            )
                        }
                        Column {
                            Text(
                                text = "Add Items to $setName",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Search or filter catalog items to add as set members",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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
                                    tint =
                                        if (showSearchBar) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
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
                                    tint =
                                        if (showSortBar) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            }
                        }

                        if (applicableSavedFilters.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box {
                                OutlinedButton(
                                    onClick = { filterDropdownExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "Filter: ${selectedFilter?.name ?: "All Items"}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector =
                                            if (filterDropdownExpanded) {
                                                Icons.Outlined.ExpandLess
                                            } else {
                                                Icons.Outlined.ExpandMore
                                            },
                                        contentDescription = "Select Saved Filter",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = filterDropdownExpanded,
                                    onDismissRequest = { filterDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Items") },
                                        onClick = {
                                            filterDropdownExpanded = false
                                            selectedFilter = null
                                            searchQuery = ""
                                            onFilterChanged("", sortQuery)
                                        },
                                    )
                                    applicableSavedFilters.forEach { sf ->
                                        DropdownMenuItem(
                                            text = { Text(sf.name) },
                                            onClick = {
                                                filterDropdownExpanded = false
                                                selectedFilter = sf
                                                searchQuery = sf.queryString
                                                val newSort = sf.sortQuery ?: sortQuery
                                                sortQuery = newSort
                                                onFilterChanged(sf.queryString, newSort)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedVisibility(visible = showSearchBar) {
                    CatalogSearchBar(
                        searchQuery = searchQuery,
                        searchChips = searchChips,
                        searchModeRawText = searchModeRawText,
                        onSearchModeRawTextChange = { searchModeRawText = it },
                        onSearchQueryChange = { newQuery ->
                            searchQuery = newQuery
                            selectedFilter = applicableSavedFilters.find { it.queryString == newQuery }
                            onFilterChanged(newQuery, sortQuery)
                        },
                        onShowAdvancedSearch = { showAdvancedSearch = true },
                        onClose = {
                            searchQuery = ""
                            selectedFilter = null
                            onFilterChanged("", sortQuery)
                        },
                    )
                }

                AnimatedVisibility(visible = showSortBar) {
                    CatalogSortBar(
                        sortQuery = sortQuery,
                        sortChips = sortChips,
                        sortModeRawText = sortModeRawText,
                        onSortModeRawTextChange = { sortModeRawText = it },
                        onSortQueryChange = { newSort ->
                            sortQuery = newSort
                            onFilterChanged(searchQuery, newSort)
                        },
                        onShowAdvancedSort = { showAdvancedSort = true },
                        onClose = {
                            sortQuery = ""
                            onFilterChanged(searchQuery, "")
                        },
                    )
                }

                if (showAdvancedSearch) {
                    AdvancedSearchDialog(
                        initialQuery = searchQuery,
                        onDismissRequest = { showAdvancedSearch = false },
                        onApplyQuery = { queryStr ->
                            searchQuery = queryStr
                            showAdvancedSearch = false
                            selectedFilter = applicableSavedFilters.find { it.queryString == queryStr }
                            onFilterChanged(queryStr, sortQuery)
                        },
                        fetchSuggestions = fetchSuggestions,
                        fetchMatchCount = fetchMatchCount,
                        dynamicDetailFields = effectiveDynamicDetails,
                        showInventoryFields = false,
                        savedFilters = applicableSavedFilters,
                    )
                }

                if (showAdvancedSort) {
                    AdvancedSortDialog(
                        initialSortQuery = sortQuery,
                        onDismissRequest = { showAdvancedSort = false },
                        onApplySort = { sortStr ->
                            sortQuery = sortStr
                            showAdvancedSort = false
                            showSortBar = true
                            onFilterChanged(searchQuery, sortStr)
                        },
                        dynamicDetailFields = effectiveDynamicDetails,
                    )
                }

                // Selection status & Select All / Deselect All
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Available: ${displayedCandidates.size} • Selected: $selectedCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (displayedCandidates.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    displayedCandidates.forEach { item ->
                                        if (!selectedIds.contains(item.id)) {
                                            selectedIds.add(item.id)
                                        }
                                    }
                                },
                            ) {
                                Text("Select All")
                            }
                        }
                        if (selectedCount > 0) {
                            TextButton(onClick = { selectedIds.clear() }) {
                                Text("Deselect All")
                            }
                        }
                    }
                }

                // Candidate items grid
                if (isLoadingCandidates) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                    }
                } else if (displayedCandidates.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text =
                                if (candidateItems.isEmpty()) {
                                    "No catalog items found in this category."
                                } else {
                                    "No items match your search or filter."
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val gridState = rememberLazyGridState()
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        state = gridState,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pageUpDownScroll(gridState, autoFocus = false),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(displayedCandidates, key = { it.id }) { item ->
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
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                    ),
                                border =
                                    if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                                        },
                                        modifier = Modifier.size(28.dp).padding(end = 4.dp),
                                    )
                                    CatalogItemImage(
                                        item = item,
                                        imagePath = item.primaryImage,
                                        onLoadImageBlob = onLoadImageBlob,
                                        modifier = Modifier.size(48.dp).padding(end = 8.dp),
                                        enableHoverZoom = false,
                                        enableLightbox = false,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val catalogCode = item.catalogCode
                                        if (!catalogCode.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = catalogCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                        }
                                        Text(
                                            text = item.displayTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val subMeta =
                                            buildList {
                                                item.displayFaceValue.takeIf { !it.isNullOrBlank() && it != "Unknown" }?.let { add(it) }
                                                (item.issueDate?.takeIf { it.isNotBlank() } ?: item.issueYear?.toString())?.let { add(it) }
                                                item.displayCountry?.takeIf { it.isNotBlank() }?.let { add(it) }
                                            }.joinToString(" • ")
                                        if (subMeta.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = subMeta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onAddSelected(selectedIds.toList()) },
                        enabled = selectedCount > 0,
                    ) {
                        Text(if (selectedCount > 0) "Add Selected ($selectedCount)" else "Add Selected")
                    }
                }
            }
        }
    }
}
