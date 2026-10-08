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

import kotlinx.coroutines.flow.first
import org.edranor.omnix.core.utils.withDualCaseAliases
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Generator responsible for rendering AlbumEasy markup text files from albums and pages.
 *
 * @param referenceItemsRepository Repository for looking up item dimensions and titles.
 * @param templateEngine Pebble template engine for processing template markup.
 * @param settingsRepository Optional settings repository for retrieving custom fonts.
 */
class AlbumEasyGenerator(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val templateEngine: org.edranor.omnix.core.utils.TemplateEngine,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) {
    /**
     * Generates the raw `.txt` content for AlbumEasy based on the template and database definitions.
     *
     * @param pageSet The parent page set model containing page set settings and margins.
     * @param pages List of pages paired with their corresponding visual elements.
     * @param templateContent Template markup text to render.
     * @param customFonts Optional explicit list of custom fonts (defaults to fonts in [settingsRepository]).
     * @return Formatted AlbumEasy file contents as a string.
     */
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    suspend fun generateContent(
        pageSet: PageSetModel,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
        templateContent: String,
        customFonts: List<AlbumEasyCustomFont>? = null,
    ): String {
        val allIds = pages.flatMap { it.second }.mapNotNull { it.referenceItemId }.distinct()
        val refItemsById =
            if (allIds.isNotEmpty()) {
                referenceItemsRepository.getReferenceItemsByIds(allIds).first().associateBy { it.id }
            } else {
                emptyMap()
            }

        val pageModels =
            pages.map { (page, elements) ->
                val elementModels =
                    elements.map { element ->
                        val refId = element.referenceItemId
                        val typeUpper = element.elementType.name
                        var w = element.width ?: 40.0
                        var h = element.height ?: 40.0
                        var title = ""
                        var refItem: ReferenceItemModel? = null

                        if (refId != null) {
                            refItem = refItemsById[refId]
                            if (refItem != null) {
                                title = refItem.title.replace("\"", "\\\"")
                                val details = refItem.details
                                val sizeStr = details["Size"] ?: details["Format"]
                                if (sizeStr != null) {
                                    val parsed = parseDimensions(sizeStr)
                                    if (parsed != null) {
                                        if (element.width == null) w = parsed.first
                                        if (element.height == null) h = parsed.second
                                    }
                                }
                            } else {
                                title = (element.referenceTitle ?: "").replace("\"", "\\\"")
                            }
                        } else if (element.elementType == PageElementType.ITEM) {
                            title = (element.referenceTitle ?: "").replace("\"", "\\\"")
                        } else if (element.elementType == PageElementType.VSPACER) {
                            val vHeight = element.height ?: element.width ?: 10.0
                            h = vHeight
                            w = 0.0
                        }

                        val rawText = element.textContent ?: ""
                        val escapedText = rawText.replace("\"", "\\\"").replace("\r\n", "\\n").replace("\n", "\\n")
                        val formattedFaceValue =
                            if (refItem == null) {
                                element.referenceFaceValue ?: ""
                            } else {
                                refItem.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" }
                                    ?: (element.referenceFaceValue ?: refItem.faceValue ?: "")
                            }

                        val isParagraph = element.elementType == PageElementType.PARAGRAPH
                        val effectiveFontFamily =
                            if (element.elementType == PageElementType.ITEM && element.fontFamily?.toLongOrNull() != null) {
                                null
                            } else {
                                element.fontFamily
                            }
                        val fontFam = effectiveFontFamily ?: page.fontFamily ?: "HN"
                        val fontSizeVal = element.fontSize ?: page.fontSize ?: 10.0

                        val rawColors = refItem?.details?.get("Colors") ?: refItem?.details?.get("Color")
                        val wrappedColors =
                            if (!rawColors.isNullOrBlank()) {
                                wrapBoxText(
                                    text = rawColors,
                                    boxWidthMm = w,
                                    fontSizePt = fontSizeVal,
                                    minMarginMm = 2.5,
                                    newline = "\\n",
                                )
                            } else {
                                ""
                            }

                        val effectiveRefItem =
                            if (refItem != null && wrappedColors.isNotBlank()) {
                                val detailsMap = refItem.details.toMutableMap()
                                if (detailsMap.containsKey("Colors")) detailsMap["Colors"] = wrappedColors
                                if (detailsMap.containsKey("Color")) detailsMap["Color"] = wrappedColors
                                refItem.copy(details = detailsMap)
                            } else {
                                refItem
                            }

                        val paragraphAlignment =
                            when (element.textAlignment) {
                                PageElementAlignment.LEFT -> "LEFT"
                                PageElementAlignment.RIGHT -> "RIGHT"
                                PageElementAlignment.JUSTIFY -> "JUSTIFIED"
                                PageElementAlignment.CENTER -> "CENTER"
                                else -> "JUSTIFIED"
                            }

                        val pad = if (isParagraph) (element.padding ?: 0.0) else (element.width ?: 0.0)
                        val vsp = if (isParagraph) (element.vspace ?: 0.0) else (element.height ?: 0.0)
                        val rPad = if (isParagraph) (element.rightPadding ?: pad) else (element.hPosition ?: pad)

                        val paragraphCommand = "PAGE_TEXT_PARAGRAPH_START ($fontFam $fontSizeVal $paragraphAlignment $pad $vsp $rPad)"

                        val paragraphText =
                            if (rawText.isBlank()) {
                                ""
                            } else {
                                val paragraphs = rawText.split(Regex("(?:\r?\n){2,}"))
                                val formattedParagraphs =
                                    paragraphs.map { p ->
                                        p.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                                    }
                                formattedParagraphs.joinToString("\n\n") + "\n"
                            }

                        mapOf(
                            "type" to if (isParagraph) "PARAGRAPH" else typeUpper,
                            "title" to title,
                            "width" to w,
                            "height" to h,
                            "v_space" to h,
                            "is_paragraph" to isParagraph,
                            "padding" to pad,
                            "vspace" to vsp,
                            "right_padding" to rPad,
                            "paragraph_alignment" to paragraphAlignment,
                            "paragraph_command" to paragraphCommand,
                            "paragraph_text" to paragraphText,
                            "text_content" to if (isParagraph) paragraphText else escapedText,
                            "text_alignment" to if (isParagraph) paragraphAlignment else (element.textAlignment?.code ?: "CENTER"),
                            "font_family" to (effectiveFontFamily ?: page.fontFamily ?: "HN"),
                            "font_size" to (element.fontSize ?: page.fontSize ?: 10.0),
                            "font" to (effectiveFontFamily ?: page.fontFamily ?: "HN"),
                            "fontsize" to (element.fontSize ?: page.fontSize ?: 10.0),
                            "fontFamily" to (effectiveFontFamily ?: page.fontFamily ?: "HN"),
                            "fontSize" to (element.fontSize ?: page.fontSize ?: 10.0),
                            "item" to effectiveRefItem,
                            "catalog_code" to (refItem?.catalogCode ?: ""),
                            "issue_year" to (refItem?.issueYear ?: element.referenceYear ?: ""),
                            "issue_date" to (refItem?.issueDate ?: element.referenceDate ?: ""),
                            "face_value" to formattedFaceValue,
                            "faceValue" to formattedFaceValue,
                            "raw_face_value" to (refItem?.faceValue ?: element.referenceFaceValue ?: ""),
                            "rawFaceValue" to (refItem?.faceValue ?: element.referenceFaceValue ?: ""),
                            "display_face_value" to formattedFaceValue,
                            "displayFaceValue" to formattedFaceValue,
                            "colors" to wrappedColors,
                            "wrapped_colors" to wrappedColors,
                            "country" to (refItem?.displayCountry ?: element.referenceCountryName ?: ""),
                            "country_name" to (refItem?.countryName ?: element.referenceCountryName ?: ""),
                            "country_display_name" to (refItem?.displayCountry ?: element.referenceCountryName ?: ""),
                            "country_short_name" to (refItem?.countryShortName ?: ""),
                            "category_name" to (refItem?.categoryName ?: ""),
                            "category_code" to (refItem?.categoryCode ?: ""),
                            "default_catalog_name" to (refItem?.defaultCatalogName ?: ""),
                            "default_catalog_full_name" to (refItem?.defaultCatalogFullName ?: ""),
                            "source_code" to (refItem?.sourceCode ?: ""),
                            "source_full_name" to (refItem?.sourceFullName ?: ""),
                            "denomination_name" to (refItem?.denominationName ?: ""),
                            "image_path" to (element.imagePath ?: ""),
                            "caption" to (element.imageCaption ?: ""),
                            "image_caption" to (element.imageCaption ?: ""),
                            "show_border" to element.showBorder,
                        ).withDualCaseAliases()
                    }

                mapOf(
                    "name" to (page.name ?: ""),
                    "title" to (page.name ?: ""),
                    "sequence" to page.sequence,
                    "row_spacing" to (page.rowSpacing ?: pageSet.verticalSpacing ?: 5.0),
                    "v_spacing" to (page.rowSpacing ?: pageSet.verticalSpacing ?: 5.0),
                    "col_spacing" to (page.colSpacing ?: pageSet.horizontalSpacing ?: 5.0),
                    "h_spacing" to (page.colSpacing ?: pageSet.horizontalSpacing ?: 5.0),
                    "font_family" to (page.fontFamily ?: "HN"),
                    "font_size" to (page.fontSize ?: 10.0),
                    "font" to (page.fontFamily ?: "HN"),
                    "fontsize" to (page.fontSize ?: 10.0),
                    "fontFamily" to (page.fontFamily ?: "HN"),
                    "fontSize" to (page.fontSize ?: 10.0),
                    "page_width" to (page.pageWidth ?: pageSet.pageWidth ?: 215.9),
                    "page_height" to (page.pageHeight ?: pageSet.pageHeight ?: 279.4),
                    "width" to (page.pageWidth ?: pageSet.pageWidth ?: 215.9),
                    "height" to (page.pageHeight ?: pageSet.pageHeight ?: 279.4),
                    "template_filename" to (page.templateFilename ?: pageSet.templateFilename ?: ""),
                    "elements" to elementModels,
                ).withDualCaseAliases()
            }

        val rawHeader = pageSet.header ?: ""
        val escapedHeader = rawHeader.replace("\"", "\\\"").replace("\r\n", "\\n").replace("\n", "\\n")
        val pageSetData =
            mapOf(
                "name" to pageSet.name,
                "header" to escapedHeader,
                "header_font" to (pageSet.headerFont ?: "TB"),
                "header_fontsize" to (pageSet.headerFontSize ?: 24.0),
                "title" to pageSet.name,
                "mount_border" to (pageSet.mountBorderSize ?: 0.0),
                "v_spacing" to (pageSet.verticalSpacing ?: 5.0),
                "h_spacing" to (pageSet.horizontalSpacing ?: 5.0),
                "default_header" to (pageSet.defaultHeader ?: ""),
                "default_sub_header" to (pageSet.defaultSubHeader ?: ""),
                "default_footer" to (pageSet.defaultFooter ?: ""),
                "left_margin" to (pageSet.leftMargin ?: 10.0),
                "right_margin" to (pageSet.rightMargin ?: 10.0),
                "top_margin" to (pageSet.topMargin ?: 10.0),
                "bottom_margin" to (pageSet.bottomMargin ?: 10.0),
                "template_filename" to (pageSet.templateFilename ?: ""),
                "page_width" to (pageSet.pageWidth ?: 215.9),
                "page_height" to (pageSet.pageHeight ?: 279.4),
                "width" to (pageSet.pageWidth ?: 215.9),
                "height" to (pageSet.pageHeight ?: 279.4),
            )

        val effectiveCustomFonts = customFonts ?: settingsRepository?.albumEasyCustomFonts?.value ?: emptyList()
        val customFontModels =
            effectiveCustomFonts.map {
                mapOf(
                    "alias" to it.alias,
                    "name" to it.fontName,
                    "font_name" to it.fontName,
                )
            }

        val context =
            mapOf(
                "album" to pageSetData,
                "page_set" to pageSetData,
                "pages" to pageModels,
                "custom_fonts" to customFontModels,
            )

        val withVSpacer = resolveTemplateWithVSpacerFallback(templateContent, pages)
        val withParagraph = resolveTemplateWithParagraphFallback(withVSpacer, pages)
        val withImage = resolveTemplateWithImageFallback(withParagraph, pages)
        val resolvedTemplate = resolveTemplateWithCustomFontsFallback(withImage, effectiveCustomFonts)

        val rendered = templateEngine.render(resolvedTemplate, context)
        return rendered
            .replace(Regex("""([^\r\n])(PAGE_TEXT_PARAGRAPH_END)"""), "$1\n$2")
            .replace(Regex("""(PAGE_TEXT_PARAGRAPH_START\s*\([^)]*\))([^\r\n\s])"""), "$1\n$2")
    }

    private fun resolveTemplateWithImageFallback(
        templateContent: String,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
    ): String {
        val hasImages =
            pages.any { (_, elems) ->
                elems.any { it.elementType == PageElementType.IMAGE }
            }
        if (!hasImages || templateContent.contains("""element.type == "IMAGE"""") || templateContent.contains("""element.type == 'IMAGE'""")) {
            return templateContent
        }

        val imageBlock =
            """
            {% elseif element.type == "IMAGE" %}
            {% if not row_started %}
            ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
            {% set row_started = true %}
            {% endif %}
            STAMP_ADD_IMG ({{ element.width }} {{ element.height }} "{{ element.image_path }}" "" "{{ element.caption }}" ""{% if not element.show_border %} NO_FRAME{% endif %})
            """.trimIndent()

        val elseIfRegex = Regex("""\{%\s*elseif\s+element\.type\s*==\s*["'](?:TEXT|SPACER|VSPACER|PARAGRAPH)["']\s*%\}""")
        val ifTextRegex = Regex("""\{%\s*if\s+element\.type\s*==\s*["']TEXT["']\s*%\}""")
        val ifItemRegex = Regex("""\{%\s*(?:if|elseif)\s+element\.type\s*==\s*["']ITEM["']\s*%\}""")
        val endIfRegex = Regex("""\{%\s*endif\s*%\}""")
        val endForRegex = Regex("""\{%\s*endfor\s*%\}""")

        val elseIfMatch = elseIfRegex.find(templateContent)
        val ifTextMatch = ifTextRegex.find(templateContent)
        val ifItemMatch = ifItemRegex.find(templateContent)

        return if (elseIfMatch != null) {
            templateContent.replaceRange(
                elseIfMatch.range,
                "$imageBlock\n${elseIfMatch.value}",
            )
        } else if (ifTextMatch != null) {
            templateContent.replaceRange(
                ifTextMatch.range,
                """
                {% if element.type == "IMAGE" %}
                {% if not row_started %}
                ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
                {% set row_started = true %}
                {% endif %}
                STAMP_ADD_IMG ({{ element.width }} {{ element.height }} "{{ element.image_path }}" "" "{{ element.caption }}" ""{% if not element.show_border %} NO_FRAME{% endif %})
                {% elseif element.type == "TEXT" %}
                """.trimIndent(),
            )
        } else if (ifItemMatch != null) {
            val endIfMatch = endIfRegex.find(templateContent, startIndex = ifItemMatch.range.last)
            if (endIfMatch != null) {
                templateContent.replaceRange(
                    endIfMatch.range,
                    "$imageBlock\n${endIfMatch.value}",
                )
            } else {
                templateContent
            }
        } else {
            val endForMatch = endForRegex.find(templateContent)
            if (endForMatch != null) {
                val standaloneBlock =
                    """
                    {% if element.type == "IMAGE" %}
                    STAMP_ADD_IMG ({{ element.width }} {{ element.height }} "{{ element.image_path }}" "" "{{ element.caption }}" ""{% if not element.show_border %} NO_FRAME{% endif %})
                    {% endif %}
                    """.trimIndent()
                templateContent.replaceRange(
                    endForMatch.range,
                    "$standaloneBlock\n${endForMatch.value}",
                )
            } else {
                templateContent
            }
        }
    }

    private fun resolveTemplateWithParagraphFallback(
        templateContent: String,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
    ): String {
        val hasParagraphs =
            pages.any { (_, elems) ->
                elems.any { it.elementType == PageElementType.PARAGRAPH }
            }
        if (!hasParagraphs || templateContent.contains("""element.type == "PARAGRAPH"""") || templateContent.contains("""element.type == 'PARAGRAPH'""")) {
            return templateContent
        }

        val paragraphBlock =
            """
            {% elseif element.type == "PARAGRAPH" %}
            PAGE_TEXT_PARAGRAPH_START ({{ element.font_family }} {{ element.font_size }} {{ element.text_alignment }} {{ element.padding }} {{ element.vspace }} {{ element.right_padding }})
            {{ element.text_content }}
            PAGE_TEXT_PARAGRAPH_END
            {% set row_started = false %}
            """.trimIndent()

        val elseIfRegex = Regex("""\{%\s*elseif\s+element\.type\s*==\s*["']TEXT["']\s*%\}""")
        val ifRegex = Regex("""\{%\s*if\s+element\.type\s*==\s*["']TEXT["']\s*%\}""")

        val elseIfMatch = elseIfRegex.find(templateContent)
        val ifMatch = ifRegex.find(templateContent)

        return if (elseIfMatch != null) {
            templateContent.replaceRange(
                elseIfMatch.range,
                "$paragraphBlock\n${elseIfMatch.value}",
            )
        } else if (ifMatch != null) {
            templateContent.replaceRange(
                ifMatch.range,
                """
                {% if element.type == "PARAGRAPH" %}
                PAGE_TEXT_PARAGRAPH_START ({{ element.font_family }} {{ element.font_size }} {{ element.text_alignment }} {{ element.padding }} {{ element.vspace }} {{ element.right_padding }})
                {{ element.text_content }}
                PAGE_TEXT_PARAGRAPH_END
                {% set row_started = false %}
                {% elseif element.type == "TEXT" %}
                """.trimIndent(),
            )
        } else {
            templateContent
        }
    }

    private fun resolveTemplateWithCustomFontsFallback(
        templateContent: String,
        customFonts: List<AlbumEasyCustomFont>,
    ): String {
        if (customFonts.isEmpty() || templateContent.contains("custom_fonts") || templateContent.contains("ALBUM_DEFINE_FONT")) {
            return templateContent
        }

        val fontDefs = customFonts.joinToString("\n") { """ALBUM_DEFINE_FONT (${it.alias} "${it.fontName}")""" }
        val anchorRegex = Regex("""(ALBUM_PAGES_HEADER|ALBUM_PAGES_BORDER|PAGE_START)""", RegexOption.IGNORE_CASE)
        val match = anchorRegex.find(templateContent)
        return if (match != null) {
            val prefix = templateContent.substring(0, match.range.first)
            val suffix = templateContent.substring(match.range.first)
            "$prefix$fontDefs\n\n$suffix"
        } else {
            "$fontDefs\n\n$templateContent"
        }
    }

    private fun resolveTemplateWithVSpacerFallback(
        templateContent: String,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
    ): String {
        val hasVSpacers =
            pages.any { (_, elems) ->
                elems.any { it.elementType == PageElementType.VSPACER }
            }
        if (!hasVSpacers || templateContent.contains("VSPACER") || templateContent.contains("VERTICAL_SPACER")) {
            return templateContent
        }

        val vspacerBlock =
            """
            {% elseif element.type == "VSPACER" or element.type == "VERTICAL_SPACER" %}
            PAGE_VSPACE ({{ element.height }})
            {% set row_started = false %}
            """.trimIndent()

        val elseIfRegex = Regex("""\{%\s*elseif\s+element\.type\s*==\s*["']TEXT["']\s*%\}""")
        val ifRegex = Regex("""\{%\s*if\s+element\.type\s*==\s*["']TEXT["']\s*%\}""")

        val elseIfMatch = elseIfRegex.find(templateContent)
        val ifMatch = ifRegex.find(templateContent)

        return if (elseIfMatch != null) {
            templateContent.replaceRange(
                elseIfMatch.range,
                "$vspacerBlock\n${elseIfMatch.value}",
            )
        } else if (ifMatch != null) {
            templateContent.replaceRange(
                ifMatch.range,
                """
                {% if element.type == "VSPACER" or element.type == "VERTICAL_SPACER" %}
                PAGE_VSPACE ({{ element.height }})
                {% set row_started = false %}
                {% elseif element.type == "TEXT" %}
                """.trimIndent(),
            )
        } else {
            templateContent
        }
    }

    private fun parseDimensions(sizeString: String): Pair<Double, Double>? {
        // e.g. "30 x 40 mm", "30.5 x 40.2 mm"
        val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
        val match = regex.find(sizeString)
        if (match != null) {
            val w = match.groupValues[1].toDoubleOrNull()
            val h = match.groupValues[2].toDoubleOrNull()
            if (w != null && h != null) {
                return Pair(w, h)
            }
        }
        return null
    }
}

/**
 * Wraps text inside a stamp or image border if any line approaches the border.
 *
 * @param text The input text (e.g. item colors or caption).
 * @param boxWidthMm The width of the box/border in mm.
 * @param fontSizePt The font size in points (default 8.0).
 * @param minMarginMm The minimum margin in mm between text and border before wrapping (default 2.5 mm each side).
 * @param newline The newline string to use between wrapped lines (e.g. "\\n" for AlbumEasy script, "\n" for UI).
 * @return The text with line breaks inserted to prevent touching or getting close to the border.
 */
internal fun wrapBoxText(
    text: String,
    boxWidthMm: Double,
    fontSizePt: Double = 8.0,
    minMarginMm: Double = 2.5,
    newline: String = "\\n",
): String {
    if (text.isBlank() || boxWidthMm <= 0.0) return text
    val approxCharWidthMm = fontSizePt * 0.3528 * 0.44
    val maxLineWidthMm = (boxWidthMm - (minMarginMm * 2.0)).coerceAtLeast(approxCharWidthMm * 4.0)
    val maxChars = maxOf(4, (maxLineWidthMm / approxCharWidthMm).toInt())

    val lines = text.split(Regex("\r?\n|\\\\n"))
    return lines.joinToString(newline) { line ->
        wrapLine(line.trim(), maxChars, newline)
    }
}

private fun wrapLine(
    line: String,
    maxChars: Int,
    newline: String,
): String {
    if (line.length <= maxChars) return line
    val words = line.split(Regex("\\s+"))
    if (words.size <= 1) return line

    val result = mutableListOf<String>()
    val currentLine = StringBuilder()

    for (word in words) {
        if (currentLine.isEmpty()) {
            currentLine.append(word)
        } else if (currentLine.length + 1 + word.length <= maxChars) {
            currentLine.append(" ").append(word)
        } else {
            result.add(currentLine.toString())
            currentLine.clear()
            currentLine.append(word)
        }
    }
    if (currentLine.isNotEmpty()) {
        result.add(currentLine.toString())
    }
    return result.joinToString(newline)
}
