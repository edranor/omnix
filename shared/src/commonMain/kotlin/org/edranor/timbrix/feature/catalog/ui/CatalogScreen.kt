package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel
import org.edranor.timbrix.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import timbrix_kmp.shared.generated.resources.*

/**
 * The main screen composable for the catalog feature.
 *
 * It provides the overall scaffolding including a top app bar, search bar,
 * and toggles between a table or card view for displaying catalog items.
 *
 * @param onOpenDrawer Callback invoked when the navigation drawer icon is clicked.
 * @param viewModel The view model managing catalog data and state.
 * @param layoutViewModel The view model managing UI layout preferences.
 */
@Suppress("ktlint:standard:function-naming", "FunctionName")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onOpenDrawer: () -> Unit,
    onViewItem: (String) -> Unit,
    viewModel: CatalogViewModel = koinViewModel(),
    layoutViewModel: CatalogLayoutViewModel = koinViewModel(),
) {
    val isTableView by layoutViewModel.isTableView.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val items by viewModel.items.collectAsState(initial = emptyList())
    val totalItems by viewModel.totalItems.collectAsState(initial = 0L)
    val tableVisibleColumns by layoutViewModel.tableVisibleColumns.collectAsState()
    val cardVisibleColumns by layoutViewModel.cardVisibleColumns.collectAsState()
    val allColumns by layoutViewModel.allColumns.collectAsState()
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
    val tableTitleFieldCount by layoutViewModel.tableTitleFieldCount.collectAsState()
    val tableRepeatedTitleColumnIds by layoutViewModel.tableRepeatedTitleColumnIds.collectAsState()
    val showUnmappedFields by layoutViewModel.showUnmappedFields.collectAsState()
    val cardShowImages by layoutViewModel.cardShowImages.collectAsState()
    val variantCache by viewModel.variantCache.collectAsState()

    val categories by viewModel.categories.collectAsState()
    val activeCategoryId by viewModel.activeCategoryId.collectAsState()

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
    }

    var showSettingsPanel by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var showCategoryDropdown by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val pageSize = viewModel.pageSize
    val totalPages = if (totalItems == 0L) 1 else ((totalItems + pageSize - 1) / pageSize).toInt()

    val currentVisibleColumns = if (isTableView) tableVisibleColumns else cardVisibleColumns
    val currentAbbreviations = if (isTableView) tableColumnAbbreviations else cardColumnAbbreviations

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    val activeCat = categories.find { it.id == activeCategoryId }
                    val titleText = activeCat?.name ?: "Catalog"

                    Box {
                        TextButton(onClick = { showCategoryDropdown = true }) {
                            Text(
                                titleText,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(stringResource(Res.string.str), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }

                        DropdownMenu(
                            expanded = showCategoryDropdown,
                            onDismissRequest = { showCategoryDropdown = false },
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        viewModel.setActiveCategory(cat.id)
                                        showCategoryDropdown = false
                                    },
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Text(stringResource(Res.string.str_1), style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showSettingsPanel = true },
                        enabled = activeCategoryId != null,
                    ) {
                        Text(
                            stringResource(Res.string.layout),
                            color =
                                if (activeCategoryId != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(
                                        alpha = 0.38f,
                                    )
                                },
                        )
                    }
                    TextButton(
                        onClick = {
                            layoutViewModel.setTableView(!isTableView)
                            showSettingsPanel = false
                        },
                        enabled = activeCategoryId != null,
                    ) {
                        Text(
                            if (isTableView) "Switch to Cards" else "Switch to Table",
                            color =
                                if (activeCategoryId != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(
                                        alpha = 0.38f,
                                    )
                                },
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                    placeholder = { Text(stringResource(Res.string.search_by_title_or_year)) },
                    singleLine = true,
                )

                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val message =
                            if (searchQuery.isBlank()) {
                                "No items in the database yet.\nUse the Importer to add some!"
                            } else {
                                "No matching items found."
                            }
                        Text(
                            text = message,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    val onNextPage = { if (currentPage < totalPages - 1) viewModel.setPage(currentPage + 1) }
                    val onPrevPage = { if (currentPage > 0) viewModel.setPage(currentPage - 1) }

                    if (isTableView) {
                        CatalogTableView(
                            items = items,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            visibleColumns = tableVisibleColumns,
                            columnAlignments = columnAlignments,
                            columnWeights = columnWeights,
                            columnAbbreviations = tableColumnAbbreviations,
                            listState = listState,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
                            variantCache = variantCache,
                            onLoadMajorVariants = viewModel::loadMajorVariants,
                            onLoadMinorVariants = viewModel::loadMinorVariants,
                            onLoadOverprintVariants = viewModel::loadOverprintVariants,
                            tableTitleFieldCount = tableTitleFieldCount,
                            tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                            onImageDropped = { id, bytes -> viewModel.saveImage(id, bytes) },
                            onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                            onDeleteReferenceItem = { id -> viewModel.deleteReferenceItem(id) },
                            onViewReferenceItem = { id -> onViewItem(id) },
                        )
                    } else {
                        CatalogCardView(
                            items = items,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            visibleColumns = cardVisibleColumns,
                            columnAbbreviations = cardColumnAbbreviations,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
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
                            onImageDropped = { id, bytes -> viewModel.saveImage(id, bytes) },
                            onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                            onDeleteReferenceItem = { id -> viewModel.deleteReferenceItem(id) },
                            onViewReferenceItem = { id -> onViewItem(id) },
                            listState = listState,
                        )
                    }
                }
            } // end Column

            if (showSettingsPanel) {
                val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                Box(modifier = Modifier.align(panelAlignment)) {
                    ColumnSettingsPanel(
                        state =
                            ColumnSettingsState(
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
                                showUnmappedFields = showUnmappedFields,
                                cardShowImages = cardShowImages,
                            ),
                        events =
                            ColumnSettingsEvents(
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
                                onToggleUnmappedFields = layoutViewModel::setShowUnmappedFields,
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
        } // end Box
    }
}
