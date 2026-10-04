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

    @Test
    fun testBuildWhereClauseNumericDateExactDate() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("issued < 1952-12-05").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("issue_date_num < ?"))
        assertEquals(19521205L, builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseNumericDateInclusiveUpperBound() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("issued <= 1952-12-05").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("issue_date_num <= ?"))
        assertEquals(19521205L, builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseNumericDateEightDigitStart() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("issued >= 19370101").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("issue_date_num >= ?"))
        assertEquals(19370101L, builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseNumericDateYearOnlyEquals() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("issued = 1952").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(issue_date_num >= ? AND issue_date_num <= ?)"))
        assertEquals(19520101L, builder.binds[0])
        assertEquals(19521231L, builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseNumericDateYearOnlyInequalities() {
        val builderLt = DynamicQueryBuilder()
        val astLt = org.edranor.omnix.domain.query.QueryParser("issued < 1952").parse()
        val sqlLt = builderLt.buildWhereClause(astLt, null)
        assertTrue(sqlLt.contains("issue_date_num < ?"))
        assertEquals(19520101L, builderLt.binds[0])

        val builderLte = DynamicQueryBuilder()
        val astLte = org.edranor.omnix.domain.query.QueryParser("issued <= 1952").parse()
        val sqlLte = builderLte.buildWhereClause(astLte, null)
        assertTrue(sqlLte.contains("issue_date_num <= ?"))
        assertEquals(19521231L, builderLte.binds[0])

        val builderGt = DynamicQueryBuilder()
        val astGt = org.edranor.omnix.domain.query.QueryParser("issued > 1952").parse()
        val sqlGt = builderGt.buildWhereClause(astGt, null)
        assertTrue(sqlGt.contains("issue_date_num > ?"))
        assertEquals(19521231L, builderGt.binds[0])

        val builderGte = DynamicQueryBuilder()
        val astGte = org.edranor.omnix.domain.query.QueryParser("issued >= 1952").parse()
        val sqlGte = builderGte.buildWhereClause(astGte, null)
        assertTrue(sqlGte.contains("issue_date_num >= ?"))
        assertEquals(19520101L, builderGte.binds[0])
    }

    @Test
    fun testBuildWhereClauseNumericDateYearMonth() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("issued = 1952-12").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("(issue_date_num >= ? AND issue_date_num <= ?)"))
        assertEquals(19521201L, builder.binds[0])
        assertEquals(19521231L, builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseUserReportedSearch() {
        val query = "issued >= 19370101 AND issued < 1952-12-05 AND face_value_num < 24 AND Format = Stamp AND Emission = Definitive AND catalog.code IS NOT NULL"
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser(query).parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("issue_date_num >= ?"))
        assertTrue(sql.contains("issue_date_num < ?"))
        assertTrue(sql.contains("face_value_num < ?"))
        assertTrue(sql.contains("json_extract(details, '$.Format') = ?"))
        assertTrue(sql.contains("json_extract(details, '$.Emission') = ?"))
        assertTrue(sql.contains("catalog_code IS NOT NULL"))

        assertEquals(19370101L, builder.binds[0])
        assertEquals(19521205L, builder.binds[1])
        assertEquals(24.0, builder.binds[2])
        assertEquals("Stamp", builder.binds[3])
        assertEquals("Definitive", builder.binds[4])
    }

    @Test
    fun testBuildWhereClauseSetInCatalog() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("set:\"Wilding Definitives\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ?)"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals("Wilding Definitives", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseSetInInventory() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("set:\"Wilding Definitives\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "reference_item_id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ?)"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals("Wilding Definitives", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseSetPatternLike() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("set LIKE \"Wilding%\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name LIKE ?)"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals("Wilding%", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseSetInList() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("set IN (\"Set A\", \"Set B\")").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name IN (?, ?))"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals("Set A", builder.binds[0])
        assertEquals("Set B", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseSetId() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("set_id = \"set_123\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id IN (SELECT reference_item_id FROM collectible_set_item WHERE set_id = ?)"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals("set_123", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseSetNullCheck() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("set IS NULL").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id NOT IN (SELECT reference_item_id FROM collectible_set_item)"
        assertTrue(sql.contains(expectedSubquery))
    }

    @Test
    fun testBuildWhereClauseSectionName() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("section = \"Definitives\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("collectible_set_item csi"))
        assertTrue(sql.contains("JOIN catalog_section sec ON s.section_id = sec.id"))
        assertTrue(sql.contains("cs.start_year IS NOT NULL"))
        assertEquals("Definitives", builder.binds[0])
        assertEquals("Definitives", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseSectionId() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("section_id = \"sec-123\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("s.section_id = ?"))
        assertTrue(sql.contains("cs.id = ?"))
        assertEquals("sec-123", builder.binds[0])
        assertEquals("sec-123", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseCountryIdCatalog() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("country_id = \"c-gb\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("country_id = ?"))
        assertEquals("c-gb", builder.binds[0])
    }

    @Test
    fun testBuildWhereClauseCountryIdInventory() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("country_id = \"c-fr\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("(SELECT country_id FROM reference_item WHERE id = reference_item_id) = ?"))
        assertEquals("c-fr", builder.binds[0])
    }
}
