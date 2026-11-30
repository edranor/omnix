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

package org.edranor.omnix.importer

/**
 * Parsed metadata representation of a data file available for import.
 *
 * Extracts readable category, country, series/title, and format attributes from raw
 * filenames (including structured Colnect export patterns) to provide a rich UI experience.
 *
 * @property rawFileName The original file name with extension (e.g. "en_coins_csv_list_...csv").
 * @property title Human-readable title or series description.
 * @property country Human-readable country name, or null if unspecified.
 * @property category Human-readable category or collectible type (e.g. "Coins", "Banknotes").
 * @property format File format extension (e.g. "CSV", "JSON").
 */
data class ImportFileInfo(
    val rawFileName: String,
    val title: String,
    val country: String? = null,
    val category: String? = null,
    val format: String = "CSV",
)

/**
 * Utility parser for decoding and humanizing import file names into structured [ImportFileInfo].
 */
object ImportFileNameParser {
    private val COLNECT_PATTERN = Regex("""^[a-z]{2}_([a-zA-Z0-9_]+)_csv_list_(.*)$""", RegexOption.IGNORE_CASE)

    private val FILTER_BOUNDARY_REGEX =
        Regex(
            """_(series|theme|napkin_type|publisher|year|item_type|catalog|distribution|currency|material|face_value|tag|mint|composition|period|subtype|csv_include_minor)""",
            RegexOption.IGNORE_CASE,
        )

    private val COLNECT_COUNTRY_PREFIX = Regex("""^country_\d+-?""", RegexOption.IGNORE_CASE)

    private val DATE_RANGE_7E_REGEX = Regex("""(\d{4})7E(\d{4}|Today|present)""", RegexOption.IGNORE_CASE)

    private val MINOR_FLAG_REGEX = Regex("""_csv_include_minor_(?:true|false)""", RegexOption.IGNORE_CASE)

    private val YEAR_PARAM_REGEX =
        Regex("""(?:^|_)year_(\d{4}(?:7E(?:\d{4}|Today|present))?|\d{4}(?:-\d{4})?)""", RegexOption.IGNORE_CASE)

    private val PRIMARY_TAG_PREFIX =
        Regex(
            """^(?:_)?(?:series|theme|napkin_type|publisher|item_type|catalog|distribution|currency|material|face_value|tag|mint|composition|period|subtype)(?:_\d+)?-?""",
            RegexOption.IGNORE_CASE,
        )

    private val SECONDARY_TAG_REGEX = Regex("""_(?:publisher|series|theme|tag)_\d+-?""", RegexOption.IGNORE_CASE)

    /**
     * Parses a raw file name into structured [ImportFileInfo].
     */
    fun parse(fileName: String): ImportFileInfo {
        val extension = fileName.substringAfterLast('.', "").uppercase()
        val baseName = fileName.substringBeforeLast('.')

        val colnectMatch = COLNECT_PATTERN.find(baseName)
        if (colnectMatch != null) {
            val rawCategory = colnectMatch.groupValues[1]
            val remainder = colnectMatch.groupValues[2]

            val category = formatCategoryName(rawCategory)
            val (country, title) = parseColnectRemainder(remainder, category)

            return ImportFileInfo(
                rawFileName = fileName,
                title = title.ifBlank { baseName },
                country = country,
                category = category,
                format = extension.ifBlank { "CSV" },
            )
        }

        // Generic fallback parsing
        val cleanTitle = humanizeGenericFileName(baseName)
        val detectedCategory = detectCategoryFromFileName(baseName)

        return ImportFileInfo(
            rawFileName = fileName,
            title = cleanTitle,
            country = null,
            category = detectedCategory,
            format = extension.ifBlank { "DATA" },
        )
    }

    private fun parseColnectRemainder(
        remainder: String,
        categoryName: String,
    ): Pair<String?, String> {
        var working = remainder

        var country: String? = null
        if (working.startsWith("country_", ignoreCase = true)) {
            working = COLNECT_COUNTRY_PREFIX.replaceFirst(working, "")
            val boundaryMatch = FILTER_BOUNDARY_REGEX.find(working)
            if (boundaryMatch != null) {
                val rawCountry = working.substring(0, boundaryMatch.range.first)
                country = formatCountryName(rawCountry)
                working = working.substring(boundaryMatch.range.first)
            } else {
                country = formatCountryName(working)
                return Pair(country, "All $categoryName")
            }
        }

        val cleanedTitle = cleanColnectTitle(working)
        return Pair(country, cleanedTitle.ifBlank { "All $categoryName" })
    }

    private fun cleanColnectTitle(rawTitle: String): String {
        var text = rawTitle

        // Remove trailing minor flag
        text = MINOR_FLAG_REGEX.replace(text, "")

        // Extract and format year parameter if present
        var extractedYear: String? = null
        val yearMatch = YEAR_PARAM_REGEX.find(text)
        if (yearMatch != null) {
            val rawYearVal = yearMatch.groupValues[1]
            extractedYear =
                DATE_RANGE_7E_REGEX.replace(rawYearVal) { match ->
                    "${match.groupValues[1]}–${match.groupValues[2]}"
                }
            text = YEAR_PARAM_REGEX.replace(text, "")
        }

        // Remove primary tag prefix (e.g. ^_series_1234-)
        text = PRIMARY_TAG_PREFIX.replaceFirst(text, "")

        // Replace 7E in date ranges (e.g. 19527E1970 -> 1952–1970)
        text =
            DATE_RANGE_7E_REGEX.replace(text) { match ->
                "${match.groupValues[1]}–${match.groupValues[2]}"
            }

        // Replace secondary tags (e.g. publisher_1119- -> " - ")
        text = SECONDARY_TAG_REGEX.replace(text, " - ")

        // Replace _-_ with " - "
        text = text.replace("_-_", " - ")

        // Replace single underscores with spaces
        text = text.replace('_', ' ')

        // Collapse whitespace and trim hyphens/spaces
        text = text.replace(Regex("""\s+"""), " ").trim().trim('-', ' ')

        return when {
            text.isNotBlank() && extractedYear != null -> {
                if (text.contains(extractedYear)) {
                    text
                } else {
                    "$text ($extractedYear)"
                }
            }
            text.isBlank() && extractedYear != null -> {
                if (extractedYear.contains("–") || extractedYear.contains("-")) {
                    "Years $extractedYear"
                } else {
                    "Year $extractedYear"
                }
            }
            else -> text
        }
    }

    private fun formatCountryName(rawCountry: String): String {
        val cleaned = rawCountry.replace('_', ' ').trim()
        return when (cleaned) {
            "United Kingdom of Great Britain Northern Ireland" -> "United Kingdom"
            "United States of America" -> "United States"
            else -> cleaned
        }
    }

    private fun formatCategoryName(rawCategory: String): String {
        return when (rawCategory.lowercase()) {
            "coins" -> "Coins"
            "banknotes" -> "Banknotes"
            "stamps" -> "Stamps"
            "comics" -> "Comics"
            "postcards" -> "Postcards"
            "paper_napkins" -> "Paper Napkins"
            "tokens" -> "Tokens"
            "medals" -> "Medals"
            "bankcards" -> "Bankcards"
            "transportation_tickets" -> "Transportation Tickets"
            "lottery_tickets" -> "Lottery Tickets"
            "phonecards" -> "Phonecards"
            "stickers" -> "Stickers"
            "tea_bags" -> "Tea Bags"
            "sugar_packets" -> "Sugar Packets"
            "drink_coasters" -> "Drink Coasters"
            "pocket_calendars" -> "Pocket Calendars"
            else ->
                rawCategory.replace('_', ' ').split(" ").joinToString(" ") { word ->
                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
        }
    }

    private fun humanizeGenericFileName(baseName: String): String {
        val clean = baseName.replace('_', ' ').replace('-', ' ')
        return clean.replace(Regex("""\s+"""), " ").trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
    }

    private fun detectCategoryFromFileName(baseName: String): String? {
        val lower = baseName.lowercase()
        return when {
            lower.contains("stamp") -> "Stamps"
            lower.contains("coin") -> "Coins"
            lower.contains("banknote") || lower.contains("currency") -> "Banknotes"
            lower.contains("comic") -> "Comics"
            lower.contains("postcard") -> "Postcards"
            lower.contains("reference") -> "Reference Data"
            else -> null
        }
    }
}
