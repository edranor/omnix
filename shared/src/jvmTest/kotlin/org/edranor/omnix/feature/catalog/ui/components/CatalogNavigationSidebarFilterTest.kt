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

package org.edranor.omnix.feature.catalog.ui.components

import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogNavigationSidebarFilterTest {
    private val gbCountry =
        CountryModel(
            id = "c-gb",
            name = "Great Britain",
            displayName = "United Kingdom",
            code = "GB",
        )

    private val franceCountry =
        CountryModel(
            id = "c-fr",
            name = "France",
            displayName = "France",
            code = "FR",
        )

    private val qvSection =
        CatalogSectionModel(
            id = "sec-qv",
            categoryId = "stamps",
            countryId = "c-gb",
            name = "Queen Victoria",
            displayName = null,
            startYear = 1837L,
            endYear = 1901L,
            sortOrder = 1L,
        )

    private val jubileeSection =
        CatalogSectionModel(
            id = "sec-jubilee",
            categoryId = "stamps",
            countryId = "c-gb",
            name = "Jubilee Issue",
            displayName = null,
            startYear = 1887L,
            endYear = 1892L,
            sortOrder = 2L,
            parentSectionId = "sec-qv",
        )

    private val edwardSection =
        CatalogSectionModel(
            id = "sec-edward",
            categoryId = "stamps",
            countryId = "c-gb",
            name = "King Edward VII",
            displayName = null,
            startYear = 1901L,
            endYear = 1910L,
            sortOrder = 3L,
        )

    @Test
    fun testMatchesCatalogCountrySelf() {
        assertTrue(matchesCatalogCountrySelf(gbCountry, "Great Britain"))
        assertTrue(matchesCatalogCountrySelf(gbCountry, "great"))
        assertTrue(matchesCatalogCountrySelf(gbCountry, "Kingdom"))
        assertTrue(matchesCatalogCountrySelf(gbCountry, "GB"))
        assertTrue(matchesCatalogCountrySelf(gbCountry, ""))
        assertTrue(matchesCatalogCountrySelf(gbCountry, "   "))

        assertFalse(matchesCatalogCountrySelf(gbCountry, "France"))
        assertFalse(matchesCatalogCountrySelf(gbCountry, "Victoria"))
    }

    @Test
    fun testMatchesCatalogCountry_withCountryOrSectionQuery() {
        val allSections = listOf(qvSection, jubileeSection, edwardSection)

        // Matches country directly
        assertTrue(matchesCatalogCountry(gbCountry, "Great Britain", allSections))
        assertTrue(matchesCatalogCountry(gbCountry, "GB", allSections))

        // Matches section under country
        assertTrue(matchesCatalogCountry(gbCountry, "Victoria", allSections))
        assertTrue(matchesCatalogCountry(gbCountry, "1887", allSections))

        // Neither matches
        assertFalse(matchesCatalogCountry(gbCountry, "Bordeaux", allSections))
    }

    @Test
    fun testFilterCatalogSectionNodes_whenCountryMatchesSelf_preservesAllSections() {
        val qvNode =
            SectionHierarchyNode(
                section = qvSection,
                children = listOf(jubileeSection),
                totalCount = 42L,
            )
        val edwardNode =
            SectionHierarchyNode(
                section = edwardSection,
                children = emptyList(),
                totalCount = 15L,
            )
        val nodes = listOf(qvNode, edwardNode)

        // When user searches "Great Britain", countryMatchesSelf is true
        val countryMatchesSelf = matchesCatalogCountrySelf(gbCountry, "Great Britain")
        assertTrue(countryMatchesSelf)

        val filtered = filterCatalogSectionNodes(nodes, "Great Britain", countryMatchesSelf = true)

        // All sections and sub-sections must be retained!
        assertEquals(2, filtered.size)
        assertEquals("sec-qv", filtered[0].section.id)
        assertEquals(1, filtered[0].children.size)
        assertEquals("sec-jubilee", filtered[0].children[0].id)
        assertEquals("sec-edward", filtered[1].section.id)
    }

    @Test
    fun testFilterCatalogSectionNodes_whenCountryDoesNotMatchSelf_narrowsToMatchingSections() {
        val qvNode =
            SectionHierarchyNode(
                section = qvSection,
                children = listOf(jubileeSection),
                totalCount = 42L,
            )
        val edwardNode =
            SectionHierarchyNode(
                section = edwardSection,
                children = emptyList(),
                totalCount = 15L,
            )
        val nodes = listOf(qvNode, edwardNode)

        // Searching for section "Victoria": country does not match, but root section matches
        val filteredRoot = filterCatalogSectionNodes(nodes, "Victoria", countryMatchesSelf = false)
        assertEquals(1, filteredRoot.size)
        assertEquals("sec-qv", filteredRoot[0].section.id)
        assertEquals(1, filteredRoot[0].children.size) // Children kept when root matches

        // Searching for sub-section "Jubilee": root doesn't match name, but child matches
        val filteredChild = filterCatalogSectionNodes(nodes, "Jubilee", countryMatchesSelf = false)
        assertEquals(1, filteredChild.size)
        assertEquals("sec-qv", filteredChild[0].section.id)
        assertEquals(1, filteredChild[0].children.size)
        assertEquals("sec-jubilee", filteredChild[0].children[0].id)

        // Searching for query that matches nothing
        val filteredNone = filterCatalogSectionNodes(nodes, "Germany", countryMatchesSelf = false)
        assertTrue(filteredNone.isEmpty())
    }
}
