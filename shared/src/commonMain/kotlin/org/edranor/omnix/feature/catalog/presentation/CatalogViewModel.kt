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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

/**
 * ViewModel managing the state and data loading for the catalog presentation.
 * It handles pagination, search queries, active category selection, and loading variant details.
 *
 * @property repository Repository for retrieving catalog items and variants.
 * @property categoriesRepository Repository for retrieving the list of available categories.
 */
class CatalogViewModel(
    private val repository: ReferenceItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: org.edranor.omnix.data.repository.SettingsRepository?,
    private val exporter: org.edranor.omnix.exporter.CsvExporter?,
    private val jsonExporter: org.edranor.omnix.exporter.JsonExporter? = null,
    private val toolExecutor: org.edranor.omnix.feature.catalog.domain.ToolExecutor? = null,
    private val customToolsManager: org.edranor.omnix.core.domain.tools.CustomToolsManager? = null,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager,
) : ViewModel() {
    private val _customTools = kotlinx.coroutines.flow.MutableStateFlow<List<org.edranor.omnix.core.domain.tools.CustomTool>>(emptyList())
    val customTools: kotlinx.coroutines.flow.StateFlow<List<org.edranor.omnix.core.domain.tools.CustomTool>> = _customTools.asStateFlow()

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                _customTools.value = tools
            }
        }
    }

    private val _searchQuery = MutableStateFlow("")

    /** State representing the current search query string. */
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPage = MutableStateFlow(0)

    /** State representing the current page index for pagination. */
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryModel>>(emptyList())

    /** State representing the available categories. */
    val categories: StateFlow<List<CategoryModel>> = _categories.asStateFlow()

    private val _activeCategoryId = MutableStateFlow<String?>(null)

    /** State representing the currently active category ID. */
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

    /**
     * Sets the active category and resets the pagination to the first page.
     *
     * @param categoryId The ID of the category to activate.
     */
    fun setActiveCategory(categoryId: String?) {
        if (_activeCategoryId.value != categoryId) {
            _activeCategoryId.value = categoryId
            _currentPage.value = 0
        }
    }

    val pageSize = 100L

    private val refreshTrigger = MutableStateFlow(0)

    private val _sortQuery = MutableStateFlow("")
    val sortQuery: StateFlow<String> = _sortQuery.asStateFlow()

    fun setSortQuery(query: String) {
        _sortQuery.value = query
        _currentPage.value = 0
    }

    /** Stream of the total count of catalog items matching the search query and active category. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val totalItems =
        combine(_searchQuery, _activeCategoryId) { query, categoryId ->
            Pair(query, categoryId)
        }.flatMapLatest { (query, categoryId) ->
            if (query.isBlank()) {
                repository?.getReferenceItemsCount(categoryId) ?: flowOf(0L)
            } else {
                try {
                    val ast =
                        org.edranor.omnix.domain.query.QueryParser(query).parse()
                            ?: throw IllegalArgumentException("Empty parse result")
                    kotlinx.coroutines.flow.flow {
                        emit(repository?.searchByAstCount(ast, categoryId) ?: 0L)
                    }
                } catch (e: Exception) {
                    repository?.searchReferenceItemsCount(query, categoryId) ?: flowOf(0L)
                }
            }
        }

    /** Paged stream of catalog items based on current search query, page, and active category. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: kotlinx.coroutines.flow.Flow<List<ReferenceItemModel>> =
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
                            ?: emptyList<ReferenceItemModel>()
                    } else {
                        try {
                            val ast =
                                org.edranor.omnix.domain.query.QueryParser(state.query)
                                    .parse()
                                    ?: throw IllegalArgumentException("Empty parse result")
                            repository?.searchByAstPaged(ast, pageSize, offset, state.categoryId, sortAst)
                                ?: emptyList<ReferenceItemModel>()
                        } catch (e: Exception) {
                            println("Search parse error: ${e.message}, falling back to legacy search.")
                            repository?.searchReferenceItemsPaged(state.query, pageSize, offset, state.categoryId)
                                ?.first()
                                ?: emptyList<ReferenceItemModel>()
                        }
                    }
                Pair(page, newItems)
            }.scan(emptyList<ReferenceItemModel>()) { acc, (page, newItems) ->
                if (page == 0) newItems else acc + newItems
            }
        }

    suspend fun getMatchCount(query: String): Long {
        val categoryId = _activeCategoryId.value
        val repo = repository ?: return 0L
        if (query.isBlank()) {
            return repo.getReferenceItemsCount(categoryId).firstOrNull() ?: 0L
        }
        return try {
            val ast =
                org.edranor.omnix.domain.query.QueryParser(query).parse()
                    ?: throw IllegalArgumentException("Empty parse result")
            repo.searchByAstCount(ast, categoryId)
        } catch (e: Exception) {
            repo.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
        }
    }

    /**
     * Updates the search query and resets the pagination to the first page.
     *
     * @param query The new search string.
     */

    private val _uiEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    fun executeTool(
        tool: org.edranor.omnix.core.domain.tools.CustomTool,
        item: ReferenceItemModel,
    ) {
        viewModelScope.launch {
            val response = toolExecutor?.execute(tool, item)
            if (response != null) {
                if (response.errorMessage != null) {
                    _uiEvents.emit("Error: ${response.errorMessage}")
                }
                if (response.action == "UPDATE_ITEM" && response.updates != null) {
                    val updatedItem = ToolUpdateHelper.applyUpdates(item, response.updates)

                    repository?.updateReferenceItem(
                        id = updatedItem.id,
                        title = updatedItem.title,
                        issueYear = updatedItem.issueYear,
                        issueDate = updatedItem.issueDate,
                        issueDateNum = updatedItem.issueDateNum,
                        faceValue = updatedItem.faceValue,
                        denominationId = updatedItem.denominationId,
                        detailsJson = updatedItem.details.toString(),
                        majorVariantRootSourceId = updatedItem.majorVariantRootSourceId,
                        majorVariantRootSourceRef = updatedItem.majorVariantRootSourceRef,
                        minorVariantRootSourceId = updatedItem.minorVariantRootSourceId,
                        minorVariantRootSourceRef = updatedItem.minorVariantRootSourceRef,
                        overprintRootSourceId = updatedItem.overprintRootSourceId,
                        overprintRootSourceRef = updatedItem.overprintRootSourceRef,
                        catalogs = updatedItem.allCatalogs,
                    )

                    val newImageBase64 = response.updates["new_image_base64"]
                    val isStamp =
                        updatedItem.categoryId?.contains("stamp", ignoreCase = true) == true ||
                            updatedItem.categoryCode?.contains("stamp", ignoreCase = true) == true ||
                            updatedItem.categoryName?.contains("stamp", ignoreCase = true) == true
                    val isAltImage = isStamp && response.updates["new_image_is_alt_image"] == "1"
                    newImageBase64?.let { base64String ->
                        try {
                            @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
                            val imageBytes = kotlin.io.encoding.Base64.decode(base64String)
                            repository?.insertImage(
                                itemId = updatedItem.id,
                                imageData = imageBytes,
                                isPrimary = false,
                                isAltImage = if (isAltImage) 1L else 0L,
                                sortOrder = 0,
                            )
                        } catch (e: Exception) {
                            _uiEvents.emit("Failed to process returned image: ${e.message}")
                        }
                    }
                }

                if (response.displayMessage != null) {
                    _uiEvents.emit(response.displayMessage)
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentPage.value = 0
    }

    /**
     * Updates the current page index.
     *
     * @param page The new page index.
     */
    fun setPage(page: Int) {
        _currentPage.value = page
    }

    suspend fun getFieldSuggestions(
        field: String,
        queryString: String,
    ): List<String> {
        if (repository == null) return emptyList()
        val ast =
            try {
                if (queryString.isNotBlank()) org.edranor.omnix.domain.query.QueryParser(queryString).parse() else null
            } catch (e: Exception) {
                null
            }
        return repository.getDistinctValues(field, ast, _activeCategoryId.value)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>> =
        _activeCategoryId.flatMapLatest { categoryId ->
            if (categoryId != null && repository != null) {
                repository.getSavedDatasets(categoryId, listOf("CATALOG"))
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDatabaseName: StateFlow<String> =
        settingsRepository?.activeDatabaseName
            ?.map { it.removeSuffix(".db") }
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "omnix")
            ?: MutableStateFlow("omnix")

    val databaseTotalItems: StateFlow<Long> =
        repository?.getReferenceItemsCount(null)
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
            ?: MutableStateFlow(0L)

    fun saveDataset(
        name: String,
        query: String,
        sortQuery: String? = null,
    ) {
        val categoryId = _activeCategoryId.value ?: return
        if (repository == null) return
        viewModelScope.launch {
            repository.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    fun deleteDataset(id: String) {
        if (repository == null) return
        viewModelScope.launch {
            repository.deleteDataset(id)
        }
    }

    fun updateDataset(
        id: String,
        query: String,
        sortQuery: String? = null,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.updateDataset(id, query, sortQuery)
        }
    }

    fun renameDataset(
        id: String,
        newName: String,
    ) {
        if (repository == null) return
        viewModelScope.launch {
            repository.renameDataset(id, newName)
        }
    }

    private val _variantCache = MutableStateFlow<Map<String, List<ReferenceItemModel>>>(emptyMap())

    /** Cache of loaded variants (major, minor, overprint) mapped by a derived key. */
    val variantCache: StateFlow<Map<String, List<ReferenceItemModel>>> = _variantCache.asStateFlow()

    /**
     * Loads major variants for a given source reference into the cache, if not already loaded.
     *
     * @param sourceRef The source reference of the parent item.
     */
    fun loadMajorVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        if (_variantCache.value.containsKey("major_${sourceId}_$sourceRef")) return
        viewModelScope.launch {
            repository?.getMajorVariants(sourceId, sourceRef)?.collect { list ->
                _variantCache.value = _variantCache.value + ("major_${sourceId}_$sourceRef" to list)
            }
        }
    }

    private suspend fun getAllItemsForExport(catId: String): List<ReferenceItemModel> {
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
                repository?.searchReferenceItemsPaged(query, limit, 0, catId)?.firstOrNull() ?: emptyList()
            }
        }
    }

    fun deleteAllMatchingItems(
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        val catId = activeCategoryId.value ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                val allItems = getAllItemsForExport(catId)
                repository?.deleteReferenceItems(allItems.map { it.id })
                refreshTrigger.value += 1
                onSuccess?.invoke()
            } catch (e: Exception) {
                println("[CatalogViewModel] Failed to delete some items (likely due to existing inventory): ${e.message}")
                onError?.invoke("Cannot delete some items: they are currently in your inventory.")
            }
        }
    }

    suspend fun exportCsv(): String? {
        val catId = activeCategoryId.value ?: return null
        val allItems = getAllItemsForExport(catId)
        return exporter?.exportCsv(allItems, catId)
    }

    suspend fun exportJson(includeImages: Boolean = true): String? {
        val catId = activeCategoryId.value ?: return null
        val allItems = getAllItemsForExport(catId)
        return jsonExporter?.exportJson(allItems, catId, includeImages)
    }

    /**
     * Loads minor variants for a given source reference into the cache, if not already loaded.
     *
     * @param sourceRef The source reference of the parent item.
     */
    fun loadMinorVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        if (_variantCache.value.containsKey("minor_${sourceId}_$sourceRef")) return
        viewModelScope.launch {
            repository?.getMinorVariants(sourceId, sourceRef)?.collect { list ->
                _variantCache.value = _variantCache.value + ("minor_${sourceId}_$sourceRef" to list)
            }
        }
    }

    /**
     * Loads overprint variants for a given source reference into the cache, if not already loaded.
     *
     * @param sourceRef The source reference of the parent item.
     */
    fun loadOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        if (_variantCache.value.containsKey("overprint_${sourceId}_$sourceRef")) return
        viewModelScope.launch {
            repository?.getOverprintVariants(sourceId, sourceRef)?.collect { list ->
                _variantCache.value = _variantCache.value + ("overprint_${sourceId}_$sourceRef" to list)
            }
        }
    }

    /**
     * Saves an image dropped onto the catalog item card into the database.
     */
    fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        println("[CatalogViewModel] saveImage itemId=$itemId, dataSize=${imageData.size}")
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                repository?.insertImage(
                    itemId = itemId,
                    imageData = imageData,
                )
                println("[CatalogViewModel] insertImage succeeded! Refreshing list (refreshTrigger was ${refreshTrigger.value})...")
                refreshTrigger.value += 1
            } catch (e: Exception) {
                println("[CatalogViewModel] saveImage error: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    /**
     * Loads the raw byte array of an image blob from the database.
     */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return repository?.getImageBlob(id)
    }

    /**
     * Deletes a reference item from the database.
     */
    fun deleteReferenceItem(
        id: String,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                repository?.deleteReferenceItem(id)
                refreshTrigger.value += 1
            } catch (e: Exception) {
                println("[CatalogViewModel] Failed to delete reference item (likely due to existing inventory items): ${e.message}")
                onError?.invoke("Cannot delete item: it is currently in your inventory.")
            }
        }
    }

    suspend fun getOrphanKeys(): List<String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val categoryId = _activeCategoryId.value ?: return@withContext emptyList()
            val allKeys = repository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@withContext emptyList()
            val existingKeys =
                try {
                    val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    if (category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                        jsonParser.decodeFromString(
                            kotlinx.serialization.builtins.ListSerializer(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                            ),
                            category.schemaDefinition,
                        ).map { it.name.lowercase() }.toSet()
                    } else {
                        emptySet()
                    }
                } catch (e: Exception) {
                    emptySet()
                }
            allKeys.filter { it.lowercase() !in existingKeys }.sorted()
        }

    fun getCategorySchema(): List<org.edranor.omnix.feature.catalog.domain.FieldDefinition> {
        val categoryId = _activeCategoryId.value ?: return emptyList()
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return emptyList()
        return try {
            val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            if (category.schemaDefinition.isNotBlank()) {
                val raw =
                    jsonParser.decodeFromString(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        category.schemaDefinition,
                    )
                coreSchemaManager.normalizeCategorySchema(raw)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
        val categoryId = _activeCategoryId.value ?: return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                newSchema,
            )
        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = newSchemaStr,
            defaultCatalogId = category.defaultCatalogId,
        )
    }

    fun triggerReapplySchema() {
        viewModelScope.launch {
            val categoryId = _activeCategoryId.value ?: return@launch
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@launch
            val schemaStr = category.schemaDefinition
            val schema =
                try {
                    val jsonArray =
                        kotlinx.serialization.json.Json.parseToJsonElement(if (schemaStr.isBlank()) "[]" else schemaStr).let {
                            if (it is kotlinx.serialization.json.JsonArray) it else kotlinx.serialization.json.JsonArray(emptyList())
                        }
                    val raw =
                        kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromJsonElement(
                            kotlinx.serialization.builtins.ListSerializer(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                            ),
                            jsonArray,
                        )
                    coreSchemaManager.normalizeCategorySchema(raw)
                } catch (e: Exception) {
                    emptyList()
                }

            repository?.reapplySchemaToCategory(categoryId, schema)
        }
    }

    fun saveCategorySchemaAsBlueprint(
        newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        val categoryId = _activeCategoryId.value ?: return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                newSchema,
            )
        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = newSchemaStr,
            defaultCatalogId = category.defaultCatalogId,
        )

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            kotlinx.coroutines.delay(100)
            onSuccess()
        }
    }
}
