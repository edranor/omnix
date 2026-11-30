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

package org.edranor.omnix.domain.query

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QueryParserTest {
    @Test
    fun testParseEmptyString() {
        val parser = QueryParser("   ")
        val ast = parser.parse()
        assertNull(ast)
    }

    @Test
    fun testParseSimpleTextSearch() {
        val parser = QueryParser("GB")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.TextSearch>(ast)
        assertEquals("GB", ast.query)
    }

    @Test
    fun testParseMultipleTextSearches() {
        val parser = QueryParser("GB 1937")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.And>(ast)
        val left = ast.left as QueryExpr.TextSearch
        val right = ast.right as QueryExpr.TextSearch
        assertEquals("GB", left.query)
        assertEquals("1937", right.query)
    }

    @Test
    fun testParseConditionEquals() {
        val parser = QueryParser("country.code = GB")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("country.code", ast.field)
        assertEquals("=", ast.operator)
        assertEquals("GB", ast.value)
    }

    @Test
    fun testParseConditionWithQuotedString() {
        val parser = QueryParser("title = \"King George\"")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("title", ast.field)
        assertEquals("=", ast.operator)
        assertEquals("King George", ast.value)
    }

    @Test
    fun testParseLogicalAnd() {
        val parser = QueryParser("year >= 1937 AND year <= 1940")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.And>(ast)
        val left = ast.left as QueryExpr.Condition
        val right = ast.right as QueryExpr.Condition
        assertEquals("year", left.field)
        assertEquals(">=", left.operator)
        assertEquals(1937.0, left.value)
        assertEquals("year", right.field)
        assertEquals("<=", right.operator)
        assertEquals(1940.0, right.value)
    }

    @Test
    fun testParseLogicalOr() {
        val parser = QueryParser("color = Red OR color = Blue")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Or>(ast)
        val left = ast.left as QueryExpr.Condition
        val right = ast.right as QueryExpr.Condition
        assertEquals("color", left.field)
        assertEquals("=", left.operator)
        assertEquals("Red", left.value)
        assertEquals("color", right.field)
        assertEquals("=", right.operator)
        assertEquals("Blue", right.value)
    }

    @Test
    fun testParseInOperator() {
        val parser = QueryParser("country IN (GB, US, FR)")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("country", ast.field)
        assertEquals("IN", ast.operator)
        assertIs<List<*>>(ast.value)
        assertEquals(listOf("GB", "US", "FR"), ast.value)
    }

    @Test
    fun testParseComplexPrecedence() {
        // AND binds tighter than OR
        val parser = QueryParser("year = 1937 OR year = 1940 AND color = Red")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Or>(ast)
        val left = ast.left as QueryExpr.Condition
        val right = ast.right as QueryExpr.And
        assertEquals("year", left.field)
        assertEquals(1937.0, left.value)

        val rightLeft = right.left as QueryExpr.Condition
        assertEquals("year", rightLeft.field)
        assertEquals(1940.0, rightLeft.value)
    }

    @Test
    fun testParseParentheses() {
        val parser = QueryParser("(year = 1937 OR year = 1940) AND color = Red")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.And>(ast)
        val left = ast.left as QueryExpr.Or
        val right = ast.right as QueryExpr.Condition

        val leftLeft = left.left as QueryExpr.Condition
        assertEquals("year", leftLeft.field)
        assertEquals(1937.0, leftLeft.value)

        assertEquals("color", right.field)
        assertEquals("Red", right.value)
    }

    @Test
    fun testParseNotInOperator() {
        val parser = QueryParser("id NOT IN ('uuid1', 'uuid2')")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("id", ast.field)
        assertEquals("NOT IN", ast.operator)
        assertIs<List<*>>(ast.value)
        assertEquals(listOf("uuid1", "uuid2"), ast.value)
    }

    @Test
    fun testParseNotInOperatorUnquoted() {
        val parser = QueryParser("id NOT IN (uuid1, uuid2)")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("id", ast.field)
        assertEquals("NOT IN", ast.operator)
        assertIs<List<*>>(ast.value)
        assertEquals(listOf("uuid1", "uuid2"), ast.value)
    }

    @Test
    fun testParseCompoundQueryWithNotIn() {
        val parser = QueryParser("country = GB AND id NOT IN ('uuid1')")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.And>(ast)
        val left = ast.left as QueryExpr.Condition
        val right = ast.right as QueryExpr.Condition
        assertEquals("country", left.field)
        assertEquals("=", left.operator)
        assertEquals("GB", left.value)
        assertEquals("id", right.field)
        assertEquals("NOT IN", right.operator)
        assertEquals(listOf("uuid1"), right.value)
    }

    @Test
    fun testParseGlobOperator() {
        val parser = QueryParser("catalog.code GLOB \"GB*[0-9]\"")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("catalog.code", ast.field)
        assertEquals("GLOB", ast.operator)
        assertEquals("GB*[0-9]", ast.value)
    }

    @Test
    fun testParseNotGlobOperator() {
        val parser = QueryParser("catalog.code NOT GLOB \"*[0-9]\"")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("catalog.code", ast.field)
        assertEquals("NOT GLOB", ast.operator)
        assertEquals("*[0-9]", ast.value)
    }

    @Test
    fun testParseNotLikeOperator() {
        val parser = QueryParser("title NOT LIKE \"%King%\"")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("title", ast.field)
        assertEquals("NOT LIKE", ast.operator)
        assertEquals("%King%", ast.value)
    }
}
