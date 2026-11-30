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

package org.edranor.omnix.importer

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CsvParserTest {
    @Test
    fun testParseCsvWithHeader_emptyAndBlankString() {
        assertTrue(CsvParser.parseCsvWithHeader("").isEmpty())
        assertTrue(CsvParser.parseCsvWithHeader("   ").isEmpty())
        assertTrue(CsvParser.parseCsvWithHeader("\n\r\n").isEmpty())
    }

    @Test
    fun testParseCsvWithHeader_headerOnlyReturnsEmpty() {
        val csv = "Name,Age,Country"
        val result = CsvParser.parseCsvWithHeader(csv)
        assertTrue(result.isEmpty())
    }

    @Test
    fun testParseCsvWithHeader_simpleRows() {
        val csv =
            """
            Title,Face Value,Year
            Penny Black,1d,1840
            Two Pence Blue,2d,1840
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(2, result.size)

        assertEquals("Penny Black", result[0]["Title"])
        assertEquals("1d", result[0]["Face Value"])
        assertEquals("1840", result[0]["Year"])

        assertEquals("Two Pence Blue", result[1]["Title"])
        assertEquals("2d", result[1]["Face Value"])
        assertEquals("1840", result[1]["Year"])
    }

    @Test
    fun testParseCsvWithHeader_quotedValuesWithCommas() {
        val csv =
            """
            Name,Description,Price
            "Smith, John","Collector, Specialist",100
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(1, result.size)
        assertEquals("Smith, John", result[0]["Name"])
        assertEquals("Collector, Specialist", result[0]["Description"])
        assertEquals("100", result[0]["Price"])
    }

    @Test
    fun testParseCsvWithHeader_escapedQuotes() {
        val csv =
            """
            Code,Quote
            Q1,"She said ""Hello World"" proudly"
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(1, result.size)
        assertEquals("Q1", result[0]["Code"])
        assertEquals("She said \"Hello World\" proudly", result[0]["Quote"])
    }

    @Test
    fun testParseCsvWithHeader_multilineQuotedValues() {
        val csv =
            """
            ID,Notes
            1,"Line 1
            Line 2
            Line 3"
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(1, result.size)
        assertEquals("1", result[0]["ID"])
        assertEquals("Line 1\nLine 2\nLine 3", result[0]["Notes"])
    }

    @Test
    fun testParseCsvWithHeader_crlfLineEndings() {
        val csv = "ColA,ColB\r\nVal1,Val2\r\nVal3,Val4\r\n"
        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(2, result.size)
        assertEquals("Val1", result[0]["ColA"])
        assertEquals("Val2", result[0]["ColB"])
        assertEquals("Val3", result[1]["ColA"])
        assertEquals("Val4", result[1]["ColB"])
    }

    @Test
    fun testParseCsvWithHeader_fewerAndExtraColumnsHandledGracefully() {
        val csv =
            """
            H1,H2,H3
            V1,V2
            V1,V2,V3,V4_Extra
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(2, result.size)
        assertEquals("V1", result[0]["H1"])
        assertEquals("V2", result[0]["H2"])
        assertEquals("", result[0]["H3"]) // missing column defaulted to empty string

        assertEquals("V1", result[1]["H1"])
        assertEquals("V2", result[1]["H2"])
        assertEquals("V3", result[1]["H3"])
        assertEquals(3, result[1].size) // extra column not added to map since not in headers
    }

    @Test
    fun testParseCsvWithHeader_emptyValuesAndBlankLines() {
        val csv =
            """
            A,B,C
            1,,3

            4,5,6
            """.trimIndent()

        val result = CsvParser.parseCsvWithHeader(csv)
        assertEquals(2, result.size)
        assertEquals("1", result[0]["A"])
        assertEquals("", result[0]["B"])
        assertEquals("3", result[0]["C"])
        assertEquals("4", result[1]["A"])
        assertEquals("5", result[1]["B"])
        assertEquals("6", result[1]["C"])
    }
}
