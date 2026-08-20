package org.edranor.omnix.feature.referencedata.ui

/**
 * Represents the configuration for a dynamic field within a category's UI schema.
 * This model dictates how the field behaves, validates, and appears in the user interface.
 *
 * @property name The internal identifier or display name for the field.
 * @property type The component type for rendering (e.g., "text", "number", "tags", "enum").
 * @property regex Optional regular expression for validating input data.
 * @property allowedValues A comma-separated string of allowable values (used when type is "enum").
 * @property importAliases A comma-separated string of alternative names used when importing external data.
 * @property template A template string for derived fields that combine other properties.
 * @property isIgnored If true, the field is excluded from being displayed or stored.
 * @property inLists Whether the field should be visible in table/list views.
 * @property inDetails Whether the field should be visible in the item's detail view.
 * @property inEditor Whether the field is editable in the item editor.
 * @property editorWidth The UI span of the field in the editor ("small", "medium", or "full").
 * @property autocomplete Whether the field should provide autocomplete suggestions based on existing catalog data.
 * @property readOnly Whether the field is read-only (often used for templated/derived fields).
 * @property required Whether the field must not be blank before saving.
 * @property wrap Whether the text input should wrap multiple lines instead of being a single line.
 * @property section The section where the field should be grouped.
 * @property id The unique identifier of the field model.
 * @property label The display label of the field.
 */
data class DynamicFieldModel(
    val name: String,
    val label: String = "",
    val type: String = "text",
    val regex: String? = null,
    // Comma-separated
    val allowedValues: String = "",
    // Comma-separated
    val importAliases: String = "",
    val template: String = "",
    val isIgnored: Boolean = false,
    val inLists: Boolean = true,
    val inInventory: Boolean = true,
    val inDetails: Boolean = true,
    val inEditor: Boolean = true,
    val editorWidth: String = "medium",
    val autocomplete: Boolean = false,
    val readOnly: Boolean = false,
    val required: Boolean = false,
    val wrap: Boolean = false,
    val section: String = "other",
    val id: Long = kotlin.random.Random.nextLong(),
)
