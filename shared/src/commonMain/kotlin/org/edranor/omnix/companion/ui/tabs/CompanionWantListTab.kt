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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.edranor.omnix.companion.ui.dialogs.CompanionAcquireItemDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionAcquireLotDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionDisposeLotDialog
import org.edranor.omnix.companion.ui.dialogs.CompanionDispositionDialog
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.formatPrice
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LotAllocationItemInput
import org.edranor.omnix.feature.inventory.domain.LotDispositionItemInput
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.inventory.ui.components.applyStatusFilter
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.PlatformBackHandler
import org.koin.compose.getKoin

/**
 * Filter mode for the Companion Want List and Inventory lookup.
 */
enum class WantListFilterMode {
    /** Show items marked as WANTED (the default mobile bourse view). */
    WANTED,

    /** Show items marked as OWNED to verify existing holdings and acquisition prices. */
    OWNED,

    /** Show items marked as FOR_SALE / DISPOSAL (items planned to sell). */
    DISPOSAL,

    /** Show items marked as SOLD (disposed). */
    SOLD,

    /** Show all inventory items regardless of status. */
    ALL,
}

/**
 * Sort options for Companion Want List and Inventory lookup.
 */
enum class WantListSortOption(val label: String, val query: String) {
    DEFAULT("Default", ""),
    CATALOG_CODE("Code (A-Z)", "catalog_code ASC"),
    PRICE_DESC("Price: High to Low", "price DESC"),
    YEAR_DESC("Year: Newest", "year DESC"),
    YEAR_ASC("Year: Oldest", "year ASC"),
}

/**
 * Tab presenting the collector's Want List and owned inventory items for fast bourse lookup.
 *
 * @param viewModel Injected [InventoryListViewModel] providing inventory items.
 * @param onSelectItem Callback invoked to view reference item details.
 * @param inventoryRepository Injected [InventoryRepository] for marking items acquired directly from cards.
 * @param settingsRepository Optional repository for device and acquisition settings.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionWantListTab(
    viewModel: InventoryListViewModel,
    onSelectItem: (ReferenceItemModel) -> Unit,
    inventoryRepository: InventoryRepository? = getKoin().getOrNull(),
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var filterMode by remember { mutableStateOf(WantListFilterMode.WANTED) }
    var localSearchQuery by remember { mutableStateOf("") }

    val conditionsRepository: ConditionsRepository? = getKoin().getOrNull()
    val availableLocations by (inventoryRepository?.getAllLocationViews() ?: emptyFlow()).collectAsState(emptyList())
    val defaultLocationName by (settingsRepository?.defaultAcquisitionLocation ?: MutableStateFlow(SettingsRepository.DEFAULT_ACQUISITION_LOCATION)).collectAsState()
    val baseCurrency by (inventoryRepository?.getBaseCurrency()?.collectAsState(initial = null) ?: remember { mutableStateOf(null) })
    val effectiveCurrency = remember(baseCurrency) { baseCurrency?.ifBlank { null } ?: getDefaultSystemCurrency() }
    var conditions by remember { mutableStateOf<List<ConditionModel>>(emptyList()) }
    LaunchedEffect(Unit) {
        conditions = conditionsRepository?.getAllConditions()?.firstOrNull() ?: emptyList()
    }

    var acquiringItem by remember { mutableStateOf<InventoryItemDetailsModel?>(null) }
    var disposingItem by remember { mutableStateOf<InventoryItemDetailsModel?>(null) }
    var itemToRemove by remember { mutableStateOf<InventoryItemDetailsModel?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedItemIds = remember { mutableStateListOf<String>() }
    var showAcquireLotDialog by remember { mutableStateOf(false) }
    var showDisposeLotDialog by remember { mutableStateOf(false) }
    var showBulkRemoveConfirm by remember { mutableStateOf(false) }
    var currentSort by remember { mutableStateOf(WantListSortOption.DEFAULT) }
    var showSortMenu by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedItemIds.clear()
    }

    LaunchedEffect(filterMode) {
        selectedItemIds.clear()
    }

    LaunchedEffect(filterMode, localSearchQuery) {
        val status =
            when (filterMode) {
                WantListFilterMode.WANTED -> InventoryStatus.WANTED
                WantListFilterMode.OWNED -> InventoryStatus.OWNED
                WantListFilterMode.DISPOSAL -> InventoryStatus.FOR_SALE
                WantListFilterMode.SOLD -> InventoryStatus.SOLD
                WantListFilterMode.ALL -> null
            }
        val targetQuery = applyStatusFilter(localSearchQuery.trim(), status)
        viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery(targetQuery))
    }

    val rawItems by viewModel.items.collectAsState()
    val totalItems by viewModel.totalItems.collectAsState()
    val statusCounts by viewModel.statusCounts.collectAsState()

    val wantedCount = statusCounts[InventoryStatus.WANTED] ?: 0L
    val ownedCount = statusCounts[InventoryStatus.OWNED] ?: 0L
    val disposalCount = statusCounts[InventoryStatus.FOR_SALE] ?: 0L
    val soldCount = statusCounts[InventoryStatus.SOLD] ?: 0L
    val totalCount = statusCounts.values.sum()

    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItemCount = listState.layoutInfo.totalItemsCount
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItemCount > 0 && lastVisibleIndex >= totalItemCount - 5
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && (rawItems?.size?.toLong() ?: 0L) < totalItems) {
            viewModel.processIntent(InventoryListViewModel.Intent.SetPage(viewModel.state.value.currentPage + 1))
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = Dimens.paddingMedium),
        ) {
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
                        value = localSearchQuery,
                        onValueChange = { localSearchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle =
                            MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            if (localSearchQuery.isEmpty()) {
                                Text(
                                    text =
                                        when (filterMode) {
                                            WantListFilterMode.WANTED -> "Search want list (code, year, title)..."
                                            WantListFilterMode.OWNED -> "Search owned items (code, condition)..."
                                            WantListFilterMode.DISPOSAL -> "Search disposal items..."
                                            WantListFilterMode.SOLD -> "Search sold items..."
                                            WantListFilterMode.ALL -> "Search all inventory items..."
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        },
                    )
                    if (localSearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { localSearchQuery = "" },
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
                }
            }

            // Filter chips: Wanted vs. Owned vs. Disposal vs. Sold vs. All (horizontally scrollable, never vertically wrapped)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = filterMode == WantListFilterMode.WANTED,
                    onClick = { filterMode = WantListFilterMode.WANTED },
                    label = { Text("Wanted ($wantedCount)", maxLines = 1) },
                    leadingIcon =
                        if (filterMode == WantListFilterMode.WANTED) {
                            { Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                )

                FilterChip(
                    selected = filterMode == WantListFilterMode.OWNED,
                    onClick = { filterMode = WantListFilterMode.OWNED },
                    label = { Text("Owned ($ownedCount)", maxLines = 1) },
                    leadingIcon =
                        if (filterMode == WantListFilterMode.OWNED) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                )

                FilterChip(
                    selected = filterMode == WantListFilterMode.DISPOSAL,
                    onClick = { filterMode = WantListFilterMode.DISPOSAL },
                    label = { Text("Disposal ($disposalCount)", maxLines = 1) },
                    leadingIcon =
                        if (filterMode == WantListFilterMode.DISPOSAL) {
                            { Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                )

                FilterChip(
                    selected = filterMode == WantListFilterMode.SOLD,
                    onClick = { filterMode = WantListFilterMode.SOLD },
                    label = { Text("Sold ($soldCount)", maxLines = 1) },
                    leadingIcon =
                        if (filterMode == WantListFilterMode.SOLD) {
                            { Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                )

                FilterChip(
                    selected = filterMode == WantListFilterMode.ALL,
                    onClick = { filterMode = WantListFilterMode.ALL },
                    label = { Text("All ($totalCount)", maxLines = 1) },
                )

                // Sort Order Chip
                Box {
                    FilterChip(
                        selected = currentSort != WantListSortOption.DEFAULT,
                        onClick = { showSortMenu = true },
                        label = { Text(if (currentSort == WantListSortOption.DEFAULT) "Sort" else currentSort.label, maxLines = 1) },
                        leadingIcon = {
                            Icon(Icons.Outlined.SwapVert, contentDescription = "Sort order", modifier = Modifier.size(16.dp))
                        },
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                    ) {
                        WantListSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    currentSort = option
                                    showSortMenu = false
                                    viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery(option.query))
                                },
                                leadingIcon =
                                    if (currentSort == option) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                            )
                        }
                    }
                }

                FilterChip(
                    selected = isSelectionMode,
                    onClick = {
                        isSelectionMode = !isSelectionMode
                        if (!isSelectionMode) selectedItemIds.clear()
                    },
                    label = { Text(if (isSelectionMode) "Done" else "Select") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = "Lot selection mode",
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }

            if (isSelectionMode) {
                val selectedItems =
                    remember(rawItems, selectedItemIds.toList()) {
                        rawItems.filter { it.inventoryItem.id in selectedItemIds }
                    }
                val selectedTotalValue =
                    remember(selectedItems) {
                        selectedItems.mapNotNull { it.currentValue }.sum()
                    }

                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text =
                                    if (selectedTotalValue > 0.0) {
                                        "${selectedItemIds.size} sel • ${formatPrice(selectedTotalValue, effectiveCurrency)}"
                                    } else {
                                        "${selectedItemIds.size} selected"
                                    },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(
                                onClick = {
                                    val currentItems = rawItems
                                    if (selectedItemIds.size == currentItems.size) {
                                        selectedItemIds.clear()
                                    } else {
                                        selectedItemIds.clear()
                                        currentItems.forEach { selectedItemIds.add(it.inventoryItem.id) }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    if (selectedItemIds.size == rawItems.size && selectedItemIds.isNotEmpty()) "Clear" else "Select All",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }

                        if (filterMode == WantListFilterMode.WANTED && selectedItemIds.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { showBulkRemoveConfirm = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    colors =
                                        ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error,
                                        ),
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        "Remove",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                Button(
                                    onClick = { showAcquireLotDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Acquire Lot", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if ((filterMode == WantListFilterMode.OWNED || filterMode == WantListFilterMode.DISPOSAL) && selectedItemIds.isNotEmpty()) {
                            Button(
                                onClick = { showDisposeLotDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sell Lot", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

            // Items list
            if (rawItems.isEmpty() && totalItems > 0L) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (rawItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            when {
                                localSearchQuery.isNotBlank() ->
                                    "No matching items found for \"$localSearchQuery\"."
                                filterMode == WantListFilterMode.WANTED ->
                                    "Your want list is currently empty.\nMark items as WANTED in Omnix to browse them here."
                                filterMode == WantListFilterMode.OWNED ->
                                    "No owned inventory items found in the current collection snapshot."
                                filterMode == WantListFilterMode.DISPOSAL ->
                                    "No items marked for disposal found in the current collection."
                                filterMode == WantListFilterMode.SOLD ->
                                    "No disposed or sold items found in the current collection."
                                else ->
                                    "No inventory items found."
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    items(
                        items = rawItems,
                        key = { it.inventoryItem.id },
                    ) { item ->
                        CompanionWantListCard(
                            item = item,
                            viewModel = viewModel,
                            isSelectionMode = isSelectionMode,
                            isSelected = item.inventoryItem.id in selectedItemIds,
                            onToggleSelect = {
                                if (item.inventoryItem.id in selectedItemIds) {
                                    selectedItemIds.remove(item.inventoryItem.id)
                                } else {
                                    selectedItemIds.add(item.inventoryItem.id)
                                }
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                    selectedItemIds.clear()
                                    selectedItemIds.add(item.inventoryItem.id)
                                } else {
                                    if (item.inventoryItem.id in selectedItemIds) {
                                        selectedItemIds.remove(item.inventoryItem.id)
                                    } else {
                                        selectedItemIds.add(item.inventoryItem.id)
                                    }
                                }
                            },
                            onClick = {
                                item.referenceItem?.let { onSelectItem(it) }
                            },
                            onMarkAcquired = {
                                acquiringItem = item
                            },
                            onRemoveWanted = {
                                itemToRemove = item
                            },
                            onMarkDisposal = {
                                scope.launch {
                                    inventoryRepository?.updateInventoryItemsStatus(
                                        listOf(item.inventoryItem.id),
                                        InventoryStatus.FOR_SALE,
                                    )
                                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    val result =
                                        snackbarHostState.showSnackbar(
                                            message = "Moved \"${item.referenceItem?.title ?: "Item"}\" to Disposal list",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        inventoryRepository?.updateInventoryItemsStatus(
                                            listOf(item.inventoryItem.id),
                                            InventoryStatus.OWNED,
                                        )
                                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    }
                                }
                            },
                            onRevertDisposal = {
                                scope.launch {
                                    inventoryRepository?.updateInventoryItemsStatus(
                                        listOf(item.inventoryItem.id),
                                        InventoryStatus.OWNED,
                                    )
                                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    val result =
                                        snackbarHostState.showSnackbar(
                                            message = "Kept \"${item.referenceItem?.title ?: "Item"}\" in collection",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        inventoryRepository?.updateInventoryItemsStatus(
                                            listOf(item.inventoryItem.id),
                                            InventoryStatus.FOR_SALE,
                                        )
                                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    }
                                }
                            },
                            onMarkSold = {
                                disposingItem = item
                            },
                            onMoveToWanted = {
                                scope.launch {
                                    val existing = inventoryRepository?.getInventoryItemById(item.inventoryItem.id)?.firstOrNull()
                                    if (existing != null) {
                                        inventoryRepository?.updateInventoryItem(
                                            existing.copy(
                                                status = InventoryStatus.WANTED,
                                                soldDate = null,
                                                soldDateNum = null,
                                                soldTo = null,
                                                dispositionNotes = null,
                                                financialDetails =
                                                    existing.financialDetails?.copy(
                                                        soldPrice = null,
                                                        realizedGainLoss = null,
                                                    ),
                                            ),
                                        )
                                    } else {
                                        inventoryRepository?.updateInventoryItemsStatus(
                                            listOf(item.inventoryItem.id),
                                            InventoryStatus.WANTED,
                                        )
                                    }
                                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    val result =
                                        snackbarHostState.showSnackbar(
                                            message = "Moved \"${item.referenceItem?.title ?: "Item"}\" back to Want List",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        inventoryRepository?.updateInventoryItemsStatus(
                                            listOf(item.inventoryItem.id),
                                            InventoryStatus.OWNED,
                                        )
                                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    }
                                }
                            },
                            onRevertSold = {
                                scope.launch {
                                    val existing = inventoryRepository?.getInventoryItemById(item.inventoryItem.id)?.firstOrNull()
                                    if (existing != null) {
                                        inventoryRepository?.updateInventoryItem(
                                            existing.copy(
                                                status = InventoryStatus.OWNED,
                                                soldDate = null,
                                                soldDateNum = null,
                                                soldTo = null,
                                                dispositionNotes = null,
                                                financialDetails =
                                                    existing.financialDetails?.copy(
                                                        soldPrice = null,
                                                        realizedGainLoss = null,
                                                    ),
                                            ),
                                        )
                                    } else {
                                        inventoryRepository?.updateInventoryItemsStatus(
                                            listOf(item.inventoryItem.id),
                                            InventoryStatus.OWNED,
                                        )
                                    }
                                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    val result =
                                        snackbarHostState.showSnackbar(
                                            message = "Reverted sale for \"${item.referenceItem?.title ?: "Item"}\"",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        if (existing != null) {
                                            inventoryRepository?.updateInventoryItem(existing)
                                        } else {
                                            inventoryRepository?.updateInventoryItemsStatus(
                                                listOf(item.inventoryItem.id),
                                                InventoryStatus.SOLD,
                                            )
                                        }
                                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                                    }
                                }
                            },
                        )
                    }

                    if (rawItems.size.toLong() < totalItems) {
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
        }
    }

    acquiringItem?.let { target ->
        val ref = target.referenceItem
        CompanionAcquireItemDialog(
            itemTitle = ref?.title ?: "Item",
            catalogCode = ref?.catalogCode,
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

                    val existing = inventoryRepository?.getInventoryItemById(target.inventoryItem.id)?.firstOrNull()
                    if (existing != null) {
                        inventoryRepository?.updateInventoryItem(
                            existing.copy(
                                status = InventoryStatus.OWNED,
                                conditionId = conditionId ?: existing.conditionId,
                                acquisitionDate = date,
                                acquisitionDateNum = date?.let { parseDateToNum(it) },
                                acquiredFrom = seller,
                                locationQuantities = if (locQuantities.isNotEmpty()) locQuantities else existing.locationQuantities,
                                financialDetails =
                                    (existing.financialDetails ?: FinancialDetails()).copy(
                                        currency = effectiveCurrency,
                                        purchasePrice = price ?: existing.financialDetails?.purchasePrice,
                                    ),
                            ),
                        )
                    } else {
                        inventoryRepository?.updateInventoryItemsStatus(
                            listOf(target.inventoryItem.id),
                            InventoryStatus.OWNED,
                        )
                    }
                    acquiringItem = null
                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    val result =
                        snackbarHostState.showSnackbar(
                            message = "Marked \"${ref?.title ?: "Item"}\" as Acquired",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        inventoryRepository?.updateInventoryItemsStatus(
                            listOf(target.inventoryItem.id),
                            InventoryStatus.WANTED,
                        )
                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    }
                }
            },
            onDismiss = { acquiringItem = null },
        )
    }

    disposingItem?.let { target ->
        val ref = target.referenceItem
        CompanionDispositionDialog(
            itemTitle = ref?.title ?: "Item",
            catalogCode = ref?.catalogCode,
            costBasis = target.purchasePrice,
            onConfirm = { soldPrice, buyer, soldDate, notes ->
                scope.launch {
                    val existing = inventoryRepository?.getInventoryItemById(target.inventoryItem.id)?.firstOrNull()
                    if (existing != null) {
                        val cost = existing.purchasePrice ?: 0.0
                        val gainLoss = soldPrice?.let { it - cost }
                        inventoryRepository?.updateInventoryItem(
                            existing.copy(
                                status = InventoryStatus.SOLD,
                                soldDate = soldDate,
                                soldDateNum = soldDate?.let { parseDateToNum(it) },
                                soldTo = buyer,
                                dispositionNotes = notes,
                                financialDetails =
                                    (existing.financialDetails ?: FinancialDetails()).copy(
                                        soldPrice = soldPrice,
                                        realizedGainLoss = gainLoss,
                                    ),
                            ),
                        )
                    } else {
                        inventoryRepository?.updateInventoryItemsStatus(
                            listOf(target.inventoryItem.id),
                            InventoryStatus.SOLD,
                        )
                    }
                    disposingItem = null
                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    val result =
                        snackbarHostState.showSnackbar(
                            message = "Recorded sale for \"${ref?.title ?: "Item"}\"",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (existing != null) {
                            inventoryRepository?.updateInventoryItem(existing)
                        } else {
                            inventoryRepository?.updateInventoryItemsStatus(
                                listOf(target.inventoryItem.id),
                                InventoryStatus.OWNED,
                            )
                        }
                        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    }
                }
            },
            onDismiss = { disposingItem = null },
        )
    }

    itemToRemove?.let { target ->
        val itemTitle = target.referenceItem?.title ?: target.referenceItem?.catalogCode ?: "this item"
        AlertDialog(
            onDismissRequest = { itemToRemove = null },
            title = {
                Text("Remove from Want List")
            },
            text = {
                Text("Are you sure you want to remove \"$itemTitle\" from your want list?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = target
                        itemToRemove = null
                        scope.launch {
                            val existing = inventoryRepository?.getInventoryItemById(toDelete.inventoryItem.id)?.firstOrNull()
                            inventoryRepository?.deleteInventoryItem(toDelete.inventoryItem.id)
                            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                            val result =
                                snackbarHostState.showSnackbar(
                                    message = "Removed \"${toDelete.referenceItem?.title ?: "Item"}\" from Want List",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short,
                                )
                            if (result == SnackbarResult.ActionPerformed && existing != null) {
                                inventoryRepository?.insertInventoryItem(existing)
                                viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBulkRemoveConfirm && selectedItemIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBulkRemoveConfirm = false },
            title = {
                Text("Remove ${selectedItemIds.size} Items?")
            },
            text = {
                Text("Are you sure you want to remove the ${selectedItemIds.size} selected items from your want list?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToDelete = selectedItemIds.toList()
                        showBulkRemoveConfirm = false
                        selectedItemIds.clear()
                        isSelectionMode = false
                        scope.launch {
                            idsToDelete.forEach { id ->
                                inventoryRepository?.deleteInventoryItem(id)
                            }
                            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                            snackbarHostState.showSnackbar(
                                message = "Removed ${idsToDelete.size} items from Want List",
                                duration = SnackbarDuration.Short,
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove All", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkRemoveConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAcquireLotDialog && selectedItemIds.isNotEmpty()) {
        val selectedItems = rawItems.filter { it.inventoryItem.id in selectedItemIds }
        val allocationInputs =
            selectedItems.map { itm ->
                LotAllocationItemInput(
                    id = itm.inventoryItem.id,
                    title = itm.referenceItem?.title,
                    catalogCode = itm.referenceItem?.catalogCode,
                    catalogPrice = itm.currentValue,
                    faceValue = itm.referenceItem?.faceValueNum,
                )
            }
        CompanionAcquireLotDialog(
            items = allocationInputs,
            initialLotName = "Lot ${getCurrentIsoDate()}",
            initialLotType = LotType.DEALER,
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
                    itemAllocations.forEach { alloc ->
                        val existing = inventoryRepository?.getInventoryItemById(alloc.itemId)?.firstOrNull()
                        if (existing != null) {
                            inventoryRepository?.updateInventoryItem(
                                existing.copy(
                                    lotId = lot.id,
                                    status = InventoryStatus.OWNED,
                                    conditionId = conditionId ?: existing.conditionId,
                                    acquisitionDate = lot.acquisitionDate,
                                    acquisitionDateNum = lot.acquisitionDateNum,
                                    acquiredFrom = lot.seller,
                                    locationQuantities = if (locQuantities.isNotEmpty()) locQuantities else existing.locationQuantities,
                                    financialDetails =
                                        (existing.financialDetails ?: FinancialDetails()).copy(
                                            purchasePrice = alloc.allocatedPurchasePrice,
                                            costAdditional = alloc.allocatedAdditionalCost,
                                        ),
                                ),
                            )
                        }
                    }
                    selectedItemIds.clear()
                    isSelectionMode = false
                    showAcquireLotDialog = false
                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    snackbarHostState.showSnackbar(
                        message = "Acquired lot \"${lot.name}\" (${itemAllocations.size} items added to collection)",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onDismiss = { showAcquireLotDialog = false },
        )
    }

    if (showDisposeLotDialog && selectedItemIds.isNotEmpty()) {
        val selectedItems = rawItems.filter { it.inventoryItem.id in selectedItemIds }
        val dispositionInputs =
            selectedItems.map { itm ->
                LotDispositionItemInput(
                    id = itm.inventoryItem.id,
                    title = itm.referenceItem?.title,
                    catalogCode = itm.referenceItem?.catalogCode,
                    costBasis = itm.purchasePrice ?: 0.0,
                    currentValuation = itm.currentValue,
                )
            }
        CompanionDisposeLotDialog(
            items = dispositionInputs,
            currency = effectiveCurrency,
            onConfirm = { totalProceeds, buyer, soldDate, notes, summary ->
                scope.launch {
                    summary.items.forEach { result ->
                        val existing = inventoryRepository?.getInventoryItemById(result.itemId)?.firstOrNull()
                        if (existing != null) {
                            inventoryRepository?.updateInventoryItem(
                                existing.copy(
                                    status = InventoryStatus.SOLD,
                                    soldDate = soldDate,
                                    soldDateNum = soldDate?.let { parseDateToNum(it) },
                                    soldTo = buyer,
                                    dispositionNotes = notes,
                                    financialDetails =
                                        (existing.financialDetails ?: FinancialDetails()).copy(
                                            currency = effectiveCurrency,
                                            soldPrice = result.allocatedSoldPrice,
                                            realizedGainLoss = result.realizedGainLoss,
                                        ),
                                ),
                            )
                        }
                    }
                    selectedItemIds.clear()
                    isSelectionMode = false
                    showDisposeLotDialog = false
                    viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                    val formattedTotal = formatPrice(totalProceeds, effectiveCurrency)
                    val formattedNet = formatPrice(summary.netRealizedGainLoss, effectiveCurrency)
                    snackbarHostState.showSnackbar(
                        message = "Sold lot of ${summary.items.size} items for $formattedTotal (Net: $formattedNet)",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onDismiss = { showDisposeLotDialog = false },
        )
    }
}

/**
 * Mobile touch card displaying specimen image, condition, pricing, location, and status for an inventory copy.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompanionWantListCard(
    item: InventoryItemDetailsModel,
    viewModel: InventoryListViewModel,
    onClick: () -> Unit,
    onMarkAcquired: () -> Unit,
    onRemoveWanted: () -> Unit,
    onMarkDisposal: () -> Unit,
    onRevertDisposal: () -> Unit,
    onMarkSold: () -> Unit,
    onMoveToWanted: () -> Unit,
    onRevertSold: () -> Unit,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val ref = item.referenceItem
    val isWanted = item.inventoryItem.status == InventoryStatus.WANTED
    val isOwned = item.inventoryItem.status == InventoryStatus.OWNED
    val isDisposal = item.inventoryItem.status == InventoryStatus.FOR_SALE
    val isSold = item.inventoryItem.status == InventoryStatus.SOLD

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = if (isSelectionMode) onToggleSelect else onClick,
                    onLongClick = onLongClick,
                ),
        shape = RoundedCornerShape(14.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (isSelectionMode && isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
            ),
        border =
            if (isSelectionMode && isSelected) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Unselected",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp).clickable { onToggleSelect() },
                )
            }
            // Specimen / Reference thumbnail
            if (ref != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(72.dp),
                    tonalElevation = 1.dp,
                ) {
                    CatalogItemImage(
                        item = ref,
                        imagePath = item.inventoryItem.inventoryImage ?: ref.primaryImage,
                        onLoadImageBlob = viewModel::loadImageBlob,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Header: Title with full row width (no squashing)
                Text(
                    text = ref?.title ?: ("Item #" + item.inventoryItem.id.take(8)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Subtitle: Catalog Code, Country, Year
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ref?.catalogCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    ref?.countryName?.let { country ->
                        Text(
                            text = country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    ref?.issueYear?.let { year ->
                        Text(
                            text = "($year)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Key facts: 2-column wrapped rows to ensure legible mobile rendering without text squashing
                val facts =
                    buildList {
                        item.inventoryItem.lotName?.takeIf { it.isNotBlank() }?.let { add("LOT" to it) }
                        item.conditionName?.takeIf { it.isNotBlank() }?.let { add("CONDITION" to it) }
                        item.purchasePrice?.let { add("PAID" to formatPrice(it, "$")) }
                        item.currentValue?.let { add("VALUE" to formatPrice(it, "$")) }
                        item.inventoryItem.soldPrice?.let { add("SOLD" to formatPrice(it, "$")) }
                        item.inventoryItem.soldTo?.takeIf { it.isNotBlank() }?.let { add("BUYER" to it) }
                        item.inventoryItem.soldDate?.takeIf { it.isNotBlank() }?.let { add("DATE" to it) }
                        item.locationSummaries?.takeIf { it.isNotBlank() }?.let { add("LOCATION" to it) }
                    }

                if (facts.isNotEmpty()) {
                    facts.chunked(2).forEach { rowFacts ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowFacts.forEach { (label, value) ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowFacts.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Bottom Row: Status / Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        isWanted -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                    modifier = Modifier.clickable(onClick = onRemoveWanted),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove from Want List",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.clickable(onClick = onMarkAcquired),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = "Acquire",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp),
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
                        }
                        isOwned -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFE65100).copy(alpha = 0.12f),
                                    modifier = Modifier.clickable(onClick = onMarkDisposal),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Sell,
                                            contentDescription = "Mark for Disposal",
                                            tint = Color(0xFFE65100),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Disposal",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE65100),
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2E7D32).copy(alpha = 0.12f),
                                    modifier = Modifier.clickable(onClick = onMoveToWanted),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "✓ OWNED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E7D32),
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Undo,
                                            contentDescription = "Move back to Want List",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                        isDisposal -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF7B1FA2).copy(alpha = 0.12f),
                                    modifier = Modifier.clickable(onClick = onMarkSold),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Payments,
                                            contentDescription = "Record Sale",
                                            tint = Color(0xFF7B1FA2),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Sell",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF7B1FA2),
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFE65100).copy(alpha = 0.12f),
                                    modifier = Modifier.clickable(onClick = onRevertDisposal),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "DISPOSAL",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE65100),
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Undo,
                                            contentDescription = "Keep in Collection",
                                            tint = Color(0xFFE65100),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                        isSold -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF7B1FA2).copy(alpha = 0.15f),
                                modifier = Modifier.clickable(onClick = onRevertSold),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "✓ SOLD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF7B1FA2),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Undo,
                                        contentDescription = "Revert sale back to Owned",
                                        tint = Color(0xFF7B1FA2),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
