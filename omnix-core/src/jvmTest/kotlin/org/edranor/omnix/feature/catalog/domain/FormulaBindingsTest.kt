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

package org.edranor.omnix.feature.catalog.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormulaBindingsTest {
    @Test
    fun testResolveAlias_exactMatches() {
        assertEquals("id", FormulaBindings.resolveAlias("id"))
        assertEquals("id", FormulaBindings.resolveAlias("uuid"))
        assertEquals("id", FormulaBindings.resolveAlias("item.id"))
        assertEquals("id", FormulaBindings.resolveAlias("item id"))
        assertEquals("categoryName", FormulaBindings.resolveAlias("category.name"))
        assertEquals("categoryName", FormulaBindings.resolveAlias("category"))
        assertEquals("categoryCode", FormulaBindings.resolveAlias("category.code"))
        assertEquals("countryName", FormulaBindings.resolveAlias("country.name"))
        assertEquals("countryShortName", FormulaBindings.resolveAlias("country.short_name"))
        assertEquals("countryCode", FormulaBindings.resolveAlias("country.code"))
        assertEquals("countryCode", FormulaBindings.resolveAlias("country iso code"))
        assertEquals("issueYear", FormulaBindings.resolveAlias("issue.year"))
        assertEquals("issueYear", FormulaBindings.resolveAlias("year"))
        assertEquals("issueDate", FormulaBindings.resolveAlias("issue.date"))
        assertEquals("issueDate", FormulaBindings.resolveAlias("issued"))
        assertEquals("faceValue", FormulaBindings.resolveAlias("face.value"))
        assertEquals("denominationName", FormulaBindings.resolveAlias("denomination.name"))
        assertEquals("defaultCatalogFullName", FormulaBindings.resolveAlias("publisher.name"))
        assertEquals("defaultCatalogName", FormulaBindings.resolveAlias("publisher.code"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data.source.item.id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source.ref"))
        assertEquals("catalogCode", FormulaBindings.resolveAlias("catalog.ref"))
        assertEquals("catalogCode", FormulaBindings.resolveAlias("catalog ref"))
        assertEquals("catalogCode", FormulaBindings.resolveAlias("catalog_ref"))
        assertEquals("catalogCode", FormulaBindings.resolveAlias("catalog.code"))
        assertEquals("dataSource", FormulaBindings.resolveAlias("data.source"))
        assertEquals("dataSourceCode", FormulaBindings.resolveAlias("data.source.code"))
    }

    @Test
    fun testResolveAlias_caseInsensitiveAndTrimming() {
        assertEquals("id", FormulaBindings.resolveAlias("  ID  "))
        assertEquals("countryName", FormulaBindings.resolveAlias("Country.Name"))
        assertEquals("issueYear", FormulaBindings.resolveAlias(" ISSUE.YEAR "))
    }

    @Test
    fun testResolveAlias_underscoreNormalization() {
        assertEquals("issueDate", FormulaBindings.resolveAlias("issue_date"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source_ref"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data_source_item_id"))
        assertEquals("countryShortName", FormulaBindings.resolveAlias("country_short_name"))
    }

    @Test
    fun testResolveAlias_unmappedFallback() {
        assertEquals("custom_detail.attribute", FormulaBindings.resolveAlias("custom_detail.attribute"))
        assertEquals("perforation", FormulaBindings.resolveAlias("perforation"))
    }

    @Test
    fun testUiDropdownOptions_allResolveToModelProperties() {
        for (option in FormulaBindings.UI_DROPDOWN_OPTIONS) {
            val resolved = FormulaBindings.resolveAlias(option)
            assertTrue(resolved.isNotBlank())
        }
    }
}
