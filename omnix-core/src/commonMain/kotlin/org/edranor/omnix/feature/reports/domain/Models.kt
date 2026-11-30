package org.edranor.omnix.feature.reports.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a printable or digital page set collection.
 *
 * @property id Unique identifier of the page set.
 * @property name Display name of the page set.
 * @property countryId Optional country identifier associated with this page set for default scoping.
 * @property sectionId Optional catalog section identifier associated with this page set for default scoping.
 * @property themeId Optional theme identifier associated with this page set for default scoping.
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
 * @property header Optional header text of the page set.
 * @property headerFont Optional font family code for the page set header (defaults to "TB").
 * @property headerFontSize Optional font size in points for the page set header (defaults to 24.0).
 * @property pageFont Optional default font family code for page text and paragraphs (defaults to "HN").
 * @property pageFontSize Optional default font size in points for page text and paragraphs (defaults to 10.0).
 * @property itemFont Optional default font family code for item boxes and rows (defaults to "HN").
 * @property itemFontSize Optional default font size in points for item boxes and rows (defaults to 8.0).
 * @property mountColor Color of stamp and image mounts (e.g. "Black" or "Clear").
 * @property title Optional default page title text displayed inside the page border.
 * @property titleFont Optional default font family code for page titles inside border (defaults to "TB").
 * @property titleFontSize Optional default font size in points for page titles inside border (defaults to 20.0).
 * @property subtitle Optional default page subtitle text displayed under page title.
 * @property subtitleFont Optional default font family code for page subtitles (defaults to "Times").
 * @property subtitleFontSize Optional default font size in points for page subtitles (defaults to 14.0).
 * @property sectionTitleFont Optional default font family code for section titles (defaults to "Times").
 * @property sectionTitleFontSize Optional default font size in points for section titles (defaults to 12.0).
 * @property footnote Optional default footnote text anchored inside bottom border.
 * @property pageFooter Optional default running footer text below bottom border.
 * @property headerAlign Alignment code for the header ("left", "center", "right").
 * @property pageFooterAlign Alignment code for the page footer ("left", "center", "right").
 * @property titleTopOffset Spacing above inside-border title in millimeters.
 * @property titleSpacing Vertical spacing below inside-border title in millimeters.
 * @property subtitleSpacing Vertical spacing below inside-border subtitle in millimeters.
 * @property sectionTitleSpacing Vertical spacing below inside-border section title in millimeters.
 * @property sectionIntroSpacing Vertical spacing below section intro narrative in millimeters.
 * @property sectionSummarySpacing Vertical spacing below section summary in millimeters.
 * @property footnoteBottomOffset Inset spacing for footnote from bottom border in millimeters.
 * @property defaultLayoutHint Optional default layout hint (e.g. "3, 4, 3", "max:3", "balanced", "pyramid") for pages.
 * @property defaultGroupBySize Default setting for whether new pages break rows when stamp size changes.
 */
data class PageSetModel(
    val id: String,
    val name: String,
    val countryId: String? = null,
    val sectionId: String? = null,
    val themeId: String? = null,
    val templateFilename: String? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val topMargin: Double? = null,
    val bottomMargin: Double? = null,
    val leftMargin: Double? = null,
    val rightMargin: Double? = null,
    val horizontalSpacing: Double? = null,
    val verticalSpacing: Double? = null,
    val mountBorderSize: Double? = null,
    val defaultHeader: String? = null,
    val defaultSubHeader: String? = null,
    val defaultFooter: String? = null,
    val header: String? = null,
    val headerFont: String? = "Times",
    val headerFontSize: Double? = 10.0,
    val pageFont: String? = "Helvetica",
    val pageFontSize: Double? = 10.0,
    val itemFont: String? = "Helvetica",
    val itemFontSize: Double? = 8.0,
    val mountColor: String? = "Black",
    val title: String? = null,
    val titleFont: String? = "Times",
    val titleFontSize: Double? = 20.0,
    val subtitle: String? = null,
    val subtitleFont: String? = "Times",
    val subtitleFontSize: Double? = 14.0,
    val sectionTitleFont: String? = "Times",
    val sectionTitleFontSize: Double? = 12.0,
    val footnote: String? = null,
    val pageFooter: String? = null,
    val headerAlign: String = "center",
    val pageFooterAlign: String = "center",
    val titleTopOffset: Double = 6.0,
    val titleSpacing: Double = 3.0,
    val subtitleSpacing: Double = 3.0,
    val sectionTitleSpacing: Double = 3.0,
    val sectionIntroSpacing: Double = 6.0,
    val sectionSummarySpacing: Double = 6.0,
    val footnoteBottomOffset: Double = 4.0,
    val defaultLayoutHint: String? = null,
    val defaultGroupBySize: Boolean = false,
) {
    /**
     * Effective scope mode based on whether a thematic scope is assigned.
     */
    val scopeMode: PageSetScopeMode
        get() = if (themeId != null) PageSetScopeMode.THEMATIC else PageSetScopeMode.GEOGRAPHIC
}

/**
 * Scoping mode for a page set / album.
 */
enum class PageSetScopeMode {
    GEOGRAPHIC,
    THEMATIC,
}

/**
 * Standard page size presets with dimensions and default album margins in millimeters.
 *
 * Preset definitions are loaded dynamically from composeResources via [SysPagePresetDefaults].
 *
 * @property id Unique identifier of the preset.
 * @property displayName Human-readable name of the preset.
 * @property widthMm Width in millimeters.
 * @property heightMm Height in millimeters.
 * @property leftMarginMm Left margin (binding side) in millimeters.
 * @property rightMarginMm Right margin in millimeters.
 * @property topMarginMm Top margin in millimeters.
 * @property bottomMarginMm Bottom margin in millimeters.
 */
@Serializable
data class PageSizePreset(
    val id: String = "CUSTOM",
    val displayName: String,
    val widthMm: Double,
    val heightMm: Double,
    val leftMarginMm: Double = 20.0,
    val rightMarginMm: Double = 20.0,
    val topMarginMm: Double = 20.0,
    val bottomMarginMm: Double = 20.0,
) {
    /**
     * Usable print width in millimeters (total width minus left and right margins).
     */
    val usableWidthMm: Double
        get() = if (id == "CUSTOM") 0.0 else widthMm - leftMarginMm - rightMarginMm

    /**
     * Usable print height in millimeters (total height minus top and bottom margins).
     */
    val usableHeightMm: Double
        get() = if (id == "CUSTOM") 0.0 else heightMm - topMarginMm - bottomMarginMm

    companion object {
        private const val EPSILON = 0.5

        val CUSTOM =
            PageSizePreset(
                id = "CUSTOM",
                displayName = "Custom",
                widthMm = 0.0,
                heightMm = 0.0,
                leftMarginMm = 20.0,
                rightMarginMm = 20.0,
                topMarginMm = 20.0,
                bottomMarginMm = 20.0,
            )

        /**
         * List of available page size presets, loaded dynamically from composeResources,
         * with [CUSTOM] appended.
         */
        val entries: List<PageSizePreset> by lazy {
            SysPagePresetDefaults.FACTORY_PRESETS + CUSTOM
        }

        val A4: PageSizePreset get() = entries.firstOrNull { it.id == "A4" } ?: entries[0]
        val US_LETTER: PageSizePreset get() = entries.firstOrNull { it.id == "US_LETTER" } ?: entries[0]
        val US_LEGAL: PageSizePreset get() = entries.firstOrNull { it.id == "US_LEGAL" } ?: entries[0]
        val SCOTT_SPECIALTY: PageSizePreset get() = entries.firstOrNull { it.id == "SCOTT_SPECIALTY" } ?: entries[0]
        val LIGHTHOUSE: PageSizePreset get() = entries.firstOrNull { it.id == "LIGHTHOUSE" } ?: entries[0]
        val DAVO: PageSizePreset get() = entries.firstOrNull { it.id == "DAVO" } ?: entries[0]
        val SCHAUBEK: PageSizePreset get() = entries.firstOrNull { it.id == "SCHAUBEK" } ?: entries[0]

        /**
         * Finds a matching [PageSizePreset] for given dimensions, or returns [CUSTOM].
         *
         * @param width Width in millimeters.
         * @param height Height in millimeters.
         * @return Matching [PageSizePreset] or [CUSTOM].
         */
        fun fromDimensions(
            width: Double?,
            height: Double?,
        ): PageSizePreset {
            if (width == null || height == null) return US_LETTER
            return entries.firstOrNull { preset ->
                preset.id != "CUSTOM" &&
                    kotlin.math.abs(preset.widthMm - width) < EPSILON &&
                    kotlin.math.abs(preset.heightMm - height) < EPSILON
            } ?: CUSTOM
        }
    }
}

/**
 * Domain model representing a single page within a page set.
 *
 * @property id Unique identifier of the page.
 * @property pageSetId ID of the parent page set.
 * @property sequence Page sequence order (1-indexed).
 * @property name Page name.
 * @property setId Optional collectible set ID associated with this page.
 * @property filterId Optional saved filter ID associated with this page.
 * @property datasetId Optional legacy alias for filterId.
 * @property templateFilename Optional template override filename for this page.
 * @property rowSpacing Optional vertical row spacing override in millimeters.
 * @property colSpacing Optional horizontal column spacing override in millimeters.
 * @property fontFamily Optional page font family override for text/paragraph elements on this page.
 * @property fontSize Optional page font size override for text/paragraph elements on this page.
 * @property itemFontFamily Optional item font family override for item rows/boxes on this page.
 * @property itemFontSize Optional item font size override for item rows/boxes on this page.
 * @property pageWidth Optional page width override in millimeters.
 * @property pageHeight Optional page height override in millimeters.
 * @property title Optional page title text override for this page inside the border.
 * @property titleFontFamily Optional title font family override for this page.
 * @property titleFontSize Optional title font size override for this page.
 * @property header Optional header text override for this page above the border.
 * @property subtitle Optional subtitle text override for this page.
 * @property sectionTitle Optional section title text override for this page.
 * @property sectionIntro Optional introductory narrative paragraph override before stamp items.
 * @property sectionSummary Optional technical details summary paragraph override after stamp items.
 * @property footnote Optional footnote text override anchored inside bottom border.
 * @property pageFooter Optional running footer override below bottom border.
 * @property titleTopOffset Optional spacing override above title in millimeters.
 * @property titleSpacing Optional vertical spacing override below title in millimeters.
 * @property subtitleSpacing Optional vertical spacing override below subtitle in millimeters.
 * @property sectionTitleSpacing Optional vertical spacing override below section title in millimeters.
 * @property sectionIntroSpacing Optional vertical spacing override below section intro in millimeters.
 * @property sectionSummarySpacing Optional vertical spacing override below section summary in millimeters.
 * @property footnoteBottomOffset Optional inset spacing override for footnote from bottom border in millimeters.
 * @property searchQuery Optional free-text search filter query for this page.
 * @property sortQuery Optional sort order query clause for items on this page.
 * @property layoutHint Optional layout hint (e.g. "3, 4, 3", "max:3", "balanced", "pyramid") for items on this page.
 * @property groupBySize Whether to break rows whenever stamp dimensions change on this page.
 * @property showCatalogCode Whether to display catalog references below stamp items on this page (defaults to true).
 * @property showIssueYear Whether to display issue years below stamp items on this page (defaults to true).
 */
data class PageModel(
    val id: String,
    val pageSetId: String,
    val sequence: Long,
    val name: String?,
    val setId: String? = null,
    val filterId: String? = null,
    val datasetId: String? = filterId,
    val templateFilename: String? = null,
    val rowSpacing: Double? = null,
    val colSpacing: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val itemFontFamily: String? = null,
    val itemFontSize: Double? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val title: String? = null,
    val titleFontFamily: String? = null,
    val titleFontSize: Double? = null,
    val header: String? = null,
    val subtitle: String? = null,
    val sectionTitle: String? = null,
    val sectionIntro: String? = null,
    val sectionSummary: String? = null,
    val footnote: String? = null,
    val pageFooter: String? = null,
    val titleTopOffset: Double? = null,
    val titleSpacing: Double? = null,
    val subtitleSpacing: Double? = null,
    val sectionTitleSpacing: Double? = null,
    val sectionIntroSpacing: Double? = null,
    val sectionSummarySpacing: Double? = null,
    val footnoteBottomOffset: Double? = null,
    val searchQuery: String? = null,
    val sortQuery: String? = null,
    val layoutHint: String? = null,
    val groupBySize: Boolean = false,
    val showCatalogCode: Boolean = true,
    val showIssueYear: Boolean = true,
) {
    val titleFont: String?
        get() = titleFontFamily

    /**
     * Creates a subsequent continuation page inheriting layout, styling, and selection context.
     *
     * @param nextSequence Sequence number for the continuation page.
     * @param id Optional explicit identifier (generates a UUID by default).
     * @param layoutHintOverride Optional override for the layout hint.
     * @return A new [PageModel] continuation instance.
     */
    fun createContinuationPage(
        nextSequence: Long,
        id: String = "page_" + org.edranor.omnix.core.utils.generateUuidString(),
        layoutHintOverride: String? = null,
    ): PageModel {
        val inheritedTitle =
            title?.let { t ->
                if (t.isNotBlank() && !t.endsWith("(continued)") && !t.endsWith("(cont.)")) "$t (continued)" else t
            }
        val inheritedSectionTitle =
            sectionTitle?.let { st ->
                if (st.isNotBlank() && !st.endsWith("(continued)") && !st.endsWith("(cont.)")) "$st (continued)" else st
            }
        return copy(
            id = id,
            sequence = nextSequence,
            name = "Page $nextSequence",
            title = inheritedTitle,
            sectionTitle = inheritedSectionTitle,
            sectionIntro = null,
            sectionSummary = null,
            layoutHint = layoutHintOverride ?: layoutHint,
        )
    }
}

/**
 * Visual element types supported on printable album pages.
 */
enum class PageElementType {
    ITEM,
    TEXT,
    PARAGRAPH,
    IMAGE,
    SPACER,
    VSPACER,
    LINE_BREAK,
    ;

    companion object {
        /**
         * Resolves a [PageElementType] from a string name, handling casing and aliases.
         * Falls back to [ITEM] for unknown, null, or blank types.
         */
        fun fromString(value: String?): PageElementType {
            if (value.isNullOrBlank()) return ITEM
            return when (value.trim().uppercase()) {
                "ITEM" -> ITEM
                "TEXT" -> TEXT
                "PARAGRAPH", "TEXT_AREA", "TEXT_BLOCK" -> PARAGRAPH
                "IMAGE", "IMG", "PICTURE" -> IMAGE
                "SPACER" -> SPACER
                "VSPACER", "VERTICAL_SPACER", "V_SPACER" -> VSPACER
                "LINE_BREAK", "LINEBREAK" -> LINE_BREAK
                else -> ITEM
            }
        }
    }
}

/**
 * Text and row justification alignments for album page elements.
 *
 * @property code Database storage and template serialization code.
 */
enum class PageElementAlignment(val code: String) {
    LEFT("LEFT"),
    CENTER("CENTER"),
    RIGHT("RIGHT"),
    JUSTIFY("JUSTIFY"),
    FIXED_SPACING("FS"),
    EQUAL_SPACING("ES"),
    LEFT_SPACING("LS"),
    ;

    companion object {
        /**
         * Resolves a [PageElementAlignment] from a string code or name, handling casing and aliases.
         */
        fun fromString(value: String?): PageElementAlignment? {
            if (value.isNullOrBlank()) return null
            return when (value.trim().uppercase()) {
                "LEFT", "L" -> LEFT
                "CENTER", "CENTRE", "C" -> CENTER
                "RIGHT", "R" -> RIGHT
                "JUSTIFY", "JUSTIFIED", "J" -> JUSTIFY
                "FS", "FIXED", "FIXED_SPACING", "FULL_SPACING" -> FIXED_SPACING
                "ES", "EQUAL", "EQUAL_SPACING" -> EQUAL_SPACING
                "LS", "LEFT_SPACING" -> LEFT_SPACING
                else -> null
            }
        }
    }
}

/**
 * Domain representation of a visual element placed on a printable album page.
 *
 * @property id Unique identifier of the page element.
 * @property pageId ID of the parent page.
 * @property sequence Ordering sequence of the element on the page.
 * @property elementType Type of element ([PageElementType]).
 * @property referenceItemId Optional ID of the catalog reference item depicted.
 * @property width Element width in millimeters.
 * @property height Element height or vertical spacing in millimeters.
 * @property textContent Text content if this element displays text.
 * @property textAlignment Alignment of text or row justification ([PageElementAlignment]).
 * @property hPosition Explicit horizontal coordinate offset in millimeters.
 * @property vPosition Explicit vertical coordinate offset in millimeters.
 * @property padding Left or block padding in millimeters.
 * @property vspace Vertical space below the element in millimeters.
 * @property rightPadding Right padding in millimeters.
 * @property fontFamily Optional font family for text elements.
 * @property fontSize Optional font size for text elements.
 * @property referenceTitle Cached title of the referenced catalog item.
 * @property referenceYear Cached year of the referenced catalog item.
 * @property referenceDate Cached issue date of the referenced catalog item.
 * @property referenceFaceValue Cached face value of the referenced catalog item.
 * @property referenceCountryName Cached country name of the referenced catalog item.
 * @property referenceImagePath Cached primary image path.
 * @property imagePath Path to the image file or database URI (`db://image/{id}`).
 * @property imageCaption Optional caption to display below the image.
 * @property showBorder Whether to draw a frame/border around the image (defaults to false).
 */
data class PageElementModel(
    val id: String,
    val pageId: String,
    val sequence: Long,
    val elementType: PageElementType,
    val referenceItemId: String? = null,
    val width: Double? = null,
    val height: Double? = null,
    val textContent: String? = null,
    val textAlignment: PageElementAlignment? = null,
    val hPosition: Double? = null,
    val vPosition: Double? = null,
    val padding: Double? = null,
    val vspace: Double? = null,
    val rightPadding: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val referenceTitle: String? = null,
    val referenceYear: Long? = null,
    val referenceDate: String? = null,
    val referenceFaceValue: String? = null,
    val referenceCountryName: String? = null,
    val referenceImagePath: String? = null,
    val imagePath: String? = null,
    val imageCaption: String? = null,
    val showBorder: Boolean = false,
) {
    /**
     * Secondary constructor accepting string representations for [elementType] and [textAlignment].
     */
    constructor(
        id: String,
        pageId: String,
        sequence: Long,
        elementType: String,
        referenceItemId: String? = null,
        width: Double? = null,
        height: Double? = null,
        textContent: String? = null,
        textAlignment: String? = null,
        hPosition: Double? = null,
        vPosition: Double? = null,
        padding: Double? = null,
        vspace: Double? = null,
        rightPadding: Double? = null,
        fontFamily: String? = null,
        fontSize: Double? = null,
        referenceTitle: String? = null,
        referenceYear: Long? = null,
        referenceDate: String? = null,
        referenceFaceValue: String? = null,
        referenceCountryName: String? = null,
        referenceImagePath: String? = null,
        imagePath: String? = null,
        imageCaption: String? = null,
        showBorder: Boolean = false,
    ) : this(
        id = id,
        pageId = pageId,
        sequence = sequence,
        elementType = PageElementType.fromString(elementType),
        referenceItemId = referenceItemId,
        width = width,
        height = height,
        textContent = textContent,
        textAlignment = PageElementAlignment.fromString(textAlignment),
        hPosition = hPosition,
        vPosition = vPosition,
        padding = padding,
        vspace = vspace,
        rightPadding = rightPadding,
        fontFamily = fontFamily,
        fontSize = fontSize,
        referenceTitle = referenceTitle,
        referenceYear = referenceYear,
        referenceDate = referenceDate,
        referenceFaceValue = referenceFaceValue,
        referenceCountryName = referenceCountryName,
        referenceImagePath = referenceImagePath,
        imagePath = imagePath,
        imageCaption = imageCaption,
        showBorder = showBorder,
    )

    /**
     * Whether this element is a paragraph with a side-by-side attached image.
     */
    val hasInlineImage: Boolean
        get() = elementType == PageElementType.PARAGRAPH && !imagePath.isNullOrBlank()

    /**
     * Whether the inline image should be displayed on the right of the paragraph text.
     */
    val isImageOnRight: Boolean
        get() = (hPosition ?: 0.0) >= 0.5

    /**
     * Whether the inline image should be displayed on the left of the paragraph text.
     */
    val isImageOnLeft: Boolean
        get() = !isImageOnRight
}
