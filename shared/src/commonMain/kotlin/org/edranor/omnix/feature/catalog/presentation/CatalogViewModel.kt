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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
import org.edranor.omnix.domain.query.SortQueryState
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ToolExecutor
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.DeleteCatalogItemsUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.ui.components.table.LayoutMode

/**
 * Primary ViewModel managing the main catalog browsing screen, search query filtering,
 * sort order dispatching, pagination, custom tool executions, and category schema editing.
 *
 * @param repository Repository for fetching and updating reference items.
 * @param categoriesRepository Repository for category management and lookup.
 * @param settingsRepository Repository for global user settings and persistent query restoration.
 * @param exportUseCases Use cases for exporting catalog data to CSV or JSON formats.
 * @param searchUseCases Use cases for querying items and counting matches.
 * @param imageManagementUseCases Use cases for managing catalog item images.
 * @param toolExecutor Engine for launching external custom tools or plugins.
 * @param customToolsManager Manager of configured custom tools.
 * @param coreSchemaManager Manager defining the system core collectible schema.
 * @param executeToolUseCase Use case orchestrating custom tool execution and database updates.
 * @param categorySchemaUseCases Use cases managing dynamic category schemas and blueprint templates.
 * @param deleteCatalogItemsUseCase Use case executing single or batch item deletion.
 * @param inventoryRepository Repository for storage location lookup.
 * @param variantsRepository Repository for querying variant hierarchies.
 * @param imageRepository Repository for loading image blobs.
 */
@Suppress("TooManyFunctions")
class CatalogViewModel(
    private val repository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val settingsRepository: SettingsRepository,
    private val exportUseCases: ExportUseCases? = null,
    private val searchUseCases: SearchUseCases? = null,
    imageManagementUseCases: ImageManagementUseCases? = null,
    private val toolExecutor: ToolExecutor? = null,
    private val customToolsManager: CustomToolsManager? = null,
    val coreSchemaManager: CoreSchemaManager,
    executeToolUseCase: ExecuteToolUseCase? = null,
    private val categorySchemaUseCases: CategorySchemaUseCases =
        CategorySchemaUseCases(categoriesRepository, coreSchemaManager, repository),
    private val deleteCatalogItemsUseCase: DeleteCatalogItemsUseCase =
        DeleteCatalogItemsUseCase(repository),
    private val inventoryRepository: InventoryRepository? = null,
    private val conditionsRepository: ConditionsRepository? = null,
    variantsRepository: VariantsRepository? = null,
    imageRepository: ImageRepository? = null,
) : ViewModel() {
    private val variantsRepository: VariantsRepository? =
        variantsRepository ?: (repository as? VariantsRepository)
    private val imageRepository: ImageRepository? =
        imageRepository ?: (repository as? ImageRepository)
    private val imageManagementUseCases: ImageManagementUseCases? =
        imageManagementUseCases ?: this.imageRepository?.let { ImageManagementUseCases(it) }
    private val executeToolUseCase: ExecuteToolUseCase? =
        executeToolUseCase ?: if (toolExecutor != null) {
            ExecuteToolUseCase(toolExecutor, repository, this.imageRepository)
        } else {
            null
        }
    private val _state = MutableStateFlow(CatalogViewState())
    val state: StateFlow<CatalogViewState> = _state.asStateFlow()

    val locations: Flow<List<LocationModel>> =
        _state
            .map { it.activeCategoryId }
            .distinctUntilChanged()
            .flatMapLatest { catId ->
                if (catId != null) {
                    inventoryRepository?.getLocationViewsByCategoryId(catId) ?: flowOf(emptyList())
                } else {
                    inventoryRepository?.getAllLocationViews() ?: flowOf(emptyList())
                }
            }

    val conditions: Flow<List<ConditionModel>> =
        _state
            .map { it.activeCategoryId }
            .distinctUntilChanged()
            .flatMapLatest { catId ->
                conditionsRepository?.getAllConditions(-1, 0)?.map { list ->
                    if (catId != null) {
                        list.filter { it.categoryId == null || it.categoryId == catId }
                    } else {
                        list
                    }
                } ?: flowOf(emptyList())
            }

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    val pageSize = 100L
    private val refreshTrigger = MutableStateFlow(0)
    private val scrollPositionsMap = mutableMapOf<LayoutMode, CatalogScrollPosition>()
    private var lastActiveScrollPosition = CatalogScrollPosition()

    init {
        setupStateObservers()
        setupSearchPipeline()

        viewModelScope.launch {
            val totalCount = repository.getReferenceItemsCount(null).firstOrNull() ?: 0L
            if (totalCount > 0L) {
                // Restore previous category and queries if available
                settingsRepository.lastActiveCategoryId.value.takeIf { it.isNotBlank() }?.let {
                    processIntent(CatalogIntent.SetActiveCategory(it))
                }
                settingsRepository.lastSearchQuery.value.takeIf { it.isNotBlank() }?.let {
                    processIntent(CatalogIntent.SetSearchQuery(it))
                }
                settingsRepository.lastSortQuery.value.takeIf { it.isNotBlank() }?.let {
                    processIntent(CatalogIntent.SetSortQuery(it))
                }
            }
        }
    }

    /**
     * Returns the global core schema definitions common to all collectible items.
     *
     * @return List of [FieldDefinition] representing core fields.
     */
    fun getCoreSchema(): List<FieldDefinition> = coreSchemaManager.getCoreSchema()

    private fun setupStateObservers() {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                reduce(CatalogAction.CustomToolsUpdated(tools))
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().collect { cats ->
                reduce(CatalogAction.CategoriesUpdated(cats))
                val currentCat = _state.value.activeCategoryId
                if (currentCat != null && cats.isNotEmpty() && cats.none { it.id == currentCat }) {
                    handleSetActiveCategory(null)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.activeDatabaseName.collect { dbName ->
                reduce(CatalogAction.ActiveDatabaseNameUpdated(dbName.removeSuffix(".db")))
            }
        }
        viewModelScope.launch {
            DatabaseSettingsEventBus.referenceItemEvents.collect {
                refreshTrigger.value += 1
            }
        }
        viewModelScope.launch {
            repository.getReferenceItemsCount(null).collect { count ->
                reduce(CatalogAction.DatabaseTotalItemsUpdated(count))
                if (count == 0L) {
                    resetFiltersIfPresent()
                }
            }
        }
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged().collect { categoryId ->
                val allDynamic = categorySchemaUseCases.getDynamicDetails(categoryId)
                reduce(CatalogAction.DynamicDetailsUpdated(allDynamic))
            }
        }
    }

    private fun setupSearchPipeline() {
        viewModelScope.launch {
            _state.map { Pair(it.searchQuery, it.activeCategoryId) }.distinctUntilChanged()
                .flatMapLatest { (query, categoryId) ->
                    repository.searchReferenceItemsCount(query, categoryId)
                }.collect { count ->
                    reduce(CatalogAction.TotalItemsUpdated(count))
                }
        }

        viewModelScope.launch {
            combine(
                _state.map {
                    SortQueryState(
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
                        repository.searchReferenceItemsPaged(
                            searchState.query, pageSize, offset, searchState.categoryId, searchState.sortQuery,
                        ).firstOrNull() ?: emptyList()
                    Pair(page, newItems)
                }.scan(emptyList<ReferenceItemModel>()) { acc, (page, newItems) ->
                    if (page == 0) newItems else acc + newItems
                }
            }.collect { newItemsList ->
                reduce(CatalogAction.ItemsUpdated(newItemsList))
            }
        }
    }

    /**
     * Dispatches user intents to handle catalog mutations, filtering, pagination, or deletions.
     *
     * @param intent The [CatalogIntent] to process.
     */
    fun processIntent(intent: CatalogIntent) {
        when (intent) {
            is CatalogIntent.SetActiveCategory -> handleSetActiveCategory(intent.categoryId)
            is CatalogIntent.SetSortQuery -> {
                settingsRepository.updateLastSortQuery(intent.query)
                reduce(CatalogAction.SortQuerySet(intent.query))
            }
            is CatalogIntent.SetSearchQuery -> {
                settingsRepository.updateLastSearchQuery(intent.query)
                reduce(CatalogAction.SearchQuerySet(intent.query))
            }
            is CatalogIntent.SetPage -> reduce(CatalogAction.PageSet(intent.page))
            is CatalogIntent.ExecuteTool -> handleExecuteTool(intent.tool, intent.item)
            is CatalogIntent.ExecuteToolOnMultiple -> handleExecuteToolOnMultiple(intent.tool, intent.items)
            is CatalogIntent.LoadVariants ->
                handleLoadVariants(
                    intent.type,
                    intent.sourceId,
                    intent.sourceRef,
                ) { sourceId, sourceRef ->
                    when (intent.type) {
                        VariantType.MAJOR -> variantsRepository?.getMajorVariants(sourceId, sourceRef)
                        VariantType.MINOR -> variantsRepository?.getMinorVariants(sourceId, sourceRef)
                        VariantType.OVERPRINT -> variantsRepository?.getOverprintVariants(sourceId, sourceRef)
                    }
                }
            is CatalogIntent.LoadMajorVariants ->
                handleLoadVariants(
                    VariantType.MAJOR,
                    intent.sourceId,
                    intent.sourceRef,
                ) { sourceId, sourceRef -> variantsRepository?.getMajorVariants(sourceId, sourceRef) }
            is CatalogIntent.LoadMinorVariants ->
                handleLoadVariants(
                    VariantType.MINOR,
                    intent.sourceId,
                    intent.sourceRef,
                ) { sourceId, sourceRef -> variantsRepository?.getMinorVariants(sourceId, sourceRef) }
            is CatalogIntent.LoadOverprintVariants ->
                handleLoadVariants(
                    VariantType.OVERPRINT,
                    intent.sourceId,
                    intent.sourceRef,
                ) { sourceId, sourceRef -> variantsRepository?.getOverprintVariants(sourceId, sourceRef) }
            is CatalogIntent.SaveImage -> handleSaveImage(intent.itemId, intent.imageData)
            is CatalogIntent.DeleteReferenceItem -> handleDeleteReferenceItem(intent.id, intent.onError)
            is CatalogIntent.ExcludeFromView -> {
                val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.appendExclusion(_state.value.searchQuery, intent.itemId)
                processIntent(CatalogIntent.SetSearchQuery(newQuery))
            }
            is CatalogIntent.UndoExcludeFromView -> {
                val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.removeExclusion(_state.value.searchQuery, intent.itemId)
                processIntent(CatalogIntent.SetSearchQuery(newQuery))
            }
            is CatalogIntent.DeleteAllMatchingItems -> handleDeleteAllMatchingItems(intent.onSuccess, intent.onError)
            is CatalogIntent.BulkAddToInventory -> handleBulkAddToInventory(intent.options, intent.onSuccess, intent.onError)
            is CatalogIntent.BulkAddToWishlist -> handleBulkAddToWishlist(intent.onSuccess, intent.onError)
            is CatalogIntent.UpdateCategorySchema -> handleUpdateCategorySchema(intent.newSchema)
            is CatalogIntent.UpdateCategoryInventorySchema -> handleUpdateCategoryInventorySchema(intent.newSchema)
            is CatalogIntent.TriggerReapplySchema -> handleTriggerReapplySchema()
            is CatalogIntent.SaveCategorySchemaAsBlueprint -> handleSaveCategorySchemaAsBlueprint(intent.newSchema, intent.onSuccess)
            is CatalogIntent.SaveCategoryInventorySchemaAsBlueprint ->
                handleSaveCategoryInventorySchemaAsBlueprint(
                    intent.newSchema,
                    intent.onSuccess,
                )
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
                is CatalogAction.ActiveDatabaseNameUpdated -> {
                    resetScrollPositions()
                    currentState.copy(activeDatabaseName = action.dbName)
                }
                is CatalogAction.DatabaseTotalItemsUpdated -> currentState.copy(databaseTotalItems = action.count)
                is CatalogAction.TotalItemsUpdated -> currentState.copy(totalItems = action.count)
                is CatalogAction.ItemsUpdated -> currentState.copy(items = action.items)
                is CatalogAction.ActiveCategorySet -> {
                    resetScrollPositions()
                    currentState.copy(activeCategoryId = action.categoryId, currentPage = 0)
                }
                is CatalogAction.SortQuerySet -> {
                    resetScrollPositions()
                    val sortChips = QueryChipHelper.parseSortChips(action.query)
                    currentState.copy(sortQuery = action.query, sortChips = sortChips, currentPage = 0)
                }
                is CatalogAction.SearchQuerySet -> {
                    resetScrollPositions()
                    val searchChips = QueryChipHelper.parseSearchChips(action.query)
                    currentState.copy(searchQuery = action.query, searchChips = searchChips, currentPage = 0)
                }
                is CatalogAction.PageSet -> currentState.copy(currentPage = action.page)
                is CatalogAction.VariantCacheUpdated ->
                    currentState.copy(variantCache = currentState.variantCache + (action.key to action.list))
                is CatalogAction.DynamicDetailsUpdated -> currentState.copy(dynamicDetails = action.keys)
            }
        }
    }

    /**
     * Retrieves the remembered scroll position for the specified layout mode.
     * If no position has been saved for this mode yet, it falls back to the last active position or (0, 0).
     */
    fun getScrollPosition(layoutMode: LayoutMode): CatalogScrollPosition = scrollPositionsMap[layoutMode] ?: lastActiveScrollPosition

    /**
     * Saves the scroll position (first visible item index and offset) for the specified layout mode.
     */
    fun saveScrollPosition(
        layoutMode: LayoutMode,
        index: Int,
        offset: Int,
    ) {
        val position = CatalogScrollPosition(index.coerceAtLeast(0), offset.coerceAtLeast(0))
        scrollPositionsMap[layoutMode] = position
        lastActiveScrollPosition = position
    }

    /**
     * Clears all remembered scroll positions, resetting them to the top.
     */
    fun resetScrollPositions() {
        scrollPositionsMap.clear()
        lastActiveScrollPosition = CatalogScrollPosition()
    }

    /** Sets the active category filter and resets pagination. */
    fun setActiveCategory(categoryId: String?) = processIntent(CatalogIntent.SetActiveCategory(categoryId))

    /** Sets the active sort query string. */
    fun setSortQuery(query: String) = processIntent(CatalogIntent.SetSortQuery(query))

    /** Sets the active search filter query string. */
    fun setSearchQuery(query: String) = processIntent(CatalogIntent.SetSearchQuery(query))

    /** Navigates to the specified zero-based page index. */
    fun setPage(page: Int) = processIntent(CatalogIntent.SetPage(page))

    private fun handleSetActiveCategory(categoryId: String?) {
        if (_state.value.activeCategoryId != categoryId) {
            settingsRepository.updateLastActiveCategoryId(categoryId ?: "")
            reduce(CatalogAction.ActiveCategorySet(categoryId))
        }
    }

    private fun resetFiltersIfPresent() {
        val s = _state.value
        if (s.searchQuery.isNotEmpty() || s.sortQuery.isNotEmpty() || s.activeCategoryId != null) {
            reduce(CatalogAction.SearchQuerySet(""))
            reduce(CatalogAction.SortQuerySet(""))
            reduce(CatalogAction.ActiveCategorySet(null))
        }
    }

    /** Returns total matching items count for the query within the active category. */
    suspend fun getMatchCount(query: String): Long {
        val categoryId = _state.value.activeCategoryId
        return repository.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
    }

    private fun handleExecuteTool(
        tool: CustomTool,
        item: ReferenceItemModel,
    ) {
        viewModelScope.launch {
            val useCase = executeToolUseCase ?: return@launch
            _state.update { it.copy(runningToolName = tool.name) }
            try {
                val result = useCase.execute(tool, item)
                result.errorMessage?.let { _uiEvents.emit("Error: $it") }
                result.displayMessage?.let { _uiEvents.emit(it) }
                if (result.updatedItem != null) {
                    refreshTrigger.value += 1
                }
            } finally {
                _state.update { it.copy(runningToolName = null) }
            }
        }
    }

    /** Executes a custom tool on an individual reference item. */
    fun executeTool(
        tool: CustomTool,
        item: ReferenceItemModel,
    ) = processIntent(CatalogIntent.ExecuteTool(tool, item))

    private fun handleExecuteToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) {
        viewModelScope.launch {
            val useCase = executeToolUseCase ?: return@launch
            _state.update { it.copy(runningToolName = tool.name) }
            try {
                val result = useCase.executeBulk(tool, items)
                result.errorMessage?.let { _uiEvents.emit("Error: $it") }
                result.displayMessage?.let { _uiEvents.emit(it) }
                if (result.updatedCount > 0) {
                    _uiEvents.emit("Updated ${result.updatedCount} items")
                    refreshTrigger.value += 1
                }
            } finally {
                _state.update { it.copy(runningToolName = null) }
            }
        }
    }

    /** Executes a custom tool in bulk across a collection of reference items. */
    fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) = processIntent(CatalogIntent.ExecuteToolOnMultiple(tool, items))

    /** Returns autocomplete field value suggestions for a query. */
    suspend fun getFieldSuggestions(
        field: String,
        queryString: String,
    ): List<String> {
        val categoryId = _state.value.activeCategoryId
        return repository.getFieldSuggestions(field, queryString, categoryId)
    }

    private fun handleLoadVariants(
        type: VariantType,
        sourceId: String,
        sourceRef: String,
        flowProvider: (String, String) -> Flow<List<ReferenceItemModel>>?,
    ) {
        val key = type.cacheKey(sourceId, sourceRef)
        if (_state.value.variantCache.containsKey(key)) return
        viewModelScope.launch {
            flowProvider(sourceId, sourceRef)?.collect { list ->
                reduce(CatalogAction.VariantCacheUpdated(key, list))
            }
        }
    }

    /** Loads variants of the specified [type] for an item. */
    fun loadVariants(
        type: VariantType,
        sourceId: String,
        sourceRef: String,
    ) = processIntent(CatalogIntent.LoadVariants(type, sourceId, sourceRef))

    /** Loads major variants for an item. */
    fun loadMajorVariants(
        sourceId: String,
        sourceRef: String,
    ) = loadVariants(VariantType.MAJOR, sourceId, sourceRef)

    /** Loads minor variants for an item. */
    fun loadMinorVariants(
        sourceId: String,
        sourceRef: String,
    ) = loadVariants(VariantType.MINOR, sourceId, sourceRef)

    /** Loads overprint variants for an item. */
    fun loadOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ) = loadVariants(VariantType.OVERPRINT, sourceId, sourceRef)

    private fun handleDeleteAllMatchingItems(
        onSuccess: (() -> Unit)?,
        onError: ((String) -> Unit)?,
    ) {
        val catId = _state.value.activeCategoryId ?: return
        val query = _state.value.searchQuery
        viewModelScope.launch {
            try {
                deleteCatalogItemsUseCase.deleteAllMatching(catId, query)
                refreshTrigger.value += 1
                onSuccess?.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke("Cannot delete some items: they are currently in your inventory.")
            }
        }
    }

    /** Deletes all items matching current active filter query in the active category. */
    fun deleteAllMatchingItems(
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.DeleteAllMatchingItems(onSuccess, onError))

    private fun handleBulkAddToInventory(
        options: BulkAddToInventoryOptions,
        onSuccess: (() -> Unit)?,
        onError: ((String) -> Unit)?,
    ) {
        val catId = _state.value.activeCategoryId ?: return
        val query = _state.value.searchQuery
        val invRepo = inventoryRepository ?: return
        viewModelScope.launch {
            try {
                val allItems = repository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, catId).firstOrNull() ?: emptyList()
                if (allItems.isEmpty()) {
                    onSuccess?.invoke()
                    return@launch
                }
                val inventoryItems =
                    allItems.map { refItem ->
                        InventoryItemModel(
                            id = "inv_" + generateUuidString(),
                            referenceItemId = refItem.id,
                            conditionId = options.conditionId,
                            status = options.status,
                            purchasePrice = options.purchasePrice,
                            acquisitionDate = options.acquisitionDate?.takeIf { it.isNotBlank() },
                            customAttributes = "{}",
                            currentValue = options.currentValue,
                            acquiredFrom = options.acquiredFrom?.takeIf { it.isNotBlank() },
                            locationQuantities =
                                if (!options.locationId.isNullOrBlank()) {
                                    listOf(
                                        InventoryItemLocationQuantityModel(
                                            locationId = options.locationId,
                                            locationName = null,
                                            quantity = options.quantity.coerceAtLeast(1),
                                        ),
                                    )
                                } else {
                                    emptyList()
                                },
                        )
                    }
                invRepo.insertInventoryItems(inventoryItems)
                refreshTrigger.value += 1
                onSuccess?.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to add items to inventory")
            }
        }
    }

    private fun handleBulkAddToWishlist(
        onSuccess: (() -> Unit)?,
        onError: ((String) -> Unit)?,
    ) {
        val catId = _state.value.activeCategoryId ?: return
        val query = _state.value.searchQuery
        val invRepo = inventoryRepository ?: return
        viewModelScope.launch {
            try {
                val allItems = repository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, catId).firstOrNull() ?: emptyList()
                if (allItems.isEmpty()) {
                    onSuccess?.invoke()
                    return@launch
                }
                val inventoryItems =
                    allItems.map { refItem ->
                        InventoryItemModel(
                            id = "inv_" + generateUuidString(),
                            referenceItemId = refItem.id,
                            conditionId = null,
                            status = InventoryStatus.WANTED,
                            purchasePrice = null,
                            acquisitionDate = null,
                            customAttributes = "{}",
                            locationQuantities = emptyList(),
                        )
                    }
                invRepo.insertInventoryItems(inventoryItems)
                refreshTrigger.value += 1
                onSuccess?.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to add items to wishlist")
            }
        }
    }

    /** Adds all items matching current active filter query to inventory with the specified options. */
    fun bulkAddToInventory(
        options: BulkAddToInventoryOptions,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.BulkAddToInventory(options, onSuccess, onError))

    /** Adds all items matching current active filter query to inventory at the specified location. */
    fun bulkAddToInventory(
        locationId: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) = bulkAddToInventory(BulkAddToInventoryOptions(locationId = locationId), onSuccess, onError)

    /** Adds all items matching current active filter query to the user's wishlist. */
    fun bulkAddToWishlist(
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.BulkAddToWishlist(onSuccess, onError))

    /** Exports current catalog search results to CSV format. */
    suspend fun exportCsv(): String? {
        val catId = _state.value.activeCategoryId ?: return null
        return exportUseCases?.exportCsv(catId, _state.value.searchQuery, _state.value.sortQuery)
    }

    /** Exports current catalog search results to JSON format. */
    suspend fun exportJson(includeImages: Boolean = true): String? {
        val catId = _state.value.activeCategoryId ?: return null
        return exportUseCases?.exportJson(catId, _state.value.searchQuery, _state.value.sortQuery, includeImages)
    }

    private fun handleSaveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        viewModelScope.launch {
            try {
                imageManagementUseCases?.saveImage(itemId, imageData)
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Saves a newly dropped or selected image for a reference item. */
    fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) = processIntent(CatalogIntent.SaveImage(itemId, imageData))

    /** Loads raw image binary blob data by its hash or identifier. */
    suspend fun loadImageBlob(id: String): ByteArray? = imageRepository?.getImageBlob(id)

    private fun handleDeleteReferenceItem(
        id: String,
        onError: ((String) -> Unit)?,
    ) {
        viewModelScope.launch {
            try {
                deleteCatalogItemsUseCase.deleteReferenceItem(id)
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke("Cannot delete item: it is currently in your inventory.")
            }
        }
    }

    /** Deletes an individual reference item from the catalog. */
    fun deleteReferenceItem(
        id: String,
        onError: ((String) -> Unit)? = null,
    ) = processIntent(CatalogIntent.DeleteReferenceItem(id, onError))

    /** Retrieves json keys present in items that are not in the active category schema. */
    suspend fun getOrphanKeys(): List<String> = categorySchemaUseCases.getOrphanKeys(_state.value.activeCategoryId)

    /** Retrieves the active category's field definitions list. */
    fun getCategorySchema(): List<FieldDefinition> = categorySchemaUseCases.getCategorySchema(_state.value.activeCategoryId)

    private fun handleUpdateCategorySchema(newSchema: List<FieldDefinition>) {
        categorySchemaUseCases.updateCategorySchema(_state.value.activeCategoryId, newSchema)
    }

    /** Updates the schema definition of the active category. */
    fun updateCategorySchema(newSchema: List<FieldDefinition>) = processIntent(CatalogIntent.UpdateCategorySchema(newSchema))

    private fun handleTriggerReapplySchema() {
        viewModelScope.launch {
            categorySchemaUseCases.triggerReapplySchema(_state.value.activeCategoryId)
        }
    }

    /** Reapplies the current category schema across existing items. */
    fun triggerReapplySchema() = processIntent(CatalogIntent.TriggerReapplySchema)

    private fun handleSaveCategorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            categorySchemaUseCases.saveCategorySchemaAsBlueprint(_state.value.activeCategoryId, newSchema)
            delay(100)
            onSuccess()
        }
    }

    /** Persists the active category schema as a reusable layout blueprint. */
    fun saveCategorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) = processIntent(CatalogIntent.SaveCategorySchemaAsBlueprint(newSchema, onSuccess))

    /** Retrieves the active category's inventory field definitions list. */
    fun getInventorySchema(): List<FieldDefinition> = categorySchemaUseCases.getInventorySchema(_state.value.activeCategoryId)

    /** Suggests category-specific inventory fields based on the active category. */
    fun getSuggestedInventoryFields(): List<String> = categorySchemaUseCases.getSuggestedInventoryFields(_state.value.activeCategoryId)

    private fun handleUpdateCategoryInventorySchema(newSchema: List<FieldDefinition>) {
        categorySchemaUseCases.updateInventorySchema(_state.value.activeCategoryId, newSchema)
    }

    /** Updates the inventory schema definition of the active category. */
    fun updateCategoryInventorySchema(newSchema: List<FieldDefinition>) =
        processIntent(CatalogIntent.UpdateCategoryInventorySchema(newSchema))

    private fun handleSaveCategoryInventorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            categorySchemaUseCases.saveInventorySchemaAsBlueprint(_state.value.activeCategoryId, newSchema)
            delay(100)
            onSuccess()
        }
    }

    /** Persists the active category inventory schema as a reusable layout blueprint. */
    fun saveCategoryInventorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) = processIntent(CatalogIntent.SaveCategoryInventorySchemaAsBlueprint(newSchema, onSuccess))
}
