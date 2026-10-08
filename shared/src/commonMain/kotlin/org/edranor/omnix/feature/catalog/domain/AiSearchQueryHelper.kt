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
    private val SERIES_SUFFIX_REGEX = Regex("(?i)\\s*\\b(issue|series|set)\\b\\s*$")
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

        // 1. Country & Year (The most robust cross-catalog combination)
        val country = data.country?.trim()?.takeIf { it.isNotBlank() }
        val year = data.year?.trim()?.takeIf { it.isNotBlank() }
        if (country != null && year != null) {
            options.add(AiSearchOption(label = "$country ($year)", query = "$country $year"))
        } else if (country != null) {
            options.add(AiSearchOption(label = country, query = country))
        } else if (year != null) {
            options.add(AiSearchOption(label = "Year $year", query = year))
        }

        // 2. Catalog Numbers
        val catalogCodes = splitCatalogNumbers(data.catalogNumber)
        for (code in catalogCodes) {
            options.add(AiSearchOption(label = "Cat #: $code", query = code))
        }

        // 3. Series
        val series = data.series?.trim()?.takeIf { it.isNotBlank() }
        if (series != null) {
            val clean = cleanSeries(series)
            if (clean.isNotBlank()) {
                options.add(AiSearchOption(label = "Series: $clean", query = clean))
            }
        }

        return options
    }

    /**
     * Determines the optimal default query when clicking 'Search in Catalog'.
     *
     * Prioritizes the most targeted specific filter (Country + Series) to avoid overly broad search
     * results in prolific issuing countries, falling back to Country + Year, catalog numbers, or series.
     * Specifically excludes denomination because face values are formatted in divergent notations
     * across catalogs (e.g. '3d' vs '3 d - British penny'), causing free-text multi-term conjunctions to fail.
     */
    fun computeDefaultCatalogSearchQuery(data: AiIdentificationData): String {
        val country = data.country?.trim()?.takeIf { it.isNotBlank() }
        val series = data.series?.trim()?.takeIf { it.isNotBlank() }?.let { cleanSeries(it) }?.takeIf { it.isNotBlank() }
        val year = data.year?.trim()?.takeIf { it.isNotBlank() }

        // 1. Country + Series is the most specific, targeted query (e.g. "Great Britain Stamp Centenary")
        if (country != null && series != null) {
            return "$country $series"
        }
        // 2. Country + Year fallback (e.g. "Great Britain 1940")
        if (country != null && year != null) {
            return "$country $year"
        }
        // 3. First catalog code if available
        val catalogCodes = splitCatalogNumbers(data.catalogNumber)
        if (catalogCodes.isNotEmpty()) {
            return catalogCodes.first()
        }
        // 4. Series only
        if (series != null) return series
        if (country != null) return country
        if (year != null) return year
        return ""
    }
}
