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
class DynamicQueryBuilder(
    private val isInventoryQuery: Boolean = false,
) {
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
        ast: QueryExpr?,
        categoryId: String?,
    ): String {
        sql.clear()
        binds.clear()

        sql.append("WHERE 1=1")
        if (categoryId != null) {
            sql.append(" AND category_id = ?")
            binds.add(categoryId)
        }

        if (ast != null) {
            sql.append(" AND (")
            visit(ast)
            sql.append(")")
        }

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

                val isListIn = expr.operator.equals("IN", ignoreCase = true) && expr.value is List<*>
                val isListNotIn = expr.operator.equals("NOT IN", ignoreCase = true) && expr.value is List<*>

                if (isListNotIn && expr.value is List<*>) {
                    val list = expr.value
                    if (list.isEmpty()) {
                        sql.append("1=1")
                    } else {
                        sql.append("(").append(column).append(" NOT IN (")
                        sql.append(list.joinToString(", ") { "?" })
                        binds.addAll(list.filterNotNull())
                        sql.append(") OR ").append(column).append(" IS NULL)")
                    }
                } else if (isListIn && expr.value is List<*>) {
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
                } else if (expr.operator.equals("NOT LIKE", ignoreCase = true)) {
                    val likeValue = expr.value.toString().replace("*", "%").replace("?", "_")
                    sql.append("(").append(column).append(" NOT LIKE ? OR ").append(column).append(" IS NULL)")
                    binds.add(likeValue)
                } else if (expr.operator.equals("GLOB", ignoreCase = true)) {
                    sql.append(column).append(" GLOB ?")
                    binds.add(expr.value.toString())
                } else if (expr.operator.equals("NOT GLOB", ignoreCase = true)) {
                    sql.append("(").append(column).append(" NOT GLOB ? OR ").append(column).append(" IS NULL)")
                    binds.add(expr.value.toString())
                } else if (expr.operator.equals("IS NULL", ignoreCase = true) || expr.operator.equals("IS NOT NULL", ignoreCase = true)) {
                    sql.append(column).append(" ").append(expr.operator.uppercase())
                } else {
                    val sqlOperator = if (expr.operator == ":") "=" else expr.operator
                    if (sqlOperator == "!=" || sqlOperator == "<>") {
                        sql.append("(").append(column).append(" ").append(sqlOperator).append(" ? OR ").append(column).append(" IS NULL)")
                    } else {
                        sql.append(column).append(" ").append(sqlOperator).append(" ?")
                    }
                    binds.add(expr.value)
                }
            }
            is QueryExpr.TextSearch -> {
                val predicates = TEXT_SEARCH_COLUMNS.joinToString(" OR ") { "$it LIKE ?" }
                sql.append("($predicates)")
                val searchStr = "%${expr.query}%"
                repeat(TEXT_SEARCH_COLUMNS.size) {
                    binds.add(searchStr)
                }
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
        val cleanField = field.trim().removeSurrounding("`").removeSurrounding("\"").trim()
        if (cleanField.isBlank()) return null
        val coreMapping =
            org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.find {
                it.name.equals(cleanField, ignoreCase = true) ||
                    it.label?.equals(cleanField, ignoreCase = true) == true ||
                    it.import_aliases?.any { alias -> alias.equals(cleanField, ignoreCase = true) } == true
            }?.core_mapping
                ?: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA.find {
                    it.name.equals(cleanField, ignoreCase = true) ||
                        it.label?.equals(cleanField, ignoreCase = true) == true ||
                        it.import_aliases?.any { alias -> alias.equals(cleanField, ignoreCase = true) } == true
                }?.core_mapping
        val normalizedField = (coreMapping ?: cleanField).lowercase()
        val registeredColumn = QueryColumnRegistry.resolveColumn(normalizedField)
        if (registeredColumn != null) {
            if (!isInventoryQuery && registeredColumn.startsWith("i.")) {
                return null
            }
            return registeredColumn
        }
        val sanitized = cleanField.replace("'", "")
        return "json_extract(details, '$.$sanitized')"
    }

    /**
     * Builds an ORDER BY clause from a sort query string.
     * @param sortQuery A comma-separated string of fields and optional directions (e.g., "year DESC, title ASC").
     * @return The SQL ORDER BY string.
     */
    fun buildOrderByClause(sortQuery: String?): String {
        if (sortQuery.isNullOrBlank()) {
            return DEFAULT_ORDER_BY
        }

        val sortExprs = org.edranor.omnix.domain.query.SortParser(sortQuery).parse()
        val orderByParts =
            sortExprs.mapNotNull { expr ->
                val column = mapFieldToColumn(expr.field)
                if (column != null) {
                    val dir = if (expr.isAscending) "ASC" else "DESC"
                    "$column $dir"
                } else {
                    null
                }
            }

        if (orderByParts.isEmpty()) {
            return DEFAULT_ORDER_BY
        }

        return "ORDER BY " + orderByParts.joinToString(", ")
    }

    companion object {
        val TEXT_SEARCH_COLUMNS = listOf("title", "issue_year", "country_name", "catalog_code")
        const val DEFAULT_ORDER_BY = "ORDER BY issue_year ASC, title ASC"
    }
}
