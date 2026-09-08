package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

data class ItemDetailsViewState(
    val customTools: List<CustomTool> = emptyList(),
    val item: ReferenceItemModel? = null,
    val imageBlob: ByteArray? = null,
    val itemImages: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel> = emptyList(),
    val dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel> = emptyList(),
    val inventorySummary: List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel> = emptyList(),
    val majorVariants: List<ReferenceItemModel> = emptyList(),
    val minorVariants: List<ReferenceItemModel> = emptyList(),
    val overprintVariants: List<ReferenceItemModel> = emptyList(),
    val allTags: List<String> = emptyList(),
    val validationRules: List<FieldDefinition> = emptyList(),
    val autocompleteValues: Map<String, List<String>> = emptyMap(),
    val publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel> = emptyList(),
    val navigationState: NavigationState = NavigationState(),
) {
    val tagsFieldName: String
        get() {
            val tagField =
                validationRules.find {
                    it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS
                } ?: validationRules.find { it.name.equals("Tags", ignoreCase = true) }
            return tagField?.name ?: "Themes"
        }
}
