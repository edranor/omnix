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

package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.domain.query.QueryExpr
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

    @Test
    fun testBuildWhereClauseInequality() {
        val builder = DynamicQueryBuilder()
        val left = QueryExpr.Condition("face_value", "IS NULL", "")
        val right = QueryExpr.Condition("catalog.code", "!=", "GB 504d")
        val ast = QueryExpr.And(left, right)

        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(c.face_value IS NULL AND (icc.code_value != ? OR icc.code_value IS NULL))"))
        assertEquals("GB 504d", builder.binds[0])
    }
}
