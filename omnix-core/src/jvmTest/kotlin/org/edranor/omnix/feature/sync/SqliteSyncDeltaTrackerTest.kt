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

package org.edranor.omnix.feature.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.sync.data.SqliteSyncDeltaTracker
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqliteSyncDeltaTrackerTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var tracker: SqliteSyncDeltaTracker

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        tracker = SqliteSyncDeltaTracker(database)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testRecordAndBuildPayload() {
        assertEquals(0L, tracker.getPendingCount())

        val item =
            InventoryItemModel(
                id = "inv_delta_1",
                referenceItemId = "ref_1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                acquisitionDate = "2026-10-21",
                acquisitionDateNum = 20261021L,
                acquiredFrom = "Table 1",
                financialDetails =
                    FinancialDetails(
                        currency = "USD",
                        purchasePrice = 75.0,
                    ),
            )

        tracker.recordInventoryItem(item, isUpdate = false)
        assertEquals(1L, tracker.getPendingCount())

        tracker.recordInventoryItemImage(
            id = "img_delta_1",
            inventoryItemId = "inv_delta_1",
            imageHash = "hash123",
            base64Data = "base64bytes",
            originalFilename = "photo.jpg",
            caption = "Photo caption",
            isPrimary = 1L,
            sortOrder = 0L,
        )
        assertEquals(2L, tracker.getPendingCount())

        tracker.recordNote(
            id = "note_delta_1",
            noteDate = "2026-10-21",
            noteDateNum = 20261021L,
            title = "Field note",
            content = "Purchased in mint never hinged condition",
            referenceItemId = "ref_1",
        )
        assertEquals(3L, tracker.getPendingCount())

        val payload = tracker.buildPayload(deviceId = "Pixel-9", token = "token_abc")
        assertEquals("Pixel-9", payload.deviceId)
        assertEquals("token_abc", payload.token)
        assertEquals(1, payload.inventoryAdditions.size)
        assertEquals("inv_delta_1", payload.inventoryAdditions.first().id)
        assertEquals(1, payload.financials.size)
        assertEquals(75.0, payload.financials.first().purchasePrice)
        assertEquals(1, payload.itemImages.size)
        assertEquals(1, payload.newImages.size)
        assertEquals(1, payload.notes.size)
        assertEquals(3, payload.rawDeltas.size)

        // Clear all deltas
        tracker.clearAllDeltas()
        assertEquals(0L, tracker.getPendingCount())
        val emptyPayload = tracker.buildPayload()
        assertTrue(emptyPayload.inventoryAdditions.isEmpty())
        assertTrue(emptyPayload.itemImages.isEmpty())
        assertTrue(emptyPayload.notes.isEmpty())
    }

    @Test
    fun testRecordInventoryItemWithLocation() {
        val item =
            InventoryItemModel(
                id = "inv_loc_1",
                referenceItemId = "ref_1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                locationQuantities =
                    listOf(
                        InventoryItemLocationQuantityModel(
                            locationId = "loc_acq_box",
                            locationName = "New Acquisitions",
                            quantity = 1,
                        ),
                    ),
            )

        tracker.recordInventoryItem(item, isUpdate = false)
        assertEquals(1L, tracker.getPendingCount())

        val payload = tracker.buildPayload(deviceId = "Tablet", token = null)
        assertEquals(1, payload.locations.size)
        val loc = payload.locations.first()
        assertEquals("inv_loc_1", loc.inventoryItemId)
        assertEquals("loc_acq_box", loc.locationId)
        assertEquals("New Acquisitions", loc.locationName)
        assertEquals(1L, loc.quantity)
    }
}
