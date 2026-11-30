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

package org.edranor.omnix.feature.reports.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Resolves layout hints and row distribution strategies for album page items.
 */
object PageLayoutHintResolver {
    /**
     * Default presets for common philatelic row layouts.
     */
    val DEFAULT_PAGE_LAYOUT_PRESETS: List<Pair<String, String>> =
        listOf(
            "Default / Flow" to "",
            "Balanced" to "balanced",
            "Max 3 per row" to "3",
            "Max 4 per row" to "4",
            "Max 5 per row" to "5",
            "Pyramid (2, 3, 2)" to "2, 3, 2",
            "Diamond (3, 4, 3)" to "3, 4, 3",
            "Pyramid / Diamond" to "pyramid",
            "Inverted Pyramid" to "inverted-pyramid",
        )

    /**
     * Determines whether the given layout hint specifies grouping stamps by physical size.
     *
     * @param hint User-specified layout hint (e.g. "size", "group-by-size", "size:4", "size, 3").
     * @return True if the hint requests grouping items by size.
     */
    fun isGroupBySize(hint: String?): Boolean {
        if (hint.isNullOrBlank()) return false
        val prefix = hint.trim().lowercase().split(':', ',', ' ', '-').firstOrNull() ?: ""
        return prefix == "size" || hint.trim().lowercase().startsWith("group-by-size")
    }

    /**
     * Parses the optional max-items-per-row modifier from a group-by-size hint (e.g. "size, 4" -> 4).
     *
     * @param hint User-specified layout hint.
     * @return Parsed positive maximum per row, or null if unspecified.
     */
    fun parseGroupBySizeMax(hint: String?): Int? {
        if (!isGroupBySize(hint)) return null
        val cleaned = hint?.trim()?.lowercase() ?: return null
        val digits = cleaned.removePrefix("group-by-size").removePrefix("size").filter { it.isDigit() }
        return digits.toIntOrNull()?.takeIf { it > 0 }
    }

    /**
     * Parses the optional maximum items per row specified in a layout hint (e.g. "max: 4", "4", "size, 2").
     */
    fun parseMaxPerRow(hint: String?): Int? {
        if (hint.isNullOrBlank()) return null
        val cleaned = hint.trim().lowercase()
        if (isGroupBySize(cleaned)) {
            return parseGroupBySizeMax(cleaned)
        }
        if (cleaned.startsWith("max:") || cleaned.startsWith("max ")) {
            return cleaned.removePrefix("max:").removePrefix("max").trim().toIntOrNull()?.takeIf { it > 0 }
        }
        return cleaned.toIntOrNull()?.takeIf { it > 0 }
    }

    /**
     * Returns human-readable label for a layout hint preset.
     */
    fun getLayoutPresetLabel(hint: String?): String {
        if (hint.isNullOrBlank()) return "Default / Flow"
        val trimmed = hint.trim()
        val match = DEFAULT_PAGE_LAYOUT_PRESETS.firstOrNull { it.second.equals(trimmed, ignoreCase = true) }
        if (match != null) return match.first
        if (isGroupBySize(trimmed)) {
            val maxPerRow = parseGroupBySizeMax(trimmed)
            return if (maxPerRow != null) "Group by Size (Max $maxPerRow per row)" else "Group by Size"
        }
        return "Custom: $trimmed"
    }

    /**
     * Resolves the target number of items for each row on a page.
     *
     * @param itemCount Total number of items to distribute across rows.
     * @param hint User-specified layout hint (e.g. "3, 4, 3", "3", "balanced", "pyramid", etc.).
     * @param maxFitPerRow Maximum number of items that physically fit horizontally across the page width.
     * @return List of item counts per row summing to [itemCount].
     */
    fun resolveRowCounts(
        itemCount: Int,
        hint: String?,
        maxFitPerRow: Int = 5,
    ): List<Int> {
        if (itemCount <= 0) return emptyList()
        val effectiveMax = max(1, maxFitPerRow)
        val cleaned = hint?.trim()?.lowercase() ?: ""

        return when {
            cleaned.isBlank() -> greedyRowCounts(itemCount, effectiveMax)
            isGroupBySize(cleaned) -> {
                val groupMax = parseGroupBySizeMax(cleaned)
                val rowCap = if (groupMax != null) min(groupMax, effectiveMax) else effectiveMax
                balancedRowCounts(itemCount, rowCap)
            }
            isExplicitPattern(cleaned) -> parseExplicitPattern(itemCount, cleaned, effectiveMax)
            cleaned == "balanced" -> balancedRowCounts(itemCount, effectiveMax)
            cleaned == "pyramid" || cleaned == "diamond" -> pyramidRowCounts(itemCount, effectiveMax)
            cleaned == "inverted-pyramid" -> invertedPyramidRowCounts(itemCount, effectiveMax)
            isMaxConstraint(cleaned) -> parseMaxConstraint(itemCount, cleaned, effectiveMax)
            else -> greedyRowCounts(itemCount, effectiveMax)
        }
    }

    private fun isExplicitPattern(hint: String): Boolean =
        hint.contains(',') || hint.contains(';') || (hint.contains(' ') && hint.any { it.isDigit() })

    private fun isMaxConstraint(hint: String): Boolean = hint.toIntOrNull() != null || hint.startsWith("max:") || hint.startsWith("max ")

    private fun greedyRowCounts(
        itemCount: Int,
        maxFitPerRow: Int,
    ): List<Int> {
        val result = mutableListOf<Int>()
        var remaining = itemCount
        while (remaining > 0) {
            val count = min(remaining, maxFitPerRow)
            result.add(count)
            remaining -= count
        }
        return result
    }

    private fun parseExplicitPattern(
        itemCount: Int,
        patternStr: String,
        maxFitPerRow: Int,
    ): List<Int> {
        val tokens = patternStr.split(',', ';', ' ', '-').map { it.trim() }.filter { it.isNotBlank() }
        val counts = tokens.mapNotNull { it.toIntOrNull() }.filter { it > 0 }
        if (counts.isEmpty()) return greedyRowCounts(itemCount, maxFitPerRow)

        val result = mutableListOf<Int>()
        var remaining = itemCount
        var patternIndex = 0

        while (remaining > 0) {
            val desired = if (patternIndex < counts.size) counts[patternIndex] else counts.last()
            val rowCap = min(desired, maxFitPerRow)
            val take = min(remaining, rowCap)
            result.add(take)
            remaining -= take
            patternIndex++
        }

        return result
    }

    private fun parseMaxConstraint(
        itemCount: Int,
        hint: String,
        maxFitPerRow: Int,
    ): List<Int> {
        val maxItems =
            hint.removePrefix("max:")
                .removePrefix("max")
                .trim()
                .toIntOrNull() ?: maxFitPerRow
        val effectiveCap = max(1, min(maxItems, maxFitPerRow))
        return greedyRowCounts(itemCount, effectiveCap)
    }

    /**
     * Distributes items evenly across rows so that no row exceeds [maxPerRow]
     * and row sizes differ by at most 1 item (eliminates orphaned single-item rows).
     */
    fun balancedRowCounts(
        itemCount: Int,
        maxPerRow: Int,
    ): List<Int> {
        if (itemCount <= 0) return emptyList()
        val cap = max(1, maxPerRow)
        val numRows = max(1, ceil(itemCount.toDouble() / cap).toInt())
        val baseCount = itemCount / numRows
        val extra = itemCount % numRows

        val result = mutableListOf<Int>()
        for (i in 0 until numRows) {
            result.add(baseCount + if (i < extra) 1 else 0)
        }
        return result
    }

    /**
     * Philatelic pyramid / diamond shape: rows have fewer stamps on outside rows
     * and more in the center rows.
     */
    fun pyramidRowCounts(
        itemCount: Int,
        maxFitPerRow: Int,
    ): List<Int> {
        if (itemCount <= 0) return emptyList()
        if (itemCount <= 2 || maxFitPerRow == 1) return greedyRowCounts(itemCount, maxFitPerRow)

        return when (itemCount) {
            3 -> if (maxFitPerRow >= 2) listOf(1, 2) else listOf(1, 1, 1)
            4 -> if (maxFitPerRow >= 2) listOf(2, 2) else listOf(1, 1, 1, 1)
            5 -> if (maxFitPerRow >= 3) listOf(1, 3, 1) else listOf(2, 3)
            6 -> if (maxFitPerRow >= 3) listOf(2, 2, 2) else listOf(3, 3)
            7 -> if (maxFitPerRow >= 3) listOf(2, 3, 2) else listOf(4, 3)
            8 -> if (maxFitPerRow >= 4) listOf(2, 4, 2) else listOf(3, 2, 3)
            9 -> if (maxFitPerRow >= 4) listOf(2, 5, 2).takeIf { maxFitPerRow >= 5 } ?: listOf(3, 3, 3) else listOf(3, 3, 3)
            10 -> if (maxFitPerRow >= 4) listOf(3, 4, 3) else listOf(4, 3, 3)
            11 -> if (maxFitPerRow >= 4) listOf(3, 5, 3).takeIf { maxFitPerRow >= 5 } ?: listOf(3, 4, 4) else listOf(4, 4, 3)
            12 -> if (maxFitPerRow >= 5) listOf(3, 6, 3).takeIf { maxFitPerRow >= 6 } ?: listOf(4, 4, 4) else listOf(4, 4, 4)
            else -> {
                // For larger item counts, balance into 3 or 4 rows with wider middle
                val balanced = balancedRowCounts(itemCount, maxFitPerRow)
                if (balanced.size >= 3 && balanced[0] >= 2) {
                    val first = balanced.first() - 1
                    val mid = balanced.subList(1, balanced.size - 1).toMutableList()
                    val last = balanced.last() - 1
                    mid[0] = mid[0] + 2
                    listOf(first) + mid + listOf(last)
                } else {
                    balanced
                }
            }
        }
    }

    /**
     * Philatelic inverted pyramid shape: top rows have more stamps, tapering down.
     */
    fun invertedPyramidRowCounts(
        itemCount: Int,
        maxFitPerRow: Int,
    ): List<Int> {
        if (itemCount <= 0) return emptyList()
        if (itemCount <= 2 || maxFitPerRow == 1) return greedyRowCounts(itemCount, maxFitPerRow)

        return when (itemCount) {
            3 -> if (maxFitPerRow >= 2) listOf(2, 1) else listOf(1, 1, 1)
            4 -> if (maxFitPerRow >= 3) listOf(3, 1) else listOf(2, 2)
            5 -> if (maxFitPerRow >= 3) listOf(3, 2) else listOf(3, 2)
            6 -> if (maxFitPerRow >= 3) listOf(3, 2, 1) else listOf(4, 2)
            7 -> if (maxFitPerRow >= 4) listOf(4, 3) else listOf(3, 2, 2)
            8 -> if (maxFitPerRow >= 4) listOf(4, 3, 1) else listOf(3, 3, 2)
            9 -> if (maxFitPerRow >= 4) listOf(4, 3, 2) else listOf(4, 3, 2)
            10 -> if (maxFitPerRow >= 4) listOf(4, 3, 2, 1) else listOf(4, 3, 3)
            else -> {
                val balanced = balancedRowCounts(itemCount, maxFitPerRow)
                balanced.sortedDescending()
            }
        }
    }
}
