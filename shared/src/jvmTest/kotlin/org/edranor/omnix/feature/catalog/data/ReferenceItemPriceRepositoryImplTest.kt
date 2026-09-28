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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
open class ReferenceItemPriceRepositoryImplTest {
    protected lateinit var database: OmnixDatabase
    protected lateinit var repository: ReferenceItemPriceRepositoryImpl
    protected val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
        repository = ReferenceItemPriceRepositoryImpl(database, testDispatcher)

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertPublisher("pub_scott", "SC", "Scott", 1L)
        database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
        database.collectiblesQueries.insertCondition("MNH", "Mint Never Hinged", "cat1")
        database.collectiblesQueries.insertCondition("USED", "Used", "cat1")
        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
        database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 0.79, 0L)

        database.collectiblesQueries.insertReferenceItem(
            id = "item_1",
            category_id = "cat1",
            country_id = null,
            title = "Penny Black",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
    }

    @Test
    fun testSaveAndGetPriceHistoryWithDetails() =
        runTest(testDispatcher) {
            val price =
                ReferenceItemPriceModel(
                    id = "price_1",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024-05-20",
                    price = 15.50,
                    currency = "USD",
                    priceType = "CATALOG",
                    sourceNotes = "2024 Scott Volume 1",
                )

            repository.saveReferenceItemPrice(price)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)

            val record = history[0]
            assertEquals("price_1", record.id)
            assertEquals("item_1", record.referenceItemId)
            assertEquals("pub_scott", record.publisherId)
            assertEquals("Scott", record.publisherName)
            assertEquals(1L, record.conditionId)
            assertEquals("MNH", record.conditionCode)
            assertEquals("Mint Never Hinged", record.conditionDescription)
            assertEquals("2024-05-20", record.priceDate)
            assertEquals(20240520L, record.priceDateNum)
            assertEquals(15.50, record.price)
            assertEquals("USD", record.currency)
            assertEquals("CATALOG", record.priceType)
            assertEquals("2024 Scott Volume 1", record.sourceNotes)
            assertNotNull(record.createdAt)
        }

    @Test
    fun testYearOnlyDateNormalization() =
        runTest(testDispatcher) {
            val price =
                ReferenceItemPriceModel(
                    id = "price_year",
                    referenceItemId = "item_1",
                    publisherId = "pub_sg",
                    conditionId = 2L,
                    priceDate = "2024",
                    price = 45.0,
                    currency = "GBP",
                    priceType = "CATALOG",
                )

            repository.saveReferenceItemPrice(price)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)
            assertEquals("2024", history[0].priceDate)
            assertEquals(20240101L, history[0].priceDateNum)
            assertEquals("Stanley Gibbons", history[0].publisherName)
            assertEquals("USED", history[0].conditionCode)
        }

    @Test
    fun testDateParsingEdgeCases() {
        assertEquals(20240101L, repository.parseDateNum("2024"))
        assertEquals(20240515L, repository.parseDateNum("2024-05-15"))
        assertEquals(20240515L, repository.parseDateNum("20240515"))
        assertEquals(20240515L, repository.parseDateNum("2024/05/15"))
        assertEquals(20240515L, repository.parseDateNum("2024.05.15"))
        assertEquals(20240501L, repository.parseDateNum("2024-5-1"))
        assertEquals(20240115L, repository.parseDateNum("2024-1-15"))
        assertEquals(20240501L, repository.parseDateNum("2024-05-1"))
        assertEquals(20240601L, repository.parseDateNum("2024-06"))
        assertEquals(20240601L, repository.parseDateNum("202406"))
        assertEquals(18400506L, repository.parseDateNum("1840-05-06"))
        assertEquals(17500101L, repository.parseDateNum("1750"))
        assertNull(repository.parseDateNum("invalid"))
        assertNull(repository.parseDateNum(""))
        assertNull(repository.parseDateNum("   "))
        assertNull(repository.parseDateNum("999"))
        assertNull(repository.parseDateNum("10000"))
        assertNull(repository.parseDateNum("100000000"))
        assertNull(repository.parseDateNum("20"))
        assertNull(repository.parseDateNum("202"))
    }

    @Test
    fun testUpdatePrice() =
        runTest(testDispatcher) {
            val initial =
                ReferenceItemPriceModel(
                    id = "price_upd",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024",
                    price = 10.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(initial)

            val updated = initial.copy(price = 25.0, sourceNotes = "Revised price")
            repository.saveReferenceItemPrice(updated)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)
            assertEquals(25.0, history[0].price)
            assertEquals("Revised price", history[0].sourceNotes)
        }

    @Test
    fun testDeletePrice() =
        runTest(testDispatcher) {
            val price =
                ReferenceItemPriceModel(
                    id = "price_del",
                    referenceItemId = "item_1",
                    priceDate = "2024",
                    price = 12.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(price)
            assertEquals(1, repository.getPriceHistoryForReferenceItem("item_1").first().size)

            repository.deleteReferenceItemPrice("price_del")
            assertEquals(0, repository.getPriceHistoryForReferenceItem("item_1").first().size)
        }

    @Test
    fun testBlankIdGeneratesUuid() =
        runTest(testDispatcher) {
            val price =
                ReferenceItemPriceModel(
                    id = "",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024",
                    price = 99.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(price)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)
            assertTrue(history[0].id.isNotBlank())
            assertEquals(99.0, history[0].price)
        }

    @Test
    fun testConflictResolutionInsertOrReplace() =
        runTest(testDispatcher) {
            val price1 =
                ReferenceItemPriceModel(
                    id = "p_first",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024",
                    price = 30.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(price1)

            // Insert another price with the same unique key: item_1, pub_scott, condition 1, date 2024
            val price2 =
                ReferenceItemPriceModel(
                    id = "p_second",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024",
                    price = 45.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(price2)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)
            assertEquals(45.0, history[0].price)
        }

    @Test
    fun testNullPublisherAndCondition() =
        runTest(testDispatcher) {
            val price =
                ReferenceItemPriceModel(
                    id = "p_general",
                    referenceItemId = "item_1",
                    publisherId = null,
                    conditionId = null,
                    priceDate = "2024",
                    price = 20.0,
                    currency = "USD",
                )
            repository.saveReferenceItemPrice(price)

            val history = repository.getPriceHistoryForReferenceItem("item_1").first()
            assertEquals(1, history.size)
            assertNull(history[0].publisherId)
            assertNull(history[0].publisherName)
            assertNull(history[0].conditionId)
            assertNull(history[0].conditionCode)
            assertEquals(20.0, history[0].price)
        }

    @Test
    fun testCascadingLatestPriceView() =
        runTest(testDispatcher) {
            val olderPrice =
                ReferenceItemPriceModel(
                    id = "p_old",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2022-01-01",
                    price = 50.0,
                    currency = "USD",
                )
            val newerPrice =
                ReferenceItemPriceModel(
                    id = "p_new",
                    referenceItemId = "item_1",
                    publisherId = "pub_scott",
                    conditionId = 1L,
                    priceDate = "2024-01-01",
                    price = 75.0,
                    currency = "USD",
                )

            repository.saveReferenceItemPrice(olderPrice)
            repository.saveReferenceItemPrice(newerPrice)

            val latestView = database.collectiblesQueries.getLatestPriceForReferenceItem("item_1").executeAsOne()
            assertEquals(75.0, latestView.price)
            assertEquals("2024-01-01", latestView.price_date)
            assertEquals(20240101L, latestView.price_date_num)
        }
}
