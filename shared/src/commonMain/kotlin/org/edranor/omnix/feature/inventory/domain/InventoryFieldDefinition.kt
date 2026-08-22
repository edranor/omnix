package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable

/**
 * Defines a custom grading attribute field for inventory items in a specific category.
 *
 * @property name The internal identifier of the field.
 * @property label The display name of the field.
 * @property type The data type of the field ("text", "dropdown").
 * @property allowed_values List of allowed values for dropdown fields.
 * @property required Whether the field must have a value.
 */
@Serializable
data class InventoryFieldDefinition(
    val name: String,
    val label: String? = null,
    val type: String = "text",
    val allowed_values: List<String>? = null,
    val required: Boolean = false,
)
