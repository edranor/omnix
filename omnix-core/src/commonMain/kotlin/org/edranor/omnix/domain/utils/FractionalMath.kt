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
                25 -> "1/4"
                50 -> "1/2"
                75 -> "3/4"
                else -> return value.toString().removeSuffix(".0")
            }

        return if (intPart > 0) "$intPart $fractionString" else fractionString
    }

    /**
     * Replaces ASCII fractions (1/2, 1/4, 3/4, etc.) with their standard Unicode equivalents.
     * E.g. "1/2d" -> "½d", "1/2 Farthing" -> "½ Farthing", "2 1/2 Cents" -> "2½ Cents".
     */
    fun replaceFractionsWithUnicode(text: String): String {
        return text
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/2\b"""), "$1½")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/4\b"""), "$1¼")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*3/4\b"""), "$1¾")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/3\b"""), "$1⅓")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*2/3\b"""), "$1⅔")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/5\b"""), "$1⅕")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*2/5\b"""), "$1⅖")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*3/5\b"""), "$1⅗")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*4/5\b"""), "$1⅘")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/6\b"""), "$1⅙")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*5/6\b"""), "$1⅚")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*1/8\b"""), "$1⅛")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*3/8\b"""), "$1⅜")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*5/8\b"""), "$1⅝")
            .replace(Regex("""\b(\d+)\s*[-\s]\s*7/8\b"""), "$1⅞")
            .replace(Regex("""\b1/2\b|1/2(?=[a-zA-Z])"""), "½")
            .replace(Regex("""\b5/10\b|5/10(?=[a-zA-Z])"""), "½")
            .replace(Regex("""\b1/4\b|1/4(?=[a-zA-Z])"""), "¼")
            .replace(Regex("""\b3/4\b|3/4(?=[a-zA-Z])"""), "¾")
            .replace(Regex("""\b1/3\b|1/3(?=[a-zA-Z])"""), "⅓")
            .replace(Regex("""\b2/3\b|2/3(?=[a-zA-Z])"""), "⅔")
            .replace(Regex("""\b1/5\b|1/5(?=[a-zA-Z])"""), "⅕")
            .replace(Regex("""\b2/5\b|2/5(?=[a-zA-Z])"""), "⅖")
            .replace(Regex("""\b3/5\b|3/5(?=[a-zA-Z])"""), "⅗")
            .replace(Regex("""\b4/5\b|4/5(?=[a-zA-Z])"""), "⅘")
            .replace(Regex("""\b1/6\b|1/6(?=[a-zA-Z])"""), "⅙")
            .replace(Regex("""\b5/6\b|5/6(?=[a-zA-Z])"""), "⅚")
            .replace(Regex("""\b1/8\b|1/8(?=[a-zA-Z])"""), "⅛")
            .replace(Regex("""\b3/8\b|3/8(?=[a-zA-Z])"""), "⅜")
            .replace(Regex("""\b5/8\b|5/8(?=[a-zA-Z])"""), "⅝")
            .replace(Regex("""\b7/8\b|7/8(?=[a-zA-Z])"""), "⅞")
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
