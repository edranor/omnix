package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel

/**
 * Maps a [Saved_filter] database entity to its corresponding [SavedDatasetModel] domain representation.
 */
fun org.edranor.omnix.database.Saved_filter.toDomainModel() =
    SavedDatasetModel(
        id = this.id,
        categoryId = this.category_id,
        name = this.name,
        queryString = this.query_string,
        sortQuery = this.sort_query,
        target = this.target,
        createdAt = this.created_at,
    )

/** Determines whether a saved dataset query targets `inventory` or `catalog`. */
internal fun determineDatasetTarget(
    queryString: String,
    sortQuery: String?,
): String {
    val inventoryFields = setOf("status", "purchase_price", "acquisition_date", "quantity", "location_name", "condition_code")

    fun checkExpr(expr: org.edranor.omnix.domain.query.QueryExpr): Boolean {
        return when (expr) {
            is org.edranor.omnix.domain.query.QueryExpr.And -> checkExpr(expr.left) || checkExpr(expr.right)
            is org.edranor.omnix.domain.query.QueryExpr.Or -> checkExpr(expr.left) || checkExpr(expr.right)
            is org.edranor.omnix.domain.query.QueryExpr.Condition -> inventoryFields.contains(expr.field)
            is org.edranor.omnix.domain.query.QueryExpr.TextSearch -> false
        }
    }

    try {
        if (queryString.isNotBlank()) {
            val ast = org.edranor.omnix.domain.query.QueryParser(queryString).parse()
            if (ast != null && checkExpr(ast)) return "INVENTORY"
        }
        if (!sortQuery.isNullOrBlank()) {
            val sortAst = org.edranor.omnix.domain.query.SortParser(sortQuery).parse()
            if (sortAst.any { inventoryFields.contains(it.field) }) return "INVENTORY"
        }
    } catch (e: Exception) {
        // Ignore parsing errors and assume CATALOG if malformed
    }
    return "CATALOG"
}
