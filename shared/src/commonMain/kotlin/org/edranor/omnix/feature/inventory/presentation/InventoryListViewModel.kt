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
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.catalog.data.*

class InventoryListViewModel(
    private val repository: InventoryRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository? = null,
    private val exporter: org.edranor.omnix.exporter.InventoryExporter? = null,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryModel>>(emptyList())
    val categories: StateFlow<List<CategoryModel>> = _categories.asStateFlow()

    private val _activeCategoryId = MutableStateFlow<String?>(null)
    val activeCategoryId: StateFlow<String?> = _activeCategoryId.asStateFlow()

    private val _sortQuery = MutableStateFlow("")
    val sortQuery: StateFlow<String> = _sortQuery.asStateFlow()

    private val pageSize = 50L
    private val refreshTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>> =
        _activeCategoryId.filterNotNull().flatMapLatest { categoryId ->
            referenceItemsRepository?.getSavedDatasets(categoryId, listOf("CATALOG", "INVENTORY")) ?: flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                _categories.value = cats
                if (_activeCategoryId.value == null && cats.isNotEmpty()) {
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
        val categoryId = _activeCategoryId.value ?: return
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
        combine(_searchQuery, _activeCategoryId, refreshTrigger) { query, categoryId, _ ->
            Pair(query, categoryId)
        }.flatMapLatest { (query, categoryId) ->
            flow {
                val count = getMatchCount(query, categoryId)
                emit(count)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val items: kotlinx.coroutines.flow.Flow<List<InventoryItemDetailsModel>> =
        combine(
            combine(_searchQuery, _activeCategoryId, _sortQuery) { query, categoryId, sortQuery ->
                org.edranor.omnix.domain.query.SortQueryState(query, 0, categoryId, sortQuery)
            },
            totalItems,
            refreshTrigger,
        ) { state, _, _ -> state }.flatMapLatest { state ->
            _currentPage.value = 0
            _currentPage.map { page ->
                val offset = page * pageSize
                val sortAst = org.edranor.omnix.domain.query.SortParser(state.sortQuery).parse()

                val newItems =
                    if (state.query.isBlank()) {
                        repository?.searchByAstPaged(null, pageSize, offset, state.categoryId, sortAst)
                            ?: emptyList<InventoryItemDetailsModel>()
                    } else {
                        try {
                            val ast =
                                org.edranor.omnix.domain.query.QueryParser(state.query)
                                    .parse()
                                    ?: throw IllegalArgumentException("Empty parse result")
                            repository?.searchByAstPaged(ast, pageSize, offset, state.categoryId, sortAst)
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
        _searchQuery.value = query
        _currentPage.value = 0
    }

    fun setPage(page: Int) {
        _currentPage.value = page
    }

    fun setActiveCategory(categoryId: String?) {
        _activeCategoryId.value = categoryId
        _currentPage.value = 0
    }

    fun setSortQuery(query: String) {
        _sortQuery.value = query
        _currentPage.value = 0
    }

    fun refresh() {
        refreshTrigger.value += 1
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository?.getImageBlob(id)
    }

    private suspend fun getAllItemsForExport(): List<InventoryItemDetailsModel> {
        val catId = activeCategoryId.value ?: return emptyList()
        val query = _searchQuery.value
        val sortQueryStr = _sortQuery.value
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
