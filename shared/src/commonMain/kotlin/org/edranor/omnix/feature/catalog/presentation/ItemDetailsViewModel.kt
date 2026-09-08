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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ToolExecutor
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository

data class NavigationState(
    val currentIndex: Int = -1,
    val total: Int = 0,
    val itemIds: List<String> = emptyList(),
)

class ItemDetailsViewModel(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository? = null,
    private val dataSourcesRepository: org.edranor.omnix.feature.referencedata.data.DataSourcesRepository? = null,
    private val customToolsManager: CustomToolsManager? = null,
    private val toolExecutor: ToolExecutor? = null,
    private val databaseSettingsRepository: org.edranor.omnix.data.repository.DatabaseSettingsRepository? = null,
    private val imageManagementUseCases: org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases? = null,
    private val searchUseCases: org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases? = null,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager,
) : ViewModel() {
    sealed interface Intent {
        data class LoadItem(val id: String) : Intent

        data class ExecuteTool(val tool: CustomTool) : Intent

        data class InitNavigation(val query: String, val sortQuery: String, val categoryId: String?) : Intent

        data object NavigateToNext : Intent

        data object NavigateToPrevious : Intent

        data class UpdateItemDetails(
            val title: String,
            val issueDate: String?,
            val faceValue: String?,
            val denominationText: String? = null,
            val updatedDetailsMap: Map<String, String>,
            val majorVariantRootSourceId: String? = null,
            val majorVariantRootSourceRef: String? = null,
            val minorVariantRootSourceId: String? = null,
            val minorVariantRootSourceRef: String? = null,
            val overprintRootSourceId: String? = null,
            val overprintRootSourceRef: String? = null,
            val updatedCatalogs: List<org.edranor.omnix.feature.catalog.domain.CatalogReference>? = null,
        ) : Intent

        data class ToggleTag(val tag: String, val assign: Boolean) : Intent

        data class AddImage(val imageData: ByteArray, val isAltImage: Boolean = false) : Intent

        data class ToggleAltImage(val imageId: String, val isAltImage: Boolean) : Intent

        data class DeleteImage(val imageId: String) : Intent

        data class SetPrimaryImage(val imageId: String) : Intent

        data class ReorderImages(val imageIds: List<String>) : Intent

        data class UpdateCategorySchema(val newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) : Intent
    }

    sealed interface Action {
        data class CustomToolsLoaded(val tools: List<CustomTool>) : Action

        data class DataSourcesLoaded(val dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>) : Action

        data class TagsLoaded(val tags: List<String>) : Action

        data class PublishersLoaded(val publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel>) : Action

        data class NavigationStateUpdated(val navigationState: NavigationState) : Action

        data class ItemLoaded(
            val item: ReferenceItemModel?,
            val navigationState: NavigationState,
            val validationRules: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>? = null,
            val autocompleteValues: Map<String, List<String>>? = null,
        ) : Action

        data class MajorVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class MinorVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class OverprintVariantsLoaded(val variants: List<ReferenceItemModel>) : Action

        data class ImageBlobLoaded(val blob: ByteArray?) : Action

        data class ItemImagesLoaded(val images: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel>) : Action

        data class InventorySummaryLoaded(val summary: List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel>) : Action
    }

    private val _state = MutableStateFlow(ItemDetailsViewState())
    val state: StateFlow<ItemDetailsViewState> = _state.asStateFlow()

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.LoadItem -> loadItem(intent.id)
            is Intent.ExecuteTool -> executeTool(intent.tool)
            is Intent.InitNavigation -> initNavigation(intent.query, intent.sortQuery, intent.categoryId)
            is Intent.NavigateToNext -> navigateToNext()
            is Intent.NavigateToPrevious -> navigateToPrevious()
            is Intent.UpdateItemDetails ->
                updateItemDetails(
                    intent.title, intent.issueDate, intent.faceValue, intent.denominationText, intent.updatedDetailsMap,
                    intent.majorVariantRootSourceId, intent.majorVariantRootSourceRef, intent.minorVariantRootSourceId,
                    intent.minorVariantRootSourceRef, intent.overprintRootSourceId, intent.overprintRootSourceRef, intent.updatedCatalogs,
                )
            is Intent.ToggleTag -> toggleTag(intent.tag, intent.assign)
            is Intent.AddImage -> addImage(intent.imageData, intent.isAltImage)
            is Intent.ToggleAltImage -> toggleAltImage(intent.imageId, intent.isAltImage)
            is Intent.DeleteImage -> deleteImage(intent.imageId)
            is Intent.SetPrimaryImage -> setPrimaryImage(intent.imageId)
            is Intent.ReorderImages -> reorderImages(intent.imageIds)
            is Intent.UpdateCategorySchema -> updateCategorySchema(intent.newSchema)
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
            is Action.NavigationStateUpdated -> state.copy(navigationState = action.navigationState)
            is Action.ItemLoaded ->
                state.copy(
                    item = action.item,
                    navigationState = action.navigationState,
                    validationRules = action.validationRules ?: state.validationRules,
                    autocompleteValues = action.autocompleteValues ?: state.autocompleteValues,
                )
            is Action.MajorVariantsLoaded -> state.copy(majorVariants = action.variants)
            is Action.MinorVariantsLoaded -> state.copy(minorVariants = action.variants)
            is Action.OverprintVariantsLoaded -> state.copy(overprintVariants = action.variants)
            is Action.ImageBlobLoaded -> state.copy(imageBlob = action.blob)
            is Action.ItemImagesLoaded -> state.copy(itemImages = action.images)
            is Action.InventorySummaryLoaded -> state.copy(inventorySummary = action.summary)
        }
    }

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                dispatch(Action.CustomToolsLoaded(tools))
            }
        }
        viewModelScope.launch {
            dataSourcesRepository?.getAllDataSources()?.collect { dataSources ->
                dispatch(Action.DataSourcesLoaded(dataSources))
            }
        }
        viewModelScope.launch {
            referenceItemsRepository.getAllTags().collect { tags ->
                dispatch(Action.TagsLoaded(tags))
            }
        }
        viewModelScope.launch {
            val pubs = referenceItemsRepository.getAllPublishers()
            dispatch(Action.PublishersLoaded(pubs))
        }
    }

    suspend fun getOrphanKeys(categoryId: String): List<String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val allKeys = referenceItemsRepository.getDynamicKeysForCategory(categoryId)
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@withContext emptyList()
            val existingKeys =
                try {
                    if (category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                        coreSchemaManager?.parseSchema(category.schemaDefinition)?.map { it.name.lowercase() }?.toSet() ?: emptySet()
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

    private fun executeTool(tool: CustomTool) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            if (toolExecutor == null) return@launch
            val useCase = org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(toolExecutor, referenceItemsRepository)
            val result = useCase.execute(tool, currentItem)

            if (result.errorMessage != null) {
                _uiEvents.emit("Error: ${result.errorMessage}")
            }
            if (result.displayMessage != null) {
                _uiEvents.emit(result.displayMessage)
            }
            if (result.updatedItem != null) {
                loadItem(result.updatedItem.id)
            }
        }
    }

    suspend fun searchReferenceItems(
        query: String,
        categoryId: String?,
    ): List<ReferenceItemModel> {
        return searchUseCases?.searchReferenceItems(query, categoryId) ?: emptyList()
    }

    private fun initNavigation(
        query: String,
        sortQuery: String,
        categoryId: String?,
    ) {
        viewModelScope.launch {
            val items = referenceItemsRepository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, categoryId).firstOrNull() ?: emptyList()
            val ids = items.map { it.id }
            val currentItem = _state.value.item
            val idx = if (currentItem != null) ids.indexOf(currentItem.id) else -1
            dispatch(Action.NavigationStateUpdated(NavigationState(currentIndex = idx, total = ids.size, itemIds = ids)))
        }
    }

    private fun navigateToNext() {
        val state = _state.value.navigationState
        if (state.currentIndex in 0 until state.total - 1) {
            loadItem(state.itemIds[state.currentIndex + 1])
        }
    }

    private fun navigateToPrevious() {
        val state = _state.value.navigationState
        if (state.currentIndex > 0) {
            loadItem(state.itemIds[state.currentIndex - 1])
        }
    }

    @Suppress("LongMethod")
    private fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect { item ->
                val navState = _state.value.navigationState
                val newNavState =
                    if (item != null && navState.itemIds.isNotEmpty()) {
                        navState.copy(currentIndex = navState.itemIds.indexOf(item.id))
                    } else {
                        navState
                    }
                dispatch(Action.ItemLoaded(item = item, navigationState = newNavState))

                if (item?.categoryId != null) {
                    val category = categoriesRepository?.getCategoryById(item.categoryId.value)
                    val schemaStr = category?.schemaDefinition
                    if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                        try {
                            val rawRules = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()
                            val rules = coreSchemaManager.normalizeCategorySchema(rawRules)

                            val autocompleteMap = mutableMapOf<String, List<String>>()
                            rules.filter {
                                it.autocomplete || it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS || it.name.equals("denomination", ignoreCase = true)
                            }.forEach { rule ->
                                if (rule.name.equals("denomination", ignoreCase = true) && item.countryId != null) {
                                    val denoms = referenceItemsRepository.getDenominationsByCountryId(item.countryId.value)
                                    autocompleteMap[rule.name] = denoms
                                    return@forEach
                                }
                                val values = mutableSetOf<String>()
                                val rawValues = mutableListOf<String>()
                                rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(rule.name, item.categoryId.value))
                                rule.import_aliases?.forEach { alias ->
                                    rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(alias, item.categoryId.value))
                                }

                                if (rule.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS) {
                                    values.addAll(
                                        rawValues.flatMap { it.split(Regex("[,|]")) }.map { it.trim() }.filter { it.isNotEmpty() },
                                    )
                                } else {
                                    values.addAll(rawValues)
                                }

                                autocompleteMap[rule.name] = values.toList().sorted()
                            }
                            dispatch(
                                Action.ItemLoaded(
                                    item = _state.value.item,
                                    navigationState = _state.value.navigationState,
                                    validationRules = rules,
                                    autocompleteValues = autocompleteMap,
                                ),
                            )
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // ignore parse errors
                        }
                    }
                }

                val majorRef = item?.majorVariantRootSourceRef ?: item?.sourceRef
                if (majorRef != null) {
                    val srcId = item?.majorVariantRootSourceId?.value ?: item?.sourceId?.value ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getMajorVariants(srcId, majorRef, 50, 0).collect { variants ->
                            dispatch(Action.MajorVariantsLoaded(variants))
                        }
                    }
                }

                val minorRef = item?.minorVariantRootSourceRef ?: item?.sourceRef
                if (minorRef != null) {
                    val srcId = item?.minorVariantRootSourceId?.value ?: item?.sourceId?.value ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getMinorVariants(srcId, minorRef, 50, 0).collect { variants ->
                            dispatch(Action.MinorVariantsLoaded(variants))
                        }
                    }
                }

                val overprintRef = item?.overprintRootSourceRef ?: item?.sourceRef
                if (overprintRef != null) {
                    val srcId = item?.overprintRootSourceId?.value ?: item?.sourceId?.value ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getOverprintVariants(srcId, overprintRef, 50, 0).collect { variants ->
                            dispatch(Action.OverprintVariantsLoaded(variants))
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            val blob = referenceItemsRepository.getImageBlob(id)
            dispatch(Action.ImageBlobLoaded(blob))
        }
        viewModelScope.launch {
            referenceItemsRepository.getImagesForReferenceItem(id).collect { images ->
                dispatch(Action.ItemImagesLoaded(images))
            }
        }
        viewModelScope.launch {
            referenceItemsRepository.getInventorySummaryForReferenceItem(id).collect { summary ->
                dispatch(Action.InventorySummaryLoaded(summary))
            }
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository.getImageBlob(id)
    }

    private fun updateItemDetails(
        title: String,
        issueDate: String?,
        faceValue: String?,
        denominationText: String? = null,
        updatedDetailsMap: Map<String, String>,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        updatedCatalogs: List<org.edranor.omnix.feature.catalog.domain.CatalogReference>? = null,
    ) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            val useCase = org.edranor.omnix.feature.catalog.domain.usecase.UpdateItemDetailsUseCase(referenceItemsRepository)
            val updated =
                useCase.updateItemDetails(
                    currentItem,
                    _state.value.validationRules,
                    title,
                    issueDate,
                    faceValue,
                    denominationText,
                    updatedDetailsMap,
                    majorVariantRootSourceId,
                    majorVariantRootSourceRef,
                    minorVariantRootSourceId,
                    minorVariantRootSourceRef,
                    overprintRootSourceId,
                    overprintRootSourceRef,
                    updatedCatalogs,
                )
            if (updated != null) {
                loadItem(updated.id)
                org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(updated.id)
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
            val useCase = org.edranor.omnix.feature.catalog.domain.usecase.UpdateItemDetailsUseCase(referenceItemsRepository)
            val updated =
                useCase.toggleTag(
                    currentItem,
                    _state.value.validationRules,
                    fieldName,
                    tag,
                    assign,
                )
            if (updated != null) {
                loadItem(updated.id)
                org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(updated.id)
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
                org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(currentItem.id)
            } catch (e: kotlinx.coroutines.CancellationException) {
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
                val images = referenceItemsRepository.getImagesForReferenceItem(itemId).firstOrNull() ?: emptyList()
                dispatch(Action.ItemImagesLoaded(images))
                if (itemId.isNotEmpty()) {
                    org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(itemId)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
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
                org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(it)
            }
        }
    }

    private fun setPrimaryImage(imageId: String) {
        viewModelScope.launch {
            val currentItem = _state.value.item ?: return@launch
            imageManagementUseCases?.setPrimaryImage(currentItem.id, imageId)
            loadItem(currentItem.id)
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(currentItem.id)
        }
    }

    private fun reorderImages(imageIds: List<String>) {
        viewModelScope.launch {
            val currentItem = _state.value.item ?: return@launch
            imageManagementUseCases?.reorderImages(currentItem.id, imageIds)
            loadItem(currentItem.id)
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated(currentItem.id)
        }
    }

    private fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
        val currentItem = _state.value.item ?: return
        val categoryId = currentItem.categoryId ?: return
        val category = categoriesRepository?.getCategoryById(categoryId.value) ?: return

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

        loadItem(currentItem.id)
    }

    private fun saveCategorySchemaAsBlueprint(
        newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        val currentItem = _state.value.item ?: return
        val categoryId = currentItem.categoryId ?: return
        val category = categoriesRepository?.getCategoryById(categoryId.value) ?: return

        val newSchemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                newSchema,
            )

        onSuccess()
    }
}
