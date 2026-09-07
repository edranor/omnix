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
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager,
) : ViewModel() {

    private val _state = MutableStateFlow(ItemDetailsViewState())
    val state: StateFlow<ItemDetailsViewState> = _state.asStateFlow()

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                _state.update { it.copy(customTools = tools) }
            }
        }
        viewModelScope.launch {
            dataSourcesRepository?.getAllDataSources()?.collect { dataSources ->
                _state.update { it.copy(dataSources = dataSources) }
            }
        }
        viewModelScope.launch {
            referenceItemsRepository.getAllTags().collect { tags ->
                _state.update { it.copy(allTags = tags) }
            }
        }
        viewModelScope.launch {
            val pubs = referenceItemsRepository.getAllPublishers()
            _state.update { it.copy(publishers = pubs) }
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
                } catch (e: Exception) {
                    emptySet()
                }
            allKeys.filter { it.lowercase() !in existingKeys }.sorted()
        }

    fun loadCustomTools() {
        // Handled by init block collection
    }

    fun executeTool(tool: CustomTool) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            val response = toolExecutor?.execute(tool, currentItem)
            if (response != null) {
                if (response.errorMessage != null) {
                    _uiEvents.emit("Error: ${response.errorMessage}")
                }
                if (response.action == "UPDATE_ITEM" && response.updates != null) {
                    val existingMap =
                        currentItem.details
                            .filterKeys { it != "_user_added_keys" }
                            .toMutableMap()
                    var newTitle = currentItem.title
                    var newIssueDate = currentItem.issueDate
                    var newFaceValue = currentItem.faceValue
                    var newDenominationText = currentItem.denominationName
                    var newImageBase64: String? = null
                    var newImageIsAltImage = false

                    response.updates.forEach { (k, v) ->
                        when (k) {
                            "title" -> newTitle = v
                            "issue_date" -> newIssueDate = v
                            "face_value" -> newFaceValue = v
                            "denomination_name" -> newDenominationText = v
                            "new_image_base64" -> newImageBase64 = v
                            "new_image_is_alt_image" -> {
                                val isStamp =
                                    currentItem.categoryId?.value?.contains("stamp", ignoreCase = true) == true ||
                                        currentItem.categoryCode?.contains("stamp", ignoreCase = true) == true ||
                                        currentItem.categoryName?.contains("stamp", ignoreCase = true) == true
                                if (isStamp) newImageIsAltImage = (v == "1")
                            }
                            else -> existingMap[k] = v
                        }
                    }

                    updateItemDetails(
                        title = newTitle,
                        issueDate = newIssueDate,
                        faceValue = newFaceValue,
                        denominationText = newDenominationText,
                        updatedDetailsMap = existingMap,
                        majorVariantRootSourceId = currentItem.majorVariantRootSourceId?.value,
                        majorVariantRootSourceRef = currentItem.majorVariantRootSourceRef,
                        minorVariantRootSourceId = currentItem.minorVariantRootSourceId?.value,
                        minorVariantRootSourceRef = currentItem.minorVariantRootSourceRef,
                        overprintRootSourceId = currentItem.overprintRootSourceId?.value,
                        overprintRootSourceRef = currentItem.overprintRootSourceRef,
                        updatedCatalogs = currentItem.allCatalogs,
                    )

                    newImageBase64?.let { base64String ->
                        try {
                            @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
                            val imageBytes = kotlin.io.encoding.Base64.decode(base64String)
                            addImage(imageBytes, newImageIsAltImage)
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

    suspend fun searchReferenceItems(
        query: String,
        categoryId: String?,
    ): List<ReferenceItemModel> {
        if (query.isBlank()) return emptyList()
        return try {
            val ast = org.edranor.omnix.domain.query.QueryParser(query).parse()
            if (ast != null) {
                referenceItemsRepository.searchByAstPaged(ast, 50, 0, categoryId, emptyList())
            } else {
                referenceItemsRepository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
            }
        } catch (e: Exception) {
            referenceItemsRepository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
        }
    }

    fun initNavigation(
        query: String,
        sortQuery: String,
        categoryId: String?,
    ) {
        viewModelScope.launch {
            val ids = referenceItemsRepository.getMatchingItemIds(query, sortQuery, categoryId)
            val currentItem = _state.value.item
            val idx = if (currentItem != null) ids.indexOf(currentItem.id) else -1
            _state.update { it.copy(navigationState = NavigationState(currentIndex = idx, total = ids.size, itemIds = ids)) }
        }
    }

    fun navigateToNext() {
        val state = _state.value.navigationState
        if (state.currentIndex in 0 until state.total - 1) {
            loadItem(state.itemIds[state.currentIndex + 1])
        }
    }

    fun navigateToPrevious() {
        val state = _state.value.navigationState
        if (state.currentIndex > 0) {
            loadItem(state.itemIds[state.currentIndex - 1])
        }
    }

    fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect { item ->
                _state.update {
                    val navState = it.navigationState
                    val newNavState = if (item != null && navState.itemIds.isNotEmpty()) {
                        navState.copy(currentIndex = navState.itemIds.indexOf(item.id))
                    } else navState
                    it.copy(item = item, navigationState = newNavState)
                }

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
                            _state.update { it.copy(validationRules = rules, autocompleteValues = autocompleteMap) }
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
                            _state.update { it.copy(majorVariants = variants) }
                        }
                    }
                }

                val minorRef = item?.minorVariantRootSourceRef ?: item?.sourceRef
                if (minorRef != null) {
                    val srcId = item?.minorVariantRootSourceId?.value ?: item?.sourceId?.value ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getMinorVariants(srcId, minorRef, 50, 0).collect { variants ->
                            _state.update { it.copy(minorVariants = variants) }
                        }
                    }
                }

                val overprintRef = item?.overprintRootSourceRef ?: item?.sourceRef
                if (overprintRef != null) {
                    val srcId = item?.overprintRootSourceId?.value ?: item?.sourceId?.value ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getOverprintVariants(srcId, overprintRef, 50, 0).collect { variants ->
                            _state.update { it.copy(overprintVariants = variants) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            val blob = referenceItemsRepository.getImageBlob(id)
            _state.update { it.copy(imageBlob = blob) }
        }
        viewModelScope.launch {
            referenceItemsRepository.getImagesForReferenceItem(id).collect { images ->
                _state.update { it.copy(itemImages = images) }
            }
        }
        viewModelScope.launch {
            referenceItemsRepository.getInventorySummaryForReferenceItem(id).collect { summary ->
                _state.update { it.copy(inventorySummary = summary) }
            }
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository.getImageBlob(id)
    }

    fun updateItemDetails(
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

        val updatedDetails = currentItem.details.toMutableMap().apply {
            val existingUserAddedKeys =
                currentItem.details["_user_added_keys"]?.let {
                    it.split(",").filter { key -> key.isNotBlank() }.toSet()
                } ?: emptySet()

            val newlyAddedKeys = updatedDetailsMap.keys.filter { !currentItem.details.containsKey(it) }
            val allUserAddedKeys = existingUserAddedKeys + newlyAddedKeys
            val finalUserAddedKeys = allUserAddedKeys.filter { updatedDetailsMap.containsKey(it) }

            val reverseAliasMap =
                _state.value.validationRules.flatMap { rule ->
                    (rule.import_aliases ?: emptyList()).map { alias -> alias to rule.name }
                }.toMap()

            // Keep if it was NOT user-added (original keys are never deleted)
            val keysToRemove = keys.filter { key ->
                val primaryKey = reverseAliasMap[key] ?: key
                !updatedDetailsMap.containsKey(primaryKey) && (primaryKey in existingUserAddedKeys || key in existingUserAddedKeys)
            }.toList()
            keysToRemove.forEach { remove(it) }

            // Then overwrite/add the ones from the editor map
            updatedDetailsMap.forEach { (key, value) ->
                if (value.isNotBlank()) put(key, value)
            }

            if (finalUserAddedKeys.isNotEmpty()) {
                put("_user_added_keys", finalUserAddedKeys.joinToString(","))
            } else {
                remove("_user_added_keys")
            }
        }

        val updatedItemContext =
            currentItem.copy(
                title = title,
                issueDate = issueDate,
                faceValue = faceValue,
                denominationName = denominationText,
            )
        val contextJson =
            kotlinx.serialization.json.Json.encodeToJsonElement(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                updatedItemContext,
            ) as kotlinx.serialization.json.JsonObject
        val detailsJsonObject = kotlinx.serialization.json.JsonObject(
            updatedDetails.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) }
        )
        val finalDetailsWithDerived =
            org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                detailsJsonObject,
                _state.value.validationRules,
                itemContext = contextJson,
            )

        val issueYear = issueDate?.take(4)?.toLongOrNull()
        val issueDateNum = issueDate?.let { org.edranor.omnix.feature.catalog.domain.parseDateToNum(it) }

        viewModelScope.launch {
            val denominationId =
                denominationText?.takeIf { it.isNotBlank() }?.let { denom ->
                    currentItem.countryId?.let { countryId ->
                        referenceItemsRepository.getOrCreateDenominationId(denom, countryId.value)
                    }
                }

            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                issueDate = issueDate,
                issueDateNum = issueDateNum,
                faceValue = faceValue,
                denominationId = denominationId ?: currentItem.denominationId?.value,
                detailsJson = finalDetailsWithDerived.toString(),
                majorVariantRootSourceId = majorVariantRootSourceId,
                majorVariantRootSourceRef = majorVariantRootSourceRef,
                minorVariantRootSourceId = minorVariantRootSourceId,
                minorVariantRootSourceRef = minorVariantRootSourceRef,
                overprintRootSourceId = overprintRootSourceId,
                overprintRootSourceRef = overprintRootSourceRef,
                catalogs = updatedCatalogs,
            )
            loadItem(currentItem.id)
        }
    }

    fun toggleTag(
        tag: String,
        assign: Boolean,
    ) {
        val currentItem = _state.value.item ?: return
        val fieldName = _state.value.tagsFieldName
        val currentTagsStr = currentItem.details[fieldName] ?: ""

        val tagsList = currentTagsStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()

        if (assign) tagsList.add(tag) else tagsList.remove(tag)

        val updatedDetails = currentItem.details.toMutableMap().apply {
            val newThemes = tagsList.joinToString(", ")
            put(fieldName, newThemes)
        }

        val contextJson =
            kotlinx.serialization.json.Json.encodeToJsonElement(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                currentItem,
            ) as kotlinx.serialization.json.JsonObject
        val detailsJsonObject = kotlinx.serialization.json.JsonObject(
            updatedDetails.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) }
        )
        val finalDetailsWithDerived =
            org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                detailsJsonObject,
                _state.value.validationRules,
                itemContext = contextJson,
            )

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = currentItem.title,
                issueYear = currentItem.issueYear,
                issueDate = currentItem.issueDate,
                issueDateNum = currentItem.issueDateNum,
                faceValue = currentItem.faceValue,
                denominationId = currentItem.denominationId?.value,
                detailsJson = finalDetailsWithDerived.toString(),
            )
            loadItem(currentItem.id)
        }
    }

    fun addImage(
        imageData: ByteArray,
        isAltImage: Boolean = false,
    ) {
        val currentItem = _state.value.item ?: return
        viewModelScope.launch {
            try {
                val images = _state.value.itemImages
                val maxSort = if (images.isNotEmpty()) images.maxOf { it.sortOrder } else 0L
                referenceItemsRepository.insertImage(
                    itemId = currentItem.id,
                    imageData = imageData,
                    isPrimary = images.isEmpty(),
                    isAltImage = if (isAltImage) 1L else 0L,
                    sortOrder = maxSort + 1,
                )
                loadItem(currentItem.id)
            } catch (e: Exception) {
                _uiEvents.emit("Error adding image to DB: ${e.message}")
            }
        }
    }

    fun toggleAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) {
        viewModelScope.launch {
            try {
                referenceItemsRepository.setAltImage(imageId, isAltImage)
                val images = referenceItemsRepository.getImagesForReferenceItem(_state.value.item?.id ?: "").firstOrNull() ?: emptyList()
                _state.update { it.copy(itemImages = images) }
            } catch (e: Exception) {
                _uiEvents.emit("Failed to update watermark: ${e.message}")
            }
        }
    }

    fun deleteImage(imageId: String) {
        viewModelScope.launch {
            referenceItemsRepository.deleteReferenceItemImage(imageId)
            _state.value.item?.id?.let { loadItem(it) }
        }
    }

    fun setPrimaryImage(imageId: String) {
        viewModelScope.launch {
            val currentItem = _state.value.item ?: return@launch
            val images = _state.value.itemImages
            val selectedImage = images.find { it.id == imageId }
            if (selectedImage != null) {
                // Move selected image to sort_order = 0, shift others up
                referenceItemsRepository.updateImageSortOrder(imageId, 0)
                var currentSort = 1L
                for (img in images) {
                    if (img.id != imageId) {
                        referenceItemsRepository.updateImageSortOrder(img.id, currentSort)
                        currentSort++
                    }
                }
                loadItem(currentItem.id)
            }
        }
    }

    fun reorderImages(imageIds: List<String>) {
        viewModelScope.launch {
            imageIds.forEachIndexed { index, id ->
                referenceItemsRepository.updateImageSortOrder(id, index.toLong())
            }
            _state.value.item?.id?.let { loadItem(it) }
        }
    }

    fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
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

    fun saveCategorySchemaAsBlueprint(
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
