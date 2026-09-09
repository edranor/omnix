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

/**
 * Builder class that translates a parsed [QueryExpr] AST into a parameterized SQL WHERE clause.
 *
 * This uses parameterized queries `?` with a mutable [binds] list to ensure the query is
 * safe against SQL injection, even when handling complex nested logical conditions and text search.
 */
class DynamicQueryBuilder {
    /** The raw SQL string builder containing the `WHERE` clause and placeholders. */
    val sql = StringBuilder()

    /** The ordered list of parameters matching the `?` placeholders in the SQL string. */
    val binds = mutableListOf<Any>()

    /**
     * Builds a complete WHERE clause based on the given abstract syntax tree (AST).
     *
     * @param ast The root [QueryExpr] expression representing the parsed search query.
     * @param categoryId An optional category constraint. If provided, restricts items to this category.
     * @return The resulting SQL WHERE clause string containing `?` placeholders.
     */
    fun buildWhereClause(
        ast: QueryExpr,
        categoryId: String?,
    ): String {
        sql.clear()
        binds.clear()

        sql.append("WHERE 1=1")
        if (categoryId != null) {
            sql.append(" AND c.category_id = ?")
            binds.add(categoryId)
        }

        sql.append(" AND (")
        visit(ast)
        sql.append(")")

        return sql.toString()
    }

    /**
     * Recursively traverses the AST, appending the respective SQL chunks and parameter bindings.
     */
    private fun visit(expr: QueryExpr) {
        when (expr) {
            is QueryExpr.And -> {
                sql.append("(")
                visit(expr.left)
                sql.append(" AND ")
                visit(expr.right)
                sql.append(")")
            }
            is QueryExpr.Or -> {
                sql.append("(")
                visit(expr.left)
                sql.append(" OR ")
                visit(expr.right)
                sql.append(")")
            }
            is QueryExpr.Condition -> {
                val column = mapFieldToColumn(expr.field)
                if (column == null) {
                    // Unknown field, always false
                    sql.append("0")
                    return
                }

                if (expr.operator.equals("IN", ignoreCase = true) && expr.value is List<*>) {
                    sql.append(column).append(" IN (")
                    val list = expr.value
                    if (list.isEmpty()) {
                        sql.append("NULL")
                    } else {
                        sql.append(list.joinToString(", ") { "?" })
                        binds.addAll(list.filterNotNull())
                    }
                    sql.append(")")
                } else if (expr.operator.equals("STARTSWITH", ignoreCase = true)) {
                    sql.append(column).append(" LIKE ?")
                    binds.add("${expr.value}%")
                } else if (expr.operator.equals("ENDSWITH", ignoreCase = true)) {
                    sql.append(column).append(" LIKE ?")
                    binds.add("%${expr.value}")
                } else if (expr.operator.equals("INCLUDES", ignoreCase = true)) {
                    sql.append(column).append(" LIKE ?")
                    binds.add("%${expr.value}%")
                } else if (expr.operator.equals("LIKE", ignoreCase = true)) {
                    sql.append(column).append(" LIKE ?")
                    val likeValue = expr.value.toString().replace("*", "%").replace("?", "_")
                    binds.add(likeValue)
                } else if (expr.operator.equals("IS NULL", ignoreCase = true) || expr.operator.equals("IS NOT NULL", ignoreCase = true)) {
                    sql.append(column).append(" ").append(expr.operator.uppercase())
                } else {
                    val sqlOperator = if (expr.operator == ":") "=" else expr.operator
                    if (sqlOperator == "!=" || sqlOperator == "<>" || sqlOperator.equals("NOT LIKE", ignoreCase = true)) {
                        sql.append("(").append(column).append(" ").append(sqlOperator).append(" ? OR ").append(column).append(" IS NULL)")
                    } else {
                        sql.append(column).append(" ").append(sqlOperator).append(" ?")
                    }
                    binds.add(expr.value)
                }
            }
            is QueryExpr.TextSearch -> {
                sql.append("(c.title LIKE ? OR c.issue_year LIKE ? OR co.name LIKE ? OR icc.code_value LIKE ?)")
                val searchStr = "%${expr.query}%"
                binds.add(searchStr)
                binds.add(searchStr)
                binds.add(searchStr)
                binds.add(searchStr)
            }
        }
    }

    /**
     * Maps a logical field name from the AST to the actual SQL column or JSON extract path.
     *
     * @param field The logical field name provided by the user.
     * @return The corresponding SQL representation of the field, or null if unknown.
     */
    fun mapFieldToColumn(field: String): String? {
        val coreMapping =
            org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.find {
                it.name.equals(field, ignoreCase = true)
            }?.core_mapping
        val normalizedField = coreMapping ?: field.lowercase()
        return when (normalizedField) {
            "country", "country.name" -> "co.name"
            "country.code" -> "co.code"
            "country.short_name", "country.shortname" -> "co.short_name"
            "year", "issue_year", "issue year" -> "c.issue_year"
            "issued", "date", "issue_date", "issuedate", "issue date" -> "c.issue_date_num"
            "face_value", "face value" -> "c.face_value"
            "face_value_num", "face value num" -> "c.face_value_num"
            "title" -> "c.title"
            "catalog_code", "catalog.code", "catalog ref" -> "icc.code_value"
            "data_source", "source.name", "data source" -> "ds.name"
            "source.code" -> "ds.code"
            "source_ref", "source.ref" -> "c.source_ref"
            "format" -> "json_extract(c.details, '$.Format')"
            "series" -> "json_extract(c.details, '$.Series')"
            "emission", "emissions" -> "json_extract(c.details, '$.Emission')"
            "color", "colors" -> "COALESCE(json_extract(c.details, '$.Color'), json_extract(c.details, '$.Colors'))"
            "composition" -> "json_extract(c.details, '$.Composition')"
            "printer" -> "json_extract(c.details, '$.Printer')"
            "watermark" -> "json_extract(c.details, '$.Watermark')"
            "perforation" -> "json_extract(c.details, '$.Perforation')"
            "currency" -> "json_extract(c.details, '$.Currency')"
            "size" -> "json_extract(c.details, '$.Size')"
            "status" -> "i.status"
            "purchase_price", "purchase price", "purchaseprice" -> "i.purchase_price"
            "acquisition_date", "acquisition date", "acquisitiondate" -> "i.acquisition_date"
            "quantity" -> "i.quantity"
            "rating" -> "i.rating"
            "location" -> "i.location"
            "condition", "condition_grade" -> "i.condition_grade"
            "dataset_id" -> "c.dataset_id"
            "inventory_id" -> "i.id"
            "id" -> "c.id"
            else -> "json_extract(c.details, '$.$field')"
        }
    }

    /**
     * Builds an ORDER BY clause from a sort query string.
     * @param sortQuery A comma-separated string of fields and optional directions (e.g., "year DESC, title ASC").
     * @return The SQL ORDER BY string.
     */
    fun buildOrderByClause(sortQuery: String?): String {
        if (sortQuery.isNullOrBlank()) {
            return "ORDER BY c.issue_year ASC, c.title ASC"
        }

        val parts = sortQuery.split(",").map { it.trim() }
        val orderByParts =
            parts.mapNotNull { part ->
                val tokens = part.split("\\s+".toRegex())
                if (tokens.isEmpty() || tokens[0].isBlank()) return@mapNotNull null
                val field = tokens[0]
                val dir = if (tokens.size > 1 && tokens[1].equals("DESC", ignoreCase = true)) "DESC" else "ASC"
                val column = mapFieldToColumn(field)
                if (column != null) {
                    "$column $dir"
                } else {
                    null
                }
            }

        if (orderByParts.isEmpty()) {
            return "ORDER BY c.issue_year ASC, c.title ASC"
        }

        return "ORDER BY " + orderByParts.joinToString(", ")
    }
}
