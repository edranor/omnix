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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SectionDateUtilsTest {
    @Test
    fun testParseStartYearOnly() {
        val parsed = SectionDateUtils.parseStart("1936")
        assertNotNull(parsed)
        assertEquals("1936", parsed.rawDate)
        assertEquals(1936L, parsed.year)
        assertEquals(19360101L, parsed.dateNum)
    }

    @Test
    fun testParseEndYearOnly() {
        val parsed = SectionDateUtils.parseEnd("1936")
        assertNotNull(parsed)
        assertEquals("1936", parsed.rawDate)
        assertEquals(1936L, parsed.year)
        assertEquals(19361231L, parsed.dateNum)
    }

    @Test
    fun testParseFullDatesIsoFormat() {
        val start = SectionDateUtils.parseStart("1936-01-20")
        assertNotNull(start)
        assertEquals("1936-01-20", start.rawDate)
        assertEquals(1936L, start.year)
        assertEquals(19360120L, start.dateNum)

        val end = SectionDateUtils.parseEnd("1936-12-10")
        assertNotNull(end)
        assertEquals("1936-12-10", end.rawDate)
        assertEquals(1936L, end.year)
        assertEquals(19361210L, end.dateNum)
    }

    @Test
    fun testParseAlternativeDelimiters() {
        val parsedSlash = SectionDateUtils.parseStart("1936/05/15")
        assertNotNull(parsedSlash)
        assertEquals("1936-05-15", parsedSlash.rawDate)
        assertEquals(19360515L, parsedSlash.dateNum)

        val parsedDot = SectionDateUtils.parseStart("1936.05.15")
        assertNotNull(parsedDot)
        assertEquals("1936-05-15", parsedDot.rawDate)
        assertEquals(19360515L, parsedDot.dateNum)
    }

    @Test
    fun testParseYearMonthWithLeapYearHandling() {
        // 1936 is a leap year (divisible by 4)
        val endFebLeap = SectionDateUtils.parseEnd("1936-02")
        assertNotNull(endFebLeap)
        assertEquals(19360229L, endFebLeap.dateNum)

        // 1937 is not a leap year
        val endFebNonLeap = SectionDateUtils.parseEnd("1937-02")
        assertNotNull(endFebNonLeap)
        assertEquals(19370228L, endFebNonLeap.dateNum)
    }

    @Test
    fun testBcDatesHandledSafelyWithoutNumericOverflow() {
        val parsedBc = SectionDateUtils.parseStart("-509")
        assertNotNull(parsedBc)
        assertEquals(-509L, parsedBc.year)
        // Numeric dateNum must be null for non-4-digit AD years to comply with SQLite check constraints
        assertNull(parsedBc.dateNum)
    }

    @Test
    fun testValidation() {
        assertTrue(SectionDateUtils.isValidDateInput("1936"))
        assertTrue(SectionDateUtils.isValidDateInput("1936-01-20"))
        assertTrue(SectionDateUtils.isValidDateInput(""))
        assertTrue(SectionDateUtils.isValidDateInput(null))
        assertFalse(SectionDateUtils.isValidDateInput("abc"))
    }

    @Test
    fun testSectionComparator() {
        val sBce = CatalogSectionModel(id = "1", categoryId = "c", name = "Rome", startYear = -509)
        val sVic = CatalogSectionModel(id = "2", categoryId = "c", name = "Victoria", startYear = 1840, endYear = 1901)
        val sEd7 = CatalogSectionModel(id = "3", categoryId = "c", name = "Edward VII", startYear = 1901, endYear = 1910)
        val sEd8 =
            CatalogSectionModel(
                id = "4",
                categoryId = "c",
                name = "Edward VIII",
                startYear = 1936,
                endYear = 1936,
                startDateNum = 19360120,
                endDateNum = 19361211,
            )
        val sGeo6 =
            CatalogSectionModel(
                id = "5",
                categoryId = "c",
                name = "George VI",
                startYear = 1936,
                endYear = 1952,
                startDateNum = 19361211,
                endDateNum = 19520206,
            )
        val sAirmail =
            CatalogSectionModel(
                id = "6",
                categoryId = "c",
                name = "Airmail",
                sectionType = CatalogSectionModel.TYPE_SPECIALTY,
                sortOrder = 0,
            )
        val sPostageDue =
            CatalogSectionModel(
                id = "7",
                categoryId = "c",
                name = "Postage Due",
                sectionType = CatalogSectionModel.TYPE_SPECIALTY,
                sortOrder = 1,
            )
        val sBirds =
            CatalogSectionModel(
                id = "8",
                categoryId = "c",
                name = "Birds",
                sectionType = CatalogSectionModel.TYPE_THEMATIC,
                sortOrder = 2,
            )

        val unsorted = listOf(sPostageDue, sEd8, sBirds, sVic, sAirmail, sGeo6, sBce, sEd7)
        val sorted = unsorted.sortedWith(SectionDateUtils.SECTION_COMPARATOR)

        val expected = listOf(sBce, sVic, sEd7, sEd8, sGeo6, sAirmail, sPostageDue, sBirds)
        assertEquals(expected, sorted)
    }

    @Test
    fun testBuildHierarchicalSectionList() {
        val sVic = CatalogSectionModel(id = "vic", categoryId = "c", name = "Victoria", startYear = 1840, endYear = 1901)
        val sVicLineEngraved =
            CatalogSectionModel(
                id = "vic_le",
                categoryId = "c",
                name = "Line-Engraved Issues",
                parentSectionId = "vic",
                startYear = 1840,
                endYear = 1879,
            )
        val sVicSurfacePrinted =
            CatalogSectionModel(
                id = "vic_sp",
                categoryId = "c",
                name = "Surface-Printed Issues",
                parentSectionId = "vic",
                startYear = 1855,
                endYear = 1883,
            )
        val sEd7 = CatalogSectionModel(id = "ed7", categoryId = "c", name = "Edward VII", startYear = 1901, endYear = 1910)
        val sOrphan = CatalogSectionModel(id = "orphan", categoryId = "c", name = "Orphan Sub-Section", parentSectionId = "non_existent")

        // Input in arbitrary order
        val input = listOf(sVicSurfacePrinted, sEd7, sOrphan, sVic, sVicLineEngraved)
        val hierarchical = SectionDateUtils.buildHierarchicalSectionList(input)

        val expected = listOf(sVic, sVicLineEngraved, sVicSurfacePrinted, sEd7, sOrphan)
        assertEquals(expected, hierarchical)
    }
}
