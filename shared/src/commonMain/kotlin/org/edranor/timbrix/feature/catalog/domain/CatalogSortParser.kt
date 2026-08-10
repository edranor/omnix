package org.edranor.timbrix.feature.catalog.domain

data class SortExpr(
    val field: String,
    val isAscending: Boolean = true,
)

data class SortQueryState(
    val query: String,
    val page: Int,
    val categoryId: String?,
    val sortQuery: String,
)

/**
 * Parses a comma-separated string of sort fields and directions.
 * Example: "Country ASC, Year DESC, FaceValue"
 */
class CatalogSortParser(private val input: String) {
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
