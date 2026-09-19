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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

/**
 * Resolved layout metrics and decorative properties for rendering a printable page preview.
 */
data class ResolvedPageLayout(
    val pageWidthMm: Double,
    val pageHeightMm: Double,
    val leftMarginMm: Double,
    val rightMarginMm: Double,
    val topMarginMm: Double,
    val bottomMarginMm: Double,
    val hSpacingMm: Double,
    val vSpacingMm: Double,
    val albumHeader: AlbumHeaderInfo? = null,
    val footerFontFamily: String = "HN",
    val footerFontSizePt: Double = 8.0,
    val hasBorder: Boolean = false,
)

/**
 * Header information parsed from ALBUM_PAGES_HEADER and ALBUM_PAGES_HEADER_PAD.
 */
data class AlbumHeaderInfo(
    val text: String,
    val fontFamily: String = "HN",
    val fontSizePt: Double = 14.0,
    val alignment: String = "C",
    val padMm: Double = 0.0,
)

/**
 * Parses page width and height from template content if specified via ALBUM_PAGES_SIZE (w h).
 */
internal fun parseTemplatePageSize(template: String?): Pair<Double, Double>? {
    if (template.isNullOrBlank()) return null
    val pageStartIdx = template.indexOf("PAGE_START")
    if (pageStartIdx != -1) {
        val afterPageStart = template.substring(pageStartIdx)
        val regex = Regex("""ALBUM_PAGES_SIZE\s*\(\s*([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
        val match = regex.find(afterPageStart)
        if (match != null) {
            val w = match.groupValues[1].toDoubleOrNull()
            val h = match.groupValues[2].toDoubleOrNull()
            if (w != null && h != null) return Pair(w, h)
        }
    }
    val globalRegex = Regex("""ALBUM_PAGES_SIZE\s*\(\s*([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val match = globalRegex.find(template) ?: return null
    val w = match.groupValues[1].toDoubleOrNull() ?: return null
    val h = match.groupValues[2].toDoubleOrNull() ?: return null
    return Pair(w, h)
}

/**
 * Parses page margins from template content if specified via ALBUM_PAGES_MARGINS (left right top bottom).
 */
internal fun parseTemplateMargins(template: String?): List<Double>? {
    if (template.isNullOrBlank()) return null
    val regex = Regex("""ALBUM_PAGES_MARGINS\s*\(\s*([\d.]+)\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val match = regex.find(template) ?: return null
    val left = match.groupValues[1].toDoubleOrNull() ?: return null
    val right = match.groupValues[2].toDoubleOrNull() ?: return null
    val top = match.groupValues[3].toDoubleOrNull() ?: return null
    val bottom = match.groupValues[4].toDoubleOrNull() ?: return null
    return listOf(left, right, top, bottom)
}

/**
 * Parses spacing parameters from template content if specified via ALBUM_PAGES_SPACING (h_space v_space).
 */
internal fun parseTemplateSpacing(template: String?): Pair<Double, Double>? {
    if (template.isNullOrBlank()) return null
    val regex = Regex("""ALBUM_PAGES_SPACING\s*\(\s*([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val matches = regex.findAll(template).toList()
    val match = matches.lastOrNull() ?: return null
    val h = match.groupValues[1].toDoubleOrNull() ?: return null
    val v = match.groupValues[2].toDoubleOrNull() ?: return null
    return Pair(h, v)
}

/**
 * Parses album header text and padding from ALBUM_PAGES_HEADER and ALBUM_PAGES_HEADER_PAD.
 */
internal fun parseAlbumHeader(template: String?): AlbumHeaderInfo? {
    if (template.isNullOrBlank()) return null
    val regex =
        Regex(
            """ALBUM_PAGES_HEADER\s*\(\s*(?:([A-Za-z0-9]+)\s+)?(?:([\d.]+)\s+)?(?:([CLRJclrj])\s+)?\"([^\"]*)\"\s*\)""",
            RegexOption.IGNORE_CASE,
        )
    val match = regex.find(template) ?: return null
    val font = match.groupValues[1].takeIf { it.isNotBlank() } ?: "HN"
    val size = match.groupValues[2].toDoubleOrNull() ?: 14.0
    val align = match.groupValues[3].takeIf { it.isNotBlank() } ?: "C"
    val text = match.groupValues[4]

    val padRegex = Regex("""ALBUM_PAGES_HEADER_PAD\s*\(\s*([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val pad = padRegex.find(template)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

    return AlbumHeaderInfo(
        text = text,
        fontFamily = font,
        fontSizePt = size,
        alignment = align,
        padMm = pad,
    )
}

/**
 * Parses whether a decorative border is enabled via ALBUM_PAGES_BORDER.
 */
internal fun parseHasBorder(template: String?): Boolean {
    if (template.isNullOrBlank()) return false
    val regex = Regex("""ALBUM_PAGES_BORDER\s*\(""", RegexOption.IGNORE_CASE)
    return regex.containsMatchIn(template)
}

/**
 * Parses footer font family and font size in points from template content if specified.
 */
internal fun parseTemplateFooterFont(template: String?): Pair<String, Double>? {
    if (template.isNullOrBlank()) return null
    val pageTextRegex =
        Regex(
            """PAGE_TEXT(?:_CENTRE|_RIGHT)?\s*\(\s*([A-Za-z0-9]+)\s+([\d.]+)\s*\"\{\{\s*(?:page\.)?footer""",
            RegexOption.IGNORE_CASE,
        )
    val ptMatch = pageTextRegex.find(template)
    if (ptMatch != null) {
        val f = ptMatch.groupValues[1]
        val s = ptMatch.groupValues[2].toDoubleOrNull()
        if (s != null) return Pair(f, s)
    }
    val albumFooterRegex =
        Regex(
            """ALBUM_PAGES_FOOTER\s*\(\s*([A-Za-z0-9]+)\s+([\d.]+)""",
            RegexOption.IGNORE_CASE,
        )
    val afMatch = albumFooterRegex.find(template)
    if (afMatch != null) {
        val f = afMatch.groupValues[1]
        val s = afMatch.groupValues[2].toDoubleOrNull()
        if (s != null) return Pair(f, s)
    }
    return null
}

/**
 * Resolves font family for preview matching AlbumEasy conventions.
 */
internal fun resolvePreviewFontFamily(familyCode: String?): FontFamily {
    val code = familyCode?.trim()?.uppercase() ?: "HN"
    return when {
        code.startsWith("T") || code.contains("TIMES") || code.contains("SERIF") -> FontFamily.Serif
        code.startsWith("C") || code.contains("COURIER") || code.contains("MONO") -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
}

/**
 * Resolves font weight for preview matching AlbumEasy conventions (e.g. HB -> Bold, TB -> Bold).
 */
internal fun resolvePreviewFontWeight(familyCode: String?): FontWeight {
    val code = familyCode?.trim()?.uppercase() ?: ""
    return when {
        code.contains("B") || code.contains("BOLD") -> FontWeight.Bold
        else -> FontWeight.Normal
    }
}

/**
 * Resolves font style for preview matching AlbumEasy conventions (e.g. HI -> Italic, TI -> Italic).
 */
internal fun resolvePreviewFontStyle(familyCode: String?): FontStyle {
    val code = familyCode?.trim()?.uppercase() ?: ""
    return when {
        code.contains("I") || code.contains("ITALIC") || code.contains("OBLIQUE") -> FontStyle.Italic
        else -> FontStyle.Normal
    }
}

/**
 * Resolves the effective page dimensions, margins, and headers combining page overrides, template markup, and pageSet.
 */
internal fun resolvePageLayout(
    pageSet: PageSetModel?,
    page: PageModel?,
    templateContent: String?,
): ResolvedPageLayout {
    val templateDims = parseTemplatePageSize(templateContent)
    val templateMargins = parseTemplateMargins(templateContent)
    val templateSpacing = parseTemplateSpacing(templateContent)
    val albumHeader = parseAlbumHeader(templateContent)
    val hasBorder = parseHasBorder(templateContent)
    val footerFont = parseTemplateFooterFont(templateContent)

    // Page Dimensions Precedence:
    // 1. Page-level override
    // 2. Template-defined page size
    // 3. Page set global setting
    // 4. Fallback (US Letter 215.9 x 279.4)
    val width = page?.pageWidth ?: templateDims?.first ?: pageSet?.pageWidth ?: 215.9
    val height = page?.pageHeight ?: templateDims?.second ?: pageSet?.pageHeight ?: 279.4

    // Margins Precedence:
    // 1. Template-defined margins (ALBUM_PAGES_MARGINS left right top bottom)
    // 2. Page set margins
    // 3. Default 10.0mm
    val left = templateMargins?.getOrNull(0) ?: pageSet?.leftMargin ?: 10.0
    val right = templateMargins?.getOrNull(1) ?: pageSet?.rightMargin ?: 10.0
    val top = templateMargins?.getOrNull(2) ?: pageSet?.topMargin ?: 10.0
    val bottom = templateMargins?.getOrNull(3) ?: pageSet?.bottomMargin ?: 10.0

    val hSpace = templateSpacing?.first ?: pageSet?.horizontalSpacing ?: 5.0
    val vSpace = page?.rowSpacing ?: templateSpacing?.second ?: pageSet?.verticalSpacing ?: 5.0

    return ResolvedPageLayout(
        pageWidthMm = width,
        pageHeightMm = height,
        leftMarginMm = left,
        rightMarginMm = right,
        topMarginMm = top,
        bottomMarginMm = bottom,
        hSpacingMm = hSpace,
        vSpacingMm = vSpace,
        albumHeader = albumHeader,
        footerFontFamily = footerFont?.first ?: "HN",
        footerFontSizePt = footerFont?.second ?: 8.0,
        hasBorder = hasBorder,
    )
}

/**
 * Composable that displays an interactive or visual layout preview of a printable page.
 */
@Composable
fun PageVisualPreview(
    pageSet: PageSetModel?,
    page: PageModel? = null,
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    templateContent: String? = null,
    modifier: Modifier = Modifier,
) {
    if (pageSet == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Loading Preview...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val layout = resolvePageLayout(pageSet, page, templateContent)
    val pageWidthMm = layout.pageWidthMm
    val pageHeightMm = layout.pageHeightMm
    val leftMargin = layout.leftMarginMm
    val topMargin = layout.topMarginMm
    val rightMargin = layout.rightMarginMm
    val bottomMargin = layout.bottomMarginMm
    val mountBorder = pageSet.mountBorderSize ?: 2.0
    val hSpacing = layout.hSpacingMm
    val vSpacing = layout.vSpacingMm
    val usableWidth = (pageWidthMm - leftMargin - rightMargin).coerceAtLeast(10.0)
    val usableHeight = (pageHeightMm - topMargin - bottomMargin).coerceAtLeast(10.0)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Calculate fit scale
        val availableWidth = maxWidth.value
        val availableHeight = maxHeight.value

        val scaleX = availableWidth / pageWidthMm
        val scaleY = availableHeight / pageHeightMm
        val scale = minOf(scaleX, scaleY) * 0.95f

        val scaledWidthDp = (pageWidthMm * scale).dp
        val scaledHeightDp = (pageHeightMm * scale).dp

        Box(
            modifier =
                Modifier
                    .size(scaledWidthDp, scaledHeightDp)
                    .background(Color.White)
                    .border(1.dp, Color.LightGray),
        ) {
            // Render ALBUM_PAGES_HEADER in top margin above border
            if (layout.albumHeader != null && layout.albumHeader.text.isNotBlank()) {
                val ah = layout.albumHeader
                val albumHeaderFontMm = ah.fontSizePt * 0.3528
                val albumHeaderHeightMm = albumHeaderFontMm * 1.35
                val headerY = (topMargin - ah.padMm - albumHeaderHeightMm).coerceAtLeast(1.0)
                Box(
                    modifier =
                        Modifier
                            .offset(x = (leftMargin * scale).dp, y = (headerY * scale).dp)
                            .width((usableWidth * scale).dp)
                            .heightIn(min = (albumHeaderHeightMm * scale).dp),
                ) {
                    val textAlign =
                        when (ah.alignment.uppercase()) {
                            "L" -> TextAlign.Start
                            "R" -> TextAlign.End
                            else -> TextAlign.Center
                        }
                    Text(
                        text = ah.text,
                        fontSize = (albumHeaderFontMm * scale).sp,
                        fontFamily = resolvePreviewFontFamily(ah.fontFamily),
                        fontWeight = resolvePreviewFontWeight(ah.fontFamily).let { if (it == FontWeight.Normal) FontWeight.Bold else it },
                        fontStyle = resolvePreviewFontStyle(ah.fontFamily),
                        textAlign = textAlign,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Draw margin guides or decorative border
            if (layout.hasBorder) {
                Box(
                    modifier =
                        Modifier
                            .offset(x = (leftMargin * scale).dp, y = (topMargin * scale).dp)
                            .size(
                                width = (usableWidth * scale).dp,
                                height = (usableHeight * scale).dp,
                            )
                            .border(1.dp, Color.DarkGray, RectangleShape)
                            .padding(1.5.dp)
                            .border(0.5.dp, Color.DarkGray, RectangleShape),
                )
            } else {
                Box(
                    modifier =
                        Modifier
                            .offset(x = (leftMargin * scale).dp, y = (topMargin * scale).dp)
                            .size(
                                width = (usableWidth * scale).dp,
                                height = (usableHeight * scale).dp,
                            )
                            .border(0.5.dp, Color.LightGray.copy(alpha = 0.5f), RectangleShape),
                )
            }

            // Content container within margins
            Box(
                modifier =
                    Modifier
                        .offset(x = (leftMargin * scale).dp, y = (topMargin * scale).dp)
                        .size(
                            width = (usableWidth * scale).dp,
                            height = (usableHeight * scale).dp,
                        ),
            ) {
                var currentY = if (layout.hasBorder) 2.0 else 0.0

                // Optional page header and sub-header (only when explicitly set on the page)
                val header = page?.header
                val subHeader = page?.subHeader
                val footer = page?.footer ?: pageSet.defaultFooter
                val pageFontCode = page?.fontFamily ?: "TB"

                if (!header.isNullOrBlank()) {
                    val headerFontPt = 14.0
                    val headerFontMm = headerFontPt * 0.3528
                    val headerHeightMm = headerFontMm * 1.4
                    val isSingleLine = !header.contains("\n")
                    Box(
                        modifier =
                            Modifier
                                .offset(x = 0.dp, y = (currentY * scale).dp)
                                .width((usableWidth * scale).dp)
                                .heightIn(min = (headerHeightMm * scale).dp),
                    ) {
                        Text(
                            text = header,
                            fontSize = (headerFontMm * scale).sp,
                            fontFamily = resolvePreviewFontFamily(pageFontCode),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            softWrap = !isSingleLine,
                            maxLines = if (isSingleLine) 1 else Int.MAX_VALUE,
                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                        )
                    }
                    currentY += headerHeightMm + (vSpacing * 0.5)
                }

                if (!subHeader.isNullOrBlank()) {
                    val subHeaderFontPt = 12.0
                    val subHeaderFontMm = subHeaderFontPt * 0.3528
                    val subHeaderHeightMm = subHeaderFontMm * 1.4
                    val isSingleLine = !subHeader.contains("\n")
                    Box(
                        modifier =
                            Modifier
                                .offset(x = 0.dp, y = (currentY * scale).dp)
                                .width((usableWidth * scale).dp)
                                .heightIn(min = (subHeaderHeightMm * scale).dp),
                    ) {
                        Text(
                            text = subHeader,
                            fontSize = (subHeaderFontMm * scale).sp,
                            fontFamily = resolvePreviewFontFamily(pageFontCode),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            softWrap = !isSingleLine,
                            maxLines = if (isSingleLine) 1 else Int.MAX_VALUE,
                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                        )
                    }
                    currentY += subHeaderHeightMm + vSpacing
                }

                // Group elements into rows separated by LINE_BREAK or TEXT
                val rows = mutableListOf<Pair<String, List<PageElementModel>>>()
                var currentRow = mutableListOf<PageElementModel>()
                var currentAlignment = "FS"

                for (element in elements) {
                    when (element.elementType) {
                        PageElementType.LINE_BREAK -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(Pair(currentAlignment, currentRow))
                                currentRow = mutableListOf()
                            }
                            currentAlignment = element.textAlignment?.code ?: "FS"
                        }
                        PageElementType.TEXT -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(Pair(currentAlignment, currentRow))
                                currentRow = mutableListOf()
                            }
                            rows.add(Pair("TEXT", listOf(element)))
                        }
                        PageElementType.VSPACER -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(Pair(currentAlignment, currentRow))
                                currentRow = mutableListOf()
                            }
                            rows.add(Pair("VSPACER", listOf(element)))
                        }
                        PageElementType.ITEM, PageElementType.SPACER -> {
                            currentRow.add(element)
                        }
                    }
                }
                if (currentRow.isNotEmpty()) {
                    rows.add(Pair(currentAlignment, currentRow))
                }

                for ((alignment, row) in rows) {
                    if (row.isEmpty()) {
                        currentY += 10.0 + vSpacing
                        continue
                    }

                    val firstType = row.first().elementType
                    if (firstType == PageElementType.VSPACER) {
                        val vSpace = row.first().height ?: row.first().width ?: 10.0
                        currentY = (currentY + vSpace).coerceAtLeast(0.0)
                        continue
                    }
                    if (firstType == PageElementType.TEXT) {
                        val element = row.first()
                        val textStr = element.textContent ?: ""
                        val fontCode = element.fontFamily ?: page?.fontFamily ?: "HN"

                        val fontSizePt = element.fontSize ?: page?.fontSize ?: 10.0
                        // Calibrate font metrics (0.94) to match tight Type 1 Helvetica advances in PDF
                        val fontSizeMm = fontSizePt * 0.3528 * 0.94
                        val fontSizeSp = (fontSizeMm * scale).sp
                        val lineSpacingFactor = 1.35
                        val lineHeightSp = (fontSizeMm * scale * lineSpacingFactor).sp

                        // Account for wrapped lines across usable width
                        val approxCharWidthMm = maxOf(fontSizeMm * 0.50, 1.0)
                        val maxCharsPerLine = maxOf(15, (usableWidth / approxCharWidthMm).toInt())
                        val explicitLines = textStr.split('\n')
                        val totalEstimatedLines =
                            explicitLines.sumOf { line ->
                                maxOf(1, kotlin.math.ceil(line.length.toDouble() / maxCharsPerLine).toInt())
                            }
                        val calculatedHeightMm =
                            maxOf(
                                element.height ?: 0.0,
                                totalEstimatedLines * (fontSizeMm * lineSpacingFactor) + 2.0,
                            )
                        val textHeightMm = maxOf(calculatedHeightMm, 6.0)

                        val (boxAlignment, textAlignment) =
                            when (element.textAlignment) {
                                PageElementAlignment.LEFT -> Alignment.TopStart to TextAlign.Start
                                PageElementAlignment.RIGHT -> Alignment.TopEnd to TextAlign.End
                                else -> Alignment.TopCenter to TextAlign.Center
                            }

                        Box(
                            modifier =
                                Modifier
                                    .offset(x = 0.dp, y = (currentY * scale).dp)
                                    .width((usableWidth * scale).dp)
                                    .heightIn(min = (textHeightMm * scale).dp),
                        ) {
                            Text(
                                text = textStr,
                                fontSize = fontSizeSp,
                                lineHeight = lineHeightSp,
                                fontFamily = resolvePreviewFontFamily(fontCode),
                                fontWeight = resolvePreviewFontWeight(fontCode),
                                fontStyle = resolvePreviewFontStyle(fontCode),
                                textAlign = textAlignment,
                                modifier = Modifier.fillMaxWidth().align(boxAlignment),
                            )
                        }
                        currentY += textHeightMm + vSpacing
                    } else {
                        // It's a row of ITEMS and SPACERS
                        var rowMaxHeight = 0.0
                        val itemDimensions =
                            row.map { element ->
                                var w = 0.0
                                var h = 0.0
                                when (element.elementType) {
                                    PageElementType.ITEM -> {
                                        val item = itemDetails[element.referenceItemId]
                                        var baseW = element.width ?: 40.0
                                        var baseH = element.height ?: 40.0
                                        if (item != null) {
                                            val sizeStr =
                                                item.details["Size"]
                                                    ?: item.details["Format"]
                                            if (sizeStr != null) {
                                                val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
                                                val match = regex.find(sizeStr)
                                                if (match != null) {
                                                    if (element.width == null) baseW = match.groupValues[1].toDoubleOrNull() ?: 40.0
                                                    if (element.height == null) baseH = match.groupValues[2].toDoubleOrNull() ?: 40.0
                                                }
                                            }
                                        }
                                        w = baseW + (mountBorder * 2)
                                        h = baseH + (mountBorder * 2)
                                    }
                                    PageElementType.SPACER -> {
                                        w = element.width ?: 10.0
                                        if (w < 0) w = 0.0 // Auto spacer acts as a 0-width item
                                    }
                                    PageElementType.TEXT, PageElementType.VSPACER, PageElementType.LINE_BREAK -> {
                                        // Handled in separate rows
                                    }
                                }
                                if (h > rowMaxHeight) rowMaxHeight = h
                                Pair(w, h)
                            }

                        val usableWidth = pageWidthMm - leftMargin - rightMargin
                        val totalItemsWidth = itemDimensions.sumOf { it.first }
                        val gapsCount = if (row.size > 1) row.size - 1 else 1
                        val totalGapSpace = (usableWidth - totalItemsWidth).coerceAtLeast(0.0)

                        var gap = 0.0
                        var currentX = 0.0

                        when (alignment) {
                            "ES" -> {
                                gap = if (row.size > 1) totalGapSpace / gapsCount else 0.0
                                if (row.size == 1) currentX = (usableWidth - totalItemsWidth) / 2.0
                            }
                            "LS" -> {
                                gap = hSpacing
                                currentX = 0.0
                            }
                            else -> {
                                gap = hSpacing
                                val actualItemsWidth = totalItemsWidth + (if (row.size > 1) (row.size - 1) * gap else 0.0)
                                currentX = (usableWidth - actualItemsWidth) / 2.0
                                if (currentX < 0) currentX = 0.0
                            }
                        }

                        row.forEachIndexed { index, element ->
                            val (w, h) = itemDimensions[index]

                            if (element.elementType == PageElementType.ITEM) {
                                val refId = element.referenceItemId
                                val item = itemDetails[refId]
                                val textStr = element.sequence.toString()
                                val color = Color.LightGray

                                Box(
                                    modifier =
                                        Modifier
                                            .offset(x = (currentX * scale).dp, y = (currentY * scale).dp)
                                            .size((w * scale).dp, (h * scale).dp)
                                            .background(color)
                                            .border(0.5.dp, Color.DarkGray),
                                ) {
                                    if (item != null && onLoadImageBlob != null) {
                                        org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                            item = item,
                                            modifier = Modifier.fillMaxSize().padding((mountBorder * scale).dp),
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                        )
                                    }
                                    if (item == null || item.primaryImage.isNullOrBlank() || onLoadImageBlob == null) {
                                        Text(
                                            text = textStr,
                                            fontSize = (4.0 * scale).sp,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                            currentX += w + gap
                        }
                        currentY += rowMaxHeight + vSpacing
                    }
                }

                if (!footer.isNullOrBlank()) {
                    val hasBottomVSpacer =
                        elements
                            .filter { it.elementType != PageElementType.LINE_BREAK }
                            .lastOrNull()
                            ?.let { it.elementType == PageElementType.VSPACER } == true

                    val footerFontPt = layout.footerFontSizePt
                    val footerFontMm = footerFontPt * 0.3528 * 0.94
                    val footerLineHeightMm = footerFontMm * 1.35
                    val approxCharWidthMm = maxOf(footerFontMm * 0.50, 1.0)
                    val maxCharsPerLine = maxOf(15, (usableWidth / approxCharWidthMm).toInt())
                    val explicitLines = footer.split("\n")
                    val totalEstimatedLines =
                        explicitLines.sumOf { line ->
                            maxOf(1, kotlin.math.ceil(line.length.toDouble() / maxCharsPerLine).toInt())
                        }
                    val footerHeightMm = maxOf(totalEstimatedLines * footerLineHeightMm + 2.0, 5.0)

                    val footerY =
                        if (hasBottomVSpacer) {
                            currentY.coerceAtMost((usableHeight - footerHeightMm - 1.0).coerceAtLeast(0.0))
                        } else {
                            (usableHeight - footerHeightMm - (vSpacing * 0.5)).coerceAtLeast(currentY)
                        }

                    Box(
                        modifier =
                            Modifier
                                .offset(x = 0.dp, y = (footerY * scale).dp)
                                .width((usableWidth * scale).dp)
                                .heightIn(min = (footerHeightMm * scale).dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = footer,
                            fontSize = (footerFontMm * scale).sp,
                            lineHeight = (footerLineHeightMm * scale).sp,
                            fontFamily = resolvePreviewFontFamily(layout.footerFontFamily),
                            fontWeight = resolvePreviewFontWeight(layout.footerFontFamily),
                            fontStyle = resolvePreviewFontStyle(layout.footerFontFamily),
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = Int.MAX_VALUE,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
