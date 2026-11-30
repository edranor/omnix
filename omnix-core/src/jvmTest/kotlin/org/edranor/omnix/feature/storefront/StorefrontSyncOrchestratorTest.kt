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

package org.edranor.omnix.feature.storefront

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.InquiryDetails
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.SaleDetails
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.feature.storefront.domain.SyncEvent
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StorefrontSyncOrchestratorTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var storefrontRepository: StorefrontRepositoryImpl
    private lateinit var settingsRepository: SettingsRepository
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        database = OmnixDatabase(driver)
        database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.3, 0L)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        storefrontRepository = StorefrontRepositoryImpl(database, testDispatcher)
        settingsRepository = SettingsRepository(MapSettings())
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testReconcileItemSoldTransitionsInventoryAndFinancials() =
        runTest(testDispatcher) {
            // 1. Seed Reference Item & Inventory Item in FOR_SALE status
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_sov_1902",
                category_id = null,
                country_id = null,
                title = "1902 Sovereign",
                issue_year = 1902L,
                issue_date = null,
                issue_date_num = null,
                face_value = "1 Sovereign",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val invItem =
                InventoryItemModel(
                    id = "inv_sov_01",
                    referenceItemId = "ref_sov_1902",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            purchasePrice = 380.0,
                            currency = "GBP",
                        ),
                )
            inventoryRepository.insertInventoryItem(invItem)

            // Seed Storefront listing
            val listing =
                InventoryItemStorefrontModel(
                    inventoryItemId = "inv_sov_01",
                    storefrontListingId = "lst_01J9TEST",
                    targetChannel = StorefrontTargetChannel.EBAY,
                    externalListingId = "123456789012",
                    listingStatus = StorefrontListingStatus.ACTIVE,
                    askingPrice = 485.0,
                    currency = "GBP",
                )
            storefrontRepository.saveStorefrontListing(listing)

            val orchestrator =
                StorefrontSyncOrchestrator(
                    apiClient = StorefrontApiClient(),
                    storefrontRepository = storefrontRepository,
                    inventoryRepository = inventoryRepository,
                    settingsRepository = settingsRepository,
                    database = database,
                    coroutineScope = testScope,
                    dispatcher = testDispatcher,
                )

            // 2. Dispatch ITEM_SOLD sync event
            val soldEvent =
                SyncEvent(
                    eventId = "evt_01J90042",
                    timestamp = "2026-10-30T14:22:10Z",
                    type = "ITEM_SOLD",
                    inventoryItemId = "inv_sov_01",
                    channel = "ebay",
                    externalListingId = "123456789012",
                    saleDetails =
                        SaleDetails(
                            soldPrice = 470.0,
                            currency = "GBP",
                            buyerHandle = "numis_collector_uk",
                            externalOrderId = "22-98765-43210",
                            notes = "Sold via Best Offer",
                        ),
                )

            orchestrator.reconcileEvent(soldEvent)

            // 3. Verify local inventory item transitioned to SOLD with sales details
            val updatedItem = inventoryRepository.getInventoryItemById("inv_sov_01").first()
            assertNotNull(updatedItem)
            assertEquals(InventoryStatus.SOLD, updatedItem.status)
            assertEquals("2026-10-30", updatedItem.soldDate)
            assertEquals(20261030L, updatedItem.soldDateNum)
            assertEquals("numis_collector_uk", updatedItem.soldTo)

            assertNotNull(updatedItem.financialDetails)
            assertEquals(470.0, updatedItem.financialDetails!!.soldPrice)
            assertEquals("GBP", updatedItem.financialDetails!!.currency)

            // 4. Verify storefront listing status updated to SOLD
            val updatedListing = storefrontRepository.getStorefrontListing("inv_sov_01").first()
            assertNotNull(updatedListing)
            assertEquals(StorefrontListingStatus.SOLD, updatedListing.listingStatus)
            assertEquals("2026-10-30T14:22:10Z", updatedListing.lastSyncedAt)
        }

    @Test
    fun testReconcileInquiryReceivedAppendsItemNote() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_sov_1902",
                category_id = null,
                country_id = null,
                title = "1902 Sovereign",
                issue_year = 1902L,
                issue_date = null,
                issue_date_num = null,
                face_value = "1 Sovereign",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            val invItem =
                InventoryItemModel(
                    id = "inv_sov_02",
                    referenceItemId = "ref_sov_1902",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)

            val orchestrator =
                StorefrontSyncOrchestrator(
                    apiClient = StorefrontApiClient(),
                    storefrontRepository = storefrontRepository,
                    inventoryRepository = inventoryRepository,
                    settingsRepository = settingsRepository,
                    database = database,
                    coroutineScope = testScope,
                    dispatcher = testDispatcher,
                )

            val inquiryEvent =
                SyncEvent(
                    eventId = "evt_01J90045",
                    timestamp = "2026-10-30T15:05:00Z",
                    type = "INQUIRY_RECEIVED",
                    inventoryItemId = "inv_sov_02",
                    channel = "showcase",
                    inquiryDetails =
                        InquiryDetails(
                            senderName = "Arthur Pendelton",
                            senderEmail = "arthur@example.co.uk",
                            message = "Would you accept £450 cash at the London Coin Fair?",
                        ),
                )

            orchestrator.reconcileEvent(inquiryEvent)

            val notes = database.itemNotesQueries.getNotesForInventoryItem("inv_sov_02").executeAsList()
            assertEquals(1, notes.size)
            val note = notes.first()
            assertEquals("Storefront Inquiry: Arthur Pendelton", note.title)
            assertTrue(note.content.contains("arthur@example.co.uk"))
            assertTrue(note.content.contains("Would you accept £450 cash"))
        }

    @Test
    fun testReconcileListingErrorUpdatesStorefrontStatus() =
        runTest(testDispatcher) {
            val invItem =
                InventoryItemModel(
                    id = "inv_err_01",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)

            val listing =
                InventoryItemStorefrontModel(
                    inventoryItemId = "inv_err_01",
                    storefrontListingId = "lst_01J9ERR",
                    targetChannel = StorefrontTargetChannel.EBAY,
                    listingStatus = StorefrontListingStatus.ACTIVE,
                )
            storefrontRepository.saveStorefrontListing(listing)

            val orchestrator =
                StorefrontSyncOrchestrator(
                    apiClient = StorefrontApiClient(),
                    storefrontRepository = storefrontRepository,
                    inventoryRepository = inventoryRepository,
                    settingsRepository = settingsRepository,
                    database = database,
                    coroutineScope = testScope,
                    dispatcher = testDispatcher,
                )

            val errorEvent =
                SyncEvent(
                    eventId = "evt_01J90099",
                    timestamp = "2026-10-30T16:00:00Z",
                    type = "LISTING_ERROR",
                    inventoryItemId = "inv_err_01",
                    error = "eBay error 21919188: User-defined policy error",
                )

            orchestrator.reconcileEvent(errorEvent)

            val updatedListing = storefrontRepository.getStorefrontListing("inv_err_01").first()
            assertNotNull(updatedListing)
            assertEquals(StorefrontListingStatus.ERROR, updatedListing.listingStatus)
            assertEquals("eBay error 21919188: User-defined policy error", updatedListing.lastErrorMessage)
        }

    @Test
    fun testReconcileItemReservedUpdatesStorefrontAndInventoryStatus() =
        runTest(testDispatcher) {
            val invItem =
                InventoryItemModel(
                    id = "inv_res_01",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)

            val listing =
                InventoryItemStorefrontModel(
                    inventoryItemId = "inv_res_01",
                    storefrontListingId = "lst_01J9RES",
                    targetChannel = StorefrontTargetChannel.DIRECT,
                    listingStatus = StorefrontListingStatus.ACTIVE,
                )
            storefrontRepository.saveStorefrontListing(listing)

            val orchestrator =
                StorefrontSyncOrchestrator(
                    apiClient = StorefrontApiClient(),
                    storefrontRepository = storefrontRepository,
                    inventoryRepository = inventoryRepository,
                    settingsRepository = settingsRepository,
                    database = database,
                    coroutineScope = testScope,
                    dispatcher = testDispatcher,
                )

            val reservedEvent =
                SyncEvent(
                    eventId = "evt_01J90077",
                    timestamp = "2026-10-30T17:00:00Z",
                    type = "ITEM_RESERVED",
                    inventoryItemId = "inv_res_01",
                )

            orchestrator.reconcileEvent(reservedEvent)

            val updatedListing = storefrontRepository.getStorefrontListing("inv_res_01").first()
            assertNotNull(updatedListing)
            assertEquals(StorefrontListingStatus.RESERVED, updatedListing.listingStatus)

            val updatedInv = inventoryRepository.getInventoryItemById("inv_res_01").first()
            assertNotNull(updatedInv)
            assertEquals(InventoryStatus.RESERVED, updatedInv.status)
        }
}
