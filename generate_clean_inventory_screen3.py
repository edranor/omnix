import os

inventory_file = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/inventory/ui/InventoryListScreen.kt"

code = """package org.edranor.timbrix.feature.inventory.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.ui.*
import org.edranor.timbrix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.timbrix.feature.inventory.presentation.InventoryLayoutViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(
    onOpenDrawer: () -> Unit,
    onViewItem: (String) -> Unit,
    viewModel: InventoryListViewModel = koinViewModel(),
    layoutViewModel: InventoryLayoutViewModel = koinViewModel(),
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val items by viewModel.items.collectAsState(initial = null)
    val totalCount by viewModel.totalItems.collectAsState()
    val sortQuery by viewModel.sortQuery.collectAsState()
    val activeCategoryId by viewModel.activeCategoryId.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val allColumns by layoutViewModel.allColumns.collectAsState()
    val dynamicDetails = remember(allColumns) {
        allColumns.filterIsInstance<org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DynamicDetail>()
            .map { it.jsonKey }
            .sorted()
    }

    if (showAdvancedSearch) {
        AdvancedSearchDialog(
            initialQuery = searchQuery,
            onDismissRequest = { showAdvancedSearch = false },
            onApplyQuery = { queryStr ->
                viewModel.setSearchQuery(queryStr)
                showSearchBar = true
            },
            fetchSuggestions = { _, _ -> emptyList() },
            fetchMatchCount = { 0L },
            dynamicDetailFields = dynamicDetails,
        )
    }

    if (showAdvancedSort) {
        AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { showAdvancedSort = false },
            onApplySort = { queryStr ->
                viewModel.setSortQuery(queryStr)
                showSortBar = true
            },
            dynamicDetailFields = dynamicDetails,
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Inventory") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    IconButton(onClick = { showSearchBar = !showSearchBar }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = { showSortBar = !showSortBar }) {
                        Icon(Icons.Filled.Sort, contentDescription = "Sort")
                    }
                    val isTable by layoutViewModel.isTableView.collectAsState()
                    IconButton(onClick = { layoutViewModel.setTableView(!isTable) }) {
                        Icon(
                            if (isTable) Icons.Filled.ViewModule else Icons.Filled.ViewList,
                            contentDescription = "Toggle View"
                        )
                    }
                    IconButton(onClick = { showSettingsPanel = !showSettingsPanel }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Layout Config")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            val isTable by layoutViewModel.isTableView.collectAsState()
            
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Search inventory...") },
                        trailingIcon = {
                            Row {
                                IconButton(onClick = { showAdvancedSearch = true }) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Advanced Search")
                                }
                                IconButton(onClick = {
                                    viewModel.setSearchQuery("")
                                    showSearchBar = false
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Search")
                                }
                            }
                        },
                        singleLine = true,
                    )
                }
                
                AnimatedVisibility(visible = showSortBar) {
                    OutlinedTextField(
                        value = sortQuery,
                        onValueChange = viewModel::setSortQuery,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Sort inventory...") },
                        trailingIcon = {
                            Row {
                                IconButton(onClick = { showAdvancedSort = true }) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Advanced Sort")
                                }
                                IconButton(onClick = {
                                    viewModel.setSortQuery("")
                                    showSortBar = false
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Sort")
                                }
                            }
                        },
                        singleLine = true,
                    )
                }

                if (items == null) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp))
                } else if (items?.isEmpty() == true) {
                    Text(
                        text = "No inventory items found.",
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp)
                    )
                } else {
                    val totalPages = if (totalCount > 0) ((totalCount - 1) / 50).toInt() + 1 else 0

                    if (isTable) {
                        val visibleColumns by layoutViewModel.tableVisibleColumns.collectAsState()
                        val columnAlignments by layoutViewModel.columnAlignments.collectAsState()
                        val columnWeights by layoutViewModel.columnWeights.collectAsState()
                        val tableColumnAbbreviations by layoutViewModel.tableColumnAbbreviations.collectAsState()
                        
                        CatalogTableView(
                            items = items!!,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            visibleColumns = visibleColumns,
                            columnAlignments = columnAlignments,
                            columnWeights = columnWeights,
                            columnAbbreviations = tableColumnAbbreviations,
                            onNextPage = { viewModel.setPage(currentPage + 1) },
                            onPrevPage = { viewModel.setPage(currentPage - 1) },
                            variantCache = emptyMap(),
                            onLoadMajorVariants = { _, _ -> },
                            onLoadMinorVariants = { _, _ -> },
                            onLoadOverprintVariants = { _, _ -> },
                            onViewReferenceItem = { item -> item.referenceItem?.id?.let { onViewItem(it) } }
                        )
                    } else {
                        val visibleColumns by layoutViewModel.cardVisibleColumns.collectAsState()
                        val columnSpacing by layoutViewModel.cardColumnSpacing.collectAsState()
                        val imageSpacing by layoutViewModel.cardImageSpacing.collectAsState()
                        val imageSize by layoutViewModel.cardImageSize.collectAsState()
                        val maxHeight by layoutViewModel.cardMaxHeight.collectAsState()
                        val showImages by layoutViewModel.cardShowImages.collectAsState()
                        val titleFields by layoutViewModel.cardTitleFieldCount.collectAsState()
                        val titleFontSize by layoutViewModel.cardTitleFontSize.collectAsState()
                        val titleSpacing by layoutViewModel.cardTitleSpacing.collectAsState()
                        val repeatedTitleCols by layoutViewModel.cardRepeatedTitleColumnIds.collectAsState()
                        val cardColumnAbbreviations by layoutViewModel.cardColumnAbbreviations.collectAsState()
                        
                        CatalogCardView(
                            items = items!!,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            visibleColumns = visibleColumns,
                            columnAbbreviations = cardColumnAbbreviations,
                            onNextPage = { viewModel.setPage(currentPage + 1) },
                            onPrevPage = { viewModel.setPage(currentPage - 1) },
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
                            onViewReferenceItem = { item -> item.referenceItem?.id?.let { onViewItem(it) } }
                        )
                    }
                }
            }

            if (showSettingsPanel) {
                val tableVisibleColumns by layoutViewModel.tableVisibleColumns.collectAsState()
                val cardVisibleColumns by layoutViewModel.cardVisibleColumns.collectAsState()
                val columnAlignments by layoutViewModel.columnAlignments.collectAsState()
                val columnWeights by layoutViewModel.columnWeights.collectAsState()
                val tableColumnAbbreviations by layoutViewModel.tableColumnAbbreviations.collectAsState()
                val cardColumnAbbreviations by layoutViewModel.cardColumnAbbreviations.collectAsState()

                val cardColumnSpacing by layoutViewModel.cardColumnSpacing.collectAsState()
                val cardImageSpacing by layoutViewModel.cardImageSpacing.collectAsState()
                val cardImageSize by layoutViewModel.cardImageSize.collectAsState()
                val cardMaxHeight by layoutViewModel.cardMaxHeight.collectAsState()
                val cardTitleFieldCount by layoutViewModel.cardTitleFieldCount.collectAsState()
                val cardTitleFontSize by layoutViewModel.cardTitleFontSize.collectAsState()
                val cardTitleSpacing by layoutViewModel.cardTitleSpacing.collectAsState()
                val cardRepeatedTitleColumnIds by layoutViewModel.cardRepeatedTitleColumnIds.collectAsState()
                val cardShowImages by layoutViewModel.cardShowImages.collectAsState()

                val tableTitleFieldCount by layoutViewModel.tableTitleFieldCount.collectAsState()
                val tableRepeatedTitleColumnIds by layoutViewModel.tableRepeatedTitleColumnIds.collectAsState()
                val isDiscoveringFields by layoutViewModel.isDiscoveringFields.collectAsState()

                val isTableView by layoutViewModel.isTableView.collectAsState()
                val currentVisibleColumns = if (isTableView) tableVisibleColumns else cardVisibleColumns
                val currentAbbreviations = if (isTableView) tableColumnAbbreviations else cardColumnAbbreviations

                val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                Box(modifier = Modifier.align(panelAlignment)) {
                    ColumnSettingsPanel(
                        state = ColumnSettingsState(
                            visibleColumns = currentVisibleColumns,
                            availableColumns = allColumns,
                            columnAlignments = columnAlignments,
                            columnWeights = columnWeights,
                            columnAbbreviations = currentAbbreviations,
                            showAdvancedSettings = isTableView,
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
                            isDiscoveringFields = isDiscoveringFields,
                            cardShowImages = cardShowImages,
                            panelOnLeft = panelOnLeft,
                        ),
                        events = ColumnSettingsEvents(
                            onToggle = layoutViewModel::toggleColumn,
                            onAlignmentToggle = layoutViewModel::toggleColumnAlignment,
                            onWeightChange = layoutViewModel::setColumnWeight,
                            onAbbreviationChange = layoutViewModel::setColumnAbbreviation,
                            onReorder = layoutViewModel::reorderColumn,
                            onToggleSide = { panelOnLeft = !panelOnLeft },
                            onClose = { showSettingsPanel = false },
                            onCardColumnSpacingChange = layoutViewModel::setCardColumnSpacing,
                            onCardImageSpacingChange = layoutViewModel::setCardImageSpacing,
                            onCardImageSizeChange = layoutViewModel::setCardImageSize,
                            onCardMaxHeightChange = layoutViewModel::setCardMaxHeight,
                            onCardTitleFieldCountChange = layoutViewModel::setCardTitleFieldCount,
                            onCardTitleFontSizeChange = layoutViewModel::setCardTitleFontSize,
                            onCardTitleSpacingChange = layoutViewModel::setCardTitleSpacing,
                            onToggleCardRepeatTitleColumn = layoutViewModel::toggleCardRepeatedTitleColumn,
                            onTableTitleFieldCountChange = layoutViewModel::setTableTitleFieldCount,
                            onToggleTableRepeatTitleColumn = layoutViewModel::toggleTableRepeatedTitleColumn,
                            onDiscoverDynamicFields = {
                                layoutViewModel.discoverDynamicFields { totalFields, newFieldsCount ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Found $totalFields dynamic fields, $newFieldsCount new.")
                                    }
                                }
                            },
                            onToggleCardShowImages = layoutViewModel::toggleCardShowImages,
                            onSaveAsDefault = {
                                layoutViewModel.saveCurrentLayoutAsDefault {
                                    coroutineScope.launch {
                                        val catName = categories.find { it.id == activeCategoryId }?.name ?: "category"
                                        snackbarHostState.showSnackbar(
                                            "Layout saved as default for $catName",
                                        )
                                    }
                                }
                            },
                        ),
                    )
                }
            }
        }
    }
}
"""

with open(inventory_file, "w") as f:
    f.write(code)

print(f"Created {inventory_file}")
