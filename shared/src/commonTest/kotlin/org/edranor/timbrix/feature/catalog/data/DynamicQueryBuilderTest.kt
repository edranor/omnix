package org.edranor.timbrix.feature.catalog.data

import org.edranor.timbrix.feature.catalog.domain.QueryExpr
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DynamicQueryBuilderTest {
    @Test
    fun testBuildWhereClauseEmpty() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.TextSearch("")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("WHERE 1=1"))
    }

    @Test
    fun testBuildWhereClauseWithCategory() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.TextSearch("")
        val sql = builder.buildWhereClause(ast, "cat_123")
        assertTrue(sql.contains("WHERE 1=1 AND c.category_id = ?"))
        assertEquals("cat_123", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseCondition() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("year", ">=", 1937.0)
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("c.issue_year >= ?"))
        assertEquals(1937.0, builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseLike() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("title", "LIKE", "%King George%")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("c.title LIKE ?"))
        assertEquals("%King George%", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseIn() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("country.code", "IN", listOf("GB", "US"))
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("co.code IN (?, ?)"))
        assertEquals("GB", builder.binds[0])
        assertEquals("US", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseTextSearch() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.TextSearch("1937")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(c.title LIKE ? OR c.issue_year LIKE ? OR co.name LIKE ? OR icc.code_value LIKE ?)"))
        assertEquals("%1937%", builder.binds[0])
        assertEquals("%1937%", builder.binds[1])
        assertEquals("%1937%", builder.binds[2])
        assertEquals("%1937%", builder.binds[3])
    }

    @Test
    fun testBuildWhereClauseAndOr() {
        val builder = DynamicQueryBuilder()
        val left = QueryExpr.Condition("year", ">=", 1937.0)
        val right = QueryExpr.Condition("color", "=", "Red")
        val ast = QueryExpr.And(left, right)

        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains("(c.issue_year >= ? AND COALESCE(json_extract(c.details, '$.Color'), json_extract(c.details, '$.Colors')) = ?)"),
        )
        assertEquals(1937.0, builder.binds[0])
        assertEquals("Red", builder.binds[1])
    }
}
