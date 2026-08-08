package org.edranor.timbrix.feature.catalog.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CatalogQueryParserTest {

    @Test
    fun testParseEmptyString() {
        val parser = CatalogQueryParser("   ")
        val ast = parser.parse()
        assertNull(ast)
    }

    @Test
    fun testParseSimpleTextSearch() {
        val parser = CatalogQueryParser("GB")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.TextSearch>(ast)
        assertEquals("GB", ast.query)
    }

    @Test
    fun testParseMultipleTextSearches() {
        val parser = CatalogQueryParser("GB 1937")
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
        val parser = CatalogQueryParser("country.code = GB")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("country.code", ast.field)
        assertEquals("=", ast.operator)
        assertEquals("GB", ast.value)
    }

    @Test
    fun testParseConditionWithQuotedString() {
        val parser = CatalogQueryParser("title = \"King George\"")
        val ast = parser.parse()
        assertNotNull(ast)
        assertIs<QueryExpr.Condition>(ast)
        assertEquals("title", ast.field)
        assertEquals("=", ast.operator)
        assertEquals("King George", ast.value)
    }

    @Test
    fun testParseLogicalAnd() {
        val parser = CatalogQueryParser("year >= 1937 AND year <= 1940")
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
        val parser = CatalogQueryParser("color = Red OR color = Blue")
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
        val parser = CatalogQueryParser("country IN (GB, US, FR)")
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
        val parser = CatalogQueryParser("year = 1937 OR year = 1940 AND color = Red")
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
        val parser = CatalogQueryParser("(year = 1937 OR year = 1940) AND color = Red")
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
}
