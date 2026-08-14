package org.edranor.timbrix.feature.catalog.domain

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
)

/**
 * Configuration for field visibility across different UI views.
 *
 * @property ignored If true, the field is entirely hidden.
 * @property in_lists If true, visible in summary lists and tables.
 * @property in_details If true, visible in the detailed view.
 * @property in_editor If true, visible in the item editor.
 * @property editor_width The layout width in the editor ("small", "medium", "full").
 */
@Serializable
data class FieldVisibility(
    val ignored: Boolean = false,
    val in_lists: Boolean = true,
    val in_details: Boolean = true,
    val in_editor: Boolean = true,
    val in_inventory: Boolean = true,
    val editor_width: String = "medium",
)
