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
                    setActiveCategory(cats.first().id)
                }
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
                val sortAst = org.edranor.omnix.domain.query.SortParser(queryState.sortQuery).parse()

                val newItems =
                    if (queryState.query.isBlank()) {
                        repository?.searchByAstPaged(null, pageSize, offset, queryState.categoryId, sortAst)
                            ?: emptyList<InventoryItemDetailsModel>()
                    } else {
                        try {
                            val ast =
                                org.edranor.omnix.domain.query.QueryParser(queryState.query)
                                    .parse()
                                    ?: throw IllegalArgumentException("Empty parse result")
                            repository?.searchByAstPaged(ast, pageSize, offset, queryState.categoryId, sortAst)
                                ?: emptyList<InventoryItemDetailsModel>()
                        } catch (e: Exception) {
                            println("Search parse error: ${e.message}")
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
            return repo.searchByAstCount(null, categoryId)
        }
        return try {
            val ast =
                org.edranor.omnix.domain.query.QueryParser(query).parse()
                    ?: throw IllegalArgumentException("Empty parse result")
            repo.searchByAstCount(ast, categoryId)
        } catch (e: Exception) {
            0L
        }
    }

    fun setSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query, currentPage = 0)
    }

    fun setPage(page: Int) {
        _state.value = _state.value.copy(currentPage = page)
    }

    fun setActiveCategory(categoryId: String?) {
        _state.value = _state.value.copy(activeCategoryId = categoryId, currentPage = 0)
    }

    fun setSortQuery(query: String) {
        _state.value = _state.value.copy(sortQuery = query, currentPage = 0)
    }

    fun refresh() {
        _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository?.getImageBlob(id)
    }

    private suspend fun getAllItemsForExport(): List<InventoryItemDetailsModel> {
        val catId = _state.value.activeCategoryId ?: return emptyList()
        val query = _state.value.searchQuery
        val sortQueryStr = _state.value.sortQuery
        val limit = Long.MAX_VALUE
        val sortAst = org.edranor.omnix.domain.query.SortParser(sortQueryStr).parse()

        return if (query.isBlank()) {
            repository?.searchByAstPaged(null, limit, 0, catId, sortAst) ?: emptyList()
        } else {
            try {
                val ast =
                    org.edranor.omnix.domain.query.QueryParser(query).parse()
                        ?: throw IllegalArgumentException("Empty parse result")
                repository?.searchByAstPaged(ast, limit, 0, catId, sortAst) ?: emptyList()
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
}
