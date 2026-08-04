package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.data.CatalogItemsRepository
import org.edranor.timbrix.feature.catalog.domain.CatalogItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel

class CatalogViewModel(
    private val repository: CatalogItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryModel>>(emptyList())
    val categories: StateFlow<List<CategoryModel>> = _categories.asStateFlow()

    private val _activeCategoryId = MutableStateFlow<String?>(null)
    val activeCategoryId: StateFlow<String?> = _activeCategoryId.asStateFlow()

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

    fun setActiveCategory(categoryId: String?) {
        if (_activeCategoryId.value != categoryId) {
            _activeCategoryId.value = categoryId
            _currentPage.value = 0
        }
    }

    val pageSize = 100L

    @OptIn(ExperimentalCoroutinesApi::class)
    val items =
        combine(_searchQuery, _currentPage, _activeCategoryId) { query, page, categoryId ->
            Triple(query, page, categoryId)
        }.flatMapLatest { (query, page, categoryId) ->
            val offset = page * pageSize
            if (query.isBlank()) {
                repository?.getCatalogItemsPaged(pageSize, offset, categoryId) ?: flowOf(emptyList())
            } else {
                repository?.searchCatalogItemsPaged(query, pageSize, offset, categoryId) ?: flowOf(emptyList())
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalItems =
        combine(_searchQuery, _activeCategoryId) { query, categoryId ->
            Pair(query, categoryId)
        }.flatMapLatest { (query, categoryId) ->
            if (query.isBlank()) {
                repository?.getCatalogItemsCount(categoryId) ?: flowOf(0L)
            } else {
                repository?.searchCatalogItemsCount(query, categoryId) ?: flowOf(0L)
            }
        }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentPage.value = 0
    }

    fun setPage(page: Int) {
        _currentPage.value = page
    }

    private val _variantCache = MutableStateFlow<Map<String, List<CatalogItemModel>>>(emptyMap())
    val variantCache: StateFlow<Map<String, List<CatalogItemModel>>> = _variantCache.asStateFlow()

    fun loadMajorVariants(colnectId: String) {
        if (_variantCache.value.containsKey("major_$colnectId")) return
        viewModelScope.launch {
            repository?.getMajorVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("major_$colnectId" to list)
            }
        }
    }

    fun loadMinorVariants(colnectId: String) {
        if (_variantCache.value.containsKey("minor_$colnectId")) return
        viewModelScope.launch {
            repository?.getMinorVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("minor_$colnectId" to list)
            }
        }
    }

    fun loadOverprintVariants(colnectId: String) {
        if (_variantCache.value.containsKey("overprint_$colnectId")) return
        viewModelScope.launch {
            repository?.getOverprintVariants(colnectId)?.collect { list ->
                _variantCache.value = _variantCache.value + ("overprint_$colnectId" to list)
            }
        }
    }
}
