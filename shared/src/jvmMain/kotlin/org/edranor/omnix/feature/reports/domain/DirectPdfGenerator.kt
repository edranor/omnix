@file:Suppress("UndocumentedPublicClass", "UndocumentedPublicFunction", "LongMethod")

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDDocumentInformation
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDFont
import org.apache.pdfbox.pdmodel.font.PDType0Font
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec
import org.edranor.omnix.feature.reports.domain.dsl.BorderLineStyle
import org.edranor.omnix.feature.reports.domain.dsl.FontStyleSpec
import org.edranor.omnix.feature.reports.domain.dsl.ItemBoxShape
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator
import org.edranor.omnix.feature.reports.domain.dsl.PositionedHorizontalRule
import org.edranor.omnix.feature.reports.domain.dsl.PositionedItemBox
import org.edranor.omnix.feature.reports.domain.dsl.PositionedPageLayout
import org.edranor.omnix.feature.reports.domain.dsl.PositionedTextBox
import org.edranor.omnix.feature.reports.domain.dsl.TextBlockAlign
import java.awt.Color
import java.io.File
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * JVM/Desktop implementation of [DirectPdfGenerator] using Apache PDFBox 3.0.
 */
actual class DirectPdfGenerator actual constructor(
    private val imageRepository: ImageRepository?,
) {
    /**
     * Renders [ast] directly to [outputPdfPath].
     */
    actual suspend fun generatePdf(
        ast: OmnixAlbumAst,
        outputPdfPath: String,
        workingDir: String?,
    ): DirectPdfResult =
        withContext(Dispatchers.IO) {
            try {
                val outFile = File(outputPdfPath)
                outFile.parentFile?.mkdirs()

                val pageLayouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)

                PDDocument().use { doc ->
                    doc.documentInformation =
                        PDDocumentInformation().apply {
                            title = ast.title
                            author = ast.author
                            creator = "Omnix"
                        }

                    val loadedFonts = mutableMapOf<String, PDFont>()
                    for (cf in ast.customFonts) {
                        val path = cf.filePath
                        if (!path.isNullOrBlank()) {
                            val fontFile = File(path)
                            if (fontFile.exists() && fontFile.isFile) {
                                runCatching {
                                    val pdFont = PDType0Font.load(doc, fontFile)
                                    loadedFonts[cf.alias.lowercase()] = pdFont
                                    loadedFonts[cf.fontName.lowercase()] = pdFont
                                }
                            }
                        }
                    }

                    for (layout in pageLayouts) {
                        renderPage(doc, layout, loadedFonts, workingDir ?: outFile.parent)
                    }

                    doc.save(outFile)
                }

                DirectPdfResult(
                    success = true,
                    outputPdfPath = outFile.absolutePath,
                    warnings = ast.warnings,
                )
            } catch (e: Exception) {
                DirectPdfResult(
                    success = false,
                    outputPdfPath = outputPdfPath,
                    errorMessage = e.message ?: "Failed to generate PDF",
                    warnings = ast.warnings,
                )
            }
        }

    private suspend fun renderPage(
        doc: PDDocument,
        layout: PositionedPageLayout,
        fontCache: MutableMap<String, PDFont>,
        workingDir: String?,
    ) {
        val pageW = mmToPt(layout.widthMm)
        val pageH = mmToPt(layout.heightMm)
        val pdPage = PDPage(PDRectangle(pageW, pageH))
        doc.addPage(pdPage)

        fun yPt(yMmFromTop: Double): Float = pageH - mmToPt(yMmFromTop)

        PDPageContentStream(doc, pdPage).use { cs ->
            // 1. Page background colour
            val bgRgb = OmnixPageLayoutCalculator.parseRgbColor(layout.backgroundColor)
            if (bgRgb != null && bgRgb != Triple(255, 255, 255)) {
                cs.setNonStrokingColor(Color(bgRgb.first, bgRgb.second, bgRgb.third))
                cs.addRect(0f, 0f, pageW, pageH)
                cs.fill()
            }

            // 2. Background image
            layout.backgroundImage?.let { bgImg ->
                loadImageObject(doc, bgImg.path, workingDir)?.let { imgObj ->
                    val drawW = imgObj.width * bgImg.scale.toFloat()
                    val drawH = imgObj.height * bgImg.scale.toFloat()
                    val x = mmToPt(layout.leftMarginMm + bgImg.xOffsetMm)
                    val y = yPt(layout.topMarginMm + bgImg.yOffsetMm) - drawH
                    cs.drawImage(imgObj, x, y, drawW, drawH)
                }
            }

            // 3. Crop marks
            layout.cropMarks?.let { cm ->
                cs.setStrokingColor(Color.BLACK)
                cs.setLineWidth(mmToPt(cm.thicknessMm).coerceAtLeast(0.1f))
                cs.setLineDashPattern(floatArrayOf(), 0f)
                val len = mmToPt(cm.lengthMm)
                val off = mmToPt(cm.offsetMm)
                val leftX = mmToPt(layout.leftMarginMm)
                val rightX = pageW - mmToPt(layout.rightMarginMm)
                val topY = pageH - mmToPt(layout.topMarginMm)
                val botY = mmToPt(layout.bottomMarginMm)

                // Top-left
                drawLine(cs, leftX - off - len, topY, leftX - off, topY)
                drawLine(cs, leftX, topY + off, leftX, topY + off + len)
                // Top-right
                drawLine(cs, rightX + off, topY, rightX + off + len, topY)
                drawLine(cs, rightX, topY + off, rightX, topY + off + len)
                // Bottom-left
                drawLine(cs, leftX - off - len, botY, leftX - off, botY)
                drawLine(cs, leftX, botY - off - len, leftX, botY - off)
                // Bottom-right
                drawLine(cs, rightX + off, botY, rightX + off + len, botY)
                drawLine(cs, rightX, botY - off - len, rightX, botY - off)
            }

            // 4. Quadrille grid
            layout.quadrille?.let { q ->
                val qColor = toAwtColor(q.color, Color(204, 204, 204))
                cs.setStrokingColor(qColor)
                cs.setLineWidth(mmToPt(q.thicknessMm).coerceAtLeast(0.1f))
                cs.setLineDashPattern(floatArrayOf(), 0f)
                var xMm = q.xMm
                val endXMm = q.xMm + q.widthMm
                val endYMm = q.yMm + q.heightMm
                while (xMm <= endXMm + 0.01) {
                    drawLine(cs, mmToPt(xMm), yPt(q.yMm), mmToPt(xMm), yPt(endYMm))
                    xMm += q.horizontalGridMm
                }
                var yMm = q.yMm
                while (yMm <= endYMm + 0.01) {
                    drawLine(cs, mmToPt(q.xMm), yPt(yMm), mmToPt(endXMm), yPt(yMm))
                    yMm += q.verticalGridMm
                }
            }

            // 5. Page border rects
            for (br in layout.borderRects) {
                cs.setStrokingColor(toAwtColor(br.color, Color.BLACK))
                cs.setLineWidth(mmToPt(br.thicknessMm).coerceAtLeast(0.15f))
                cs.setLineDashPattern(floatArrayOf(), 0f)
                cs.addRect(
                    mmToPt(br.xMm),
                    yPt(br.yMm + br.heightMm),
                    mmToPt(br.widthMm),
                    mmToPt(br.heightMm),
                )
                cs.stroke()
            }

            // 6. Running header/footer bands
            for (bandBox in layout.bandTexts) {
                renderTextBox(doc, cs, bandBox, ::yPt, fontCache)
            }

            // 7. Content elements
            for (el in layout.elements) {
                when (el) {
                    is PositionedTextBox -> renderTextBox(doc, cs, el, ::yPt, fontCache)
                    is PositionedHorizontalRule -> {
                        cs.setStrokingColor(toAwtColor(el.color, Color.BLACK))
                        cs.setLineWidth(mmToPt(el.thicknessMm).coerceAtLeast(0.15f))
                        cs.setLineDashPattern(floatArrayOf(), 0f)
                        val y = yPt(el.yMm)
                        drawLine(cs, mmToPt(el.x1Mm), y, mmToPt(el.x2Mm), y)
                    }
                    is PositionedItemBox -> renderItemBox(doc, cs, el, ::yPt, fontCache, workingDir)
                }
            }
        }
    }

    private fun renderTextBox(
        doc: PDDocument,
        cs: PDPageContentStream,
        box: PositionedTextBox,
        yPt: (Double) -> Float,
        fontCache: MutableMap<String, PDFont>,
    ) {
        val pdFont = resolvePdfFont(doc, box.font, fontCache)
        val fontSizePt = box.font.sizePt.toFloat().coerceAtLeast(1f)
        val textAreaLeftPt = mmToPt(box.textXMm)
        val textAreaWidthPt = mmToPt(box.textWidthMm)

        val effectiveLines =
            if (box.isParagraph) {
                wrapParagraphLinesForPdfFont(box.lines, pdFont, fontSizePt, textAreaWidthPt)
            } else {
                box.lines
            }

        val padTopMm = (box.textYMm - box.yMm).coerceAtLeast(0.0)
        val padBottomMm = (box.heightMm - box.lines.size.coerceAtLeast(1) * box.lineHeightMm - padTopMm).coerceAtLeast(0.0)
        val effectiveHeightMm = effectiveLines.size.coerceAtLeast(1) * box.lineHeightMm + padTopMm + padBottomMm

        val boxX = mmToPt(box.xMm)
        val boxY = yPt(box.yMm + effectiveHeightMm)
        val boxW = mmToPt(box.widthMm)
        val boxH = mmToPt(effectiveHeightMm)

        // Optional background fill
        OmnixPageLayoutCalculator.parseRgbColor(box.boxBackgroundColor)?.let { (r, g, b) ->
            cs.setNonStrokingColor(Color(r, g, b))
            cs.addRect(boxX, boxY, boxW, boxH)
            cs.fill()
        }

        // Optional box border
        if (box.boxBorderThicknessMm > 0.0 && box.boxBorderStyle != BorderLineStyle.NONE) {
            cs.setStrokingColor(toAwtColor(box.boxBorderColor, Color.BLACK))
            val strokePt = mmToPt(box.boxBorderThicknessMm).coerceAtLeast(0.2f)
            cs.setLineWidth(strokePt)
            applyDashPattern(cs, box.boxBorderStyle, strokePt)
            cs.addRect(boxX, boxY, boxW, boxH)
            cs.stroke()
            if (box.boxBorderStyle == BorderLineStyle.DOUBLE) {
                val inset = strokePt * 2.5f
                if (boxW > inset * 2 && boxH > inset * 2) {
                    cs.addRect(boxX + inset, boxY + inset, boxW - 2 * inset, boxH - 2 * inset)
                    cs.stroke()
                }
            }
            cs.setLineDashPattern(floatArrayOf(), 0f)
        }

        val textColor = toAwtColor(box.textColor, Color.BLACK)
        cs.setNonStrokingColor(textColor)
        cs.setStrokingColor(textColor)

        val ascentMm = box.font.sizePt * OmnixPageLayoutCalculator.PT_TO_MM * 0.82

        effectiveLines.forEachIndexed { idx, rawLine ->
            val cleanLine = sanitizeForFont(rawLine, pdFont)
            if (cleanLine.isNotEmpty()) {
                val baselineYMm = box.textYMm + idx * box.lineHeightMm + ascentMm
                val baselineYPt = yPt(baselineYMm)
                val isLastLineOfParagraph = idx == effectiveLines.lastIndex || effectiveLines[idx + 1].isBlank()

                if (box.align == TextBlockAlign.JUSTIFY && !isLastLineOfParagraph) {
                    val words = cleanLine.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                    if (words.size > 1) {
                        val wordWidths = FloatArray(words.size) { wIdx -> measureTextWidthPt(pdFont, fontSizePt, words[wIdx]) }
                        val totalWordsWidthPt = wordWidths.sum()
                        val gapPt = ((textAreaWidthPt - totalWordsWidthPt) / (words.size - 1)).coerceAtLeast(0f)
                        var curXPt = textAreaLeftPt
                        for (wIdx in words.indices) {
                            drawSingleLineText(cs, pdFont, fontSizePt, curXPt, baselineYPt, words[wIdx])
                            curXPt += wordWidths[wIdx] + gapPt
                        }
                    } else {
                        drawSingleLineText(cs, pdFont, fontSizePt, textAreaLeftPt, baselineYPt, cleanLine)
                    }
                } else {
                    val lineWidthPt = measureTextWidthPt(pdFont, fontSizePt, cleanLine)
                    val lineXPt =
                        when (box.align) {
                            TextBlockAlign.LEFT, TextBlockAlign.JUSTIFY, TextBlockAlign.INNER -> textAreaLeftPt
                            TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> textAreaLeftPt + (textAreaWidthPt - lineWidthPt)
                            TextBlockAlign.CENTER -> textAreaLeftPt + (textAreaWidthPt - lineWidthPt) / 2f
                        }
                    drawSingleLineText(cs, pdFont, fontSizePt, lineXPt, baselineYPt, cleanLine)
                }
            }
        }
    }

    private fun wrapParagraphLinesForPdfFont(
        initialLines: List<String>,
        pdFont: PDFont,
        fontSizePt: Float,
        maxWidthPt: Float,
    ): List<String> {
        if (initialLines.isEmpty()) return listOf("")
        val paragraphs = mutableListOf<String>()
        val currentPara = StringBuilder()
        for (line in initialLines) {
            if (line.isBlank()) {
                if (currentPara.isNotEmpty()) {
                    paragraphs.add(currentPara.toString())
                    currentPara.clear()
                }
                paragraphs.add("")
            } else {
                if (currentPara.isNotEmpty()) currentPara.append(' ')
                currentPara.append(line.trim())
            }
        }
        if (currentPara.isNotEmpty()) {
            paragraphs.add(currentPara.toString())
        }

        val wrapped = mutableListOf<String>()
        for (para in paragraphs) {
            if (para.isBlank()) {
                wrapped.add("")
            } else {
                wrapped.addAll(wrapSingleParagraphForPdfFont(para, pdFont, fontSizePt, maxWidthPt))
            }
        }
        return if (wrapped.isEmpty()) listOf("") else wrapped
    }

    private fun wrapSingleParagraphForPdfFont(
        para: String,
        pdFont: PDFont,
        fontSizePt: Float,
        maxWidthPt: Float,
    ): List<String> {
        val result = mutableListOf<String>()
        val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
        var currentLine = StringBuilder()
        for (word in words) {
            if (currentLine.isEmpty()) {
                currentLine.append(word)
            } else {
                val candidate = "$currentLine $word"
                val cleanCandidate = sanitizeForFont(candidate, pdFont)
                if (measureTextWidthPt(pdFont, fontSizePt, cleanCandidate) <= maxWidthPt + 0.5f) {
                    currentLine.append(' ').append(word)
                } else {
                    result.add(currentLine.toString())
                    currentLine = StringBuilder(word)
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            result.add(currentLine.toString())
        }
        return result
    }

    private suspend fun renderItemBox(
        doc: PDDocument,
        cs: PDPageContentStream,
        item: PositionedItemBox,
        yPt: (Double) -> Float,
        fontCache: MutableMap<String, PDFont>,
        workingDir: String?,
    ) {
        // 1. Optional heading above item box
        item.heading?.let { h ->
            val hFont = resolvePdfFont(doc, h.font, fontCache)
            val hSize = h.font.sizePt.toFloat().coerceAtLeast(1f)
            val cleanText = sanitizeForFont(h.text, hFont)
            val textW = measureTextWidthPt(hFont, hSize, cleanText)
            val areaLeft = mmToPt(h.xMm)
            val areaW = mmToPt(h.widthMm)
            val xPt =
                when (h.align) {
                    TextBlockAlign.LEFT, TextBlockAlign.INNER -> areaLeft
                    TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> areaLeft + areaW - textW
                    else -> areaLeft + (areaW - textW) / 2f
                }
            val baselineYMm = h.yMm + h.font.sizePt * OmnixPageLayoutCalculator.PT_TO_MM * 0.85
            cs.setNonStrokingColor(toAwtColor(h.color, Color.BLACK))
            drawSingleLineText(cs, hFont, hSize, xPt, yPt(baselineYMm), cleanText)
        }

        val outerX = mmToPt(item.outerXMm)
        val outerY = yPt(item.outerYMm + item.outerHeightMm)
        val outerW = mmToPt(item.outerWidthMm)
        val outerH = mmToPt(item.outerHeightMm)

        // 2. Optional item box background colour (printed album pages leave stamp boxes white unless bg_color is explicitly set)
        OmnixPageLayoutCalculator.parseRgbColor(item.style.backgroundColor)?.let { (r, g, b) ->
            cs.setNonStrokingColor(Color(r, g, b))
            cs.addRect(outerX, outerY, outerW, outerH)
            cs.fill()
        }

        // 3. Item frame / geometric shape
        if (item.showFrame && item.style.borderThicknessMm > 0.0 && item.style.borderStyle != BorderLineStyle.NONE) {
            val strokePt = mmToPt(item.style.borderThicknessMm).coerceAtLeast(0.2f)
            cs.setStrokingColor(toAwtColor(item.style.borderColor, Color.BLACK))
            cs.setLineWidth(strokePt)
            applyDashPattern(cs, item.style.borderStyle, strokePt)

            drawItemShape(cs, item.shape, outerX, outerY, outerW, outerH, item.style.borderStyle)

            if (item.style.innerBorderHorizontalMm > 0.0 || item.style.innerBorderVerticalMm > 0.0) {
                val inX = mmToPt(item.style.innerBorderHorizontalMm.coerceAtLeast(0.8))
                val inY = mmToPt(item.style.innerBorderVerticalMm.coerceAtLeast(0.8))
                if (outerW > 2 * inX && outerH > 2 * inY) {
                    cs.setLineWidth(mmToPt(item.style.innerBorderThicknessMm).coerceAtLeast(0.15f))
                    cs.setLineDashPattern(floatArrayOf(), 0f)
                    drawItemShape(cs, item.shape, outerX + inX, outerY + inY, outerW - 2 * inX, outerH - 2 * inY, BorderLineStyle.SOLID)
                }
            }
            cs.setLineDashPattern(floatArrayOf(), 0f)
        }

        // 4. Optional embedded image
        val itemPath = item.path
        if (!itemPath.isNullOrBlank()) {
            loadImageObject(doc, itemPath, workingDir)?.let { imgObj ->
                val pad = item.style.imagePadding
                val availX = mmToPt(item.innerXMm + pad.leftMm)
                val availY = yPt(item.innerYMm + item.innerHeightMm - pad.bottomMm)
                val availW = mmToPt((item.innerWidthMm - pad.leftMm - pad.rightMm).coerceAtLeast(1.0))
                val availH = mmToPt((item.innerHeightMm - pad.topMm - pad.bottomMm).coerceAtLeast(1.0))

                if (item.style.imageStretch || imgObj.width <= 0 || imgObj.height <= 0) {
                    cs.drawImage(imgObj, availX, availY, availW, availH)
                } else {
                    val scale = min(availW / imgObj.width.toFloat(), availH / imgObj.height.toFloat())
                    val drawW = imgObj.width * scale
                    val drawH = imgObj.height * scale
                    val drawX = availX + (availW - drawW) / 2f
                    val drawY = availY + (availH - drawH) / 2f
                    cs.drawImage(imgObj, drawX, drawY, drawW, drawH)
                }
            }
        }

        // 5. Inside-box text lines (vertically centered inside inner item box)
        if (item.insideLines.isNotEmpty()) {
            val insideFont = resolvePdfFont(doc, item.insideFont, fontCache)
            val insideSizePt = item.insideFont.sizePt.toFloat().coerceAtLeast(1f)
            val lineHMm = OmnixPageLayoutCalculator.fontLineHeightMm(item.insideFont)
            val totalTextHMm = item.insideLines.size * lineHMm
            val startYMm = item.innerYMm + (item.innerHeightMm - totalTextHMm) / 2.0
            val ascentMm = item.insideFont.sizePt * OmnixPageLayoutCalculator.PT_TO_MM * 0.80
            val innerLeftPt = mmToPt(item.innerXMm)
            val innerWidthPt = mmToPt(item.innerWidthMm)

            cs.setNonStrokingColor(toAwtColor(item.insideColor, Color.BLACK))
            item.insideLines.forEachIndexed { idx, rawLine ->
                val cleanLine = sanitizeForFont(rawLine, insideFont)
                if (cleanLine.isNotEmpty()) {
                    val lineWPt = measureTextWidthPt(insideFont, insideSizePt, cleanLine)
                    val xPt =
                        when (item.insideAlign) {
                            TextBlockAlign.LEFT -> innerLeftPt + mmToPt(1.0)
                            TextBlockAlign.RIGHT -> innerLeftPt + innerWidthPt - lineWPt - mmToPt(1.0)
                            else -> innerLeftPt + (innerWidthPt - lineWPt) / 2f
                        }
                    val baselineYMm = startYMm + idx * lineHMm + ascentMm
                    drawSingleLineText(cs, insideFont, insideSizePt, xPt, yPt(baselineYMm), cleanLine)
                }
            }
        }

        // 6. Below-box footers (left, center, right)
        val footerFont = resolvePdfFont(doc, item.footerFont, fontCache)
        val footerSizePt = item.footerFont.sizePt.toFloat().coerceAtLeast(1f)
        val footerLineHMm = OmnixPageLayoutCalculator.fontLineHeightMm(item.footerFont)
        val footerAscentMm = item.footerFont.sizePt * OmnixPageLayoutCalculator.PT_TO_MM * 0.82
        cs.setNonStrokingColor(toAwtColor(item.footerColor, Color.BLACK))

        if (item.footerLeftText.isNotEmpty()) {
            item.footerLeftText.split("\n").forEachIndexed { idx, raw ->
                val clean = sanitizeForFont(raw, footerFont)
                if (clean.isNotEmpty()) {
                    val baselineYMm = item.footerYMm + idx * footerLineHMm + footerAscentMm
                    drawSingleLineText(cs, footerFont, footerSizePt, outerX, yPt(baselineYMm), clean)
                }
            }
        }
        if (item.footerCenterText.isNotEmpty()) {
            item.footerCenterText.split("\n").forEachIndexed { idx, raw ->
                val clean = sanitizeForFont(raw, footerFont)
                if (clean.isNotEmpty()) {
                    val wPt = measureTextWidthPt(footerFont, footerSizePt, clean)
                    val xPt =
                        when (item.footerAlign) {
                            TextBlockAlign.LEFT -> outerX
                            TextBlockAlign.RIGHT -> outerX + outerW - wPt
                            else -> outerX + (outerW - wPt) / 2f
                        }
                    val baselineYMm = item.footerYMm + idx * footerLineHMm + footerAscentMm
                    drawSingleLineText(cs, footerFont, footerSizePt, xPt, yPt(baselineYMm), clean)
                }
            }
        }
        if (item.footerRightText.isNotEmpty()) {
            item.footerRightText.split("\n").forEachIndexed { idx, raw ->
                val clean = sanitizeForFont(raw, footerFont)
                if (clean.isNotEmpty()) {
                    val wPt = measureTextWidthPt(footerFont, footerSizePt, clean)
                    val xPt = outerX + outerW - wPt
                    val baselineYMm = item.footerYMm + idx * footerLineHMm + footerAscentMm
                    drawSingleLineText(cs, footerFont, footerSizePt, xPt, yPt(baselineYMm), clean)
                }
            }
        }
    }

    private fun drawItemShape(
        cs: PDPageContentStream,
        shape: ItemBoxShape,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        borderStyle: BorderLineStyle,
    ) {
        when (shape) {
            ItemBoxShape.RECTANGLE -> {
                when (borderStyle) {
                    BorderLineStyle.CORNER -> {
                        val c = min(w, h) * 0.2f
                        // Bottom-left
                        drawLine(cs, x, y, x + c, y)
                        drawLine(cs, x, y, x, y + c)
                        // Bottom-right
                        drawLine(cs, x + w - c, y, x + w, y)
                        drawLine(cs, x + w, y, x + w, y + c)
                        // Top-left
                        drawLine(cs, x, y + h - c, x, y + h)
                        drawLine(cs, x, y + h, x + c, y + h)
                        // Top-right
                        drawLine(cs, x + w - c, y + h, x + w, y + h)
                        drawLine(cs, x + w, y + h - c, x + w, y + h)
                    }
                    BorderLineStyle.SIDES -> {
                        drawLine(cs, x, y, x, y + h)
                        drawLine(cs, x + w, y, x + w, y + h)
                    }
                    else -> {
                        cs.addRect(x, y, w, h)
                        cs.stroke()
                    }
                }
            }
            ItemBoxShape.TRIANGLE -> {
                drawPolygon(
                    cs,
                    listOf(
                        x to y,
                        (x + w) to y,
                        (x + w / 2f) to (y + h),
                    ),
                )
            }
            ItemBoxShape.INVERTED_TRIANGLE -> {
                drawPolygon(
                    cs,
                    listOf(
                        x to (y + h),
                        (x + w) to (y + h),
                        (x + w / 2f) to y,
                    ),
                )
            }
            ItemBoxShape.DIAMOND -> {
                drawPolygon(
                    cs,
                    listOf(
                        (x + w / 2f) to (y + h),
                        (x + w) to (y + h / 2f),
                        (x + w / 2f) to y,
                        x to (y + h / 2f),
                    ),
                )
            }
            ItemBoxShape.HEXAGON -> {
                val q = w * 0.25f
                drawPolygon(
                    cs,
                    listOf(
                        (x + q) to (y + h),
                        (x + w - q) to (y + h),
                        (x + w) to (y + h / 2f),
                        (x + w - q) to y,
                        (x + q) to y,
                        x to (y + h / 2f),
                    ),
                )
            }
            ItemBoxShape.OCTAGON -> {
                val cx = w * 0.29f
                val cy = h * 0.29f
                drawPolygon(
                    cs,
                    listOf(
                        (x + cx) to (y + h),
                        (x + w - cx) to (y + h),
                        (x + w) to (y + h - cy),
                        (x + w) to (y + cy),
                        (x + w - cx) to y,
                        (x + cx) to y,
                        x to (y + cy),
                        x to (y + h - cy),
                    ),
                )
            }
            ItemBoxShape.OVAL -> {
                val steps = 36
                val rx = w / 2f
                val ry = h / 2f
                val cx = x + rx
                val cy = y + ry
                val pts =
                    (0 until steps).map { idx ->
                        val angle = 2.0 * Math.PI * idx / steps
                        (cx + rx * cos(angle).toFloat()) to (cy + ry * sin(angle).toFloat())
                    }
                drawPolygon(cs, pts)
            }
        }
    }

    private fun drawPolygon(
        cs: PDPageContentStream,
        points: List<Pair<Float, Float>>,
    ) {
        if (points.isEmpty()) return
        cs.moveTo(points[0].first, points[0].second)
        for (i in 1 until points.size) {
            cs.lineTo(points[i].first, points[i].second)
        }
        cs.closePath()
        cs.stroke()
    }

    private fun drawLine(
        cs: PDPageContentStream,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
    ) {
        cs.moveTo(x1, y1)
        cs.lineTo(x2, y2)
        cs.stroke()
    }

    private fun applyDashPattern(
        cs: PDPageContentStream,
        style: BorderLineStyle,
        strokePt: Float,
    ) {
        when (style) {
            BorderLineStyle.DOTTED -> cs.setLineDashPattern(floatArrayOf(strokePt, strokePt * 2f), 0f)
            BorderLineStyle.DASHED -> cs.setLineDashPattern(floatArrayOf(strokePt * 4f, strokePt * 2f), 0f)
            BorderLineStyle.DOT_DASH -> cs.setLineDashPattern(floatArrayOf(strokePt * 4f, strokePt * 2f, strokePt, strokePt * 2f), 0f)
            else -> cs.setLineDashPattern(floatArrayOf(), 0f)
        }
    }

    private suspend fun loadImageObject(
        doc: PDDocument,
        rawPath: String,
        workingDir: String?,
    ): PDImageXObject? {
        if (rawPath.isBlank()) return null
        return runCatching {
            if (rawPath.startsWith("db://image/")) {
                val blobId = rawPath.removePrefix("db://image/")
                val bytes = imageRepository?.getImageBlob(blobId) ?: return null
                PDImageXObject.createFromByteArray(doc, bytes, blobId)
            } else {
                val clean = rawPath.removePrefix("file://")
                val directFile = File(clean)
                val resolvedFile =
                    if (directFile.isAbsolute || directFile.exists()) {
                        directFile
                    } else if (!workingDir.isNullOrBlank()) {
                        File(workingDir, clean)
                    } else {
                        directFile
                    }
                if (resolvedFile.exists() && resolvedFile.isFile) {
                    PDImageXObject.createFromFileByContent(resolvedFile, doc)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun resolvePdfFont(
        doc: PDDocument,
        fontSpec: AstFontSpec,
        fontCache: MutableMap<String, PDFont>,
    ): PDFont {
        val lower = fontSpec.family.trim().lowercase()
        fontCache[lower]?.let { return it }

        val fontKey = "${lower}_${fontSpec.style.name}"
        fontCache[fontKey]?.let { return it }

        val bundledResourcePath = getBundledFontResourcePath(lower, fontSpec.style)
        if (bundledResourcePath != null) {
            val loaded =
                runCatching {
                    DirectPdfGenerator::class.java.classLoader?.getResourceAsStream(bundledResourcePath)?.use { stream ->
                        PDType0Font.load(doc, stream)
                    }
                }.getOrNull()
            if (loaded != null) {
                fontCache[fontKey] = loaded
                return loaded
            }
        }

        val stdName =
            when {
                lower.startsWith("times") || lower in setOf("tn", "tb", "ti", "tbi") ||
                    lower.contains("serif") || lower.contains("caladea") || lower.contains("cambria") ||
                    lower.contains("pagella") || lower.contains("palatino") || lower.contains("bonum") ||
                    lower.contains("bookman") || lower.contains("garamond") ->
                    when (fontSpec.style) {
                        FontStyleSpec.BOLD -> Standard14Fonts.FontName.TIMES_BOLD
                        FontStyleSpec.ITALIC -> Standard14Fonts.FontName.TIMES_ITALIC
                        FontStyleSpec.BOLD_ITALIC -> Standard14Fonts.FontName.TIMES_BOLD_ITALIC
                        FontStyleSpec.NORMAL -> Standard14Fonts.FontName.TIMES_ROMAN
                    }
                lower.startsWith("courier") || lower in setOf("cn", "cb", "ci", "cbi") ->
                    when (fontSpec.style) {
                        FontStyleSpec.BOLD -> Standard14Fonts.FontName.COURIER_BOLD
                        FontStyleSpec.ITALIC -> Standard14Fonts.FontName.COURIER_OBLIQUE
                        FontStyleSpec.BOLD_ITALIC -> Standard14Fonts.FontName.COURIER_BOLD_OBLIQUE
                        FontStyleSpec.NORMAL -> Standard14Fonts.FontName.COURIER
                    }
                else ->
                    when (fontSpec.style) {
                        FontStyleSpec.BOLD -> Standard14Fonts.FontName.HELVETICA_BOLD
                        FontStyleSpec.ITALIC -> Standard14Fonts.FontName.HELVETICA_OBLIQUE
                        FontStyleSpec.BOLD_ITALIC -> Standard14Fonts.FontName.HELVETICA_BOLD_OBLIQUE
                        FontStyleSpec.NORMAL -> Standard14Fonts.FontName.HELVETICA
                    }
            }
        val type1 = PDType1Font(stdName)
        fontCache[fontKey] = type1
        return type1
    }

    private fun getBundledFontResourcePath(
        family: String,
        style: FontStyleSpec,
    ): String? {
        val baseDir = "composeResources/omnix.shared.generated.resources/font"
        return when {
            family.contains("caladea") || family.contains("cambria") -> {
                when (style) {
                    FontStyleSpec.BOLD -> "$baseDir/caladea_bold.ttf"
                    FontStyleSpec.ITALIC -> "$baseDir/caladea_italic.ttf"
                    FontStyleSpec.BOLD_ITALIC -> "$baseDir/caladea_bold_italic.ttf"
                    FontStyleSpec.NORMAL -> "$baseDir/caladea_regular.ttf"
                }
            }
            family.contains("carlito") || family.contains("calibri") -> {
                when (style) {
                    FontStyleSpec.BOLD -> "$baseDir/carlito_bold.ttf"
                    FontStyleSpec.ITALIC -> "$baseDir/carlito_italic.ttf"
                    FontStyleSpec.BOLD_ITALIC -> "$baseDir/carlito_bold_italic.ttf"
                    FontStyleSpec.NORMAL -> "$baseDir/carlito_regular.ttf"
                }
            }
            family.contains("pagella") || family.contains("palatino") -> {
                when (style) {
                    FontStyleSpec.BOLD -> "$baseDir/texgyre_pagella_bold.otf"
                    FontStyleSpec.ITALIC -> "$baseDir/texgyre_pagella_italic.otf"
                    FontStyleSpec.BOLD_ITALIC -> "$baseDir/texgyre_pagella_bold_italic.otf"
                    FontStyleSpec.NORMAL -> "$baseDir/texgyre_pagella_regular.otf"
                }
            }
            family.contains("bonum") || family.contains("bookman") -> {
                when (style) {
                    FontStyleSpec.BOLD -> "$baseDir/texgyre_bonum_bold.otf"
                    FontStyleSpec.ITALIC -> "$baseDir/texgyre_bonum_italic.otf"
                    FontStyleSpec.BOLD_ITALIC -> "$baseDir/texgyre_bonum_bold_italic.otf"
                    FontStyleSpec.NORMAL -> "$baseDir/texgyre_bonum_regular.otf"
                }
            }
            family.contains("garamond") -> {
                when (style) {
                    FontStyleSpec.BOLD -> "$baseDir/ebgaramond_bold.ttf"
                    FontStyleSpec.ITALIC -> "$baseDir/ebgaramond_italic.ttf"
                    FontStyleSpec.BOLD_ITALIC -> "$baseDir/ebgaramond_bold_italic.ttf"
                    FontStyleSpec.NORMAL -> "$baseDir/ebgaramond_regular.ttf"
                }
            }
            else -> null
        }
    }

    private fun sanitizeForFont(
        text: String,
        font: PDFont,
    ): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch == '\r' || ch == '\n') continue
            val ok =
                runCatching {
                    font.encode(ch.toString())
                    true
                }.getOrDefault(false)
            if (ok) {
                sb.append(ch)
            } else if (isVectorSymbol(ch)) {
                sb.append(ch)
            } else {
                when (ch) {
                    '•' -> sb.append("-")
                    '—' -> sb.append("--")
                    '–' -> sb.append("-")
                    '…' -> sb.append("...")
                    '“', '”' -> sb.append('"')
                    '‘', '’' -> sb.append('\'')
                    else -> sb.append('?')
                }
            }
        }
        return sb.toString()
    }

    private fun isVectorSymbol(ch: Char): Boolean = ch == '✓' || ch == '✔' || ch == '○' || ch == '◯' || ch == '★' || ch == '☆'

    private fun hasVectorSymbol(text: String): Boolean = text.any { isVectorSymbol(it) }

    private fun getVectorSymbolWidth(
        ch: Char,
        fontSizePt: Float,
    ): Float = fontSizePt * 0.85f

    private fun drawVectorSymbol(
        cs: PDPageContentStream,
        ch: Char,
        x: Float,
        y: Float,
        size: Float,
    ) {
        when (ch) {
            '○', '◯' -> {
                val r = size * 0.28f
                val cx = x + size * 0.40f
                val cy = y + size * 0.28f
                val strokeW = (size * 0.08f).coerceAtLeast(0.6f)
                cs.setLineWidth(strokeW)
                val k = 0.55228475f * r
                cs.moveTo(cx, cy + r)
                cs.curveTo(cx + k, cy + r, cx + r, cy + k, cx + r, cy)
                cs.curveTo(cx + r, cy - k, cx + k, cy - r, cx, cy - r)
                cs.curveTo(cx - k, cy - r, cx - r, cy - k, cx - r, cy)
                cs.curveTo(cx - r, cy + k, cx - k, cy + r, cx, cy + r)
                cs.stroke()
            }
            '✓', '✔' -> {
                val strokeW = (size * 0.11f).coerceAtLeast(0.7f)
                cs.setLineWidth(strokeW)
                cs.moveTo(x + size * 0.12f, y + size * 0.26f)
                cs.lineTo(x + size * 0.35f, y + size * 0.08f)
                cs.lineTo(x + size * 0.72f, y + size * 0.58f)
                cs.stroke()
            }
            '★', '☆' -> {
                val rOuter = size * 0.35f
                val rInner = rOuter * 0.45f
                val cx = x + size * 0.40f
                val cy = y + size * 0.28f
                val strokeW = (size * 0.08f).coerceAtLeast(0.6f)
                cs.setLineWidth(strokeW)
                for (i in 0 until 10) {
                    val angle = (kotlin.math.PI / 5.0 * i - kotlin.math.PI / 2.0)
                    val r = if (i % 2 == 0) rOuter else rInner
                    val px = (cx + r * kotlin.math.cos(angle)).toFloat()
                    val py = (cy + r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) cs.moveTo(px, py) else cs.lineTo(px, py)
                }
                cs.closePath()
                if (ch == '★') cs.fill() else cs.stroke()
            }
        }
    }

    private fun measureTextWidthPt(
        font: PDFont,
        fontSizePt: Float,
        text: String,
    ): Float {
        if (!hasVectorSymbol(text)) {
            return runCatching {
                (font.getStringWidth(text) / 1000f) * fontSizePt
            }.getOrElse {
                text.length * fontSizePt * 0.52f
            }
        }

        var total = 0f
        val textRun = StringBuilder()

        fun flushRun() {
            if (textRun.isNotEmpty()) {
                val str = textRun.toString()
                total +=
                    runCatching {
                        (font.getStringWidth(str) / 1000f) * fontSizePt
                    }.getOrElse {
                        str.length * fontSizePt * 0.52f
                    }
                textRun.setLength(0)
            }
        }

        for (ch in text) {
            if (isVectorSymbol(ch)) {
                flushRun()
                total += getVectorSymbolWidth(ch, fontSizePt)
            } else {
                textRun.append(ch)
            }
        }
        flushRun()
        return total
    }

    private fun drawSingleLineText(
        cs: PDPageContentStream,
        font: PDFont,
        fontSizePt: Float,
        xPt: Float,
        yPt: Float,
        text: String,
    ) {
        if (text.isEmpty()) return
        if (!hasVectorSymbol(text)) {
            cs.beginText()
            cs.setFont(font, fontSizePt)
            cs.newLineAtOffset(xPt, yPt)
            cs.showText(text)
            cs.endText()
            return
        }

        var curX = xPt
        val textRun = StringBuilder()

        fun flushRun() {
            if (textRun.isNotEmpty()) {
                val str = textRun.toString()
                cs.beginText()
                cs.setFont(font, fontSizePt)
                cs.newLineAtOffset(curX, yPt)
                cs.showText(str)
                cs.endText()
                curX += runCatching { (font.getStringWidth(str) / 1000f) * fontSizePt }.getOrElse { str.length * fontSizePt * 0.52f }
                textRun.setLength(0)
            }
        }

        for (ch in text) {
            if (isVectorSymbol(ch)) {
                flushRun()
                drawVectorSymbol(cs, ch, curX, yPt, fontSizePt)
                curX += getVectorSymbolWidth(ch, fontSizePt)
            } else {
                textRun.append(ch)
            }
        }
        flushRun()
    }

    private fun toAwtColor(
        colorStr: String?,
        defaultColor: Color,
    ): Color {
        val rgb = OmnixPageLayoutCalculator.parseRgbColor(colorStr) ?: return defaultColor
        return Color(rgb.first, rgb.second, rgb.third)
    }

    companion object {
        private const val MM_TO_PT = 72f / 25.4f

        fun mmToPt(mm: Double): Float = (mm * MM_TO_PT).toFloat()
    }
}
