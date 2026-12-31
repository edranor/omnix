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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.ai.domain.GeminiAiService
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.CreateReferenceItemParams
import org.edranor.omnix.feature.catalog.domain.usecase.CreateReferenceItemUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator
import org.edranor.omnix.feature.catalog.domain.usecase.DeleteCatalogItemsUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.filterForCategory
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.ui.components.removeCountryFilter
import org.edranor.omnix.ui.components.removeSectionFilter
import org.edranor.omnix.ui.components.removeSetFilter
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
 * @param customToolsManager Manager of configured custom tools.
 * @param coreSchemaManager Manager defining the system core collectible schema.
 * @param categorySchemaUseCases Use cases managing dynamic category schemas and blueprint templates.
 * @param deleteCatalogItemsUseCase Use case executing single or batch item deletion.
 * @param inventoryRepository Repository for storage location lookup.
 * @param variantsRepository Repository for querying variant hierarchies.
 * @param imageRepository Repository for loading image blobs.
 * @param queryFilterCoordinator Coordinator managing search, sort, and category filtering.
 * @param bulkInventoryOperationsUseCase Use case managing bulk addition to inventory or wishlist.
 * @param customToolActionCoordinator Coordinator managing custom tool execution workflows.
 * @param setRepository Optional repository for loading collectible sets.
 * @param countriesRepository Optional repository for loading countries.
 * @param catalogSectionRepository Optional repository for loading catalog sections.
 * @param sectionResolutionEngine Engine for resolving sections for sets.
 * @param countryGroupRepository Optional repository for loading country groups.
 * @param nativeVisualSearchUseCase Optional native visual search use case for offline image similarity matching.
 */
@Suppress("TooManyFunctions", "LargeClass")
class CatalogViewModel(
    private val repository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val settingsRepository: SettingsRepository,
    private val exportUseCases: ExportUseCases? = null,
    private val searchUseCases: SearchUseCases? = null,
    private val imageManagementUseCases: ImageManagementUseCases? = null,
    private val customToolsManager: CustomToolsManager? = null,
    val coreSchemaManager: CoreSchemaManager,
    private val categorySchemaUseCases: CategorySchemaUseCases =
        CategorySchemaUseCases(categoriesRepository, coreSchemaManager, repository),
    private val deleteCatalogItemsUseCase: DeleteCatalogItemsUseCase =
        DeleteCatalogItemsUseCase(repository),
    private val inventoryRepository: InventoryRepository? = null,
    private val conditionsRepository: ConditionsRepository? = null,
    variantsRepository: VariantsRepository? = null,
    imageRepository: ImageRepository? = null,
    private val queryFilterCoordinator: QueryFilterCoordinator =
        QueryFilterCoordinator(settingsRepository),
    private val bulkInventoryOperationsUseCase: BulkInventoryOperationsUseCase? = null,
    private val customToolActionCoordinator: CustomToolActionCoordinator? = null,
    private val setRepository: CollectibleSetRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    private val countryGroupRepository: CountryGroupRepository? = null,
    private val appEventBus: AppEventBus = DatabaseSettingsEventBus.defaultInstance,
    private val geminiAiService: GeminiAiService? = null,
    private val nativeVisualSearchUseCase: NativeVisualSearchUseCase? = null,
    private val themeRepository: org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository? = null,
    private val createReferenceItemUseCase: CreateReferenceItemUseCase =
        CreateReferenceItemUseCase(repository, imageRepository),
) : ViewModel() {
    private val variantsRepository: VariantsRepository? = variantsRepository
    private val imageRepository: ImageRepository? = imageRepository
    private val _state =
        MutableStateFlow(
            CatalogViewState(
                isSidebarVisible = settingsRepository.catalogSidebarVisible.value,
                isSelectionBarVisible = settingsRepository.catalogSelectionBarVisible.value,
            ),
        )
    val state: StateFlow<CatalogViewState> = _state.asStateFlow()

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
                    list.filterForCategory(catId)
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
                val restored = this@CatalogViewModel.queryFilterCoordinator.restoreFilters()
                if (restored.activeCategoryId != null) {
                    processIntent(CatalogIntent.SetActiveCategory(restored.activeCategoryId))
                }
                if (restored.searchQuery.isNotBlank()) {
                    processIntent(CatalogIntent.SetSearchQuery(restored.searchQuery))
                }
                if (restored.sortQuery.isNotBlank()) {
                    processIntent(CatalogIntent.SetSortQuery(restored.sortQuery))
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
        observeCategories()
        viewModelScope.launch {
            settingsRepository.activeDatabaseName.collect { dbName ->
                reduce(CatalogAction.ActiveDatabaseNameUpdated(dbName.removeSuffix(".db")))
            }
        }
        observeCountriesAndGroups()
        observeCatalogSections()
        observeCollectibleSets()
        observeItemCountsAndEvents()
        observeItemCounts()
        viewModelScope.launch {
            settingsRepository.catalogSidebarVisible.collect { visible ->
                reduce(CatalogAction.SidebarVisibilityChanged(visible))
            }
        }
        viewModelScope.launch {
            settingsRepository.catalogSelectionBarVisible.collect { visible ->
                reduce(CatalogAction.SelectionBarVisibilityChanged(visible))
            }
        }
        val savedModeStr = settingsRepository.lastCatalogSidebarMode.value
        val initialMode =
            if (savedModeStr == "THEMATIC") {
                org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC
            } else {
                org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC
            }
        val savedCountryId = settingsRepository.lastSelectedCountryId.value.ifBlank { null }
        val savedCountryGroupId = settingsRepository.lastSelectedCountryGroupId.value.ifBlank { null }
        val savedSectionId = settingsRepository.lastSelectedSectionId.value.ifBlank { null }
        val savedThemeId = settingsRepository.lastSelectedThemeId.value.ifBlank { null }
        val savedCatalogSetId = settingsRepository.lastSelectedCatalogSetId.value.ifBlank { null }
        _state.update { currentState ->
            currentState.copy(
                geoCountryId = savedCountryId,
                geoCountryGroupId = savedCountryGroupId,
                geoSectionId = savedSectionId,
                thematicThemeId = savedThemeId,
                geoSetId = savedCatalogSetId,
                selectedSetId = if (initialMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC) savedCatalogSetId else null,
            )
        }
        reduce(CatalogAction.SidebarModeChanged(initialMode))

        if (themeRepository != null) {
            viewModelScope.launch {
                themeRepository.getAllThemesFlow().collect { themes ->
                    reduce(CatalogAction.ThemesUpdated(themes))
                    val savedThemeId = settingsRepository.lastSelectedThemeId.value
                    if (_state.value.thematicThemeId == null && savedThemeId.isNotBlank()) {
                        val savedTheme = themes.find { it.id == savedThemeId }
                        if (savedTheme != null) {
                            handleSelectTheme(savedTheme.id, persist = false)
                        }
                    }
                }
            }
            viewModelScope.launch {
                themeRepository.getInventoryCountsByThemeFlow().collect { metrics ->
                    reduce(CatalogAction.ThematicMetricsUpdated(metrics))
                }
            }
            viewModelScope.launch {
                combine(
                    _state.map { it.activeCategoryId }.distinctUntilChanged(),
                    refreshTrigger,
                    _state.map { it.thematicMetrics }.distinctUntilChanged(),
                ) { catId, _, _ -> catId }
                    .flatMapLatest { catId ->
                        repository.searchReferenceItemsCount("theme IS NOT NULL", catId)
                    }.collect { count ->
                        reduce(CatalogAction.ThematicTotalItemsUpdated(count))
                    }
            }
        }
    }

    private fun observeCategories() {
        viewModelScope.launch {
            categoriesRepository.getAllCategories().collect { cats ->
                reduce(CatalogAction.CategoriesUpdated(cats))
                val currentCat = _state.value.activeCategoryId
                if (cats.size == 1) {
                    val singleCat = cats.first().id
                    if (currentCat != singleCat) {
                        handleSetActiveCategory(singleCat)
                    }
                } else if (cats.isEmpty()) {
                    if (currentCat != null) {
                        handleSetActiveCategory(null)
                    }
                } else {
                    if (currentCat != null && cats.none { it.id == currentCat }) {
                        handleSetActiveCategory(cats.firstOrNull()?.id)
                    } else if (currentCat == null) {
                        val restoredCat = queryFilterCoordinator.restoreFilters().activeCategoryId
                        val targetCat =
                            if (restoredCat != null && cats.any { it.id == restoredCat }) {
                                restoredCat
                            } else {
                                cats.first().id
                            }
                        handleSetActiveCategory(targetCat)
                    }
                }
            }
        }
    }

    private fun observeCountriesAndGroups() {
        if (countriesRepository == null && countryGroupRepository == null) return
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                countriesRepository?.getAllCountries(limit = 1000, offset = 0) ?: flowOf(emptyList()),
                countryGroupRepository?.getAllGroups() ?: flowOf(emptyList()),
            ) { catId, countryList, groupList ->
                Triple(catId, countryList, groupList)
            }.collect { (catId, countryList, groupList) ->
                reduce(CatalogAction.CountriesUpdated(countryList))
                reduce(CatalogAction.CountryGroupsUpdated(groupList))
                if (catId == null) return@collect
                val savedCountryId = settingsRepository.lastSelectedCountryId.value
                val savedGroupId = settingsRepository.lastSelectedCountryGroupId.value
                if (_state.value.selectedCountryId == null && _state.value.selectedCountryGroupId == null) {
                    if (savedCountryId.isNotBlank() && countryList.any { it.id == savedCountryId }) {
                        val savedCountry = countryList.first { it.id == savedCountryId }
                        handleSelectCountry(savedCountry, persist = false)
                    } else if (savedGroupId.isNotBlank() && groupList.any { it.id == savedGroupId }) {
                        val savedGroup = groupList.first { it.id == savedGroupId }
                        handleSelectCountryGroup(savedGroup, persist = false)
                    } else if (countryList.size == 1 && groupList.isEmpty()) {
                        val single = countryList.first()
                        handleSelectCountry(single)
                    }
                } else if (countryList.isEmpty() && groupList.isEmpty()) {
                    if (!_state.value.selectedCountryId.isNullOrEmpty() || _state.value.selectedCountryGroupId != null) {
                        handleSelectCountry(null)
                    }
                } else {
                    if (!_state.value.selectedCountryId.isNullOrEmpty() && countryList.none { it.id == _state.value.selectedCountryId }) {
                        handleSelectCountry(null)
                    }
                    if (_state.value.selectedCountryGroupId != null && groupList.none { it.id == _state.value.selectedCountryGroupId }) {
                        handleSelectCountryGroup(null)
                    }
                }
            }
        }
    }

    private fun observeCatalogSections() {
        val repo = catalogSectionRepository ?: return
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                _state.map { it.selectedCountryId }.distinctUntilChanged(),
                _state.map { it.selectedCountryGroupId }.distinctUntilChanged(),
            ) { catId, countryId, groupId -> Triple(catId, countryId, groupId) }
                .flatMapLatest { (catId, countryId, groupId) ->
                    when {
                        countryId != null && catId != null ->
                            repo.getSectionsByCountryAndCategory(countryId, catId)
                        groupId != null && catId != null ->
                            repo.getSectionsByCountryGroupAndCategory(groupId, catId)
                        catId != null ->
                            repo.getSectionsByCategory(catId)
                        else ->
                            repo.getAllSections()
                    }
                }.collect { sections ->
                    reduce(CatalogAction.CatalogSectionsUpdated(sections))
                    val savedSectionId = settingsRepository.lastSelectedSectionId.value
                    val currentSectionId = _state.value.selectedSectionId
                    if (currentSectionId == null && savedSectionId.isNotBlank()) {
                        val savedSection = sections.find { it.id == savedSectionId }
                        if (savedSection != null) {
                            handleSelectSection(savedSection, persist = false)
                        }
                    } else if (currentSectionId != null &&
                        sections.none { it.id == currentSectionId } &&
                        _state.value.allSections.none { it.id == currentSectionId }
                    ) {
                        handleSelectSection(null)
                    }
                }
        }
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged()
                .flatMapLatest { catId ->
                    if (catId != null) {
                        repo.getSectionsByCategory(catId)
                    } else {
                        repo.getAllSections()
                    }
                }.collect { sections ->
                    reduce(CatalogAction.AllSectionsUpdated(sections))
                    val currentSectionId = _state.value.selectedSectionId
                    if (currentSectionId != null &&
                        sections.none { it.id == currentSectionId } &&
                        _state.value.catalogSections.none { it.id == currentSectionId }
                    ) {
                        handleSelectSection(null)
                    }
                }
        }
    }

    private fun observeItemCounts() {
        viewModelScope.launch {
            _state.map { it.activeCategoryId }.distinctUntilChanged().collect { catId ->
                repository.backfillSectionIds(catId)
            }
        }
        viewModelScope.launch {
            combine(
                _state.map { it.activeCategoryId }.distinctUntilChanged(),
                refreshTrigger,
            ) { catId, _ -> catId }
                .flatMapLatest { catId ->
                    combine(
                        repository.getItemCountsByCountry(catId),
                        repository.getItemCountsBySection(catId),
                        repository.getItemCountsByCountryAndSection(catId),
                    ) { byCountry, bySection, byCountryAndSection ->
                        Triple(byCountry, bySection, byCountryAndSection)
                    }
                }.collect { (byCountry, bySection, byCountryAndSection) ->
                    reduce(CatalogAction.ItemCountsUpdated(byCountry, bySection, byCountryAndSection))
                }
        }
    }

    private fun observeCollectibleSets() {
        viewModelScope.launch {
            collectibleSets.collect { sets ->
                val currentSetId = _state.value.selectedSetId
                if (currentSetId != null && sets.none { it.id == currentSetId }) {
                    handleSelectSet(null)
                } else if (currentSetId == null) {
                    val savedSetId = settingsRepository.lastSelectedCatalogSetId.value
                    if (savedSetId.isNotBlank()) {
                        val matchingSet = sets.find { it.id == savedSetId }
                        if (matchingSet != null) {
                            handleSelectSet(matchingSet, persist = false)
                        }
                    }
                }
            }
        }
    }

    private fun observeItemCountsAndEvents() {
        viewModelScope.launch {
            appEventBus.referenceItemEvents.collect { updatedItemId ->
                if (updatedItemId.isNotBlank()) {
                    val currentItems = _state.value.items ?: emptyList()
                    val index = currentItems.indexOfFirst { it.id == updatedItemId }
                    if (index != -1) {
                        val updated = repository.getReferenceItemById(updatedItemId).firstOrNull()
                        if (updated != null) {
                            val newItems =
                                currentItems.toMutableList().apply {
                                    set(index, updated)
                                }
                            reduce(CatalogAction.ItemsUpdated(newItems))
                            return@collect
                        }
                    }
                }
                refreshTrigger.value += 1
            }
        }
        viewModelScope.launch {
            appEventBus.aiIdentificationEvents.collect { event ->
                processIntent(CatalogIntent.SetAiIdentification(event.data, event.queryImageBase64))
            }
        }
        viewModelScope.launch {
            appEventBus.visualSearchEvents.collect { payload ->
                processIntent(CatalogIntent.SetVisualSearchResults(payload))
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
            combine(
                _state.map { it.toEffectiveScope() }.distinctUntilChanged(),
                refreshTrigger,
            ) { scope, _ -> scope }
                .flatMapLatest { scope ->
                    repository.searchReferenceItemsCount(scope.toEffectiveQuery(), scope.categoryId)
                }.collect { count ->
                    reduce(CatalogAction.TotalItemsUpdated(count))
                }
        }

        viewModelScope.launch {
            _state.map { Pair(it.toEffectiveScope(), it.sortQuery) }.distinctUntilChanged()
                .flatMapLatest { (scope, sortQuery) ->
                    reduce(CatalogAction.PageSet(0))
                    val effectiveQuery = scope.toEffectiveQuery()
                    var accumulated = emptyList<ReferenceItemModel>()
                    var lastLoadedPage = -1
                    combine(
                        _state.map { it.currentPage }.distinctUntilChanged(),
                        _state.map { it.totalItems }.distinctUntilChanged(),
                        refreshTrigger,
                    ) { page, _, _ -> page }.map { page ->
                        if (page > lastLoadedPage) {
                            val offset = page * pageSize
                            val newItems =
                                repository.searchReferenceItemsPaged(
                                    effectiveQuery, pageSize, offset, scope.categoryId, sortQuery,
                                ).firstOrNull() ?: emptyList()
                            accumulated = if (lastLoadedPage == -1) newItems else accumulated + newItems
                            lastLoadedPage = page
                        } else {
                            val countToLoad = (page + 1) * pageSize
                            accumulated =
                                repository.searchReferenceItemsPaged(
                                    effectiveQuery, countToLoad, 0, scope.categoryId, sortQuery,
                                ).firstOrNull() ?: emptyList()
                            lastLoadedPage = page
                        }
                        accumulated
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
            is CatalogIntent.SelectCountry -> handleSelectCountry(intent.country)
            is CatalogIntent.SelectCountryGroup -> handleSelectCountryGroup(intent.countryGroup)
            is CatalogIntent.SelectSection -> handleSelectSection(intent.section)
            is CatalogIntent.SelectCountryAndSection -> handleSelectCountryAndSection(intent.country, intent.section)
            is CatalogIntent.SelectSet -> handleSelectSet(intent.set)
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
            is CatalogIntent.LoadVariants,
            is CatalogIntent.LoadMajorVariants,
            is CatalogIntent.LoadMinorVariants,
            is CatalogIntent.LoadOverprintVariants,
            -> handleLoadVariantsIntent(intent)
            is CatalogIntent.SaveImage -> handleSaveImage(intent.itemId, intent.imageData)
            is CatalogIntent.DeleteReferenceItem -> handleDeleteReferenceItem(intent.id, intent.onError)
            is CatalogIntent.RemoveItemFromSet -> handleRemoveItemFromSet(intent.setId, intent.referenceItemId)
            is CatalogIntent.AddItemToSet -> handleAddItemToSet(intent.setId, intent.referenceItemId)
            is CatalogIntent.RemoveItemFromTheme -> handleRemoveItemFromTheme(intent.themeId, intent.referenceItemId)
            is CatalogIntent.AddItemToTheme -> handleAddItemToTheme(intent.themeId, intent.referenceItemId)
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
            is CatalogIntent.SetVisualSearchResults -> reduce(CatalogAction.SetVisualSearchResults(intent.payload))
            is CatalogIntent.ClearVisualSearchResults -> reduce(CatalogAction.SetVisualSearchResults(null))
            is CatalogIntent.RepeatVisualSearch -> {
                val currentPayload = _state.value.visualSearchResults ?: return
                val updatedPayload = nativeVisualSearchUseCase?.repeatSearch(currentPayload)
                if (updatedPayload != null) {
                    reduce(CatalogAction.SetVisualSearchResults(updatedPayload))
                }
            }
            is CatalogIntent.DismissAiIdentificationDialog -> reduce(CatalogAction.SetAiIdentification(null, null))
            is CatalogIntent.SetAiIdentification -> reduce(CatalogAction.SetAiIdentification(intent.data, intent.queryImageBase64))
            is CatalogIntent.SetSidebarVisible -> {
                settingsRepository.updateCatalogSidebarVisible(intent.visible)
                reduce(CatalogAction.SidebarVisibilityChanged(intent.visible))
            }
            is CatalogIntent.ToggleSidebar -> {
                val next = !_state.value.isSidebarVisible
                settingsRepository.updateCatalogSidebarVisible(next)
                reduce(CatalogAction.SidebarVisibilityChanged(next))
            }
            is CatalogIntent.SetSelectionBarVisible -> {
                settingsRepository.updateCatalogSelectionBarVisible(intent.visible)
                reduce(CatalogAction.SelectionBarVisibilityChanged(intent.visible))
            }
            is CatalogIntent.ToggleSelectionBar -> {
                val next = !_state.value.isSelectionBarVisible
                settingsRepository.updateCatalogSelectionBarVisible(next)
                reduce(CatalogAction.SelectionBarVisibilityChanged(next))
            }
            is CatalogIntent.SetSidebarMode -> {
                settingsRepository.updateLastCatalogSidebarMode(intent.mode.name)
                reduce(CatalogAction.SidebarModeChanged(intent.mode))
            }
            is CatalogIntent.SelectTheme -> handleSelectTheme(intent.themeId)
            is CatalogIntent.SetFilterMissingFromCollection -> reduce(CatalogAction.FilterMissingChanged(intent.filter))
            is CatalogIntent.ClearAllFilters -> handleClearAllFilters()
            is CatalogIntent.ClearGeographicFilters -> handleClearGeographicFilters()
        }
    }

    private fun reduceHierarchyAction(
        currentState: CatalogViewState,
        action: CatalogAction,
    ): CatalogViewState? = reduceGeographicAction(currentState, action) ?: reduceThematicAction(currentState, action)

    private fun reduceGeographicAction(
        currentState: CatalogViewState,
        action: CatalogAction,
    ): CatalogViewState? =
        when (action) {
            is CatalogAction.CountrySelected -> {
                val isGeo = currentState.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC
                currentState.copy(
                    geoCountryId = action.countryId,
                    geoCountryGroupId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    selectedCountryId = if (isGeo) action.countryId else null,
                    selectedCountryGroupId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else currentState.selectedThemeId,
                    currentPage = 0,
                )
            }
            is CatalogAction.CountryGroupSelected -> {
                val isGeo = currentState.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC
                currentState.copy(
                    geoCountryGroupId = action.countryGroupId,
                    geoCountryId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    selectedCountryGroupId = if (isGeo) action.countryGroupId else null,
                    selectedCountryId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else currentState.selectedThemeId,
                    currentPage = 0,
                )
            }
            is CatalogAction.SectionSelected -> {
                val isGeo = currentState.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC
                currentState.copy(
                    geoSectionId = action.sectionId,
                    geoSetId = null,
                    selectedSectionId = if (isGeo) action.sectionId else null,
                    selectedSetId = null,
                    selectedThemeId = if (isGeo) null else currentState.selectedThemeId,
                    currentPage = 0,
                )
            }
            is CatalogAction.SetSelected -> {
                val isGeo = currentState.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC
                val base = handleReduceSetSelected(currentState, action.setId)
                base.copy(
                    geoSetId = action.setId,
                    selectedSetId = if (isGeo) action.setId else null,
                    selectedThemeId = if (isGeo) null else currentState.selectedThemeId,
                    currentPage = 0,
                )
            }
            is CatalogAction.CatalogSectionsUpdated -> currentState.copy(catalogSections = action.sections)
            is CatalogAction.AllSectionsUpdated -> currentState.copy(allSections = action.sections)
            is CatalogAction.ItemCountsUpdated ->
                currentState.copy(
                    itemCountsByCountry = action.byCountry,
                    itemCountsBySection = action.bySection,
                    itemCountsByCountryAndSection = action.byCountryAndSection,
                )
            is CatalogAction.CountriesUpdated -> currentState.copy(countries = action.countries)
            is CatalogAction.CountryGroupsUpdated -> currentState.copy(countryGroups = action.countryGroups)
            is CatalogAction.GeographicFiltersCleared ->
                currentState.copy(
                    geoCountryId = null,
                    geoCountryGroupId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    selectedCountryId = null,
                    selectedCountryGroupId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    currentPage = 0,
                )
            else -> null
        }

    private fun reduceThematicAction(
        currentState: CatalogViewState,
        action: CatalogAction,
    ): CatalogViewState? =
        when (action) {
            is CatalogAction.SidebarModeChanged -> {
                when (action.mode) {
                    org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC ->
                        currentState.copy(
                            sidebarMode = org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC,
                            selectedCountryId = null,
                            selectedCountryGroupId = null,
                            selectedSectionId = null,
                            selectedSetId = null,
                            selectedThemeId = currentState.thematicThemeId,
                            currentPage = 0,
                        )
                    org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC ->
                        currentState.copy(
                            sidebarMode = org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC,
                            selectedThemeId = null,
                            selectedCountryId = currentState.geoCountryId,
                            selectedCountryGroupId = currentState.geoCountryGroupId,
                            selectedSectionId = currentState.geoSectionId,
                            selectedSetId = currentState.geoSetId,
                            currentPage = 0,
                        )
                }
            }
            is CatalogAction.ThemeSelected -> {
                val isThematic = currentState.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC
                currentState.copy(
                    thematicThemeId = action.themeId,
                    selectedThemeId = if (isThematic) action.themeId else null,
                    selectedCountryId = if (isThematic) null else currentState.selectedCountryId,
                    selectedCountryGroupId = if (isThematic) null else currentState.selectedCountryGroupId,
                    selectedSectionId = if (isThematic) null else currentState.selectedSectionId,
                    selectedSetId = if (isThematic) null else currentState.selectedSetId,
                    currentPage = 0,
                )
            }
            is CatalogAction.FilterMissingChanged ->
                currentState.copy(
                    filterMissingFromCollection = action.filter,
                    currentPage = 0,
                )
            is CatalogAction.ThemesUpdated -> currentState.copy(themes = action.themes)
            is CatalogAction.ThematicMetricsUpdated -> currentState.copy(thematicMetrics = action.metrics)
            is CatalogAction.ThematicTotalItemsUpdated -> currentState.copy(thematicTotalItems = action.count)
            is CatalogAction.AllFiltersCleared ->
                currentState.copy(
                    searchQuery = "",
                    searchChips = emptyList(),
                    geoCountryId = null,
                    geoCountryGroupId = null,
                    geoSectionId = null,
                    geoSetId = null,
                    thematicThemeId = null,
                    selectedCountryId = null,
                    selectedCountryGroupId = null,
                    selectedSectionId = null,
                    selectedSetId = null,
                    selectedThemeId = null,
                    filterMissingFromCollection = false,
                    currentPage = 0,
                )
            else -> null
        }

    private fun reduce(action: CatalogAction) {
        _state.update { currentState ->
            reduceHierarchyAction(currentState, action) ?: when (action) {
                is CatalogAction.CustomToolsUpdated -> currentState.copy(customTools = action.tools)
                is CatalogAction.CategoriesUpdated -> currentState.copy(categories = action.categories)
                is CatalogAction.ActiveDatabaseNameUpdated -> {
                    resetScrollPositions()
                    currentState.copy(
                        activeDatabaseName = action.dbName,
                        databaseTotalItems = null,
                        items = null,
                    )
                }
                is CatalogAction.DatabaseTotalItemsUpdated -> currentState.copy(databaseTotalItems = action.count)
                is CatalogAction.TotalItemsUpdated -> currentState.copy(totalItems = action.count)
                is CatalogAction.ItemsUpdated -> currentState.copy(items = action.items)
                is CatalogAction.ActiveCategorySet -> {
                    resetScrollPositions()
                    val filter =
                        queryFilterCoordinator.onActiveCategoryUpdated(
                            currentState.toQueryFilterState(),
                            action.categoryId,
                            persist = false,
                        )
                    currentState.applyQueryFilter(filter)
                }
                is CatalogAction.SortQuerySet -> {
                    resetScrollPositions()
                    val filter =
                        queryFilterCoordinator.onSortQueryUpdated(
                            currentState.toQueryFilterState(),
                            action.query,
                            persist = false,
                        )
                    currentState.applyQueryFilter(filter)
                }
                is CatalogAction.SearchQuerySet -> {
                    resetScrollPositions()
                    val filter =
                        queryFilterCoordinator.onSearchQueryUpdated(
                            currentState.toQueryFilterState(),
                            action.query,
                            persist = false,
                        )
                    currentState.applyQueryFilter(filter)
                }
                is CatalogAction.PageSet -> {
                    val filter =
                        queryFilterCoordinator.onPageUpdated(
                            currentState.toQueryFilterState(),
                            action.page,
                        )
                    currentState.applyQueryFilter(filter)
                }
                is CatalogAction.VariantCacheUpdated ->
                    currentState.copy(variantCache = currentState.variantCache + (action.key to action.list))
                is CatalogAction.DynamicDetailsUpdated -> currentState.copy(dynamicDetails = action.keys)
                is CatalogAction.SetVisualSearchResults -> currentState.copy(visualSearchResults = action.payload)
                is CatalogAction.SetAiIdentification ->
                    currentState.copy(
                        activeAiIdentification = action.data,
                        aiQueryImageBase64 = action.queryImageBase64,
                        showAiIdentificationDialog = action.data != null,
                    )
                is CatalogAction.SidebarVisibilityChanged -> currentState.copy(isSidebarVisible = action.visible)
                is CatalogAction.SelectionBarVisibilityChanged -> currentState.copy(isSelectionBarVisible = action.visible)
                else -> currentState
            }
        }
    }

    private fun handleReduceSetSelected(
        currentState: CatalogViewState,
        setId: String?,
    ): CatalogViewState {
        val cleanedQuery = org.edranor.omnix.ui.components.removeSetFilter(currentState.searchQuery)
        return if (cleanedQuery != currentState.searchQuery) {
            val filter =
                queryFilterCoordinator.onSearchQueryUpdated(
                    currentState.toQueryFilterState(),
                    cleanedQuery,
                    persist = false,
                )
            currentState.applyQueryFilter(filter).copy(selectedSetId = setId)
        } else {
            currentState.copy(selectedSetId = setId)
        }
    }

    private fun CatalogViewState.toQueryFilterState() =
        QueryFilterState(
            searchQuery = searchQuery,
            sortQuery = sortQuery,
            activeCategoryId = activeCategoryId,
            currentPage = currentPage,
            searchChips = searchChips,
            sortChips = sortChips,
        )

    private fun CatalogViewState.applyQueryFilter(filter: QueryFilterState) =
        copy(
            searchQuery = filter.searchQuery,
            sortQuery = filter.sortQuery,
            activeCategoryId = filter.activeCategoryId,
            currentPage = filter.currentPage,
            searchChips = filter.searchChips,
            sortChips = filter.sortChips,
        )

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

    /** Sets the active country filter, resetting section and set cascading selections. */
    fun selectCountry(country: CountryModel?) = processIntent(CatalogIntent.SelectCountry(country))

    /** Sets the active country group filter, resetting section and set cascading selections. */
    fun selectCountryGroup(countryGroup: CountryGroupModel?) = processIntent(CatalogIntent.SelectCountryGroup(countryGroup))

    /** Sets the active catalog section filter, resetting set cascading selections. */
    fun selectSection(section: CatalogSectionModel?) = processIntent(CatalogIntent.SelectSection(section))

    /** Sets the active collectible set filter. */
    fun selectSet(set: CollectibleSetModel?) = processIntent(CatalogIntent.SelectSet(set))

    /** Sets the active country and catalog section atomically. */
    fun selectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
    ) = processIntent(CatalogIntent.SelectCountryAndSection(country, section))

    /** Sets the visibility of the sections navigation sidebar. */
    fun setSidebarVisible(visible: Boolean) = processIntent(CatalogIntent.SetSidebarVisible(visible))

    /** Toggles the visibility of the sections navigation sidebar. */
    fun toggleSidebar() = processIntent(CatalogIntent.ToggleSidebar)

    /** Sets the visibility of the active selection bar. */
    fun setSelectionBarVisible(visible: Boolean) = processIntent(CatalogIntent.SetSelectionBarVisible(visible))

    /** Toggles the visibility of the active selection bar. */
    fun toggleSelectionBar() = processIntent(CatalogIntent.ToggleSelectionBar)

    /** Sets the sidebar navigation mode (geographic vs thematic). */
    fun setSidebarMode(mode: org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode) =
        processIntent(CatalogIntent.SetSidebarMode(mode))

    /** Sets the active theme filter. */
    fun selectTheme(themeId: String?) = processIntent(CatalogIntent.SelectTheme(themeId))

    /** Sets the filter to show only missing items in the current collection scope. */
    fun setFilterMissingFromCollection(filter: Boolean) = processIntent(CatalogIntent.SetFilterMissingFromCollection(filter))

    /** Clears all active filters including search, geographic, thematic, and missing filters. */
    fun clearAllFilters() = processIntent(CatalogIntent.ClearAllFilters)

    /** Clears active geographic and set filters while preserving active theme and search query. */
    fun clearGeographicFilters() = processIntent(CatalogIntent.ClearGeographicFilters)

    private fun handleClearAllFilters() {
        settingsRepository.updateLastSearchQuery("")
        settingsRepository.updateLastSelectedCountryId("")
        settingsRepository.updateLastSelectedCountryGroupId("")
        settingsRepository.updateLastSelectedSectionId("")
        settingsRepository.updateLastSelectedThemeId("")
        reduce(CatalogAction.AllFiltersCleared)
    }

    private fun handleClearGeographicFilters() {
        settingsRepository.updateLastSelectedCountryId("")
        settingsRepository.updateLastSelectedCountryGroupId("")
        settingsRepository.updateLastSelectedSectionId("")
        reduce(CatalogAction.GeographicFiltersCleared)
    }

    private fun handleSelectTheme(
        themeId: String?,
        persist: Boolean = true,
    ) {
        if (persist) {
            settingsRepository.updateLastSelectedThemeId(themeId ?: "")
        }
        reduce(CatalogAction.ThemeSelected(themeId))
    }

    /**
     * Assigns one or more reference items to a specific catalog section (or clears their section when [sectionId] is null).
     *
     * @param itemIds Reference item identifiers to update.
     * @param sectionId Target catalog section ID, or null to unassign.
     * @param onSuccess Callback invoked on completion.
     * @param onError Callback invoked if the update fails.
     */
    fun assignItemsToSection(
        itemIds: List<String>,
        sectionId: String?,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.transaction {
                    for (itemId in itemIds) {
                        repository.updateReferenceItemSection(itemId, sectionId)
                    }
                }
                refreshTrigger.value += 1
                appEventBus.notifyReferenceItemUpdated()
                onSuccess()
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("CatalogViewModel", "Failed to assign items to section: ${e.message}", e)
                onError(e.message ?: "Failed to assign items to section")
            }
        }
    }

    /** Persists a catalog section and selects it. */
    fun saveSection(section: CatalogSectionModel) {
        viewModelScope.launch {
            try {
                val repo = catalogSectionRepository ?: return@launch
                val savedId = repo.saveSection(section)
                repository.backfillSectionIds(section.categoryId)
                selectSection(section.copy(id = savedId))
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("CatalogViewModel", "Failed to save section '${section.name}': ${e.message}", e)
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
                    repository.backfillSectionIds(section.categoryId)
                    selectSection(section.copy(id = savedId))
                    return@launch
                }
                val newGroupId =
                    groupRepo.saveGroup(
                        org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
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
                repository.backfillSectionIds(section.categoryId)
                selectSection(scopedSection.copy(id = savedId))
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.e("CatalogViewModel", "Failed to save section with new group '$groupName': ${e.message}", e)
            }
        }
    }

    private fun handleSelectCountry(
        country: CountryModel?,
        persist: Boolean = true,
    ) {
        if (persist) {
            settingsRepository.updateLastSelectedCountryId(country?.id ?: "")
            settingsRepository.updateLastSelectedCountryGroupId("")
            settingsRepository.updateLastSelectedSectionId("")
            settingsRepository.updateLastSelectedCatalogSetId("")
        }
        reduce(CatalogAction.CountrySelected(country?.id))
    }

    private fun handleSelectCountryGroup(
        countryGroup: CountryGroupModel?,
        persist: Boolean = true,
    ) {
        if (persist) {
            settingsRepository.updateLastSelectedCountryGroupId(countryGroup?.id ?: "")
            settingsRepository.updateLastSelectedCountryId("")
            settingsRepository.updateLastSelectedSectionId("")
            settingsRepository.updateLastSelectedCatalogSetId("")
        }
        reduce(CatalogAction.CountryGroupSelected(countryGroup?.id))
    }

    private fun handleSelectSection(
        section: CatalogSectionModel?,
        persist: Boolean = true,
    ) {
        if (persist) {
            settingsRepository.updateLastSelectedSectionId(section?.id ?: "")
            settingsRepository.updateLastSelectedCatalogSetId("")
        }
        reduce(CatalogAction.SectionSelected(section?.id))
    }

    private fun handleSelectCountryAndSection(
        country: CountryModel?,
        section: CatalogSectionModel?,
        persist: Boolean = true,
    ) {
        if (persist) {
            settingsRepository.updateLastSelectedCountryId(country?.id ?: "")
            settingsRepository.updateLastSelectedCountryGroupId("")
            settingsRepository.updateLastSelectedSectionId(section?.id ?: "")
            settingsRepository.updateLastSelectedCatalogSetId("")
        }
        reduce(CatalogAction.CountrySelected(country?.id))
        reduce(CatalogAction.SectionSelected(section?.id))
    }

    private fun handleSelectSet(
        set: CollectibleSetModel?,
        persist: Boolean = true,
    ) {
        val newSetId = set?.id
        if (persist) {
            settingsRepository.updateLastSelectedCatalogSetId(newSetId ?: "")
        }
        reduce(CatalogAction.SetSelected(newSetId))
    }

    private fun handleSetActiveCategory(categoryId: String?) {
        if (_state.value.activeCategoryId != categoryId) {
            val isCategorySwitch = _state.value.activeCategoryId != null
            settingsRepository.updateLastActiveCategoryId(categoryId ?: "")
            reduce(CatalogAction.ActiveCategorySet(categoryId))
            if (isCategorySwitch) {
                reduce(CatalogAction.CountrySelected(null))
                reduce(CatalogAction.CountryGroupSelected(null))
                reduce(CatalogAction.SectionSelected(null))
                reduce(CatalogAction.SetSelected(null))
                settingsRepository.updateLastSelectedCountryId("")
                settingsRepository.updateLastSelectedCountryGroupId("")
                settingsRepository.updateLastSelectedSectionId("")
                settingsRepository.updateLastSelectedCatalogSetId("")
            }
        }
    }

    private fun resetFiltersIfPresent() {
        val s = _state.value
        if (s.searchQuery.isNotEmpty() || s.sortQuery.isNotEmpty() || s.activeCategoryId != null) {
            val resetState = queryFilterCoordinator.resetFilters(s.toQueryFilterState(), persist = true)
            _state.update { currentState ->
                currentState.applyQueryFilter(resetState)
            }
        }
    }

    /**
     * Scoping parameters combined with free-text search to form the effective query for the catalog repository.
     */
    internal data class CatalogEffectiveScope(
        val query: String,
        val categoryId: String?,
        val countryId: String?,
        val countryGroupId: String?,
        val sectionId: String?,
        val setId: String?,
        val themeId: String? = null,
        val isThematicMode: Boolean = false,
        val filterMissing: Boolean = false,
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
            } else if (isThematicMode) {
                tokens.add("theme IS NOT NULL")
            }

            if (filterMissing) {
                tokens.add("missing:true")
            }

            if (baseQuery.isNotBlank()) {
                tokens.add(0, if (tokens.isEmpty()) baseQuery else "($baseQuery)")
            }

            return tokens.joinToString(" AND ")
        }
    }

    internal fun CatalogViewState.toEffectiveScope(): CatalogEffectiveScope =
        CatalogEffectiveScope(
            query = searchQuery,
            categoryId = activeCategoryId,
            countryId = selectedCountryId,
            countryGroupId = selectedCountryGroupId,
            sectionId = selectedSectionId,
            setId = selectedSetId,
            themeId = selectedThemeId,
            isThematicMode = sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC,
            filterMissing = filterMissingFromCollection,
        )

    /** Returns effective scoped search query combining ad-hoc query with active cascading filters. */
    fun getEffectiveSearchQuery(): String = _state.value.toEffectiveScope().toEffectiveQuery()

    /** Returns all matching reference item IDs in the current catalog view order (unpaginated). */
    suspend fun getAllFilteredItemIds(): List<String> {
        val s = _state.value
        return repository.searchReferenceItemIds(
            query = getEffectiveSearchQuery(),
            categoryId = s.activeCategoryId,
            sortQuery = s.sortQuery,
        ).firstOrNull().orEmpty()
    }

    /** Returns total matching items count for the query within the active category and cascading scopes. */
    suspend fun getMatchCount(query: String): Long {
        val s = _state.value
        val effective =
            CatalogEffectiveScope(
                query = query,
                categoryId = s.activeCategoryId,
                countryId = s.selectedCountryId,
                countryGroupId = s.selectedCountryGroupId,
                sectionId = s.selectedSectionId,
                setId = s.selectedSetId,
                themeId = s.selectedThemeId,
                isThematicMode = s.sidebarMode == org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC,
                filterMissing = s.filterMissingFromCollection,
            ).toEffectiveQuery()
        return repository.searchReferenceItemsCount(effective, s.activeCategoryId).firstOrNull() ?: 0L
    }

    private fun handleExecuteTool(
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
                    onVisualSearchResults = { payload -> processIntent(CatalogIntent.SetVisualSearchResults(payload)) },
                    onAiIdentification = { data, queryImage ->
                        processIntent(CatalogIntent.SetAiIdentification(data, queryImage))
                    },
                )
            if (updated) {
                refreshTrigger.value += 1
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
            val coordinator = customToolActionCoordinator ?: return@launch
            val updated =
                coordinator.executeToolOnMultiple(
                    tool = tool,
                    items = items,
                    onStatusChange = { runningName -> _state.update { it.copy(runningToolName = runningName) } },
                    onMessage = { msg -> _uiEvents.emit(msg) },
                    onVisualSearchResults = { payload -> processIntent(CatalogIntent.SetVisualSearchResults(payload)) },
                    onAiIdentification = { data, queryImage ->
                        processIntent(CatalogIntent.SetAiIdentification(data, queryImage))
                    },
                )
            if (updated) {
                refreshTrigger.value += 1
            }
        }
    }

    /** Executes a custom tool in bulk across a collection of reference items. */
    fun executeToolOnMultiple(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ) = processIntent(CatalogIntent.ExecuteToolOnMultiple(tool, items))

    /** Fetches all reference items matching the active search query and category filters without pagination. */
    suspend fun getAllMatchingItems(): List<ReferenceItemModel> {
        val catId = _state.value.activeCategoryId ?: return emptyList()
        val query = getEffectiveSearchQuery()
        val sortQuery = _state.value.sortQuery
        return repository.searchReferenceItemsPaged(
            query,
            Long.MAX_VALUE,
            0,
            catId,
            sortQuery,
        ).firstOrNull() ?: emptyList()
    }

    /**
     * Executes native Cloud Gemini AI stamp identification on a stamp image.
     *
     * @param queryImageBase64 Stamp image encoded as base64 or data URI.
     */
    fun executeGeminiStampSearch(queryImageBase64: String? = null) {
        val imageBase64 = queryImageBase64?.takeIf { it.isNotBlank() }
        if (imageBase64 == null) {
            viewModelScope.launch {
                _uiEvents.emit("Please select or capture a stamp image to identify.")
            }
            return
        }
        viewModelScope.launch {
            val service = geminiAiService
            if (service == null) {
                _uiEvents.emit("Vision AI Service is not available.")
                return@launch
            }
            val activeCategoryName =
                _state.value.activeCategoryId?.let { activeId ->
                    _state.value.categories.firstOrNull { it.id == activeId }?.name
                }
            val visionConfig =
                org.edranor.omnix.feature.ai.domain.VisionAiConfig
                    .resolveFromSettings(settingsRepository)
                    .copy(categoryName = activeCategoryName)
            if (visionConfig.provider.requiresApiKey && visionConfig.apiKey.isNullOrBlank()) {
                _uiEvents.emit(
                    "${visionConfig.provider.displayName} API key is not configured. Please enter your API key in Settings > APIs.",
                )
                return@launch
            }
            _state.update { it.copy(runningToolName = "Identifying Item with ${visionConfig.provider.displayName}...") }
            try {
                val result =
                    if (service is org.edranor.omnix.feature.ai.domain.VisionAiService) {
                        service.identifyItemFromBase64(imageBase64, visionConfig)
                    } else {
                        service.identifyStampFromBase64(imageBase64, visionConfig.apiKey.orEmpty())
                    }
                result.fold(
                    onSuccess = { data ->
                        processIntent(CatalogIntent.SetAiIdentification(data, imageBase64))
                    },
                    onFailure = { error ->
                        _uiEvents.emit("${visionConfig.provider.displayName} Identification failed: ${error.message ?: "Unknown error"}")
                    },
                )
            } finally {
                _state.update { it.copy(runningToolName = null) }
            }
        }
    }

    /**
     * Identifies a stamp image from raw image bytes using native Cloud Gemini AI.
     *
     * @param bytes Raw image binary bytes.
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    fun identifyStampBytes(bytes: ByteArray) {
        val base64Uri = "data:image/jpeg;base64," + kotlin.io.encoding.Base64.encode(bytes)
        executeGeminiStampSearch(base64Uri)
    }

    /**
     * Executes native offline visual similarity search from raw image bytes.
     *
     * @param bytes Raw image binary bytes (JPEG, PNG, WebP).
     */
    fun executeNativeVisualSearch(bytes: ByteArray) {
        viewModelScope.launch(Dispatchers.Default) {
            val useCase = nativeVisualSearchUseCase
            if (useCase == null) {
                _uiEvents.emit("Native visual search engine is unavailable.")
                return@launch
            }
            val payload = useCase.execute(bytes)
            if (payload != null) {
                processIntent(CatalogIntent.SetVisualSearchResults(payload))
            } else {
                _uiEvents.emit("Could not process image or decode visual features.")
            }
        }
    }

    /** Returns autocomplete field value suggestions for a query within active category and cascading scopes. */
    suspend fun getFieldSuggestions(
        field: String,
        queryString: String,
    ): List<String> {
        val s = _state.value
        val effective =
            CatalogEffectiveScope(
                query = queryString,
                categoryId = s.activeCategoryId,
                countryId = if (isCountryScopeField(field)) null else s.selectedCountryId,
                countryGroupId = if (isCountryScopeField(field)) null else s.selectedCountryGroupId,
                sectionId = if (isSectionScopeField(field)) null else s.selectedSectionId,
                setId = if (isSetScopeField(field)) null else s.selectedSetId,
            ).toEffectiveQuery()
        return repository.getFieldSuggestions(field, effective, s.activeCategoryId)
    }

    private fun handleLoadVariantsIntent(intent: CatalogIntent) {
        when (intent) {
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
            else -> Unit
        }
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
        val query = getEffectiveSearchQuery()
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
        val query = getEffectiveSearchQuery()
        val bulkOps = bulkInventoryOperationsUseCase ?: return
        viewModelScope.launch {
            try {
                bulkOps.bulkAddToInventory(catId, query, options)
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
        val query = getEffectiveSearchQuery()
        val bulkOps = bulkInventoryOperationsUseCase ?: return
        viewModelScope.launch {
            try {
                bulkOps.bulkAddToWishlist(catId, query)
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

    /** Creates a new physical storage location inline and invokes [onCreated] with its generated ID. */
    fun createLocation(
        name: String,
        type: String,
        parentLocationId: String? = null,
        onCreated: (String) -> Unit = {},
        onError: ((String) -> Unit)? = null,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val repo = inventoryRepository ?: return
        viewModelScope.launch {
            try {
                val location =
                    LocationModel(
                        id = "loc_" + org.edranor.omnix.core.utils.generateUuidString(),
                        categoryId = null,
                        parentLocationId = parentLocationId,
                        type = type.trim().ifBlank { "Album" },
                        name = trimmedName,
                        children = emptyList(),
                    )
                repo.insertLocation(location)
                onCreated(location.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError?.invoke(e.message ?: "Failed to create location")
            }
        }
    }

    /** Returns total items count in the active category across all countries and sections. */
    suspend fun getCategoryTotalCount(): Long {
        val catId = _state.value.activeCategoryId ?: return 0L
        return repository.searchReferenceItemsCount("", catId).firstOrNull() ?: 0L
    }

    /** Exports catalog search results to CSV format for the given query, or effective view query if null. */
    suspend fun exportCsv(
        query: String? = null,
        redactionOptions: org.edranor.omnix.exporter.ExportRedactionOptions =
            org.edranor.omnix.exporter.ExportRedactionOptions.INCLUDE_ALL,
        includeImages: Boolean = true,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String? {
        val catId = _state.value.activeCategoryId ?: return null
        val effectiveQuery = query ?: getEffectiveSearchQuery()
        return exportUseCases?.exportCsv(catId, effectiveQuery, _state.value.sortQuery, redactionOptions, includeImages, onProgress)
    }

    /** Exports catalog search results to JSON format for the given query, or effective view query if null. */
    suspend fun exportJson(
        includeImages: Boolean = true,
        datasetIds: Set<String>? = null,
        query: String? = null,
        includeSets: Boolean = true,
        includeSections: Boolean = true,
        redactionOptions: org.edranor.omnix.exporter.ExportRedactionOptions =
            org.edranor.omnix.exporter.ExportRedactionOptions.INCLUDE_ALL,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String? {
        val catId = _state.value.activeCategoryId ?: return null
        val effectiveQuery = query ?: getEffectiveSearchQuery()
        return exportUseCases?.exportJson(
            categoryId = catId,
            query = effectiveQuery,
            sortQueryStr = _state.value.sortQuery,
            includeImages = includeImages,
            datasetIds = datasetIds,
            includeSets = includeSets,
            includeSections = includeSections,
            redactionOptions = redactionOptions,
            onProgress = onProgress,
        )
    }

    private fun handleSaveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        viewModelScope.launch {
            try {
                imageManagementUseCases?.saveImage(itemId, imageData)
                appEventBus.notifyReferenceItemUpdated(itemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("CatalogViewModel", "Failed to save image for item $itemId: ${e.message}", e)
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

    private fun handleRemoveItemFromSet(
        setId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch {
            try {
                setRepository?.removeItemFromSet(setId, referenceItemId)
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun handleAddItemToSet(
        setId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch {
            try {
                setRepository?.addItemToSet(setId, referenceItemId)
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun handleRemoveItemFromTheme(
        themeId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch {
            try {
                themeRepository?.removeItemFromTheme(themeId, referenceItemId)
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun handleAddItemToTheme(
        themeId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch {
            try {
                themeRepository?.addItemsToTheme(themeId, listOf(referenceItemId))
                refreshTrigger.value += 1
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    /** Removes a reference item from a collectible set. */
    fun removeItemFromSet(
        setId: String,
        referenceItemId: String,
    ) = processIntent(CatalogIntent.RemoveItemFromSet(setId, referenceItemId))

    /** Adds a reference item to a collectible set. */
    fun addItemToSet(
        setId: String,
        referenceItemId: String,
    ) = processIntent(CatalogIntent.AddItemToSet(setId, referenceItemId))

    /** Removes a reference item from a theme. */
    fun removeItemFromTheme(
        themeId: String,
        referenceItemId: String,
    ) = processIntent(CatalogIntent.RemoveItemFromTheme(themeId, referenceItemId))

    /** Adds a reference item to a theme. */
    fun addItemToTheme(
        themeId: String,
        referenceItemId: String,
    ) = processIntent(CatalogIntent.AddItemToTheme(themeId, referenceItemId))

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

    /**
     * Loads reference metadata (schema, publishers, data sources, tags) needed to populate the
     * manual catalog item creation dialog.
     */
    suspend fun loadCreateItemMetadata(): CreateItemMetadata {
        val categoryRules = getCategorySchema().toMutableList()
        val existingNames = categoryRules.map { it.name.lowercase() }.toSet()
        val existingAliases = categoryRules.flatMap { it.import_aliases ?: emptyList() }.map { it.lowercase() }.toSet()
        val effectiveCoreSchema =
            (coreSchemaManager.getCoreSchema() + CoreSchemaManager.DEFAULT_SCHEMA).distinctBy {
                it.name.lowercase()
            }
        effectiveCoreSchema.forEach { coreField ->
            val fixedName = coreField.name
            val existingIndex =
                categoryRules.indexOfFirst { rule ->
                    rule.name.equals(fixedName, ignoreCase = true) ||
                        rule.import_aliases?.any { it.equals(fixedName, ignoreCase = true) } == true ||
                        (
                            coreField.core_mapping != null &&
                                (
                                    rule.core_mapping.equals(coreField.core_mapping, ignoreCase = true) ||
                                        rule.name.equals(coreField.core_mapping, ignoreCase = true)
                                )
                        )
                }
            if (existingIndex != -1) {
                val existing = categoryRules[existingIndex]
                if (existing.core_mapping == null && coreField.core_mapping != null) {
                    categoryRules[existingIndex] = existing.copy(core_mapping = coreField.core_mapping)
                }
            } else if (fixedName.lowercase() !in existingNames && fixedName.lowercase() !in existingAliases) {
                categoryRules.add(coreField.copy())
            }
        }

        val publishers =
            loadCreateItemField("publishers", emptyList()) {
                repository.getAllPublishers()
            }
        val dataSources =
            loadCreateItemField("data sources", emptyList()) {
                repository.getAllDataSources()
            }
        val tags =
            loadCreateItemField("tags", emptyList()) {
                (getFieldSuggestions("Themes", "") + getFieldSuggestions("Tags", ""))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .sorted()
            }

        return CreateItemMetadata(
            validationRules = categoryRules,
            publishers = publishers,
            dataSources = dataSources,
            allTags = tags,
        )
    }

    private suspend inline fun <T> loadCreateItemField(
        label: String,
        fallback: T,
        block: () -> T,
    ): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OmnixLogger.w("CatalogViewModel", "Failed to load $label: ${e.message}")
            fallback
        }

    /**
     * Searches catalog reference items within the active category for variant linking.
     */
    suspend fun searchReferenceItemsForVariant(query: String): List<ReferenceItemModel> {
        val catId = _state.value.activeCategoryId ?: return emptyList()
        return try {
            searchUseCases?.searchReferenceItems(query, catId) ?: emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Manually creates a new catalog reference item in the active category and refreshes the catalog list.
     */
    fun createReferenceItem(
        params: CreateReferenceItemParams,
        onSuccess: (ReferenceItemModel) -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            try {
                val created = createReferenceItemUseCase.createReferenceItem(params)
                if (created != null) {
                    refreshTrigger.value += 1
                    onSuccess(created)
                } else {
                    onError("Failed to load newly created catalog item")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("CatalogViewModel", "Failed to create catalog item: ${e.message}", e)
                onError("Failed to create catalog item: ${e.message}")
            }
        }
    }
}

/**
 * Reference metadata required by the manual catalog item creation dialog.
 */
data class CreateItemMetadata(
    val validationRules: List<FieldDefinition> = emptyList(),
    val publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel> = emptyList(),
    val dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel> = emptyList(),
    val allTags: List<String> = emptyList(),
)
