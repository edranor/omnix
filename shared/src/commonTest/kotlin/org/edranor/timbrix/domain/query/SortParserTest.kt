package org.edranor.timbrix.domain.query

import kotlin.test.Test
import kotlin.test.assertEquals

class SortParserTest {
    @Test
    fun parseSingleFieldAscending() {
        val parser = SortParser("title ASC")
        val result = parser.parse()
        assertEquals(1, result.size)
        assertEquals("title", result[0].field)
        assertEquals(true, result[0].isAscending)
    }

    @Test
    fun parseSingleFieldDescending() {
        val parser = SortParser("year DESC")
        val result = parser.parse()
        assertEquals(1, result.size)
        assertEquals("year", result[0].field)
        assertEquals(false, result[0].isAscending)
    }

    @Test
    fun parseIsNotNullQuery() {
        val parser = org.edranor.timbrix.domain.query.QueryParser("title IS NOT NULL")
        val result = parser.parse()
        println(result)
    }

    @Test
    fun parseIsNullQuery() {
        val parser = org.edranor.timbrix.domain.query.QueryParser("country.name IS NOT NULL AND year > 1990")
        val result = parser.parse()
        println(result)
    }

    @Test
    fun parseFieldWithSpaceAndDirection() {
        val parser = SortParser("ord sg DESC")
        val result = parser.parse()
        assertEquals(1, result.size)
        assertEquals("ord sg", result[0].field)
        assertEquals(false, result[0].isAscending)
    }

    @Test
    fun parseMultipleFields() {
        val parser = SortParser("country.name ASC, issue_date DESC, title")
        val result = parser.parse()
        assertEquals(3, result.size)

        assertEquals("country.name", result[0].field)
        assertEquals(true, result[0].isAscending)

        assertEquals("issue_date", result[1].field)
        assertEquals(false, result[1].isAscending)

        assertEquals("title", result[2].field)
        assertEquals(true, result[2].isAscending) // Default is ascending
    }

    @Test
    fun parseEmptyString() {
        val parser = SortParser("")
        val result = parser.parse()
        assertEquals(0, result.size)
    }
}
