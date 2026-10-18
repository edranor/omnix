@file:Suppress(
    "UndocumentedPublicClass",
    "UndocumentedPublicFunction",
    "LongMethod",
    "CyclomaticComplexMethod",
    "NestedBlockDepth",
    "ComplexCondition",
)

package org.edranor.omnix.feature.reports.domain.dsl

import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import kotlin.math.round

/**
 * Result of emitting an [OmnixAlbumAst] to AlbumEasy 4.x `.txt` format.
 */
data class AlbumEasyEmissionResult(
    val content: String,
    val warnings: List<String>,
)

/**
 * Compiles a canonical [OmnixAlbumAst] into standard AlbumEasy 4.x `.txt` source code.
 *
 * Clean Omnix font specs (`Helvetica`, `Times`, `Courier`, `bold`, `italic`) and alignment
 * enums (`fixed`, `equal`, `left`, `center`, `right`, `justify`) are translated into AlbumEasy
 * codes (`HN`, `TB`, `ROW_START_FS`, `ROW_START_ES`, etc.) strictly at this emission boundary.
 */
class AlbumEasyAstEmitter {
    fun emit(ast: OmnixAlbumAst): String = emitWithWarnings(ast).content

    fun emitWithWarnings(ast: OmnixAlbumAst): AlbumEasyEmissionResult {
        val sb = StringBuilder()
        val warnings = ast.warnings.toMutableList()

        val allUsedFonts = collectAllFonts(ast)
        val effectiveCustomFonts = ast.customFonts.toMutableList()
        val customFontAliases = effectiveCustomFonts.map { it.alias.lowercase() }.toMutableSet()
        val customFontsByFamily = effectiveCustomFonts.associateBy({ it.fontName.lowercase() }, { it.alias }).toMutableMap()
        for (cf in effectiveCustomFonts) {
            customFontsByFamily[cf.alias.lowercase()] = cf.alias
        }
        val customFontsBySpec = mutableMapOf<Pair<String, FontStyleSpec>, String>()

        for (font in allUsedFonts) {
            val cleanedFamily = cleanFamilyName(font.family)
            val lowerFamily = cleanedFamily.lowercase()
            if (isStandardAlbumEasyFamily(lowerFamily)) continue

            val matchedExisting =
                effectiveCustomFonts.firstOrNull {
                    it.alias.equals(cleanedFamily, ignoreCase = true) ||
                        it.fontName.equals(cleanedFamily, ignoreCase = true) ||
                        it.fontName.equals(resolveSystemFontName(font), ignoreCase = true)
                }

            if (matchedExisting != null && font.style == FontStyleSpec.NORMAL) {
                customFontsBySpec[lowerFamily to font.style] = matchedExisting.alias
                customFontsByFamily[lowerFamily] = matchedExisting.alias
                continue
            }

            val fontName = resolveSystemFontName(font)
            val existingFace =
                effectiveCustomFonts.firstOrNull {
                    it.fontName.equals(fontName, ignoreCase = true)
                }

            if (existingFace != null) {
                customFontsBySpec[lowerFamily to font.style] = existingFace.alias
            } else {
                val alias = resolveFontAlias(font, customFontAliases)
                val synthesized = AlbumEasyCustomFont(alias = alias, fontName = fontName)
                effectiveCustomFonts.add(synthesized)
                customFontAliases.add(alias.lowercase())
                customFontsByFamily[lowerFamily] = alias
                customFontsByFamily[fontName.lowercase()] = alias
                customFontsBySpec[lowerFamily to font.style] = alias
            }
        }

        fun resolveAeFontCode(font: AstFontSpec): String =
            toAlbumEasyFontCode(font, customFontsByFamily, customFontAliases, customFontsBySpec)

        val base = ast.defaultPageConfig

        // 1. Document preamble
        sb.appendLine("ALBUM_TITLE (\"${escapeAeString(ast.title)}\")")
        sb.appendLine("ALBUM_AUTHOR (\"${escapeAeString(ast.author)}\")")
        sb.appendLine("ALBUM_PAGES_SIZE (${fmt(base.widthMm)} ${fmt(base.heightMm)})")
        emitMarginsCommand(sb, base)
        sb.appendLine("ALBUM_PAGES_SPACING (${fmt(base.horizontalSpacingMm)} ${fmt(base.verticalSpacingMm)})")

        if (effectiveCustomFonts.isNotEmpty()) {
            sb.appendLine()
            for (font in effectiveCustomFonts) {
                sb.appendLine("ALBUM_DEFINE_FONT (${font.alias} \"${escapeAeString(font.fontName)}\")")
            }
        }

        sb.appendLine()
        emitHeaderCommands(sb, base.aboveBorderHeader, base.insideBorderHeader, ::resolveAeFontCode, warnings)
        val effectiveBaseFooter = base.pageFooter ?: base.footer?.takeIf { it.position != RunningBandPosition.INSIDE_BORDER }
        emitFooterCommands(sb, effectiveBaseFooter, ::resolveAeFontCode)
        emitBorderCommands(sb, base.pageBorder)
        base.cropMarks?.takeIf { it.enabled }?.let { cm ->
            sb.appendLine("ALBUM_PAGES_CROP_MARKS (${fmt(cm.lengthMm)} ${fmt(cm.offsetMm)} ${fmt(cm.thicknessMm)})")
        }

        var activeLeft = base.leftMarginMm
        var activeRight = base.rightMarginMm
        var activeTop = base.topMarginMm
        var activeBottom = base.bottomMarginMm
        var activeMirror = base.mirrorMargins
        var activeBorder = base.pageBorder
        var activeAboveHeader = base.aboveBorderHeader
        var activeInsideHeader = base.insideBorderHeader
        var activeFooter = effectiveBaseFooter

        for (page in ast.pages) {
            sb.appendLine()
            val cfg = page.config

            if (cfg.pageBorder != activeBorder) {
                emitBorderCommands(sb, cfg.pageBorder)
                activeBorder = cfg.pageBorder
            }
            if (cfg.aboveBorderHeader != activeAboveHeader || cfg.insideBorderHeader != activeInsideHeader) {
                emitHeaderCommands(
                    sb = sb,
                    aboveHeader = cfg.aboveBorderHeader,
                    insideHeader = cfg.insideBorderHeader,
                    resolveAeFontCode = ::resolveAeFontCode,
                    warnings = warnings,
                    activeAboveHeader = activeAboveHeader,
                    activeInsideHeader = activeInsideHeader,
                )
                activeAboveHeader = cfg.aboveBorderHeader
                activeInsideHeader = cfg.insideBorderHeader
            }
            val effectivePageFooter = cfg.pageFooter ?: cfg.footer?.takeIf { it.position != RunningBandPosition.INSIDE_BORDER }
            if (effectivePageFooter != activeFooter) {
                emitFooterCommands(sb, effectivePageFooter, ::resolveAeFontCode)
                activeFooter = effectivePageFooter
            }

            sb.appendLine("PAGE_START")
            sb.appendLine("ALBUM_PAGES_SIZE (${fmt(cfg.widthMm)} ${fmt(cfg.heightMm)})")
            if (cfg.leftMarginMm != activeLeft ||
                cfg.rightMarginMm != activeRight ||
                cfg.topMarginMm != activeTop ||
                cfg.bottomMarginMm != activeBottom ||
                cfg.mirrorMargins != activeMirror
            ) {
                emitMarginsCommand(sb, cfg)
                activeLeft = cfg.leftMarginMm
                activeRight = cfg.rightMarginMm
                activeTop = cfg.topMarginMm
                activeBottom = cfg.bottomMarginMm
                activeMirror = cfg.mirrorMargins
            }
            sb.appendLine("ALBUM_PAGES_SPACING (${fmt(cfg.horizontalSpacingMm)} ${fmt(cfg.verticalSpacingMm)})")

            cfg.quadrille?.takeIf { it.enabled }?.let { q ->
                val alignCode =
                    when (q.align.lowercase()) {
                        "left" -> "L"
                        "right" -> "R"
                        else -> "C"
                    }
                sb.appendLine(
                    "PAGE_QUADRILLE (${fmt(
                        q.horizontalGridMm,
                    )} ${fmt(q.verticalGridMm)} ${fmt(q.thicknessMm)} $alignCode ${fmt(q.offsetMm)})",
                )
            }

            cfg.backgroundImage?.takeIf { it.enabled && it.path.isNotBlank() }?.let { bg ->
                sb.appendLine(
                    "PAGE_BACKGROUND_IMG (\"${escapeAeString(bg.path)}\" ${fmt(bg.scale)} ${fmt(bg.xOffsetMm)} ${fmt(bg.yOffsetMm)})",
                )
            }

            for (mt in cfg.marginTexts.filter { it.enabled && it.text.isNotEmpty() }) {
                val sideCode =
                    when (mt.side.lowercase()) {
                        "right", "r" -> "R"
                        "inner", "l_r" -> "L_R"
                        "outer", "r_l" -> "R_L"
                        else -> "L"
                    }
                sb.appendLine(
                    "ALBUM_PAGES_MARGIN_TXT (${resolveAeFontCode(
                        mt.font,
                    )} ${fmt(mt.font.sizePt)} $sideCode \"${escapeAeString(mt.text)}\" ${fmt(mt.offsetMm)})",
                )
            }

            cfg.insideBorderSubtitle?.takeIf { it.enabled && it.hasAnyText }?.let { sub ->
                val fontCode = resolveAeFontCode(sub.font)
                val fontSize = fmt(sub.font.sizePt)
                val text = escapeAeString(sub.centerText.ifEmpty { sub.leftText }.ifEmpty { sub.rightText })
                val vspaceSuffix = if (sub.offsetMm != 0.0) " ${fmt(sub.offsetMm)}" else ""
                sb.appendLine()
                sb.appendLine("PAGE_TEXT_CENTRE ($fontCode $fontSize \"$text\"$vspaceSuffix)")
            }

            cfg.insideBorderSectionTitle?.takeIf { it.enabled && it.hasAnyText }?.let { sec ->
                val fontCode = resolveAeFontCode(sec.font)
                val fontSize = fmt(sec.font.sizePt)
                val text = escapeAeString(sec.centerText.ifEmpty { sec.leftText }.ifEmpty { sec.rightText })
                val vspaceSuffix = if (sec.offsetMm != 0.0) " ${fmt(sec.offsetMm)}" else ""
                sb.appendLine()
                sb.appendLine("PAGE_TEXT_CENTRE ($fontCode $fontSize \"$text\"$vspaceSuffix)")
            }

            emitNodeList(sb, page.nodes, cfg, ::resolveAeFontCode, warnings)

            val effectiveFootnote = cfg.footnote ?: cfg.footer?.takeIf { it.position == RunningBandPosition.INSIDE_BORDER }
            effectiveFootnote?.takeIf { it.enabled && it.hasAnyText }?.let { ftn ->
                val fontCode = resolveAeFontCode(ftn.font)
                val fontSize = fmt(ftn.font.sizePt)
                val (alignCode, text) = primaryBandTextAndAlign(ftn)
                val vspaceSuffix = if (ftn.offsetMm != 0.0) " ${fmt(ftn.offsetMm)}" else ""
                sb.appendLine()
                when (alignCode) {
                    "L" -> sb.appendLine("PAGE_TEXT ($fontCode $fontSize \"${escapeAeString(text)}\"$vspaceSuffix)")
                    "R" -> sb.appendLine("PAGE_TEXT_RIGHT ($fontCode $fontSize \"${escapeAeString(text)}\"$vspaceSuffix)")
                    else -> sb.appendLine("PAGE_TEXT_CENTRE ($fontCode $fontSize \"${escapeAeString(text)}\"$vspaceSuffix)")
                }
            }
        }

        return AlbumEasyEmissionResult(
            content = sb.toString().trimEnd() + "\n",
            warnings = warnings,
        )
    }

    private fun emitNodeList(
        sb: StringBuilder,
        nodes: List<AstPageNode>,
        pageConfig: AstPageConfig,
        resolveAeFontCode: (AstFontSpec) -> String,
        warnings: MutableList<String>,
    ) {
        var currentValign = RowVerticalAlign.BOTTOM
        var currentBorderStyle = BorderLineStyle.SOLID
        var currentFooterAlign = TextBlockAlign.CENTER

        for (node in nodes) {
            when (node) {
                is AstPageNode.ItemRow -> {
                    sb.appendLine()
                    if (node.valign != currentValign) {
                        val valignCmd =
                            when (node.valign) {
                                RowVerticalAlign.TOP -> "ROW_ALIGN_TOP"
                                RowVerticalAlign.MIDDLE -> "ROW_ALIGN_MIDDLE"
                                RowVerticalAlign.BOTTOM -> "ROW_ALIGN_BOTTOM"
                            }
                        sb.appendLine(valignCmd)
                        currentValign = node.valign
                    }

                    val fontCode = resolveAeFontCode(node.font)
                    val fontSize = fmt(node.font.sizePt)
                    val borderMm = fmtCompact(node.borderThicknessMm)
                    val hSpacing = fmt(node.horizontalSpacingMm)

                    val rowStartLine =
                        when (node.align) {
                            RowAlignmentMode.FIXED -> "ROW_START_FS ($fontCode $fontSize $borderMm $hSpacing)"
                            RowAlignmentMode.EQUAL -> "ROW_START_ES ($fontCode $fontSize $borderMm)"
                            RowAlignmentMode.JUSTIFY -> "ROW_START_JS ($fontCode $fontSize $borderMm)"
                            RowAlignmentMode.LEFT -> {
                                val indentSuffix = if (node.indentMm != 0.0) " ${fmt(node.indentMm)}" else ""
                                "ROW_START_LS ($fontCode $fontSize $borderMm $hSpacing$indentSuffix)"
                            }
                            RowAlignmentMode.RIGHT -> {
                                val indentSuffix = if (node.indentMm != 0.0) " ${fmt(node.indentMm)}" else ""
                                "ROW_START_RS ($fontCode $fontSize $borderMm $hSpacing$indentSuffix)"
                            }
                        }
                    sb.appendLine(rowStartLine)

                    for (item in node.items) {
                        when (item) {
                            is AstRowItem.SpacerBox -> {
                                val wStr = if (item.widthMm <= 0.0) "0" else fmt(item.widthMm)
                                sb.appendLine("STAMP_ADD_BLANK ($wStr ${fmtCompact(item.heightMm)} \"\")")
                            }
                            is AstRowItem.ItemBox -> {
                                val isStandaloneImage =
                                    !item.path.isNullOrBlank() &&
                                        item.insideText.isEmpty() &&
                                        item.shape == ItemBoxShape.RECTANGLE &&
                                        item.referenceItemId == null

                                if (!isStandaloneImage) {
                                    val desiredBorderStyle =
                                        if (!item.showFrame || item.style.borderThicknessMm <= 0.0) {
                                            BorderLineStyle.NONE
                                        } else {
                                            item.style.borderStyle
                                        }
                                    if (desiredBorderStyle != currentBorderStyle) {
                                        val styleName =
                                            when (desiredBorderStyle) {
                                                BorderLineStyle.NONE -> "BLANK"
                                                BorderLineStyle.DOTTED -> "DOTTED"
                                                BorderLineStyle.DASHED -> "DASHED"
                                                BorderLineStyle.DOT_DASH -> "DOT_DASH"
                                                BorderLineStyle.DOUBLE -> "DOUBLE"
                                                BorderLineStyle.CORNER -> "CORNER"
                                                BorderLineStyle.SIDES -> "SIDES"
                                                BorderLineStyle.SOLID -> "SOLID"
                                            }
                                        sb.appendLine("STAMP_BORDER_STYLE ($styleName)")
                                        currentBorderStyle = desiredBorderStyle
                                    }
                                }

                                if (item.style.innerBorderHorizontalMm > 0.0 || item.style.innerBorderVerticalMm > 0.0) {
                                    sb.appendLine(
                                        "STAMP_INNER_BORDER (${fmt(
                                            item.style.innerBorderHorizontalMm,
                                        )} ${fmt(item.style.innerBorderVerticalMm)} ${fmt(item.style.innerBorderThicknessMm)})",
                                    )
                                }

                                if (item.style.footerAlign != currentFooterAlign) {
                                    val alignCode =
                                        when (item.style.footerAlign) {
                                            TextBlockAlign.LEFT -> "L"
                                            TextBlockAlign.RIGHT -> "R"
                                            else -> "C"
                                        }
                                    sb.appendLine("STAMP_FOOTER_ALIGN ($alignCode)")
                                    currentFooterAlign = item.style.footerAlign
                                }

                                val effectiveInsideFont = item.style.insideFont ?: node.font
                                val effectiveFooterFont = item.style.footerFont ?: node.font
                                if (effectiveInsideFont != effectiveFooterFont) {
                                    warnings.add(
                                        "Item box '${item.elementId ?: item.referenceItemId ?: "unnamed"}' uses distinct inside_font and footer_font; AlbumEasy .txt applies the row font to both.",
                                    )
                                }

                                item.heading?.takeIf { it.text.isNotEmpty() }?.let { h ->
                                    val hFont = h.font ?: node.font
                                    val hAlign =
                                        when (h.align) {
                                            TextBlockAlign.LEFT -> "L"
                                            TextBlockAlign.RIGHT -> "R"
                                            else -> "C"
                                        }
                                    sb.appendLine(
                                        "STAMP_HEADING (${resolveAeFontCode(
                                            hFont,
                                        )} ${fmt(hFont.sizePt)} $hAlign \"${escapeAeString(h.text)}\" ${fmt(h.offsetMm)} ${h.spanCount})",
                                    )
                                }

                                val wStr = fmt(item.widthMm)
                                val hStr = fmt(item.heightMm)
                                val fLeft = escapeAeString(item.footerLeftText)
                                val fCenter = escapeAeString(item.footerCenterText)
                                val fRight = escapeAeString(item.footerRightText)

                                if (!item.path.isNullOrBlank() && item.insideText.isEmpty() && item.shape == ItemBoxShape.RECTANGLE) {
                                    val imgPath = escapeAeString(item.path)
                                    val noFrameSuffix = if (!item.showFrame) " NO_FRAME" else ""
                                    sb.appendLine(
                                        "STAMP_ADD_IMG ($wStr $hStr \"$imgPath\" \"$fLeft\" \"$fCenter\" \"$fRight\"$noFrameSuffix)",
                                    )
                                } else {
                                    val wrappedInside =
                                        wrapInsideTextForBox(
                                            text = item.insideText,
                                            boxWidthMm = item.itemWidthMm,
                                            fontSizePt = effectiveInsideFont.sizePt,
                                        )
                                    val insideEscaped = escapeAeString(wrappedInside)
                                    val cmd =
                                        when (item.shape) {
                                            ItemBoxShape.RECTANGLE -> "STAMP_ADD"
                                            ItemBoxShape.TRIANGLE -> "STAMP_ADD_TRIANGLE"
                                            ItemBoxShape.INVERTED_TRIANGLE -> "STAMP_ADD_TRIANGLE_INV"
                                            ItemBoxShape.DIAMOND -> "STAMP_ADD_DIAMOND"
                                            ItemBoxShape.OVAL -> "STAMP_ADD_OVAL"
                                            ItemBoxShape.HEXAGON -> "STAMP_ADD_HEXAGON"
                                            ItemBoxShape.OCTAGON -> "STAMP_ADD_OCTAGON"
                                        }
                                    sb.appendLine("$cmd ($wStr $hStr \"$insideEscaped\" \"$fLeft\" \"$fCenter\" \"$fRight\")")
                                }
                            }
                        }
                    }
                }

                is AstPageNode.TextBlock -> {
                    sb.appendLine()
                    val fontCode = resolveAeFontCode(node.font)
                    val fontSize = fmt(node.font.sizePt)

                    if (node.boxBorderThicknessMm > 0.0) {
                        warnings.add(
                            "Bordered ${if (node.isParagraph) "paragraph" else "text"} approximated with top/bottom PAGE_RULE_H in AlbumEasy .txt export (use Generate PDF for full 4-sided box rendering).",
                        )
                        sb.appendLine(
                            "PAGE_RULE_H (${fmt(
                                node.boxBorderThicknessMm,
                            )} ${fmt(node.boxPadding.topMm)} ${fmt(node.leftIndentMm)} ${fmt(node.rightIndentMm)})",
                        )
                    }

                    if (node.isParagraph) {
                        val alignWord =
                            when (node.align) {
                                TextBlockAlign.LEFT, TextBlockAlign.INNER -> "LEFT"
                                TextBlockAlign.CENTER -> "CENTER"
                                TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> "RIGHT"
                                TextBlockAlign.JUSTIFY -> "JUSTIFIED"
                            }
                        sb.appendLine(
                            "PAGE_TEXT_PARAGRAPH_START ($fontCode $fontSize $alignWord ${fmt(
                                node.leftIndentMm,
                            )} ${fmt(node.vspaceMm)} ${fmt(node.rightIndentMm)})",
                        )
                        sb.appendLine(node.text.trimEnd('\r', '\n'))
                        sb.appendLine("PAGE_TEXT_PARAGRAPH_END")
                    } else {
                        val escapedText = escapeAeString(node.text)
                        val vspaceSuffix = if (node.vspaceMm != 0.0) " ${fmt(node.vspaceMm)}" else ""
                        when (node.align) {
                            TextBlockAlign.LEFT, TextBlockAlign.JUSTIFY, TextBlockAlign.INNER -> {
                                val indentPrefix = if (node.leftIndentMm != 0.0) "${fmt(node.leftIndentMm)} " else ""
                                sb.appendLine("PAGE_TEXT ($fontCode $fontSize $indentPrefix\"$escapedText\"$vspaceSuffix)")
                            }
                            TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> {
                                sb.appendLine("PAGE_TEXT_RIGHT ($fontCode $fontSize \"$escapedText\"$vspaceSuffix)")
                            }
                            TextBlockAlign.CENTER -> {
                                sb.appendLine("PAGE_TEXT_CENTRE ($fontCode $fontSize \"$escapedText\"$vspaceSuffix)")
                            }
                        }
                    }

                    if (node.boxBorderThicknessMm > 0.0) {
                        sb.appendLine(
                            "PAGE_RULE_H (${fmt(
                                node.boxBorderThicknessMm,
                            )} ${fmt(node.boxPadding.bottomMm)} ${fmt(node.leftIndentMm)} ${fmt(node.rightIndentMm)})",
                        )
                    }
                }

                is AstPageNode.VerticalSpace -> {
                    sb.appendLine()
                    sb.appendLine("PAGE_VSPACE (${fmt(node.heightMm)})")
                }

                is AstPageNode.HorizontalRule -> {
                    sb.appendLine()
                    sb.appendLine(
                        "PAGE_RULE_H (${fmt(node.thicknessMm)} ${fmt(node.vspaceMm)} ${fmt(node.leftIndentMm)} ${fmt(node.rightIndentMm)})",
                    )
                }

                is AstPageNode.MultiColumnSection -> {
                    warnings.add("Multi-column layout is not supported by AlbumEasy. Columns were exported sequentially as a fallback.")
                    sb.appendLine()
                    sb.appendLine(
                        "# NOTE: AlbumEasy does not support multi-column layouts. The following column elements are emitted sequentially.",
                    )
                    node.columns.forEach { colNodes ->
                        emitNodeList(sb, colNodes, pageConfig, resolveAeFontCode, warnings)
                    }
                }
            }
        }
    }

    private fun emitMarginsCommand(
        sb: StringBuilder,
        cfg: AstPageConfig,
    ) {
        val cmd = if (cfg.mirrorMargins) "ALBUM_PAGES_M_MARGINS" else "ALBUM_PAGES_MARGINS"
        sb.appendLine("$cmd (${fmt(cfg.leftMarginMm)} ${fmt(cfg.rightMarginMm)} ${fmt(cfg.topMarginMm)} ${fmt(cfg.bottomMarginMm)})")
    }

    private fun emitBorderCommands(
        sb: StringBuilder,
        border: AstBorderSpec?,
    ) {
        if (border == null || !border.enabled || border.outerThicknessMm <= 0.0) {
            sb.appendLine("ALBUM_PAGES_BORDER (0 0 0 0)")
            return
        }
        sb.appendLine(
            "ALBUM_PAGES_BORDER (${fmt(
                border.outerThicknessMm,
            )} ${fmt(border.innerThicknessMm)} ${fmt(border.thirdThicknessMm)} ${fmt(border.lineSpacingMm)})",
        )
    }

    private fun emitHeaderCommands(
        sb: StringBuilder,
        aboveHeader: AstRunningBandSpec?,
        insideHeader: AstRunningBandSpec?,
        resolveAeFontCode: (AstFontSpec) -> String,
        warnings: MutableList<String>,
        activeAboveHeader: AstRunningBandSpec? = null,
        activeInsideHeader: AstRunningBandSpec? = null,
    ) {
        if (aboveHeader != null && aboveHeader.enabled && aboveHeader.hasAnyText) {
            val (alignCode, text) = primaryBandTextAndAlign(aboveHeader)
            sb.appendLine(
                "ALBUM_PAGES_HEADER (${resolveAeFontCode(
                    aboveHeader.font,
                )} ${fmt(aboveHeader.font.sizePt)} $alignCode \"${escapeAeString(text)}\")",
            )
            sb.appendLine("ALBUM_PAGES_HEADER_PAD (${fmt(aboveHeader.offsetMm)})")
        } else if (activeAboveHeader != null && activeAboveHeader.enabled && activeAboveHeader.hasAnyText) {
            sb.appendLine("ALBUM_PAGES_HEADER (\"\")")
        }
        if (insideHeader != null && insideHeader.enabled && insideHeader.hasAnyText) {
            if (insideHeader.boxBorderThicknessMm > 0.0) {
                warnings.add("Header inside_border box border is rendered natively in Direct PDF; AlbumEasy .txt uses ALBUM_PAGES_TITLE.")
            }
            val (_, text) = primaryBandTextAndAlign(insideHeader)
            sb.appendLine(
                "ALBUM_PAGES_TITLE (${resolveAeFontCode(
                    insideHeader.font,
                )} ${fmt(insideHeader.font.sizePt)} \"${escapeAeString(text)}\" ${fmt(insideHeader.offsetMm)})",
            )
        } else if (activeInsideHeader != null && activeInsideHeader.enabled && activeInsideHeader.hasAnyText) {
            sb.appendLine("ALBUM_PAGES_TITLE (\"\")")
        }
    }

    private fun emitFooterCommands(
        sb: StringBuilder,
        footer: AstRunningBandSpec?,
        resolveAeFontCode: (AstFontSpec) -> String,
    ) {
        if (footer == null || !footer.enabled || !footer.hasAnyText) return
        val (alignCode, text) = primaryBandTextAndAlign(footer)
        val fontCode = resolveAeFontCode(footer.font)
        val fontSize = fmt(footer.font.sizePt)

        val lowerText = text.lowercase()
        if (lowerText.contains("{page_number}") || lowerText.contains("{page_count}") || lowerText.contains("{total_pages}")) {
            sb.appendLine("ALBUM_PAGES_NUMBER ($fontCode $fontSize $alignCode ${footer.startPageNumber})")
        } else if (lowerText.contains("{date")) {
            sb.appendLine("ALBUM_PAGES_DATE ($fontCode $fontSize $alignCode \"${escapeAeString(footer.dateFormat)}\")")
        } else {
            sb.appendLine("ALBUM_PAGES_FOOTER ($fontCode $fontSize $alignCode \"${escapeAeString(text)}\")")
        }
        sb.appendLine("ALBUM_PAGES_FOOTER_PAD (${fmt(footer.offsetMm)})")
    }

    private fun primaryBandTextAndAlign(band: AstRunningBandSpec): Pair<String, String> =
        when {
            band.centerText.isNotEmpty() -> "C" to band.centerText
            band.leftText.isNotEmpty() -> "L" to band.leftText
            band.rightText.isNotEmpty() -> "R" to band.rightText
            band.innerText.isNotEmpty() -> "L_R" to band.innerText
            band.outerText.isNotEmpty() -> "R_L" to band.outerText
            else -> "C" to ""
        }

    private fun collectAllFonts(ast: OmnixAlbumAst): List<AstFontSpec> {
        val fonts = mutableListOf<AstFontSpec>()

        fun collectConfig(cfg: AstPageConfig) {
            fonts.add(cfg.defaultFont)
            cfg.defaultItemFont?.let { fonts.add(it) }
            cfg.aboveBorderHeader?.font?.let { fonts.add(it) }
            cfg.insideBorderHeader?.font?.let { fonts.add(it) }
            cfg.insideBorderSubtitle?.font?.let { fonts.add(it) }
            cfg.insideBorderSectionTitle?.font?.let { fonts.add(it) }
            cfg.footer?.font?.let { fonts.add(it) }
            cfg.footnote?.font?.let { fonts.add(it) }
            cfg.pageFooter?.font?.let { fonts.add(it) }
            for (mt in cfg.marginTexts) {
                fonts.add(mt.font)
            }
            cfg.defaultItemStyle.insideFont?.let { fonts.add(it) }
            cfg.defaultItemStyle.footerFont?.let { fonts.add(it) }
            cfg.defaultItemStyle.headingFont?.let { fonts.add(it) }
        }

        collectConfig(ast.defaultPageConfig)

        fun collectNodes(nodes: List<AstPageNode>) {
            for (node in nodes) {
                when (node) {
                    is AstPageNode.ItemRow -> {
                        fonts.add(node.font)
                        for (item in node.items) {
                            if (item is AstRowItem.ItemBox) {
                                item.heading?.font?.let { fonts.add(it) }
                                item.style.insideFont?.let { fonts.add(it) }
                                item.style.footerFont?.let { fonts.add(it) }
                                item.style.headingFont?.let { fonts.add(it) }
                            }
                        }
                    }
                    is AstPageNode.TextBlock -> {
                        fonts.add(node.font)
                    }
                    is AstPageNode.MultiColumnSection -> {
                        for (col in node.columns) {
                            collectNodes(col)
                        }
                    }
                    is AstPageNode.VerticalSpace, is AstPageNode.HorizontalRule -> {}
                }
            }
        }

        for (page in ast.pages) {
            collectConfig(page.config)
            collectNodes(page.nodes)
        }

        return fonts
    }

    companion object {
        fun cleanFamilyName(family: String): String {
            val trimmed = family.trim()
            val lower = trimmed.lowercase()
            return when {
                lower.endsWith(" bold italic") -> trimmed.dropLast(12).trim()
                lower.endsWith(" bold_italic") -> trimmed.dropLast(12).trim()
                lower.endsWith(" regular") -> trimmed.dropLast(8).trim()
                lower.endsWith(" normal") -> trimmed.dropLast(7).trim()
                lower.endsWith(" bold") -> trimmed.dropLast(5).trim()
                lower.endsWith(" italic") -> trimmed.dropLast(7).trim()
                else -> trimmed
            }
        }

        fun isStandardAlbumEasyFamily(family: String): Boolean {
            val lower = cleanFamilyName(family).lowercase()
            return lower in
                setOf(
                    "times", "times new roman", "tn", "tb", "ti", "tbi",
                    "courier", "courier new", "cn", "cb", "ci", "cbi",
                    "helvetica", "arial", "hn", "hb", "hi", "hbi",
                )
        }

        fun resolveSystemFontName(font: AstFontSpec): String {
            val cleanedFamily = cleanFamilyName(font.family)
            val lower = cleanedFamily.lowercase()
            val baseName =
                when (lower) {
                    "caladea" -> "Caladea"
                    "cambria" -> "Cambria"
                    "carlito" -> "Carlito"
                    "calibri" -> "Calibri"
                    "pagella", "tex gyre pagella", "texgyre pagella" -> "TeX Gyre Pagella"
                    "palatino", "palatino linotype" -> "Palatino Linotype"
                    "bonum", "tex gyre bonum", "texgyre bonum" -> "TeX Gyre Bonum"
                    "bookman", "bookman old style" -> "Bookman Old Style"
                    "garamond", "eb garamond", "ebgaramond" -> "EB Garamond"
                    else -> cleanedFamily
                }
            return when (font.style) {
                FontStyleSpec.NORMAL -> baseName
                FontStyleSpec.BOLD -> "$baseName Bold"
                FontStyleSpec.ITALIC -> "$baseName Italic"
                FontStyleSpec.BOLD_ITALIC -> "$baseName Bold Italic"
            }
        }

        fun resolveFontAlias(
            font: AstFontSpec,
            existingAliases: Set<String>,
        ): String {
            val cleanedFamily = cleanFamilyName(font.family)
            val rawAlpha = cleanedFamily.filter { it.isLetterOrDigit() || it == '_' }
            val base =
                if (rawAlpha.length < 2) {
                    (rawAlpha + "Font").take(9)
                } else {
                    rawAlpha.take(9)
                }
            val suffix =
                when (font.style) {
                    FontStyleSpec.NORMAL -> ""
                    FontStyleSpec.BOLD -> "_B"
                    FontStyleSpec.ITALIC -> "_I"
                    FontStyleSpec.BOLD_ITALIC -> "_BI"
                }
            val candidate = base + suffix
            if (candidate.lowercase() !in existingAliases && candidate.length in 2..12) {
                return candidate
            }
            var counter = 1
            while (true) {
                val numSuffix = "$counter$suffix"
                val trimmedBase = base.take((12 - numSuffix.length).coerceAtLeast(2))
                val withNum = trimmedBase + numSuffix
                if (withNum.lowercase() !in existingAliases && withNum.length in 2..12) {
                    return withNum
                }
                counter++
            }
        }

        fun toAlbumEasyFontCode(
            font: AstFontSpec,
            customFontsByFamily: Map<String, String> = emptyMap(),
            customFontAliases: Set<String> = emptySet(),
            customFontsBySpec: Map<Pair<String, FontStyleSpec>, String> = emptyMap(),
        ): String {
            val cleaned = cleanFamilyName(font.family)
            val lowerFamily = cleaned.lowercase()

            customFontsBySpec[lowerFamily to font.style]?.let { return it }

            if (lowerFamily in customFontAliases) {
                return cleaned
            }
            customFontsByFamily[lowerFamily]?.let { return it }

            val prefix =
                when (lowerFamily) {
                    "times", "times new roman", "tn", "tb", "ti", "tbi" -> "T"
                    "courier", "courier new", "cn", "cb", "ci", "cbi" -> "C"
                    "helvetica", "arial", "hn", "hb", "hi", "hbi" -> "H"
                    else -> return font.family.trim()
                }
            val suffix =
                when (font.style) {
                    FontStyleSpec.NORMAL -> "N"
                    FontStyleSpec.BOLD -> "B"
                    FontStyleSpec.ITALIC -> "I"
                    FontStyleSpec.BOLD_ITALIC -> "BI"
                }
            return "$prefix$suffix"
        }

        /**
         * Word-wraps inside-box text (`insideText`) to fit within `boxWidthMm` at `fontSizePt`,
         * preserving explicit `\n` line breaks while splitting long lines (e.g. multi-colour descriptions).
         */
        fun wrapInsideTextForBox(
            text: String,
            boxWidthMm: Double,
            fontSizePt: Double = 8.0,
            minMarginMm: Double = 2.5,
        ): String {
            if (text.isBlank() || boxWidthMm <= 0.0) return text
            val approxCharWidthMm = fontSizePt * 0.3528 * 0.44
            val maxLineWidthMm = (boxWidthMm - (minMarginMm * 2.0)).coerceAtLeast(approxCharWidthMm * 4.0)
            val maxChars = maxOf(4, (maxLineWidthMm / approxCharWidthMm).toInt())

            return text.split("\n").joinToString("\n") { paragraphLine ->
                val trimmed = paragraphLine.trim()
                if (trimmed.length <= maxChars || !trimmed.contains(' ')) {
                    trimmed
                } else {
                    val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    val lines = mutableListOf<String>()
                    val currentLine = StringBuilder()
                    for (word in words) {
                        if (currentLine.isEmpty()) {
                            currentLine.append(word)
                        } else if (currentLine.length + 1 + word.length <= maxChars) {
                            currentLine.append(' ').append(word)
                        } else {
                            lines.add(currentLine.toString())
                            currentLine.clear()
                            currentLine.append(word)
                        }
                    }
                    if (currentLine.isNotEmpty()) {
                        lines.add(currentLine.toString())
                    }
                    lines.joinToString("\n")
                }
            }
        }

        fun escapeAeString(raw: String): String =
            raw
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\n", "\\n")

        fun fmt(value: Double): String {
            val rounded = round(value * 100.0) / 100.0
            return rounded.toString()
        }

        fun fmtCompact(value: Double): String {
            val rounded = round(value * 100.0) / 100.0
            val longVal = rounded.toLong()
            return if (rounded == longVal.toDouble()) {
                longVal.toString()
            } else {
                rounded.toString()
            }
        }

        fun emit(ast: OmnixAlbumAst): String = AlbumEasyAstEmitter().emit(ast)
    }
}
