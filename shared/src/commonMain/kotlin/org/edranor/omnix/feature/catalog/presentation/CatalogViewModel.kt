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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

sealed interface CatalogIntent {
    data class SetActiveCategory(val categoryId: String?) : CatalogIntent

    data class SetSortQuery(val query: String) : CatalogIntent

    data class SetSearchQuery(val query: String) : CatalogIntent

    data class SetPage(val page: Int) : CatalogIntent

    data class ExecuteTool(val tool: CustomTool, val item: ReferenceItemModel) : CatalogIntent

    data class ExecuteToolOnMultiple(val tool: CustomTool, val items: List<ReferenceItemModel>) : CatalogIntent

    data class LoadMajorVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class LoadMinorVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class LoadOverprintVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class SaveImage(val itemId: String, val imageData: ByteArray) : CatalogIntent

    data class DeleteReferenceItem(val id: String, val onError: ((String) -> Unit)?) : CatalogIntent

    data class DeleteAllMatchingItems(val onSuccess: (() -> Unit)?, val onError: ((String) -> Unit)?) : CatalogIntent

    data class UpdateCategorySchema(val newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) : CatalogIntent

    object TriggerReapplySchema : CatalogIntent

    data class SaveCategorySchemaAsBlueprint(
        val newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        val onSuccess: () -> Unit,
    ) : CatalogIntent
}

sealed interface CatalogAction {
    data class CustomToolsUpdated(val tools: List<CustomTool>) : CatalogAction

    data class CategoriesUpdated(val categories: List<CategoryModel>) : CatalogAction

    data class ActiveDatabaseNameUpdated(val dbName: String) : CatalogAction

    data class DatabaseTotalItemsUpdated(val count: Long) : CatalogAction

    data class TotalItemsUpdated(val count: Long) : CatalogAction

    data class ItemsUpdated(val items: List<ReferenceItemModel>) : CatalogAction

    data class ActiveCategorySet(val categoryId: String?) : CatalogAction

    data class SortQuerySet(val query: String) : CatalogAction

    data class SearchQuerySet(val query: String) : CatalogAction

    data class PageSet(val page: Int) : CatalogAction

    data class VariantCacheUpdated(val key: String, val list: List<ReferenceItemModel>) : CatalogAction

    data class DynamicDetailsUpdated(val keys: List<String>) : CatalogAction
}

class CatalogViewModel(
    private val repository: ReferenceItemsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val settingsRepository: org.edranor.omnix.data.repository.SettingsRepository?,
    private val exportUseCases: org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases?,
    private val searchUseCases: org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases?,
    private val imageManagementUseCases: org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases?,
    private val toolExecutor: org.edranor.omnix.feature.catalog.domain.ToolExecutor? = null,
    private val customToolsManager: org.edranor.omnix.core.domain.tools.CustomToolsManager? = null,
    val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager,
) : ViewModel() {
    private val _state = MutableStateFlow(CatalogViewState())
    val state: StateFlow<CatalogViewState> = _state.asStateFlow()

    private val _uiEvents = kotlinx.coroutines.flow.MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    val pageSize = 100L
    private val refreshTrigger = MutableStateFlow(0)

    init {
        setupStateObservers()
        setupSearchPipeline()

        // Restore previous category and queries if available
        settingsRepository?.lastActiveCategoryId?.value?.takeIf { it.isNotBlank() }?.let {
            processIntent(CatalogIntent.SetActiveCategory(it))
        }
        settingsRepository?.lastSearchQuery?.value?.takeIf { it.isNotBlank() }?.let {
            processIntent(CatalogIntent.SetSearchQuery(it))
        }
        settingsRepository?.lastSortQuery?.value?.takeIf { it.isNotBlank() }?.let {
            processIntent(CatalogIntent.SetSortQuery(it))
        }
    }

    fun getCoreSchema(): List<org.edranor.omnix.feature.catalog.domain.FieldDefinition> {
        return coreSchemaManager.getCoreSchema()
    }

    private fun setupStateObservers() {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                reduce(CatalogAction.CustomToolsUpdated(tools))
            }
        }
        viewModelScope.launch {
            categoriesRepository?.getAllCategories()?.collect { cats ->
                reduce(CatalogAction.CategoriesUpdated(cats))
            }
        }
        viewModelScope.launch {
            settingsRepository?.activeDatabaseName?.collect { dbName ->
                reduce(CatalogAction.ActiveDatabaseNameUpdated(dbName.removeSuffix(".db")))
            }
        }
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.referenceItemEvents.collect {
                refreshTrigger.value += 1
            }
        }
        viewModelScope.launch {
            repository?.getReferenceItemsCount(null)?.collect { count ->
                reduce(CatalogAction.DatabaseTotalItemsUpdated(count))
            }
        }
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged().collect { categoryId ->
                val dbKeys = if (categoryId != null) repository?.getDistinctDetailKeys(categoryId) ?: emptyList() else emptyList()
                val schemaDynamicKeys =
                    if (categoryId != null) {
                        val category = categoriesRepository?.getCategoryById(categoryId)
                        if (category != null && category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                            try {
                                val schemaFields = coreSchemaManager.parseSchema(category.schemaDefinition).map { it.name }
                                val coreKeys = coreSchemaManager.getCoreSchema().map { it.name }.toSet()
                                schemaFields - coreKeys
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                emptyList()
                            }
                        } else {
                            emptyList()
                        }
                    } else {
                        emptyList()
                    }
                val allDynamic = (dbKeys + schemaDynamicKeys).distinct().sorted()
                reduce(CatalogAction.DynamicDetailsUpdated(allDynamic))
            }
        }
    }

    private fun setupSearchPipeline() {
        viewModelScope.launch {
            _state.map { Pair(it.searchQuery, it.activeCategoryId) }.distinctUntilChanged()
                .flatMapLatest { (query, categoryId) ->
                    repository?.searchReferenceItemsCount(query, categoryId) ?: flowOf(0L)
                }.collect { count ->
                    reduce(CatalogAction.TotalItemsUpdated(count))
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
                reduce(CatalogAction.PageSet(0))
                _state.map { it.currentPage }.distinctUntilChanged().map { page ->
                    val offset = page * pageSize
                    val newItems =
                        repository?.searchReferenceItemsPaged(
                            searchState.query, pageSize, offset, searchState.categoryId, searchState.sortQuery,
                        )?.firstOrNull() ?: emptyList()
                    Pair(page, newItems)
                }.scan(emptyList<ReferenceItemModel>()) { acc, (page, newItems) ->
                    if (page == 0) newItems else acc + newItems
                }
            }.collect { newItemsList ->
                reduce(CatalogAction.ItemsUpdated(newItemsList))
            }
        }
    }

    fun processIntent(intent: CatalogIntent) {
        when (intent) {
            is CatalogIntent.SetActiveCategory -> handleSetActiveCategory(intent.categoryId)
            is CatalogIntent.SetSortQuery -> {
                settingsRepository?.updateLastSortQuery(intent.query)
                reduce(CatalogAction.SortQuerySet(intent.query))
            }
            is CatalogIntent.SetSearchQuery -> {
                settingsRepository?.updateLastSearchQuery(intent.query)
                reduce(CatalogAction.SearchQuerySet(intent.query))
            }
            is CatalogIntent.SetPage -> reduce(CatalogAction.PageSet(intent.page))
            is CatalogIntent.ExecuteTool -> handleExecuteTool(intent.tool, intent.item)
            is CatalogIntent.ExecuteToolOnMultiple -> handleExecuteToolOnMultiple(intent.tool, intent.items)
            is CatalogIntent.LoadMajorVariants ->
                handleLoadVariants(
                    "major",
                    intent.sourceId,
                    intent.sourceRef,
                ) { s1, s2 -> repository?.getMajorVariants(s1, s2) }
            is CatalogIntent.LoadMinorVariants ->
                handleLoadVariants(
                    "minor",
                    intent.sourceId,
                    intent.sourceRef,
                ) { s1, s2 -> repository?.getMinorVariants(s1, s2) }
            is CatalogIntent.LoadOverprintVariants ->
                handleLoadVariants(
                    "overprint",
                    intent.sourceId,
                    intent.sourceRef,
                ) { s1, s2 -> repository?.getOverprintVariants(s1, s2) }
            is CatalogIntent.SaveImage -> handleSaveImage(intent.itemId, intent.imageData)
            is CatalogIntent.DeleteReferenceItem -> handleDeleteReferenceItem(intent.id, intent.onError)
            is CatalogIntent.DeleteAllMatchingItems -> handleDeleteAllMatchingItems(intent.onSuccess, intent.onError)
            is CatalogIntent.UpdateCategorySchema -> handleUpdateCategorySchema(intent.newSchema)
            is CatalogIntent.TriggerReapplySchema -> handleTriggerReapplySchema()
            is CatalogIntent.SaveCategorySchemaAsBlueprint -> handleSaveCategorySchemaAsBlueprint(intent.newSchema, intent.onSuccess)
        }
    }

    private fun reduce(action: CatalogAction) {
        _state.update { currentState ->
            when (action) {
                is CatalogAction.CustomToolsUpdated -> currentState.copy(customTools = action.tools)
                is CatalogAction.CategoriesUpdated -> {
                    val currentActive = currentState.activeCategoryId
                    val newActive =
                        if (currentActive == null && action.categories.isNotEmpty()) action.categories.first().id else currentActive
                    currentState.copy(categories = action.categories, activeCategoryId = newActive)
                }
                is CatalogAction.ActiveDatabaseNameUpdated -> currentState.copy(activeDatabaseName = action.dbName)
                is CatalogAction.DatabaseTotalItemsUpdated -> currentState.copy(databaseTotalItems = action.count)
                is CatalogAction.TotalItemsUpdated -> currentState.copy(totalItems = action.count)
                is CatalogAction.ItemsUpdated -> currentState.copy(items = action.items)
                is CatalogAction.ActiveCategorySet -> currentState.copy(activeCategoryId = action.categoryId, currentPage = 0)
                is CatalogAction.SortQuerySet -> {
                    val sortChips =
                        try {
                            org.edranor.omnix.domain.query.SortParser(action.query).parse()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            emptyList()
                        }
                    currentState.copy(sortQuery = action.query, sortChips = sortChips, currentPage = 0)
                }
                is CatalogAction.SearchQuerySet -> {
                    val searchChips =
                        try {
                            val ast = org.edranor.omnix.domain.query.QueryParser(action.query).parse()

                            fun flattenAst(ast: org.edranor.omnix.domain.query.QueryExpr?): List<Any> {
                                if (ast == null) return emptyList()
                                return when (ast) {
                                    is org.edranor.omnix.domain.query.QueryExpr.And -> flattenAst(ast.left) + flattenAst(ast.right)
                                    is org.edranor.omnix.domain.query.QueryExpr.Or ->
                                        flattenAst(ast.left) + listOf("OR") + flattenAst(ast.right)
                                    else -> listOf(ast)
                                }
                            }
                            flattenAst(ast)
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (action.query.isNotBlank()) listOf(action.query) else emptyList()
                        }
                    currentState.copy(searchQuery = action.query, searchChips = searchChips, currentPage = 0)
                }
                is CatalogAction.PageSet -> currentState.copy(currentPage = action.page)
                is CatalogAction.VariantCacheUpdated ->
                    currentState.copy(
                        variantCache = currentState.variantCache + (action.key to action.list),
                    )
                is CatalogAction.DynamicDetailsUpdated ->
                    currentState.copy(
                        dynamicDetails = action.keys,
                    )
            }
        }
    }

    fun setActiveCategory(categoryId: String?) = processIntent(CatalogIntent.SetActiveCategory(categoryId))

    fun setSortQuery(query: String) = processIntent(CatalogIntent.SetSortQuery(query))

    fun setSearchQuery(query: String) = processIntent(CatalogIntent.SetSearchQuery(query))

    fun setPage(page: Int) = processIntent(CatalogIntent.SetPage(page))

    private fun handleSetActiveCategory(categoryId: String?) {
        if (_state.value.activeCategoryId != categoryId) {
            settingsRepository?.updateLastActiveCategoryId(categoryId ?: "")
            reduce(CatalogAction.ActiveCategorySet(categoryId))
        }
    }

    suspend fun getMatchCount(query: String): Long {
        val categoryId = _state.value.activeCategoryId
        val repo = repository ?: return 0L
        return repo.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
    }

    private fun handleExecuteTool(
        tool: CustomTool,
        item: ReferenceItemModel,
    ) {
        viewModelScope.launch {
            if (toolExecutor == null || repository == null) return@launch
            val useCase = org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(toolExecutor, repository)
            val result = useCase.execute(tool, item)

            if (result.errorMessage != null) {
                _uiEvents.emit("Error: ${result.errorMessage}")
            }
            if (result.displayMessage != null) {
                _uiEvents.emit(result.displayMessage)
            }
        }
    }

    fun executeTool(
        tool: CustomTool,
        item: ReferenceItemModel,
    ) = processIntent(CatalogIntent.ExecuteTool(tool, item))

    private fun handleExecuteToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) {
        viewModelScope.launch {
            if (toolExecutor == null || repository == null) return@launch
            val response = toolExecutor.executeBulk(tool, items)
            if (response != null) {
                if (response.errorMessage != null) {
                    _uiEvents.emit("Error: ${response.errorMessage}")
                }
                if (response.displayMessage != null) {
                    _uiEvents.emit(response.displayMessage)
                }

                if (response.action == "UPDATE_ITEMS" && response.bulkUpdates != null) {
                    response.bulkUpdates.forEach { (itemId, updates) ->
                        val item = items.find { it.id == itemId }
                        if (item != null) {
                            val intermediateItem =
                                org.edranor.omnix.feature.catalog.presentation.ToolUpdateHelper.applyUpdates(
                                    item,
                                    updates,
                                )
                            val detailsJsonObject =
                                kotlinx.serialization.json.JsonObject(
                                    intermediateItem.details.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
                                )
                            val detailsJsonString = detailsJsonObject.toString()

                            repository.updateReferenceItem(
                                id = intermediateItem.id,
                                title = intermediateItem.title,
                                issueYear = intermediateItem.issueYear,
                                issueDate = intermediateItem.issueDate,
                                issueDateNum = intermediateItem.issueDateNum,
                                faceValue = intermediateItem.faceValue,
                                faceValueNum = intermediateItem.faceValueNum,
                                denominationId = intermediateItem.denominationId?.value,
                                detailsJson = detailsJsonString,
                                majorVariantRootSourceId = intermediateItem.majorVariantRootSourceId?.value,
                                majorVariantRootSourceRef = intermediateItem.majorVariantRootSourceRef,
                                minorVariantRootSourceId = intermediateItem.minorVariantRootSourceId?.value,
                                minorVariantRootSourceRef = intermediateItem.minorVariantRootSourceRef,
                                overprintRootSourceId = intermediateItem.overprintRootSourceId?.value,
                                overprintRootSourceRef = intermediateItem.overprintRootSourceRef,
                                catalogs = intermediateItem.allCatalogs,
                            )
                        }
                    }
                    _uiEvents.emit("Updated ${response.bulkUpdates.size} items")
                    refreshTrigger.value += 1
                }
            }
        }
    }

    fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) = processIntent(CatalogIntent.ExecuteToolOnMultiple(tool, items))

    suspend fun getFieldSuggestions(
        field: String,
        queryString: String,
    ): List<String> {
        val categoryId = _state.value.activeCategoryId
        return repository?.getFieldSuggestions(field, queryString, categoryId) ?: emptyList()
    }

    private fun handleLoadVariants(
        type: String,
        sourceId: String,
        sourceRef: String,
        flowProvider: (String, String) -> kotlinx.coroutines.flow.Flow<List<ReferenceItemModel>>?,
    ) {
        val key = "${type}_${sourceId}_$sourceRef"
        if (_state.value.variantCache.containsKey(key)) return
        viewModelScope.launch {
            flowProvider(sourceId, sourceRef)?.collect { list ->
                reduce(CatalogAction.VariantCacheUpdated(key, list))
            }
        }
    }

    fun loadMajorVariants(
        sourceId: String,
        sourceRef: String,
    ) = processIntent(CatalogIntent.LoadMajorVariants(sourceId, sourceRef))

    fun loadMinorVariants(
        sourceId: String,
        sourceRef: String,
    ) = processIntent(CatalogIntent.LoadMinorVariants(sourceId, sourceRef))

    fun loadOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ) = processIntent(CatalogIntent.LoadOverprintVariants(sourceId, sourceRef))

    private suspend fun getAllItemsForExport(catId: String): List<ReferenceItemModel> {
        val query = _state.value.searchQuery
        val limit = Long.MAX_VALUE
        return repository?.searchReferenceItemsPaged(query, limit, 0, catId)?.firstOrNull() ?: emptyList()
    }

    private fun handleDeleteAllMatchingItems(
        onSuccess: (() -> Unit)?,
        onError: ((String) -> Unit)?,
    ) {
        val catId = _state.value.activeCategoryId ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                val allItems = getAllItemsForExport(catId)
                repository?.deleteReferenceItems(allItems.map { it.id })
                refreshTrigger.value += 1
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke("Cannot delete some items: they are currently in your inventory.")
            }
        }
    }

    fun deleteAllMatchingItems(
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.DeleteAllMatchingItems(onSuccess, onError))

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

    private fun handleSaveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                imageManagementUseCases?.saveImage(itemId, imageData)
                refreshTrigger.value += 1
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) = processIntent(CatalogIntent.SaveImage(itemId, imageData))

    suspend fun loadImageBlob(id: String): ByteArray? {
        return repository?.getImageBlob(id)
    }

    private fun handleDeleteReferenceItem(
        id: String,
        onError: ((String) -> Unit)?,
    ) {
        viewModelScope.launch {
            try {
                repository?.deleteReferenceItem(id)
                refreshTrigger.value += 1
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke("Cannot delete item: it is currently in your inventory.")
            }
        }
    }

    fun deleteReferenceItem(
        id: String,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.DeleteReferenceItem(id, onError))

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
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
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
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun handleUpdateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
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

    fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) =
        processIntent(
            CatalogIntent.UpdateCategorySchema(newSchema),
        )

    private fun handleTriggerReapplySchema() {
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
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }

            repository?.reapplySchemaToCategory(categoryId, schema)
        }
    }

    fun triggerReapplySchema() = processIntent(CatalogIntent.TriggerReapplySchema)

    private fun handleSaveCategorySchemaAsBlueprint(
        newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        onSuccess: () -> Unit,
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

    fun saveCategorySchemaAsBlueprint(
        newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) = processIntent(CatalogIntent.SaveCategorySchemaAsBlueprint(newSchema, onSuccess))
}
