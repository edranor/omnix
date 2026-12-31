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
import kotlin.test.assertNotNull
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
        assertTrue(sql.contains("title LIKE ?"))
        assertTrue(sql.contains("subject LIKE ?"))
        assertTrue(sql.contains("issue_year LIKE ?"))
        assertTrue(sql.contains("country_name LIKE ?"))
        assertTrue(sql.contains("catalog_code LIKE ?"))
        assertTrue(sql.contains("section_name LIKE ?"))
        assertTrue(sql.contains("section_display_name LIKE ?"))
        assertTrue(sql.contains("face_value LIKE ?"))
        assertTrue(sql.contains("face_value_inscription LIKE ?"))
        assertTrue(sql.contains("additional_text LIKE ?"))
        assertTrue(sql.contains("cs.name LIKE ?"))
        assertTrue(sql.contains("json_extract(details, '$.Series')"))
        assertTrue(sql.contains("t.name LIKE ?"))
        assertEquals(13, builder.binds.size)
        assertTrue(builder.binds.all { it == "%1937%" })
    }

    @Test
    fun testBuildWhereClauseTextSearch_matchesSetAndSeries() {
        val builder = DynamicQueryBuilder()
        val ast = QueryExpr.TextSearch("Machin")
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains(
                "id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                    "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name LIKE ?)",
            ),
        )
        assertTrue(
            sql.contains(
                "COALESCE(json_extract(details, '$.Series'), json_extract(details, '$.series')) LIKE ?",
            ),
        )
        assertTrue(
            sql.contains(
                "id IN (SELECT rit.reference_item_id FROM reference_item_theme rit " +
                    "JOIN theme t ON rit.theme_id = t.id WHERE t.name LIKE ?)",
            ),
        )
        assertEquals(13, builder.binds.size)
        assertTrue(builder.binds.all { it == "%Machin%" })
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
    fun testTagAndTagsQueryMapping() {
        val builder = DynamicQueryBuilder()
        val ast = org.edranor.omnix.domain.query.QueryParser("tag = 'Aviation'").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("COALESCE(json_extract(details, '$.Tags'), json_extract(details, '$.Themes')) = ?"))
        assertEquals("Aviation", builder.binds[0])

        val builderTags = DynamicQueryBuilder()
        val astTags = org.edranor.omnix.domain.query.QueryParser("tags INCLUDES 'Space'").parse()
        val sqlTags = builderTags.buildWhereClause(astTags, null)
        assertTrue(sqlTags.contains("COALESCE(json_extract(details, '$.Tags'), json_extract(details, '$.Themes')) LIKE ?"))
        assertEquals("%Space%", builderTags.binds[0])

        val orderSql = builder.buildOrderByClause("tag ASC")
        assertEquals("ORDER BY COALESCE(json_extract(details, '$.Tags'), json_extract(details, '$.Themes')) ASC", orderSql)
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
        assertTrue(builder.buildOrderByClause("Catalog Ref ASC").contains("catalog_code_number ASC"))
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
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ? OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name = ?))"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals(2, builder.binds.size)
        assertEquals("Wilding Definitives", builder.binds[0])
        assertEquals("Wilding Definitives", builder.binds[1])
    }

    @Test
    fun testBuildWhereClauseSetInInventory() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("set:\"Wilding Definitives\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "reference_item_id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ? OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name = ?))"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals(2, builder.binds.size)
        assertEquals("Wilding Definitives", builder.binds[0])
        assertEquals("Wilding Definitives", builder.binds[1])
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
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name IN (?, ?) OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name IN (?, ?)))"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals(4, builder.binds.size)
        assertEquals("Set A", builder.binds[0])
        assertEquals("Set B", builder.binds[1])
        assertEquals("Set A", builder.binds[2])
        assertEquals("Set B", builder.binds[3])
    }

    @Test
    fun testBuildWhereClauseSetId() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("set_id = \"set_123\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        val expectedSubquery =
            "id IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.id = ? OR cs.parent_set_id = ?)"
        assertTrue(sql.contains(expectedSubquery))
        assertEquals(2, builder.binds.size)
        assertEquals("set_123", builder.binds[0])
        assertEquals("set_123", builder.binds[1])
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

        assertTrue(sql.contains("section_name = ?"))
        assertTrue(sql.contains("COALESCE(cs.effective_start_date_num / 10000, cs.start_year) IS NOT NULL"))
        assertEquals(4, builder.binds.size)
        assertEquals("Definitives", builder.binds[0])
        assertEquals("Definitives", builder.binds[1])
        assertEquals("Definitives", builder.binds[2])
        assertEquals("Definitives", builder.binds[3])
    }

    @Test
    fun testBuildWhereClauseSectionId() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("section_id = \"sec-123\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("section_id = ?"))
        assertTrue(sql.contains("cs.id = ? OR cs.parent_section_id = ?"))
        assertTrue(sql.contains("cs.applies_to_all_countries = 1"))
        assertTrue(sql.contains("country_group_member"))
        assertTrue(!sql.contains("cs.country_id IS NULL"))
        assertEquals(4, builder.binds.size)
        assertEquals("sec-123", builder.binds[0])
        assertEquals("sec-123", builder.binds[1])
        assertEquals("sec-123", builder.binds[2])
        assertEquals("sec-123", builder.binds[3])
    }

    @Test
    fun testBuildWhereClauseSectionInventory() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("section_id = \"sec-123\"").parse()
        val sql = builder.buildWhereClause(ast, null)

        assertTrue(sql.contains("(SELECT section_id FROM reference_item WHERE id = reference_item_id) = ?"))
        assertEquals(4, builder.binds.size)
        assertEquals("sec-123", builder.binds[0])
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

    @Test
    fun testBuildOrderByClauseCatalogCodeNaturalSort() {
        val builder = DynamicQueryBuilder()
        val sqlAsc = builder.buildOrderByClause("Catalog Ref ASC")
        assertTrue(sqlAsc.contains("COALESCE(catalog_code_prefix, '') ASC"))
        assertTrue(sqlAsc.contains("catalog_code_number ASC"))
        assertTrue(sqlAsc.contains("COALESCE(catalog_code_suffix, '') ASC"))

        val sqlDesc = builder.buildOrderByClause("catalog_code DESC")
        assertTrue(sqlDesc.contains("COALESCE(catalog_code_prefix, '') DESC"))
        assertTrue(sqlDesc.contains("catalog_code_number DESC"))
        assertTrue(sqlDesc.contains("COALESCE(catalog_code_suffix, '') DESC"))
    }

    @Test
    fun testNotesConditionReferenceQuery() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)

        // Text search with colon
        val astColon = org.edranor.omnix.domain.query.QueryParser("notes : \"BPA\"").parse()
        val sqlColon = builder.buildWhereClause(astColon, null)
        assertTrue(
            sqlColon.contains(
                "id IN (SELECT reference_item_id FROM reference_item_note WHERE (content LIKE ? OR (title IS NOT NULL AND title LIKE ?)))",
            ),
        )
        assertEquals("%BPA%", builder.binds[0])
        assertEquals("%BPA%", builder.binds[1])

        // Pattern search with LIKE
        val astLike = org.edranor.omnix.domain.query.QueryParser("notes LIKE \"%flaw%\"").parse()
        val sqlLike = builder.buildWhereClause(astLike, null)
        assertTrue(
            sqlLike.contains(
                "id IN (SELECT reference_item_id FROM reference_item_note WHERE (content LIKE ? OR (title IS NOT NULL AND title LIKE ?)))",
            ),
        )
        assertEquals("%flaw%", builder.binds[0])

        // IS NULL
        val astNull = org.edranor.omnix.domain.query.QueryParser("notes IS NULL").parse()
        val sqlNull = builder.buildWhereClause(astNull, null)
        assertTrue(sqlNull.contains("id NOT IN (SELECT reference_item_id FROM reference_item_note)"))

        // IS NOT NULL
        val astNotNull = org.edranor.omnix.domain.query.QueryParser("notes IS NOT NULL").parse()
        val sqlNotNull = builder.buildWhereClause(astNotNull, null)
        assertTrue(sqlNotNull.contains("id IN (SELECT reference_item_id FROM reference_item_note)"))

        // inventory.notes from catalog reference query
        val astInvNotes = org.edranor.omnix.domain.query.QueryParser("inventory.notes LIKE \"%mint%\"").parse()
        val sqlInvNotes = builder.buildWhereClause(astInvNotes, null)
        assertTrue(
            sqlInvNotes.contains(
                "id IN (SELECT i.reference_item_id FROM inventory_item i JOIN inventory_item_note inote ON i.id = inote.inventory_item_id WHERE (inote.content LIKE ? OR (inote.title IS NOT NULL AND inote.title LIKE ?)))",
            ),
        )
    }

    @Test
    fun testNotesConditionInventoryQuery() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)

        // Notes in inventory query targets inventory_item_note
        val astInv = org.edranor.omnix.domain.query.QueryParser("notes : \"flaw\"").parse()
        val sqlInv = builder.buildWhereClause(astInv, null)
        assertTrue(
            sqlInv.contains(
                "id IN (SELECT inventory_item_id FROM inventory_item_note WHERE (content LIKE ? OR (title IS NOT NULL AND title LIKE ?)))",
            ),
        )

        // reference.notes in inventory query targets reference_item_note using reference_item_id
        val astRef = org.edranor.omnix.domain.query.QueryParser("reference.notes : \"rare\"").parse()
        val sqlRef = builder.buildWhereClause(astRef, null)
        assertTrue(
            sqlRef.contains(
                "reference_item_id IN (SELECT reference_item_id FROM reference_item_note WHERE (content LIKE ? OR (title IS NOT NULL AND title LIKE ?)))",
            ),
        )

        // notes IS NULL in inventory query
        val astNull = org.edranor.omnix.domain.query.QueryParser("notes IS NULL").parse()
        val sqlNull = builder.buildWhereClause(astNull, null)
        assertTrue(sqlNull.contains("id NOT IN (SELECT inventory_item_id FROM inventory_item_note)"))
    }

    @Test
    fun testBuildOrderByClauseNotes() {
        val refBuilder = DynamicQueryBuilder(isInventoryQuery = false)
        val refOrderBy = refBuilder.buildOrderByClause("notes DESC")
        assertTrue(
            refOrderBy.contains(
                "(SELECT note_date FROM reference_item_note WHERE reference_item_id = id ORDER BY note_date_num DESC LIMIT 1) DESC",
            ),
        )

        val invBuilder = DynamicQueryBuilder(isInventoryQuery = true)
        val invOrderBy = invBuilder.buildOrderByClause("notes DESC")
        assertTrue(
            invOrderBy.contains(
                "(SELECT note_date FROM inventory_item_note WHERE inventory_item_id = id ORDER BY note_date_num DESC LIMIT 1) DESC",
            ),
        )
    }

    @Test
    fun testInventoryFieldInReferenceQuery() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("status = \"OWNED\"").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains(
                "(SELECT inv.status FROM inventory_item_view inv WHERE inv.reference_item_id = reference_item_view.id LIMIT 1) COLLATE NOCASE = ?",
            ),
        )
        assertEquals("OWNED", builder.binds[0])
    }

    @Test
    fun testThemeIdCondition_usesRecursiveCte() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("theme_id = \"th_transport\"").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains("WITH RECURSIVE sub_theme(id) AS (SELECT id FROM theme WHERE id = ?"),
        )
        assertTrue(
            sql.contains("SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id"),
        )
        assertEquals(1, builder.binds.size)
        assertEquals("th_transport", builder.binds[0])
    }

    @Test
    fun testThemeIdInList_usesRecursiveCte() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = QueryExpr.Condition("theme_id", "IN", listOf("th1", "th2"))
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains("reference_item_id IN (WITH RECURSIVE sub_theme(id) AS (SELECT id FROM theme WHERE id IN (?, ?)"),
        )
        assertEquals(2, builder.binds.size)
        assertEquals("th1", builder.binds[0])
        assertEquals("th2", builder.binds[1])
    }

    @Test
    fun testMissingCondition() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("missing = true").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains("id NOT IN (SELECT reference_item_id FROM inventory_item WHERE status = 'OWNED')"),
        )
    }

    @Test
    fun testThemeIsNotNull_joinsThemeTableToExcludeOrphans() {
        val builder = DynamicQueryBuilder(isInventoryQuery = false)
        val ast = org.edranor.omnix.domain.query.QueryParser("theme IS NOT NULL").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains(
                "id IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
            ),
        )
    }

    @Test
    fun testThemeIdIsNotNull_joinsThemeTableToExcludeOrphans() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("theme_id IS NOT NULL").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(
            sql.contains(
                "reference_item_id IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
            ),
        )
    }

    @Test
    fun testStatusQueryCaseInsensitiveAndNormalized() {
        val builder = DynamicQueryBuilder(isInventoryQuery = true)
        val ast = org.edranor.omnix.domain.query.QueryParser("status = \"sold\"").parse()
        val sql = builder.buildWhereClause(ast, null)
        assertTrue(sql.contains("status COLLATE NOCASE = ?"))
        assertEquals("SOLD", builder.binds[0])

        val disposalBuilder = DynamicQueryBuilder(isInventoryQuery = true)
        val disposalAst = org.edranor.omnix.domain.query.QueryParser("status = \"disposal\"").parse()
        val disposalSql = disposalBuilder.buildWhereClause(disposalAst, null)
        assertTrue(disposalSql.contains("status COLLATE NOCASE = ?"))
        assertEquals("FOR_SALE", disposalBuilder.binds[0])

        val forSaleInvalidBuilder = DynamicQueryBuilder(isInventoryQuery = true)
        val forSaleInvalidAst = org.edranor.omnix.domain.query.QueryParser("status = \"FOR_SALE_INVALID\"").parse()
        val forSaleInvalidSql = forSaleInvalidBuilder.buildWhereClause(forSaleInvalidAst, null)
        assertTrue(forSaleInvalidSql.contains("status COLLATE NOCASE = ?"))
        assertEquals("FOR_SALE_INVALID", forSaleInvalidBuilder.binds[0])
    }

    @Test
    fun testQueryWithCommaSeparatorPreservesSubsequentExpressions() {
        val ast = org.edranor.omnix.domain.query.QueryParser("inventory, status=sold").parse()
        assertNotNull(ast)
        assertTrue(ast is org.edranor.omnix.domain.query.QueryExpr.And)
        val andExpr = ast as org.edranor.omnix.domain.query.QueryExpr.And
        assertTrue(andExpr.left is org.edranor.omnix.domain.query.QueryExpr.TextSearch)
        assertTrue(andExpr.right is org.edranor.omnix.domain.query.QueryExpr.Condition)
        val cond = andExpr.right as org.edranor.omnix.domain.query.QueryExpr.Condition
        assertEquals("status", cond.field)
        assertEquals("sold", cond.value)
    }

    @Test
    fun testBuildWhereClauseCountryGroupOperators() {
        val builderNull = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlNull = builderNull.buildWhereClause(QueryExpr.Condition("country_group", "IS NULL", ""), null)
        assertTrue(sqlNull.contains("(country_id IS NULL OR country_id NOT IN (SELECT country_id FROM country_group_member))"))
        assertTrue(builderNull.binds.isEmpty())

        val builderNotNull = DynamicQueryBuilder(isInventoryQuery = true)
        val sqlNotNull = builderNotNull.buildWhereClause(QueryExpr.Condition("country_group_id", "IS NOT NULL", ""), null)
        assertTrue(
            sqlNotNull.contains(
                "(SELECT country_id FROM reference_item WHERE id = reference_item_id) IN (SELECT country_id FROM country_group_member)",
            ),
        )
        assertTrue(builderNotNull.binds.isEmpty())

        val builderIn = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlIn = builderIn.buildWhereClause(QueryExpr.Condition("country_group_id", "IN", listOf("grp_cw", "grp_eu")), null)
        assertTrue(sqlIn.contains("country_id IN (SELECT country_id FROM country_group_member WHERE group_id IN (?, ?))"))
        assertEquals(listOf<Any>("grp_cw", "grp_eu"), builderIn.binds)

        val builderNotIn = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlNotIn = builderNotIn.buildWhereClause(QueryExpr.Condition("country_group", "NOT IN", listOf("Europe")), null)
        assertTrue(
            sqlNotIn.contains(
                "(country_id NOT IN (SELECT cgm.country_id FROM country_group_member cgm JOIN country_group cg ON cgm.group_id = cg.id WHERE cg.name IN (?) OR cg.display_name IN (?)) OR country_id IS NULL)",
            ),
        )
        assertEquals(listOf<Any>("Europe", "Europe"), builderNotIn.binds)

        val builderLike = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlLike = builderLike.buildWhereClause(QueryExpr.Condition("country_group", "INCLUDES", "Commonwealth"), null)
        assertTrue(sqlLike.contains("cg.name LIKE ? OR (cg.display_name IS NOT NULL AND cg.display_name LIKE ?)"))
        assertEquals(listOf<Any>("%Commonwealth%", "%Commonwealth%"), builderLike.binds)

        val builderNotLike = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlNotLike = builderNotLike.buildWhereClause(QueryExpr.Condition("country_group", "NOT LIKE", "*Euro*"), null)
        assertTrue(
            sqlNotLike.contains(
                "(country_id NOT IN (SELECT cgm.country_id FROM country_group_member cgm JOIN country_group cg ON cgm.group_id = cg.id WHERE (cg.name LIKE ? OR (cg.display_name IS NOT NULL AND cg.display_name LIKE ?))) OR country_id IS NULL)",
            ),
        )
        assertEquals(listOf<Any>("%Euro%", "%Euro%"), builderNotLike.binds)
    }

    @Test
    fun testBuildWhereClauseSectionInAndNotIn() {
        val builderIn = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlIn = builderIn.buildWhereClause(QueryExpr.Condition("section_id", "IN", listOf("sec_1", "sec_2")), null)
        assertTrue(sqlIn.contains(" OR "))
        assertEquals(8, builderIn.binds.size)
        assertEquals("sec_1", builderIn.binds[0])
        assertEquals("sec_2", builderIn.binds[4])

        val builderNotIn = DynamicQueryBuilder(isInventoryQuery = false)
        val sqlNotIn = builderNotIn.buildWhereClause(QueryExpr.Condition("section_id", "NOT IN", listOf("sec_1")), null)
        assertTrue(sqlNotIn.contains("NOT ("))
        assertEquals(4, builderNotIn.binds.size)
    }
}
