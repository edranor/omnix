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

package org.edranor.omnix.feature.catalog.domain

/**
 * Components extracted from a catalog reference code (e.g. "GB 1142", "SG 516a").
 *
 * @property prefix Optional letter/text prefix (e.g. "GB", "SG", "Sc").
 * @property number Optional numeric value for natural ordering (e.g. 1142.0, 516.0).
 * @property suffix Optional trailing letter/qualifier (e.g. "a", "-1").
 */
data class CatalogCodeComponents(
    val prefix: String?,
    val number: Double?,
    val suffix: String?,
)

/**
 * Utility parser for splitting catalog reference codes into prefix, number, and suffix components.
 */
object CatalogCodeParser {
    private val CODE_REGEX = Regex("""^(.*?)(\d+(?:\.\d+)?)(.*)$""")

    /**
     * Parses a catalog code string into its prefix, number, and suffix components.
     *
     * @param code The raw catalog reference string.
     * @return [CatalogCodeComponents] with separated parts.
     */
    fun parse(code: String?): CatalogCodeComponents {
        if (code.isNullOrBlank()) {
            return CatalogCodeComponents(prefix = null, number = null, suffix = null)
        }
        val trimmed = code.trim()
        val match =
            CODE_REGEX.find(trimmed) ?: return CatalogCodeComponents(
                prefix = trimmed,
                number = null,
                suffix = null,
            )

        val rawPrefix = match.groupValues[1].trim()
        val prefix = rawPrefix.ifEmpty { null }
        val number = match.groupValues[2].toDoubleOrNull()
        val rawSuffix = match.groupValues[3].trim()
        val suffix = rawSuffix.ifEmpty { null }

        return CatalogCodeComponents(
            prefix = prefix,
            number = number,
            suffix = suffix,
        )
    }
}
