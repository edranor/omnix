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
