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
 * @property core_mapping The core schema mapping key associated with this field, if any.
 */
@Serializable
data class InventoryFieldDefinition(
    val name: String,
    val label: String? = null,
    val type: FieldDataType = FieldDataType.TEXT,
    val allowed_values: List<String>? = null,
    val required: Boolean = false,
    val core_mapping: String? = null,
) {
    companion object {
        val DEFAULT_INVENTORY_FIELDS =
            listOf(
                InventoryFieldDefinition(
                    name = "Condition",
                    label = "Condition",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition",
                ),
                InventoryFieldDefinition(
                    name = "Condition Code",
                    label = "Condition Code",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition_code",
                ),
                InventoryFieldDefinition(
                    name = "Condition Name",
                    label = "Condition Name",
                    type = FieldDataType.TEXT,
                    core_mapping = "condition_name",
                ),
                InventoryFieldDefinition(
                    name = "Location",
                    label = "Location",
                    type = FieldDataType.TEXT,
                    core_mapping = "location",
                ),
                InventoryFieldDefinition(
                    name = "Quantity",
                    label = "Quantity",
                    type = FieldDataType.NUMBER,
                    core_mapping = "quantity",
                ),
                InventoryFieldDefinition(
                    name = "Inventory Status",
                    label = "Status",
                    type = FieldDataType.TEXT,
                    core_mapping = "inventory_status",
                ),
                InventoryFieldDefinition(
                    name = "Purchase Price",
                    label = "Purchase Price",
                    type = FieldDataType.NUMBER,
                    core_mapping = "purchase_price",
                ),
                InventoryFieldDefinition(
                    name = "Acquisition Date",
                    label = "Acquisition Date",
                    type = FieldDataType.TEXT,
                    core_mapping = "acquisition_date",
                ),
                InventoryFieldDefinition(
                    name = "Notes",
                    label = "Notes",
                    type = FieldDataType.TEXT,
                    core_mapping = "notes",
                ),
            )
    }
}

/**
 * Converts this [InventoryFieldDefinition] to a catalog [org.edranor.omnix.feature.catalog.domain.FieldDefinition].
 *
 * @return The corresponding catalog [org.edranor.omnix.feature.catalog.domain.FieldDefinition].
 */
fun InventoryFieldDefinition.toFieldDefinition(): org.edranor.omnix.feature.catalog.domain.FieldDefinition =
    org.edranor.omnix.feature.catalog.domain.FieldDefinition(
        name = name,
        label = label,
        type = type,
        allowed_values = allowed_values,
        required = required,
        core_mapping = core_mapping,
    )

/**
 * Converts this catalog [org.edranor.omnix.feature.catalog.domain.FieldDefinition] to an [InventoryFieldDefinition].
 *
 * @return The corresponding [InventoryFieldDefinition].
 */
fun org.edranor.omnix.feature.catalog.domain.FieldDefinition.toInventoryFieldDefinition(): InventoryFieldDefinition =
    InventoryFieldDefinition(
        name = name,
        label = label,
        type = type,
        allowed_values = allowed_values,
        required = required,
        core_mapping = core_mapping,
    )
