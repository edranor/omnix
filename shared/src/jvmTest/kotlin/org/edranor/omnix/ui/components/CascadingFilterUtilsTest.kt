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

package org.edranor.omnix.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class CascadingFilterUtilsTest {
    @Test
    fun testRemoveCascadingFilters_removesAllTokens() {
        val query = "type:stamp AND country:\"France\" AND section:\"Commemoratives\" AND set:\"Jubilee\" AND year:>1900"
        val result = removeCascadingFilters(query)
        assertEquals("type:stamp AND year:>1900", result)
    }

    @Test
    fun testRemoveCascadingFilters_emptyWhenOnlyCascadingTokens() {
        val query = "country:\"UK\" AND section:\"Definitives\" AND set:\"Wilding\""
        val result = removeCascadingFilters(query)
        assertEquals("", result)
    }

    @Test
    fun testCombineQueryWithCascadingFilters_combinesTokensCleanly() {
        val base = "title:Dragon"
        val result =
            combineQueryWithCascadingFilters(
                filterQuery = base,
                countryToken = "country:\"Japan\"",
                sectionToken = "section:\"Special\"",
                setToken = "set:\"New Year\"",
            )
        assertEquals("title:Dragon AND country:\"Japan\" AND section:\"Special\" AND set:\"New Year\"", result)
    }

    @Test
    fun testCombineQueryWithCascadingFilters_emptyBase() {
        val result =
            combineQueryWithCascadingFilters(
                filterQuery = "",
                countryToken = "country:\"Japan\"",
                sectionToken = null,
                setToken = "set:\"New Year\"",
            )
        assertEquals("country:\"Japan\" AND set:\"New Year\"", result)
    }

    @Test
    fun testCombineQueryWithCascadingFilters_doesNotDuplicateExistingTokens() {
        val base = "country:\"Japan\" AND keyword:fest"
        val result =
            combineQueryWithCascadingFilters(
                filterQuery = base,
                countryToken = "country:\"Japan\"",
                sectionToken = "section:\"Modern\"",
            )
        assertEquals("country:\"Japan\" AND keyword:fest AND section:\"Modern\"", result)
    }
}
