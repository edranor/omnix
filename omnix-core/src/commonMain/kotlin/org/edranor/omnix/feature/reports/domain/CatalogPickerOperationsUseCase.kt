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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * Encapsulates catalog searching, autocomplete suggestions, and count calculations for picker dialogs.
 */
class CatalogPickerOperationsUseCase(
    private val categoriesRepository: CategoriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
) {
    private suspend fun getDefaultCategoryId(): String? {
        return categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
    }

    /**
     * Searches reference items for the given query within the default active category.
     *
     * @param query Search filter expression.
     * @param limit Maximum number of items to return.
     * @param offset Result pagination offset.
     * @param sortQuery Optional sort ordering clause.
     */
    suspend fun searchItems(
        query: String,
        limit: Long = 100L,
        offset: Long = 0L,
        sortQuery: String? = null,
    ): List<ReferenceItemModel> {
        val catId = getDefaultCategoryId() ?: return emptyList()
        return referenceItemsRepository.searchReferenceItemsPaged(
            query = query,
            limit = limit,
            offset = offset,
            categoryId = catId,
            sortQuery = sortQuery,
        ).firstOrNull() ?: emptyList()
    }

    /**
     * Retrieves autocomplete suggestions for a given field and query within the default active category.
     */
    suspend fun getFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val catId = getDefaultCategoryId() ?: return emptyList()
        return referenceItemsRepository.getFieldSuggestions(field, query, catId)
    }

    /**
     * Retrieves the count of matching reference items for the given query within the default active category.
     */
    suspend fun getMatchCount(query: String): Long {
        val catId = getDefaultCategoryId() ?: return 0L
        return referenceItemsRepository.searchReferenceItemsCount(query, catId).firstOrNull() ?: 0L
    }
}
