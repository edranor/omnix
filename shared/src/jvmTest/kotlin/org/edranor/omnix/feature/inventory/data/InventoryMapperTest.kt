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

package org.edranor.omnix.feature.inventory.data

import org.edranor.omnix.database.GetInventorySummaryForReferenceItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InventoryMapperTest {
    @Test
    fun testGetInventorySummaryForReferenceItem_toDomainModel_mapsAllFieldsCorrectly() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-101",
                condition_code = "VF",
                condition_name = "Very Fine",
                status = "OWNED",
                purchase_price = 45.0,
                acquisition_date = "2024-03-15",
                location_name = "Vault Box A",
                quantity = 3L,
                primary_image_hash = "hash-abc-123",
                image_count = 5L,
                custom_attributes = """{"grade_notes":"Superb centering"}""",
                current_value = 90.0,
                acquired_from = "Heritage Auctions",
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = 45.0,
            )

        val model = entity.toDomainModel()

        assertEquals("inv-101", model.id)
        assertEquals("VF", model.conditionCode)
        assertEquals("Very Fine", model.conditionName)
        assertEquals("OWNED", model.status)
        assertEquals(45.0, model.purchasePrice)
        assertEquals("2024-03-15", model.acquisitionDate)
        assertEquals("Vault Box A", model.locationName)
        assertEquals(3.0, model.quantity)
        assertEquals("hash-abc-123", model.primaryImageHash)
        assertEquals(5L, model.imageCount)
        assertEquals("""{"grade_notes":"Superb centering"}""", model.customAttributes)
        assertEquals(90.0, model.currentValue)
        assertEquals("Heritage Auctions", model.acquiredFrom)
        assertNull(model.soldPrice)
        assertNull(model.soldDate)
        assertNull(model.dispositionNotes)
        assertNull(model.realizedGainLoss)
        assertEquals(45.0, model.unrealizedGainLoss)
    }

    @Test
    fun testGetInventorySummaryForReferenceItem_toDomainModel_blankPrimaryImageHashTreatedAsNull() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-102",
                condition_code = null,
                condition_name = null,
                status = null,
                purchase_price = null,
                acquisition_date = null,
                location_name = null,
                quantity = null,
                primary_image_hash = "   ",
                image_count = 0L,
                custom_attributes = null,
                current_value = null,
                acquired_from = null,
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = null,
            )

        val model = entity.toDomainModel()

        assertEquals("inv-102", model.id)
        assertNull(model.conditionCode)
        assertNull(model.conditionName)
        assertNull(model.primaryImageHash)
        assertEquals(0L, model.imageCount)
        assertNull(model.customAttributes)
    }
}
