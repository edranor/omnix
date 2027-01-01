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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.components.CatalogBottomAppBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogNavigationSidebar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar
import org.edranor.omnix.feature.catalog.ui.components.isSearchShortcut
import org.edranor.omnix.feature.catalog.ui.formatPrice
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.inventory.ui.components.InventoryDialogOrchestrator
import org.edranor.omnix.feature.inventory.ui.components.InventorySettingsPanel
import org.edranor.omnix.feature.inventory.ui.components.InventoryStatusFilterBar
import org.edranor.omnix.feature.inventory.ui.components.InventoryTopAppBar
import org.edranor.omnix.feature.inventory.ui.components.InventoryViewSwitcher
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.TableColumn
import org.koin.compose.viewmodel.koinViewModel

/**
 * Top-level screen displaying inventory items in table, card, or gallery layouts.
 *
 * @param onOpenDrawer Callback invoked to open the main navigation drawer.
 * @param onViewItem Callback invoked to view the details of a reference item.
 * @param onCloseRequest Callback invoked to request closing or exiting.
 * @param onExportRequested Callback invoked to export current inventory data.
 * @param onQuickSwitch Callback invoked to quick switch databases.
 * @param onBack Optional callback to navigate back to the previous screen when navigated as a sub-flow.
 * @param onNavigateToSets Optional callback to navigate to the collectible sets screen.
 * @param onOpenValuationAssistant Optional callback to jump directly to the Valuation Assistant.
 * @param onOpenValuationComps Optional callback to jump directly to Valuation Assistant > Comparable Sales & Spot.
 * @param initialSearchQuery Optional search query to filter inventory upon navigation.
 * @param initialCategoryId Optional category identifier to switch to upon navigation.
 * @param clearThemeFilter Whether to clear the active theme filter on entry.
 * @param viewModel ViewModel providing inventory list state and actions.
 * @param layoutViewModel ViewModel managing table/card/gallery layouts.
 * @param allocationViewModel Optional ViewModel for managing inventory allocations.
 * @param settingsRepository Optional settings repository instance.
 * @param bulkPublishUseCase Optional Storefront bulk-publish use case.
 * @param onOpenEZEntry Optional callback to open the EZEntry quick-add dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(
    onOpenDrawer: () -> Unit,
    onViewItem: (String) -> Unit,
    onCloseRequest: () -> Unit = {},
    onExportRequested: (content: String, defaultFileName: String) -> Unit = { _, _ -> },
    onQuickSwitch: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onNavigateToSets: (() -> Unit)? = null,
    onOpenValuationAssistant: ((categoryId: String?, inventoryItemId: String?) -> Unit)? = null,
    onOpenValuationComps: ((categoryId: String?) -> Unit)? = null,
    initialSearchQuery: String? = null,
    initialCategoryId: String? = null,
    clearThemeFilter: Boolean = false,
    viewModel: InventoryListViewModel = koinViewModel(),
    layoutViewModel: InventoryLayoutViewModel = koinViewModel(),
    allocationViewModel: InventoryAllocationViewModel? = null,
    settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    bulkPublishUseCase: org.edranor.omnix.feature.storefront.domain.BulkPublishStorefrontUseCase? = null,
    onOpenEZEntry: (() -> Unit)? = null,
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
    val collectibleSets by viewModel.collectibleSets.collectAsState()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var searchModeRawText by remember { mutableStateOf(true) }
    var searchFocusTrigger by remember { mutableStateOf(0) }
    var sortModeRawText by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val unregister =
            org.edranor.omnix.ui.navigation.WindowKeyEventDispatcher.register { event ->
                if (isSearchShortcut(event)) {
                    showSearchBar = true
                    searchModeRawText = true
                    searchFocusTrigger++
                    showSettingsPanel = false
                    true
                } else {
                    false
                }
            }
        onDispose { unregister() }
    }
    var showSchemaEditor by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val layoutState by layoutViewModel.state.collectAsState()
    val allColumns = layoutState.allColumns
    val savedDatasets by viewModel.savedDatasets.collectAsState()

    var showSaveDatasetDialog by remember { mutableStateOf(false) }
    var datasetToDelete by remember { mutableStateOf<SavedDatasetModel?>(null) }
    var datasetToRename by remember { mutableStateOf<SavedDatasetModel?>(null) }
    var showManageDatasetsDialog by remember { mutableStateOf(false) }
    var referenceItemIdForPageSet by remember { mutableStateOf<String?>(null) }
    var bulkAddToPageSetReferenceItemIds by remember { mutableStateOf<List<String>?>(null) }
    var showBulkPublishStorefrontDialog by remember { mutableStateOf(false) }
    var bulkPublishCandidates by remember { mutableStateOf<List<InventoryItemDetailsModel>?>(null) }
    val resolvedSettingsRepo =
        settingsRepository
            ?: org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.domain.repository.SettingsRepository>()
    val resolvedBulkPublishUseCase =
        bulkPublishUseCase
            ?: org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.feature.storefront.domain.BulkPublishStorefrontUseCase>()
    val isStorefrontEnabled = resolvedSettingsRepo?.isStorefrontEnabled?.collectAsState()?.value ?: false

    var editingInventoryItem by remember { mutableStateOf<InventoryItemDetailsModel?>(null) }
    var editingStatusOverride by remember { mutableStateOf<InventoryStatus?>(null) }

    val dynamicDetails =
        remember(allColumns) {
            allColumns.filterIsInstance<TableColumn.DynamicDetail>()
                .map { it.jsonKey }
                .sorted()
        }

    val locations by viewModel.locations.collectAsState()
    val conditions by viewModel.conditions.collectAsState()
    val selectedSet =
        remember(collectibleSets, viewState.selectedSetId) {
            collectibleSets.find { it.id == viewState.selectedSetId }
        }

    var showAcquireLotDialog by remember { mutableStateOf(false) }
    var showBulkStatusDialog by remember { mutableStateOf(false) }
    var showBulkTransferLocationDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    val isSidebarVisible = viewState.isSidebarVisible
    var isDrawerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
        viewModel.uiEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
    }

    LaunchedEffect(initialSearchQuery, initialCategoryId, clearThemeFilter) {
        if (clearThemeFilter) {
            viewModel.selectTheme(null)
        }
        if (!initialCategoryId.isNullOrBlank()) {
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(initialCategoryId))
        }
        if (initialSearchQuery != null) {
            viewModel.selectCountry(null)
            viewModel.selectTheme(null)
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery(initialSearchQuery))
        } else if (isExactItemIdFilter(viewModel.state.value.searchQuery)) {
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery(""))
        }
    }

    InventoryDialogOrchestrator(
        viewModel = viewModel,
        allocationViewModel = allocationViewModel,
        snackbarHostState = snackbarHostState,
        coroutineScope = coroutineScope,
        savedDatasets = savedDatasets,
        locations = locations,
        searchQuery = searchQuery,
        sortQuery = sortQuery,
        totalCount = totalCount,
        dynamicDetails = dynamicDetails,
        showSaveDatasetDialog = showSaveDatasetDialog,
        onShowSaveDatasetDialogChange = { showSaveDatasetDialog = it },
        datasetToDelete = datasetToDelete,
        onDatasetToDeleteChange = { datasetToDelete = it },
        datasetToRename = datasetToRename,
        onDatasetToRenameChange = { datasetToRename = it },
        showManageDatasetsDialog = showManageDatasetsDialog,
        onShowManageDatasetsDialogChange = { showManageDatasetsDialog = it },
        referenceItemIdForPageSet = referenceItemIdForPageSet,
        onReferenceItemIdForPageSetChange = { referenceItemIdForPageSet = it },
        bulkAddToPageSetReferenceItemIds = bulkAddToPageSetReferenceItemIds,
        onBulkAddToPageSetReferenceItemIdsChange = { bulkAddToPageSetReferenceItemIds = it },
        showAdvancedSearch = showAdvancedSearch,
        onShowAdvancedSearchChange = { showAdvancedSearch = it },
        showAdvancedSort = showAdvancedSort,
        onShowAdvancedSortChange = { showAdvancedSort = it },
        onShowSearchBarChange = { showSearchBar = it },
        onShowSortBarChange = { showSortBar = it },
        editingInventoryItem = editingInventoryItem,
        onEditingInventoryItemChange = { editingInventoryItem = it },
        editingStatusOverride = editingStatusOverride,
        onEditingStatusOverrideChange = { editingStatusOverride = it },
        onViewItem = onViewItem,
        showBulkStatusDialog = showBulkStatusDialog,
        onShowBulkStatusDialogChange = { showBulkStatusDialog = it },
        showBulkTransferLocationDialog = showBulkTransferLocationDialog,
        onShowBulkTransferLocationDialogChange = { showBulkTransferLocationDialog = it },
        showBulkDeleteDialog = showBulkDeleteDialog,
        onShowBulkDeleteDialogChange = { showBulkDeleteDialog = it },
        showAcquireLotDialog = showAcquireLotDialog,
        onShowAcquireLotDialogChange = { showAcquireLotDialog = it },
        selectedSet = selectedSet,
        conditions = conditions,
        onOpenValuationAssistant = onOpenValuationAssistant,
    )

    if (showBulkPublishStorefrontDialog && bulkPublishCandidates != null && resolvedBulkPublishUseCase != null && resolvedSettingsRepo != null) {
        org.edranor.omnix.feature.storefront.ui.BulkPublishStorefrontDialog(
            showDialog = showBulkPublishStorefrontDialog,
            items = bulkPublishCandidates ?: emptyList(),
            onDismissRequest = {
                showBulkPublishStorefrontDialog = false
                bulkPublishCandidates = null
            },
            useCase = resolvedBulkPublishUseCase,
            settingsRepository = resolvedSettingsRepo,
            onPublishCompleted = { res ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Published ${res.successCount} of ${res.totalProcessed} item(s) to Storefront")
                }
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 768.dp

        Scaffold(
            modifier =
                Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        if (isSearchShortcut(event)) {
                            showSearchBar = true
                            searchModeRawText = true
                            searchFocusTrigger++
                            showSettingsPanel = false
                            true
                        } else {
                            false
                        }
                    },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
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
                    collectibleSets = collectibleSets,
                    selectedSetId = viewState.selectedSetId,
                    countries = viewState.countries,
                    countryGroups = viewState.countryGroups,
                    selectedCountryId = viewState.selectedCountryId,
                    selectedCountryGroupId = viewState.selectedCountryGroupId,
                    catalogSections = viewState.allSections.ifEmpty { viewState.catalogSections },
                    selectedSectionId = viewState.selectedSectionId,
                )
            },
            topBar = {
                InventoryTopAppBar(
                    categories = categories,
                    activeCategoryId = activeCategoryId,
                    savedDatasets = savedDatasets,
                    searchQuery = searchQuery,
                    sortQuery = sortQuery,
                    totalCount = totalCount,
                    customTools = viewState.customTools,
                    onOpenDrawer = onOpenDrawer,
                    onQuickSwitch = onQuickSwitch,
                    onSetActiveCategory = { catId ->
                        viewModel.processIntent(
                            InventoryListViewModel.Intent.SetActiveCategory(catId),
                        )
                    },
                    onSetSearchQuery = { query ->
                        viewModel.processIntent(
                            InventoryListViewModel.Intent.SetSearchQuery(query),
                        )
                    },
                    onSetSortQuery = { sort ->
                        viewModel.processIntent(
                            InventoryListViewModel.Intent.SetSortQuery(sort),
                        )
                    },
                    onShowManageDatasets = { showManageDatasetsDialog = true },
                    onShowSaveDataset = { showSaveDatasetDialog = true },
                    onToggleSearchBar = {
                        showSearchBar = !showSearchBar
                        if (showSearchBar) {
                            showSettingsPanel = false
                            showSchemaEditor = false
                        }
                    },
                    onToggleSortBar = {
                        showSortBar = !showSortBar
                        if (showSortBar) {
                            showSettingsPanel = false
                            showSchemaEditor = false
                        }
                    },
                    onToggleSettingsPanel = {
                        showSettingsPanel = !showSettingsPanel
                        if (showSettingsPanel) {
                            showSearchBar = false
                            showSortBar = false
                        } else {
                            showSchemaEditor = false
                        }
                    },
                    layoutMode = layoutState.layoutMode,
                    onSetLayoutMode = { mode ->
                        layoutViewModel.layoutManager.setLayoutMode(mode)
                        showSettingsPanel = false
                        showSchemaEditor = false
                    },
                    onShowAcquireLot = { showAcquireLotDialog = true },
                    onShowBulkStatus = { showBulkStatusDialog = true },
                    onShowBulkTransferLocation = { showBulkTransferLocationDialog = true },
                    onShowBulkPublishStorefront =
                        if (isStorefrontEnabled) {
                            {
                                coroutineScope.launch {
                                    val matching = viewModel.getAllMatchingItems()
                                    bulkPublishCandidates = matching
                                    showBulkPublishStorefrontDialog = true
                                }
                            }
                        } else {
                            null
                        },
                    onBulkAddToPageSet = {
                        coroutineScope.launch {
                            val matchingItems = viewModel.getAllMatchingItems()
                            val toAdd =
                                matchingItems.mapNotNull {
                                    it.referenceItem?.id ?: it.inventoryItem.referenceItemId
                                }.filter { it.isNotBlank() }
                            if (toAdd.isNotEmpty()) {
                                bulkAddToPageSetReferenceItemIds = toAdd
                            } else {
                                snackbarHostState.showSnackbar("No valid items to add to page set")
                            }
                        }
                    },
                    onExecuteBulkTool = { tool ->
                        coroutineScope.launch {
                            val matchingItems = viewModel.getAllMatchingItems()
                            val refItems = matchingItems.mapNotNull { it.referenceItem }
                            if (refItems.isNotEmpty()) {
                                viewModel.executeToolOnMultiple(tool, refItems)
                            }
                        }
                    },
                    onShowBulkDelete = { showBulkDeleteDialog = true },
                    onBack = onBack,
                    collectibleSets = collectibleSets,
                    selectedSetId = viewState.selectedSetId,
                    onSelectSet = { viewModel.selectSet(it) },
                    countries = viewState.countries,
                    countryGroups = viewState.countryGroups,
                    selectedCountryId = viewState.selectedCountryId,
                    selectedCountryGroupId = viewState.selectedCountryGroupId,
                    catalogSections = viewState.catalogSections,
                    selectedSectionId = viewState.selectedSectionId,
                    onSelectCountry = { viewModel.selectCountry(it) },
                    onSelectCountryGroup = { viewModel.selectCountryGroup(it) },
                    onSelectSection = { viewModel.selectSection(it) },
                    onSaveSection = { viewModel.saveSection(it) },
                    onNavigateToSets = onNavigateToSets,
                    onOpenValuationComps = onOpenValuationComps?.let { open -> { open(activeCategoryId) } },
                    onOpenEZEntry = onOpenEZEntry,
                    onToggleSidebar = {
                        if (isWideScreen) {
                            viewModel.toggleSidebar()
                        } else {
                            isDrawerOpen = !isDrawerOpen
                        }
                    },
                    isSidebarActive = if (isWideScreen) isSidebarVisible else isDrawerOpen,
                )
            },
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        if (isSidebarVisible) {
                            CatalogNavigationSidebar(
                                countries = viewState.countries,
                                countryGroups = viewState.countryGroups,
                                selectedCountryId = viewState.selectedCountryId,
                                selectedCountryGroupId = viewState.selectedCountryGroupId,
                                selectedSectionId = viewState.selectedSectionId,
                                allSections = viewState.allSections.ifEmpty { viewState.catalogSections },
                                totalItemsCount =
                                    if (viewState.activeCategoryId != null && viewState.itemCountsByCountry.isNotEmpty()) {
                                        viewState.itemCountsByCountry.values.sum()
                                    } else {
                                        totalCount
                                    },
                                allItemsLabel =
                                    viewState.categories.find { it.id == viewState.activeCategoryId }
                                        ?.name?.takeIf { it.isNotBlank() }?.let { "All $it" } ?: "All Items",
                                itemCountsByCountry = viewState.itemCountsByCountry,
                                itemCountsBySection = viewState.itemCountsBySection,
                                itemCountsByCountryAndSection = viewState.itemCountsByCountryAndSection,
                                onSelectAll = {
                                    viewModel.selectCountryAndSection(null, null)
                                    viewModel.selectCountryGroup(null)
                                },
                                onSelectCountry = { country -> viewModel.selectCountry(country) },
                                onSelectCountryGroup = { group -> viewModel.selectCountryGroup(group) },
                                onSelectSection = { country, section -> viewModel.selectCountryAndSection(country, section) },
                                onCloseSidebar = { viewModel.setSidebarVisible(false) },
                                sidebarMode = viewState.sidebarMode,
                                onSidebarModeChange = { mode -> viewModel.setSidebarMode(mode) },
                                themes = viewState.themes,
                                selectedThemeId = viewState.selectedThemeId,
                                thematicMetrics = viewState.thematicMetrics,
                                onSelectTheme = { theme -> viewModel.selectTheme(theme?.id) },
                                modifier = Modifier.width(280.dp).fillMaxHeight(),
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        } else {
                            Surface(
                                onClick = { viewModel.setSidebarVisible(true) },
                                modifier = Modifier.width(36.dp).fillMaxHeight(),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    TooltipIconButton(
                                        text = "Show Sections sidebar",
                                        onClick = { viewModel.setSidebarVisible(true) },
                                        modifier = Modifier.padding(top = 8.dp).size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                                            contentDescription = "Show Sections sidebar",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val layoutMode = layoutState.layoutMode

                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AnimatedVisibility(
                                visible = showSearchBar,
                                modifier =
                                    Modifier.padding(
                                        start = Dimens.paddingMedium,
                                        end = Dimens.paddingMedium,
                                        top = 6.dp,
                                        bottom = 2.dp,
                                    ),
                            ) {
                                CatalogSearchBar(
                                    searchQuery = searchQuery,
                                    searchChips = viewState.searchChips,
                                    searchModeRawText = searchModeRawText,
                                    onSearchModeRawTextChange = { searchModeRawText = it },
                                    onSearchQueryChange = { newFilterQuery ->
                                        viewModel.processIntent(
                                            InventoryListViewModel.Intent.SetSearchQuery(newFilterQuery),
                                        )
                                    },
                                    onShowAdvancedSearch = { showAdvancedSearch = true },
                                    onSaveFilter = { showSaveDatasetDialog = true },
                                    onClose = { showSearchBar = false },
                                    autoFocus = true,
                                    focusTrigger = searchFocusTrigger,
                                )
                            }

                            AnimatedVisibility(
                                visible = showSortBar,
                                modifier =
                                    Modifier.padding(
                                        start = Dimens.paddingMedium,
                                        end = Dimens.paddingMedium,
                                        top = 2.dp,
                                        bottom = 6.dp,
                                    ),
                            ) {
                                CatalogSortBar(
                                    sortQuery = sortQuery,
                                    sortChips = viewState.sortChips,
                                    sortModeRawText = sortModeRawText,
                                    onSortModeRawTextChange = { sortModeRawText = it },
                                    onSortQueryChange = {
                                        viewModel.processIntent(
                                            InventoryListViewModel.Intent.SetSortQuery(it),
                                        )
                                    },
                                    onShowAdvancedSort = { showAdvancedSort = true },
                                    onClose = { showSortBar = false },
                                )
                            }

                            InventoryStatusFilterBar(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { newFilterQuery ->
                                    viewModel.processIntent(
                                        InventoryListViewModel.Intent.SetSearchQuery(newFilterQuery),
                                    )
                                },
                            )

                            if (viewState.selectedThemeId != null) {
                                val selectedTheme = viewState.themes.find { it.id == viewState.selectedThemeId }
                                val metric = viewState.thematicMetrics[viewState.selectedThemeId]
                                Surface(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Dimens.paddingMedium, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Topic,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = selectedTheme?.name ?: "Theme",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (metric != null) {
                                                val pct = (metric.completionRate * 100).toInt()
                                                val stats =
                                                    buildString {
                                                        append("${metric.ownedCopyCount} owned")
                                                        if (metric.totalCatalogItems > 0) {
                                                            append(
                                                                " (${metric.ownedDistinctItems}/${metric.totalCatalogItems} distinct, $pct%)",
                                                            )
                                                        }
                                                        if (metric.wantedCopyCount > 0) {
                                                            append(" • ${metric.wantedCopyCount} wanted")
                                                        }
                                                        if (metric.totalOwnedValue > 0.0) {
                                                            append(" • Valuation: ${formatPrice(metric.totalOwnedValue, "USD")}")
                                                        }
                                                    }
                                                Text(
                                                    text = stats,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.selectTheme(null) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear theme filter",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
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
                                val onOpenInventoryItem: (String) -> Unit = { id ->
                                    currentItems.find { it.id == id }?.let { item ->
                                        editingStatusOverride = null
                                        editingInventoryItem = item
                                    }
                                }
                                val onTransferToOwned: (String) -> Unit = { id ->
                                    currentItems.find { it.id == id }?.let { item ->
                                        editingInventoryItem = item
                                        editingStatusOverride = InventoryStatus.OWNED
                                    }
                                }
                                val onTransferToWishlist: (String) -> Unit = { id ->
                                    currentItems.find { it.id == id }?.let { item ->
                                        editingInventoryItem = item
                                        editingStatusOverride = InventoryStatus.WANTED
                                    }
                                }

                                InventoryViewSwitcher(
                                    layoutMode = layoutMode,
                                    layoutState = layoutState,
                                    currentItems = currentItems,
                                    customTools = viewState.customTools,
                                    onNextPage = {
                                        viewModel.processIntent(
                                            InventoryListViewModel.Intent.SetPage(currentPage + 1),
                                        )
                                    },
                                    onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                    onDeleteInventoryItem = { id -> viewModel.deleteInventoryItem(id) },
                                    onExcludeFromView = { id ->
                                        viewModel.processIntent(
                                            InventoryListViewModel.Intent.ExcludeFromView(id),
                                        )
                                        coroutineScope.launch {
                                            val result =
                                                snackbarHostState.showSnackbar(
                                                    message = "Excluded item from view",
                                                    actionLabel = "Undo",
                                                    duration = androidx.compose.material3.SnackbarDuration.Short,
                                                )
                                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                viewModel.processIntent(
                                                    InventoryListViewModel.Intent.UndoExcludeFromView(id),
                                                )
                                            }
                                        }
                                    },
                                    onOpenInventoryItem = onOpenInventoryItem,
                                    onTransferToOwned = onTransferToOwned,
                                    onTransferToWishlist = onTransferToWishlist,
                                    onAddToAlbum = { id ->
                                        val item = currentItems.find { it.id == id }
                                        item?.referenceItem?.id?.let { refId ->
                                            referenceItemIdForPageSet = refId
                                        }
                                    },
                                    onPublishToStorefront =
                                        if (isStorefrontEnabled) {
                                            { id ->
                                                currentItems.find { it.id == id }?.let { item ->
                                                    bulkPublishCandidates = listOf(item)
                                                    showBulkPublishStorefrontDialog = true
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                    onExecuteTool = { tool, refItem -> viewModel.executeTool(tool, refItem) },
                                    autoFocus = !showSearchBar,
                                )
                            }
                        }

                        if (showSettingsPanel) {
                            InventorySettingsPanel(
                                layoutState = layoutState,
                                layoutViewModel = layoutViewModel,
                                viewModel = viewModel,
                                activeCategoryId = activeCategoryId,
                                categories = categories,
                                snackbarHostState = snackbarHostState,
                                coroutineScope = coroutineScope,
                                showSchemaEditor = showSchemaEditor,
                                onShowSchemaEditorChange = { showSchemaEditor = it },
                                panelOnLeft = panelOnLeft,
                                onTogglePanelSide = { panelOnLeft = !panelOnLeft },
                                onClose = {
                                    showSettingsPanel = false
                                    showSchemaEditor = false
                                },
                            )
                        }
                    }
                }

                if (!isWideScreen && isDrawerOpen) {
                    Dialog(
                        onDismissRequest = { isDrawerOpen = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .clickable { isDrawerOpen = false },
                        ) {
                            Surface(
                                modifier =
                                    Modifier
                                        .width(300.dp)
                                        .fillMaxHeight()
                                        .clickable(enabled = false) {},
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 8.dp,
                            ) {
                                CatalogNavigationSidebar(
                                    countries = viewState.countries,
                                    countryGroups = viewState.countryGroups,
                                    selectedCountryId = viewState.selectedCountryId,
                                    selectedCountryGroupId = viewState.selectedCountryGroupId,
                                    selectedSectionId = viewState.selectedSectionId,
                                    allSections = viewState.allSections.ifEmpty { viewState.catalogSections },
                                    totalItemsCount =
                                        if (viewState.activeCategoryId != null && viewState.itemCountsByCountry.isNotEmpty()) {
                                            viewState.itemCountsByCountry.values.sum()
                                        } else {
                                            totalCount
                                        },
                                    allItemsLabel =
                                        viewState.categories.find { it.id == viewState.activeCategoryId }
                                            ?.name?.takeIf { it.isNotBlank() }?.let { "All $it" } ?: "All Items",
                                    itemCountsByCountry = viewState.itemCountsByCountry,
                                    itemCountsBySection = viewState.itemCountsBySection,
                                    itemCountsByCountryAndSection = viewState.itemCountsByCountryAndSection,
                                    onSelectAll = {
                                        viewModel.selectCountryAndSection(null, null)
                                        viewModel.selectCountryGroup(null)
                                        isDrawerOpen = false
                                    },
                                    onSelectCountry = { country ->
                                        viewModel.selectCountry(country)
                                        isDrawerOpen = false
                                    },
                                    onSelectCountryGroup = { group ->
                                        viewModel.selectCountryGroup(group)
                                        isDrawerOpen = false
                                    },
                                    onSelectSection = { country, section ->
                                        viewModel.selectCountryAndSection(country, section)
                                        isDrawerOpen = false
                                    },
                                    onCloseSidebar = { isDrawerOpen = false },
                                    sidebarMode = viewState.sidebarMode,
                                    onSidebarModeChange = { mode -> viewModel.setSidebarMode(mode) },
                                    themes = viewState.themes,
                                    selectedThemeId = viewState.selectedThemeId,
                                    thematicMetrics = viewState.thematicMetrics,
                                    onSelectTheme = { theme ->
                                        viewModel.selectTheme(theme?.id)
                                        isDrawerOpen = false
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val exactItemIdFilterRegex = Regex("""^\s*id\s*[:=]\s*(?:"[^"]+"|'[^']+'|\S+)\s*$""", RegexOption.IGNORE_CASE)

internal fun isExactItemIdFilter(query: String): Boolean = query.isNotBlank() && exactItemIdFilterRegex.matches(query)
