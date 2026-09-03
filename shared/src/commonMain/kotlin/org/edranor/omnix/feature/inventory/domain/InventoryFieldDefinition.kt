package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.catalog.domain.FieldDataType

/**
 * Defines a custom grading attribute field for inventory items in a specific category.
 *
 * @property name The internal identifier of the field.
 * @property label The display name of the field.
 * @property type The data type of the field.
 * @property allowed_values List of allowed values for list fields.
 * @property required Whether the field must have a value.
 */
@Serializable
data class InventoryFieldDefinition(
    val name: String,
    val label: String? = null,
    val type: FieldDataType = FieldDataType.TEXT,
    val allowed_values: List<String>? = null,
    val required: Boolean = false,
)
