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
import org.edranor.omnix.core.eventbus.DefaultAppEventBus
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.sync.domain.InventoryFinancialSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemImageSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemLocationSyncDto
import org.edranor.omnix.feature.sync.domain.InventoryItemSyncDto
import org.edranor.omnix.feature.sync.domain.SyncDeltaPayload
import org.edranor.omnix.feature.sync.domain.SyncImageDto
import org.edranor.omnix.feature.sync.domain.SyncMergeEngine
import org.edranor.omnix.feature.sync.domain.SyncNoteDto
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SyncMergeEngineTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var eventBus: DefaultAppEventBus
    private lateinit var engine: SyncMergeEngine

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        eventBus = DefaultAppEventBus()
        engine = SyncMergeEngine(database, eventBus)

        // Seed a sample reference item for foreign key association
        database.collectiblesQueries.insertReferenceItem(
            id = "ref_test_101",
            data_source_id = "src1",
            data_source_item_id = "pt1",
            category_id = "cat_stamps",
            country_id = null,
            title = "Penny Black 1840",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506L,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testMergeInventoryItemAndFinancials() {
        val payload =
            SyncDeltaPayload(
                deviceId = "iPad-Field-01",
                timestamp = "2026-10-21T14:00:00Z",
                inventoryAdditions =
                    listOf(
                        InventoryItemSyncDto(
                            id = "inv_mobile_001",
                            referenceItemId = "ref_test_101",
                            conditionId = null,
                            status = "OWNED",
                            acquisitionDate = "2026-10-21",
                            acquisitionDateNum = 20261021L,
                            acquiredFrom = "Dealer Table 4",
                            customAttributes = "{}",
                        ),
                    ),
                financials =
                    listOf(
                        InventoryFinancialSyncDto(
                            inventoryItemId = "inv_mobile_001",
                            currency = "EUR",
                            purchasePrice = 250.0,
                        ),
                    ),
            )

        val response = engine.merge(payload)
        assertTrue(response.success)
        assertEquals(2, response.mergedRecords)

        val item = database.collectiblesQueries.getInventoryItemById("inv_mobile_001").executeAsOneOrNull()
        assertNotNull(item)
        assertEquals("OWNED", item.status)
        assertEquals("Dealer Table 4", item.acquired_from)

        val fin = database.collectiblesQueries.getInventoryItemFinancial("inv_mobile_001").executeAsOneOrNull()
        assertNotNull(fin)
        assertEquals("EUR", fin.currency)
        assertEquals(250.0, fin.purchase_price)

        // Verify currency EUR was auto-provisioned
        val eur = database.collectiblesQueries.getCurrencyRateByCode("EUR").executeAsOneOrNull()
        assertNotNull(eur)
    }

    @Test
    fun testMergeSpecimenImageAndBlob() {
        val rawImageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val base64Data = Base64.encode(rawImageBytes)
        val imageHash = "hash_penny_black_specimen_01"

        val payload =
            SyncDeltaPayload(
                deviceId = "iPhone-15",
                timestamp = "2026-10-21T14:30:00Z",
                inventoryAdditions =
                    listOf(
                        InventoryItemSyncDto(
                            id = "inv_mobile_002",
                            referenceItemId = "ref_test_101",
                            status = "OWNED",
                        ),
                    ),
                newImages =
                    listOf(
                        SyncImageDto(
                            hash = imageHash,
                            base64Data = "data:image/png;base64,$base64Data",
                        ),
                    ),
                itemImages =
                    listOf(
                        InventoryItemImageSyncDto(
                            id = "img_inv_002",
                            inventoryItemId = "inv_mobile_002",
                            imageHash = imageHash,
                            caption = "Obverse scan from fair",
                            isPrimary = 1L,
                        ),
                    ),
            )

        val response = engine.merge(payload)
        assertTrue(response.success)
        assertEquals(3, response.mergedRecords)

        val blob = database.collectiblesQueries.getImageBlobById(imageHash).executeAsOneOrNull()
        assertNotNull(blob)
        assertEquals(rawImageBytes.size, blob.size)

        val itemImages = database.collectiblesQueries.getImagesForInventoryItem("inv_mobile_002").executeAsList()
        assertEquals(1, itemImages.size)
        assertEquals(imageHash, itemImages.first().image_hash)
        assertEquals("Obverse scan from fair", itemImages.first().caption)
    }

    @Test
    fun testMergeNotes() {
        val payload =
            SyncDeltaPayload(
                deviceId = "Android-Tablet",
                timestamp = "2026-10-21T15:00:00Z",
                notes =
                    listOf(
                        SyncNoteDto(
                            id = "note_ref_01",
                            referenceItemId = "ref_test_101",
                            noteDate = "2026-10-21",
                            noteDateNum = 20261021L,
                            title = "Auction observation",
                            content = "Plate 1b specimen noted with clear margins.",
                        ),
                    ),
            )

        val response = engine.merge(payload)
        assertTrue(response.success)
        assertEquals(1, response.mergedRecords)

        val notes = database.collectiblesQueries.getReferenceItemNotes("ref_test_101").executeAsList()
        assertEquals(1, notes.size)
        assertEquals("Plate 1b specimen noted with clear margins.", notes.first().content)
    }

    @Test
    fun testMergeUpdatesExistingItemStatus() {
        // First insert item as WANTED
        database.collectiblesQueries.insertInventoryItem(
            id = "inv_wanted_01",
            reference_item_id = "ref_test_101",
            condition_id = null,
            status = "WANTED",
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )

        val payload =
            SyncDeltaPayload(
                deviceId = "Phone",
                inventoryUpdates =
                    listOf(
                        InventoryItemSyncDto(
                            id = "inv_wanted_01",
                            referenceItemId = "ref_test_101",
                            status = "OWNED",
                            acquisitionDate = "2026-10-21",
                            acquisitionDateNum = 20261021L,
                            acquiredFrom = "Bourse Dealer",
                        ),
                    ),
            )

        val response = engine.merge(payload)
        assertTrue(response.success)
        assertEquals(1, response.mergedRecords)

        val item = database.collectiblesQueries.getInventoryItemById("inv_wanted_01").executeAsOneOrNull()
        assertNotNull(item)
        assertEquals("OWNED", item.status)
        assertEquals("Bourse Dealer", item.acquired_from)
    }

    @Test
    fun testMergeInventoryItemWithLocation() {
        val payload =
            SyncDeltaPayload(
                deviceId = "Phone-01",
                timestamp = "2026-10-21T15:00:00Z",
                inventoryAdditions =
                    listOf(
                        InventoryItemSyncDto(
                            id = "inv_loc_test_01",
                            referenceItemId = "ref_test_101",
                            status = "OWNED",
                        ),
                    ),
                locations =
                    listOf(
                        InventoryItemLocationSyncDto(
                            inventoryItemId = "inv_loc_test_01",
                            locationId = "loc_acq_01",
                            locationName = "New Acquisitions",
                            locationType = "Storage",
                            quantity = 1L,
                        ),
                    ),
            )

        val response = engine.merge(payload)
        assertTrue(response.success)
        assertEquals(2, response.mergedRecords)

        val locs = database.collectiblesQueries.getLocationsForInventoryItem("inv_loc_test_01").executeAsList()
        assertEquals(1, locs.size)
        assertEquals("New Acquisitions", locs.first().name)
        assertEquals(1L, locs.first().quantity)
    }
}
