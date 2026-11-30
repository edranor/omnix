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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutocompleteSourceTest {
    @Test
    fun testCountryMatching() {
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource("countries", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource("country", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource(null, "Country", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource(null, "country", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource(null, "country_name", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource(null, "country.name", null),
        )
        assertEquals(
            AutocompleteSource.COUNTRY,
            AutocompleteSource.matchSource(null, "OriginCountry", "country"),
        )
    }

    @Test
    fun testPublisherMatching() {
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource("publishers", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource("publisher", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource(null, "Publisher", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource(null, "publisher", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource(null, "publisher_name", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource(null, "default_catalog_name", null),
        )
        assertEquals(
            AutocompleteSource.PUBLISHER,
            AutocompleteSource.matchSource(null, "DefaultPublisher", "publisher"),
        )
    }

    @Test
    fun testDenominationMatching() {
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource("denominations", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource("denomination", "AnyName", null),
        )
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource(null, "Denomination", null),
        )
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource(null, "denomination", null),
        )
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource(null, "denomination_name", null),
        )
        assertEquals(
            AutocompleteSource.DENOMINATION,
            AutocompleteSource.matchSource(null, "FaceDenomination", "denomination"),
        )
    }

    @Test
    fun testNonMatchingSourceReturnsNull() {
        assertNull(AutocompleteSource.matchSource(null, "Color", null))
        assertNull(AutocompleteSource.matchSource(null, "Series", "series"))
        assertNull(AutocompleteSource.matchSource("custom_list", "RandomField", null))
    }

    @Test
    fun testAliasesContainPrimaryKeys() {
        for (source in AutocompleteSource.entries) {
            assertTrue(source.aliases.contains(source.primaryKey))
            assertTrue(source.aliases.contains(source.primaryKey.lowercase()))
        }
    }
}
