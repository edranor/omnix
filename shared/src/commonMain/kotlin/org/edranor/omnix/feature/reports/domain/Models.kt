package org.edranor.omnix.feature.reports.domain

/**
 * Domain model representing a printable or digital album collection.
 *
 * @property id Unique identifier of the album.
 * @property name Display name of the album.
 * @property templateFilename Default AlbumEasy template filename used for rendering pages.
 * @property pageWidth Page width in millimeters.
 * @property pageHeight Page height in millimeters.
 * @property topMargin Top margin in millimeters.
 * @property bottomMargin Bottom margin in millimeters.
 * @property leftMargin Left margin in millimeters.
 * @property rightMargin Right margin in millimeters.
 * @property horizontalSpacing Horizontal spacing between item boxes in millimeters.
 * @property verticalSpacing Vertical spacing between rows of item boxes in millimeters.
 * @property mountBorderSize Border padding added around mounts in millimeters.
 * @property defaultHeader Default page header text.
 * @property defaultSubHeader Default page sub-header text.
 * @property defaultFooter Default page footer text.
 * @property datasetId Optional dataset ID associated with this album.
 */
data class AlbumModel(
    val id: String,
    val name: String,
    val templateFilename: String?,
    val pageWidth: Double?,
    val pageHeight: Double?,
    val topMargin: Double?,
    val bottomMargin: Double?,
    val leftMargin: Double?,
    val rightMargin: Double?,
    val horizontalSpacing: Double?,
    val verticalSpacing: Double?,
    val mountBorderSize: Double?,
    val defaultHeader: String?,
    val defaultSubHeader: String?,
    val defaultFooter: String?,
    val datasetId: String?,
)

/**
 * Domain model representing a single page within an album.
 *
 * @property id Unique identifier of the page.
 * @property albumId ID of the parent album.
 * @property sequence Page sequence order (1-indexed).
 * @property title Page title.
 * @property header Page header override text.
 * @property subHeader Page sub-header override text.
 * @property footer Page footer override text.
 * @property datasetId Optional dataset ID associated with this page.
 * @property templateFilename Optional template override filename for this page.
 */
data class PageModel(
    val id: String,
    val albumId: String,
    val sequence: Long,
    val title: String?,
    val header: String?,
    val subHeader: String?,
    val footer: String?,
    val datasetId: String?,
    val templateFilename: String?,
)

/**
 * Domain model representing a visual element positioned on an album page.
 *
 * @property id Unique identifier of the page element.
 * @property pageId ID of the parent page.
 * @property sequence Ordering sequence of the element on the page.
 * @property elementType Type of element (e.g. "ITEM", "TEXT", "SPACER", "LINE_BREAK").
 * @property inventoryItemId Optional ID of the mounted physical inventory item.
 * @property referenceItemId Optional ID of the catalog reference item depicted.
 * @property width Element width in millimeters.
 * @property textContent Text content if this element displays text.
 * @property textAlignment Alignment of text ("L", "C", "R").
 * @property hPosition Explicit horizontal coordinate offset in millimeters.
 * @property vPosition Explicit vertical coordinate offset in millimeters.
 * @property referenceTitle Cached title of the referenced catalog item.
 * @property referenceYear Cached year of the referenced catalog item.
 * @property referenceDate Cached issue date of the referenced catalog item.
 * @property referenceFaceValue Cached face value of the referenced catalog item.
 * @property referenceCountryName Cached country name of the referenced catalog item.
 * @property referenceImagePath Cached primary image path.
 * @property inventoryStatus Status of the mounted inventory item.
 * @property inventoryPurchasePrice Purchase price of the mounted inventory item.
 * @property conditionCode Condition grade code of the mounted inventory item.
 * @property conditionDescription Condition grade description of the mounted inventory item.
 */
data class PageElementModel(
    val id: String,
    val pageId: String,
    val sequence: Long,
    val elementType: String,
    val inventoryItemId: String?,
    val referenceItemId: String?,
    val width: Double?,
    val textContent: String?,
    val textAlignment: String?,
    val hPosition: Double?,
    val vPosition: Double?,
    val referenceTitle: String? = null,
    val referenceYear: Long? = null,
    val referenceDate: String? = null,
    val referenceFaceValue: String? = null,
    val referenceCountryName: String? = null,
    val referenceImagePath: String? = null,
    val inventoryStatus: String? = null,
    val inventoryPurchasePrice: Double? = null,
    val conditionCode: String? = null,
    val conditionDescription: String? = null,
)
