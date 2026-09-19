package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository

/**
 * UI state for allocating or editing an inventory item.
 *
 * @property inventorySchema Dynamic schema fields for inventory items of the current category.
 * @property editingItem The inventory item currently loaded for editing, or null when creating a new allocation.
 * @property itemImages Images attached to the inventory item.
 * @property conditions Available condition grade definitions.
 * @property locations Available storage locations.
 * @property categoryId Optional category ID associated with the current item.
 * @property errorMessage Error message if an operation failed, or null.
 * @property saveCompleted Whether saving has completed successfully.
 * @property catalogItem Reference item in the catalog.
 */
data class InventoryAllocationViewState(
    val inventorySchema: List<InventoryFieldDefinition> = emptyList(),
    val editingItem: InventoryItemModel? = null,
    val itemImages: List<org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel> = emptyList(),
    val conditions: List<ConditionModel> = emptyList(),
    val locations: List<LocationModel> = emptyList(),
    val categoryId: String? = null,
    val errorMessage: String? = null,
    val saveCompleted: Boolean = false,
    val catalogItem: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel? = null,
)

/**
 * User intents supported by [InventoryAllocationViewModel].
 */
sealed interface InventoryAllocationIntent {
    /** Loads the inventory schema appropriate for the referenced catalog item. */
    data class LoadSchemaForReferenceItem(val referenceItemId: String) : InventoryAllocationIntent

    /** Loads an existing inventory item for editing. */
    data class LoadItemForEditing(val inventoryItemId: String) : InventoryAllocationIntent

    /** Allocates and saves a new inventory item. */
    data class AllocateItem(
        val referenceItemId: String,
        val status: InventoryStatus,
        val conditionId: Long?,
        val purchasePrice: Double?,
        val acquisitionDate: String?,
        val customAttributesMap: Map<String, String>,
        val locationQuantities: List<InventoryItemLocationQuantityModel>,
        val currentValue: Double? = null,
        val acquiredFrom: String? = null,
        val soldPrice: Double? = null,
        val soldDate: String? = null,
        val dispositionNotes: String? = null,
    ) : InventoryAllocationIntent

    /** Updates an existing inventory item. */
    data class UpdateItem(
        val inventoryItemId: String,
        val referenceItemId: String?,
        val status: InventoryStatus,
        val conditionId: Long?,
        val purchasePrice: Double?,
        val acquisitionDate: String?,
        val customAttributesMap: Map<String, String>,
        val locationQuantities: List<InventoryItemLocationQuantityModel>,
        val currentValue: Double? = null,
        val acquiredFrom: String? = null,
        val soldPrice: Double? = null,
        val soldDate: String? = null,
        val dispositionNotes: String? = null,
    ) : InventoryAllocationIntent

    /** Adds an image to the item being edited. */
    data class AddImage(val imageData: ByteArray, val caption: String? = null) : InventoryAllocationIntent

    /** Updates the caption of an image on the item being edited. */
    data class UpdateImageCaption(val imageId: String, val caption: String?) : InventoryAllocationIntent

    /** Deletes an image attached to the item being edited. */
    data class DeleteImage(val imageId: String) : InventoryAllocationIntent

    /** Designates an image as the primary image for the item being edited. */
    data class SetPrimaryImage(val imageId: String) : InventoryAllocationIntent

    /** Reorders images for the item being edited. */
    data class ReorderImages(val imageIds: List<String>) : InventoryAllocationIntent

    /** Resets the view state for a clean allocation or edit session. */
    data object Reset : InventoryAllocationIntent
}

/**
 * Internal actions for state reductions within [InventoryAllocationViewModel].
 */
sealed interface InventoryAllocationAction {
    /** Updates the inventory schema in state. */
    data class SchemaLoaded(val schema: List<InventoryFieldDefinition>) : InventoryAllocationAction

    /** Updates the item being edited in state. */
    data class ItemLoaded(val item: InventoryItemModel?) : InventoryAllocationAction

    /** Updates the images for the item being edited in state. */
    data class ItemImagesLoaded(
        val images: List<org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel>,
    ) : InventoryAllocationAction

    /** Updates the available conditions in state. */
    data class ConditionsLoaded(val conditions: List<ConditionModel>) : InventoryAllocationAction

    /** Updates the available locations in state. */
    data class LocationsLoaded(val locations: List<LocationModel>) : InventoryAllocationAction

    /** Sets or clears validation error message in state. */
    data class SetErrorMessage(val error: String?) : InventoryAllocationAction

    /** Signals that an item allocation or update has successfully finished saving. */
    object SaveCompleted : InventoryAllocationAction

    /** Resets the save completion flag and clears any error message. */
    object ResetSaveState : InventoryAllocationAction
}

/**
 * ViewModel managing allocation, editing, and attribute serialization for physical inventory items.
 *
 * @param inventoryRepository Repository for querying and persisting inventory items.
 * @param conditionsRepository Repository for condition grading definitions.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param categoriesRepository Repository for category definitions and schema configurations.
 * @param imageRepository Optional repository for querying image blobs.
 */
class InventoryAllocationViewModel(
    private val inventoryRepository: InventoryRepository,
    private val conditionsRepository: ConditionsRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    imageRepository: ImageRepository? = null,
) : ViewModel() {
    private val imageRepository: ImageRepository? =
        imageRepository ?: (referenceItemsRepository as? ImageRepository)

    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(InventoryAllocationViewState())

    /**
     * Flow of the allocation view state.
     */
    val state: StateFlow<InventoryAllocationViewState> = _state.asStateFlow()

    private var locationsJob: kotlinx.coroutines.Job? = null
    private var imagesJob: kotlinx.coroutines.Job? = null

    private fun loadLocationsForCategory(categoryId: String?) {
        locationsJob?.cancel()
        locationsJob =
            viewModelScope.launch {
                val flow =
                    if (categoryId != null) {
                        inventoryRepository.getLocationViewsByCategoryId(categoryId)
                    } else {
                        inventoryRepository.getAllLocationViews()
                    }
                flow.collect { list ->
                    _state.update { reduce(it, InventoryAllocationAction.LocationsLoaded(list)) }
                }
            }
    }

    init {
        viewModelScope.launch {
            conditionsRepository.getAllConditions(-1, 0).collect { conditions ->
                _state.update { reduce(it, InventoryAllocationAction.ConditionsLoaded(conditions)) }
            }
        }
        loadLocationsForCategory(null)
    }

    /**
     * Processes an [InventoryAllocationIntent] to load schemas, items, or persist allocations.
     *
     * @param intent The allocation intent to process.
     */
    fun processIntent(intent: InventoryAllocationIntent) {
        when (intent) {
            is InventoryAllocationIntent.Reset -> {
                imagesJob?.cancel()
                _state.update {
                    it.copy(
                        editingItem = null,
                        itemImages = emptyList(),
                        categoryId = null,
                        errorMessage = null,
                        saveCompleted = false,
                    )
                }
            }
            is InventoryAllocationIntent.LoadSchemaForReferenceItem -> loadSchemaForReferenceItem(intent.referenceItemId)
            is InventoryAllocationIntent.LoadItemForEditing -> loadItemForEditing(intent.inventoryItemId)
            is InventoryAllocationIntent.AddImage -> addImage(intent.imageData, intent.caption)
            is InventoryAllocationIntent.UpdateImageCaption -> updateImageCaption(intent.imageId, intent.caption)
            is InventoryAllocationIntent.DeleteImage -> deleteImage(intent.imageId)
            is InventoryAllocationIntent.SetPrimaryImage -> setPrimaryImage(intent.imageId)
            is InventoryAllocationIntent.ReorderImages -> reorderImages(intent.imageIds)
            is InventoryAllocationIntent.AllocateItem ->
                viewModelScope.launch {
                    try {
                        allocateItem(
                            intent.referenceItemId,
                            intent.status,
                            intent.conditionId,
                            intent.purchasePrice,
                            intent.acquisitionDate,
                            intent.customAttributesMap,
                            intent.locationQuantities,
                            intent.currentValue,
                            intent.acquiredFrom,
                            intent.soldPrice,
                            intent.soldDate,
                            intent.dispositionNotes,
                        )
                        _state.update {
                            reduce(
                                reduce(it, InventoryAllocationAction.SetErrorMessage(null)),
                                InventoryAllocationAction.SaveCompleted,
                            )
                        }
                    } catch (e: IllegalArgumentException) {
                        _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage(e.message)) }
                    }
                }
            is InventoryAllocationIntent.UpdateItem ->
                viewModelScope.launch {
                    try {
                        updateItem(
                            intent.inventoryItemId,
                            intent.referenceItemId,
                            intent.status,
                            intent.conditionId,
                            intent.purchasePrice,
                            intent.acquisitionDate,
                            intent.customAttributesMap,
                            intent.locationQuantities,
                            intent.currentValue,
                            intent.acquiredFrom,
                            intent.soldPrice,
                            intent.soldDate,
                            intent.dispositionNotes,
                        )
                        _state.update {
                            reduce(
                                reduce(it, InventoryAllocationAction.SetErrorMessage(null)),
                                InventoryAllocationAction.SaveCompleted,
                            )
                        }
                    } catch (e: IllegalArgumentException) {
                        _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage(e.message)) }
                    }
                }
        }
    }

    private fun reduce(
        state: InventoryAllocationViewState,
        action: InventoryAllocationAction,
    ): InventoryAllocationViewState {
        return when (action) {
            is InventoryAllocationAction.SchemaLoaded -> state.copy(inventorySchema = action.schema)
            is InventoryAllocationAction.ItemLoaded -> state.copy(editingItem = action.item)
            is InventoryAllocationAction.ItemImagesLoaded -> state.copy(itemImages = action.images)
            is InventoryAllocationAction.ConditionsLoaded -> state.copy(conditions = action.conditions)
            is InventoryAllocationAction.LocationsLoaded -> state.copy(locations = action.locations)
            is InventoryAllocationAction.SetErrorMessage -> state.copy(errorMessage = action.error)
            is InventoryAllocationAction.SaveCompleted -> state.copy(saveCompleted = true)
            is InventoryAllocationAction.ResetSaveState -> state.copy(saveCompleted = false, errorMessage = null)
        }
    }

    private fun loadSchemaForReferenceItem(referenceItemId: String) {
        _state.update { reduce(it, InventoryAllocationAction.ResetSaveState) }
        viewModelScope.launch {
            val item = referenceItemsRepository.getReferenceItemById(referenceItemId).firstOrNull()
            val catId = item?.categoryId
            _state.update { it.copy(categoryId = catId?.value, catalogItem = item) }
            loadLocationsForCategory(catId?.value)
            if (catId != null) {
                val category = categoriesRepository.getCategoryById(catId.value)
                val schemaStr = category?.inventorySchemaDefinition ?: "[]"
                try {
                    val decoded = jsonParser.decodeFromString<List<InventoryFieldDefinition>>(schemaStr)
                    _state.update { reduce(it, InventoryAllocationAction.SchemaLoaded(decoded)) }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { reduce(it, InventoryAllocationAction.SchemaLoaded(emptyList())) }
                }
            }
        }
    }

    private fun loadItemForEditing(inventoryItemId: String) {
        imagesJob?.cancel()
        _state.update {
            it.copy(
                editingItem = null,
                itemImages = emptyList(),
                errorMessage = null,
                saveCompleted = false,
            )
        }
        imagesJob =
            viewModelScope.launch {
                inventoryRepository.getImagesForInventoryItem(inventoryItemId).collect { images ->
                    _state.update { reduce(it, InventoryAllocationAction.ItemImagesLoaded(images)) }
                }
            }
        viewModelScope.launch {
            val item = inventoryRepository.getInventoryItemById(inventoryItemId).firstOrNull()
            _state.update { reduce(it, InventoryAllocationAction.ItemLoaded(item)) }
            item?.referenceItemId?.let { loadSchemaForReferenceItem(it) }
        }
    }

    private suspend fun allocateItem(
        referenceItemId: String,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributesMap: Map<String, String>,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
        currentValue: Double? = null,
        acquiredFrom: String? = null,
        soldPrice: Double? = null,
        soldDate: String? = null,
        dispositionNotes: String? = null,
    ) {
        require(
            status == InventoryStatus.WANTED ||
                status == InventoryStatus.SOLD ||
                status == InventoryStatus.TRADED ||
                locationQuantities.any { it.locationId.isNotBlank() && it.quantity > 0 },
        ) {
            "Location is required when allocating inventory item"
        }
        val customAttributesJson = serializeAttributes(customAttributesMap)
        val newItem =
            InventoryItemModel(
                id = "inv_" + generateUuidString(),
                referenceItemId = referenceItemId,
                conditionId = conditionId,
                status = status,
                purchasePrice = purchasePrice,
                acquisitionDate = acquisitionDate,
                customAttributes = customAttributesJson,
                locationQuantities = locationQuantities,
                currentValue = currentValue,
                acquiredFrom = acquiredFrom,
                soldPrice = soldPrice,
                soldDate = soldDate,
                dispositionNotes = dispositionNotes,
            )
        inventoryRepository.insertInventoryItem(newItem)
    }

    private suspend fun updateItem(
        inventoryItemId: String,
        referenceItemId: String?,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributesMap: Map<String, String>,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
        currentValue: Double? = null,
        acquiredFrom: String? = null,
        soldPrice: Double? = null,
        soldDate: String? = null,
        dispositionNotes: String? = null,
    ) {
        require(
            status == InventoryStatus.WANTED ||
                status == InventoryStatus.SOLD ||
                status == InventoryStatus.TRADED ||
                locationQuantities.any { it.locationId.isNotBlank() && it.quantity > 0 },
        ) {
            "Location is required when allocating inventory item"
        }
        val customAttributesJson = serializeAttributes(customAttributesMap)
        val updatedItem =
            InventoryItemModel(
                id = inventoryItemId,
                referenceItemId = referenceItemId,
                conditionId = conditionId,
                status = status,
                purchasePrice = purchasePrice,
                acquisitionDate = acquisitionDate,
                customAttributes = customAttributesJson,
                locationQuantities = locationQuantities,
                currentValue = currentValue,
                acquiredFrom = acquiredFrom,
                soldPrice = soldPrice,
                soldDate = soldDate,
                dispositionNotes = dispositionNotes,
            )
        inventoryRepository.updateInventoryItem(updatedItem)
    }

    private fun serializeAttributes(map: Map<String, String>): String {
        return kotlinx.serialization.json.buildJsonObject {
            map.forEach { (key, value) ->
                if (value.isNotBlank()) {
                    put(key, kotlinx.serialization.json.JsonPrimitive(value))
                }
            }
        }.toString()
    }

    /**
     * Parses a serialized JSON string representing custom inventory attributes into a key-value map.
     *
     * @param jsonStr The serialized JSON attribute string.
     * @return Map of attribute names to their string values.
     */
    fun parseCustomAttributes(jsonStr: String?): Map<String, String> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return try {
            val parsed = jsonParser.parseToJsonElement(jsonStr)
            if (parsed !is kotlinx.serialization.json.JsonObject) return emptyMap()
            parsed.mapValues { (_, v) ->
                if (v is kotlinx.serialization.json.JsonPrimitive) v.content else v.toString().replace("\"", "")
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun addImage(
        imageData: ByteArray,
        caption: String?,
    ) {
        val item = _state.value.editingItem ?: return
        viewModelScope.launch {
            try {
                inventoryRepository.insertInventoryItemImage(
                    inventoryItemId = item.id,
                    imageData = imageData,
                    caption = caption,
                )
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to add image: ${e.message}")) }
            }
        }
    }

    private fun updateImageCaption(
        imageId: String,
        caption: String?,
    ) {
        viewModelScope.launch {
            try {
                inventoryRepository.updateInventoryItemImageCaption(imageId, caption)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to update caption: ${e.message}")) }
            }
        }
    }

    private fun deleteImage(imageId: String) {
        viewModelScope.launch {
            try {
                inventoryRepository.deleteInventoryItemImage(imageId)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to delete image: ${e.message}")) }
            }
        }
    }

    private fun setPrimaryImage(imageId: String) {
        val item = _state.value.editingItem ?: return
        viewModelScope.launch {
            try {
                inventoryRepository.setInventoryItemImagePrimary(item.id, imageId)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to set primary image: ${e.message}")) }
            }
        }
    }

    private fun reorderImages(imageIds: List<String>) {
        val item = _state.value.editingItem ?: return
        viewModelScope.launch {
            try {
                inventoryRepository.reorderInventoryItemImages(item.id, imageIds)
            } catch (e: Exception) {
                _state.update { reduce(it, InventoryAllocationAction.SetErrorMessage("Failed to reorder images: ${e.message}")) }
            }
        }
    }

    /**
     * Loads raw image binary blob data by its ID.
     */
    suspend fun loadImageBlob(id: String): ByteArray? {
        return imageRepository?.getImageBlob(id)
    }
}
