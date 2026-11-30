@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PublishersRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: PublishersRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        // Inject UnconfinedTestDispatcher for immediate flow emission
        val testDispatcher = UnconfinedTestDispatcher()
        repository = PublishersRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetAllCatalogs() =
        runTest {
            var catalogs = repository.getAllPublishers().first()
            assertTrue(catalogs.isEmpty())

            repository.addPublisher("SCOTT", "Scott Standard Postage Stamp Catalogue")

            catalogs = repository.getAllPublishers().first()
            assertEquals(1, catalogs.size)
            assertEquals("SCOTT", catalogs[0].code)
            assertEquals("Scott Standard Postage Stamp Catalogue", catalogs[0].name)
        }

    @Test
    fun testUpdatePublisher() =
        runTest {
            repository.addPublisher("YVERT", "Yvert et Tellier")
            var catalog = repository.getAllPublishers().first()[0]

            repository.updatePublisher(catalog.id, "YVERT", "Yvert & Tellier Updated")

            catalog = repository.getAllPublishers().first()[0]
            assertEquals("Yvert & Tellier Updated", catalog.name)
        }

    @Test
    fun testDeletePublisher() =
        runTest {
            repository.addPublisher("SG", "Stanley Gibbons")
            val catalog = repository.getAllPublishers().first()[0]

            repository.deletePublisher(catalog.id)

            val catalogs = repository.getAllPublishers().first()
            assertTrue(catalogs.isEmpty())
        }

    @Test
    fun testGetAllPublishersList() =
        runTest {
            repository.addPublisher("SCOTT", "Scott Standard")
            repository.addPublisher("MICHEL", "Michel")

            val list = repository.getAllPublishersList()
            assertEquals(2, list.size)
            assertTrue(list.any { it.code == "SCOTT" })
            assertTrue(list.any { it.code == "MICHEL" })
        }

    @Test
    fun testInsertAndDeletePublisherCodes() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "item1",
                category_id = "cat1",
                country_id = null,
                title = "Test Item",
                issue_year = 2020,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "t1",
                details = "{}",
            )

            repository.addPublisher("SG", "Stanley Gibbons")
            val pub = repository.getAllPublishersList().first { it.code == "SG" }

            repository.insertPublisherCode("item1", pub.id, "SG 100")

            var count = database.collectiblesQueries.countReferenceItems(pub.id).executeAsOne()
            assertEquals(1L, count)

            repository.deletePublisherCode("item1", pub.id)
            count = database.collectiblesQueries.countReferenceItems(pub.id).executeAsOne()
            assertEquals(0L, count)

            repository.insertPublisherCode("item1", pub.id, "SG 200")
            repository.deletePublisherCodesForItem("item1")
            count = database.collectiblesQueries.countReferenceItems(pub.id).executeAsOne()
            assertEquals(0L, count)
        }

    @Test
    fun testGetPublisherSummaryById() =
        runTest {
            repository.addPublisher("SG", "Stanley Gibbons")
            val pub = repository.getAllPublishersList().first { it.code == "SG" }

            val summary = repository.getPublisherSummaryById(pub.id).first()
            assertEquals(pub.id, summary?.id)
            assertEquals("SG", summary?.code)
        }

    @Test
    fun testPricingCatalogFlagInAddAndUpdate() =
        runTest {
            repository.addPublisher("SCOTT", "Scott Publishing", isPricingCatalog = true)
            repository.addPublisher("COL", "Colnect", isPricingCatalog = false)

            val publishers = repository.getAllPublishersList()
            val scott = publishers.first { it.code == "SCOTT" }
            val colnect = publishers.first { it.code == "COL" }

            assertTrue(scott.isPricingCatalog)
            assertFalse(colnect.isPricingCatalog)

            // Update Scott to false
            repository.updatePublisher(scott.id, scott.code, scott.name, isPricingCatalog = false)
            val updatedScott = repository.getAllPublishersList().first { it.id == scott.id }
            assertFalse(updatedScott.isPricingCatalog)
        }

    @Test
    fun testGetPricingPublishersFiltersCorrectly() =
        runTest {
            repository.addPublisher("MICHEL", "Michel", isPricingCatalog = true)
            repository.addPublisher("COL", "Colnect", isPricingCatalog = false)

            val pricingList = repository.getPricingPublishersList()
            assertEquals(1, pricingList.size)
            assertEquals("MICHEL", pricingList[0].code)

            val pricingFlowList = repository.getPricingPublishers().first()
            assertEquals(1, pricingFlowList.size)
            assertEquals("MICHEL", pricingFlowList[0].code)
        }

    @Test
    fun testGetOrCreatePublisherColnectDefaultsToFalse() =
        runTest {
            val colId = repository.getOrCreatePublisher("Col", "Colnect")
            val pub = repository.getAllPublishersList().first { it.id == colId }
            assertFalse(pub.isPricingCatalog)

            val sgId = repository.getOrCreatePublisher("SG", "Stanley Gibbons")
            val sgPub = repository.getAllPublishersList().first { it.id == sgId }
            assertTrue(sgPub.isPricingCatalog)
        }
}
