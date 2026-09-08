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

data class InventoryAllocationViewState(
    val inventorySchema: List<InventoryFieldDefinition> = emptyList(),
    val editingItem: InventoryItemModel? = null,
)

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

    private val _state = MutableStateFlow(InventoryAllocationViewState())
    val state: StateFlow<InventoryAllocationViewState> = _state.asStateFlow()

    fun loadSchemaForReferenceItem(referenceItemId: String) {
        viewModelScope.launch {
            val item = referenceItemsRepository.getReferenceItemById(referenceItemId).firstOrNull()
            val catId = item?.categoryId
            if (catId != null) {
                val category = categoriesRepository.getCategoryById(catId.value)
                val schemaStr = category?.inventorySchemaDefinition ?: "[]"
                try {
                    val decoded = jsonParser.decodeFromString<List<InventoryFieldDefinition>>(schemaStr)
                    _state.value = _state.value.copy(inventorySchema = decoded)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.value = _state.value.copy(inventorySchema = emptyList())
                }
            }
        }
    }

    fun loadItemForEditing(inventoryItemId: String) {
        viewModelScope.launch {
            val item = inventoryRepository.getInventoryItemById(inventoryItemId).firstOrNull()
            _state.value = _state.value.copy(editingItem = item)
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
}
