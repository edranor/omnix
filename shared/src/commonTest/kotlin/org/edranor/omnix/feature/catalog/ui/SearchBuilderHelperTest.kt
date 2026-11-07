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
import kotlin.test.assertNotNull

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
        // Test canonical token catalog_code
        val query = "catalog_code GLOB \"GB*[0-9]\" AND catalog_code NOT GLOB \"*[a-z]\""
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

        // Verify backward compatibility alias catalog.code still parses correctly
        val legacyQuery = "catalog.code GLOB \"GB*[0-9]\""
        val legacyConditions = SearchBuilderHelper.parseQueryToConditions(legacyQuery, fieldGroups)
        assertEquals(1, legacyConditions.size)
        assertEquals("Item", legacyConditions[0].entity)
        assertEquals("Catalog Code", legacyConditions[0].attribute)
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
        assertEquals("catalog_code GLOB \"GB*[0-9]\" AND catalog_code NOT GLOB \"*[a-z]\"", query)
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

        // Verify image and free text fields are excluded from sort fields
        val itemAttrs = sortGroups["Item"]?.keys?.toList() ?: emptyList()
        kotlin.test.assertFalse(itemAttrs.contains("Primary Image"))
        kotlin.test.assertFalse(itemAttrs.contains("Alt Image"))
        kotlin.test.assertFalse(itemAttrs.contains("Free Text"))
        kotlin.test.assertTrue(itemAttrs.contains("Title"))
        kotlin.test.assertTrue(itemAttrs.contains("Year"))

        // Verify dynamic detail fields are present and sorted
        val detailAttrs = sortGroups["Details"]?.keys?.toList() ?: emptyList()
        kotlin.test.assertTrue(detailAttrs.contains("Alpha Custom"))
        kotlin.test.assertTrue(detailAttrs.contains("Zebra Custom"))
        kotlin.test.assertTrue(detailAttrs.indexOf("Alpha Custom") < detailAttrs.indexOf("Zebra Custom"))
    }

    @Test
    fun testDynamicDetailFieldsPreserveCanonicalLowercaseForRegisteredDetailsFields() {
        val groupsWithCapitalizedDetails =
            SearchBuilderHelper.getFieldGroups(
                dynamicDetailFields = listOf("Format", "Emission", "Watermark", "CustomKey"),
                showInventoryFields = false,
            )

        val detailsMap = groupsWithCapitalizedDetails["Details"]
        assertNotNull(detailsMap)
        // Registered details fields must retain lowercase canonical tokens
        assertEquals("format", detailsMap["Format"])
        assertEquals("emission", detailsMap["Emission"])
        assertEquals("watermark", detailsMap["Watermark"])
        // Custom keys retain their own key
        assertEquals("CustomKey", detailsMap["CustomKey"])

        // Verify buildQueryString outputs all lowercase query tokens
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Details",
                    attribute = "Format",
                    operator = "=",
                    value = "Stamp",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Details",
                    attribute = "Emission",
                    operator = "=",
                    value = "Definitive",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Item",
                    attribute = "Year",
                    operator = "=",
                    value = "1937",
                ),
            )
        val builtQuery = SearchBuilderHelper.buildQueryString(conditions, groupsWithCapitalizedDetails)
        assertEquals("format = Stamp AND emission = Definitive AND year = 1937", builtQuery)
    }

    @Test
    fun testAppendConditionsReplacesInitialBlankCondition() {
        val initial = listOf(SearchCondition(entity = "Item", attribute = "Title", operator = "=", value = ""))
        val savedFilterQuery = "face_value_num < 24"
        val parsed = SearchBuilderHelper.parseQueryToConditions(savedFilterQuery, fieldGroups)

        val result = SearchBuilderHelper.appendConditions(initial, parsed)
        assertEquals(1, result.size)
        assertEquals("Item", result[0].entity)
        assertEquals("Face Value Num", result[0].attribute)
        assertEquals("<", result[0].operator)
        assertEquals("24", result[0].value)
    }

    @Test
    fun testAppendConditionsCombinesMultipleSavedFiltersWithAnd() {
        val groups = SearchBuilderHelper.getFieldGroups(listOf("watermark", "face_value_num"))
        val filter1 = SearchBuilderHelper.parseQueryToConditions("face_value_num < 24", groups)
        val filter2 = SearchBuilderHelper.parseQueryToConditions("watermark = Inverted", groups)

        val initial = listOf(SearchCondition())
        val step1 = SearchBuilderHelper.appendConditions(initial, filter1)
        val step2 = SearchBuilderHelper.appendConditions(step1, filter2)

        assertEquals(2, step2.size)
        assertEquals("face_value_num < 24 AND watermark = Inverted", SearchBuilderHelper.buildQueryString(step2, groups))
    }

    @Test
    fun testAppendConditionsPreservesCustomLogicalOperator() {
        val groups = SearchBuilderHelper.getFieldGroups(listOf("watermark", "face_value_num"))
        val filter1 = SearchBuilderHelper.parseQueryToConditions("face_value_num < 24", groups)
        val filter2 = SearchBuilderHelper.parseQueryToConditions("watermark = Inverted", groups)

        val step1 = SearchBuilderHelper.appendConditions(emptyList(), filter1)
        step1[0].logicalOp = "OR"
        val step2 = SearchBuilderHelper.appendConditions(step1, filter2)

        assertEquals(2, step2.size)
        assertEquals("face_value_num < 24 OR watermark = Inverted", SearchBuilderHelper.buildQueryString(step2, groups))
    }

    @Test
    fun testAppendConditionsCleansUpTrailingBlankCondition() {
        val groups = SearchBuilderHelper.getFieldGroups(listOf("watermark", "face_value_num"))
        val filter1 = SearchBuilderHelper.parseQueryToConditions("face_value_num < 24", groups)
        val filter2 = SearchBuilderHelper.parseQueryToConditions("watermark = Inverted", groups)

        val step1 = SearchBuilderHelper.appendConditions(emptyList(), filter1)
        // Simulate user clicking "Add Condition" (adding blank condition)
        val withBlank = step1 + SearchCondition()
        val step2 = SearchBuilderHelper.appendConditions(withBlank, filter2)

        assertEquals(2, step2.size)
        assertEquals("face_value_num < 24 AND watermark = Inverted", SearchBuilderHelper.buildQueryString(step2, groups))
    }

    @Test
    fun testBuildQueryStringDoesNotEmitDanglingLogicalOperatorWithTrailingBlank() {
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
                    attribute = "Title",
                    operator = "=",
                    value = "",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("country.name = GB", query)
    }

    @Test
    fun testBuildQueryStringHandlesIdenticalConditionsWithoutDroppingOperator() {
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
                    entity = "Country",
                    attribute = "Name",
                    operator = "=",
                    value = "GB",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("country.name = GB AND country.name = GB", query)
    }

    @Test
    fun testFreeTextOperatorsAndFieldGroups() {
        val operators = SearchBuilderHelper.getOperatorsForField("Item", "Free Text")
        assertEquals(listOf("INCLUDES"), operators)

        val groups = SearchBuilderHelper.getFieldGroups()
        assertEquals("free_text", groups["Item"]?.get("Free Text"))
    }

    @Test
    fun testParseFreeTextQueryResolvesToItemFreeText() {
        val query = "\"Machin 14p\""
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(1, conditions.size)
        val cond = conditions[0]
        assertEquals("Item", cond.entity)
        assertEquals("Free Text", cond.attribute)
        assertEquals("INCLUDES", cond.operator)
        assertEquals("Machin 14p", cond.value)
    }

    @Test
    fun testParseCompoundQueryWithFreeText() {
        val query = "year = 1971 AND \"Machin\""
        val conditions = SearchBuilderHelper.parseQueryToConditions(query, fieldGroups)

        assertEquals(2, conditions.size)
        assertEquals("Item", conditions[0].entity)
        assertEquals("Year", conditions[0].attribute)
        assertEquals("=", conditions[0].operator)
        assertEquals("1971", conditions[0].value)
        assertEquals("AND", conditions[0].logicalOp)

        assertEquals("Item", conditions[1].entity)
        assertEquals("Free Text", conditions[1].attribute)
        assertEquals("INCLUDES", conditions[1].operator)
        assertEquals("Machin", conditions[1].value)
    }

    @Test
    fun testBuildQueryStringWithFreeText() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "Free Text",
                    operator = "INCLUDES",
                    value = "Machin 14p",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("\"Machin 14p\"", query)
    }

    @Test
    fun testBuildCompoundQueryStringWithFreeText() {
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "Year",
                    operator = "=",
                    value = "1971",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Item",
                    attribute = "Free Text",
                    operator = "INCLUDES",
                    value = "Machin",
                ),
            )
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        assertEquals("year = 1971 AND \"Machin\"", query)
    }

    @Test
    fun testThemeUnderItemAndThemesMappedToTagsInDetails() {
        val groups = SearchBuilderHelper.getFieldGroups(dynamicDetailFields = listOf("Themes"))
        assertEquals("theme", groups["Item"]?.get("Theme"))
        assertEquals("Tags", groups["Details"]?.get("Tags"))
        kotlin.test.assertFalse(groups["Details"]?.containsKey("Themes") == true)
    }

    @Test
    fun testInventoryStatusOptionsIncludeAllEnumValues() {
        val options = SearchBuilderHelper.INVENTORY_STATUS_OPTIONS
        val expected = org.edranor.omnix.feature.inventory.domain.InventoryStatus.entries.map { it.name }
        assertEquals(expected, options)
        kotlin.test.assertTrue("FOR_SALE" in options)
        kotlin.test.assertTrue("FOR_SALE_INVALID" in options)
        kotlin.test.assertTrue("RESERVED" in options)
    }

    @Test
    fun testMissingInventoryAndItemFieldsAreExposedInSearchBuilder() {
        val groups = SearchBuilderHelper.getFieldGroups(showInventoryFields = true)
        val itemMap = assertNotNull(groups["Item"])
        assertEquals("derived_title", itemMap["Derived Title"])
        assertEquals("face_value_inscription", itemMap["Face Value Inscription"])
        assertEquals("additional_text", itemMap["Additional Text"])

        val invMap = assertNotNull(groups["Inventory"])
        assertEquals("acquired_from", invMap["Acquired From"])
        assertEquals("current_value", invMap["Current Value"])
        assertEquals("unrealized_gain_loss", invMap["Unrealized Gain / Loss"])
        assertEquals("disposition_notes", invMap["Disposition Notes"])
        assertEquals("cost_additional", invMap["Additional Costs"])
        assertEquals("cert_service", invMap["Certification Service"])
        assertEquals("cert_grade", invMap["Certified Grade"])
        assertEquals("cert_number", invMap["Cert Number"])
        assertEquals("is_certified", invMap["Certified (isCertified)"])
        assertEquals("cert_url", invMap["Verification URL"])
    }
}
