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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.caladea_bold
import omnix.shared.generated.resources.caladea_bold_italic
import omnix.shared.generated.resources.caladea_italic
import omnix.shared.generated.resources.caladea_regular
import omnix.shared.generated.resources.carlito_bold
import omnix.shared.generated.resources.carlito_bold_italic
import omnix.shared.generated.resources.carlito_italic
import omnix.shared.generated.resources.carlito_regular
import omnix.shared.generated.resources.ebgaramond_bold
import omnix.shared.generated.resources.ebgaramond_bold_italic
import omnix.shared.generated.resources.ebgaramond_italic
import omnix.shared.generated.resources.ebgaramond_regular
import omnix.shared.generated.resources.liberation_mono_bold
import omnix.shared.generated.resources.liberation_mono_bold_italic
import omnix.shared.generated.resources.liberation_mono_italic
import omnix.shared.generated.resources.liberation_mono_regular
import omnix.shared.generated.resources.liberation_sans_bold
import omnix.shared.generated.resources.liberation_sans_bold_italic
import omnix.shared.generated.resources.liberation_sans_italic
import omnix.shared.generated.resources.liberation_sans_regular
import omnix.shared.generated.resources.liberation_serif_bold
import omnix.shared.generated.resources.liberation_serif_bold_italic
import omnix.shared.generated.resources.liberation_serif_italic
import omnix.shared.generated.resources.liberation_serif_regular
import omnix.shared.generated.resources.texgyre_bonum_bold
import omnix.shared.generated.resources.texgyre_bonum_bold_italic
import omnix.shared.generated.resources.texgyre_bonum_italic
import omnix.shared.generated.resources.texgyre_bonum_regular
import omnix.shared.generated.resources.texgyre_pagella_bold
import omnix.shared.generated.resources.texgyre_pagella_bold_italic
import omnix.shared.generated.resources.texgyre_pagella_italic
import omnix.shared.generated.resources.texgyre_pagella_regular
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.VisualPreviewNewRowSlot
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowInfo
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowLayoutInfo
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowSlot
import org.edranor.omnix.feature.reports.domain.VisualPreviewSlot
import org.edranor.omnix.feature.reports.domain.findInsertionSlot
import org.edranor.omnix.feature.reports.domain.findNewRowSlot
import org.edranor.omnix.feature.reports.domain.findRowInsertionSlot
import org.edranor.omnix.feature.reports.domain.wrapBoxText
import org.edranor.omnix.feature.reports.presentation.ItemOwnershipInfo
import org.edranor.omnix.ui.components.onPointerEvent
import org.jetbrains.compose.resources.Font
import kotlin.math.roundToInt

/**
 * Physical actual-size scale factor (1:1 with real paper):
 * 96 DPI / 25.4 mm per inch ≈ 3.7795 dp per millimeter.
 */
const val DP_PER_MM_ACTUAL_SIZE = 96.0 / 25.4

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
    val pageTitle: AlbumHeaderInfo? = null,
    val pageSubtitle: AlbumHeaderInfo? = null,
    val pageSectionTitle: AlbumHeaderInfo? = null,
    val pageSectionIntro: String? = null,
    val pageSectionSummary: String? = null,
    val pageFootnote: AlbumHeaderInfo? = null,
    val pageFooter: AlbumHeaderInfo? = null,
    val titleTopOffset: Double = 6.0,
    val titleSpacing: Double = 5.0,
    val subtitleSpacing: Double = 3.0,
    val sectionTitleSpacing: Double = 3.0,
    val sectionIntroSpacing: Double = 3.0,
    val sectionSummarySpacing: Double = 3.0,
    val footnoteBottomOffset: Double = 2.0,
    val footerFontFamily: String = "Helvetica",
    val footerFontSizePt: Double = 8.0,
    val hasBorder: Boolean = false,
)

/**
 * Header information parsed from ALBUM_PAGES_HEADER and ALBUM_PAGES_HEADER_PAD.
 */
data class AlbumHeaderInfo(
    val text: String,
    val fontFamily: String = "Helvetica",
    val fontSizePt: Double = 14.0,
    val alignment: String = "C",
    val padMm: Double = 0.0,
    val topPadMm: Double = 0.0,
)

/**
 * Internal representation of a row of elements with alignment and font attributes for preview.
 */
private data class VisualPreviewRow(
    val alignment: String,
    val elements: List<PageElementModel>,
    val fontFamily: String,
    val fontSizePt: Double,
    val lineBreakElement: PageElementModel? = null,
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
    val match = globalRegex.find(template)
    if (match != null) {
        val w = match.groupValues[1].toDoubleOrNull()
        val h = match.groupValues[2].toDoubleOrNull()
        if (w != null && h != null) return Pair(w, h)
    }
    val dslRegex = Regex("""(?:default_)?page_size\s+([\d.]+)\s+([\d.]+)""", RegexOption.IGNORE_CASE)
    val dslMatch = dslRegex.findAll(template).lastOrNull() ?: return null
    val w = dslMatch.groupValues[1].toDoubleOrNull() ?: return null
    val h = dslMatch.groupValues[2].toDoubleOrNull() ?: return null
    return Pair(w, h)
}

/**
 * Parses page margins from template content if specified via ALBUM_PAGES_MARGINS (left right top bottom).
 */
internal fun parseTemplateMargins(template: String?): List<Double>? {
    if (template.isNullOrBlank()) return null
    val regex = Regex("""ALBUM_PAGES_MARGINS\s*\(\s*([\d.]+)\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val match = regex.find(template)
    if (match != null) {
        val left = match.groupValues[1].toDoubleOrNull() ?: return null
        val right = match.groupValues[2].toDoubleOrNull() ?: return null
        val top = match.groupValues[3].toDoubleOrNull() ?: return null
        val bottom = match.groupValues[4].toDoubleOrNull() ?: return null
        return listOf(left, right, top, bottom)
    }
    val dslRegex = Regex("""(?:default_)?margins\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)""", RegexOption.IGNORE_CASE)
    val dslMatch = dslRegex.findAll(template).lastOrNull() ?: return null
    val left = dslMatch.groupValues[1].toDoubleOrNull() ?: return null
    val right = dslMatch.groupValues[2].toDoubleOrNull() ?: return null
    val top = dslMatch.groupValues[3].toDoubleOrNull() ?: return null
    val bottom = dslMatch.groupValues[4].toDoubleOrNull() ?: return null
    return listOf(left, right, top, bottom)
}

/**
 * Parses spacing parameters from template content if specified via ALBUM_PAGES_SPACING (h_space v_space).
 */
internal fun parseTemplateSpacing(template: String?): Pair<Double, Double>? {
    if (template.isNullOrBlank()) return null
    val regex = Regex("""ALBUM_PAGES_SPACING\s*\(\s*([\d.]+)\s+([\d.]+)\s*\)""", RegexOption.IGNORE_CASE)
    val matches = regex.findAll(template).toList()
    val match = matches.lastOrNull()
    if (match != null) {
        val h = match.groupValues[1].toDoubleOrNull() ?: return null
        val v = match.groupValues[2].toDoubleOrNull() ?: return null
        return Pair(h, v)
    }
    val dslRegex = Regex("""(?:default_)?spacing\s+([\d.]+)\s+([\d.]+)""", RegexOption.IGNORE_CASE)
    val dslMatch = dslRegex.findAll(template).lastOrNull() ?: return null
    val h = dslMatch.groupValues[1].toDoubleOrNull() ?: return null
    val v = dslMatch.groupValues[2].toDoubleOrNull() ?: return null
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
    val match = regex.find(template)
    if (match != null) {
        val font = match.groupValues[1].takeIf { it.isNotBlank() } ?: "Helvetica"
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
    val dslRegex =
        Regex(
            """(?:default_)?header\s+font\(\s*([A-Za-z0-9]+)\s+([\d.]+)\s*\)\s+([A-Za-z]+)\s+\"((?:\\.|[^\"])*)\"(?:\s+([\d.]+))?""",
            RegexOption.IGNORE_CASE,
        )
    val dslMatch = dslRegex.find(template) ?: return null
    val font = dslMatch.groupValues[1].takeIf { it.isNotBlank() } ?: "Helvetica"
    val size = dslMatch.groupValues[2].toDoubleOrNull() ?: 14.0
    val alignRaw = dslMatch.groupValues[3].uppercase()
    val align =
        when {
            alignRaw.startsWith("L") -> "L"
            alignRaw.startsWith("R") -> "R"
            alignRaw.startsWith("J") -> "J"
            else -> "C"
        }
    val text = dslMatch.groupValues[4].replace("\\\"", "\"").replace("\\n", "\n")
    val pad = dslMatch.groupValues[5].toDoubleOrNull() ?: 0.0
    return AlbumHeaderInfo(
        text = text,
        fontFamily = font,
        fontSizePt = size,
        alignment = align,
        padMm = pad,
    )
}

/**
 * Parses page title text, font, size, and padding from ALBUM_PAGES_TITLE or DSL title directive.
 */
internal fun parseAlbumTitle(template: String?): AlbumHeaderInfo? {
    if (template.isNullOrBlank()) return null
    val topPadRegex = Regex("""(?:top_offset|top_pad)\s*=\s*([\d.]+)""", RegexOption.IGNORE_CASE)
    val parsedTopPad = topPadRegex.find(template)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 6.0

    val regex =
        Regex(
            """ALBUM_PAGES_TITLE\s*\(\s*(?:([A-Za-z0-9]+)\s+)?(?:([\d.]+)\s+)?\"((?:\\.|[^\"])*)\"(?:\s+([\d.]+))?\s*\)""",
            RegexOption.IGNORE_CASE,
        )
    val match = regex.find(template)
    if (match != null) {
        val text = match.groupValues[3].replace("\\\"", "\"").replace("\\n", "\n")
        if (text.isBlank()) return null
        val font = match.groupValues[1].takeIf { it.isNotBlank() } ?: "Helvetica"
        val size = match.groupValues[2].toDoubleOrNull() ?: 14.0
        val pad = match.groupValues[4].toDoubleOrNull() ?: 5.0
        return AlbumHeaderInfo(
            text = text,
            fontFamily = font,
            fontSizePt = size,
            alignment = "C",
            padMm = pad,
            topPadMm = parsedTopPad,
        )
    }
    val dslRegex =
        Regex(
            """(?:default_)?title\s+(?:font\(\s*([A-Za-z0-9]+)\s+([\d.]+)\s*\)\s+)?\"((?:\\.|[^\"])*)\"""",
            RegexOption.IGNORE_CASE,
        )
    val dslMatch = dslRegex.find(template)
    if (dslMatch != null) {
        val text = dslMatch.groupValues[3].replace("\\\"", "\"").replace("\\n", "\n")
        if (text.isBlank()) return null
        val font = dslMatch.groupValues[1].takeIf { it.isNotBlank() } ?: "Helvetica"
        val size = dslMatch.groupValues[2].toDoubleOrNull() ?: 14.0
        val offsetNamed =
            Regex(
                """\boffset\s*=\s*([\d.]+)""",
                RegexOption.IGNORE_CASE,
            ).find(template)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val offsetPositional = Regex("""\"(?:\\.|[^\"])*\"\s+([\d.]+)""").find(template)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val pad = offsetNamed ?: offsetPositional ?: 5.0
        return AlbumHeaderInfo(
            text = text,
            fontFamily = font,
            fontSizePt = size,
            alignment = "C",
            padMm = pad,
            topPadMm = parsedTopPad,
        )
    }
    return null
}

/**
 * Parses whether a decorative border is enabled via ALBUM_PAGES_BORDER.
 */
internal fun parseHasBorder(template: String?): Boolean {
    if (template.isNullOrBlank()) return false
    val regex = Regex("""ALBUM_PAGES_BORDER\s*\(""", RegexOption.IGNORE_CASE)
    if (regex.containsMatchIn(template)) return true
    val dslRegex = Regex("""^\s*(?:default_)?(?:page_)?border\s+[\d.]+""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
    return dslRegex.containsMatchIn(template)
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
    val dslFooterRegex =
        Regex(
            """(?:default_)?footer\s+font\(\s*([A-Za-z0-9]+)\s+([\d.]+)\s*\)""",
            RegexOption.IGNORE_CASE,
        )
    val dfMatch = dslFooterRegex.find(template)
    if (dfMatch != null) {
        val f = dfMatch.groupValues[1]
        val s = dfMatch.groupValues[2].toDoubleOrNull()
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
    val code = familyCode?.trim()?.uppercase() ?: "HELVETICA"
    val customFont = customFonts.find { it.alias.equals(code, ignoreCase = true) }
    val matchTarget = (customFont?.name?.uppercase() ?: code)
    return when {
        matchTarget.contains("CARLITO") || matchTarget.contains("CALIBRI") -> FontFamily.SansSerif
        matchTarget.startsWith("T") || matchTarget.contains("TIMES") || matchTarget.contains("SERIF") ||
            matchTarget.contains("ROMAN") || matchTarget.contains("GARAMOND") || matchTarget.contains("GEORGIA") ||
            matchTarget.contains("CALADEA") || matchTarget.contains("CAMBRIA") ||
            matchTarget.contains("PAGELLA") || matchTarget.contains("PALATINO") ||
            matchTarget.contains("BONUM") || matchTarget.contains("BOOKMAN") -> FontFamily.Serif
        matchTarget.startsWith("C") || matchTarget.contains("COURIER") || matchTarget.contains("MONO") ||
            matchTarget.contains("CONSOLAS") -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
}

private data class BundledPreviewFontFamilies(
    val serif: FontFamily,
    val sansSerif: FontFamily,
    val monospace: FontFamily,
    val caladea: FontFamily,
    val carlito: FontFamily,
    val pagella: FontFamily,
    val bonum: FontFamily,
    val garamond: FontFamily,
) {
    fun resolve(
        familyCode: String?,
        customFonts: List<AlbumEasyCustomFont> = emptyList(),
    ): FontFamily {
        val code = familyCode?.trim()?.uppercase() ?: "HELVETICA"
        val customFont = customFonts.find { it.alias.equals(code, ignoreCase = true) }
        val matchTarget = (customFont?.name?.uppercase() ?: code)
        return when {
            matchTarget.contains("PAGELLA") || matchTarget.contains("PALATINO") -> pagella
            matchTarget.contains("BONUM") || matchTarget.contains("BOOKMAN") -> bonum
            matchTarget.contains("GARAMOND") -> garamond
            matchTarget.contains("CALADEA") || matchTarget.contains("CAMBRIA") -> caladea
            matchTarget.contains("CARLITO") || matchTarget.contains("CALIBRI") -> carlito
            matchTarget.startsWith("T") || matchTarget.contains("TIMES") || matchTarget.contains("SERIF") ||
                matchTarget.contains("ROMAN") || matchTarget.contains("GEORGIA") -> serif
            matchTarget.startsWith("C") || matchTarget.contains("COURIER") || matchTarget.contains("MONO") ||
                matchTarget.contains("CONSOLAS") -> monospace
            else -> sansSerif
        }
    }
}

@Composable
private fun rememberBundledPreviewFontFamilies(): BundledPreviewFontFamilies {
    val serif =
        FontFamily(
            Font(Res.font.liberation_serif_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.liberation_serif_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.liberation_serif_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.liberation_serif_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val sansSerif =
        FontFamily(
            Font(Res.font.liberation_sans_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.liberation_sans_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.liberation_sans_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.liberation_sans_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val monospace =
        FontFamily(
            Font(Res.font.liberation_mono_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.liberation_mono_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.liberation_mono_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.liberation_mono_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val caladea =
        FontFamily(
            Font(Res.font.caladea_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.caladea_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.caladea_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.caladea_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val carlito =
        FontFamily(
            Font(Res.font.carlito_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.carlito_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.carlito_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.carlito_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val pagella =
        FontFamily(
            Font(Res.font.texgyre_pagella_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.texgyre_pagella_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.texgyre_pagella_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.texgyre_pagella_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val bonum =
        FontFamily(
            Font(Res.font.texgyre_bonum_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.texgyre_bonum_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.texgyre_bonum_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.texgyre_bonum_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    val garamond =
        FontFamily(
            Font(Res.font.ebgaramond_regular, FontWeight.Normal, FontStyle.Normal),
            Font(Res.font.ebgaramond_bold, FontWeight.Bold, FontStyle.Normal),
            Font(Res.font.ebgaramond_italic, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.ebgaramond_bold_italic, FontWeight.Bold, FontStyle.Italic),
        )
    return remember(serif, sansSerif, monospace, caladea, carlito, pagella, bonum, garamond) {
        BundledPreviewFontFamilies(
            serif = serif,
            sansSerif = sansSerif,
            monospace = monospace,
            caladea = caladea,
            carlito = carlito,
            pagella = pagella,
            bonum = bonum,
            garamond = garamond,
        )
    }
}

/**
 * Resolves font weight for preview matching AlbumEasy conventions (e.g. HB -> Bold, TB -> Bold).
 */
internal fun resolvePreviewFontWeight(familyCode: String?): FontWeight {
    val code = familyCode?.trim()?.uppercase() ?: ""
    return when {
        code in setOf("TB", "HB", "CB", "TBI", "HBI", "CBI") || code.contains("BOLD") -> FontWeight.Bold
        else -> FontWeight.Normal
    }
}

/**
 * Resolves font style for preview matching AlbumEasy conventions (e.g. HI -> Italic, TI -> Italic).
 */
internal fun resolvePreviewFontStyle(familyCode: String?): FontStyle {
    val code = familyCode?.trim()?.uppercase() ?: ""
    return when {
        code in setOf("TI", "HI", "CI", "TBI", "HBI", "CBI") ||
            code.contains("ITALIC") || code.contains("OBLIQUE") -> FontStyle.Italic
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
@Suppress("CyclomaticComplexMethod")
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

    val titleTopOffset = page?.titleTopOffset ?: pageSet?.titleTopOffset ?: 6.0
    val titleSpacing = page?.titleSpacing ?: pageSet?.titleSpacing ?: 5.0
    val subtitleSpacing = page?.subtitleSpacing ?: pageSet?.subtitleSpacing ?: 3.0
    val sectionTitleSpacing = page?.sectionTitleSpacing ?: pageSet?.sectionTitleSpacing ?: 3.0
    val sectionIntroSpacing = page?.sectionIntroSpacing ?: pageSet?.sectionIntroSpacing ?: 3.0
    val sectionSummarySpacing = page?.sectionSummarySpacing ?: pageSet?.sectionSummarySpacing ?: 3.0
    val footnoteBottomOffset = page?.footnoteBottomOffset ?: pageSet?.footnoteBottomOffset ?: 2.0

    val effectiveHeader = resolveEffectiveHeader(pageSet, page, albumHeader)
    val effectiveTitle = resolveEffectiveTitle(pageSet, page, templateContent, titleTopOffset, titleSpacing)
    val effectiveSubtitle = resolveEffectiveSubtitle(pageSet, page, subtitleSpacing)
    val effectiveSectionTitle = resolveEffectiveSectionTitle(pageSet, page, sectionTitleSpacing)
    val effectiveFootnote = resolveEffectiveFootnote(pageSet, page, footnoteBottomOffset)
    val effectivePageFooter = resolveEffectivePageFooter(pageSet, page)

    return ResolvedPageLayout(
        pageWidthMm = width,
        pageHeightMm = height,
        leftMarginMm = left,
        rightMarginMm = right,
        topMarginMm = top,
        bottomMarginMm = bottom,
        hSpacingMm = hSpace,
        vSpacingMm = vSpace,
        albumHeader = effectiveHeader,
        pageTitle = effectiveTitle,
        pageSubtitle = effectiveSubtitle,
        pageSectionTitle = effectiveSectionTitle,
        pageSectionIntro = page?.sectionIntro?.takeIf { it.isNotBlank() },
        pageSectionSummary = page?.sectionSummary?.takeIf { it.isNotBlank() },
        pageFootnote = effectiveFootnote,
        pageFooter = effectivePageFooter,
        titleTopOffset = titleTopOffset,
        titleSpacing = titleSpacing,
        subtitleSpacing = subtitleSpacing,
        sectionTitleSpacing = sectionTitleSpacing,
        sectionIntroSpacing = sectionIntroSpacing,
        sectionSummarySpacing = sectionSummarySpacing,
        footnoteBottomOffset = footnoteBottomOffset,
        footerFontFamily = footerFont?.first ?: pageSet?.pageFont ?: "Helvetica",
        footerFontSizePt = footerFont?.second ?: 8.0,
        hasBorder = hasBorder,
    )
}

private fun resolveEffectiveHeader(
    pageSet: PageSetModel?,
    page: PageModel?,
    albumHeader: AlbumHeaderInfo?,
): AlbumHeaderInfo? {
    val pageHeader = page?.header
    val headerAlign = pageSet?.headerAlign ?: "C"
    if (pageHeader != null) {
        if (pageHeader.isBlank()) return null
        return AlbumHeaderInfo(
            text = pageHeader,
            fontFamily = pageSet?.headerFont ?: "Times",
            fontSizePt = pageSet?.headerFontSize ?: 10.0,
            alignment = headerAlign,
            padMm = 8.0,
        )
    }
    return albumHeader
        ?: pageSet?.header?.takeIf { it.isNotBlank() }?.let {
            AlbumHeaderInfo(
                text = it,
                fontFamily = pageSet.headerFont ?: "Times",
                fontSizePt = pageSet.headerFontSize ?: 10.0,
                alignment = headerAlign,
                padMm = 8.0,
            )
        }
}

private fun resolveEffectiveTitle(
    pageSet: PageSetModel?,
    page: PageModel?,
    templateContent: String?,
    titleTopOffset: Double,
    titleSpacing: Double,
): AlbumHeaderInfo? {
    val pageTitle = page?.title
    if (pageTitle != null) {
        if (pageTitle.isBlank()) return null
        return AlbumHeaderInfo(
            text = pageTitle,
            fontFamily = page.titleFontFamily ?: pageSet?.titleFont ?: "Times",
            fontSizePt = page.titleFontSize ?: pageSet?.titleFontSize ?: 20.0,
            alignment = "C",
            padMm = titleSpacing,
            topPadMm = titleTopOffset,
        )
    }
    return parseAlbumTitle(templateContent)
        ?: pageSet?.title?.takeIf { it.isNotBlank() }?.let {
            AlbumHeaderInfo(
                text = it,
                fontFamily = pageSet.titleFont ?: "Times",
                fontSizePt = pageSet.titleFontSize ?: 20.0,
                alignment = "C",
                padMm = titleSpacing,
                topPadMm = titleTopOffset,
            )
        }
}

private fun resolveEffectiveSubtitle(
    pageSet: PageSetModel?,
    page: PageModel?,
    subtitleSpacing: Double,
): AlbumHeaderInfo? {
    val pageSubtitle = page?.subtitle
    val effectiveText =
        if (pageSubtitle != null) {
            pageSubtitle.takeIf { it.isNotBlank() }
        } else {
            pageSet?.subtitle?.takeIf { it.isNotBlank() }
        } ?: return null

    return AlbumHeaderInfo(
        text = effectiveText,
        fontFamily = pageSet?.subtitleFont ?: "Times",
        fontSizePt = pageSet?.subtitleFontSize ?: 14.0,
        alignment = "C",
        padMm = subtitleSpacing,
    )
}

private fun resolveEffectiveSectionTitle(
    pageSet: PageSetModel?,
    page: PageModel?,
    sectionTitleSpacing: Double,
): AlbumHeaderInfo? {
    val effectiveText = page?.sectionTitle?.takeIf { it.isNotBlank() } ?: return null

    return AlbumHeaderInfo(
        text = effectiveText,
        fontFamily = pageSet?.sectionTitleFont ?: "Times",
        fontSizePt = pageSet?.sectionTitleFontSize ?: 12.0,
        alignment = "C",
        padMm = sectionTitleSpacing,
    )
}

private fun resolveEffectiveFootnote(
    pageSet: PageSetModel?,
    page: PageModel?,
    footnoteBottomOffset: Double,
): AlbumHeaderInfo? {
    val pageFootnote = page?.footnote
    val effectiveText =
        if (pageFootnote != null) {
            pageFootnote.takeIf { it.isNotBlank() }
        } else {
            pageSet?.footnote?.takeIf { it.isNotBlank() }
        } ?: return null

    return AlbumHeaderInfo(
        text = effectiveText,
        fontFamily = pageSet?.pageFont ?: "Helvetica",
        fontSizePt = 8.0,
        alignment = "C",
        padMm = footnoteBottomOffset,
    )
}

private fun resolveEffectivePageFooter(
    pageSet: PageSetModel?,
    page: PageModel?,
): AlbumHeaderInfo? {
    val pageFooter = page?.pageFooter
    val effectiveText =
        if (pageFooter != null) {
            pageFooter.takeIf { it.isNotBlank() }
        } else {
            pageSet?.pageFooter?.takeIf { it.isNotBlank() }
        } ?: return null

    val footerAlign = pageSet?.pageFooterAlign ?: "C"
    return AlbumHeaderInfo(
        text = effectiveText,
        fontFamily = pageSet?.pageFont ?: "Helvetica",
        fontSizePt = 8.0,
        alignment = footerAlign,
        padMm = 2.0,
    )
}

/**
 * Calculated overflow information for page preview.
 */
data class PageOverflowInfo(
    val hasOverflow: Boolean,
    val overflowMm: Double,
    val overflowingElementIds: Set<String>,
    val overflowingItemCount: Int,
    val maxContentBottomY: Double,
)

/**
 * Calculates whether elements exceed the printable vertical content height on the page.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
internal fun computePageOverflowInfo(
    pageSet: PageSetModel,
    page: PageModel?,
    layout: ResolvedPageLayout,
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
): PageOverflowInfo {
    val usableWidth = (layout.pageWidthMm - layout.leftMarginMm - layout.rightMarginMm).coerceAtLeast(10.0)
    val usableHeight = (layout.pageHeightMm - layout.topMarginMm - layout.bottomMarginMm).coerceAtLeast(10.0)
    val mountBorder = pageSet.mountBorderSize ?: 2.0
    val vSpacing = layout.vSpacingMm

    val fn = layout.pageFootnote
    val fnHeightMm =
        if (fn != null && fn.text.isNotBlank()) {
            val fnFontMm = fn.fontSizePt * 0.3528
            fnFontMm * 0.85 + layout.footnoteBottomOffset
        } else {
            0.0
        }
    val maxContentBottomY = (usableHeight - fnHeightMm).coerceAtLeast(0.0)

    var currentY = if (layout.hasBorder) 2.0 else 0.0

    if (layout.pageTitle != null && layout.pageTitle.text.isNotBlank()) {
        val pt = layout.pageTitle
        val titleFontMm = pt.fontSizePt * 0.3528
        val titleFactor = if (pt.fontSizePt >= 16.0) 0.90 else 0.85
        val titleHeightMm = titleFontMm * titleFactor
        currentY += pt.topPadMm + titleHeightMm + pt.padMm
    }

    if (layout.pageSubtitle != null && layout.pageSubtitle.text.isNotBlank()) {
        val ps = layout.pageSubtitle
        val subFontMm = ps.fontSizePt * 0.3528
        val subFactor = if (ps.fontSizePt >= 16.0) 0.90 else 0.85
        val subHeightMm = subFontMm * subFactor
        if (layout.pageTitle == null || layout.pageTitle.text.isBlank()) {
            currentY += ps.topPadMm
        }
        currentY += subHeightMm + ps.padMm
    }

    if (layout.pageSectionTitle != null && layout.pageSectionTitle.text.isNotBlank()) {
        val pst = layout.pageSectionTitle
        val secFontMm = pst.fontSizePt * 0.3528
        val secFactor = if (pst.fontSizePt >= 16.0) 0.90 else 0.85
        val secHeightMm = secFontMm * secFactor
        currentY += secHeightMm + pst.padMm
    }

    val defaultPageFontSize = page?.fontSize ?: pageSet.pageFontSize ?: 10.0
    if (layout.pageSectionIntro != null && layout.pageSectionIntro.isNotBlank()) {
        val introFontMm = defaultPageFontSize * 0.3528
        val borderInset = if (layout.hasBorder) 1.6 else 0.0
        val introWidthMm = (usableWidth - (2 * (layout.hSpacingMm + borderInset))).coerceAtLeast(10.0)
        val defaultPageFontFamily =
            page?.fontFamily?.takeIf { it.isNotBlank() } ?: pageSet.pageFont?.takeIf { it.isNotBlank() } ?: "Helvetica"
        val astFont =
            org.edranor.omnix.feature.reports.domain.dsl.DslFontValue.fromFamilyAndSize(defaultPageFontFamily, defaultPageFontSize)
                .resolveAgainst(
                    org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(family = defaultPageFontFamily, sizePt = defaultPageFontSize),
                )
        val wrappedLines =
            org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator.wrapTextToLines(
                layout.pageSectionIntro,
                introWidthMm,
                astFont,
            )
        val introLinesCount = wrappedLines.size.coerceAtLeast(1)
        val introHeightMm = introLinesCount * (introFontMm * 1.05)
        currentY += introHeightMm + layout.sectionIntroSpacing
    }

    val rows = mutableListOf<List<PageElementModel>>()
    var currentRow = mutableListOf<PageElementModel>()
    for (element in elements) {
        when (element.elementType) {
            PageElementType.LINE_BREAK -> {
                if (currentRow.isNotEmpty()) {
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
            }
            PageElementType.TEXT, PageElementType.PARAGRAPH, PageElementType.VSPACER -> {
                if (currentRow.isNotEmpty()) {
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                rows.add(listOf(element))
            }
            PageElementType.ITEM, PageElementType.SPACER, PageElementType.IMAGE -> {
                currentRow.add(element)
            }
        }
    }
    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }

    var lastRowWasText = false
    val overflowingElementIds = mutableSetOf<String>()
    var maxBottomY = currentY

    val defaultRowFontSize = page?.itemFontSize ?: pageSet.itemFontSize ?: 8.0
    val rowFontSizeMm = defaultRowFontSize * 0.3528
    val captionGapMm = 1.0
    val textBelowHeightMm = captionGapMm + rowFontSizeMm
    val showCat = page?.showCatalogCode ?: true
    val showYear = page?.showIssueYear ?: true

    for (row in rows) {
        if (row.isEmpty()) continue
        val firstType = row.first().elementType
        if (firstType == PageElementType.VSPACER) {
            val vSpace = row.first().height ?: row.first().width ?: 10.0
            if (currentY + vSpace > maxContentBottomY) {
                overflowingElementIds.add(row.first().id)
            }
            currentY += vSpace
            maxBottomY = maxOf(maxBottomY, currentY)
            lastRowWasText = false
            continue
        }
        if (firstType == PageElementType.TEXT || firstType == PageElementType.PARAGRAPH) {
            if (lastRowWasText) {
                currentY += vSpacing
            }
            lastRowWasText = true
            val elem = row.first()
            val elemFontSize = elem.fontSize ?: defaultPageFontSize
            val elemFontMm = elemFontSize * 0.3528
            val textH =
                if (firstType == PageElementType.PARAGRAPH) {
                    val borderInset = if (layout.hasBorder) 1.6 else 0.0
                    val paraWidth = (usableWidth - (2 * (layout.hSpacingMm + borderInset))).coerceAtLeast(10.0)
                    val fam = elem.fontFamily ?: page?.fontFamily ?: pageSet.pageFont ?: "Helvetica"
                    val astFont =
                        org.edranor.omnix.feature.reports.domain.dsl.DslFontValue.fromFamilyAndSize(fam, elemFontSize)
                            .resolveAgainst(org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(family = fam, sizePt = elemFontSize))
                    val lines =
                        org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator.wrapTextToLines(
                            elem.textContent ?: "",
                            paraWidth,
                            astFont,
                        )
                    lines.size.coerceAtLeast(1) * (elemFontMm * 1.05)
                } else {
                    elemFontMm * 0.85
                }
            if (currentY + textH > maxContentBottomY) {
                overflowingElementIds.add(elem.id)
            }
            currentY += textH
            maxBottomY = maxOf(maxBottomY, currentY)
            continue
        }

        lastRowWasText = false
        var rowMaxHeight = 0.0
        for (element in row) {
            var h = 0.0
            var hasTextBelow = false
            when (element.elementType) {
                PageElementType.ITEM -> {
                    val refId = element.referenceItemId
                    val item = itemDetails[refId]
                    val baseH = element.height ?: item?.details?.get("Height")?.toDoubleOrNull() ?: 30.0
                    h = baseH + (mountBorder * 2)
                    val catCode = if (showCat) item?.catalogCode else null
                    val year = if (showYear) (item?.issueYear ?: element.referenceYear) else null
                    hasTextBelow = !catCode.isNullOrBlank() || year != null
                }
                PageElementType.IMAGE -> {
                    val baseH = element.height ?: 20.0
                    val borderOffset = if (element.showBorder) (mountBorder * 2) else 0.0
                    h = baseH + borderOffset
                    hasTextBelow = !element.imageCaption.isNullOrBlank()
                }
                PageElementType.SPACER -> {
                    h = 10.0
                }
                else -> Unit
            }
            val effectiveH = h + if (hasTextBelow) textBelowHeightMm else 0.0
            if (effectiveH > rowMaxHeight) rowMaxHeight = effectiveH
        }

        val rowBottom = currentY + rowMaxHeight
        if (rowBottom > maxContentBottomY) {
            row.forEach { overflowingElementIds.add(it.id) }
        }
        currentY += rowMaxHeight + vSpacing
        maxBottomY = maxOf(maxBottomY, rowBottom)
    }

    if (layout.pageSectionSummary != null && layout.pageSectionSummary.isNotBlank()) {
        val summaryFontMm = defaultPageFontSize * 0.3528
        val borderInset = if (layout.hasBorder) 1.6 else 0.0
        val summaryWidthMm = (usableWidth - (2 * (layout.hSpacingMm + borderInset))).coerceAtLeast(10.0)
        val defaultPageFontFamily =
            page?.fontFamily?.takeIf { it.isNotBlank() } ?: pageSet.pageFont?.takeIf { it.isNotBlank() } ?: "Helvetica"
        val astFont =
            org.edranor.omnix.feature.reports.domain.dsl.DslFontValue.fromFamilyAndSize(defaultPageFontFamily, defaultPageFontSize)
                .resolveAgainst(
                    org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(family = defaultPageFontFamily, sizePt = defaultPageFontSize),
                )
        val wrappedLines =
            org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator.wrapTextToLines(
                layout.pageSectionSummary,
                summaryWidthMm,
                astFont,
            )
        val summaryHeightMm = wrappedLines.size.coerceAtLeast(1) * (summaryFontMm * 1.05)
        currentY += layout.sectionSummarySpacing + summaryHeightMm
        maxBottomY = maxOf(maxBottomY, currentY)
    }

    val hasOverflow = overflowingElementIds.isNotEmpty()
    val overflowMm = if (hasOverflow) (maxBottomY - maxContentBottomY).coerceAtLeast(0.0) else 0.0
    val overflowingItemCount = elements.count { it.id in overflowingElementIds && it.elementType == PageElementType.ITEM }

    return PageOverflowInfo(
        hasOverflow = hasOverflow,
        overflowMm = overflowMm,
        overflowingElementIds = overflowingElementIds,
        overflowingItemCount = overflowingItemCount,
        maxContentBottomY = maxContentBottomY,
    )
}

/**
 * Composable that displays an interactive or visual layout preview of a printable page.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun PageVisualPreview(
    pageSet: PageSetModel?,
    page: PageModel? = null,
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    itemOwnership: Map<String, ItemOwnershipInfo> = emptyMap(),
    progressModeEnabled: Boolean = false,
    showSpecimenPhotos: Boolean = true,
    showStampPhotos: Boolean = true,
    showLayoutIndicators: Boolean = false,
    onToggleProgressMode: (() -> Unit)? = null,
    onToggleShowSpecimenPhotos: (() -> Unit)? = null,
    onToggleShowStampPhotos: (() -> Unit)? = null,
    onViewItemDetail: ((String) -> Unit)? = null,
    onEdit: ((PageElementModel) -> Unit)? = null,
    onReorder: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onMoveToNewRow: ((elementId: String, targetRowIndex: Int) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    templateContent: String? = null,
    modifier: Modifier = Modifier,
    onParagraphTextLayout: ((TextLayoutResult) -> Unit)? = null,
    hoveredElementId: String? = null,
    onElementHover: ((String?) -> Unit)? = null,
    selectedElementId: String? = null,
    onSelectElement: ((String?) -> Unit)? = null,
    zoomScale: Float? = null,
    onMoveOverflowToNextPage: (() -> Unit)? = null,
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

    val isFit = zoomScale == null
    val bundledFonts = rememberBundledPreviewFontFamilies()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().padding(16.dp).testTag("page_visual_preview"),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        var draggingElementId by remember { mutableStateOf<String?>(null) }
        var dragOffset by remember { mutableStateOf(Offset.Zero) }
        var dragStartPointer by remember { mutableStateOf(Offset.Zero) }
        var activeInsertionSlot by remember { mutableStateOf<VisualPreviewSlot?>(null) }
        var activeNewRowSlot by remember { mutableStateOf<VisualPreviewNewRowSlot?>(null) }
        var activeRowInsertionSlot by remember { mutableStateOf<VisualPreviewRowSlot?>(null) }
        val itemBoundsMap = remember { mutableMapOf<String, Rect>() }
        val previewRowInfos = remember { mutableListOf<VisualPreviewRowInfo>() }
        val allRowLayoutInfos = remember { mutableListOf<VisualPreviewRowLayoutInfo>() }
        val overflowInfo =
            remember(pageSet, page, layout, elements, itemDetails) {
                computePageOverflowInfo(pageSet, page, layout, elements, itemDetails)
            }
        val pageRowSlots = remember { mutableListOf<VisualPreviewRowSlot>() }
        val pageRowCentersY = remember { mutableListOf<Double>() }

        if (overflowInfo.hasOverflow) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .background(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .zIndex(300f)
                        .testTag("preview_overflow_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    val overflowFormatted = (overflowInfo.overflowMm * 10).roundToInt() / 10.0
                    Text(
                        text = "Content exceeds page height by $overflowFormatted mm (${overflowInfo.overflowingItemCount} items overflowing)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Medium,
                    )
                    if (onMoveOverflowToNextPage != null) {
                        Box(
                            modifier =
                                Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = RoundedCornerShape(4.dp),
                                    )
                                    .clickable { onMoveOverflowToNextPage() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("preview_move_overflow_button"),
                        ) {
                            Text(
                                text = "Move to Next Page",
                                color = MaterialTheme.colorScheme.onError,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Calculate scale
        val viewportWidthDp = maxWidth
        val viewportHeightDp = maxHeight
        val availableWidth = viewportWidthDp.value
        val availableHeight = viewportHeightDp.value

        val scaleX = availableWidth.toDouble() / pageWidthMm
        val scaleY = availableHeight.toDouble() / pageHeightMm
        val fitScale = (minOf(scaleX, scaleY) * 0.95).coerceAtLeast(0.1)
        val fitScaleFloat = fitScale.toFloat()
        val scale = zoomScale?.let { it.toDouble() * DP_PER_MM_ACTUAL_SIZE } ?: fitScale
        val pxPerMm = with(density) { (1.0 * scale).dp.toPx() }

        val scaledWidthDp = (pageWidthMm * scale).dp
        val scaledHeightDp = (pageHeightMm * scale).dp

        val vScrollState = rememberScrollState()
        val hScrollState = rememberScrollState()

        val panModifier =
            if (!isFit) {
                Modifier
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            hScrollState.dispatchRawDelta(-dragAmount.x)
                            vScrollState.dispatchRawDelta(-dragAmount.y)
                        }
                    }
            } else {
                Modifier
            }

        val scrollModifier =
            if (!isFit) {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(vScrollState)
                    .horizontalScroll(hScrollState)
            } else {
                Modifier.fillMaxSize()
            }

        Box(
            modifier =
                scrollModifier
                    .then(panModifier)
                    .then(
                        if (onSelectElement != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelectElement(null) }
                        } else {
                            Modifier
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = viewportWidthDp, minHeight = viewportHeightDp)
                        .wrapContentSize(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(scaledWidthDp, scaledHeightDp)
                            .background(Color.White)
                            .border(1.dp, Color.LightGray)
                            .clipToBounds(),
                ) {
                    // Render ALBUM_PAGES_HEADER in top margin above border
                    if (layout.albumHeader != null && layout.albumHeader.text.isNotBlank()) {
                        val ah = layout.albumHeader
                        val albumHeaderFontMm = ah.fontSizePt * 0.3528
                        val albumHeaderFactor = if (ah.fontSizePt >= 16.0) 0.90 else 0.85
                        val albumHeaderHeightMm = albumHeaderFontMm * albumHeaderFactor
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
                                lineHeight = (albumHeaderHeightMm * scale).sp,
                                letterSpacing = 0.sp,
                                fontFamily = bundledFonts.resolve(ah.fontFamily),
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

                    // Render running page footer outside border below bottom margin
                    if (layout.pageFooter != null && layout.pageFooter.text.isNotBlank()) {
                        val pf = layout.pageFooter
                        val footerFontMm = pf.fontSizePt * 0.3528
                        val footerFactor = if (pf.fontSizePt >= 16.0) 0.90 else 0.85
                        val footerHeightMm = footerFontMm * footerFactor
                        val footerY = (topMargin + usableHeight + pf.padMm).coerceAtMost(pageHeightMm - footerHeightMm - 1.0)
                        Box(
                            modifier =
                                Modifier
                                    .offset(x = (leftMargin * scale).dp, y = (footerY * scale).dp)
                                    .width((usableWidth * scale).dp)
                                    .heightIn(min = (footerHeightMm * scale).dp),
                        ) {
                            val textAlign =
                                when (pf.alignment.uppercase()) {
                                    "L" -> TextAlign.Start
                                    "R" -> TextAlign.End
                                    else -> TextAlign.Center
                                }
                            Text(
                                text = pf.text,
                                fontSize = (footerFontMm * scale).sp,
                                lineHeight = (footerHeightMm * scale).sp,
                                letterSpacing = 0.sp,
                                fontFamily = bundledFonts.resolve(pf.fontFamily),
                                fontWeight = resolvePreviewFontWeight(pf.fontFamily),
                                fontStyle = resolvePreviewFontStyle(pf.fontFamily),
                                textAlign = textAlign,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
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
                        itemBoundsMap.clear()
                        previewRowInfos.clear()
                        allRowLayoutInfos.clear()
                        pageRowSlots.clear()
                        var currentY = if (layout.hasBorder) 2.0 else 0.0

                        // Render page title inside border at top of content area
                        if (layout.pageTitle != null && layout.pageTitle.text.isNotBlank()) {
                            val pt = layout.pageTitle
                            val titleFontMm = pt.fontSizePt * 0.3528
                            val titleFactor = if (pt.fontSizePt >= 16.0) 0.90 else 0.85
                            val titleHeightMm = titleFontMm * titleFactor
                            currentY += pt.topPadMm
                            val titleY = currentY
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = 0.dp, y = (titleY * scale).dp)
                                        .width((usableWidth * scale).dp)
                                        .heightIn(min = (titleHeightMm * scale).dp),
                            ) {
                                val textAlign =
                                    when (pt.alignment.uppercase()) {
                                        "L" -> TextAlign.Start
                                        "R" -> TextAlign.End
                                        else -> TextAlign.Center
                                    }
                                Text(
                                    text = pt.text,
                                    fontSize = (titleFontMm * scale).sp,
                                    lineHeight = (titleHeightMm * scale).sp,
                                    letterSpacing = 0.sp,
                                    fontFamily = bundledFonts.resolve(pt.fontFamily),
                                    fontWeight =
                                        resolvePreviewFontWeight(
                                            pt.fontFamily,
                                        ).let { if (it == FontWeight.Normal) FontWeight.Bold else it },
                                    fontStyle = resolvePreviewFontStyle(pt.fontFamily),
                                    textAlign = textAlign,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            currentY += titleHeightMm + pt.padMm
                        }

                        // Render page subtitle inside border below title
                        if (layout.pageSubtitle != null && layout.pageSubtitle.text.isNotBlank()) {
                            val ps = layout.pageSubtitle
                            val subFontMm = ps.fontSizePt * 0.3528
                            val subFactor = if (ps.fontSizePt >= 16.0) 0.90 else 0.85
                            val subHeightMm = subFontMm * subFactor
                            if (layout.pageTitle == null || layout.pageTitle.text.isBlank()) {
                                currentY += ps.topPadMm
                            }
                            val subY = currentY
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = 0.dp, y = (subY * scale).dp)
                                        .width((usableWidth * scale).dp)
                                        .heightIn(min = (subHeightMm * scale).dp),
                            ) {
                                val textAlign =
                                    when (ps.alignment.uppercase()) {
                                        "L" -> TextAlign.Start
                                        "R" -> TextAlign.End
                                        else -> TextAlign.Center
                                    }
                                Text(
                                    text = ps.text,
                                    fontSize = (subFontMm * scale).sp,
                                    lineHeight = (subHeightMm * scale).sp,
                                    letterSpacing = 0.sp,
                                    fontFamily = bundledFonts.resolve(ps.fontFamily),
                                    fontWeight = resolvePreviewFontWeight(ps.fontFamily),
                                    fontStyle = resolvePreviewFontStyle(ps.fontFamily),
                                    textAlign = textAlign,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            currentY += subHeightMm + ps.padMm
                        }

                        // Render page section title inside border below subtitle
                        if (layout.pageSectionTitle != null && layout.pageSectionTitle.text.isNotBlank()) {
                            val pst = layout.pageSectionTitle
                            val secFontMm = pst.fontSizePt * 0.3528
                            val secFactor = if (pst.fontSizePt >= 16.0) 0.90 else 0.85
                            val secHeightMm = secFontMm * secFactor
                            val secY = currentY
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = 0.dp, y = (secY * scale).dp)
                                        .width((usableWidth * scale).dp)
                                        .heightIn(min = (secHeightMm * scale).dp),
                            ) {
                                val textAlign =
                                    when (pst.alignment.uppercase()) {
                                        "L" -> TextAlign.Start
                                        "R" -> TextAlign.End
                                        else -> TextAlign.Center
                                    }
                                Text(
                                    text = pst.text,
                                    fontSize = (secFontMm * scale).sp,
                                    lineHeight = (secHeightMm * scale).sp,
                                    letterSpacing = 0.sp,
                                    fontFamily = bundledFonts.resolve(pst.fontFamily),
                                    fontWeight = resolvePreviewFontWeight(pst.fontFamily),
                                    fontStyle = resolvePreviewFontStyle(pst.fontFamily),
                                    textAlign = textAlign,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            currentY += secHeightMm + pst.padMm
                        }

                        val defaultRowFontFamily =
                            page?.itemFontFamily?.takeIf { it.isNotBlank() }
                                ?: pageSet.itemFont?.takeIf { it.isNotBlank() }
                                ?: "Helvetica"
                        val defaultRowFontSize = page?.itemFontSize ?: pageSet.itemFontSize ?: 8.0
                        val defaultPageFontFamily =
                            page?.fontFamily?.takeIf { it.isNotBlank() }
                                ?: pageSet.pageFont?.takeIf { it.isNotBlank() }
                                ?: "Helvetica"
                        val defaultPageFontSize = page?.fontSize ?: pageSet.pageFontSize ?: 10.0

                        // Render section intro paragraph inside border below section title
                        if (layout.pageSectionIntro != null && layout.pageSectionIntro.isNotBlank()) {
                            val introText = layout.pageSectionIntro
                            val introFontMm = defaultPageFontSize * 0.3528
                            val introLineHeightSp = (introFontMm * scale * 1.05).sp
                            val borderInset = if (layout.hasBorder) 1.6 else 0.0
                            val textLeftMm = hSpacing + borderInset
                            val introWidthMm = (usableWidth - (2 * (hSpacing + borderInset))).coerceAtLeast(10.0)
                            val astFont =
                                org.edranor.omnix.feature.reports.domain.dsl.DslFontValue
                                    .fromFamilyAndSize(defaultPageFontFamily, defaultPageFontSize)
                                    .resolveAgainst(
                                        org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(
                                            family = defaultPageFontFamily,
                                            sizePt = defaultPageFontSize,
                                        ),
                                    )
                            val wrappedIntroLines =
                                org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator
                                    .wrapTextToLines(introText, introWidthMm, astFont)
                            val introLinesCount = wrappedIntroLines.size.coerceAtLeast(1)
                            val introHeightMm = introLinesCount * (introFontMm * 1.05)
                            val introY = currentY
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = (textLeftMm * scale).dp, y = (introY * scale).dp)
                                        .width((introWidthMm * scale).dp)
                                        .heightIn(min = (introHeightMm * scale).dp),
                            ) {
                                Text(
                                    text = introText,
                                    fontSize = (introFontMm * scale).sp,
                                    lineHeight = introLineHeightSp,
                                    letterSpacing =
                                        resolvePreviewLetterSpacing(
                                            bundledFonts.resolve(defaultPageFontFamily),
                                            isParagraph = true,
                                        ),
                                    fontFamily = bundledFonts.resolve(defaultPageFontFamily),
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Justify,
                                    softWrap = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            currentY += introHeightMm + layout.sectionIntroSpacing
                        }

                        // Group elements into rows separated by LINE_BREAK or TEXT
                        val rows = mutableListOf<VisualPreviewRow>()
                        var currentRow = mutableListOf<PageElementModel>()
                        var currentAlignment = "FS"
                        var currentRowFontFamily = defaultRowFontFamily
                        var currentRowFontSize = defaultRowFontSize
                        var currentLineBreak: PageElementModel? = null

                        for (element in elements) {
                            when (element.elementType) {
                                PageElementType.LINE_BREAK -> {
                                    if (currentRow.isNotEmpty() || currentLineBreak != null) {
                                        rows.add(
                                            VisualPreviewRow(
                                                alignment = currentAlignment,
                                                elements = currentRow,
                                                fontFamily = currentRowFontFamily,
                                                fontSizePt = currentRowFontSize,
                                                lineBreakElement = currentLineBreak,
                                            ),
                                        )
                                        currentRow = mutableListOf()
                                    }
                                    currentAlignment = element.textAlignment?.code ?: "FS"
                                    currentRowFontFamily = element.fontFamily ?: defaultRowFontFamily
                                    currentRowFontSize = element.fontSize ?: defaultRowFontSize
                                    currentLineBreak = element
                                }
                                PageElementType.TEXT, PageElementType.PARAGRAPH -> {
                                    if (currentRow.isNotEmpty() || currentLineBreak != null) {
                                        rows.add(
                                            VisualPreviewRow(
                                                alignment = currentAlignment,
                                                elements = currentRow,
                                                fontFamily = currentRowFontFamily,
                                                fontSizePt = currentRowFontSize,
                                                lineBreakElement = currentLineBreak,
                                            ),
                                        )
                                        currentRow = mutableListOf()
                                        currentLineBreak = null
                                    }
                                    rows.add(
                                        VisualPreviewRow(
                                            alignment = element.elementType.name,
                                            elements = listOf(element),
                                            fontFamily = element.fontFamily ?: defaultPageFontFamily,
                                            fontSizePt = element.fontSize ?: defaultPageFontSize,
                                        ),
                                    )
                                }
                                PageElementType.VSPACER -> {
                                    if (currentRow.isNotEmpty() || currentLineBreak != null) {
                                        rows.add(
                                            VisualPreviewRow(
                                                alignment = currentAlignment,
                                                elements = currentRow,
                                                fontFamily = currentRowFontFamily,
                                                fontSizePt = currentRowFontSize,
                                                lineBreakElement = currentLineBreak,
                                            ),
                                        )
                                        currentRow = mutableListOf()
                                        currentLineBreak = null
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
                        if (currentRow.isNotEmpty() || currentLineBreak != null) {
                            rows.add(
                                VisualPreviewRow(
                                    alignment = currentAlignment,
                                    elements = currentRow,
                                    fontFamily = currentRowFontFamily,
                                    fontSizePt = currentRowFontSize,
                                    lineBreakElement = currentLineBreak,
                                ),
                            )
                        }

                        var lastRowWasText = false

                        val createRowDragModifier: (String) -> Modifier = { elemId ->
                            if (onReorder != null) {
                                Modifier.pointerInput(elemId) {
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            dragStartPointer = startOffset
                                            draggingElementId = elemId
                                            dragOffset = Offset.Zero
                                            activeRowInsertionSlot = null
                                            activeInsertionSlot = null
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount
                                            val startBounds = itemBoundsMap[elemId]
                                            if (startBounds != null && pxPerMm > 0f) {
                                                val pointerYPx = startBounds.top + dragStartPointer.y + dragOffset.y
                                                val pointerYMm = pointerYPx / pxPerMm
                                                activeRowInsertionSlot =
                                                    findRowInsertionSlot(
                                                        pointerYMm.toDouble(),
                                                        pageRowSlots,
                                                        pageRowCentersY,
                                                    )
                                            }
                                        },
                                        onDragEnd = {
                                            val fromId = draggingElementId
                                            val slot = activeRowInsertionSlot
                                            if (fromId != null && slot != null) {
                                                val fromIndex = elements.indexOfFirst { it.id == fromId }
                                                val desiredIndex = slot.desiredInsertIndexInElements
                                                val toIndex =
                                                    if (desiredIndex > fromIndex) desiredIndex - 1 else desiredIndex
                                                if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                                                    onReorder(fromIndex, toIndex)
                                                }
                                            }
                                            draggingElementId = null
                                            dragOffset = Offset.Zero
                                            activeRowInsertionSlot = null
                                        },
                                        onDragCancel = {
                                            draggingElementId = null
                                            dragOffset = Offset.Zero
                                            activeRowInsertionSlot = null
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            }
                        }

                        for (previewRow in rows) {
                            val row = previewRow.elements
                            if (row.isEmpty()) {
                                val emptyRowHeight = 0.0
                                val lb = previewRow.lineBreakElement
                                if (lb != null) {
                                    val elemIdx = elements.indexOfFirst { it.id == lb.id }
                                    if (elemIdx != -1) {
                                        allRowLayoutInfos.add(
                                            VisualPreviewRowLayoutInfo(
                                                yMm = currentY,
                                                heightMm = emptyRowHeight,
                                                firstElementIndexInElements = elemIdx,
                                                lastElementIndexInElements = elemIdx,
                                            ),
                                        )
                                    }
                                    val lbBounds =
                                        Rect(
                                            left = with(density) { 2.dp.toPx() },
                                            top = with(density) { (currentY * scale).dp.toPx() },
                                            right = with(density) { 26.dp.toPx() },
                                            bottom = with(density) { (currentY * scale).dp.toPx() + 24.dp.toPx() },
                                        )
                                    itemBoundsMap[lb.id] = lbBounds

                                    if (showLayoutIndicators) {
                                        VerticalLayoutIndicatorBadge(
                                            icon = Icons.Outlined.ArrowDownward,
                                            contentDescription = "Line Break (${lb.textAlignment?.code ?: "FS"})",
                                            yMm = currentY,
                                            scale = scale,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                                            isBeingDragged = draggingElementId == lb.id,
                                            dragOffset = dragOffset,
                                            dragModifier = createRowDragModifier(lb.id),
                                            onDoubleClick = onEdit?.let { edit -> { edit(lb) } },
                                            onClick = {
                                                if (selectedElementId == lb.id) {
                                                    onEdit?.invoke(lb)
                                                } else {
                                                    onSelectElement?.invoke(lb.id)
                                                }
                                            },
                                            testTag = "preview_linebreak_${lb.id}",
                                            isHovered = lb.id == hoveredElementId,
                                            isSelected = lb.id == selectedElementId,
                                            onHover = { isH -> onElementHover?.invoke(if (isH) lb.id else null) },
                                        )
                                    }
                                }
                                continue
                            }

                            val firstType = row.first().elementType
                            if (firstType == PageElementType.VSPACER) {
                                val vSpace = row.first().height ?: row.first().width ?: 10.0
                                val elem = row.first()
                                val elemIdx = elements.indexOfFirst { it.id == elem.id }
                                allRowLayoutInfos.add(
                                    VisualPreviewRowLayoutInfo(
                                        yMm = currentY,
                                        heightMm = vSpace,
                                        firstElementIndexInElements = elemIdx,
                                        lastElementIndexInElements = elemIdx,
                                    ),
                                )
                                val vSpacerBounds =
                                    Rect(
                                        left = with(density) { 2.dp.toPx() },
                                        top = with(density) { (currentY * scale).dp.toPx() },
                                        right = with(density) { 26.dp.toPx() },
                                        bottom = with(density) { ((currentY + vSpace) * scale).dp.toPx() },
                                    )
                                itemBoundsMap[elem.id] = vSpacerBounds

                                if (showLayoutIndicators) {
                                    VerticalLayoutIndicatorBadge(
                                        icon = Icons.Outlined.SwapVert,
                                        contentDescription = "Vertical Spacer: ${vSpace.toInt()}mm",
                                        yMm = currentY,
                                        scale = scale,
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f),
                                        isBeingDragged = draggingElementId == elem.id,
                                        dragOffset = dragOffset,
                                        dragModifier = createRowDragModifier(elem.id),
                                        onDoubleClick = onEdit?.let { edit -> { edit(elem) } },
                                        onClick = {
                                            if (selectedElementId == elem.id) {
                                                onEdit?.invoke(elem)
                                            } else {
                                                onSelectElement?.invoke(elem.id)
                                            }
                                        },
                                        testTag = "preview_vspacer_${elem.id}",
                                        isHovered = elem.id == hoveredElementId,
                                        isSelected = elem.id == selectedElementId,
                                        onHover = { isH -> onElementHover?.invoke(if (isH) elem.id else null) },
                                    )
                                }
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
                                val fontCode = element.fontFamily ?: defaultPageFontFamily

                                val fontSizePt = element.fontSize ?: defaultPageFontSize
                                val fontSizeMm = fontSizePt * 0.3528
                                val fontSizeSp = (fontSizeMm * scale).sp
                                val lineSpacingFactor = if (isParagraph) 1.05 else 1.0
                                val lineHeightSp = (fontSizeMm * scale * lineSpacingFactor).sp

                                val padding = if (isParagraph) (element.padding ?: 0.0) else 0.0
                                val rightPadding = if (isParagraph) (element.rightPadding ?: padding) else 0.0
                                // Default AlbumEasy border inset: outer width (0.5) + inner width (0.1) + padding (1.0) = 1.6 mm
                                val borderInset = if (layout.hasBorder) 1.6 else 0.0
                                val textLeftMm = hSpacing + padding + borderInset
                                val totalRowWidthMm =
                                    (usableWidth - (2 * (hSpacing + borderInset)) - padding - rightPadding).coerceAtLeast(
                                        10.0,
                                    )

                                val hasInlineImage = isParagraph && element.hasInlineImage
                                val imageW = if (hasInlineImage) (element.width ?: 40.0) else 0.0
                                val imageH = if (hasInlineImage) (element.height ?: 40.0) else 0.0
                                val isImageRight = element.isImageOnRight
                                val gapMm = if (hasInlineImage) 5.0 else 0.0
                                val textWidthMm =
                                    if (hasInlineImage) {
                                        (totalRowWidthMm - imageW - gapMm).coerceAtLeast(10.0)
                                    } else {
                                        totalRowWidthMm
                                    }

                                // Account for wrapped lines across text width using OmnixPageLayoutCalculator
                                val astFont =
                                    org.edranor.omnix.feature.reports.domain.dsl.DslFontValue
                                        .fromFamilyAndSize(fontCode, fontSizePt)
                                        .resolveAgainst(
                                            org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(
                                                family = fontCode,
                                                sizePt = fontSizePt,
                                            ),
                                        )

                                val lines =
                                    if (isParagraph) {
                                        textStr.split(Regex("(?:\r?\n){2,}|\\\\n")).map { para ->
                                            para.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
                                        }
                                    } else {
                                        textStr.split('\n')
                                    }

                                val wrappedParagraphLines =
                                    if (isParagraph) {
                                        org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator
                                            .wrapTextToLines(textStr, textWidthMm, astFont)
                                    } else {
                                        emptyList()
                                    }

                                val totalEstimatedLines =
                                    if (isParagraph) {
                                        wrappedParagraphLines.size.coerceAtLeast(1)
                                    } else {
                                        lines.size.coerceAtLeast(1)
                                    }
                                val singleLineFactor = if (fontSizePt >= 16.0) 0.90 else 0.85
                                val effectiveFactor = if (isParagraph) lineSpacingFactor else singleLineFactor
                                val calculatedHeightMm = totalEstimatedLines * (fontSizeMm * effectiveFactor)
                                val textHeightMm = maxOf(calculatedHeightMm, fontSizeMm * effectiveFactor)

                                val captionExtraMm =
                                    if (hasInlineImage && !element.imageCaption.isNullOrBlank()) {
                                        fontSizeMm + 2.0
                                    } else {
                                        0.0
                                    }
                                val totalImageHeightMm = if (hasInlineImage) (imageH + captionExtraMm) else 0.0
                                val effectiveContentHeightMm =
                                    if (hasInlineImage) maxOf(textHeightMm, totalImageHeightMm) else textHeightMm

                                val postSpacing = element.vspace ?: 0.0
                                val totalRowHeightMm = effectiveContentHeightMm + postSpacing
                                val elemIdx = elements.indexOfFirst { it.id == element.id }

                                allRowLayoutInfos.add(
                                    VisualPreviewRowLayoutInfo(
                                        yMm = currentY,
                                        heightMm = totalRowHeightMm,
                                        firstElementIndexInElements = elemIdx,
                                        lastElementIndexInElements = elemIdx,
                                    ),
                                )

                                val rowBounds =
                                    Rect(
                                        left = with(density) { (textLeftMm * scale).dp.toPx() },
                                        top = with(density) { (currentY * scale).dp.toPx() },
                                        right = with(density) { ((textLeftMm + totalRowWidthMm) * scale).dp.toPx() },
                                        bottom = with(density) { ((currentY + effectiveContentHeightMm) * scale).dp.toPx() },
                                    )
                                itemBoundsMap[element.id] = rowBounds

                                val isBeingDragged = draggingElementId == element.id
                                val dragTransformModifier =
                                    if (isBeingDragged) {
                                        Modifier
                                            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                                            .zIndex(100f)
                                            .alpha(0.85f)
                                    } else {
                                        Modifier
                                    }

                                val isElementHovered = element.id == hoveredElementId
                                val isElementSelected = element.id == selectedElementId
                                val highlightModifier =
                                    if (isBeingDragged) {
                                        Modifier
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                                RoundedCornerShape(4.dp),
                                            )
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                    } else if (isElementSelected) {
                                        Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                            .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                    } else if (isElementHovered) {
                                        Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                    } else {
                                        Modifier
                                    }

                                val rowDragModifier = createRowDragModifier(element.id)

                                val rowHoverModifier =
                                    if (onReorder != null || onEdit != null || onSelectElement != null) {
                                        Modifier.pointerHoverIcon(PointerIcon.Hand)
                                    } else {
                                        Modifier
                                    }

                                val rowHoverTrackingModifier =
                                    if (onElementHover != null) {
                                        Modifier
                                            .onPointerEvent(PointerEventType.Enter) { onElementHover(element.id) }
                                            .onPointerEvent(PointerEventType.Exit) { onElementHover(null) }
                                    } else {
                                        Modifier
                                    }

                                val rowClickModifier =
                                    if (onEdit != null || onSelectElement != null) {
                                        Modifier.combinedClickable(
                                            onDoubleClick = onEdit?.let { edit -> { edit(element) } },
                                            onClick = {
                                                if (selectedElementId == element.id) {
                                                    onEdit?.invoke(element)
                                                } else {
                                                    onSelectElement?.invoke(element.id)
                                                }
                                            },
                                        )
                                    } else {
                                        Modifier
                                    }

                                val (boxAlignment, textAlignment) =
                                    resolveElementTextAlignment(element.textAlignment, isParagraph)

                                val resolvedFontFamily = bundledFonts.resolve(fontCode)
                                val resolvedFontWeight = resolvePreviewFontWeight(fontCode)
                                val resolvedFontStyle = resolvePreviewFontStyle(fontCode)
                                val tagPrefix = if (isParagraph) "preview_paragraph_" else "preview_text_"
                                val textBorderModifier =
                                    if (element.showBorder) {
                                        Modifier
                                            .border(
                                                width = (0.3 * scale).dp.coerceAtLeast(1.dp),
                                                color = Color.Black,
                                                shape = RectangleShape,
                                            )
                                            .padding((1.0 * scale).dp)
                                    } else {
                                        Modifier
                                    }
                                val paragraphLetterSpacing =
                                    if (isParagraph && resolvePreviewFontFamily(fontCode) == FontFamily.Serif) {
                                        (-0.003).em
                                    } else {
                                        0.sp
                                    }

                                @Composable
                                fun ParagraphTextContent(textColWidthMm: Double) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width((textColWidthMm * scale).dp)
                                                .heightIn(min = (textHeightMm * scale).dp)
                                                .then(textBorderModifier),
                                    ) {
                                        Text(
                                            text = if (isParagraph) lines.joinToString("\n\n") else textStr,
                                            fontSize = fontSizeSp,
                                            lineHeight = lineHeightSp,
                                            letterSpacing = paragraphLetterSpacing,
                                            fontFamily = resolvedFontFamily,
                                            fontWeight = resolvedFontWeight,
                                            fontStyle = resolvedFontStyle,
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth().align(boxAlignment),
                                            onTextLayout = if (isParagraph) onParagraphTextLayout else null,
                                        )
                                    }
                                }

                                if (hasInlineImage) {
                                    val imgPath = element.imagePath ?: ""
                                    val hasBorder = element.showBorder
                                    val mountColor = pageSet.mountColor ?: "Black"
                                    val hasImage = imgPath.isNotBlank()
                                    val imgBgColor =
                                        if (hasImage && hasBorder) {
                                            when {
                                                mountColor.equals("Black", ignoreCase = true) -> Color.Black
                                                mountColor.equals("White", ignoreCase = true) -> Color.White
                                                else -> Color.Transparent
                                            }
                                        } else {
                                            Color.Transparent
                                        }
                                    val imgBorderColor = Color.Black

                                    @Composable
                                    fun InlineImageBox() {
                                        Column(
                                            modifier = Modifier.width((imageW * scale).dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size((imageW * scale).dp, (imageH * scale).dp)
                                                        .then(
                                                            if (hasBorder) {
                                                                Modifier.background(imgBgColor).border(0.5.dp, imgBorderColor)
                                                            } else {
                                                                Modifier
                                                            },
                                                        ),
                                                contentAlignment = Alignment.Center,
                                            ) {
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
                                                        androidx.compose.foundation.Image(
                                                            bitmap = bitmap,
                                                            contentDescription = element.imageCaption,
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Fit,
                                                        )
                                                    }
                                                } else if (imgPath.isNotBlank()) {
                                                    val painterResource = asyncPainterResource(data = "file://$imgPath")
                                                    KamelImage(
                                                        resource = painterResource,
                                                        contentDescription = element.imageCaption,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Fit,
                                                    )
                                                }
                                            }
                                            val imageCaption = element.imageCaption
                                            if (!imageCaption.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height((1.5 * scale).dp))
                                                Text(
                                                    text = imageCaption,
                                                    fontSize = (fontSizeMm * scale * 0.85).sp,
                                                    fontFamily = resolvedFontFamily,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier =
                                            Modifier
                                                .offset(x = (textLeftMm * scale).dp, y = (currentY * scale).dp)
                                                .then(dragTransformModifier)
                                                .width((totalRowWidthMm * scale).dp)
                                                .then(highlightModifier)
                                                .then(rowHoverModifier)
                                                .then(rowHoverTrackingModifier)
                                                .then(rowClickModifier)
                                                .then(rowDragModifier)
                                                .testTag("$tagPrefix${element.id}"),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        if (!isImageRight) {
                                            InlineImageBox()
                                            Spacer(modifier = Modifier.width((gapMm * scale).dp))
                                            ParagraphTextContent(textWidthMm)
                                        } else {
                                            ParagraphTextContent(textWidthMm)
                                            Spacer(modifier = Modifier.width((gapMm * scale).dp))
                                            InlineImageBox()
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier =
                                            Modifier
                                                .offset(x = (textLeftMm * scale).dp, y = (currentY * scale).dp)
                                                .then(dragTransformModifier)
                                                .width((textWidthMm * scale).dp)
                                                .heightIn(min = (textHeightMm * scale).dp)
                                                .then(highlightModifier)
                                                .then(rowHoverModifier)
                                                .then(rowHoverTrackingModifier)
                                                .then(rowClickModifier)
                                                .then(rowDragModifier)
                                                .testTag("$tagPrefix${element.id}"),
                                    ) {
                                        ParagraphTextContent(textWidthMm)
                                    }
                                }

                                currentY += effectiveContentHeightMm + postSpacing
                            } else {
                                // It's a row of ITEMS, IMAGES, and SPACERS
                                if (lastRowWasText) {
                                    currentY += vSpacing
                                    lastRowWasText = false
                                }
                                if (showLayoutIndicators && previewRow.lineBreakElement != null) {
                                    val lb = previewRow.lineBreakElement
                                    val lbBounds =
                                        Rect(
                                            left = with(density) { 2.dp.toPx() },
                                            top = with(density) { (currentY * scale).dp.toPx() },
                                            right = with(density) { 26.dp.toPx() },
                                            bottom = with(density) { (currentY * scale).dp.toPx() + 24.dp.toPx() },
                                        )
                                    itemBoundsMap[lb.id] = lbBounds

                                    VerticalLayoutIndicatorBadge(
                                        icon = Icons.Outlined.ArrowDownward,
                                        contentDescription = "Line Break (${lb.textAlignment?.code ?: "FS"})",
                                        yMm = currentY,
                                        scale = scale,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                                        isBeingDragged = draggingElementId == lb.id,
                                        dragOffset = dragOffset,
                                        dragModifier = createRowDragModifier(lb.id),
                                        onDoubleClick = onEdit?.let { edit -> { edit(lb) } },
                                        onClick = {
                                            if (selectedElementId == lb.id) {
                                                onEdit?.invoke(lb)
                                            } else {
                                                onSelectElement?.invoke(lb.id)
                                            }
                                        },
                                        testTag = "preview_linebreak_${lb.id}",
                                        isHovered = lb.id == hoveredElementId,
                                        isSelected = lb.id == selectedElementId,
                                        onHover = { isH -> onElementHover?.invoke(if (isH) lb.id else null) },
                                    )
                                }
                                val alignment = previewRow.alignment
                                val rowFontFamily = previewRow.fontFamily
                                val rowFontSizePt = previewRow.fontSizePt
                                val rowFontSizeMm = rowFontSizePt * 0.3528
                                val captionGapMm = 1.4
                                val textBelowHeightMm = rowFontSizeMm + captionGapMm

                                val mountColor = pageSet.mountColor ?: "Black"

                                var rowMaxHeight = 0.0
                                val itemDimensions =
                                    row.map { element ->
                                        var w = 0.0
                                        var h = 0.0
                                        var hasTextBelow = false
                                        when (element.elementType) {
                                            PageElementType.ITEM -> {
                                                val item = itemDetails[element.referenceItemId]
                                                var baseW = element.width ?: item?.details?.get("Width")?.toDoubleOrNull() ?: 25.0
                                                var baseH = element.height ?: item?.details?.get("Height")?.toDoubleOrNull() ?: 30.0
                                                if (item != null) {
                                                    val sizeStr =
                                                        item.details["Size"]
                                                            ?: item.details["Format"]
                                                    if (sizeStr != null) {
                                                        val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
                                                        val match = regex.find(sizeStr)
                                                        if (match != null) {
                                                            if (element.width == null && item.details["Width"] == null) {
                                                                baseW = match.groupValues[1].toDoubleOrNull() ?: baseW
                                                            }
                                                            if (element.height == null && item.details["Height"] == null) {
                                                                baseH = match.groupValues[2].toDoubleOrNull() ?: baseH
                                                            }
                                                        }
                                                    }
                                                }
                                                w = baseW + (mountBorder * 2)
                                                h = baseH + (mountBorder * 2)
                                                val showCat = page?.showCatalogCode ?: true
                                                val showYear = page?.showIssueYear ?: true
                                                val catCode = if (showCat) item?.catalogCode else null
                                                val year = if (showYear) (item?.issueYear ?: element.referenceYear) else null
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
                                                val configuredW = element.width ?: 10.0
                                                w =
                                                    if (configuredW < 0) {
                                                        if (showLayoutIndicators) 12.0 else 0.0
                                                    } else {
                                                        configuredW
                                                    }
                                                if (showLayoutIndicators) {
                                                    h = 10.0
                                                }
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
                                    "ES", "JS" -> {
                                        gap = if (row.size > 1) totalGapSpace / gapsCount else 0.0
                                        if (row.size == 1) currentX = (usableWidth - totalItemsWidth) / 2.0
                                    }
                                    "LS" -> {
                                        gap = hSpacing
                                        currentX = 0.0
                                    }
                                    "RS" -> {
                                        gap = hSpacing
                                        val actualItemsWidth = totalItemsWidth + (if (row.size > 1) (row.size - 1) * gap else 0.0)
                                        currentX = (usableWidth - actualItemsWidth).coerceAtLeast(0.0)
                                    }
                                    else -> {
                                        gap = hSpacing
                                        val actualItemsWidth = totalItemsWidth + (if (row.size > 1) (row.size - 1) * gap else 0.0)
                                        currentX = (usableWidth - actualItemsWidth) / 2.0
                                        if (currentX < 0) currentX = 0.0
                                    }
                                }

                                val rowSlots = mutableListOf<VisualPreviewSlot>()
                                val elementCentersX = mutableListOf<Double>()
                                var slotCalcX = currentX
                                row.forEachIndexed { index, element ->
                                    val (w, _) = itemDimensions[index]
                                    val centerX = slotCalcX + (w / 2.0)
                                    elementCentersX.add(centerX)

                                    val elemIdx = elements.indexOfFirst { it.id == element.id }
                                    if (index == 0) {
                                        val slotXMm = (slotCalcX - (gap / 2.0)).coerceAtLeast(1.0)
                                        rowSlots.add(
                                            VisualPreviewSlot(
                                                desiredInsertIndexInElements = elemIdx,
                                                indicatorXMm = slotXMm,
                                                indicatorYMm = currentY,
                                                indicatorHeightMm = rowMaxHeight,
                                            ),
                                        )
                                    }

                                    val nextElem = row.getOrNull(index + 1)
                                    val slotDesiredIdx =
                                        if (nextElem != null) {
                                            elements.indexOfFirst { it.id == nextElem.id }
                                        } else {
                                            elemIdx + 1
                                        }
                                    val slotXMm =
                                        if (nextElem != null) {
                                            slotCalcX + w + (gap / 2.0)
                                        } else {
                                            (slotCalcX + w + (gap / 2.0)).coerceAtMost(usableWidth - 1.0)
                                        }
                                    rowSlots.add(
                                        VisualPreviewSlot(
                                            desiredInsertIndexInElements = slotDesiredIdx,
                                            indicatorXMm = slotXMm,
                                            indicatorYMm = currentY,
                                            indicatorHeightMm = rowMaxHeight,
                                        ),
                                    )

                                    slotCalcX += w + gap
                                }

                                if (row.isNotEmpty()) {
                                    previewRowInfos.add(
                                        VisualPreviewRowInfo(
                                            yMm = currentY,
                                            heightMm = rowMaxHeight,
                                            elementCentersX = elementCentersX,
                                            slots = rowSlots,
                                        ),
                                    )
                                    val firstElem = row.first()
                                    val lastElem = row.last()
                                    val firstIdx = elements.indexOfFirst { it.id == firstElem.id }
                                    val lastIdx = elements.indexOfFirst { it.id == lastElem.id }
                                    val rowStartIdx =
                                        if (firstIdx > 0 && elements[firstIdx - 1].elementType == PageElementType.LINE_BREAK) {
                                            firstIdx - 1
                                        } else {
                                            firstIdx
                                        }
                                    allRowLayoutInfos.add(
                                        VisualPreviewRowLayoutInfo(
                                            yMm = currentY,
                                            heightMm = rowMaxHeight,
                                            firstElementIndexInElements = rowStartIdx,
                                            lastElementIndexInElements = lastIdx,
                                        ),
                                    )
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

                                        val isElementOverflowing = element.id in overflowInfo.overflowingElementIds
                                        val canRenderImage =
                                            showStampPhotos &&
                                                !effectiveImagePath.isNullOrBlank() &&
                                                (onLoadImageBlob != null || !effectiveImagePath.startsWith("db://image/"))
                                        val mountBgColor =
                                            when {
                                                isMissing -> Color.Transparent
                                                canRenderImage -> {
                                                    when {
                                                        mountColor.equals("Black", ignoreCase = true) -> Color.Black
                                                        mountColor.equals("White", ignoreCase = true) -> Color.White
                                                        else -> Color.Transparent
                                                    }
                                                }
                                                else -> Color.Transparent
                                            }
                                        val mountBorderColor =
                                            when {
                                                isElementOverflowing -> Color.Red
                                                isMissing -> Color.Gray
                                                else -> Color.Black
                                            }

                                        val isBeingDragged = draggingElementId == element.id

                                        val dragTransformModifier =
                                            if (isBeingDragged) {
                                                Modifier
                                                    .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                                                    .zIndex(100f)
                                                    .alpha(0.85f)
                                            } else {
                                                Modifier
                                            }

                                        val isElementHovered = element.id == hoveredElementId
                                        val isElementSelected = element.id == selectedElementId
                                        val highlightModifier =
                                            if (isBeingDragged || isElementSelected || isElementHovered) {
                                                val primaryColor = MaterialTheme.colorScheme.primary
                                                Modifier.drawWithContent {
                                                    drawContent()
                                                    val strokeWidth =
                                                        if (isElementSelected) {
                                                            2.5.dp.toPx()
                                                        } else if (isBeingDragged) {
                                                            2.dp.toPx()
                                                        } else {
                                                            1.5.dp.toPx()
                                                        }
                                                    val gap = 2.dp.toPx()
                                                    val halfStroke = strokeWidth / 2f
                                                    val offset = gap + halfStroke
                                                    drawRect(
                                                        color =
                                                            if (isElementSelected || isBeingDragged) {
                                                                primaryColor
                                                            } else {
                                                                primaryColor.copy(
                                                                    alpha = 0.7f,
                                                                )
                                                            },
                                                        topLeft = Offset(-offset, -offset),
                                                        size = Size(size.width + offset * 2f, size.height + offset * 2f),
                                                        style = Stroke(width = strokeWidth),
                                                    )
                                                }
                                            } else if (isElementOverflowing) {
                                                Modifier.drawWithContent {
                                                    drawContent()
                                                    val strokeWidth = 1.5.dp.toPx()
                                                    val gap = 2.dp.toPx()
                                                    val halfStroke = strokeWidth / 2f
                                                    val offset = gap + halfStroke
                                                    drawRect(
                                                        color = Color.Red.copy(alpha = 0.85f),
                                                        topLeft = Offset(-offset, -offset),
                                                        size = Size(size.width + offset * 2f, size.height + offset * 2f),
                                                        style = Stroke(width = strokeWidth),
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }

                                        val itemHoverTrackingModifier =
                                            if (onElementHover != null) {
                                                Modifier
                                                    .onPointerEvent(PointerEventType.Enter) { onElementHover(element.id) }
                                                    .onPointerEvent(PointerEventType.Exit) { onElementHover(null) }
                                            } else {
                                                Modifier
                                            }

                                        val itemDragModifier =
                                            if (onReorder != null || onMoveToNewRow != null) {
                                                Modifier.pointerInput(element.id) {
                                                    detectDragGestures(
                                                        onDragStart = { startOffset ->
                                                            dragStartPointer = startOffset
                                                            draggingElementId = element.id
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffset += dragAmount
                                                            val startBounds = itemBoundsMap[element.id]
                                                            if (startBounds != null && pxPerMm > 0f) {
                                                                val pointerXPx = startBounds.left + dragStartPointer.x + dragOffset.x
                                                                val pointerYPx = startBounds.top + dragStartPointer.y + dragOffset.y
                                                                val pointerXMm = pointerXPx / pxPerMm
                                                                val pointerYMm = pointerYPx / pxPerMm

                                                                val matchingItemRow =
                                                                    previewRowInfos.find { rowInfo ->
                                                                        val rowTop = rowInfo.yMm + (rowInfo.heightMm * 0.15)
                                                                        val rowBottom = rowInfo.yMm + (rowInfo.heightMm * 0.85)
                                                                        pointerYMm >= rowTop && pointerYMm <= rowBottom
                                                                    }

                                                                if (matchingItemRow != null) {
                                                                    activeNewRowSlot = null
                                                                    activeInsertionSlot =
                                                                        findInsertionSlot(
                                                                            pointerXMm.toDouble(),
                                                                            pointerYMm.toDouble(),
                                                                            listOf(matchingItemRow),
                                                                        )
                                                                } else {
                                                                    activeInsertionSlot = null
                                                                    activeNewRowSlot =
                                                                        findNewRowSlot(
                                                                            pointerYMm.toDouble(),
                                                                            allRowLayoutInfos,
                                                                            usableHeight,
                                                                        )
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val fromId = draggingElementId
                                                            val inRowSlot = activeInsertionSlot
                                                            val newRowSlot = activeNewRowSlot
                                                            if (fromId != null) {
                                                                if (inRowSlot != null && onReorder != null) {
                                                                    val fromIndex = elements.indexOfFirst { it.id == fromId }
                                                                    val desiredIndex = inRowSlot.desiredInsertIndexInElements
                                                                    val toIndex =
                                                                        if (desiredIndex > fromIndex) desiredIndex - 1 else desiredIndex
                                                                    if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                                                                        onReorder(fromIndex, toIndex)
                                                                    }
                                                                } else if (newRowSlot != null && onMoveToNewRow != null) {
                                                                    onMoveToNewRow(fromId, newRowSlot.targetRowIndex)
                                                                }
                                                            }
                                                            draggingElementId = null
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                        onDragCancel = {
                                                            draggingElementId = null
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }

                                        val canViewDetail = refId != null && onViewItemDetail != null
                                        val hasItemClickAction = canViewDetail || onSelectElement != null || onEdit != null
                                        val itemClickModifier =
                                            if (hasItemClickAction) {
                                                Modifier
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .combinedClickable(
                                                        onDoubleClick = {
                                                            if (refId != null && onViewItemDetail != null) {
                                                                onViewItemDetail(refId)
                                                            } else {
                                                                onEdit?.invoke(element)
                                                            }
                                                        },
                                                        onClick = {
                                                            if (selectedElementId == element.id) {
                                                                if (refId != null && onViewItemDetail != null) {
                                                                    onViewItemDetail(refId)
                                                                } else {
                                                                    onEdit?.invoke(element)
                                                                }
                                                            } else {
                                                                onSelectElement?.invoke(element.id)
                                                            }
                                                        },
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
                                                    .then(itemHoverTrackingModifier)
                                                    .then(itemDragModifier)
                                                    .testTag("preview_item_${element.id}"),
                                        ) {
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
                                            val stampTitle = item?.title ?: element.referenceTitle
                                            val boxText =
                                                buildString {
                                                    if (!fv.isNullOrBlank()) append(fv)
                                                    if (wrappedColors.isNotBlank()) {
                                                        if (isNotEmpty()) append("\n\n")
                                                        append(wrappedColors)
                                                    }
                                                    if (isEmpty() && !stampTitle.isNullOrBlank()) {
                                                        val wrappedTitle =
                                                            wrapBoxText(
                                                                text = stampTitle,
                                                                boxWidthMm = w,
                                                                fontSizePt = rowFontSizePt,
                                                                minMarginMm = 2.5,
                                                                newline = "\n",
                                                            )
                                                        append(wrappedTitle)
                                                    }
                                                    if (isEmpty()) append(textStr)
                                                }
                                            val textColor =
                                                when {
                                                    isMissing -> Color.Gray
                                                    canRenderImage && mountColor.equals("Black", ignoreCase = true) -> Color.White
                                                    else -> Color.DarkGray
                                                }

                                            val renderMountBoxText = @Composable {
                                                Text(
                                                    text = boxText,
                                                    fontSize = (rowFontSizeMm * scale).sp,
                                                    lineHeight = (rowFontSizeMm * scale * 1.15).sp,
                                                    letterSpacing = 0.sp,
                                                    fontFamily = bundledFonts.resolve(rowFontFamily),
                                                    color = textColor,
                                                    textAlign = TextAlign.Center,
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.Center)
                                                            .padding(((mountBorder + 2.0) * scale).dp),
                                                    softWrap = true,
                                                )
                                            }

                                            val displayItem =
                                                item ?: ReferenceItemModel(
                                                    id = refId ?: element.id,
                                                    title = stampTitle ?: "",
                                                    catalogCode = element.referenceItemId,
                                                    primaryImage = effectiveImagePath,
                                                )

                                            if (canRenderImage) {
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
                                                    item = displayItem,
                                                    imagePath = effectiveImagePath,
                                                    colorFilter = colorFilter,
                                                    backgroundColor = Color.Transparent,
                                                    modifier = imageModifier,
                                                    onLoadImageBlob = onLoadImageBlob,
                                                    enableHoverZoom = false,
                                                    enableLightbox = false,
                                                    placeholder = renderMountBoxText,
                                                    onImageClick = {
                                                        if (selectedElementId == element.id) {
                                                            if (refId != null && onViewItemDetail != null) {
                                                                onViewItemDetail(refId)
                                                            } else {
                                                                onEdit?.invoke(element)
                                                            }
                                                        } else {
                                                            onSelectElement?.invoke(element.id)
                                                        }
                                                    },
                                                    onDoubleClick =
                                                        if (refId != null && onViewItemDetail != null) {
                                                            { onViewItemDetail(refId) }
                                                        } else {
                                                            onEdit?.let { edit -> { edit(element) } }
                                                        },
                                                )
                                            } else {
                                                renderMountBoxText()
                                            }

                                            if (isElementHovered || isBeingDragged || isElementSelected) {
                                                val tintColor = MaterialTheme.colorScheme.primary
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                if (isElementSelected) {
                                                                    tintColor.copy(alpha = 0.22f)
                                                                } else {
                                                                    tintColor.copy(alpha = 0.15f)
                                                                },
                                                            ),
                                                )
                                            }

                                            if (isElementOverflowing) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(2.dp)
                                                            .background(Color.Red, RoundedCornerShape(3.dp))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                            .testTag("preview_overflowing_item_${element.id}"),
                                                ) {
                                                    Text(
                                                        text = "!",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }

                                        val showCat = page?.showCatalogCode ?: true
                                        val showYear = page?.showIssueYear ?: true
                                        val catCode = if (showCat) item?.catalogCode else null
                                        val yearStr = if (showYear) (item?.issueYear ?: element.referenceYear)?.toString() else null
                                        if (!catCode.isNullOrBlank() || !yearStr.isNullOrBlank()) {
                                            val captionColor = Color.DarkGray
                                            val hasBoth = !catCode.isNullOrBlank() && !yearStr.isNullOrBlank()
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
                                                        letterSpacing = 0.sp,
                                                        fontFamily = bundledFonts.resolve(rowFontFamily),
                                                        color = captionColor,
                                                        modifier = Modifier.align(if (hasBoth) Alignment.TopStart else Alignment.TopCenter),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                                if (!yearStr.isNullOrBlank()) {
                                                    Text(
                                                        text = yearStr,
                                                        fontSize = (rowFontSizeMm * scale).sp,
                                                        lineHeight = (rowFontSizeMm * scale).sp,
                                                        letterSpacing = 0.sp,
                                                        fontFamily = bundledFonts.resolve(rowFontFamily),
                                                        color = captionColor,
                                                        modifier = Modifier.align(if (hasBoth) Alignment.TopEnd else Alignment.TopCenter),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }
                                    } else if (element.elementType == PageElementType.IMAGE) {
                                        val imgPath = element.imagePath ?: ""
                                        val hasBorder = element.showBorder
                                        val hasImage = imgPath.isNotBlank()
                                        val imgBgColor =
                                            if (hasImage && hasBorder) {
                                                when {
                                                    mountColor.equals("Black", ignoreCase = true) -> Color.Black
                                                    mountColor.equals("White", ignoreCase = true) -> Color.White
                                                    else -> Color.Transparent
                                                }
                                            } else {
                                                Color.Transparent
                                            }
                                        val isElementOverflowing = element.id in overflowInfo.overflowingElementIds
                                        val imgBorderColor = if (isElementOverflowing) Color.Red else Color.Black
                                        val borderModifier =
                                            if (hasBorder) {
                                                Modifier.background(imgBgColor).border(0.5.dp, imgBorderColor)
                                            } else {
                                                Modifier
                                            }

                                        val isBeingDragged = draggingElementId == element.id
                                        val dragTransformModifier =
                                            if (isBeingDragged) {
                                                Modifier
                                                    .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                                                    .zIndex(100f)
                                                    .alpha(0.85f)
                                            } else {
                                                Modifier
                                            }

                                        val isElementHovered = element.id == hoveredElementId
                                        val isElementSelected = element.id == selectedElementId
                                        val highlightModifier =
                                            if (isBeingDragged || isElementSelected || isElementHovered) {
                                                val primaryColor = MaterialTheme.colorScheme.primary
                                                Modifier.drawWithContent {
                                                    drawContent()
                                                    val strokeWidth =
                                                        if (isElementSelected) {
                                                            2.5.dp.toPx()
                                                        } else if (isBeingDragged) {
                                                            2.dp.toPx()
                                                        } else {
                                                            1.5.dp.toPx()
                                                        }
                                                    val gap = 2.dp.toPx()
                                                    val halfStroke = strokeWidth / 2f
                                                    val offset = gap + halfStroke
                                                    drawRect(
                                                        color =
                                                            if (isElementSelected || isBeingDragged) {
                                                                primaryColor
                                                            } else {
                                                                primaryColor.copy(
                                                                    alpha = 0.7f,
                                                                )
                                                            },
                                                        topLeft = Offset(-offset, -offset),
                                                        size = Size(size.width + offset * 2f, size.height + offset * 2f),
                                                        style = Stroke(width = strokeWidth),
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }

                                        val imageHoverTrackingModifier =
                                            if (onElementHover != null) {
                                                Modifier
                                                    .onPointerEvent(PointerEventType.Enter) { onElementHover(element.id) }
                                                    .onPointerEvent(PointerEventType.Exit) { onElementHover(null) }
                                            } else {
                                                Modifier
                                            }

                                        val imageDragModifier =
                                            if (onReorder != null || onMoveToNewRow != null) {
                                                Modifier.pointerInput(element.id) {
                                                    detectDragGestures(
                                                        onDragStart = { startOffset ->
                                                            dragStartPointer = startOffset
                                                            draggingElementId = element.id
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffset += dragAmount
                                                            val startBounds = itemBoundsMap[element.id]
                                                            if (startBounds != null && pxPerMm > 0f) {
                                                                val pointerXPx = startBounds.left + dragStartPointer.x + dragOffset.x
                                                                val pointerYPx = startBounds.top + dragStartPointer.y + dragOffset.y
                                                                val pointerXMm = pointerXPx / pxPerMm
                                                                val pointerYMm = pointerYPx / pxPerMm

                                                                val matchingItemRow =
                                                                    previewRowInfos.find { rowInfo ->
                                                                        val rowTop = rowInfo.yMm + (rowInfo.heightMm * 0.15)
                                                                        val rowBottom = rowInfo.yMm + (rowInfo.heightMm * 0.85)
                                                                        pointerYMm >= rowTop && pointerYMm <= rowBottom
                                                                    }

                                                                if (matchingItemRow != null) {
                                                                    activeNewRowSlot = null
                                                                    activeInsertionSlot =
                                                                        findInsertionSlot(
                                                                            pointerXMm.toDouble(),
                                                                            pointerYMm.toDouble(),
                                                                            listOf(matchingItemRow),
                                                                        )
                                                                } else {
                                                                    activeInsertionSlot = null
                                                                    activeNewRowSlot =
                                                                        findNewRowSlot(
                                                                            pointerYMm.toDouble(),
                                                                            allRowLayoutInfos,
                                                                            usableHeight,
                                                                        )
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val fromId = draggingElementId
                                                            val inRowSlot = activeInsertionSlot
                                                            val newRowSlot = activeNewRowSlot
                                                            if (fromId != null) {
                                                                if (inRowSlot != null && onReorder != null) {
                                                                    val fromIndex = elements.indexOfFirst { it.id == fromId }
                                                                    val desiredIndex = inRowSlot.desiredInsertIndexInElements
                                                                    val toIndex =
                                                                        if (desiredIndex > fromIndex) desiredIndex - 1 else desiredIndex
                                                                    if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                                                                        onReorder(fromIndex, toIndex)
                                                                    }
                                                                } else if (newRowSlot != null && onMoveToNewRow != null) {
                                                                    onMoveToNewRow(fromId, newRowSlot.targetRowIndex)
                                                                }
                                                            }
                                                            draggingElementId = null
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                        onDragCancel = {
                                                            draggingElementId = null
                                                            dragOffset = Offset.Zero
                                                            activeInsertionSlot = null
                                                            activeNewRowSlot = null
                                                            activeRowInsertionSlot = null
                                                        },
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }

                                        val imageHoverModifier =
                                            if (onReorder != null || onEdit != null || onSelectElement != null) {
                                                Modifier.pointerHoverIcon(PointerIcon.Hand)
                                            } else {
                                                Modifier
                                            }

                                        val imageClickModifier =
                                            if (onEdit != null || onSelectElement != null) {
                                                Modifier.combinedClickable(
                                                    onDoubleClick = onEdit?.let { edit -> { edit(element) } },
                                                    onClick = {
                                                        if (selectedElementId == element.id) {
                                                            onEdit?.invoke(element)
                                                        } else {
                                                            onSelectElement?.invoke(element.id)
                                                        }
                                                    },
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
                                                    .then(borderModifier)
                                                    .then(highlightModifier)
                                                    .then(imageHoverModifier)
                                                    .then(imageClickModifier)
                                                    .then(imageHoverTrackingModifier)
                                                    .then(imageDragModifier)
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

                                            if (isElementHovered || isBeingDragged || isElementSelected) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                if (isElementSelected) {
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                                },
                                                            )
                                                            .border(
                                                                if (isElementSelected) 2.5.dp else 2.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                            ),
                                                )
                                            }
                                        }

                                        val imageCaption = element.imageCaption
                                        if (!imageCaption.isNullOrBlank()) {
                                            val captionWidth = maxOf(w, 40.0)
                                            val captionX = currentX - (captionWidth - w) / 2.0
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .offset(
                                                            x = (captionX * scale).dp,
                                                            y = ((currentY + h + captionGapMm) * scale).dp,
                                                        )
                                                        .width((captionWidth * scale).dp)
                                                        .then(imageClickModifier),
                                            ) {
                                                Text(
                                                    text = imageCaption,
                                                    fontSize = (rowFontSizeMm * scale).sp,
                                                    lineHeight = (rowFontSizeMm * scale).sp,
                                                    letterSpacing = 0.sp,
                                                    fontFamily = bundledFonts.resolve(rowFontFamily),
                                                    color = Color.DarkGray,
                                                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    } else if (element.elementType == PageElementType.SPACER) {
                                        if (showLayoutIndicators) {
                                            val spacerWidth = (w * scale).dp
                                            val spacerHeightMm = if (rowMaxHeight > 0.0) minOf(rowMaxHeight, 20.0) else 10.0
                                            val spacerYMm = currentY + (rowMaxHeight - spacerHeightMm) / 2.0
                                            val configuredW = element.width ?: 10.0
                                            val spacerLabel =
                                                if (configuredW < 0) {
                                                    "Auto"
                                                } else {
                                                    if (configuredW % 1.0 == 0.0) "${configuredW.toInt()}mm" else "${configuredW}mm"
                                                }

                                            val spacerClickModifier =
                                                if (onEdit != null || onSelectElement != null) {
                                                    Modifier.combinedClickable(
                                                        onDoubleClick = onEdit?.let { edit -> { edit(element) } },
                                                        onClick = {
                                                            if (selectedElementId == element.id) {
                                                                onEdit?.invoke(element)
                                                            } else {
                                                                onSelectElement?.invoke(element.id)
                                                            }
                                                        },
                                                    )
                                                } else {
                                                    Modifier
                                                }

                                            val isElementHovered = element.id == hoveredElementId
                                            val isElementSelected = element.id == selectedElementId
                                            val spacerBorderModifier =
                                                if (isElementSelected) {
                                                    Modifier.border(
                                                        width = 2.5.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(4.dp),
                                                    )
                                                } else if (isElementHovered) {
                                                    Modifier.border(
                                                        width = 1.5.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(4.dp),
                                                    )
                                                } else {
                                                    Modifier.border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                                                        shape = RoundedCornerShape(4.dp),
                                                    )
                                                }

                                            val spacerHoverTrackingModifier =
                                                if (onElementHover != null) {
                                                    Modifier
                                                        .onPointerEvent(PointerEventType.Enter) { onElementHover(element.id) }
                                                        .onPointerEvent(PointerEventType.Exit) { onElementHover(null) }
                                                } else {
                                                    Modifier
                                                }

                                            Box(
                                                modifier =
                                                    Modifier
                                                        .offset(x = (currentX * scale).dp, y = (spacerYMm * scale).dp)
                                                        .size(width = spacerWidth, height = (spacerHeightMm * scale).dp)
                                                        .background(
                                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                                            shape = RoundedCornerShape(4.dp),
                                                        )
                                                        .then(spacerBorderModifier)
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .then(spacerClickModifier)
                                                        .then(spacerHoverTrackingModifier)
                                                        .testTag("preview_spacer_${element.id}"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(horizontal = 2.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.SpaceBar,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp),
                                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    )
                                                    if (spacerWidth >= 28.dp) {
                                                        Text(
                                                            text = spacerLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    currentX += w + gap
                                }
                                currentY += rowMaxHeight + vSpacing
                            }
                        }

                        // Render section summary paragraph inside border below items
                        if (layout.pageSectionSummary != null && layout.pageSectionSummary.isNotBlank()) {
                            currentY += layout.sectionSummarySpacing
                            val summaryText = layout.pageSectionSummary
                            val summaryFontMm = defaultPageFontSize * 0.3528
                            val summaryLineHeightSp = (summaryFontMm * scale * 1.05).sp
                            val borderInset = if (layout.hasBorder) 1.6 else 0.0
                            val textLeftMm = hSpacing + borderInset
                            val summaryWidthMm = (usableWidth - (2 * (hSpacing + borderInset))).coerceAtLeast(10.0)
                            val astFont =
                                org.edranor.omnix.feature.reports.domain.dsl.DslFontValue
                                    .fromFamilyAndSize(defaultPageFontFamily, defaultPageFontSize)
                                    .resolveAgainst(
                                        org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(
                                            family = defaultPageFontFamily,
                                            sizePt = defaultPageFontSize,
                                        ),
                                    )
                            val wrappedSummaryLines =
                                org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator
                                    .wrapTextToLines(summaryText, summaryWidthMm, astFont)
                            val summaryLinesCount = wrappedSummaryLines.size.coerceAtLeast(1)
                            val summaryHeightMm = summaryLinesCount * (summaryFontMm * 1.05)
                            val summaryY = currentY
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = (textLeftMm * scale).dp, y = (summaryY * scale).dp)
                                        .width((summaryWidthMm * scale).dp)
                                        .heightIn(min = (summaryHeightMm * scale).dp),
                            ) {
                                Text(
                                    text = summaryText,
                                    fontSize = (summaryFontMm * scale).sp,
                                    lineHeight = summaryLineHeightSp,
                                    letterSpacing =
                                        resolvePreviewLetterSpacing(
                                            bundledFonts.resolve(defaultPageFontFamily),
                                            isParagraph = true,
                                        ),
                                    fontFamily = bundledFonts.resolve(defaultPageFontFamily),
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Justify,
                                    softWrap = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            currentY += summaryHeightMm
                        }

                        if (allRowLayoutInfos.isNotEmpty()) {
                            allRowLayoutInfos.forEach { r ->
                                pageRowCentersY.add(r.yMm + (r.heightMm / 2.0))
                            }
                            pageRowSlots.add(
                                VisualPreviewRowSlot(
                                    desiredInsertIndexInElements = allRowLayoutInfos[0].firstElementIndexInElements,
                                    indicatorYMm = (allRowLayoutInfos[0].yMm - 1.0).coerceAtLeast(0.5),
                                ),
                            )
                            for (i in 0 until allRowLayoutInfos.size - 1) {
                                val prevBottom = allRowLayoutInfos[i].yMm + allRowLayoutInfos[i].heightMm
                                val nextTop = allRowLayoutInfos[i + 1].yMm
                                val betweenY = (prevBottom + nextTop) / 2.0
                                pageRowSlots.add(
                                    VisualPreviewRowSlot(
                                        desiredInsertIndexInElements = allRowLayoutInfos[i + 1].firstElementIndexInElements,
                                        indicatorYMm = betweenY,
                                    ),
                                )
                            }
                            val last = allRowLayoutInfos.last()
                            pageRowSlots.add(
                                VisualPreviewRowSlot(
                                    desiredInsertIndexInElements = last.lastElementIndexInElements + 1,
                                    indicatorYMm = (last.yMm + last.heightMm + 1.0).coerceAtMost(usableHeight - 1.0),
                                ),
                            )
                        }

                        if (draggingElementId != null && activeInsertionSlot != null) {
                            val slot = activeInsertionSlot!!
                            Box(
                                modifier =
                                    Modifier
                                        .offset(
                                            x = (slot.indicatorXMm * scale).dp - 1.5.dp,
                                            y = (slot.indicatorYMm * scale).dp,
                                        )
                                        .width(3.dp)
                                        .height((slot.indicatorHeightMm * scale).dp)
                                        .zIndex(200f)
                                        .background(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(1.5.dp),
                                        )
                                        .testTag("preview_insertion_indicator"),
                            )
                        }

                        if (draggingElementId != null && activeRowInsertionSlot != null) {
                            val slot = activeRowInsertionSlot!!
                            Box(
                                modifier =
                                    Modifier
                                        .offset(
                                            x = 0.dp,
                                            y = (slot.indicatorYMm * scale).dp - 1.5.dp,
                                        )
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .zIndex(200f)
                                        .background(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(1.5.dp),
                                        )
                                        .testTag("preview_row_insertion_indicator"),
                            )
                        }

                        if (draggingElementId != null && activeNewRowSlot != null) {
                            val slot = activeNewRowSlot!!
                            Box(
                                modifier =
                                    Modifier
                                        .offset(
                                            x = 0.dp,
                                            y = (slot.indicatorYMm * scale).dp - 1.5.dp,
                                        )
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .zIndex(200f)
                                        .background(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(1.5.dp),
                                        )
                                        .testTag("preview_new_row_indicator"),
                            )
                        }

                        // Render footnote anchored inside bottom border
                        if (layout.pageFootnote != null && layout.pageFootnote.text.isNotBlank()) {
                            val fn = layout.pageFootnote
                            val fnFontMm = fn.fontSizePt * 0.3528
                            val fnHeightMm = fnFontMm * 0.85
                            val fnY = (usableHeight - fnHeightMm - layout.footnoteBottomOffset).coerceAtLeast(0.0)
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = 0.dp, y = (fnY * scale).dp)
                                        .width((usableWidth * scale).dp)
                                        .heightIn(min = (fnHeightMm * scale).dp),
                            ) {
                                Text(
                                    text = fn.text,
                                    fontSize = (fnFontMm * scale).sp,
                                    lineHeight = (fnHeightMm * scale).sp,
                                    letterSpacing = 0.sp,
                                    fontFamily = bundledFonts.resolve(fn.fontFamily),
                                    fontWeight = resolvePreviewFontWeight(fn.fontFamily),
                                    fontStyle = resolvePreviewFontStyle(fn.fontFamily),
                                    textAlign = TextAlign.Center,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // Render red dashed overflow boundary line
                        if (overflowInfo.hasOverflow) {
                            Box(
                                modifier =
                                    Modifier
                                        .offset(x = 0.dp, y = (overflowInfo.maxContentBottomY * scale).dp)
                                        .width((usableWidth * scale).dp)
                                        .height(1.dp)
                                        .drawWithContent {
                                            val strokeWidth = 1.5.dp.toPx()
                                            val dashLength = 6.dp.toPx()
                                            val gapLength = 4.dp.toPx()
                                            var curX = 0f
                                            while (curX < size.width) {
                                                val endX = minOf(curX + dashLength, size.width)
                                                drawLine(
                                                    color = Color.Red,
                                                    start = Offset(curX, 0f),
                                                    end = Offset(endX, 0f),
                                                    strokeWidth = strokeWidth,
                                                )
                                                curX += dashLength + gapLength
                                            }
                                        }
                                        .zIndex(150f)
                                        .testTag("preview_overflow_boundary_line"),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 0.dp, y = (-12).dp)
                                            .background(Color.Red.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Page Limit (Overflow)",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun VerticalLayoutIndicatorBadge(
    icon: ImageVector,
    contentDescription: String,
    yMm: Double,
    scale: Double,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    isBeingDragged: Boolean,
    dragOffset: Offset,
    dragModifier: Modifier,
    onDoubleClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    testTag: String,
    isHovered: Boolean = false,
    isSelected: Boolean = false,
    onHover: ((Boolean) -> Unit)? = null,
) {
    val dragTransformModifier =
        if (isBeingDragged) {
            Modifier
                .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                .zIndex(100f)
                .alpha(0.85f)
        } else {
            Modifier.zIndex(10f)
        }

    val highlightModifier =
        if (isBeingDragged || isSelected) {
            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
        } else if (isHovered) {
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
        } else {
            Modifier.border(1.dp, borderColor, RoundedCornerShape(4.dp))
        }

    val hoverModifier =
        if (onHover != null) {
            Modifier
                .onPointerEvent(PointerEventType.Enter) { onHover(true) }
                .onPointerEvent(PointerEventType.Exit) { onHover(false) }
        } else {
            Modifier
        }

    val clickModifier =
        if (onDoubleClick != null || onClick != null) {
            Modifier.combinedClickable(
                onDoubleClick = onDoubleClick,
                onClick = onClick ?: {},
            )
        } else {
            Modifier
        }

    Box(
        modifier =
            Modifier
                .offset(x = 2.dp, y = (yMm * scale).dp)
                .then(dragTransformModifier)
                .size(24.dp)
                .background(color = containerColor, shape = RoundedCornerShape(4.dp))
                .then(highlightModifier)
                .pointerHoverIcon(PointerIcon.Hand)
                .then(hoverModifier)
                .then(clickModifier)
                .then(dragModifier)
                .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(14.dp),
            tint = contentColor,
        )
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

/**
 * Resolves the box and text alignment for a [PageElementType.TEXT] or [PageElementType.PARAGRAPH]
 * element in the visual preview, honoring explicit [PageElementAlignment.CENTER] for paragraphs.
 */
internal fun resolveElementTextAlignment(
    alignment: PageElementAlignment?,
    isParagraph: Boolean,
): Pair<Alignment, TextAlign> =
    when (alignment) {
        PageElementAlignment.LEFT, PageElementAlignment.LEFT_SPACING -> Alignment.TopStart to TextAlign.Start
        PageElementAlignment.CENTER -> Alignment.TopCenter to TextAlign.Center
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
