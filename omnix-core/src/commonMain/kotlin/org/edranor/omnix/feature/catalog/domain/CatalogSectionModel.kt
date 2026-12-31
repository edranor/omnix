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

import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel

/**
 * Domain model representing a catalog section or era (e.g. Victorian, King George V, Queen Elizabeth II).
 *
 * @property id Unique identifier of the section.
 * @property categoryId Category identifier this section belongs to.
 * @property countryId Optional primary country identifier this section belongs to.
 * @property name Full name of the section.
 * @property displayName Optional short display name for status bar and compact displays.
 * @property code Optional short code or reference.
 * @property startYear Starting year for temporal grouping.
 * @property endYear Ending year for temporal grouping (null indicates open-ended/present).
 * @property sortOrder Ordering priority when displaying sections.
 * @property sectionType Classification type: TEMPORAL, THEMATIC, SPECIALTY, or CUSTOM.
 * @property description Optional descriptive text.
 * @property appliesToAllCountries Whether this section applies universally to all countries.
 * @property countryGroupId Optional country group identifier this section is scoped to.
 * @property countryIds Specific country identifiers this section is associated with.
 * @property countryGroupIds Country group identifiers this section is associated with.
 * @property createdAt Creation timestamp.
 * @property startDate Optional ISO-8601 start date (e.g. YYYY-MM-DD or YYYY).
 * @property endDate Optional ISO-8601 end date (e.g. YYYY-MM-DD or YYYY).
 * @property startDateNum Optional numeric representation of start date (YYYYMMDD).
 * @property endDateNum Optional numeric representation of end date (YYYYMMDD).
 * @property effectiveStartDate Optional ISO-8601 effective start date for stamp issues (e.g. YYYY-MM-DD or YYYY).
 * @property effectiveEndDate Optional ISO-8601 effective end date for stamp issues (e.g. YYYY-MM-DD or YYYY).
 * @property effectiveStartDateNum Optional numeric representation of effective start date (YYYYMMDD).
 * @property effectiveEndDateNum Optional numeric representation of effective end date (YYYYMMDD).
 * @property parentSectionId Optional identifier of the parent section for 1-level sub-sections.
 */
@Serializable
data class CatalogSectionModel(
    val id: String,
    val categoryId: String,
    val countryId: String? = null,
    val name: String,
    val displayName: String? = null,
    val code: String? = null,
    val startYear: Long? = null,
    val endYear: Long? = null,
    val sortOrder: Long = 0,
    val sectionType: String = TYPE_TEMPORAL,
    val description: String? = null,
    val appliesToAllCountries: Boolean = false,
    val countryGroupId: String? = null,
    val countryIds: List<String> = emptyList(),
    val countryGroupIds: List<String> = emptyList(),
    val createdAt: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val startDateNum: Long? = null,
    val endDateNum: Long? = null,
    val effectiveStartDate: String? = null,
    val effectiveEndDate: String? = null,
    val effectiveStartDateNum: Long? = null,
    val effectiveEndDateNum: Long? = null,
    val parentSectionId: String? = null,
) {
    val isRoot: Boolean get() = parentSectionId.isNullOrBlank()

    /** Whether this section has no country, country group, or all-countries scope assigned. */
    val isUnassigned: Boolean
        get() =
            !appliesToAllCountries &&
                countryId.isNullOrBlank() &&
                effectiveCountryGroupId == null &&
                countryIds.none { it.isNotBlank() }

    /** Canonical country group identifier for this section, falling back to a single legacy entry in [countryGroupIds]. */
    val effectiveCountryGroupId: String?
        get() =
            countryGroupId?.takeIf { it.isNotBlank() }
                ?: if (countryId.isNullOrBlank() && !appliesToAllCountries) {
                    countryGroupIds.singleOrNull()?.takeIf { it.isNotBlank() }
                } else {
                    null
                }

    /**
     * Checks whether this section applies to [targetCountryId] given the available [countryGroups].
     */
    fun appliesToCountry(
        targetCountryId: String,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): Boolean {
        if (appliesToAllCountries) return true
        if (!countryId.isNullOrBlank() && countryId == targetCountryId) return true
        val groupId = effectiveCountryGroupId
        if (groupId != null) {
            val group = countryGroups.firstOrNull { it.id == groupId }
            if (group != null && targetCountryId in group.memberCountryIds) return true
        }
        return countryIds.contains(targetCountryId)
    }

    /**
     * Returns scope precedence rank for [targetCountryId]:
     * 0 = direct country match, 1 = country group match, 2 = all countries, 3 = non-matching/unassigned.
     */
    fun scopePrecedenceForCountry(
        targetCountryId: String?,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): Int {
        if (targetCountryId != null && !countryId.isNullOrBlank() && countryId == targetCountryId) return 0
        val groupId = effectiveCountryGroupId
        if (targetCountryId != null && groupId != null) {
            val group = countryGroups.firstOrNull { it.id == groupId }
            if (group != null && targetCountryId in group.memberCountryIds) return 1
        }
        if (appliesToAllCountries) return 2
        return 3
    }

    /**
     * Checks whether this section's scope can validly nest under [parent].
     */
    fun canNestUnderParent(
        parent: CatalogSectionModel,
        countryGroups: List<CountryGroupModel> = emptyList(),
    ): Boolean {
        if (parent.appliesToAllCountries || parent.isUnassigned) return true
        val parentGroupId = parent.effectiveCountryGroupId
        if (parentGroupId != null) {
            if (appliesToAllCountries) return false
            val childGroupId = effectiveCountryGroupId
            if (childGroupId != null) return childGroupId == parentGroupId
            val childCountryId = countryId?.takeIf { it.isNotBlank() }
            if (childCountryId != null && countryGroups.isNotEmpty()) {
                return parent.appliesToCountry(childCountryId, countryGroups)
            }
            return true
        }
        val parentCountryId = parent.countryId?.takeIf { it.isNotBlank() }
        if (parentCountryId != null) {
            if (appliesToAllCountries || effectiveCountryGroupId != null) return false
            val childCountryId = countryId?.takeIf { it.isNotBlank() }
            return childCountryId == null || childCountryId == parentCountryId
        }
        return true
    }

    companion object {
        const val TYPE_TEMPORAL = "TEMPORAL"
        const val TYPE_THEMATIC = "THEMATIC"
        const val TYPE_SPECIALTY = "SPECIALTY"
        const val TYPE_CUSTOM = "CUSTOM"
    }
}
