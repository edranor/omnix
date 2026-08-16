package org.edranor.timbrix.feature.inventory.domain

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
}
