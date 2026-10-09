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

package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.domain.query.SortExpr
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.ui.components.removeCascadingFilters

/**
 * State representing search, sort, and category filter configurations.
 *
 * @property searchQuery The current raw search query text.
 * @property sortQuery The current raw sort expression text.
 * @property activeCategoryId Currently selected category filter, or null for all.
 * @property currentPage Currently active zero-based page index.
 * @property searchChips Parsed search filter chips for visual UI display.
 * @property sortChips Parsed sort expression chips for visual UI display.
 */
data class QueryFilterState(
    val searchQuery: String = "",
    val sortQuery: String = "",
    val activeCategoryId: String? = null,
    val currentPage: Int = 0,
    val searchChips: List<Any> = emptyList(),
    val sortChips: List<SortExpr> = emptyList(),
)

/**
 * Coordinates parsing, updating, persisting, and restoring search and sort queries
 * across catalog and inventory browsing screens.
 *
 * @param settingsRepository Optional repository for persisting last used queries.
 */
class QueryFilterCoordinator(
    private val settingsRepository: SettingsRepository? = null,
) {
    /**
     * Updates the search query, parsing its visual chips and resetting pagination.
     *
     * @param currentState Current query filter state.
     * @param query New search query string.
     * @param persist Whether to persist this query to settings repository.
     * @return Updated [QueryFilterState].
     */
    fun onSearchQueryUpdated(
        currentState: QueryFilterState,
        query: String,
        persist: Boolean = true,
    ): QueryFilterState {
        val nonCascadingQuery = removeCascadingFilters(query)
        val searchChips = QueryChipHelper.parseSearchChips(nonCascadingQuery)
        if (persist) {
            settingsRepository?.updateLastSearchQuery(query)
        }
        return currentState.copy(
            searchQuery = query,
            searchChips = searchChips,
            currentPage = 0,
        )
    }

    /**
     * Updates the sort query, parsing its visual chips and resetting pagination.
     *
     * @param currentState Current query filter state.
     * @param query New sort expression query string.
     * @param persist Whether to persist this query to settings repository.
     * @return Updated [QueryFilterState].
     */
    fun onSortQueryUpdated(
        currentState: QueryFilterState,
        query: String,
        persist: Boolean = true,
    ): QueryFilterState {
        val sortChips = QueryChipHelper.parseSortChips(query)
        if (persist) {
            settingsRepository?.updateLastSortQuery(query)
        }
        return currentState.copy(
            sortQuery = query,
            sortChips = sortChips,
            currentPage = 0,
        )
    }

    /**
     * Updates the active category ID and resets pagination.
     *
     * @param currentState Current query filter state.
     * @param categoryId New category identifier or null.
     * @param persist Whether to persist this category ID to settings repository.
     * @return Updated [QueryFilterState].
     */
    fun onActiveCategoryUpdated(
        currentState: QueryFilterState,
        categoryId: String?,
        persist: Boolean = true,
    ): QueryFilterState {
        if (persist) {
            settingsRepository?.updateLastActiveCategoryId(categoryId ?: "")
        }
        return currentState.copy(
            activeCategoryId = categoryId,
            currentPage = 0,
        )
    }

    /**
     * Updates the current page index.
     *
     * @param currentState Current query filter state.
     * @param page New zero-based page index.
     * @return Updated [QueryFilterState].
     */
    fun onPageUpdated(
        currentState: QueryFilterState,
        page: Int,
    ): QueryFilterState {
        return currentState.copy(currentPage = page.coerceAtLeast(0))
    }

    /**
     * Resets all search, sort, and category filters to default empty state.
     *
     * @param currentState Current query filter state.
     * @param persist Whether to persist the cleared state to settings repository.
     * @return Updated [QueryFilterState].
     */
    fun resetFilters(
        currentState: QueryFilterState,
        persist: Boolean = true,
    ): QueryFilterState {
        if (persist) {
            settingsRepository?.updateLastSearchQuery("")
            settingsRepository?.updateLastSortQuery("")
            settingsRepository?.updateLastActiveCategoryId("")
        }
        return currentState.copy(
            searchQuery = "",
            sortQuery = "",
            activeCategoryId = null,
            currentPage = 0,
            searchChips = emptyList(),
            sortChips = emptyList(),
        )
    }

    /**
     * Restores previously saved filter parameters from [SettingsRepository].
     *
     * @return A new [QueryFilterState] initialized from persisted settings.
     */
    fun restoreFilters(): QueryFilterState {
        val cat = settingsRepository?.lastActiveCategoryId?.value?.takeIf { it.isNotBlank() }
        val search = settingsRepository?.lastSearchQuery?.value?.takeIf { it.isNotBlank() } ?: ""
        val sort = settingsRepository?.lastSortQuery?.value?.takeIf { it.isNotBlank() } ?: ""
        val nonCascadingSearch = removeCascadingFilters(search)
        return QueryFilterState(
            searchQuery = search,
            sortQuery = sort,
            activeCategoryId = cat,
            currentPage = 0,
            searchChips = if (nonCascadingSearch.isNotBlank()) QueryChipHelper.parseSearchChips(nonCascadingSearch) else emptyList(),
            sortChips = if (sort.isNotBlank()) QueryChipHelper.parseSortChips(sort) else emptyList(),
        )
    }
}

/** Returns true if the query field specifies a country or country group attribute. */
internal fun isCountryScopeField(field: String): Boolean {
    val clean = field.trim().lowercase().replace(" ", "_")
    return clean == "country" || clean == "country_name" || clean == "country.name" ||
        clean == "country_id" || clean == "country.id" ||
        clean == "country_display_name" || clean == "country.display_name" ||
        clean == "country_short_name" || clean == "country.short_name" ||
        clean == "country_code" || clean == "country.code" ||
        clean == "country_group" || clean == "countrygroup" ||
        clean == "country_group_name" || clean == "country_group.name" ||
        clean == "country_group_id" || clean == "countrygroup_id" || clean == "country_group.id"
}

/** Returns true if the query field specifies a catalog section attribute. */
internal fun isSectionScopeField(field: String): Boolean {
    val clean = field.trim().lowercase().replace(" ", "_")
    return clean == "section" || clean == "section_name" || clean == "section.name" ||
        clean == "section_id" || clean == "section.id" ||
        clean == "section_display_name" || clean == "section.display_name" ||
        clean == "catalog_section"
}

/** Returns true if the query field specifies a collectible set attribute. */
internal fun isSetScopeField(field: String): Boolean {
    val clean = field.trim().lowercase().replace(" ", "_")
    return clean == "set" || clean == "set_name" || clean == "set.name" ||
        clean == "set_id" || clean == "set.id" ||
        clean == "collectible_set"
}
