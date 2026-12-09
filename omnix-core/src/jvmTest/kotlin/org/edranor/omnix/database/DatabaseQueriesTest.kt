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
import org.edranor.omnix.feature.inventory.data.toDomainModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseQueriesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var queries: CollectiblesQueries
    private lateinit var itemNotesQueries: ItemNotesQueries

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        queries = database.collectiblesQueries
        itemNotesQueries = database.itemNotesQueries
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
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )
        queries.insertInventoryItem(
            id = "inv2",
            reference_item_id = "ref1",
            condition_id = null,
            status = "OWNED",
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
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
        queries.insertLocation("loc1", null, null, "ALBUM", "Album")
        queries.insertInventoryItem(
            id = "inv1",
            reference_item_id = "ref1",
            condition_id = null,
            status = "OWNED",
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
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

        // Locations: 1 explicit storage box, 1 album with child page
        queries.insertLocation("loc_box_1", null, null, "BOX", "Vault Box A")
        queries.insertLocation("loc_alb_1", null, null, "ALBUM", "Album: US Classics")
        queries.insertLocation("loc_page_1", null, "loc_alb_1", "PAGE", "Page 1")

        // Inventory item with 2 locations (box with quantity 4, and page with quantity 1)
        queries.insertInventoryItem(
            id = "inv_full",
            reference_item_id = "ref_test_1",
            condition_id = 10L,
            status = "OWNED",
            custom_attributes = "{\"grade\":95}",
            acquisition_date = "2023-05-01",
            acquisition_date_num = 20230501L,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_full",
            currency = "USD",
            purchase_price = 1500.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = null,
            replacement_value = null,
            sold_price = null,
        )
        queries.insertOrUpdateLocationQuantity("inv_full", "loc_box_1", 4)
        queries.insertOrUpdateLocationQuantity("inv_full", "loc_page_1", 1)

        // Verify getLocationsForInventoryItem returns both locations
        val locations = queries.getLocationsForInventoryItem("inv_full").executeAsList()
        assertEquals(2, locations.size)
        val boxLoc = locations.first { it.id == "loc_box_1" }
        assertEquals("Vault Box A", boxLoc.name)
        assertEquals(4L, boxLoc.quantity)
        val pageLoc = locations.first { it.id == "loc_page_1" }
        assertEquals("Page 1", pageLoc.name)
        assertEquals(1L, pageLoc.quantity)

        // Verify inventory_item_view projects joined reference data and aggregated locations string
        val itemView = queries.getInventoryItemById("inv_full").executeAsOne()
        assertEquals("inv_full", itemView.id)
        assertEquals("MNH", itemView.condition_code)
        assertEquals("Mint Never Hinged", itemView.condition_description)
        assertEquals("Inverted Jenny", itemView.title)
        assertEquals("cat_inv", itemView.category_id)
        assertEquals(1918L, itemView.issue_year)
        assertTrue(itemView.locations_string.contains("loc_box_1::Vault Box A::4"))
        assertTrue(itemView.locations_string.contains("loc_page_1::Page 1::1"))

        // Inventory item with NO locations should have empty locations_string
        queries.insertInventoryItem(
            id = "inv_empty_loc",
            reference_item_id = "ref_test_1",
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
        val emptyItemView = queries.getInventoryItemById("inv_empty_loc").executeAsOne()
        assertEquals("", emptyItemView.locations_string)

        // Test location with empty name is rejected by CHECK constraint
        assertFails {
            queries.insertLocation("loc_empty_name", null, null, "BOX", "")
        }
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

        queries.insertInventoryItem("inv_s1", "ref_stamp_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_c1", "ref_coin_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_standalone", null, null, "OWNED", "{}", null, null, null, null, null, null, null)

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

        queries.insertLocation("loc_storage", null, null, "BOX", "Storage Binder")
        queries.insertLocation("loc_alb_summary", null, null, "ALBUM", "Album Summary")

        queries.insertInventoryItem("inv_sum_1", "ref_summary_test", null, "OWNED", "{}", "2024-01-01", 20240101L, null, null, null, null, null)
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_sum_1",
            currency = "USD",
            purchase_price = 12.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = null,
            replacement_value = null,
            sold_price = null,
        )
        queries.insertOrUpdateLocationQuantity("inv_sum_1", "loc_storage", 5)
        queries.insertOrUpdateLocationQuantity("inv_sum_1", "loc_alb_summary", 1)

        queries.insertImageBlob("hash_summary_photo", byteArrayOf(10, 20, 30))
        queries.insertInventoryItemImage("img_sum_1", "inv_sum_1", "hash_summary_photo", "copy.jpg", "Copy photo", 1L, 0L)

        val summary = queries.getInventorySummaryForReferenceItem("ref_summary_test").executeAsList()
        assertEquals(2, summary.size)
        assertTrue(
            summary.any { it.location_name == "Storage Binder" && it.quantity == 5L && it.primary_image_hash == "hash_summary_photo" },
        )
        assertTrue(
            summary.any { it.location_name == "Album Summary" && it.quantity == 1L && it.primary_image_hash == "hash_summary_photo" },
        )
        assertTrue(summary.all { it.image_count == 1L })
    }

    @Test
    fun testGetInventorySummaryForReferenceItem_withConditionCustomAttributesAndMultipleImages() {
        queries.insertCategory("cat_sum_enhanced", "sum_enh", "Summary Enhanced Category", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_sum_enh",
            data_source_id = "src1",
            data_source_item_id = "ds_enh",
            category_id = "cat_sum_enhanced",
            country_id = null,
            title = "Enhanced Summary Item",
            issue_date = null,
            issue_date_num = null,
            issue_year = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertCondition(code = "XF", description = "Extra Fine", category_id = "cat_sum_enhanced")
        val condId = queries.getAllConditions(10, 0).executeAsList().first { it.code == "XF" }.id
        queries.insertLocation("loc_enh_vault", null, null, "VAULT", "Main Vault")

        val customJson = """{"notes":"Acquired at auction","grade_notes":"Superb centering"}"""
        queries.insertInventoryItem(
            id = "inv_sum_enh_1",
            reference_item_id = "ref_sum_enh",
            condition_id = condId,
            status = "OWNED",
            custom_attributes = customJson,
            acquisition_date = "2024-06-01",
            acquisition_date_num = 20240601L,
            acquired_from = "Christie's",
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_sum_enh_1",
            currency = "USD",
            purchase_price = 100.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = 250.0,
            replacement_value = null,
            sold_price = null,
        )
        queries.insertOrUpdateLocationQuantity("inv_sum_enh_1", "loc_enh_vault", 1)

        queries.insertImageBlob("hash_enh_1", byteArrayOf(1, 2, 3))
        queries.insertImageBlob("hash_enh_2", byteArrayOf(4, 5, 6))
        queries.insertInventoryItemImage("img_enh_1", "inv_sum_enh_1", "hash_enh_1", "front.jpg", "Front", 1L, 0L)
        queries.insertInventoryItemImage("img_enh_2", "inv_sum_enh_1", "hash_enh_2", "back.jpg", "Back", 0L, 1L)

        val summaryList = queries.getInventorySummaryForReferenceItem("ref_sum_enh").executeAsList()
        assertEquals(1, summaryList.size)
        val entity = summaryList.first()
        assertEquals("inv_sum_enh_1", entity.id)
        assertEquals("XF", entity.condition_code)
        assertEquals("Extra Fine", entity.condition_name)
        assertEquals("OWNED", entity.status)
        assertEquals(100.0, entity.purchase_price)
        assertEquals("2024-06-01", entity.acquisition_date)
        assertEquals("Main Vault", entity.location_name)
        assertEquals(1L, entity.quantity)
        assertEquals("hash_enh_1", entity.primary_image_hash)
        assertEquals(2L, entity.image_count)
        assertEquals(customJson, entity.custom_attributes)
        assertEquals(250.0, entity.current_value)
        assertEquals("Christie's", entity.acquired_from)
        assertEquals(150.0, entity.unrealized_gain_loss)

        // Verify domain mapping via InventoryMapper
        val domain = entity.toDomainModel()
        assertEquals("XF", domain.conditionCode)
        assertEquals("Extra Fine", domain.conditionName)
        assertEquals(2L, domain.imageCount)
        assertEquals(customJson, domain.customAttributes)
        assertEquals(150.0, domain.unrealizedGainLoss)
    }

    @Test
    fun testInventoryImagesForReferenceItem() {
        queries.insertCategory("cat_images_test", "images_test", "Images Test Category", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_images_test",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_images_test",
            country_id = null,
            title = "Images Test Item",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )
        queries.insertCondition(code = "VF", description = "Very Fine", category_id = "cat_images_test")
        val condId = queries.getAllConditions(10, 0).executeAsList().first { it.code == "VF" }.id
        queries.insertLocation("loc_box_img", null, null, "BOX", "Vault Box A")

        queries.insertInventoryItem("inv_img_item", "ref_images_test", condId, "OWNED", "{}", "2024-06-01", 20240601L, null, null, null, null, null)
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_img_item",
            currency = "USD",
            purchase_price = 45.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = null,
            replacement_value = null,
            sold_price = null,
        )
        queries.insertOrUpdateLocationQuantity("inv_img_item", "loc_box_img", 1)
        queries.insertLocation("loc_box_img_2", null, null, "BOX", "Vault Box B")
        queries.insertOrUpdateLocationQuantity("inv_img_item", "loc_box_img_2", 2)

        queries.insertImageBlob("hash_copy_1", byteArrayOf(1, 2, 3))
        queries.insertImageBlob("hash_copy_2", byteArrayOf(4, 5, 6))

        queries.insertInventoryItemImage("inv_img_1", "inv_img_item", "hash_copy_1", "photo1.jpg", "Front view", 1L, 0L)
        queries.insertInventoryItemImage("inv_img_2", "inv_img_item", "hash_copy_2", "photo2.jpg", "Back view", 0L, 1L)

        val images = queries.getInventoryImagesForReferenceItem("ref_images_test").executeAsList()
        assertEquals(2, images.size)
        assertEquals("inv_img_1", images[0].id)
        assertEquals("hash_copy_1", images[0].image_hash)
        assertEquals("Front view", images[0].caption)
        assertEquals("VF", images[0].condition_code)
        assertTrue(images[0].location_name?.contains("Vault Box A") == true)
        assertTrue(images[0].location_name?.contains("Vault Box B") == true)
        assertEquals(1L, images[0].is_primary)

        assertEquals("inv_img_2", images[1].id)
        assertEquals("hash_copy_2", images[1].image_hash)
        assertEquals("Back view", images[1].caption)
        assertEquals(0L, images[1].is_primary)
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

        queries.insertInventoryItem("inv_1", "ref_full_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_2", "ref_full_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_3", "ref_full_2", null, "WANTED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_4", "ref_full_2", null, "SOLD", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_5", "ref_full_3", null, "TRADED", "{}", null, null, null, null, null, null, null)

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
        queries.updateInventoryItem(null, "WANTED", "{}", null, null, null, null, null, null, null, "inv_1")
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
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )

        // 3. Setup page set and pages
        val pageSetsQueries = database.pageSetsQueries
        pageSetsQueries.insertPageSet(
            id = "ps_1",
            name = "Canada 19th Century",
            country_id = null,
            section_id = null,
            theme_id = null,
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
            header_ = "Canada Jubilee Header",
            header_font = "TB",
            header_font_size = 24.0,
            page_font = "HN",
            page_font_size = 10.0,
            item_font = "HN",
            item_font_size = 8.0,
            mount_color = "Black",
            title = "Canada Jubilee Title",
            title_font = "TB",
            title_font_size = 20.0,
            subtitle = null,
            subtitle_font = "TB",
            subtitle_font_size = 14.0,
            section_title_font = "TB",
            section_title_font_size = 12.0,
            footnote = null,
            page_footer = null,
            header_align = "center",
            page_footer_align = "center",
            title_top_offset = 6.0,
            title_spacing = 3.0,
            subtitle_spacing = 3.0,
            section_title_spacing = 3.0,
            section_intro_spacing = 6.0,
            section_summary_spacing = 6.0,
            footnote_bottom_offset = 4.0,
            default_layout_hint = null,
            default_group_by_size = 0L,
        )
        pageSetsQueries.insertPrintablePage(
            id = "page_1",
            page_set_id = "ps_1",
            sequence = 1L,
            name = "Jubilee Issue",
            set_id = null,
            filter_id = null,
            template_filename = null,
            row_spacing = null,
            col_spacing = null,
            font_family = null,
            font_size = null,
            item_font_family = null,
            item_font_size = null,
            page_width = null,
            page_height = null,
            title = "Page 1 Title Override",
            title_font_family = "TB",
            title_font_size = 22.0,
            header_ = null,
            subtitle = null,
            section_title = null,
            section_intro = null,
            section_summary = null,
            footnote = null,
            page_footer = null,
            title_top_offset = null,
            title_spacing = null,
            subtitle_spacing = null,
            section_title_spacing = null,
            section_intro_spacing = null,
            section_summary_spacing = null,
            footnote_bottom_offset = null,
            search_query = null,
            sort_query = null,
            layout_hint = null,
            show_catalog_code = 1L,
            show_issue_year = 1L,
            group_by_size = 0L,
        )
        pageSetsQueries.insertPrintablePage(
            id = "page_2",
            page_set_id = "ps_1",
            sequence = 2L,
            name = "Page 2 Isolation Check",
            set_id = null,
            filter_id = null,
            template_filename = null,
            row_spacing = null,
            col_spacing = null,
            font_family = null,
            font_size = null,
            item_font_family = null,
            item_font_size = null,
            page_width = null,
            page_height = null,
            title = null,
            title_font_family = null,
            title_font_size = null,
            header_ = null,
            subtitle = null,
            section_title = null,
            section_intro = null,
            section_summary = null,
            footnote = null,
            page_footer = null,
            title_top_offset = null,
            title_spacing = null,
            subtitle_spacing = null,
            section_title_spacing = null,
            section_intro_spacing = null,
            section_summary_spacing = null,
            footnote_bottom_offset = null,
            search_query = null,
            sort_query = null,
            layout_hint = null,
            show_catalog_code = 1L,
            show_issue_year = 1L,
            group_by_size = 0L,
        )

        // 4. Insert elements out of sequence order to test ORDER BY sequence ASC:
        // - Element 2: standalone text element
        pageSetsQueries.insertPageElement(
            id = "elem_text_only",
            page_id = "page_1",
            sequence = 2L,
            element_type = "TEXT",
            reference_item_id = null,
            width = 100.0,
            height = null,
            text_content = "Diamond Jubilee Issue",
            text_alignment = "CENTER",
            font_family = "HN",
            font_size = 10.0,
            h_position = 10.0,
            v_position = 5.0,
            padding = null,
            vspace = null,
            right_padding = null,
            image_path = null,
            image_caption = null,
            show_border = 0L,
        )

        // - Element 1: item element with reference item
        pageSetsQueries.insertPageElement(
            id = "elem_ref_only",
            page_id = "page_1",
            sequence = 1L,
            element_type = "ITEM",
            reference_item_id = "ref_jubilee",
            width = 35.0,
            height = 40.0,
            text_content = null,
            text_alignment = null,
            font_family = null,
            font_size = null,
            h_position = 50.0,
            v_position = 20.0,
            padding = null,
            vspace = null,
            right_padding = null,
            image_path = null,
            image_caption = null,
            show_border = 0L,
        )

        // - Element on Page 2 (should not appear in page_1 query)
        pageSetsQueries.insertPageElement(
            id = "elem_page_2",
            page_id = "page_2",
            sequence = 1L,
            element_type = "TEXT",
            reference_item_id = null,
            width = 50.0,
            height = null,
            text_content = "Page 2 element",
            text_alignment = "LEFT",
            font_family = null,
            font_size = null,
            h_position = 0.0,
            v_position = 0.0,
            padding = null,
            vspace = null,
            right_padding = null,
            image_path = null,
            image_caption = null,
            show_border = 0L,
        )

        // 5. Query printable_page_element_view for page_1
        val elements = pageSetsQueries.getElementsForPage("page_1").executeAsList()
        assertEquals(2, elements.size)

        // Verify Element 1: Reference item
        val refOnly = elements[0]
        assertEquals("elem_ref_only", refOnly.id)
        assertEquals("page_1", refOnly.page_id)
        assertEquals(1L, refOnly.sequence)
        assertEquals("ITEM", refOnly.element_type)
        assertEquals("ref_jubilee", refOnly.reference_item_id)
        assertEquals(35.0, refOnly.width)
        assertEquals(40.0, refOnly.height)
        assertEquals("Queen Victoria Diamond Jubilee 5c", refOnly.reference_title)
        assertEquals(1897L, refOnly.reference_year)
        assertEquals("1897-06-19", refOnly.reference_date)
        assertEquals("5c", refOnly.reference_face_value)
        assertEquals("Canada", refOnly.reference_country_name)
        assertEquals("db://image/img_jubilee", refOnly.reference_image_path)

        // Verify Element 2: Standalone text element
        val textOnly = elements[1]
        assertEquals("elem_text_only", textOnly.id)
        assertEquals("page_1", textOnly.page_id)
        assertEquals(2L, textOnly.sequence)
        assertEquals("TEXT", textOnly.element_type)
        kotlin.test.assertNull(textOnly.reference_item_id)
        assertEquals(100.0, textOnly.width)
        kotlin.test.assertNull(textOnly.height)
        assertEquals("Diamond Jubilee Issue", textOnly.text_content)
        assertEquals("CENTER", textOnly.text_alignment)
        assertEquals(10.0, textOnly.h_position)
        assertEquals(5.0, textOnly.v_position)
        kotlin.test.assertNull(textOnly.reference_title)

        // Verify page_2 query
        val page2Elements = pageSetsQueries.getElementsForPage("page_2").executeAsList()
        assertEquals(1, page2Elements.size)

        val pages = pageSetsQueries.getPagesForPageSet("ps_1").executeAsList()
        assertEquals(2, pages.size)
        assertEquals("Page 1 Title Override", pages[0].title)
        kotlin.test.assertNull(pages[1].title)
        val fetchedSet = pageSetsQueries.getPageSetById("ps_1").executeAsOne()
        assertEquals("Canada Jubilee Title", fetchedSet.title)
    }

    @Test
    fun testPageElementTextAlignmentAllowedValues() {
        val pageSetsQueries = database.pageSetsQueries

        // Setup page_set and printable_page
        pageSetsQueries.insertPageSet(
            id = "test_pageset",
            name = "Test Page Set",
            country_id = null,
            section_id = null,
            theme_id = null,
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
            header_ = null,
            header_font = "TB",
            header_font_size = 24.0,
            page_font = "HN",
            page_font_size = 10.0,
            item_font = "HN",
            item_font_size = 8.0,
            mount_color = "Black",
            title = null,
            title_font = "TB",
            title_font_size = 20.0,
            subtitle = null,
            subtitle_font = "TB",
            subtitle_font_size = 14.0,
            section_title_font = "TB",
            section_title_font_size = 12.0,
            footnote = null,
            page_footer = null,
            header_align = "center",
            page_footer_align = "center",
            title_top_offset = 6.0,
            title_spacing = 3.0,
            subtitle_spacing = 3.0,
            section_title_spacing = 3.0,
            section_intro_spacing = 6.0,
            section_summary_spacing = 6.0,
            footnote_bottom_offset = 4.0,
            default_layout_hint = null,
            default_group_by_size = 0L,
        )
        pageSetsQueries.insertPrintablePage(
            id = "test_page",
            page_set_id = "test_pageset",
            sequence = 1L,
            name = "Page 1",
            set_id = null,
            filter_id = null,
            template_filename = null,
            row_spacing = 5.0,
            col_spacing = 5.0,
            font_family = "HN",
            font_size = 10.0,
            item_font_family = null,
            item_font_size = null,
            page_width = null,
            page_height = null,
            title = null,
            title_font_family = null,
            title_font_size = null,
            header_ = null,
            subtitle = null,
            section_title = null,
            section_intro = null,
            section_summary = null,
            footnote = null,
            page_footer = null,
            title_top_offset = null,
            title_spacing = null,
            subtitle_spacing = null,
            section_title_spacing = null,
            section_intro_spacing = null,
            section_summary_spacing = null,
            footnote_bottom_offset = null,
            search_query = null,
            sort_query = null,
            layout_hint = null,
            show_catalog_code = 1L,
            show_issue_year = 1L,
            group_by_size = 0L,
        )

        val allowedValues = listOf("LEFT", "CENTER", "RIGHT", "JUSTIFY", "FS", "ES", "LS", "L", "C", "R", null)
        allowedValues.forEachIndexed { index, alignment ->
            pageSetsQueries.insertPageElement(
                id = "elem_$index",
                page_id = "test_page",
                sequence = index.toLong(),
                element_type = if (alignment in listOf("FS", "ES", "LS")) "LINE_BREAK" else "TEXT",
                reference_item_id = null,
                width = 100.0,
                height = null,
                text_content = "Element $index",
                text_alignment = alignment,
                font_family = null,
                font_size = null,
                h_position = 0.0,
                v_position = 0.0,
                padding = null,
                vspace = null,
                right_padding = null,
                image_path = null,
                image_caption = null,
                show_border = 0L,
            )
        }

        val elements = pageSetsQueries.getElementsForPage("test_page").executeAsList()
        assertEquals(allowedValues.size, elements.size)
        allowedValues.forEachIndexed { index, expectedAlignment ->
            assertEquals(expectedAlignment, elements[index].text_alignment)
        }

        // Verify invalid alignment fails CHECK constraint
        assertFails {
            pageSetsQueries.insertPageElement(
                id = "elem_invalid",
                page_id = "test_page",
                sequence = 999L,
                element_type = "TEXT",
                reference_item_id = null,
                width = 100.0,
                height = null,
                text_content = "Invalid Element",
                text_alignment = "INVALID_ALIGNMENT",
                font_family = null,
                font_size = null,
                h_position = 0.0,
                v_position = 0.0,
                padding = null,
                vspace = null,
                right_padding = null,
                image_path = null,
                image_caption = null,
                show_border = 0L,
            )
        }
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

        queries.insertInventoryItem("inv_us_1", "ref_us_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_us_2", "ref_us_1", null, "WANTED", "{}", null, null, null, null, null, null, null)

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
        queries.insertInventoryItem("inv_uk_1", "ref_uk_1", null, "OWNED", "{}", null, null, null, null, null, null, null)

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
        queries.insertPublisher("pub_scott", "SC", "Scott", 1L)
        queries.insertPublisher("pub_michel", "MI", "Michel", 1L)
        queries.insertPublisher("pub_empty", "EMP", "Empty Catalog", 0L)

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

        queries.insertPublisherCode("ref_pub_1", "pub_scott", "SC#100", "SC#", 100.0, null)
        queries.insertPublisherCode("ref_pub_2", "pub_scott", "SC#101", "SC#", 101.0, null)
        queries.insertPublisherCode("ref_pub_2", "pub_michel", "MI#200", "MI#", 200.0, null)

        queries.insertInventoryItem("inv_pub_1", "ref_pub_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItem("inv_pub_2", "ref_pub_2", null, "WANTED", "{}", null, null, null, null, null, null, null)

        val summaries = queries.getAllPublisherSummaries().executeAsList()
        assertTrue(summaries.size >= 3)

        val scottSummary = queries.getPublisherSummaryById("pub_scott").executeAsOne()
        assertEquals("pub_scott", scottSummary.id)
        assertEquals("SC", scottSummary.code)
        assertEquals("Scott", scottSummary.name)
        assertEquals(1L, scottSummary.is_pricing_catalog)
        assertEquals(2L, scottSummary.total_reference_items)
        assertEquals(2L, scottSummary.total_inventory_items)
        assertEquals(1L, scottSummary.owned_count)
        assertEquals(1L, scottSummary.wanted_count)

        val michelSummary = queries.getPublisherSummaryById("pub_michel").executeAsOne()
        assertEquals(1L, michelSummary.is_pricing_catalog)
        assertEquals(1L, michelSummary.total_reference_items)
        assertEquals(1L, michelSummary.total_inventory_items)
        assertEquals(0L, michelSummary.owned_count)
        assertEquals(1L, michelSummary.wanted_count)

        val emptySummary = queries.getPublisherSummaryById("pub_empty").executeAsOne()
        assertEquals(0L, emptySummary.is_pricing_catalog)
        assertEquals(0L, emptySummary.total_reference_items)
        assertEquals(0L, emptySummary.total_inventory_items)
        assertEquals(0L, emptySummary.owned_count)
        assertEquals(0L, emptySummary.wanted_count)
    }

    @Test
    fun testLocationViewHierarchicalPath() {
        // Hierarchy: Room 1 -> Bookshelf A -> Box 1
        queries.insertLocation("loc_room", null, null, "ROOM", "Room 1")
        queries.insertLocation("loc_shelf", null, "loc_room", "SHELF", "Bookshelf A")
        queries.insertLocation("loc_box", null, "loc_shelf", "BOX", "Box 1")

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
    fun testSavedFilterView() {
        queries.insertCategory("cat_stamps_ds", "stamps_ds", "Stamps Category", "[]", "[]", null)
        queries.insertCategory("cat_coins_ds", "coins_ds", "Coins Category", "[]", "[]", null)

        queries.insertSavedFilter("ds_1", "cat_stamps_ds", "Rare Stamps", "year < 1900", "year ASC", "CATALOG")
        queries.insertSavedFilter("ds_2", "cat_stamps_ds", "Wanted Stamps", "status = 'WANTED'", null, "INVENTORY")
        queries.insertSavedFilter("ds_3", "cat_coins_ds", "Silver Coins", "face_value > 1", null, "CATALOG")

        val allViews = queries.getAllSavedFilterViews().executeAsList()
        assertEquals(3, allViews.size)

        val stampsFilters = queries.getSavedFilterViewsByCategory("cat_stamps_ds").executeAsList()
        assertEquals(2, stampsFilters.size)
        assertEquals("Rare Stamps", stampsFilters[0].name)
        assertEquals("Stamps Category", stampsFilters[0].category_name)
        assertEquals("stamps_ds", stampsFilters[0].category_code)

        val inventoryOnly = queries.getSavedFilterViewsByCategoryAndTarget("cat_stamps_ds", listOf("INVENTORY")).executeAsList()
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
        queries.insertLocation("loc_stamp_box", "cat_stamps", null, "BOX", "Storage Box")
        queries.insertLocation("loc_coin_box", "cat_coins", null, "BOX", "Storage Box")
        queries.insertLocation("loc_global_box", null, null, "BOX", "Global Box")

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

    @Test
    fun testInventorySummaryFinancialsAndStatusValues() {
        queries.insertCategory("cat_summary_fin", "CSF", "Summary Fin Cat", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_summary_fin",
            data_source_id = null,
            data_source_item_id = null,
            category_id = "cat_summary_fin",
            country_id = null,
            title = "Summary Fin Item",
            issue_year = 2020,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
        val statuses = listOf("OWNED", "WANTED", "SOLD", "TRADED", "IN_TRANSIT")
        statuses.forEachIndexed { index, status ->
            queries.insertInventoryItem(
                id = "inv_status_$index",
                reference_item_id = "ref_summary_fin",
                condition_id = null,
                status = status,
                custom_attributes = "{}",
                acquisition_date = "2024-01-01",
                acquisition_date_num = 20240101L,
                acquired_from = "Vendor $index",
                sold_date = if (status == "SOLD" || status == "TRADED") "2024-06-01" else null,
                sold_date_num = if (status == "SOLD" || status == "TRADED") 20240601L else null,
                sold_to = null,
                disposition_notes = if (status == "SOLD" || status == "TRADED") "Buyer $index" else null,
            )
            queries.insertInventoryItemFinancial(
                inventory_item_id = "inv_status_$index",
                currency = "USD",
                purchase_price = 100.0,
                original_purchase_price = null,
                original_currency = null,
                cost_additional = 0.0,
                current_value = 150.0,
                replacement_value = null,
                sold_price = if (status == "SOLD" || status == "TRADED") 180.0 else null,
            )
        }

        val summaries = queries.getInventorySummaryForReferenceItem("ref_summary_fin").executeAsList()
        assertEquals(5, summaries.size)

        val soldSummary = summaries.first { it.status == "SOLD" }
        assertEquals(100.0, soldSummary.purchase_price)
        assertEquals(150.0, soldSummary.current_value)
        assertEquals(180.0, soldSummary.sold_price)
        assertEquals("2024-06-01", soldSummary.sold_date)
        assertEquals("Buyer 2", soldSummary.disposition_notes)
        assertEquals(80.0, soldSummary.realized_gain_loss) // 180 - 100
        assertEquals(50.0, soldSummary.unrealized_gain_loss) // 150 - 100

        val inTransitSummary = summaries.first { it.status == "IN_TRANSIT" }
        assertEquals("IN_TRANSIT", inTransitSummary.status)
        assertEquals(50.0, inTransitSummary.unrealized_gain_loss)
        kotlin.test.assertNull(inTransitSummary.sold_price)
        kotlin.test.assertNull(inTransitSummary.realized_gain_loss)
    }

    @Test
    fun testReferenceItemNotesCRUDAndOrdering() {
        queries.insertReferenceItem(
            id = "ref_note_1",
            data_source_id = "src1",
            data_source_item_id = "rn1",
            category_id = "stamps",
            country_id = null,
            title = "Reference Note Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101L,
            face_value = "10p",
            face_value_num = 0.10,
            denomination_id = null,
            details = "{}",
        )

        // Insert first note (older)
        itemNotesQueries.insertReferenceItemNote(
            id = "note_1",
            reference_item_id = "ref_note_1",
            note_date = "2024-01-15",
            note_date_num = 20240115L,
            title = "First Note",
            content = "Acquisition research",
            created_at = "2024-01-15 10:00:00",
        )

        // Insert second note (newer)
        itemNotesQueries.insertReferenceItemNote(
            id = "note_2",
            reference_item_id = "ref_note_1",
            note_date = "2024-06-20",
            note_date_num = 20240620L,
            title = null,
            content = "Mid year valuation check",
            created_at = "2024-06-20 10:00:00",
        )

        val notes = itemNotesQueries.getNotesForReferenceItem("ref_note_1").executeAsList()
        assertEquals(2, notes.size)
        // Reverse-chronological order: note_2 first, then note_1
        assertEquals("note_2", notes[0].id)
        assertEquals("2024-06-20", notes[0].note_date)
        kotlin.test.assertNull(notes[0].title)
        assertEquals("Mid year valuation check", notes[0].content)

        assertEquals("note_1", notes[1].id)
        assertEquals("2024-01-15", notes[1].note_date)
        assertEquals("First Note", notes[1].title)

        // Update note_1
        itemNotesQueries.updateReferenceItemNote(
            note_date = "2024-01-16",
            note_date_num = 20240116L,
            title = "Updated First Note",
            content = "Updated research findings",
            id = "note_1",
        )
        val updatedNotes = itemNotesQueries.getNotesForReferenceItem("ref_note_1").executeAsList()
        val updatedNote1 = updatedNotes.first { it.id == "note_1" }
        assertEquals("Updated First Note", updatedNote1.title)
        assertEquals("Updated research findings", updatedNote1.content)
        assertEquals(20240116L, updatedNote1.note_date_num)

        // Delete note_2
        itemNotesQueries.deleteReferenceItemNote("note_2")
        val remainingNotes = itemNotesQueries.getNotesForReferenceItem("ref_note_1").executeAsList()
        assertEquals(1, remainingNotes.size)
        assertEquals("note_1", remainingNotes[0].id)
    }

    @Test
    fun testReferenceItemNotesCascadeDelete() {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        queries.insertCategory("cat_cascade", "code_cascade", "Cascade Cat", "[]", "[]", null)
        queries.insertDataSource("ds_cascade", "DS Cascade", "dsc")
        queries.insertReferenceItem(
            id = "ref_cascade",
            data_source_id = "ds_cascade",
            data_source_item_id = "rc1",
            category_id = "cat_cascade",
            country_id = null,
            title = "Cascade Reference",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101L,
            face_value = "5p",
            face_value_num = 0.05,
            denomination_id = null,
            details = "{}",
        )
        itemNotesQueries.insertReferenceItemNote(
            id = "note_cascade_1",
            reference_item_id = "ref_cascade",
            note_date = "2024-03-01",
            note_date_num = 20240301L,
            title = "Will cascade",
            content = "This note should be deleted when ref_cascade is deleted",
            created_at = null,
        )
        assertEquals(1, itemNotesQueries.getNotesForReferenceItem("ref_cascade").executeAsList().size)

        // Delete the parent reference item
        queries.deleteReferenceItem("ref_cascade")
        assertEquals(0, itemNotesQueries.getNotesForReferenceItem("ref_cascade").executeAsList().size)
    }

    @Test
    fun testInventoryItemNotesCRUDAndCascadeDelete() {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        queries.insertCategory("cat_inv_notes", "code_inv_notes", "Inv Notes Cat", "[]", "[]", null)
        queries.insertDataSource("ds_inv_notes", "DS Inv Notes", "dsin")
        queries.insertReferenceItem(
            id = "ref_inv_parent",
            data_source_id = "ds_inv_notes",
            data_source_item_id = "rip1",
            category_id = "cat_inv_notes",
            country_id = null,
            title = "Parent Item",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101L,
            face_value = "5p",
            face_value_num = 0.05,
            denomination_id = null,
            details = "{}",
        )
        queries.insertInventoryItem(
            id = "inv_specimen_1",
            reference_item_id = "ref_inv_parent",
            condition_id = null,
            status = "OWNED",
            acquisition_date = "2024-02-01",
            acquisition_date_num = 20240201L,
            acquired_from = "Auction House",
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
            custom_attributes = "{}",
        )

        itemNotesQueries.insertInventoryItemNote(
            id = "inv_note_1",
            inventory_item_id = "inv_specimen_1",
            note_date = "2024-02-10",
            note_date_num = 20240210L,
            title = "Certificate verified",
            content = "BPA certificate checked",
            created_at = null,
        )
        itemNotesQueries.insertInventoryItemNote(
            id = "inv_note_2",
            inventory_item_id = "inv_specimen_1",
            note_date = "2024-05-15",
            note_date_num = 20240515L,
            title = "Hingeless mount",
            content = "Moved to new Lindner album page",
            created_at = null,
        )

        val invNotes = itemNotesQueries.getNotesForInventoryItem("inv_specimen_1").executeAsList()
        assertEquals(2, invNotes.size)
        // Reverse-chronological order: inv_note_2 first
        assertEquals("inv_note_2", invNotes[0].id)
        assertEquals("inv_note_1", invNotes[1].id)

        // Delete parent inventory item
        queries.deleteInventoryItem("inv_specimen_1")
        assertEquals(0, itemNotesQueries.getNotesForInventoryItem("inv_specimen_1").executeAsList().size)
    }
}
