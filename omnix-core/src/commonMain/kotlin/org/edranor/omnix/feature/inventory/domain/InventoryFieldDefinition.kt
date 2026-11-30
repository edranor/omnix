package org.edranor.omnix.feature.inventory.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson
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
        private val json = AppJson

        /**
         * Reads the raw JSON content of the canonical item attributes resource.
         */
        fun loadItemAttributesJson(): String =
            runBlocking {
                BundledResources.readBytes("files/schema/item_attributes.json").decodeToString()
            }

        /**
         * Reads the raw JSON content of the built-in default inventory fields resource (legacy alias).
         */
        @Deprecated("Use loadItemAttributesJson instead", ReplaceWith("loadItemAttributesJson()"))
        fun loadInventoryFieldsJson(): String = loadItemAttributesJson()

        /**
         * Parses a JSON string containing a list of [InventoryFieldDefinition] instances.
         * Falls back to [FALLBACK_INVENTORY_FIELDS] if the string is null, blank, malformed, or empty.
         */
        fun parseInventoryFields(jsonString: String?): List<InventoryFieldDefinition> {
            if (jsonString.isNullOrBlank()) return FALLBACK_INVENTORY_FIELDS
            return try {
                val parsed = json.decodeFromString<List<InventoryFieldDefinition>>(jsonString)
                parsed.ifEmpty { FALLBACK_INVENTORY_FIELDS }
            } catch (_: Exception) {
                FALLBACK_INVENTORY_FIELDS
            }
        }

        /**
         * Default inventory field definitions loaded dynamically from composeResources, falling back to static definitions.
         */
        val DEFAULT_INVENTORY_FIELDS: List<InventoryFieldDefinition> by lazy {
            try {
                val jsonStr = loadItemAttributesJson()
                val attrs =
                    org.edranor.omnix.feature.catalog.domain.ItemAttributeDefinition
                        .parseItemAttributes(jsonStr)
                        .filter { it.inInventoryLayout }
                        .sortedBy { it.inventoryLayoutOrder ?: Int.MAX_VALUE }
                        .map { it.toInventoryFieldDefinition() }
                attrs.ifEmpty { FALLBACK_INVENTORY_FIELDS }
            } catch (_: Exception) {
                FALLBACK_INVENTORY_FIELDS
            }
        }

        val FALLBACK_INVENTORY_FIELDS: List<InventoryFieldDefinition> =
            listOf(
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
                    name = "Current Value",
                    label = "Current Value",
                    type = FieldDataType.NUMBER,
                    core_mapping = "current_value",
                ),
                InventoryFieldDefinition(
                    name = "Acquired From",
                    label = "Acquired From",
                    type = FieldDataType.TEXT,
                    core_mapping = "acquired_from",
                ),
                InventoryFieldDefinition(
                    name = "Sold Price",
                    label = "Sold Price",
                    type = FieldDataType.NUMBER,
                    core_mapping = "sold_price",
                ),
                InventoryFieldDefinition(
                    name = "Sold Date",
                    label = "Sold Date",
                    type = FieldDataType.TEXT,
                    core_mapping = "sold_date",
                ),
                InventoryFieldDefinition(
                    name = "Disposition Notes",
                    label = "Disposition Notes",
                    type = FieldDataType.TEXT,
                    core_mapping = "disposition_notes",
                ),
                InventoryFieldDefinition(
                    name = "Gain / Loss",
                    label = "Gain / Loss",
                    type = FieldDataType.NUMBER,
                    core_mapping = "realized_gain_loss",
                ),
                InventoryFieldDefinition(
                    name = "Unrealized Gain / Loss",
                    label = "Unrealized Gain / Loss",
                    type = FieldDataType.NUMBER,
                    core_mapping = "unrealized_gain_loss",
                ),
                InventoryFieldDefinition(
                    name = "Acquisition Date",
                    label = "Acquisition Date",
                    type = FieldDataType.TEXT,
                    core_mapping = "acquisition_date",
                ),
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
                    name = "Notes",
                    label = "Notes",
                    type = FieldDataType.TEXT,
                    core_mapping = "notes",
                ),
                InventoryFieldDefinition(
                    name = "SKU",
                    label = "SKU",
                    type = FieldDataType.TEXT,
                    core_mapping = "sku",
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
