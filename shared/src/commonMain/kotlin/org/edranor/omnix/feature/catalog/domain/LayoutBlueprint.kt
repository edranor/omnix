package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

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
}

@Serializable
data class LayoutBlueprint(
    val categoryId: String? = null,
    val scope: LayoutScope,
    val template: List<LayoutField>,
    val properties: Map<String, String> = emptyMap(),
)

@Serializable
@kotlinx.serialization.ExperimentalSerializationApi
data class LayoutField(
    @kotlinx.serialization.json.JsonNames("fieldId")
    val name: String,
    val visible: Boolean = true,
    val widthTwelfths: Int = 12,
    val alignment: String = "start",
    val weight: Float = 1.0f,
)
