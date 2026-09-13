package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case coordinating catalog search and pagination queries.
 *
 * @property repository Repository for searching reference items.
 */
class SearchUseCases(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Searches reference items up to a fixed limit of 50 records.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID scope.
     * @return List of matching [ReferenceItemModel] instances.
     */
    suspend fun searchReferenceItems(
        query: String,
        categoryId: String?,
    ): List<ReferenceItemModel> {
        if (query.isBlank()) return emptyList()
        return try {
            repository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
        } catch (e: Exception) {
            repository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
        }
    }

    /**
     * Counts items matching the search query or total items in category if query is blank.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID scope.
     * @return Total count of matching items.
     */
    suspend fun getMatchCount(
        query: String,
        categoryId: String?,
    ): Long {
        if (query.isBlank()) {
            return repository.getReferenceItemsCount(categoryId).firstOrNull() ?: 0L
        }
        return try {
            repository.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
        } catch (e: Exception) {
            repository.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
        }
    }

    /**
     * Performs paged search for reference items with sorting.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID scope.
     * @param sortQueryStr Sort order expression.
     * @param pageSize Maximum number of records per page.
     * @param offset Starting index offset.
     * @return List of matching [ReferenceItemModel] instances.
     */
    suspend fun searchPaged(
        query: String,
        categoryId: String?,
        sortQueryStr: String,
        pageSize: Long,
        offset: Long,
    ): List<ReferenceItemModel> {
        return repository.searchReferenceItemsPaged(query, pageSize, offset, categoryId).firstOrNull() ?: emptyList()
    }
}
