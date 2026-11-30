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
 * Defines a rule for transforming data during import or retroactive formatting.
 *
 * @property id Unique identifier for the rule.
 * @property targetField The destination field name to be populated or updated.
 * @property expression The template string used to calculate the value (e.g., "{Width} x {Height}").
 * @property requiredFields List of field names that must be present in the raw data for this rule to execute.
 * @property sourceId Optional ID of the data source this rule applies to. If null, applies to all sources.
 * @property categoryName Optional category name this rule applies to. If null, applies to all categories.
 * @property removeSourceFields Whether to remove referenced source fields from the item details after transformation.
 */
@Serializable
data class TransformationRule(
    val id: String,
    val targetField: String,
    val expression: String,
    val requiredFields: List<String> = emptyList(),
    val sourceId: String? = null,
    val categoryName: String? = null,
    val removeSourceFields: Boolean = false,
)
