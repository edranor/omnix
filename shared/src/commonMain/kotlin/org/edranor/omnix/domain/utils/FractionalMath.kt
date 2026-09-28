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

package org.edranor.omnix.domain.utils

import kotlin.math.round

/**
 * Utility object for parsing and formatting fractional numbers, including Unicode fractions.
 */
object FractionalMath {
    /**
     * Parses a string representation of a number, including fractions, to a Double.
     *
     * @param value The string to parse.
     * @return The parsed Double value, or null if parsing fails.
     */
    @Suppress("NestedBlockDepth")
    fun parseToDouble(value: String): Double? {
        val clean = value.replace(",", ".")
        val doubleVal = clean.toDoubleOrNull()
        if (doubleVal != null) return doubleVal

        // Try basic mathematical operations (blocks of stamps, surcharges)
        // E.g., "4 x 10", "4 * 10", "10 + 5"
        val opMatch = Regex("""^([\d.]+)\s*([xX*+])\s*([\d.]+)$""").find(clean.trim())
        if (opMatch != null) {
            val part1 = opMatch.groupValues[1].toDoubleOrNull()
            val op = opMatch.groupValues[2].lowercase()
            val part2 = opMatch.groupValues[3].toDoubleOrNull()

            if (part1 != null && part2 != null) {
                return if (op == "+") part1 + part2 else part1 * part2
            }
        }

        // Try unicode fractions
        val unicodeFractions =
            mapOf(
                "¼" to 0.25,
                "½" to 0.5,
                "¾" to 0.75,
                "⅓" to 0.333333,
                "⅔" to 0.666667,
                "⅕" to 0.2,
                "⅖" to 0.4,
                "⅗" to 0.6,
                "⅘" to 0.8,
                "⅙" to 0.166667,
                "⅚" to 0.833333,
                "⅛" to 0.125,
                "⅜" to 0.375,
                "⅝" to 0.625,
                "⅞" to 0.875,
            )

        // Try direct unicode fraction match
        unicodeFractions[clean]?.let { return it }

        // Try unicode fraction appended without a space (e.g., "11½")
        val lastChar = clean.lastOrNull()?.toString()
        if (lastChar != null && unicodeFractions.containsKey(lastChar)) {
            val wholePart = clean.dropLast(1).trim()
            if (wholePart.isNotEmpty()) {
                val whole = wholePart.toDoubleOrNull()
                if (whole != null) {
                    return whole + unicodeFractions.getValue(lastChar)
                }
            }
        }

        // Try mixed fractions like "1 ½" or "1 1/2"
        val parts = clean.trim().split(Regex("\\s+"))
        if (parts.size == 2) {
            val whole = parts[0].toDoubleOrNull()
            if (whole != null) {
                // Check if second part is a unicode fraction
                val frac = unicodeFractions[parts[1]]
                if (frac != null) return whole + frac

                // Check if second part is "a/b"
                val slashParts = parts[1].split("/")
                if (slashParts.size == 2) {
                    val num = slashParts[0].toDoubleOrNull()
                    val den = slashParts[1].toDoubleOrNull()
                    if (num != null && den != null && den != 0.0) {
                        return whole + (num / den)
                    }
                }
            }
        }

        // Try strict fraction like "1/2"
        val slashParts = clean.split("/")
        if (slashParts.size == 2) {
            val num = slashParts[0].toDoubleOrNull()
            val den = slashParts[1].toDoubleOrNull()
            if (num != null && den != null && den != 0.0) {
                return num / den
            }
        }

        return null
    }

    /**
     * Formats a Double value into a string with Unicode fractions if applicable.
     *
     * @param value The Double value to format.
     * @return The formatted string representation.
     */
    fun formatFraction(value: Double): String {
        val rounded = round(value * 100).toInt()
        val intPart = value.toInt()
        val fractionPart = rounded % 100

        val fractionString =
            when (fractionPart) {
                25 -> "¼"
                50 -> "½"
                75 -> "¾"
                else -> return value.toString().removeSuffix(".0")
            }

        return if (intPart > 0) "$intPart $fractionString" else fractionString
    }

    /**
     * Strips currency symbols and non-numeric/fraction characters from a face value string.
     * E.g., "½d" -> "½", "1d" -> "1", "1½d" -> "1½", "10 c" -> "10", "£5" -> "5".
     */
    fun extractRawFaceValue(value: String?): String? {
        if (value.isNullOrBlank()) return null
        val stripped = value.replace(Regex("[^0-9/.,\\s½¼¾⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]"), "").trim()
        return stripped.ifBlank { value.trim() }
    }
}
