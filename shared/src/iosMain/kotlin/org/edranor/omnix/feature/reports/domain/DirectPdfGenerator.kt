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

package org.edranor.omnix.feature.reports.domain

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec
import org.edranor.omnix.feature.reports.domain.dsl.FontStyleSpec
import org.edranor.omnix.feature.reports.domain.dsl.ItemBoxShape
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator
import org.edranor.omnix.feature.reports.domain.dsl.PositionedHorizontalRule
import org.edranor.omnix.feature.reports.domain.dsl.PositionedItemBox
import org.edranor.omnix.feature.reports.domain.dsl.PositionedPageLayout
import org.edranor.omnix.feature.reports.domain.dsl.PositionedTextBox
import org.edranor.omnix.feature.reports.domain.dsl.TextBlockAlign
import platform.CoreGraphics.*
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.create
import platform.UIKit.*

/**
 * iOS native implementation of [DirectPdfGenerator] utilizing Apple's UIKit and CoreGraphics PDF rendering engine.
 */
@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
actual class DirectPdfGenerator actual constructor(
    private val imageRepository: ImageRepository?,
) {
    /**
     * Renders [ast] directly to a multi-page PDF document at [outputPdfPath].
     */
    actual suspend fun generatePdf(
        ast: OmnixAlbumAst,
        outputPdfPath: String,
        workingDir: String?,
    ): DirectPdfResult =
        withContext(Dispatchers.Main) {
            try {
                ensureParentDirectoryExists(outputPdfPath)

                val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
                val started =
                    UIGraphicsBeginPDFContextToFile(
                        path = outputPdfPath,
                        bounds = CGRectMake(0.0, 0.0, 0.0, 0.0),
                        documentInfo = null,
                    )
                if (!started) {
                    return@withContext DirectPdfResult(
                        success = false,
                        outputPdfPath = outputPdfPath,
                        errorMessage = "Could not initialize iOS PDF graphics context for $outputPdfPath",
                        warnings = ast.warnings,
                    )
                }

                try {
                    for (layout in layouts) {
                        renderLayoutPage(layout, workingDir)
                    }
                } finally {
                    UIGraphicsEndPDFContext()
                }

                val exists = NSFileManager.defaultManager.fileExistsAtPath(outputPdfPath)
                if (!exists) {
                    return@withContext DirectPdfResult(
                        success = false,
                        outputPdfPath = outputPdfPath,
                        errorMessage = "Failed to create PDF file on disk",
                        warnings = ast.warnings,
                    )
                }

                DirectPdfResult(
                    success = true,
                    outputPdfPath = outputPdfPath,
                    warnings = ast.warnings,
                )
            } catch (e: Exception) {
                DirectPdfResult(
                    success = false,
                    outputPdfPath = outputPdfPath,
                    errorMessage = e.message ?: "Failed to generate PDF on iOS",
                    warnings = ast.warnings,
                )
            }
        }

    private fun ensureParentDirectoryExists(filePath: String) {
        val lastSlash = filePath.lastIndexOf('/')
        if (lastSlash > 0) {
            val dirPath = filePath.substring(0, lastSlash)
            val fileManager = NSFileManager.defaultManager
            if (!fileManager.fileExistsAtPath(dirPath)) {
                fileManager.createDirectoryAtPath(dirPath, withIntermediateDirectories = true, attributes = null, error = null)
            }
        }
    }

    private fun renderLayoutPage(
        layout: PositionedPageLayout,
        workingDir: String?,
    ) {
        val widthPt = mmToPt(layout.widthMm).coerceAtLeast(100.0)
        val heightPt = mmToPt(layout.heightMm).coerceAtLeast(100.0)

        UIGraphicsBeginPDFPageWithInfo(CGRectMake(0.0, 0.0, widthPt, heightPt), null)
        val cgContext = UIGraphicsGetCurrentContext()

        renderPageBackground(cgContext, layout, widthPt, heightPt)
        renderBorderRects(cgContext, layout)

        for (band in layout.bandTexts) {
            drawTextBox(band, heightPt)
        }

        for (el in layout.elements) {
            when (el) {
                is PositionedTextBox -> drawTextBox(el, heightPt)
                is PositionedHorizontalRule -> renderHorizontalRule(cgContext, el)
                is PositionedItemBox -> renderItemBox(cgContext, el, heightPt, workingDir)
            }
        }
    }

    private fun renderPageBackground(
        cgContext: CGContextRef?,
        layout: PositionedPageLayout,
        widthPt: Double,
        heightPt: Double,
    ) {
        val bgRgb = OmnixPageLayoutCalculator.parseRgbColor(layout.backgroundColor)
        if (bgRgb != null && bgRgb != Triple(255, 255, 255)) {
            val bgColor = toUiColor(layout.backgroundColor, UIColor.whiteColor)
            CGContextSetFillColorWithColor(cgContext, bgColor.CGColor)
            CGContextFillRect(cgContext, CGRectMake(0.0, 0.0, widthPt, heightPt))
        }
    }

    private fun renderBorderRects(
        cgContext: CGContextRef?,
        layout: PositionedPageLayout,
    ) {
        for (br in layout.borderRects) {
            val strokePt = mmToPt(br.thicknessMm).coerceAtLeast(0.5)
            val color = toUiColor(br.color, UIColor.blackColor)
            CGContextSetLineWidth(cgContext, strokePt)
            CGContextSetStrokeColorWithColor(cgContext, color.CGColor)

            val x = mmToPt(br.xMm)
            val y = mmToPt(br.yMm)
            val w = mmToPt(br.widthMm)
            val h = mmToPt(br.heightMm)
            CGContextStrokeRect(cgContext, CGRectMake(x, y, w, h))
        }
    }

    private fun renderHorizontalRule(
        cgContext: CGContextRef?,
        el: PositionedHorizontalRule,
    ) {
        val strokePt = mmToPt(el.thicknessMm).coerceAtLeast(0.5)
        val color = toUiColor(el.color, UIColor.blackColor)
        CGContextSetLineWidth(cgContext, strokePt)
        CGContextSetStrokeColorWithColor(cgContext, color.CGColor)
        CGContextBeginPath(cgContext)
        CGContextMoveToPoint(cgContext, mmToPt(el.x1Mm), mmToPt(el.yMm))
        CGContextAddLineToPoint(cgContext, mmToPt(el.x2Mm), mmToPt(el.yMm))
        CGContextStrokePath(cgContext)
    }

    private fun renderItemBox(
        cgContext: CGContextRef?,
        item: PositionedItemBox,
        heightPt: Double,
        workingDir: String?,
    ) {
        val outerX = mmToPt(item.outerXMm)
        val outerY = mmToPt(item.outerYMm)
        val outerW = mmToPt(item.outerWidthMm)
        val outerH = mmToPt(item.outerHeightMm)

        // Background color
        OmnixPageLayoutCalculator.parseRgbColor(item.style.backgroundColor)?.let {
            val bg = toUiColor(item.style.backgroundColor, UIColor.whiteColor)
            CGContextSetFillColorWithColor(cgContext, bg.CGColor)
            CGContextFillRect(cgContext, CGRectMake(outerX, outerY, outerW, outerH))
        }

        // Frame
        if (item.showFrame && item.style.borderThicknessMm > 0.0) {
            val strokePt = mmToPt(item.style.borderThicknessMm).coerceAtLeast(0.5)
            val borderColor = toUiColor(item.style.borderColor, UIColor.blackColor)
            CGContextSetLineWidth(cgContext, strokePt)
            CGContextSetStrokeColorWithColor(cgContext, borderColor.CGColor)
            drawItemShape(cgContext, item.shape, outerX, outerY, outerW, outerH)

            if (item.style.innerBorderHorizontalMm > 0.0 || item.style.innerBorderVerticalMm > 0.0) {
                val inX = mmToPt(item.style.innerBorderHorizontalMm.coerceAtLeast(0.8))
                val inY = mmToPt(item.style.innerBorderVerticalMm.coerceAtLeast(0.8))
                if (outerW > 2 * inX && outerH > 2 * inY) {
                    val innerStroke = mmToPt(item.style.innerBorderThicknessMm).coerceAtLeast(0.3)
                    CGContextSetLineWidth(cgContext, innerStroke)
                    drawItemShape(cgContext, item.shape, outerX + inX, outerY + inY, outerW - 2 * inX, outerH - 2 * inY)
                }
            }
        }

        // Heading above item
        renderItemHeading(item)

        // Embedded image
        val itemPath = item.path
        if (!itemPath.isNullOrBlank()) {
            drawImage(
                path = itemPath,
                x = mmToPt(item.innerXMm),
                y = mmToPt(item.innerYMm),
                w = mmToPt(item.innerWidthMm),
                h = mmToPt(item.innerHeightMm),
                stretch = item.style.imageStretch,
                workingDir = workingDir,
            )
        }

        // Inside lines
        renderInsideLines(item)

        // Footers below item
        renderItemFooters(item, outerX, outerW, heightPt)
    }

    private fun renderItemHeading(item: PositionedItemBox) {
        val h = item.heading ?: return
        if (h.text.isEmpty()) return
        val font = resolveUiFont(h.font)
        val textColor = toUiColor(h.color, UIColor.blackColor)
        val style = NSMutableParagraphStyle()
        style.setLineBreakMode(NSLineBreakByClipping)
        val alignment =
            when (h.align) {
                TextBlockAlign.LEFT, TextBlockAlign.INNER -> NSTextAlignmentLeft
                TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> NSTextAlignmentRight
                else -> NSTextAlignmentCenter
            }
        style.setAlignment(alignment)
        val attrs =
            mapOf<Any?, Any>(
                NSFontAttributeName to font,
                NSForegroundColorAttributeName to textColor,
                NSParagraphStyleAttributeName to style,
            )
        val lineBoxHeightPt = font.lineHeight.coerceAtLeast(font.pointSize * 1.35) + 6.0
        val str = NSString.create(string = h.text)
        str.drawInRect(CGRectMake(mmToPt(h.xMm), mmToPt(h.yMm), mmToPt(h.widthMm), lineBoxHeightPt), withAttributes = attrs)
    }

    private fun renderItemFooters(
        item: PositionedItemBox,
        outerX: Double,
        outerW: Double,
        heightPt: Double,
    ) {
        val hasFooter = item.footerLeftText.isNotEmpty() || item.footerCenterText.isNotEmpty() || item.footerRightText.isNotEmpty()
        if (!hasFooter) return
        val font = resolveUiFont(item.footerFont)
        val textColor = toUiColor(item.footerColor, UIColor.blackColor)
        val lineHMm = OmnixPageLayoutCalculator.fontLineHeightMm(item.footerFont)
        val lineBoxHeightPt = maxOf(mmToPt(lineHMm), font.lineHeight.coerceAtLeast(font.pointSize * 1.35)) + 6.0

        drawSingleFooter(
            text = item.footerLeftText,
            align = TextBlockAlign.LEFT,
            footerYMm = item.footerYMm,
            lineHMm = lineHMm,
            outerX = outerX,
            outerW = outerW,
            lineBoxHeightPt = lineBoxHeightPt,
            font = font,
            textColor = textColor,
            heightPt = heightPt,
        )
        drawSingleFooter(
            text = item.footerCenterText,
            align = item.footerAlign,
            footerYMm = item.footerYMm,
            lineHMm = lineHMm,
            outerX = outerX,
            outerW = outerW,
            lineBoxHeightPt = lineBoxHeightPt,
            font = font,
            textColor = textColor,
            heightPt = heightPt,
        )
        drawSingleFooter(
            text = item.footerRightText,
            align = TextBlockAlign.RIGHT,
            footerYMm = item.footerYMm,
            lineHMm = lineHMm,
            outerX = outerX,
            outerW = outerW,
            lineBoxHeightPt = lineBoxHeightPt,
            font = font,
            textColor = textColor,
            heightPt = heightPt,
        )
    }

    private fun drawSingleFooter(
        text: String,
        align: TextBlockAlign,
        footerYMm: Double,
        lineHMm: Double,
        outerX: Double,
        outerW: Double,
        lineBoxHeightPt: Double,
        font: UIFont,
        textColor: UIColor,
        heightPt: Double,
    ) {
        if (text.isEmpty()) return
        val style = NSMutableParagraphStyle()
        style.setLineBreakMode(NSLineBreakByClipping)
        val alignment =
            when (align) {
                TextBlockAlign.LEFT, TextBlockAlign.INNER -> NSTextAlignmentLeft
                TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> NSTextAlignmentRight
                else -> NSTextAlignmentCenter
            }
        style.setAlignment(alignment)
        val attrs =
            mapOf<Any?, Any>(
                NSFontAttributeName to font,
                NSForegroundColorAttributeName to textColor,
                NSParagraphStyleAttributeName to style,
            )
        text.split("\n").forEachIndexed { idx, line ->
            if (line.isNotEmpty()) {
                val rawY = mmToPt(footerYMm + idx * lineHMm)
                val maxY = (heightPt - font.lineHeight - 2.0).coerceAtLeast(0.0)
                val y = rawY.coerceAtMost(maxY)
                val safeBoxH = minOf(lineBoxHeightPt, (heightPt - y).coerceAtLeast(font.lineHeight))
                val str = NSString.create(string = line)
                str.drawInRect(CGRectMake(outerX, y, outerW, safeBoxH), withAttributes = attrs)
            }
        }
    }

    private fun renderInsideLines(item: PositionedItemBox) {
        if (item.insideLines.isEmpty()) return
        val font = resolveUiFont(item.insideFont)
        val textColor = toUiColor(item.insideColor, UIColor.blackColor)
        val style = NSMutableParagraphStyle()
        style.setLineBreakMode(NSLineBreakByClipping)
        val alignment =
            when (item.insideAlign) {
                TextBlockAlign.LEFT -> NSTextAlignmentLeft
                TextBlockAlign.RIGHT -> NSTextAlignmentRight
                else -> NSTextAlignmentCenter
            }
        style.setAlignment(alignment)

        val attrs =
            mapOf<Any?, Any>(
                NSFontAttributeName to font,
                NSForegroundColorAttributeName to textColor,
                NSParagraphStyleAttributeName to style,
            )

        val lineHMm = OmnixPageLayoutCalculator.fontLineHeightMm(item.insideFont)
        val totalHMm = item.insideLines.size * lineHMm
        val startYMm = item.innerYMm + (item.innerHeightMm - totalHMm) / 2.0
        val innerXPt = mmToPt(item.innerXMm)
        val innerWidthPt = mmToPt(item.innerWidthMm)

        val fontLineHeightPt = font.lineHeight.coerceAtLeast(font.pointSize * 1.35)
        val lineSpacingPt = mmToPt(lineHMm)
        val lineBoxHeightPt = maxOf(lineSpacingPt, fontLineHeightPt) + 6.0

        item.insideLines.forEachIndexed { idx, line ->
            if (line.isNotBlank()) {
                val y = mmToPt(startYMm + idx * lineHMm)
                val str = NSString.create(string = line)
                str.drawInRect(CGRectMake(innerXPt, y, innerWidthPt, lineBoxHeightPt), withAttributes = attrs)
            }
        }
    }

    private fun drawTextBox(
        box: PositionedTextBox,
        heightPt: Double,
    ) {
        val cgContext = UIGraphicsGetCurrentContext()
        val boxX = mmToPt(box.xMm)
        val boxY = mmToPt(box.yMm)
        val boxW = mmToPt(box.widthMm)
        val boxH = mmToPt(box.heightMm)

        if (!box.boxBackgroundColor.isNullOrBlank()) {
            val bg = toUiColor(box.boxBackgroundColor, UIColor.clearColor)
            CGContextSetFillColorWithColor(cgContext, bg.CGColor)
            CGContextFillRect(cgContext, CGRectMake(boxX, boxY, boxW, boxH))
        }

        if (box.boxBorderThicknessMm > 0.0) {
            val strokePt = mmToPt(box.boxBorderThicknessMm).coerceAtLeast(0.5)
            val borderColor = toUiColor(box.boxBorderColor, UIColor.blackColor)
            CGContextSetLineWidth(cgContext, strokePt)
            CGContextSetStrokeColorWithColor(cgContext, borderColor.CGColor)
            CGContextStrokeRect(cgContext, CGRectMake(boxX, boxY, boxW, boxH))
        }

        val font = resolveUiFont(box.font)
        val textColor = toUiColor(box.textColor, UIColor.blackColor)
        val style = NSMutableParagraphStyle()
        style.setLineBreakMode(NSLineBreakByClipping)
        val alignment =
            when (box.align) {
                TextBlockAlign.LEFT, TextBlockAlign.INNER -> NSTextAlignmentLeft
                TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> NSTextAlignmentRight
                TextBlockAlign.CENTER -> NSTextAlignmentCenter
                TextBlockAlign.JUSTIFY -> NSTextAlignmentJustified
            }
        style.setAlignment(alignment)

        val attrs =
            mapOf<Any?, Any>(
                NSFontAttributeName to font,
                NSForegroundColorAttributeName to textColor,
                NSParagraphStyleAttributeName to style,
            )

        val textLeftPt = mmToPt(box.textXMm)
        val textWidthPt = mmToPt(box.textWidthMm)

        val fontLineHeightPt = font.lineHeight.coerceAtLeast(font.pointSize * 1.35)
        val lineSpacingPt = mmToPt(box.lineHeightMm)
        val lineBoxHeightPt = maxOf(lineSpacingPt, fontLineHeightPt) + 6.0

        box.lines.forEachIndexed { idx, line ->
            if (line.isNotEmpty()) {
                val rawY = mmToPt(box.textYMm + idx * box.lineHeightMm)
                val maxY = (heightPt - fontLineHeightPt - 2.0).coerceAtLeast(0.0)
                val y = rawY.coerceAtMost(maxY)
                val safeBoxH = minOf(lineBoxHeightPt, (heightPt - y).coerceAtLeast(fontLineHeightPt))
                val str = NSString.create(string = line)
                str.drawInRect(CGRectMake(textLeftPt, y, textWidthPt, safeBoxH), withAttributes = attrs)
            }
        }
    }

    private fun drawItemShape(
        cgContext: CGContextRef?,
        shape: ItemBoxShape,
        x: Double,
        y: Double,
        w: Double,
        h: Double,
    ) {
        when (shape) {
            ItemBoxShape.OVAL -> {
                CGContextStrokeEllipseInRect(cgContext, CGRectMake(x, y, w, h))
            }
            ItemBoxShape.TRIANGLE -> {
                CGContextBeginPath(cgContext)
                CGContextMoveToPoint(cgContext, x, y + h)
                CGContextAddLineToPoint(cgContext, x + w, y + h)
                CGContextAddLineToPoint(cgContext, x + w / 2.0, y)
                CGContextClosePath(cgContext)
                CGContextStrokePath(cgContext)
            }
            else -> {
                CGContextStrokeRect(cgContext, CGRectMake(x, y, w, h))
            }
        }
    }

    private fun drawImage(
        path: String,
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        stretch: Boolean,
        workingDir: String?,
    ) {
        val fileManager = NSFileManager.defaultManager
        val fullPath =
            if (fileManager.fileExistsAtPath(path)) {
                path
            } else if (workingDir != null && fileManager.fileExistsAtPath("$workingDir/$path")) {
                "$workingDir/$path"
            } else {
                null
            } ?: return

        val image = UIImage.imageWithContentsOfFile(fullPath) ?: return
        val imgW = image.size.useContents { width }
        val imgH = image.size.useContents { height }
        if (imgW <= 0.0 || imgH <= 0.0) return

        if (stretch) {
            image.drawInRect(CGRectMake(x, y, w, h))
        } else {
            val scale = minOf(w / imgW, h / imgH)
            val dw = imgW * scale
            val dh = imgH * scale
            val dx = x + (w - dw) / 2.0
            val dy = y + (h - dh) / 2.0
            image.drawInRect(CGRectMake(dx, dy, dw, dh))
        }
    }

    private fun resolveUiFont(font: AstFontSpec): UIFont {
        val size = font.sizePt
        val isBold = font.style == FontStyleSpec.BOLD || font.style == FontStyleSpec.BOLD_ITALIC
        val isItalic = font.style == FontStyleSpec.ITALIC || font.style == FontStyleSpec.BOLD_ITALIC
        val name = font.family.lowercase()
        val baseFont =
            when {
                name.contains("times") || name.contains("serif") -> {
                    if (isBold && isItalic) {
                        UIFont.fontWithName("TimesNewRomanPS-BoldItalicMT", size)
                    } else if (isBold) {
                        UIFont.fontWithName("TimesNewRomanPS-BoldMT", size)
                    } else if (isItalic) {
                        UIFont.fontWithName("TimesNewRomanPS-ItalicMT", size)
                    } else {
                        UIFont.fontWithName("TimesNewRomanPSMT", size)
                    }
                }
                name.contains("courier") || name.contains("mono") -> {
                    if (isBold && isItalic) {
                        UIFont.fontWithName("Courier-BoldOblique", size)
                    } else if (isBold) {
                        UIFont.fontWithName("Courier-Bold", size)
                    } else if (isItalic) {
                        UIFont.fontWithName("Courier-Oblique", size)
                    } else {
                        UIFont.fontWithName("Courier", size)
                    }
                }
                else -> {
                    if (isBold && isItalic) {
                        UIFont.fontWithName("Helvetica-BoldOblique", size)
                    } else if (isBold) {
                        UIFont.boldSystemFontOfSize(size)
                    } else if (isItalic) {
                        UIFont.italicSystemFontOfSize(size)
                    } else {
                        UIFont.systemFontOfSize(size)
                    }
                }
            }
        return baseFont ?: UIFont.systemFontOfSize(size)
    }

    private fun toUiColor(
        hex: String?,
        fallback: UIColor = UIColor.blackColor,
    ): UIColor {
        val rgb = OmnixPageLayoutCalculator.parseRgbColor(hex) ?: return fallback
        return UIColor.colorWithRed(
            red = rgb.first / 255.0,
            green = rgb.second / 255.0,
            blue = rgb.third / 255.0,
            alpha = 1.0,
        )
    }

    companion object {
        private const val MM_TO_PT = 72.0 / 25.4

        internal fun mmToPt(mm: Double): Double = mm * MM_TO_PT
    }
}
