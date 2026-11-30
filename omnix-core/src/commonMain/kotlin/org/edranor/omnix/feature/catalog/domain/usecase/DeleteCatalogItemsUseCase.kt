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

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case for deleting individual or batch matching catalog reference items.
 *
 * @property repository Repository for managing reference items.
 */
class DeleteCatalogItemsUseCase(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Deletes a single reference item by ID.
     *
     * @param id The reference item ID to delete.
     */
    suspend fun deleteReferenceItem(id: String) {
        repository.deleteReferenceItem(id)
    }

    /**
     * Deletes all reference items in a category that match the given search query.
     *
     * @param categoryId Category ID scope.
     * @param query Search query matching items to be deleted.
     * @return Count of items deleted.
     */
    suspend fun deleteAllMatching(
        categoryId: String,
        query: String,
    ): Int {
        val allItems = repository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, categoryId).firstOrNull() ?: emptyList()
        if (allItems.isNotEmpty()) {
            repository.deleteReferenceItems(allItems.map { it.id })
        }
        return allItems.size
    }
}
