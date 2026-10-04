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

package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a grouping of countries (e.g. British Commonwealth, French Colonies, German States).
 *
 * @property id Unique identifier of the country group.
 * @property name Display name of the country group.
 * @property code Optional short reference code.
 * @property description Optional descriptive text.
 * @property memberCountryIds List of country identifiers belonging to this group.
 * @property createdAt Creation timestamp.
 */
@Serializable
data class CountryGroupModel(
    val id: String,
    val name: String,
    val code: String? = null,
    val description: String? = null,
    val memberCountryIds: List<String> = emptyList(),
    val createdAt: String? = null,
)
