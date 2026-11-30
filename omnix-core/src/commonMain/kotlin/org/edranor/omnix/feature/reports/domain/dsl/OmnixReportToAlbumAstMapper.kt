/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.reports.domain.dsl

/**
 * Maps an [OmnixReportAst] into a canonical [OmnixAlbumAst], enabling reports to leverage
 * the built-in [DirectPdfGenerator] across Desktop, Android, and iPad CoreGraphics,
 * as well as the interactive in-app Compose preview.
 */
@Suppress("LongMethod", "NestedBlockDepth", "CyclomaticComplexMethod")
class OmnixReportToAlbumAstMapper {
    /** Maps an [OmnixReportAst] into an [OmnixAlbumAst] with applied [theme] styling. */
    fun mapToAlbumAst(
        reportAst: OmnixReportAst,
        theme: ReportTheme = ReportTheme.EXECUTIVE_NAVY,
    ): OmnixAlbumAst {
        val widthMm = reportAst.config.customWidthMm ?: if (reportAst.config.orientation == PageOrientation.LANDSCAPE) 297.0 else 210.0
        val heightMm = reportAst.config.customHeightMm ?: if (reportAst.config.orientation == PageOrientation.LANDSCAPE) 210.0 else 297.0

        val margins = reportAst.config.marginsMm
        val basePageConfig =
            AstPageConfig(
                widthMm = widthMm,
                heightMm = heightMm,
                leftMarginMm = margins.left,
                rightMarginMm = margins.right,
                topMarginMm = margins.top,
                bottomMarginMm = margins.bottom,
                defaultFont = AstFontSpec(family = theme.fontFamily, sizePt = 9.0),
                pageBorder = null,
            )

        val printableWidthMm = widthMm - margins.left - margins.right
        val printableHeightMm = heightMm - margins.top - margins.bottom

        val pages = mutableListOf<AstPage>()
        var currentPageNodes = mutableListOf<AstPageNode>()
        var currentHeightUsedMm = 0.0

        fun flushPage() {
            if (currentPageNodes.isNotEmpty() || pages.isEmpty()) {
                val pageIndex = pages.size + 1
                val headerSpec =
                    reportAst.header?.let {
                        val cleanText = stripHtmlAndDecodeEntities(it.text)
                        AstRunningBandSpec(
                            centerText = if (it.align == ColumnAlign.CENTER) cleanText else "",
                            leftText = if (it.align == ColumnAlign.LEFT) cleanText else "",
                            rightText = if (it.align == ColumnAlign.RIGHT) cleanText else "",
                            font = AstFontSpec(family = it.font, sizePt = it.fontSizePt),
                            position = RunningBandPosition.ABOVE_BORDER,
                        )
                    }
                val footerSpec =
                    reportAst.footer?.let {
                        val cleanText = stripHtmlAndDecodeEntities(it.text)
                        val bottomMargin = reportAst.config.marginsMm.bottom
                        val footerOffset = (bottomMargin * 0.25).coerceIn(1.5, 3.5)
                        AstRunningBandSpec(
                            centerText = if (it.align == ColumnAlign.CENTER) cleanText else "",
                            leftText = if (it.align == ColumnAlign.LEFT) cleanText else "",
                            rightText = if (it.align == ColumnAlign.RIGHT) cleanText else "",
                            font = AstFontSpec(family = it.font, sizePt = it.fontSizePt),
                            position = RunningBandPosition.BELOW_BORDER,
                            offsetMm = footerOffset,
                        )
                    }

                pages.add(
                    AstPage(
                        pageIndex = pageIndex,
                        config =
                            basePageConfig.copy(
                                aboveBorderHeader = headerSpec,
                                footer = footerSpec,
                            ),
                        nodes = currentPageNodes.toList(),
                    ),
                )
                currentPageNodes = mutableListOf()
                currentHeightUsedMm = 0.0
            }
        }

        // Title and Subtitle on first page
        currentPageNodes.add(
            AstPageNode.TextBlock(
                text = stripHtmlAndDecodeEntities(reportAst.title),
                isParagraph = false,
                font = AstFontSpec(family = theme.titleFontFamily ?: theme.fontFamily, sizePt = 18.0, style = FontStyleSpec.BOLD),
                align = TextBlockAlign.CENTER,
                vspaceMm = 2.0,
            ),
        )
        currentHeightUsedMm += 12.0

        if (!reportAst.subtitle.isNullOrBlank()) {
            currentPageNodes.add(
                AstPageNode.TextBlock(
                    text = stripHtmlAndDecodeEntities(reportAst.subtitle),
                    isParagraph = false,
                    font = AstFontSpec(family = theme.fontFamily, sizePt = 11.0, style = FontStyleSpec.ITALIC),
                    align = TextBlockAlign.CENTER,
                    vspaceMm = 4.0,
                ),
            )
            currentHeightUsedMm += 8.0
        }

        currentPageNodes.add(AstPageNode.HorizontalRule(thicknessMm = 0.4, vspaceMm = 4.0))
        currentHeightUsedMm += 6.0

        // Iterate over AST nodes
        for (node in reportAst.nodes) {
            when (node) {
                is KpiGridNode -> {
                    val cardCount = node.cards.size.coerceAtLeast(1)
                    val gapMm = 3.0
                    val totalGaps = (cardCount - 1) * gapMm
                    val colWidth = (printableWidthMm - totalGaps) / cardCount
                    val kpiSection =
                        AstPageNode.MultiColumnSection(
                            columnWidthsMm = List(cardCount) { colWidth },
                            gapMm = gapMm,
                            columns =
                                node.cards.map { card ->
                                    val cleanVal = stripHtmlAndDecodeEntities(card.value)
                                    val cleanLbl = stripHtmlAndDecodeEntities(card.label)
                                    listOf(
                                        AstPageNode.TextBlock(
                                            text = if (cleanVal.isNotEmpty()) "$cleanVal\n$cleanLbl" else cleanLbl,
                                            isParagraph = false,
                                            font = AstFontSpec(family = theme.fontFamily, sizePt = 10.0, style = FontStyleSpec.BOLD),
                                            align = TextBlockAlign.CENTER,
                                            vspaceMm = 2.0,
                                            boxWidth = BoxWidthSpec.FullWidth,
                                            boxPadding = AstPaddingSpec(horizontalMm = 2.0, verticalMm = 2.5),
                                            boxBorderThicknessMm = 0.3,
                                            boxBorderColor = theme.borderColor,
                                            boxBackgroundColor = theme.zebraColor,
                                            boxCornerRadiusMm = theme.cardRadiusMm,
                                        ),
                                    )
                                },
                        )
                    currentPageNodes.add(kpiSection)
                    currentPageNodes.add(AstPageNode.VerticalSpace(heightMm = 4.0))
                    currentHeightUsedMm += 16.0
                }

                is TableNode -> {
                    val colCount = node.columns.size.coerceAtLeast(1)
                    val gapMm = 1.0
                    val totalGaps = (colCount - 1) * gapMm
                    val tableWidthMm = (printableWidthMm - totalGaps).coerceAtLeast(colCount * 5.0)

                    val specifiedSum = node.columns.sumOf { it.widthPercentage ?: 0.0 }
                    val unassignedCount = node.columns.count { it.widthPercentage == null }
                    val remainingSum = (1.0 - specifiedSum).coerceAtLeast(0.0)
                    val defaultFraction = if (unassignedCount > 0) remainingSum / unassignedCount else (1.0 / colCount)

                    val columnWidthsMm =
                        node.columns.map { col ->
                            val fraction =
                                if (col.widthPercentage != null) {
                                    if (specifiedSum > 1.0) col.widthPercentage / specifiedSum else col.widthPercentage
                                } else {
                                    defaultFraction
                                }
                            (tableWidthMm * fraction).coerceAtLeast(4.0)
                        }

                    fun makeRowSection(
                        cells: List<String>,
                        isHeader: Boolean = false,
                        isTotal: Boolean = false,
                        isZebra: Boolean = false,
                    ): AstPageNode.MultiColumnSection {
                        val bgColor =
                            when {
                                isHeader || isTotal -> theme.zebraColor
                                isZebra -> theme.zebraColor
                                else -> "transparent"
                            }
                        val borderThick =
                            when {
                                isHeader -> 0.25
                                isTotal -> 0.35
                                else -> 0.1
                            }
                        val fontSpec =
                            AstFontSpec(
                                family = theme.fontFamily,
                                sizePt = if (isHeader) 8.5 else 8.0,
                                style = if (isHeader || isTotal) FontStyleSpec.BOLD else FontStyleSpec.NORMAL,
                            )
                        val columns =
                            node.columns.mapIndexed { colIdx, colSpec ->
                                val rawCell = cells.getOrElse(colIdx) { "" }
                                val cleanCell = stripHtmlAndDecodeEntities(rawCell)
                                val align =
                                    when (colSpec.align) {
                                        ColumnAlign.RIGHT -> TextBlockAlign.RIGHT
                                        ColumnAlign.CENTER -> TextBlockAlign.CENTER
                                        else -> TextBlockAlign.LEFT
                                    }
                                val colWidth = columnWidthsMm.getOrElse(colIdx) { 20.0 }
                                val fontSize = if (isHeader) 8.5 else 8.0
                                val avgCharWidthMm = fontSize * OmnixPageLayoutCalculator.PT_TO_MM * 0.52
                                val usableCellWidthMm = (colWidth - 3.0).coerceAtLeast(5.0)
                                val maxChars = (usableCellWidthMm / avgCharWidthMm).toInt()
                                val displayCell =
                                    if (cleanCell.length > maxChars && maxChars > 3) {
                                        cleanCell.take(maxChars - 3).trimEnd() + "..."
                                    } else {
                                        cleanCell
                                    }
                                listOf(
                                    AstPageNode.TextBlock(
                                        text = displayCell,
                                        isParagraph = false,
                                        font = fontSpec,
                                        align = align,
                                        vspaceMm = 0.5,
                                        boxWidth = BoxWidthSpec.FullWidth,
                                        boxPadding = AstPaddingSpec(horizontalMm = 1.5, verticalMm = 1.0),
                                        boxBackgroundColor = bgColor,
                                        boxBorderThicknessMm = borderThick,
                                        boxBorderColor = theme.borderColor,
                                    ),
                                )
                            }
                        return AstPageNode.MultiColumnSection(
                            columnWidthsMm = columnWidthsMm,
                            gapMm = gapMm,
                            columns = columns,
                        )
                    }

                    val headerRow =
                        makeRowSection(
                            cells = node.columns.map { it.header },
                            isHeader = true,
                        )

                    currentPageNodes.add(headerRow)
                    currentHeightUsedMm += 8.0

                    for ((rowIndex, row) in node.rows.withIndex()) {
                        val isZebra = node.zebra && (rowIndex % 2 == 1)
                        val rowSection = makeRowSection(row.cells, isZebra = isZebra)
                        val rowHeight = 6.0
                        if (currentHeightUsedMm + rowHeight > printableHeightMm - 10.0) {
                            flushPage()
                            // Repeat table header on continuation page
                            currentPageNodes.add(headerRow)
                            currentHeightUsedMm += 8.0
                        }
                        currentPageNodes.add(rowSection)
                        currentHeightUsedMm += rowHeight
                    }

                    if (node.totalRow != null) {
                        val totalSection = makeRowSection(node.totalRow.cells, isTotal = true)
                        val rowHeight = 7.0
                        if (currentHeightUsedMm + rowHeight > printableHeightMm - 10.0) {
                            flushPage()
                            currentPageNodes.add(headerRow)
                            currentHeightUsedMm += 8.0
                        }
                        currentPageNodes.add(totalSection)
                        currentHeightUsedMm += rowHeight
                    }
                }

                is HeadingNode -> {
                    currentPageNodes.add(
                        AstPageNode.TextBlock(
                            text = stripHtmlAndDecodeEntities(node.text),
                            isParagraph = false,
                            font = AstFontSpec(family = theme.fontFamily, sizePt = 13.0, style = FontStyleSpec.BOLD),
                            align = TextBlockAlign.LEFT,
                            vspaceMm = 3.0,
                        ),
                    )
                    currentHeightUsedMm += 10.0
                }

                is ParagraphNode -> {
                    if (node.text.contains("progress-box")) {
                        // Extract metrics from progress box HTML: line 1 completion, line 2 counts (matching HTML layout)
                        val title = Regex("""<span class="progress-title">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: "Collection Completion"
                        val stat = Regex("""<span class="progress-stat">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: ""
                        val pills =
                            Regex("""<span class="pill">(.*?)</span>""").findAll(node.text).map { match ->
                                stripHtmlAndDecodeEntities(match.groupValues[1])
                            }.toList()

                        val line1Text = if (stat.isNotBlank()) "$title: $stat" else title
                        currentPageNodes.add(
                            AstPageNode.TextBlock(
                                text = line1Text,
                                isParagraph = false,
                                font = AstFontSpec(family = theme.fontFamily, sizePt = 11.0, style = FontStyleSpec.BOLD),
                                align = TextBlockAlign.LEFT,
                                vspaceMm = 2.0,
                            ),
                        )
                        currentHeightUsedMm += 6.0

                        if (pills.isNotEmpty()) {
                            val pillsText = pills.joinToString("    •    ")
                            currentPageNodes.add(
                                AstPageNode.TextBlock(
                                    text = pillsText,
                                    isParagraph = false,
                                    font = AstFontSpec(family = theme.fontFamily, sizePt = 9.0, style = FontStyleSpec.NORMAL),
                                    align = TextBlockAlign.LEFT,
                                    vspaceMm = 3.0,
                                ),
                            )
                            currentHeightUsedMm += 5.0
                        }
                        currentPageNodes.add(AstPageNode.VerticalSpace(heightMm = 2.0))
                        currentHeightUsedMm += 2.0
                    } else {
                        val cleanText = stripHtmlAndDecodeEntities(node.text)
                        if (cleanText.isNotBlank()) {
                            currentPageNodes.add(
                                AstPageNode.TextBlock(
                                    text = cleanText,
                                    isParagraph = true,
                                    font = AstFontSpec(family = theme.fontFamily, sizePt = 9.5),
                                    align =
                                        when (node.align) {
                                            ColumnAlign.CENTER -> TextBlockAlign.CENTER
                                            ColumnAlign.RIGHT -> TextBlockAlign.RIGHT
                                            else -> TextBlockAlign.JUSTIFY
                                        },
                                    vspaceMm = 3.0,
                                ),
                            )
                            currentHeightUsedMm += 12.0
                        }
                    }
                }

                is DividerNode -> {
                    currentPageNodes.add(AstPageNode.HorizontalRule(thicknessMm = 0.25, vspaceMm = 3.0))
                    currentHeightUsedMm += 5.0
                }

                is SpacerNode -> {
                    currentPageNodes.add(AstPageNode.VerticalSpace(heightMm = node.heightMm))
                    currentHeightUsedMm += node.heightMm
                }

                is StockBookStripNode -> {
                    val stripHeight = node.stripHeightMm.coerceAtLeast(10.0)
                    val cutGuideHeight = 4.0
                    val totalStripSpace = stripHeight + cutGuideHeight + 4.0

                    if (currentHeightUsedMm + totalStripSpace > printableHeightMm - 10.0) {
                        flushPage()
                    }

                    if (!node.isCard) {
                        val locText = if (!node.locationName.isNullOrBlank()) node.locationName else "Stock Book"
                        currentPageNodes.add(
                            AstPageNode.TextBlock(
                                text = "- - - Location: $locText  |  Strip #${node.rowNumber} (${node.cells.size} stamps)  |  ${node.rowWidthMm.toInt()}mm × ${node.stripHeightMm.toInt()}mm - - -",
                                isParagraph = false,
                                font = AstFontSpec(family = theme.fontFamily, sizePt = 6.5, style = FontStyleSpec.ITALIC),
                                color = "#777777",
                                align = TextBlockAlign.CENTER,
                                vspaceMm = 1.0,
                            ),
                        )
                        currentHeightUsedMm += cutGuideHeight
                    }

                    if (node.cells.isNotEmpty()) {
                        val cellCount = node.cells.size
                        val totalSpecified = node.cells.sumOf { it.widthMm }
                        val cellWidths =
                            if (totalSpecified > 0.0 && totalSpecified <= printableWidthMm) {
                                node.cells.map { it.widthMm }
                            } else {
                                List(cellCount) { node.rowWidthMm / cellCount }
                            }

                        val cellFont = AstFontSpec(family = theme.fontFamily, sizePt = 7.5, style = FontStyleSpec.NORMAL)
                        val lineHeight = OmnixPageLayoutCalculator.fontLineHeightMm(cellFont, isParagraph = false)
                        val textHeight = 3.0 * lineHeight
                        val padV = ((stripHeight - textHeight) / 2.0).coerceAtLeast(1.0)

                        val columns =
                            node.cells.map { cell ->
                                val l1 = cell.line1.ifBlank { " " }
                                val l2 = cell.line2.ifBlank { " " }
                                val l3 = cell.line3.ifBlank { " " }
                                val cellText = "$l1\n$l2\n$l3"

                                listOf(
                                    AstPageNode.TextBlock(
                                        text = cellText,
                                        isParagraph = false,
                                        font = cellFont,
                                        align = TextBlockAlign.CENTER,
                                        vspaceMm = 0.0,
                                        boxWidth = BoxWidthSpec.FullWidth,
                                        boxPadding = AstPaddingSpec(horizontalMm = 1.0, verticalMm = padV),
                                        boxBorderThicknessMm = 0.35,
                                        boxBorderColor = theme.borderColor,
                                        boxBackgroundColor = theme.surfaceColor,
                                        boxCornerRadiusMm = if (node.isCard) theme.cardRadiusMm else 0.0,
                                    ),
                                )
                            }

                        val stripSection =
                            AstPageNode.MultiColumnSection(
                                columnWidthsMm = cellWidths,
                                gapMm = 0.0,
                                columns = columns,
                            )

                        currentPageNodes.add(stripSection)
                        currentHeightUsedMm += stripHeight

                        currentPageNodes.add(AstPageNode.VerticalSpace(heightMm = 4.0))
                        currentHeightUsedMm += 4.0
                    }
                }

                else -> {}
            }
        }

        flushPage()

        return OmnixAlbumAst(
            title = reportAst.title,
            author = "Omnix",
            defaultPageConfig = basePageConfig,
            pages = pages,
            warnings = reportAst.warnings,
        )
    }

    /** Strips HTML markup tags and decodes common HTML entities from [input]. */
    internal fun stripHtmlAndDecodeEntities(input: String): String {
        if (input.isEmpty()) return ""
        // Strip HTML tags first so encoded entities like &lt; and &gt; aren't accidentally stripped after decoding
        var text = Regex("<[^>]*>").replace(input, "")

        text =
            text
                .replace("&nbsp;", " ")
                .replace("&check;", "✓")
                .replace("&starf;", "★")
                .replace("&#9675;", "○")
                .replace("&bull;", "•")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&amp;", "&")

        text =
            Regex("&#(\\d+);").replace(text) { match ->
                val code = match.groupValues[1].toIntOrNull()
                if (code != null && code in 32..65535) {
                    code.toChar().toString()
                } else {
                    match.value
                }
            }

        return text.trim()
    }
}
