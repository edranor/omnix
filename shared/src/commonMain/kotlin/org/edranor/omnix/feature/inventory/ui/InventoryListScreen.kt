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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.CatalogBottomAppBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.DataTableView
import org.koin.compose.viewmodel.koinViewModel

/**
 * Top-level screen displaying inventory items in table, card, or gallery layouts.
 *
 * @param onOpenDrawer Callback invoked to open the main navigation drawer.
 * @param onViewItem Callback invoked to view the details of a reference item.
 * @param onCloseRequest Callback invoked to request closing or exiting.
 * @param onExportRequested Callback invoked to export current inventory data.
 * @param onQuickSwitch Callback invoked to quick switch databases.
 * @param viewModel ViewModel providing inventory list state and actions.
 * @param layoutViewModel ViewModel managing table/card/gallery layouts.
 * @param allocationViewModel Optional ViewModel for managing inventory allocations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(
    onOpenDrawer: () -> Unit,
    onViewItem: (String) -> Unit,
    onCloseRequest: () -> Unit = {},
    onExportRequested: (content: String, defaultFileName: String) -> Unit = { _, _ -> },
    onQuickSwitch: () -> Unit = {},
    viewModel: InventoryListViewModel = koinViewModel(),
    layoutViewModel: InventoryLayoutViewModel = koinViewModel(),
    allocationViewModel: InventoryAllocationViewModel? = null,
) {
    val viewState by viewModel.state.collectAsState()
    val searchQuery = viewState.searchQuery
    val currentPage = viewState.currentPage
    val sortQuery = viewState.sortQuery
    val activeCategoryId = viewState.activeCategoryId
    val categories = viewState.categories
    val activeDatabaseName = viewState.activeDatabaseName

    val items by viewModel.items.collectAsState(initial = null)
    val totalCount by viewModel.totalItems.collectAsState()
    val databaseTotalItems by viewModel.databaseTotalItems.collectAsState()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var searchModeRawText by remember { mutableStateOf(false) }
    var sortModeRawText by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }
    var showSchemaEditor by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val layoutState by layoutViewModel.state.collectAsState()
    val allColumns = layoutState.allColumns
    val savedDatasets by viewModel.savedDatasets.collectAsState()

    var showSaveDatasetDialog by remember { mutableStateOf(false) }
    var datasetToDelete by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }
    var editingInventoryItem by remember {
        mutableStateOf<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel?>(null)
    }
    var editingStatusOverride by remember {
        mutableStateOf<org.edranor.omnix.feature.inventory.domain.InventoryStatus?>(null)
    }

    val dynamicDetails =
        remember(allColumns) {
            allColumns.filterIsInstance<org.edranor.omnix.ui.components.table.TableColumn.DynamicDetail>()
                .map { it.jsonKey }
                .sorted()
        }

    val locations by viewModel.locations.collectAsState()

    var showBulkStatusDialog by remember { mutableStateOf(false) }
    var selectedBulkStatus by remember { mutableStateOf(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED) }

    var showBulkTransferLocationDialog by remember { mutableStateOf(false) }
    var selectedBulkLocationId by remember { mutableStateOf<String?>(null) }

    var bulkAddToAlbumItems by remember { mutableStateOf<List<Pair<String, String?>>?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
    }

    if (showSaveDatasetDialog) {
        org.edranor.omnix.feature.catalog.ui.SaveDatasetDialog(
            existingDatasets = savedDatasets,
            hasActiveSort = sortQuery.isNotBlank(),
            onDismiss = { showSaveDatasetDialog = false },
            onSaveNew = { name, includeSort ->
                viewModel.saveDataset(name, searchQuery, if (includeSort) sortQuery else null)
                coroutineScope.launch { snackbarHostState.showSnackbar("Dataset '$name' saved successfully") }
                showSaveDatasetDialog = false
            },
            onUpdateExisting = { datasetId, includeSort ->
                viewModel.updateDataset(datasetId, searchQuery, if (includeSort) sortQuery else null)
                val name = savedDatasets.find { it.id == datasetId }?.name ?: "Dataset"
                coroutineScope.launch { snackbarHostState.showSnackbar("Dataset '$name' updated successfully") }
                showSaveDatasetDialog = false
            },
        )
    }

    if (datasetToDelete != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { datasetToDelete = null },
            title = { Text("Delete Dataset") },
            text = { Text("Are you sure you want to delete '${datasetToDelete?.name}'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        datasetToDelete?.let {
                            viewModel.deleteDataset(it.id)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Dataset deleted")
                            }
                        }
                        datasetToDelete = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { datasetToDelete = null }) { Text("Cancel") }
            },
        )
    }

    var itemToAddToAlbumId by remember { mutableStateOf<String?>(null) }
    var referenceItemIdForAlbum by remember { mutableStateOf<String?>(null) }

    val currentItemToAddToAlbumId = itemToAddToAlbumId
    val currentReferenceItemIdForAlbum = referenceItemIdForAlbum
    if (currentItemToAddToAlbumId != null && currentReferenceItemIdForAlbum != null) {
        AddToAlbumDialog(
            referenceItemId = currentReferenceItemIdForAlbum,
            inventoryItemId = currentItemToAddToAlbumId,
            onDismiss = {
                itemToAddToAlbumId = null
                referenceItemIdForAlbum = null
            },
            onSuccess = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Item added to album")
                }
            },
        )
    }

    var datasetToRename by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }
    var renameText by remember { mutableStateOf("") }

    val currentDatasetToRename = datasetToRename
    if (currentDatasetToRename != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { datasetToRename = null },
            title = { Text("Rename Dataset") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Dataset Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            viewModel.renameDataset(currentDatasetToRename.id, renameText.trim())
                            datasetToRename = null
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { datasetToRename = null }) { Text("Cancel") }
            },
        )
    }

    var showManageDatasetsDialog by remember { mutableStateOf(false) }
    if (showManageDatasetsDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showManageDatasetsDialog = false },
            title = { Text("Manage Datasets") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                ) {
                    if (savedDatasets.isEmpty()) {
                        Text("No saved datasets.")
                    } else {
                        savedDatasets.forEach { dataset ->
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(dataset.name, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    val typeText = if (dataset.target == "INVENTORY") "Inventory fields" else "Catalog fields"
                                    Text(
                                        typeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                androidx.compose.foundation.layout.Row {
                                    IconButton(
                                        onClick = {
                                            datasetToRename = dataset
                                            renameText = dataset.name
                                        },
                                    ) {
                                        androidx.compose.material3.Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Rename dataset",
                                        )
                                    }
                                    IconButton(onClick = { datasetToDelete = dataset }) {
                                        androidx.compose.material3.Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete dataset",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDatasetsDialog = false }) { Text("Close") }
            },
        )
    }

    if (showAdvancedSearch) {
        AdvancedSearchDialog(
            initialQuery = searchQuery,
            onDismissRequest = { showAdvancedSearch = false },
            onApplyQuery = { queryStr ->
                viewModel.processIntent(
                    org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSearchQuery(queryStr),
                )
                showSearchBar = true
            },
            fetchSuggestions = { field, query -> viewModel.getFieldSuggestions(field, query) },
            fetchMatchCount = { 0L },
            dynamicDetailFields = viewState.dynamicDetails,
            showInventoryFields = true,
        )
    }

    if (showAdvancedSort) {
        AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { showAdvancedSort = false },
            onApplySort = { queryStr ->
                viewModel.processIntent(
                    org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSortQuery(queryStr),
                )
                showSortBar = true
            },
            dynamicDetailFields = dynamicDetails,
            showInventoryFields = true,
        )
    }

    val currentEditingItem = editingInventoryItem
    if (currentEditingItem != null) {
        val refItemId = currentEditingItem.referenceItem?.id ?: currentEditingItem.inventoryItem.referenceItemId ?: ""
        val onDismissDialog = {
            editingInventoryItem = null
            editingStatusOverride = null
            viewModel.processIntent(
                org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.Refresh,
            )
        }
        val onViewCatalogItemAction: (String) -> Unit = { refId ->
            editingInventoryItem = null
            editingStatusOverride = null
            if (refId.isNotBlank()) {
                onViewItem(refId)
            }
        }
        val initialStatusForDialog = editingStatusOverride ?: currentEditingItem.inventoryItem.status
        if (allocationViewModel != null) {
            org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                referenceItemId = refItemId,
                inventoryItemId = currentEditingItem.inventoryItem.id,
                initialStatus = initialStatusForDialog,
                onDismiss = onDismissDialog,
                onViewCatalogItem = onViewCatalogItemAction,
                viewModel = allocationViewModel,
            )
        } else {
            org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                referenceItemId = refItemId,
                inventoryItemId = currentEditingItem.inventoryItem.id,
                initialStatus = initialStatusForDialog,
                onDismiss = onDismissDialog,
                onViewCatalogItem = onViewCatalogItemAction,
            )
        }
    }

    if (showBulkStatusDialog) {
        AlertDialog(
            onDismissRequest = { showBulkStatusDialog = false },
            title = { Text("Bulk Change Status") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Select a new status for all $totalCount matching items:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    org.edranor.omnix.feature.inventory.domain.InventoryStatus.entries.forEach { status ->
                        val statusLabel =
                            when (status) {
                                org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED -> "Owned"
                                org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED -> "Wanted"
                                org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD -> "Sold"
                                org.edranor.omnix.feature.inventory.domain.InventoryStatus.IN_TRANSIT -> "In Transit"
                            }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = selectedBulkStatus == status,
                                        onClick = { selectedBulkStatus = status },
                                    ).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedBulkStatus == status,
                                onClick = { selectedBulkStatus = status },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(statusLabel)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBulkStatusDialog = false
                        viewModel.bulkUpdateStatus(selectedBulkStatus)
                    },
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkStatusDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBulkTransferLocationDialog) {
        var locationExpanded by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showBulkTransferLocationDialog = false },
            title = { Text("Bulk Transfer Location") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Select destination location for all $totalCount matching items:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (locations.isEmpty()) {
                        Text(
                            "No locations available. Please create a location first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = locationExpanded,
                            onExpandedChange = { locationExpanded = !locationExpanded },
                        ) {
                            OutlinedTextField(
                                value = locations.find { it.id == selectedBulkLocationId }?.name ?: "Select Location",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Location") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                                modifier =
                                    Modifier
                                        .menuAnchor(
                                            androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                            true,
                                        ).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = locationExpanded,
                                onDismissRequest = { locationExpanded = false },
                            ) {
                                locations.forEach { location ->
                                    DropdownMenuItem(
                                        text = { Text(location.name) },
                                        onClick = {
                                            selectedBulkLocationId = location.id
                                            locationExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val locId = selectedBulkLocationId
                        if (locId != null) {
                            showBulkTransferLocationDialog = false
                            viewModel.bulkUpdateLocation(locId)
                        }
                    },
                    enabled = selectedBulkLocationId != null,
                ) {
                    Text("Transfer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkTransferLocationDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    val currentBulkAddToAlbumItems = bulkAddToAlbumItems
    if (currentBulkAddToAlbumItems != null) {
        AddToAlbumDialog(
            itemsToAdd = currentBulkAddToAlbumItems,
            onDismiss = { bulkAddToAlbumItems = null },
            onSuccess = {
                bulkAddToAlbumItems = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("${currentBulkAddToAlbumItems.size} items added to album")
                }
            },
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { Text("Remove All Matching Items") },
            text = {
                Text(
                    "Are you sure you want to remove all $totalCount matching items from your inventory/wishlist? This action cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkDeleteDialog = false
                        viewModel.deleteAllMatchingItems()
                    },
                ) {
                    Text("Remove All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                androidx.compose.material3.Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        bottomBar = {
            CatalogBottomAppBar(
                savedDatasets = savedDatasets,
                searchQuery = searchQuery,
                categories = categories,
                activeCategoryId = activeCategoryId,
                activeDatabaseName = activeDatabaseName,
                totalCount = totalCount,
                databaseTotalItems = databaseTotalItems,
                runningToolName = viewState.runningToolName,
            )
        },
        topBar = {
            var showCategoryDropdown by remember { mutableStateOf(false) }
            TopAppBar(
                title = {
                    val activeCat = categories.find { it.id == activeCategoryId }
                    val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
                    val titleText = activeCat?.let { "Inventory - ${it.name}" } ?: "Inventory"
                    val displayTitle = if (currentDataset != null) "$titleText - ${currentDataset.name}" else titleText

                    Box {
                        TextButton(onClick = { showCategoryDropdown = true }) {
                            Text(
                                displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                org.jetbrains.compose.resources.stringResource(Res.string.str),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }

                        DropdownMenu(
                            expanded = showCategoryDropdown,
                            onDismissRequest = { showCategoryDropdown = false },
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = cat.name,
                                            fontWeight =
                                                if (cat.id == activeCategoryId) {
                                                    androidx.compose.ui.text.font.FontWeight.Bold
                                                } else {
                                                    null
                                                },
                                        )
                                    },
                                    onClick = {
                                        viewModel.processIntent(
                                            org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetActiveCategory(
                                                cat.id,
                                            ),
                                        )
                                        showCategoryDropdown = false
                                    },
                                )
                                if (cat.id == activeCategoryId && savedDatasets.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("  ↳ All items", style = MaterialTheme.typography.bodyMedium) },
                                        onClick = {
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSearchQuery(
                                                    "",
                                                ),
                                            )
                                            showCategoryDropdown = false
                                        },
                                    )
                                    savedDatasets.forEach { dataset ->
                                        DropdownMenuItem(
                                            text = { Text("  ↳ ${dataset.name}", style = MaterialTheme.typography.bodyMedium) },
                                            onClick = {
                                                viewModel.processIntent(
                                                    org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSearchQuery(
                                                        dataset.queryString,
                                                    ),
                                                )
                                                if (dataset.sortQuery != null) {
                                                    viewModel.processIntent(
                                                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSortQuery(
                                                            dataset.sortQuery,
                                                        ),
                                                    )
                                                }
                                                showCategoryDropdown = false
                                            },
                                        )
                                    }
                                    androidx.compose.material3.HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("  Manage Datasets...", style = MaterialTheme.typography.bodyMedium) },
                                        onClick = {
                                            showManageDatasetsDialog = true
                                            showCategoryDropdown = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Toggle Search Bar") } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = {
                            showSearchBar = !showSearchBar
                            if (showSearchBar) {
                                showSettingsPanel = false
                                showSchemaEditor = false
                            }
                        }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Toggle Search Bar")
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Toggle Sort Bar") } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = {
                            showSortBar = !showSortBar
                            if (showSortBar) {
                                showSettingsPanel = false
                                showSchemaEditor = false
                            }
                        }) {
                            Icon(Icons.Outlined.SwapVert, contentDescription = "Toggle Sort Bar")
                        }
                    }
                    if (searchQuery.isNotEmpty() || sortQuery.isNotEmpty()) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                            tooltip = { PlainTooltip { Text("Save Dataset") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSaveDatasetDialog = true }) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save Dataset")
                            }
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Table Layout Settings") } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = {
                            showSettingsPanel = !showSettingsPanel
                            if (showSettingsPanel) {
                                showSearchBar = false
                                showSortBar = false
                            } else {
                                showSchemaEditor = false
                            }
                        }) {
                            Icon(Icons.Outlined.DisplaySettings, contentDescription = "Table Layout Settings")
                        }
                    }
                    val layoutState by layoutViewModel.state.collectAsState()
                    val layoutMode = layoutState.layoutMode
                    var layoutDropdownExpanded by remember { mutableStateOf(false) }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Layout Mode") } },
                        state = rememberTooltipState(),
                    ) {
                        Box {
                            IconButton(onClick = { layoutDropdownExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.ViewQuilt,
                                    contentDescription = "Change Layout Mode",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = layoutDropdownExpanded,
                                onDismissRequest = { layoutDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Table View") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null) },
                                    onClick = {
                                        layoutViewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.TABLE)
                                        layoutDropdownExpanded = false
                                        showSettingsPanel = false
                                        showSchemaEditor = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Card View") },
                                    leadingIcon = { Icon(Icons.Outlined.ViewAgenda, contentDescription = null) },
                                    onClick = {
                                        layoutViewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.CARD)
                                        layoutDropdownExpanded = false
                                        showSettingsPanel = false
                                        showSchemaEditor = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Gallery View") },
                                    leadingIcon = { Icon(Icons.Outlined.ViewModule, contentDescription = null) },
                                    onClick = {
                                        layoutViewModel.layoutManager.setLayoutMode(
                                            org.edranor.omnix.ui.components.table.LayoutMode.GALLERY,
                                        )
                                        layoutDropdownExpanded = false
                                        showSettingsPanel = false
                                        showSchemaEditor = false
                                    },
                                )
                            }
                        }
                    }

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Switch to Catalog") } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onQuickSwitch) {
                            Icon(Icons.Outlined.MenuBook, contentDescription = "Switch to Catalog")
                        }
                    }

                    var showMoreActionsMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showMoreActionsMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreActionsMenu,
                            onDismissRequest = { showMoreActionsMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export to CSV") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = "Export") },
                                onClick = {
                                    showMoreActionsMenu = false
                                    coroutineScope.launch {
                                        val csvContent = viewModel.exportCsv(layoutState.tableSettings.visibleColumns)
                                        if (csvContent != null) {
                                            val catName = categories.find { it.id == activeCategoryId }?.name ?: "export"
                                            val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                                            onExportRequested(csvContent, "omnix_inventory_${catName.lowercase()}_$timestamp.csv")
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export to HTML") },
                                onClick = {
                                    showMoreActionsMenu = false
                                    coroutineScope.launch {
                                        val htmlContent = viewModel.exportHtml(layoutState.tableSettings.visibleColumns)
                                        if (htmlContent != null) {
                                            val catName = categories.find { it.id == activeCategoryId }?.name ?: "export"
                                            val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                                            onExportRequested(htmlContent, "omnix_inventory_${catName.lowercase()}_$timestamp.html")
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export to Markdown") },
                                onClick = {
                                    showMoreActionsMenu = false
                                    coroutineScope.launch {
                                        val mdContent = viewModel.exportMarkdown(layoutState.tableSettings.visibleColumns)
                                        if (mdContent != null) {
                                            val catName = categories.find { it.id == activeCategoryId }?.name ?: "export"
                                            val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                                            onExportRequested(mdContent, "omnix_inventory_${catName.lowercase()}_$timestamp.md")
                                        }
                                    }
                                },
                            )

                            if (totalCount > 0) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Bulk Change Status...") },
                                    leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        showBulkStatusDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Bulk Transfer Location...") },
                                    leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        showBulkTransferLocationDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Bulk Add to Album...") },
                                    leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        coroutineScope.launch {
                                            val items = viewModel.getAllMatchingItems()
                                            val toAdd =
                                                items.map {
                                                    (it.referenceItem?.id ?: it.inventoryItem.referenceItemId ?: "") to it.inventoryItem.id
                                                }.filter { it.first.isNotBlank() }
                                            if (toAdd.isNotEmpty()) {
                                                bulkAddToAlbumItems = toAdd
                                            } else {
                                                snackbarHostState.showSnackbar("No valid items to add to album")
                                            }
                                        }
                                    },
                                )

                                val localPlugins =
                                    viewState.customTools.filter {
                                        it.type == org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN
                                    }
                                if (localPlugins.isNotEmpty()) {
                                    HorizontalDivider()
                                    localPlugins.forEach { tool ->
                                        DropdownMenuItem(
                                            text = { Text(tool.name) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.DisplaySettings,
                                                    contentDescription = tool.name,
                                                )
                                            },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                coroutineScope.launch {
                                                    val items = viewModel.getAllMatchingItems()
                                                    val refItems = items.mapNotNull { it.referenceItem }
                                                    if (refItems.isNotEmpty()) {
                                                        viewModel.executeToolOnMultiple(tool, refItems)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }

                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Remove All Matching Items...") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete",
                                        )
                                    },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        showBulkDeleteDialog = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            val layoutState by layoutViewModel.state.collectAsState()
            val layoutMode = layoutState.layoutMode

            Column(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showSearchBar) {
                    CatalogSearchBar(
                        searchQuery = searchQuery,
                        searchChips = viewState.searchChips,
                        searchModeRawText = searchModeRawText,
                        onSearchModeRawTextChange = { searchModeRawText = it },
                        onSearchQueryChange = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSearchQuery(it),
                            )
                        },
                        onShowAdvancedSearch = { showAdvancedSearch = true },
                        onClose = { showSearchBar = false },
                    )
                }

                AnimatedVisibility(visible = showSortBar) {
                    CatalogSortBar(
                        sortQuery = sortQuery,
                        sortChips = viewState.sortChips,
                        sortModeRawText = sortModeRawText,
                        onSortModeRawTextChange = { sortModeRawText = it },
                        onSortQueryChange = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetSortQuery(it),
                            )
                        },
                        onShowAdvancedSort = { showAdvancedSort = true },
                        onClose = { showSortBar = false },
                    )
                }

                val currentItems = items
                if (currentItems == null) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp))
                } else if (currentItems.isEmpty()) {
                    Text(
                        text = "No inventory items found.",
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp),
                    )
                } else {
                    val totalPages = if (totalCount > 0) ((totalCount - 1) / 50).toInt() + 1 else 0
                    val onOpenInventoryItem: (String) -> Unit = { id ->
                        currentItems.find { it.id == id }?.let { item ->
                            editingStatusOverride = null
                            editingInventoryItem = item
                        }
                    }
                    val onTransferToOwned: (String) -> Unit = { id ->
                        currentItems.find { it.id == id }?.let { item ->
                            editingInventoryItem = item
                            editingStatusOverride = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                        }
                    }
                    val onTransferToWishlist: (String) -> Unit = { id ->
                        currentItems.find { it.id == id }?.let { item ->
                            editingInventoryItem = item
                            editingStatusOverride = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                        }
                    }

                    when (layoutMode) {
                        org.edranor.omnix.ui.components.table.LayoutMode.TABLE -> {
                            val visibleColumns = layoutState.tableSettings.visibleColumns
                            val columnAlignments = layoutState.columnAlignments
                            val columnWeights = layoutState.columnWeights
                            val tableColumnAbbreviations = layoutState.tableSettings.abbreviations
                            val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
                            val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
                            val tableColumnSpacing = layoutState.tableSettings.columnSpacing

                            DataTableView(
                                items = currentItems,
                                visibleColumns = visibleColumns,
                                columnAlignments = columnAlignments,
                                columnWeights = columnWeights,
                                columnAbbreviations = tableColumnAbbreviations,
                                tableTitleFieldCount = tableTitleFieldCount,
                                tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                                tableColumnSpacing = tableColumnSpacing,
                                onNextPage = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetPage(
                                            currentPage + 1,
                                        ),
                                    )
                                },
                                variantCache = emptyMap(),
                                onLoadMajorVariants = { _, _ -> },
                                onLoadMinorVariants = { _, _ -> },
                                onLoadOverprintVariants = { _, _ -> },
                                onImageDropped = { _, _ -> },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                imageBackground = layoutState.tableSettings.imageBackground ?: layoutState.defaultImageBackground,
                                onDeleteReferenceItem = { id -> viewModel.deleteInventoryItem(id) },
                                onViewReferenceItem = onOpenInventoryItem,
                                onAddToInventory = onTransferToOwned,
                                onAddToWishlist = onTransferToWishlist,
                                onAddToAlbum = { id ->
                                    val item = currentItems.find { it.id == id }
                                    item?.referenceItem?.id?.let { refId ->
                                        itemToAddToAlbumId = id
                                        referenceItemIdForAlbum = refId
                                    }
                                },
                                tools = viewState.customTools,
                                onExecuteTool = { tool, refItem -> viewModel.executeTool(tool, refItem) },
                            )
                        }
                        org.edranor.omnix.ui.components.table.LayoutMode.CARD -> {
                            val visibleColumns = layoutState.cardSettings.visibleColumns
                            val columnSpacing = layoutState.cardSettings.columnSpacing
                            val imageSpacing = layoutState.cardSettings.imageSpacing
                            val imageSize = layoutState.cardSettings.imageSize
                            val maxHeight = layoutState.cardSettings.maxHeight
                            val showImages = layoutState.cardSettings.showImages
                            val titleFields = layoutState.cardSettings.titleFieldCount
                            val titleFontSize = layoutState.cardSettings.titleFontSize
                            val titleSpacing = layoutState.cardSettings.titleSpacing
                            val repeatedTitleCols = layoutState.cardSettings.repeatedTitleColumnIds
                            val cardColumnAbbreviations = layoutState.cardSettings.abbreviations
                            val cardLabelWidth = layoutState.cardSettings.labelWidth
                            val cardColumnWidth = layoutState.cardSettings.columnWidth

                            CatalogCardView(
                                items = currentItems,
                                visibleColumns = visibleColumns,
                                columnAbbreviations = cardColumnAbbreviations,
                                onNextPage = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetPage(
                                            currentPage + 1,
                                        ),
                                    )
                                },
                                variantCache = emptyMap(),
                                onLoadMajorVariants = { _, _ -> },
                                onLoadMinorVariants = { _, _ -> },
                                onLoadOverprintVariants = { _, _ -> },
                                cardColumnSpacing = columnSpacing,
                                cardImageSpacing = imageSpacing,
                                cardImageSize = imageSize,
                                cardMaxHeight = maxHeight,
                                cardTitleFieldCount = titleFields,
                                cardTitleFontSize = titleFontSize,
                                cardTitleSpacing = titleSpacing,
                                cardRepeatedTitleColumnIds = repeatedTitleCols,
                                cardShowImages = showImages,
                                cardLabelWidth = cardLabelWidth,
                                cardColumnWidth = cardColumnWidth,
                                cardFieldWraps = layoutState.cardSettings.fieldWraps,
                                cardFieldReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                                imageBackground = layoutState.cardSettings.imageBackground ?: layoutState.defaultImageBackground,
                                onImageDropped = { _, _ -> },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                onDeleteReferenceItem = { id -> viewModel.deleteInventoryItem(id) },
                                onViewReferenceItem = onOpenInventoryItem,
                                onAddToInventory = onTransferToOwned,
                                onAddToWishlist = onTransferToWishlist,
                                onAddToAlbum = { id ->
                                    val item = currentItems.find { it.id == id }
                                    item?.referenceItem?.id?.let { refId ->
                                        itemToAddToAlbumId = id
                                        referenceItemIdForAlbum = refId
                                    }
                                },
                                tools = viewState.customTools,
                                onExecuteTool = { tool, refItem -> viewModel.executeTool(tool, refItem) },
                            )
                        }
                        org.edranor.omnix.ui.components.table.LayoutMode.GALLERY -> {
                            org.edranor.omnix.feature.catalog.ui.CatalogGalleryView<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel>(
                                items = currentItems,
                                captionFieldId = layoutState.gallerySettings.captionFieldId,
                                captionFieldId2 = layoutState.gallerySettings.captionFieldId2,
                                captionFieldId3 = layoutState.gallerySettings.captionFieldId3,
                                allColumns = layoutState.allColumns,
                                onNextPage = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetPage(
                                            currentPage + 1,
                                        ),
                                    )
                                },
                                itemSize = layoutState.gallerySettings.itemSize,
                                forceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                                showImages = layoutState.gallerySettings.showImages,
                                imageBackground = layoutState.gallerySettings.imageBackground ?: layoutState.defaultImageBackground,
                                onImageDropped = { _, _ -> },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                onViewReferenceItem = onOpenInventoryItem,
                                tools = viewState.customTools,
                                onExecuteTool = { tool, refItem -> viewModel.executeTool(tool, refItem) },
                            )
                        }
                    }
                }
            }

            if (showSettingsPanel) {
                val tableVisibleColumns = layoutState.tableSettings.visibleColumns
                val cardVisibleColumns = layoutState.cardSettings.visibleColumns
                val columnAlignments = layoutState.columnAlignments
                val columnWeights = layoutState.columnWeights
                val tableColumnAbbreviations = layoutState.tableSettings.abbreviations
                val cardColumnAbbreviations = layoutState.cardSettings.abbreviations

                val cardColumnSpacing = layoutState.cardSettings.columnSpacing
                val cardImageSpacing = layoutState.cardSettings.imageSpacing
                val cardImageSize = layoutState.cardSettings.imageSize
                val cardMaxHeight = layoutState.cardSettings.maxHeight
                val cardTitleFieldCount = layoutState.cardSettings.titleFieldCount
                val cardTitleFontSize = layoutState.cardSettings.titleFontSize
                val cardTitleSpacing = layoutState.cardSettings.titleSpacing
                val cardRepeatedTitleColumnIds = layoutState.cardSettings.repeatedTitleColumnIds
                val cardShowImages = layoutState.cardSettings.showImages
                val cardLabelWidth = layoutState.cardSettings.labelWidth
                val cardColumnWidth = layoutState.cardSettings.columnWidth

                val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
                val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
                val tableColumnSpacing = layoutState.tableSettings.columnSpacing
                val isDiscoveringFields = layoutState.isDiscoveringFields

                val layoutMode = layoutState.layoutMode
                val currentVisibleColumns =
                    if (layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                        tableVisibleColumns
                    } else {
                        cardVisibleColumns
                    }
                val currentAbbreviations =
                    if (layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                        tableColumnAbbreviations
                    } else {
                        cardColumnAbbreviations
                    }

                val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                Box(modifier = Modifier.align(panelAlignment)) {
                    if (showSchemaEditor) {
                        Surface(
                            modifier = Modifier.width(org.edranor.omnix.theme.Dimens.settingsPanelWidth + 30.dp).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 8.dp,
                        ) {
                            var suggestedFields by androidx.compose.runtime.remember {
                                androidx.compose.runtime.mutableStateOf<List<String>>(
                                    emptyList(),
                                )
                            }
                            val activeCat = activeCategoryId
                            androidx.compose.runtime.LaunchedEffect(activeCat, showSchemaEditor) {
                                if (showSchemaEditor) {
                                    suggestedFields = viewModel.getOrphanKeys()
                                }
                            }
                            SchemaEditorView(
                                schema = viewModel.getCategorySchema(),
                                suggestedFields = suggestedFields,
                                onUpdateSchema = { newSchema ->
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.UpdateCategorySchema(newSchema),
                                    )
                                    layoutViewModel.reloadLayout()
                                },
                                inventorySchema = viewModel.getInventorySchema(),
                                suggestedInventoryFields = viewModel.getSuggestedInventoryFields(),
                                onUpdateInventorySchema = { newInventorySchema ->
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.UpdateCategoryInventorySchema(newInventorySchema),
                                    )
                                    layoutViewModel.reloadLayout()
                                },
                                initialTab = org.edranor.omnix.feature.catalog.ui.SchemaEditorTab.INVENTORY,
                                showCatalogsAsTab = true,
                                onUpdateShowCatalogsAsTab = null,
                                showTagsAsTab = true,
                                onUpdateShowTagsAsTab = null,
                                onToggleSide = { panelOnLeft = !panelOnLeft },
                                onClose = { showSchemaEditor = false },
                                onSaveAsBlueprint = { schema, onSuccess ->
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.SaveCategorySchemaAsBlueprint(
                                            schema,
                                            onSuccess,
                                        ),
                                    )
                                },
                                onSaveInventorySchemaAsBlueprint = { schema, onSuccess ->
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.SaveCategoryInventorySchemaAsBlueprint(
                                            schema,
                                            onSuccess,
                                        ),
                                    )
                                },
                                onReapplySchema = {
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.TriggerReapplySchema,
                                    )
                                },
                            )
                        }
                    } else {
                        ColumnSettingsPanel(
                            state =
                                ColumnSettingsState(
                                    visibleColumns = currentVisibleColumns,
                                    availableColumns = allColumns,
                                    columnAlignments = columnAlignments,
                                    columnWeights = columnWeights,
                                    columnAbbreviations = currentAbbreviations,
                                    layoutMode = layoutMode,
                                    cardColumnSpacing = cardColumnSpacing,
                                    cardImageSpacing = cardImageSpacing,
                                    cardImageSize = cardImageSize,
                                    cardMaxHeight = cardMaxHeight,
                                    cardTitleFieldCount = cardTitleFieldCount,
                                    cardTitleFontSize = cardTitleFontSize,
                                    cardTitleSpacing = cardTitleSpacing,
                                    cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                                    tableTitleFieldCount = tableTitleFieldCount,
                                    tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                                    tableColumnSpacing = tableColumnSpacing,
                                    galleryItemSize = layoutState.gallerySettings.itemSize,
                                    galleryCaptionFieldId = layoutState.gallerySettings.captionFieldId,
                                    galleryCaptionFieldId2 = layoutState.gallerySettings.captionFieldId2,
                                    galleryCaptionFieldId3 = layoutState.gallerySettings.captionFieldId3,
                                    galleryForceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                                    galleryShowImages = layoutState.gallerySettings.showImages,
                                    isDiscoveringFields = isDiscoveringFields,
                                    cardShowImages = cardShowImages,
                                    cardLabelWidth = cardLabelWidth,
                                    cardColumnWidth = cardColumnWidth,
                                    columnWraps = layoutState.cardSettings.fieldWraps,
                                    columnReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                                    panelOnLeft = panelOnLeft,
                                ),
                            events =
                                ColumnSettingsEvents(
                                    onAddSpacer = { layoutViewModel.layoutManager.addSpacer() },
                                    onToggle = layoutViewModel.layoutManager::toggleColumn,
                                    onAlignmentToggle = layoutViewModel.layoutManager::toggleColumnAlignment,
                                    onWeightChange = layoutViewModel.layoutManager::setColumnWeight,
                                    onAbbreviationChange = layoutViewModel.layoutManager::setColumnAbbreviation,
                                    onWrapChange = layoutViewModel.layoutManager::setColumnWrap,
                                    onReserveSpaceChange = layoutViewModel.layoutManager::setColumnReserveSpace,
                                    onReorder = layoutViewModel.layoutManager::reorderColumn,
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onClose = {
                                        showSettingsPanel = false
                                        showSchemaEditor = false
                                    },
                                    onResetToBlueprint = layoutViewModel.layoutManager::resetToBlueprint,
                                    onCardColumnSpacingChange = layoutViewModel.layoutManager::setCardColumnSpacing,
                                    onCardImageSpacingChange = layoutViewModel.layoutManager::setCardImageSpacing,
                                    onCardImageSizeChange = layoutViewModel.layoutManager::setCardImageSize,
                                    onCardMaxHeightChange = layoutViewModel.layoutManager::setCardMaxHeight,
                                    onCardTitleFieldCountChange = layoutViewModel.layoutManager::setCardTitleFieldCount,
                                    onCardTitleFontSizeChange = layoutViewModel.layoutManager::setCardTitleFontSize,
                                    onCardTitleSpacingChange = layoutViewModel.layoutManager::setCardTitleSpacing,
                                    onCardLabelWidthChange = layoutViewModel.layoutManager::setCardLabelWidth,
                                    onCardColumnWidthChange = layoutViewModel.layoutManager::setCardColumnWidth,
                                    onToggleCardRepeatTitleColumn = layoutViewModel.layoutManager::toggleCardRepeatedTitleColumn,
                                    onTableTitleFieldCountChange = layoutViewModel.layoutManager::setTableTitleFieldCount,
                                    onToggleTableRepeatTitleColumn = layoutViewModel.layoutManager::toggleTableRepeatedTitleColumn,
                                    onTableColumnSpacingChange = layoutViewModel.layoutManager::setTableColumnSpacing,
                                    onGalleryItemSizeChange = layoutViewModel.layoutManager::setGalleryItemSize,
                                    onGalleryCaptionFieldIdChange = layoutViewModel.layoutManager::setGalleryCaptionFieldId,
                                    onGalleryCaptionFieldIdChange2 = layoutViewModel.layoutManager::setGalleryCaptionFieldId2,
                                    onGalleryCaptionFieldIdChange3 = layoutViewModel.layoutManager::setGalleryCaptionFieldId3,
                                    onGalleryForceSquareAspectChange = layoutViewModel.layoutManager::setGalleryForceSquareAspect,
                                    onGalleryShowImagesChange = layoutViewModel.layoutManager::setGalleryShowImages,
                                    onOpenSchemaEditor = { showSchemaEditor = true },
                                    onDiscoverDynamicFields = {
                                        layoutViewModel.discoverDynamicFields { totalFields, newFieldsCount ->
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Found $totalFields dynamic fields, $newFieldsCount new.")
                                            }
                                        }
                                    },
                                    onToggleCardShowImages = layoutViewModel.layoutManager::toggleCardShowImages,
                                    onSaveAsDefault = {
                                        layoutViewModel.saveCurrentLayoutAsDefault(
                                            onSuccess = {
                                                coroutineScope.launch {
                                                    val catName = categories.find { it.id == activeCategoryId }?.name ?: "category"
                                                    snackbarHostState.showSnackbar(
                                                        "Layout saved as blueprint for $catName",
                                                    )
                                                }
                                            },
                                            onError = { msg ->
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            },
                                        )
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}
