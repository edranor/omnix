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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueryColumnRegistryTest {
    @Test
    fun testAllMappingsContainValidExpressionsAndAliases() {
        val mappings = QueryColumnRegistry.allMappings
        assertTrue(mappings.isNotEmpty())
        for (mapping in mappings) {
            assertTrue(mapping.sqlExpression.isNotBlank())
            assertTrue(mapping.aliases.isNotEmpty())
            for (alias in mapping.aliases) {
                assertEquals(
                    mapping.sqlExpression,
                    QueryColumnRegistry.resolveColumn(alias.lowercase()),
                    "Failed to resolve alias '$alias' to '${mapping.sqlExpression}'",
                )
            }
        }
    }

    @Test
    fun testCoreFieldAliasesResolution() {
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("country"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("country.name"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("country_name"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("country name"))

        assertEquals("country_code", QueryColumnRegistry.resolveColumn("country.code"))
        assertEquals("country_code", QueryColumnRegistry.resolveColumn("country_code"))
        assertEquals("country_code", QueryColumnRegistry.resolveColumn("country code"))

        assertEquals("country_display_name", QueryColumnRegistry.resolveColumn("country.display_name"))
        assertEquals("country_display_name", QueryColumnRegistry.resolveColumn("country_display_name"))
        assertEquals("country_display_name", QueryColumnRegistry.resolveColumn("display name"))
        assertEquals("country_display_name", QueryColumnRegistry.resolveColumn("country.short_name"))
        assertEquals("country_display_name", QueryColumnRegistry.resolveColumn("country_short_name"))

        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("year"))
        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("issue_year"))
        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("issue year"))

        assertEquals("issue_date_num", QueryColumnRegistry.resolveColumn("issued"))
        assertEquals("issue_date_num", QueryColumnRegistry.resolveColumn("date"))
        assertEquals("issue_date_num", QueryColumnRegistry.resolveColumn("issue_date"))
        assertEquals("issue_date_num", QueryColumnRegistry.resolveColumn("issue_date_num"))

        assertEquals("default_catalog_name", QueryColumnRegistry.resolveColumn("publisher"))
        assertEquals("default_catalog_name", QueryColumnRegistry.resolveColumn("default_catalog_name"))
        assertEquals("default_catalog_name", QueryColumnRegistry.resolveColumn("publisher_code"))

        assertEquals("default_catalog_full_name", QueryColumnRegistry.resolveColumn("publisher.name"))
        assertEquals("default_catalog_full_name", QueryColumnRegistry.resolveColumn("default_catalog_full_name"))

        assertEquals("section_name", QueryColumnRegistry.resolveColumn("section"))
        assertEquals("section_name", QueryColumnRegistry.resolveColumn("section.name"))
        assertEquals("section_name", QueryColumnRegistry.resolveColumn("section_name"))
        assertEquals("section_name", QueryColumnRegistry.resolveColumn("section name"))
        assertEquals("section_name", QueryColumnRegistry.resolveColumn("catalog_section"))
        assertEquals("section_name", QueryColumnRegistry.resolveColumn("catalog section"))

        assertEquals("section_display_name", QueryColumnRegistry.resolveColumn("section.display_name"))
        assertEquals("section_display_name", QueryColumnRegistry.resolveColumn("section_display_name"))

        assertEquals("section_id", QueryColumnRegistry.resolveColumn("section.id"))
        assertEquals("section_id", QueryColumnRegistry.resolveColumn("section_id"))
        assertEquals("section_id", QueryColumnRegistry.resolveColumn("section id"))
    }

    @Test
    fun testVariantFieldsResolution() {
        assertEquals(
            "major_variant_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("major_variant"),
        )
        assertEquals(
            "major_variant_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("major_variant_root_data_source_item_id"),
        )
        assertEquals(
            "major_variant_root_data_source_id",
            QueryColumnRegistry.resolveColumn("major_variant_root_data_source_id"),
        )

        assertEquals(
            "minor_variant_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("minor_variant"),
        )
        assertEquals(
            "minor_variant_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("minor_variant_root_data_source_item_id"),
        )
        assertEquals(
            "minor_variant_root_data_source_id",
            QueryColumnRegistry.resolveColumn("minor_variant_root_data_source_id"),
        )

        assertEquals(
            "overprint_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("overprint"),
        )
        assertEquals(
            "overprint_root_data_source_item_id",
            QueryColumnRegistry.resolveColumn("overprint_root_data_source_item_id"),
        )
        assertEquals(
            "overprint_root_data_source_id",
            QueryColumnRegistry.resolveColumn("overprint_root_data_source_id"),
        )
    }

    @Test
    fun testJsonDetailFieldsResolution() {
        assertEquals("json_extract(details, '$.Format')", QueryColumnRegistry.resolveColumn("format"))
        assertEquals("json_extract(details, '$.Series')", QueryColumnRegistry.resolveColumn("series"))
        assertEquals("json_extract(details, '$.Emission')", QueryColumnRegistry.resolveColumn("emission"))
        assertEquals("json_extract(details, '$.Emission')", QueryColumnRegistry.resolveColumn("emissions"))
        assertEquals(
            "COALESCE(json_extract(details, '$.Color'), json_extract(details, '$.Colors'))",
            QueryColumnRegistry.resolveColumn("color"),
        )
        assertEquals(
            "COALESCE(json_extract(details, '$.Color'), json_extract(details, '$.Colors'))",
            QueryColumnRegistry.resolveColumn("colors"),
        )
    }

    @Test
    fun testInventoryFieldsResolution() {
        assertEquals("status", QueryColumnRegistry.resolveColumn("status"))
        assertEquals("purchase_price", QueryColumnRegistry.resolveColumn("purchase_price"))
        assertEquals("purchase_price", QueryColumnRegistry.resolveColumn("purchaseprice"))
        assertEquals("acquisition_date", QueryColumnRegistry.resolveColumn("acquisition_date"))
        assertEquals("quantity", QueryColumnRegistry.resolveColumn("quantity"))
        assertEquals("rating", QueryColumnRegistry.resolveColumn("rating"))
        assertEquals("location", QueryColumnRegistry.resolveColumn("location"))
        assertEquals("condition_grade", QueryColumnRegistry.resolveColumn("condition"))
        assertEquals("condition_grade", QueryColumnRegistry.resolveColumn("condition_grade"))
        assertEquals("condition_grade", QueryColumnRegistry.resolveColumn("grade"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("condition_code"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("condition code"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("condition_grade.code"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("grade_code"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition_name"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition name"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition_description"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition_grade.description"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition_grade.name"))
        assertEquals("id", QueryColumnRegistry.resolveColumn("inventory_id"))

        val statusField = QueryColumnRegistry.resolveField("status")
        assertNotNull(statusField)
        assertEquals(QueryFieldScope.INVENTORY, statusField.scope)
        assertEquals("inventory_item_view", statusField.tableName)
        assertEquals("Inventory", statusField.entityGroup)
        assertEquals("Status", statusField.displayLabel)

        val imageField = QueryColumnRegistry.resolveField("image")
        assertNotNull(imageField)
        assertEquals(QueryFieldScope.ITEM, imageField.scope)
        assertEquals("reference_item_view", imageField.tableName)
        assertEquals("Item", imageField.entityGroup)
        assertEquals("Primary Image", imageField.displayLabel)
        assertEquals(listOf("IS NULL", "IS NOT NULL", "=", "!="), imageField.supportedOperators)

        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        assertEquals("condition_code", builder.mapFieldToColumn("Condition Code"))
        assertEquals("condition_description", builder.mapFieldToColumn("Condition Name"))

        val catalogOnlyBuilder = DynamicQueryBuilder(isInventoryQuery = false)
        assertEquals(
            "(SELECT inv.condition_code FROM inventory_item_view inv WHERE inv.reference_item_id = reference_item_view.id LIMIT 1)",
            catalogOnlyBuilder.mapFieldToColumn("Condition Code"),
        )
        assertEquals(
            "(SELECT inv.status FROM inventory_item_view inv WHERE inv.reference_item_id = reference_item_view.id LIMIT 1)",
            catalogOnlyBuilder.mapFieldToColumn("Status"),
        )
    }

    @Test
    fun testUnmappedFieldReturnsNull() {
        assertNull(QueryColumnRegistry.resolveColumn("unknown_field_name"))
        assertNull(QueryColumnRegistry.resolveColumn("custom_attribute"))
    }

    @Test
    fun testCaseInsensitiveAndWhitespaceResolution() {
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("Country"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("COUNTRY"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("  country  "))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("  Country.Name  "))
        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("  YEAR  "))
        assertEquals("default_catalog_name", QueryColumnRegistry.resolveColumn("PUBLISHER"))
    }

    @Test
    fun testCamelCaseAndSnakeCaseDualAliasesResolution() {
        assertEquals("catalog_code", QueryColumnRegistry.resolveColumn("catalog_code"))
        assertEquals("catalog_code", QueryColumnRegistry.resolveColumn("catalogCode"))
        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("issue_year"))
        assertEquals("issue_year", QueryColumnRegistry.resolveColumn("issueYear"))
        assertEquals("purchase_price", QueryColumnRegistry.resolveColumn("purchase_price"))
        assertEquals("purchase_price", QueryColumnRegistry.resolveColumn("purchasePrice"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("country_name"))
        assertEquals("country_name", QueryColumnRegistry.resolveColumn("countryName"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("condition_code"))
        assertEquals("condition_code", QueryColumnRegistry.resolveColumn("conditionCode"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("condition_name"))
        assertEquals("condition_description", QueryColumnRegistry.resolveColumn("conditionName"))
    }

    @Test
    fun testDynamicQueryBuilderFallbackForUnmappedFields() {
        val builder = DynamicQueryBuilder()
        assertEquals(
            "json_extract(details, '$.CustomProperty')",
            builder.mapFieldToColumn("CustomProperty"),
        )
        assertEquals(
            "json_extract(details, '$.SpecialTrait')",
            builder.mapFieldToColumn("SpecialTrait"),
        )
        assertNull(builder.mapFieldToColumn(""))
        assertNull(builder.mapFieldToColumn("   "))
    }

    @Test
    fun testDynamicQueryBuilderConstants() {
        assertNotNull(DynamicQueryBuilder.DEFAULT_ORDER_BY)
        assertTrue(DynamicQueryBuilder.DEFAULT_ORDER_BY.startsWith("ORDER BY"))
        assertTrue(DynamicQueryBuilder.TEXT_SEARCH_COLUMNS.contains("title"))
        assertTrue(DynamicQueryBuilder.TEXT_SEARCH_COLUMNS.contains("issue_year"))
        assertTrue(DynamicQueryBuilder.TEXT_SEARCH_COLUMNS.contains("country_name"))
        assertTrue(DynamicQueryBuilder.TEXT_SEARCH_COLUMNS.contains("catalog_code"))
    }
}
