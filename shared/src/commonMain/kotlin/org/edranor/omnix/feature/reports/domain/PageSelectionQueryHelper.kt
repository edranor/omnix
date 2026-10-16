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

import org.edranor.omnix.ui.components.combineQueryWithCascadingFilters

/**
 * Helper utility to construct effective search queries combining page set scopes,
 * source sets, saved filters, and ad-hoc search query refinements.
 */
object PageSelectionQueryHelper {
    /**
     * Builds a composite search query string.
     *
     * @param countryId Optional parent page set country ID.
     * @param countryName Optional parent page set country name.
     * @param sectionId Optional parent page set catalog section ID.
     * @param sectionName Optional parent page set catalog section name.
     * @param setId Optional page source set ID.
     * @param setName Optional page source set name.
     * @param filterId Optional saved dataset / filter ID.
     * @param searchQuery Optional ad-hoc search query string.
     * @param savedDatasets Available saved datasets to resolve query from [filterId].
     * @return Composite query string ready for catalog search evaluation.
     */
    fun buildEffectiveQuery(
        countryId: String? = null,
        countryName: String? = null,
        sectionId: String? = null,
        sectionName: String? = null,
        setId: String? = null,
        setName: String? = null,
        filterId: String? = null,
        searchQuery: String? = null,
        savedDatasets: List<SavedDatasetModel> = emptyList(),
    ): String {
        val baseFilterQuery =
            if (!filterId.isNullOrBlank()) {
                savedDatasets.firstOrNull { it.id == filterId }?.queryString?.trim() ?: ""
            } else {
                ""
            }

        val userSearch = searchQuery?.trim() ?: ""

        val combinedText =
            when {
                baseFilterQuery.isNotBlank() && userSearch.isNotBlank() -> "($baseFilterQuery) AND ($userSearch)"
                baseFilterQuery.isNotBlank() -> baseFilterQuery
                else -> userSearch
            }

        val setToken =
            when {
                !setId.isNullOrBlank() -> "set_id:\"$setId\""
                !setName.isNullOrBlank() -> "set:\"$setName\""
                else -> null
            }

        // When a set is explicitly chosen, it inherently scopes items. Country and section tokens
        // are only cascaded when no set is explicitly selected, preventing false exclusion of
        // imported set items whose reference item records have null catalog section foreign keys.
        val countryToken =
            if (setId.isNullOrBlank()) {
                when {
                    !countryId.isNullOrBlank() -> "country_id:\"$countryId\""
                    !countryName.isNullOrBlank() -> "country:\"$countryName\""
                    else -> null
                }
            } else {
                null
            }

        val sectionToken =
            if (setId.isNullOrBlank()) {
                when {
                    !sectionId.isNullOrBlank() -> "section_id:\"$sectionId\""
                    !sectionName.isNullOrBlank() -> "section:\"$sectionName\""
                    else -> null
                }
            } else {
                null
            }

        return combineQueryWithCascadingFilters(
            filterQuery = combinedText,
            countryToken = countryToken,
            sectionToken = sectionToken,
            setToken = setToken,
        )
    }

    /**
     * Overload supporting catalog feature SavedDatasetModel.
     */
    @kotlin.jvm.JvmName("buildEffectiveQueryCatalogDatasets")
    fun buildEffectiveQuery(
        countryId: String? = null,
        countryName: String? = null,
        sectionId: String? = null,
        sectionName: String? = null,
        setId: String? = null,
        setName: String? = null,
        filterId: String? = null,
        searchQuery: String? = null,
        savedDatasets: List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>,
    ): String =
        buildEffectiveQuery(
            countryId = countryId,
            countryName = countryName,
            sectionId = sectionId,
            sectionName = sectionName,
            setId = setId,
            setName = setName,
            filterId = filterId,
            searchQuery = searchQuery,
            savedDatasets =
                savedDatasets.map {
                    SavedDatasetModel(
                        id = it.id,
                        categoryId = it.categoryId,
                        name = it.name,
                        queryString = it.queryString,
                        sortQuery = it.sortQuery,
                        target = it.target,
                        createdAt = it.createdAt,
                    )
                },
        )

    /**
     * Standard philatelic sort presets for ordering items on album pages.
     */
    val DEFAULT_PAGE_SORT_PRESETS =
        listOf(
            "Default / Set Order" to "",
            "Face Value (Low to High)" to "face_value ASC",
            "Face Value (High to Low)" to "face_value DESC",
            "Issue Date (Oldest to Newest)" to "issue_date ASC, issue_year ASC",
            "Issue Date (Newest to Oldest)" to "issue_date DESC, issue_year DESC",
            "Catalog Number (A to Z)" to "catalogue_number ASC",
            "Title (A to Z)" to "title ASC",
        )

    /**
     * Resolves a user-friendly display label for a given sort query string.
     */
    fun getSortPresetLabel(sortQuery: String?): String {
        if (sortQuery.isNullOrBlank()) return "Default / Set Order"
        val trimmed = sortQuery.trim()
        val found = DEFAULT_PAGE_SORT_PRESETS.firstOrNull { it.second.equals(trimmed, ignoreCase = true) }
        return found?.first ?: "Custom ($trimmed)"
    }
}
