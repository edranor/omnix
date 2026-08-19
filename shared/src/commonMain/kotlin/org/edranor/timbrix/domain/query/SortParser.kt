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

package org.edranor.timbrix.domain.query

/**
 * Represents a single sorting expression.
 *
 * @property field The field to sort by.
 * @property isAscending True if sorting in ascending order, false for descending.
 */
data class SortExpr(
    val field: String,
    val isAscending: Boolean = true,
)

/**
 * State representing an active catalog search query and its sorting configuration.
 *
 * @property query The active search query text.
 * @property page The current page number.
 * @property categoryId The ID of the currently selected category, or null if unselected.
 * @property sortQuery The unparsed sort query string.
 */
data class SortQueryState(
    val query: String,
    val page: Int,
    val categoryId: String?,
    val sortQuery: String,
)

/**
 * Parses a comma-separated string of sort fields and directions.
 * Example: "Country ASC, Year DESC, FaceValue"
 *
 * @param input The raw sort query string to parse.
 */
class SortParser(private val input: String) {
    /**
     * Parses the input string into a list of [SortExpr].
     *
     * @return A list of parsed sort expressions, or an empty list if input is blank.
     */
    fun parse(): List<SortExpr> {
        if (input.isBlank()) return emptyList()
        val expressions = mutableListOf<SortExpr>()
        val parts = input.split(",")
        for (part in parts) {
            val tokens = part.trim().split(Regex("\\s+"))
            if (tokens.isEmpty() || tokens[0].isBlank()) continue

            var isAscending = true
            var fieldTokens = tokens

            if (tokens.size > 1) {
                val lastToken = tokens.last().uppercase()
                if (lastToken == "DESC" || lastToken == "ASC") {
                    isAscending = lastToken == "ASC"
                    fieldTokens = tokens.dropLast(1)
                }
            }

            val field = fieldTokens.joinToString(" ").replace("`", "")
            expressions.add(SortExpr(field, isAscending))
        }
        return expressions
    }
}
