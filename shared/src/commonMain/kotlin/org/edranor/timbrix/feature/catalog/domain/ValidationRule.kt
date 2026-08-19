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

package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Represents a validation rule for a dynamic catalog field.
 *
 * @property type Optional data type validation (e.g. "number").
 * @property regex Optional regular expression pattern for format validation.
 * @property allowed_values Optional list of allowed values for enum-style fields.
 * @property import_aliases Optional list of aliases used during data import mapping.
 */
@Serializable
data class ValidationRule(
    val type: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val import_aliases: List<String>? = null,
)
