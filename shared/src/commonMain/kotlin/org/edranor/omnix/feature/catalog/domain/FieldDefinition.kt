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
 * Defines the structure and behavior of a dynamic field in the catalog schema.
 *
 * @property name The internal identifier of the field.
 * @property label The display name of the field.
 * @property type The data type of the field ("text", "number", "tags", "derived").
 * @property template The template string for derived fields.
 * @property regex Regular expression for validation.
 * @property allowed_values List of allowed values for enum-like fields.
 * @property autocomplete Whether autocomplete should be enabled in editors.
 * @property import_aliases Alternate names used during import mapping.
 * @property read_only Whether the field can be edited by the user.
 * @property required Whether the field must have a value.
 * @property wrap Whether text should wrap in UI displays.
 * @property visibility Settings controlling where the field appears.
 * @property section The UI section where this field should be grouped.
 */
@Serializable
data class FieldDefinition(
    val name: String,
    val label: String? = null,
    // "text", "number", "tags", "derived", "image", "section", "spacer"
    val type: String = "text",
    val template: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val autocomplete: Boolean = false,
    val import_aliases: List<String>? = null,
    val read_only: Boolean = false,
    val required: Boolean = false,
    val section: String? = null,
    val image_background: String? = null,
    val ignored: Boolean = false,
    val scopes: FieldScopes? = null,
)

@Serializable
data class FieldScopes(
    val detail: ScopeDetail? = null,
    val edit: ScopeEdit? = null,
    val list: ScopeList? = null,
    val inventory: ScopeInventory? = null,
)

@Serializable
data class ScopeDetail(
    val visible: Boolean = true,
    val width: String = "medium",
    @kotlinx.serialization.SerialName("wrap") val wrap: Boolean = false,
    val alignment: String = "center",
    @kotlinx.serialization.SerialName("show_if_empty") val showIfEmpty: Boolean = false,
    val section: String? = null,
    val label: String? = null,
)

@Serializable
data class ScopeEdit(
    val visible: Boolean = true,
    val width: String = "medium",
    @kotlinx.serialization.SerialName("multi_line") val multiLine: Boolean = false,
    val section: String? = null,
)

@Serializable
data class ScopeList(
    val visible: Boolean = true,
)

@Serializable
data class ScopeInventory(
    val visible: Boolean = true,
)
