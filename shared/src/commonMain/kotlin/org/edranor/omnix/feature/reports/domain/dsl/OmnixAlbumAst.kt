@file:Suppress("UndocumentedPublicClass", "UndocumentedPublicFunction", "LongMethod")

package org.edranor.omnix.feature.reports.domain.dsl

import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont

/**
 * Canonical Abstract Syntax Tree for an Omnix album document.
 *
 * Produced by [OmnixAstBuilder] (`OmnixDslParser`) and consumed by:
 * - `DirectPdfGenerator` (native PDF generation across JVM, Android, and iOS)
 * - [AlbumEasyAstEmitter] (AlbumEasy 4.x `.txt` export)
 * - `PageVisualPreview` (live Compose visual preview)
 */
data class OmnixAlbumAst(
    val title: String = "",
    val author: String = "Omnix",
    val customFonts: List<AlbumEasyCustomFont> = emptyList(),
    val defaultPageConfig: AstPageConfig = AstPageConfig(),
    val pages: List<AstPage> = emptyList(),
    val warnings: List<String> = emptyList(),
)

enum class FontStyleSpec(val dslName: String) {
    NORMAL("normal"),
    BOLD("bold"),
    ITALIC("italic"),
    BOLD_ITALIC("bold_italic"),
    ;

    companion object {
        fun fromString(value: String?): FontStyleSpec =
            when (value?.trim()?.lowercase()?.replace('-', '_')?.replace(' ', '_')) {
                "bold", "b" -> BOLD
                "italic", "i", "oblique" -> ITALIC
                "bold_italic", "bolditalic", "italic_bold", "bi", "ib" -> BOLD_ITALIC
                else -> NORMAL
            }
    }
}

/**
 * Partial font value produced by `font(...)`, `p.font`, or `el.font` during DSL evaluation.
 * Omitted fields are null and inherit from the enclosing scope's [AstFontSpec] via [resolveAgainst].
 */
data class DslFontValue(
    val family: String? = null,
    val sizePt: Double? = null,
    val style: FontStyleSpec? = null,
    val charSpacingMm: Double? = null,
    val lineLeadingMm: Double? = null,
) {
    fun resolveAgainst(base: AstFontSpec): AstFontSpec =
        AstFontSpec(
            family = family ?: base.family,
            sizePt = sizePt ?: base.sizePt,
            style = style ?: base.style,
            charSpacingMm = charSpacingMm ?: base.charSpacingMm,
            lineLeadingMm = lineLeadingMm ?: base.lineLeadingMm,
        )

    companion object {
        /**
         * Parses a clean font family/style string (e.g. `"Helvetica"`, `"Times Bold"`, `"Courier Italic"`)
         * or legacy AlbumEasy 2-3 letter code (`"HN"`, `"TB"`, `"CBI"`, etc.) into a [DslFontValue].
         */
        fun fromFamilyAndSize(
            rawFamily: String?,
            sizePt: Double? = null,
            explicitStyle: String? = null,
            charSpacingMm: Double? = null,
            lineLeadingMm: Double? = null,
        ): DslFontValue {
            val trimmed = rawFamily?.trim()?.takeIf { it.isNotEmpty() }
            var normalizedFamily: String? = null
            var inferredStyle: FontStyleSpec? = null

            if (trimmed != null) {
                when (trimmed.uppercase()) {
                    "HN" -> {
                        normalizedFamily = "Helvetica"
                        inferredStyle = FontStyleSpec.NORMAL
                    }
                    "HB" -> {
                        normalizedFamily = "Helvetica"
                        inferredStyle = FontStyleSpec.BOLD
                    }
                    "HI" -> {
                        normalizedFamily = "Helvetica"
                        inferredStyle = FontStyleSpec.ITALIC
                    }
                    "HBI" -> {
                        normalizedFamily = "Helvetica"
                        inferredStyle = FontStyleSpec.BOLD_ITALIC
                    }
                    "TN" -> {
                        normalizedFamily = "Times"
                        inferredStyle = FontStyleSpec.NORMAL
                    }
                    "TB" -> {
                        normalizedFamily = "Times"
                        inferredStyle = FontStyleSpec.BOLD
                    }
                    "TI" -> {
                        normalizedFamily = "Times"
                        inferredStyle = FontStyleSpec.ITALIC
                    }
                    "TBI" -> {
                        normalizedFamily = "Times"
                        inferredStyle = FontStyleSpec.BOLD_ITALIC
                    }
                    "CN" -> {
                        normalizedFamily = "Courier"
                        inferredStyle = FontStyleSpec.NORMAL
                    }
                    "CB" -> {
                        normalizedFamily = "Courier"
                        inferredStyle = FontStyleSpec.BOLD
                    }
                    "CI" -> {
                        normalizedFamily = "Courier"
                        inferredStyle = FontStyleSpec.ITALIC
                    }
                    "CBI" -> {
                        normalizedFamily = "Courier"
                        inferredStyle = FontStyleSpec.BOLD_ITALIC
                    }
                    else -> {
                        val lower = trimmed.lowercase()
                        when {
                            lower.endsWith(" bold italic") || lower.endsWith(" bold_italic") -> {
                                normalizedFamily = trimmed.dropLast(" bold italic".length).trim()
                                inferredStyle = FontStyleSpec.BOLD_ITALIC
                            }
                            lower.endsWith(" bold") -> {
                                normalizedFamily = trimmed.dropLast(" bold".length).trim()
                                inferredStyle = FontStyleSpec.BOLD
                            }
                            lower.endsWith(" italic") -> {
                                normalizedFamily = trimmed.dropLast(" italic".length).trim()
                                inferredStyle = FontStyleSpec.ITALIC
                            }
                            lower.endsWith(" regular") -> {
                                normalizedFamily = trimmed.dropLast(" regular".length).trim()
                                inferredStyle = FontStyleSpec.NORMAL
                            }
                            lower.endsWith(" normal") -> {
                                normalizedFamily = trimmed.dropLast(" normal".length).trim()
                                inferredStyle = FontStyleSpec.NORMAL
                            }
                            else -> {
                                normalizedFamily = trimmed
                            }
                        }
                        when (normalizedFamily?.lowercase()) {
                            "helvetica" -> normalizedFamily = "Helvetica"
                            "times", "times new roman" -> normalizedFamily = "Times"
                            "courier", "courier new" -> normalizedFamily = "Courier"
                            "caladea", "cambria" -> normalizedFamily = "Caladea"
                            "carlito", "calibri" -> normalizedFamily = "Carlito"
                            "pagella", "palatino", "palatino linotype", "tex gyre pagella", "texgyre pagella" -> normalizedFamily = "Pagella"
                            "bonum", "bookman", "bookman old style", "tex gyre bonum", "texgyre bonum" -> normalizedFamily = "Bonum"
                            "garamond", "eb garamond", "ebgaramond", "urw garamond", "urw garamond no. 8", "urw garamond 8", "utf garamond-8" -> normalizedFamily = "Garamond"
                        }
                    }
                }
            }

            val resolvedStyle =
                if (!explicitStyle.isNullOrBlank()) {
                    FontStyleSpec.fromString(explicitStyle)
                } else {
                    inferredStyle
                }

            return DslFontValue(
                family = normalizedFamily,
                sizePt = sizePt,
                style = resolvedStyle,
                charSpacingMm = charSpacingMm,
                lineLeadingMm = lineLeadingMm,
            )
        }
    }
}

data class AstFontSpec(
    val family: String = "Helvetica",
    val sizePt: Double = 10.0,
    val style: FontStyleSpec = FontStyleSpec.NORMAL,
    val charSpacingMm: Double = 0.0,
    val lineLeadingMm: Double = 0.0,
) {
    fun toDslFontValue(): DslFontValue =
        DslFontValue(
            family = family,
            sizePt = sizePt,
            style = style,
            charSpacingMm = charSpacingMm,
            lineLeadingMm = lineLeadingMm,
        )
}

data class AstPaddingSpec(
    val leftMm: Double = 0.0,
    val rightMm: Double = 0.0,
    val topMm: Double = 0.0,
    val bottomMm: Double = 0.0,
) {
    constructor(allMm: Double) : this(allMm, allMm, allMm, allMm)
    constructor(horizontalMm: Double, verticalMm: Double) : this(horizontalMm, horizontalMm, verticalMm, verticalMm)
}

enum class RowAlignmentMode(val dslName: String) {
    FIXED("fixed"),
    EQUAL("equal"),
    JUSTIFY("justify"),
    LEFT("left"),
    RIGHT("right"),
    ;

    companion object {
        fun fromString(value: String?): RowAlignmentMode =
            when (value?.trim()?.lowercase()) {
                "fixed", "fs" -> FIXED
                "equal", "es" -> EQUAL
                "justify", "js" -> JUSTIFY
                "left", "ls" -> LEFT
                "right", "rs" -> RIGHT
                else -> FIXED
            }
    }
}

enum class RowVerticalAlign(val dslName: String) {
    BOTTOM("bottom"),
    MIDDLE("middle"),
    TOP("top"),
    ;

    companion object {
        fun fromString(value: String?): RowVerticalAlign =
            when (value?.trim()?.lowercase()) {
                "top", "t" -> TOP
                "middle", "center", "centre", "m", "c" -> MIDDLE
                else -> BOTTOM
            }
    }
}

enum class TextBlockAlign(val dslName: String) {
    LEFT("left"),
    CENTER("center"),
    RIGHT("right"),
    JUSTIFY("justify"),
    INNER("inner"),
    OUTER("outer"),
    ;

    companion object {
        fun fromString(
            value: String?,
            default: TextBlockAlign = CENTER,
        ): TextBlockAlign =
            when (value?.trim()?.lowercase()) {
                "left", "l", "ls" -> LEFT
                "center", "centre", "c", "fs", "es" -> CENTER
                "right", "r", "rs" -> RIGHT
                "justify", "j", "js" -> JUSTIFY
                "inner", "l_r" -> INNER
                "outer", "r_l" -> OUTER
                else -> default
            }
    }
}

enum class RunningBandPosition(val dslName: String) {
    ABOVE_BORDER("above_border"),
    BELOW_BORDER("below_border"),
    INSIDE_BORDER("inside_border"),
    ;

    companion object {
        fun fromString(
            value: String?,
            default: RunningBandPosition = ABOVE_BORDER,
        ): RunningBandPosition =
            when (value?.trim()?.lowercase()) {
                "above_border", "above", "outside" -> ABOVE_BORDER
                "below_border", "below" -> BELOW_BORDER
                "inside_border", "inside" -> INSIDE_BORDER
                else -> default
            }
    }
}

enum class BorderLineStyle(val dslName: String) {
    SOLID("solid"),
    NONE("none"),
    DOTTED("dotted"),
    DASHED("dashed"),
    DOT_DASH("dot_dash"),
    DOUBLE("double"),
    CORNER("corner"),
    SIDES("sides"),
    ;

    companion object {
        fun fromString(value: String?): BorderLineStyle =
            when (value?.trim()?.lowercase()?.replace('-', '_')) {
                "none", "blank", "hidden" -> NONE
                "dotted", "dot" -> DOTTED
                "dashed", "dash" -> DASHED
                "dot_dash", "dotdash" -> DOT_DASH
                "double" -> DOUBLE
                "corner", "corners" -> CORNER
                "sides", "side" -> SIDES
                else -> SOLID
            }
    }
}

enum class ItemBoxShape(val dslName: String) {
    RECTANGLE("rectangle"),
    OVAL("oval"),
    TRIANGLE("triangle"),
    INVERTED_TRIANGLE("inverted_triangle"),
    DIAMOND("diamond"),
    HEXAGON("hexagon"),
    OCTAGON("octagon"),
    ;

    companion object {
        fun fromString(value: String?): ItemBoxShape =
            when (value?.trim()?.lowercase()?.replace('-', '_')?.replace(' ', '_')) {
                "oval", "ellipse", "circle" -> OVAL
                "triangle" -> TRIANGLE
                "inverted_triangle", "triangle_inverted", "inv_triangle" -> INVERTED_TRIANGLE
                "diamond" -> DIAMOND
                "hexagon" -> HEXAGON
                "octagon" -> OCTAGON
                else -> RECTANGLE
            }
    }
}

sealed interface BoxWidthSpec {
    data object FitContent : BoxWidthSpec

    data object FullWidth : BoxWidthSpec

    data class FixedMm(val widthMm: Double) : BoxWidthSpec
}

data class AstBorderSpec(
    val outerThicknessMm: Double = 0.5,
    val innerThicknessMm: Double = 0.1,
    val thirdThicknessMm: Double = 0.0,
    val lineSpacingMm: Double = 1.0,
    val padding: AstPaddingSpec = AstPaddingSpec(0.0),
    val color: String = "black",
    val enabled: Boolean = true,
)

data class AstCropMarksSpec(
    val enabled: Boolean = true,
    val lengthMm: Double = 5.0,
    val offsetMm: Double = 2.0,
    val thicknessMm: Double = 0.1,
)

data class AstRunningBandSpec(
    val leftText: String = "",
    val centerText: String = "",
    val rightText: String = "",
    val innerText: String = "",
    val outerText: String = "",
    val position: RunningBandPosition = RunningBandPosition.ABOVE_BORDER,
    val font: AstFontSpec = AstFontSpec(family = "Times", sizePt = 16.0, style = FontStyleSpec.BOLD),
    val offsetMm: Double = 8.0,
    val topOffsetMm: Double = 0.0,
    val startPageNumber: Int = 1,
    val dateFormat: String = "yyyy-MM-dd",
    val color: String = "black",
    val boxBorderThicknessMm: Double = 0.0,
    val boxBorderStyle: BorderLineStyle = BorderLineStyle.SOLID,
    val boxWidth: BoxWidthSpec = BoxWidthSpec.FitContent,
    val boxPadding: AstPaddingSpec = AstPaddingSpec(2.0),
    val boxCornerRadiusMm: Double = 0.0,
    val boxBorderColor: String = "black",
    val boxBackgroundColor: String = "transparent",
    val enabled: Boolean = true,
) {
    val hasAnyText: Boolean
        get() =
            leftText.isNotEmpty() ||
                centerText.isNotEmpty() ||
                rightText.isNotEmpty() ||
                innerText.isNotEmpty() ||
                outerText.isNotEmpty()
}

data class AstMarginTextSpec(
    val text: String,
    val font: AstFontSpec = AstFontSpec(family = "Helvetica", sizePt = 8.0),
    // left, right, inner, outer
    val side: String = "left",
    val offsetMm: Double = 3.0,
    val enabled: Boolean = true,
)

data class AstQuadrilleSpec(
    val horizontalGridMm: Double = 10.0,
    val verticalGridMm: Double = 10.0,
    val thicknessMm: Double = 0.05,
    val align: String = "center",
    val offsetMm: Double = 2.0,
    val color: String = "#CCCCCC",
    val enabled: Boolean = true,
)

data class AstBackgroundImageSpec(
    val path: String,
    val scale: Double = 1.0,
    val xOffsetMm: Double = 0.0,
    val yOffsetMm: Double = 0.0,
    val enabled: Boolean = true,
)

data class AstItemStyle(
    val mountBorderMm: Double = 0.0,
    // "black" or "transparent"
    val mountColor: String = "black",
    val borderThicknessMm: Double = 0.25,
    val borderStyle: BorderLineStyle = BorderLineStyle.SOLID,
    val innerBorderHorizontalMm: Double = 0.0,
    val innerBorderVerticalMm: Double = 0.0,
    val innerBorderThicknessMm: Double = 0.1,
    val backgroundColor: String = "transparent",
    val borderColor: String = "black",
    val textColor: String = "black",
    val insideFont: AstFontSpec? = null,
    val insideColor: String? = null,
    val insideAlign: TextBlockAlign = TextBlockAlign.CENTER,
    val footerFont: AstFontSpec? = null,
    val footerColor: String? = null,
    val footerAlign: TextBlockAlign = TextBlockAlign.CENTER,
    val headingFont: AstFontSpec? = null,
    val headingColor: String = "black",
    val headingOffsetMm: Double = 2.0,
    val footerOffsetMm: Double = 1.4,
    val sizeAdjustMm: Double = 0.0,
    val imagePadding: AstPaddingSpec = AstPaddingSpec(0.0),
    val imageStretch: Boolean = false,
    val imageGreyscale: Boolean = false,
    val mirrorEvenPages: Boolean = false,
)

data class AstItemHeading(
    val text: String = "",
    val align: TextBlockAlign = TextBlockAlign.CENTER,
    val font: AstFontSpec? = null,
    val offsetMm: Double = 0.0,
    val spanCount: Int = 1,
    val color: String = "black",
)

data class AstPageConfig(
    val widthMm: Double = 215.9,
    val heightMm: Double = 279.4,
    val leftMarginMm: Double = 25.0,
    val rightMarginMm: Double = 15.0,
    val topMarginMm: Double = 15.0,
    val bottomMarginMm: Double = 15.0,
    val mirrorMargins: Boolean = false,
    val horizontalSpacingMm: Double = 5.0,
    val verticalSpacingMm: Double = 5.0,
    val defaultFont: AstFontSpec = AstFontSpec(),
    val defaultItemFont: AstFontSpec? = null,
    val pageBorder: AstBorderSpec? = AstBorderSpec(),
    val cropMarks: AstCropMarksSpec? = null,
    val aboveBorderHeader: AstRunningBandSpec? = null,
    val insideBorderHeader: AstRunningBandSpec? = null,
    val insideBorderSubtitle: AstRunningBandSpec? = null,
    val insideBorderSectionTitle: AstRunningBandSpec? = null,
    val footer: AstRunningBandSpec? = null,
    val footnote: AstRunningBandSpec? = null,
    val pageFooter: AstRunningBandSpec? = null,
    val titleTopOffset: Double = 6.0,
    val titleSpacing: Double = 3.0,
    val subtitleSpacing: Double = 3.0,
    val sectionTitleSpacing: Double = 3.0,
    val sectionIntroSpacing: Double = 6.0,
    val sectionSummarySpacing: Double = 6.0,
    val footnoteBottomOffset: Double = 4.0,
    val marginTexts: List<AstMarginTextSpec> = emptyList(),
    val quadrille: AstQuadrilleSpec? = null,
    val backgroundImage: AstBackgroundImageSpec? = null,
    val backgroundColor: String = "white",
    val textColor: String = "black",
    val ruleColor: String = "black",
    val defaultItemStyle: AstItemStyle = AstItemStyle(),
) {
    val insideBorderTitle: AstRunningBandSpec?
        get() = insideBorderHeader

    val effectiveItemFont: AstFontSpec
        get() = defaultItemFont ?: defaultFont
}

data class AstPage(
    // 1-based
    val pageIndex: Int,
    val elementId: String? = null,
    val config: AstPageConfig,
    val nodes: List<AstPageNode> = emptyList(),
)

sealed interface AstPageNode {
    val elementId: String?

    data class ItemRow(
        override val elementId: String? = null,
        val align: RowAlignmentMode = RowAlignmentMode.FIXED,
        val valign: RowVerticalAlign = RowVerticalAlign.BOTTOM,
        val font: AstFontSpec,
        val borderThicknessMm: Double,
        val horizontalSpacingMm: Double,
        val verticalSpacingMm: Double,
        val indentMm: Double = 0.0,
        val items: List<AstRowItem>,
    ) : AstPageNode

    data class TextBlock(
        override val elementId: String? = null,
        val text: String,
        val isParagraph: Boolean,
        val font: AstFontSpec,
        val align: TextBlockAlign,
        val leftIndentMm: Double = 0.0,
        val rightIndentMm: Double = 0.0,
        val vspaceMm: Double = 0.0,
        val color: String = "black",
        val boxBorderThicknessMm: Double = 0.0,
        val boxBorderStyle: BorderLineStyle = BorderLineStyle.SOLID,
        val boxWidth: BoxWidthSpec = if (isParagraph) BoxWidthSpec.FullWidth else BoxWidthSpec.FitContent,
        val boxPadding: AstPaddingSpec = if (isParagraph) AstPaddingSpec(2.5) else AstPaddingSpec(2.0),
        val boxCornerRadiusMm: Double = 0.0,
        val boxBorderColor: String = "black",
        val boxBackgroundColor: String = "transparent",
    ) : AstPageNode

    data class VerticalSpace(
        override val elementId: String? = null,
        val heightMm: Double,
    ) : AstPageNode

    data class HorizontalRule(
        override val elementId: String? = null,
        val thicknessMm: Double = 0.25,
        val vspaceMm: Double = 3.0,
        val leftIndentMm: Double = 0.0,
        val rightIndentMm: Double = 0.0,
        val color: String = "black",
    ) : AstPageNode

    data class MultiColumnSection(
        override val elementId: String? = null,
        val columnWidthsMm: List<Double>,
        val gapMm: Double,
        val columns: List<List<AstPageNode>>,
    ) : AstPageNode
}

sealed interface AstRowItem {
    val elementId: String?
    val widthMm: Double
    val heightMm: Double

    data class ItemBox(
        override val elementId: String? = null,
        val referenceItemId: String? = null,
        val itemWidthMm: Double,
        val itemHeightMm: Double,
        val mountBorderMm: Double = 0.0,
        override val widthMm: Double = itemWidthMm + 2.0 * mountBorderMm,
        override val heightMm: Double = itemHeightMm + 2.0 * mountBorderMm,
        val shape: ItemBoxShape = ItemBoxShape.RECTANGLE,
        val insideText: String = "",
        val footerLeftText: String = "",
        val footerCenterText: String = "",
        val footerRightText: String = "",
        val heading: AstItemHeading? = null,
        val style: AstItemStyle = AstItemStyle(),
        val apexMm: Double = 0.0,
        val cornerMm: Double = 0.0,
        val path: String? = null,
        val showFrame: Boolean = true,
    ) : AstRowItem

    data class SpacerBox(
        override val elementId: String? = null,
        override val widthMm: Double,
        override val heightMm: Double = 0.1,
    ) : AstRowItem
}
