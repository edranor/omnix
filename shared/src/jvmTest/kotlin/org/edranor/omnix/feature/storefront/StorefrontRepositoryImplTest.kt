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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class StorefrontRepositoryImplTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: StorefrontRepositoryImpl

    @Before
    fun setUp() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
        repository = StorefrontRepositoryImpl(database, Dispatchers.IO)

        database.collectiblesQueries.insertReferenceItem(
            id = "ref_1",
            data_source_id = null,
            data_source_item_id = null,
            category_id = null,
            country_id = null,
            title = "Test Coin",
            issue_year = 1967L,
            issue_date = null,
            issue_date_num = null,
            face_value = "1 Dollar",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
        for (i in 1..3) {
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_$i",
                reference_item_id = "ref_1",
                condition_id = null,
                status = "FOR_SALE",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
        }
    }

    @Test
    fun saveStorefrontListingsBatchesMultipleRowsAndHandlesEmptyList() =
        runTest {
            repository.saveStorefrontListings(emptyList())

            val listings =
                listOf(
                    InventoryItemStorefrontModel(
                        inventoryItemId = "inv_1",
                        storefrontListingId = "lst_1",
                        targetChannel = StorefrontTargetChannel.DIRECT,
                        listingStatus = StorefrontListingStatus.SOLD,
                        sku = "COIN-20001",
                        askingPrice = 10.0,
                        currency = "GBP",
                    ),
                    InventoryItemStorefrontModel(
                        inventoryItemId = "inv_2",
                        storefrontListingId = "lst_2",
                        targetChannel = StorefrontTargetChannel.DIRECT,
                        listingStatus = StorefrontListingStatus.SOLD,
                        sku = "COIN-20002",
                        askingPrice = 20.0,
                        currency = "GBP",
                    ),
                )

            repository.saveStorefrontListings(listings)

            val saved1 = repository.getStorefrontListingBySku("COIN-20001")
            val saved2 = repository.getStorefrontListingBySku("COIN-20002")
            assertNotNull(saved1)
            assertNotNull(saved2)
            assertEquals("inv_1", saved1.inventoryItemId)
            assertEquals("lst_1", saved1.storefrontListingId)
            assertEquals("inv_2", saved2.inventoryItemId)
            assertEquals("lst_2", saved2.storefrontListingId)
        }

    @Test
    fun multipleListingsWithNullSkuCanCoexist() =
        runTest {
            repository.saveStorefrontListings(
                listOf(
                    InventoryItemStorefrontModel(
                        inventoryItemId = "inv_1",
                        storefrontListingId = "lst_no_sku_1",
                        sku = null,
                    ),
                    InventoryItemStorefrontModel(
                        inventoryItemId = "inv_2",
                        storefrontListingId = "lst_no_sku_2",
                        sku = null,
                    ),
                ),
            )
            assertNotNull(repository.getStorefrontListingSync("inv_1"))
            assertNotNull(repository.getStorefrontListingSync("inv_2"))
        }

    @Test
    fun saveStorefrontListingsHandlesMoreThan500RowsAcrossChunks() =
        runTest {
            val total = 505
            database.collectiblesQueries.transaction {
                for (i in 4..total) {
                    database.collectiblesQueries.insertInventoryItem(
                        id = "inv_$i",
                        reference_item_id = "ref_1",
                        condition_id = null,
                        status = "FOR_SALE",
                        custom_attributes = "{}",
                        acquisition_date = null,
                        acquisition_date_num = null,
                        acquired_from = null,
                        sold_date = null,
                        sold_date_num = null,
                        sold_to = null,
                        disposition_notes = null,
                    )
                }
            }

            val listings =
                (1..total).map { i ->
                    InventoryItemStorefrontModel(
                        inventoryItemId = "inv_$i",
                        storefrontListingId = "lst_$i",
                        targetChannel = StorefrontTargetChannel.DIRECT,
                        listingStatus = StorefrontListingStatus.SOLD,
                        sku = "COIN-BULK-$i",
                        askingPrice = i.toDouble(),
                        currency = "GBP",
                    )
                }

            repository.saveStorefrontListings(listings)

            assertEquals("inv_1", repository.getStorefrontListingBySku("COIN-BULK-1")?.inventoryItemId)
            assertEquals("inv_500", repository.getStorefrontListingBySku("COIN-BULK-500")?.inventoryItemId)
            assertEquals("inv_501", repository.getStorefrontListingBySku("COIN-BULK-501")?.inventoryItemId)
            assertEquals("inv_505", repository.getStorefrontListingBySku("COIN-BULK-505")?.inventoryItemId)
        }
}
