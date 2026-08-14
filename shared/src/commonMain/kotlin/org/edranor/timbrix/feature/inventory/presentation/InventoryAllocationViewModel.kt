package org.edranor.timbrix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.feature.inventory.data.InventoryRepository
import org.edranor.timbrix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.timbrix.feature.inventory.domain.InventoryItemModel
import org.edranor.timbrix.feature.inventory.domain.InventoryStatus
import org.edranor.timbrix.feature.inventory.domain.LocationModel
import org.edranor.timbrix.feature.referencedata.data.ConditionsRepository
import org.edranor.timbrix.feature.referencedata.domain.ConditionModel

class InventoryAllocationViewModel(
    private val inventoryRepository: InventoryRepository,
    private val conditionsRepository: ConditionsRepository
) : ViewModel() {
    val conditions: StateFlow<List<ConditionModel>> = conditionsRepository.getAllConditions(-1, 0)
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    val locations: StateFlow<List<LocationModel>> = inventoryRepository.getAllLocations()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun allocateItem(
        referenceItemId: String,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributes: String,
        locationQuantities: List<InventoryItemLocationQuantityModel>
    ) {
        val newItem = InventoryItemModel(
            id = "inv_" + generateUuidString(),
            referenceItemId = referenceItemId,
            conditionId = conditionId,
            status = status,
            purchasePrice = purchasePrice,
            acquisitionDate = acquisitionDate,
            customAttributes = customAttributes,
            locationQuantities = locationQuantities
        )
        // Assume default owner is null for local apps (single user implicitly handled or managed higher up)
        inventoryRepository.insertInventoryItem(newItem, null)
    }
}
