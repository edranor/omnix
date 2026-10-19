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

package org.edranor.omnix.companion

import org.edranor.omnix.companion.ui.dialogs.COMMON_SEARCH_FIELDS
import org.edranor.omnix.companion.ui.dialogs.formatOperatorLabel
import org.edranor.omnix.feature.catalog.ui.SearchBuilderHelper
import org.edranor.omnix.feature.catalog.ui.SearchCondition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompanionSearchBuilderTest {
    @Test
    fun testFormatOperatorLabel() {
        assertEquals("Equals (=)", formatOperatorLabel("="))
        assertEquals("Not Equal (!=)", formatOperatorLabel("!="))
        assertEquals("Contains", formatOperatorLabel("LIKE"))
        assertEquals("Contains", formatOperatorLabel("INCLUDES"))
        assertEquals("Starts With", formatOperatorLabel("STARTSWITH"))
        assertEquals("Ends With", formatOperatorLabel("ENDSWITH"))
        assertEquals("Greater Than (>)", formatOperatorLabel(">"))
        assertEquals("Less Than (<)", formatOperatorLabel("<"))
        assertEquals("At Least (>=)", formatOperatorLabel(">="))
        assertEquals("At Most (<=)", formatOperatorLabel("<="))
        assertEquals("Is Empty", formatOperatorLabel("IS NULL"))
        assertEquals("Has Value", formatOperatorLabel("IS NOT NULL"))
        assertEquals("One Of (List)", formatOperatorLabel("IN"))
        assertEquals("None Of (List)", formatOperatorLabel("NOT IN"))
        assertEquals("CUSTOM_OP", formatOperatorLabel("CUSTOM_OP"))
    }

    @Test
    fun testCommonSearchFieldsCoverage() {
        val fieldNames = COMMON_SEARCH_FIELDS.map { it.displayName }
        assertTrue(fieldNames.contains("Title / Subject"))
        assertTrue(fieldNames.contains("Catalog Code"))
        assertTrue(fieldNames.contains("Issue Year"))
        assertTrue(fieldNames.contains("Country"))
        assertTrue(fieldNames.contains("Collectible Set"))
        assertTrue(fieldNames.contains("Color"))
        assertTrue(fieldNames.contains("Perforation"))
        assertTrue(fieldNames.contains("Watermark"))
    }

    @Test
    fun testSearchBuilderHelperIntegration() {
        val groups = SearchBuilderHelper.getFieldGroups()
        val conditions =
            listOf(
                SearchCondition(
                    entity = "Item",
                    attribute = "Year",
                    operator = ">=",
                    value = "1935",
                    logicalOp = "AND",
                ),
                SearchCondition(
                    entity = "Country",
                    attribute = "Name",
                    operator = "=",
                    value = "Great Britain",
                ),
            )

        val builtQuery = SearchBuilderHelper.buildQueryString(conditions, groups)
        assertEquals("year >= 1935 AND country.name = \"Great Britain\"", builtQuery)

        val parsed = SearchBuilderHelper.parseQueryToConditions(builtQuery, groups)
        assertEquals(2, parsed.size)
        assertEquals("Item", parsed[0].entity)
        assertEquals("Year", parsed[0].attribute)
        assertEquals(">=", parsed[0].operator)
        assertEquals("1935", parsed[0].value)
        assertEquals("AND", parsed[0].logicalOp)
        assertEquals("Country", parsed[1].entity)
        assertEquals("Name", parsed[1].attribute)
        assertEquals("Great Britain", parsed[1].value)
    }
}
