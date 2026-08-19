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

package org.edranor.timbrix.feature.catalog.data

import org.edranor.timbrix.domain.query.QueryExpr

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
                    sql.append(column).append(" ").append(sqlOperator).append(" ?")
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
        val lowerField = field.lowercase()
        // Standard columns
        if (lowerField == "country" || lowerField == "country.name") return "co.name"
        if (lowerField == "country.code") return "co.code"
        if (lowerField == "country.short_name" || lowerField == "country.shortname") return "co.short_name"
        if (lowerField == "year" || lowerField == "issue_year") return "c.issue_year"
        if (lowerField == "date" || lowerField == "issue_date" || lowerField == "issuedate") return "c.issue_date_num"
        if (lowerField == "face_value" || lowerField == "face value") return "c.face_value_num"
        if (lowerField == "title") return "c.title"
        if (lowerField == "catalog.code") return "icc.code_value"
        if (lowerField == "source.name") return "ds.name"
        if (lowerField == "source.code") return "ds.code"
        if (lowerField == "source.ref") return "c.source_ref"
        if (lowerField == "format") return "json_extract(c.details, '$.Format')"
        if (lowerField == "series") return "json_extract(c.details, '$.Series')"
        if (lowerField == "emission" || lowerField == "emissions") return "json_extract(c.details, '$.Emission')"

        // Common Colnect Detail fields (JSON paths are case-sensitive)
        if (lowerField == "color" || lowerField == "colors") {
            return "COALESCE(json_extract(c.details, '$.Color'), " +
                "json_extract(c.details, '$.Colors'))"
        }
        if (lowerField == "composition") return "json_extract(c.details, '$.Composition')"
        if (lowerField == "printer") return "json_extract(c.details, '$.Printer')"
        if (lowerField == "watermark") return "json_extract(c.details, '$.Watermark')"
        if (lowerField == "perforation") return "json_extract(c.details, '$.Perforation')"
        if (lowerField == "currency") return "json_extract(c.details, '$.Currency')"
        if (lowerField == "size") return "json_extract(c.details, '$.Size')"

        // Inventory fields
        if (lowerField == "status") return "i.status"
        if (lowerField == "purchase_price" || lowerField == "purchase price" || lowerField == "purchaseprice") {
            return "i.purchase_price"
        }
        if (lowerField == "acquisition_date" || lowerField == "acquisition date" || lowerField == "acquisitiondate") {
            return "i.acquisition_date"
        }

        // Otherwise assume it's a detail field. Uses original case provided by user.
        return "json_extract(c.details, '$.$field')"
    }
}
