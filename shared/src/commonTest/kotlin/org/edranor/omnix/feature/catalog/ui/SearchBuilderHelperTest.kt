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

package org.edranor.omnix.feature.catalog.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchBuilderHelperTest {
    private val fieldGroups = SearchBuilderHelper.getFieldGroups()

    @Test
    fun testParseExclusionQueryResolvesToItemAndId() {
        val query = "id NOT IN ('uuid1', 'uuid2')"
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(1, conditions.size)
        val cond = conditions[0]
        assertEquals("Item", cond.entity)
        assertEquals("ID", cond.attribute)
        assertEquals("NOT IN", cond.operator)
        assertEquals("uuid1, uuid2", cond.value)
    }

    @Test
    fun testParseCompoundExclusionQuery() {
        val query = "country = GB AND id NOT IN ('uuid1')"
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(2, conditions.size)
        assertEquals("Country", conditions[0].entity)
        assertEquals("Name", conditions[0].attribute)
        assertEquals("=", conditions[0].operator)
        assertEquals("GB", conditions[0].value)
        assertEquals("AND", conditions[0].logicalOp)

        assertEquals("Item", conditions[1].entity)
        assertEquals("ID", conditions[1].attribute)
        assertEquals("NOT IN", conditions[1].operator)
        assertEquals("uuid1", conditions[1].value)
    }

    @Test
    fun testParseUuidAliasResolvesToItemAndId() {
        val query = "uuid NOT IN ('uuid-test')"
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(1, conditions.size)
        assertEquals("Item", conditions[0].entity)
        assertEquals("ID", conditions[0].attribute)
        assertEquals("NOT IN", conditions[0].operator)
        assertEquals("uuid-test", conditions[0].value)
    }

    @Test
    fun testBuildQueryStringWithNotIn() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "ID",
                    operator = "NOT IN",
                    value = "uuid1, uuid2",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("id NOT IN ('uuid1', 'uuid2')", query)
    }

    @Test
    fun testBuildQueryStringWithCompoundConditions() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Country",
                    attribute = "Name",
                    operator = "=",
                    value = "GB",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Item",
                    attribute = "ID",
                    operator = "NOT IN",
                    value = "uuid1",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("country.name = GB AND id NOT IN ('uuid1')", query)
    }

    @Test
    fun testBuildQueryStringWithInOperator() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "Year",
                    operator = "IN",
                    value = "1937, 1938",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("year IN ('1937', '1938')", query)
    }

    @Test
    fun testParseEmptyQueryReturnsDefaultCondition() {
        val conditions = SearchBuilderHelper.parseQueryToConditions("", fieldGroups)
        assertEquals(1, conditions.size)
        assertEquals("Item", conditions[0].entity)
        assertEquals("Title", conditions[0].attribute)
        assertEquals("=", conditions[0].operator)
        assertEquals("", conditions[0].value)
    }

    @Test
    fun testParseGlobAndNotGlobQuery() {
        val query = "catalog.code GLOB \"GB*[0-9]\" AND catalog.code NOT GLOB \"*[a-z]\""
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(2, conditions.size)
        assertEquals("Item", conditions[0].entity)
        assertEquals("Catalog Code", conditions[0].attribute)
        assertEquals("GLOB", conditions[0].operator)
        assertEquals("GB*[0-9]", conditions[0].value)
        assertEquals("AND", conditions[0].logicalOp)

        assertEquals("Item", conditions[1].entity)
        assertEquals("Catalog Code", conditions[1].attribute)
        assertEquals("NOT GLOB", conditions[1].operator)
        assertEquals("*[a-z]", conditions[1].value)
    }

    @Test
    fun testBuildQueryStringWithGlobAndNotGlob() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "Catalog Code",
                    operator = "GLOB",
                    value = "GB*[0-9]",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Item",
                    attribute = "Catalog Code",
                    operator = "NOT GLOB",
                    value = "*[a-z]",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("catalog.code GLOB \"GB*[0-9]\" AND catalog.code NOT GLOB \"*[a-z]\"", query)
    }

    @Test
    fun testPrimaryImageFieldAndNullOperators() {
        val query = "image IS NULL"
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)
        assertEquals(1, conditions.size)
        assertEquals("Item", conditions[0].entity)
        assertEquals("Primary Image", conditions[0].attribute)
        assertEquals("IS NULL", conditions[0].operator)

        val builtQuery = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("image IS NULL", builtQuery)

        val notNullQuery = "image IS NOT NULL"
        val notNullConditions = SearchBuilderHelper.parseQueryToConditions(notNullQuery, fieldGroups)
        assertEquals("IS NOT NULL", notNullConditions[0].operator)
        assertEquals("image IS NOT NULL", SearchBuilderHelper.buildQueryString(notNullConditions, fieldGroups))
    }

    @Test
    fun testFieldSpecificOperatorsForPrimaryImage() {
        val imageOps = SearchBuilderHelper.getOperatorsForField("Item", "Primary Image")
        assertEquals(listOf("IS NULL", "IS NOT NULL", "=", "!="), imageOps)

        val titleOps = SearchBuilderHelper.getOperatorsForField("Item", "Title")
        assertEquals(SearchBuilderHelper.OPERATORS, titleOps)
    }

    @Test
    fun testInventoryFieldGroupsAndResolution() {
        val invGroups = SearchBuilderHelper.getFieldGroups(showInventoryFields = true)
        val invMap = invGroups["Inventory"]
        kotlin.test.assertNotNull(invMap)
        assertEquals("status", invMap["Status"])
        assertEquals("sold_price", invMap["Sold Price"])
        assertEquals("purchase_price", invMap["Purchase Price"])

        val query = "sold_price > 100"
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, invGroups)
        assertEquals(1, conditions.size)
        assertEquals("Inventory", conditions[0].entity)
        assertEquals("Sold Price", conditions[0].attribute)
        assertEquals(">", conditions[0].operator)
        assertEquals("100", conditions[0].value)
    }

    @Test
    fun testFieldGroupsAndAttributesAreSortedAlphabetically() {
        val groups =
            SearchBuilderHelper.getFieldGroups(
                dynamicDetailFields = listOf("Zebra Custom", "Alpha Custom"),
                showInventoryFields = true,
            )

        // Verify entity groups are sorted alphabetically (case-insensitive)
        val entityKeys = groups.keys.toList()
        val expectedEntityKeys = entityKeys.sortedWith(compareBy(String::lowercase))
        assertEquals(expectedEntityKeys, entityKeys)

        // Verify each entity's attribute fields are sorted alphabetically
        for ((entity, attributes) in groups) {
            val attrKeys = attributes.keys.toList()
            val expectedAttrKeys = attrKeys.sortedWith(compareBy(String::lowercase))
            assertEquals(
                expectedAttrKeys,
                attrKeys,
                "Attributes under entity '$entity' are not sorted alphabetically",
            )
        }

        // Verify dynamic custom fields are sorted in Details group
        val detailAttrs = groups["Details"]?.keys?.toList() ?: emptyList()
        kotlin.test.assertTrue(detailAttrs.contains("Alpha Custom"))
        kotlin.test.assertTrue(detailAttrs.contains("Zebra Custom"))
        kotlin.test.assertTrue(detailAttrs.indexOf("Alpha Custom") < detailAttrs.indexOf("Zebra Custom"))
    }

    @Test
    fun testSortFieldGroupsAreSortedAlphabeticallyAndExcludeImages() {
        val sortGroups =
            SearchBuilderHelper.getSortFieldGroups(
                dynamicDetailFields = listOf("Zebra Custom", "Alpha Custom"),
                showInventoryFields = true,
            )

        // Verify entity groups are sorted alphabetically (case-insensitive)
        val entityKeys = sortGroups.keys.toList()
        val expectedEntityKeys = entityKeys.sortedWith(compareBy(String::lowercase))
        assertEquals(expectedEntityKeys, entityKeys)

        // Verify each entity's attributes are sorted alphabetically
        for ((entity, attributes) in sortGroups) {
            val attrKeys = attributes.keys.toList()
            val expectedAttrKeys = attrKeys.sortedWith(compareBy(String::lowercase))
            assertEquals(
                expectedAttrKeys,
                attrKeys,
                "Sort attributes under entity '$entity' are not sorted alphabetically",
            )
        }

        // Verify image fields are excluded from sort fields
        val itemAttrs = sortGroups["Item"]?.keys?.toList() ?: emptyList()
        kotlin.test.assertFalse(itemAttrs.contains("Primary Image"))
        kotlin.test.assertFalse(itemAttrs.contains("Alt Image"))
        kotlin.test.assertTrue(itemAttrs.contains("Title"))
        kotlin.test.assertTrue(itemAttrs.contains("Year"))

        // Verify dynamic detail fields are present and sorted
        val detailAttrs = sortGroups["Details"]?.keys?.toList() ?: emptyList()
        kotlin.test.assertTrue(detailAttrs.contains("Alpha Custom"))
        kotlin.test.assertTrue(detailAttrs.contains("Zebra Custom"))
        kotlin.test.assertTrue(detailAttrs.indexOf("Alpha Custom") < detailAttrs.indexOf("Zebra Custom"))
    }
}
