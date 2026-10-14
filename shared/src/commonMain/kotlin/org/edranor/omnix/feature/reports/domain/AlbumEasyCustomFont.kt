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
            AlbumEasyFontOption("HN", "Helvetica Normal (HN)"),
            AlbumEasyFontOption("HB", "Helvetica Bold (HB)"),
            AlbumEasyFontOption("HI", "Helvetica Italic (HI)"),
            AlbumEasyFontOption("HBI", "Helvetica Bold Italic (HBI)"),
            AlbumEasyFontOption("TN", "Times-Roman Normal (TN)"),
            AlbumEasyFontOption("TB", "Times Bold (TB)"),
            AlbumEasyFontOption("TI", "Times Italic (TI)"),
            AlbumEasyFontOption("TBI", "Times Bold Italic (TBI)"),
            AlbumEasyFontOption("CN", "Courier Normal (CN)"),
            AlbumEasyFontOption("CB", "Courier Bold (CB)"),
            AlbumEasyFontOption("CI", "Courier Italic (CI)"),
            AlbumEasyFontOption("CBI", "Courier Bold Italic (CBI)"),
        )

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
                    code = font.alias,
                    displayName = "${font.fontName} (${font.alias})",
                    isCustom = true,
                )
            }
        return BUILT_IN_FONTS + customs
    }
}
