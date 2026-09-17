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

package org.edranor.omnix.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseQueriesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var queries: CollectiblesQueries

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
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
            data_source_id = "src1",
            data_source_item_id = "ref1",
            category_id = "stamps",
            country_id = null,
            title = "Test Stamp 1",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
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
            data_source_id = "src1",
            data_source_item_id = "root",
            category_id = "stamps",
            country_id = null,
            title = "Root Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "item_minor",
            data_source_id = "src1",
            data_source_item_id = "minor1",
            category_id = "stamps",
            country_id = null,
            title = "Minor Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItemVariant(
            reference_item_id = "item_minor",
            variant_type = "MINOR",
            root_data_source_id = "src1",
            root_data_source_item_id = "root",
        )

        val variants =
            queries.getMinorVariants(
                rootDataSourceId = "src1",
                rootDataSourceItemId = "root",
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
            condition_id = null,
            status = "OWNED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )
        queries.insertInventoryItem(
            id = "inv2",
            reference_item_id = "ref1",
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
        queries.insertCategory("cat1", "code", "Category", "[]", "[]", null)

        queries.insertReferenceItem(
            id = "root1",
            data_source_id = "src1",
            data_source_item_id = "ref1",
            category_id = "cat1",
            country_id = null,
            title = "Root",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "major1",
            data_source_id = "src2",
            data_source_item_id = "ref2",
            category_id = "cat1",
            country_id = null,
            title = "Major",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItemVariant(
            reference_item_id = "major1",
            variant_type = "MAJOR",
            root_data_source_id = "src1",
            root_data_source_item_id = "ref1",
        )

        queries.insertReferenceItem(
            id = "overprint1",
            data_source_id = "src3",
            data_source_item_id = "ref3",
            category_id = "cat1",
            country_id = null,
            title = "Overprint",
            issue_date = "2020-01-01",
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItemVariant(
            reference_item_id = "overprint1",
            variant_type = "OVERPRINT",
            root_data_source_id = "src1",
            root_data_source_item_id = "ref1",
        )

        val majorVariants = queries.getMajorVariants("src1", "ref1", 10, 0).executeAsList()
        assertTrue(majorVariants.any { it.id == "major1" })
        assertTrue(majorVariants.any { it.id == "root1" }) // root matches data_source_id=rootDataSourceId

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
            data_source_id = "src1",
            data_source_item_id = "ref1",
            category_id = "cat1",
            country_id = null,
            title = "Title 1",
            issue_date = null,
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{\"Color\":\"Red\"}",
        )
        queries.insertReferenceItem(
            id = "item2",
            data_source_id = "src2",
            data_source_item_id = "ref2",
            category_id = "cat1",
            country_id = null,
            title = "Title 2",
            issue_date = null,
            issue_date_num = null,
            issue_year = 2020,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{\"Color\":\"Blue\"}",
        )

        val values = queries.getDistinctValuesForDetailKey("Color", null).executeAsList()
        assertEquals(2, values.size)
    }

    @Test
    fun testReferenceItemVariantCrudAndCascade() {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        queries.insertCategory("cat_v", "code_v", "Variants Cat", "[]", "[]", null)
        queries.insertDataSource("ds_v", "DS Variant", "dsv")

        queries.insertReferenceItem(
            id = "item_v1",
            data_source_id = "ds_v",
            data_source_item_id = "ds_item_1",
            category_id = "cat_v",
            country_id = null,
            title = "Variant Item 1",
            issue_date = "2021-01-01",
            issue_date_num = 20210101,
            issue_year = 2021,
            face_value = "5",
            face_value_num = 5.0,
            denomination_id = null,
            details = "{}",
        )

        // Insert variants for item_v1
        queries.insertReferenceItemVariant("item_v1", "MAJOR", "ds_v", "root_major")
        queries.insertReferenceItemVariant("item_v1", "MINOR", "ds_v", "root_minor")
        queries.insertReferenceItemVariant("item_v1", "OVERPRINT", "ds_v", "root_overprint")

        val variants = queries.getReferenceItemVariants("item_v1").executeAsList()
        assertEquals(3, variants.size)
        assertTrue(variants.any { it.variant_type == "MAJOR" && it.root_data_source_item_id == "root_major" })
        assertTrue(variants.any { it.variant_type == "MINOR" && it.root_data_source_item_id == "root_minor" })
        assertTrue(variants.any { it.variant_type == "OVERPRINT" && it.root_data_source_item_id == "root_overprint" })

        // Check reference_item_view projects pivoted columns
        val viewItem = queries.getReferenceItemById("item_v1").executeAsOne()
        assertEquals("ds_v", viewItem.major_variant_root_data_source_id)
        assertEquals("root_major", viewItem.major_variant_root_data_source_item_id)
        assertEquals("ds_v", viewItem.minor_variant_root_data_source_id)
        assertEquals("root_minor", viewItem.minor_variant_root_data_source_item_id)
        assertEquals("ds_v", viewItem.overprint_root_data_source_id)
        assertEquals("root_overprint", viewItem.overprint_root_data_source_item_id)

        // Delete single variant type
        queries.deleteReferenceItemVariantByType("item_v1", "MAJOR")
        val variantsAfterOneDelete = queries.getReferenceItemVariants("item_v1").executeAsList()
        assertEquals(2, variantsAfterOneDelete.size)
        assertFalse(variantsAfterOneDelete.any { it.variant_type == "MAJOR" })

        // Delete all variants for item
        queries.deleteReferenceItemVariants("item_v1")
        val variantsAfterAllDelete = queries.getReferenceItemVariants("item_v1").executeAsList()
        assertTrue(variantsAfterAllDelete.isEmpty())

        // Re-insert and test CASCADE delete on reference_item delete
        queries.insertReferenceItemVariant("item_v1", "MINOR", "ds_v", "root_minor")
        assertEquals(1, queries.getReferenceItemVariants("item_v1").executeAsList().size)
        queries.deleteReferenceItem("item_v1")
        assertEquals(0, queries.getReferenceItemVariants("item_v1").executeAsList().size)

        // Test ON DELETE SET NULL on data_source foreign key
        queries.insertReferenceItem(
            id = "item_v2",
            data_source_id = "ds_v",
            data_source_item_id = "ds_item_2",
            category_id = "cat_v",
            country_id = null,
            title = "Variant Item 2",
            issue_date = "2021-01-01",
            issue_date_num = 20210101,
            issue_year = 2021,
            face_value = "5",
            face_value_num = 5.0,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItemVariant("item_v2", "MAJOR", "ds_v", "root_major_2")
        val variantBeforeDsDelete = queries.getReferenceItemVariants("item_v2").executeAsOne()
        assertEquals("ds_v", variantBeforeDsDelete.root_data_source_id)

        queries.deleteDataSource("ds_v")
        val variantAfterDsDelete = queries.getReferenceItemVariants("item_v2").executeAsOne()
        assertEquals(null, variantAfterDsDelete.root_data_source_id)
        assertEquals("root_major_2", variantAfterDsDelete.root_data_source_item_id)
    }

    @Test
    fun testInventoryItemLocationViewAndItemView() {
        queries.insertCategory("cat_inv", "stamps", "Stamps", "[]", "[]", null)
        driver.execute(
            null,
            "INSERT INTO condition_grade (id, code, description, category_id) VALUES (10, 'MNH', 'Mint Never Hinged', 'cat_inv');",
            0,
        )

        queries.insertReferenceItem(
            id = "ref_test_1",
            data_source_id = "src1",
            data_source_item_id = "ds_ref_1",
            category_id = "cat_inv",
            country_id = null,
            title = "Inverted Jenny",
            issue_date = "1918-05-10",
            issue_date_num = 19180510,
            issue_year = 1918,
            face_value = "24",
            face_value_num = 24.0,
            denomination_id = null,
            details = "{}",
        )

        // Locations: 1 explicit storage box, 1 album
        queries.insertLocation("loc_box_1", null, null, "BOX", "Vault Box A", null)
        database.albumsQueries.insertPrintableAlbum(
            id = "alb_1",
            name = "US Classics",
            template_filename = null,
            page_width = 210.0,
            page_height = 297.0,
            top_margin = 10.0,
            bottom_margin = 10.0,
            left_margin = 10.0,
            right_margin = 10.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 1.0,
            default_header = null,
            default_sub_header = null,
            default_footer = null,
            dataset_id = null,
        )
        database.albumsQueries.insertPrintablePage(
            id = "page_1",
            album_id = "alb_1",
            sequence = 1,
            title = "Page 1",
            header_ = null,
            sub_header = null,
            footer = null,
            dataset_id = null,
            template_filename = null,
        )
        queries.insertLocation("loc_alb_1", null, null, "ALBUM", "Album: US Classics", "alb_1")

        // Inventory item with 2 locations (box with quantity 4, and album mount with quantity 1)
        queries.insertInventoryItem(
            id = "inv_full",
            reference_item_id = "ref_test_1",
            condition_id = 10L,
            status = "OWNED",
            purchase_price = 1500.0,
            acquisition_date = "2023-05-01",
            custom_attributes = "{\"grade\":95}",
        )
        queries.insertOrUpdateLocationQuantity("inv_full", "loc_box_1", 4)
        database.albumsQueries.insertPageElement(
            id = "elem_1",
            page_id = "page_1",
            sequence = 1,
            element_type = "MOUNT",
            inventory_item_id = "inv_full",
            reference_item_id = "ref_test_1",
            width = 30.0,
            text_content = null,
            text_alignment = null,
            h_position = 10.0,
            v_position = 10.0,
        )
        // Also add an unassigned page element (null inventory_item_id) to ensure it does not pollute the view
        database.albumsQueries.insertPageElement(
            id = "elem_empty",
            page_id = "page_1",
            sequence = 2,
            element_type = "MOUNT",
            inventory_item_id = null,
            reference_item_id = null,
            width = 30.0,
            text_content = null,
            text_alignment = null,
            h_position = 50.0,
            v_position = 10.0,
        )

        // Verify getLocationsForInventoryItem returns both explicit and mounted locations
        val locations = queries.getLocationsForInventoryItem("inv_full").executeAsList()
        assertEquals(2, locations.size)
        val boxLoc = locations.first { it.id == "loc_box_1" }
        assertEquals("Vault Box A", boxLoc.name)
        assertEquals(4L, boxLoc.quantity)
        val albLoc = locations.first { it.id == "loc_alb_1" }
        assertEquals("Album: US Classics", albLoc.name)
        assertEquals(1L, albLoc.quantity)

        // Verify inventory_item_view projects joined reference data and aggregated locations string
        val itemView = queries.getInventoryItemById("inv_full").executeAsOne()
        assertEquals("inv_full", itemView.id)
        assertEquals("MNH", itemView.condition_code)
        assertEquals("Mint Never Hinged", itemView.condition_description)
        assertEquals("Inverted Jenny", itemView.title)
        assertEquals("cat_inv", itemView.category_id)
        assertEquals(1918L, itemView.issue_year)
        assertTrue(itemView.locations_string.contains("loc_box_1::Vault Box A::4"))
        assertTrue(itemView.locations_string.contains("loc_alb_1::Album: US Classics::1"))

        // Inventory item with NO locations should have empty locations_string
        queries.insertInventoryItem(
            id = "inv_empty_loc",
            reference_item_id = "ref_test_1",
            condition_id = null,
            status = "WANTED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )
        val emptyItemView = queries.getInventoryItemById("inv_empty_loc").executeAsOne()
        assertEquals("", emptyItemView.locations_string)

        // Test location with empty name is safely retained with COALESCE in inventory_item_view
        queries.insertLocation("loc_empty_name", null, null, "BOX", "", null)
        queries.insertInventoryItem(
            id = "inv_empty_name_test",
            reference_item_id = "ref_test_1",
            condition_id = null,
            status = "OWNED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )
        queries.insertOrUpdateLocationQuantity("inv_empty_name_test", "loc_empty_name", 2)
        val emptyNameItemView = queries.getInventoryItemById("inv_empty_name_test").executeAsOne()
        assertTrue(emptyNameItemView.locations_string.contains("loc_empty_name::::2"))
    }

    @Test
    fun testSearchInventoryItemsPagedAndCount() {
        queries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        queries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

        queries.insertReferenceItem(
            id = "ref_stamp_1",
            data_source_id = "src1",
            data_source_item_id = "ds_s1",
            category_id = "cat_stamps",
            country_id = null,
            title = "Penny Black",
            issue_date = "1840-05-01",
            issue_date_num = 18400501,
            issue_year = 1840,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_coin_1",
            data_source_id = "src1",
            data_source_item_id = "ds_c1",
            category_id = "cat_coins",
            country_id = null,
            title = "Silver Dollar",
            issue_date = "1921-01-01",
            issue_date_num = 19210101,
            issue_year = 1921,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )

        queries.insertInventoryItem("inv_s1", "ref_stamp_1", null, "OWNED", 10.0, null, "{}")
        queries.insertInventoryItem("inv_c1", "ref_coin_1", null, "OWNED", 25.0, null, "{}")
        queries.insertInventoryItem("inv_standalone", null, null, "OWNED", null, null, "{}")

        // Search by query matching title
        val stampResults =
            queries.searchInventoryItemsPaged(
                categoryId = null,
                query = "Penny",
                limit = 10,
                offset = 0,
            ).executeAsList()
        assertEquals(1, stampResults.size)
        assertEquals("inv_s1", stampResults[0].id)

        // Search by query matching item id
        val standaloneResults =
            queries.searchInventoryItemsPaged(
                categoryId = null,
                query = "standalone",
                limit = 10,
                offset = 0,
            ).executeAsList()
        assertEquals(1, standaloneResults.size)
        assertEquals("inv_standalone", standaloneResults[0].id)

        // Search by category filter
        val coinResults =
            queries.searchInventoryItemsPaged(
                categoryId = "cat_coins",
                query = "",
                limit = 10,
                offset = 0,
            ).executeAsList()
        assertEquals(1, coinResults.size)
        assertEquals("inv_c1", coinResults[0].id)

        // Search count
        val totalCount = queries.searchInventoryItemsCount(categoryId = null, query = "").executeAsOne()
        assertEquals(3L, totalCount)

        val coinCount = queries.searchInventoryItemsCount(categoryId = "cat_coins", query = "").executeAsOne()
        assertEquals(1L, coinCount)

        // Pagination limit and offset
        val pagedAll =
            queries.searchInventoryItemsPaged(
                categoryId = null,
                query = "",
                limit = 1,
                offset = 1,
            ).executeAsList()
        assertEquals(1, pagedAll.size)
    }

    @Test
    fun testGetInventorySummaryForReferenceItemUnifiedLocations() {
        queries.insertReferenceItem(
            id = "ref_summary_test",
            data_source_id = "src1",
            data_source_item_id = "ds_sum",
            category_id = null,
            country_id = null,
            title = "Summary Stamp",
            issue_date = null,
            issue_date_num = null,
            issue_year = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertLocation("loc_storage", null, null, "BOX", "Storage Binder", null)
        database.albumsQueries.insertPrintableAlbum(
            id = "alb_summary",
            name = "Summary Album",
            template_filename = null,
            page_width = 210.0,
            page_height = 297.0,
            top_margin = 10.0,
            bottom_margin = 10.0,
            left_margin = 10.0,
            right_margin = 10.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 1.0,
            default_header = null,
            default_sub_header = null,
            default_footer = null,
            dataset_id = null,
        )
        database.albumsQueries.insertPrintablePage(
            id = "page_sum",
            album_id = "alb_summary",
            sequence = 1,
            title = "Page 1",
            header_ = null,
            sub_header = null,
            footer = null,
            dataset_id = null,
            template_filename = null,
        )
        queries.insertLocation("loc_alb_summary", null, null, "ALBUM", "Album Summary", "alb_summary")

        queries.insertInventoryItem("inv_sum_1", "ref_summary_test", null, "OWNED", 12.0, "2024-01-01", "{}")
        queries.insertOrUpdateLocationQuantity("inv_sum_1", "loc_storage", 5)
        database.albumsQueries.insertPageElement(
            id = "elem_sum",
            page_id = "page_sum",
            sequence = 1,
            element_type = "MOUNT",
            inventory_item_id = "inv_sum_1",
            reference_item_id = "ref_summary_test",
            width = 20.0,
            text_content = null,
            text_alignment = null,
            h_position = 0.0,
            v_position = 0.0,
        )

        val summary = queries.getInventorySummaryForReferenceItem("ref_summary_test").executeAsList()
        assertEquals(2, summary.size)
        assertTrue(summary.any { it.location_name == "Storage Binder" && it.quantity == 5L })
        assertTrue(summary.any { it.location_name == "Album Summary" && it.quantity == 1L })
    }

    @Test
    fun testCategorySummaryView() {
        queries.insertCategory("cat_empty", "empty", "Empty Category", "[]", "[]", null)
        queries.insertCategory("cat_refs_only", "refs_only", "Refs Only Category", "[]", "[]", null)
        queries.insertCategory("cat_full", "full", "Full Category", "[]", "[]", null)

        queries.insertReferenceItem(
            id = "ref_only_1",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_refs_only",
            country_id = null,
            title = "Ref Only 1",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_only_2",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_refs_only",
            country_id = null,
            title = "Ref Only 2",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertReferenceItem(
            id = "ref_full_1",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_full",
            country_id = null,
            title = "Ref Full 1",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_full_2",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_full",
            country_id = null,
            title = "Ref Full 2",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_full_3",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_full",
            country_id = null,
            title = "Ref Full 3",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertInventoryItem("inv_1", "ref_full_1", null, "OWNED", 10.0, "2024-01-01", "{}")
        queries.insertInventoryItem("inv_2", "ref_full_1", null, "OWNED", 15.0, "2024-01-02", "{}")
        queries.insertInventoryItem("inv_3", "ref_full_2", null, "WANTED", 20.0, "2024-01-03", "{}")
        queries.insertInventoryItem("inv_4", "ref_full_2", null, "SOLD", 25.0, "2024-01-04", "{}")
        queries.insertInventoryItem("inv_5", "ref_full_3", null, "TRADED", 30.0, "2024-01-05", "{}")

        val allSummaries = queries.getAllCategorySummaries().executeAsList()
        assertEquals(3, allSummaries.size)

        val emptySummary = queries.getCategorySummaryById("cat_empty").executeAsOne()
        assertEquals("cat_empty", emptySummary.id)
        assertEquals("empty", emptySummary.code)
        assertEquals("Empty Category", emptySummary.name)
        assertEquals(0L, emptySummary.total_reference_items)
        assertEquals(0L, emptySummary.total_inventory_items)
        assertEquals(0L, emptySummary.owned_count)
        assertEquals(0L, emptySummary.wanted_count)

        val refsOnlySummary = queries.getCategorySummaryByCode("refs_only").executeAsOne()
        assertEquals("cat_refs_only", refsOnlySummary.id)
        assertEquals(2L, refsOnlySummary.total_reference_items)
        assertEquals(0L, refsOnlySummary.total_inventory_items)
        assertEquals(0L, refsOnlySummary.owned_count)
        assertEquals(0L, refsOnlySummary.wanted_count)

        val fullSummary = queries.getCategorySummaryById("cat_full").executeAsOne()
        assertEquals("cat_full", fullSummary.id)
        assertEquals(3L, fullSummary.total_reference_items)
        assertEquals(5L, fullSummary.total_inventory_items)
        assertEquals(2L, fullSummary.owned_count)
        assertEquals(1L, fullSummary.wanted_count)

        // Non-existent ID/code returns null
        val nullById = queries.getCategorySummaryById("non_existent").executeAsOneOrNull()
        kotlin.test.assertNull(nullById)
        val nullByCode = queries.getCategorySummaryByCode("non_existent").executeAsOneOrNull()
        kotlin.test.assertNull(nullByCode)

        // Dynamic mutation: update status of inv_1 from OWNED to WANTED
        queries.updateInventoryItem(null, "WANTED", 10.0, "2024-01-01", "{}", "inv_1")
        val updatedSummary = queries.getCategorySummaryById("cat_full").executeAsOne()
        assertEquals(3L, updatedSummary.total_reference_items)
        assertEquals(5L, updatedSummary.total_inventory_items)
        assertEquals(1L, updatedSummary.owned_count)
        assertEquals(2L, updatedSummary.wanted_count)

        // Delete inv_5 (TRADED)
        queries.deleteInventoryItem("inv_5")
        val afterDeleteSummary = queries.getCategorySummaryById("cat_full").executeAsOne()
        assertEquals(4L, afterDeleteSummary.total_inventory_items)
        assertEquals(1L, afterDeleteSummary.owned_count)
        assertEquals(2L, afterDeleteSummary.wanted_count)
    }

    @Test
    fun testPrintablePageElementView() {
        val albumQueries = database.albumsQueries

        // 1. Setup metadata: category, country
        queries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        queries.insertCountry("cnt_ca", "Canada", "CAN", "CAN")

        // 2. Setup reference item with primary image
        queries.insertReferenceItem(
            id = "ref_jubilee",
            category_id = "cat_stamps",
            country_id = "cnt_ca",
            title = "Queen Victoria Diamond Jubilee 5c",
            issue_year = 1897L,
            issue_date = "1897-06-19",
            issue_date_num = 18970619L,
            face_value = "5c",
            face_value_num = 0.05,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        queries.insertImageBlob("hash_jubilee", byteArrayOf(1, 2, 3, 4))
        queries.insertReferenceItemImage(
            id = "img_jubilee",
            reference_item_id = "ref_jubilee",
            image_hash = "hash_jubilee",
            original_filename = "jubilee.jpg",
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )

        // 3. Setup condition grade and inventory item
        queries.insertCondition("VF", "Very Fine", "cat_stamps")
        val condId = queries.getAllConditions(limit = 10L, offset = 0L).executeAsList().first().id
        queries.insertInventoryItem(
            id = "inv_jubilee_1",
            reference_item_id = "ref_jubilee",
            condition_id = condId,
            status = "OWNED",
            purchase_price = 45.0,
            acquisition_date = "2024-05-10",
            custom_attributes = "{}",
        )

        // Inventory item 2: no condition grade, status WANTED
        queries.insertInventoryItem(
            id = "inv_jubilee_nocond",
            reference_item_id = "ref_jubilee",
            condition_id = null,
            status = "WANTED",
            purchase_price = null,
            acquisition_date = null,
            custom_attributes = "{}",
        )

        // 4. Setup album and pages
        albumQueries.insertPrintableAlbum(
            id = "alb_1",
            name = "Canada 19th Century",
            template_filename = null,
            page_width = 215.9,
            page_height = 279.4,
            top_margin = 20.0,
            bottom_margin = 20.0,
            left_margin = 20.0,
            right_margin = 20.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 2.0,
            default_header = "Canada",
            default_sub_header = null,
            default_footer = null,
            dataset_id = null,
        )
        albumQueries.insertPrintablePage(
            id = "page_1",
            album_id = "alb_1",
            sequence = 1L,
            title = "Jubilee Issue",
            header_ = null,
            sub_header = null,
            footer = null,
            dataset_id = null,
            template_filename = null,
        )
        albumQueries.insertPrintablePage(
            id = "page_2",
            album_id = "alb_1",
            sequence = 2L,
            title = "Page 2 Isolation Check",
            header_ = null,
            sub_header = null,
            footer = null,
            dataset_id = null,
            template_filename = null,
        )

        // 5. Insert elements out of sequence order to test ORDER BY sequence ASC:
        // - Element 3: standalone text element with neither
        albumQueries.insertPageElement(
            id = "elem_text_only",
            page_id = "page_1",
            sequence = 3L,
            element_type = "TEXT",
            inventory_item_id = null,
            reference_item_id = null,
            width = 100.0,
            text_content = "Diamond Jubilee Issue",
            text_alignment = "CENTER",
            h_position = 10.0,
            v_position = 5.0,
        )

        // - Element 1: mount element with inventory & reference items
        albumQueries.insertPageElement(
            id = "elem_mounted",
            page_id = "page_1",
            sequence = 1L,
            element_type = "ITEM",
            inventory_item_id = "inv_jubilee_1",
            reference_item_id = "ref_jubilee",
            width = 35.0,
            text_content = null,
            text_alignment = null,
            h_position = 10.0,
            v_position = 20.0,
        )

        // - Element 4: mount element with inventory item having NULL condition
        albumQueries.insertPageElement(
            id = "elem_mounted_nocond",
            page_id = "page_1",
            sequence = 4L,
            element_type = "ITEM",
            inventory_item_id = "inv_jubilee_nocond",
            reference_item_id = "ref_jubilee",
            width = 35.0,
            text_content = null,
            text_alignment = null,
            h_position = 80.0,
            v_position = 20.0,
        )

        // - Element 2: element with reference item only
        albumQueries.insertPageElement(
            id = "elem_ref_only",
            page_id = "page_1",
            sequence = 2L,
            element_type = "ITEM",
            inventory_item_id = null,
            reference_item_id = "ref_jubilee",
            width = 35.0,
            text_content = null,
            text_alignment = null,
            h_position = 50.0,
            v_position = 20.0,
        )

        // - Element on Page 2 (should not appear in page_1 query)
        albumQueries.insertPageElement(
            id = "elem_page_2",
            page_id = "page_2",
            sequence = 1L,
            element_type = "TEXT",
            inventory_item_id = null,
            reference_item_id = null,
            width = 50.0,
            text_content = "Page 2 element",
            text_alignment = "LEFT",
            h_position = 0.0,
            v_position = 0.0,
        )

        // 6. Query printable_page_element_view for page_1
        val elements = albumQueries.getElementsForPage("page_1").executeAsList()
        assertEquals(4, elements.size)

        // Verify Element 1: Mount with inventory & reference items
        val mounted = elements[0]
        assertEquals("elem_mounted", mounted.id)
        assertEquals("page_1", mounted.page_id)
        assertEquals(1L, mounted.sequence)
        assertEquals("ITEM", mounted.element_type)
        assertEquals("inv_jubilee_1", mounted.inventory_item_id)
        assertEquals("ref_jubilee", mounted.reference_item_id)
        assertEquals(35.0, mounted.width)
        assertEquals(10.0, mounted.h_position)
        assertEquals(20.0, mounted.v_position)
        assertEquals("Queen Victoria Diamond Jubilee 5c", mounted.reference_title)
        assertEquals(1897L, mounted.reference_year)
        assertEquals("1897-06-19", mounted.reference_date)
        assertEquals("5c", mounted.reference_face_value)
        assertEquals("Canada", mounted.reference_country_name)
        assertEquals("db://image/img_jubilee", mounted.reference_image_path)
        assertEquals("OWNED", mounted.inventory_status)
        assertEquals(45.0, mounted.inventory_purchase_price)
        assertEquals("VF", mounted.condition_code)
        assertEquals("Very Fine", mounted.condition_description)

        // Verify Element 2: Reference item only
        val refOnly = elements[1]
        assertEquals("elem_ref_only", refOnly.id)
        assertEquals("page_1", refOnly.page_id)
        assertEquals(2L, refOnly.sequence)
        assertEquals("ITEM", refOnly.element_type)
        kotlin.test.assertNull(refOnly.inventory_item_id)
        assertEquals("ref_jubilee", refOnly.reference_item_id)
        assertEquals(35.0, refOnly.width)
        assertEquals("Queen Victoria Diamond Jubilee 5c", refOnly.reference_title)
        assertEquals(1897L, refOnly.reference_year)
        assertEquals("1897-06-19", refOnly.reference_date)
        assertEquals("5c", refOnly.reference_face_value)
        assertEquals("Canada", refOnly.reference_country_name)
        assertEquals("db://image/img_jubilee", refOnly.reference_image_path)
        kotlin.test.assertNull(refOnly.inventory_status)
        kotlin.test.assertNull(refOnly.inventory_purchase_price)
        kotlin.test.assertNull(refOnly.condition_code)
        kotlin.test.assertNull(refOnly.condition_description)

        // Verify Element 3: Standalone text element with neither
        val textOnly = elements[2]
        assertEquals("elem_text_only", textOnly.id)
        assertEquals("page_1", textOnly.page_id)
        assertEquals(3L, textOnly.sequence)
        assertEquals("TEXT", textOnly.element_type)
        kotlin.test.assertNull(textOnly.inventory_item_id)
        kotlin.test.assertNull(textOnly.reference_item_id)
        assertEquals(100.0, textOnly.width)
        assertEquals("Diamond Jubilee Issue", textOnly.text_content)
        assertEquals("CENTER", textOnly.text_alignment)
        assertEquals(10.0, textOnly.h_position)
        assertEquals(5.0, textOnly.v_position)
        kotlin.test.assertNull(textOnly.reference_title)
        kotlin.test.assertNull(textOnly.reference_year)
        kotlin.test.assertNull(textOnly.reference_date)
        kotlin.test.assertNull(textOnly.reference_face_value)
        kotlin.test.assertNull(textOnly.reference_country_name)
        kotlin.test.assertNull(textOnly.reference_image_path)
        kotlin.test.assertNull(textOnly.inventory_status)
        kotlin.test.assertNull(textOnly.inventory_purchase_price)
        kotlin.test.assertNull(textOnly.condition_code)
        kotlin.test.assertNull(textOnly.condition_description)

        // Verify Element 4: Mounted with inventory item having NULL condition
        val mountedNoCond = elements[3]
        assertEquals("elem_mounted_nocond", mountedNoCond.id)
        assertEquals("page_1", mountedNoCond.page_id)
        assertEquals(4L, mountedNoCond.sequence)
        assertEquals("ITEM", mountedNoCond.element_type)
        assertEquals("inv_jubilee_nocond", mountedNoCond.inventory_item_id)
        assertEquals("ref_jubilee", mountedNoCond.reference_item_id)
        assertEquals(35.0, mountedNoCond.width)
        assertEquals("Queen Victoria Diamond Jubilee 5c", mountedNoCond.reference_title)
        assertEquals(1897L, mountedNoCond.reference_year)
        assertEquals("1897-06-19", mountedNoCond.reference_date)
        assertEquals("5c", mountedNoCond.reference_face_value)
        assertEquals("Canada", mountedNoCond.reference_country_name)
        assertEquals("db://image/img_jubilee", mountedNoCond.reference_image_path)
        assertEquals("WANTED", mountedNoCond.inventory_status)
        kotlin.test.assertNull(mountedNoCond.inventory_purchase_price)
        kotlin.test.assertNull(mountedNoCond.condition_code)
        kotlin.test.assertNull(mountedNoCond.condition_description)

        // Verify page_2 query
        val page2Elements = albumQueries.getElementsForPage("page_2").executeAsList()
        assertEquals(1, page2Elements.size)
        assertEquals("elem_page_2", page2Elements[0].id)
    }

    @Test
    fun testCountrySummaryView() {
        queries.insertCountry("cnt_us", "United States", "USA", "US")
        queries.insertCountry("cnt_uk", "United Kingdom", "GBR", "UK")
        queries.insertCountry("cnt_de", "Germany", "DEU", "DE")

        // US: 2 reference items (one with 2 inventory items: 1 OWNED, 1 WANTED)
        queries.insertReferenceItem(
            id = "ref_us_1",
            category_id = null,
            country_id = "cnt_us",
            title = "US Stamp 1",
            issue_year = 1930L,
            issue_date = "1930-01-01",
            issue_date_num = 19300101L,
            face_value = "5c",
            face_value_num = 0.05,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_us_2",
            category_id = null,
            country_id = "cnt_us",
            title = "US Stamp 2",
            issue_year = 1932L,
            issue_date = "1932-01-01",
            issue_date_num = 19320101L,
            face_value = "3c",
            face_value_num = 0.03,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )

        queries.insertInventoryItem("inv_us_1", "ref_us_1", null, "OWNED", 10.0, "2024-01-01", "{}")
        queries.insertInventoryItem("inv_us_2", "ref_us_1", null, "WANTED", 20.0, "2024-01-02", "{}")

        // UK: 1 reference item with 1 OWNED inventory item
        queries.insertReferenceItem(
            id = "ref_uk_1",
            category_id = null,
            country_id = "cnt_uk",
            title = "Penny Black",
            issue_year = 1840L,
            issue_date = "1840-05-01",
            issue_date_num = 18400501L,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        queries.insertInventoryItem("inv_uk_1", "ref_uk_1", null, "OWNED", 100.0, "2024-01-01", "{}")

        // Germany: 0 items

        val summaries = queries.getAllCountrySummaries().executeAsList()
        assertTrue(summaries.size >= 3)

        val usSummary = queries.getCountrySummaryById("cnt_us").executeAsOne()
        assertEquals("United States", usSummary.name)
        assertEquals("USA", usSummary.code)
        assertEquals(2L, usSummary.total_reference_items)
        assertEquals(2L, usSummary.total_inventory_items)
        assertEquals(1L, usSummary.owned_count)
        assertEquals(1L, usSummary.wanted_count)

        val ukSummary = queries.getCountrySummaryById("cnt_uk").executeAsOne()
        assertEquals("United Kingdom", ukSummary.name)
        assertEquals(1L, ukSummary.total_reference_items)
        assertEquals(1L, ukSummary.total_inventory_items)
        assertEquals(1L, ukSummary.owned_count)
        assertEquals(0L, ukSummary.wanted_count)

        val deSummary = queries.getCountrySummaryById("cnt_de").executeAsOne()
        assertEquals("Germany", deSummary.name)
        assertEquals(0L, deSummary.total_reference_items)
        assertEquals(0L, deSummary.total_inventory_items)
        assertEquals(0L, deSummary.owned_count)
        assertEquals(0L, deSummary.wanted_count)
    }

    @Test
    fun testPublisherSummaryView() {
        queries.insertPublisher("pub_scott", "SC", "Scott")
        queries.insertPublisher("pub_michel", "MI", "Michel")
        queries.insertPublisher("pub_empty", "EMP", "Empty Catalog")

        // 2 reference items mapped to Scott
        queries.insertReferenceItem(
            id = "ref_pub_1",
            category_id = null,
            country_id = null,
            title = "Item 1",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        queries.insertReferenceItem(
            id = "ref_pub_2",
            category_id = null,
            country_id = null,
            title = "Item 2",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )

        queries.insertPublisherCode("ref_pub_1", "pub_scott", "SC#100")
        queries.insertPublisherCode("ref_pub_2", "pub_scott", "SC#101")
        queries.insertPublisherCode("ref_pub_2", "pub_michel", "MI#200")

        queries.insertInventoryItem("inv_pub_1", "ref_pub_1", null, "OWNED", 15.0, null, "{}")
        queries.insertInventoryItem("inv_pub_2", "ref_pub_2", null, "WANTED", 25.0, null, "{}")

        val summaries = queries.getAllPublisherSummaries().executeAsList()
        assertTrue(summaries.size >= 3)

        val scottSummary = queries.getPublisherSummaryById("pub_scott").executeAsOne()
        assertEquals("pub_scott", scottSummary.id)
        assertEquals("SC", scottSummary.code)
        assertEquals("Scott", scottSummary.name)
        assertEquals(2L, scottSummary.total_reference_items)
        assertEquals(2L, scottSummary.total_inventory_items)
        assertEquals(1L, scottSummary.owned_count)
        assertEquals(1L, scottSummary.wanted_count)

        val michelSummary = queries.getPublisherSummaryById("pub_michel").executeAsOne()
        assertEquals(1L, michelSummary.total_reference_items)
        assertEquals(1L, michelSummary.total_inventory_items)
        assertEquals(0L, michelSummary.owned_count)
        assertEquals(1L, michelSummary.wanted_count)

        val emptySummary = queries.getPublisherSummaryById("pub_empty").executeAsOne()
        assertEquals(0L, emptySummary.total_reference_items)
        assertEquals(0L, emptySummary.total_inventory_items)
        assertEquals(0L, emptySummary.owned_count)
        assertEquals(0L, emptySummary.wanted_count)
    }

    @Test
    fun testLocationViewHierarchicalPath() {
        // Hierarchy: Room 1 -> Bookshelf A -> Box 1
        queries.insertLocation("loc_room", null, null, "ROOM", "Room 1", null)
        queries.insertLocation("loc_shelf", null, "loc_room", "SHELF", "Bookshelf A", null)
        queries.insertLocation("loc_box", null, "loc_shelf", "BOX", "Box 1", null)

        val allLocationViews = queries.getAllLocationViews().executeAsList()
        assertTrue(allLocationViews.size >= 3)

        val roomView = queries.getLocationViewById("loc_room").executeAsOne()
        assertEquals("Room 1", roomView.name)
        kotlin.test.assertNull(roomView.parent_name)
        assertEquals("Room 1", roomView.full_path)

        val shelfView = queries.getLocationViewById("loc_shelf").executeAsOne()
        assertEquals("Bookshelf A", shelfView.name)
        assertEquals("Room 1", shelfView.parent_name)
        assertEquals("Room 1 > Bookshelf A", shelfView.full_path)

        val boxView = queries.getLocationViewById("loc_box").executeAsOne()
        assertEquals("Box 1", boxView.name)
        assertEquals("Bookshelf A", boxView.parent_name)
        assertEquals("Room 1 > Bookshelf A > Box 1", boxView.full_path)
    }

    @Test
    fun testSavedDatasetView() {
        queries.insertCategory("cat_stamps_ds", "stamps_ds", "Stamps Category", "[]", "[]", null)
        queries.insertCategory("cat_coins_ds", "coins_ds", "Coins Category", "[]", "[]", null)

        queries.insertSavedDataset("ds_1", "cat_stamps_ds", "Rare Stamps", "year < 1900", "year ASC", "CATALOG")
        queries.insertSavedDataset("ds_2", "cat_stamps_ds", "Wanted Stamps", "status = 'WANTED'", null, "INVENTORY")
        queries.insertSavedDataset("ds_3", "cat_coins_ds", "Silver Coins", "face_value > 1", null, "CATALOG")

        val allViews = queries.getAllSavedDatasetViews().executeAsList()
        assertEquals(3, allViews.size)

        val stampsDatasets = queries.getSavedDatasetViewsByCategory("cat_stamps_ds").executeAsList()
        assertEquals(2, stampsDatasets.size)
        assertEquals("Rare Stamps", stampsDatasets[0].name)
        assertEquals("Stamps Category", stampsDatasets[0].category_name)
        assertEquals("stamps_ds", stampsDatasets[0].category_code)

        val inventoryOnly = queries.getSavedDatasetViewsByCategoryAndTarget("cat_stamps_ds", listOf("INVENTORY")).executeAsList()
        assertEquals(1, inventoryOnly.size)
        assertEquals("Wanted Stamps", inventoryOnly[0].name)
        assertEquals("INVENTORY", inventoryOnly[0].target)
        assertEquals("Stamps Category", inventoryOnly[0].category_name)
    }

    @Test
    fun testCategoryScopedLocations() {
        queries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        queries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

        // Same name "Storage Box" in both categories, plus a global box
        queries.insertLocation("loc_stamp_box", "cat_stamps", null, "BOX", "Storage Box", null)
        queries.insertLocation("loc_coin_box", "cat_coins", null, "BOX", "Storage Box", null)
        queries.insertLocation("loc_global_box", null, null, "BOX", "Global Box", null)

        val stampsLocations = queries.getLocationsByCategoryId("cat_stamps").executeAsList()
        assertEquals(2, stampsLocations.size)
        assertTrue(stampsLocations.any { it.id == "loc_stamp_box" })
        assertTrue(stampsLocations.any { it.id == "loc_global_box" })
        assertTrue(stampsLocations.none { it.id == "loc_coin_box" })

        val coinsLocations = queries.getLocationsByCategoryId("cat_coins").executeAsList()
        assertEquals(2, coinsLocations.size)
        assertTrue(coinsLocations.any { it.id == "loc_coin_box" })
        assertTrue(coinsLocations.any { it.id == "loc_global_box" })
        assertTrue(coinsLocations.none { it.id == "loc_stamp_box" })

        val stampResolved = queries.getLocationByNameAndCategory("Storage Box", "cat_stamps").executeAsOne()
        assertEquals("loc_stamp_box", stampResolved.id)

        val coinResolved = queries.getLocationByNameAndCategory("Storage Box", "cat_coins").executeAsOne()
        assertEquals("loc_coin_box", coinResolved.id)

        val stampViews = queries.getLocationViewsByCategoryId("cat_stamps").executeAsList()
        val stampBoxView = stampViews.first { it.id == "loc_stamp_box" }
        assertEquals("Stamps", stampBoxView.category_name)
        assertEquals("cat_stamps", stampBoxView.category_id)
    }
}
