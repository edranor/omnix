package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
/**
 * ViewModel responsible for loading a [ReferenceItemModel] and its related entities (variants, images, tags).
 * It also handles updating the item via [ReferenceItemsRepository] and image management via [ReferenceItemImageRepository].
 */
import org.edranor.timbrix.feature.catalog.domain.ValidationRule

class ItemDetailsViewModel(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository? = null,
) : ViewModel() {
    private val _item = MutableStateFlow<ReferenceItemModel?>(null)
    val item: StateFlow<ReferenceItemModel?> = _item.asStateFlow()

    private val _imageBlob = MutableStateFlow<ByteArray?>(null)
    val imageBlob: StateFlow<ByteArray?> = _imageBlob.asStateFlow()

    private val _itemImages = MutableStateFlow<List<org.edranor.timbrix.database.Reference_item_image>>(emptyList())
    val itemImages: StateFlow<List<org.edranor.timbrix.database.Reference_item_image>> = _itemImages.asStateFlow()

    private val _majorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val majorVariants: StateFlow<List<ReferenceItemModel>> = _majorVariants.asStateFlow()

    private val _minorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val minorVariants: StateFlow<List<ReferenceItemModel>> = _minorVariants.asStateFlow()

    private val _overprintVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val overprintVariants: StateFlow<List<ReferenceItemModel>> = _overprintVariants.asStateFlow()

    private val _allTags = MutableStateFlow<List<String>>(emptyList())
    val allTags: StateFlow<List<String>> = _allTags.asStateFlow()

    private val _validationRules = MutableStateFlow<Map<String, ValidationRule>>(emptyMap())
    val validationRules: StateFlow<Map<String, ValidationRule>> = _validationRules.asStateFlow()

    private val _publishers = MutableStateFlow<List<org.edranor.timbrix.database.Publisher>>(emptyList())
    val publishers: StateFlow<List<org.edranor.timbrix.database.Publisher>> = _publishers.asStateFlow()

    init {
        viewModelScope.launch {
            referenceItemsRepository.getAllTags().collect { _allTags.value = it }
        }
        viewModelScope.launch {
            val pubs = referenceItemsRepository.getAllPublishers()
            _publishers.value = pubs
        }
    }

    fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect { item ->
                _item.value = item
                
                if (item?.categoryId != null) {
                    val category = categoriesRepository?.getCategoryById(item.categoryId)
                    val schemaStr = category?.validationSchema
                    if (!schemaStr.isNullOrBlank() && schemaStr != "{}") {
                        try {
                            val rules = kotlinx.serialization.json.Json.decodeFromString<Map<String, ValidationRule>>(schemaStr)
                            _validationRules.value = rules
                        } catch (e: Exception) {
                            // ignore parse errors
                        }
                    }
                }
                
                item?.majorVariantRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getMajorVariants(ref).collect { _majorVariants.value = it }
                    }
                }
                item?.minorVariantRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getMinorVariants(ref).collect { _minorVariants.value = it }
                    }
                }
                item?.overprintRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getOverprintVariants(ref).collect { _overprintVariants.value = it }
                    }
                }
            }
        }
        viewModelScope.launch {
            _imageBlob.value = referenceItemsRepository.getImageBlob(id)
        }
        viewModelScope.launch {
            referenceItemsRepository.getImagesForReferenceItem(id).collect { images ->
                _itemImages.value = images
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
        updatedDetailsMap: Map<String, String>,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>? = null,
    ) {
        val currentItem = _item.value ?: return

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                val existingUserAddedKeys = currentItem.details["_user_added_keys"]?.let {
                    if (it is kotlinx.serialization.json.JsonArray) {
                        it.map { el -> if (el is kotlinx.serialization.json.JsonPrimitive) el.content else el.toString() }.toSet()
                    } else emptySet()
                } ?: emptySet()

                val newlyAddedKeys = updatedDetailsMap.keys.filter { !currentItem.details.containsKey(it) }
                val allUserAddedKeys = existingUserAddedKeys + newlyAddedKeys
                val finalUserAddedKeys = allUserAddedKeys.filter { updatedDetailsMap.containsKey(it) }

                // First, copy all existing details
                currentItem.details.forEach { (key, value) ->
                    if (key == "_user_added_keys") return@forEach
                    if (!updatedDetailsMap.containsKey(key)) {
                        // Keep if it was NOT user-added (i.e. original keys are never deleted)
                        if (key !in existingUserAddedKeys) {
                            put(key, value)
                        }
                    }
                }
                // Then overwrite/add the ones from the editor map
                updatedDetailsMap.forEach { (key, value) ->
                    if (value.isNotBlank()) put(key, kotlinx.serialization.json.JsonPrimitive(value))
                }

                if (finalUserAddedKeys.isNotEmpty()) {
                    put("_user_added_keys", kotlinx.serialization.json.JsonArray(finalUserAddedKeys.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                }
            }
            
        val issueYear = issueDate?.take(4)?.toLongOrNull()
        val issueDateNum = issueDate?.let { org.edranor.timbrix.feature.catalog.domain.parseDateToNum(it) }

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                issueDate = issueDate,
                issueDateNum = issueDateNum,
                faceValue = faceValue,
                detailsJson = updatedDetails.toString(),
                catalogs = updatedCatalogs,
            )
            loadItem(currentItem.id)
        }
    }

    fun toggleTag(
        tag: String,
        assign: Boolean,
    ) {
        val currentItem = _item.value ?: return
        val currentTagsStr =
            currentItem.details["Themes"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            } ?: ""

        val tagsList = currentTagsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()

        if (assign) tagsList.add(tag) else tagsList.remove(tag)

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                currentItem.details.forEach { (key, value) -> put(key, value) }
                val newThemes = tagsList.joinToString(", ")
                if (newThemes.isNotEmpty()) {
                    put("Themes", kotlinx.serialization.json.JsonPrimitive(newThemes))
                }
            }

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = currentItem.title,
                issueYear = currentItem.issueYear,
                issueDate = currentItem.issueDate,
                issueDateNum = currentItem.issueDateNum,
                faceValue = currentItem.faceValue,
                detailsJson = updatedDetails.toString(),
            )
            loadItem(currentItem.id)
        }
    }

    fun addImage(imageData: ByteArray) {
        val currentItem = item.value ?: return
        viewModelScope.launch {
            try {
                val images = _itemImages.value
                val maxSort = if (images.isNotEmpty()) images.maxOf { it.sort_order } else 0L
                referenceItemsRepository.insertImage(
                    itemId = currentItem.id, 
                    imageData = imageData,
                    isPrimary = images.isEmpty(),
                    sortOrder = maxSort + 1
                )
                loadItem(currentItem.id)
            } catch (e: Exception) {
                println("[ItemDetailsViewModel] Error adding image: ${e.message}")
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
}
