package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel

class InventoryAllocationViewModel(
    private val inventoryRepository: InventoryRepository,
    private val conditionsRepository: ConditionsRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
) : ViewModel() {
    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    val conditions: StateFlow<List<ConditionModel>> =
        conditionsRepository.getAllConditions(-1, 0)
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    val locations: StateFlow<List<LocationModel>> =
        inventoryRepository.getAllLocations()
            .map { list -> list.filter { it.printableAlbumId == null } }
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inventorySchema = MutableStateFlow<List<InventoryFieldDefinition>>(emptyList())
    val inventorySchema: StateFlow<List<InventoryFieldDefinition>> = _inventorySchema.asStateFlow()

    private val _editingItem = MutableStateFlow<InventoryItemModel?>(null)
    val editingItem: StateFlow<InventoryItemModel?> = _editingItem.asStateFlow()

    fun loadSchemaForReferenceItem(referenceItemId: String) {
        viewModelScope.launch {
            val item = referenceItemsRepository.getReferenceItemById(referenceItemId).firstOrNull()
            val catId = item?.categoryId
            if (catId != null) {
                val category = categoriesRepository.getCategoryById(catId.value)
                val schemaStr = category?.inventorySchemaDefinition ?: "[]"
                try {
                    val decoded = jsonParser.decodeFromString<List<InventoryFieldDefinition>>(schemaStr)
                    _inventorySchema.value = decoded
                } catch (e: Exception) {
                    _inventorySchema.value = emptyList()
                }
            }
        }
    }

    fun loadItemForEditing(inventoryItemId: String) {
        viewModelScope.launch {
            val item = inventoryRepository.getInventoryItemById(inventoryItemId).firstOrNull()
            _editingItem.value = item
            item?.referenceItemId?.let { loadSchemaForReferenceItem(it) }
        }
    }

    suspend fun allocateItem(
        referenceItemId: String,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributesMap: Map<String, String>,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
    ) {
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
            )
        inventoryRepository.insertInventoryItem(newItem)
    }

    suspend fun updateItem(
        inventoryItemId: String,
        referenceItemId: String?,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributesMap: Map<String, String>,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
    ) {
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
}
