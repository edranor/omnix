package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * State representing linear item traversal navigation across the active catalog result set.
 *
 * @property currentIndex Current zero-based index within [itemIds].
 * @property total Total count of navigable items.
 * @property itemIds Ordered list of item IDs in the current navigation context.
 */
data class NavigationState(
    val currentIndex: Int = -1,
    val total: Int = 0,
    val itemIds: List<String> = emptyList(),
)

/**
 * UI state for the reference item details and editing screen.
 *
 * @property customTools Configured tools available to run on this item.
 * @property item The reference item currently being viewed or edited.
 * @property imageBlob Raw primary image bytes.
 * @property itemImages List of associated gallery images.
 * @property ownedCopyImages List of images attached to owned inventory copies.
 * @property dataSources Available reference data sources.
 * @property inventorySummary Inventory holdings linked to this reference item.
 * @property majorVariants Major collectible variants of this item.
 * @property minorVariants Minor collectible variants of this item.
 * @property overprintVariants Overprint variants of this item.
 * @property allTags All existing category tags for autocomplete chips.
 * @property validationRules Category field schema definitions and validation rules.
 * @property inventorySchema Category inventory field schema definitions.
 * @property autocompleteValues Cached values for auto-completing field inputs.
 * @property publishers List of catalog publishers for catalog references.
 * @property countries List of countries for geographic attribution.
 * @property navigationState State controlling Previous / Next item navigation.
 * @property runningToolName Name of the tool currently executing, or null if no tool is running.
 * @property parentSets Collectible sets that include this reference item as a member.
 * @property parentSetAllocatedValues Map of set ID to allocated pro-rata value for this reference item.
 * @property catalogBaselines State-based catalog guide baselines for this reference item.
 * @property conditions Available condition grades for valuation attribution.
 * @property currencies Available currency rates.
 * @property activeAiIdentification Active AI identification results, if any.
 * @property aiQueryImageBase64 Image Base64 data URI of the queried stamp.
 * @property showAiIdentificationDialog Whether to display the AI identification dialog.
 * @property notes List of dated notes associated with this reference item.
 */
data class ItemDetailsViewState(
    val customTools: List<CustomTool> = emptyList(),
    val item: ReferenceItemModel? = null,
    val imageBlob: ByteArray? = null,
    val itemImages: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel> = emptyList(),
    val ownedCopyImages: List<org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel> = emptyList(),
    val dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel> = emptyList(),
    val inventorySummary: List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel> = emptyList(),
    val majorVariants: List<ReferenceItemModel> = emptyList(),
    val minorVariants: List<ReferenceItemModel> = emptyList(),
    val overprintVariants: List<ReferenceItemModel> = emptyList(),
    val allTags: List<String> = emptyList(),
    val validationRules: List<FieldDefinition> = emptyList(),
    val inventorySchema: List<FieldDefinition> = emptyList(),
    val autocompleteValues: Map<String, List<String>> = emptyMap(),
    val publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel> = emptyList(),
    val countries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel> = emptyList(),
    val countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    val navigationState: NavigationState = NavigationState(),
    val runningToolName: String? = null,
    val parentSets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel> = emptyList(),
    val parentSetAllocatedValues: Map<String, Double> = emptyMap(),
    val catalogBaselines: List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel> = emptyList(),
    val conditions: List<org.edranor.omnix.feature.referencedata.domain.ConditionModel> = emptyList(),
    val currencies: List<org.edranor.omnix.feature.referencedata.domain.CurrencyModel> = emptyList(),
    val availableSections: List<org.edranor.omnix.feature.catalog.domain.CatalogSectionModel> = emptyList(),
    val activeAiIdentification: org.edranor.omnix.core.domain.tools.AiIdentificationData? = null,
    val aiQueryImageBase64: String? = null,
    val showAiIdentificationDialog: Boolean = false,
    val notes: List<org.edranor.omnix.feature.notes.domain.ItemNoteModel> = emptyList(),
    val themes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel> = emptyList(),
    val allThemes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel> = emptyList(),
) {
    val tagsFieldName: String
        get() {
            if (item?.details?.containsKey("Tags") == true) return "Tags"
            if (item?.details?.containsKey("tags") == true) return "tags"

            val tagField =
                validationRules.find {
                    it.name.equals("Tags", ignoreCase = true)
                } ?: validationRules.find {
                    it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS &&
                        !it.name.equals("Themes", ignoreCase = true)
                } ?: validationRules.find {
                    it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS
                }

            if (tagField != null) {
                if (tagField.name.equals("Themes", ignoreCase = true) && item?.details?.containsKey("Themes") != true) {
                    return "Tags"
                }
                return tagField.name
            }
            return if (item?.details?.containsKey("Themes") == true) "Themes" else "Tags"
        }
}
