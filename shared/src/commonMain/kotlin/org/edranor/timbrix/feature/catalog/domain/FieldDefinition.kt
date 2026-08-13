package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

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

@Serializable
data class FieldVisibility(
    val ignored: Boolean = false,
    val in_lists: Boolean = true,
    val in_details: Boolean = true,
    val in_editor: Boolean = true,
    val editor_width: String = "medium",
)
