package org.edranor.timbrix.feature.catalog.domain

/**
 * Parses a date string into a numerical format YYYYMMDD.
 * Returns null if the date cannot be parsed.
 *
 * @param date The date string to parse.
 * @return A Long representing the date, or null if parsing fails.
 */
fun parseDateToNum(date: String?): Long? {
    if (date.isNullOrBlank()) return null

    // Split on typical date separators
    val parts = date.split(Regex("[\\-/. ]+"))
    if (parts.isEmpty()) return null

    val yearPart = parts[0].filter { it.isDigit() }
    if (yearPart.isEmpty()) return null
    val year = yearPart.toLongOrNull() ?: return null

    var month = 1L
    var day = 1L

    if (parts.size > 1) {
        val monthPart = parts[1].filter { it.isDigit() }
        if (monthPart.isNotEmpty()) {
            month = monthPart.toLongOrNull() ?: 1L
            if (month < 1L) month = 1L
            if (month > 12L) month = 12L
        }
    }

    if (parts.size > 2) {
        val dayPart = parts[2].filter { it.isDigit() }
        if (dayPart.isNotEmpty()) {
            day = dayPart.toLongOrNull() ?: 1L
            if (day < 1L) day = 1L
            if (day > 31L) day = 31L
        }
    }

    return year * 10000 + month * 100 + day
}
