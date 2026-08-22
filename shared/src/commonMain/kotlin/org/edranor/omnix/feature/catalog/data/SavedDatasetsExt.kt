package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.toDomainModel

fun ReferenceItemsRepository.getSavedDatasets(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>> {
        val query =
            if (targets == null) {
                queries.getSavedDatasetsByCategory(categoryId)
            } else {
                queries.getSavedDatasetsByCategoryAndTarget(categoryId, targets)
            }
        return query
            .asFlow()
            .mapToList(dbDispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

suspend fun ReferenceItemsRepository.saveDataset(
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
    ) = withContext(dbDispatcher) {
        val id = kotlin.random.Random.nextLong().toString()
        val target = determineDatasetTarget(queryString, sortQuery)
        queries.insertSavedDataset(
            id = id,
            category_id = categoryId,
            name = name,
            query_string = queryString,
            sort_query = sortQuery,
            target = target,
        )
    }

suspend fun ReferenceItemsRepository.deleteDataset(id: String) =
        withContext(dbDispatcher) {
            queries.deleteSavedDataset(id)
        }

suspend fun ReferenceItemsRepository.updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    ) = withContext(dbDispatcher) {
        val target = determineDatasetTarget(newQueryString, newSortQuery)
        queries.updateSavedDataset(query_string = newQueryString, sort_query = newSortQuery, target = target, id = id)
    }

suspend fun ReferenceItemsRepository.renameDataset(
        id: String,
        newName: String,
    ) = withContext(dbDispatcher) {
        queries.renameSavedDataset(name = newName, id = id)
    }


internal fun ReferenceItemsRepository.determineDatasetTarget(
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

