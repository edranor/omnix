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
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * UI state for physical inventory location management.
 *
 * @property locations Complete hierarchy of configured inventory storage locations.
 * @property categories Available categories for assigning to locations.
 */
data class LocationManagementViewState(
    val locations: List<LocationModel> = emptyList(),
    val categories: List<CategoryModel> = emptyList(),
)

/**
 * ViewModel managing physical storage locations (creating, editing, and deleting storage containers and binders).
 *
 * @param inventoryRepository Repository for managing location records in the database.
 * @param categoriesRepository Optional repository for loading categories.
 */
class LocationManagementViewModel(
    private val inventoryRepository: InventoryRepository,
    private val categoriesRepository: CategoriesRepository? = null,
) : ViewModel() {
    /**
     * User intents supported by [LocationManagementViewModel].
     */
    sealed interface Intent {
        /** Adds a new location under an optional parent location. */
        data class AddLocation(
            val name: String,
            val type: String,
            val parentLocationId: String?,
            val categoryId: String? = null,
        ) : Intent

        /** Updates an existing location's properties and parent hierarchy. */
        data class UpdateLocation(
            val id: String,
            val name: String,
            val type: String,
            val parentLocationId: String?,
            val categoryId: String? = null,
        ) : Intent

        /** Deletes a location by its identifier. */
        data class DeleteLocation(val id: String) : Intent
    }

    /**
     * Internal actions for state reductions within [LocationManagementViewModel].
     */
    sealed interface Action {
        /** No-op action. */
        data object None : Action

        /** Updates the list of locations in state. */
        data class UpdateLocations(val locations: List<LocationModel>) : Action

        /** Updates the list of categories in state. */
        data class UpdateCategories(val categories: List<CategoryModel>) : Action
    }

    private val _state = MutableStateFlow(LocationManagementViewState())

    /**
     * Observable state flow representing current location management UI state.
     */
    val state: StateFlow<LocationManagementViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            inventoryRepository.getAllLocationViews().collect {
                updateState(Action.UpdateLocations(it))
            }
        }
        if (categoriesRepository != null) {
            viewModelScope.launch {
                categoriesRepository.getAllCategories().collect {
                    updateState(Action.UpdateCategories(it))
                }
            }
        }
    }

    /**
     * Processes a [LocationManagementViewModel.Intent] to execute location creation, modification, or deletion.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.AddLocation -> addLocation(intent.name, intent.type, intent.parentLocationId, intent.categoryId)
            is Intent.UpdateLocation -> updateLocation(intent.id, intent.name, intent.type, intent.parentLocationId, intent.categoryId)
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
            is Action.UpdateCategories -> state.copy(categories = action.categories)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun addLocation(
        name: String,
        type: String,
        parentLocationId: String?,
        categoryId: String? = null,
    ) {
        viewModelScope.launch {
            try {
                val location =
                    LocationModel(
                        id = "loc_" + generateUuidString(),
                        categoryId = categoryId,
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
                OmnixLogger.e("LocationManagementViewModel", "Failed to insert location: ${e.message}", e)
            }
        }
    }

    private fun updateLocation(
        id: String,
        name: String,
        type: String,
        parentLocationId: String?,
        categoryId: String? = null,
    ) {
        viewModelScope.launch {
            val location =
                LocationModel(
                    id = id,
                    categoryId = categoryId,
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
