package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Scopes in which customized layouts and field column arrangements are applied.
 */
enum class LayoutScope {
    CATALOG_LIST_TABLE,
    CATALOG_LIST_CARD,
    CATALOG_LIST_GALLERY,
    CATALOG_DETAILS,
    CATALOG_EDIT,
    INVENTORY_LIST_TABLE,
    INVENTORY_LIST_CARD,
    INVENTORY_LIST_GALLERY,
    INVENTORY_DETAILS,
    INVENTORY_EDIT,
    ;

    val isInventory: Boolean get() = this.name.startsWith("INVENTORY_")
}

/**
 * Blueprint specifying the column or field configuration for a specific UI scope and optional category.
 *
 * @property categoryId Optional category ID this layout applies to.
 * @property scope The view scope where this layout is used.
 * @property template List of configured layout fields.
 * @property properties Additional layout metadata properties.
 */
@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class LayoutBlueprint(
    val categoryId: String? = null,
    val scope: LayoutScope,
    val template: List<LayoutField>,
    val properties: Map<String, String> = emptyMap(),
)

/**
 * Configuration for an individual field or column within a layout blueprint.
 *
 * @property name Unique field identifier or column key.
 * @property visible Whether the field is displayed in the layout.
 * @property widthTwelfths Grid width allocated to this field (out of 12 columns).
 * @property alignment Text or element alignment (e.g. "start", "center", "end").
 * @property weight Proportional layout weight.
 * @property wrap Whether multiline text content wraps onto new lines.
 * @property reserveSpace If `true`, allocates UI layout space even when the field data is null/blank.
 */
@Serializable
@kotlinx.serialization.ExperimentalSerializationApi
data class LayoutField(
    @kotlinx.serialization.json.JsonNames("fieldId")
    val name: String,
    val visible: Boolean = true,
    val widthTwelfths: Int = 12,
    val alignment: String = "start",
    val weight: Float = 1.0f,
    val wrap: Boolean = false,
    val reserveSpace: Boolean = false,
)
