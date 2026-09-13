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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * Use case managing mounting and unmounting physical inventory items onto album page elements.
 *
 * @property albumRepository Repository for album page element records.
 * @property inventoryRepository Repository for querying available inventory items.
 */
class PageElementMountingUseCase(
    private val albumRepository: AlbumRepository,
    private val inventoryRepository: InventoryRepository,
) {
    /**
     * Finds an unmounted, owned inventory item that corresponds to the element's reference item.
     *
     * @param element Target page element.
     * @return Inventory item ID or null if none is available.
     */
    suspend fun findAvailableItemForElement(element: PageElementModel): String? {
        if (element.elementType != "ITEM" || element.referenceItemId == null) return null
        val availableItems =
            inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(
                element.referenceItemId,
            ).firstOrNull()
        return availableItems?.firstOrNull()?.id
    }

    /**
     * Mounts an inventory item onto the specified page element, clearing prior location mounts.
     *
     * @param element Target page element.
     * @param inventoryItemId The inventory item to mount.
     */
    suspend fun mountItem(
        element: PageElementModel,
        inventoryItemId: String,
    ) {
        albumRepository.unmountAndClearLocations(inventoryItemId, element.id)
        val updatedElement = element.copy(inventoryItemId = inventoryItemId)
        albumRepository.updateElement(updatedElement)
    }

    /**
     * Unmounts any mounted inventory item from the page element.
     *
     * @param element Target page element to clear.
     */
    suspend fun unmountItem(element: PageElementModel) {
        val updatedElement = element.copy(inventoryItemId = null)
        albumRepository.updateElement(updatedElement)
    }
}
