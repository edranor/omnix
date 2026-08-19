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

package org.edranor.timbrix.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DatabaseQueriesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: TimbrixDatabase
    private lateinit var queries: CollectiblesQueries

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)
        queries = database.collectiblesQueries
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testSearchReferenceItemsCount() {
        queries.insertReferenceItem(
            id = "item1",
            source_id = "src1",
            source_ref = "ref1",
            category_id = "stamps",
            country_id = null,
            title = "Test Stamp 1",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            details = "{}",
        )

        val count1 =
            queries.searchReferenceItemsCount(
                categoryId = "stamps",
                query = "Stamp",
            ).executeAsOne()
        assertEquals(1, count1)

        val count2 =
            queries.searchReferenceItemsCount(
                categoryId = "stamps",
                query = "Coin",
            ).executeAsOne()
        assertEquals(0, count2)
    }

    @Test
    fun testGetMinorVariants() {
        queries.insertReferenceItem(
            id = "item_root",
            source_id = "src1",
            source_ref = "root",
            category_id = "stamps",
            country_id = null,
            title = "Root Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "item_minor",
            source_id = "src1",
            source_ref = "minor1",
            category_id = "stamps",
            country_id = null,
            title = "Minor Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            minor_variant_root_source_id = "src1",
            minor_variant_root_source_ref = "root",
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            details = "{}",
        )

        val variants =
            queries.getMinorVariants(
                rootSourceId = "src1",
                rootSourceRef = "root",
                limit = 10,
                offset = 0,
            ).executeAsList()

        assertEquals(2, variants.size)
    }

    @Test
    fun testGetInventoryItemsByIds() {
        queries.insertInventoryItem(
            id = "inv1",
            reference_item_id = "ref1",
            owner_user_id = null,
            condition_id = null,
            status = "OWNED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )
        queries.insertInventoryItem(
            id = "inv2",
            reference_item_id = "ref1",
            owner_user_id = null,
            condition_id = null,
            status = "OWNED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )

        val items = queries.getInventoryItemsByIds(listOf("inv1", "inv2")).executeAsList()
        assertEquals(2, items.size)
        assertTrue(items.any { it.id == "inv1" })
    }

    @Test
    fun testGetVariants() {
        queries.insertCategory("cat1", "code", "Category", "[]", null)

        queries.insertReferenceItem(
            id = "root1",
            source_id = "src1",
            source_ref = "ref1",
            category_id = "cat1",
            country_id = null,
            title = "Root",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "major1",
            source_id = "src2",
            source_ref = "ref2",
            category_id = "cat1",
            country_id = null,
            title = "Major",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            major_variant_root_source_id = "src1",
            major_variant_root_source_ref = "ref1",
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "overprint1",
            source_id = "src3",
            source_ref = "ref3",
            category_id = "cat1",
            country_id = null,
            title = "Overprint",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            overprint_root_source_id = "src1",
            overprint_root_source_ref = "ref1",
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            details = "{}",
        )

        val majorVariants = queries.getMajorVariants("src1", "ref1", 10, 0).executeAsList()
        assertTrue(majorVariants.any { it.id == "major1" })
        assertTrue(majorVariants.any { it.id == "root1" }) // root matches source_id=rootSourceId

        val overprintVariants = queries.getOverprintVariants("src1", "ref1", 10, 0).executeAsList()
        assertTrue(overprintVariants.any { it.id == "overprint1" })
        assertTrue(overprintVariants.any { it.id == "root1" })
    }

    @Test
    fun testGetInventoryItemsForLocation() {
        queries.insertLocation("loc1", null, null, "ALBUM", "Album", null)
        queries.insertInventoryItem(
            id = "inv1",
            reference_item_id = "ref1",
            owner_user_id = null,
            condition_id = null,
            status = "OWNED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )
        queries.insertOrUpdateLocationQuantity("inv1", "loc1", 5)

        val items = queries.getInventoryItemsForLocation("loc1").executeAsList()
        assertEquals(1, items.size)
        assertEquals("inv1", items[0].id)
    }

    @Test
    fun testGetDistinctValuesForDetailKey() {
        queries.insertReferenceItem(
            id = "item1",
            source_id = "src1",
            source_ref = "ref1",
            category_id = "cat1",
            country_id = null,
            title = "Title 1",
            issue_date = null,
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            details = "{\"Color\":\"Red\"}",
        )
        queries.insertReferenceItem(
            id = "item2",
            source_id = "src2",
            source_ref = "ref2",
            category_id = "cat1",
            country_id = null,
            title = "Title 2",
            issue_date = null,
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            details = "{\"Color\":\"Blue\"}",
        )

        val values = queries.getDistinctValuesForDetailKey("Color", null).executeAsList()
        assertEquals(2, values.size)
    }
}
