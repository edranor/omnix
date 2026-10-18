@file:Suppress(
    "UndocumentedPublicClass",
    "UndocumentedPublicFunction",
    "LongMethod",
    "LargeClass",
    "CyclomaticComplexMethod",
    "NestedBlockDepth",
    "ComplexCondition",
    "ThrowsCount",
)

package org.edranor.omnix.feature.reports.domain.dsl

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

class OmnixDslException(
    message: String,
    val line: Int? = null,
) : IllegalArgumentException(if (line != null) "Line $line: $message" else message)

/**
 * Scope wrapper for `page_set` in the Omnix Page DSL.
 */
data class DslPageSetObject(
    val name: String,
    val title: String,
    val subtitle: String = "",
    val header: String,
    val width: Double,
    val height: Double,
    val leftMargin: Double,
    val rightMargin: Double,
    val topMargin: Double,
    val bottomMargin: Double,
    val horizontalSpacing: Double,
    val verticalSpacing: Double,
    val mountBorder: Double,
    val mountColor: String,
    val headerFont: AstFontSpec,
    val titleFont: AstFontSpec = AstFontSpec(family = "Times", sizePt = 20.0, style = FontStyleSpec.BOLD),
    val subtitleFont: AstFontSpec = AstFontSpec(family = "Times", sizePt = 14.0, style = FontStyleSpec.NORMAL),
    val sectionTitleFont: AstFontSpec = AstFontSpec(family = "Times", sizePt = 12.0, style = FontStyleSpec.NORMAL),
    val pageFont: AstFontSpec = AstFontSpec(family = "Helvetica", sizePt = 10.0),
    val itemFont: AstFontSpec = AstFontSpec(family = "Helvetica", sizePt = 8.0),
    val footnote: String = "",
    val pageFooter: String = "",
    val headerAlign: String = "center",
    val pageFooterAlign: String = "center",
    val titleTopOffset: Double = 6.0,
    val titleSpacing: Double = 3.0,
    val subtitleSpacing: Double = 3.0,
    val sectionTitleSpacing: Double = 3.0,
    val sectionIntroSpacing: Double = 6.0,
    val sectionSummarySpacing: Double = 6.0,
    val footnoteBottomOffset: Double = 4.0,
    val pages: List<DslPageObject>,
) {
    val pageCount: Int get() = pages.size

    fun getProperty(name: String): Any? =
        when (name) {
            "name" -> this.name
            "title" -> this.title
            "subtitle" -> this.subtitle
            "header" -> header
            "footnote" -> footnote
            "page_footer" -> pageFooter
            "header_align" -> headerAlign
            "page_footer_align" -> pageFooterAlign
            "title_top_offset" -> titleTopOffset
            "title_spacing" -> titleSpacing
            "subtitle_spacing" -> subtitleSpacing
            "section_title_spacing" -> sectionTitleSpacing
            "section_intro_spacing" -> sectionIntroSpacing
            "section_summary_spacing" -> sectionSummarySpacing
            "footnote_bottom_offset" -> footnoteBottomOffset
            "width", "page_width" -> width
            "height", "page_height" -> height
            "left_margin" -> leftMargin
            "right_margin" -> rightMargin
            "top_margin" -> topMargin
            "bottom_margin" -> bottomMargin
            "horizontal_spacing", "h_spacing" -> horizontalSpacing
            "vertical_spacing", "v_spacing" -> verticalSpacing
            "mount_border" -> mountBorder
            "mount_color" -> mountColor
            "header_font" -> headerFont
            "title_font" -> titleFont
            "subtitle_font" -> subtitleFont
            "section_title_font" -> sectionTitleFont
            "page_font", "font" -> pageFont
            "item_font" -> itemFont
            "pages" -> pages
            "page_count" -> pageCount
            else -> null
        }
}

/**
 * Scope wrapper for `p` in `for p in page_set.pages`.
 */
data class DslPageObject(
    val id: String,
    val name: String,
    val title: String? = null,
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
    val number: Int,
    val width: Double?,
    val height: Double?,
    val horizontalSpacing: Double?,
    val verticalSpacing: Double?,
    val font: DslFontValue?,
    val titleFont: DslFontValue? = null,
    val itemFont: DslFontValue? = null,
    val showCatalogCode: Boolean = true,
    val showIssueYear: Boolean = true,
    val elements: List<DslElementObject>,
) {
    fun getProperty(prop: String): Any? =
        when (prop) {
            "id" -> id
            "name" -> name
            "title" -> title ?: ""
            "header" -> header
            "subtitle" -> subtitle
            "section_title" -> sectionTitle
            "section_intro" -> sectionIntro
            "section_summary" -> sectionSummary
            "footnote" -> footnote
            "page_footer" -> pageFooter
            "title_top_offset" -> titleTopOffset
            "title_spacing" -> titleSpacing
            "subtitle_spacing" -> subtitleSpacing
            "section_title_spacing" -> sectionTitleSpacing
            "section_intro_spacing" -> sectionIntroSpacing
            "section_summary_spacing" -> sectionSummarySpacing
            "footnote_bottom_offset" -> footnoteBottomOffset
            "number", "sequence" -> number
            "width", "page_width" -> width
            "height", "page_height" -> height
            "horizontal_spacing", "col_spacing", "h_spacing" -> horizontalSpacing
            "vertical_spacing", "row_spacing", "v_spacing" -> verticalSpacing
            "title_font" -> titleFont
            "font", "page_font" -> font
            "item_font" -> itemFont
            "show_catalog_code" -> showCatalogCode
            "show_issue_year" -> showIssueYear
            "elements" -> elements
            else -> null
        }

    fun toSpreadParameters(): Map<String, Any?> =
        buildMap {
            put("id", id)
            if (title != null) put("title", title)
            if (header != null) put("header", header)
            if (subtitle != null) put("subtitle", subtitle)
            if (sectionTitle != null) put("section_title", sectionTitle)
            if (sectionIntro != null) put("section_intro", sectionIntro)
            if (sectionSummary != null) put("section_summary", sectionSummary)
            if (footnote != null) put("footnote", footnote)
            if (pageFooter != null) put("page_footer", pageFooter)
            if (titleTopOffset != null) put("title_top_offset", titleTopOffset)
            if (titleSpacing != null) put("title_spacing", titleSpacing)
            if (subtitleSpacing != null) put("subtitle_spacing", subtitleSpacing)
            if (sectionTitleSpacing != null) put("section_title_spacing", sectionTitleSpacing)
            if (sectionIntroSpacing != null) put("section_intro_spacing", sectionIntroSpacing)
            if (sectionSummarySpacing != null) put("section_summary_spacing", sectionSummarySpacing)
            if (footnoteBottomOffset != null) put("footnote_bottom_offset", footnoteBottomOffset)
            if (width != null) put("width", width)
            if (height != null) put("height", height)
            if (horizontalSpacing != null) put("horizontal_spacing", horizontalSpacing)
            if (verticalSpacing != null) put("vertical_spacing", verticalSpacing)
            if (titleFont != null) put("title_font", titleFont)
            if (font != null) put("font", font)
            if (itemFont != null) put("item_font", itemFont)
        }
}

/**
 * Scope wrapper for `f` in `for f in custom_fonts`.
 */
data class DslCustomFontObject(
    val alias: String,
    val family: String,
) {
    fun getProperty(prop: String): Any? =
        when (prop) {
            "alias" -> alias
            "family", "name", "font_name" -> family
            else -> null
        }

    fun toSpreadParameters(): Map<String, Any?> =
        mapOf(
            "alias" to alias,
            "family" to family,
        )
}

/**
 * Scope wrapper for `el` in `for el in p.elements`.
 */
data class DslElementObject(
    val type: String,
    val properties: Map<String, Any?>,
    val spreadParameters: Map<String, Any?>,
) {
    fun getProperty(prop: String): Any? =
        if (prop == "type") {
            type
        } else {
            properties[prop]
        }
}

/**
 * Parses and evaluates Omnix Page DSL templates and standalone scripts into [OmnixAlbumAst].
 */
class OmnixAstBuilder {
    fun parseScript(
        dslSource: String,
        initialScope: Map<String, Any?> = emptyMap(),
        configuredCustomFonts: List<AlbumEasyCustomFont> = emptyList(),
    ): OmnixAlbumAst {
        val tokens = Lexer(dslSource).tokenize()
        val statements = Parser(tokens).parseProgram()
        val evaluator = Evaluator(initialScope, configuredCustomFonts)
        evaluator.executeBlock(statements)
        return evaluator.buildAst()
    }

    fun buildFromPageSet(
        pageSet: PageSetModel,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
        referenceItems: Map<String, ReferenceItemModel>,
        templateContent: String,
        customFonts: List<AlbumEasyCustomFont> = emptyList(),
        resolvedImagePaths: Map<String, String> = emptyMap(),
    ): OmnixAlbumAst {
        val headerFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.headerFont, pageSet.headerFontSize ?: 24.0)
                .resolveAgainst(AstFontSpec(family = "Times", sizePt = 24.0, style = FontStyleSpec.BOLD))

        val titleFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.titleFont, pageSet.titleFontSize ?: 20.0)
                .resolveAgainst(AstFontSpec(family = "Times", sizePt = 20.0, style = FontStyleSpec.BOLD))

        val subtitleFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.subtitleFont, pageSet.subtitleFontSize ?: 14.0)
                .resolveAgainst(AstFontSpec(family = "Times", sizePt = 14.0, style = FontStyleSpec.NORMAL))

        val sectionTitleFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.sectionTitleFont, pageSet.sectionTitleFontSize ?: 12.0)
                .resolveAgainst(AstFontSpec(family = "Times", sizePt = 12.0, style = FontStyleSpec.NORMAL))

        val pageFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.pageFont, pageSet.pageFontSize ?: 10.0)
                .resolveAgainst(AstFontSpec(family = "Helvetica", sizePt = 10.0))

        val itemFontSpec =
            DslFontValue
                .fromFamilyAndSize(pageSet.itemFont, pageSet.itemFontSize ?: 8.0)
                .resolveAgainst(AstFontSpec(family = "Helvetica", sizePt = 8.0))

        val dslPages =
            pages.mapIndexed { index, (p, elements) ->
                val titleFont =
                    if (!p.titleFontFamily.isNullOrBlank() || p.titleFontSize != null) {
                        DslFontValue.fromFamilyAndSize(p.titleFontFamily, p.titleFontSize)
                    } else {
                        null
                    }
                val pageFont =
                    if (!p.fontFamily.isNullOrBlank() || p.fontSize != null) {
                        DslFontValue.fromFamilyAndSize(p.fontFamily, p.fontSize)
                    } else {
                        null
                    }
                val itemFont =
                    if (!p.itemFontFamily.isNullOrBlank() || p.itemFontSize != null) {
                        DslFontValue.fromFamilyAndSize(p.itemFontFamily, p.itemFontSize)
                    } else {
                        null
                    }
                val dslElements =
                    elements.map { el ->
                        createDslElementObject(
                            element = el,
                            refItem = el.referenceItemId?.let { referenceItems[it] },
                            resolvedImagePaths = resolvedImagePaths,
                        )
                    }
                DslPageObject(
                    id = p.id,
                    name = p.name ?: "",
                    title = p.title,
                    header = p.header,
                    subtitle = p.subtitle,
                    sectionTitle = p.sectionTitle,
                    sectionIntro = p.sectionIntro,
                    sectionSummary = p.sectionSummary,
                    footnote = p.footnote,
                    pageFooter = p.pageFooter,
                    titleTopOffset = p.titleTopOffset ?: pageSet.titleTopOffset,
                    titleSpacing = p.titleSpacing ?: pageSet.titleSpacing,
                    subtitleSpacing = p.subtitleSpacing ?: pageSet.subtitleSpacing,
                    sectionTitleSpacing = p.sectionTitleSpacing ?: pageSet.sectionTitleSpacing,
                    sectionIntroSpacing = p.sectionIntroSpacing ?: pageSet.sectionIntroSpacing,
                    sectionSummarySpacing = p.sectionSummarySpacing ?: pageSet.sectionSummarySpacing,
                    footnoteBottomOffset = p.footnoteBottomOffset ?: pageSet.footnoteBottomOffset,
                    number = if (p.sequence > 0L) p.sequence.toInt() else index + 1,
                    width = p.pageWidth,
                    height = p.pageHeight,
                    horizontalSpacing = p.colSpacing,
                    verticalSpacing = p.rowSpacing,
                    font = pageFont,
                    titleFont = titleFont,
                    itemFont = itemFont,
                    showCatalogCode = p.showCatalogCode,
                    showIssueYear = p.showIssueYear,
                    elements = dslElements,
                )
            }

        val dslPageSet =
            DslPageSetObject(
                name = pageSet.name,
                title = pageSet.title ?: "",
                subtitle = pageSet.subtitle ?: "",
                header = pageSet.header ?: "",
                footnote = pageSet.footnote ?: "",
                pageFooter = pageSet.pageFooter ?: "",
                headerAlign = pageSet.headerAlign,
                pageFooterAlign = pageSet.pageFooterAlign,
                titleTopOffset = pageSet.titleTopOffset,
                titleSpacing = pageSet.titleSpacing,
                subtitleSpacing = pageSet.subtitleSpacing,
                sectionTitleSpacing = pageSet.sectionTitleSpacing,
                sectionIntroSpacing = pageSet.sectionIntroSpacing,
                sectionSummarySpacing = pageSet.sectionSummarySpacing,
                footnoteBottomOffset = pageSet.footnoteBottomOffset,
                width = pageSet.pageWidth ?: 215.9,
                height = pageSet.pageHeight ?: 279.4,
                leftMargin = pageSet.leftMargin ?: 10.0,
                rightMargin = pageSet.rightMargin ?: 10.0,
                topMargin = pageSet.topMargin ?: 10.0,
                bottomMargin = pageSet.bottomMargin ?: 10.0,
                horizontalSpacing = pageSet.horizontalSpacing ?: 5.0,
                verticalSpacing = pageSet.verticalSpacing ?: 5.0,
                mountBorder = pageSet.mountBorderSize ?: 0.0,
                mountColor = normalizeMountColor(pageSet.mountColor),
                headerFont = headerFontSpec,
                titleFont = titleFontSpec,
                subtitleFont = subtitleFontSpec,
                sectionTitleFont = sectionTitleFontSpec,
                pageFont = pageFontSpec,
                itemFont = itemFontSpec,
                pages = dslPages,
            )

        val dslCustomFonts =
            customFonts.map { font ->
                DslCustomFontObject(alias = font.alias, family = font.fontName)
            }

        return parseScript(
            dslSource = templateContent,
            initialScope =
                mapOf(
                    "page_set" to dslPageSet,
                    "custom_fonts" to dslCustomFonts,
                ),
            configuredCustomFonts = customFonts,
        )
    }

    private fun createDslElementObject(
        element: PageElementModel,
        refItem: ReferenceItemModel?,
        resolvedImagePaths: Map<String, String>,
    ): DslElementObject {
        val effectiveFontFamily =
            if (element.elementType == PageElementType.ITEM && element.fontFamily?.toLongOrNull() != null) {
                null
            } else {
                element.fontFamily
            }
        val elFont =
            if (!effectiveFontFamily.isNullOrBlank() || element.fontSize != null) {
                DslFontValue.fromFamilyAndSize(effectiveFontFamily, element.fontSize)
            } else {
                null
            }

        return when (element.elementType) {
            PageElementType.ITEM -> {
                val detailsMap = refItem?.details ?: emptyMap()
                val parsedDims = (detailsMap["Size"] ?: detailsMap["Format"])?.let { parseDimensions(it) }
                val width = element.width ?: detailsMap["Width"]?.toDoubleOrNull() ?: parsedDims?.first ?: 40.0
                val height = element.height ?: detailsMap["Height"]?.toDoubleOrNull() ?: parsedDims?.second ?: 40.0
                val shapeName = ItemBoxShape.fromString(detailsMap["Shape"] ?: detailsMap["Format"]).dslName

                val formattedFv =
                    if (refItem == null) {
                        element.referenceFaceValue ?: ""
                    } else {
                        refItem.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" }
                            ?: (element.referenceFaceValue ?: refItem.faceValue ?: "")
                    }
                val rawFv = refItem?.faceValue ?: element.referenceFaceValue ?: ""
                val denom = refItem?.denominationName ?: ""
                val colors = detailsMap["Colors"] ?: detailsMap["Color"] ?: ""
                val rawImagePath = refItem?.primaryImage ?: element.referenceImagePath ?: ""
                val resolvedSpecimenPath = resolvedImagePaths[rawImagePath] ?: rawImagePath
                val issueYearStr = (refItem?.issueYear ?: element.referenceYear)?.toString() ?: ""

                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        if (element.referenceItemId != null) put("item_id", element.referenceItemId)
                        put("width", width)
                        put("height", height)
                        put("shape", shapeName)
                    }

                val props =
                    buildMap<String, Any?> {
                        putAll(spread)
                        put("title", refItem?.title ?: element.referenceTitle ?: "")
                        put("catalog_code", refItem?.catalogCode ?: "")
                        put("issue_year", issueYearStr)
                        put("issue_date", refItem?.issueDate ?: element.referenceDate ?: "")
                        put("face_value", formattedFv)
                        put("raw_face_value", rawFv)
                        put("denomination", denom)
                        put("colors", colors)
                        put("image_path", resolvedSpecimenPath)
                        put("country", refItem?.displayCountry ?: element.referenceCountryName ?: "")
                        put("country_short_name", refItem?.countryShortName ?: "")
                        put("category_name", refItem?.categoryName ?: "")
                        put("category_code", refItem?.categoryCode ?: "")
                        put("catalog_name", refItem?.defaultCatalogName ?: "")
                        put("catalog_full_name", refItem?.defaultCatalogFullName ?: "")
                        put("source_code", refItem?.sourceCode ?: "")
                        put("source_full_name", refItem?.sourceFullName ?: "")
                        put("details", detailsMap)
                    }

                DslElementObject(type = "item", properties = props, spreadParameters = spread)
            }

            PageElementType.LINE_BREAK -> {
                val align =
                    when (element.textAlignment) {
                        PageElementAlignment.EQUAL_SPACING -> "equal"
                        PageElementAlignment.LEFT_SPACING, PageElementAlignment.LEFT -> "left"
                        PageElementAlignment.RIGHT -> "right"
                        PageElementAlignment.JUSTIFY -> "justify"
                        else -> "fixed"
                    }
                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        put("align", align)
                        if (elFont != null) put("font", elFont)
                    }
                DslElementObject(type = "row", properties = spread, spreadParameters = spread)
            }

            PageElementType.SPACER -> {
                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        put("width", element.width ?: 10.0)
                        if (element.height != null) put("height", element.height)
                    }
                DslElementObject(type = "spacer", properties = spread, spreadParameters = spread)
            }

            PageElementType.VSPACER -> {
                val spread =
                    mapOf<String, Any?>(
                        "id" to element.id,
                        "height" to (element.height ?: element.width ?: 10.0),
                    )
                DslElementObject(type = "vspace", properties = spread, spreadParameters = spread)
            }

            PageElementType.TEXT -> {
                val align =
                    when (element.textAlignment) {
                        PageElementAlignment.LEFT, PageElementAlignment.LEFT_SPACING -> "left"
                        PageElementAlignment.RIGHT -> "right"
                        PageElementAlignment.JUSTIFY -> "justify"
                        else -> "center"
                    }
                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        put("text", element.textContent ?: "")
                        if (elFont != null) put("font", elFont)
                        put("align", align)
                        put("vspace", element.vspace ?: element.height ?: 0.0)
                        if (element.padding != null && element.padding != 0.0) put("left_indent", element.padding)
                        if (element.rightPadding != null && element.rightPadding != 0.0) put("right_indent", element.rightPadding)
                        put("border", element.showBorder)
                    }
                DslElementObject(type = "text", properties = spread, spreadParameters = spread)
            }

            PageElementType.PARAGRAPH -> {
                val align =
                    when (element.textAlignment) {
                        PageElementAlignment.LEFT, PageElementAlignment.LEFT_SPACING -> "left"
                        PageElementAlignment.CENTER, PageElementAlignment.FIXED_SPACING, PageElementAlignment.EQUAL_SPACING -> "center"
                        PageElementAlignment.RIGHT -> "right"
                        else -> "justify"
                    }
                val leftIndent = element.padding ?: 0.0
                val rightIndent = element.rightPadding ?: leftIndent
                val rawImagePath = element.imagePath ?: ""
                val resolvedImagePath = resolvedImagePaths[rawImagePath] ?: rawImagePath
                val imagePos = if (element.isImageOnRight) "right" else "left"
                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        put("text", element.textContent ?: "")
                        if (elFont != null) put("font", elFont)
                        put("align", align)
                        put("vspace", element.vspace ?: 0.0)
                        put("left_indent", leftIndent)
                        put("right_indent", rightIndent)
                        put("border", element.showBorder)
                        if (resolvedImagePath.isNotBlank()) {
                            put("image_path", resolvedImagePath)
                            put("image_width", element.width ?: 40.0)
                            put("image_height", element.height ?: 40.0)
                            put("image_position", imagePos)
                            put("image_caption", element.imageCaption ?: "")
                        }
                    }
                DslElementObject(type = "paragraph", properties = spread, spreadParameters = spread)
            }

            PageElementType.IMAGE -> {
                val rawPath = element.imagePath ?: ""
                val resolvedPath = resolvedImagePaths[rawPath] ?: rawPath
                val spread =
                    buildMap<String, Any?> {
                        put("id", element.id)
                        put("width", element.width ?: 40.0)
                        put("height", element.height ?: 40.0)
                        put("path", resolvedPath)
                        put("footer_center", element.imageCaption ?: element.textContent ?: "")
                        put("border", element.showBorder)
                    }
                DslElementObject(type = "image", properties = spread, spreadParameters = spread)
            }
        }
    }

    private fun parseDimensions(sizeString: String): Pair<Double, Double>? {
        val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
        val match = regex.find(sizeString) ?: return null
        val w = match.groupValues[1].toDoubleOrNull() ?: return null
        val h = match.groupValues[2].toDoubleOrNull() ?: return null
        return Pair(w, h)
    }

    companion object {
        val RESERVED_KEYWORDS =
            setOf(
                "if",
                "elif",
                "else",
                "switch",
                "case",
                "for",
                "in",
                "end",
                "set",
                "and",
                "or",
                "not",
                "true",
                "false",
            )

        private val RUNNING_PLACEHOLDER_NAMES = setOf("page_number", "page_count", "total_pages", "date")

        fun normalizeMountColor(raw: String?): String =
            when (raw?.trim()?.lowercase()) {
                "transparent", "clear", "none" -> "transparent"
                "white" -> "white"
                else -> "black"
            }

        fun defaultFormatFaceValue(
            faceValue: String?,
            denominationSymbol: String?,
        ): String {
            if (faceValue.isNullOrBlank()) return ""
            val trimmedValue = faceValue.trim()
            val trimmedSymbol = denominationSymbol?.trim()
            if (trimmedSymbol.isNullOrEmpty() || trimmedSymbol.equals("none", ignoreCase = true)) {
                return trimmedValue
            }
            if (trimmedValue.contains(trimmedSymbol, ignoreCase = true)) {
                return trimmedValue
            }
            return "$trimmedValue $trimmedSymbol"
        }

        /**
         * Collapses consecutive blank lines produced when `{...}` placeholders evaluate to empty strings.
         */
        fun collapseSmartBlankLines(
            segments: List<Pair<Boolean, String>>,
            hadEmptyPlaceholder: Boolean,
        ): String {
            val raw = segments.joinToString("") { it.second }.replace("\r\n", "\n")
            if (!hadEmptyPlaceholder) return raw
            return raw
                .replace(Regex("^[ \\t]*\\n+"), "")
                .replace(Regex("\\n+[ \\t]*$"), "")
                .replace(Regex("(?:\\n[ \\t]*){3,}"), "\n\n")
        }
    }

    // =========================================================================
    // Lexer
    // =========================================================================

    private enum class TokenType {
        IDENT,
        ESCAPED_IDENT,
        NUMBER,
        STRING,
        NEWLINE,
        COMMA,
        DOT,
        SPREAD,
        EQUALS,
        EQEQ,
        NEQ,
        LT,
        LTE,
        GT,
        GTE,
        AND_SYM,
        OR_SYM,
        NOT_SYM,
        COALESCE,
        PLUS,
        MINUS,
        STAR,
        SLASH,
        LPAREN,
        RPAREN,
        LBRACKET,
        RBRACKET,
        EOF,
    }

    private data class Token(
        val type: TokenType,
        val lexeme: String,
        val line: Int,
        val isTripleQuoted: Boolean = false,
    )

    private class Lexer(private val source: String) {
        private var pos = 0
        private var line = 1

        fun tokenize(): List<Token> {
            val tokens = mutableListOf<Token>()
            while (pos < source.length) {
                val ch = source[pos]
                when {
                    ch == ' ' || ch == '\t' || ch == '\r' -> pos++
                    ch == '\n' -> {
                        tokens.add(Token(TokenType.NEWLINE, "\n", line))
                        line++
                        pos++
                    }
                    ch == '#' -> {
                        while (pos < source.length && source[pos] != '\n') pos++
                    }
                    ch == '"' -> tokens.add(readString())
                    ch == '`' -> tokens.add(readEscapedIdentifier())
                    ch == ',' -> {
                        tokens.add(Token(TokenType.COMMA, ",", line))
                        pos++
                    }
                    ch == '.' -> {
                        if (pos + 2 < source.length && source[pos + 1] == '.' && source[pos + 2] == '.') {
                            tokens.add(Token(TokenType.SPREAD, "...", line))
                            pos += 3
                        } else {
                            tokens.add(Token(TokenType.DOT, ".", line))
                            pos++
                        }
                    }
                    ch == '=' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.EQEQ, "==", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.EQUALS, "=", line))
                            pos++
                        }
                    }
                    ch == '!' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.NEQ, "!=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.NOT_SYM, "!", line))
                            pos++
                        }
                    }
                    ch == '<' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.LTE, "<=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.LT, "<", line))
                            pos++
                        }
                    }
                    ch == '>' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.GTE, ">=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.GT, ">", line))
                            pos++
                        }
                    }
                    ch == '&' && pos + 1 < source.length && source[pos + 1] == '&' -> {
                        tokens.add(Token(TokenType.AND_SYM, "&&", line))
                        pos += 2
                    }
                    ch == '|' && pos + 1 < source.length && source[pos + 1] == '|' -> {
                        tokens.add(Token(TokenType.OR_SYM, "||", line))
                        pos += 2
                    }
                    ch == '?' && pos + 1 < source.length && source[pos + 1] == '?' -> {
                        tokens.add(Token(TokenType.COALESCE, "??", line))
                        pos += 2
                    }
                    ch == '+' -> {
                        tokens.add(Token(TokenType.PLUS, "+", line))
                        pos++
                    }
                    ch == '-' -> {
                        tokens.add(Token(TokenType.MINUS, "-", line))
                        pos++
                    }
                    ch == '*' -> {
                        tokens.add(Token(TokenType.STAR, "*", line))
                        pos++
                    }
                    ch == '/' -> {
                        tokens.add(Token(TokenType.SLASH, "/", line))
                        pos++
                    }
                    ch == '(' -> {
                        tokens.add(Token(TokenType.LPAREN, "(", line))
                        pos++
                    }
                    ch == ')' -> {
                        tokens.add(Token(TokenType.RPAREN, ")", line))
                        pos++
                    }
                    ch == '[' -> {
                        tokens.add(Token(TokenType.LBRACKET, "[", line))
                        pos++
                    }
                    ch == ']' -> {
                        tokens.add(Token(TokenType.RBRACKET, "]", line))
                        pos++
                    }
                    ch.isDigit() -> tokens.add(readNumber())
                    ch.isLetter() || ch == '_' -> tokens.add(readIdentifier())
                    else -> throw OmnixDslException("Unexpected character '$ch'", line)
                }
            }
            tokens.add(Token(TokenType.EOF, "", line))
            return tokens
        }

        private fun readString(): Token {
            val startLine = line
            if (pos + 2 < source.length && source[pos + 1] == '"' && source[pos + 2] == '"') {
                pos += 3
                val sb = StringBuilder()
                while (pos < source.length) {
                    if (pos + 2 < source.length && source[pos] == '"' && source[pos + 1] == '"' && source[pos + 2] == '"') {
                        pos += 3
                        return Token(TokenType.STRING, sb.toString(), startLine, isTripleQuoted = true)
                    }
                    val c = source[pos]
                    if (c == '\n') line++
                    if (c == '\\' && pos + 1 < source.length) {
                        val next = source[pos + 1]
                        when (next) {
                            '{', '}' -> {
                                sb.append('\\').append(next)
                                pos += 2
                                continue
                            }
                        }
                    }
                    sb.append(c)
                    pos++
                }
                throw OmnixDslException("Unterminated triple-quoted string", startLine)
            } else {
                pos++ // skip opening '"'
                val sb = StringBuilder()
                while (pos < source.length) {
                    val c = source[pos]
                    if (c == '"') {
                        pos++
                        return Token(TokenType.STRING, sb.toString(), startLine, isTripleQuoted = false)
                    }
                    if (c == '\n') line++
                    if (c == '\\') {
                        if (pos + 1 >= source.length) {
                            throw OmnixDslException("Unterminated escape sequence in string", startLine)
                        }
                        val next = source[pos + 1]
                        when (next) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            'r' -> sb.append('\r')
                            '{' -> sb.append("\\{")
                            '}' -> sb.append("\\}")
                            else -> sb.append(next)
                        }
                        pos += 2
                    } else {
                        sb.append(c)
                        pos++
                    }
                }
                throw OmnixDslException("Unterminated string literal", startLine)
            }
        }

        private fun readEscapedIdentifier(): Token {
            val startLine = line
            pos++ // skip opening '`'
            val sb = StringBuilder()
            while (pos < source.length && source[pos] != '`') {
                if (source[pos] == '\n') throw OmnixDslException("Unterminated backtick identifier", startLine)
                sb.append(source[pos])
                pos++
            }
            if (pos >= source.length) throw OmnixDslException("Unterminated backtick identifier", startLine)
            pos++ // skip closing '`'
            return Token(TokenType.ESCAPED_IDENT, sb.toString(), startLine)
        }

        private fun readNumber(): Token {
            val start = pos
            while (pos < source.length && source[pos].isDigit()) pos++
            if (pos < source.length && source[pos] == '.' && pos + 1 < source.length && source[pos + 1].isDigit()) {
                pos++
                while (pos < source.length && source[pos].isDigit()) pos++
            }
            return Token(TokenType.NUMBER, source.substring(start, pos), line)
        }

        private fun readIdentifier(): Token {
            val start = pos
            while (pos < source.length && (source[pos].isLetterOrDigit() || source[pos] == '_')) {
                pos++
            }
            return Token(TokenType.IDENT, source.substring(start, pos), line)
        }
    }

    // =========================================================================
    // Parser AST Nodes (Control Flow, Directives, Expressions)
    // =========================================================================

    private sealed interface Stmt {
        val line: Int
    }

    private data class DirectiveStmt(
        val name: String,
        val args: List<ArgNode>,
        override val line: Int,
    ) : Stmt

    private data class SetStmt(
        val variableName: String,
        val expr: Expr,
        override val line: Int,
    ) : Stmt

    private data class ForStmt(
        val loopVar: String,
        val collectionExpr: Expr,
        val body: List<Stmt>,
        override val line: Int,
    ) : Stmt

    private data class IfBranch(
        val condition: Expr,
        val body: List<Stmt>,
    )

    private data class IfStmt(
        val branches: List<IfBranch>,
        val elseBody: List<Stmt>?,
        override val line: Int,
    ) : Stmt

    private data class SwitchCaseBranch(
        val matchExprs: List<Expr>,
        val body: List<Stmt>,
    )

    private data class SwitchStmt(
        val targetExpr: Expr,
        val cases: List<SwitchCaseBranch>,
        val elseBody: List<Stmt>?,
        override val line: Int,
    ) : Stmt

    private sealed interface ArgNode {
        val line: Int
    }

    private data class PositionalArg(
        val expr: Expr,
        override val line: Int,
    ) : ArgNode

    private data class NamedArg(
        val name: String,
        val expr: Expr,
        override val line: Int,
    ) : ArgNode

    private data class SpreadArg(
        val expr: Expr,
        override val line: Int,
    ) : ArgNode

    private sealed interface Expr {
        val line: Int
    }

    private data class NumberLiteral(
        val value: Double,
        override val line: Int,
    ) : Expr

    private data class BooleanLiteral(
        val value: Boolean,
        override val line: Int,
    ) : Expr

    private data class StringTemplateExpr(
        val rawValue: String,
        override val line: Int,
    ) : Expr

    private data class ListLiteralExpr(
        val elements: List<Expr>,
        override val line: Int,
    ) : Expr

    private data class VarExpr(
        val name: String,
        override val line: Int,
    ) : Expr

    private data class PropertyAccessExpr(
        val receiver: Expr,
        val propertyName: String,
        override val line: Int,
    ) : Expr

    private data class IndexAccessExpr(
        val receiver: Expr,
        val indexExpr: Expr,
        override val line: Int,
    ) : Expr

    private data class CallExpr(
        val name: String,
        val args: List<ArgNode>,
        override val line: Int,
    ) : Expr

    private data class UnaryExpr(
        val op: String,
        val operand: Expr,
        override val line: Int,
    ) : Expr

    private data class BinaryExpr(
        val op: String,
        val left: Expr,
        val right: Expr,
        override val line: Int,
    ) : Expr

    private class Parser(private val tokens: List<Token>) {
        private var current = 0

        fun parseProgram(): List<Stmt> {
            val stmts = parseBlockUntil(emptySet())
            if (!isAtEnd()) {
                val tok = peek()
                throw OmnixDslException("Unexpected token '${tok.lexeme}'", tok.line)
            }
            return stmts
        }

        fun parseSingleExpression(): Expr {
            skipNewlines()
            val expr = parseExpression()
            skipNewlines()
            if (!isAtEnd()) {
                val tok = peek()
                throw OmnixDslException("Unexpected token '${tok.lexeme}' in expression", tok.line)
            }
            return expr
        }

        private fun parseBlockUntil(terminators: Set<String>): List<Stmt> {
            val statements = mutableListOf<Stmt>()
            while (!isAtEnd()) {
                skipNewlines()
                if (isAtEnd()) break
                val tok = peek()
                if (tok.type == TokenType.IDENT && tok.lexeme.lowercase() in terminators) {
                    break
                }
                statements.add(parseStatement())
            }
            return statements
        }

        private fun parseStatement(): Stmt {
            val tok = peek()
            if (tok.type != TokenType.IDENT && tok.type != TokenType.ESCAPED_IDENT) {
                throw OmnixDslException("Expected directive or statement keyword, found '${tok.lexeme}'", tok.line)
            }
            val keyword = if (tok.type == TokenType.IDENT) tok.lexeme.lowercase() else ""
            return when (keyword) {
                "for" -> parseForStmt()
                "if" -> parseIfStmt()
                "switch" -> parseSwitchStmt()
                "set" -> parseSetStmt()
                "end", "elif", "else", "case" ->
                    throw OmnixDslException("Unexpected '$keyword' without matching opening block", tok.line)
                else -> parseDirectiveStmt()
            }
        }

        private fun parseForStmt(): Stmt {
            val forToken = advance()
            val varTok = peek()
            if (varTok.type != TokenType.IDENT && varTok.type != TokenType.ESCAPED_IDENT) {
                throw OmnixDslException("Expected loop variable name after 'for'", varTok.line)
            }
            advance()
            val inTok = peek()
            if (inTok.type != TokenType.IDENT || !inTok.lexeme.equals("in", ignoreCase = true)) {
                throw OmnixDslException("Expected 'in' after loop variable '${varTok.lexeme}'", inTok.line)
            }
            advance()
            val collectionExpr = parseExpression()
            expectStatementEnd("after 'for ... in ...'")
            val body = parseBlockUntil(setOf("end"))
            consumeKeyword("end", "to close 'for' loop started on line ${forToken.line}")
            return ForStmt(varTok.lexeme, collectionExpr, body, forToken.line)
        }

        private fun parseIfStmt(): Stmt {
            val ifToken = advance()
            val branches = mutableListOf<IfBranch>()
            val firstCond = parseExpression()
            expectStatementEnd("after 'if' condition")
            val firstBody = parseBlockUntil(setOf("elif", "else", "end"))
            branches.add(IfBranch(firstCond, firstBody))

            while (!isAtEnd() && peek().type == TokenType.IDENT && peek().lexeme.equals("elif", ignoreCase = true)) {
                advance()
                val elifCond = parseExpression()
                expectStatementEnd("after 'elif' condition")
                val elifBody = parseBlockUntil(setOf("elif", "else", "end"))
                branches.add(IfBranch(elifCond, elifBody))
            }

            var elseBody: List<Stmt>? = null
            if (!isAtEnd() && peek().type == TokenType.IDENT && peek().lexeme.equals("else", ignoreCase = true)) {
                advance()
                expectStatementEnd("after 'else'")
                elseBody = parseBlockUntil(setOf("end"))
            }

            consumeKeyword("end", "to close 'if' block started on line ${ifToken.line}")
            return IfStmt(branches, elseBody, ifToken.line)
        }

        private fun parseSwitchStmt(): Stmt {
            val switchToken = advance()
            val targetExpr = parseExpression()
            expectStatementEnd("after 'switch' expression")
            skipNewlines()

            val cases = mutableListOf<SwitchCaseBranch>()
            var elseBody: List<Stmt>? = null

            while (!isAtEnd()) {
                skipNewlines()
                val tok = peek()
                if (tok.type == TokenType.IDENT && tok.lexeme.equals("case", ignoreCase = true)) {
                    advance()
                    val matchExprs = mutableListOf<Expr>()
                    matchExprs.add(parseExpression())
                    while (match(TokenType.COMMA)) {
                        skipNewlines()
                        matchExprs.add(parseExpression())
                    }
                    expectStatementEnd("after 'case' value(s)")
                    val body = parseBlockUntil(setOf("case", "else", "end"))
                    cases.add(SwitchCaseBranch(matchExprs, body))
                } else if (tok.type == TokenType.IDENT && tok.lexeme.equals("else", ignoreCase = true)) {
                    advance()
                    expectStatementEnd("after 'else' in 'switch'")
                    elseBody = parseBlockUntil(setOf("end"))
                    break
                } else {
                    break
                }
            }

            consumeKeyword("end", "to close 'switch' block started on line ${switchToken.line}")
            return SwitchStmt(targetExpr, cases, elseBody, switchToken.line)
        }

        private fun parseSetStmt(): Stmt {
            val setToken = advance()
            val varTok = peek()
            if (varTok.type != TokenType.IDENT && varTok.type != TokenType.ESCAPED_IDENT) {
                throw OmnixDslException("Expected variable name after 'set'", varTok.line)
            }
            if (varTok.type == TokenType.IDENT && varTok.lexeme.lowercase() in RESERVED_KEYWORDS) {
                throw OmnixDslException("Cannot use reserved keyword '${varTok.lexeme}' as variable name", varTok.line)
            }
            advance()
            if (!match(TokenType.EQUALS)) {
                throw OmnixDslException("Expected '=' after variable name '${varTok.lexeme}' in 'set'", peek().line)
            }
            val expr = parseExpression()
            expectStatementEnd("after 'set' assignment")
            return SetStmt(varTok.lexeme, expr, setToken.line)
        }

        private fun parseDirectiveStmt(): Stmt {
            val nameTok = advance()
            val directiveName = nameTok.lexeme.lowercase()
            val args = mutableListOf<ArgNode>()

            // Check if parenthesized call: `directive_name(...)`
            // Only treat `(` as outer directive parentheses if the entire directive call ends with `)` at statement end.
            if (peek().type == TokenType.LPAREN && isOuterParenthesizedCall()) {
                advance() // consume '('
                skipNewlines()
                if (peek().type != TokenType.RPAREN) {
                    args.add(parseArgNode())
                    skipNewlines()
                    while (match(TokenType.COMMA)) {
                        skipNewlines()
                        if (peek().type == TokenType.RPAREN) break
                        args.add(parseArgNode())
                        skipNewlines()
                    }
                }
                if (!match(TokenType.RPAREN)) {
                    throw OmnixDslException("Expected ')' to close '$directiveName(...)'", peek().line)
                }
                expectStatementEnd("after '$directiveName(...)'")
                return DirectiveStmt(directiveName, args, nameTok.line)
            }

            // Unparenthesized directive: zero-arg if followed immediately by newline or EOF
            if (peek().type == TokenType.NEWLINE || peek().type == TokenType.EOF) {
                expectStatementEnd("after '$directiveName'")
                return DirectiveStmt(directiveName, args, nameTok.line)
            }

            args.add(parseArgNode())
            while (match(TokenType.COMMA)) {
                skipNewlines()
                args.add(parseArgNode())
            }
            expectStatementEnd("after '$directiveName' arguments (remember to separate multiple arguments with commas ',')")
            return DirectiveStmt(directiveName, args, nameTok.line)
        }

        /**
         * Determines whether a leading `(` after a directive name wraps the entire argument list
         * `directive(a, b)` vs. being the first positional argument `(1 + 2), 3`.
         */
        private fun isOuterParenthesizedCall(): Boolean {
            var depth = 0
            var idx = current
            while (idx < tokens.size) {
                val t = tokens[idx]
                when (t.type) {
                    TokenType.LPAREN -> depth++
                    TokenType.RPAREN -> {
                        depth--
                        if (depth == 0) {
                            val nextType = tokens.getOrNull(idx + 1)?.type
                            return nextType == TokenType.NEWLINE || nextType == TokenType.EOF
                        }
                    }
                    TokenType.EOF -> return false
                    else -> {}
                }
                idx++
            }
            return false
        }

        private fun parseArgNode(): ArgNode {
            if (match(TokenType.SPREAD)) {
                val spreadTok = previous()
                val expr = parseExpression()
                return SpreadArg(expr, spreadTok.line)
            }
            if ((peek().type == TokenType.IDENT || peek().type == TokenType.ESCAPED_IDENT) &&
                peekNext()?.type == TokenType.EQUALS
            ) {
                val keyTok = advance()
                advance() // consume '='
                val valueExpr = parseExpression()
                return NamedArg(keyTok.lexeme.lowercase(), valueExpr, keyTok.line)
            }
            val expr = parseExpression()
            return PositionalArg(expr, expr.line)
        }

        // Expression precedence:
        // 1. ?? (coalesce)
        // 2. or / ||
        // 3. and / &&
        // 4. ==, !=, <, <=, >, >=
        // 5. +, -
        // 6. *, /
        // 7. unary -, not, !
        // 8. postfix .prop, [idx], func(...)

        private fun parseExpression(): Expr = parseCoalesce()

        private fun parseCoalesce(): Expr {
            var expr = parseOr()
            while (match(TokenType.COALESCE)) {
                val opTok = previous()
                val right = parseOr()
                expr = BinaryExpr("??", expr, right, opTok.line)
            }
            return expr
        }

        private fun parseOr(): Expr {
            var expr = parseAnd()
            while (match(TokenType.OR_SYM) || matchKeyword("or")) {
                val opTok = previous()
                val right = parseAnd()
                expr = BinaryExpr("or", expr, right, opTok.line)
            }
            return expr
        }

        private fun parseAnd(): Expr {
            var expr = parseComparison()
            while (match(TokenType.AND_SYM) || matchKeyword("and")) {
                val opTok = previous()
                val right = parseComparison()
                expr = BinaryExpr("and", expr, right, opTok.line)
            }
            return expr
        }

        private fun parseComparison(): Expr {
            var expr = parseAdditive()
            while (true) {
                val op =
                    when {
                        match(TokenType.EQEQ) -> "=="
                        match(TokenType.NEQ) -> "!="
                        match(TokenType.LT) -> "<"
                        match(TokenType.LTE) -> "<="
                        match(TokenType.GT) -> ">"
                        match(TokenType.GTE) -> ">="
                        else -> null
                    } ?: break
                val opLine = previous().line
                val right = parseAdditive()
                expr = BinaryExpr(op, expr, right, opLine)
            }
            return expr
        }

        private fun parseAdditive(): Expr {
            var expr = parseMultiplicative()
            while (true) {
                val op =
                    when {
                        match(TokenType.PLUS) -> "+"
                        match(TokenType.MINUS) -> "-"
                        else -> null
                    } ?: break
                val opLine = previous().line
                val right = parseMultiplicative()
                expr = BinaryExpr(op, expr, right, opLine)
            }
            return expr
        }

        private fun parseMultiplicative(): Expr {
            var expr = parseUnary()
            while (true) {
                val op =
                    when {
                        match(TokenType.STAR) -> "*"
                        match(TokenType.SLASH) -> "/"
                        else -> null
                    } ?: break
                val opLine = previous().line
                val right = parseUnary()
                expr = BinaryExpr(op, expr, right, opLine)
            }
            return expr
        }

        private fun parseUnary(): Expr {
            if (match(TokenType.MINUS)) {
                val opTok = previous()
                return UnaryExpr("-", parseUnary(), opTok.line)
            }
            if (match(TokenType.NOT_SYM) || matchKeyword("not")) {
                val opTok = previous()
                return UnaryExpr("not", parseUnary(), opTok.line)
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Expr {
            var expr = parsePrimary()
            while (true) {
                if (match(TokenType.DOT)) {
                    val propTok = peek()
                    if (propTok.type != TokenType.IDENT && propTok.type != TokenType.ESCAPED_IDENT) {
                        throw OmnixDslException("Expected property name after '.'", propTok.line)
                    }
                    advance()
                    expr = PropertyAccessExpr(expr, propTok.lexeme, propTok.line)
                } else if (match(TokenType.LBRACKET)) {
                    val bracketTok = previous()
                    skipNewlines()
                    val indexExpr = parseExpression()
                    skipNewlines()
                    if (!match(TokenType.RBRACKET)) {
                        throw OmnixDslException("Expected ']' after index expression", peek().line)
                    }
                    expr = IndexAccessExpr(expr, indexExpr, bracketTok.line)
                } else {
                    break
                }
            }
            return expr
        }

        private fun parsePrimary(): Expr {
            val tok = peek()
            return when (tok.type) {
                TokenType.NUMBER -> {
                    advance()
                    NumberLiteral(tok.lexeme.toDouble(), tok.line)
                }
                TokenType.STRING -> {
                    advance()
                    StringTemplateExpr(tok.lexeme, tok.line)
                }
                TokenType.LPAREN -> {
                    advance()
                    skipNewlines()
                    val inner = parseExpression()
                    skipNewlines()
                    if (!match(TokenType.RPAREN)) {
                        throw OmnixDslException("Expected ')' after expression", peek().line)
                    }
                    inner
                }
                TokenType.LBRACKET -> {
                    advance()
                    skipNewlines()
                    val items = mutableListOf<Expr>()
                    if (peek().type != TokenType.RBRACKET) {
                        items.add(parseExpression())
                        skipNewlines()
                        while (match(TokenType.COMMA)) {
                            skipNewlines()
                            if (peek().type == TokenType.RBRACKET) break
                            items.add(parseExpression())
                            skipNewlines()
                        }
                    }
                    if (!match(TokenType.RBRACKET)) {
                        throw OmnixDslException("Expected ']' to close list literal", peek().line)
                    }
                    ListLiteralExpr(items, tok.line)
                }
                TokenType.ESCAPED_IDENT -> {
                    advance()
                    VarExpr(tok.lexeme, tok.line)
                }
                TokenType.IDENT -> {
                    advance()
                    val lower = tok.lexeme.lowercase()
                    when (lower) {
                        "true" -> BooleanLiteral(true, tok.line)
                        "false" -> BooleanLiteral(false, tok.line)
                        else -> {
                            if (match(TokenType.LPAREN)) {
                                skipNewlines()
                                val callArgs = mutableListOf<ArgNode>()
                                if (peek().type != TokenType.RPAREN) {
                                    callArgs.add(parseArgNode())
                                    skipNewlines()
                                    while (match(TokenType.COMMA)) {
                                        skipNewlines()
                                        if (peek().type == TokenType.RPAREN) break
                                        callArgs.add(parseArgNode())
                                        skipNewlines()
                                    }
                                }
                                if (!match(TokenType.RPAREN)) {
                                    throw OmnixDslException("Expected ')' to close '${tok.lexeme}(...)'", peek().line)
                                }
                                CallExpr(lower, callArgs, tok.line)
                            } else {
                                if (lower in RESERVED_KEYWORDS) {
                                    throw OmnixDslException(
                                        "Unexpected reserved keyword '${tok.lexeme}' in expression (wrap in backticks `${tok.lexeme}` if used as an identifier)",
                                        tok.line,
                                    )
                                }
                                VarExpr(tok.lexeme, tok.line)
                            }
                        }
                    }
                }
                else -> throw OmnixDslException("Unexpected token '${tok.lexeme}' in expression", tok.line)
            }
        }

        private fun expectStatementEnd(context: String) {
            if (isAtEnd()) return
            if (match(TokenType.NEWLINE)) {
                skipNewlines()
                return
            }
            val tok = peek()
            throw OmnixDslException("Expected end of line $context, found '${tok.lexeme}'", tok.line)
        }

        private fun consumeKeyword(
            expected: String,
            context: String,
        ) {
            skipNewlines()
            val tok = peek()
            if (tok.type == TokenType.IDENT && tok.lexeme.equals(expected, ignoreCase = true)) {
                advance()
                expectStatementEnd("after '$expected'")
                return
            }
            throw OmnixDslException("Expected '$expected' $context, found '${tok.lexeme}'", tok.line)
        }

        private fun skipNewlines() {
            while (match(TokenType.NEWLINE)) {
                // keep consuming
            }
        }

        private fun match(type: TokenType): Boolean {
            if (check(type)) {
                advance()
                return true
            }
            return false
        }

        private fun matchKeyword(keyword: String): Boolean {
            val tok = peek()
            if (tok.type == TokenType.IDENT && tok.lexeme.equals(keyword, ignoreCase = true)) {
                advance()
                return true
            }
            return false
        }

        private fun check(type: TokenType): Boolean = !isAtEnd() && peek().type == type

        private fun advance(): Token {
            if (!isAtEnd()) current++
            return previous()
        }

        private fun isAtEnd(): Boolean = peek().type == TokenType.EOF

        private fun peek(): Token = tokens[current]

        private fun peekNext(): Token? = tokens.getOrNull(current + 1)

        private fun previous(): Token = tokens[current - 1]
    }

    // =========================================================================
    // Evaluator & AST Construction State Machine
    // =========================================================================

    private class Evaluator(
        initialScope: Map<String, Any?>,
        configuredCustomFonts: List<AlbumEasyCustomFont>,
    ) {
        private val scopes =
            ArrayDeque<MutableMap<String, Any?>>().apply {
                addLast(initialScope.toMutableMap())
            }

        private var albumTitle: String = ""
        private var albumAuthor: String = "Omnix"
        private val definedFonts = mutableListOf<AlbumEasyCustomFont>()
        private val configuredFontsByAlias = configuredCustomFonts.associateBy { it.alias }
        private val warnings = mutableListOf<String>()

        private var defaultPageConfig = AstPageConfig()

        // Active page builder state
        private class PageBuilder(
            val pageIndex: Int,
            val elementId: String?,
            var config: AstPageConfig,
        ) {
            val nodes = mutableListOf<AstPageNode>()
            var activeRow: RowBuilder? = null
            var activeColumns: ColumnsBuilder? = null

            fun currentTargetNodeList(): MutableList<AstPageNode> = activeColumns?.currentColumnNodes() ?: nodes

            fun flushActiveRow() {
                val r = activeRow ?: return
                activeRow = null
                if (r.items.isNotEmpty()) {
                    currentTargetNodeList().add(
                        AstPageNode.ItemRow(
                            elementId = r.elementId,
                            align = r.align,
                            valign = r.valign,
                            font = r.font,
                            borderThicknessMm = r.borderThicknessMm,
                            horizontalSpacingMm = r.horizontalSpacingMm,
                            verticalSpacingMm = r.verticalSpacingMm,
                            indentMm = r.indentMm,
                            items = r.items.toList(),
                        ),
                    )
                }
            }

            fun ensureActiveRow(): RowBuilder {
                val existing = activeRow
                if (existing != null) return existing
                val created =
                    RowBuilder(
                        elementId = null,
                        align = RowAlignmentMode.FIXED,
                        valign = RowVerticalAlign.BOTTOM,
                        font = config.effectiveItemFont,
                        borderThicknessMm = config.defaultItemStyle.borderThicknessMm,
                        horizontalSpacingMm = config.horizontalSpacingMm,
                        verticalSpacingMm = config.verticalSpacingMm,
                        indentMm = 0.0,
                    )
                activeRow = created
                return created
            }

            fun build(): AstPage {
                flushActiveRow()
                activeColumns?.let { colBuilder ->
                    activeColumns = null
                    nodes.add(colBuilder.build())
                }
                return AstPage(
                    pageIndex = pageIndex,
                    elementId = elementId,
                    config = config,
                    nodes = nodes.toList(),
                )
            }
        }

        private class RowBuilder(
            val elementId: String?,
            val align: RowAlignmentMode,
            val valign: RowVerticalAlign,
            val font: AstFontSpec,
            val borderThicknessMm: Double,
            val horizontalSpacingMm: Double,
            val verticalSpacingMm: Double,
            val indentMm: Double,
        ) {
            val items = mutableListOf<AstRowItem>()
        }

        private class ColumnsBuilder(
            val elementId: String?,
            val columnWidthsMm: List<Double>,
            val gapMm: Double,
        ) {
            val columns = MutableList(columnWidthsMm.size.coerceAtLeast(1)) { mutableListOf<AstPageNode>() }
            var currentColumnIndex = 0

            fun currentColumnNodes(): MutableList<AstPageNode> = columns[currentColumnIndex.coerceIn(0, columns.lastIndex)]

            fun nextColumn() {
                if (currentColumnIndex < columns.lastIndex) {
                    currentColumnIndex++
                }
            }

            fun build(): AstPageNode.MultiColumnSection =
                AstPageNode.MultiColumnSection(
                    elementId = elementId,
                    columnWidthsMm = columnWidthsMm,
                    gapMm = gapMm,
                    columns = columns.map { it.toList() },
                )
        }

        private val completedPages = mutableListOf<AstPage>()
        private var currentPage: PageBuilder? = null

        fun buildAst(): OmnixAlbumAst {
            currentPage?.let {
                completedPages.add(it.build())
                currentPage = null
            }
            return OmnixAlbumAst(
                title = albumTitle,
                author = albumAuthor,
                customFonts = definedFonts.toList(),
                defaultPageConfig = defaultPageConfig,
                pages = completedPages.toList(),
                warnings = warnings.toList(),
            )
        }

        fun executeBlock(statements: List<Stmt>) {
            for (stmt in statements) {
                executeStatement(stmt)
            }
        }

        private fun executeStatement(stmt: Stmt) {
            when (stmt) {
                is SetStmt -> {
                    val value = evalExpr(stmt.expr)
                    setVariable(stmt.variableName, value)
                }
                is ForStmt -> {
                    val coll = evalExpr(stmt.collectionExpr)
                    val items =
                        when (coll) {
                            is Iterable<*> -> coll.toList()
                            is Array<*> -> coll.toList()
                            else -> throw OmnixDslException("'for' loop target must be a list/collection", stmt.line)
                        }
                    scopes.addLast(mutableMapOf())
                    try {
                        for (item in items) {
                            scopes.last()[stmt.loopVar] = item
                            executeBlock(stmt.body)
                        }
                    } finally {
                        scopes.removeLast()
                    }
                }
                is IfStmt -> {
                    var matched = false
                    for (branch in stmt.branches) {
                        if (isTruthy(evalExpr(branch.condition))) {
                            scopes.addLast(mutableMapOf())
                            try {
                                executeBlock(branch.body)
                            } finally {
                                scopes.removeLast()
                            }
                            matched = true
                            break
                        }
                    }
                    if (!matched && stmt.elseBody != null) {
                        scopes.addLast(mutableMapOf())
                        try {
                            executeBlock(stmt.elseBody)
                        } finally {
                            scopes.removeLast()
                        }
                    }
                }
                is SwitchStmt -> {
                    val targetVal = evalExpr(stmt.targetExpr)
                    var matchedBranch: SwitchCaseBranch? = null
                    for (branch in stmt.cases) {
                        if (branch.matchExprs.any { valuesEqual(targetVal, evalExpr(it)) }) {
                            matchedBranch = branch
                            break
                        }
                    }
                    val bodyToRun = matchedBranch?.body ?: stmt.elseBody
                    if (bodyToRun != null) {
                        scopes.addLast(mutableMapOf())
                        try {
                            executeBlock(bodyToRun)
                        } finally {
                            scopes.removeLast()
                        }
                    }
                }
                is DirectiveStmt -> executeDirective(stmt)
            }
        }

        // =====================================================================
        // Directive Binding & Execution
        // =====================================================================

        private data class DirectiveSpec(
            val positionalParams: List<String>,
            val allAllowedParams: Set<String> = positionalParams.toSet(),
        )

        private val directiveSpecs: Map<String, DirectiveSpec> =
            buildMap {
                fun spec(
                    positional: List<String>,
                    extraNamed: List<String> = emptyList(),
                ) = DirectiveSpec(
                    positionalParams = positional,
                    allAllowedParams = (positional + extraNamed).toSet(),
                )

                put("album", spec(listOf("title", "author", "mount_border", "mount_color")))
                put("define_font", spec(listOf("alias", "family")))

                val pageSizeSpec = spec(listOf("width", "height"))
                put("default_page_size", pageSizeSpec)
                put("page_size", pageSizeSpec)

                val marginsSpec = spec(listOf("left", "right", "top", "bottom", "mirror"))
                put("default_margins", marginsSpec)
                put("margins", marginsSpec)

                val spacingSpec = spec(listOf("horizontal", "vertical"))
                put("default_spacing", spacingSpec)
                put("spacing", spacingSpec)

                val fontSpec =
                    spec(
                        positional = listOf("family", "size", "style", "char_spacing", "line_leading"),
                        extraNamed = listOf("font"),
                    )
                put("default_font", fontSpec)
                put("default_page_font", fontSpec)
                put("font", fontSpec)
                put("page_font", fontSpec)
                put("default_item_font", fontSpec)
                put("item_font", fontSpec)

                val pageBorderSpec = spec(listOf("outer", "inner", "third", "spacing", "padding", "color", "enabled"))
                put("default_page_border", pageBorderSpec)
                put("page_border", pageBorderSpec)

                val cropMarksSpec = spec(listOf("enabled", "length", "offset", "thickness"))
                put("default_crop_marks", cropMarksSpec)
                put("crop_marks", cropMarksSpec)

                val headerSpec =
                    spec(
                        positional = listOf("text", "font", "align", "offset", "position"),
                        extraNamed =
                            listOf(
                                "left",
                                "center",
                                "right",
                                "inner",
                                "outer",
                                "top_offset",
                                "top_pad",
                                "color",
                                "border",
                                "border_style",
                                "box_width",
                                "padding",
                                "corner_radius",
                                "border_color",
                                "bg_color",
                                "enabled",
                            ),
                    )
                put("default_header", headerSpec)
                put("header", headerSpec)
                put("default_title", headerSpec)
                put("title", headerSpec)
                put("default_subtitle", headerSpec)
                put("subtitle", headerSpec)
                put("default_section_title", headerSpec)
                put("section_title", headerSpec)

                val footerSpec =
                    spec(
                        positional = listOf("text", "font", "align", "offset", "position"),
                        extraNamed =
                            listOf(
                                "left",
                                "center",
                                "right",
                                "inner",
                                "outer",
                                "start_page",
                                "date_format",
                                "color",
                                "enabled",
                            ),
                    )
                put("default_footer", footerSpec)
                put("footer", footerSpec)
                put("default_footnote", footerSpec)
                put("footnote", footerSpec)
                put("default_page_footer", footerSpec)
                put("page_footer", footerSpec)

                val marginTextSpec = spec(listOf("text", "font", "side", "offset", "enabled"))
                put("default_margin_text", marginTextSpec)
                put("margin_text", marginTextSpec)

                val quadrilleSpec = spec(listOf("horizontal", "vertical", "thickness", "align", "offset", "color", "enabled"))
                put("default_quadrille", quadrilleSpec)
                put("quadrille", quadrilleSpec)

                val bgImageSpec = spec(listOf("path", "scale", "x", "y", "enabled"))
                put("default_background_image", bgImageSpec)
                put("background_image", bgImageSpec)

                val pageStyleSpec = spec(listOf("bg_color", "text_color", "rule_color"))
                put("default_page_style", pageStyleSpec)
                put("page_style", pageStyleSpec)

                val itemStyleSpec =
                    spec(
                        listOf(
                            "mount_border",
                            "mount_color",
                            "border",
                            "border_style",
                            "inner_border_horizontal",
                            "inner_border_vertical",
                            "inner_border_thickness",
                            "bg_color",
                            "border_color",
                            "text_color",
                            "inside_font",
                            "inside_color",
                            "inside_align",
                            "footer_font",
                            "footer_color",
                            "footer_align",
                            "heading_font",
                            "heading_color",
                            "heading_offset",
                            "footer_offset",
                            "size_adjust",
                            "image_padding",
                            "image_stretch",
                            "image_greyscale",
                            "mirror_even",
                        ),
                    )
                put("default_item_style", itemStyleSpec)
                put("item_style", itemStyleSpec)

                put(
                    "page",
                    spec(
                        positional = listOf("width", "height", "horizontal_spacing", "vertical_spacing", "font", "item_font", "id"),
                        extraNamed =
                            listOf(
                                "page_font",
                                "title",
                                "title_font",
                                "header",
                                "subtitle",
                                "section_title",
                                "section_intro",
                                "section_summary",
                                "footnote",
                                "page_footer",
                                "title_top_offset",
                                "title_spacing",
                                "subtitle_spacing",
                                "section_title_spacing",
                                "section_intro_spacing",
                                "section_summary_spacing",
                                "footnote_bottom_offset",
                                "top_offset",
                                "top_pad",
                            ),
                    ),
                )
                put("row", spec(listOf("align", "font", "border", "horizontal_spacing", "vertical_spacing", "valign", "indent", "id")))
                put("vspace", spec(listOf("height", "id")))
                put("rule", spec(listOf("thickness", "vspace", "left_indent", "right_indent", "color", "id")))
                put("columns", spec(listOf("count", "gap", "ratios", "widths"), extraNamed = listOf("id")))
                put("column_break", spec(emptyList()))
                put("end_columns", spec(emptyList()))

                put(
                    "item",
                    spec(
                        positional = listOf("width", "height", "inside", "footer_left", "footer_center", "footer_right", "heading"),
                        extraNamed =
                            listOf(
                                "id",
                                "item_id",
                                "mount_border",
                                "mount_color",
                                "shape",
                                "apex",
                                "corner",
                                "heading_align",
                                "heading_font",
                                "heading_color",
                                "heading_offset",
                                "heading_span",
                                "inside_font",
                                "inside_color",
                                "inside_align",
                                "footer_font",
                                "footer_color",
                                "footer_align",
                                "footer_offset",
                                "border",
                                "border_style",
                                "inner_border_horizontal",
                                "inner_border_vertical",
                                "inner_border_thickness",
                                "bg_color",
                                "border_color",
                                "text_color",
                                "path",
                                "image_padding",
                                "image_stretch",
                                "image_greyscale",
                            ),
                    ),
                )

                put(
                    "image",
                    spec(
                        positional = listOf("width", "height", "path", "footer_center"),
                        extraNamed =
                            listOf(
                                "id",
                                "mount_border",
                                "mount_color",
                                "footer_left",
                                "footer_right",
                                "footer_font",
                                "footer_color",
                                "footer_align",
                                "footer_offset",
                                "heading",
                                "heading_align",
                                "heading_font",
                                "heading_color",
                                "heading_offset",
                                "heading_span",
                                "border",
                                "padding",
                                "image_stretch",
                                "image_greyscale",
                            ),
                    ),
                )

                put("spacer", spec(listOf("width", "height", "id")))

                put(
                    "text",
                    spec(
                        positional = listOf("text", "font", "align", "vspace"),
                        extraNamed =
                            listOf(
                                "id",
                                "left_indent",
                                "right_indent",
                                "color",
                                "border",
                                "border_style",
                                "box_width",
                                "padding",
                                "corner_radius",
                                "border_color",
                                "bg_color",
                            ),
                    ),
                )

                put(
                    "paragraph",
                    spec(
                        positional = listOf("text", "font", "align", "vspace", "left_indent", "right_indent"),
                        extraNamed =
                            listOf(
                                "id",
                                "color",
                                "border",
                                "border_style",
                                "box_width",
                                "padding",
                                "corner_radius",
                                "border_color",
                                "bg_color",
                                "image_path",
                                "image_width",
                                "image_height",
                                "image_position",
                                "image_caption",
                            ),
                    ),
                )
            }

        private fun bindArguments(
            directiveName: String,
            spec: DirectiveSpec,
            args: List<ArgNode>,
            line: Int,
            preserveRunningPlaceholders: Boolean = false,
        ): Map<String, Any?> {
            val bound = LinkedHashMap<String, Any?>()
            var sawSpread = false
            var sawNamed = false
            var positionalIndex = 0

            for (arg in args) {
                when (arg) {
                    is SpreadArg -> {
                        if (positionalIndex > 0) {
                            throw OmnixDslException(
                                "Cannot mix positional arguments with '...obj' spread in directive '$directiveName'",
                                arg.line,
                            )
                        }
                        if (sawNamed) {
                            throw OmnixDslException(
                                "Spread argument '...obj' must come before named key=value overrides in directive '$directiveName'",
                                arg.line,
                            )
                        }
                        if (sawSpread) {
                            throw OmnixDslException(
                                "Multiple '...obj' spread arguments are not allowed in directive '$directiveName'",
                                arg.line,
                            )
                        }
                        sawSpread = true
                        val target = evalExpr(arg.expr, preserveRunningPlaceholders)
                        val unpacked = unpackSpreadTarget(directiveName, target, arg.line)
                        for ((k, v) in unpacked) {
                            if (k !in spec.allAllowedParams) {
                                throw OmnixDslException("Unknown parameter '$k' unpacked into '$directiveName'", arg.line)
                            }
                            if (v != null) {
                                bound[k] = v
                            }
                        }
                    }

                    is PositionalArg -> {
                        if (sawSpread) {
                            throw OmnixDslException(
                                "Positional arguments cannot be mixed with '...obj' spread in directive '$directiveName' (use key=value overrides after '...obj')",
                                arg.line,
                            )
                        }
                        if (sawNamed) {
                            throw OmnixDslException(
                                "Positional argument cannot follow named key=value arguments in '$directiveName'",
                                arg.line,
                            )
                        }
                        if (positionalIndex >= spec.positionalParams.size) {
                            throw OmnixDslException(
                                "Too many positional arguments for '$directiveName' (expected at most ${spec.positionalParams.size})",
                                arg.line,
                            )
                        }
                        val paramName = spec.positionalParams[positionalIndex++]
                        val value = evalExpr(arg.expr, preserveRunningPlaceholders)
                        bound[paramName] = value
                    }

                    is NamedArg -> {
                        sawNamed = true
                        if (arg.name !in spec.allAllowedParams) {
                            throw OmnixDslException(
                                "Unknown parameter '${arg.name}' for directive '$directiveName' (allowed: ${spec.allAllowedParams.joinToString(
                                    ", ",
                                )})",
                                arg.line,
                            )
                        }
                        if (!sawSpread && arg.name in bound) {
                            throw OmnixDslException(
                                "Parameter '${arg.name}' specified multiple times (both positionally and by name) in '$directiveName'",
                                arg.line,
                            )
                        }
                        val value = evalExpr(arg.expr, preserveRunningPlaceholders)
                        bound[arg.name] = value
                    }
                }
            }

            return bound
        }

        private fun unpackSpreadTarget(
            directiveName: String,
            target: Any?,
            line: Int,
        ): Map<String, Any?> =
            when (target) {
                is DslPageObject -> {
                    if (directiveName != "page") {
                        throw OmnixDslException(
                            "Cannot spread page object into directive \"$directiveName\" (only valid in \"page\")",
                            line,
                        )
                    }
                    target.toSpreadParameters()
                }
                is DslCustomFontObject -> {
                    if (directiveName != "define_font") {
                        throw OmnixDslException(
                            "Cannot spread custom font object into directive \"$directiveName\" (only valid in \"define_font\")",
                            line,
                        )
                    }
                    target.toSpreadParameters()
                }
                is AlbumEasyCustomFont -> {
                    if (directiveName != "define_font") {
                        throw OmnixDslException(
                            "Cannot spread custom font object into directive \"$directiveName\" (only valid in \"define_font\")",
                            line,
                        )
                    }
                    mapOf("alias" to target.alias, "family" to target.fontName)
                }
                is AstFontSpec -> {
                    if (directiveName !in setOf("default_font", "default_page_font", "font", "page_font", "default_item_font", "item_font")) {
                        throw OmnixDslException(
                            "Cannot spread font object into directive \"$directiveName\"",
                            line,
                        )
                    }
                    mapOf(
                        "family" to target.family,
                        "size" to target.sizePt,
                        "style" to target.style.dslName,
                        "char_spacing" to target.charSpacingMm,
                        "line_leading" to target.lineLeadingMm,
                    )
                }
                is DslFontValue -> {
                    if (directiveName !in setOf("default_font", "default_page_font", "font", "page_font", "default_item_font", "item_font")) {
                        throw OmnixDslException(
                            "Cannot spread font object into directive \"$directiveName\"",
                            line,
                        )
                    }
                    buildMap {
                        if (target.family != null) put("family", target.family)
                        if (target.sizePt != null) put("size", target.sizePt)
                        if (target.style != null) put("style", target.style.dslName)
                        if (target.charSpacingMm != null) put("char_spacing", target.charSpacingMm)
                        if (target.lineLeadingMm != null) put("line_leading", target.lineLeadingMm)
                    }
                }
                is DslElementObject -> {
                    if (directiveName != target.type) {
                        throw OmnixDslException(
                            "Cannot spread element of type \"${target.type}\" into directive \"$directiveName\"",
                            line,
                        )
                    }
                    target.spreadParameters
                }
                else ->
                    throw OmnixDslException(
                        "Cannot spread value of type '${target?.let { it::class.simpleName } ?: "null"}' into directive '$directiveName'",
                        line,
                    )
            }

        private fun executeDirective(stmt: DirectiveStmt) {
            val name = stmt.name
            val spec =
                directiveSpecs[name]
                    ?: throw OmnixDslException("Unknown directive '$name'", stmt.line)
            val isRunningBand =
                name in
                    setOf(
                        "default_header",
                        "header",
                        "default_footer",
                        "footer",
                        "default_footnote",
                        "footnote",
                        "default_page_footer",
                        "page_footer",
                        "default_title",
                        "title",
                        "default_subtitle",
                        "subtitle",
                        "default_section_title",
                        "section_title",
                    )
            val args = bindArguments(name, spec, stmt.args, stmt.line, preserveRunningPlaceholders = isRunningBand)

            when (name) {
                "album" -> {
                    args["title"]?.let { albumTitle = asString(it) }
                    args["author"]?.let { albumAuthor = asString(it) }
                    val mb = args["mount_border"]?.let { asDouble(it, "mount_border", stmt.line) }
                    val mc = args["mount_color"]?.let { normalizeMountColor(asString(it)) }
                    if (mb != null || mc != null) {
                        val updatedStyle =
                            defaultPageConfig.defaultItemStyle.copy(
                                mountBorderMm = mb ?: defaultPageConfig.defaultItemStyle.mountBorderMm,
                                mountColor = mc ?: defaultPageConfig.defaultItemStyle.mountColor,
                            )
                        defaultPageConfig = defaultPageConfig.copy(defaultItemStyle = updatedStyle)
                    }
                }

                "define_font" -> {
                    val alias =
                        args["alias"]?.let { asString(it) }?.takeIf { it.isNotBlank() }
                            ?: throw OmnixDslException("'define_font' requires 'alias'", stmt.line)
                    val family =
                        args["family"]?.let { asString(it) }?.takeIf { it.isNotBlank() }
                            ?: throw OmnixDslException("'define_font' requires 'family'", stmt.line)
                    val existing = configuredFontsByAlias[alias]
                    val resolvedFont =
                        existing?.copy(fontName = family)
                            ?: AlbumEasyCustomFont(alias = alias, fontName = family)
                    definedFonts.removeAll { it.alias == alias }
                    definedFonts.add(resolvedFont)
                }

                // Baseline (`default_*`) vs. per-page overrides
                "default_page_size" -> defaultPageConfig = applyPageSize(defaultPageConfig, args, stmt.line)
                "page_size" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyPageSize(p.config, args, stmt.line) }

                "default_margins" -> defaultPageConfig = applyMargins(defaultPageConfig, args, stmt.line)
                "margins" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyMargins(p.config, args, stmt.line) }

                "default_spacing" -> defaultPageConfig = applySpacing(defaultPageConfig, args, stmt.line)
                "spacing" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applySpacing(p.config, args, stmt.line) }

                "default_font", "default_page_font" -> defaultPageConfig = applyDefaultFont(defaultPageConfig, args, stmt.line)
                "font", "page_font" ->
                    requireCurrentPage(name, stmt.line).let {
                            p ->
                        p.config = applyDefaultFont(p.config, args, stmt.line)
                    }

                "default_item_font" -> defaultPageConfig = applyDefaultItemFont(defaultPageConfig, args, stmt.line)
                "item_font" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyDefaultItemFont(p.config, args, stmt.line) }

                "default_page_border" -> defaultPageConfig = applyPageBorder(defaultPageConfig, args, stmt.line)
                "page_border" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyPageBorder(p.config, args, stmt.line) }

                "default_crop_marks" -> defaultPageConfig = applyCropMarks(defaultPageConfig, args, stmt.line)
                "crop_marks" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyCropMarks(p.config, args, stmt.line) }

                "default_header" -> defaultPageConfig = applyHeader(defaultPageConfig, args, stmt.line)
                "header" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyHeader(p.config, args, stmt.line) }
                "default_title" -> defaultPageConfig = applyTitle(defaultPageConfig, args, stmt.line)
                "title" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyTitle(p.config, args, stmt.line) }
                "default_subtitle" -> defaultPageConfig = applySubtitle(defaultPageConfig, args, stmt.line)
                "subtitle" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applySubtitle(p.config, args, stmt.line) }
                "default_section_title" -> defaultPageConfig = applySectionTitle(defaultPageConfig, args, stmt.line)
                "section_title" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applySectionTitle(p.config, args, stmt.line) }

                "default_footer" -> defaultPageConfig = applyFooter(defaultPageConfig, args, stmt.line)
                "footer" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyFooter(p.config, args, stmt.line) }
                "default_footnote" -> defaultPageConfig = applyFootnote(defaultPageConfig, args, stmt.line)
                "footnote" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyFootnote(p.config, args, stmt.line) }
                "default_page_footer" -> defaultPageConfig = applyPageFooter(defaultPageConfig, args, stmt.line)
                "page_footer" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyPageFooter(p.config, args, stmt.line) }

                "default_margin_text" -> defaultPageConfig = applyMarginText(defaultPageConfig, args, stmt.line)
                "margin_text" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyMarginText(p.config, args, stmt.line) }

                "default_quadrille" -> defaultPageConfig = applyQuadrille(defaultPageConfig, args, stmt.line)
                "quadrille" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyQuadrille(p.config, args, stmt.line) }

                "default_background_image" -> defaultPageConfig = applyBackgroundImage(defaultPageConfig, args, stmt.line)
                "background_image" ->
                    requireCurrentPage(name, stmt.line).let {
                            p ->
                        p.config = applyBackgroundImage(p.config, args, stmt.line)
                    }

                "default_page_style" -> defaultPageConfig = applyPageStyle(defaultPageConfig, args)
                "page_style" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyPageStyle(p.config, args) }

                "default_item_style" -> defaultPageConfig = applyItemStyle(defaultPageConfig, args, stmt.line)
                "item_style" -> requireCurrentPage(name, stmt.line).let { p -> p.config = applyItemStyle(p.config, args, stmt.line) }

                // Page & flow directives
                "page" -> executePageDirective(args, stmt.line)
                "row" -> executeRowDirective(args, stmt.line)
                "vspace" -> executeVspaceDirective(args, stmt.line)
                "rule" -> executeRuleDirective(args, stmt.line)
                "columns" -> executeColumnsDirective(args, stmt.line)
                "column_break" -> executeColumnBreakDirective(stmt.line)
                "end_columns" -> executeEndColumnsDirective(stmt.line)

                // Content elements
                "item" -> executeItemDirective(args, stmt.line)
                "image" -> executeImageDirective(args, stmt.line)
                "spacer" -> executeSpacerDirective(args, stmt.line)
                "text" -> executeTextDirective(args, isParagraph = false, stmt.line)
                "paragraph" -> executeTextDirective(args, isParagraph = true, stmt.line)
            }
        }

        private fun requireCurrentPage(
            directiveName: String,
            line: Int,
        ): PageBuilder =
            currentPage
                ?: throw OmnixDslException(
                    "Directive '$directiveName' is a per-page override and can only be used inside a 'page' block. Use 'default_$directiveName' before 'page' to set the album baseline.",
                    line,
                )

        private fun requirePageForContent(
            directiveName: String,
            line: Int,
        ): PageBuilder =
            currentPage
                ?: throw OmnixDslException(
                    "Content directive '$directiveName' can only be used after a 'page' statement.",
                    line,
                )

        private fun applyPageSize(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig =
            base.copy(
                widthMm = args["width"]?.let { asDouble(it, "width", line) } ?: base.widthMm,
                heightMm = args["height"]?.let { asDouble(it, "height", line) } ?: base.heightMm,
            )

        private fun applyMargins(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig =
            base.copy(
                leftMarginMm = args["left"]?.let { asDouble(it, "left", line) } ?: base.leftMarginMm,
                rightMarginMm = args["right"]?.let { asDouble(it, "right", line) } ?: base.rightMarginMm,
                topMarginMm = args["top"]?.let { asDouble(it, "top", line) } ?: base.topMarginMm,
                bottomMarginMm = args["bottom"]?.let { asDouble(it, "bottom", line) } ?: base.bottomMarginMm,
                mirrorMargins = args["mirror"]?.let { asBoolean(it, "mirror", line) } ?: base.mirrorMargins,
            )

        private fun applySpacing(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig =
            base.copy(
                horizontalSpacingMm = args["horizontal"]?.let { asDouble(it, "horizontal", line) } ?: base.horizontalSpacingMm,
                verticalSpacingMm = args["vertical"]?.let { asDouble(it, "vertical", line) } ?: base.verticalSpacingMm,
            )

        private fun applyDefaultFont(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val dslFont = parseFontArgs(args, line)
            return base.copy(defaultFont = dslFont.resolveAgainst(base.defaultFont))
        }

        private fun applyDefaultItemFont(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val dslFont = parseFontArgs(args, line)
            val fallback = base.defaultItemFont ?: AstFontSpec(family = "Helvetica", sizePt = 8.0)
            return base.copy(defaultItemFont = dslFont.resolveAgainst(fallback))
        }

        private fun applyPageBorder(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val current = base.pageBorder ?: AstBorderSpec()
            val outer = args["outer"]?.let { asDouble(it, "outer", line) } ?: current.outerThicknessMm
            val inner = args["inner"]?.let { asDouble(it, "inner", line) } ?: current.innerThicknessMm
            val third = args["third"]?.let { asDouble(it, "third", line) } ?: current.thirdThicknessMm
            val spacing = args["spacing"]?.let { asDouble(it, "spacing", line) } ?: current.lineSpacingMm
            val padding = args["padding"]?.let { coercePadding(it, "padding", line) } ?: current.padding
            val color = args["color"]?.let { asString(it) } ?: current.color
            val enabled =
                args["enabled"]?.let { asBoolean(it, "enabled", line) }
                    ?: if (args.containsKey("outer")) outer > 0.0 else current.enabled

            return base.copy(
                pageBorder =
                    AstBorderSpec(
                        outerThicknessMm = outer,
                        innerThicknessMm = inner,
                        thirdThicknessMm = third,
                        lineSpacingMm = spacing,
                        padding = padding,
                        color = color,
                        enabled = enabled && outer > 0.0,
                    ),
            )
        }

        private fun applyCropMarks(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val current = base.cropMarks ?: AstCropMarksSpec()
            val enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: true
            return base.copy(
                cropMarks =
                    current.copy(
                        enabled = enabled,
                        lengthMm = args["length"]?.let { asDouble(it, "length", line) } ?: current.lengthMm,
                        offsetMm = args["offset"]?.let { asDouble(it, "offset", line) } ?: current.offsetMm,
                        thicknessMm = args["thickness"]?.let { asDouble(it, "thickness", line) } ?: current.thicknessMm,
                    ),
            )
        }

        private fun buildRunningBandSpec(
            existing: AstRunningBandSpec,
            args: Map<String, Any?>,
            line: Int,
            defaultPosition: RunningBandPosition,
        ): AstRunningBandSpec {
            val position =
                RunningBandPosition.fromString(
                    args["position"]?.let { asString(it) },
                    default = defaultPosition,
                )
            val align = TextBlockAlign.fromString(args["align"]?.let { asString(it) }, TextBlockAlign.CENTER)
            val positionalText = args["text"]?.let { asString(it) }

            val leftText =
                args["left"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.LEFT) positionalText else existing.leftText
            val centerText =
                args["center"]?.let { asString(it) }
                    ?: if (positionalText != null && (align == TextBlockAlign.CENTER || align == TextBlockAlign.JUSTIFY)) positionalText else existing.centerText
            val rightText =
                args["right"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.RIGHT) positionalText else existing.rightText
            val innerText =
                args["inner"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.INNER) positionalText else existing.innerText
            val outerText =
                args["outer"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.OUTER) positionalText else existing.outerText

            val resolvedFont =
                args["font"]?.let { coerceFontSpec(it, existing.font, line) } ?: existing.font
            val offsetMm = args["offset"]?.let { asDouble(it, "offset", line) } ?: existing.offsetMm
            val topOffsetMm =
                (args["top_offset"] ?: args["top_pad"])?.let { asDouble(it, "top_offset", line) }
                    ?: existing.topOffsetMm
            val color = args["color"]?.let { asString(it) } ?: existing.color
            val borderMm = args["border"]?.let { coerceBorderThickness(it, 0.25, line) } ?: existing.boxBorderThicknessMm
            val borderStyle = args["border_style"]?.let { BorderLineStyle.fromString(asString(it)) } ?: existing.boxBorderStyle
            val boxWidth = args["box_width"]?.let { coerceBoxWidth(it, BoxWidthSpec.FitContent, line) } ?: existing.boxWidth
            val boxPadding = args["padding"]?.let { coercePadding(it, "padding", line) } ?: existing.boxPadding
            val cornerRadius = args["corner_radius"]?.let { asDouble(it, "corner_radius", line) } ?: existing.boxCornerRadiusMm
            val borderColor = args["border_color"]?.let { asString(it) } ?: existing.boxBorderColor
            val bgColor = args["bg_color"]?.let { asString(it) } ?: existing.boxBackgroundColor
            val enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: true

            return existing.copy(
                leftText = leftText,
                centerText = centerText,
                rightText = rightText,
                innerText = innerText,
                outerText = outerText,
                position = position,
                font = resolvedFont,
                offsetMm = offsetMm,
                topOffsetMm = topOffsetMm,
                color = color,
                boxBorderThicknessMm = borderMm,
                boxBorderStyle = borderStyle,
                boxWidth = boxWidth,
                boxPadding = boxPadding,
                boxCornerRadiusMm = cornerRadius,
                boxBorderColor = borderColor,
                boxBackgroundColor = bgColor,
                enabled = enabled,
            )
        }

        private fun applyHeader(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val position =
                RunningBandPosition.fromString(
                    args["position"]?.let { asString(it) },
                    default = RunningBandPosition.ABOVE_BORDER,
                )
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            if ((positionalText != null && positionalText.isBlank()) || (centerText != null && centerText.isBlank())) {
                return if (position == RunningBandPosition.INSIDE_BORDER) {
                    base.copy(insideBorderHeader = null)
                } else {
                    base.copy(aboveBorderHeader = null)
                }
            }

            val existing =
                if (position == RunningBandPosition.INSIDE_BORDER) {
                    base.insideBorderHeader
                } else {
                    base.aboveBorderHeader
                } ?: AstRunningBandSpec(position = position)

            val updated = buildRunningBandSpec(existing, args, line, position)

            return if (position == RunningBandPosition.INSIDE_BORDER) {
                base.copy(insideBorderHeader = updated)
            } else {
                base.copy(aboveBorderHeader = updated)
            }
        }

        private fun applyTitle(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            if ((positionalText != null && positionalText.isBlank()) || (centerText != null && centerText.isBlank())) {
                return base.copy(insideBorderHeader = null)
            }
            val titleArgs = args.toMutableMap()
            if (!titleArgs.containsKey("position")) {
                titleArgs["position"] = "inside_border"
            }
            if (!titleArgs.containsKey("offset")) {
                titleArgs["offset"] = 5.0
            }
            if (!titleArgs.containsKey("top_offset") && !titleArgs.containsKey("top_pad")) {
                titleArgs["top_offset"] = 6.0
            }
            val existing =
                base.insideBorderHeader
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.INSIDE_BORDER,
                        font = AstFontSpec(family = "Times", sizePt = 20.0, style = FontStyleSpec.BOLD),
                        offsetMm = 5.0,
                        topOffsetMm = 6.0,
                    )
            val updated = buildRunningBandSpec(existing, titleArgs, line, RunningBandPosition.INSIDE_BORDER)
            return base.copy(insideBorderHeader = updated)
        }

        private fun applySubtitle(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            if ((positionalText != null && positionalText.isBlank()) || (centerText != null && centerText.isBlank())) {
                return base.copy(insideBorderSubtitle = null)
            }
            val subArgs = args.toMutableMap()
            if (!subArgs.containsKey("position")) {
                subArgs["position"] = "inside_border"
            }
            if (!subArgs.containsKey("offset")) {
                subArgs["offset"] = 3.0
            }
            val existing =
                base.insideBorderSubtitle
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.INSIDE_BORDER,
                        font = AstFontSpec(family = "Times", sizePt = 14.0, style = FontStyleSpec.NORMAL),
                        offsetMm = 3.0,
                    )
            val updated = buildRunningBandSpec(existing, subArgs, line, RunningBandPosition.INSIDE_BORDER)
            return base.copy(insideBorderSubtitle = updated)
        }

        private fun applySectionTitle(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            if ((positionalText != null && positionalText.isBlank()) || (centerText != null && centerText.isBlank())) {
                return base.copy(insideBorderSectionTitle = null)
            }
            val secArgs = args.toMutableMap()
            if (!secArgs.containsKey("position")) {
                secArgs["position"] = "inside_border"
            }
            if (!secArgs.containsKey("offset")) {
                secArgs["offset"] = 3.0
            }
            val existing =
                base.insideBorderSectionTitle
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.INSIDE_BORDER,
                        font = AstFontSpec(family = "Times", sizePt = 12.0, style = FontStyleSpec.NORMAL),
                        offsetMm = 3.0,
                    )
            val updated = buildRunningBandSpec(existing, secArgs, line, RunningBandPosition.INSIDE_BORDER)
            return base.copy(insideBorderSectionTitle = updated)
        }

        private fun applyFooter(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val existing =
                base.footer
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.BELOW_BORDER,
                        font = AstFontSpec(family = "Helvetica", sizePt = 8.0),
                        offsetMm = 5.0,
                    )
            val position =
                RunningBandPosition.fromString(
                    args["position"]?.let { asString(it) },
                    default = existing.position,
                )
            val align = TextBlockAlign.fromString(args["align"]?.let { asString(it) }, TextBlockAlign.CENTER)
            val positionalText = args["text"]?.let { asString(it) }

            val leftText =
                args["left"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.LEFT) positionalText else existing.leftText
            val centerText =
                args["center"]?.let { asString(it) }
                    ?: if (positionalText != null && (align == TextBlockAlign.CENTER || align == TextBlockAlign.JUSTIFY)) positionalText else existing.centerText
            val rightText =
                args["right"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.RIGHT) positionalText else existing.rightText
            val innerText =
                args["inner"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.INNER) positionalText else existing.innerText
            val outerText =
                args["outer"]?.let { asString(it) }
                    ?: if (positionalText != null && align == TextBlockAlign.OUTER) positionalText else existing.outerText

            val resolvedFont = args["font"]?.let { coerceFontSpec(it, existing.font, line) } ?: existing.font
            val offsetMm = args["offset"]?.let { asDouble(it, "offset", line) } ?: existing.offsetMm
            val startPage = args["start_page"]?.let { asDouble(it, "start_page", line).toInt() } ?: existing.startPageNumber
            val dateFormat = args["date_format"]?.let { asString(it) } ?: existing.dateFormat
            val color = args["color"]?.let { asString(it) } ?: existing.color
            val enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: true

            return base.copy(
                footer =
                    existing.copy(
                        leftText = leftText,
                        centerText = centerText,
                        rightText = rightText,
                        innerText = innerText,
                        outerText = outerText,
                        position = position,
                        font = resolvedFont,
                        offsetMm = offsetMm,
                        startPageNumber = startPage,
                        dateFormat = dateFormat,
                        color = color,
                        enabled = enabled,
                    ),
            )
        }

        private fun applyFootnote(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            val leftText = args["left"]?.let { asString(it) }
            val rightText = args["right"]?.let { asString(it) }
            if (positionalText != null && positionalText.isBlank() && centerText == null && leftText == null && rightText == null) {
                return base.copy(footnote = null)
            }
            val existing =
                base.footnote
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.INSIDE_BORDER,
                        font = AstFontSpec(family = "Helvetica", sizePt = 9.0, style = FontStyleSpec.NORMAL),
                        offsetMm = base.footnoteBottomOffset,
                    )
            val updated = buildRunningBandSpec(existing, args, line, RunningBandPosition.INSIDE_BORDER)
            return base.copy(footnote = updated)
        }

        private fun applyPageFooter(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val positionalText = args["text"]?.let { asString(it) }
            val centerText = args["center"]?.let { asString(it) }
            val leftText = args["left"]?.let { asString(it) }
            val rightText = args["right"]?.let { asString(it) }
            if (positionalText != null && positionalText.isBlank() && centerText == null && leftText == null && rightText == null) {
                return base.copy(pageFooter = null)
            }
            val existing =
                base.pageFooter
                    ?: AstRunningBandSpec(
                        position = RunningBandPosition.BELOW_BORDER,
                        font = AstFontSpec(family = "Helvetica", sizePt = 8.0),
                        offsetMm = 5.0,
                    )
            val updated = buildRunningBandSpec(existing, args, line, RunningBandPosition.BELOW_BORDER)
            return base.copy(pageFooter = updated)
        }

        private fun applyMarginText(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val side = args["side"]?.let { asString(it).lowercase() } ?: "left"
            val text = args["text"]?.let { asString(it) } ?: ""
            val font = args["font"]?.let { coerceFontSpec(it, base.defaultFont, line) } ?: base.defaultFont
            val offset = args["offset"]?.let { asDouble(it, "offset", line) } ?: 3.0
            val enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: true
            val spec = AstMarginTextSpec(text = text, font = font, side = side, offsetMm = offset, enabled = enabled)
            val filtered = base.marginTexts.filterNot { it.side == side }
            return base.copy(marginTexts = filtered + spec)
        }

        private fun applyQuadrille(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val current = base.quadrille ?: AstQuadrilleSpec()
            return base.copy(
                quadrille =
                    current.copy(
                        horizontalGridMm = args["horizontal"]?.let { asDouble(it, "horizontal", line) } ?: current.horizontalGridMm,
                        verticalGridMm = args["vertical"]?.let { asDouble(it, "vertical", line) } ?: current.verticalGridMm,
                        thicknessMm = args["thickness"]?.let { asDouble(it, "thickness", line) } ?: current.thicknessMm,
                        align = args["align"]?.let { asString(it).lowercase() } ?: current.align,
                        offsetMm = args["offset"]?.let { asDouble(it, "offset", line) } ?: current.offsetMm,
                        color = args["color"]?.let { asString(it) } ?: current.color,
                        enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: true,
                    ),
            )
        }

        private fun applyBackgroundImage(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val current = base.backgroundImage ?: AstBackgroundImageSpec(path = "")
            val path = args["path"]?.let { asString(it) } ?: current.path
            return base.copy(
                backgroundImage =
                    current.copy(
                        path = path,
                        scale = args["scale"]?.let { asDouble(it, "scale", line) } ?: current.scale,
                        xOffsetMm = args["x"]?.let { asDouble(it, "x", line) } ?: current.xOffsetMm,
                        yOffsetMm = args["y"]?.let { asDouble(it, "y", line) } ?: current.yOffsetMm,
                        enabled = args["enabled"]?.let { asBoolean(it, "enabled", line) } ?: path.isNotBlank(),
                    ),
            )
        }

        private fun applyPageStyle(
            base: AstPageConfig,
            args: Map<String, Any?>,
        ): AstPageConfig =
            base.copy(
                backgroundColor = args["bg_color"]?.let { asString(it) } ?: base.backgroundColor,
                textColor = args["text_color"]?.let { asString(it) } ?: base.textColor,
                ruleColor = args["rule_color"]?.let { asString(it) } ?: base.ruleColor,
            )

        private fun applyItemStyle(
            base: AstPageConfig,
            args: Map<String, Any?>,
            line: Int,
        ): AstPageConfig {
            val s = base.defaultItemStyle
            val updated =
                s.copy(
                    mountBorderMm = args["mount_border"]?.let { asDouble(it, "mount_border", line) } ?: s.mountBorderMm,
                    mountColor = args["mount_color"]?.let { normalizeMountColor(asString(it)) } ?: s.mountColor,
                    borderThicknessMm = args["border"]?.let { coerceBorderThickness(it, s.borderThicknessMm, line) } ?: s.borderThicknessMm,
                    borderStyle = args["border_style"]?.let { BorderLineStyle.fromString(asString(it)) } ?: s.borderStyle,
                    innerBorderHorizontalMm =
                        args["inner_border_horizontal"]?.let {
                            asDouble(it, "inner_border_horizontal", line)
                        } ?: s.innerBorderHorizontalMm,
                    innerBorderVerticalMm = args["inner_border_vertical"]?.let { asDouble(it, "inner_border_vertical", line) } ?: s.innerBorderVerticalMm,
                    innerBorderThicknessMm = args["inner_border_thickness"]?.let { asDouble(it, "inner_border_thickness", line) } ?: s.innerBorderThicknessMm,
                    backgroundColor = args["bg_color"]?.let { asString(it) } ?: s.backgroundColor,
                    borderColor = args["border_color"]?.let { asString(it) } ?: s.borderColor,
                    textColor = args["text_color"]?.let { asString(it) } ?: s.textColor,
                    insideFont = args["inside_font"]?.let { coerceFontSpec(it, s.insideFont ?: base.effectiveItemFont, line) } ?: s.insideFont,
                    insideColor = args["inside_color"]?.let { asString(it) } ?: s.insideColor,
                    insideAlign = args["inside_align"]?.let { TextBlockAlign.fromString(asString(it), s.insideAlign) } ?: s.insideAlign,
                    footerFont = args["footer_font"]?.let { coerceFontSpec(it, s.footerFont ?: base.effectiveItemFont, line) } ?: s.footerFont,
                    footerColor = args["footer_color"]?.let { asString(it) } ?: s.footerColor,
                    footerAlign = args["footer_align"]?.let { TextBlockAlign.fromString(asString(it), s.footerAlign) } ?: s.footerAlign,
                    headingFont = args["heading_font"]?.let { coerceFontSpec(it, s.headingFont ?: base.effectiveItemFont, line) } ?: s.headingFont,
                    headingColor = args["heading_color"]?.let { asString(it) } ?: s.headingColor,
                    headingOffsetMm = args["heading_offset"]?.let { asDouble(it, "heading_offset", line) } ?: s.headingOffsetMm,
                    footerOffsetMm = args["footer_offset"]?.let { asDouble(it, "footer_offset", line) } ?: s.footerOffsetMm,
                    sizeAdjustMm = args["size_adjust"]?.let { asDouble(it, "size_adjust", line) } ?: s.sizeAdjustMm,
                    imagePadding = args["image_padding"]?.let { coercePadding(it, "image_padding", line) } ?: s.imagePadding,
                    imageStretch = args["image_stretch"]?.let { asBoolean(it, "image_stretch", line) } ?: s.imageStretch,
                    imageGreyscale = args["image_greyscale"]?.let { asBoolean(it, "image_greyscale", line) } ?: s.imageGreyscale,
                    mirrorEvenPages = args["mirror_even"]?.let { asBoolean(it, "mirror_even", line) } ?: s.mirrorEvenPages,
                )
            return base.copy(defaultItemStyle = updated)
        }

        private fun executePageDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            currentPage?.let { completedPages.add(it.build()) }
            val nextIndex = completedPages.size + 1
            var pageConfig = defaultPageConfig
            args["width"]?.let { pageConfig = pageConfig.copy(widthMm = asDouble(it, "width", line)) }
            args["height"]?.let { pageConfig = pageConfig.copy(heightMm = asDouble(it, "height", line)) }
            args["horizontal_spacing"]?.let { pageConfig = pageConfig.copy(horizontalSpacingMm = asDouble(it, "horizontal_spacing", line)) }
            args["vertical_spacing"]?.let { pageConfig = pageConfig.copy(verticalSpacingMm = asDouble(it, "vertical_spacing", line)) }
            (args["font"] ?: args["page_font"])?.let {
                pageConfig = pageConfig.copy(defaultFont = coerceFontSpec(it, pageConfig.defaultFont, line))
            }
            args["item_font"]?.let {
                val fallback = pageConfig.defaultItemFont ?: AstFontSpec(family = "Helvetica", sizePt = 8.0)
                pageConfig = pageConfig.copy(defaultItemFont = coerceFontSpec(it, fallback, line))
            }
            if (args.containsKey("title")) {
                val pageTitle = args["title"]?.let { asString(it) }
                pageConfig =
                    if (pageTitle.isNullOrBlank()) {
                        pageConfig.copy(insideBorderHeader = null)
                    } else {
                        applyTitle(
                            base = pageConfig,
                            args =
                                buildMap {
                                    put("position", "inside_border")
                                    put("center", pageTitle)
                                    put("offset", pageConfig.insideBorderHeader?.offsetMm ?: 5.0)
                                    val topOffset = args["top_offset"] ?: args["top_pad"] ?: pageConfig.insideBorderHeader?.topOffsetMm ?: 6.0
                                    put("top_offset", topOffset)
                                    if (args.containsKey("title_font")) {
                                        put("font", args["title_font"])
                                    }
                                },
                            line = line,
                        )
                    }
            } else if (args.containsKey("title_font") && pageConfig.insideBorderHeader != null) {
                pageConfig =
                    applyTitle(
                        base = pageConfig,
                        args =
                            mapOf(
                                "position" to "inside_border",
                                "font" to args["title_font"],
                            ),
                        line = line,
                    )
            }
            if (args.containsKey("header")) {
                val pageHeader = args["header"]?.let { asString(it) }
                pageConfig =
                    if (pageHeader.isNullOrBlank()) {
                        pageConfig.copy(aboveBorderHeader = null)
                    } else {
                        val existingHeader = pageConfig.aboveBorderHeader
                        val targetAlign =
                            when {
                                existingHeader?.leftText?.isNotEmpty() == true -> "left"
                                existingHeader?.rightText?.isNotEmpty() == true -> "right"
                                existingHeader?.innerText?.isNotEmpty() == true -> "inner"
                                existingHeader?.outerText?.isNotEmpty() == true -> "outer"
                                else -> "center"
                            }
                        applyHeader(
                            base =
                                pageConfig.copy(
                                    aboveBorderHeader =
                                        existingHeader?.copy(
                                            leftText = "",
                                            centerText = "",
                                            rightText = "",
                                            innerText = "",
                                            outerText = "",
                                        ),
                                ),
                            args =
                                buildMap {
                                    put("position", "above_border")
                                    put(targetAlign, pageHeader)
                                    put("offset", existingHeader?.offsetMm ?: 8.0)
                                },
                            line = line,
                        )
                    }
            }
            if (args.containsKey("subtitle")) {
                val pageSubtitle = args["subtitle"]?.let { asString(it) }
                pageConfig =
                    if (pageSubtitle.isNullOrBlank()) {
                        pageConfig.copy(insideBorderSubtitle = null)
                    } else {
                        applySubtitle(
                            base = pageConfig,
                            args =
                                buildMap {
                                    put("position", "inside_border")
                                    put("center", pageSubtitle)
                                    put("offset", pageConfig.insideBorderSubtitle?.offsetMm ?: 3.0)
                                },
                            line = line,
                        )
                    }
            }
            if (args.containsKey("section_title")) {
                val pageSectionTitle = args["section_title"]?.let { asString(it) }
                pageConfig =
                    if (pageSectionTitle.isNullOrBlank()) {
                        pageConfig.copy(insideBorderSectionTitle = null)
                    } else {
                        applySectionTitle(
                            base = pageConfig,
                            args =
                                buildMap {
                                    put("position", "inside_border")
                                    put("center", pageSectionTitle)
                                    put("offset", pageConfig.insideBorderSectionTitle?.offsetMm ?: 3.0)
                                },
                            line = line,
                        )
                    }
            }
            if (args.containsKey("footnote")) {
                val pageFootnote = args["footnote"]?.let { asString(it) }
                pageConfig =
                    if (pageFootnote.isNullOrBlank()) {
                        pageConfig.copy(footnote = null)
                    } else {
                        val existing = pageConfig.footnote
                        val targetAlign =
                            when {
                                existing?.leftText?.isNotEmpty() == true -> "left"
                                existing?.rightText?.isNotEmpty() == true -> "right"
                                else -> "center"
                            }
                        applyFootnote(
                            base =
                                pageConfig.copy(
                                    footnote = existing?.copy(leftText = "", centerText = "", rightText = ""),
                                ),
                            args =
                                buildMap {
                                    put("position", "inside_border")
                                    put(targetAlign, pageFootnote)
                                    put("offset", args["footnote_bottom_offset"] ?: existing?.offsetMm ?: pageConfig.footnoteBottomOffset)
                                },
                            line = line,
                        )
                    }
            }
            if (args.containsKey("page_footer")) {
                val pageFooterText = args["page_footer"]?.let { asString(it) }
                pageConfig =
                    if (pageFooterText.isNullOrBlank()) {
                        pageConfig.copy(pageFooter = null)
                    } else {
                        val existing = pageConfig.pageFooter
                        val targetAlign =
                            when {
                                existing?.leftText?.isNotEmpty() == true -> "left"
                                existing?.rightText?.isNotEmpty() == true -> "right"
                                else -> "center"
                            }
                        applyPageFooter(
                            base =
                                pageConfig.copy(
                                    pageFooter = existing?.copy(leftText = "", centerText = "", rightText = ""),
                                ),
                            args =
                                buildMap {
                                    put("position", "below_border")
                                    put(targetAlign, pageFooterText)
                                    put("offset", existing?.offsetMm ?: 5.0)
                                },
                            line = line,
                        )
                    }
            }
            args["title_top_offset"]?.let {
                val v = asDouble(it, "title_top_offset", line)
                pageConfig =
                    pageConfig.copy(
                        titleTopOffset = v,
                        insideBorderHeader = pageConfig.insideBorderHeader?.copy(topOffsetMm = v),
                    )
            }
            args["title_spacing"]?.let {
                val v = asDouble(it, "title_spacing", line)
                pageConfig =
                    pageConfig.copy(
                        titleSpacing = v,
                        insideBorderHeader = pageConfig.insideBorderHeader?.copy(offsetMm = v),
                    )
            }
            args["subtitle_spacing"]?.let {
                val v = asDouble(it, "subtitle_spacing", line)
                pageConfig =
                    pageConfig.copy(
                        subtitleSpacing = v,
                        insideBorderSubtitle = pageConfig.insideBorderSubtitle?.copy(offsetMm = v),
                    )
            }
            args["section_title_spacing"]?.let {
                val v = asDouble(it, "section_title_spacing", line)
                pageConfig =
                    pageConfig.copy(
                        sectionTitleSpacing = v,
                        insideBorderSectionTitle = pageConfig.insideBorderSectionTitle?.copy(offsetMm = v),
                    )
            }
            args["section_intro_spacing"]?.let { pageConfig = pageConfig.copy(sectionIntroSpacing = asDouble(it, "section_intro_spacing", line)) }
            args["section_summary_spacing"]?.let { pageConfig = pageConfig.copy(sectionSummarySpacing = asDouble(it, "section_summary_spacing", line)) }
            args["footnote_bottom_offset"]?.let {
                val v = asDouble(it, "footnote_bottom_offset", line)
                pageConfig =
                    pageConfig.copy(
                        footnoteBottomOffset = v,
                        footnote = pageConfig.footnote?.copy(offsetMm = v),
                    )
            }
            val id = args["id"]?.let { asString(it) }
            currentPage = PageBuilder(pageIndex = nextIndex, elementId = id, config = pageConfig)
        }

        private fun executeRowDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("row", line)
            page.flushActiveRow()
            val align = RowAlignmentMode.fromString(args["align"]?.let { asString(it) })
            val valign = RowVerticalAlign.fromString(args["valign"]?.let { asString(it) })
            val font = args["font"]?.let { coerceFontSpec(it, page.config.effectiveItemFont, line) } ?: page.config.effectiveItemFont
            val borderMm =
                args["border"]?.let { coerceBorderThickness(it, page.config.defaultItemStyle.borderThicknessMm, line) }
                    ?: page.config.defaultItemStyle.borderThicknessMm
            val hSpacing =
                args["horizontal_spacing"]?.let { asDouble(it, "horizontal_spacing", line) }
                    ?: page.config.horizontalSpacingMm
            val vSpacing =
                args["vertical_spacing"]?.let { asDouble(it, "vertical_spacing", line) }
                    ?: page.config.verticalSpacingMm
            val indent = args["indent"]?.let { asDouble(it, "indent", line) } ?: 0.0
            val id = args["id"]?.let { asString(it) }

            page.activeRow =
                RowBuilder(
                    elementId = id,
                    align = align,
                    valign = valign,
                    font = font,
                    borderThicknessMm = borderMm,
                    horizontalSpacingMm = hSpacing,
                    verticalSpacingMm = vSpacing,
                    indentMm = indent,
                )
        }

        private fun executeVspaceDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("vspace", line)
            page.flushActiveRow()
            val height = args["height"]?.let { asDouble(it, "height", line) } ?: 10.0
            val id = args["id"]?.let { asString(it) }
            page.currentTargetNodeList().add(AstPageNode.VerticalSpace(elementId = id, heightMm = height))
        }

        private fun executeRuleDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("rule", line)
            page.flushActiveRow()
            val thickness = args["thickness"]?.let { asDouble(it, "thickness", line) } ?: 0.25
            val vspace = args["vspace"]?.let { asDouble(it, "vspace", line) } ?: 3.0
            val leftIndent = args["left_indent"]?.let { asDouble(it, "left_indent", line) } ?: 0.0
            val rightIndent = args["right_indent"]?.let { asDouble(it, "right_indent", line) } ?: 0.0
            val color = args["color"]?.let { asString(it) } ?: page.config.ruleColor
            val id = args["id"]?.let { asString(it) }
            page.currentTargetNodeList().add(
                AstPageNode.HorizontalRule(
                    elementId = id,
                    thicknessMm = thickness,
                    vspaceMm = vspace,
                    leftIndentMm = leftIndent,
                    rightIndentMm = rightIndent,
                    color = color,
                ),
            )
        }

        private fun executeColumnsDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("columns", line)
            page.flushActiveRow()
            page.activeColumns?.let {
                page.nodes.add(it.build())
                page.activeColumns = null
            }

            val gap = args["gap"]?.let { asDouble(it, "gap", line) } ?: 5.0
            val borderPadding = page.config.pageBorder?.takeIf { it.enabled }?.padding ?: AstPaddingSpec(0.0)
            val usableWidth =
                (page.config.widthMm - page.config.leftMarginMm - page.config.rightMarginMm - borderPadding.leftMm - borderPadding.rightMm)
                    .coerceAtLeast(10.0)

            val explicitWidths = args["widths"]?.let { asDoubleList(it, "widths", line) }?.filter { it > 0.0 }.orEmpty()
            val ratios = args["ratios"]?.let { asDoubleList(it, "ratios", line) }?.filter { it > 0.0 }.orEmpty()

            val columnWidths =
                when {
                    explicitWidths.isNotEmpty() -> explicitWidths
                    ratios.isNotEmpty() -> {
                        val totalGap = gap * (ratios.size - 1).coerceAtLeast(0)
                        val available = (usableWidth - totalGap).coerceAtLeast(ratios.size.toDouble())
                        val sumRatios = ratios.sum()
                        ratios.map { r -> available * (r / sumRatios) }
                    }
                    else -> {
                        val count = (args["count"]?.let { asDouble(it, "count", line).toInt() } ?: 2).coerceAtLeast(1)
                        val totalGap = gap * (count - 1)
                        val colWidth = ((usableWidth - totalGap) / count).coerceAtLeast(5.0)
                        List(count) { colWidth }
                    }
                }

            val id = args["id"]?.let { asString(it) }
            page.activeColumns = ColumnsBuilder(elementId = id, columnWidthsMm = columnWidths, gapMm = gap)
        }

        private fun executeColumnBreakDirective(line: Int) {
            val page = requirePageForContent("column_break", line)
            page.flushActiveRow()
            val cols =
                page.activeColumns
                    ?: throw OmnixDslException("'column_break' can only be used inside an active 'columns' section", line)
            cols.nextColumn()
        }

        private fun executeEndColumnsDirective(line: Int) {
            val page = requirePageForContent("end_columns", line)
            page.flushActiveRow()
            val cols =
                page.activeColumns
                    ?: throw OmnixDslException("'end_columns' can only be used to close an active 'columns' section", line)
            page.activeColumns = null
            page.nodes.add(cols.build())
        }

        private fun executeItemDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("item", line)
            val row = page.ensureActiveRow()
            val baseStyle = page.config.defaultItemStyle

            val rawWidth =
                args["width"]?.let { asDouble(it, "width", line) }
                    ?: throw OmnixDslException("'item' requires 'width'", line)
            val rawHeight =
                args["height"]?.let { asDouble(it, "height", line) }
                    ?: throw OmnixDslException("'item' requires 'height'", line)

            val mountBorder =
                args["mount_border"]?.let { asDouble(it, "mount_border", line) }
                    ?: baseStyle.mountBorderMm
            val mountColor =
                args["mount_color"]?.let { normalizeMountColor(asString(it)) }
                    ?: baseStyle.mountColor

            val borderMm =
                args["border"]?.let { coerceBorderThickness(it, row.borderThicknessMm, line) }
                    ?: row.borderThicknessMm
            val borderStyle =
                args["border_style"]?.let { BorderLineStyle.fromString(asString(it)) }
                    ?: if (borderMm <= 0.0) BorderLineStyle.NONE else baseStyle.borderStyle

            val insideFont =
                args["inside_font"]?.let { coerceFontSpec(it, baseStyle.insideFont ?: row.font, line) }
                    ?: baseStyle.insideFont
            val footerFont =
                args["footer_font"]?.let { coerceFontSpec(it, baseStyle.footerFont ?: row.font, line) }
                    ?: baseStyle.footerFont
            val headingFont =
                args["heading_font"]?.let { coerceFontSpec(it, baseStyle.headingFont ?: row.font, line) }
                    ?: baseStyle.headingFont

            val resolvedStyle =
                baseStyle.copy(
                    mountBorderMm = mountBorder,
                    mountColor = mountColor,
                    borderThicknessMm = borderMm,
                    borderStyle = borderStyle,
                    innerBorderHorizontalMm =
                        args["inner_border_horizontal"]?.let { asDouble(it, "inner_border_horizontal", line) }
                            ?: baseStyle.innerBorderHorizontalMm,
                    innerBorderVerticalMm =
                        args["inner_border_vertical"]?.let { asDouble(it, "inner_border_vertical", line) }
                            ?: baseStyle.innerBorderVerticalMm,
                    innerBorderThicknessMm =
                        args["inner_border_thickness"]?.let { asDouble(it, "inner_border_thickness", line) }
                            ?: baseStyle.innerBorderThicknessMm,
                    backgroundColor = args["bg_color"]?.let { asString(it) } ?: baseStyle.backgroundColor,
                    borderColor = args["border_color"]?.let { asString(it) } ?: baseStyle.borderColor,
                    textColor = args["text_color"]?.let { asString(it) } ?: baseStyle.textColor,
                    insideFont = insideFont,
                    insideColor = args["inside_color"]?.let { asString(it) } ?: baseStyle.insideColor,
                    insideAlign =
                        args["inside_align"]?.let { TextBlockAlign.fromString(asString(it), baseStyle.insideAlign) }
                            ?: baseStyle.insideAlign,
                    footerFont = footerFont,
                    footerColor = args["footer_color"]?.let { asString(it) } ?: baseStyle.footerColor,
                    footerAlign =
                        args["footer_align"]?.let { TextBlockAlign.fromString(asString(it), baseStyle.footerAlign) }
                            ?: baseStyle.footerAlign,
                    headingFont = headingFont,
                    headingColor = args["heading_color"]?.let { asString(it) } ?: baseStyle.headingColor,
                    headingOffsetMm =
                        args["heading_offset"]?.let { asDouble(it, "heading_offset", line) }
                            ?: baseStyle.headingOffsetMm,
                    footerOffsetMm =
                        args["footer_offset"]?.let { asDouble(it, "footer_offset", line) }
                            ?: baseStyle.footerOffsetMm,
                    imagePadding =
                        args["image_padding"]?.let { coercePadding(it, "image_padding", line) }
                            ?: baseStyle.imagePadding,
                    imageStretch =
                        args["image_stretch"]?.let { asBoolean(it, "image_stretch", line) }
                            ?: baseStyle.imageStretch,
                    imageGreyscale =
                        args["image_greyscale"]?.let { asBoolean(it, "image_greyscale", line) }
                            ?: baseStyle.imageGreyscale,
                )

            val headingText = args["heading"]?.let { asString(it) } ?: ""
            val heading =
                if (headingText.isNotEmpty()) {
                    AstItemHeading(
                        text = headingText,
                        align =
                            args["heading_align"]?.let { TextBlockAlign.fromString(asString(it), TextBlockAlign.CENTER) }
                                ?: TextBlockAlign.CENTER,
                        font = headingFont ?: row.font,
                        offsetMm = resolvedStyle.headingOffsetMm,
                        spanCount = (args["heading_span"]?.let { asDouble(it, "heading_span", line).toInt() } ?: 1).coerceAtLeast(1),
                        color = resolvedStyle.headingColor,
                    )
                } else {
                    null
                }

            val itemWidth = rawWidth + resolvedStyle.sizeAdjustMm
            val itemHeight = rawHeight + resolvedStyle.sizeAdjustMm
            val shape = ItemBoxShape.fromString(args["shape"]?.let { asString(it) })
            val path = args["path"]?.let { asString(it) }?.takeIf { it.isNotBlank() }

            row.items.add(
                AstRowItem.ItemBox(
                    elementId = args["id"]?.let { asString(it) },
                    referenceItemId = args["item_id"]?.let { asString(it) },
                    itemWidthMm = itemWidth,
                    itemHeightMm = itemHeight,
                    mountBorderMm = mountBorder,
                    widthMm = itemWidth + 2.0 * mountBorder,
                    heightMm = itemHeight + 2.0 * mountBorder,
                    shape = shape,
                    insideText = args["inside"]?.let { asString(it) } ?: "",
                    footerLeftText = args["footer_left"]?.let { asString(it) } ?: "",
                    footerCenterText = args["footer_center"]?.let { asString(it) } ?: "",
                    footerRightText = args["footer_right"]?.let { asString(it) } ?: "",
                    heading = heading,
                    style = resolvedStyle,
                    apexMm = args["apex"]?.let { asDouble(it, "apex", line) } ?: 0.0,
                    cornerMm = args["corner"]?.let { asDouble(it, "corner", line) } ?: 0.0,
                    path = path,
                    showFrame = borderMm > 0.0 && borderStyle != BorderLineStyle.NONE,
                ),
            )
        }

        private fun executeImageDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("image", line)
            val row = page.ensureActiveRow()
            val baseStyle = page.config.defaultItemStyle

            val width =
                args["width"]?.let { asDouble(it, "width", line) }
                    ?: throw OmnixDslException("'image' requires 'width'", line)
            val height =
                args["height"]?.let { asDouble(it, "height", line) }
                    ?: throw OmnixDslException("'image' requires 'height'", line)
            val path = args["path"]?.let { asString(it) } ?: ""

            val borderMm = args["border"]?.let { coerceBorderThickness(it, row.borderThicknessMm, line) } ?: row.borderThicknessMm
            val mountBorder =
                args["mount_border"]?.let { asDouble(it, "mount_border", line) }
                    ?: if (borderMm > 0.0) baseStyle.mountBorderMm else 0.0
            val mountColor = args["mount_color"]?.let { normalizeMountColor(asString(it)) } ?: baseStyle.mountColor
            val padding = args["padding"]?.let { coercePadding(it, "padding", line) } ?: AstPaddingSpec(0.0)
            val footerFont = args["footer_font"]?.let { coerceFontSpec(it, baseStyle.footerFont ?: row.font, line) } ?: baseStyle.footerFont
            val headingFont = args["heading_font"]?.let { coerceFontSpec(it, baseStyle.headingFont ?: row.font, line) } ?: baseStyle.headingFont

            val resolvedStyle =
                baseStyle.copy(
                    mountBorderMm = mountBorder,
                    mountColor = mountColor,
                    borderThicknessMm = borderMm,
                    borderStyle = if (borderMm > 0.0) BorderLineStyle.SOLID else BorderLineStyle.NONE,
                    footerFont = footerFont,
                    footerColor = args["footer_color"]?.let { asString(it) } ?: baseStyle.footerColor,
                    footerAlign =
                        args["footer_align"]?.let { TextBlockAlign.fromString(asString(it), baseStyle.footerAlign) }
                            ?: baseStyle.footerAlign,
                    footerOffsetMm = args["footer_offset"]?.let { asDouble(it, "footer_offset", line) } ?: baseStyle.footerOffsetMm,
                    headingFont = headingFont,
                    headingColor = args["heading_color"]?.let { asString(it) } ?: baseStyle.headingColor,
                    headingOffsetMm = args["heading_offset"]?.let { asDouble(it, "heading_offset", line) } ?: baseStyle.headingOffsetMm,
                    imagePadding = padding,
                    imageStretch = args["image_stretch"]?.let { asBoolean(it, "image_stretch", line) } ?: false,
                    imageGreyscale = args["image_greyscale"]?.let { asBoolean(it, "image_greyscale", line) } ?: false,
                )

            val headingText = args["heading"]?.let { asString(it) } ?: ""
            val heading =
                if (headingText.isNotEmpty()) {
                    AstItemHeading(
                        text = headingText,
                        align =
                            args["heading_align"]?.let { TextBlockAlign.fromString(asString(it), TextBlockAlign.CENTER) }
                                ?: TextBlockAlign.CENTER,
                        font = headingFont ?: row.font,
                        offsetMm = resolvedStyle.headingOffsetMm,
                        spanCount = (args["heading_span"]?.let { asDouble(it, "heading_span", line).toInt() } ?: 1).coerceAtLeast(1),
                        color = resolvedStyle.headingColor,
                    )
                } else {
                    null
                }

            row.items.add(
                AstRowItem.ItemBox(
                    elementId = args["id"]?.let { asString(it) },
                    referenceItemId = null,
                    itemWidthMm = width,
                    itemHeightMm = height,
                    mountBorderMm = mountBorder,
                    widthMm = width + 2.0 * mountBorder,
                    heightMm = height + 2.0 * mountBorder,
                    shape = ItemBoxShape.RECTANGLE,
                    insideText = "",
                    footerLeftText = args["footer_left"]?.let { asString(it) } ?: "",
                    footerCenterText = args["footer_center"]?.let { asString(it) } ?: "",
                    footerRightText = args["footer_right"]?.let { asString(it) } ?: "",
                    heading = heading,
                    style = resolvedStyle,
                    path = path,
                    showFrame = borderMm > 0.0,
                ),
            )
        }

        private fun executeSpacerDirective(
            args: Map<String, Any?>,
            line: Int,
        ) {
            val page = requirePageForContent("spacer", line)
            val row = page.ensureActiveRow()
            val width = args["width"]?.let { asDouble(it, "width", line) } ?: 10.0
            val height = args["height"]?.let { asDouble(it, "height", line) } ?: 0.1
            val id = args["id"]?.let { asString(it) }
            row.items.add(AstRowItem.SpacerBox(elementId = id, widthMm = width, heightMm = height))
        }

        private fun executeTextDirective(
            args: Map<String, Any?>,
            isParagraph: Boolean,
            line: Int,
        ) {
            val directiveName = if (isParagraph) "paragraph" else "text"
            val page = requirePageForContent(directiveName, line)
            page.flushActiveRow()

            val text = args["text"]?.let { asString(it) } ?: ""
            val font = args["font"]?.let { coerceFontSpec(it, page.config.defaultFont, line) } ?: page.config.defaultFont
            val defaultAlign = if (isParagraph) TextBlockAlign.JUSTIFY else TextBlockAlign.CENTER
            val align = TextBlockAlign.fromString(args["align"]?.let { asString(it) }, defaultAlign)
            val vspace = args["vspace"]?.let { asDouble(it, "vspace", line) } ?: 0.0
            val leftIndent = args["left_indent"]?.let { asDouble(it, "left_indent", line) } ?: 0.0
            val rightIndent = args["right_indent"]?.let { asDouble(it, "right_indent", line) } ?: 0.0
            val color = args["color"]?.let { asString(it) } ?: page.config.textColor

            val borderMm = args["border"]?.let { coerceBorderThickness(it, 0.25, line) } ?: 0.0
            val borderStyle = args["border_style"]?.let { BorderLineStyle.fromString(asString(it)) } ?: BorderLineStyle.SOLID
            val defaultBoxWidth = if (isParagraph) BoxWidthSpec.FullWidth else BoxWidthSpec.FitContent
            val boxWidth = args["box_width"]?.let { coerceBoxWidth(it, defaultBoxWidth, line) } ?: defaultBoxWidth
            val defaultPadding = if (isParagraph) AstPaddingSpec(2.5) else AstPaddingSpec(2.0)
            val boxPadding = args["padding"]?.let { coercePadding(it, "padding", line) } ?: defaultPadding
            val cornerRadius = args["corner_radius"]?.let { asDouble(it, "corner_radius", line) } ?: 0.0
            val borderColor = args["border_color"]?.let { asString(it) } ?: page.config.ruleColor
            val bgColor = args["bg_color"]?.let { asString(it) } ?: "transparent"

            val imagePath = args["image_path"]?.let { asString(it) }?.takeIf { it.isNotBlank() }
            if (isParagraph && imagePath != null) {
                val imgWidth = args["image_width"]?.let { asDouble(it, "image_width", line) } ?: 40.0
                val imgHeight = args["image_height"]?.let { asDouble(it, "image_height", line) } ?: 40.0
                val imgPos = args["image_position"]?.let { asString(it).lowercase() } ?: "left"
                val imgCaption = args["image_caption"]?.let { asString(it) } ?: ""

                val baseStyle = page.config.defaultItemStyle
                val imageBox =
                    AstRowItem.ItemBox(
                        elementId = args["id"]?.let { asString(it) + "_img" },
                        path = imagePath,
                        itemWidthMm = imgWidth,
                        itemHeightMm = imgHeight,
                        mountBorderMm = 0.0,
                        widthMm = imgWidth,
                        heightMm = imgHeight,
                        insideText = "",
                        footerCenterText = imgCaption,
                        showFrame = borderMm > 0.0,
                        style =
                            baseStyle.copy(
                                borderThicknessMm = borderMm,
                                borderStyle = if (borderMm > 0.0) borderStyle else BorderLineStyle.NONE,
                            ),
                    )
                val imageRow =
                    AstPageNode.ItemRow(
                        elementId = args["id"]?.let { asString(it) + "_row" },
                        align = RowAlignmentMode.FIXED,
                        valign = RowVerticalAlign.TOP,
                        font = font,
                        borderThicknessMm = borderMm,
                        horizontalSpacingMm = 0.0,
                        verticalSpacingMm = vspace,
                        items = listOf(imageBox),
                    )

                val textBox =
                    AstPageNode.TextBlock(
                        elementId = args["id"]?.let { asString(it) },
                        text = text,
                        isParagraph = true,
                        font = font,
                        align = align,
                        leftIndentMm = leftIndent,
                        rightIndentMm = rightIndent,
                        vspaceMm = vspace,
                        color = color,
                        boxBorderThicknessMm = borderMm,
                        boxBorderStyle = borderStyle,
                        boxWidth = boxWidth,
                        boxPadding = boxPadding,
                        boxCornerRadiusMm = cornerRadius,
                        boxBorderColor = borderColor,
                        boxBackgroundColor = bgColor,
                    )

                val gapMm = page.config.horizontalSpacingMm.coerceAtLeast(3.0)
                val baseUsableWidth = page.config.widthMm - page.config.leftMarginMm - page.config.rightMarginMm
                val totalUsableWidth = (baseUsableWidth - leftIndent - rightIndent).coerceAtLeast(imgWidth + 20.0)
                val textColWidth = (totalUsableWidth - imgWidth - gapMm).coerceAtLeast(20.0)

                val (colWidths, columns) =
                    if (imgPos == "right") {
                        listOf(textColWidth, imgWidth) to listOf(listOf(textBox), listOf(imageRow))
                    } else {
                        listOf(imgWidth, textColWidth) to listOf(listOf(imageRow), listOf(textBox))
                    }

                page.currentTargetNodeList().add(
                    AstPageNode.MultiColumnSection(
                        elementId = args["id"]?.let { asString(it) },
                        columnWidthsMm = colWidths,
                        gapMm = gapMm,
                        columns = columns,
                    ),
                )
                return
            }

            page.currentTargetNodeList().add(
                AstPageNode.TextBlock(
                    elementId = args["id"]?.let { asString(it) },
                    text = text,
                    isParagraph = isParagraph,
                    font = font,
                    align = align,
                    leftIndentMm = leftIndent,
                    rightIndentMm = rightIndent,
                    vspaceMm = vspace,
                    color = color,
                    boxBorderThicknessMm = borderMm,
                    boxBorderStyle = borderStyle,
                    boxWidth = boxWidth,
                    boxPadding = boxPadding,
                    boxCornerRadiusMm = cornerRadius,
                    boxBorderColor = borderColor,
                    boxBackgroundColor = bgColor,
                ),
            )
        }

        // =====================================================================
        // Expression Evaluation & Value Constructors
        // =====================================================================

        private fun evalExpr(
            expr: Expr,
            preserveRunningPlaceholders: Boolean = false,
        ): Any? =
            when (expr) {
                is NumberLiteral -> expr.value
                is BooleanLiteral -> expr.value
                is StringTemplateExpr -> evalStringInterpolation(expr.rawValue, expr.line, preserveRunningPlaceholders)
                is ListLiteralExpr -> expr.elements.map { evalExpr(it, preserveRunningPlaceholders) }
                is VarExpr -> resolveVariable(expr.name, expr.line)
                is PropertyAccessExpr -> {
                    val receiver = evalExpr(expr.receiver, preserveRunningPlaceholders)
                    resolveProperty(receiver, expr.propertyName)
                }
                is IndexAccessExpr -> {
                    val receiver = evalExpr(expr.receiver, preserveRunningPlaceholders)
                    val idxVal = evalExpr(expr.indexExpr, preserveRunningPlaceholders)
                    when (receiver) {
                        is Map<*, *> -> receiver[asString(idxVal)] ?: ""
                        is List<*> -> {
                            val idx = (idxVal as? Number)?.toInt() ?: 0
                            receiver.getOrNull(idx)
                        }
                        else -> ""
                    }
                }
                is CallExpr -> evalCallExpr(expr, preserveRunningPlaceholders)
                is UnaryExpr -> {
                    val v = evalExpr(expr.operand, preserveRunningPlaceholders)
                    when (expr.op) {
                        "-" -> -asDouble(v, "unary '-'", expr.line)
                        "not" -> !isTruthy(v)
                        else -> throw OmnixDslException("Unknown unary operator '${expr.op}'", expr.line)
                    }
                }
                is BinaryExpr -> evalBinaryExpr(expr, preserveRunningPlaceholders)
            }

        private fun evalCallExpr(
            expr: CallExpr,
            preserveRunningPlaceholders: Boolean,
        ): Any? =
            when (expr.name) {
                "font" -> {
                    val spec = directiveSpecs.getValue("font")
                    val bound = bindArguments("font", spec, expr.args, expr.line, preserveRunningPlaceholders)
                    parseFontArgs(bound, expr.line)
                }
                "padding" -> {
                    val spec =
                        DirectiveSpec(
                            positionalParams = listOf("left", "right", "top", "bottom"),
                            allAllowedParams = setOf("all", "horizontal", "vertical", "left", "right", "top", "bottom"),
                        )
                    val positionalCount = expr.args.count { it is PositionalArg }
                    val bound = bindArguments("padding", spec, expr.args, expr.line, preserveRunningPlaceholders)
                    parsePaddingConstructor(bound, positionalCount, expr.line)
                }
                "empty" -> {
                    if (expr.args.size != 1) {
                        throw OmnixDslException("'empty(...)' expects exactly 1 argument (got ${expr.args.size})", expr.line)
                    }
                    val arg = expr.args[0]
                    val v =
                        when (arg) {
                            is PositionalArg -> evalExpr(arg.expr, preserveRunningPlaceholders)
                            is NamedArg -> evalExpr(arg.expr, preserveRunningPlaceholders)
                            is SpreadArg -> throw OmnixDslException("Spread argument not allowed in 'empty(...)'", expr.line)
                        }
                    when (v) {
                        null -> true
                        is String -> v.isBlank()
                        is Collection<*> -> v.isEmpty()
                        is Map<*, *> -> v.isEmpty()
                        else -> false
                    }
                }
                "not_empty" -> {
                    if (expr.args.size != 1) {
                        throw OmnixDslException("'not_empty(...)' expects exactly 1 argument (got ${expr.args.size})", expr.line)
                    }
                    val arg = expr.args[0]
                    val v =
                        when (arg) {
                            is PositionalArg -> evalExpr(arg.expr, preserveRunningPlaceholders)
                            is NamedArg -> evalExpr(arg.expr, preserveRunningPlaceholders)
                            is SpreadArg -> throw OmnixDslException("Spread argument not allowed in 'not_empty(...)'", expr.line)
                        }
                    when (v) {
                        null -> false
                        is String -> v.isNotBlank()
                        is Collection<*> -> v.isNotEmpty()
                        is Map<*, *> -> v.isNotEmpty()
                        else -> true
                    }
                }
                else -> throw OmnixDslException(
                    "Unknown value constructor '${expr.name}(...)' (supported constructors: font, padding, empty, not_empty)",
                    expr.line,
                )
            }

        private fun parseFontArgs(
            bound: Map<String, Any?>,
            line: Int,
        ): DslFontValue {
            val fontObj = bound["font"] ?: bound["family"]
            val baseFont =
                when (fontObj) {
                    is AstFontSpec ->
                        DslFontValue(
                            family = fontObj.family,
                            sizePt = fontObj.sizePt,
                            style = fontObj.style,
                            charSpacingMm = fontObj.charSpacingMm,
                            lineLeadingMm = fontObj.lineLeadingMm,
                        )
                    is DslFontValue -> fontObj
                    else -> null
                }
            val rawFamily =
                if (fontObj is AstFontSpec || fontObj is DslFontValue) {
                    null
                } else {
                    bound["family"]?.let { asString(it) }
                }
            val sizePt = bound["size"]?.let { asDouble(it, "size", line) } ?: baseFont?.sizePt
            val styleStr = bound["style"]?.let { asString(it) } ?: baseFont?.style?.dslName
            val charSpacing = bound["char_spacing"]?.let { asDouble(it, "char_spacing", line) } ?: baseFont?.charSpacingMm
            val lineLeading = bound["line_leading"]?.let { asDouble(it, "line_leading", line) } ?: baseFont?.lineLeadingMm
            return DslFontValue.fromFamilyAndSize(
                rawFamily = rawFamily ?: baseFont?.family,
                sizePt = sizePt,
                explicitStyle = styleStr,
                charSpacingMm = charSpacing,
                lineLeadingMm = lineLeading,
            )
        }

        private fun parsePaddingConstructor(
            bound: Map<String, Any?>,
            positionalCount: Int,
            line: Int,
        ): AstPaddingSpec {
            if (bound.containsKey("all")) {
                val all = asDouble(bound["all"], "all", line)
                return AstPaddingSpec(all)
            }
            if (bound.containsKey("horizontal") || bound.containsKey("vertical")) {
                val h = bound["horizontal"]?.let { asDouble(it, "horizontal", line) } ?: 0.0
                val v = bound["vertical"]?.let { asDouble(it, "vertical", line) } ?: 0.0
                return AstPaddingSpec(
                    leftMm = bound["left"]?.let { asDouble(it, "left", line) } ?: h,
                    rightMm = bound["right"]?.let { asDouble(it, "right", line) } ?: h,
                    topMm = bound["top"]?.let { asDouble(it, "top", line) } ?: v,
                    bottomMm = bound["bottom"]?.let { asDouble(it, "bottom", line) } ?: v,
                )
            }
            return when (positionalCount) {
                0 ->
                    AstPaddingSpec(
                        leftMm = bound["left"]?.let { asDouble(it, "left", line) } ?: 0.0,
                        rightMm = bound["right"]?.let { asDouble(it, "right", line) } ?: 0.0,
                        topMm = bound["top"]?.let { asDouble(it, "top", line) } ?: 0.0,
                        bottomMm = bound["bottom"]?.let { asDouble(it, "bottom", line) } ?: 0.0,
                    )
                1 -> {
                    val all = asDouble(bound["left"], "padding", line)
                    AstPaddingSpec(all)
                }
                2 -> {
                    val h = asDouble(bound["left"], "horizontal", line)
                    val v = asDouble(bound["right"], "vertical", line)
                    AstPaddingSpec(horizontalMm = h, verticalMm = v)
                }
                4 ->
                    AstPaddingSpec(
                        leftMm = asDouble(bound["left"], "left", line),
                        rightMm = asDouble(bound["right"], "right", line),
                        topMm = asDouble(bound["top"], "top", line),
                        bottomMm = asDouble(bound["bottom"], "bottom", line),
                    )
                else -> throw OmnixDslException("'padding(...)' expects 1, 2, or 4 positional arguments (got $positionalCount)", line)
            }
        }

        private fun evalStringInterpolation(
            raw: String,
            line: Int,
            preserveRunningPlaceholders: Boolean,
        ): String {
            if (!raw.contains('{') && !raw.contains("\\}")) return raw
            val segments = mutableListOf<Pair<Boolean, String>>() // isPlaceholder to text
            val literalBuf = StringBuilder()
            var hadEmptyPlaceholder = false
            var i = 0
            while (i < raw.length) {
                if (raw[i] == '\\' && i + 1 < raw.length && (raw[i + 1] == '{' || raw[i + 1] == '}')) {
                    literalBuf.append(raw[i + 1])
                    i += 2
                    continue
                }
                if (raw[i] == '{') {
                    if (literalBuf.isNotEmpty()) {
                        segments.add(false to literalBuf.toString())
                        literalBuf.clear()
                    }
                    val closeIdx = findClosingBrace(raw, i + 1, line)
                    val innerExprText = raw.substring(i + 1, closeIdx).trim()
                    if (innerExprText.isEmpty()) {
                        throw OmnixDslException("Empty '{}' interpolation in string", line)
                    }
                    val basePlaceholder = innerExprText.substringBefore(':').trim()
                    if (preserveRunningPlaceholders && basePlaceholder.lowercase() in RUNNING_PLACEHOLDER_NAMES && !isVariableInScope(basePlaceholder)) {
                        segments.add(false to "{$innerExprText}")
                    } else {
                        val subTokens = Lexer(innerExprText).tokenize()
                        val subExpr = Parser(subTokens).parseSingleExpression()
                        val evaluated = asString(evalExpr(subExpr, preserveRunningPlaceholders))
                        if (evaluated.isBlank()) {
                            hadEmptyPlaceholder = true
                        }
                        segments.add(true to evaluated)
                    }
                    i = closeIdx + 1
                } else {
                    literalBuf.append(raw[i])
                    i++
                }
            }
            if (literalBuf.isNotEmpty()) {
                segments.add(false to literalBuf.toString())
            }
            return collapseSmartBlankLines(segments, hadEmptyPlaceholder)
        }

        private fun findClosingBrace(
            raw: String,
            startIndex: Int,
            line: Int,
        ): Int {
            var idx = startIndex
            var inQuotes = false
            while (idx < raw.length) {
                val c = raw[idx]
                if (c == '"' && (idx == startIndex || raw[idx - 1] != '\\')) {
                    inQuotes = !inQuotes
                } else if (!inQuotes && c == '}') {
                    return idx
                }
                idx++
            }
            throw OmnixDslException("Unterminated '{...}' interpolation in string", line)
        }

        private fun evalBinaryExpr(
            expr: BinaryExpr,
            preserveRunningPlaceholders: Boolean,
        ): Any? {
            return when (expr.op) {
                "and" -> isTruthy(evalExpr(expr.left, preserveRunningPlaceholders)) && isTruthy(evalExpr(expr.right, preserveRunningPlaceholders))
                "or" -> isTruthy(evalExpr(expr.left, preserveRunningPlaceholders)) || isTruthy(evalExpr(expr.right, preserveRunningPlaceholders))
                "??" -> {
                    val leftVal = evalExpr(expr.left, preserveRunningPlaceholders)
                    if (leftVal == null || (leftVal is String && leftVal.isEmpty())) {
                        evalExpr(expr.right, preserveRunningPlaceholders)
                    } else {
                        leftVal
                    }
                }
                "==" -> valuesEqual(evalExpr(expr.left, preserveRunningPlaceholders), evalExpr(expr.right, preserveRunningPlaceholders))
                "!=" -> !valuesEqual(evalExpr(expr.left, preserveRunningPlaceholders), evalExpr(expr.right, preserveRunningPlaceholders))
                "<", "<=", ">", ">=" -> {
                    val l = asDouble(evalExpr(expr.left, preserveRunningPlaceholders), expr.op, expr.line)
                    val r = asDouble(evalExpr(expr.right, preserveRunningPlaceholders), expr.op, expr.line)
                    when (expr.op) {
                        "<" -> l < r
                        "<=" -> l <= r
                        ">" -> l > r
                        else -> l >= r
                    }
                }
                "+" -> {
                    val l = evalExpr(expr.left, preserveRunningPlaceholders)
                    val r = evalExpr(expr.right, preserveRunningPlaceholders)
                    if (l is Number && r is Number) {
                        l.toDouble() + r.toDouble()
                    } else {
                        asString(l) + asString(r)
                    }
                }
                "-" -> asDouble(evalExpr(expr.left, preserveRunningPlaceholders), "-", expr.line) - asDouble(evalExpr(expr.right, preserveRunningPlaceholders), "-", expr.line)
                "*" -> asDouble(evalExpr(expr.left, preserveRunningPlaceholders), "*", expr.line) * asDouble(evalExpr(expr.right, preserveRunningPlaceholders), "*", expr.line)
                "/" -> {
                    val divisor = asDouble(evalExpr(expr.right, preserveRunningPlaceholders), "/", expr.line)
                    if (divisor == 0.0) throw OmnixDslException("Division by zero", expr.line)
                    asDouble(evalExpr(expr.left, preserveRunningPlaceholders), "/", expr.line) / divisor
                }
                else -> throw OmnixDslException("Unknown binary operator '${expr.op}'", expr.line)
            }
        }

        private fun isVariableInScope(name: String): Boolean = scopes.any { name in it }

        private fun resolveVariable(
            name: String,
            line: Int,
        ): Any? {
            if (name == "null") return null
            for (i in scopes.indices.reversed()) {
                val scope = scopes.elementAt(i)
                if (name in scope) {
                    return scope[name]
                }
            }
            throw OmnixDslException(
                "Unknown variable '$name' (string and enum literals must be quoted with \"...\")",
                line,
            )
        }

        private fun setVariable(
            name: String,
            value: Any?,
        ) {
            for (i in scopes.indices.reversed()) {
                val scope = scopes.elementAt(i)
                if (name in scope) {
                    scope[name] = value
                    return
                }
            }
            scopes.last()[name] = value
        }

        private fun resolveProperty(
            receiver: Any?,
            prop: String,
        ): Any? =
            when (receiver) {
                null -> ""
                is DslPageSetObject -> receiver.getProperty(prop)
                is DslPageObject -> receiver.getProperty(prop)
                is DslCustomFontObject -> receiver.getProperty(prop)
                is DslElementObject -> receiver.getProperty(prop)
                is AlbumEasyCustomFont ->
                    when (prop) {
                        "alias" -> receiver.alias
                        "family", "name", "font_name" -> receiver.fontName
                        else -> null
                    }
                is AstFontSpec ->
                    when (prop) {
                        "family" -> receiver.family
                        "size" -> receiver.sizePt
                        "style" -> receiver.style.dslName
                        "char_spacing" -> receiver.charSpacingMm
                        "line_leading" -> receiver.lineLeadingMm
                        else -> null
                    }
                is DslFontValue ->
                    when (prop) {
                        "family" -> receiver.family ?: ""
                        "size" -> receiver.sizePt
                        "style" -> receiver.style?.dslName ?: ""
                        "char_spacing" -> receiver.charSpacingMm
                        "line_leading" -> receiver.lineLeadingMm
                        else -> null
                    }
                is AstPaddingSpec ->
                    when (prop) {
                        "left" -> receiver.leftMm
                        "right" -> receiver.rightMm
                        "top" -> receiver.topMm
                        "bottom" -> receiver.bottomMm
                        else -> null
                    }
                is Map<*, *> -> receiver[prop] ?: ""
                else -> null
            }

        private fun isTruthy(value: Any?): Boolean =
            when (value) {
                null -> false
                is Boolean -> value
                is Number -> value.toDouble() != 0.0
                is String -> value.isNotBlank()
                is Collection<*> -> value.isNotEmpty()
                else -> true
            }

        private fun valuesEqual(
            a: Any?,
            b: Any?,
        ): Boolean {
            if (a is Number && b is Number) {
                return a.toDouble() == b.toDouble()
            }
            return a == b
        }

        private fun asString(value: Any?): String =
            when (value) {
                null -> ""
                is Double -> {
                    if (value == value.toLong().toDouble()) {
                        value.toLong().toString()
                    } else {
                        value.toString()
                    }
                }
                else -> value.toString()
            }

        private fun asDouble(
            value: Any?,
            paramName: String,
            line: Int,
        ): Double =
            when (value) {
                is Number -> value.toDouble()
                is String ->
                    value.toDoubleOrNull()
                        ?: throw OmnixDslException("Expected number for '$paramName', got \"$value\"", line)
                else -> throw OmnixDslException("Expected number for '$paramName', got '${value ?: "null"}'", line)
            }

        private fun asDoubleList(
            value: Any?,
            paramName: String,
            line: Int,
        ): List<Double> =
            when (value) {
                is List<*> -> value.map { asDouble(it, paramName, line) }
                else -> throw OmnixDslException("Expected list of numbers for '$paramName'", line)
            }

        private fun asBoolean(
            value: Any?,
            paramName: String,
            line: Int,
        ): Boolean =
            when (value) {
                is Boolean -> value
                else -> throw OmnixDslException("Expected boolean (true or false) for '$paramName', got '${value ?: "null"}'", line)
            }

        private fun coerceFontSpec(
            value: Any?,
            base: AstFontSpec,
            line: Int,
        ): AstFontSpec =
            when (value) {
                is AstFontSpec -> value
                is DslFontValue -> value.resolveAgainst(base)
                is String -> DslFontValue.fromFamilyAndSize(value).resolveAgainst(base)
                else -> throw OmnixDslException("Expected font(...) value, got '${value ?: "null"}'", line)
            }

        private fun coercePadding(
            value: Any?,
            paramName: String,
            line: Int,
        ): AstPaddingSpec =
            when (value) {
                is AstPaddingSpec -> value
                is Number -> AstPaddingSpec(value.toDouble())
                else -> throw OmnixDslException("Expected number or padding(...) for '$paramName', got '${value ?: "null"}'", line)
            }

        private fun coerceBorderThickness(
            value: Any?,
            defaultWhenTrueMm: Double,
            line: Int,
        ): Double =
            when (value) {
                is Boolean -> if (value) defaultWhenTrueMm else 0.0
                is Number -> value.toDouble().coerceAtLeast(0.0)
                else -> throw OmnixDslException(
                    "Expected boolean (true/false) or number in mm for 'border', got '${value ?: "null"}'",
                    line,
                )
            }

        private fun coerceBoxWidth(
            value: Any?,
            defaultSpec: BoxWidthSpec,
            line: Int,
        ): BoxWidthSpec =
            when (value) {
                is Number -> BoxWidthSpec.FixedMm(value.toDouble())
                is String ->
                    when (value.trim().lowercase()) {
                        "fit", "fit_content" -> BoxWidthSpec.FitContent
                        "full", "full_width" -> BoxWidthSpec.FullWidth
                        else ->
                            value.toDoubleOrNull()?.let { BoxWidthSpec.FixedMm(it) }
                                ?: defaultSpec
                    }
                else -> throw OmnixDslException("Expected \"fit\", \"full\", or number in mm for 'box_width'", line)
            }
    }
}

typealias OmnixDslParser = OmnixAstBuilder
