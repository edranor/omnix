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

package org.edranor.omnix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.LocationModel

data class LocationManagementViewState(
    val locations: List<LocationModel> = emptyList(),
)

class LocationManagementViewModel(
    private val inventoryRepository: InventoryRepository,
) : ViewModel() {
    sealed interface Intent {
        data class AddLocation(val name: String, val type: String, val parentLocationId: String?) : Intent

        data class UpdateLocation(val id: String, val name: String, val type: String, val parentLocationId: String?) : Intent

        data class DeleteLocation(val id: String) : Intent
    }

    sealed interface Action {
        data object None : Action

        data class UpdateLocations(val locations: List<LocationModel>) : Action
    }

    private val _state = MutableStateFlow(LocationManagementViewState())
    val state: StateFlow<LocationManagementViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            inventoryRepository.getAllLocations().collect {
                updateState(Action.UpdateLocations(it))
            }
        }
    }

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.AddLocation -> addLocation(intent.name, intent.type, intent.parentLocationId)
            is Intent.UpdateLocation -> updateLocation(intent.id, intent.name, intent.type, intent.parentLocationId)
            is Intent.DeleteLocation -> deleteLocation(intent.id)
        }
    }

    private fun reduce(
        state: LocationManagementViewState,
        action: Action,
    ): LocationManagementViewState {
        return when (action) {
            is Action.None -> state
            is Action.UpdateLocations -> state.copy(locations = action.locations)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun addLocation(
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
                inventoryRepository.insertLocation(location)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun updateLocation(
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

    private fun deleteLocation(id: String) {
        viewModelScope.launch {
            inventoryRepository.deleteLocation(id)
        }
    }
}
