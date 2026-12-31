package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.catalog.ui.SaveDatasetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.*
import org.edranor.omnix.ui.components.removeCascadingFilters

/**
 * Orchestrates dialog presentation and state management for the catalog screen.
 */
@Composable
fun CatalogDialogOrchestrator(
    viewModel: CatalogViewModel,
    datasetsViewModel: org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    showAdvancedSearch: Boolean,
    onShowAdvancedSearchChange: (Boolean) -> Unit,
    showAdvancedSort: Boolean,
    onShowAdvancedSortChange: (Boolean) -> Unit,
    showSaveDatasetDialog: Boolean,
    onShowSaveDatasetDialogChange: (Boolean) -> Unit,
    showManageDatasetsDialog: Boolean,
    onShowManageDatasetsDialogChange: (Boolean) -> Unit,
    showBulkDeleteDialog: Boolean,
    onShowBulkDeleteDialogChange: (Boolean) -> Unit,
    showBulkAddToInventoryDialog: Boolean = false,
    onShowBulkAddToInventoryDialogChange: (Boolean) -> Unit = {},
    showBulkAddToWishlistDialog: Boolean = false,
    onShowBulkAddToWishlistDialogChange: (Boolean) -> Unit = {},
    showAddCatalogItemDialog: Boolean = false,
    onShowAddCatalogItemDialogChange: (Boolean) -> Unit = {},
    editVisibleFields: List<org.edranor.omnix.ui.components.table.LayoutNode> = emptyList(),
    onShowSearchBarChange: (Boolean) -> Unit,
    onShowSortBarChange: (Boolean) -> Unit,
    dynamicDetails: List<String>,
) {
    val state by viewModel.state.collectAsState()
    val searchQuery = state.searchQuery
    val sortQuery = state.sortQuery
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()
    val totalCount = state.totalItems

    if (showAdvancedSearch) {
        val nonCascadingQuery = removeCascadingFilters(searchQuery)
        AdvancedSearchDialog(
            initialQuery = nonCascadingQuery,
            onDismissRequest = { onShowAdvancedSearchChange(false) },
            onApplyQuery = { queryStr ->
                viewModel.setSearchQuery(queryStr)
                onShowSearchBarChange(true)
            },
            fetchSuggestions = { field, query -> viewModel.getFieldSuggestions(field, query) },
            fetchMatchCount = { query ->
                viewModel.getMatchCount(query)
            },
            dynamicDetailFields = dynamicDetails,
            showInventoryFields = true,
            savedFilters = savedDatasets,
        )
    }

    if (showAdvancedSort) {
        AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { onShowAdvancedSortChange(false) },
            onApplySort = { queryStr ->
                viewModel.setSortQuery(queryStr)
                onShowSortBarChange(true)
            },
            dynamicDetailFields = dynamicDetails,
        )
    }

    if (showSaveDatasetDialog) {
        SaveDatasetDialog(
            existingDatasets = savedDatasets,
            hasActiveSort = sortQuery.isNotBlank(),
            onDismiss = { onShowSaveDatasetDialogChange(false) },
            onSaveNew = { name, includeSort ->
                val filterQuery = removeCascadingFilters(searchQuery)
                datasetsViewModel.processIntent(
                    org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.SaveDataset(
                        name,
                        filterQuery,
                        if (includeSort) sortQuery else null,
                    ),
                )
                coroutineScope.launch { snackbarHostState.showSnackbar("Filter '$name' saved successfully") }
                onShowSaveDatasetDialogChange(false)
            },
            onUpdateExisting = { datasetId, includeSort ->
                val filterQuery = removeCascadingFilters(searchQuery)
                datasetsViewModel.processIntent(
                    org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.UpdateDataset(
                        datasetId,
                        filterQuery,
                        if (includeSort) sortQuery else null,
                    ),
                )
                val name = savedDatasets.find { it.id == datasetId }?.name ?: "Filter"
                coroutineScope.launch { snackbarHostState.showSnackbar("Filter '$name' updated successfully") }
                onShowSaveDatasetDialogChange(false)
            },
            currentQuery = removeCascadingFilters(searchQuery),
            sortQuery = sortQuery.takeIf { it.isNotBlank() },
        )
    }

    var datasetToDelete by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }

    DeleteDatasetDialog(
        datasetToDelete = datasetToDelete,
        onDismissRequest = { datasetToDelete = null },
        onDeleteConfirm = { dataset ->
            datasetsViewModel.processIntent(
                org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.DeleteDataset(dataset.id),
            )
            coroutineScope.launch { snackbarHostState.showSnackbar("Dataset '\${dataset.name}' deleted") }
            datasetToDelete = null
        },
    )

    var datasetToRename by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }

    RenameDatasetDialog(
        datasetToRename = datasetToRename,
        onDismissRequest = { datasetToRename = null },
        onRenameConfirm = { dataset, newName ->
            datasetsViewModel.processIntent(
                org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.RenameDataset(dataset.id, newName),
            )
            datasetToRename = null
        },
    )

    val datasetExportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetExportLauncher { success, path ->
            if (success && path != null) {
                val fileName = path.substringAfterLast('/').substringAfterLast('\\')
                coroutineScope.launch { snackbarHostState.showSnackbar("Datasets exported to $fileName") }
            }
        }
    val datasetImportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetImportLauncher { content ->
            if (content != null) {
                coroutineScope.launch {
                    val count = datasetsViewModel.importDatasetsJson(content)
                    snackbarHostState.showSnackbar("Imported $count datasets")
                }
            }
        }

    ManageDatasetsDialog(
        showDialog = showManageDatasetsDialog,
        savedDatasets = savedDatasets,
        onDismissRequest = { onShowManageDatasetsDialogChange(false) },
        onRenameClick = { dataset -> datasetToRename = dataset },
        onDeleteClick = { dataset -> datasetToDelete = dataset },
        onExportClick = { selectedIds ->
            coroutineScope.launch {
                val json = datasetsViewModel.exportDatasetsJson(selectedIds)
                val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                val fileName =
                    if (selectedIds != null && selectedIds.size == 1) {
                        val singleDs = savedDatasets.find { it.id in selectedIds }
                        val sanitized = singleDs?.name?.replace(" ", "_")?.replace(Regex("[^a-zA-Z0-9_-]"), "") ?: "single"
                        "omnix_dataset_${sanitized}_$timestamp.json"
                    } else {
                        "omnix_datasets_$timestamp.json"
                    }
                datasetExportLauncher(json, fileName)
            }
        },
        onImportClick = {
            datasetImportLauncher()
        },
    )

    BulkDeleteDialog(
        showDialog = showBulkDeleteDialog,
        totalCount = totalCount,
        onDismissRequest = { onShowBulkDeleteDialogChange(false) },
        onDeleteConfirm = {
            viewModel.deleteAllMatchingItems(
                onSuccess = {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Deleted $totalCount items") }
                },
                onError = { error ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(error) }
                },
            )
            onShowBulkDeleteDialogChange(false)
        },
    )

    val locations by viewModel.locations.collectAsState(initial = emptyList())
    val conditions by viewModel.conditions.collectAsState(initial = emptyList())

    BulkAddToInventoryDialog(
        showDialog = showBulkAddToInventoryDialog,
        totalCount = totalCount,
        locations = locations,
        conditions = conditions,
        onDismissRequest = { onShowBulkAddToInventoryDialogChange(false) },
        onConfirm = { options ->
            viewModel.bulkAddToInventory(
                options = options,
                onSuccess = {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Added $totalCount items to inventory") }
                },
                onError = { error ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(error) }
                },
            )
            onShowBulkAddToInventoryDialogChange(false)
        },
        onCreateLocation = { name, type, parentId, onCreated ->
            viewModel.createLocation(
                name = name,
                type = type,
                parentLocationId = parentId,
                onCreated = onCreated,
                onError = { error ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(error) }
                },
            )
        },
    )

    BulkAddToWishlistDialog(
        showDialog = showBulkAddToWishlistDialog,
        totalCount = totalCount,
        onDismissRequest = { onShowBulkAddToWishlistDialogChange(false) },
        onConfirm = {
            viewModel.bulkAddToWishlist(
                onSuccess = {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Added $totalCount items to wishlist") }
                },
                onError = { error ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(error) }
                },
            )
            onShowBulkAddToWishlistDialogChange(false)
        },
    )

    if (showAddCatalogItemDialog) {
        val activeCategory = state.categories.find { it.id == state.activeCategoryId }
        if (activeCategory != null) {
            val initialCountry = state.countries.find { it.id == state.selectedCountryId }
            CreateCatalogItemDialog(
                activeCategory = activeCategory,
                initialCountry = initialCountry,
                initialSectionId = state.selectedSectionId,
                countries = state.countries,
                countryGroups = state.countryGroups,
                availableSections = state.allSections.ifEmpty { state.catalogSections },
                availableDynamicKeys = dynamicDetails,
                editVisibleFields = editVisibleFields,
                loadMetadata = { viewModel.loadCreateItemMetadata() },
                onSearchReferenceItem = { query -> viewModel.searchReferenceItemsForVariant(query) },
                onDismiss = { onShowAddCatalogItemDialogChange(false) },
                onCreate = { params ->
                    viewModel.createReferenceItem(
                        params = params,
                        onSuccess = { created ->
                            val label = created.displayTitle.ifBlank { created.title ?: "Catalog item" }
                            coroutineScope.launch { snackbarHostState.showSnackbar("Added '$label' to catalog") }
                            onShowAddCatalogItemDialogChange(false)
                        },
                        onError = { error ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(error) }
                        },
                    )
                },
            )
        } else {
            onShowAddCatalogItemDialogChange(false)
        }
    }
}
