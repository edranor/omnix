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

package org.edranor.omnix.feature.catalog.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.dialogs.*
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * The main screen composable for the catalog feature.
 *
 * It provides the overall scaffolding including a top app bar, search bar,
 * and toggles between a table or card view for displaying catalog items.
 *
 * @param onOpenDrawer Callback invoked when the navigation drawer icon is clicked.
 * @param onViewItem Callback invoked to view an item's details, optionally starting in edit mode.
 * @param onImportRequested Callback invoked when the user requests to import data.
 * @param onExportCsvRequested Callback invoked to export data to CSV.
 * @param viewModel The view model managing catalog data and state.
 * @param layoutViewModel The view model managing UI layout preferences.
 */
@Suppress("ktlint:standard:function-naming", "FunctionName")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onOpenDrawer: () -> Unit,
    onViewItem: (String, Boolean) -> Unit,
    onImportRequested: () -> Unit,
    onExportCsvRequested: (String, String) -> Unit,
    onCloseRequest: () -> Unit = {},
    onQuickSwitch: () -> Unit = {},
    viewModel: CatalogViewModel = koinViewModel(),
    datasetsViewModel: org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel = koinViewModel(),
    layoutViewModel: CatalogLayoutViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val searchQuery = state.searchQuery
    val currentPage = state.currentPage
    val items = state.items
    val totalCount = state.totalItems
    val databaseTotalItems = state.databaseTotalItems
    val activeDatabaseName = state.activeDatabaseName
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showSaveDatasetDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showBulkAddToInventoryDialog by remember { mutableStateOf(false) }
    var showBulkAddToWishlistDialog by remember { mutableStateOf(false) }
    val sortQuery = state.sortQuery
    var showAdvancedSort by remember { mutableStateOf(false) }
    var showManageDatasetsDialog by remember { mutableStateOf(false) }
    var allocationItemId by remember { mutableStateOf<String?>(null) }
    var initialAllocationStatus by remember { mutableStateOf<org.edranor.omnix.feature.inventory.domain.InventoryStatus?>(null) }
    var addToAlbumItemId by remember { mutableStateOf<String?>(null) }

    val layoutState by layoutViewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    val layoutMode = layoutState.layoutMode
    val allColumns = layoutState.allColumns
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
    val cardLabelWidth = layoutState.cardSettings.labelWidth
    val cardColumnWidth = layoutState.cardSettings.columnWidth
    val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
    val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
    val tableColumnSpacing = layoutState.tableSettings.columnSpacing
    val isDiscoveringFields = layoutState.isDiscoveringFields
    val cardShowImages = layoutState.cardSettings.showImages
    val dynamicDetails = state.dynamicDetails

    org.edranor.omnix.feature.catalog.ui.components.CatalogDialogOrchestrator(
        datasetsViewModel = datasetsViewModel,
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        coroutineScope = coroutineScope,
        showAdvancedSearch = showAdvancedSearch,
        onShowAdvancedSearchChange = { showAdvancedSearch = it },
        showAdvancedSort = showAdvancedSort,
        onShowAdvancedSortChange = { showAdvancedSort = it },
        showSaveDatasetDialog = showSaveDatasetDialog,
        onShowSaveDatasetDialogChange = { showSaveDatasetDialog = it },
        showManageDatasetsDialog = showManageDatasetsDialog,
        onShowManageDatasetsDialogChange = { showManageDatasetsDialog = it },
        showBulkDeleteDialog = showBulkDeleteDialog,
        onShowBulkDeleteDialogChange = { showBulkDeleteDialog = it },
        showBulkAddToInventoryDialog = showBulkAddToInventoryDialog,
        onShowBulkAddToInventoryDialogChange = { showBulkAddToInventoryDialog = it },
        showBulkAddToWishlistDialog = showBulkAddToWishlistDialog,
        onShowBulkAddToWishlistDialogChange = { showBulkAddToWishlistDialog = it },
        onShowSearchBarChange = { showSearchBar = it },
        onShowSortBarChange = { showSortBar = it },
        dynamicDetails = dynamicDetails,
    )

    val variantCache = state.variantCache
    val tools = state.customTools

    val categories = state.categories
    val activeCategoryId = state.activeCategoryId

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
        datasetsViewModel.processIntent(
            org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.SetActiveCategory(activeCategoryId),
        )
    }

    var showSettingsPanel by remember { mutableStateOf(false) }
    var showSchemaEditor by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var searchModeRawText by remember { mutableStateOf(false) }
    var sortModeRawText by remember { mutableStateOf(false) }

    val pageSize = viewModel.pageSize
    val totalPages = if (totalCount == 0L) 1 else ((totalCount + pageSize - 1) / pageSize).toInt()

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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        bottomBar = {
            org.edranor.omnix.feature.catalog.ui.components.CatalogBottomAppBar(
                savedDatasets = savedDatasets,
                searchQuery = searchQuery,
                categories = categories,
                activeCategoryId = activeCategoryId,
                activeDatabaseName = activeDatabaseName,
                totalCount = totalCount,
                databaseTotalItems = databaseTotalItems,
                runningToolName = state.runningToolName,
            )
        },
        topBar = {
            org.edranor.omnix.feature.catalog.ui.components.CatalogTopAppBar(
                categories = categories,
                activeCategoryId = activeCategoryId,
                savedDatasets = savedDatasets,
                searchQuery = searchQuery,
                sortQuery = sortQuery,
                layoutMode = layoutMode,
                totalCount = totalCount,
                showSettingsPanel = showSettingsPanel,
                showSearchBar = showSearchBar,
                showSortBar = showSortBar,
                onOpenDrawer = onOpenDrawer,
                onQuickSwitch = onQuickSwitch,
                onSetActiveCategory = {
                    viewModel.processIntent(
                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetActiveCategory(it),
                    )
                },
                onSetSearchQuery = {
                    viewModel.processIntent(
                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(it),
                    )
                },
                onSetSortQuery = { viewModel.processIntent(org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSortQuery(it)) },
                onSetLayoutMode = { layoutViewModel.layoutManager.setLayoutMode(it) },
                onShowManageDatasetsDialog = { showManageDatasetsDialog = true },
                onShowSaveDatasetDialog = { showSaveDatasetDialog = true },
                onShowBulkDeleteDialog = { showBulkDeleteDialog = true },
                onShowBulkAddToInventoryDialog = { showBulkAddToInventoryDialog = true },
                onShowBulkAddToWishlistDialog = { showBulkAddToWishlistDialog = true },
                onSetShowSettingsPanel = {
                    showSettingsPanel = it
                    if (it) {
                        showSearchBar = false
                        showSortBar = false
                    }
                },
                onSetShowSearchBar = {
                    showSearchBar = it
                    if (it) showSettingsPanel = false
                },
                onSetShowSortBar = {
                    showSortBar = it
                    if (it) showSettingsPanel = false
                },
                onExportCsvClick = {
                    coroutineScope.launch {
                        val csvContent = viewModel.exportCsv()
                        if (csvContent != null) {
                            val catName = categories.find { it.id == activeCategoryId }?.name ?: "export"
                            val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                            val currentDataset =
                                savedDatasets.find {
                                    it.queryString == searchQuery && searchQuery.isNotEmpty()
                                }
                            val fileName =
                                if (currentDataset != null) {
                                    val sanitizedDatasetName =
                                        currentDataset.name
                                            .replace(" ", "__")
                                            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    "omnix_${catName.lowercase()}_${sanitizedDatasetName}_$timestamp.csv"
                                } else {
                                    "omnix_${catName.lowercase()}_$timestamp.csv"
                                }
                            onExportCsvRequested(csvContent, fileName)
                        }
                    }
                },
                tools = tools,
                onExecuteBulkTool = { tool ->
                    val currentItems = items ?: emptyList()
                    if (currentItems.isNotEmpty()) {
                        viewModel.executeToolOnMultiple(tool, currentItems)
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = showSearchBar) {
                    org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar(
                        searchQuery = searchQuery,
                        searchChips = state.searchChips,
                        searchModeRawText = searchModeRawText,
                        onSearchModeRawTextChange = { searchModeRawText = it },
                        onSearchQueryChange = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(it),
                            )
                        },
                        onShowAdvancedSearch = { showAdvancedSearch = true },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(visible = showSortBar) {
                    org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar(
                        sortQuery = sortQuery,
                        sortChips = state.sortChips,
                        sortModeRawText = sortModeRawText,
                        onSortModeRawTextChange = { sortModeRawText = it },
                        onSortQueryChange = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSortQuery(it),
                            )
                        },
                        onShowAdvancedSort = { showAdvancedSort = true },
                    )
                }

                val currentItems = items
                if (currentItems == null || currentItems.isEmpty()) {
                    org.edranor.omnix.feature.catalog.ui.components.CatalogEmptyState(
                        items = currentItems,
                        searchQuery = searchQuery,
                        activeCategoryId = activeCategoryId,
                        databaseTotalItems = databaseTotalItems,
                        onImportRequested = onImportRequested,
                        onClearSearchFilters = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(""),
                            )
                        },
                    )
                } else {
                    val filterKey = "${activeDatabaseName}__${searchQuery}__${activeCategoryId}__$sortQuery"
                    key(filterKey, layoutMode) {
                        val maxIndex = (currentItems.size - 1).coerceAtLeast(0)
                        val isGallery = layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.GALLERY

                        val listState: LazyListState
                        val gridState: LazyGridState

                        if (isGallery) {
                            val galleryScroll =
                                viewModel.getScrollPosition(org.edranor.omnix.ui.components.table.LayoutMode.GALLERY)
                            val initialGalleryIndex = galleryScroll.index.coerceIn(0, maxIndex)
                            val initialGalleryOffset =
                                if (initialGalleryIndex == galleryScroll.index) galleryScroll.offset else 0
                            gridState =
                                rememberLazyGridState(
                                    initialFirstVisibleItemIndex = initialGalleryIndex,
                                    initialFirstVisibleItemScrollOffset = initialGalleryOffset,
                                )
                            listState = rememberLazyListState()

                            LaunchedEffect(gridState) {
                                snapshotFlow {
                                    gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
                                }.collect { (index, offset) ->
                                    viewModel.saveScrollPosition(
                                        org.edranor.omnix.ui.components.table.LayoutMode.GALLERY,
                                        index,
                                        offset,
                                    )
                                }
                            }

                            DisposableEffect(gridState) {
                                onDispose {
                                    viewModel.saveScrollPosition(
                                        org.edranor.omnix.ui.components.table.LayoutMode.GALLERY,
                                        gridState.firstVisibleItemIndex,
                                        gridState.firstVisibleItemScrollOffset,
                                    )
                                }
                            }
                        } else {
                            val listScroll = viewModel.getScrollPosition(layoutMode)
                            val initialListIndex = listScroll.index.coerceIn(0, maxIndex)
                            val initialListOffset = if (initialListIndex == listScroll.index) listScroll.offset else 0
                            listState =
                                rememberLazyListState(
                                    initialFirstVisibleItemIndex = initialListIndex,
                                    initialFirstVisibleItemScrollOffset = initialListOffset,
                                )
                            gridState = rememberLazyGridState()

                            LaunchedEffect(listState, layoutMode) {
                                snapshotFlow {
                                    listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                                }.collect { (index, offset) ->
                                    viewModel.saveScrollPosition(layoutMode, index, offset)
                                }
                            }

                            DisposableEffect(listState, layoutMode) {
                                onDispose {
                                    viewModel.saveScrollPosition(
                                        layoutMode,
                                        listState.firstVisibleItemIndex,
                                        listState.firstVisibleItemScrollOffset,
                                    )
                                }
                            }
                        }

                        val onNextPage = {
                            if (currentPage < totalPages - 1) {
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetPage(currentPage + 1),
                                )
                            }
                        }

                        org.edranor.omnix.feature.catalog.ui.components.CatalogViewSwitcher(
                            layoutMode = layoutMode,
                            layoutState = layoutState,
                            currentItems = currentItems,
                            tableVisibleColumns = tableVisibleColumns,
                            cardVisibleColumns = cardVisibleColumns,
                            tableColumnAbbreviations = tableColumnAbbreviations,
                            cardColumnAbbreviations = cardColumnAbbreviations,
                            columnAlignments = columnAlignments,
                            columnWeights = columnWeights,
                            listState = listState,
                            gridState = gridState,
                            onNextPage = onNextPage,
                            variantCache = variantCache,
                            onLoadMajorVariants = {
                                    s1,
                                    s2,
                                ->
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadMajorVariants(s1, s2),
                                )
                            },
                            onLoadMinorVariants = {
                                    s1,
                                    s2,
                                ->
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadMinorVariants(s1, s2),
                                )
                            },
                            onLoadOverprintVariants = {
                                    s1,
                                    s2,
                                ->
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadOverprintVariants(s1, s2),
                                )
                            },
                            tableTitleFieldCount = tableTitleFieldCount,
                            tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                            tableColumnSpacing = tableColumnSpacing,
                            onImageDropped = {
                                    id,
                                    bytes,
                                ->
                                viewModel.processIntent(org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SaveImage(id, bytes))
                            },
                            onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                            onDeleteReferenceItem = { id ->
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.DeleteReferenceItem(id, onError = { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }),
                                )
                            },
                            onViewItem = onViewItem,
                            onSetAllocationItemId = { id, status ->
                                allocationItemId = id
                                initialAllocationStatus = status
                            },
                            onSetAddToAlbumItemId = { id ->
                                addToAlbumItemId = id
                            },
                            tools = tools,
                            onExecuteTool = {
                                    tool,
                                    item,
                                ->
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.ExecuteTool(tool, item),
                                )
                            },
                            cardShowImages = cardShowImages,
                            cardTitleFieldCount = cardTitleFieldCount,
                            cardTitleFontSize = cardTitleFontSize,
                            cardTitleSpacing = cardTitleSpacing,
                            cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                            cardColumnSpacing = cardColumnSpacing,
                            cardImageSpacing = cardImageSpacing,
                            cardImageSize = cardImageSize,
                            cardMaxHeight = cardMaxHeight,
                            cardLabelWidth = cardLabelWidth,
                            cardColumnWidth = cardColumnWidth,
                        )
                    }
                }
            } // end Column

            if (showSettingsPanel) {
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
                            val activeCat = state.activeCategoryId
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
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.UpdateCategorySchema(newSchema),
                                    )
                                    layoutViewModel.reloadLayout()
                                },
                                inventorySchema = viewModel.getInventorySchema(),
                                suggestedInventoryFields = viewModel.getSuggestedInventoryFields(),
                                onUpdateInventorySchema = { newInventorySchema ->
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.UpdateCategoryInventorySchema(
                                            newInventorySchema,
                                        ),
                                    )
                                },
                                initialTab = org.edranor.omnix.feature.catalog.ui.SchemaEditorTab.CATALOG,
                                showCatalogsAsTab = true,
                                onUpdateShowCatalogsAsTab = null,
                                showTagsAsTab = true,
                                onUpdateShowTagsAsTab = null,
                                onToggleSide = { panelOnLeft = !panelOnLeft },
                                onClose = { showSchemaEditor = false },
                                onSaveAsBlueprint = { schema, onSuccess ->
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SaveCategorySchemaAsBlueprint(
                                            schema,
                                            onSuccess,
                                        ),
                                    )
                                },
                                onSaveInventorySchemaAsBlueprint = { schema, onSuccess ->
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SaveCategoryInventorySchemaAsBlueprint(
                                            schema,
                                            onSuccess,
                                        ),
                                    )
                                },
                                onReapplySchema = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.TriggerReapplySchema,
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
                                    tableImageBackground = layoutState.tableSettings.imageBackground,
                                    cardImageBackground = layoutState.cardSettings.imageBackground,
                                    galleryImageBackground = layoutState.gallerySettings.imageBackground,
                                    cardShowImages = cardShowImages,
                                    cardLabelWidth = cardLabelWidth,
                                    cardColumnWidth = cardColumnWidth,
                                    columnWraps = layoutState.cardSettings.fieldWraps,
                                    columnReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                                    panelOnLeft = panelOnLeft,
                                ),
                            events =
                                ColumnSettingsEvents(
                                    onAddSpacer = {
                                        layoutViewModel.layoutManager.addSpacer()
                                    },
                                    onToggle = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ToggleColumn(it),
                                        )
                                    },
                                    onAlignmentToggle = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ToggleColumnAlignment(it),
                                        )
                                    },
                                    onWeightChange = {
                                            id,
                                            weight,
                                        ->
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetColumnWeight(id, weight),
                                        )
                                    },
                                    onAbbreviationChange = {
                                            col,
                                            abbr,
                                        ->
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetColumnAbbreviation(col, abbr),
                                        )
                                    },
                                    onWrapChange = { col, wrap ->
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetColumnWrap(col, wrap),
                                        )
                                    },
                                    onReserveSpaceChange = { col, rs ->
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetColumnReserveSpace(col, rs),
                                        )
                                    },
                                    onReorder = {
                                            from,
                                            to,
                                        ->
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ReorderColumn(from, to),
                                        )
                                    },
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onClose = { showSettingsPanel = false },
                                    onResetToBlueprint = layoutViewModel.layoutManager::resetToBlueprint,
                                    onCardColumnSpacingChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardColumnSpacing(it),
                                        )
                                    },
                                    onCardImageSpacingChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardImageSpacing(it),
                                        )
                                    },
                                    onCardImageSizeChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardImageSize(it),
                                        )
                                    },
                                    onCardMaxHeightChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardMaxHeight(it),
                                        )
                                    },
                                    onCardTitleFieldCountChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardTitleFieldCount(it),
                                        )
                                    },
                                    onCardTitleFontSizeChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardTitleFontSize(it),
                                        )
                                    },
                                    onCardTitleSpacingChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardTitleSpacing(it),
                                        )
                                    },
                                    onCardLabelWidthChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardLabelWidth(it),
                                        )
                                    },
                                    onCardColumnWidthChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardColumnWidth(it),
                                        )
                                    },
                                    onToggleCardRepeatTitleColumn = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ToggleCardRepeatedTitleColumn(it),
                                        )
                                    },
                                    onTableTitleFieldCountChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetTableTitleFieldCount(it),
                                        )
                                    },
                                    onToggleTableRepeatTitleColumn = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ToggleTableRepeatedTitleColumn(it),
                                        )
                                    },
                                    onTableColumnSpacingChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetTableColumnSpacing(it),
                                        )
                                    },
                                    onGalleryItemSizeChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryItemSize(it),
                                        )
                                    },
                                    onGalleryCaptionFieldIdChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryCaptionFieldId(it),
                                        )
                                    },
                                    onGalleryCaptionFieldIdChange2 = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryCaptionFieldId2(it),
                                        )
                                    },
                                    onGalleryCaptionFieldIdChange3 = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryCaptionFieldId3(it),
                                        )
                                    },
                                    onGalleryForceSquareAspectChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryForceSquareAspect(it),
                                        )
                                    },
                                    onGalleryShowImagesChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryShowImages(it),
                                        )
                                    },
                                    onOpenSchemaEditor = { showSchemaEditor = true },
                                    onDiscoverDynamicFields = {
                                        layoutViewModel.discoverDynamicFields { totalFields, newFieldsCount ->
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Found $totalFields dynamic fields, $newFieldsCount new.")
                                            }
                                        }
                                    },
                                    onTableImageBackgroundChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetTableImageBackground(it),
                                        )
                                    },
                                    onCardImageBackgroundChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetCardImageBackground(it),
                                        )
                                    },
                                    onGalleryImageBackgroundChange = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.SetGalleryImageBackground(it),
                                        )
                                    },
                                    onToggleCardShowImages = {
                                        layoutViewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.LayoutIntent.ToggleCardShowImages(),
                                        )
                                    },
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
                                            onError = { error ->
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(error)
                                                }
                                            },
                                        )
                                    },
                                ),
                        )
                    }
                }
            } // end Box

            val currentAllocationItemId = allocationItemId
            val currentInitialStatus = initialAllocationStatus
            if (currentAllocationItemId != null && currentInitialStatus != null) {
                org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                    referenceItemId = currentAllocationItemId,
                    initialStatus = currentInitialStatus,
                    onDismiss = {
                        allocationItemId = null
                        initialAllocationStatus = null
                    },
                )
            }

            val currentAddToAlbumItemId = addToAlbumItemId
            if (currentAddToAlbumItemId != null) {
                AddToPageSetDialog(
                    referenceItemId = currentAddToAlbumItemId,
                    onDismiss = { addToAlbumItemId = null },
                    onSuccess = {
                        addToAlbumItemId = null
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Item added to page set")
                        }
                    },
                )
            }
        }
    }
}
