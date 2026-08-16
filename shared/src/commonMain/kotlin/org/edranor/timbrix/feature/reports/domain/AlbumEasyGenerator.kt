package org.edranor.timbrix.feature.reports.domain

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.database.Page_element
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.Printable_page
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository

class AlbumEasyGenerator(
    private val referenceItemsRepository: ReferenceItemsRepository
) {

    /**
     * Generates the raw `.txt` content for AlbumEasy based on the template and database definitions.
     */
    suspend fun generateContent(
        album: Printable_album,
        pages: List<Pair<Printable_page, List<Page_element>>>,
        templateContent: String
    ): String {
        val sb = StringBuilder()
        
        // Album-level defaults applied before pages begin
        // The user template usually has ALBUM_DEF, PAGE_MARGINS, etc. 
        // We can override them if they are in the template, but we will just emit page content.
        
        for ((page, elements) in pages) {
            sb.appendLine("PAGE_START")
            
            val header = page.header_ ?: album.default_header
            if (!header.isNullOrBlank()) {
                sb.appendLine("PAGE_TEXT_CENTER 14 \"$header\"")
            }
            
            val subHeader = page.sub_header ?: album.default_sub_header
            if (!subHeader.isNullOrBlank()) {
                sb.appendLine("PAGE_TEXT_CENTER 12 \"$subHeader\"")
            }
            
            // Start the first row
            val vSpacing = album.vertical_spacing ?: 5.0
            val hSpacing = album.horizontal_spacing ?: 5.0
            sb.appendLine("ROW_START_FS $vSpacing $hSpacing")
            
            for (element in elements) {
                when (element.element_type) {
                    "ITEM" -> {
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
                                    // ignore parse error
                                }
                            }
                        }
                        
                        val mount = album.mount_border_size ?: 0.0
                        val finalW = w + (mount * 2)
                        val finalH = h + (mount * 2)
                        
                        sb.appendLine("STAMP_ADD_BLANK $finalW $finalH \"$title\"")
                    }
                    "LINE_BREAK" -> {
                        sb.appendLine("ROW_START_FS $vSpacing $hSpacing")
                    }
                    "SPACER" -> {
                        val width = element.width ?: 10.0
                        // A transparent spacer could be simulated with a stamp that has no border, but STAMP_ADD_BLANK draws a box.
                        // AlbumEasy has SPACE or similar. Actually AlbumEasy doesn't have a horizontal spacer in FS rows, 
                        // but we can just use ROW_START_FS again or ROW_SPACE.
                        // We will use a small blank stamp with no text for now, or STAMP_ADD_BLANK with 0 height if supported.
                        // Actually STAMP_ADD_BLANK requires a frame. 
                        // The user said "insert spacers". Let's emit STAMP_ADD_BLANK for now.
                        sb.appendLine("STAMP_ADD_BLANK $width 0.1 \"\"") 
                    }
                    "TEXT" -> {
                        val text = element.text_content?.replace("\"", "\\\"") ?: ""
                        val align = element.text_alignment ?: "CENTER"
                        when (align) {
                            "LEFT" -> sb.appendLine("PAGE_TEXT_LEFT 10 \"$text\"")
                            "RIGHT" -> sb.appendLine("PAGE_TEXT_RIGHT 10 \"$text\"")
                            else -> sb.appendLine("PAGE_TEXT_CENTER 10 \"$text\"")
                        }
                    }
                }
            }
            
            val footer = page.footer ?: album.default_footer
            if (!footer.isNullOrBlank()) {
                // Usually footer is drawn at the bottom via absolute positioning in AlbumEasy, or just PAGE_TEXT_CENTER at end
                sb.appendLine("PAGE_TEXT_CENTER 10 \"$footer\"")
            }
        }
        
        return if (templateContent.contains("{{PAGE_CONTENT}}")) {
            templateContent.replace("{{PAGE_CONTENT}}", sb.toString())
        } else {
            templateContent + "\n" + sb.toString()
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
