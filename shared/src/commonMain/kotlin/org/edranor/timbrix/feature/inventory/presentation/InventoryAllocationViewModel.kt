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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    private val conditionsRepository: ConditionsRepository,
) : ViewModel() {
    val conditions: StateFlow<List<ConditionModel>> =
        conditionsRepository.getAllConditions(-1, 0)
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    val locations: StateFlow<List<LocationModel>> =
        inventoryRepository.getAllLocations()
            .map { list -> list.filter { it.printableAlbumId == null } }
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun allocateItem(
        referenceItemId: String,
        status: InventoryStatus,
        conditionId: Long?,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributes: String,
        locationQuantities: List<InventoryItemLocationQuantityModel>,
    ) {
        val newItem =
            InventoryItemModel(
                id = "inv_" + generateUuidString(),
                referenceItemId = referenceItemId,
                conditionId = conditionId,
                status = status,
                purchasePrice = purchasePrice,
                acquisitionDate = acquisitionDate,
                customAttributes = customAttributes,
                locationQuantities = locationQuantities,
            )
        // Assume default owner is null for local apps (single user implicitly handled or managed higher up)
        inventoryRepository.insertInventoryItem(newItem, null)
    }
}
