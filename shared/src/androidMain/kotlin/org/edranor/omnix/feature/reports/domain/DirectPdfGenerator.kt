package org.edranor.omnix.feature.reports.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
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
import org.edranor.omnix.feature.reports.domain.dsl.PositionedTextBox
import org.edranor.omnix.feature.reports.domain.dsl.TextBlockAlign
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Android implementation of [DirectPdfGenerator] using [PdfDocument].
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
            val pdfDoc = PdfDocument()
            try {
                val outFile = File(outputPdfPath)
                outFile.parentFile?.mkdirs()

                val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
                for (layout in layouts) {
                    val pageWidthPt = mmToPt(layout.widthMm).roundToInt().coerceAtLeast(100)
                    val pageHeightPt = mmToPt(layout.heightMm).roundToInt().coerceAtLeast(100)
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, layout.pageIndex).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas = page.canvas
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

                    for (br in layout.borderRects) {
                        paint.style = Paint.Style.STROKE
                        paint.color = Color.BLACK
                        paint.strokeWidth = mmToPt(br.thicknessMm).coerceAtLeast(0.5f)
                        canvas.drawRect(
                            mmToPt(br.xMm),
                            mmToPt(br.yMm),
                            mmToPt(br.xMm + br.widthMm),
                            mmToPt(br.yMm + br.heightMm),
                            paint,
                        )
                    }

                    for (band in layout.bandTexts) {
                        drawTextBox(canvas, paint, band)
                    }

                    for (el in layout.elements) {
                        when (el) {
                            is PositionedTextBox -> drawTextBox(canvas, paint, el)
                            is PositionedHorizontalRule -> {
                                paint.style = Paint.Style.STROKE
                                paint.color = Color.BLACK
                                paint.strokeWidth = mmToPt(el.thicknessMm).coerceAtLeast(0.5f)
                                val y = mmToPt(el.yMm)
                                canvas.drawLine(mmToPt(el.x1Mm), y, mmToPt(el.x2Mm), y, paint)
                            }
                            is PositionedItemBox -> {
                                if (el.showFrame && el.style.borderThicknessMm > 0.0) {
                                    paint.style = Paint.Style.STROKE
                                    paint.color = Color.BLACK
                                    paint.strokeWidth = mmToPt(el.style.borderThicknessMm).coerceAtLeast(0.5f)
                                    val l = mmToPt(el.outerXMm)
                                    val t = mmToPt(el.outerYMm)
                                    val r = mmToPt(el.outerXMm + el.outerWidthMm)
                                    val b = mmToPt(el.outerYMm + el.outerHeightMm)
                                    when (el.shape) {
                                        ItemBoxShape.OVAL -> canvas.drawOval(l, t, r, b, paint)
                                        ItemBoxShape.TRIANGLE -> {
                                            val path =
                                                Path().apply {
                                                    moveTo(l, b)
                                                    lineTo(r, b)
                                                    lineTo((l + r) / 2f, t)
                                                    close()
                                                }
                                            canvas.drawPath(path, paint)
                                        }
                                        else -> canvas.drawRect(l, t, r, b, paint)
                                    }
                                }
                            }
                        }
                    }

                    pdfDoc.finishPage(page)
                }

                FileOutputStream(outFile).use { fos ->
                    pdfDoc.writeTo(fos)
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
                    errorMessage = e.message ?: "Failed to generate PDF on Android",
                    warnings = ast.warnings,
                )
            } finally {
                pdfDoc.close()
            }
        }

    private fun drawTextBox(
        canvas: android.graphics.Canvas,
        paint: Paint,
        box: PositionedTextBox,
    ) {
        if (box.boxBorderThicknessMm > 0.0) {
            paint.style = Paint.Style.STROKE
            paint.color = Color.BLACK
            paint.strokeWidth = mmToPt(box.boxBorderThicknessMm).coerceAtLeast(0.5f)
            canvas.drawRect(
                mmToPt(box.xMm),
                mmToPt(box.yMm),
                mmToPt(box.xMm + box.widthMm),
                mmToPt(box.yMm + box.heightMm),
                paint,
            )
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.textSize = box.font.sizePt.toFloat()
        paint.typeface = resolveTypeface(box.font)
        val ascentMm = box.font.sizePt * OmnixPageLayoutCalculator.PT_TO_MM * 0.82
        val textLeftPt = mmToPt(box.textXMm)
        val textWidthPt = mmToPt(box.textWidthMm)
        box.lines.forEachIndexed { idx, line ->
            if (line.isNotEmpty()) {
                val y = mmToPt(box.textYMm + idx * box.lineHeightMm + ascentMm)
                val isLastLineOfParagraph = idx == box.lines.lastIndex || box.lines[idx + 1].isBlank()
                if (box.align == TextBlockAlign.JUSTIFY && !isLastLineOfParagraph) {
                    val words = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                    if (words.size > 1) {
                        val wordWidths = FloatArray(words.size) { wIdx -> paint.measureText(words[wIdx]) }
                        val totalWordsW = wordWidths.sum()
                        val gapPt = ((textWidthPt - totalWordsW) / (words.size - 1)).coerceAtLeast(0f)
                        var curX = textLeftPt
                        for (wIdx in words.indices) {
                            canvas.drawText(words[wIdx], curX, y, paint)
                            curX += wordWidths[wIdx] + gapPt
                        }
                    } else {
                        canvas.drawText(line, textLeftPt, y, paint)
                    }
                } else {
                    val w = paint.measureText(line)
                    val x =
                        when (box.align) {
                            TextBlockAlign.LEFT, TextBlockAlign.JUSTIFY, TextBlockAlign.INNER -> textLeftPt
                            TextBlockAlign.RIGHT, TextBlockAlign.OUTER -> textLeftPt + textWidthPt - w
                            TextBlockAlign.CENTER -> textLeftPt + (textWidthPt - w) / 2f
                        }
                    canvas.drawText(line, x, y, paint)
                }
            }
        }
    }

    private fun resolveTypeface(font: AstFontSpec): Typeface {
        val base =
            when {
                font.family.startsWith("Times", ignoreCase = true) -> Typeface.SERIF
                font.family.startsWith("Courier", ignoreCase = true) -> Typeface.MONOSPACE
                else -> Typeface.SANS_SERIF
            }
        val style =
            when (font.style) {
                FontStyleSpec.BOLD -> Typeface.BOLD
                FontStyleSpec.ITALIC -> Typeface.ITALIC
                FontStyleSpec.BOLD_ITALIC -> Typeface.BOLD_ITALIC
                FontStyleSpec.NORMAL -> Typeface.NORMAL
            }
        return Typeface.create(base, style)
    }

    companion object {
        private const val MM_TO_PT = 72f / 25.4f

        private fun mmToPt(mm: Double): Float = (mm * MM_TO_PT).toFloat()
    }
}
