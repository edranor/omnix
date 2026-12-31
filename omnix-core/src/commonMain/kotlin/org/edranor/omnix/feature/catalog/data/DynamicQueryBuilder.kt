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
@Suppress("LargeClass")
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
    @Suppress("LongMethod")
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
                if (isSetField(expr.field)) {
                    buildSetCondition(expr.operator, expr.value)
                    return
                }
                if (isSetIdField(expr.field)) {
                    buildSetIdCondition(expr.operator, expr.value)
                    return
                }
                if (isSectionField(expr.field)) {
                    buildSectionCondition(expr.operator, expr.value, isId = false)
                    return
                }
                if (isSectionIdField(expr.field)) {
                    buildSectionCondition(expr.operator, expr.value, isId = true)
                    return
                }
                if (isCountryGroupField(expr.field)) {
                    buildCountryGroupCondition(expr.operator, expr.value, isId = false)
                    return
                }
                if (isCountryGroupIdField(expr.field)) {
                    buildCountryGroupCondition(expr.operator, expr.value, isId = true)
                    return
                }
                if (isNotesField(expr.field)) {
                    buildNotesCondition(expr.field, expr.operator, expr.value)
                    return
                }
                if (isThemeField(expr.field)) {
                    buildThemeCondition(expr.operator, expr.value)
                    return
                }
                if (isThemeIdField(expr.field)) {
                    buildThemeIdCondition(expr.operator, expr.value)
                    return
                }
                if (isMissingField(expr.field)) {
                    buildMissingCondition(expr.operator, expr.value)
                    return
                }

                val column = mapFieldToColumn(expr.field)
                if (column == null) {
                    // Unknown field, always false
                    sql.append("0")
                    return
                }

                if (isNumericDateColumn(column)) {
                    buildNumericDateCondition(column, expr.operator, expr.value)
                    return
                }

                val value = expr.value
                val upperOp = expr.operator.uppercase()
                val isStatusCol = column.contains("status", ignoreCase = true)
                val colExpr = if (isStatusCol) "$column COLLATE NOCASE" else column
                val finalValue =
                    if (isStatusCol && value is List<*>) {
                        value.map { item ->
                            if (item is String) {
                                val upper = item.trim().uppercase()
                                if (upper == "DISPOSAL") "FOR_SALE" else upper
                            } else {
                                item
                            }
                        }
                    } else {
                        value
                    }
                if (upperOp == "NOT IN" && finalValue is List<*>) {
                    if (finalValue.isEmpty()) {
                        sql.append("1=1")
                    } else {
                        sql.append("(").append(colExpr).append(" NOT IN (")
                        sql.append(finalValue.joinToString(", ") { "?" })
                        binds.addAll(finalValue.filterNotNull())
                        sql.append(") OR ").append(column).append(" IS NULL)")
                    }
                } else if (upperOp == "IN" && finalValue is List<*>) {
                    sql.append(colExpr).append(" IN (")
                    if (finalValue.isEmpty()) {
                        sql.append("NULL")
                    } else {
                        sql.append(finalValue.joinToString(", ") { "?" })
                        binds.addAll(finalValue.filterNotNull())
                    }
                    sql.append(")")
                } else if (upperOp in PATTERN_OPERATORS) {
                    appendPatternCondition(column, upperOp, finalValue)
                } else if (upperOp == "IS NULL" || upperOp == "IS NOT NULL") {
                    sql.append(column).append(" ").append(upperOp)
                } else {
                    appendStandardCondition(column, expr.operator, finalValue)
                }
            }
            is QueryExpr.TextSearch -> {
                val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
                val textColumns = if (isInventoryQuery) TEXT_SEARCH_COLUMNS + "sku" else TEXT_SEARCH_COLUMNS
                val basePredicates = textColumns.map { "$it LIKE ?" }
                val setPredicate =
                    "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi " +
                        "JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name LIKE ?)"
                val seriesPredicate = "COALESCE(json_extract(details, '$.Series'), json_extract(details, '$.series')) LIKE ?"
                val themePredicate =
                    "$targetRefId IN (SELECT rit.reference_item_id FROM reference_item_theme rit " +
                        "JOIN theme t ON rit.theme_id = t.id WHERE t.name LIKE ?)"
                val allPredicates = basePredicates + listOf(setPredicate, seriesPredicate, themePredicate)
                sql.append("(${allPredicates.joinToString(" OR ")})")
                val searchStr = "%${expr.query}%"
                repeat(allPredicates.size) {
                    binds.add(searchStr)
                }
            }
        }
    }

    private fun isNumericDateColumn(column: String): Boolean {
        return column == "issue_date_num" || column.endsWith("_date_num")
    }

    private data class DateRange(val startNum: Long, val endNum: Long, val isExactDay: Boolean)

    private fun parseDateRange(value: Any?): DateRange? {
        if (value == null) return null
        return when (value) {
            is Number -> {
                val longVal = value.toLong()
                when {
                    longVal in 10000101L..99991231L -> DateRange(longVal, longVal, true)
                    longVal in 1000L..9999L -> DateRange(longVal * 10000L + 101L, longVal * 10000L + 1231L, false)
                    else -> null
                }
            }
            is String -> {
                val clean = value.trim().removeSurrounding("\"").removeSurrounding("'")
                val parts = clean.split(Regex("[\\-/. ]+")).filter { it.isNotBlank() }
                if (parts.isEmpty()) return null

                val yearPart = parts[0].filter { it.isDigit() }
                if (parts.size == 1) {
                    if (yearPart.length == 8) {
                        val y = yearPart.substring(0, 4).toLongOrNull() ?: return null
                        val m = yearPart.substring(4, 6).toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
                        val d = yearPart.substring(6, 8).toLongOrNull()?.coerceIn(1L, 31L) ?: 1L
                        val num = y * 10000L + m * 100L + d
                        return DateRange(num, num, true)
                    }
                    val y = yearPart.toLongOrNull() ?: return null
                    if (y in 1000L..9999L) {
                        return DateRange(y * 10000L + 101L, y * 10000L + 1231L, false)
                    }
                    return null
                }
                val y = yearPart.toLongOrNull() ?: return null
                if (parts.size == 2) {
                    val m = parts[1].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
                    val lastDay = getDaysInMonth(y, m)
                    return DateRange(y * 10000L + m * 100L + 1L, y * 10000L + m * 100L + lastDay, false)
                }
                if (parts.size >= 3) {
                    val m = parts[1].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
                    val d = parts[2].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 31L) ?: 1L
                    val num = y * 10000L + m * 100L + d
                    return DateRange(num, num, true)
                }
                null
            }
            else -> null
        }
    }

    private fun getDaysInMonth(
        year: Long,
        month: Long,
    ): Long {
        return when (month) {
            1L, 3L, 5L, 7L, 8L, 10L, 12L -> 31L
            4L, 6L, 9L, 11L -> 30L
            2L -> if ((year % 4L == 0L && year % 100L != 0L) || (year % 400L == 0L)) 29L else 28L
            else -> 31L
        }
    }

    private fun buildNumericDateCondition(
        column: String,
        operator: String,
        value: Any,
    ) {
        val upperOp = operator.uppercase()
        if (upperOp == "IS NULL" || upperOp == "IS NOT NULL") {
            sql.append(column).append(" ").append(upperOp)
            return
        }

        if ((upperOp == "IN" || upperOp == "NOT IN") && value is List<*>) {
            val parsedList = value.mapNotNull { parseDateRange(it)?.startNum }
            if (upperOp == "NOT IN") {
                if (parsedList.isEmpty()) {
                    sql.append("1=1")
                } else {
                    sql.append("(").append(column).append(" NOT IN (")
                    sql.append(parsedList.joinToString(", ") { "?" })
                    binds.addAll(parsedList)
                    sql.append(") OR ").append(column).append(" IS NULL)")
                }
            } else {
                sql.append(column).append(" IN (")
                if (parsedList.isEmpty()) {
                    sql.append("NULL")
                } else {
                    sql.append(parsedList.joinToString(", ") { "?" })
                    binds.addAll(parsedList)
                }
                sql.append(")")
            }
            return
        }

        if (upperOp in PATTERN_OPERATORS) {
            appendPatternCondition(column, upperOp, value)
            return
        }

        val range = parseDateRange(value)
        if (range == null) {
            appendStandardCondition(column, operator, value)
            return
        }

        when (operator) {
            "<" -> {
                sql.append(column).append(" < ?")
                binds.add(range.startNum)
            }
            "<=" -> {
                sql.append(column).append(" <= ?")
                binds.add(range.endNum)
            }
            ">" -> {
                sql.append(column).append(" > ?")
                binds.add(range.endNum)
            }
            ">=" -> {
                sql.append(column).append(" >= ?")
                binds.add(range.startNum)
            }
            "=", ":" -> {
                if (range.isExactDay) {
                    sql.append(column).append(" = ?")
                    binds.add(range.startNum)
                } else {
                    sql.append("(").append(column).append(" >= ? AND ").append(column).append(" <= ?)")
                    binds.add(range.startNum)
                    binds.add(range.endNum)
                }
            }
            "!=", "<>" -> {
                if (range.isExactDay) {
                    sql.append("(").append(column).append(" != ? OR ").append(column).append(" IS NULL)")
                    binds.add(range.startNum)
                } else {
                    sql.append("(").append(column).append(" < ? OR ").append(column).append(" > ? OR ").append(column).append(" IS NULL)")
                    binds.add(range.startNum)
                    binds.add(range.endNum)
                }
            }
            else -> {
                appendStandardCondition(column, operator, range.startNum)
            }
        }
    }

    private fun appendPatternCondition(
        column: String,
        upperOp: String,
        value: Any,
    ) {
        when (upperOp) {
            "STARTSWITH" -> {
                sql.append(column).append(" LIKE ?")
                binds.add("$value%")
            }
            "ENDSWITH" -> {
                sql.append(column).append(" LIKE ?")
                binds.add("%$value")
            }
            "INCLUDES" -> {
                sql.append(column).append(" LIKE ?")
                binds.add("%$value%")
            }
            "LIKE" -> {
                sql.append(column).append(" LIKE ?")
                val likeValue = value.toString().replace("*", "%").replace("?", "_")
                binds.add(likeValue)
            }
            "NOT LIKE" -> {
                val likeValue = value.toString().replace("*", "%").replace("?", "_")
                sql.append("(").append(column).append(" NOT LIKE ? OR ").append(column).append(" IS NULL)")
                binds.add(likeValue)
            }
            "GLOB" -> {
                sql.append(column).append(" GLOB ?")
                binds.add(value.toString())
            }
            "NOT GLOB" -> {
                sql.append("(").append(column).append(" NOT GLOB ? OR ").append(column).append(" IS NULL)")
                binds.add(value.toString())
            }
        }
    }

    private fun isThemeField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean == "theme" || clean == "theme_name" || clean == "themename"
    }

    private fun isThemeIdField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean == "theme_id" || clean == "themeid"
    }

    private fun isMissingField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean == "missing" || clean == "uncollected"
    }

    private fun buildMissingCondition(
        operator: String,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val isMissing =
            when (value) {
                is Boolean -> value
                is Number -> value.toInt() != 0
                else -> value.toString().equals("true", ignoreCase = true) || value.toString() == "1"
            }
        val shouldBeMissing = if (operator == "!=" || operator == "<>") !isMissing else isMissing
        if (shouldBeMissing) {
            sql.append("$targetRefId NOT IN (SELECT reference_item_id FROM inventory_item WHERE status = 'OWNED')")
        } else {
            sql.append("$targetRefId IN (SELECT reference_item_id FROM inventory_item WHERE status = 'OWNED')")
        }
    }

    private fun buildThemeIdCondition(
        operator: String,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> {
                sql.append(
                    "$targetRefId NOT IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
                )
            }
            upperOp == "IS NOT NULL" -> {
                sql.append(
                    "$targetRefId IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
                )
            }
            upperOp == "IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("0")
                } else {
                    sql.append(
                        "$targetRefId IN (WITH RECURSIVE sub_theme(id) AS (" +
                            "SELECT id FROM theme WHERE id IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(
                        ") UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                            "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id)",
                    )
                    binds.addAll(value.filterNotNull())
                }
            }
            upperOp == "NOT IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("1=1")
                } else {
                    sql.append(
                        "($targetRefId NOT IN (WITH RECURSIVE sub_theme(id) AS (" +
                            "SELECT id FROM theme WHERE id IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(
                        ") UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                            "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id))",
                    )
                    binds.addAll(value.filterNotNull())
                }
            }
            operator == "!=" || operator == "<>" -> {
                sql.append(
                    "($targetRefId NOT IN (WITH RECURSIVE sub_theme(id) AS (" +
                        "SELECT id FROM theme WHERE id = ? " +
                        "UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                        "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id))",
                )
                binds.add(value)
            }
            else -> {
                sql.append(
                    "$targetRefId IN (WITH RECURSIVE sub_theme(id) AS (" +
                        "SELECT id FROM theme WHERE id = ? " +
                        "UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                        "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id)",
                )
                binds.add(value)
            }
        }
    }

    private fun buildThemeCondition(
        operator: String,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> {
                sql.append(
                    "$targetRefId NOT IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
                )
            }
            upperOp == "IS NOT NULL" -> {
                sql.append(
                    "$targetRefId IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id)",
                )
            }
            upperOp in PATTERN_OPERATORS -> {
                sql.append(
                    "$targetRefId IN (SELECT rit.reference_item_id FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id WHERE ",
                )
                appendPatternCondition("t.name", upperOp, value)
                sql.append(")")
            }
            operator == "!=" || operator == "<>" -> {
                sql.append(
                    "($targetRefId NOT IN (WITH RECURSIVE sub_theme(id) AS (" +
                        "SELECT id FROM theme WHERE name = ? " +
                        "UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                        "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id))",
                )
                binds.add(value)
            }
            else -> {
                sql.append(
                    "$targetRefId IN (WITH RECURSIVE sub_theme(id) AS (" +
                        "SELECT id FROM theme WHERE name = ? " +
                        "UNION ALL SELECT t.id FROM theme t JOIN sub_theme st ON t.parent_theme_id = st.id) " +
                        "SELECT rit.reference_item_id FROM reference_item_theme rit JOIN sub_theme st ON rit.theme_id = st.id)",
                )
                binds.add(value)
            }
        }
    }

    private fun isSetField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean == "set" || clean == "set_name" || clean == "setname" || clean == "collectible_set"
    }

    private fun isSetIdField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean == "set_id" || clean == "setid"
    }

    private fun buildSetCondition(
        operator: String,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> {
                sql.append("$targetRefId NOT IN (SELECT reference_item_id FROM collectible_set_item)")
            }
            upperOp == "IS NOT NULL" -> {
                sql.append("$targetRefId IN (SELECT reference_item_id FROM collectible_set_item)")
            }
            upperOp == "IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("0")
                } else {
                    sql.append(
                        "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(") OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name IN (")
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(")))")
                    binds.addAll(value.filterNotNull())
                    binds.addAll(value.filterNotNull())
                }
            }
            upperOp == "NOT IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("1=1")
                } else {
                    sql.append(
                        "($targetRefId NOT IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(") OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name IN (")
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append("))))")
                    binds.addAll(value.filterNotNull())
                    binds.addAll(value.filterNotNull())
                }
            }
            upperOp in PATTERN_OPERATORS -> {
                sql.append(
                    "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE ",
                )
                appendPatternCondition("cs.name", upperOp, value)
                sql.append(")")
            }
            operator == "!=" || operator == "<>" -> {
                sql.append(
                    "($targetRefId NOT IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ? OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name = ?)))",
                )
                binds.add(value)
                binds.add(value)
            }
            else -> {
                sql.append(
                    "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.name = ? OR cs.parent_set_id IN (SELECT id FROM collectible_set WHERE name = ?))",
                )
                binds.add(value)
                binds.add(value)
            }
        }
    }

    private fun buildSetIdCondition(
        operator: String,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> {
                sql.append("$targetRefId NOT IN (SELECT reference_item_id FROM collectible_set_item)")
            }
            upperOp == "IS NOT NULL" -> {
                sql.append("$targetRefId IN (SELECT reference_item_id FROM collectible_set_item)")
            }
            upperOp == "IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("0")
                } else {
                    sql.append(
                        "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.id IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(") OR cs.parent_set_id IN (")
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append("))")
                    binds.addAll(value.filterNotNull())
                    binds.addAll(value.filterNotNull())
                }
            }
            upperOp == "NOT IN" && value is List<*> -> {
                if (value.isEmpty()) {
                    sql.append("1=1")
                } else {
                    sql.append(
                        "($targetRefId NOT IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.id IN (",
                    )
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(") OR cs.parent_set_id IN (")
                    sql.append(value.joinToString(", ") { "?" })
                    sql.append(")))")
                    binds.addAll(value.filterNotNull())
                    binds.addAll(value.filterNotNull())
                }
            }
            operator == "!=" || operator == "<>" -> {
                sql.append(
                    "($targetRefId NOT IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.id = ? OR cs.parent_set_id = ?))",
                )
                binds.add(value)
                binds.add(value)
            }
            else -> {
                sql.append(
                    "$targetRefId IN (SELECT csi.reference_item_id FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE cs.id = ? OR cs.parent_set_id = ?)",
                )
                binds.add(value)
                binds.add(value)
            }
        }
    }

    private fun isSectionField(field: String): Boolean =
        field.equals("section", ignoreCase = true) ||
            field.equals("section.name", ignoreCase = true) ||
            field.equals("section_name", ignoreCase = true)

    private fun isSectionIdField(field: String): Boolean =
        field.equals("section_id", ignoreCase = true) ||
            field.equals("section.id", ignoreCase = true)

    private fun buildSectionCondition(
        operator: String,
        value: Any,
        isId: Boolean,
    ) {
        val targetSectionId =
            if (isInventoryQuery) {
                "(SELECT section_id FROM reference_item WHERE id = reference_item_id)"
            } else {
                "section_id"
            }
        val targetSectionName =
            if (isInventoryQuery) {
                "(SELECT sec.name FROM reference_item ri JOIN catalog_section sec ON ri.section_id = sec.id WHERE ri.id = reference_item_id)"
            } else {
                "section_name"
            }

        val upperOp = operator.uppercase()
        when {
            upperOp == "IS NULL" -> {
                sql.append("($targetSectionId IS NULL)")
            }
            upperOp == "IS NOT NULL" -> {
                sql.append("($targetSectionId IS NOT NULL)")
            }
            upperOp == "IN" && value is List<*> -> {
                val items = value.filterNotNull()
                if (items.isEmpty()) {
                    sql.append("0")
                } else {
                    sql.append("(")
                    items.forEachIndexed { idx, item ->
                        if (idx > 0) sql.append(" OR ")
                        buildSectionSingleCondition(targetSectionId, targetSectionName, isId, item)
                    }
                    sql.append(")")
                }
            }
            upperOp == "NOT IN" && value is List<*> -> {
                val items = value.filterNotNull()
                if (items.isEmpty()) {
                    sql.append("1=1")
                } else {
                    sql.append("NOT (")
                    items.forEachIndexed { idx, item ->
                        if (idx > 0) sql.append(" OR ")
                        buildSectionSingleCondition(targetSectionId, targetSectionName, isId, item)
                    }
                    sql.append(")")
                }
            }
            upperOp == "!=" || upperOp == "<>" -> {
                sql.append("NOT ")
                buildSectionSingleCondition(targetSectionId, targetSectionName, isId, value)
            }
            else -> {
                buildSectionSingleCondition(targetSectionId, targetSectionName, isId, value)
            }
        }
    }

    private fun buildSectionSingleCondition(
        targetSectionId: String,
        targetSectionName: String,
        isId: Boolean,
        value: Any,
    ) {
        val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
        val targetYear = "issue_year"
        val targetDateNum = "issue_date_num"
        val targetCountryId = if (isInventoryQuery) "(SELECT country_id FROM reference_item WHERE id = reference_item_id)" else "country_id"

        val explicitMatch =
            if (isId) {
                "($targetSectionId = ? OR $targetSectionId IN (SELECT id FROM catalog_section WHERE parent_section_id = ?))"
            } else {
                "($targetSectionName = ? OR $targetSectionId IN (SELECT id FROM catalog_section WHERE parent_section_id IN (SELECT id FROM catalog_section WHERE name = ?)))"
            }
        val dateMatchClause =
            if (isId) {
                "(cs.id = ? OR cs.parent_section_id = ?)"
            } else {
                "(cs.name = ? OR cs.parent_section_id IN (SELECT id FROM catalog_section WHERE name = ?))"
            }

        sql.append(
            "(($targetSectionId IS NOT NULL AND $explicitMatch) " +
                "OR ($targetSectionId IS NULL " +
                "AND EXISTS (SELECT 1 FROM catalog_section cs WHERE $dateMatchClause " +
                "AND (" +
                "  ($targetDateNum IS NOT NULL " +
                "   AND $targetDateNum >= COALESCE(cs.effective_start_date_num, cs.start_date_num, CASE WHEN cs.start_year >= 1000 AND cs.start_year <= 9999 THEN cs.start_year * 10000 + 101 ELSE NULL END) " +
                "   AND (COALESCE(cs.effective_end_date_num, cs.end_date_num, CASE WHEN cs.end_year >= 1000 AND cs.end_year <= 9999 THEN cs.end_year * 10000 + 1231 ELSE NULL END) IS NULL " +
                "        OR $targetDateNum <= COALESCE(cs.effective_end_date_num, cs.end_date_num, CASE WHEN cs.end_year >= 1000 AND cs.end_year <= 9999 THEN cs.end_year * 10000 + 1231 ELSE NULL END))) " +
                "  OR " +
                "  ($targetDateNum IS NULL AND COALESCE(cs.effective_start_date_num / 10000, cs.start_year) IS NOT NULL AND $targetYear >= COALESCE(cs.effective_start_date_num / 10000, cs.start_year) " +
                "   AND (COALESCE(cs.effective_end_date_num / 10000, cs.end_year) IS NULL OR $targetYear <= COALESCE(cs.effective_end_date_num / 10000, cs.end_year)))" +
                ") " +
                "AND (" +
                "  cs.applies_to_all_countries = 1 " +
                "  OR ($targetCountryId IS NOT NULL AND cs.country_id = $targetCountryId) " +
                "  OR ($targetCountryId IS NOT NULL AND cs.country_group_id IS NOT NULL AND EXISTS (" +
                "      SELECT 1 FROM country_group_member cgm WHERE cgm.group_id = cs.country_group_id AND cgm.country_id = $targetCountryId))" +
                "))))",
        )
        binds.add(value)
        binds.add(value)
        binds.add(value)
        binds.add(value)
    }

    private fun isCountryGroupField(field: String): Boolean =
        field.equals("country_group", ignoreCase = true) ||
            field.equals("countrygroup", ignoreCase = true) ||
            field.equals("country_group.name", ignoreCase = true) ||
            field.equals("country_group_name", ignoreCase = true)

    private fun isCountryGroupIdField(field: String): Boolean =
        field.equals("country_group_id", ignoreCase = true) ||
            field.equals("countrygroup_id", ignoreCase = true) ||
            field.equals("country_group.id", ignoreCase = true)

    private fun buildCountryGroupCondition(
        operator: String,
        value: Any,
        isId: Boolean,
    ) {
        val targetCountryId =
            if (isInventoryQuery) {
                "(SELECT country_id FROM reference_item WHERE id = reference_item_id)"
            } else {
                "country_id"
            }
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> {
                sql.append("($targetCountryId IS NULL OR $targetCountryId NOT IN (SELECT country_id FROM country_group_member))")
            }
            upperOp == "IS NOT NULL" -> {
                sql.append("$targetCountryId IN (SELECT country_id FROM country_group_member)")
            }
            (upperOp == "IN" || upperOp == "NOT IN") && value is List<*> -> {
                val items = value.filterNotNull()
                val isNotIn = upperOp == "NOT IN"
                if (items.isEmpty()) {
                    sql.append(if (isNotIn) "1=1" else "0")
                } else {
                    val placeholders = items.joinToString(", ") { "?" }
                    val subquery =
                        if (isId) {
                            "SELECT country_id FROM country_group_member WHERE group_id IN ($placeholders)"
                        } else {
                            "SELECT cgm.country_id FROM country_group_member cgm JOIN country_group cg ON cgm.group_id = cg.id WHERE cg.name IN ($placeholders) OR cg.display_name IN ($placeholders)"
                        }
                    if (isNotIn) {
                        sql.append("($targetCountryId NOT IN ($subquery) OR $targetCountryId IS NULL)")
                    } else {
                        sql.append("$targetCountryId IN ($subquery)")
                    }
                    binds.addAll(items)
                    if (!isId) {
                        binds.addAll(items)
                    }
                }
            }
            upperOp in PATTERN_OPERATORS -> {
                val isNegated = upperOp == "NOT LIKE" || upperOp == "NOT GLOB"
                val matchOp = if (upperOp == "GLOB" || upperOp == "NOT GLOB") "GLOB" else "LIKE"
                val bindVal =
                    when (upperOp) {
                        "STARTSWITH" -> "$value%"
                        "ENDSWITH" -> "%$value"
                        "INCLUDES" -> "%$value%"
                        "LIKE", "NOT LIKE" -> value.toString().replace("*", "%").replace("?", "_")
                        else -> value.toString()
                    }
                val subquery =
                    if (isId) {
                        "SELECT country_id FROM country_group_member WHERE group_id $matchOp ?"
                    } else {
                        "SELECT cgm.country_id FROM country_group_member cgm JOIN country_group cg ON cgm.group_id = cg.id WHERE (cg.name $matchOp ? OR (cg.display_name IS NOT NULL AND cg.display_name $matchOp ?))"
                    }
                if (isNegated) {
                    sql.append("($targetCountryId NOT IN ($subquery) OR $targetCountryId IS NULL)")
                } else {
                    sql.append("$targetCountryId IN ($subquery)")
                }
                binds.add(bindVal)
                if (!isId) {
                    binds.add(bindVal)
                }
            }
            else -> {
                val isNegated = operator == "!=" || operator == "<>"
                val subquery =
                    if (isId) {
                        "SELECT country_id FROM country_group_member WHERE group_id = ?"
                    } else {
                        "SELECT cgm.country_id FROM country_group_member cgm JOIN country_group cg ON cgm.group_id = cg.id WHERE cg.name = ? OR cg.display_name = ?"
                    }
                if (isNegated) {
                    sql.append("($targetCountryId NOT IN ($subquery) OR $targetCountryId IS NULL)")
                } else {
                    sql.append("$targetCountryId IN ($subquery)")
                }
                binds.add(value)
                if (!isId) {
                    binds.add(value)
                }
            }
        }
    }

    private fun isNotesField(field: String): Boolean {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        return clean in NOTES_FIELD_NAMES
    }

    private data class NotesTarget(
        val outerCol: String,
        val selectClause: String,
        val contentCol: String,
        val titleCol: String,
    )

    private fun resolveNotesTarget(field: String): NotesTarget {
        val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim().lowercase()
        val isInvNote = clean.startsWith("inventory") || (isInventoryQuery && !clean.startsWith("reference"))
        return if (isInventoryQuery) {
            if (isInvNote) {
                NotesTarget("id", "SELECT inventory_item_id FROM inventory_item_note", "content", "title")
            } else {
                NotesTarget("reference_item_id", "SELECT reference_item_id FROM reference_item_note", "content", "title")
            }
        } else {
            if (isInvNote) {
                NotesTarget(
                    "id",
                    "SELECT i.reference_item_id FROM inventory_item i JOIN inventory_item_note inote ON i.id = inote.inventory_item_id",
                    "inote.content",
                    "inote.title",
                )
            } else {
                NotesTarget("id", "SELECT reference_item_id FROM reference_item_note", "content", "title")
            }
        }
    }

    private fun appendNotesSubquery(
        target: NotesTarget,
        isNegative: Boolean,
        sqlOp: String,
        bindValue: Any?,
    ) {
        val inKeyword = if (isNegative) "NOT IN" else "IN"
        val prefix = if (isNegative) "(" else ""
        val suffix = if (isNegative) ")" else ""
        sql.append(
            "$prefix${target.outerCol} $inKeyword (${target.selectClause} WHERE (${target.contentCol} $sqlOp ? OR (${target.titleCol} IS NOT NULL AND ${target.titleCol} $sqlOp ?)))$suffix",
        )
        binds.add(bindValue ?: "")
        binds.add(bindValue ?: "")
    }

    private fun appendNotesListCondition(
        target: NotesTarget,
        isNegative: Boolean,
        list: List<*>,
    ) {
        if (list.isEmpty()) {
            sql.append(if (isNegative) "1=1" else "0")
            return
        }
        val inKeyword = if (isNegative) "NOT IN" else "IN"
        val prefix = if (isNegative) "(" else ""
        val suffix = if (isNegative) ")" else ""
        val placeholders = list.joinToString(", ") { "?" }
        sql.append(
            "$prefix${target.outerCol} $inKeyword (${target.selectClause} WHERE (${target.contentCol} IN ($placeholders) OR (${target.titleCol} IS NOT NULL AND ${target.titleCol} IN ($placeholders))))$suffix",
        )
        val nonNulls = list.filterNotNull()
        binds.addAll(nonNulls)
        binds.addAll(nonNulls)
    }

    private fun appendNotesPatternCondition(
        target: NotesTarget,
        upperOp: String,
        value: Any?,
    ) {
        when (upperOp) {
            "STARTSWITH" -> appendNotesSubquery(target, false, "LIKE", "$value%")
            "ENDSWITH" -> appendNotesSubquery(target, false, "LIKE", "%$value")
            "INCLUDES" -> appendNotesSubquery(target, false, "LIKE", "%$value%")
            "LIKE" -> {
                val likeVal = value.toString().replace("*", "%").replace("?", "_")
                appendNotesSubquery(target, false, "LIKE", likeVal)
            }
            "NOT LIKE" -> {
                val likeVal = value.toString().replace("*", "%").replace("?", "_")
                appendNotesSubquery(target, true, "LIKE", likeVal)
            }
            "GLOB" -> appendNotesSubquery(target, false, "GLOB", value.toString())
            "NOT GLOB" -> appendNotesSubquery(target, true, "GLOB", value.toString())
        }
    }

    private fun buildNotesCondition(
        field: String,
        operator: String,
        value: Any?,
    ) {
        val target = resolveNotesTarget(field)
        val upperOp = operator.uppercase()

        when {
            upperOp == "IS NULL" -> sql.append("${target.outerCol} NOT IN (${target.selectClause})")
            upperOp == "IS NOT NULL" -> sql.append("${target.outerCol} IN (${target.selectClause})")
            upperOp == "IN" && value is List<*> -> appendNotesListCondition(target, false, value)
            upperOp == "NOT IN" && value is List<*> -> appendNotesListCondition(target, true, value)
            upperOp in PATTERN_OPERATORS -> appendNotesPatternCondition(target, upperOp, value)
            operator == "!=" || operator == "<>" -> appendNotesSubquery(target, true, "=", value)
            operator == ":" -> appendNotesSubquery(target, false, "LIKE", "%$value%")
            else -> appendNotesSubquery(target, false, "=", value)
        }
    }

    private fun appendStandardCondition(
        column: String,
        operator: String,
        value: Any,
    ) {
        val sqlOperator = if (operator == ":") "=" else operator
        val isStatusCol = column.contains("status", ignoreCase = true)
        val colExpr = if (isStatusCol) "$column COLLATE NOCASE" else column
        val finalVal =
            if (isStatusCol && value is String) {
                val upper = value.trim().uppercase()
                if (upper == "DISPOSAL") "FOR_SALE" else upper
            } else {
                value
            }
        if (sqlOperator == "!=" || sqlOperator == "<>") {
            sql.append("(").append(colExpr).append(" ").append(sqlOperator).append(" ? OR ").append(column).append(" IS NULL)")
        } else {
            sql.append(colExpr).append(" ").append(sqlOperator).append(" ?")
        }
        binds.add(finalVal)
    }

    /**
     * Maps a logical field name from the AST to the actual SQL column or JSON extract path.
     *
     * @param field The logical field name provided by the user.
     * @return The corresponding SQL representation of the field, or null if unknown.
     */
    @Suppress("CyclomaticComplexMethod")
    fun mapFieldToColumn(field: String): String? {
        val cleanField = field.trim().removeSurrounding("`").removeSurrounding("\"").trim()
        if (cleanField.isBlank()) return null
        if (isNotesField(cleanField)) {
            val isInvNote = cleanField.startsWith("inventory") || (isInventoryQuery && !cleanField.startsWith("reference"))
            val noteTable = if (isInvNote) "inventory_item_note" else "reference_item_note"
            val fkCol = if (isInvNote) "inventory_item_id" else "reference_item_id"
            val targetRefId = if (isInventoryQuery && !isInvNote) "reference_item_id" else "id"
            return "(SELECT note_date FROM $noteTable WHERE $fkCol = $targetRefId ORDER BY note_date_num DESC LIMIT 1)"
        }
        if (isSetField(cleanField)) {
            val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
            return "(SELECT cs.name FROM collectible_set_item csi JOIN collectible_set cs ON csi.set_id = cs.id WHERE csi.reference_item_id = $targetRefId LIMIT 1)"
        }
        if (isSetIdField(cleanField)) {
            val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
            return "(SELECT set_id FROM collectible_set_item WHERE reference_item_id = $targetRefId LIMIT 1)"
        }
        if (isThemeField(cleanField)) {
            val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
            return "(SELECT t.name FROM reference_item_theme rit JOIN theme t ON rit.theme_id = t.id WHERE rit.reference_item_id = $targetRefId LIMIT 1)"
        }
        if (isThemeIdField(cleanField)) {
            val targetRefId = if (isInventoryQuery) "reference_item_id" else "id"
            return "(SELECT theme_id FROM reference_item_theme WHERE reference_item_id = $targetRefId LIMIT 1)"
        }
        if (isSectionField(cleanField)) {
            return if (isInventoryQuery) {
                "(SELECT sec.name FROM reference_item ri JOIN catalog_section sec ON ri.section_id = sec.id WHERE ri.id = reference_item_id)"
            } else {
                "section_name"
            }
        }
        if (isSectionIdField(cleanField)) {
            return if (isInventoryQuery) {
                "(SELECT section_id FROM reference_item WHERE id = reference_item_id)"
            } else {
                "section_id"
            }
        }
        if (cleanField.equals("country_id", ignoreCase = true) || cleanField.equals("country.id", ignoreCase = true)) {
            return if (isInventoryQuery) "(SELECT country_id FROM reference_item WHERE id = reference_item_id)" else "country_id"
        }
        if (cleanField.equals("tag", ignoreCase = true) || cleanField.equals("tags", ignoreCase = true)) {
            return "COALESCE(json_extract(details, '$.Tags'), json_extract(details, '$.Themes'))"
        }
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
        val registeredField = QueryColumnRegistry.resolveField(normalizedField)
        if (registeredField != null) {
            if (!isInventoryQuery && registeredField.scope == QueryFieldScope.INVENTORY) {
                return "(SELECT inv.${registeredField.sqlExpression} FROM inventory_item_view inv WHERE inv.reference_item_id = reference_item_view.id LIMIT 1)"
            }
            return registeredField.sqlExpression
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
                    if (column == "catalog_code") {
                        "CASE WHEN catalog_code IS NULL OR trim(catalog_code) = '' THEN 1 ELSE 0 END ASC, " +
                            "COALESCE(catalog_code_prefix, '') $dir, " +
                            "CASE WHEN catalog_code_number IS NULL THEN 1 ELSE 0 END ASC, " +
                            "catalog_code_number $dir, " +
                            "COALESCE(catalog_code_suffix, '') $dir, " +
                            "catalog_code $dir"
                    } else {
                        "$column $dir"
                    }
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
        val TEXT_SEARCH_COLUMNS =
            listOf(
                "title",
                "subject",
                "issue_year",
                "country_name",
                "catalog_code",
                "section_name",
                "section_display_name",
                "face_value",
                "face_value_inscription",
                "additional_text",
            )
        val PATTERN_OPERATORS = listOf("LIKE", "NOT LIKE", "STARTSWITH", "ENDSWITH", "INCLUDES", "GLOB", "NOT GLOB")
        const val DEFAULT_ORDER_BY = "ORDER BY issue_year ASC, title ASC"
        val NOTES_FIELD_NAMES =
            setOf(
                "notes",
                "note",
                "reference.notes",
                "reference.note",
                "reference_notes",
                "reference_note",
                "referencenotes",
                "referencenote",
                "inventory.notes",
                "inventory.note",
                "inventory_notes",
                "inventory_note",
                "inventorynotes",
                "inventorynote",
            )
    }
}
