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
 * @property countryIds Specific country identifiers this section is associated with.
 * @property countryGroupIds Country group identifiers this section is associated with.
 * @property createdAt Creation timestamp.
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
    val countryIds: List<String> = emptyList(),
    val countryGroupIds: List<String> = emptyList(),
    val createdAt: String? = null,
) {
    companion object {
        const val TYPE_TEMPORAL = "TEMPORAL"
        const val TYPE_THEMATIC = "THEMATIC"
        const val TYPE_SPECIALTY = "SPECIALTY"
        const val TYPE_CUSTOM = "CUSTOM"
    }
}
