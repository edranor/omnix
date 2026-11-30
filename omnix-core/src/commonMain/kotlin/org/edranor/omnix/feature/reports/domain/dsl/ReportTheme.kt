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

package org.edranor.omnix.feature.reports.domain.dsl

import kotlinx.serialization.Serializable
import org.edranor.omnix.core.serialization.AppJson

/**
 * Visual design tokens defining the aesthetic styling of generated reports.
 *
 * Consumed identically by:
 * - Direct PDF Emitter (vector fills, line strokes, font choices)
 * - HTML Emitter (CSS custom properties / variables)
 * - Compose Viewer (MaterialTheme surface and color mappings)
 */
@Serializable
data class ReportTheme(
    val id: String,
    val name: String,
    val accentColor: String = "#0969da",
    val surfaceColor: String = "#ffffff",
    val zebraColor: String = "#f6f8fa",
    val borderColor: String = "#d0d7de",
    val textColorPrimary: String = "#1f2328",
    val textColorSecondary: String = "#656d76",
    val fontFamily: String = "Helvetica",
    val titleFontFamily: String? = null,
    val tableDensity: String = "normal",
    val cardRadiusMm: Double = 3.0,
    val isDark: Boolean = false,
) {
    /**
     * Converts theme design tokens into standard CSS custom properties for HTML injection.
     */
    fun toCssVariables(): String =
        """
        :root {
            --accent-color: $accentColor;
            --surface-color: $surfaceColor;
            --zebra-color: $zebraColor;
            --border-color: $borderColor;
            --text-primary: $textColorPrimary;
            --text-secondary: $textColorSecondary;
            --font-family: ${titleFontFamily ?: fontFamily}, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            --card-radius: ${cardRadiusMm}mm;
        }
        """.trimIndent()

    companion object {
        val EXECUTIVE_NAVY =
            ReportTheme(
                id = "executive_navy",
                name = "Executive Navy",
                accentColor = "#0969da",
                surfaceColor = "#ffffff",
                zebraColor = "#f6f8fa",
                borderColor = "#d0d7de",
                textColorPrimary = "#1f2328",
                textColorSecondary = "#656d76",
                fontFamily = "Helvetica",
                titleFontFamily = "Times",
                tableDensity = "normal",
                cardRadiusMm = 2.5,
                isDark = false,
            )

        val MODERN_DARK =
            ReportTheme(
                id = "modern_dark",
                name = "Modern Dark",
                accentColor = "#58a6ff",
                surfaceColor = "#161b22",
                zebraColor = "#21262d",
                borderColor = "#30363d",
                textColorPrimary = "#f0f6fc",
                textColorSecondary = "#8b949e",
                fontFamily = "Helvetica",
                tableDensity = "normal",
                cardRadiusMm = 4.0,
                isDark = true,
            )

        val CLASSIC_PARCHMENT =
            ReportTheme(
                id = "classic_parchment",
                name = "Classic Parchment",
                accentColor = "#8b0000",
                surfaceColor = "#fdfbf7",
                zebraColor = "#f7f3eb",
                borderColor = "#e2d9cc",
                textColorPrimary = "#2c2416",
                textColorSecondary = "#706352",
                fontFamily = "Times",
                tableDensity = "normal",
                cardRadiusMm = 1.5,
                isDark = false,
            )

        val COMPACT_LEDGER =
            ReportTheme(
                id = "compact_ledger",
                name = "Compact Ledger",
                accentColor = "#1b4965",
                surfaceColor = "#ffffff",
                zebraColor = "#f0f4f8",
                borderColor = "#bcccdc",
                textColorPrimary = "#102a43",
                textColorSecondary = "#486581",
                fontFamily = "Helvetica",
                tableDensity = "compact",
                cardRadiusMm = 0.0,
                isDark = false,
            )

        val BUILT_IN_THEMES =
            listOf(
                EXECUTIVE_NAVY,
                MODERN_DARK,
                CLASSIC_PARCHMENT,
                COMPACT_LEDGER,
            )

        /** Resolves a [ReportTheme] by ID or name, falling back to [EXECUTIVE_NAVY]. */
        fun fromId(id: String?): ReportTheme {
            val normalized = id?.trim()?.lowercase() ?: return EXECUTIVE_NAVY
            return BUILT_IN_THEMES.find { it.id == normalized || it.name.lowercase() == normalized }
                ?: EXECUTIVE_NAVY
        }

        /** Deserializes a [ReportTheme] from a JSON string. */
        fun fromJson(json: String): ReportTheme = AppJson.decodeFromString(serializer(), json)

        /** Serializes a [ReportTheme] to a JSON string. */
        fun toJson(theme: ReportTheme): String = AppJson.encodeToString(serializer(), theme)
    }
}
