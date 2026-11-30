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

package org.edranor.omnix.core.warehouse

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.util.sha256
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalWarehouseEngineTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var engine: LocalWarehouseEngine

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        database = OmnixDatabase(driver)
        val settingsRepo = SettingsRepository(MapSettings())
        engine =
            LocalWarehouseEngine(
                database = database,
                driver = driver,
                settingsRepository = settingsRepo,
                databaseNameProvider = { "test_warehouse.db" },
            )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `health and capabilities reflect open and closed lifecycle`() =
        runTest {
            engine.open()
            val health = engine.health()
            assertTrue(health.isHealthy)
            assertEquals(WarehouseMode.LOCAL, health.mode)
            assertEquals("test_warehouse.db", health.databaseName)
            assertEquals(OmnixDatabase.Schema.version, health.schemaVersion)

            val caps = engine.capabilities()
            assertEquals(WarehouseMode.LOCAL, caps.mode)
            assertTrue(caps.supportsLocalFilePaths)
            assertTrue(caps.supportsDirectSqliteAccess)
            assertFalse(caps.supportsMultiWarehouse)

            engine.close()
            val closedHealth = engine.health()
            assertFalse(closedHealth.isHealthy)
            assertEquals("Engine closed", closedHealth.message)
        }

    @Test
    fun `image repository retrieves blob by content-addressed sha256 hash`() =
        runTest {
            val catId = engine.referenceData.categories.ensureCategoryExists("stamps", "Stamps")
            engine.catalog.referenceItems.insertReferenceItem(
                ReferenceItemModel(
                    id = "ref_hash_1",
                    categoryId = CategoryId(catId),
                    title = "Penny Black",
                ),
            )
            val bytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            val expectedHash = bytes.sha256()

            engine.catalog.images.insertImage(
                itemId = "ref_hash_1",
                imageData = bytes,
                originalFilename = "penny_black.png",
            )

            val fetched = engine.catalog.images.getImageBlobByHash(expectedHash)
            assertNotNull(fetched)
            assertContentEquals(bytes, fetched)
            assertNull(engine.catalog.images.getImageBlobByHash("nonexistent_hash"))
        }

    @Test
    fun `async conditions and storefront repository contracts work through warehouse ports`() =
        runTest {
            val catId = engine.referenceData.categories.ensureCategoryExists("coins", "Coins")
            engine.referenceData.conditions.addCondition("TEST_PF70", "Proof 70", catId)
            val conditions = engine.referenceData.conditions.getAllConditions().first()
            val unc = conditions.firstOrNull { it.code == "TEST_PF70" }
            assertNotNull(unc)
            assertEquals(0L, engine.referenceData.conditions.countConditionItems(unc.id))

            engine.catalog.referenceItems.insertReferenceItem(
                ReferenceItemModel(
                    id = "ref_coin_1",
                    categoryId = CategoryId(catId),
                    title = "1921 Morgan Dollar",
                ),
            )
            engine.inventory.inventory.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_coin_1",
                    referenceItemId = "ref_coin_1",
                    conditionId = unc.id,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                ),
            )

            val listing =
                InventoryItemStorefrontModel(
                    inventoryItemId = "inv_coin_1",
                    targetChannel = StorefrontTargetChannel.DIRECT,
                    listingStatus = StorefrontListingStatus.ACTIVE,
                    sku = "COIN-10001",
                    askingPrice = 45.0,
                    currency = "GBP",
                )
            engine.storefront.storefront.saveStorefrontListing(listing)

            val byInvId = engine.storefront.storefront.getStorefrontListingSync("inv_coin_1")
            assertNotNull(byInvId)
            assertEquals("COIN-10001", byInvId.sku)

            val bySku = engine.storefront.storefront.getStorefrontListingBySku("COIN-10001")
            assertNotNull(bySku)
            assertEquals("inv_coin_1", bySku.inventoryItemId)
        }
}
