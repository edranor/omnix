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
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

data class InventoryListViewState(
    val searchQuery: String = "",
    val currentPage: Int = 0,
    val categories: List<CategoryModel> = emptyList(),
    val activeCategoryId: String? = null,
    val sortQuery: String = "",
    val refreshTrigger: Int = 0,
    val dynamicDetails: List<String> = emptyList(),
)

class InventoryListViewModel(
    private val repository: InventoryRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository? = null,
    private val exporter: org.edranor.omnix.exporter.InventoryExporter? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(InventoryListViewState())
    val state: StateFlow<InventoryListViewState> = _state.asStateFlow()

    private val pageSize = 50L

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

    fun deleteDataset(id: String) {
        viewModelScope.launch {
            referenceItemsRepository?.deleteDataset(id)
        }
    }

    fun updateDataset(
        id: String,
        query: String,
        sortQuery: String?,
    ) {
        viewModelScope.launch {
            referenceItemsRepository?.updateDataset(id, query, sortQuery)
        }
    }

    fun renameDataset(
        id: String,
        newName: String,
    ) {
        viewModelScope.launch {
            referenceItemsRepository?.renameDataset(id, newName)
        }
    }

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

    sealed interface Intent {
        data class SetSearchQuery(val query: String) : Intent

        data class SetPage(val page: Int) : Intent

        data class SetActiveCategory(val categoryId: String?) : Intent

        data class SetSortQuery(val query: String) : Intent

        data object Refresh : Intent

        data class SaveDataset(val name: String, val query: String, val sortQuery: String?) : Intent

        data class DeleteDataset(val id: String) : Intent

        data class UpdateDataset(val id: String, val query: String, val sortQuery: String?) : Intent

        data class RenameDataset(val id: String, val newName: String) : Intent

        data class DynamicDetailsDiscovered(val keys: List<String>) : Intent
    }

    sealed interface Action {
        data class SearchQueryUpdated(val query: String) : Action

        data class PageUpdated(val page: Int) : Action

        data class ActiveCategoryUpdated(val categoryId: String?) : Action

        data class SortQueryUpdated(val query: String) : Action

        data object Refreshed : Action

        data class DynamicDetailsDiscovered(val keys: List<String>) : Action
    }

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

    suspend fun exportCsv(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToCsv(allItems, columns)
    }

    suspend fun exportHtml(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToHtml(allItems, columns)
    }

    suspend fun exportMarkdown(columns: List<org.edranor.omnix.ui.components.table.TableColumn>): String? {
        val allItems = getAllItemsForExport()
        if (allItems.isEmpty()) return null
        return exporter?.exportToMarkdown(allItems, columns)
    }

    suspend fun getFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val catId = _state.value.activeCategoryId
        return referenceItemsRepository?.getFieldSuggestions(field, query, catId) ?: emptyList()
    }
}
