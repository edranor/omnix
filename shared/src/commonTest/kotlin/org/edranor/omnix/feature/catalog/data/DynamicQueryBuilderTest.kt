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
        assertTrue(sql.contains("WHERE 1=1 AND category_id = ?"))
        assertEquals("cat_123", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseCondition() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("year", ">=", 1937.0)
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("issue_year >= ?"))
        assertEquals(1937.0, builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseLike() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("title", "LIKE", "%King George%")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("title LIKE ?"))
        assertEquals("%King George%", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseNotLike() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("title", "NOT LIKE", "%King George%")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(title NOT LIKE ? OR title IS NULL)"))
        assertEquals("%King George%", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseGlob() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("catalog.code", "GLOB", "GB*[0-9]")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("catalog_code GLOB ?"))
        assertEquals("GB*[0-9]", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseNotGlob() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("catalog.code", "NOT GLOB", "*[0-9]")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(catalog_code NOT GLOB ? OR catalog_code IS NULL)"))
        assertEquals("*[0-9]", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseIn() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("country.code", "IN", listOf("GB", "US"))
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("country_code IN (?, ?)"))
        assertEquals("GB", builder.binds[0])
        assertEquals("US", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseNotIn() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("id", "NOT IN", listOf("uuid1", "uuid2"))
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("id NOT IN (?, ?)"))
        assertEquals("uuid1", builder.binds[0])
        assertEquals("uuid2", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseNotInEmptyList() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("id", "NOT IN", emptyList<String>())
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("1=1"))
        assertTrue(builder.binds.isEmpty())
    }

    @Test
    fun testBuildWhereClauseNotInNullableColumn() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.Condition("country", "NOT IN", listOf("GB"))
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(country_name NOT IN (?) OR country_name IS NULL)"))
        assertEquals("GB", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseTextSearch() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.TextSearch("1937")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(title LIKE ? OR issue_year LIKE ? OR country_name LIKE ? OR catalog_code LIKE ?)"))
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
            sql.contains("(issue_year >= ? AND COALESCE(json_extract(details, '$.Color'), json_extract(details, '$.Colors')) = ?)"),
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
        assertTrue(sql.contains("(face_value IS NULL AND (catalog_code != ? OR catalog_code IS NULL))"))
        assertEquals("GB 504d", builder.binds[0])
    }

    @Test
    fun testMapFieldToColumn() {
        val builder = DynamicQueryBuilder()
        assertEquals("country_name", builder.mapFieldToColumn("country"))
        assertEquals("country_name", builder.mapFieldToColumn("country.name"))
        assertEquals("country_name", builder.mapFieldToColumn("country_name"))
        assertEquals("country_code", builder.mapFieldToColumn("country.code"))
        assertEquals("country_code", builder.mapFieldToColumn("country_code"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country.display_name"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country.displayname"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country_display_name"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country.short_name"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country.shortname"))
        assertEquals("country_display_name", builder.mapFieldToColumn("country_short_name"))
        assertEquals("issue_year", builder.mapFieldToColumn("year"))
        assertEquals("issue_year", builder.mapFieldToColumn("issue_year"))
        assertEquals("issue_date_num", builder.mapFieldToColumn("issued"))
        assertEquals("issue_date_num", builder.mapFieldToColumn("date"))
        assertEquals("issue_date_num", builder.mapFieldToColumn("issue_date_num"))
        assertEquals("face_value", builder.mapFieldToColumn("face_value"))
        assertEquals("face_value_num", builder.mapFieldToColumn("face_value_num"))
        assertEquals("title", builder.mapFieldToColumn("title"))
        assertEquals("catalog_code", builder.mapFieldToColumn("catalog_code"))
        assertEquals("catalog_code", builder.mapFieldToColumn("catalog.code"))
        assertEquals("catalog_code", builder.mapFieldToColumn("catalog ref"))
        assertEquals("source_full_name", builder.mapFieldToColumn("data_source"))
        assertEquals("source_full_name", builder.mapFieldToColumn("source.name"))
        assertEquals("source_full_name", builder.mapFieldToColumn("source_full_name"))
        assertEquals("source_code", builder.mapFieldToColumn("data_source_code"))
        assertEquals("source_code", builder.mapFieldToColumn("source.code"))
        assertEquals("source_code", builder.mapFieldToColumn("source_code"))
        assertEquals("data_source_item_id", builder.mapFieldToColumn("data_source_item_id"))
        assertEquals("data_source_item_id", builder.mapFieldToColumn("source_ref"))
        assertEquals("category_name", builder.mapFieldToColumn("category"))
        assertEquals("category_name", builder.mapFieldToColumn("category_name"))
        assertEquals("category_code", builder.mapFieldToColumn("category_code"))
        assertEquals("category_id", builder.mapFieldToColumn("category_id"))
        assertEquals("denomination_name", builder.mapFieldToColumn("denomination"))
        assertEquals("denomination_name", builder.mapFieldToColumn("denomination_name"))
        assertEquals("denomination_symbol", builder.mapFieldToColumn("denomination_symbol"))
        assertEquals("default_catalog_name", builder.mapFieldToColumn("publisher"))
        assertEquals("default_catalog_name", builder.mapFieldToColumn("default_catalog_name"))
        assertEquals("default_catalog_full_name", builder.mapFieldToColumn("default_catalog_full_name"))
        assertEquals("major_variant_root_data_source_item_id", builder.mapFieldToColumn("major_variant"))
        assertEquals("minor_variant_root_data_source_item_id", builder.mapFieldToColumn("minor_variant"))
        assertEquals("overprint_root_data_source_item_id", builder.mapFieldToColumn("overprint"))
        assertEquals("json_extract(details, '$.Watermark')", builder.mapFieldToColumn("watermark"))
        assertEquals("json_extract(details, '$.CustomKey')", builder.mapFieldToColumn("CustomKey"))
        assertEquals("id", builder.mapFieldToColumn("id"))
    }

    @Test
    fun testBuildOrderByClause() {
        val builder = DynamicQueryBuilder()
        assertEquals("ORDER BY issue_year ASC, title ASC", builder.buildOrderByClause(null))
        assertEquals("ORDER BY issue_year ASC, title ASC", builder.buildOrderByClause(""))
        assertEquals("ORDER BY issue_year DESC, title ASC", builder.buildOrderByClause("year DESC, title ASC"))
        assertEquals("ORDER BY country_name ASC", builder.buildOrderByClause("country ASC"))
        assertEquals("ORDER BY country_name DESC", builder.buildOrderByClause("country_name DESC"))
        assertEquals("ORDER BY issue_year DESC", builder.buildOrderByClause("Issue Year DESC"))
        assertEquals("ORDER BY catalog_code ASC", builder.buildOrderByClause("Catalog Ref ASC"))
    }
}
