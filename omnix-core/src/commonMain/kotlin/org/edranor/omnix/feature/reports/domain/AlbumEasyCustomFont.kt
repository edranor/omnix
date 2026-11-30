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

import kotlinx.serialization.Serializable

/**
 * Domain model representing a user-defined TrueType font alias for AlbumEasy.
 *
 * @property alias Short identifier used in AlbumEasy markup (e.g. "TNR", "BT").
 * @property fontName Exact TrueType system font family name (e.g. "Times New Roman").
 * @property filePath Optional explicit path to a TrueType font file.
 */
@Serializable
data class AlbumEasyCustomFont(
    val alias: String,
    val fontName: String,
    val filePath: String? = null,
) {
    /** Alias property for template engine compatibility. */
    val name: String get() = fontName

    /** Clean family property for Omnix Page DSL (`f.family`). */
    val family: String get() = fontName
}

/**
 * Option representing a font available for selection in AlbumEasy dialogs.
 *
 * @property code The font code/alias used in markup (e.g. "Helvetica", "HN", "TNR").
 * @property displayName Human-readable label for the font (e.g. "Helvetica").
 * @property isCustom Whether this is a user-defined custom TrueType font or a built-in PDF font.
 */
data class AlbumEasyFontOption(
    val code: String,
    val displayName: String,
    val isCustom: Boolean = false,
)

/**
 * Catalog of built-in standard PDF/AlbumEasy fonts and helper utilities.
 */
object AlbumEasyBuiltInFonts {
    val BUILT_IN_FONTS =
        listOf(
            AlbumEasyFontOption("Times Regular", "Times Regular"),
            AlbumEasyFontOption("Times Bold", "Times Bold"),
            AlbumEasyFontOption("Times Italic", "Times Italic"),
            AlbumEasyFontOption("Times Bold Italic", "Times Bold Italic"),
            AlbumEasyFontOption("Helvetica Regular", "Helvetica Regular"),
            AlbumEasyFontOption("Helvetica Bold", "Helvetica Bold"),
            AlbumEasyFontOption("Helvetica Italic", "Helvetica Italic"),
            AlbumEasyFontOption("Helvetica Bold Italic", "Helvetica Bold Italic"),
            AlbumEasyFontOption("Courier Regular", "Courier Regular"),
            AlbumEasyFontOption("Courier Bold", "Courier Bold"),
            AlbumEasyFontOption("Courier Italic", "Courier Italic"),
            AlbumEasyFontOption("Courier Bold Italic", "Courier Bold Italic"),
            AlbumEasyFontOption("Caladea Regular", "Caladea Regular"),
            AlbumEasyFontOption("Caladea Bold", "Caladea Bold"),
            AlbumEasyFontOption("Caladea Italic", "Caladea Italic"),
            AlbumEasyFontOption("Caladea Bold Italic", "Caladea Bold Italic"),
            AlbumEasyFontOption("Carlito Regular", "Carlito Regular"),
            AlbumEasyFontOption("Carlito Bold", "Carlito Bold"),
            AlbumEasyFontOption("Carlito Italic", "Carlito Italic"),
            AlbumEasyFontOption("Carlito Bold Italic", "Carlito Bold Italic"),
            AlbumEasyFontOption("Pagella Regular", "Pagella Regular"),
            AlbumEasyFontOption("Pagella Bold", "Pagella Bold"),
            AlbumEasyFontOption("Pagella Italic", "Pagella Italic"),
            AlbumEasyFontOption("Pagella Bold Italic", "Pagella Bold Italic"),
            AlbumEasyFontOption("Bonum Regular", "Bonum Regular"),
            AlbumEasyFontOption("Bonum Bold", "Bonum Bold"),
            AlbumEasyFontOption("Bonum Italic", "Bonum Italic"),
            AlbumEasyFontOption("Bonum Bold Italic", "Bonum Bold Italic"),
            AlbumEasyFontOption("Garamond Regular", "Garamond Regular"),
            AlbumEasyFontOption("Garamond Bold", "Garamond Bold"),
            AlbumEasyFontOption("Garamond Italic", "Garamond Italic"),
            AlbumEasyFontOption("Garamond Bold Italic", "Garamond Bold Italic"),
        )

    val RESERVED_CODES =
        setOf(
            "TIMES",
            "HELVETICA",
            "COURIER",
            "CALADEA",
            "CARLITO",
            "PAGELLA",
            "BONUM",
            "GARAMOND",
            "EB GARAMOND",
            "PALATINO",
            "BOOKMAN",
            "CAMBRIA",
            "CALIBRI",
            "TIMES REGULAR",
            "TIMES BOLD",
            "TIMES ITALIC",
            "TIMES BOLD ITALIC",
            "HELVETICA REGULAR",
            "HELVETICA BOLD",
            "HELVETICA ITALIC",
            "HELVETICA BOLD ITALIC",
            "COURIER REGULAR",
            "COURIER BOLD",
            "COURIER ITALIC",
            "COURIER BOLD ITALIC",
            "CALADEA REGULAR",
            "CALADEA BOLD",
            "CALADEA ITALIC",
            "CALADEA BOLD ITALIC",
            "CARLITO REGULAR",
            "CARLITO BOLD",
            "CARLITO ITALIC",
            "CARLITO BOLD ITALIC",
            "PAGELLA REGULAR",
            "PAGELLA BOLD",
            "PAGELLA ITALIC",
            "PAGELLA BOLD ITALIC",
            "BONUM REGULAR",
            "BONUM BOLD",
            "BONUM ITALIC",
            "BONUM BOLD ITALIC",
            "GARAMOND REGULAR",
            "GARAMOND BOLD",
            "GARAMOND ITALIC",
            "GARAMOND BOLD ITALIC",
            "EB GARAMOND REGULAR",
            "EB GARAMOND BOLD",
            "EB GARAMOND ITALIC",
            "EB GARAMOND BOLD ITALIC",
            "URW GARAMOND",
            "URW GARAMOND NO. 8",
            "URW GARAMOND 8",
            "UTF GARAMOND-8",
            "HN",
            "HB",
            "HI",
            "HBI",
            "TN",
            "TB",
            "TI",
            "TBI",
            "CN",
            "CB",
            "CI",
            "CBI",
        )

    /**
     * Checks if the given font code or family represents a reserved built-in AlbumEasy font code.
     */
    fun isReservedCodeOrFamily(code: String): Boolean = code.trim().uppercase() in RESERVED_CODES

    /**
     * Resolves a font identifier (clean name, style variant, legacy code, or custom font)
     * to its corresponding [AlbumEasyFontOption].
     */
    fun findFontOption(
        code: String?,
        allOptions: List<AlbumEasyFontOption> = BUILT_IN_FONTS,
    ): AlbumEasyFontOption? {
        if (code.isNullOrBlank()) return null
        val trimmed = code.trim()
        allOptions.find { it.code.equals(trimmed, ignoreCase = true) }?.let { return it }
        val aliasTarget =
            when (trimmed.uppercase()) {
                "TN", "TIMES", "TIMES NEW ROMAN" -> "Times Regular"
                "TB" -> "Times Bold"
                "TI" -> "Times Italic"
                "TBI" -> "Times Bold Italic"
                "HN", "HELVETICA", "ARIAL" -> "Helvetica Regular"
                "HB" -> "Helvetica Bold"
                "HI" -> "Helvetica Italic"
                "HBI" -> "Helvetica Bold Italic"
                "CN", "COURIER", "COURIER NEW" -> "Courier Regular"
                "CB" -> "Courier Bold"
                "CI" -> "Courier Italic"
                "CBI" -> "Courier Bold Italic"
                "CALADEA", "CAMBRIA" -> "Caladea Regular"
                "CAMBRIA BOLD" -> "Caladea Bold"
                "CAMBRIA ITALIC" -> "Caladea Italic"
                "CAMBRIA BOLD ITALIC" -> "Caladea Bold Italic"
                "CARLITO", "CALIBRI" -> "Carlito Regular"
                "CALIBRI BOLD" -> "Carlito Bold"
                "CALIBRI ITALIC" -> "Carlito Italic"
                "CALIBRI BOLD ITALIC" -> "Carlito Bold Italic"
                "PAGELLA", "PALATINO", "PALATINO LINOTYPE", "TEX GYRE PAGELLA", "TEXGYRE PAGELLA" -> "Pagella Regular"
                "PALATINO BOLD", "TEX GYRE PAGELLA BOLD", "TEXGYRE PAGELLA BOLD" -> "Pagella Bold"
                "PALATINO ITALIC", "TEX GYRE PAGELLA ITALIC", "TEXGYRE PAGELLA ITALIC" -> "Pagella Italic"
                "PALATINO BOLD ITALIC", "TEX GYRE PAGELLA BOLD ITALIC", "TEXGYRE PAGELLA BOLD ITALIC" -> "Pagella Bold Italic"
                "BONUM", "BOOKMAN", "BOOKMAN OLD STYLE", "TEX GYRE BONUM", "TEXGYRE BONUM" -> "Bonum Regular"
                "BOOKMAN BOLD", "TEX GYRE BONUM BOLD", "TEXGYRE BONUM BOLD" -> "Bonum Bold"
                "BOOKMAN ITALIC", "TEX GYRE BONUM ITALIC", "TEXGYRE BONUM ITALIC" -> "Bonum Italic"
                "BOOKMAN BOLD ITALIC", "TEX GYRE BONUM BOLD ITALIC", "TEXGYRE BONUM BOLD ITALIC" -> "Bonum Bold Italic"
                "GARAMOND", "EB GARAMOND", "EBGARAMOND", "URW GARAMOND", "URW GARAMOND NO. 8", "URW GARAMOND 8", "UTF GARAMOND-8" -> "Garamond Regular"
                "GARAMOND BOLD", "EB GARAMOND BOLD", "URW GARAMOND BOLD" -> "Garamond Bold"
                "GARAMOND ITALIC", "EB GARAMOND ITALIC", "URW GARAMOND ITALIC" -> "Garamond Italic"
                "GARAMOND BOLD ITALIC", "EB GARAMOND BOLD ITALIC", "URW GARAMOND BOLD ITALIC" -> "Garamond Bold Italic"
                else -> null
            }
        if (aliasTarget != null) {
            allOptions.find { it.code.equals(aliasTarget, ignoreCase = true) }?.let { return it }
        }
        allOptions.find { it.displayName.equals(trimmed, ignoreCase = true) }?.let { return it }
        return null
    }

    /**
     * Combines standard AlbumEasy built-in fonts with configured custom fonts.
     *
     * @param customFonts List of user-configured TrueType fonts.
     * @return List of all font options available for selection.
     */
    fun getAllAvailableFonts(customFonts: List<AlbumEasyCustomFont>): List<AlbumEasyFontOption> {
        val customs =
            customFonts.map { font ->
                AlbumEasyFontOption(
                    code = font.fontName,
                    displayName = "${font.fontName} (${font.alias})",
                    isCustom = true,
                )
            }
        return BUILT_IN_FONTS + customs
    }
}
