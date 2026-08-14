package org.edranor.timbrix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.feature.inventory.data.InventoryRepository
import org.edranor.timbrix.feature.inventory.domain.LocationModel

class LocationManagementViewModel(
    private val inventoryRepository: InventoryRepository,
) : ViewModel() {
    val locations: StateFlow<List<LocationModel>> =
        inventoryRepository.getAllLocations()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    fun addLocation(
        name: String,
        type: String,
        parentLocationId: String?,
    ) {
        viewModelScope.launch {
            try {
                val location =
                    LocationModel(
                        id = "loc_" + generateUuidString(),
                        parentLocationId = parentLocationId,
                        type = type,
                        name = name,
                        // Not mapped on insert
                        children = emptyList(),
                    )
                inventoryRepository.insertLocation(location, ownerUserId = null)
                println("SUCCESSFULLY inserted location $name")
            } catch (e: Exception) {
                println("ERROR inserting location: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    fun updateLocation(
        id: String,
        name: String,
        type: String,
        parentLocationId: String?,
    ) {
        viewModelScope.launch {
            val location =
                LocationModel(
                    id = id,
                    parentLocationId = parentLocationId,
                    type = type,
                    name = name,
                    children = emptyList(),
                )
            inventoryRepository.updateLocation(location)
        }
    }

    fun deleteLocation(id: String) {
        viewModelScope.launch {
            inventoryRepository.deleteLocation(id)
        }
    }
}
