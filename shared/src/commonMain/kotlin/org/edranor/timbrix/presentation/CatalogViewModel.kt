package org.edranor.timbrix.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.edranor.timbrix.shared.domain.CollectiblesRepository

class CatalogViewModel(private val repository: CollectiblesRepository?) : ViewModel() {
    private val _isTableView = MutableStateFlow(true)
    val isTableView: StateFlow<Boolean> = _isTableView.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    val pageSize = 100L

    @OptIn(ExperimentalCoroutinesApi::class)
    val items =
        combine(_searchQuery, _currentPage) { query, page ->
            Pair(query, page)
        }.flatMapLatest { (query, page) ->
            val offset = page * pageSize
            if (query.isBlank()) {
                repository?.getCatalogItemsPaged(pageSize, offset) ?: flowOf(emptyList())
            } else {
                repository?.searchCatalogItemsPaged(query, pageSize, offset) ?: flowOf(emptyList())
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalItems =
        _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) {
                repository?.getCatalogItemsCount() ?: flowOf(0L)
            } else {
                repository?.searchCatalogItemsCount(query) ?: flowOf(0L)
            }
        }

    fun setTableView(isTableView: Boolean) {
        _isTableView.value = isTableView
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentPage.value = 0
    }

    fun setPage(page: Int) {
        _currentPage.value = page
    }
}
