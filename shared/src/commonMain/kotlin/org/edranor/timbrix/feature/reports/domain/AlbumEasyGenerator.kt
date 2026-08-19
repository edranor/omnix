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

package org.edranor.timbrix.feature.reports.domain

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.database.Page_element
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.Printable_page
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository

class AlbumEasyGenerator(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val templateEngine: org.edranor.timbrix.core.utils.TemplateEngine,
) {
    /**
     * Generates the raw `.txt` content for AlbumEasy based on the template and database definitions.
     */
    suspend fun generateContent(
        album: Printable_album,
        pages: List<Pair<Printable_page, List<Page_element>>>,
        templateContent: String,
    ): String {
        val pageModels =
            pages.map { (page, elements) ->
                val elementModels =
                    elements.map { element ->
                        val refId = element.reference_item_id
                        var w = 40.0
                        var h = 40.0
                        var title = ""

                        if (refId != null) {
                            val refItem = referenceItemsRepository.getReferenceItemById(refId).first()
                            if (refItem != null) {
                                title = refItem.title.replace("\"", "\\\"")
                                try {
                                    val details = refItem.details
                                    val sizeStr = details["Size"]?.jsonPrimitive?.content ?: details["Format"]?.jsonPrimitive?.content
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
                            "type" to element.element_type.uppercase(),
                            "title" to title,
                            "width" to w,
                            "height" to h,
                            "text_content" to (element.text_content ?: ""),
                            "text_alignment" to (element.text_alignment ?: "CENTER"),
                        )
                    }

                mapOf(
                    "header" to (page.header_ ?: album.default_header ?: ""),
                    "sub_header" to (page.sub_header ?: album.default_sub_header ?: ""),
                    "footer" to (page.footer ?: album.default_footer ?: ""),
                    "elements" to elementModels,
                )
            }

        val context =
            mapOf(
                "album" to
                    mapOf(
                        "title" to album.name,
                        "mount_border" to (album.mount_border_size ?: 0.0),
                        "v_spacing" to (album.vertical_spacing ?: 5.0),
                        "h_spacing" to (album.horizontal_spacing ?: 5.0),
                        "default_header" to (album.default_header ?: ""),
                        "default_sub_header" to (album.default_sub_header ?: ""),
                        "default_footer" to (album.default_footer ?: ""),
                    ),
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
