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

package org.edranor.omnix.importer

import org.edranor.omnix.database.Reference_item_view
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ColnectVariantNormalizerTest {
    private val normalizer = ColnectVariantNormalizer()

    @Suppress("LongParameterList")
    private fun createItemView(
        id: String,
        dataSourceItemId: String,
        details: String,
        minorVariantRootDataSourceItemId: String? = null,
        issueDateNum: Long? = 20000101L,
        title: String = "Test Item",
        dataSourceId: String? = "src_colnect",
    ): Reference_item_view {
        return Reference_item_view(
            id = id,
            category_id = "cat1",
            category_code = "stamps",
            category_name = "Stamps",
            country_id = null,
            country_name = null,
            country_code = null,
            country_display_name = null,
            country_short_name = null,
            section_id = null,
            section_name = null,
            section_display_name = null,
            title = title,
            issue_year = 2000,
            issue_date = "2000-01-01",
            issue_date_num = issueDateNum,
            face_value = "1.0",
            face_value_num = 1.0,
            face_value_inscription = null,
            additional_text = null,
            denomination_id = null,
            denomination_name = null,
            denomination_symbol = null,
            denomination_display_name = null,
            denomination_is_symbol_prefix = null,
            data_source_id = dataSourceId,
            data_source_item_id = dataSourceItemId,
            details = details,
            major_variant_root_data_source_id = null,
            major_variant_root_data_source_item_id = null,
            minor_variant_root_data_source_id = if (minorVariantRootDataSourceItemId != null) dataSourceId else null,
            minor_variant_root_data_source_item_id = minorVariantRootDataSourceItemId,
            overprint_root_data_source_id = null,
            overprint_root_data_source_item_id = null,
            catalog_code = null,
            catalog_code_prefix = null,
            catalog_code_number = null,
            catalog_code_suffix = null,
            default_catalog_name = null,
            default_catalog_full_name = null,
            all_catalogs_string = "",
            source_code = "colnect",
            source_full_name = "Colnect",
            created_at = "2026-01-01",
            updated_at = "2026-01-01",
            primary_image_path = null,
            alt_image_path = null,
            all_images_string = "",
            subject = null,
        )
    }

    @Test
    fun testExplicitRootItemMatchingGroupId() {
        val rootItem =
            createItemView(
                id = "root1",
                dataSourceItemId = "colnect_group_1",
                details = "{}",
            )
        val variantItem =
            createItemView(
                id = "var1",
                dataSourceItemId = "item_123",
                details = """{"ColnectGroupId":"colnect_group_1"}""",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(rootItem, variantItem))

        assertEquals(2, updates.size)
        val rootUpdate = updates.find { it.referenceItemId == "root1" }
        val varUpdate = updates.find { it.referenceItemId == "var1" }

        assertEquals("colnect_group_1", rootUpdate?.rootDataSourceItemId)
        assertEquals("colnect_group_1", varUpdate?.rootDataSourceItemId)
        assertEquals("MINOR", rootUpdate?.variantType)
        assertEquals("MINOR", varUpdate?.variantType)
    }

    @Test
    fun testColnectVariantGroupIdField() {
        val rootItem =
            createItemView(
                id = "root2",
                dataSourceItemId = "colnect_parent_ref",
                details = "{}",
            )
        val variantItem =
            createItemView(
                id = "var2",
                dataSourceItemId = "item_456",
                details = """{"ColnectVariantGroupId":"colnect_parent_ref"}""",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(rootItem, variantItem))
        assertEquals(2, updates.size)
        assertEquals("colnect_parent_ref", updates.find { it.referenceItemId == "var2" }?.rootDataSourceItemId)
    }

    @Test
    fun testHeuristicRootSelectionExcludingVariantFields() {
        val baseItem =
            createItemView(
                id = "base",
                dataSourceItemId = "base_ref",
                details = """{"ColnectGroupId":"group_common","Color":"Red"}""",
                issueDateNum = 20050101L,
                title = "Base Item",
            )
        val subVariant =
            createItemView(
                id = "sub",
                dataSourceItemId = "sub_ref",
                details = """{"ColnectGroupId":"group_common","Variant Year":"2005"}""",
                // even though earlier, it has Variant Year
                issueDateNum = 20000101L,
                title = "Sub Variant",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(baseItem, subVariant))
        // baseItem should be selected as root because subVariant has "Variant Year"
        assertEquals(2, updates.size)
        assertEquals("base_ref", updates.find { it.referenceItemId == "base" }?.rootDataSourceItemId)
        assertEquals("base_ref", updates.find { it.referenceItemId == "sub" }?.rootDataSourceItemId)
    }

    @Test
    fun testTieBreakerEarliestDateAndShortestTitle() {
        val earlierItem =
            createItemView(
                id = "earlier",
                dataSourceItemId = "early_ref",
                details = """{"ColnectGroupId":"group_tie"}""",
                issueDateNum = 19900101L,
                title = "Long Title For Earlier Item",
            )
        val laterItem =
            createItemView(
                id = "later",
                dataSourceItemId = "late_ref",
                details = """{"ColnectGroupId":"group_tie"}""",
                issueDateNum = 20000101L,
                title = "Short",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(earlierItem, laterItem))
        // earlierItem has lower issueDateNum
        assertEquals("early_ref", updates.find { it.referenceItemId == "earlier" }?.rootDataSourceItemId)
        assertEquals("early_ref", updates.find { it.referenceItemId == "later" }?.rootDataSourceItemId)
    }

    @Test
    fun testNoUpdatesWhenAlreadyMatchingRoot() {
        val rootItem =
            createItemView(
                id = "root",
                dataSourceItemId = "group_100",
                minorVariantRootDataSourceItemId = "group_100",
                details = "{}",
            )
        val varItem =
            createItemView(
                id = "var",
                dataSourceItemId = "item_200",
                minorVariantRootDataSourceItemId = "group_100",
                details = """{"ColnectGroupId":"group_100"}""",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(rootItem, varItem))
        assertTrue(updates.isEmpty(), "No updates needed when items already link to root")
    }

    @Test
    fun testJsonNullAndLiteralNullGroupIdIgnored() {
        val item1 =
            createItemView(
                id = "item1",
                dataSourceItemId = "ref1",
                details = """{"ColnectGroupId": null}""",
            )
        val item2 =
            createItemView(
                id = "item2",
                dataSourceItemId = "ref2",
                details = """{"ColnectGroupId": "null"}""",
            )
        val item3 =
            createItemView(
                id = "item3",
                dataSourceItemId = "ref3",
                details = """{"ColnectGroupId": "   "}""",
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(item1, item2, item3))
        assertTrue(updates.isEmpty(), "Items with null/empty/blank ColnectGroupId must not be grouped together")
    }

    @Test
    fun testEmptyVariantIndicatorDoesNotDisqualifyRoot() {
        val baseItem =
            createItemView(
                id = "base",
                dataSourceItemId = "base_ref",
                details = """{"ColnectGroupId":"group_indicator","Variant Year":""}""",
                issueDateNum = 20000101L,
            )
        val subVariant =
            createItemView(
                id = "sub",
                dataSourceItemId = "sub_ref",
                details = """{"ColnectGroupId":"group_indicator","Variant Year":"2005"}""",
                issueDateNum = 19990101L,
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(baseItem, subVariant))
        assertEquals(2, updates.size)
        assertEquals("base_ref", updates.find { it.referenceItemId == "base" }?.rootDataSourceItemId)
        assertEquals("base_ref", updates.find { it.referenceItemId == "sub" }?.rootDataSourceItemId)
    }

    @Test
    fun testItemWithoutDataSourceItemIdNotSelectedAsRoot() {
        val itemNoRef =
            createItemView(
                id = "no_ref",
                dataSourceItemId = "",
                details = """{"ColnectGroupId":"group_valid"}""",
                issueDateNum = 19000101L,
            )
        val itemWithRef =
            createItemView(
                id = "with_ref",
                dataSourceItemId = "valid_ref",
                details = """{"ColnectGroupId":"group_valid"}""",
                issueDateNum = 20000101L,
            )

        val updates = normalizer.computeMinorVariantUpdates(listOf(itemNoRef, itemWithRef))
        assertEquals(2, updates.size)
        assertEquals("valid_ref", updates.find { it.referenceItemId == "no_ref" }?.rootDataSourceItemId)
        assertEquals("valid_ref", updates.find { it.referenceItemId == "with_ref" }?.rootDataSourceItemId)
    }
}
