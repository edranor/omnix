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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.InquiryDetails
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.ListingItemDetails
import org.edranor.omnix.feature.storefront.domain.ListingPayload
import org.edranor.omnix.feature.storefront.domain.ListingPricing
import org.edranor.omnix.feature.storefront.domain.SaleDetails
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontNotification
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.feature.storefront.domain.SyncEvent
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StorefrontUserFacingFormattingTest {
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
        inventoryRepository = InventoryRepository(database, testDispatcher)
        storefrontRepository = StorefrontRepositoryImpl(database, testDispatcher)
        settingsRepository = SettingsRepository(MapSettings())
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun notificationsExcludeRawInventoryIdsAndIncludeHumanTitleAndSku() =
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
            inventoryRepository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_notif_123456789",
                    referenceItemId = "ref_sov_1902",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                ),
            )
            storefrontRepository.saveStorefrontListing(
                InventoryItemStorefrontModel(
                    inventoryItemId = "inv_notif_123456789",
                    storefrontListingId = "lst_notif_987",
                    sku = "COIN-10001",
                    targetChannel = StorefrontTargetChannel.DIRECT,
                    listingStatus = StorefrontListingStatus.ACTIVE,
                    askingPrice = 420.0,
                    currency = "GBP",
                ),
            )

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

            val notifications = mutableListOf<StorefrontNotification>()
            val collectorJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    orchestrator.notifications.collect { notifications.add(it) }
                }

            orchestrator.reconcileEvent(
                SyncEvent(
                    eventId = "evt_sold_1",
                    timestamp = "2026-11-13T10:00:00Z",
                    type = "ITEM_SOLD",
                    inventoryItemId = "inv_notif_123456789",
                    channel = "direct",
                    saleDetails = SaleDetails(soldPrice = 420.0, currency = "GBP"),
                ),
            )
            orchestrator.reconcileEvent(
                SyncEvent(
                    eventId = "evt_inq_1",
                    timestamp = "2026-11-13T10:01:00Z",
                    type = "INQUIRY_RECEIVED",
                    inventoryItemId = "inv_notif_123456789",
                    channel = "direct",
                    inquiryDetails = InquiryDetails(senderName = "Alice", message = "Available?"),
                ),
            )
            orchestrator.reconcileEvent(
                SyncEvent(
                    eventId = "evt_err_1",
                    timestamp = "2026-11-13T10:02:00Z",
                    type = "LISTING_ERROR",
                    inventoryItemId = "inv_notif_123456789",
                    error = "Missing photo",
                ),
            )
            orchestrator.reconcileEvent(
                SyncEvent(
                    eventId = "evt_res_1",
                    timestamp = "2026-11-13T10:03:00Z",
                    type = "ITEM_RESERVED",
                    inventoryItemId = "inv_notif_123456789",
                ),
            )
            collectorJob.cancel()

            assertEquals(4, notifications.size)
            for (notification in notifications) {
                assertTrue(
                    notification.message.contains("1902 Sovereign (COIN-10001)"),
                    "Expected human title and SKU in '${notification.message}'",
                )
                assertFalse(
                    notification.message.contains("inv_"),
                    "Unexpected raw inventory ID in '${notification.message}'",
                )
            }
        }

    @Test
    fun unreachablePublishFailureUsesHumanTitleAndSkuInsteadOfInventoryId() =
        runTest(testDispatcher) {
            val client = StorefrontApiClient()
            val payload =
                ListingPayload(
                    inventoryItemId = "inv_secret_999",
                    targetChannel = "DIRECT",
                    pricing = ListingPricing(askingPrice = 50.0, currency = "GBP"),
                    item = ListingItemDetails(title = "1902 Sovereign", sku = "COIN-10001"),
                    sku = "COIN-10001",
                )

            val result = client.publishListing(baseUrl = "", token = "tok", payload = payload, alternateUrl = null)
            assertTrue(result.isFailure)
            val message = result.exceptionOrNull()?.message.orEmpty()
            assertTrue(message.contains("1902 Sovereign (COIN-10001)"), "Actual error: $message")
            assertFalse(message.contains("inv_"), "Unexpected raw inventory ID in '$message'")
        }
}
