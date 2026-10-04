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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.domain.query.SortExpr
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator
import org.edranor.omnix.feature.catalog.presentation.QueryFilterCoordinator
import org.edranor.omnix.feature.catalog.presentation.QueryFilterState
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.ui.components.extractCountryToken
import org.edranor.omnix.ui.components.extractSectionToken
import org.edranor.omnix.ui.components.findActiveCountry
import org.edranor.omnix.ui.components.findActiveSection
import org.edranor.omnix.ui.components.removeCountryFilter
import org.edranor.omnix.ui.components.removeSectionFilter
import org.edranor.omnix.ui.components.removeSetFilter

/**
 * UI state for the inventory item list screen.
 *
 * @property searchQuery Full-text and column-based search query string.
 * @property currentPage Active pagination page offset (0-indexed).
 * @property categories All available category definitions.
 * @property activeCategoryId ID of the currently active category filter.
 * @property selectedCountryId ID of the currently active country filter, or null if all countries.
 * @property selectedSectionId ID of the currently active catalog section filter, or null if all sections.
 * @property catalogSections Available catalog sections for the active category and country.
 * @property countries Available countries for filtering.
 * @property sortQuery Order-by clause for sorting results.
 * @property refreshTrigger Monotonically increasing counter to trigger query re-executions.
 * @property dynamicDetails Discovered dynamic schema attribute keys across items in the active category.
 * @property activeDatabaseName Name of the active SQLite database without extension.
 * @property sortChips Parsed sort expression chips for visual rendering.
 * @property searchChips Parsed search filter chips for visual rendering.
 * @property customTools List of custom tools available for inventory actions.
 * @property runningToolName Name of the custom tool currently executing, or null if idle.
 */
data class InventoryListViewState(
    val searchQuery: String = "",
    val currentPage: Int = 0,
    val categories: List<CategoryModel> = emptyList(),
    val activeCategoryId: String? = null,
    val selectedCountryId: String? = null,
    val selectedSectionId: String? = null,
    val catalogSections: List<CatalogSectionModel> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val sortQuery: String = "",
    val refreshTrigger: Int = 0,
    val dynamicDetails: List<String> = emptyList(),
    val activeDatabaseName: String = "",
    val sortChips: List<SortExpr> = emptyList(),
    val searchChips: List<Any> = emptyList(),
    val customTools: List<CustomTool> = emptyList(),
    val runningToolName: String? = null,
)

/**
 * ViewModel managing the inventory list display, filtering, pagination, dataset saving, and exporting.
 *
 * @param repository Repository for querying physical inventory items.
 * @param categoriesRepository Repository for category management.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param settingsRepository Repository managing active database settings.
 * @param coreSchemaManager Manager resolving core schema fields and rules.
 * @param exporter Optional exporter for generating CSV, HTML, and Markdown reports.
 * @param categorySchemaUseCases Use case coordinator for category schema management.
 * @param customToolsManager Manager of configured custom tools.
 * @param imageRepository Optional repository for querying image blobs.
 * @param queryFilterCoordinator Coordinator managing search, sort, and category filtering.
 * @param customToolActionCoordinator Coordinator managing custom tool execution workflows.
 * @param savedDatasetsRepository Optional repository for managing saved datasets.
 * @param setRepository Optional repository for querying collectible sets.
 * @param countriesRepository Optional repository for querying countries.
 * @param catalogSectionRepository Optional repository for querying catalog sections.
 * @param sectionResolutionEngine Engine for resolving collectible set section memberships.
 */
class InventoryListViewModel(
    private val repository: InventoryRepository,
    private val categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: SettingsRepository,
    private val coreSchemaManager: CoreSchemaManager,
    private val exporter: org.edranor.omnix.exporter.InventoryExporter? = null,
    private val categorySchemaUseCases: CategorySchemaUseCases =
        CategorySchemaUseCases(categoriesRepository, coreSchemaManager, referenceItemsRepository),
    private val customToolsManager: CustomToolsManager? = null,
    imageRepository: ImageRepository? = null,
    private val queryFilterCoordinator: QueryFilterCoordinator =
        QueryFilterCoordinator(settingsRepository),
    private val customToolActionCoordinator: CustomToolActionCoordinator? = null,
    savedDatasetsRepository: SavedDatasetsRepository? = null,
    setRepository: CollectibleSetRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
) : ViewModel() {
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: SavedDatasetsRepository? = savedDatasetsRepository
    private val setRepository: CollectibleSetRepository? = setRepository

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents: SharedFlow<String> = _uiEvents.asSharedFlow()

    private val _state = MutableStateFlow(InventoryListViewState())

    /**
     * Observable state flow representing current inventory list UI state.
     */
    val state: StateFlow<InventoryListViewState> = _state.asStateFlow()

    val collectibleSets: StateFlow<List<CollectibleSetModel>> =
        _state
            .map { it.activeCategoryId }
            .distinctUntilChanged()
            .flatMapLatest { catId ->
                if (catId != null) {
                    setRepository?.getSetsByCategory(catId) ?: flowOf(emptyList())
                } else {
                    setRepository?.getAllSets() ?: flowOf(emptyList())
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val locations: StateFlow<List<LocationModel>> =
        _state.map { it.activeCategoryId }
            .distinctUntilChanged()
            .flatMapLatest { catId ->
                if (catId != null) {
                    repository.getLocationViewsByCategoryId(catId)
                } else {
                    repository.getAllLocationViews()
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val pageSize = 50L

    /**
     * Observable state flow representing the total count of inventory items in the active database.
     */
    val databaseTotalItems: StateFlow<Long> =
        _state.map { it.refreshTrigger }
            .distinctUntilChanged()
            .flatMapLatest {
                flow {
                    val count = repository.searchInventoryItemsCount("", null)
                    emit(count)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    /**
     * Flow of saved datasets for the currently active category.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>> =
        _state.map { it.activeCategoryId }.filterNotNull().distinctUntilChanged().flatMapLatest { categoryId ->
            savedDatasetsRepository?.getSavedDatasets(categoryId, listOf("CATALOG", "INVENTORY")) ?: flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            categoriesRepository.getAllCategories().collect { cats ->
                _state.value = _state.value.copy(categories = cats)
                if (_state.value.activeCategoryId == null && cats.isNotEmpty()) {
                    processIntent(
                        org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.SetActiveCategory(cats.first().id),
                    )
                }
            }
        }
        viewModelScope.launch {
            countriesRepository?.getAllCountries(limit = 1000, offset = 0)?.collect { countryList ->
                _state.update { it.copy(countries = countryList) }
            }
        }
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                _state.map { it.selectedCountryId }.distinctUntilChanged(),
            ) { catId, countryId -> catId to countryId }
                .flatMapLatest { (catId, countryId) ->
                    when {
                        countryId != null && catId != null ->
                            catalogSectionRepository?.getSectionsByCountryAndCategory(countryId, catId) ?: flowOf(emptyList())
                        catId != null ->
                            catalogSectionRepository?.getSectionsByCategory(catId) ?: flowOf(emptyList())
                        else ->
                            catalogSectionRepository?.getAllSections() ?: flowOf(emptyList())
                    }
                }.collect { sections ->
                    _state.update { it.copy(catalogSections = sections) }
                }
        }
        viewModelScope.launch {
            settingsRepository.activeDatabaseName.collect { dbName ->
                _state.update { it.copy(activeDatabaseName = dbName.removeSuffix(".db")) }
            }
        }
        viewModelScope.launch {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.referenceItemEvents.collect {
                _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
            }
        }
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged().collect { categoryId ->
                val keys = if (categoryId != null) referenceItemsRepository.getDistinctDetailKeys(categoryId) else emptyList()
                processIntent(org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel.Intent.DynamicDetailsDiscovered(keys))
            }
        }
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                _state.update { it.copy(customTools = tools) }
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
            savedDatasetsRepository?.saveDataset(categoryId, name, query, sortQuery)
        }
    }

    /**
     * Deletes a saved dataset by its identifier.
     *
     * @param id Identifier of the dataset to delete.
     */
    fun deleteDataset(id: String) {
        viewModelScope.launch {
            savedDatasetsRepository?.deleteDataset(id)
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
            savedDatasetsRepository?.updateDataset(id, query, sortQuery)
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
            savedDatasetsRepository?.renameDataset(id, newName)
        }
    }

    /**
     * Serializes saved datasets (optionally filtered by [datasetIds]) into a JSON bundle string.
     */
    suspend fun exportDatasetsJson(datasetIds: Set<String>? = null): String {
        val categoryId = _state.value.activeCategoryId
        val allDatasets =
            if (categoryId != null) {
                savedDatasetsRepository?.getDatasetsByCategory(categoryId) ?: emptyList()
            } else {
                savedDatasetsRepository?.getAllDatasets() ?: emptyList()
            }
        val datasets =
            if (datasetIds != null) {
                allDatasets.filter { it.id in datasetIds }
            } else {
                allDatasets
            }
        val exportModels =
            datasets.map { ds ->
                org.edranor.omnix.exporter.SavedDatasetExportModel(
                    id = ds.id,
                    categoryId = ds.categoryId,
                    name = ds.name,
                    queryString = ds.queryString,
                    sortQuery = ds.sortQuery,
                    target = ds.target,
                    createdAt = ds.createdAt,
                )
            }
        val bundle = org.edranor.omnix.exporter.SavedDatasetsExportBundle(datasets = exportModels)
        return kotlinx.serialization.json.Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }.encodeToString(org.edranor.omnix.exporter.SavedDatasetsExportBundle.serializer(), bundle)
    }

    /**
     * Deserializes a JSON string containing either [SavedDatasetsExportBundle] or [OmnixExportData],
     * and persists the datasets into SQLite.
     */
    suspend fun importDatasetsJson(jsonContent: String): Int {
        val clean = jsonContent.replace("\uFEFF", "")
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val datasetsToImport =
            try {
                val bundle = json.decodeFromString<org.edranor.omnix.exporter.SavedDatasetsExportBundle>(clean)
                bundle.datasets
            } catch (_: Exception) {
                try {
                    val exportData = json.decodeFromString<org.edranor.omnix.exporter.OmnixExportData>(clean)
                    exportData.datasets ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
            }
        val activeCat = _state.value.activeCategoryId
        var count = 0
        for (ds in datasetsToImport) {
            val targetCat = activeCat ?: ds.categoryId
            savedDatasetsRepository?.upsertDataset(
                id = ds.id,
                categoryId = targetCat,
                name = ds.name,
                queryString = ds.queryString,
                sortQuery = ds.sortQuery,
                target = ds.target,
                createdAt = ds.createdAt,
            )
            count++
        }
        return count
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
                    try {
                        repository.searchInventoryItemsPaged(
                            queryState.query,
                            pageSize,
                            offset,
                            queryState.categoryId,
                            queryState.sortQuery,
                        )
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiEvents.emit("Error loading inventory: ${e.message}")
                        emptyList<InventoryItemDetailsModel>()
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
        return try {
            repository.searchInventoryItemsCount(query, categoryId)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiEvents.emit("Error counting inventory: ${e.message}")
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

        /** Updates category schema definitions for the active category. */
        data class UpdateCategorySchema(val newSchema: List<FieldDefinition>) : Intent

        /** Updates category inventory schema definitions for the active category. */
        data class UpdateCategoryInventorySchema(val newSchema: List<FieldDefinition>) : Intent

        /** Persists the current category schema as blueprint. */
        data class SaveCategorySchemaAsBlueprint(val newSchema: List<FieldDefinition>, val onSuccess: () -> Unit = {}) : Intent

        /** Persists the current category inventory schema as blueprint. */
        data class SaveCategoryInventorySchemaAsBlueprint(val newSchema: List<FieldDefinition>, val onSuccess: () -> Unit = {}) : Intent

        /** Reapplies the current category schema across existing items. */
        data object TriggerReapplySchema : Intent

        /** Sets the active country filter. */
        data class SelectCountry(val country: CountryModel?) : Intent

        /** Sets the active catalog section filter. */
        data class SelectSection(val section: CatalogSectionModel?) : Intent

        /** Deletes an individual inventory item by ID. */
        data class DeleteInventoryItem(
            val id: String,
            val onSuccess: (() -> Unit)? = null,
            val onError: ((String) -> Unit)? = null,
        ) : Intent

        /** Excludes a specific item from view by adding it to query exclusion. */
        data class ExcludeFromView(val itemId: String) : Intent

        /** Undoes exclusion of a specific item from view. */
        data class UndoExcludeFromView(val itemId: String) : Intent

        /** Deletes all inventory items matching the current filter. */
        data class DeleteAllMatchingItems(val onSuccess: (() -> Unit)? = null, val onError: ((String) -> Unit)? = null) : Intent

        /** Updates status for all matching inventory items in bulk. */
        data class BulkUpdateStatus(
            val status: InventoryStatus,
            val onSuccess: (() -> Unit)? = null,
            val onError: ((String) -> Unit)? = null,
        ) : Intent

        /** Transfers all matching inventory items to a target location in bulk. */
        data class BulkUpdateLocation(
            val locationId: String,
            val onSuccess: (() -> Unit)? = null,
            val onError: ((String) -> Unit)? = null,
        ) : Intent

        /** Executes a custom tool on an individual reference item. */
        data class ExecuteTool(val tool: CustomTool, val item: ReferenceItemModel) : Intent

        /** Executes a custom tool in bulk across reference items. */
        data class ExecuteToolOnMultiple(val tool: CustomTool, val items: List<ReferenceItemModel>) : Intent
    }

    /**
     * Internal actions for state reductions within [InventoryListViewModel].
     */
    sealed interface Action {
        /** Updates search query in state. */
        data class SearchQueryUpdated(
            val query: String,
            val searchChips: List<Any> = emptyList(),
        ) : Action

        /** Updates page offset in state. */
        data class PageUpdated(val page: Int) : Action

        /** Updates active category ID in state. */
        data class ActiveCategoryUpdated(val categoryId: String?) : Action

        /** Updates sort query in state. */
        data class SortQueryUpdated(
            val query: String,
            val sortChips: List<SortExpr> = emptyList(),
        ) : Action

        /** Increments refresh trigger counter in state. */
        data object Refreshed : Action

        /** Updates dynamic detail keys in state. */
        data class DynamicDetailsDiscovered(val keys: List<String>) : Action

        /** Updates selected country ID in state. */
        data class CountrySelected(val countryId: String?) : Action

        /** Updates selected section ID in state. */
        data class SectionSelected(val sectionId: String?) : Action
    }

    /**
     * Sets the active country filter, resetting section and set cascading selections.
     */
    fun selectCountry(country: CountryModel?) = processIntent(Intent.SelectCountry(country))

    /**
     * Sets the active catalog section filter, resetting set cascading selections.
     */
    fun selectSection(section: CatalogSectionModel?) = processIntent(Intent.SelectSection(section))

    /** Persists a catalog section and selects it. */
    fun saveSection(section: CatalogSectionModel) {
        viewModelScope.launch {
            val repo = catalogSectionRepository ?: return@launch
            val savedId = repo.saveSection(section)
            selectSection(section.copy(id = savedId))
        }
    }

    private fun handleSelectCountry(country: CountryModel?) {
        val newCountryId = country?.id
        val currentQuery = _state.value.searchQuery
        var newQuery = removeSetFilter(removeSectionFilter(removeCountryFilter(currentQuery)))
        if (country != null) {
            val countryToken = "country:\"${country.name}\""
            newQuery = if (newQuery.isBlank()) countryToken else "$newQuery AND $countryToken"
        }
        _state.value = reduce(_state.value, Action.CountrySelected(newCountryId))
        _state.value = reduce(_state.value, Action.SectionSelected(null))
        processIntent(Intent.SetSearchQuery(newQuery))
    }

    private fun handleSelectSection(section: CatalogSectionModel?) {
        val newSectionId = section?.id
        val currentQuery = _state.value.searchQuery
        var newQuery = removeSetFilter(removeSectionFilter(currentQuery))
        if (section != null) {
            val sectionToken = "section:\"${section.name}\""
            newQuery = if (newQuery.isBlank()) sectionToken else "$newQuery AND $sectionToken"
        }
        _state.value = reduce(_state.value, Action.SectionSelected(newSectionId))
        processIntent(Intent.SetSearchQuery(newQuery))
    }

    private fun handleSetActiveCategory(categoryId: String?) {
        if (_state.value.activeCategoryId != categoryId) {
            val currentQuery = _state.value.searchQuery
            val cleanedQuery = removeSetFilter(removeSectionFilter(removeCountryFilter(currentQuery)))
            _state.value =
                reduce(_state.value, Action.ActiveCategoryUpdated(categoryId)).copy(
                    selectedCountryId = null,
                    selectedSectionId = null,
                )
            if (cleanedQuery != currentQuery) {
                processIntent(Intent.SetSearchQuery(cleanedQuery))
            }
        }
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
            is Intent.SetActiveCategory -> handleSetActiveCategory(intent.categoryId)
            is Intent.SelectCountry -> handleSelectCountry(intent.country)
            is Intent.SelectSection -> handleSelectSection(intent.section)
            is Intent.SetSortQuery -> _state.value = reduce(_state.value, Action.SortQueryUpdated(intent.query))
            is Intent.Refresh -> _state.value = reduce(_state.value, Action.Refreshed)
            is Intent.SaveDataset -> saveDataset(intent.name, intent.query, intent.sortQuery)
            is Intent.DeleteDataset -> deleteDataset(intent.id)
            is Intent.UpdateDataset -> updateDataset(intent.id, intent.query, intent.sortQuery)
            is Intent.RenameDataset -> renameDataset(intent.id, intent.newName)
            is Intent.DynamicDetailsDiscovered -> _state.value = reduce(_state.value, Action.DynamicDetailsDiscovered(intent.keys))
            is Intent.UpdateCategorySchema -> handleUpdateCategorySchema(intent.newSchema)
            is Intent.UpdateCategoryInventorySchema -> handleUpdateCategoryInventorySchema(intent.newSchema)
            is Intent.TriggerReapplySchema -> handleTriggerReapplySchema()
            is Intent.SaveCategorySchemaAsBlueprint -> handleSaveCategorySchemaAsBlueprint(intent.newSchema, intent.onSuccess)
            is Intent.SaveCategoryInventorySchemaAsBlueprint ->
                handleSaveCategoryInventorySchemaAsBlueprint(
                    intent.newSchema,
                    intent.onSuccess,
                )
            is Intent.DeleteInventoryItem -> deleteInventoryItem(intent.id, intent.onSuccess, intent.onError)
            is Intent.ExcludeFromView -> {
                val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.appendExclusion(_state.value.searchQuery, intent.itemId)
                processIntent(Intent.SetSearchQuery(newQuery))
            }
            is Intent.UndoExcludeFromView -> {
                val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.removeExclusion(_state.value.searchQuery, intent.itemId)
                processIntent(Intent.SetSearchQuery(newQuery))
            }
            is Intent.DeleteAllMatchingItems -> deleteAllMatchingItems(intent.onSuccess, intent.onError)
            is Intent.BulkUpdateStatus -> bulkUpdateStatus(intent.status, intent.onSuccess, intent.onError)
            is Intent.BulkUpdateLocation -> bulkUpdateLocation(intent.locationId, intent.onSuccess, intent.onError)
            is Intent.ExecuteTool -> executeTool(intent.tool, intent.item)
            is Intent.ExecuteToolOnMultiple -> executeToolOnMultiple(intent.tool, intent.items)
        }
    }

    private fun InventoryListViewState.toQueryFilterState() =
        QueryFilterState(
            searchQuery = searchQuery,
            sortQuery = sortQuery,
            activeCategoryId = activeCategoryId,
            currentPage = currentPage,
            searchChips = searchChips,
            sortChips = sortChips,
        )

    private fun InventoryListViewState.applyQueryFilter(filter: QueryFilterState) =
        copy(
            searchQuery = filter.searchQuery,
            sortQuery = filter.sortQuery,
            activeCategoryId = filter.activeCategoryId,
            currentPage = filter.currentPage,
            searchChips = filter.searchChips,
            sortChips = filter.sortChips,
        )

    private fun reduce(
        state: InventoryListViewState,
        action: Action,
    ): InventoryListViewState {
        return when (action) {
            is Action.SearchQueryUpdated -> {
                val filter =
                    queryFilterCoordinator.onSearchQueryUpdated(
                        state.toQueryFilterState(),
                        action.query,
                        persist = false,
                    )
                val activeCountry = findActiveCountry(state.countries, action.query)
                val activeSection = findActiveSection(state.catalogSections, action.query)
                state.applyQueryFilter(filter).copy(
                    selectedCountryId = activeCountry?.id ?: (if (extractCountryToken(action.query) == null) null else state.selectedCountryId),
                    selectedSectionId = activeSection?.id ?: (if (extractSectionToken(action.query) == null) null else state.selectedSectionId),
                )
            }
            is Action.PageUpdated -> {
                val filter =
                    queryFilterCoordinator.onPageUpdated(
                        state.toQueryFilterState(),
                        action.page,
                    )
                state.applyQueryFilter(filter)
            }
            is Action.ActiveCategoryUpdated -> {
                val filter =
                    queryFilterCoordinator.onActiveCategoryUpdated(
                        state.toQueryFilterState(),
                        action.categoryId,
                        persist = false,
                    )
                state.applyQueryFilter(filter)
            }
            is Action.SortQueryUpdated -> {
                val filter =
                    queryFilterCoordinator.onSortQueryUpdated(
                        state.toQueryFilterState(),
                        action.query,
                        persist = false,
                    )
                state.applyQueryFilter(filter)
            }
            is Action.Refreshed -> state.copy(refreshTrigger = state.refreshTrigger + 1)
            is Action.DynamicDetailsDiscovered -> state.copy(dynamicDetails = action.keys)
            is Action.CountrySelected -> state.copy(selectedCountryId = action.countryId)
            is Action.SectionSelected -> state.copy(selectedSectionId = action.sectionId)
        }
    }

    /**
     * Loads the raw byte array of an image from the repository by its ID.
     *
     * @param id Identifier of the image record.
     * @return Byte array containing image data, or null if not found.
     */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return imageRepository?.getImageBlob(id)
    }

    private suspend fun getAllItemsForExport(): List<InventoryItemDetailsModel> {
        val catId = _state.value.activeCategoryId ?: return emptyList()
        val query = _state.value.searchQuery
        val sort = _state.value.sortQuery
        val limit = Long.MAX_VALUE

        return try {
            repository.searchInventoryItemsPaged(query, limit, 0, catId, sort)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiEvents.emit("Error exporting inventory: ${e.message}")
            emptyList()
        }
    }

    /**
     * Returns all inventory item details currently matching filters and search query.
     */
    suspend fun getAllMatchingItems(): List<InventoryItemDetailsModel> = getAllItemsForExport()

    /**
     * Deletes a single inventory item by ID.
     */
    fun deleteInventoryItem(
        id: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                repository.deleteInventoryItem(id)
                _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
                _uiEvents.emit("Item deleted")
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to delete item")
            }
        }
    }

    /**
     * Deletes all inventory items matching the current filter.
     */
    fun deleteAllMatchingItems(
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                val allItems = getAllItemsForExport()
                if (allItems.isNotEmpty()) {
                    val ids = allItems.map { it.inventoryItem.id }
                    repository.deleteInventoryItems(ids)
                    _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
                    _uiEvents.emit("Removed ${ids.size} items")
                }
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to delete items")
            }
        }
    }

    /**
     * Updates status for all items matching the current filter in bulk.
     */
    fun bulkUpdateStatus(
        status: InventoryStatus,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                val allItems = getAllItemsForExport()
                if (allItems.isNotEmpty()) {
                    val ids = allItems.map { it.inventoryItem.id }
                    repository.updateInventoryItemsStatus(ids, status)
                    _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
                    _uiEvents.emit("Updated status for ${ids.size} items")
                }
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to update status")
            }
        }
    }

    /**
     * Transfers all items matching the current filter to a target location in bulk.
     */
    fun bulkUpdateLocation(
        locationId: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                val allItems = getAllItemsForExport()
                if (allItems.isNotEmpty()) {
                    val ids = allItems.map { it.inventoryItem.id }
                    repository.updateInventoryItemsLocation(ids, locationId)
                    _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
                    _uiEvents.emit("Transferred ${ids.size} items to location")
                }
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to transfer location")
            }
        }
    }

    /**
     * Executes a custom tool on an individual reference item.
     */
    fun executeTool(
        tool: CustomTool,
        item: ReferenceItemModel,
    ) {
        viewModelScope.launch {
            val coordinator = customToolActionCoordinator ?: return@launch
            val updated =
                coordinator.executeTool(
                    tool = tool,
                    item = item,
                    onStatusChange = { runningName -> _state.update { it.copy(runningToolName = runningName) } },
                    onMessage = { msg -> _uiEvents.emit(msg) },
                )
            if (updated) {
                _uiEvents.emit("Updated item")
                _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
            }
        }
    }

    /**
     * Executes a custom tool in bulk across a collection of reference items.
     */
    fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) {
        viewModelScope.launch {
            val coordinator = customToolActionCoordinator ?: return@launch
            val updated =
                coordinator.executeToolOnMultiple(
                    tool = tool,
                    items = items,
                    onStatusChange = { runningName -> _state.update { it.copy(runningToolName = runningName) } },
                    onMessage = { msg -> _uiEvents.emit(msg) },
                )
            if (updated) {
                _state.value = _state.value.copy(refreshTrigger = _state.value.refreshTrigger + 1)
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
        return referenceItemsRepository.getFieldSuggestions(field, query, catId)
    }

    /**
     * Retrieves json keys present in items that are not in the active category schema.
     */
    suspend fun getOrphanKeys(): List<String> = categorySchemaUseCases.getOrphanKeys(_state.value.activeCategoryId)

    /**
     * Retrieves the active category's field definitions list.
     */
    fun getCategorySchema(): List<FieldDefinition> = categorySchemaUseCases.getCategorySchema(_state.value.activeCategoryId)

    private fun handleUpdateCategorySchema(newSchema: List<FieldDefinition>) {
        categorySchemaUseCases.updateCategorySchema(_state.value.activeCategoryId, newSchema)
    }

    /**
     * Updates the schema definition of the active category.
     *
     * @param newSchema New list of field definitions.
     */
    fun updateCategorySchema(newSchema: List<FieldDefinition>) = processIntent(Intent.UpdateCategorySchema(newSchema))

    private fun handleTriggerReapplySchema() {
        viewModelScope.launch {
            categorySchemaUseCases.triggerReapplySchema(_state.value.activeCategoryId)
        }
    }

    /**
     * Reapplies the current category schema across existing items.
     */
    fun triggerReapplySchema() = processIntent(Intent.TriggerReapplySchema)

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

    /**
     * Persists the active category schema as a reusable layout blueprint.
     *
     * @param newSchema Field definitions to persist.
     * @param onSuccess Callback triggered upon successful persistence.
     */
    fun saveCategorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) = processIntent(Intent.SaveCategorySchemaAsBlueprint(newSchema, onSuccess))

    /**
     * Retrieves the active category's inventory field definitions list.
     */
    fun getInventorySchema(): List<FieldDefinition> = categorySchemaUseCases.getInventorySchema(_state.value.activeCategoryId)

    /**
     * Suggests category-specific inventory fields based on the active category.
     */
    fun getSuggestedInventoryFields(): List<String> = categorySchemaUseCases.getSuggestedInventoryFields(_state.value.activeCategoryId)

    private fun handleUpdateCategoryInventorySchema(newSchema: List<FieldDefinition>) {
        categorySchemaUseCases.updateInventorySchema(_state.value.activeCategoryId, newSchema)
    }

    /**
     * Updates the inventory schema definition of the active category.
     *
     * @param newSchema New list of field definitions.
     */
    fun updateCategoryInventorySchema(newSchema: List<FieldDefinition>) {
        processIntent(Intent.UpdateCategoryInventorySchema(newSchema))
    }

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

    /**
     * Persists the active category inventory schema as a reusable layout blueprint.
     *
     * @param newSchema Field definitions to persist.
     * @param onSuccess Callback triggered upon successful persistence.
     */
    fun saveCategoryInventorySchemaAsBlueprint(
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) = processIntent(Intent.SaveCategoryInventorySchemaAsBlueprint(newSchema, onSuccess))
}
