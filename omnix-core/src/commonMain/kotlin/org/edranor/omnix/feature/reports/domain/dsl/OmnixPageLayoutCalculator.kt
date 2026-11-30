@file:Suppress(
    "UndocumentedPublicClass",
    "UndocumentedPublicFunction",
    "LongParameterList",
    "LongMethod",
    "NestedBlockDepth",
    "ComplexCondition",
    "CyclomaticComplexMethod",
)

package org.edranor.omnix.feature.reports.domain.dsl

import org.edranor.omnix.core.utils.getCurrentIsoDate
import kotlin.math.max

/**
 * Positioned millimeter layout for a single [AstPage], shared by `DirectPdfGenerator`
 * (JVM/Android/iOS) and `PageVisualPreview`.
 */
data class PositionedPageLayout(
    val pageIndex: Int,
    val elementId: String?,
    val widthMm: Double,
    val heightMm: Double,
    val leftMarginMm: Double,
    val rightMarginMm: Double,
    val topMarginMm: Double,
    val bottomMarginMm: Double,
    val backgroundColor: String,
    val borderRects: List<PositionedBorderRect>,
    val cropMarks: AstCropMarksSpec?,
    val quadrille: PositionedQuadrille?,
    val backgroundImage: AstBackgroundImageSpec?,
    val bandTexts: List<PositionedTextBox>,
    val marginTexts: List<AstMarginTextSpec>,
    val elements: List<PositionedPageElement>,
)

data class PositionedBorderRect(
    val xMm: Double,
    val yMm: Double,
    val widthMm: Double,
    val heightMm: Double,
    val thicknessMm: Double,
    val color: String,
)

data class PositionedQuadrille(
    val xMm: Double,
    val yMm: Double,
    val widthMm: Double,
    val heightMm: Double,
    val horizontalGridMm: Double,
    val verticalGridMm: Double,
    val thicknessMm: Double,
    val color: String,
)

sealed interface PositionedPageElement {
    val elementId: String?
}

data class PositionedTextBox(
    override val elementId: String? = null,
    val xMm: Double,
    val yMm: Double,
    val widthMm: Double,
    val heightMm: Double,
    val textXMm: Double,
    val textYMm: Double,
    val textWidthMm: Double,
    val lines: List<String>,
    val lineHeightMm: Double,
    val font: AstFontSpec,
    val align: TextBlockAlign,
    val isParagraph: Boolean,
    val textColor: String = "black",
    val boxBorderThicknessMm: Double = 0.0,
    val boxBorderStyle: BorderLineStyle = BorderLineStyle.SOLID,
    val boxCornerRadiusMm: Double = 0.0,
    val boxBorderColor: String = "black",
    val boxBackgroundColor: String = "transparent",
) : PositionedPageElement

data class PositionedHorizontalRule(
    override val elementId: String? = null,
    val x1Mm: Double,
    val yMm: Double,
    val x2Mm: Double,
    val thicknessMm: Double,
    val color: String,
) : PositionedPageElement

data class PositionedItemBox(
    override val elementId: String? = null,
    val referenceItemId: String? = null,
    val outerXMm: Double,
    val outerYMm: Double,
    val outerWidthMm: Double,
    val outerHeightMm: Double,
    val innerXMm: Double,
    val innerYMm: Double,
    val innerWidthMm: Double,
    val innerHeightMm: Double,
    val mountBorderMm: Double,
    val shape: ItemBoxShape,
    val insideLines: List<String>,
    val insideFont: AstFontSpec,
    val insideColor: String,
    val insideAlign: TextBlockAlign,
    val footerLeftText: String,
    val footerCenterText: String,
    val footerRightText: String,
    val footerFont: AstFontSpec,
    val footerColor: String,
    val footerAlign: TextBlockAlign,
    val footerYMm: Double,
    val heading: PositionedHeading?,
    val style: AstItemStyle,
    val path: String?,
    val showFrame: Boolean,
) : PositionedPageElement

data class PositionedHeading(
    val text: String,
    val xMm: Double,
    val yMm: Double,
    val widthMm: Double,
    val font: AstFontSpec,
    val align: TextBlockAlign,
    val color: String,
)

/**
 * Shared millimeter layout calculator for [OmnixAlbumAst].
 */
@Suppress("LargeClass")
object OmnixPageLayoutCalculator {
    const val PT_TO_MM = 25.4 / 72.0

    fun calculateDocumentLayout(ast: OmnixAlbumAst): List<PositionedPageLayout> {
        val totalPages = ast.pages.size
        return ast.pages.map { page ->
            calculatePageLayout(page, totalPages)
        }
    }

    fun calculatePageLayout(
        page: AstPage,
        totalPages: Int = 1,
    ): PositionedPageLayout {
        val cfg = page.config
        val isEvenPage = page.pageIndex % 2 == 0
        val effectiveLeftMargin = if (cfg.mirrorMargins && isEvenPage) cfg.rightMarginMm else cfg.leftMarginMm
        val effectiveRightMargin = if (cfg.mirrorMargins && isEvenPage) cfg.leftMarginMm else cfg.rightMarginMm

        val borderFrameX = effectiveLeftMargin
        val borderFrameY = cfg.topMarginMm
        val borderFrameW = (cfg.widthMm - effectiveLeftMargin - effectiveRightMargin).coerceAtLeast(10.0)
        val borderFrameH = (cfg.heightMm - cfg.topMarginMm - cfg.bottomMarginMm).coerceAtLeast(10.0)

        val borderRects = mutableListOf<PositionedBorderRect>()
        var borderInsetMm = 0.0
        val pb = cfg.pageBorder
        if (pb != null && pb.enabled && pb.outerThicknessMm > 0.0) {
            borderRects.add(
                PositionedBorderRect(
                    xMm = borderFrameX,
                    yMm = borderFrameY,
                    widthMm = borderFrameW,
                    heightMm = borderFrameH,
                    thicknessMm = pb.outerThicknessMm,
                    color = pb.color,
                ),
            )
            borderInsetMm = pb.outerThicknessMm
            if (pb.innerThicknessMm > 0.0) {
                val inset1 = pb.outerThicknessMm + pb.lineSpacingMm
                borderRects.add(
                    PositionedBorderRect(
                        xMm = borderFrameX + inset1,
                        yMm = borderFrameY + inset1,
                        widthMm = (borderFrameW - 2 * inset1).coerceAtLeast(1.0),
                        heightMm = (borderFrameH - 2 * inset1).coerceAtLeast(1.0),
                        thicknessMm = pb.innerThicknessMm,
                        color = pb.color,
                    ),
                )
                borderInsetMm = inset1 + pb.innerThicknessMm
                if (pb.thirdThicknessMm > 0.0) {
                    val inset2 = borderInsetMm + pb.lineSpacingMm
                    borderRects.add(
                        PositionedBorderRect(
                            xMm = borderFrameX + inset2,
                            yMm = borderFrameY + inset2,
                            widthMm = (borderFrameW - 2 * inset2).coerceAtLeast(1.0),
                            heightMm = (borderFrameH - 2 * inset2).coerceAtLeast(1.0),
                            thicknessMm = pb.thirdThicknessMm,
                            color = pb.color,
                        ),
                    )
                    borderInsetMm = inset2 + pb.thirdThicknessMm
                }
            }
        }

        val borderPadding = pb?.takeIf { it.enabled }?.padding ?: AstPaddingSpec(0.0)
        val textPaddingLeftMm = if (borderPadding.leftMm > 0.0) borderPadding.leftMm else cfg.horizontalSpacingMm
        val textPaddingRightMm = if (borderPadding.rightMm > 0.0) borderPadding.rightMm else cfg.horizontalSpacingMm
        val contentLeftMm = borderFrameX + borderInsetMm + textPaddingLeftMm
        val contentRightMm = borderFrameX + borderFrameW - borderInsetMm - textPaddingRightMm
        val contentWidthMm = (contentRightMm - contentLeftMm).coerceAtLeast(10.0)

        val rowAreaLeftMm = borderFrameX + borderPadding.leftMm
        val rowAreaWidthMm = (borderFrameW - borderPadding.leftMm - borderPadding.rightMm).coerceAtLeast(10.0)

        var currentYMm =
            if (pb != null && pb.enabled) {
                borderFrameY + max(borderPadding.topMm, 2.0)
            } else {
                borderFrameY + borderPadding.topMm
            }

        val quadrille =
            cfg.quadrille?.takeIf { it.enabled }?.let { q ->
                val qInset = borderInsetMm + q.offsetMm
                PositionedQuadrille(
                    xMm = borderFrameX + qInset,
                    yMm = borderFrameY + qInset,
                    widthMm = (borderFrameW - 2 * qInset).coerceAtLeast(5.0),
                    heightMm = (borderFrameH - 2 * qInset).coerceAtLeast(5.0),
                    horizontalGridMm = q.horizontalGridMm.coerceAtLeast(1.0),
                    verticalGridMm = q.verticalGridMm.coerceAtLeast(1.0),
                    thicknessMm = q.thicknessMm,
                    color = q.color,
                )
            }

        val bandTexts = mutableListOf<PositionedTextBox>()

        // 1. Above-border header (in top margin above borderFrameY)
        cfg.aboveBorderHeader?.takeIf { it.enabled && it.hasAnyText }?.let { hdr ->
            val lineH = fontLineHeightMm(hdr.font)
            val bandY = (borderFrameY - hdr.offsetMm - lineH).coerceAtLeast(2.0)
            bandTexts.addAll(
                layoutRunningBand(
                    band = hdr,
                    pageIndex = page.pageIndex,
                    totalPages = totalPages,
                    xMm = borderFrameX,
                    yMm = bandY,
                    widthMm = borderFrameW,
                ),
            )
        }

        // 2. Inside-border header / title (at top of content area, advances currentYMm)
        cfg.insideBorderHeader?.takeIf { it.enabled && it.hasAnyText }?.let { hdr ->
            val topOffset = if (hdr.topOffsetMm > 0.0) hdr.topOffsetMm else cfg.titleTopOffset
            currentYMm += topOffset
            val laidOut =
                layoutRunningBand(
                    band = hdr,
                    pageIndex = page.pageIndex,
                    totalPages = totalPages,
                    xMm = contentLeftMm,
                    yMm = currentYMm,
                    widthMm = contentWidthMm,
                )
            bandTexts.addAll(laidOut)
            val maxBottom = laidOut.maxOfOrNull { it.yMm + it.heightMm } ?: currentYMm
            val titleSpacing = if (hdr.offsetMm > 0.0) hdr.offsetMm else cfg.titleSpacing
            currentYMm = maxBottom + titleSpacing
        }

        // 2b. Inside-border subtitle (below title, advances currentYMm)
        cfg.insideBorderSubtitle?.takeIf { it.enabled && it.hasAnyText }?.let { sub ->
            currentYMm += sub.topOffsetMm
            val laidOut =
                layoutRunningBand(
                    band = sub,
                    pageIndex = page.pageIndex,
                    totalPages = totalPages,
                    xMm = contentLeftMm,
                    yMm = currentYMm,
                    widthMm = contentWidthMm,
                )
            bandTexts.addAll(laidOut)
            val maxBottom = laidOut.maxOfOrNull { it.yMm + it.heightMm } ?: currentYMm
            val subSpacing = if (sub.offsetMm > 0.0) sub.offsetMm else cfg.subtitleSpacing
            currentYMm = maxBottom + subSpacing
        }

        // 2c. Inside-border section title (below subtitle, advances currentYMm)
        cfg.insideBorderSectionTitle?.takeIf { it.enabled && it.hasAnyText }?.let { sec ->
            currentYMm += sec.topOffsetMm
            val laidOut =
                layoutRunningBand(
                    band = sec,
                    pageIndex = page.pageIndex,
                    totalPages = totalPages,
                    xMm = contentLeftMm,
                    yMm = currentYMm,
                    widthMm = contentWidthMm,
                )
            bandTexts.addAll(laidOut)
            val maxBottom = laidOut.maxOfOrNull { it.yMm + it.heightMm } ?: currentYMm
            val secSpacing = if (sec.offsetMm > 0.0) sec.offsetMm else cfg.sectionTitleSpacing
            currentYMm = maxBottom + secSpacing
        }

        // 3. Footnote (anchored inside bottom of border)
        val effectiveFootnote = cfg.footnote ?: cfg.footer?.takeIf { it.position == RunningBandPosition.INSIDE_BORDER }
        effectiveFootnote?.takeIf { it.enabled && it.hasAnyText }?.let { ftn ->
            val lineH = fontLineHeightMm(ftn.font)
            val bottomOffset = if (ftn.offsetMm > 0.0) ftn.offsetMm else cfg.footnoteBottomOffset
            val bandY = borderFrameY + borderFrameH - borderInsetMm - bottomOffset - lineH
            bandTexts.addAll(
                layoutRunningBand(
                    band = ftn,
                    pageIndex = page.pageIndex,
                    totalPages = totalPages,
                    xMm = borderFrameX,
                    yMm = bandY,
                    widthMm = borderFrameW,
                ),
            )
        }

        // 3b. Page Footer (below border)
        val effectivePageFooter = cfg.pageFooter ?: cfg.footer?.takeIf { it.position != RunningBandPosition.INSIDE_BORDER }
        effectivePageFooter?.takeIf { it.enabled && it.hasAnyText }?.let { ftr ->
            if (page.pageIndex >= ftr.startPageNumber) {
                val lineH = fontLineHeightMm(ftr.font)
                val rawBandY = borderFrameY + borderFrameH + ftr.offsetMm
                val maxBandY = (cfg.heightMm - lineH - 2.5).coerceAtLeast(borderFrameY)
                val bandY = rawBandY.coerceAtMost(maxBandY)
                bandTexts.addAll(
                    layoutRunningBand(
                        band = ftr,
                        pageIndex = page.pageIndex,
                        totalPages = totalPages,
                        xMm = borderFrameX,
                        yMm = bandY,
                        widthMm = borderFrameW,
                    ),
                )
            }
        }

        // 4. Layout content nodes
        val positionedElements = mutableListOf<PositionedPageElement>()
        layoutNodeSequence(
            nodes = page.nodes,
            textAreaLeftMm = contentLeftMm,
            textAreaWidthMm = contentWidthMm,
            rowAreaLeftMm = rowAreaLeftMm,
            rowAreaWidthMm = rowAreaWidthMm,
            defaultVerticalSpacingMm = cfg.verticalSpacingMm,
            startYMm = currentYMm,
            outElements = positionedElements,
        )

        return PositionedPageLayout(
            pageIndex = page.pageIndex,
            elementId = page.elementId,
            widthMm = cfg.widthMm,
            heightMm = cfg.heightMm,
            leftMarginMm = effectiveLeftMargin,
            rightMarginMm = effectiveRightMargin,
            topMarginMm = cfg.topMarginMm,
            bottomMarginMm = cfg.bottomMarginMm,
            backgroundColor = cfg.backgroundColor,
            borderRects = borderRects,
            cropMarks = cfg.cropMarks?.takeIf { it.enabled },
            quadrille = quadrille,
            backgroundImage = cfg.backgroundImage?.takeIf { it.enabled && it.path.isNotBlank() },
            bandTexts = bandTexts,
            marginTexts = cfg.marginTexts.filter { it.enabled && it.text.isNotEmpty() },
            elements = positionedElements,
        )
    }

    private fun layoutRunningBand(
        band: AstRunningBandSpec,
        pageIndex: Int,
        totalPages: Int,
        xMm: Double,
        yMm: Double,
        widthMm: Double,
    ): List<PositionedTextBox> {
        val isEven = pageIndex % 2 == 0
        val effectiveLeft =
            buildString {
                if (band.leftText.isNotEmpty()) append(band.leftText)
                val innerOrOuter = if (isEven) band.outerText else band.innerText
                if (innerOrOuter.isNotEmpty()) {
                    if (isNotEmpty()) append(" ")
                    append(innerOrOuter)
                }
            }
        val effectiveRight =
            buildString {
                if (band.rightText.isNotEmpty()) append(band.rightText)
                val innerOrOuter = if (isEven) band.innerText else band.outerText
                if (innerOrOuter.isNotEmpty()) {
                    if (isNotEmpty()) append(" ")
                    append(innerOrOuter)
                }
            }

        val slots = mutableListOf<Pair<TextBlockAlign, String>>()
        if (effectiveLeft.isNotEmpty()) {
            slots.add(
                TextBlockAlign.LEFT to expandPlaceholders(effectiveLeft, pageIndex, totalPages, band.dateFormat),
            )
        }
        if (band.centerText.isNotEmpty()) {
            slots.add(
                TextBlockAlign.CENTER to expandPlaceholders(band.centerText, pageIndex, totalPages, band.dateFormat),
            )
        }
        if (effectiveRight.isNotEmpty()) {
            slots.add(
                TextBlockAlign.RIGHT to expandPlaceholders(effectiveRight, pageIndex, totalPages, band.dateFormat),
            )
        }

        return slots.map { (align, text) ->
            layoutTextBox(
                elementId = null,
                text = text,
                isParagraph = false,
                font = band.font,
                align = align,
                areaLeftMm = xMm,
                areaWidthMm = widthMm,
                topYMm = yMm,
                leftIndentMm = 0.0,
                rightIndentMm = 0.0,
                color = band.color,
                boxBorderThicknessMm = band.boxBorderThicknessMm,
                boxBorderStyle = band.boxBorderStyle,
                boxWidth = band.boxWidth,
                boxPadding = band.boxPadding,
                boxCornerRadiusMm = band.boxCornerRadiusMm,
                boxBorderColor = band.boxBorderColor,
                boxBackgroundColor = band.boxBackgroundColor,
            )
        }
    }

    private fun layoutNodeSequence(
        nodes: List<AstPageNode>,
        textAreaLeftMm: Double,
        textAreaWidthMm: Double,
        rowAreaLeftMm: Double,
        rowAreaWidthMm: Double,
        defaultVerticalSpacingMm: Double,
        startYMm: Double,
        outElements: MutableList<PositionedPageElement>,
    ): Double {
        var cursorY = startYMm
        var lastNodeWasText = false
        var lastTextVspaceMm = 0.0
        for (node in nodes) {
            when (node) {
                is AstPageNode.VerticalSpace -> {
                    cursorY = (cursorY + node.heightMm).coerceAtLeast(0.0)
                    lastNodeWasText = false
                    lastTextVspaceMm = 0.0
                }
                is AstPageNode.HorizontalRule -> {
                    if (lastNodeWasText) {
                        if (lastTextVspaceMm <= 0.0) {
                            cursorY += defaultVerticalSpacingMm
                        }
                        lastNodeWasText = false
                        lastTextVspaceMm = 0.0
                    }
                    cursorY += node.vspaceMm / 2.0
                    outElements.add(
                        PositionedHorizontalRule(
                            elementId = node.elementId,
                            x1Mm = textAreaLeftMm + node.leftIndentMm,
                            yMm = cursorY,
                            x2Mm =
                                (textAreaLeftMm + textAreaWidthMm - node.rightIndentMm).coerceAtLeast(
                                    textAreaLeftMm + node.leftIndentMm + 1.0,
                                ),
                            thicknessMm = node.thicknessMm,
                            color = node.color,
                        ),
                    )
                    cursorY += node.thicknessMm + (node.vspaceMm / 2.0)
                }
                is AstPageNode.TextBlock -> {
                    if (lastNodeWasText) {
                        cursorY += if (lastTextVspaceMm > 0.0) 0.0 else defaultVerticalSpacingMm
                    }
                    lastNodeWasText = true
                    lastTextVspaceMm = node.vspaceMm
                    val box =
                        layoutTextBox(
                            elementId = node.elementId,
                            text = node.text,
                            isParagraph = node.isParagraph,
                            font = node.font,
                            align = node.align,
                            areaLeftMm = textAreaLeftMm,
                            areaWidthMm = textAreaWidthMm,
                            topYMm = cursorY,
                            leftIndentMm = node.leftIndentMm,
                            rightIndentMm = node.rightIndentMm,
                            color = node.color,
                            boxBorderThicknessMm = node.boxBorderThicknessMm,
                            boxBorderStyle = node.boxBorderStyle,
                            boxWidth = node.boxWidth,
                            boxPadding = node.boxPadding,
                            boxCornerRadiusMm = node.boxCornerRadiusMm,
                            boxBorderColor = node.boxBorderColor,
                            boxBackgroundColor = node.boxBackgroundColor,
                        )
                    outElements.add(box)
                    cursorY = box.yMm + box.heightMm + node.vspaceMm
                }
                is AstPageNode.ItemRow -> {
                    if (lastNodeWasText) {
                        if (lastTextVspaceMm <= 0.0) {
                            cursorY += defaultVerticalSpacingMm
                        }
                        lastNodeWasText = false
                        lastTextVspaceMm = 0.0
                    }
                    cursorY = layoutItemRow(node, rowAreaLeftMm, rowAreaWidthMm, cursorY, outElements)
                }
                is AstPageNode.MultiColumnSection -> {
                    if (lastNodeWasText) {
                        if (lastTextVspaceMm <= 0.0) {
                            cursorY += defaultVerticalSpacingMm
                        }
                        lastNodeWasText = false
                        lastTextVspaceMm = 0.0
                    }
                    var colX = textAreaLeftMm
                    var maxColBottom = cursorY
                    node.columns.forEachIndexed { idx, colNodes ->
                        val colWidth = node.columnWidthsMm.getOrElse(idx) { textAreaWidthMm / node.columns.size.coerceAtLeast(1) }
                        val colBottom =
                            layoutNodeSequence(
                                nodes = colNodes,
                                textAreaLeftMm = colX,
                                textAreaWidthMm = colWidth,
                                rowAreaLeftMm = colX,
                                rowAreaWidthMm = colWidth,
                                defaultVerticalSpacingMm = defaultVerticalSpacingMm,
                                startYMm = cursorY,
                                outElements = outElements,
                            )
                        if (colBottom > maxColBottom) {
                            maxColBottom = colBottom
                        }
                        colX += colWidth + node.gapMm
                    }
                    cursorY = maxColBottom
                }
            }
        }
        return cursorY
    }

    private fun layoutTextBox(
        elementId: String?,
        text: String,
        isParagraph: Boolean,
        font: AstFontSpec,
        align: TextBlockAlign,
        areaLeftMm: Double,
        areaWidthMm: Double,
        topYMm: Double,
        leftIndentMm: Double,
        rightIndentMm: Double,
        color: String,
        boxBorderThicknessMm: Double,
        boxBorderStyle: BorderLineStyle,
        boxWidth: BoxWidthSpec,
        boxPadding: AstPaddingSpec,
        boxCornerRadiusMm: Double,
        boxBorderColor: String,
        boxBackgroundColor: String,
    ): PositionedTextBox {
        val hasBox = boxBorderThicknessMm > 0.0 || !boxBackgroundColor.equals("transparent", ignoreCase = true)
        val padLeft = if (hasBox) boxPadding.leftMm else 0.0
        val padRight = if (hasBox) boxPadding.rightMm else 0.0
        val padTop = if (hasBox) boxPadding.topMm else 0.0
        val padBottom = if (hasBox) boxPadding.bottomMm else 0.0

        val usableAreaLeft = areaLeftMm + leftIndentMm
        val usableAreaWidth = (areaWidthMm - leftIndentMm - rightIndentMm).coerceAtLeast(10.0)
        val maxTextWrapWidth =
            when (boxWidth) {
                is BoxWidthSpec.FixedMm -> (boxWidth.widthMm - padLeft - padRight).coerceAtLeast(5.0)
                else -> (usableAreaWidth - padLeft - padRight).coerceAtLeast(5.0)
            }

        val lines =
            if (isParagraph) {
                wrapTextToLines(text, maxTextWrapWidth, font)
            } else {
                text.split("\n")
            }

        val lineHeightMm = fontLineHeightMm(font, isParagraph)
        val maxLineWidthMm = lines.maxOfOrNull { estimateTextWidthMm(it, font) } ?: 0.0

        val resolvedBoxWidthMm =
            when (boxWidth) {
                is BoxWidthSpec.FullWidth -> usableAreaWidth
                is BoxWidthSpec.FixedMm -> boxWidth.widthMm.coerceAtMost(usableAreaWidth)
                is BoxWidthSpec.FitContent ->
                    if (hasBox) {
                        (maxLineWidthMm + padLeft + padRight).coerceAtMost(usableAreaWidth)
                    } else {
                        usableAreaWidth
                    }
            }

        val boxXMm =
            when (align) {
                TextBlockAlign.LEFT, TextBlockAlign.JUSTIFY, TextBlockAlign.INNER -> usableAreaLeft
                TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> usableAreaLeft + usableAreaWidth - resolvedBoxWidthMm
                TextBlockAlign.CENTER -> usableAreaLeft + (usableAreaWidth - resolvedBoxWidthMm) / 2.0
            }

        val textHeightMm = (lines.size.coerceAtLeast(1)) * lineHeightMm
        val resolvedBoxHeightMm = textHeightMm + padTop + padBottom

        return PositionedTextBox(
            elementId = elementId,
            xMm = boxXMm,
            yMm = topYMm,
            widthMm = resolvedBoxWidthMm,
            heightMm = resolvedBoxHeightMm,
            textXMm = boxXMm + padLeft,
            textYMm = topYMm + padTop,
            textWidthMm = (resolvedBoxWidthMm - padLeft - padRight).coerceAtLeast(1.0),
            lines = lines,
            lineHeightMm = lineHeightMm,
            font = font,
            align = align,
            isParagraph = isParagraph,
            textColor = color,
            boxBorderThicknessMm = boxBorderThicknessMm,
            boxBorderStyle = boxBorderStyle,
            boxCornerRadiusMm = boxCornerRadiusMm,
            boxBorderColor = boxBorderColor,
            boxBackgroundColor = boxBackgroundColor,
        )
    }

    private fun layoutItemRow(
        row: AstPageNode.ItemRow,
        areaLeftMm: Double,
        areaWidthMm: Double,
        startYMm: Double,
        outElements: MutableList<PositionedPageElement>,
    ): Double {
        if (row.items.isEmpty()) return startYMm

        var rowTopYMm = startYMm
        val hasAnyHeading = row.items.any { it is AstRowItem.ItemBox && it.heading?.text?.isNotEmpty() == true }
        if (hasAnyHeading) {
            val maxHeadingExtra =
                row.items
                    .filterIsInstance<AstRowItem.ItemBox>()
                    .mapNotNull { it.heading }
                    .maxOfOrNull { fontLineHeightMm(it.font ?: row.font) + it.offsetMm } ?: 0.0
            rowTopYMm += maxHeadingExtra
        }

        val maxBoxHeightMm = row.items.maxOf { it.heightMm }
        val totalItemsWidthMm = row.items.sumOf { it.widthMm.coerceAtLeast(0.0) }
        val count = row.items.size

        val (firstX, gapMm) =
            when (row.align) {
                RowAlignmentMode.FIXED -> {
                    val rowW = totalItemsWidthMm + (count - 1).coerceAtLeast(0) * row.horizontalSpacingMm
                    val startX = (areaLeftMm + (areaWidthMm - rowW) / 2.0).coerceAtLeast(areaLeftMm)
                    startX to row.horizontalSpacingMm
                }
                RowAlignmentMode.EQUAL, RowAlignmentMode.JUSTIFY -> {
                    if (count <= 1) {
                        (areaLeftMm + (areaWidthMm - totalItemsWidthMm) / 2.0).coerceAtLeast(areaLeftMm) to 0.0
                    } else {
                        val g = (areaWidthMm - totalItemsWidthMm).coerceAtLeast(0.0) / (count - 1)
                        areaLeftMm to g
                    }
                }
                RowAlignmentMode.LEFT -> {
                    (areaLeftMm + row.indentMm) to row.horizontalSpacingMm
                }
                RowAlignmentMode.RIGHT -> {
                    val rowW = totalItemsWidthMm + (count - 1).coerceAtLeast(0) * row.horizontalSpacingMm
                    (areaLeftMm + areaWidthMm - row.indentMm - rowW) to row.horizontalSpacingMm
                }
            }

        val itemXPositions = DoubleArray(count)
        var curX = firstX
        for (i in 0 until count) {
            itemXPositions[i] = curX
            curX += row.items[i].widthMm.coerceAtLeast(0.0) + gapMm
        }

        var maxFooterExtraMm = 0.0
        for (i in 0 until count) {
            val item = row.items[i]
            if (item is AstRowItem.ItemBox) {
                val outerX = itemXPositions[i]
                val outerY =
                    when (row.valign) {
                        RowVerticalAlign.TOP -> rowTopYMm
                        RowVerticalAlign.MIDDLE -> rowTopYMm + (maxBoxHeightMm - item.heightMm) / 2.0
                        RowVerticalAlign.BOTTOM -> rowTopYMm + (maxBoxHeightMm - item.heightMm)
                    }

                val insideFont = item.style.insideFont ?: row.font
                val footerFont = item.style.footerFont ?: row.font
                val insideColor = item.style.insideColor ?: item.style.textColor
                val footerColor = item.style.footerColor ?: item.style.textColor

                val wrappedInsideStr =
                    AlbumEasyAstEmitter.wrapInsideTextForBox(
                        text = item.insideText,
                        boxWidthMm = item.itemWidthMm,
                        fontSizePt = insideFont.sizePt,
                    )
                val insideLines =
                    if (wrappedInsideStr.isEmpty()) {
                        emptyList()
                    } else {
                        wrappedInsideStr.split("\n")
                    }

                val positionedHeading =
                    item.heading?.takeIf { it.text.isNotEmpty() }?.let { h ->
                        val hFont = h.font ?: row.font
                        val endIdx = (i + h.spanCount - 1).coerceIn(i, count - 1)
                        val spanRightX = itemXPositions[endIdx] + row.items[endIdx].widthMm
                        val spanWidth = (spanRightX - outerX).coerceAtLeast(item.widthMm)
                        val hLineH = fontLineHeightMm(hFont)
                        PositionedHeading(
                            text = h.text,
                            xMm = outerX,
                            yMm = outerY - h.offsetMm - hLineH,
                            widthMm = spanWidth,
                            font = hFont,
                            align = h.align,
                            color = h.color,
                        )
                    }

                val footerYMm = outerY + item.heightMm + item.style.footerOffsetMm
                val hasFooter =
                    item.footerLeftText.isNotEmpty() ||
                        item.footerCenterText.isNotEmpty() ||
                        item.footerRightText.isNotEmpty()
                if (hasFooter) {
                    val footerLinesCount =
                        maxOf(
                            item.footerLeftText.count { it == '\n' } + 1,
                            item.footerCenterText.count { it == '\n' } + 1,
                            item.footerRightText.count { it == '\n' } + 1,
                        )
                    val extra = item.style.footerOffsetMm + footerLinesCount * (footerFont.sizePt * PT_TO_MM)
                    if (extra > maxFooterExtraMm) maxFooterExtraMm = extra
                }

                outElements.add(
                    PositionedItemBox(
                        elementId = item.elementId,
                        referenceItemId = item.referenceItemId,
                        outerXMm = outerX,
                        outerYMm = outerY,
                        outerWidthMm = item.widthMm,
                        outerHeightMm = item.heightMm,
                        innerXMm = outerX + item.mountBorderMm,
                        innerYMm = outerY + item.mountBorderMm,
                        innerWidthMm = item.itemWidthMm,
                        innerHeightMm = item.itemHeightMm,
                        mountBorderMm = item.mountBorderMm,
                        shape = item.shape,
                        insideLines = insideLines,
                        insideFont = insideFont,
                        insideColor = insideColor,
                        insideAlign = item.style.insideAlign,
                        footerLeftText = item.footerLeftText,
                        footerCenterText = item.footerCenterText,
                        footerRightText = item.footerRightText,
                        footerFont = footerFont,
                        footerColor = footerColor,
                        footerAlign = item.style.footerAlign,
                        footerYMm = footerYMm,
                        heading = positionedHeading,
                        style = item.style,
                        path = item.path,
                        showFrame = item.showFrame,
                    ),
                )
            }
        }

        return rowTopYMm + maxBoxHeightMm + maxFooterExtraMm + row.verticalSpacingMm
    }

    fun fontLineHeightMm(
        font: AstFontSpec,
        isParagraph: Boolean = true,
    ): Double {
        val factor =
            if (isParagraph) {
                1.05
            } else if (font.sizePt >= 16.0) {
                0.90
            } else {
                0.85
            }
        return (font.sizePt * PT_TO_MM * factor) + font.lineLeadingMm
    }

    fun estimateTextWidthMm(
        text: String,
        font: AstFontSpec,
    ): Double {
        if (text.isEmpty()) return 0.0
        val lowerFamily = font.family.trim().lowercase()
        val isMono = lowerFamily.startsWith("courier") || lowerFamily in setOf("cn", "cb", "ci", "cbi")
        val isSerif =
            lowerFamily.startsWith("times") || lowerFamily in setOf("tn", "tb", "ti", "tbi") ||
                lowerFamily.contains("serif") || lowerFamily.contains("caladea") || lowerFamily.contains("cambria") ||
                lowerFamily.contains("pagella") || lowerFamily.contains("palatino") || lowerFamily.contains("bonum") ||
                lowerFamily.contains("bookman") || lowerFamily.contains("garamond")
        val isBold = font.style == FontStyleSpec.BOLD || font.style == FontStyleSpec.BOLD_ITALIC

        var totalEm = 0.0
        for (ch in text) {
            val charEm =
                if (isMono) {
                    0.60
                } else if (isSerif) {
                    val base =
                        when (ch) {
                            ' ', '\t', '.', ',', ':', ';' -> 0.250
                            '\'', '`' -> 0.180
                            '|' -> 0.200
                            'i', 'l', 'j', 't' -> 0.278
                            'I', '!', 'f', 'r', '(', ')', '[', ']', '-', '/', '\u2018', '\u2019' -> 0.333
                            's' -> 0.389
                            '"' -> 0.408
                            'a', 'c', 'e', 'v', 'y', 'z', '\u201C', '\u201D' -> 0.444
                            in '0'..'9', 'b', 'd', 'g', 'h', 'k', 'n', 'o', 'p', 'q', 'u', 'x', '\u2013' -> 0.500
                            'F', 'P', 'S', 'Z', '\u00D7' -> 0.556
                            'E', 'L', 'T' -> 0.611
                            'B', 'C', 'R' -> 0.667
                            'A', 'D', 'G', 'H', 'K', 'N', 'O', 'Q', 'U', 'V', 'X', 'Y', 'w' -> 0.722
                            '\u00BC', '\u00BD', '\u00BE' -> 0.750
                            'm', '&' -> 0.778
                            'M' -> 0.889
                            'W' -> 0.944
                            else -> 0.500
                        }
                    if (isBold) base * 1.05 else base
                } else {
                    val base =
                        when (ch) {
                            ' ', '\t' -> 0.278
                            'i', 'l', 'I', '!', '.', ',', ':', ';', '\'', '|', '`' -> 0.278
                            'j', 'f', 't', 'r', '(', ')', '[', ']', '{', '}', '"', '-' -> 0.333
                            'm', 'w', 'M', 'W', '@', '%' -> 0.889
                            in 'A'..'Z' -> 0.68
                            in '0'..'9' -> 0.556
                            else -> 0.525
                        }
                    if (isBold) base * 1.05 else base
                }
            totalEm += charEm
        }

        val trackingMm = (text.length - 1).coerceAtLeast(0) * font.charSpacingMm
        return totalEm * font.sizePt * PT_TO_MM + trackingMm
    }

    fun wrapTextToLines(
        text: String,
        maxWidthMm: Double,
        font: AstFontSpec,
    ): List<String> {
        if (text.isEmpty()) return listOf("")
        val normalized = text.replace("\r\n", "\n")
        val paragraphs =
            normalized.split(Regex("\\n{2,}|\\\\n")).map { para ->
                para.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
            }

        val result = mutableListOf<String>()
        paragraphs.forEachIndexed { pIdx, para ->
            if (pIdx > 0) {
                result.add("")
            }
            if (para.isBlank()) {
                result.add("")
            } else {
                val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
                var current = StringBuilder()
                for (word in words) {
                    if (current.isEmpty()) {
                        current.append(word)
                    } else {
                        val candidate = "$current $word"
                        if (estimateTextWidthMm(candidate, font) <= maxWidthMm + 0.18) {
                            current.append(' ').append(word)
                        } else {
                            result.add(current.toString())
                            current = StringBuilder(word)
                        }
                    }
                }
                if (current.isNotEmpty()) {
                    result.add(current.toString())
                }
            }
        }
        return if (result.isEmpty()) listOf("") else result
    }

    fun expandPlaceholders(
        template: String,
        pageIndex: Int,
        totalPages: Int,
        defaultDateFormat: String = "yyyy-MM-dd",
    ): String {
        if (!template.contains('{')) return template
        val isoDate = getCurrentIsoDate() // YYYY-MM-DD
        val parts = isoDate.split('-')
        val yearStr = parts.getOrElse(0) { "2026" }
        val monthStr = parts.getOrElse(1) { "01" }
        val dayStr = parts.getOrElse(2) { "01" }
        return template
            .replace(Regex("(?i)\\{page_number\\}"), pageIndex.toString())
            .replace(Regex("(?i)\\{page_count\\}"), totalPages.toString())
            .replace(Regex("(?i)\\{total_pages\\}"), totalPages.toString())
            .replace(Regex("(?i)\\{date(?::([^}]+))?\\}")) { match ->
                val fmtPattern = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: defaultDateFormat
                fmtPattern
                    .replace("yyyy", yearStr)
                    .replace("MM", monthStr)
                    .replace("dd", dayStr)
                    .ifBlank { isoDate }
            }
    }

    /**
     * Parses a DSL colour string (`"black"`, `"white"`, `"grey"`, `"#RRGGBB"`, `"200,200,200"`, etc.)
     * into 0..255 RGB components, or `null` if `"transparent"`.
     */
    fun parseRgbColor(colorStr: String?): Triple<Int, Int, Int>? {
        val raw = colorStr?.trim()?.lowercase() ?: return Triple(0, 0, 0)
        if (raw.isEmpty() || raw == "transparent" || raw == "none" || raw == "clear") return null
        when (raw) {
            "black" -> return Triple(0, 0, 0)
            "white" -> return Triple(255, 255, 255)
            "grey", "gray" -> return Triple(128, 128, 128)
            "light_grey", "lightgray", "lightgrey" -> return Triple(204, 204, 204)
            "dark_grey", "darkgray", "darkgrey" -> return Triple(64, 64, 64)
            "red" -> return Triple(204, 0, 0)
            "green" -> return Triple(0, 140, 0)
            "blue" -> return Triple(0, 70, 180)
            "yellow" -> return Triple(230, 190, 0)
        }
        if (raw.startsWith("#")) {
            val hex = raw.removePrefix("#")
            if (hex.length == 6) {
                val r = hex.substring(0, 2).toIntOrNull(16) ?: 0
                val g = hex.substring(2, 4).toIntOrNull(16) ?: 0
                val b = hex.substring(4, 6).toIntOrNull(16) ?: 0
                return Triple(r, g, b)
            } else if (hex.length == 8) {
                val a = hex.substring(0, 2).toIntOrNull(16) ?: 255
                if (a == 0) return null
                val r = hex.substring(2, 4).toIntOrNull(16) ?: 0
                val g = hex.substring(4, 6).toIntOrNull(16) ?: 0
                val b = hex.substring(6, 8).toIntOrNull(16) ?: 0
                return Triple(r, g, b)
            }
        }
        if (raw.contains(',')) {
            val comps = raw.split(',').map { it.trim().toIntOrNull()?.coerceIn(0, 255) ?: 0 }
            if (comps.size >= 3) {
                return Triple(comps[0], comps[1], comps[2])
            }
        }
        return Triple(0, 0, 0)
    }
}
