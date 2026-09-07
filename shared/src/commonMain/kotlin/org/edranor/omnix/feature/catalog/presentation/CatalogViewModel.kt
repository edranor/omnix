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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository

class CatalogViewModel(
    private val repository: ReferenceItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: org.edranor.omnix.data.repository.SettingsRepository?,
    private val exportUseCases: org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases?,
    private val searchUseCases: org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases?,
    private val imageManagementUseCases: org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases?,
    private val toolExecutor: org.edranor.omnix.feature.catalog.domain.ToolExecutor? = null,
    private val customToolsManager: org.edranor.omnix.core.domain.tools.CustomToolsManager? = null,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager,
) : ViewModel() {
    private val _state = MutableStateFlow(CatalogViewState())
    val state: StateFlow<CatalogViewState> = _state.asStateFlow()

    val pageSize = 100L
    private val refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                _state.update { it.copy(customTools = tools) }
            }
        }
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                _state.update {
                    val currentActive = it.activeCategoryId
                    val newActive = if (currentActive == null && cats.isNotEmpty()) cats.first().id else currentActive
                    it.copy(categories = cats, activeCategoryId = newActive)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository?.activeDatabaseName?.collect { dbName ->
                _state.update { it.copy(activeDatabaseName = dbName.removeSuffix(".db")) }
            }
        }
        viewModelScope.launch {
            repository?.getReferenceItemsCount(null)?.collect { count ->
                _state.update { it.copy(databaseTotalItems = count) }
            }
        }
        viewModelScope.launch {
            _state.map { Pair(it.searchQuery, it.activeCategoryId) }.distinctUntilChanged()
                .flatMapLatest { (query, categoryId) ->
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
                }.collect { count ->
                    _state.update { it.copy(totalItems = count) }
                }
        }

        viewModelScope.launch {
            combine(
                _state.map {
                    org.edranor.omnix.domain.query.SortQueryState(
                        it.searchQuery,
                        0,
                        it.activeCategoryId,
                        it.sortQuery,
                    )
                }.distinctUntilChanged(),
                _state.map { it.totalItems }.distinctUntilChanged(),
                refreshTrigger,
            ) { searchState, _, _ -> searchState }.flatMapLatest { searchState ->
                _state.update { it.copy(currentPage = 0) }
                _state.map { it.currentPage }.distinctUntilChanged().map { page ->
                    val offset = page * pageSize
                    val sortAst =
                        try {
                            org.edranor.omnix.domain.query.SortParser(searchState.sortQuery).parse() ?: emptyList()
                        } catch (
                            e: Exception,
                        ) {
                            emptyList()
                        }

                    val newItems =
                        if (searchState.query.isBlank()) {
                            repository?.searchByAstPaged(null, pageSize, offset, searchState.categoryId, sortAst)
                                ?: emptyList<ReferenceItemModel>()
                        } else {
                            try {
                                val ast =
                                    org.edranor.omnix.domain.query.QueryParser(searchState.query)
                                        .parse()
                                        ?: throw IllegalArgumentException("Empty parse result")
                                repository?.searchByAstPaged(ast, pageSize, offset, searchState.categoryId, sortAst)
                                    ?: emptyList<ReferenceItemModel>()
                            } catch (e: Exception) {
                                println("Search parse error: ${e.message}, falling back to legacy search.")
                                repository?.searchReferenceItemsPaged(searchState.query, pageSize, offset, searchState.categoryId)
                                    ?.first()
                                    ?: emptyList<ReferenceItemModel>()
                            }
                        }
                    Pair(page, newItems)
                }.scan(emptyList<ReferenceItemModel>()) { acc, (page, newItems) ->
                    if (page == 0) newItems else acc + newItems
                }
            }.collect { newItemsList ->
                _state.update { it.copy(items = newItemsList) }
            }
        }
    }

    fun setActiveCategory(categoryId: String?) {
        if (_state.value.activeCategoryId != categoryId) {
            _state.update { it.copy(activeCategoryId = categoryId, currentPage = 0) }
        }
    }

    fun setSortQuery(query: String) {
        _state.update { it.copy(sortQuery = query, currentPage = 0) }
    }

    suspend fun getMatchCount(query: String): Long {
        val categoryId = _state.value.activeCategoryId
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
                        denominationId = updatedItem.denominationId?.value,
                        detailsJson = updatedItem.details.toString(),
                        majorVariantRootSourceId = updatedItem.majorVariantRootSourceId?.value,
                        majorVariantRootSourceRef = updatedItem.majorVariantRootSourceRef,
                        minorVariantRootSourceId = updatedItem.minorVariantRootSourceId?.value,
                        minorVariantRootSourceRef = updatedItem.minorVariantRootSourceRef,
                        overprintRootSourceId = updatedItem.overprintRootSourceId?.value,
                        overprintRootSourceRef = updatedItem.overprintRootSourceRef,
                        catalogs = updatedItem.allCatalogs,
                    )

                    val newImageBase64 = response.updates["new_image_base64"]
                    val isStamp =
                        updatedItem.categoryId?.value?.contains("stamp", ignoreCase = true) == true ||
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
        _state.update { it.copy(searchQuery = query, currentPage = 0) }
    }

    fun setPage(page: Int) {
        _state.update { it.copy(currentPage = page) }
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
        return repository.getDistinctValues(field, ast, _state.value.activeCategoryId)
    }

    fun loadMajorVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        val key = "major_${sourceId}_$sourceRef"
        if (_state.value.variantCache.containsKey(key)) return
        viewModelScope.launch {
            repository?.getMajorVariants(sourceId, sourceRef)?.collect { list ->
                _state.update { it.copy(variantCache = it.variantCache + (key to list)) }
            }
        }
    }

    private suspend fun getAllItemsForExport(catId: String): List<ReferenceItemModel> {
        val query = _state.value.searchQuery
        val sortQueryStr = _state.value.sortQuery
        val limit = Long.MAX_VALUE
        val sortAst =
            try {
                org.edranor.omnix.domain.query.SortParser(sortQueryStr).parse() ?: emptyList()
            } catch (
                e: Exception,
            ) {
                emptyList()
            }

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
        val catId = _state.value.activeCategoryId ?: return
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
        val catId = _state.value.activeCategoryId ?: return null
        val query = _state.value.searchQuery
        val sortQueryStr = _state.value.sortQuery
        return exportUseCases?.exportCsv(catId, query, sortQueryStr)
    }

    suspend fun exportJson(includeImages: Boolean = true): String? {
        val catId = _state.value.activeCategoryId ?: return null
        val query = _state.value.searchQuery
        val sortQueryStr = _state.value.sortQuery
        return exportUseCases?.exportJson(catId, query, sortQueryStr, includeImages)
    }

    fun loadMinorVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        val key = "minor_${sourceId}_$sourceRef"
        if (_state.value.variantCache.containsKey(key)) return
        viewModelScope.launch {
            repository?.getMinorVariants(sourceId, sourceRef)?.collect { list ->
                _state.update { it.copy(variantCache = it.variantCache + (key to list)) }
            }
        }
    }

    fun loadOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ) {
        val key = "overprint_${sourceId}_$sourceRef"
        if (_state.value.variantCache.containsKey(key)) return
        viewModelScope.launch {
            repository?.getOverprintVariants(sourceId, sourceRef)?.collect { list ->
                _state.update { it.copy(variantCache = it.variantCache + (key to list)) }
            }
        }
    }

    fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        println("[CatalogViewModel] saveImage itemId=$itemId, dataSize=${imageData.size}")
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                imageManagementUseCases?.saveImage(itemId, imageData)
                println("[CatalogViewModel] insertImage succeeded! Refreshing list (refreshTrigger was ${refreshTrigger.value})...")
                refreshTrigger.value += 1
            } catch (e: Exception) {
                println("[CatalogViewModel] saveImage error: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return repository?.getImageBlob(id)
    }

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
            val categoryId = _state.value.activeCategoryId ?: return@withContext emptyList()
            val allKeys = repository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@withContext emptyList()
            val existingKeys =
                try {
                    if (category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                        coreSchemaManager.parseSchema(category.schemaDefinition).map { it.name.lowercase() }.toSet()
                    } else {
                        emptySet()
                    }
                } catch (e: Exception) {
                    emptySet()
                }
            allKeys.filter { it.lowercase() !in existingKeys }.sorted()
        }

    fun getCategorySchema(): List<org.edranor.omnix.feature.catalog.domain.FieldDefinition> {
        val categoryId = _state.value.activeCategoryId ?: return emptyList()
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return emptyList()
        return try {
            if (category.schemaDefinition.isNotBlank()) {
                val raw = coreSchemaManager.parseSchema(category.schemaDefinition)
                coreSchemaManager.normalizeCategorySchema(raw)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
        val categoryId = _state.value.activeCategoryId ?: return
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
            val categoryId = _state.value.activeCategoryId ?: return@launch
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@launch
            val schemaStr = category.schemaDefinition
            val schema =
                try {
                    if (schemaStr.isNotBlank()) {
                        val raw = coreSchemaManager.parseSchema(schemaStr)
                        coreSchemaManager.normalizeCategorySchema(raw)
                    } else {
                        emptyList()
                    }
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
        val categoryId = _state.value.activeCategoryId ?: return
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
