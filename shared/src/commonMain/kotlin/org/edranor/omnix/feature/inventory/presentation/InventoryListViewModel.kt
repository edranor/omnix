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
import org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator
import org.edranor.omnix.feature.catalog.presentation.QueryFilterCoordinator
import org.edranor.omnix.feature.catalog.presentation.QueryFilterState
import org.edranor.omnix.feature.catalog.presentation.isCountryScopeField
import org.edranor.omnix.feature.catalog.presentation.isSectionScopeField
import org.edranor.omnix.feature.catalog.presentation.isSetScopeField
import org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationResult
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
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
 * @property selectedCountryGroupId ID of the currently active country group filter, or null if all groups.
 * @property selectedSectionId ID of the currently active catalog section filter, or null if all sections.
 * @property selectedSetId Identifier of the currently selected set filter, or null if all sets.
 * @property catalogSections Available catalog sections for the active category and country.
 * @property allSections All catalog sections for the active category across all countries.
 * @property countries Available countries for filtering.
 * @property countryGroups Available country groups for filtering.
 * @property itemCountsByCountry Inventory item counts mapped by country ID (or null for unassigned).
 * @property itemCountsBySection Inventory item counts mapped by catalog section ID.
 * @property itemCountsByCountryAndSection Inventory item counts mapped by (country ID to section ID).
 * @property sortQuery Order-by clause for sorting results.
 * @property refreshTrigger Monotonically increasing counter to trigger query re-executions.
 * @property dynamicDetails Discovered dynamic schema attribute keys across items in the active category.
 * @property activeDatabaseName Name of the active SQLite database without extension.
 * @property sortChips Parsed sort expression chips for visual rendering.
 * @property searchChips Parsed search filter chips for visual rendering.
 * @property customTools List of custom tools available for inventory actions.
 * @property runningToolName Name of the custom tool currently executing, or null if idle.
 * @property isSidebarVisible Whether the sections navigation sidebar is visible or collapsed.
 * @property themes Available catalog themes for thematic filtering.
 * @property selectedThemeId Selected theme identifier, or null if all themes.
 * @property thematicMetrics Inventory metrics grouped by theme.
 * @property sidebarMode Active sidebar navigation mode (Geographic or Thematic).
 */
data class InventoryListViewState(
    val searchQuery: String = "",
    val currentPage: Int = 0,
    val categories: List<CategoryModel> = emptyList(),
    val activeCategoryId: String? = null,
    val geoCountryId: String? = null,
    val geoCountryGroupId: String? = null,
    val geoSectionId: String? = null,
    val geoSetId: String? = null,
    val thematicThemeId: String? = null,
    val selectedCountryId: String? = null,
    val selectedCountryGroupId: String? = null,
    val selectedSectionId: String? = null,
    val selectedSetId: String? = null,
    val catalogSections: List<CatalogSectionModel> = emptyList(),
    val allSections: List<CatalogSectionModel> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val countryGroups: List<CountryGroupModel> = emptyList(),
    val itemCountsByCountry: Map<String?, Long> = emptyMap(),
    val itemCountsBySection: Map<String, Long> = emptyMap(),
    val itemCountsByCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    val sortQuery: String = "",
    val refreshTrigger: Int = 0,
    val dynamicDetails: List<String> = emptyList(),
    val activeDatabaseName: String = "",
    val sortChips: List<SortExpr> = emptyList(),
    val searchChips: List<Any> = emptyList(),
    val customTools: List<CustomTool> = emptyList(),
    val runningToolName: String? = null,
    val isSidebarVisible: Boolean = true,
    val themes: List<ThemeModel> = emptyList(),
    val selectedThemeId: String? = null,
    val thematicMetrics: Map<String, ThemeInventoryMetrics> = emptyMap(),
    val sidebarMode: CatalogSidebarMode = CatalogSidebarMode.GEOGRAPHIC,
) {
    val hasActiveGeographicFilters: Boolean
        get() = selectedCountryId != null || selectedCountryGroupId != null || selectedSectionId != null || selectedSetId != null

    val hasActiveThematicFilters: Boolean
        get() = selectedThemeId != null
}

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
 * @param countryGroupRepository Optional repository for querying country groups.
 * @param appEventBus Event bus for database and reference item updates.
 * @param themeRepository Optional repository for querying themes and thematic metrics.
 * @param conditionsRepository Optional repository for querying item conditions.
 */
@Suppress("TooManyFunctions", "LargeClass")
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
    private val countryGroupRepository: CountryGroupRepository? = null,
    private val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus =
        org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
    private val themeRepository: ThemeRepository? = null,
    private val conditionsRepository: ConditionsRepository? = null,
) : ViewModel() {
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: SavedDatasetsRepository? = savedDatasetsRepository
    private val setRepository: CollectibleSetRepository? = setRepository

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents: SharedFlow<String> = _uiEvents.asSharedFlow()

    private val _state = MutableStateFlow(InventoryListViewState(isSidebarVisible = settingsRepository.inventorySidebarVisible.value))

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

    val conditions: StateFlow<List<ConditionModel>> =
        conditionsRepository?.getAllConditions()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
            ?: MutableStateFlow(emptyList())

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
                _state.update { it.copy(categories = cats) }
                val currentCat = _state.value.activeCategoryId
                if (cats.size == 1) {
                    val singleCat = cats.first().id
                    if (currentCat != singleCat) {
                        processIntent(
                            InventoryListViewModel.Intent.SetActiveCategory(singleCat),
                        )
                    }
                } else if (cats.isEmpty()) {
                    if (currentCat != null) {
                        processIntent(
                            InventoryListViewModel.Intent.SetActiveCategory(null),
                        )
                    }
                } else if (currentCat == null) {
                    val restoredCat = queryFilterCoordinator.restoreFilters().activeCategoryId
                    val targetCat =
                        if (restoredCat != null && cats.any { it.id == restoredCat }) {
                            restoredCat
                        } else {
                            cats.first().id
                        }
                    processIntent(
                        InventoryListViewModel.Intent.SetActiveCategory(targetCat),
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                countriesRepository?.getAllCountries(limit = 1000, offset = 0) ?: flowOf(emptyList()),
                countryGroupRepository?.getAllGroups() ?: flowOf(emptyList()),
            ) { countryList, groupList ->
                Pair(countryList, groupList)
            }.collect { (countryList, groupList) ->
                _state.update { it.copy(countries = countryList, countryGroups = groupList) }
                if (countryList.size == 1 && groupList.isEmpty()) {
                    val single = countryList.first()
                    if (_state.value.selectedCountryId == null && _state.value.selectedCountryGroupId == null) {
                        processIntent(InventoryListViewModel.Intent.SelectCountry(single))
                    }
                } else if (countryList.isEmpty() && groupList.isEmpty()) {
                    if (!_state.value.selectedCountryId.isNullOrEmpty() || _state.value.selectedCountryGroupId != null) {
                        processIntent(InventoryListViewModel.Intent.SelectCountry(null))
                    }
                } else {
                    if (!_state.value.selectedCountryId.isNullOrEmpty() && countryList.none { it.id == _state.value.selectedCountryId }) {
                        processIntent(InventoryListViewModel.Intent.SelectCountry(null))
                    }
                    if (_state.value.selectedCountryGroupId != null && groupList.none { it.id == _state.value.selectedCountryGroupId }) {
                        processIntent(InventoryListViewModel.Intent.SelectCountryGroup(null))
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                _state.map { it.selectedCountryId }.distinctUntilChanged(),
                _state.map { it.selectedCountryGroupId }.distinctUntilChanged(),
            ) { catId, countryId, groupId -> Triple(catId, countryId, groupId) }
                .flatMapLatest { (catId, countryId, groupId) ->
                    when {
                        countryId != null && catId != null ->
                            catalogSectionRepository?.getSectionsByCountryAndCategory(countryId, catId) ?: flowOf(emptyList())
                        groupId != null && catId != null ->
                            catalogSectionRepository?.getSectionsByCountryGroupAndCategory(groupId, catId) ?: flowOf(emptyList())
                        catId != null ->
                            catalogSectionRepository?.getSectionsByCategory(catId) ?: flowOf(emptyList())
                        else ->
                            catalogSectionRepository?.getAllSections() ?: flowOf(emptyList())
                    }
                }.collect { sections ->
                    _state.update { it.copy(catalogSections = sections) }
                    // Note: Unlike Category and Country, Section does not auto-select when sections.size == 1
                    // because having 1 section provides two valid choices: "All Sections" vs "Section X".
                    val currentSectionId = _state.value.selectedSectionId
                    if (currentSectionId != null &&
                        sections.none { it.id == currentSectionId } &&
                        _state.value.allSections.none { it.id == currentSectionId }
                    ) {
                        processIntent(InventoryListViewModel.Intent.SelectSection(null))
                    }
                }
        }
        viewModelScope.launch {
            collectibleSets.collect { sets ->
                val currentSetId = _state.value.selectedSetId
                if (currentSetId != null && sets.none { it.id == currentSetId }) {
                    processIntent(InventoryListViewModel.Intent.SelectSet(null))
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.activeDatabaseName.collect { dbName ->
                _state.update { it.copy(activeDatabaseName = dbName.removeSuffix(".db")) }
            }
        }
        viewModelScope.launch {
            appEventBus.referenceItemEvents.collect {
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
            }
        }
        viewModelScope.launch {
            repository.getInventoryStatusCounts(null).drop(1).collect {
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
            }
        }
        viewModelScope.launch {
            settingsRepository.lastActiveCategoryId.drop(1).collect { catId ->
                val target = catId.trim().takeIf { it.isNotEmpty() } ?: return@collect
                val current = _state.value
                if (current.activeCategoryId != target && current.categories.any { it.id == target }) {
                    processIntent(Intent.SetActiveCategory(target))
                }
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
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged()
                .flatMapLatest { catId ->
                    if (catId != null) {
                        catalogSectionRepository?.getSectionsByCategory(catId) ?: flowOf(emptyList())
                    } else {
                        catalogSectionRepository?.getAllSections() ?: flowOf(emptyList())
                    }
                }.collect { sections ->
                    _state.update { it.copy(allSections = sections) }
                    val currentSectionId = _state.value.selectedSectionId
                    if (currentSectionId != null &&
                        sections.none { it.id == currentSectionId } &&
                        _state.value.catalogSections.none { it.id == currentSectionId }
                    ) {
                        processIntent(InventoryListViewModel.Intent.SelectSection(null))
                    }
                }
        }
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                _state.map { it.refreshTrigger }.distinctUntilChanged(),
            ) { catId, _ -> catId }
                .flatMapLatest { catId ->
                    combine(
                        repository.getInventoryItemCountsByCountry(catId),
                        repository.getInventoryItemCountsBySection(catId),
                        repository.getInventoryItemCountsByCountryAndSection(catId),
                    ) { byCountry, bySection, byCountryAndSection ->
                        Triple(byCountry, bySection, byCountryAndSection)
                    }
                }.collect { (byCountry, bySection, byCountryAndSection) ->
                    _state.update {
                        reduce(it, Action.ItemCountsUpdated(byCountry, bySection, byCountryAndSection))
                    }
                }
        }
        viewModelScope.launch {
            settingsRepository.inventorySidebarVisible.collect { visible ->
                _state.update { reduce(it, Action.SidebarVisibilityChanged(visible)) }
            }
        }
        if (themeRepository != null) {
            viewModelScope.launch {
                themeRepository.getAllThemesFlow().collect { themes ->
                    _state.update { it.copy(themes = themes) }
                }
            }
            viewModelScope.launch {
                themeRepository.getInventoryCountsByThemeFlow().collect { metrics ->
                    _state.update { it.copy(thematicMetrics = metrics) }
                }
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
        return org.edranor.omnix.core.serialization.AppPrettyJson.encodeToString(
            org.edranor.omnix.exporter.SavedDatasetsExportBundle.serializer(),
            bundle,
        )
    }

    /**
     * Deserializes a JSON string containing either [SavedDatasetsExportBundle] or [OmnixExportData],
     * and persists the datasets into SQLite.
     */
    suspend fun importDatasetsJson(jsonContent: String): Int {
        val clean = jsonContent.replace("\uFEFF", "")
        val json = org.edranor.omnix.core.serialization.AppJson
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
     * Observable state flow representing inventory item counts grouped by status for the active category.
     */
    val statusCounts: StateFlow<Map<InventoryStatus, Long>> =
        combine(
            _state.map { it.activeCategoryId }.distinctUntilChanged(),
            _state.map { it.refreshTrigger }.distinctUntilChanged(),
        ) { catId, _ -> catId }
            .flatMapLatest { catId ->
                repository.getInventoryStatusCounts(catId)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /**
     * Observable state flow representing the total number of inventory items matching current filters.
     */
    val totalItems: StateFlow<Long> =
        _state.map { it.toEffectiveScope() to it.refreshTrigger }
            .distinctUntilChanged()
            .map { it.first }
            .flatMapLatest { scope ->
                flow {
                    val count = getMatchCount(scope.toEffectiveQuery(), scope.categoryId)
                    emit(count)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    /**
     * Flow emitting the paginated list of inventory items matching the current query, category, and sort parameters.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<InventoryItemDetailsModel>> =
        _state.map {
            Triple(it.toEffectiveScope(), it.sortQuery, it.refreshTrigger)
        }.distinctUntilChanged().flatMapLatest { (scope, sortQuery, _) ->
            _state.update { it.copy(currentPage = 0) }
            val effectiveQuery = scope.toEffectiveQuery()
            var accumulated = emptyList<InventoryItemDetailsModel>()
            _state.map { it.currentPage }.distinctUntilChanged().map { page ->
                val offset = page * pageSize

                val newItems =
                    try {
                        repository.searchInventoryItemsPaged(
                            effectiveQuery,
                            pageSize,
                            offset,
                            scope.categoryId,
                            sortQuery,
                        )
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiEvents.emit("Error loading inventory: ${e.message}")
                        emptyList<InventoryItemDetailsModel>()
                    }
                accumulated = if (page == 0) newItems else accumulated + newItems
                accumulated
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    /** Returns total matching items count for the query within the active category and cascading scopes. */
    suspend fun getMatchCount(query: String): Long {
        val s = _state.value
        val effective =
            InventoryEffectiveScope(
                query,
                s.activeCategoryId,
                s.selectedCountryId,
                s.selectedCountryGroupId,
                s.selectedSectionId,
                s.selectedSetId,
                s.selectedThemeId,
            ).toEffectiveQuery()
        return getMatchCount(effective, s.activeCategoryId)
    }

    /**
     * Scoping parameters combined with free-text search to form the effective query for the inventory repository.
     */
    internal data class InventoryEffectiveScope(
        val query: String,
        val categoryId: String?,
        val countryId: String?,
        val countryGroupId: String?,
        val sectionId: String?,
        val setId: String?,
        val themeId: String? = null,
    ) {
        fun toEffectiveQuery(): String {
            var baseQuery = query.trim()
            val tokens = mutableListOf<String>()

            if (countryId != null) {
                baseQuery = org.edranor.omnix.ui.components.removeCountryFilter(baseQuery)
                if (countryId.isEmpty()) {
                    tokens.add("country_id IS NULL")
                } else {
                    tokens.add("country_id:\"$countryId\"")
                }
            } else if (countryGroupId != null) {
                baseQuery = org.edranor.omnix.ui.components.removeCountryFilter(baseQuery)
                tokens.add("country_group_id:\"$countryGroupId\"")
            }

            if (sectionId != null) {
                baseQuery = org.edranor.omnix.ui.components.removeSectionFilter(baseQuery)
                tokens.add("section_id:\"$sectionId\"")
            }

            if (setId != null) {
                baseQuery = org.edranor.omnix.ui.components.removeSetFilter(baseQuery)
                tokens.add("set_id:\"$setId\"")
            }

            if (themeId != null) {
                tokens.add("theme_id:\"$themeId\"")
            }

            if (baseQuery.isNotBlank()) {
                tokens.add(0, if (tokens.isEmpty()) baseQuery else "($baseQuery)")
            }

            return tokens.joinToString(" AND ")
        }
    }

    internal fun InventoryListViewState.toEffectiveScope(): InventoryEffectiveScope =
        InventoryEffectiveScope(
            query = searchQuery,
            categoryId = activeCategoryId,
            countryId = selectedCountryId,
            countryGroupId = selectedCountryGroupId,
            sectionId = selectedSectionId,
            setId = selectedSetId,
            themeId = selectedThemeId,
        )

    /** Returns effective scoped search query combining ad-hoc query with active cascading filters. */
    fun getEffectiveSearchQuery(): String = _state.value.toEffectiveScope().toEffectiveQuery()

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

        /** Sets the active country group filter. */
        data class SelectCountryGroup(val countryGroup: CountryGroupModel?) : Intent

        /** Sets the active catalog section filter. */
        data class SelectSection(val section: CatalogSectionModel?) : Intent

        /** Sets active country and catalog section filters simultaneously. */
        data class SelectCountryAndSection(
            val country: CountryModel?,
            val section: CatalogSectionModel?,
        ) : Intent

        /** Sets the active collectible set filter. */
        data class SelectSet(val set: CollectibleSetModel?) : Intent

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

        /** Acquires matching inventory items in bulk as a lot. */
        data class AcquireItemsAsLot(
            val lot: InventoryLotModel,
            val itemAllocations: List<LotAllocationResult>,
            val conditionId: Long? = null,
            val locationId: String? = null,
            val onSuccess: (() -> Unit)? = null,
            val onError: ((String) -> Unit)? = null,
        ) : Intent

        /** Executes a custom tool on an individual reference item. */
        data class ExecuteTool(val tool: CustomTool, val item: ReferenceItemModel) : Intent

        /** Executes a custom tool in bulk across reference items. */
        data class ExecuteToolOnMultiple(val tool: CustomTool, val items: List<ReferenceItemModel>) : Intent

        /** Sets visibility of the sections navigation sidebar. */
        data class SetSidebarVisible(val visible: Boolean) : Intent

        /** Toggles visibility of the sections navigation sidebar. */
        data object ToggleSidebar : Intent

        /** Sets the sidebar navigation mode (geographic vs thematic). */
        data class SetSidebarMode(val mode: CatalogSidebarMode) : Intent

        /** Sets the active theme filter. */
        data class SelectTheme(val themeId: String?) : Intent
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

        /** Updates selected country group ID in state. */
        data class CountryGroupSelected(val countryGroupId: String?) : Action

        /** Updates selected section ID in state. */
        data class SectionSelected(val sectionId: String?) : Action

        /** Updates selected country and section IDs simultaneously in state. */
        data class CountryAndSectionSelected(val countryId: String?, val sectionId: String?) : Action

        /** Updates selected set ID in state. */
        data class SetSelected(val setId: String?) : Action

        /** Updates inventory item counts in state. */
        data class ItemCountsUpdated(
            val byCountry: Map<String?, Long>,
            val bySection: Map<String, Long>,
            val byCountryAndSection: Map<Pair<String?, String>, Long>,
        ) : Action

        /** Updates sidebar visibility state. */
        data class SidebarVisibilityChanged(val visible: Boolean) : Action

        /** Updates sidebar navigation mode in state. */
        data class SidebarModeChanged(val mode: CatalogSidebarMode) : Action

        /** Updates selected theme ID in state. */
        data class ThemeSelected(val themeId: String?) : Action
    }

    /**
     * Sets the active country filter, resetting section and set cascading selections.
     */
    fun selectCountry(country: CountryModel?) = processIntent(Intent.SelectCountry(country))

    /**
     * Sets the active country group filter, resetting country, section, and set cascading selections.
     */
    fun selectCountryGroup(countryGroup: CountryGroupModel?) = processIntent(Intent.SelectCountryGroup(countryGroup))

    /**
     * Sets the active catalog section filter, resetting set cascading selections.
     */
    fun selectSection(section: CatalogSectionModel?) = processIntent(Intent.SelectSection(section))

    /**
     * Sets active country and catalog section filters simultaneously.
     */
    fun selectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
    ) = processIntent(Intent.SelectCountryAndSection(country, section))

    /**
     * Sets the active collectible set filter.
     */
    fun selectSet(set: CollectibleSetModel?) = processIntent(Intent.SelectSet(set))

    /** Sets visibility of the sections navigation sidebar. */
    fun setSidebarVisible(visible: Boolean) = processIntent(Intent.SetSidebarVisible(visible))

    /** Toggles visibility of the sections navigation sidebar. */
    fun toggleSidebar() = processIntent(Intent.ToggleSidebar)

    /** Sets the sidebar navigation mode (geographic vs thematic). */
    fun setSidebarMode(mode: CatalogSidebarMode) = processIntent(Intent.SetSidebarMode(mode))

    /** Sets the active theme ID filter. */
    fun selectTheme(themeId: String?) = processIntent(Intent.SelectTheme(themeId))

    /** Persists a catalog section and selects it. */
    fun saveSection(section: CatalogSectionModel) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                val savedId = repo.saveSection(section)
                selectSection(section.copy(id = savedId))
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                org.edranor.omnix.core.logging.OmnixLogger.e(
                    "InventoryListViewModel",
                    "Failed to save section '${section.name}': ${e.message}",
                    e,
                )
            }
        }
    }

    /** Creates a new country group and persists a catalog section scoped to it. */
    fun saveSectionWithNewGroup(
        section: CatalogSectionModel,
        groupName: String,
        memberCountryIds: List<String>,
    ) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                val groupRepo = countryGroupRepository
                if (groupRepo == null) {
                    val savedId = repo.saveSection(section.copy(countryIds = memberCountryIds))
                    selectSection(section.copy(id = savedId))
                    return@launch
                }
                val newGroupId =
                    groupRepo.saveGroup(
                        CountryGroupModel(
                            id = "",
                            name = groupName.trim(),
                            memberCountryIds = memberCountryIds.distinct().sorted(),
                        ),
                    )
                val scopedSection =
                    section.copy(
                        countryId = null,
                        countryGroupId = newGroupId,
                        appliesToAllCountries = false,
                        countryIds = emptyList(),
                        countryGroupIds = listOf(newGroupId),
                    )
                val savedId = repo.saveSection(scopedSection)
                selectSection(scopedSection.copy(id = savedId))
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                org.edranor.omnix.core.logging.OmnixLogger.e(
                    "InventoryListViewModel",
                    "Failed to save section with new group '$groupName': ${e.message}",
                    e,
                )
            }
        }
    }

    private fun handleSelectCountry(country: CountryModel?) {
        _state.update { reduce(it, Action.CountrySelected(country?.id)) }
    }

    private fun handleSelectCountryGroup(countryGroup: CountryGroupModel?) {
        _state.update { reduce(it, Action.CountryGroupSelected(countryGroup?.id)) }
    }

    private fun handleSelectSection(section: CatalogSectionModel?) {
        _state.update { reduce(it, Action.SectionSelected(section?.id)) }
    }

    private fun handleSelectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
    ) {
        _state.update { reduce(it, Action.CountryAndSectionSelected(country?.id, section?.id)) }
    }

    private fun handleSelectSet(set: CollectibleSetModel?) {
        val newSetId = set?.id
        _state.update { reduce(it, Action.SetSelected(newSetId)) }
    }

    private fun handleSetActiveCategory(categoryId: String?) {
        settingsRepository.updateLastActiveCategoryId(categoryId ?: "")
        _state.update { current ->
            if (current.activeCategoryId != categoryId) {
                reduce(current, Action.ActiveCategoryUpdated(categoryId)).copy(
                    selectedCountryId = null,
                    selectedCountryGroupId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                )
            } else {
                current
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
            is Intent.SetSearchQuery -> _state.update { reduce(it, Action.SearchQueryUpdated(intent.query)) }
            is Intent.SetPage -> _state.update { reduce(it, Action.PageUpdated(intent.page)) }
            is Intent.SetActiveCategory -> handleSetActiveCategory(intent.categoryId)
            is Intent.SelectCountry -> handleSelectCountry(intent.country)
            is Intent.SelectCountryGroup -> handleSelectCountryGroup(intent.countryGroup)
            is Intent.SelectSection -> handleSelectSection(intent.section)
            is Intent.SelectCountryAndSection -> handleSelectCountryAndSection(intent.country, intent.section)
            is Intent.SelectSet -> handleSelectSet(intent.set)
            is Intent.SetSortQuery -> _state.update { reduce(it, Action.SortQueryUpdated(intent.query)) }
            is Intent.Refresh -> _state.update { reduce(it, Action.Refreshed) }
            is Intent.SaveDataset -> saveDataset(intent.name, intent.query, intent.sortQuery)
            is Intent.DeleteDataset -> deleteDataset(intent.id)
            is Intent.UpdateDataset -> updateDataset(intent.id, intent.query, intent.sortQuery)
            is Intent.RenameDataset -> renameDataset(intent.id, intent.newName)
            is Intent.DynamicDetailsDiscovered -> _state.update { reduce(it, Action.DynamicDetailsDiscovered(intent.keys)) }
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
                _state.update { current ->
                    val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.appendExclusion(current.searchQuery, intent.itemId)
                    reduce(current, Action.SearchQueryUpdated(newQuery))
                }
            }
            is Intent.UndoExcludeFromView -> {
                _state.update { current ->
                    val newQuery = org.edranor.omnix.domain.query.QueryExclusionHelper.removeExclusion(current.searchQuery, intent.itemId)
                    reduce(current, Action.SearchQueryUpdated(newQuery))
                }
            }
            is Intent.DeleteAllMatchingItems -> deleteAllMatchingItems(intent.onSuccess, intent.onError)
            is Intent.BulkUpdateStatus -> bulkUpdateStatus(intent.status, intent.onSuccess, intent.onError)
            is Intent.BulkUpdateLocation -> bulkUpdateLocation(intent.locationId, intent.onSuccess, intent.onError)
            is Intent.AcquireItemsAsLot ->
                acquireItemsAsLot(
                    lot = intent.lot,
                    itemAllocations = intent.itemAllocations,
                    conditionId = intent.conditionId,
                    locationId = intent.locationId,
                    onSuccess = intent.onSuccess,
                    onError = intent.onError,
                )
            is Intent.ExecuteTool -> executeTool(intent.tool, intent.item)
            is Intent.ExecuteToolOnMultiple -> executeToolOnMultiple(intent.tool, intent.items)
            is Intent.SetSidebarVisible -> {
                settingsRepository.updateInventorySidebarVisible(intent.visible)
                _state.update { reduce(it, Action.SidebarVisibilityChanged(intent.visible)) }
            }
            is Intent.ToggleSidebar -> {
                val next = !_state.value.isSidebarVisible
                settingsRepository.updateInventorySidebarVisible(next)
                _state.update { reduce(it, Action.SidebarVisibilityChanged(next)) }
            }
            is Intent.SetSidebarMode -> {
                _state.update { reduce(it, Action.SidebarModeChanged(intent.mode)) }
            }
            is Intent.SelectTheme -> {
                _state.update { reduce(it, Action.ThemeSelected(intent.themeId)) }
            }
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
                state.applyQueryFilter(filter)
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
            is Action.CountrySelected -> {
                val isGeo = state.sidebarMode == CatalogSidebarMode.GEOGRAPHIC
                state.copy(
                    geoCountryId = action.countryId,
                    geoCountryGroupId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    selectedCountryId = if (isGeo) action.countryId else null,
                    selectedCountryGroupId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else state.selectedThemeId,
                    currentPage = 0,
                )
            }
            is Action.CountryGroupSelected -> {
                val isGeo = state.sidebarMode == CatalogSidebarMode.GEOGRAPHIC
                state.copy(
                    geoCountryGroupId = action.countryGroupId,
                    geoCountryId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    selectedCountryGroupId = if (isGeo) action.countryGroupId else null,
                    selectedCountryId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else state.selectedThemeId,
                    currentPage = 0,
                )
            }
            is Action.SectionSelected -> {
                val isGeo = state.sidebarMode == CatalogSidebarMode.GEOGRAPHIC
                state.copy(
                    geoSectionId = action.sectionId,
                    geoSetId = null,
                    selectedSectionId = if (isGeo) action.sectionId else null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else state.selectedThemeId,
                    currentPage = 0,
                )
            }
            is Action.CountryAndSectionSelected -> {
                val isGeo = state.sidebarMode == CatalogSidebarMode.GEOGRAPHIC
                state.copy(
                    geoCountryId = action.countryId,
                    geoCountryGroupId = null,
                    geoSectionId = action.sectionId,
                    geoSetId = null,
                    selectedCountryId = if (isGeo) action.countryId else null,
                    selectedCountryGroupId = null,
                    selectedSectionId = if (isGeo) action.sectionId else null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else state.selectedThemeId,
                    currentPage = 0,
                )
            }
            is Action.ItemCountsUpdated ->
                state.copy(
                    itemCountsByCountry = action.byCountry,
                    itemCountsBySection = action.bySection,
                    itemCountsByCountryAndSection = action.byCountryAndSection,
                )
            is Action.SetSelected -> {
                val isGeo = state.sidebarMode == CatalogSidebarMode.GEOGRAPHIC
                val cleanedQuery = org.edranor.omnix.ui.components.removeSetFilter(state.searchQuery)
                val base =
                    if (cleanedQuery != state.searchQuery) {
                        val filter =
                            queryFilterCoordinator.onSearchQueryUpdated(
                                state.toQueryFilterState(),
                                cleanedQuery,
                                persist = false,
                            )
                        state.applyQueryFilter(filter)
                    } else {
                        state
                    }
                base.copy(
                    geoSetId = action.setId,
                    selectedSetId = if (isGeo) action.setId else null,
                    selectedThemeId = if (isGeo) null else state.selectedThemeId,
                    currentPage = 0,
                )
            }
            is Action.SidebarVisibilityChanged ->
                state.copy(isSidebarVisible = action.visible)
            is Action.SidebarModeChanged -> {
                when (action.mode) {
                    CatalogSidebarMode.THEMATIC ->
                        state.copy(
                            sidebarMode = CatalogSidebarMode.THEMATIC,
                            selectedCountryId = null,
                            selectedCountryGroupId = null,
                            selectedSectionId = null,
                            selectedSetId = null,
                            selectedThemeId = state.thematicThemeId,
                            currentPage = 0,
                        )
                    CatalogSidebarMode.GEOGRAPHIC ->
                        state.copy(
                            sidebarMode = CatalogSidebarMode.GEOGRAPHIC,
                            selectedThemeId = null,
                            selectedCountryId = state.geoCountryId,
                            selectedCountryGroupId = state.geoCountryGroupId,
                            selectedSectionId = state.geoSectionId,
                            selectedSetId = state.geoSetId,
                            currentPage = 0,
                        )
                }
            }
            is Action.ThemeSelected -> {
                val isThematic = state.sidebarMode == CatalogSidebarMode.THEMATIC
                state.copy(
                    thematicThemeId = action.themeId,
                    selectedThemeId = if (isThematic) action.themeId else null,
                    selectedCountryId = if (isThematic) null else state.selectedCountryId,
                    selectedCountryGroupId = if (isThematic) null else state.selectedCountryGroupId,
                    selectedSectionId = if (isThematic) null else state.selectedSectionId,
                    selectedSetId = if (isThematic) null else state.selectedSetId,
                    currentPage = 0,
                )
            }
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
        val query = getEffectiveSearchQuery()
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
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
                    _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
                    _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
                    _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
     * Acquires inventory items in bulk as a lump-sum lot, allocating pro-rata costs, updating
     * status to OWNED, assigning lot ID, condition, location, and acquisition details.
     */
    fun acquireItemsAsLot(
        lot: InventoryLotModel,
        itemAllocations: List<LotAllocationResult>,
        conditionId: Long? = null,
        locationId: String? = null,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                repository.insertInventoryLot(lot)
                itemAllocations.forEach { alloc ->
                    val existing = repository.getInventoryItemById(alloc.itemId).firstOrNull()
                    if (existing != null) {
                        val currentQty = existing.locationQuantities.sumOf { it.quantity }.coerceAtLeast(1)
                        val updatedLocQuantities =
                            if (!locationId.isNullOrBlank()) {
                                listOf(
                                    InventoryItemLocationQuantityModel(
                                        locationId = locationId,
                                        locationName = null,
                                        quantity = currentQty,
                                    ),
                                )
                            } else {
                                existing.locationQuantities
                            }
                        repository.updateInventoryItem(
                            existing.copy(
                                lotId = lot.id,
                                status = InventoryStatus.OWNED,
                                conditionId = conditionId ?: existing.conditionId,
                                acquisitionDate = lot.acquisitionDate,
                                acquisitionDateNum = lot.acquisitionDateNum,
                                acquiredFrom = lot.seller,
                                locationQuantities = updatedLocQuantities,
                                financialDetails =
                                    (existing.financialDetails ?: FinancialDetails()).copy(
                                        purchasePrice = alloc.allocatedPurchasePrice,
                                        costAdditional = alloc.allocatedAdditionalCost,
                                    ),
                            ),
                        )
                    }
                }
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
                _uiEvents.emit("Acquired lot \"${lot.name}\" (${itemAllocations.size} items added to collection)")
                onSuccess?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to acquire lot")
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
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
                _state.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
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
     * Retrieves autocomplete suggestions for a given field and prefix query within active category and cascading scopes.
     *
     * @param field Name of the field to suggest values for.
     * @param query Search prefix text.
     * @return List of matching string values.
     */
    suspend fun getFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val s = _state.value
        val effective =
            InventoryEffectiveScope(
                query = query,
                categoryId = s.activeCategoryId,
                countryId = if (isCountryScopeField(field)) null else s.selectedCountryId,
                countryGroupId = if (isCountryScopeField(field)) null else s.selectedCountryGroupId,
                sectionId = if (isSectionScopeField(field)) null else s.selectedSectionId,
                setId = if (isSetScopeField(field)) null else s.selectedSetId,
                themeId = s.selectedThemeId,
            ).toEffectiveQuery()
        return referenceItemsRepository.getFieldSuggestions(field, effective, s.activeCategoryId)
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
