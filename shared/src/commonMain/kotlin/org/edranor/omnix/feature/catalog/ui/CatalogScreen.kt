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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.presentation.CatalogIntent
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.components.CatalogNavigationSidebar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSettingsSidePanel
import org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode
import org.edranor.omnix.feature.catalog.ui.components.MobileCameraDialog
import org.edranor.omnix.feature.catalog.ui.components.isSearchShortcut
import org.edranor.omnix.feature.catalog.ui.dialogs.*
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.findActiveSet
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
 * @param onCloseRequest Callback invoked to request closing or exiting.
 * @param onQuickSwitch Callback invoked to quick switch databases.
 * @param onBack Optional callback to navigate back to the previous screen.
 * @param onNavigateToSets Optional callback to navigate to sets screen.
 * @param onOpenValuationComps Optional callback to jump directly to Valuation Assistant > Comparable Sales & Spot.
 * @param initialSearchQuery Optional search query to filter catalog upon navigation.
 * @param initialCategoryId Optional category identifier to switch to upon navigation.
 * @param clearThemeFilter Whether to clear the active theme filter on entry.
 * @param viewModel The view model managing catalog data and state.
 * @param datasetsViewModel The view model managing saved datasets.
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
    onBack: (() -> Unit)? = null,
    onNavigateToSets: (() -> Unit)? = null,
    onOpenValuationComps: ((categoryId: String?) -> Unit)? = null,
    initialSearchQuery: String? = null,
    initialCategoryId: String? = null,
    clearThemeFilter: Boolean = false,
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
    val collectibleSets by viewModel.collectibleSets.collectAsState()

    val nonCascadingQuery = org.edranor.omnix.ui.components.removeCascadingFilters(searchQuery).trim()
    val activeDataset = savedDatasets.find { it.queryString.trim() == nonCascadingQuery && nonCascadingQuery.isNotEmpty() }
    val activeFilterLabel = activeDataset?.name ?: nonCascadingQuery.takeIf { it.isNotBlank() }
    val hasActiveSelectionOrFilter = state.hasActiveSelection || !activeFilterLabel.isNullOrBlank()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showSaveDatasetDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showBulkAddToInventoryDialog by remember { mutableStateOf(false) }
    var showBulkAddToWishlistDialog by remember { mutableStateOf(false) }
    var showAddCatalogItemDialog by remember { mutableStateOf(false) }
    val sortQuery = state.sortQuery
    var showAdvancedSort by remember { mutableStateOf(false) }
    var showManageDatasetsDialog by remember { mutableStateOf(false) }
    var allocationItemId by remember { mutableStateOf<String?>(null) }
    var initialAllocationStatus by remember { mutableStateOf<org.edranor.omnix.feature.inventory.domain.InventoryStatus?>(null) }
    var addToAlbumItemId by remember { mutableStateOf<String?>(null) }
    var addToSetItemIds by remember { mutableStateOf<List<String>?>(null) }
    var addToThemeItemIds by remember { mutableStateOf<List<String>?>(null) }
    var assignToSectionItemIds by remember { mutableStateOf<List<String>?>(null) }
    var showVisualResultsDialog by remember { mutableStateOf(false) }
    var showVisualSearchMethodDialog by remember { mutableStateOf(false) }
    var showVisualSearchCameraDialog by remember { mutableStateOf(false) }
    var showAiMethodDialog by remember { mutableStateOf(false) }
    var showAiCameraDialog by remember { mutableStateOf(false) }
    val imagePickerLauncher =
        rememberImagePickerLauncher { bytes ->
            viewModel.identifyStampBytes(bytes)
        }
    val visualSearchImagePickerLauncher =
        rememberImagePickerLauncher { bytes ->
            viewModel.executeNativeVisualSearch(bytes)
        }

    LaunchedEffect(state.visualSearchResults) {
        if (state.visualSearchResults != null) {
            showVisualResultsDialog = true
        }
    }

    val layoutState by layoutViewModel.state.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { message ->
            val isError = message.startsWith("Error", ignoreCase = true)
            if (isError) {
                clipboardManager.setText(
                    AnnotatedString(
                        message.removePrefix("Error:").removePrefix("Error :").trim(),
                    ),
                )
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "Copied",
                    duration = SnackbarDuration.Long,
                )
            } else {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    LaunchedEffect(initialSearchQuery, initialCategoryId, clearThemeFilter) {
        if (clearThemeFilter) {
            viewModel.selectTheme(null)
        }
        if (!initialCategoryId.isNullOrBlank()) {
            viewModel.processIntent(
                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetActiveCategory(initialCategoryId),
            )
        }
        if (initialSearchQuery != null) {
            viewModel.processIntent(
                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(initialSearchQuery),
            )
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
        showAddCatalogItemDialog = showAddCatalogItemDialog,
        onShowAddCatalogItemDialogChange = { showAddCatalogItemDialog = it },
        editVisibleFields = layoutState.editSettings.layoutElements,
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
    var searchModeRawText by remember { mutableStateOf(true) }
    var searchFocusTrigger by remember { mutableStateOf(0) }
    var sortModeRawText by remember { mutableStateOf(false) }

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

    val isSidebarVisible = state.isSidebarVisible
    var isDrawerOpen by remember { mutableStateOf(false) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val activeItemTracker =
        remember {
            org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.feature.api.ActiveItemTracker>()
        }

    val catalogItems = state.items.orEmpty()
    LaunchedEffect(
        state.searchQuery,
        state.sortQuery,
        state.activeCategoryId,
        state.selectedCountryId,
        state.selectedCountryGroupId,
        state.selectedSectionId,
        state.selectedSetId,
        state.selectedThemeId,
        state.totalItems,
    ) {
        if (state.totalItems <= 0L && catalogItems.isEmpty()) return@LaunchedEffect
        val allIds = viewModel.getAllFilteredItemIds().ifEmpty { catalogItems.map { it.id } }
        if (allIds.isNotEmpty()) {
            val activeId = activeItemTracker?.activeItem?.value?.id
            val anchorId = if (activeId != null && activeId in allIds) activeId else allIds.first()
            activeItemTracker?.setClipQueue(allIds, anchorId)
        }
    }

    val activeCategoryHints =
        remember(activeCategoryId, categories) {
            val cat = categories.find { it.id == activeCategoryId }
            listOfNotNull(activeCategoryId, cat?.name)
        }
    val visibleTableTools =
        remember(tools, activeCategoryHints) {
            tools.filter {
                it.type == org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN &&
                    it.supportsItemContext &&
                    it.showInTableContext &&
                    (activeCategoryHints.isEmpty() || it.appliesToCategory(*activeCategoryHints.toTypedArray()))
            }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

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
                        } else if (org.edranor.omnix.ui.navigation.ToolShortcutParser.openInBrowserShortcut.matches(event)) {
                            val activeId = activeItemTracker?.activeItem?.value?.id
                            val target =
                                catalogItems.firstOrNull { it.id == activeId && it.getExternalUrl() != null }
                                    ?: catalogItems.firstOrNull { it.getExternalUrl() != null }
                            val externalUrl = target?.getExternalUrl()
                            if (target != null && externalUrl != null) {
                                val existingQueue = activeItemTracker?.clipQueue?.value?.itemIds.orEmpty()
                                val queueIds =
                                    if (target.id in existingQueue && existingQueue.size >= catalogItems.size) {
                                        existingQueue
                                    } else {
                                        catalogItems.map { it.id }
                                    }
                                activeItemTracker?.setClipQueue(queueIds, target.id)
                                activeItemTracker?.setActiveItem(org.edranor.omnix.feature.api.ActiveItemInfo.from(target))
                                uriHandler.openUri(externalUrl)
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("No item with an external link in the current view")
                                }
                            }
                            true
                        } else {
                            val matchedTool =
                                org.edranor.omnix.ui.navigation.ToolShortcutParser.findMatchingTool(event, visibleTableTools)
                            if (matchedTool != null && catalogItems.isNotEmpty()) {
                                viewModel.processIntent(
                                    org.edranor.omnix.feature.catalog.presentation.CatalogIntent.ExecuteToolOnMultiple(
                                        matchedTool,
                                        catalogItems,
                                    ),
                                )
                                true
                            } else {
                                false
                            }
                        }
                    },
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
                    databaseTotalItems = databaseTotalItems ?: 0L,
                    runningToolName = state.runningToolName,
                    collectibleSets = collectibleSets,
                    selectedSetId = state.selectedSetId,
                    countries = state.countries,
                    countryGroups = state.countryGroups,
                    selectedCountryId = state.selectedCountryId,
                    selectedCountryGroupId = state.selectedCountryGroupId,
                    catalogSections = state.allSections.ifEmpty { state.catalogSections },
                    selectedSectionId = state.selectedSectionId,
                    selectedThemeId = state.selectedThemeId,
                    themes = state.themes,
                    isThematicMode = state.sidebarMode == CatalogSidebarMode.THEMATIC,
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
                    onSetSortQuery = {
                        viewModel.processIntent(
                            org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSortQuery(it),
                        )
                    },
                    onSetLayoutMode = { layoutViewModel.layoutManager.setLayoutMode(it) },
                    onShowManageDatasetsDialog = { showManageDatasetsDialog = true },
                    onShowSaveDatasetDialog = { showSaveDatasetDialog = true },
                    onShowAddCatalogItemDialog = { showAddCatalogItemDialog = true },
                    onShowBulkDeleteDialog = { showBulkDeleteDialog = true },
                    onShowBulkAddToInventoryDialog = { showBulkAddToInventoryDialog = true },
                    onShowBulkAddToWishlistDialog = { showBulkAddToWishlistDialog = true },
                    onShowBulkAddToSetDialog = { addToSetItemIds = (items ?: emptyList()).map { it.id } },
                    onShowBulkAddToThemeDialog = { addToThemeItemIds = (items ?: emptyList()).map { it.id } },
                    onShowBulkAssignToSectionDialog = {
                        coroutineScope.launch {
                            val allIds = viewModel.getAllFilteredItemIds().ifEmpty { (items ?: emptyList()).map { it.id } }
                            if (allIds.isNotEmpty()) {
                                assignToSectionItemIds = allIds
                            }
                        }
                    },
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
                    showSelectionBar = state.isSelectionBarVisible,
                    hasActiveSelection = hasActiveSelectionOrFilter,
                    onToggleSelectionBar = { viewModel.toggleSelectionBar() },
                    onExportCsvClick = {
                        coroutineScope.launch {
                            val csvContent = viewModel.exportCsv()
                            if (csvContent != null) {
                                val catName = categories.find { it.id == activeCategoryId }?.name ?: "export"
                                val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                                val nonCascadingQuery = org.edranor.omnix.ui.components.removeCascadingFilters(searchQuery)
                                val currentDataset =
                                    savedDatasets.find {
                                        it.queryString == nonCascadingQuery && nonCascadingQuery.isNotEmpty()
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
                    onExecuteBulkTool = { tool ->
                        val isVisualSearch =
                            tool.name.contains("image search", ignoreCase = true) ||
                                tool.path.contains("image_search", ignoreCase = true) ||
                                tool.arguments.contains("image_search", ignoreCase = true)
                        val isGeminiSearch =
                            tool.name.contains("gemini", ignoreCase = true) ||
                                tool.path.contains("gemini", ignoreCase = true) ||
                                tool.arguments.contains("gemini", ignoreCase = true)
                        if (isVisualSearch || isGeminiSearch) {
                            viewModel.executeToolOnMultiple(tool, emptyList())
                        } else {
                            coroutineScope.launch {
                                val allMatchingItems = viewModel.getAllMatchingItems()
                                if (allMatchingItems.isNotEmpty()) {
                                    viewModel.executeToolOnMultiple(tool, allMatchingItems)
                                }
                            }
                        }
                    },
                    collectibleSets = collectibleSets,
                    selectedSetId = state.selectedSetId,
                    onSelectSet = { viewModel.selectSet(it) },
                    countries = state.countries,
                    countryGroups = state.countryGroups,
                    selectedCountryId = state.selectedCountryId,
                    selectedCountryGroupId = state.selectedCountryGroupId,
                    catalogSections = state.catalogSections,
                    selectedSectionId = state.selectedSectionId,
                    onSelectCountry = { viewModel.selectCountry(it) },
                    onSelectCountryGroup = { viewModel.selectCountryGroup(it) },
                    onSelectSection = { viewModel.selectSection(it) },
                    onSaveSection = { viewModel.saveSection(it) },
                    tools = tools,
                    onNavigateToSets = onNavigateToSets,
                    onOpenValuationComps = onOpenValuationComps?.let { open -> { open(state.activeCategoryId) } },
                    onBack = onBack,
                    onLaunchVisualSearch = {
                        showVisualSearchMethodDialog = true
                    },
                    onLaunchAiStampSearch = {
                        showAiMethodDialog = true
                    },
                    onToggleSidebar = {
                        if (isWideScreen) {
                            viewModel.toggleSidebar()
                        } else {
                            isDrawerOpen = !isDrawerOpen
                        }
                    },
                    isSidebarActive = if (isWideScreen) isSidebarVisible else isDrawerOpen,
                    isThematicMode = state.sidebarMode == CatalogSidebarMode.THEMATIC,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        if (isSidebarVisible) {
                            CatalogNavigationSidebar(
                                countries = state.countries,
                                countryGroups = state.countryGroups,
                                selectedCountryId = state.selectedCountryId,
                                selectedCountryGroupId = state.selectedCountryGroupId,
                                selectedSectionId = state.selectedSectionId,
                                allSections = state.allSections.ifEmpty { state.catalogSections },
                                totalItemsCount =
                                    if (state.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC) {
                                        state.thematicTotalItems ?: totalCount
                                    } else if (state.activeCategoryId != null) {
                                        state.itemCountsByCountry.values.sum()
                                    } else {
                                        databaseTotalItems ?: totalCount
                                    },
                                allItemsLabel =
                                    state.categories.find { it.id == state.activeCategoryId }
                                        ?.name?.takeIf { it.isNotBlank() }?.let { "All $it" } ?: "All Items",
                                itemCountsByCountry = state.itemCountsByCountry,
                                itemCountsBySection = state.itemCountsBySection,
                                itemCountsByCountryAndSection = state.itemCountsByCountryAndSection,
                                onSelectAll = {
                                    viewModel.selectCountryAndSection(null, null)
                                    viewModel.selectCountryGroup(null)
                                },
                                onSelectCountry = { country -> viewModel.selectCountry(country) },
                                onSelectCountryGroup = { group -> viewModel.selectCountryGroup(group) },
                                onSelectSection = { country, section -> viewModel.selectCountryAndSection(country, section) },
                                onCloseSidebar = { viewModel.setSidebarVisible(false) },
                                sidebarMode = state.sidebarMode,
                                onSidebarModeChange = { mode -> viewModel.setSidebarMode(mode) },
                                themes = state.themes,
                                selectedThemeId = state.selectedThemeId,
                                thematicMetrics = state.thematicMetrics,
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
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showSearchBar,
                                modifier =
                                    Modifier.padding(
                                        start = Dimens.paddingMedium,
                                        end = Dimens.paddingMedium,
                                        top = 6.dp,
                                        bottom = 2.dp,
                                    ),
                            ) {
                                org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar(
                                    searchQuery = searchQuery,
                                    searchChips = state.searchChips,
                                    searchModeRawText = searchModeRawText,
                                    onSearchModeRawTextChange = { searchModeRawText = it },
                                    onSearchQueryChange = { newFilterQuery ->
                                        viewModel.processIntent(
                                            org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(newFilterQuery),
                                        )
                                    },
                                    onShowAdvancedSearch = { showAdvancedSearch = true },
                                    onSaveFilter = { showSaveDatasetDialog = true },
                                    onClose = { showSearchBar = false },
                                    autoFocus = true,
                                    focusTrigger = searchFocusTrigger,
                                )
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showSortBar,
                                modifier =
                                    Modifier.padding(
                                        start = Dimens.paddingMedium,
                                        end = Dimens.paddingMedium,
                                        top = 2.dp,
                                        bottom = 6.dp,
                                    ),
                            ) {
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
                                    onClose = { showSortBar = false },
                                )
                            }

                            if (state.isSelectionBarVisible) {
                                val activeCountry = state.countries.find { it.id == state.selectedCountryId }
                                val countryDisplayName =
                                    if (state.selectedCountryId == "") {
                                        "Other / Universal Items"
                                    } else {
                                        activeCountry?.let { it.shortName ?: it.effectiveDisplayName }
                                    }
                                org.edranor.omnix.feature.catalog.ui.components.CatalogActiveSelectionBar(
                                    countryName = countryDisplayName,
                                    countryGroupName = state.countryGroups.find { it.id == state.selectedCountryGroupId }?.name,
                                    sectionName =
                                        state.catalogSections.find { it.id == state.selectedSectionId }?.name
                                            ?: state.allSections.find { it.id == state.selectedSectionId }?.name,
                                    setName =
                                        state.selectedSetId?.let {
                                                setId ->
                                            collectibleSets.find { it.id == setId }?.name ?: setId
                                        },
                                    themeName =
                                        if (state.selectedThemeId != null) {
                                            state.themes.find { it.id == state.selectedThemeId }?.name
                                        } else {
                                            null
                                        },
                                    filterName = activeFilterLabel,
                                    onClearCountry = { viewModel.selectCountry(null) },
                                    onClearCountryGroup = { viewModel.selectCountryGroup(null) },
                                    onClearSection = { viewModel.selectSection(null) },
                                    onClearSet = { viewModel.selectSet(null) },
                                    onClearTheme = { viewModel.selectTheme(null) },
                                    onClearFilter = {
                                        val newQuery =
                                            org.edranor.omnix.ui.components.combineQueryWithCascadingFilters(
                                                "",
                                                org.edranor.omnix.ui.components.extractCountryToken(searchQuery),
                                                org.edranor.omnix.ui.components.extractSectionToken(searchQuery),
                                                org.edranor.omnix.ui.components.extractSetToken(searchQuery),
                                            )
                                        viewModel.setSearchQuery(newQuery)
                                    },
                                    onClearAll = {
                                        viewModel.clearAllFilters()
                                    },
                                )
                            }

                            val currentItems = items
                            if (currentItems == null || currentItems.isEmpty()) {
                                val activeTheme = state.themes.find { it.id == state.selectedThemeId }
                                val activeMetric = state.selectedThemeId?.let { state.thematicMetrics[it] }
                                org.edranor.omnix.feature.catalog.ui.components.CatalogEmptyState(
                                    items = currentItems,
                                    searchQuery = searchQuery,
                                    activeCategoryId = activeCategoryId,
                                    databaseTotalItems = databaseTotalItems,
                                    hasActiveFilters = state.hasActiveFilters,
                                    activeThemeName = activeTheme?.name,
                                    themeTotalItems = activeMetric?.totalCatalogItems,
                                    isThematicMode = state.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC,
                                    onImportRequested = onImportRequested,
                                    onClearSearchFilters = {
                                        viewModel.clearAllFilters()
                                    },
                                    onClearGeographicFilters =
                                        if (state.hasActiveGeographicFilters && state.selectedThemeId != null) {
                                            { viewModel.clearGeographicFilters() }
                                        } else {
                                            null
                                        },
                                )
                            } else {
                                val filterKey = "${activeDatabaseName}__$activeCategoryId"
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

                                    ResetScrollOnQueryChange(
                                        searchQuery = searchQuery,
                                        sortQuery = sortQuery,
                                        isGallery = isGallery,
                                        listState = listState,
                                        gridState = gridState,
                                    )

                                    val onNextPage = {
                                        if (currentPage < totalPages - 1) {
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetPage(currentPage + 1),
                                            )
                                        }
                                    }

                                    val activeSetId = state.selectedSetId
                                    val activeSetName =
                                        remember(activeSetId, collectibleSets) {
                                            activeSetId?.let { id -> collectibleSets.find { it.id == id }?.name } ?: "Set"
                                        }
                                    val onRemoveFromSet: ((String) -> Unit)? =
                                        if (activeSetId != null) {
                                            { itemId ->
                                                val itemTitle = currentItems.find { it.id == itemId }?.title ?: "Item"
                                                viewModel.processIntent(CatalogIntent.RemoveItemFromSet(activeSetId, itemId))
                                                coroutineScope.launch {
                                                    val result =
                                                        snackbarHostState.showSnackbar(
                                                            message = "Removed '$itemTitle' from $activeSetName",
                                                            actionLabel = "Undo",
                                                            duration = androidx.compose.material3.SnackbarDuration.Short,
                                                        )
                                                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                        viewModel.processIntent(CatalogIntent.AddItemToSet(activeSetId, itemId))
                                                    }
                                                }
                                            }
                                        } else {
                                            null
                                        }

                                    val activeThemeId = state.selectedThemeId
                                    val activeThemeName =
                                        remember(activeThemeId, state.themes) {
                                            activeThemeId?.let { id -> state.themes.find { it.id == id }?.name } ?: "Theme"
                                        }
                                    val onRemoveFromTheme: ((String) -> Unit)? =
                                        if (activeThemeId != null) {
                                            { itemId ->
                                                val itemTitle = currentItems.find { it.id == itemId }?.title ?: "Item"
                                                viewModel.processIntent(CatalogIntent.RemoveItemFromTheme(activeThemeId, itemId))
                                                coroutineScope.launch {
                                                    val result =
                                                        snackbarHostState.showSnackbar(
                                                            message = "Removed '$itemTitle' from $activeThemeName",
                                                            actionLabel = "Undo",
                                                            duration = androidx.compose.material3.SnackbarDuration.Short,
                                                        )
                                                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                        viewModel.processIntent(CatalogIntent.AddItemToTheme(activeThemeId, itemId))
                                                    }
                                                }
                                            }
                                        } else {
                                            null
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
                                                sourceId,
                                                sourceRef,
                                            ->
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadMajorVariants(
                                                    sourceId,
                                                    sourceRef,
                                                ),
                                            )
                                        },
                                        onLoadMinorVariants = {
                                                sourceId,
                                                sourceRef,
                                            ->
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadMinorVariants(
                                                    sourceId,
                                                    sourceRef,
                                                ),
                                            )
                                        },
                                        onLoadOverprintVariants = {
                                                sourceId,
                                                sourceRef,
                                            ->
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.LoadOverprintVariants(
                                                    sourceId,
                                                    sourceRef,
                                                ),
                                            )
                                        },
                                        tableTitleFieldCount = tableTitleFieldCount,
                                        tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                                        tableColumnSpacing = tableColumnSpacing,
                                        onImageDropped = {
                                                id,
                                                bytes,
                                            ->
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SaveImage(id, bytes),
                                            )
                                        },
                                        onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                        onDeleteReferenceItem = { id ->
                                            viewModel.processIntent(
                                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.DeleteReferenceItem(id, onError = {
                                                        msg ->
                                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                                }),
                                            )
                                        },
                                        onExcludeFromView = { id ->
                                            viewModel.processIntent(
                                                CatalogIntent.ExcludeFromView(id),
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
                                                        CatalogIntent.UndoExcludeFromView(id),
                                                    )
                                                }
                                            }
                                        },
                                        onViewItem = onViewItem,
                                        onSetAllocationItemId = { id, status ->
                                            allocationItemId = id
                                            initialAllocationStatus = status
                                        },
                                        onSetAddToAlbumItemId = { id ->
                                            addToAlbumItemId = id
                                        },
                                        onSetAddToSetItemId = { id ->
                                            if (id != null) addToSetItemIds = listOf(id)
                                        },
                                        onRemoveFromSet = onRemoveFromSet,
                                        onSetAddToThemeItemId = { id ->
                                            if (id != null) addToThemeItemIds = listOf(id)
                                        },
                                        onRemoveFromTheme = onRemoveFromTheme,
                                        onSetAssignToSectionItemId = { id ->
                                            if (id != null) assignToSectionItemIds = listOf(id)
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
                                        autoFocus = !showSearchBar,
                                    )
                                }
                            }
                        } // end Column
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
                                        countries = state.countries,
                                        countryGroups = state.countryGroups,
                                        selectedCountryId = state.selectedCountryId,
                                        selectedCountryGroupId = state.selectedCountryGroupId,
                                        selectedSectionId = state.selectedSectionId,
                                        allSections = state.allSections.ifEmpty { state.catalogSections },
                                        totalItemsCount =
                                            if (state.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC) {
                                                state.thematicTotalItems ?: totalCount
                                            } else if (state.activeCategoryId != null) {
                                                state.itemCountsByCountry.values.sum()
                                            } else {
                                                databaseTotalItems ?: totalCount
                                            },
                                        allItemsLabel =
                                            state.categories.find { it.id == state.activeCategoryId }
                                                ?.name?.takeIf { it.isNotBlank() }?.let { "All $it" } ?: "All Items",
                                        itemCountsByCountry = state.itemCountsByCountry,
                                        itemCountsBySection = state.itemCountsBySection,
                                        itemCountsByCountryAndSection = state.itemCountsByCountryAndSection,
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
                                        sidebarMode = state.sidebarMode,
                                        onSidebarModeChange = { mode -> viewModel.setSidebarMode(mode) },
                                        themes = state.themes,
                                        selectedThemeId = state.selectedThemeId,
                                        thematicMetrics = state.thematicMetrics,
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

                if (showSettingsPanel) {
                    CatalogSettingsSidePanel(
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
                        onClose = { showSettingsPanel = false },
                    )
                }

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

                val currentAddToSetItemIds = addToSetItemIds
                if (!currentAddToSetItemIds.isNullOrEmpty()) {
                    val currentActiveSet = findActiveSet(collectibleSets, searchQuery)
                    val selectedItems = items?.filter { it.id in currentAddToSetItemIds }.orEmpty()
                    val effectiveCountryId =
                        state.selectedCountryId?.takeIf { it.isNotBlank() }
                            ?: selectedItems
                                .mapNotNull { it.countryId?.value?.takeIf { id -> id.isNotBlank() } }
                                .distinct()
                                .singleOrNull()
                    val effectiveSectionId = state.selectedSectionId?.takeIf { it.isNotBlank() }
                    AddToSetDialog(
                        referenceItemIds = currentAddToSetItemIds,
                        categoryId = activeCategoryId,
                        countryId = effectiveCountryId,
                        sectionId = effectiveSectionId,
                        initialSetId = state.selectedSetId ?: currentActiveSet?.id,
                        onDismiss = { addToSetItemIds = null },
                        onSuccess = { setName ->
                            val count = currentAddToSetItemIds.size
                            addToSetItemIds = null
                            coroutineScope.launch {
                                val msg =
                                    if (count > 1) {
                                        "Saved $count items to set '$setName'"
                                    } else {
                                        "Saved item to set '$setName'"
                                    }
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                    )
                }

                val currentAddToThemeItemIds = addToThemeItemIds
                if (!currentAddToThemeItemIds.isNullOrEmpty()) {
                    AddToThemeDialog(
                        referenceItemIds = currentAddToThemeItemIds,
                        initialThemeId = state.selectedThemeId,
                        onDismiss = { addToThemeItemIds = null },
                        onSuccess = { themeName ->
                            val count = currentAddToThemeItemIds.size
                            addToThemeItemIds = null
                            coroutineScope.launch {
                                val msg =
                                    if (count > 1) {
                                        "Saved $count items to theme '$themeName'"
                                    } else {
                                        "Saved item to theme '$themeName'"
                                    }
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                    )
                }

                val currentAssignToSectionItemIds = assignToSectionItemIds
                if (!currentAssignToSectionItemIds.isNullOrEmpty()) {
                    val selectedItems = items?.filter { it.id in currentAssignToSectionItemIds }.orEmpty()
                    val singleItemCountryId =
                        state.selectedCountryId?.takeIf { it.isNotBlank() }
                            ?: if (selectedItems.size == currentAssignToSectionItemIds.size) {
                                selectedItems
                                    .mapNotNull { it.countryId?.value?.takeIf { id -> id.isNotBlank() } }
                                    .distinct()
                                    .singleOrNull()
                            } else {
                                null
                            }
                    val preselectedSectionId =
                        if (currentAssignToSectionItemIds.size == 1) {
                            selectedItems.firstOrNull()?.sectionId ?: state.selectedSectionId
                        } else {
                            state.selectedSectionId
                        }
                    val allCategorySections = state.allSections.ifEmpty { state.catalogSections }
                    val candidateSections =
                        if (singleItemCountryId != null) {
                            allCategorySections.filter {
                                it.appliesToCountry(singleItemCountryId, state.countryGroups) ||
                                    it.isUnassigned ||
                                    it.id == preselectedSectionId
                            }
                        } else {
                            allCategorySections
                        }
                    AssignToSectionDialog(
                        itemCount = currentAssignToSectionItemIds.size,
                        availableSections = candidateSections,
                        countries = state.countries,
                        countryGroups = state.countryGroups,
                        initialSectionId = preselectedSectionId,
                        onDismiss = { assignToSectionItemIds = null },
                        onConfirm = { targetSectionId, sectionLabel ->
                            val targetIds = currentAssignToSectionItemIds
                            assignToSectionItemIds = null
                            viewModel.assignItemsToSection(
                                itemIds = targetIds,
                                sectionId = targetSectionId,
                                onSuccess = {
                                    coroutineScope.launch {
                                        val msg =
                                            when {
                                                targetSectionId == null && targetIds.size > 1 ->
                                                    "Cleared section for ${targetIds.size} items"
                                                targetSectionId == null ->
                                                    "Cleared section for item"
                                                targetIds.size > 1 ->
                                                    "Assigned ${targetIds.size} items to '$sectionLabel'"
                                                else ->
                                                    "Assigned item to '$sectionLabel'"
                                            }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                onError = { err ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(err) }
                                },
                            )
                        },
                    )
                }

                val visualResults = state.visualSearchResults
                if (visualResults != null && showVisualResultsDialog) {
                    org.edranor.omnix.feature.catalog.ui.components.VisualSearchResultsDialog(
                        payload = visualResults,
                        onDismiss = {
                            showVisualResultsDialog = false
                        },
                        onClearSearch = {
                            showVisualResultsDialog = false
                            viewModel.processIntent(org.edranor.omnix.feature.catalog.presentation.CatalogIntent.ClearVisualSearchResults)
                        },
                        onNewSearch = {
                            showVisualSearchMethodDialog = true
                        },
                        onSelectMatch = { itemId ->
                            onViewItem(itemId, false)
                        },
                        onFilterCatalog = { ids ->
                            val filterQuery = ids.joinToString(" OR ") { "id:\"$it\"" }
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(filterQuery),
                            )
                            showVisualResultsDialog = false
                        },
                        onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                        onRepeatSearch = {
                            viewModel.processIntent(org.edranor.omnix.feature.catalog.presentation.CatalogIntent.RepeatVisualSearch)
                        },
                        onAskGeminiAi = { queryImageBase64 ->
                            viewModel.executeGeminiStampSearch(queryImageBase64)
                        },
                    )
                }

                val aiData = state.activeAiIdentification
                if (state.showAiIdentificationDialog && aiData != null) {
                    org.edranor.omnix.feature.catalog.ui.components.AiIdentificationDialog(
                        data = aiData,
                        queryImageBase64 = state.aiQueryImageBase64,
                        onDismiss = {
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.DismissAiIdentificationDialog,
                            )
                        },
                        onSearchInCatalog = { query ->
                            viewModel.processIntent(
                                org.edranor.omnix.feature.catalog.presentation.CatalogIntent.SetSearchQuery(query),
                            )
                        },
                    )
                }

                if (showAiCameraDialog) {
                    MobileCameraDialog(
                        itemId = null,
                        mode = "identify",
                        onDismiss = { showAiCameraDialog = false },
                    )
                }

                if (showAiMethodDialog) {
                    AlertDialog(
                        onDismissRequest = { showAiMethodDialog = false },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text("Identify Stamp with Gemini AI")
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Choose how you want to provide the stamp photograph for AI identification:",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                OutlinedButton(
                                    onClick = {
                                        showAiMethodDialog = false
                                        imagePickerLauncher()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text("Select Image File from Computer")
                                }
                                Button(
                                    onClick = {
                                        showAiMethodDialog = false
                                        showAiCameraDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Wifi,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text("Scan QR with Smartphone Camera")
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { showAiMethodDialog = false }) {
                                Text("Cancel")
                            }
                        },
                    )
                }

                if (showVisualSearchCameraDialog) {
                    MobileCameraDialog(
                        itemId = null,
                        mode = "visual-search",
                        onDismiss = { showVisualSearchCameraDialog = false },
                    )
                }

                if (showVisualSearchMethodDialog) {
                    AlertDialog(
                        onDismissRequest = { showVisualSearchMethodDialog = false },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ImageSearch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text("Search Catalog by Stamp Image")
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Choose how you want to provide the stamp photograph to search for visually similar items in the catalog:",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                OutlinedButton(
                                    onClick = {
                                        showVisualSearchMethodDialog = false
                                        visualSearchImagePickerLauncher()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text("Select Image File from Computer")
                                }
                                Button(
                                    onClick = {
                                        showVisualSearchMethodDialog = false
                                        showVisualSearchCameraDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Wifi,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text("Scan QR with Smartphone Camera")
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { showVisualSearchMethodDialog = false }) {
                                Text("Cancel")
                            }
                        },
                    )
                }

                if (visualResults != null && !showVisualResultsDialog) {
                    Surface(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 24.dp, bottom = 24.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${visualResults.matches.size} Visual Match(es)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Button(
                                onClick = { showVisualResultsDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text("View Matches")
                            }
                            IconButton(
                                onClick = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.RepeatVisualSearch,
                                    )
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = "Search Again",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.processIntent(
                                        org.edranor.omnix.feature.catalog.presentation.CatalogIntent.ClearVisualSearchResults,
                                    )
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear Visual Search Results",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Resets catalog list or gallery scroll position to the top when [searchQuery] or [sortQuery]
 * changes, while preserving a restored scroll position on initial composition (e.g., when
 * returning from Item Details).
 */
@Composable
internal fun ResetScrollOnQueryChange(
    searchQuery: String,
    sortQuery: String,
    isGallery: Boolean,
    listState: LazyListState,
    gridState: LazyGridState,
) {
    val lastObservedQuery = remember { mutableStateOf(searchQuery to sortQuery) }
    LaunchedEffect(searchQuery, sortQuery) {
        val currentQuery = searchQuery to sortQuery
        if (lastObservedQuery.value != currentQuery) {
            lastObservedQuery.value = currentQuery
            if (isGallery) {
                gridState.scrollToItem(0)
            } else {
                listState.scrollToItem(0)
            }
        }
    }
}
