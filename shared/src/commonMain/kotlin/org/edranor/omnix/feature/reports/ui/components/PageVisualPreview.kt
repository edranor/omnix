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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.wrapBoxText
import org.edranor.omnix.feature.reports.presentation.ItemOwnershipInfo
import kotlin.math.roundToInt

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
 * Internal representation of a row of elements with alignment and font attributes for preview.
 */
private data class VisualPreviewRow(
    val alignment: String,
    val elements: List<PageElementModel>,
    val fontFamily: String,
    val fontSizePt: Double,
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
            """ALBUM_PAGES_HEADER\s*\(\s*(?:([A-Za-z0-9]+)\s+)?(?:([\d.]+)\s+)?(?:([CLRJclrj])\s+)?\"((?:\\.|[^\"])*)\"\s*\)""",
            RegexOption.IGNORE_CASE,
        )
    val match = regex.find(template) ?: return null
    val font = match.groupValues[1].takeIf { it.isNotBlank() } ?: "HN"
    val size = match.groupValues[2].toDoubleOrNull() ?: 14.0
    val align = match.groupValues[3].takeIf { it.isNotBlank() } ?: "C"
    val text = match.groupValues[4].replace("\\\"", "\"").replace("\\n", "\n")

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
 *
 * @param familyCode Font family code or alias.
 * @param customFonts Optional list of custom font definitions.
 */
internal fun resolvePreviewFontFamily(
    familyCode: String?,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
): FontFamily {
    val code = familyCode?.trim()?.uppercase() ?: "HN"
    val customFont = customFonts.find { it.alias.equals(code, ignoreCase = true) }
    val matchTarget = (customFont?.name?.uppercase() ?: code)
    return when {
        matchTarget.startsWith("T") || matchTarget.contains("TIMES") || matchTarget.contains("SERIF") ||
            matchTarget.contains("ROMAN") || matchTarget.contains("GARAMOND") || matchTarget.contains("GEORGIA") -> FontFamily.Serif
        matchTarget.startsWith("C") || matchTarget.contains("COURIER") || matchTarget.contains("MONO") ||
            matchTarget.contains("CONSOLAS") -> FontFamily.Monospace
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
 * Resolves letter spacing (kerning / tracking) for preview text to closely match
 * AlbumEasy / PDF Type 1 font metrics (especially Helvetica vs Noto Sans on desktop).
 *
 * @param fontFamily Resolved Compose FontFamily.
 * @param isParagraph True if the element is a multi-line paragraph.
 */
internal fun resolvePreviewLetterSpacing(
    fontFamily: FontFamily,
    isParagraph: Boolean = false,
): TextUnit {
    return when (fontFamily) {
        FontFamily.Serif, FontFamily.Monospace -> 0.sp
        else -> if (isParagraph) (-0.02).em else (-0.015).em
    }
}

/**
 * Resolves letter spacing for preview text by font code.
 */
internal fun resolvePreviewLetterSpacing(
    familyCode: String?,
    isParagraph: Boolean = false,
): TextUnit = resolvePreviewLetterSpacing(resolvePreviewFontFamily(familyCode), isParagraph)

/**
 * Resolves letter spacing for preview text by font code and optional custom fonts.
 */
internal fun resolvePreviewLetterSpacing(
    familyCode: String?,
    customFonts: List<AlbumEasyCustomFont>,
    isParagraph: Boolean = false,
): TextUnit = resolvePreviewLetterSpacing(resolvePreviewFontFamily(familyCode, customFonts), isParagraph)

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

    val hSpace = page?.colSpacing ?: templateSpacing?.first ?: pageSet?.horizontalSpacing ?: 5.0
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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageVisualPreview(
    pageSet: PageSetModel?,
    page: PageModel? = null,
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    itemOwnership: Map<String, ItemOwnershipInfo> = emptyMap(),
    progressModeEnabled: Boolean = false,
    showSpecimenPhotos: Boolean = true,
    onToggleProgressMode: (() -> Unit)? = null,
    onToggleShowSpecimenPhotos: (() -> Unit)? = null,
    onViewItemDetail: ((String) -> Unit)? = null,
    onReorder: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    templateContent: String? = null,
    modifier: Modifier = Modifier,
    onParagraphTextLayout: ((TextLayoutResult) -> Unit)? = null,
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
        modifier = modifier.fillMaxSize().padding(16.dp).testTag("page_visual_preview"),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        var draggingElementId by remember { mutableStateOf<String?>(null) }
        var dragOffset by remember { mutableStateOf(Offset.Zero) }
        var dragStartPointer by remember { mutableStateOf(Offset.Zero) }
        var hoveredTargetElementId by remember { mutableStateOf<String?>(null) }
        val itemBoundsMap = remember { mutableMapOf<String, Rect>() }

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
                        letterSpacing = resolvePreviewLetterSpacing(ah.fontFamily),
                        fontFamily = resolvePreviewFontFamily(ah.fontFamily),
                        fontWeight =
                            resolvePreviewFontWeight(
                                ah.fontFamily,
                            ).let { if (it == FontWeight.Normal) FontWeight.Bold else it },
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
                        )
                        .clipToBounds(),
            ) {
                itemBoundsMap.clear()
                var currentY = if (layout.hasBorder) 2.0 else 0.0

                val defaultRowFontFamily = page?.fontFamily ?: "HN"
                val defaultRowFontSize = page?.fontSize ?: 8.0

                // Group elements into rows separated by LINE_BREAK or TEXT
                val rows = mutableListOf<VisualPreviewRow>()
                var currentRow = mutableListOf<PageElementModel>()
                var currentAlignment = "FS"
                var currentRowFontFamily = defaultRowFontFamily
                var currentRowFontSize = defaultRowFontSize

                for (element in elements) {
                    when (element.elementType) {
                        PageElementType.LINE_BREAK -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(VisualPreviewRow(currentAlignment, currentRow, currentRowFontFamily, currentRowFontSize))
                                currentRow = mutableListOf()
                            }
                            currentAlignment = element.textAlignment?.code ?: "FS"
                            currentRowFontFamily = element.fontFamily ?: defaultRowFontFamily
                            currentRowFontSize = element.fontSize ?: defaultRowFontSize
                        }
                        PageElementType.TEXT, PageElementType.PARAGRAPH -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(VisualPreviewRow(currentAlignment, currentRow, currentRowFontFamily, currentRowFontSize))
                                currentRow = mutableListOf()
                            }
                            rows.add(
                                VisualPreviewRow(
                                    alignment = element.elementType.name,
                                    elements = listOf(element),
                                    fontFamily = element.fontFamily ?: defaultRowFontFamily,
                                    fontSizePt = element.fontSize ?: defaultRowFontSize,
                                ),
                            )
                        }
                        PageElementType.VSPACER -> {
                            if (currentRow.isNotEmpty()) {
                                rows.add(VisualPreviewRow(currentAlignment, currentRow, currentRowFontFamily, currentRowFontSize))
                                currentRow = mutableListOf()
                            }
                            rows.add(
                                VisualPreviewRow(
                                    alignment = "VSPACER",
                                    elements = listOf(element),
                                    fontFamily = defaultRowFontFamily,
                                    fontSizePt = defaultRowFontSize,
                                ),
                            )
                        }
                        PageElementType.ITEM, PageElementType.SPACER, PageElementType.IMAGE -> {
                            currentRow.add(element)
                        }
                    }
                }
                if (currentRow.isNotEmpty()) {
                    rows.add(VisualPreviewRow(currentAlignment, currentRow, currentRowFontFamily, currentRowFontSize))
                }

                var lastRowWasText = false

                for (previewRow in rows) {
                    val row = previewRow.elements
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
                    if (firstType == PageElementType.TEXT || firstType == PageElementType.PARAGRAPH) {
                        if (lastRowWasText) {
                            currentY += vSpacing
                        }
                        lastRowWasText = true
                        val element = row.first()
                        val isParagraph = firstType == PageElementType.PARAGRAPH
                        val textStr = element.textContent ?: ""
                        val fontCode = element.fontFamily ?: page?.fontFamily ?: "HN"

                        val fontSizePt = element.fontSize ?: page?.fontSize ?: 10.0
                        val fontSizeMm = fontSizePt * 0.3528
                        val fontSizeSp = (fontSizeMm * scale).sp
                        val lineSpacingFactor = if (isParagraph) 1.05 else 1.0
                        val lineHeightSp = (fontSizeMm * scale * lineSpacingFactor).sp

                        val padding = if (isParagraph) (element.padding ?: 0.0) else 0.0
                        val rightPadding = if (isParagraph) (element.rightPadding ?: padding) else 0.0
                        // Default AlbumEasy border inset: outer width (0.5) + inner width (0.1) + padding (1.0) = 1.6 mm
                        val borderInset = if (layout.hasBorder) 1.6 else 0.0
                        val textLeftMm = hSpacing + padding + borderInset
                        val textWidthMm = (usableWidth - (2 * (hSpacing + borderInset)) - padding - rightPadding).coerceAtLeast(10.0)

                        // Account for wrapped lines across text width
                        val approxCharWidthMm = maxOf(fontSizeMm * 0.52, 1.0)
                        val maxCharsPerLine = maxOf(15, (textWidthMm / approxCharWidthMm).toInt())

                        val lines =
                            if (isParagraph) {
                                textStr.split(Regex("(?:\r?\n){2,}|\\\\n")).map { para ->
                                    para.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
                                }
                            } else {
                                textStr.split('\n')
                            }

                        val totalEstimatedLines =
                            if (isParagraph) {
                                lines.sumOf { line ->
                                    maxOf(1, kotlin.math.ceil(line.length.toDouble() / maxCharsPerLine).toInt())
                                }
                            } else {
                                lines.size
                            }
                        val singleLineFactor = if (fontSizePt >= 16.0) 0.9 else 0.75
                        val effectiveFactor = if (isParagraph) lineSpacingFactor else singleLineFactor
                        val calculatedHeightMm = totalEstimatedLines * (fontSizeMm * effectiveFactor)
                        val textHeightMm = maxOf(calculatedHeightMm, fontSizeMm * effectiveFactor)

                        val (boxAlignment, textAlignment) =
                            when (element.textAlignment) {
                                PageElementAlignment.LEFT -> Alignment.TopStart to TextAlign.Start
                                PageElementAlignment.RIGHT -> Alignment.TopEnd to TextAlign.End
                                PageElementAlignment.JUSTIFY -> Alignment.TopStart to TextAlign.Justify
                                else -> {
                                    if (isParagraph) {
                                        Alignment.TopStart to TextAlign.Justify
                                    } else {
                                        Alignment.TopCenter to TextAlign.Center
                                    }
                                }
                            }

                        Box(
                            modifier =
                                Modifier
                                    .offset(x = (textLeftMm * scale).dp, y = (currentY * scale).dp)
                                    .width((textWidthMm * scale).dp)
                                    .heightIn(min = (textHeightMm * scale).dp),
                        ) {
                            Text(
                                text = if (isParagraph) lines.joinToString("\n\n") else textStr,
                                fontSize = fontSizeSp,
                                lineHeight = lineHeightSp,
                                letterSpacing = resolvePreviewLetterSpacing(fontCode, isParagraph),
                                fontFamily = resolvePreviewFontFamily(fontCode),
                                fontWeight = resolvePreviewFontWeight(fontCode),
                                fontStyle = resolvePreviewFontStyle(fontCode),
                                textAlign = textAlignment,
                                modifier = Modifier.fillMaxWidth().align(boxAlignment),
                                onTextLayout = if (isParagraph) onParagraphTextLayout else null,
                            )
                        }

                        val postSpacing = element.vspace ?: 0.0
                        currentY += textHeightMm + postSpacing
                    } else {
                        // It's a row of ITEMS, IMAGES, and SPACERS
                        if (lastRowWasText) {
                            currentY += vSpacing
                            lastRowWasText = false
                        }
                        val alignment = previewRow.alignment
                        val rowFontFamily = previewRow.fontFamily
                        val rowFontSizePt = previewRow.fontSizePt
                        val rowFontSizeMm = rowFontSizePt * 0.3528
                        val captionGapMm = 1.4
                        val textBelowHeightMm = rowFontSizeMm + captionGapMm

                        val mountColor = pageSet.mountColor ?: "Black"
                        val isBlackMount = mountColor.equals("Black", ignoreCase = true)

                        var rowMaxHeight = 0.0
                        val itemDimensions =
                            row.map { element ->
                                var w = 0.0
                                var h = 0.0
                                var hasTextBelow = false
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
                                        val catCode = item?.catalogCode
                                        val year = item?.issueYear ?: element.referenceYear
                                        hasTextBelow = !catCode.isNullOrBlank() || year != null
                                    }
                                    PageElementType.IMAGE -> {
                                        val baseW = element.width ?: 20.0
                                        val baseH = element.height ?: 20.0
                                        val borderOffset = if (element.showBorder) (mountBorder * 2) else 0.0
                                        w = baseW + borderOffset
                                        h = baseH + borderOffset
                                        hasTextBelow = !element.imageCaption.isNullOrBlank()
                                    }
                                    PageElementType.SPACER -> {
                                        w = element.width ?: 10.0
                                        if (w < 0) w = 0.0 // Auto spacer acts as a 0-width item
                                    }
                                    PageElementType.TEXT, PageElementType.PARAGRAPH, PageElementType.VSPACER, PageElementType.LINE_BREAK -> {
                                        // Handled in separate rows
                                    }
                                }
                                val effectiveH = h + if (hasTextBelow) textBelowHeightMm else 0.0
                                if (effectiveH > rowMaxHeight) rowMaxHeight = effectiveH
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
                            val itemBounds =
                                Rect(
                                    left = with(density) { (currentX * scale).dp.toPx() },
                                    top = with(density) { (currentY * scale).dp.toPx() },
                                    right = with(density) { ((currentX + w) * scale).dp.toPx() },
                                    bottom = with(density) { ((currentY + h) * scale).dp.toPx() },
                                )
                            if (element.elementType == PageElementType.ITEM || element.elementType == PageElementType.IMAGE) {
                                itemBoundsMap[element.id] = itemBounds
                            }

                            if (element.elementType == PageElementType.ITEM) {
                                val refId = element.referenceItemId
                                val item = itemDetails[refId]
                                val textStr = element.sequence.toString()
                                val ownership = refId?.let { itemOwnership[it] }
                                val isOwned = ownership?.isOwned == true
                                val isMissing = progressModeEnabled && !isOwned

                                val specimenHash = ownership?.specimenImageHash
                                val fallbackImage = item?.primaryImage ?: element.referenceImagePath
                                val shouldDisplaySpecimen = isOwned && showSpecimenPhotos
                                val effectiveImagePath =
                                    if (shouldDisplaySpecimen && !specimenHash.isNullOrBlank()) {
                                        if (specimenHash.startsWith("db://image/")) specimenHash else "db://image/$specimenHash"
                                    } else {
                                        fallbackImage
                                    }

                                val mountBgColor =
                                    when {
                                        isMissing -> Color.Transparent
                                        isBlackMount -> Color.Black
                                        else -> Color(0xFFF2F2F2)
                                    }
                                val mountBorderColor =
                                    when {
                                        isMissing -> Color.Gray
                                        isBlackMount -> Color.Black
                                        else -> Color.DarkGray
                                    }

                                val isBeingDragged = draggingElementId == element.id
                                val isHoveredDropTarget = hoveredTargetElementId == element.id && !isBeingDragged

                                val dragTransformModifier =
                                    if (isBeingDragged) {
                                        Modifier
                                            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                                            .zIndex(100f)
                                            .alpha(0.85f)
                                    } else {
                                        Modifier
                                    }

                                val highlightModifier =
                                    when {
                                        isHoveredDropTarget -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                                        isBeingDragged -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary)
                                        else -> Modifier
                                    }

                                val itemDragModifier =
                                    if (onReorder != null) {
                                        Modifier.pointerInput(element.id) {
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    dragStartPointer = startOffset
                                                    draggingElementId = element.id
                                                    dragOffset = Offset.Zero
                                                    hoveredTargetElementId = null
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount
                                                    val startBounds = itemBoundsMap[element.id]
                                                    if (startBounds != null) {
                                                        val currentPointer =
                                                            Offset(
                                                                startBounds.left + dragStartPointer.x + dragOffset.x,
                                                                startBounds.top + dragStartPointer.y + dragOffset.y,
                                                            )
                                                        val draggedCenter =
                                                            Offset(
                                                                startBounds.left + (startBounds.width / 2f) + dragOffset.x,
                                                                startBounds.top + (startBounds.height / 2f) + dragOffset.y,
                                                            )
                                                        val target =
                                                            itemBoundsMap.entries.firstOrNull { (id, bounds) ->
                                                                id != element.id && bounds.contains(currentPointer)
                                                            }?.key ?: itemBoundsMap.entries.firstOrNull { (id, bounds) ->
                                                                id != element.id && bounds.contains(draggedCenter)
                                                            }?.key
                                                        hoveredTargetElementId = target
                                                    }
                                                },
                                                onDragEnd = {
                                                    val fromId = draggingElementId
                                                    val toId = hoveredTargetElementId
                                                    if (fromId != null && toId != null && fromId != toId) {
                                                        val fromIndex = elements.indexOfFirst { it.id == fromId }
                                                        val toIndex = elements.indexOfFirst { it.id == toId }
                                                        if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                                                            onReorder(fromIndex, toIndex)
                                                        }
                                                    }
                                                    draggingElementId = null
                                                    dragOffset = Offset.Zero
                                                    hoveredTargetElementId = null
                                                },
                                                onDragCancel = {
                                                    draggingElementId = null
                                                    dragOffset = Offset.Zero
                                                    hoveredTargetElementId = null
                                                },
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }

                                val itemClickModifier =
                                    if (refId != null && onViewItemDetail != null) {
                                        Modifier
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .combinedClickable(
                                                onDoubleClick = { onViewItemDetail(refId) },
                                                onClick = {},
                                            )
                                    } else {
                                        Modifier
                                    }

                                Box(
                                    modifier =
                                        Modifier
                                            .offset(x = (currentX * scale).dp, y = (currentY * scale).dp)
                                            .then(dragTransformModifier)
                                            .size((w * scale).dp, (h * scale).dp)
                                            .background(mountBgColor)
                                            .border(0.5.dp, mountBorderColor)
                                            .then(highlightModifier)
                                            .then(itemClickModifier)
                                            .then(itemDragModifier)
                                            .testTag("preview_item_${element.id}"),
                                ) {
                                    if (item != null && onLoadImageBlob != null && !effectiveImagePath.isNullOrBlank()) {
                                        val colorFilter =
                                            if (isMissing) {
                                                createMonochromeColorFilter()
                                            } else {
                                                null
                                            }
                                        val imageModifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding((mountBorder * scale).dp)
                                        org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                            item = item,
                                            imagePath = effectiveImagePath,
                                            colorFilter = colorFilter,
                                            backgroundColor = Color.Transparent,
                                            modifier = imageModifier,
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                            onDoubleClick =
                                                if (refId != null && onViewItemDetail != null) {
                                                    { onViewItemDetail(refId) }
                                                } else {
                                                    null
                                                },
                                        )
                                    }
                                    if (item == null || effectiveImagePath.isNullOrBlank() || onLoadImageBlob == null) {
                                        val colors = item?.details?.get("Colors") ?: item?.details?.get("Color")
                                        val fv =
                                            item?.displayFaceValue?.takeIf {
                                                it.isNotBlank() && it != "Unknown"
                                            } ?: item?.faceValue ?: element.referenceFaceValue
                                        val wrappedColors =
                                            if (!colors.isNullOrBlank()) {
                                                wrapBoxText(
                                                    text = colors,
                                                    boxWidthMm = w,
                                                    fontSizePt = rowFontSizePt,
                                                    minMarginMm = 2.5,
                                                    newline = "\n",
                                                )
                                            } else {
                                                ""
                                            }
                                        val boxText =
                                            buildString {
                                                if (!fv.isNullOrBlank()) append(fv)
                                                if (wrappedColors.isNotBlank()) {
                                                    if (isNotEmpty()) append("\n\n")
                                                    append(wrappedColors)
                                                }
                                                if (isEmpty()) append(textStr)
                                            }
                                        val textColor =
                                            when {
                                                isMissing -> Color.Gray
                                                isBlackMount -> Color.White
                                                else -> Color.DarkGray
                                            }
                                        Text(
                                            text = boxText,
                                            fontSize = (rowFontSizeMm * scale).sp,
                                            lineHeight = (rowFontSizeMm * scale * 1.15).sp,
                                            letterSpacing = resolvePreviewLetterSpacing(rowFontFamily),
                                            fontFamily = resolvePreviewFontFamily(rowFontFamily),
                                            color = textColor,
                                            textAlign = TextAlign.Center,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.Center)
                                                    .padding(((mountBorder + 2.0) * scale).dp),
                                            softWrap = true,
                                        )
                                    }
                                }

                                val catCode = item?.catalogCode
                                val yearStr = (item?.issueYear ?: element.referenceYear)?.toString()
                                if (!catCode.isNullOrBlank() || !yearStr.isNullOrBlank()) {
                                    val captionColor = Color.DarkGray
                                    Box(
                                        modifier =
                                            Modifier
                                                .offset(
                                                    x = (currentX * scale).dp,
                                                    y = ((currentY + h + captionGapMm) * scale).dp,
                                                )
                                                .width((w * scale).dp),
                                    ) {
                                        if (!catCode.isNullOrBlank()) {
                                            Text(
                                                text = catCode,
                                                fontSize = (rowFontSizeMm * scale).sp,
                                                lineHeight = (rowFontSizeMm * scale).sp,
                                                letterSpacing = resolvePreviewLetterSpacing(rowFontFamily),
                                                fontFamily = resolvePreviewFontFamily(rowFontFamily),
                                                color = captionColor,
                                                modifier = Modifier.align(Alignment.TopStart),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        if (!yearStr.isNullOrBlank()) {
                                            Text(
                                                text = yearStr,
                                                fontSize = (rowFontSizeMm * scale).sp,
                                                lineHeight = (rowFontSizeMm * scale).sp,
                                                letterSpacing = resolvePreviewLetterSpacing(rowFontFamily),
                                                fontFamily = resolvePreviewFontFamily(rowFontFamily),
                                                color = captionColor,
                                                modifier = Modifier.align(Alignment.TopEnd),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            } else if (element.elementType == PageElementType.IMAGE) {
                                val imgPath = element.imagePath ?: ""
                                val hasBorder = element.showBorder
                                val imgBgColor = if (isBlackMount) Color.Black else Color(0xFFF2F2F2)
                                val imgBorderColor = if (isBlackMount) Color.Black else Color.DarkGray
                                val borderModifier =
                                    if (hasBorder) {
                                        Modifier.background(imgBgColor).border(0.5.dp, imgBorderColor)
                                    } else {
                                        Modifier
                                    }

                                val isImageDropTarget = hoveredTargetElementId == element.id && draggingElementId != element.id
                                val imageHighlightModifier =
                                    if (isImageDropTarget) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        Modifier
                                    }

                                Box(
                                    modifier =
                                        Modifier
                                            .offset(x = (currentX * scale).dp, y = (currentY * scale).dp)
                                            .size((w * scale).dp, (h * scale).dp)
                                            .then(borderModifier)
                                            .then(imageHighlightModifier)
                                            .testTag("preview_image_${element.id}"),
                                ) {
                                    val imagePadding = if (hasBorder) (mountBorder * scale).dp else 0.dp
                                    if (imgPath.startsWith("db://image/") && onLoadImageBlob != null) {
                                        val imageId = imgPath.removePrefix("db://image/")
                                        var imageBytes by remember(imageId) { mutableStateOf<ByteArray?>(null) }
                                        LaunchedEffect(imageId) {
                                            imageBytes = onLoadImageBlob(imageId)
                                        }
                                        val bitmap =
                                            remember(imageBytes) {
                                                imageBytes?.let { decodeImageBitmap(it) }
                                            }
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = element.imageCaption,
                                                modifier = Modifier.fillMaxSize().padding(imagePadding),
                                                contentScale = ContentScale.Fit,
                                            )
                                        }
                                    } else if (imgPath.isNotBlank()) {
                                        val painterResource = asyncPainterResource(data = "file://$imgPath")
                                        KamelImage(
                                            resource = painterResource,
                                            contentDescription = element.imageCaption,
                                            modifier = Modifier.fillMaxSize().padding(imagePadding),
                                            contentScale = ContentScale.Fit,
                                        )
                                    }
                                }

                                if (!element.imageCaption.isNullOrBlank()) {
                                    val captionWidth = maxOf(w, 40.0)
                                    val captionX = currentX - (captionWidth - w) / 2.0
                                    Box(
                                        modifier =
                                            Modifier
                                                .offset(
                                                    x = (captionX * scale).dp,
                                                    y = ((currentY + h + captionGapMm) * scale).dp,
                                                )
                                                .width((captionWidth * scale).dp),
                                    ) {
                                        Text(
                                            text = element.imageCaption,
                                            fontSize = (rowFontSizeMm * scale).sp,
                                            lineHeight = (rowFontSizeMm * scale).sp,
                                            letterSpacing = resolvePreviewLetterSpacing(rowFontFamily),
                                            fontFamily = resolvePreviewFontFamily(rowFontFamily),
                                            color = Color.DarkGray,
                                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            currentX += w + gap
                        }
                        currentY += rowMaxHeight + vSpacing
                    }
                }
            }
        }
    }
}

/**
 * Creates the normalized monochrome ColorMatrix for missing reference items in progress mode.
 *
 * Pigment-calibrated color weighting (R: 0.08, G: 0.13, B: 0.40, offset: 81.0) normalizes
 * perceived tonal intensity across diverse stamp ink pigments (ultramarine blue, scarlet red,
 * emerald green, brown) so that all unowned stamp images appear with consistent gray intensity,
 * while lifting black shadows to prevent deep blue or dark stamps from rendering as solid black blobs.
 */
internal fun createMonochromeColorMatrix(): ColorMatrix {
    val weightR = 0.08f
    val weightG = 0.13f
    val weightB = 0.40f
    val offset = 81f
    return ColorMatrix(
        floatArrayOf(
            weightR, weightG, weightB, 0f, offset,
            weightR, weightG, weightB, 0f, offset,
            weightR, weightG, weightB, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/**
 * Creates a normalized monochrome greyscale ColorFilter for missing reference items in progress mode.
 */
internal fun createMonochromeColorFilter(): ColorFilter {
    return ColorFilter.colorMatrix(createMonochromeColorMatrix())
}
