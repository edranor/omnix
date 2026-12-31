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

    private val ke8Section =
        CatalogSectionModel(
            id = "sec-ke8",
            categoryId = "stamps",
            countryId = "c-gb",
            name = "King Edward VIII",
            displayName = null,
            startYear = 1936L,
            endYear = 1936L,
            sortOrder = 4L,
        )

    @Test
    fun testParseSidebarFilterQuery() {
        val pathPipe = parseSidebarFilterQuery("Great Britain | KEVIII")
        assertTrue(pathPipe.isPathQuery)
        assertEquals("Great Britain", pathPipe.countryQuery)
        assertEquals("KEVIII", pathPipe.sectionQuery)

        val pathSlash = parseSidebarFilterQuery("GB / KEVIII")
        assertTrue(pathSlash.isPathQuery)
        assertEquals("GB", pathSlash.countryQuery)
        assertEquals("KEVIII", pathSlash.sectionQuery)

        val pathArrow = parseSidebarFilterQuery("GB > KEVIII")
        assertTrue(pathArrow.isPathQuery)
        assertEquals("GB", pathArrow.countryQuery)
        assertEquals("KEVIII", pathArrow.sectionQuery)

        val continueFromSelected = parseSidebarFilterQuery("| KEVIII")
        assertTrue(continueFromSelected.isPathQuery)
        assertEquals(null, continueFromSelected.countryQuery)
        assertEquals("KEVIII", continueFromSelected.sectionQuery)

        val countryWithTrailingDelimiter = parseSidebarFilterQuery("Great Britain | ")
        assertTrue(countryWithTrailingDelimiter.isPathQuery)
        assertEquals("Great Britain", countryWithTrailingDelimiter.countryQuery)
        assertEquals(null, countryWithTrailingDelimiter.sectionQuery)

        val plainQuery = parseSidebarFilterQuery("Great Britain")
        assertFalse(plainQuery.isPathQuery)
        assertEquals("Great Britain", plainQuery.countryQuery)
        assertEquals("Great Britain", plainQuery.sectionQuery)

        val emptyQuery = parseSidebarFilterQuery("   ")
        assertFalse(emptyQuery.isPathQuery)
        assertEquals(null, emptyQuery.countryQuery)
        assertEquals(null, emptyQuery.sectionQuery)
    }

    @Test
    fun testRomanNumeralsAndAcronymExtraction() {
        assertTrue(isRomanNumeral("I"))
        assertTrue(isRomanNumeral("II"))
        assertTrue(isRomanNumeral("V"))
        assertTrue(isRomanNumeral("VI"))
        assertTrue(isRomanNumeral("VII"))
        assertTrue(isRomanNumeral("VIII"))
        assertFalse(isRomanNumeral("King"))
        assertFalse(isRomanNumeral("Victoria"))

        assertEquals("KEVIII", extractSectionAcronym("King Edward VIII"))
        assertEquals("QV", extractSectionAcronym("Queen Victoria"))
        assertEquals("QEII", extractSectionAcronym("Queen Elizabeth II"))
        assertEquals("KGV", extractSectionAcronym("King George V"))
        assertEquals("KGVI", extractSectionAcronym("King George VI"))
        assertEquals("MD", extractSectionAcronym("Machin Definitives"))
    }

    @Test
    fun testMatchesCatalogSection() {
        // Matches by exact acronym
        assertTrue(matchesCatalogSection(ke8Section, "KEVIII"))
        assertTrue(matchesCatalogSection(ke8Section, "keviii"))
        assertTrue(matchesCatalogSection(qvSection, "QV"))

        // Matches by name / year
        assertTrue(matchesCatalogSection(ke8Section, "Edward"))
        assertTrue(matchesCatalogSection(ke8Section, "1936"))
        assertTrue(matchesCatalogSection(qvSection, "Victoria"))

        // Mismatches
        assertFalse(matchesCatalogSection(ke8Section, "Elizabeth"))
        assertFalse(matchesCatalogSection(qvSection, "KEVIII"))
    }

    @Test
    fun testMatchesCatalogCountry_scopedPathQuery() {
        val allSections = listOf(qvSection, jubileeSection, edwardSection, ke8Section)

        // Path query: "Great Britain | KEVIII" matches GB but not France
        val gbKe8Query = parseSidebarFilterQuery("Great Britain | KEVIII")
        assertTrue(matchesCatalogCountry(gbCountry, gbKe8Query, allSections))
        assertFalse(matchesCatalogCountry(franceCountry, gbKe8Query, allSections))

        // Continuation query "| KEVIII" with selectedCountryId
        val continuationQuery = parseSidebarFilterQuery("| KEVIII")
        assertTrue(
            matchesCatalogCountry(
                country = gbCountry,
                parsedFilter = continuationQuery,
                allSections = allSections,
                selectedCountryId = "c-gb",
            ),
        )
        assertFalse(
            matchesCatalogCountry(
                country = franceCountry,
                parsedFilter = continuationQuery,
                allSections = allSections,
                selectedCountryId = "c-gb",
            ),
        )

        // Continuation query "| KEVIII" when selectedCountry is France -> neither matches
        assertFalse(
            matchesCatalogCountry(
                country = franceCountry,
                parsedFilter = continuationQuery,
                allSections = allSections,
                selectedCountryId = "c-fr",
            ),
        )
    }

    @Test
    fun testFilterCatalogSectionNodes_withPathQuery() {
        val qvNode = SectionHierarchyNode(section = qvSection, children = listOf(jubileeSection), totalCount = 42L)
        val edwardNode = SectionHierarchyNode(section = edwardSection, children = emptyList(), totalCount = 15L)
        val ke8Node = SectionHierarchyNode(section = ke8Section, children = emptyList(), totalCount = 8L)
        val nodes = listOf(qvNode, edwardNode, ke8Node)

        // Scoped query for KEVIII should narrow strictly to ke8Node
        val pathFilter = parseSidebarFilterQuery("Great Britain | KEVIII")
        val filtered = filterCatalogSectionNodes(nodes, pathFilter, countryMatchesSelf = true)
        assertEquals(1, filtered.size)
        assertEquals("sec-ke8", filtered[0].section.id)

        // Scoped query without section ("Great Britain | ") should keep all nodes
        val countryOnlyPath = parseSidebarFilterQuery("Great Britain | ")
        val allRetained = filterCatalogSectionNodes(nodes, countryOnlyPath, countryMatchesSelf = true)
        assertEquals(3, allRetained.size)
    }

    @Test
    fun testFindBestSidebarNavigationTarget() {
        val qvNode = SectionHierarchyNode(section = qvSection, children = listOf(jubileeSection), totalCount = 42L)
        val edwardNode = SectionHierarchyNode(section = edwardSection, children = emptyList(), totalCount = 15L)
        val ke8Node = SectionHierarchyNode(section = ke8Section, children = emptyList(), totalCount = 8L)
        val countryNodesMap = mapOf(gbCountry.id to listOf(qvNode, edwardNode, ke8Node))

        // 1. Plain country query navigates directly to country
        val plainFilter = parseSidebarFilterQuery("Great Britain")
        val targetCountry = findBestSidebarNavigationTarget(listOf(gbCountry), countryNodesMap, plainFilter)
        assertEquals(gbCountry.id, targetCountry?.country?.id)
        assertEquals(null, targetCountry?.section)

        // 2. Path query with acronym "Great Britain | KEVIII" targets section directly
        val pathFilter = parseSidebarFilterQuery("Great Britain | KEVIII")
        val targetSection = findBestSidebarNavigationTarget(listOf(gbCountry), countryNodesMap, pathFilter)
        assertEquals(gbCountry.id, targetSection?.country?.id)
        assertEquals("sec-ke8", targetSection?.section?.id)

        // 3. Continuation query "| KEVIII" targets section directly
        val continueFilter = parseSidebarFilterQuery("| KEVIII")
        val targetContinue = findBestSidebarNavigationTarget(listOf(gbCountry), countryNodesMap, continueFilter)
        assertEquals(gbCountry.id, targetContinue?.country?.id)
        assertEquals("sec-ke8", targetContinue?.section?.id)

        // 4. Sub-section partial match: query for "Jubilee" targets Jubilee sub-section rather than parent QV
        val jubileeFilter = parseSidebarFilterQuery("| Jubilee")
        val targetJubilee = findBestSidebarNavigationTarget(listOf(gbCountry), countryNodesMap, jubileeFilter)
        assertEquals(gbCountry.id, targetJubilee?.country?.id)
        assertEquals("sec-jubilee", targetJubilee?.section?.id)
    }

    @Test
    fun testMatchesCatalogCountry_groupScopedSectionMatchesMemberCountriesOnly() {
        val commonwealth =
            org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                id = "grp-cw",
                name = "British Commonwealth",
                memberCountryIds = listOf(gbCountry.id),
            )
        val groupKgvi =
            CatalogSectionModel(
                id = "sec-cw-kgvi",
                categoryId = "stamps",
                name = "King George VI",
                startYear = 1936L,
                endYear = 1952L,
                countryGroupId = "grp-cw",
            )

        assertTrue(
            matchesCatalogCountry(
                country = gbCountry,
                filter = "King George",
                allSections = listOf(groupKgvi),
                countryGroups = listOf(commonwealth),
            ),
            "Member country should match search for group-scoped section",
        )
        assertFalse(
            matchesCatalogCountry(
                country = franceCountry,
                filter = "King George",
                allSections = listOf(groupKgvi),
                countryGroups = listOf(commonwealth),
            ),
            "Non-member country should not match search for group-scoped section",
        )
    }
}
