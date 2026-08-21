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

package org.edranor.omnix.feature.inventory.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InventoryItemModelTest {
    @Test
    fun testInventoryItemDetailsModelProperties() {
        val inventoryItem =
            InventoryItemModel(
                id = "inv1",
                referenceItemId = "ref1",
                conditionId = null,
                status = InventoryStatus.WANTED,
                purchasePrice = 99.99,
                acquisitionDate = "2024-05-01",
                customAttributes = "{}",
                locationQuantities =
                    listOf(
                        InventoryItemLocationQuantityModel("loc1", "Box A", 5),
                        InventoryItemLocationQuantityModel("loc2", null, 3),
                    ),
            )

        val detailsModel =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = null,
            )

        assertEquals("inv1", detailsModel.id)
        assertEquals("WANTED", detailsModel.inventoryStatus)
        assertEquals(99.99, detailsModel.purchasePrice)
        assertEquals("2024-05-01", detailsModel.acquisitionDate)
        assertEquals(8, detailsModel.inventoryQuantity)
        assertEquals("Box A, loc2", detailsModel.locationSummaries)
    }

    @Test
    fun testInventoryItemDetailsModelEmptyLocations() {
        val inventoryItem =
            InventoryItemModel(
                id = "inv2",
                referenceItemId = null,
                conditionId = null,
                status = InventoryStatus.SOLD,
                purchasePrice = null,
                acquisitionDate = null,
                customAttributes = "{}",
                locationQuantities = emptyList(),
            )

        val detailsModel =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = null,
            )

        assertEquals("inv2", detailsModel.id)
        assertEquals("SOLD", detailsModel.inventoryStatus)
        assertNull(detailsModel.purchasePrice)
        assertNull(detailsModel.acquisitionDate)
        assertNull(detailsModel.inventoryQuantity)
        assertNull(detailsModel.locationSummaries)
    }

    @Test
    fun testToDomainModel_DefaultValues() {
        val dbEntity =
            org.edranor.omnix.database.Inventory_item(
                id = "item1",
                reference_item_id = "ref1",
                condition_id = 2L,
                status = null,
                purchase_price = null,
                acquisition_date = null,
                custom_attributes = null,
                created_at = null,
            )

        val model = dbEntity.toDomainModel()

        assertEquals("item1", model.id)
        assertEquals("ref1", model.referenceItemId)
        assertEquals(2L, model.conditionId)
        assertEquals(InventoryStatus.OWNED, model.status)
        assertEquals(null, model.purchasePrice)
        assertEquals(null, model.acquisitionDate)
        assertEquals("{}", model.customAttributes)
        assertEquals(emptyList<InventoryItemLocationQuantityModel>(), model.locationQuantities)
    }

    @Test
    fun testToDomainModel_ValidStatus() {
        val dbEntity =
            org.edranor.omnix.database.Inventory_item(
                id = "item2",
                reference_item_id = null,
                condition_id = null,
                status = "WANTED",
                purchase_price = 15.50,
                acquisition_date = "2023-10-01",
                custom_attributes = "{\"notes\":\"Test\"}",
                created_at = null,
            )

        val locationQuantities =
            listOf(
                InventoryItemLocationQuantityModel("loc1", "Album 1", 2),
            )

        val model = dbEntity.toDomainModel(locationQuantities)

        assertEquals(InventoryStatus.WANTED, model.status)
        assertEquals(15.50, model.purchasePrice)
        assertEquals("2023-10-01", model.acquisitionDate)
        assertEquals("{\"notes\":\"Test\"}", model.customAttributes)
        assertEquals(1, model.locationQuantities.size)
        assertEquals("Album 1", model.locationQuantities[0].locationName)
    }
}
