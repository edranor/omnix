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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.AiIdentificationData
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.api.ActiveItemInfo
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.ItemDetailsAutocompleteUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.ItemDetailsNavigationUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.LoadItemVariantsUseCase
import org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases
import org.edranor.omnix.feature.catalog.domain.usecase.UpdateItemDetailsUseCase
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository

/**
 * ViewModel managing the reference item details, image galleries, variants,
 * tag assignments, autocomplete suggestions, and item-to-item navigation.
 *
 * @param referenceItemsRepository Repository for reference item persistence and variant retrieval.
 * @param categoriesRepository Repository for category definitions and lookup.
 * @param dataSourcesRepository Repository for external data sources.
 * @param customToolsManager Manager of available custom external tools.
 * @param databaseSettingsRepository Repository for global database-backed preferences.
 * @param imageManagementUseCases Use cases managing item images.
 * @param searchUseCases Use cases for catalog searching.
 * @param coreSchemaManager System core collectible schema manager.
 * @param categorySchemaUseCases Use cases for category schemas and blueprints.
 * @param autocompleteUseCase Autocomplete generation use case.
 * @param executeToolUseCase Tool execution use case.
 * @param navigationUseCase Linear item list navigation use case.
 * @param variantsUseCase Variant items loader use case.
 * @param updateItemDetailsUseCase Item details update and calculation use case.
 * @param inventoryRepository Repository for inventory items.
 * @param imageRepository Segregated repository for image operations.
 * @param tagRepository Segregated repository for tag operations.
 * @param variantsRepository Segregated repository for variant operations.
 * @param setRepository Segregated repository for collectible set operations.
 * @param priceRepository Repository for reference item catalog valuation prices.
 * @param conditionsRepository Repository for condition grades.
 * @param currenciesRepository Repository for currency exchange rates.
 * @param itemNotesRepository Segregated repository for item note operations.
 * @param appEventBus Event bus for database and reference item updates.
 */
@Suppress("TooManyFunctions")
class ItemDetailsViewModel(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val dataSourcesRepository: DataSourcesRepository,
    private val customToolsManager: CustomToolsManager? = null,
    private val databaseSettingsRepository: DatabaseSettingsRepository? = null,
    private val imageManagementUseCases: ImageManagementUseCases? = null,
    private val searchUseCases: SearchUseCases = SearchUseCases(referenceItemsRepository),
    private val coreSchemaManager: CoreSchemaManager,
    private val categorySchemaUseCases: CategorySchemaUseCases =
        CategorySchemaUseCases(categoriesRepository, coreSchemaManager, referenceItemsRepository),
    private val autocompleteUseCase: ItemDetailsAutocompleteUseCase =
        ItemDetailsAutocompleteUseCase(referenceItemsRepository, categoriesRepository, coreSchemaManager),
    private val executeToolUseCase: ExecuteToolUseCase? = null,
    private val navigationUseCase: ItemDetailsNavigationUseCase =
        ItemDetailsNavigationUseCase(referenceItemsRepository),
    variantsUseCase: LoadItemVariantsUseCase? = null,
    private val updateItemDetailsUseCase: UpdateItemDetailsUseCase =
        UpdateItemDetailsUseCase(referenceItemsRepository),
    inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository? = null,
    imageRepository: ImageRepository? = null,
    tagRepository: TagRepository? = null,
    variantsRepository: VariantsRepository? = null,
    setRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository? = null,
    priceRepository: ReferenceItemPriceRepository? = null,
    conditionsRepository: ConditionsRepository? = null,
    currenciesRepository: CurrenciesRepository? = null,
    itemNotesRepository: org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository? = null,
    catalogSectionRepository: CatalogSectionRepository? = null,
    themeRepository: org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository? = null,
    private val appEventBus: AppEventBus = DatabaseSettingsEventBus.defaultInstance,
    private val activeItemTracker: ActiveItemTracker? = null,
) : ViewModel() {
    private val inventoryRepository = inventoryRepository
    private val setRepository = setRepository
    private val imageRepository: ImageRepository? = imageRepository
    private val tagRepository: TagRepository? = tagRepository
    private val priceRepository: ReferenceItemPriceRepository? = priceRepository
    private val conditionsRepository: ConditionsRepository? = conditionsRepository
    private val currenciesRepository: CurrenciesRepository? = currenciesRepository
    private val itemNotesRepository: org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository? = itemNotesRepository
    private val catalogSectionRepository: CatalogSectionRepository? = catalogSectionRepository
    private val themeRepository: org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository? = themeRepository
    private val variantsUseCase: LoadItemVariantsUseCase? =
        variantsUseCase ?: variantsRepository?.let { LoadItemVariantsUseCase(it) }

    /**
     * User intents supported by the item details and editing view model.
     */
    sealed interface Intent {
        data class LoadItem(val id: String) : Intent

        data class ExecuteTool(val tool: CustomTool) : Intent

        /** Removes the reference item from the specified theme. */
        data class RemoveTheme(val themeId: String) : Intent

        /** Removes the reference item from the specified collectible set. */
        data class RemoveSet(val setId: String) : Intent

        /** Creates or assigns the reference item to a theme by name with optional parent. */
        data class AddTheme(val name: String, val parentThemeId: String? = null) : Intent

        data class InitNavigation(
            val query: String,
            val sortQuery: String,
            val categoryId: String?,
            val currentItemId: String? = null,
            val initialItemIds: List<String> = emptyList(),
            val totalCount: Int? = null,
        ) : Intent

        data object NavigateToNext : Intent

        data object NavigateToPrevious : Intent

        data class UpdateItemDetails(
            val title: String? = null,
            val issueDate: String?,
            val faceValue: String?,
            val faceValueInscription: String? = null,
            val additionalText: String? = null,
            val denominationText: String? = null,
            val updatedDetailsMap: Map<String, String>,
            val majorVariantRootSourceId: String? = null,
            val majorVariantRootSourceRef: String? = null,
            val minorVariantRootSourceId: String? = null,
            val minorVariantRootSourceRef: String? = null,
            val overprintRootSourceId: String? = null,
            val overprintRootSourceRef: String? = null,
            val updatedCatalogs: List<CatalogReference>? = null,
            val primaryImageId: String? = null,
            val sectionId: String? = null,
        ) : Intent

        data class ToggleTag(val tag: String, val assign: Boolean) : Intent

        data class AddImage(val imageData: ByteArray, val isAltImage: Boolean = false) : Intent

        data class ToggleAltImage(val imageId: String, val isAltImage: Boolean) : Intent

        data class DeleteImage(val imageId: String) : Intent

        data class SetPrimaryImage(val imageId: String) : Intent

        /** Sets or updates the caption for a catalog image. */
        data class UpdateImageCaption(val imageId: String, val caption: String?) : Intent

        data class ReorderImages(val imageIds: List<String>) : Intent

        data class UpdateCategorySchema(val newSchema: List<FieldDefinition>) : Intent

        /** Saves or updates a catalog valuation or price record for this item. */
        data class SaveCatalogPrice(
            val price: ReferenceItemPriceModel,
            val newCatalogNumber: String? = null,
        ) : Intent

        /** Deletes a catalog valuation or price record by ID. */
        data class DeleteCatalogPrice(val priceId: String) : Intent

        /** Dismisses the AI identification dialog. */
        data object DismissAiIdentificationDialog : Intent

        /** Sets the active AI identification data and query image. */
        data class SetAiIdentification(
            val data: AiIdentificationData?,
            val queryImageBase64: String?,
        ) : Intent

        /** Saves or updates a note on the active reference item. */
        data class SaveNote(val note: org.edranor.omnix.feature.notes.domain.ItemNoteModel) : Intent

        /** Deletes a note by its identifier. */
        data class DeleteNote(val noteId: String) : Intent
    }

    sealed interface Action {
        data class CustomToolsLoaded(val tools: List<CustomTool>) : Action

        data class DataSourcesLoaded(val dataSources: List<DataSourceModel>) : Action

        data class TagsLoaded(val tags: List<String>) : Action

        data class PublishersLoaded(val publishers: List<PublisherModel>) : Action

        data class CountriesLoaded(val countries: List<CountryModel>) : Action

        data class NavigationStateUpdated(val navigationState: NavigationState) : Action

        data class ItemLoaded(
            val item: ReferenceItemModel?,
            val navigationState: NavigationState,
            val validationRules: List<FieldDefinition>? = null,
            val autocompleteValues: Map<String, List<String>>? = null,
            val inventorySchema: List<FieldDefinition>? = null,
        ) : Action

        data class MajorVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class MinorVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class OverprintVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class ImageBlobLoaded(val blob: ByteArray?) : Action

        data class ItemImagesLoaded(val images: List<ReferenceItemImageModel>) : Action

        /** Dispatched when inventory copy images are loaded. */
        data class OwnedCopyImagesLoaded(val images: List<org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel>) : Action

        data class InventorySummaryLoaded(val summary: List<InventorySummaryModel>) : Action

        /** Dispatched when catalog price history entries are loaded. */
        data class PriceHistoryLoaded(val priceHistory: List<ReferenceItemPriceModel>) : Action

        /** Dispatched when condition grades are loaded. */
        data class ConditionsLoaded(val conditions: List<ConditionModel>) : Action

        /** Dispatched when currency exchange rates are loaded. */
        data class CurrenciesLoaded(val currencies: List<CurrencyModel>) : Action

        /**
         * Dispatched when tool execution starts.
         * @property toolName Name of the tool.
         */
        data class ToolExecutionStarted(val toolName: String) : Action

        /**
         * Dispatched when tool execution finishes.
         */
        data object ToolExecutionFinished : Action

        /**
         * Dispatched to set or clear active AI identification results.
         */
        data class SetAiIdentification(
            val data: AiIdentificationData?,
            val queryImageBase64: String?,
        ) : Action

        /** Dispatched when reference item notes are loaded. */
        data class NotesLoaded(val notes: List<org.edranor.omnix.feature.notes.domain.ItemNoteModel>) : Action

        /** Dispatched when catalog sections are loaded. */
        data class SectionsLoaded(val sections: List<CatalogSectionModel>) : Action
    }

    private val _state = MutableStateFlow(ItemDetailsViewState())
    val state: StateFlow<ItemDetailsViewState> = _state.asStateFlow()

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    private var activeItemId: String? = null
    private var activeItemJob: Job? = null

    /**
     * Dispatches user intents for viewing, modifying, navigating, or executing tools on item details.
     *
     * @param intent The [Intent] to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.LoadItem -> loadItem(intent.id)
            is Intent.ExecuteTool -> executeTool(intent.tool)
            is Intent.InitNavigation ->
                initNavigation(
                    query = intent.query,
                    sortQuery = intent.sortQuery,
                    categoryId = intent.categoryId,
                    currentItemId = intent.currentItemId,
                    initialItemIds = intent.initialItemIds,
                    totalCount = intent.totalCount,
                )
            is Intent.NavigateToNext -> navigateToNext()
            is Intent.NavigateToPrevious -> navigateToPrevious()
            is Intent.UpdateItemDetails -> updateItemDetails(intent)
            is Intent.ToggleTag -> toggleTag(intent.tag, intent.assign)
            is Intent.AddImage -> addImage(intent.imageData, intent.isAltImage)
            is Intent.ToggleAltImage -> toggleAltImage(intent.imageId, intent.isAltImage)
            is Intent.DeleteImage -> deleteImage(intent.imageId)
            is Intent.SetPrimaryImage -> setPrimaryImage(intent.imageId)
            is Intent.UpdateImageCaption -> updateImageCaption(intent.imageId, intent.caption)
            is Intent.ReorderImages -> reorderImages(intent.imageIds)
            is Intent.UpdateCategorySchema -> updateCategorySchema(intent.newSchema)
            is Intent.SaveCatalogPrice -> saveCatalogPrice(intent.price, intent.newCatalogNumber)
            is Intent.DeleteCatalogPrice -> deleteCatalogPrice(intent.priceId)
            is Intent.DismissAiIdentificationDialog -> dispatch(Action.SetAiIdentification(null, null))
            is Intent.SetAiIdentification -> dispatch(Action.SetAiIdentification(intent.data, intent.queryImageBase64))
            is Intent.SaveNote -> saveNote(intent.note)
            is Intent.DeleteNote -> deleteNote(intent.noteId)
            is Intent.RemoveTheme -> removeThemeFromItem(intent.themeId)
            is Intent.RemoveSet -> removeSetFromItem(intent.setId)
            is Intent.AddTheme -> addThemeToItem(intent.name, intent.parentThemeId)
        }
    }

    private fun dispatch(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun reduce(
        state: ItemDetailsViewState,
        action: Action,
    ): ItemDetailsViewState {
        return when (action) {
            is Action.CustomToolsLoaded -> state.copy(customTools = action.tools)
            is Action.DataSourcesLoaded -> state.copy(dataSources = action.dataSources)
            is Action.TagsLoaded -> state.copy(allTags = action.tags)
            is Action.PublishersLoaded -> state.copy(publishers = action.publishers)
            is Action.CountriesLoaded -> state.copy(countries = action.countries)
            is Action.NavigationStateUpdated -> {
                val currentId = _state.value.item?.id ?: activeItemId
                val updatedNavState =
                    if (action.navigationState.currentIndex == -1 && currentId != null) {
                        navigationUseCase.updateCurrentIndex(action.navigationState, currentId)
                    } else {
                        action.navigationState
                    }
                state.copy(navigationState = updatedNavState)
            }
            is Action.ItemLoaded -> {
                val currentNav = state.navigationState
                val newNav =
                    if (currentNav.total > 1 && action.navigationState.total <= 1) {
                        navigationUseCase.updateCurrentIndex(currentNav, action.item?.id)
                    } else if (action.navigationState.total > 0) {
                        action.navigationState
                    } else if (action.item?.id != null && currentNav.itemIds.isNotEmpty()) {
                        navigationUseCase.updateCurrentIndex(currentNav, action.item.id)
                    } else {
                        currentNav
                    }
                state.copy(
                    item = action.item,
                    navigationState = newNav,
                    validationRules = action.validationRules ?: state.validationRules,
                    inventorySchema = action.inventorySchema ?: state.inventorySchema,
                    autocompleteValues = action.autocompleteValues ?: state.autocompleteValues,
                )
            }
            is Action.MajorVariantsLoaded -> state.copy(majorVariants = action.variants)
            is Action.MinorVariantsLoaded -> state.copy(minorVariants = action.variants)
            is Action.OverprintVariantsLoaded -> state.copy(overprintVariants = action.variants)
            is Action.ImageBlobLoaded -> state.copy(imageBlob = action.blob)
            is Action.ItemImagesLoaded -> state.copy(itemImages = action.images)
            is Action.OwnedCopyImagesLoaded -> state.copy(ownedCopyImages = action.images)
            is Action.InventorySummaryLoaded -> state.copy(inventorySummary = action.summary)
            is Action.PriceHistoryLoaded -> state.copy(priceHistory = action.priceHistory)
            is Action.ConditionsLoaded -> state.copy(conditions = action.conditions)
            is Action.CurrenciesLoaded -> state.copy(currencies = action.currencies)
            is Action.NotesLoaded -> state.copy(notes = action.notes)
            is Action.SectionsLoaded -> state.copy(availableSections = action.sections)
            is Action.ToolExecutionStarted -> state.copy(runningToolName = action.toolName)
            is Action.ToolExecutionFinished -> state.copy(runningToolName = null)
            is Action.SetAiIdentification ->
                state.copy(
                    activeAiIdentification = action.data,
                    aiQueryImageBase64 = action.queryImageBase64,
                    showAiIdentificationDialog = action.data != null,
                )
        }
    }

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                dispatch(Action.CustomToolsLoaded(tools))
            }
        }
        viewModelScope.launch {
            dataSourcesRepository.getAllDataSources().collect { dataSources ->
                dispatch(Action.DataSourcesLoaded(dataSources))
            }
        }
        viewModelScope.launch {
            tagRepository?.getAllTags()?.collect { tags ->
                dispatch(Action.TagsLoaded(tags))
            }
        }
        viewModelScope.launch {
            val pubs = referenceItemsRepository.getAllPublishers()
            dispatch(Action.PublishersLoaded(pubs))
        }
        viewModelScope.launch {
            val countries = referenceItemsRepository.getAllCountries()
            dispatch(Action.CountriesLoaded(countries))
        }
        viewModelScope.launch {
            conditionsRepository?.getAllConditions()?.collect { conditions ->
                dispatch(Action.ConditionsLoaded(conditions))
            }
        }
        viewModelScope.launch {
            currenciesRepository?.getAllCurrencies()?.collect { currencies ->
                dispatch(Action.CurrenciesLoaded(currencies))
            }
        }
        viewModelScope.launch {
            appEventBus.aiIdentificationEvents.collect { event ->
                dispatch(Action.SetAiIdentification(event.data, event.queryImageBase64))
            }
        }
    }

    /** Retrieves json keys present in items that are not in the category schema. */
    suspend fun getOrphanKeys(categoryId: String): List<String> = categorySchemaUseCases.getOrphanKeys(categoryId)

    private fun executeTool(tool: CustomTool) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            val useCase = executeToolUseCase ?: return@launch
            dispatch(Action.ToolExecutionStarted(tool.name))
            try {
                val result = useCase.execute(tool, currentItem)

                if (result.errorMessage != null) {
                    _uiEvents.emit("Error: ${result.errorMessage}")
                }
                if (result.displayMessage != null) {
                    _uiEvents.emit(result.displayMessage)
                }
                if (result.aiIdentification != null) {
                    dispatch(Action.SetAiIdentification(result.aiIdentification, result.aiQueryImageBase64))
                }
                if (result.updatedItem != null) {
                    loadItem(result.updatedItem.id)
                    appEventBus.notifyReferenceItemUpdated(result.updatedItem.id)
                }
            } finally {
                dispatch(Action.ToolExecutionFinished)
            }
        }
    }

    /** Searches reference items matching query and category filter. */
    suspend fun searchReferenceItems(
        query: String,
        categoryId: String?,
    ): List<ReferenceItemModel> {
        return searchUseCases.searchReferenceItems(query, categoryId)
    }

    private fun initNavigation(
        query: String,
        sortQuery: String,
        categoryId: String?,
        currentItemId: String? = null,
        initialItemIds: List<String> = emptyList(),
        totalCount: Int? = null,
    ) {
        viewModelScope.launch {
            val targetId = currentItemId ?: _state.value.item?.id ?: activeItemId
            val navState =
                navigationUseCase.computeNavigationState(
                    query = query,
                    sortQuery = sortQuery,
                    categoryId = categoryId,
                    currentItemId = targetId,
                    knownItemIds = initialItemIds,
                    knownTotal = totalCount,
                )
            dispatch(Action.NavigationStateUpdated(navState))
        }
    }

    private fun navigateToNext() {
        val nextId = navigationUseCase.getNextItemId(_state.value.navigationState)
        if (nextId != null) {
            loadItem(nextId)
        }
    }

    private fun navigateToPrevious() {
        val prevId = navigationUseCase.getPreviousItemId(_state.value.navigationState)
        if (prevId != null) {
            loadItem(prevId)
        }
    }

    private fun loadItem(id: String) {
        activeItemJob?.cancel()
        activeItemId = id
        _state.update { current ->
            if (current.item?.id != id) {
                current.copy(
                    item = null,
                    itemImages = emptyList(),
                    majorVariants = emptyList(),
                    minorVariants = emptyList(),
                    overprintVariants = emptyList(),
                    inventorySummary = emptyList(),
                    priceHistory = emptyList(),
                    notes = emptyList(),
                )
            } else {
                current
            }
        }
        activeItemJob =
            viewModelScope.launch {
                launch {
                    var variantsJob: Job? = null
                    var sectionsJob: Job? = null
                    referenceItemsRepository.getReferenceItemById(id).collect { item ->
                        val navState = _state.value.navigationState
                        val newNavState = navigationUseCase.updateCurrentIndex(navState, item?.id)

                        val enrichment = autocompleteUseCase.enrichItem(item)
                        val invSchema = categorySchemaUseCases.getInventorySchema(item?.categoryId?.value)
                        if (activeItemId == id) {
                            if (item != null) {
                                activeItemTracker?.setActiveItem(
                                    ActiveItemInfo(
                                        id = item.id,
                                        title = item.displayTitle,
                                        catalogCode = item.catalogCode,
                                        categoryId = item.categoryId?.value,
                                    ),
                                )
                            } else {
                                activeItemTracker?.clearActiveItem()
                            }
                            dispatch(
                                Action.ItemLoaded(
                                    item = item,
                                    navigationState = newNavState,
                                    validationRules = enrichment.validationRules,
                                    autocompleteValues = enrichment.autocompleteValues,
                                    inventorySchema = invSchema,
                                ),
                            )
                            dispatch(Action.CountriesLoaded(enrichment.countries))
                            dispatch(Action.PublishersLoaded(enrichment.publishers))

                            variantsJob?.cancel()
                            variantsJob =
                                launch {
                                    loadVariants(item)
                                }

                            sectionsJob?.cancel()
                            sectionsJob =
                                launch {
                                    loadSections(item)
                                }
                        }
                    }
                }
                launch {
                    imageRepository?.getImagesForReferenceItem(id)?.collect { images ->
                        if (activeItemId == id) {
                            dispatch(Action.ItemImagesLoaded(images))
                        }
                    }
                }
                if (inventoryRepository != null) {
                    launch {
                        inventoryRepository.getInventoryImagesForReferenceItem(id).collect { ownedImages ->
                            if (activeItemId == id) {
                                dispatch(Action.OwnedCopyImagesLoaded(ownedImages))
                            }
                        }
                    }
                }
                launch {
                    referenceItemsRepository.getInventorySummaryForReferenceItem(id).collect { summary ->
                        if (activeItemId == id) {
                            dispatch(Action.InventorySummaryLoaded(summary))
                        }
                    }
                }
                if (priceRepository != null) {
                    launch {
                        priceRepository.getPriceHistoryForReferenceItem(id).collect { prices ->
                            if (activeItemId == id) {
                                dispatch(Action.PriceHistoryLoaded(prices))
                            }
                        }
                    }
                }
                if (setRepository != null) {
                    launch {
                        setRepository.getSetsForReferenceItem(id).collect { sets ->
                            if (activeItemId == id) {
                                val allocated = mutableMapOf<String, Double>()
                                for (s in sets) {
                                    val price = s.latestValuationPrice ?: 0.0
                                    if (price > 0.0) {
                                        val items = setRepository.getSetItems(s.id).firstOrNull() ?: emptyList()
                                        val dist =
                                            org.edranor.omnix.feature.catalog.domain.SetValuationEngine.distributeValuation(
                                                price,
                                                items,
                                                s.latestDistributionMode ?: "AUTO",
                                            )
                                        dist[id]?.let { allocated[s.id] = it }
                                    }
                                }
                                _state.update { it.copy(parentSets = sets, parentSetAllocatedValues = allocated) }
                            }
                        }
                    }
                }
                if (itemNotesRepository != null) {
                    launch {
                        itemNotesRepository.getNotesForReferenceItem(id).collect { notes ->
                            if (activeItemId == id) {
                                dispatch(Action.NotesLoaded(notes))
                            }
                        }
                    }
                }
                if (themeRepository != null) {
                    launch {
                        themeRepository.getThemesForReferenceItemFlow(id).collect { themes ->
                            if (activeItemId == id) {
                                _state.update { it.copy(themes = themes) }
                            }
                        }
                    }
                    launch {
                        themeRepository.getAllThemesFlow().collect { allThemes ->
                            _state.update { it.copy(allThemes = allThemes) }
                        }
                    }
                }
            }
    }

    /** Removes the reference item from a collectible set. */
    fun removeSetFromItem(setId: String) {
        val currentId = activeItemId ?: _state.value.item?.id ?: return
        viewModelScope.launch {
            setRepository?.removeItemFromSet(setId, currentId)
            appEventBus.notifyReferenceItemUpdated(currentId)
        }
    }

    /** Removes the reference item from a theme. */
    fun removeThemeFromItem(themeId: String) {
        val currentId = activeItemId ?: _state.value.item?.id ?: return
        viewModelScope.launch {
            themeRepository?.removeItemFromTheme(themeId, currentId)
            appEventBus.notifyReferenceItemUpdated(currentId)
        }
    }

    /** Adds the reference item to an existing or new theme. */
    fun addThemeToItem(
        themeName: String,
        parentThemeId: String? = null,
    ) {
        val currentId = activeItemId ?: _state.value.item?.id ?: return
        val name = themeName.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            val all = themeRepository?.getAllThemes() ?: emptyList()
            val existing = all.find { it.name.equals(name, ignoreCase = true) }
            val themeId =
                if (existing != null) {
                    existing.id
                } else {
                    val newId = org.edranor.omnix.core.utils.generateUuidString()
                    themeRepository?.insertTheme(
                        org.edranor.omnix.feature.catalog.domain.ThemeModel(
                            id = newId,
                            name = name,
                            parentThemeId = parentThemeId,
                        ),
                    )
                    newId
                }
            themeRepository?.addItemsToTheme(themeId, listOf(currentId))
            appEventBus.notifyReferenceItemUpdated(currentId)
        }
    }

    private fun CoroutineScope.loadVariants(item: ReferenceItemModel?) {
        variantsUseCase?.getMajorVariants(item)?.let { flow ->
            launch {
                flow.collect { variants ->
                    dispatch(Action.MajorVariantsLoaded(variants))
                }
            }
        }

        variantsUseCase?.getMinorVariants(item)?.let { flow ->
            launch {
                flow.collect { variants ->
                    dispatch(Action.MinorVariantsLoaded(variants))
                }
            }
        }

        variantsUseCase?.getOverprintVariants(item)?.let { flow ->
            launch {
                flow.collect { variants ->
                    dispatch(Action.OverprintVariantsLoaded(variants))
                }
            }
        }
    }

    private fun CoroutineScope.loadSections(item: ReferenceItemModel?) {
        val repo = catalogSectionRepository ?: return
        if (item == null) {
            dispatch(Action.SectionsLoaded(emptyList()))
            return
        }
        val countryId = item.countryId?.value?.takeIf { !item.isCountryUnknown }
        val categoryId = item.categoryId?.value
        launch {
            if (countryId != null && categoryId != null) {
                repo.getSectionsByCountryAndCategory(countryId, categoryId).collect { sections ->
                    dispatch(Action.SectionsLoaded(sections))
                }
            } else if (categoryId != null) {
                repo.getSectionsByCategory(categoryId).collect { sections ->
                    dispatch(Action.SectionsLoaded(sections))
                }
            } else {
                dispatch(Action.SectionsLoaded(emptyList()))
            }
        }
    }

    /** Loads raw image binary blob data by its hash or identifier. */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return imageRepository?.getImageBlob(id)
    }

    private fun updateItemDetails(intent: Intent.UpdateItemDetails) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            intent.primaryImageId?.let { primaryId ->
                imageManagementUseCases?.setPrimaryImage(currentItem.id, primaryId)
            }
            val updated =
                updateItemDetailsUseCase.updateItemDetails(
                    currentItem = currentItem,
                    validationRules = _state.value.validationRules,
                    title = intent.title,
                    issueDate = intent.issueDate,
                    faceValue = intent.faceValue,
                    faceValueInscription = intent.faceValueInscription,
                    additionalText = intent.additionalText,
                    denominationText = intent.denominationText,
                    updatedDetailsMap = intent.updatedDetailsMap,
                    majorVariantRootSourceId = intent.majorVariantRootSourceId,
                    majorVariantRootSourceRef = intent.majorVariantRootSourceRef,
                    minorVariantRootSourceId = intent.minorVariantRootSourceId,
                    minorVariantRootSourceRef = intent.minorVariantRootSourceRef,
                    overprintRootSourceId = intent.overprintRootSourceId,
                    overprintRootSourceRef = intent.overprintRootSourceRef,
                    updatedCatalogs = intent.updatedCatalogs,
                    sectionId = intent.sectionId,
                )
            val targetId = updated?.id ?: currentItem.id
            if (updated != null || intent.primaryImageId != null) {
                loadItem(targetId)
                appEventBus.notifyReferenceItemUpdated(targetId)
            }
        }
    }

    private fun toggleTag(
        tag: String,
        assign: Boolean,
    ) {
        val currentItem = _state.value.item ?: return
        val fieldName = _state.value.tagsFieldName
        viewModelScope.launch {
            val updated =
                updateItemDetailsUseCase.toggleTag(
                    currentItem,
                    _state.value.validationRules,
                    fieldName,
                    tag,
                    assign,
                )
            if (updated != null) {
                loadItem(updated.id)
                appEventBus.notifyReferenceItemUpdated(updated.id)
            }
        }
    }

    private fun addImage(
        imageData: ByteArray,
        isAltImage: Boolean = false,
    ) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            try {
                imageManagementUseCases?.addImage(currentItem.id, imageData, isAltImage)
                loadItem(currentItem.id)
                appEventBus.notifyReferenceItemUpdated(currentItem.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Error adding image to DB: ${e.message}")
            }
        }
    }

    private fun toggleAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) {
        viewModelScope.launch {
            try {
                imageManagementUseCases?.toggleAltImage(imageId, isAltImage)
                val itemId = _state.value.item?.id ?: ""
                if (itemId.isNotEmpty()) {
                    appEventBus.notifyReferenceItemUpdated(itemId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to update watermark: ${e.message}")
            }
        }
    }

    private fun deleteImage(imageId: String) {
        viewModelScope.launch {
            imageManagementUseCases?.deleteImage(imageId)
            _state.value.item?.id?.let {
                loadItem(it)
                appEventBus.notifyReferenceItemUpdated(it)
            }
        }
    }

    private fun setPrimaryImage(imageId: String) {
        viewModelScope.launch {
            val currentItem = _state.value.item ?: return@launch
            imageManagementUseCases?.setPrimaryImage(currentItem.id, imageId)
            appEventBus.notifyReferenceItemUpdated(currentItem.id)
        }
    }

    private fun updateImageCaption(
        imageId: String,
        caption: String?,
    ) {
        viewModelScope.launch {
            try {
                imageManagementUseCases?.updateImageCaption(imageId, caption)
                val itemId = _state.value.item?.id ?: ""
                if (itemId.isNotEmpty()) {
                    appEventBus.notifyReferenceItemUpdated(itemId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to update image caption: ${e.message}")
            }
        }
    }

    private fun reorderImages(imageIds: List<String>) {
        viewModelScope.launch {
            val currentItem = _state.value.item ?: return@launch
            imageManagementUseCases?.reorderImages(currentItem.id, imageIds)
            loadItem(currentItem.id)
            appEventBus.notifyReferenceItemUpdated(currentItem.id)
        }
    }

    private fun updateCategorySchema(newSchema: List<FieldDefinition>) {
        val currentItem = _state.value.item ?: return
        val categoryId = currentItem.categoryId?.value ?: return
        categorySchemaUseCases.updateCategorySchema(categoryId, newSchema)
        loadItem(currentItem.id)
    }

    /**
     * Retrieves the category inventory field schema for dynamic attribute rendering.
     */
    fun getInventorySchema(): List<FieldDefinition> =
        _state.value.inventorySchema.ifEmpty {
            categorySchemaUseCases.getInventorySchema(_state.value.item?.categoryId?.value)
        }

    private fun saveCatalogPrice(
        price: ReferenceItemPriceModel,
        newCatalogNumber: String? = null,
    ) {
        viewModelScope.launch {
            try {
                priceRepository?.saveReferenceItemPrice(price)
                val publisherId = price.publisherId
                if (!newCatalogNumber.isNullOrBlank() && publisherId != null) {
                    referenceItemsRepository.insertPublisherCode(
                        itemId = price.referenceItemId,
                        catalogId = publisherId,
                        code = newCatalogNumber.trim(),
                    )
                    loadItem(price.referenceItemId)
                }
                appEventBus.notifyReferenceItemUpdated(price.referenceItemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to save catalog price: ${e.message}")
            }
        }
    }

    private fun deleteCatalogPrice(priceId: String) {
        viewModelScope.launch {
            try {
                priceRepository?.deleteReferenceItemPrice(priceId)
                val itemId = _state.value.item?.id
                if (itemId != null) {
                    appEventBus.notifyReferenceItemUpdated(itemId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to delete catalog price: ${e.message}")
            }
        }
    }

    private fun saveNote(note: org.edranor.omnix.feature.notes.domain.ItemNoteModel) {
        viewModelScope.launch {
            try {
                itemNotesRepository?.saveReferenceItemNote(note)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to save note: ${e.message}")
            }
        }
    }

    private fun deleteNote(noteId: String) {
        viewModelScope.launch {
            try {
                itemNotesRepository?.deleteReferenceItemNote(noteId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvents.emit("Failed to delete note: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (activeItemTracker?.activeItem?.value?.id == activeItemId) {
            activeItemTracker?.clearActiveItem()
        }
    }
}
