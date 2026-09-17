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
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Generator responsible for rendering AlbumEasy markup text files from albums and pages.
 *
 * @param referenceItemsRepository Repository for looking up item dimensions and titles.
 * @param templateEngine Pebble template engine for processing template markup.
 */
class AlbumEasyGenerator(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val templateEngine: org.edranor.omnix.core.utils.TemplateEngine,
) {
    /**
     * Generates the raw `.txt` content for AlbumEasy based on the template and database definitions.
     *
     * @param pageSet The parent page set model containing page set settings and margins.
     * @param pages List of pages paired with their corresponding visual elements.
     * @param templateContent Template markup text to render.
     * @return Formatted AlbumEasy file contents as a string.
     */
    suspend fun generateContent(
        pageSet: PageSetModel,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
        templateContent: String,
    ): String {
        val pageModels =
            pages.map { (page, elements) ->
                val elementModels =
                    elements.map { element ->
                        val refId = element.referenceItemId
                        var w = 40.0
                        var h = 40.0
                        var title = ""

                        if (refId != null) {
                            val refItem = referenceItemsRepository.getReferenceItemById(refId).first()
                            if (refItem != null) {
                                title = refItem.title.replace("\"", "\\\"")
                                try {
                                    val details = refItem.details
                                    val sizeStr = details["Size"] ?: details["Format"]
                                    if (sizeStr != null) {
                                        val parsed = parseDimensions(sizeStr)
                                        if (parsed != null) {
                                            w = parsed.first
                                            h = parsed.second
                                        }
                                    }
                                } catch (e: Exception) {
                                }
                            }
                        }

                        mapOf(
                            "type" to element.elementType.uppercase(),
                            "title" to title,
                            "width" to w,
                            "height" to h,
                            "text_content" to (element.textContent ?: ""),
                            "text_alignment" to (element.textAlignment ?: "CENTER"),
                        )
                    }

                mapOf(
                    "header" to (page.header ?: pageSet.defaultHeader ?: ""),
                    "sub_header" to (page.subHeader ?: pageSet.defaultSubHeader ?: ""),
                    "footer" to (page.footer ?: pageSet.defaultFooter ?: ""),
                    "elements" to elementModels,
                )
            }

        val pageSetData =
            mapOf(
                "title" to pageSet.name,
                "mount_border" to (pageSet.mountBorderSize ?: 0.0),
                "v_spacing" to (pageSet.verticalSpacing ?: 5.0),
                "h_spacing" to (pageSet.horizontalSpacing ?: 5.0),
                "default_header" to (pageSet.defaultHeader ?: ""),
                "default_sub_header" to (pageSet.defaultSubHeader ?: ""),
                "default_footer" to (pageSet.defaultFooter ?: ""),
            )

        val context =
            mapOf(
                "album" to pageSetData,
                "page_set" to pageSetData,
                "pages" to pageModels,
            )

        return templateEngine.render(templateContent, context)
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
