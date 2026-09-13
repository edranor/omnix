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

package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * UI state for the inventory item list screen.
 *
 * @property searchQuery Full-text and column-based search query string.
 * @property currentPage Active pagination page offset (0-indexed).
 * @property categories All available category definitions.
 * @property activeCategoryId ID of the currently active category filter.
 * @property sortQuery Order-by clause for sorting results.
 * @property refreshTrigger Monotonically increasing counter to trigger query re-executions.
 * @property dynamicDetails Discovered dynamic schema attribute keys across items in the active category.
 */
data class InventoryListViewState(
    val searchQuery: String = "",
    val currentPage: Int = 0,
    val categories: List<CategoryModel> = emptyList(),
    val activeCategoryId: String? = null,
    val sortQuery: String = "",
    val refreshTrigger: Int = 0,
    val dynamicDetails: List<String> = emptyList(),
)

/**
 * ViewModel managing the inventory list display, filtering, pagination, dataset saving, and exporting.
 *
 * @param repository Repository for querying physical inventory items.
 * @param categoriesRepository Repository for category management.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param exporter Exporter for generating CSV, HTML, and Markdown reports.
 */
class InventoryListViewModel(
    private val repository: InventoryRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
    private val exporter: org.edranor.omnix.exporter.InventoryExporter? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(InventoryListViewState())

    /**
     * Observable state flow representing current inventory list UI state.
     */
    val state: StateFlow<InventoryListViewState> = _state.asStateFlow()

    private val pageSize = 50L

    /**
     * Flow of saved datasets for the currently active category.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>> =
        _state.map { it.activeCategoryId }.filterNotNull().distinctUntilChanged().flatMapLatest { categoryId ->
            referenceItemsRepository?.getSavedDatasets(categoryId, listOf("CATALOG", "INVENTORY")) ?: flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                _state.value = _state.value.copy(categories = cats)
                if (_state.value.activeCategoryId == null && cats.isNotEmpty()) {
                    processIntent(
                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetActiveCategory(cats.first().id),
                    )
                }
            }
        }
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.referenceItemEvents.collect {
                _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
            }
        }
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged().collect { categoryId ->
                val keys = if (categoryId != null) referenceItemsRepository?.getDistinctDetailKeys(categoryId) ?: emptyList() else emptyList()
                processIntent(org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.DynamicDetailsDiscovered(keys))
            }
        }
    }

    /**
     * Saves a query dataset under the current active category.
     *
     * @param name The display name of the dataset.
     * @param query The search filter query string.
     * @param sortQuery Optional sort clause.
     */
    fun saveDataset(
        name: String,
        query: String,
        sortQuery: String?,
    ) {
        val categoryId = _state.value.activeCategoryId ?: return
        viewModelScope.launch {
            referenceItemsRepository?.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    /**
     * Deletes a saved dataset by its identifier.
     *
     * @param id Identifier of the dataset to delete.
     */
    fun deleteDataset(id: String) {
        viewModelScope.launch {
            referenceItemsRepository?.deleteDataset(id)
        }
    }

    /**
     * Updates an existing dataset's query and sort parameters.
     *
     * @param id Identifier of the dataset to update.
     * @param query Updated query filter string.
     * @param sortQuery Optional updated sort clause.
     */
    fun updateDataset(
        id: String,
        query: String,
        sortQuery: String?,
    ) {
        viewModelScope.launch {
            referenceItemsRepository?.updateDataset(id, query, sortQuery)
        }
    }

    /**
     * Renames an existing dataset.
     *
     * @param id Identifier of the dataset.
     * @param newName New display name for the dataset.
     */
    fun renameDataset(
        id: String,
        newName: String,
    ) {
        viewModelScope.launch {
            referenceItemsRepository?.renameDataset(id, newName)
        }
    }

    /**
     * Observable state flow representing the total number of inventory items matching current filters.
     */
    val totalItems: StateFlow<Long> =
        _state.map { Pair(it.searchQuery, it.activeCategoryId) to it.refreshTrigger }
            .distinctUntilChanged()
            .map { it.first }
            .flatMapLatest { (query, categoryId) ->
                flow {
                    val count = getMatchCount(query, categoryId)
                    emit(count)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    /**
     * Flow emitting the paginated list of inventory items matching the current query, category, and sort parameters.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: kotlinx.coroutines.flow.Flow<List<InventoryItemDetailsModel>> =
        _state.map {
            org.edranor.omnix.domain.query.SortQueryState(it.searchQuery, 0, it.activeCategoryId, it.sortQuery) to it.refreshTrigger
        }.distinctUntilChanged().map { it.first }.flatMapLatest { queryState ->
            _state.value = _state.value.copy(currentPage = 0)
            _state.map { it.currentPage }.distinctUntilChanged().map { page ->
                val offset = page * pageSize

                val newItems =
                    if (queryState.query.isBlank()) {
                        repository?.searchInventoryItemsPaged(queryState.query, pageSize, offset, queryState.categoryId)
                            ?: emptyList<InventoryItemDetailsModel>()
                    } else {
                        try {
                            repository?.searchInventoryItemsPaged(queryState.query, pageSize, offset, queryState.categoryId)
                                ?: emptyList<InventoryItemDetailsModel>()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            emptyList<InventoryItemDetailsModel>()
                        }
                    }
                Pair(page, newItems)
            }.scan(emptyList<InventoryItemDetailsModel>()) { acc, (page, newItems) ->
                if (page == 0) newItems else acc + newItems
            }
        }

    private suspend fun getMatchCount(
        query: String,
        categoryId: String?,
    ): Long {
        val repo = repository ?: return 0L
        if (query.isBlank()) {
            return repo.searchInventoryItemsCount(query, categoryId)
        }
        return try {
            repo.searchInventoryItemsCount(query, categoryId)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * User intents supported by [InventoryListViewModel].
     */
    sealed interface Intent {
        /** Sets the search filter query string. */
        data class SetSearchQuery(val query: String) : Intent

        /** Sets the active page offset. */
        data class SetPage(val page: Int) : Intent

        /** Sets the active category filter. */
        data class SetActiveCategory(val categoryId: String?) : Intent

        /** Sets the sort ordering clause. */
        data class SetSortQuery(val query: String) : Intent

        /** Triggers a manual refresh of inventory items. */
        data object Refresh : Intent

        /** Saves a new dataset query filter under the active category. */
        data class SaveDataset(val name: String, val query: String, val sortQuery: String?) : Intent

        /** Deletes a saved dataset by its identifier. */
        data class DeleteDataset(val id: String) : Intent

        /** Updates an existing saved dataset's query filter. */
        data class UpdateDataset(val id: String, val query: String, val sortQuery: String?) : Intent

        /** Renames an existing dataset. */
        data class RenameDataset(val id: String, val newName: String) : Intent

        /** Updates discovered dynamic detail keys for the current category. */
        data class DynamicDetailsDiscovered(val keys: List<String>) : Intent
    }

    /**
     * Internal actions for state reductions within [InventoryListViewModel].
     */
    sealed interface Action {
        /** Updates search query in state. */
        data class SearchQueryUpdated(val query: String) : Action

        /** Updates page offset in state. */
        data class PageUpdated(val page: Int) : Action

        /** Updates active category ID in state. */
        data class ActiveCategoryUpdated(val categoryId: String?) : Action

        /** Updates sort query in state. */
        data class SortQueryUpdated(val query: String) : Action

        /** Increments refresh trigger counter in state. */
        data object Refreshed : Action

        /** Updates dynamic detail keys in state. */
        data class DynamicDetailsDiscovered(val keys: List<String>) : Action
    }

    /**
     * Processes an [InventoryListViewModel.Intent] to mutate view state or execute inventory actions.
     *
     * @param intent The intent to process.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.SetSearchQuery -> _state.value = reduce(_state.value, Action.SearchQueryUpdated(intent.query))
            is Intent.SetPage -> _state.value = reduce(_state.value, Action.PageUpdated(intent.page))
            is Intent.SetActiveCategory -> _state.value = reduce(_state.value, Action.ActiveCategoryUpdated(intent.categoryId))
            is Intent.SetSortQuery -> _state.value = reduce(_state.value, Action.SortQueryUpdated(intent.query))
            is Intent.Refresh -> _state.value = reduce(_state.value, Action.Refreshed)
            is Intent.SaveDataset -> saveDataset(intent.name, intent.query, intent.sortQuery)
            is Intent.DeleteDataset -> deleteDataset(intent.id)
            is Intent.UpdateDataset -> updateDataset(intent.id, intent.query, intent.sortQuery)
            is Intent.RenameDataset -> renameDataset(intent.id, intent.newName)
            is Intent.DynamicDetailsDiscovered -> _state.value = reduce(_state.value, Action.DynamicDetailsDiscovered(intent.keys))
        }
    }

    private fun reduce(
        state: InventoryListViewState,
        action: Action,
    ): InventoryListViewState {
        return when (action) {
            is Action.SearchQueryUpdated -> state.copy(searchQuery = action.query, currentPage = 0)
            is Action.PageUpdated -> state.copy(currentPage = action.page)
            is Action.ActiveCategoryUpdated -> state.copy(activeCategoryId = action.categoryId, currentPage = 0)
            is Action.SortQueryUpdated -> state.copy(sortQuery = action.query, currentPage = 0)
            is Action.Refreshed -> state.copy(refreshTrigger = state.refreshTrigger + 1)
            is Action.DynamicDetailsDiscovered -> state.copy(dynamicDetails = action.keys)
        }
    }

    /**
     * Loads the raw byte array of an image from the repository by its ID.
     *
     * @param id Identifier of the image record.
     * @return Byte array containing image data, or null if not found.
     */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository?.getImageBlob(id)
    }

    private suspend fun getAllItemsForExport(): List<InventoryItemDetailsModel> {
        val catId = _state.value.activeCategoryId ?: return emptyList()
        val query = _state.value.searchQuery
        val limit = Long.MAX_VALUE

        return if (query.isBlank()) {
            repository?.searchInventoryItemsPaged(query, limit, 0, catId) ?: emptyList()
        } else {
            try {
                repository?.searchInventoryItemsPaged(query, limit, 0, catId) ?: emptyList()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * Exports all matching inventory items to CSV format.
     *
     * @param columns List of columns to export.
     * @return CSV formatted string, or null if no items exist.
     */
    suspend fun exportCsv(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToCsv(allItems, columns)
    }

    /**
     * Exports all matching inventory items to HTML table format.
     *
     * @param columns List of columns to export.
     * @return HTML formatted string, or null if no items exist.
     */
    suspend fun exportHtml(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToHtml(allItems, columns)
    }

    /**
     * Exports all matching inventory items to Markdown table format.
     *
     * @param columns List of columns to export.
     * @return Markdown formatted string, or null if no items exist.
     */
    suspend fun exportMarkdown(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToMarkdown(allItems, columns)
    }

    /**
     * Retrieves autocomplete suggestions for a given field and prefix query.
     *
     * @param field Name of the field to suggest values for.
     * @param query Search prefix text.
     * @return List of matching string values.
     */
    suspend fun getFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val catId = _state.value.activeCategoryId
        return referenceItemsRepository?.getFieldSuggestions(field, query, catId) ?: emptyList()
    }
}
