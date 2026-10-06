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

package org.edranor.omnix.feature.catalog.domain

/**
 * Engine responsible for resolving a catalog section for a collectible set.
 *
 * Resolution follows these precedence rules:
 * 1. If [CollectibleSetModel.sectionId] is set, match the section by ID.
 * 2. If [CollectibleSetModel.startYear] is present, match the first section whose date range
 *    encompasses that year (`section.startYear != null && setYear >= section.startYear && (section.endYear == null || setYear <= section.endYear)`).
 * 3. Otherwise, return null (unassigned / generic set).
 */
class SectionResolutionEngine {
    /**
     * Resolves the section for a given collectible set from the available sections.
     *
     * @param set The collectible set to resolve a section for.
     * @param sections The candidate sections (typically ordered by sort_order, start_year, name).
     * @return The matched [CatalogSectionModel], or null if unassigned.
     */
    fun resolveSectionForSet(
        set: CollectibleSetModel,
        sections: List<CatalogSectionModel>,
    ): CatalogSectionModel? {
        if (set.sectionId != null) {
            return sections.firstOrNull { it.id == set.sectionId }
        }
        val setYear = set.startYear ?: return null
        val sortedCandidates =
            sections.sortedWith(
                compareBy<CatalogSectionModel> { if (it.parentSectionId.isNullOrBlank()) 1 else 0 },
            )
        return sortedCandidates.firstOrNull { section ->
            val matchesCategory =
                set.categoryId.isBlank() || section.categoryId.isBlank() || set.categoryId == section.categoryId

            val hasCountryRestriction =
                !section.appliesToAllCountries &&
                    (!section.countryId.isNullOrBlank() || section.countryIds.isNotEmpty())

            val matchesCountry =
                set.countryId == null ||
                    !hasCountryRestriction ||
                    (section.countryId != null && set.countryId == section.countryId) ||
                    section.countryIds.contains(set.countryId)

            val isTemporal =
                section.sectionType.isBlank() || section.sectionType == CatalogSectionModel.TYPE_TEMPORAL
            val start = section.effectiveStartDateNum?.let { it / 10000 } ?: section.startYear
            val end = section.effectiveEndDateNum?.let { it / 10000 } ?: section.endYear
            matchesCategory && matchesCountry && isTemporal &&
                start != null && setYear >= start && (end == null || setYear <= end)
        }
    }

    /**
     * Groups a collection of collectible sets by their resolved section.
     *
     * @param sets The collectible sets to group.
     * @param sections The available sections.
     * @return A map from [CatalogSectionModel] (or null for ungrouped sets) to list of sets.
     */
    fun groupSetsBySection(
        sets: List<CollectibleSetModel>,
        sections: List<CatalogSectionModel>,
    ): Map<CatalogSectionModel?, List<CollectibleSetModel>> {
        return sets.groupBy { set -> resolveSectionForSet(set, sections) }
    }
}
