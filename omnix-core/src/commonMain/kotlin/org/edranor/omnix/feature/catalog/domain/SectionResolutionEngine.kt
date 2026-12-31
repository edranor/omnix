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

import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel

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
     * @param countryGroups Available country groups for resolving group-scoped sections.
     * @return The matched [CatalogSectionModel], or null if unassigned.
     */
    fun resolveSectionForSet(
        set: CollectibleSetModel,
        sections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): CatalogSectionModel? {
        if (set.sectionId != null) {
            return sections.firstOrNull { it.id == set.sectionId }
        }
        val setYear = set.startYear ?: return null
        val sortedCandidates =
            sections.sortedWith(
                compareBy<CatalogSectionModel> { it.scopePrecedenceForCountry(set.countryId, countryGroups) }
                    .thenBy { if (it.parentSectionId.isNullOrBlank()) 1 else 0 },
            )
        return sortedCandidates.firstOrNull { section ->
            matchesCategory(section, set.categoryId) &&
                matchesCountry(section, set.countryId, countryGroups) &&
                isTemporalSection(section) &&
                matchesDateRange(section, null, setYear)
        }
    }

    /**
     * Resolves the catalog section for a given reference item from the available sections.
     *
     * @param item The reference item to resolve a section for.
     * @param sections Candidate sections.
     * @param countryGroups Available country groups for resolving group-scoped sections.
     * @return The matched [CatalogSectionModel], or null if unassigned.
     */
    fun resolveSectionForItem(
        item: ReferenceItemModel,
        sections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): CatalogSectionModel? {
        if (item.sectionId != null) {
            return sections.firstOrNull { it.id == item.sectionId }
        }
        val itemYear = item.issueDateNum?.let { it / 10000 } ?: item.issueYear ?: return null
        val itemCountryId = item.countryId?.value
        val sortedCandidates =
            sections.sortedWith(
                compareBy<CatalogSectionModel> { it.scopePrecedenceForCountry(itemCountryId, countryGroups) }
                    .thenBy { if (it.parentSectionId.isNullOrBlank()) 1 else 0 },
            )
        return sortedCandidates.firstOrNull { section ->
            matchesCategory(section, item.categoryId?.value) &&
                matchesCountry(section, itemCountryId, countryGroups) &&
                isTemporalSection(section) &&
                matchesDateRange(section, item.issueDateNum, itemYear)
        }
    }

    private fun matchesCategory(
        section: CatalogSectionModel,
        categoryId: String?,
    ): Boolean {
        if (categoryId.isNullOrBlank() || section.categoryId.isBlank()) return true
        return categoryId == section.categoryId
    }

    private fun matchesCountry(
        section: CatalogSectionModel,
        countryId: String?,
        countryGroups: List<CountryGroupModel>,
    ): Boolean {
        if (section.isUnassigned) return false
        if (countryId == null || section.appliesToAllCountries) return true
        return section.appliesToCountry(countryId, countryGroups)
    }

    private fun isTemporalSection(section: CatalogSectionModel): Boolean {
        return section.sectionType.isBlank() || section.sectionType == CatalogSectionModel.TYPE_TEMPORAL
    }

    private fun matchesDateRange(
        section: CatalogSectionModel,
        itemDateNum: Long?,
        itemYear: Long,
    ): Boolean {
        if (itemDateNum != null) {
            val startNum =
                section.effectiveStartDateNum ?: section.startDateNum
                    ?: section.startYear?.let { if (it in 1000..9999) it * 10000 + 101 else null }
            val endNum =
                section.effectiveEndDateNum ?: section.endDateNum
                    ?: section.endYear?.let { if (it in 1000..9999) it * 10000 + 1231 else null }
            return (startNum != null || endNum != null) &&
                (startNum == null || itemDateNum >= startNum) &&
                (endNum == null || itemDateNum <= endNum)
        }
        val start =
            section.effectiveStartDateNum?.let { it / 10000 }
                ?: section.startDateNum?.let { it / 10000 }
                ?: section.startYear
        val end =
            section.effectiveEndDateNum?.let { it / 10000 }
                ?: section.endDateNum?.let { it / 10000 }
                ?: section.endYear
        return (start != null || end != null) &&
            (start == null || itemYear >= start) &&
            (end == null || itemYear <= end)
    }

    /**
     * Groups a collection of collectible sets by their resolved section.
     *
     * @param sets The collectible sets to group.
     * @param sections The available sections.
     * @param countryGroups Available country groups for resolving group-scoped sections.
     * @return A map from [CatalogSectionModel] (or null for ungrouped sets) to list of sets.
     */
    fun groupSetsBySection(
        sets: List<CollectibleSetModel>,
        sections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): Map<CatalogSectionModel?, List<CollectibleSetModel>> {
        return sets.groupBy { set -> resolveSectionForSet(set, sections, countryGroups) }
    }
}
