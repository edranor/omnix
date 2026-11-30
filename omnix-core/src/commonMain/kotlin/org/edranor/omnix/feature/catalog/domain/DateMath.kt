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

    if (parts.size == 1 && yearPart.length == 8) {
        val y = yearPart.substring(0, 4).toLongOrNull() ?: return null
        val m = yearPart.substring(4, 6).toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
        val d = yearPart.substring(6, 8).toLongOrNull()?.coerceIn(1L, 31L) ?: 1L
        return y * 10000 + m * 100 + d
    }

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
