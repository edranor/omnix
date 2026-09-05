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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.dialogs.*
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.DataTableView
import org.jetbrains.compose.resources.stringResource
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
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val items by viewModel.items.collectAsState(initial = null)
    val totalCount = viewModel.totalItems.collectAsState(initial = 0L).value
    val databaseTotalItems by viewModel.databaseTotalItems.collectAsState()
    val activeDatabaseName by viewModel.activeDatabaseName.collectAsState()
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showSaveDatasetDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortBar by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    val sortQuery by viewModel.sortQuery.collectAsState()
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
    val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
    val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
    val tableColumnSpacing = layoutState.tableSettings.columnSpacing
    val isDiscoveringFields = layoutState.isDiscoveringFields
    val cardShowImages = layoutState.cardSettings.showImages
    val dynamicDetails =
        remember(allColumns) {
            allColumns.filterIsInstance<org.edranor.omnix.ui.components.table.TableColumn.DynamicDetail>()
                .map { it.jsonKey }
                .sorted()
        }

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
        onShowSearchBarChange = { showSearchBar = it },
        onShowSortBarChange = { showSortBar = it },
        dynamicDetails = dynamicDetails,
    )

    val variantCache by viewModel.variantCache.collectAsState()
    val tools by viewModel.customTools.collectAsState()

    val categories by viewModel.categories.collectAsState()
    val activeCategoryId by viewModel.activeCategoryId.collectAsState()

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
        datasetsViewModel.setActiveCategory(activeCategoryId)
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
                onSetActiveCategory = { viewModel.setActiveCategory(it) },
                onSetSearchQuery = { viewModel.setSearchQuery(it) },
                onSetSortQuery = { viewModel.setSortQuery(it) },
                onSetLayoutMode = { layoutViewModel.setLayoutMode(it) },
                onShowManageDatasetsDialog = { showManageDatasetsDialog = true },
                onShowSaveDatasetDialog = { showSaveDatasetDialog = true },
                onShowBulkDeleteDialog = { showBulkDeleteDialog = true },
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
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = showSearchBar) {
                    val trailingIcons: @Composable () -> Unit = {
                        androidx.compose.foundation.layout.Row {
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(
                                            if (searchModeRawText) "Switch to Visual Search" else "Switch to Raw Query",
                                        )
                                    }
                                },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { searchModeRawText = !searchModeRawText }) {
                                    val icon =
                                        if (searchModeRawText) {
                                            Icons.Outlined.ViewAgenda
                                        } else {
                                            Icons.Outlined.Code
                                        }
                                    androidx.compose.material3.Icon(
                                        imageVector = icon,
                                        contentDescription = "Toggle Search Mode",
                                    )
                                }
                            }

                            if (searchQuery.isNotEmpty()) {
                                TooltipBox(
                                    positionProvider =
                                        TooltipDefaults.rememberTooltipPositionProvider(
                                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                        ),
                                    tooltip = { PlainTooltip { Text("Clear search") } },
                                    state = rememberTooltipState(),
                                ) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        androidx.compose.material3.Icon(
                                            imageVector = Icons.Outlined.Clear,
                                            contentDescription = "Clear search",
                                        )
                                    }
                                }
                            }
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = { PlainTooltip { Text("Search Builder") } },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { showAdvancedSearch = true }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Search Builder",
                                    )
                                }
                            }
                        }
                    }

                    if (searchModeRawText) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                            placeholder = { Text(stringResource(Res.string.search_by_title_or_year)) },
                            singleLine = true,
                            trailingIcon = trailingIcons,
                        )
                    } else {
                        val chips =
                            remember(searchQuery) {
                                if (searchQuery.isBlank()) {
                                    emptyList()
                                } else {
                                    try {
                                        val ast = QueryParser(searchQuery).parse()

                                        fun flattenAst(ast: QueryExpr?): List<Any> {
                                            if (ast == null) return emptyList()
                                            return when (ast) {
                                                is QueryExpr.And -> flattenAst(ast.left) + flattenAst(ast.right)
                                                is QueryExpr.Or -> flattenAst(ast.left) + listOf("OR") + flattenAst(ast.right)
                                                else -> listOf(ast)
                                            }
                                        }
                                        flattenAst(ast)
                                    } catch (e: Exception) {
                                        listOf(searchQuery)
                                    }
                                }
                            }

                        OutlinedTextField(
                            value = "",
                            onValueChange = {},
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    bottom = Dimens.paddingMedium,
                                ).clickable { showAdvancedSearch = true },
                            readOnly = true,
                            enabled = false,
                            colors =
                                androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            placeholder = {
                                if (chips.isEmpty()) {
                                    Text(stringResource(Res.string.search_by_title_or_year))
                                } else {
                                    androidx.compose.foundation.lazy.LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        items(chips.size) { index ->
                                            when (val item = chips[index]) {
                                                "OR" -> {
                                                    Text(
                                                        "OR",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                is QueryExpr.Condition -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                                    ) {
                                                        androidx.compose.foundation.layout.Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(item.field, fontWeight = FontWeight.Bold)
                                                            Text(
                                                                " ${item.operator} ",
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                                            )
                                                            val displayValue =
                                                                if (item.value is Double && item.value % 1.0 == 0.0) {
                                                                    item.value.toLong().toString()
                                                                } else if (item.value is Float && item.value % 1.0f == 0.0f) {
                                                                    item.value.toLong().toString()
                                                                } else {
                                                                    item.value.toString()
                                                                }
                                                            Text(displayValue)
                                                        }
                                                    }
                                                }
                                                is QueryExpr.TextSearch -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                                    ) {
                                                        androidx.compose.foundation.layout.Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            androidx.compose.material3.Icon(
                                                                imageVector = Icons.Outlined.Search,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp),
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("\"${item.query}\"")
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    androidx.compose.material3.AssistChip(
                                                        onClick = { showAdvancedSearch = true },
                                                        label = { Text(item.toString()) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            trailingIcon = trailingIcons,
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = showSortBar) {
                    val sortTrailingIcons: @Composable () -> Unit = {
                        androidx.compose.foundation.layout.Row {
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(
                                            if (sortModeRawText) "Switch to Visual Sort" else "Switch to Raw Query",
                                        )
                                    }
                                },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { sortModeRawText = !sortModeRawText }) {
                                    val icon =
                                        if (sortModeRawText) {
                                            Icons.Outlined.ViewAgenda
                                        } else {
                                            Icons.Outlined.Code
                                        }
                                    androidx.compose.material3.Icon(
                                        imageVector = icon,
                                        contentDescription = "Toggle Sort Mode",
                                    )
                                }
                            }

                            if (sortQuery.isNotEmpty()) {
                                TooltipBox(
                                    positionProvider =
                                        TooltipDefaults.rememberTooltipPositionProvider(
                                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                        ),
                                    tooltip = { PlainTooltip { Text("Clear sort") } },
                                    state = rememberTooltipState(),
                                ) {
                                    IconButton(onClick = { viewModel.setSortQuery("") }) {
                                        androidx.compose.material3.Icon(
                                            imageVector = Icons.Outlined.Clear,
                                            contentDescription = "Clear sort",
                                        )
                                    }
                                }
                            }
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = { PlainTooltip { Text("Sort Builder") } },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { showAdvancedSort = true }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Sort Builder",
                                    )
                                }
                            }
                        }
                    }

                    if (sortModeRawText) {
                        OutlinedTextField(
                            value = sortQuery,
                            onValueChange = { viewModel.setSortQuery(it) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                            placeholder = { Text("Sort by field (e.g. Title ASC, Year DESC)") },
                            singleLine = true,
                            trailingIcon = sortTrailingIcons,
                        )
                    } else {
                        val sortChips =
                            remember(sortQuery) {
                                if (sortQuery.isBlank()) {
                                    emptyList()
                                } else {
                                    try {
                                        org.edranor.omnix.domain.query.SortParser(sortQuery).parse()
                                    } catch (e: Exception) {
                                        emptyList()
                                    }
                                }
                            }

                        OutlinedTextField(
                            value = "",
                            onValueChange = {},
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    bottom = Dimens.paddingMedium,
                                ).clickable { showAdvancedSort = true },
                            readOnly = true,
                            enabled = false,
                            colors =
                                androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            placeholder = {
                                if (sortChips.isEmpty()) {
                                    Text("Sort by field (e.g. Title ASC, Year DESC)")
                                } else {
                                    androidx.compose.foundation.lazy.LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        items(sortChips.size) { index ->
                                            val item = sortChips[index]
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                                            ) {
                                                androidx.compose.foundation.layout.Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(item.field, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        " ${if (item.isAscending) "ASC" else "DESC"} ",
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            trailingIcon = sortTrailingIcons,
                        )
                    }
                }

                val currentItems = items
                if (currentItems == null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                        )
                        Text(
                            text = "Opening database...",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                } else if (currentItems.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        if (searchQuery.isBlank()) {
                            Text(
                                text = if (activeCategoryId == null) "No items in the database yet." else "No items in this category yet.",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                            )
                            androidx.compose.material3.Button(
                                onClick = onImportRequested,
                                modifier = Modifier.padding(bottom = 16.dp),
                                contentPadding =
                                    androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = 24.dp,
                                        vertical = 12.dp,
                                    ),
                            ) {
                                Text("Import CSV", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            Text(
                                text = "No matching items found.",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                            androidx.compose.material3.Button(onClick = { viewModel.setSearchQuery("") }) {
                                Text("Clear Search Filters")
                            }
                        }
                    }
                } else {
                    val listState = rememberLazyListState()
                    val onNextPage = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) }
                    val onPrevPage = { if (currentPage > 0) viewModel.setPage(currentPage - 1) }

                    when (layoutMode) {
                        org.edranor.omnix.ui.components.table.LayoutMode.TABLE -> {
                            DataTableView(
                                items = currentItems,
                                visibleColumns = tableVisibleColumns,
                                columnAlignments = columnAlignments,
                                columnWeights = columnWeights,
                                columnAbbreviations = tableColumnAbbreviations,
                                listState = listState,
                                onNextPage = onNextPage,
                                variantCache = variantCache,
                                onLoadMajorVariants = viewModel::loadMajorVariants,
                                onLoadMinorVariants = viewModel::loadMinorVariants,
                                onLoadOverprintVariants = viewModel::loadOverprintVariants,
                                tableTitleFieldCount = tableTitleFieldCount,
                                tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                                tableColumnSpacing = tableColumnSpacing,
                                onImageDropped = { id, bytes -> viewModel.saveImage(id, bytes) },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                imageBackground = layoutState.tableSettings.imageBackground ?: layoutState.defaultImageBackground,
                                onDeleteReferenceItem = {
                                        id ->
                                    viewModel.deleteReferenceItem(id, onError = {
                                            msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    })
                                },
                                onViewReferenceItem = { id -> onViewItem(id, false) },
                                onAddToInventory = {
                                        id ->
                                    allocationItemId = id
                                    initialAllocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                },
                                onAddToWishlist = {
                                        id ->
                                    allocationItemId = id
                                    initialAllocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                                },
                                onAddToAlbum = {
                                        id ->
                                    addToAlbumItemId = id
                                },
                                tools = tools,
                                onExecuteTool = { tool, item -> viewModel.executeTool(tool, item) },
                            )
                        }
                        org.edranor.omnix.ui.components.table.LayoutMode.CARD -> {
                            CatalogCardView(
                                items = currentItems,
                                visibleColumns = cardVisibleColumns,
                                columnAbbreviations = cardColumnAbbreviations,
                                onNextPage = onNextPage,
                                variantCache = variantCache,
                                onLoadMajorVariants = viewModel::loadMajorVariants,
                                onLoadMinorVariants = viewModel::loadMinorVariants,
                                onLoadOverprintVariants = viewModel::loadOverprintVariants,
                                cardShowImages = cardShowImages,
                                cardTitleFieldCount = cardTitleFieldCount,
                                cardTitleFontSize = cardTitleFontSize,
                                cardTitleSpacing = cardTitleSpacing,
                                cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                                cardColumnSpacing = cardColumnSpacing,
                                cardImageSpacing = cardImageSpacing,
                                cardImageSize = cardImageSize,
                                cardMaxHeight = cardMaxHeight,
                                imageBackground = layoutState.cardSettings.imageBackground ?: layoutState.defaultImageBackground,
                                onImageDropped = { id, bytes -> viewModel.saveImage(id, bytes) },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                onDeleteReferenceItem = {
                                        id ->
                                    viewModel.deleteReferenceItem(id, onError = {
                                            msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    })
                                },
                                onViewReferenceItem = { id -> onViewItem(id, false) },
                                onAddToInventory = {
                                        id ->
                                    allocationItemId = id
                                    initialAllocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                },
                                onAddToWishlist = {
                                        id ->
                                    allocationItemId = id
                                    initialAllocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                                },
                                onAddToAlbum = {
                                        id ->
                                    addToAlbumItemId = id
                                },
                                tools = tools,
                                onExecuteTool = { tool, item -> viewModel.executeTool(tool, item) },
                                listState = listState,
                            )
                        }
                        org.edranor.omnix.ui.components.table.LayoutMode.GALLERY -> {
                            CatalogGalleryView<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel>(
                                items = currentItems,
                                captionFieldId = layoutState.gallerySettings.captionFieldId,
                                captionFieldId2 = layoutState.gallerySettings.captionFieldId2,
                                allColumns = layoutState.allColumns,
                                onNextPage = onNextPage,
                                itemSize = layoutState.gallerySettings.itemSize,
                                forceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                                showImages = layoutState.gallerySettings.showImages,
                                imageBackground = layoutState.gallerySettings.imageBackground ?: layoutState.defaultImageBackground,
                                onImageDropped = { id, bytes -> viewModel.saveImage(id, bytes) },
                                onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                onViewReferenceItem = { id -> onViewItem(id, false) },
                                tools = tools,
                                onExecuteTool = { tool, item -> viewModel.executeTool(tool, item) },
                            )
                        }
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
                            val activeCat by viewModel.activeCategoryId.collectAsState(initial = null)
                            androidx.compose.runtime.LaunchedEffect(activeCat, showSchemaEditor) {
                                if (showSchemaEditor) {
                                    suggestedFields = viewModel.getOrphanKeys()
                                }
                            }
                            SchemaEditorView(
                                schema = viewModel.getCategorySchema(),
                                suggestedFields = suggestedFields,
                                onUpdateSchema = { newSchema ->
                                    viewModel.updateCategorySchema(newSchema)
                                    layoutViewModel.reloadLayout()
                                },
                                showCatalogsAsTab = true,
                                onUpdateShowCatalogsAsTab = null,
                                showTagsAsTab = true,
                                onUpdateShowTagsAsTab = null,
                                onToggleSide = { panelOnLeft = !panelOnLeft },
                                onClose = { showSchemaEditor = false },
                                onSaveAsBlueprint = { schema, onSuccess ->
                                    viewModel.saveCategorySchemaAsBlueprint(schema, onSuccess)
                                },
                                onReapplySchema = {
                                    viewModel.triggerReapplySchema()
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
                                    galleryForceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                                    galleryShowImages = layoutState.gallerySettings.showImages,
                                    isDiscoveringFields = isDiscoveringFields,
                                    tableImageBackground = layoutState.tableSettings.imageBackground,
                                    cardImageBackground = layoutState.cardSettings.imageBackground,
                                    galleryImageBackground = layoutState.gallerySettings.imageBackground,
                                    cardShowImages = cardShowImages,
                                    panelOnLeft = panelOnLeft,
                                ),
                            events =
                                ColumnSettingsEvents(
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
                                    onResetToBlueprint = layoutViewModel::resetTableToBlueprint,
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
                AddToAlbumDialog(
                    referenceItemId = currentAddToAlbumItemId,
                    onDismiss = { addToAlbumItemId = null },
                    onSuccess = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Item added to album page")
                        }
                    },
                )
            }
        }
    }
}
