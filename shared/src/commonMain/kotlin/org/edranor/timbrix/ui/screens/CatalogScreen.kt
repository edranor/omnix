package org.edranor.timbrix.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import org.edranor.timbrix.presentation.CatalogViewModel
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CatalogCardView
import org.edranor.timbrix.ui.components.CatalogTableView

/**
 * The main screen for displaying the catalog of collectibles.
 *
 * It supports switching between a table view and a card view, searching,
 * and pagination. It connects to the [CatalogViewModel] to manage its state.
 *
 * @param repository The repository for accessing collectibles data.
 * @param onOpenDrawer Callback invoked to open the navigation drawer.
 * @param viewModel The ViewModel providing state for this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogScreen(
    database: TimbrixDatabase?,
    onOpenDrawer: () -> Unit,
    viewModel: CatalogViewModel =
        viewModel {
            CatalogViewModel(
                repository = database?.let { org.edranor.timbrix.shared.domain.CatalogItemsRepository(it) },
                database = database,
            )
        },
) {
    val isTableView by viewModel.isTableView.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val items by viewModel.items.collectAsState(initial = emptyList())
    val totalItems by viewModel.totalItems.collectAsState(initial = 0L)
    val tableVisibleColumns by viewModel.tableVisibleColumns.collectAsState()
    val cardVisibleColumns by viewModel.cardVisibleColumns.collectAsState()
    val allColumns by viewModel.allColumns.collectAsState()
    val columnAlignments by viewModel.columnAlignments.collectAsState()
    val columnWeights by viewModel.columnWeights.collectAsState()
    val cardColumnSpacing by viewModel.cardColumnSpacing.collectAsState()
    val cardMaxHeight by viewModel.cardMaxHeight.collectAsState()
    val cardTitleFieldCount by viewModel.cardTitleFieldCount.collectAsState()
    val cardRepeatedTitleColumnIds by viewModel.cardRepeatedTitleColumnIds.collectAsState()

    val categories by viewModel.categories.collectAsState()
    val activeCategoryId by viewModel.activeCategoryId.collectAsState()

    var showSettingsPanel by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var showCategoryDropdown by remember { mutableStateOf(false) }

    val pageSize = viewModel.pageSize
    val totalPages = if (totalItems == 0L) 1 else ((totalItems + pageSize - 1) / pageSize).toInt()

    val currentVisibleColumns = if (isTableView) tableVisibleColumns else cardVisibleColumns

    Scaffold(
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
                            Text(" ▼", color = MaterialTheme.colorScheme.onPrimaryContainer)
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
                        Text("☰", style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    TextButton(onClick = { showSettingsPanel = true }) {
                        Text("Layout", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    TextButton(onClick = {
                        viewModel.setTableView(!isTableView)
                        showSettingsPanel = false
                    }) {
                        Text(
                            if (isTableView) "Switch to Cards" else "Switch to Table",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    placeholder = { Text("Search by title or year...") },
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
                            listState = listState,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
                            onFetchMajorVariants = viewModel::getMajorVariants,
                            onFetchMinorVariants = viewModel::getMinorVariants,
                            onFetchOverprintVariants = viewModel::getOverprintVariants,
                        )
                    } else {
                        CatalogCardView(
                            items = items,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            visibleColumns = cardVisibleColumns,
                            onNextPage = onNextPage,
                            onPrevPage = onPrevPage,
                            onFetchMajorVariants = viewModel::getMajorVariants,
                            onFetchMinorVariants = viewModel::getMinorVariants,
                            onFetchOverprintVariants = viewModel::getOverprintVariants,
                            cardColumnSpacing = cardColumnSpacing,
                            cardMaxHeight = cardMaxHeight,
                            cardTitleFieldCount = cardTitleFieldCount,
                            cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                            listState = listState,
                        )
                    }
                }
            } // end Column

            if (showSettingsPanel) {
                val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                Box(modifier = Modifier.align(panelAlignment)) {
                    org.edranor.timbrix.ui.components.ColumnSettingsPanel(
                        state =
                            org.edranor.timbrix.ui.components.ColumnSettingsState(
                                visibleColumns = currentVisibleColumns,
                                availableColumns = allColumns,
                                columnAlignments = columnAlignments,
                                columnWeights = columnWeights,
                                showAdvancedSettings = isTableView,
                                cardColumnSpacing = cardColumnSpacing,
                                cardMaxHeight = cardMaxHeight,
                                cardTitleFieldCount = cardTitleFieldCount,
                                cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                            ),
                        events =
                            org.edranor.timbrix.ui.components.ColumnSettingsEvents(
                                onToggle = viewModel::toggleColumn,
                                onAlignmentToggle = viewModel::toggleColumnAlignment,
                                onWeightChange = viewModel::setColumnWeight,
                                onReorder = viewModel::reorderColumn,
                                onToggleSide = { panelOnLeft = !panelOnLeft },
                                onClose = { showSettingsPanel = false },
                                onCardColumnSpacingChange = viewModel::setCardColumnSpacing,
                                onCardMaxHeightChange = viewModel::setCardMaxHeight,
                                onCardTitleFieldCountChange = viewModel::setCardTitleFieldCount,
                                onToggleRepeatTitleColumn = viewModel::toggleCardRepeatedTitleColumn,
                            ),
                    )
                }
            }
        } // end Box
    }
}
