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
    // "text", "number", "tags", "derived"
    val type: String = "text",
    val template: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val autocomplete: Boolean = false,
    val import_aliases: List<String>? = null,
    val read_only: Boolean = false,
    val required: Boolean = false,
    val wrap: Boolean = false,
    val visibility: FieldVisibility = FieldVisibility(),
    val section: String? = null,
    val image_background: String? = null,
)

/**
 * Configuration for field visibility across different UI views.
 *
 * @property ignored If true, the field is entirely hidden.
 * @property in_lists If true, visible in summary lists and tables.
 * @property in_details If true, visible in the detailed view.
 * @property in_editor If true, visible in the item editor.
 * @property editor_width The layout width in the editor ("small", "medium", "full").
 * @property alignment The alignment of the field in its column ("start", "center", "end").
 */
@Serializable
data class FieldVisibility(
    val ignored: Boolean = false,
    @Serializable(with = VisibilityPositionSerializer::class)
    val in_lists: Int = 999,
    @Serializable(with = VisibilityPositionSerializer::class)
    val in_details: Int = 999,
    @Serializable(with = VisibilityPositionSerializer::class)
    val in_editor: Int = 999,
    @Serializable(with = VisibilityPositionSerializer::class)
    @kotlinx.serialization.SerialName("in_inventory")
    val in_inventory_raw: Int? = null,
    val editor_width: String = "medium",
    val alignment: String = "center",
    val show_if_empty: Boolean = false,
) {
    val in_inventory: Int
        get() = in_inventory_raw ?: in_lists
}
