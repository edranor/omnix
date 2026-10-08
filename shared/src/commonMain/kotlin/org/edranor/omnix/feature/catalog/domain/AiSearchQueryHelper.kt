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

import org.edranor.omnix.core.domain.tools.AiIdentificationData

/**
 * Represents a distinct, actionable catalog search option derived from Gemini AI stamp identification.
 *
 * @property label User-facing label displayed on the chip or button (e.g. "Cat #: SG 484").
 * @property query Search query string passed to the catalog search engine.
 */
data class AiSearchOption(
    val label: String,
    val query: String,
)

/**
 * Helper utility for generating robust, philatelically sound catalog search queries from AI identification results.
 */
object AiSearchQueryHelper {
    private val SERIES_SUFFIX_REGEX = Regex("(?i)\\s*\\b(issue|series|set|definitives?)\\b\\s*$")
    private val DELIMITER_REGEX = Regex("[,;/|]+")

    /**
     * Cleans common redundant descriptor suffixes from stamp series names (e.g. "Stamp Centenary Issue" -> "Stamp Centenary").
     */
    fun cleanSeries(series: String?): String {
        if (series.isNullOrBlank()) return ""
        val trimmed = series.trim()
        val stripped = trimmed.replace(SERIES_SUFFIX_REGEX, "").trim()
        return if (stripped.length >= 3) stripped else trimmed
    }

    /**
     * Splits potentially delimited catalog numbers (e.g. "SG 484, Scott 257") into individual codes.
     */
    fun splitCatalogNumbers(catalogNumber: String?): List<String> {
        if (catalogNumber.isNullOrBlank()) return emptyList()
        return catalogNumber
            .split(DELIMITER_REGEX)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /**
     * Extracts distinct, actionable search options from [data].
     */
    fun getSearchOptions(data: AiIdentificationData): List<AiSearchOption> {
        val options = mutableListOf<AiSearchOption>()

        // 1. Catalog Numbers (highest specificity for both definitives and commemoratives)
        val catalogCodes = splitCatalogNumbers(data.catalogNumber)
        for (code in catalogCodes) {
            options.add(AiSearchOption(label = "Cat #: $code", query = code))
        }

        // 2. Set + Denomination (essential for pinpointing definitives like "Machin 14p" or "Wilding 2d")
        val series = data.series?.trim()?.takeIf { it.isNotBlank() }?.let { cleanSeries(it) }?.takeIf { it.isNotBlank() }
        val denomination = data.denomination?.trim()?.takeIf { it.isNotBlank() }
        if (series != null && denomination != null) {
            options.add(AiSearchOption(label = "Set: $series $denomination", query = "set:\"$series\" $denomination"))
        }

        // 3. Set / Series alone
        if (series != null) {
            options.add(AiSearchOption(label = "Set: $series", query = "set:\"$series\""))
        }

        // 4. Country & Year (The most robust cross-catalog combination for commemoratives and dated issues)
        val country = data.country?.trim()?.takeIf { it.isNotBlank() }
        val year = data.year?.trim()?.takeIf { it.isNotBlank() }
        if (country != null && year != null) {
            options.add(AiSearchOption(label = "$country ($year)", query = "$country $year"))
        } else if (country != null) {
            options.add(AiSearchOption(label = country, query = country))
        } else if (year != null) {
            options.add(AiSearchOption(label = "Year $year", query = year))
        }

        return options
    }

    /**
     * Determines the optimal default query when clicking 'Search in Catalog'.
     *
     * Prioritizes exact catalog numbers first, then targeted Set + Denomination for definitives,
     * falling back to Country + Year for commemoratives/dated issues, or Set/Country alone.
     */
    fun computeDefaultCatalogSearchQuery(data: AiIdentificationData): String {
        // 1. Exact catalog code if available (pinpoints both definitives and commemoratives)
        val catalogCodes = splitCatalogNumbers(data.catalogNumber)
        if (catalogCodes.isNotEmpty()) {
            return catalogCodes.first()
        }

        val series = data.series?.trim()?.takeIf { it.isNotBlank() }?.let { cleanSeries(it) }?.takeIf { it.isNotBlank() }
        val denomination = data.denomination?.trim()?.takeIf { it.isNotBlank() }
        val country = data.country?.trim()?.takeIf { it.isNotBlank() }
        val year = data.year?.trim()?.takeIf { it.isNotBlank() }

        // 2. Set + Denomination (ideal for definitives like "Machin 14p")
        if (series != null && denomination != null) {
            return "set:\"$series\" $denomination"
        }

        // 3. Country + Year (ideal for commemoratives and dated issues, e.g. "Great Britain 1940")
        if (country != null && year != null) {
            return "$country $year"
        }

        // 4. Set alone (e.g. set:"Machin")
        if (series != null) {
            return "set:\"$series\""
        }

        // 5. Country or Year fallback
        if (country != null) return country
        if (year != null) return year
        return ""
    }
}
