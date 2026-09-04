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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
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
    private val _customTools = MutableStateFlow<List<CustomTool>>(emptyList())
    val customTools: StateFlow<List<CustomTool>> = _customTools.asStateFlow()

    init {
        viewModelScope.launch {
            customToolsManager?.tools?.collect { tools ->
                _customTools.value = tools
            }
        }
    }

    suspend fun getOrphanKeys(categoryId: String): List<String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val allKeys = referenceItemsRepository.getDynamicKeysForCategory(categoryId)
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

    fun loadCustomTools() {
        // Handled by init block collection
    }

    fun executeTool(tool: CustomTool) {
        val currentItem = _item.value ?: return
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
                            .mapValues {
                                if (it.value is kotlinx.serialization.json.JsonPrimitive) {
                                    it.value.jsonPrimitive.contentOrNull ?: ""
                                } else {
                                    it.value.toString().replace("\"", "")
                                }
                            }.toMutableMap()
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
                                    currentItem.categoryId?.contains("stamp", ignoreCase = true) == true ||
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
                        majorVariantRootSourceId = currentItem.majorVariantRootSourceId,
                        majorVariantRootSourceRef = currentItem.majorVariantRootSourceRef,
                        minorVariantRootSourceId = currentItem.minorVariantRootSourceId,
                        minorVariantRootSourceRef = currentItem.minorVariantRootSourceRef,
                        overprintRootSourceId = currentItem.overprintRootSourceId,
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

    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents = _uiEvents.asSharedFlow()

    private val _item = MutableStateFlow<ReferenceItemModel?>(null)
    val item: StateFlow<ReferenceItemModel?> = _item.asStateFlow()

    private val _imageBlob = MutableStateFlow<ByteArray?>(null)
    val imageBlob: StateFlow<ByteArray?> = _imageBlob.asStateFlow()

    private val _itemImages = MutableStateFlow<List<org.edranor.omnix.database.Reference_item_image>>(emptyList())
    val itemImages: StateFlow<List<org.edranor.omnix.database.Reference_item_image>> = _itemImages.asStateFlow()

    private val _dataSources = MutableStateFlow<List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>>(emptyList())
    val dataSources: StateFlow<List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>> = _dataSources.asStateFlow()

    private val _inventorySummary = MutableStateFlow<List<org.edranor.omnix.database.GetInventorySummaryForReferenceItem>>(emptyList())
    val inventorySummary: StateFlow<List<org.edranor.omnix.database.GetInventorySummaryForReferenceItem>> = _inventorySummary.asStateFlow()

    init {
        viewModelScope.launch {
            dataSourcesRepository?.getAllDataSources()?.collect { _dataSources.value = it }
        }
    }

    private val _majorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val majorVariants: StateFlow<List<ReferenceItemModel>> = _majorVariants.asStateFlow()

    private val _minorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val minorVariants: StateFlow<List<ReferenceItemModel>> = _minorVariants.asStateFlow()

    private val _overprintVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val overprintVariants: StateFlow<List<ReferenceItemModel>> = _overprintVariants.asStateFlow()

    private val _allTags = MutableStateFlow<List<String>>(emptyList())
    val allTags: StateFlow<List<String>> = _allTags.asStateFlow()

    private val _validationRules = MutableStateFlow<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(emptyList())
    val validationRules: StateFlow<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>> = _validationRules.asStateFlow()

    private val _autocompleteValues = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val autocompleteValues: StateFlow<Map<String, List<String>>> = _autocompleteValues.asStateFlow()

    private val _publishers = MutableStateFlow<List<org.edranor.omnix.database.Publisher>>(emptyList())
    val publishers: StateFlow<List<org.edranor.omnix.database.Publisher>> = _publishers.asStateFlow()

    init {
        viewModelScope.launch {
            referenceItemsRepository.getAllTags().collect { _allTags.value = it }
        }
        viewModelScope.launch {
            val pubs = referenceItemsRepository.getAllPublishers()
            _publishers.value = pubs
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

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    fun initNavigation(
        query: String,
        sortQuery: String,
        categoryId: String?,
    ) {
        viewModelScope.launch {
            val ids = referenceItemsRepository.getMatchingItemIds(query, sortQuery, categoryId)
            val currentItem = _item.value
            val idx = if (currentItem != null) ids.indexOf(currentItem.id) else -1
            _navigationState.value = NavigationState(currentIndex = idx, total = ids.size, itemIds = ids)
        }
    }

    fun navigateToNext() {
        val state = _navigationState.value
        if (state.currentIndex in 0 until state.total - 1) {
            loadItem(state.itemIds[state.currentIndex + 1])
        }
    }

    fun navigateToPrevious() {
        val state = _navigationState.value
        if (state.currentIndex > 0) {
            loadItem(state.itemIds[state.currentIndex - 1])
        }
    }

    fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect { item ->
                _item.value = item
                if (item != null) {
                    val navState = _navigationState.value
                    if (navState.itemIds.isNotEmpty()) {
                        _navigationState.value = navState.copy(currentIndex = navState.itemIds.indexOf(item.id))
                    }
                }

                if (item?.categoryId != null) {
                    val category = categoriesRepository?.getCategoryById(item.categoryId)
                    val schemaStr = category?.schemaDefinition
                    if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                        try {
                            val rawRules =
                                jsonParser.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(schemaStr)
                            val rules = coreSchemaManager.normalizeCategorySchema(rawRules)
                            _validationRules.value = rules

                            val autocompleteMap = mutableMapOf<String, List<String>>()
                            rules.filter {
                                it.autocomplete || it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS || it.name.equals("denomination", ignoreCase = true)
                            }.forEach {
                                    rule ->
                                if (rule.name.equals("denomination", ignoreCase = true) && item.countryId != null) {
                                    val denoms = referenceItemsRepository.getDenominationsByCountryId(item.countryId)
                                    autocompleteMap[rule.name] = denoms
                                    return@forEach
                                }
                                val values = mutableSetOf<String>()
                                val rawValues = mutableListOf<String>()
                                rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(rule.name, item.categoryId))
                                rule.import_aliases?.forEach { alias ->
                                    rawValues.addAll(referenceItemsRepository.getDistinctDetailValues(alias, item.categoryId))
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
                            _autocompleteValues.value = autocompleteMap
                        } catch (e: Exception) {
                            // ignore parse errors
                        }
                    }
                }

                val majorRef = item?.majorVariantRootSourceRef ?: item?.sourceRef
                if (majorRef != null) {
                    val srcId = item?.majorVariantRootSourceId ?: item?.sourceId ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getMajorVariants(srcId, majorRef, 50, 0).collect { _majorVariants.value = it }
                    }
                }

                val minorRef = item?.minorVariantRootSourceRef ?: item?.sourceRef
                if (minorRef != null) {
                    val srcId = item?.minorVariantRootSourceId ?: item?.sourceId ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getMinorVariants(srcId, minorRef, 50, 0).collect { _minorVariants.value = it }
                    }
                }

                val overprintRef = item?.overprintRootSourceRef ?: item?.sourceRef
                if (overprintRef != null) {
                    val srcId = item?.overprintRootSourceId ?: item?.sourceId ?: ""
                    viewModelScope.launch {
                        referenceItemsRepository.getOverprintVariants(srcId, overprintRef, 50, 0).collect { _overprintVariants.value = it }
                    }
                }
            }
        }
        viewModelScope.launch {
            _imageBlob.value = referenceItemsRepository.getImageBlob(id)
        }
        viewModelScope.launch {
            referenceItemsRepository.getImagesForReferenceItem(item.value?.id ?: "").collect { images ->
                _itemImages.value = images
            }
        }
        viewModelScope.launch {
            referenceItemsRepository.getInventorySummaryForReferenceItem(id).collect { summary ->
                _inventorySummary.value = summary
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
        val currentItem = _item.value ?: return

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                val existingUserAddedKeys =
                    currentItem.details["_user_added_keys"]?.let {
                        if (it is kotlinx.serialization.json.JsonArray) {
                            it.map { el -> if (el is kotlinx.serialization.json.JsonPrimitive) el.content else el.toString() }.toSet()
                        } else {
                            emptySet()
                        }
                    } ?: emptySet()

                val newlyAddedKeys = updatedDetailsMap.keys.filter { !currentItem.details.containsKey(it) }
                val allUserAddedKeys = existingUserAddedKeys + newlyAddedKeys
                val finalUserAddedKeys = allUserAddedKeys.filter { updatedDetailsMap.containsKey(it) }

                val reverseAliasMap =
                    _validationRules.value.flatMap { rule ->
                        (rule.import_aliases ?: emptyList()).map { alias -> alias to rule.name }
                    }.toMap()

                // First, copy all existing details
                currentItem.details.forEach { (key, value) ->
                    if (key == "_user_added_keys") return@forEach
                    val primaryKey = reverseAliasMap[key] ?: key
                    if (!updatedDetailsMap.containsKey(primaryKey)) {
                        // Keep if it was NOT user-added (i.e. original keys are never deleted)
                        if (primaryKey !in existingUserAddedKeys && key !in existingUserAddedKeys) {
                            put(key, value)
                        }
                    }
                }
                // Then overwrite/add the ones from the editor map
                updatedDetailsMap.forEach { (key, value) ->
                    if (value.isNotBlank()) put(key, kotlinx.serialization.json.JsonPrimitive(value))
                }

                if (finalUserAddedKeys.isNotEmpty()) {
                    put(
                        "_user_added_keys",
                        kotlinx.serialization.json.JsonArray(finalUserAddedKeys.map { kotlinx.serialization.json.JsonPrimitive(it) }),
                    )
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
        val finalDetailsWithDerived =
            org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                updatedDetails,
                _validationRules.value,
                itemContext = contextJson,
            )

        val issueYear = issueDate?.take(4)?.toLongOrNull()
        val issueDateNum = issueDate?.let { org.edranor.omnix.feature.catalog.domain.parseDateToNum(it) }

        viewModelScope.launch {
            val denominationId =
                denominationText?.takeIf { it.isNotBlank() }?.let { denom ->
                    currentItem.countryId?.let { countryId ->
                        referenceItemsRepository.getOrCreateDenominationId(denom, countryId)
                    }
                }

            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                issueDate = issueDate,
                issueDateNum = issueDateNum,
                faceValue = faceValue,
                denominationId = denominationId ?: currentItem.denominationId,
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

    val tagsFieldName: StateFlow<String> =
        _validationRules.map { rules ->
            val tagField =
                rules.find {
                    it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS
                } ?: rules.find { it.name.equals("Tags", ignoreCase = true) }
            tagField?.name ?: "Themes"
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(), "Themes")

    fun toggleTag(
        tag: String,
        assign: Boolean,
    ) {
        val currentItem = _item.value ?: return
        val fieldName = tagsFieldName.value
        val currentTagsStr =
            currentItem.details[fieldName]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            } ?: ""

        val tagsList = currentTagsStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()

        if (assign) tagsList.add(tag) else tagsList.remove(tag)

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                currentItem.details.forEach { (key, value) -> put(key, value) }
                val newThemes = tagsList.joinToString(", ")
                if (newThemes.isNotEmpty()) {
                    put(fieldName, kotlinx.serialization.json.JsonPrimitive(newThemes))
                } else {
                    put(fieldName, kotlinx.serialization.json.JsonPrimitive(""))
                }
            }

        val contextJson =
            kotlinx.serialization.json.Json.encodeToJsonElement(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                currentItem,
            ) as kotlinx.serialization.json.JsonObject
        val finalDetailsWithDerived =
            org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                updatedDetails,
                _validationRules.value,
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
                denominationId = currentItem.denominationId,
                detailsJson = finalDetailsWithDerived.toString(),
            )
            loadItem(currentItem.id)
        }
    }

    fun addImage(
        imageData: ByteArray,
        isAltImage: Boolean = false,
    ) {
        val currentItem = item.value ?: return
        viewModelScope.launch {
            try {
                val images = _itemImages.value
                val maxSort = if (images.isNotEmpty()) images.maxOf { it.sort_order } else 0L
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
                val images = referenceItemsRepository.getImagesForReferenceItem(item.value?.id ?: "").firstOrNull() ?: emptyList()
                _itemImages.value = images
            } catch (e: Exception) {
                _uiEvents.emit("Failed to update watermark: ${e.message}")
            }
        }
    }

    fun deleteImage(imageId: String) {
        viewModelScope.launch {
            referenceItemsRepository.deleteReferenceItemImage(imageId)
            item.value?.id?.let { loadItem(it) }
        }
    }

    fun setPrimaryImage(imageId: String) {
        viewModelScope.launch {
            val currentItem = item.value ?: return@launch
            val images = _itemImages.value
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
            item.value?.id?.let { loadItem(it) }
        }
    }

    fun updateCategorySchema(newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
        val currentItem = item.value ?: return
        val categoryId = currentItem.categoryId ?: return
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

        loadItem(currentItem.id)
    }

    fun saveCategorySchemaAsBlueprint(
        newSchema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        val currentItem = item.value ?: return
        val categoryId = currentItem.categoryId ?: return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                newSchema,
            )

        onSuccess()
    }
}
