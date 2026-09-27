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

package org.edranor.omnix.core.utils

/**
 * Natural / alphanumeric comparator for human-friendly string ordering.
 * Compares sequences of digits numerically and text segments lexicographically
 * (case-insensitively). Blank and null values are sorted last.
 */
object AlphanumericComparator : Comparator<String?> {
    private val TOKEN_REGEX = Regex("(\\d+)|(\\D+)")

    override fun compare(
        a: String?,
        b: String?,
    ): Int {
        if (a == null && b == null) return 0
        if (a == null) return 1
        if (b == null) return -1

        val trimmedA = a.trim()
        val trimmedB = b.trim()
        if (trimmedA.isEmpty() && trimmedB.isEmpty()) return 0
        if (trimmedA.isEmpty()) return 1
        if (trimmedB.isEmpty()) return -1

        val tokensA = TOKEN_REGEX.findAll(trimmedA).map { it.value }.toList()
        val tokensB = TOKEN_REGEX.findAll(trimmedB).map { it.value }.toList()

        val minSize = minOf(tokensA.size, tokensB.size)
        for (i in 0 until minSize) {
            val tokenA = tokensA[i]
            val tokenB = tokensB[i]

            val numA = tokenA.toLongOrNull()
            val numB = tokenB.toLongOrNull()

            val cmp =
                if (numA != null && numB != null) {
                    numA.compareTo(numB)
                } else {
                    tokenA.compareTo(tokenB, ignoreCase = true)
                }
            if (cmp != 0) return cmp
        }
        return tokensA.size.compareTo(tokensB.size)
    }
}
