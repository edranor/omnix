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

class CatalogCodeParserTest {

    @Test
    fun parseStandardCatalogCodes() {
        val result1 = CatalogCodeParser.parse("GB 1142")
        assertEquals("GB", result1.prefix)
        assertEquals(1142.0, result1.number)
        assertNull(result1.suffix)

        val result2 = CatalogCodeParser.parse("GB 516")
        assertEquals("GB", result2.prefix)
        assertEquals(516.0, result2.number)
        assertNull(result2.suffix)

        val result3 = CatalogCodeParser.parse("GB 516a")
        assertEquals("GB", result3.prefix)
        assertEquals(516.0, result3.number)
        assertEquals("a", result3.suffix)
    }

    @Test
    fun parseCodesWithDecimalNumbers() {
        val result = CatalogCodeParser.parse("SG 400.1")
        assertEquals("SG", result.prefix)
        assertEquals(400.1, result.number)
        assertNull(result.suffix)
    }

    @Test
    fun parseNumbersOnly() {
        val result = CatalogCodeParser.parse("516")
        assertNull(result.prefix)
        assertEquals(516.0, result.number)
        assertNull(result.suffix)
    }

    @Test
    fun parsePrefixAndSuffixVariants() {
        val result1 = CatalogCodeParser.parse("C12a")
        assertEquals("C", result1.prefix)
        assertEquals(12.0, result1.number)
        assertEquals("a", result1.suffix)

        val result2 = CatalogCodeParser.parse("Sc. 123-4")
        assertEquals("Sc.", result2.prefix)
        assertEquals(123.0, result2.number)
        assertEquals("-4", result2.suffix)
    }

    @Test
    fun parseNonNumericCode() {
        val result = CatalogCodeParser.parse("SpecialIssue")
        assertEquals("SpecialIssue", result.prefix)
        assertNull(result.number)
        assertNull(result.suffix)
    }

    @Test
    fun parseEmptyAndBlankCodes() {
        val emptyResult = CatalogCodeParser.parse("")
        assertNull(emptyResult.prefix)
        assertNull(emptyResult.number)
        assertNull(emptyResult.suffix)

        val blankResult = CatalogCodeParser.parse("   ")
        assertNull(blankResult.prefix)
        assertNull(blankResult.number)
        assertNull(blankResult.suffix)
    }
}
