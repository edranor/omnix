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
import org.edranor.omnix.feature.catalog.presentation.NavigationState

/**
 * Use case managing previous/next pagination and positional navigation among filtered reference items.
 *
 * @property repository Repository for searching reference items according to active query filters.
 */
class ItemDetailsNavigationUseCase(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Calculates the navigation list of item IDs matching the current filters and resolves the current index.
     *
     * @param query Search query expression.
     * @param sortQuery Sort order expression.
     * @param categoryId Category ID scope.
     * @param currentItemId Currently selected item ID.
     * @param knownItemIds Pre-resolved list of item IDs from active catalog or inventory memory.
     * @param knownTotal Total count of items matching the active filter if known.
     * @return [NavigationState] containing ordered IDs, index, and total count.
     */
    suspend fun computeNavigationState(
        query: String,
        sortQuery: String,
        categoryId: String?,
        currentItemId: String?,
        knownItemIds: List<String> = emptyList(),
        knownTotal: Int? = null,
    ): NavigationState {
        if (knownItemIds.isNotEmpty() && currentItemId != null) {
            val idx = knownItemIds.indexOf(currentItemId)
            if (idx != -1) {
                val total = knownTotal?.takeIf { it >= knownItemIds.size } ?: knownItemIds.size
                if (knownItemIds.size == total) {
                    return NavigationState(currentIndex = idx, total = total, itemIds = knownItemIds)
                }
                val fullIds =
                    repository.searchReferenceItemIds(
                        query = query,
                        categoryId = categoryId,
                        sortQuery = sortQuery,
                    ).firstOrNull() ?: emptyList()
                val fullIdx = fullIds.indexOf(currentItemId)
                if (fullIdx != -1) {
                    return NavigationState(currentIndex = fullIdx, total = fullIds.size, itemIds = fullIds)
                }
                return NavigationState(currentIndex = idx, total = total, itemIds = knownItemIds)
            }
        }

        var ids =
            repository.searchReferenceItemIds(
                query = query,
                categoryId = categoryId,
                sortQuery = sortQuery,
            ).firstOrNull() ?: emptyList()
        var idx = if (currentItemId != null) ids.indexOf(currentItemId) else -1

        if (idx == -1 && categoryId != null && currentItemId != null) {
            val fallbackIds =
                repository.searchReferenceItemIds(
                    query = query,
                    categoryId = null,
                    sortQuery = sortQuery,
                ).firstOrNull() ?: emptyList()
            val fallbackIdx = fallbackIds.indexOf(currentItemId)
            if (fallbackIdx != -1) {
                ids = fallbackIds
                idx = fallbackIdx
            }
        }

        if (idx == -1 && query.isNotBlank() && currentItemId != null) {
            val fallbackIds =
                repository.searchReferenceItemIds(
                    query = "",
                    categoryId = categoryId,
                    sortQuery = sortQuery,
                ).firstOrNull() ?: emptyList()
            val fallbackIdx = fallbackIds.indexOf(currentItemId)
            if (fallbackIdx != -1) {
                ids = fallbackIds
                idx = fallbackIdx
            } else {
                val fallbackAllIds =
                    repository.searchReferenceItemIds(
                        query = "",
                        categoryId = null,
                        sortQuery = sortQuery,
                    ).firstOrNull() ?: emptyList()
                val fallbackAllIdx = fallbackAllIds.indexOf(currentItemId)
                if (fallbackAllIdx != -1) {
                    ids = fallbackAllIds
                    idx = fallbackAllIdx
                }
            }
        }

        if (idx == -1 && currentItemId != null) {
            ids = listOf(currentItemId)
            idx = 0
        }

        return NavigationState(currentIndex = idx, total = ids.size, itemIds = ids)
    }

    /**
     * Recomputes the current index in [navigationState] for a newly selected item ID.
     *
     * @param navigationState Existing navigation state.
     * @param currentItemId New item ID.
     * @return Updated [NavigationState].
     */
    fun updateCurrentIndex(
        navigationState: NavigationState,
        currentItemId: String?,
    ): NavigationState {
        if (currentItemId == null || navigationState.itemIds.isEmpty()) return navigationState
        val idx = navigationState.itemIds.indexOf(currentItemId)
        return if (idx != -1) {
            navigationState.copy(currentIndex = idx)
        } else {
            navigationState
        }
    }

    /**
     * Determines the ID of the next item in the filtered sequence.
     *
     * @param navigationState Current navigation state.
     * @return Next item ID or null if at the end of the list.
     */
    fun getNextItemId(navigationState: NavigationState): String? {
        if (navigationState.currentIndex in 0 until navigationState.total - 1) {
            return navigationState.itemIds.getOrNull(navigationState.currentIndex + 1)
        }
        return null
    }

    /**
     * Determines the ID of the previous item in the filtered sequence.
     *
     * @param navigationState Current navigation state.
     * @return Previous item ID or null if at the start of the list.
     */
    fun getPreviousItemId(navigationState: NavigationState): String? {
        if (navigationState.currentIndex > 0) {
            return navigationState.itemIds.getOrNull(navigationState.currentIndex - 1)
        }
        return null
    }
}
