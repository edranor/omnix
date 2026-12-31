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

@file:Suppress("CyclomaticComplexMethod")

package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Resolver for filtering and ranking candidate [CollectibleSetModel]s matching a page set's scope
 * (country scope, catalog section scope, and theme scope).
 */
object PageCandidateSetsResolver {
    /**
     * Resolves the list of candidate sets for a page given the parent page set scope parameters.
     *
     * Supports:
     * - Direct section ID match and child sub-section hierarchy ([CatalogSectionModel.parentSectionId]).
     * - Dynamic temporal resolution via [SectionResolutionEngine] and year range overlaps.
     * - Textual name matching (e.g. set "King George VI - Definitives" matching section "King George VI").
     * - Country ID, full name, short display name, and country code matching.
     *
     * @param collectibleSets All available collectible sets.
     * @param countryId Scoped country ID from the page set.
     * @param sectionId Scoped section ID from the page set.
     * @param catalogSections Available catalog sections for resolution.
     * @param countries Available country models for name and code resolution.
     * @param countryGroups Available country groups for resolving group-scoped sections.
     * @param sectionResolutionEngine Engine for dynamic section resolution.
     * @return Filtered candidate sets ordered by name, or all sets if no scoped criteria matched.
     */
    fun resolveCandidateSets(
        collectibleSets: List<CollectibleSetModel>,
        countryId: String?,
        sectionId: String?,
        catalogSections: List<CatalogSectionModel> = emptyList(),
        countries: List<CountryModel> = emptyList(),
        countryGroups: List<CountryGroupModel> = emptyList(),
        sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    ): List<CollectibleSetModel> {
        val targetCountryId = countryId?.takeIf { it.isNotBlank() }
        val targetSectionId = sectionId?.takeIf { it.isNotBlank() }

        if (targetCountryId == null && targetSectionId == null) {
            return collectibleSets.sortedBy { it.name.lowercase() }
        }

        val targetCountry = countries.find { it.id == targetCountryId }
        val targetSection = catalogSections.find { it.id == targetSectionId }

        val childSectionIds =
            if (targetSectionId != null) {
                catalogSections.filter { it.parentSectionId == targetSectionId }.map { it.id }.toSet()
            } else {
                emptySet()
            }
        val targetSectionIds = if (targetSectionId != null) setOf(targetSectionId) + childSectionIds else emptySet()

        val filtered =
            collectibleSets.filter { itemSet ->
                val matchesCountry =
                    targetCountryId == null ||
                        matchesCountryScope(
                            itemSet = itemSet,
                            targetCountryId = targetCountryId,
                            targetCountry = targetCountry,
                            catalogSections = catalogSections,
                            countryGroups = countryGroups,
                            sectionResolutionEngine = sectionResolutionEngine,
                        )
                val matchesSection =
                    targetSectionId == null ||
                        matchesSectionScope(
                            itemSet = itemSet,
                            targetSectionId = targetSectionId,
                            targetSection = targetSection,
                            targetSectionIds = targetSectionIds,
                            childSectionIds = childSectionIds,
                            catalogSections = catalogSections,
                            countryGroups = countryGroups,
                            sectionResolutionEngine = sectionResolutionEngine,
                        )
                matchesCountry && matchesSection
            }

        return if (filtered.isNotEmpty()) {
            filtered.sortedBy { it.name.lowercase() }
        } else {
            collectibleSets.sortedBy { it.name.lowercase() }
        }
    }

    private fun matchesCountryScope(
        itemSet: CollectibleSetModel,
        targetCountryId: String,
        targetCountry: CountryModel?,
        catalogSections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel>,
        sectionResolutionEngine: SectionResolutionEngine,
    ): Boolean {
        val matchesDirectId = itemSet.countryId == targetCountryId
        val matchesCountryName =
            targetCountry != null && (
                itemSet.countryName.equals(targetCountry.name, ignoreCase = true) ||
                    itemSet.countryName.equals(targetCountry.displayName, ignoreCase = true) ||
                    itemSet.countryDisplayName.equals(targetCountry.displayName, ignoreCase = true) ||
                    itemSet.countryDisplayName.equals(targetCountry.name, ignoreCase = true) ||
                    (targetCountry.code != null && itemSet.countryCode.equals(targetCountry.code, ignoreCase = true)) ||
                    (
                        targetCountry.effectiveDisplayName.isNotBlank() &&
                            itemSet.countryName?.contains(targetCountry.effectiveDisplayName, ignoreCase = true) == true
                    ) ||
                    (
                        itemSet.countryName != null &&
                            targetCountry.name.contains(itemSet.countryName, ignoreCase = true)
                    )
            )
        val matchesCountryViaSection =
            itemSet.countryId == null && itemSet.sectionId != null &&
                catalogSections.any {
                    it.id == itemSet.sectionId &&
                        !it.appliesToAllCountries &&
                        it.appliesToCountry(targetCountryId, countryGroups)
                }

        val matchesCountryViaResolvedSection =
            if (itemSet.countryId == null) {
                val resolvedSec = sectionResolutionEngine.resolveSectionForSet(itemSet, catalogSections, countryGroups)
                resolvedSec != null &&
                    !resolvedSec.appliesToAllCountries &&
                    resolvedSec.appliesToCountry(targetCountryId, countryGroups)
            } else {
                false
            }

        return matchesDirectId || matchesCountryName || matchesCountryViaSection || matchesCountryViaResolvedSection
    }

    @Suppress("LongParameterList")
    private fun matchesSectionScope(
        itemSet: CollectibleSetModel,
        targetSectionId: String,
        targetSection: CatalogSectionModel?,
        targetSectionIds: Set<String>,
        childSectionIds: Set<String>,
        catalogSections: List<CatalogSectionModel>,
        countryGroups: List<CountryGroupModel>,
        sectionResolutionEngine: SectionResolutionEngine,
    ): Boolean {
        val matchesDirectSectionId = itemSet.sectionId != null && targetSectionIds.contains(itemSet.sectionId)
        val resolvedSection =
            if (itemSet.sectionId != null) {
                catalogSections.find { it.id == itemSet.sectionId }
            } else {
                sectionResolutionEngine.resolveSectionForSet(itemSet, catalogSections, countryGroups)
            }
        val matchesResolvedSection =
            resolvedSection != null && (targetSectionIds.contains(resolvedSection.id) || resolvedSection.id == targetSectionId)

        val matchesSectionName =
            targetSection != null && (
                itemSet.sectionName.equals(targetSection.name, ignoreCase = true) ||
                    itemSet.sectionName.equals(targetSection.displayName, ignoreCase = true) ||
                    itemSet.sectionDisplayName.equals(targetSection.displayName, ignoreCase = true) ||
                    itemSet.sectionDisplayName.equals(targetSection.name, ignoreCase = true)
            )

        val matchesSetName =
            targetSection != null && (
                itemSet.name.contains(targetSection.name, ignoreCase = true) ||
                    (targetSection.displayName != null && itemSet.name.contains(targetSection.displayName, ignoreCase = true)) ||
                    childSectionIds.any { childId ->
                        catalogSections.find { it.id == childId }?.name?.let { childName ->
                            itemSet.name.contains(childName, ignoreCase = true)
                        } == true
                    }
            )

        val matchesTemporal =
            if (targetSection != null && (targetSection.startYear != null || targetSection.endYear != null)) {
                val sYear = itemSet.startYear
                val secStart = targetSection.startYear ?: Long.MIN_VALUE
                val secEnd = targetSection.endYear ?: Long.MAX_VALUE
                sYear != null && sYear in secStart..secEnd
            } else {
                false
            }

        return matchesDirectSectionId || matchesResolvedSection || matchesSectionName || matchesSetName || matchesTemporal
    }
}
