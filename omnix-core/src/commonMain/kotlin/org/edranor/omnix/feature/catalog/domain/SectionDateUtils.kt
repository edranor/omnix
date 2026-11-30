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
 * Utility for parsing and formatting catalog section dates (years or ISO-8601 YYYY-MM-DD dates).
 */
object SectionDateUtils {
    /**
     * Encapsulates a parsed section date result.
     *
     * @property rawDate Normalized string representation (e.g. YYYY-MM-DD or YYYY).
     * @property year Calendar year component.
     * @property dateNum Optional numeric date representation (YYYYMMDD).
     */
    data class ParsedDate(
        val rawDate: String,
        val year: Long,
        val dateNum: Long?,
    )

    /**
     * Parses a date or year string intended as a section start.
     * If just a year (e.g. "1936"), dateNum is 19360101.
     * If a full date (e.g. "1936-01-20"), dateNum is 19360120.
     */
    fun parseStart(input: String?): ParsedDate? {
        val clean = input?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return parse(clean, isStart = true)
    }

    /**
     * Parses a date or year string intended as a section end.
     * If just a year (e.g. "1936"), dateNum is 19361231.
     * If a full date (e.g. "1936-12-10"), dateNum is 19361210.
     */
    fun parseEnd(input: String?): ParsedDate? {
        val clean = input?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return parse(clean, isStart = false)
    }

    /**
     * Validates if a date string is syntactically a valid year (e.g. 1936 or -509) or date (e.g. 1936-01-20).
     */
    fun isValidDateInput(input: String?): Boolean {
        if (input.isNullOrBlank()) return true
        return parse(input.trim(), isStart = true) != null
    }

    private fun parse(
        clean: String,
        isStart: Boolean,
    ): ParsedDate? {
        val isNegative = clean.startsWith("-")
        val stripped = if (isNegative) clean.substring(1) else clean
        val parts = stripped.split(Regex("[\\-/. ]+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null

        val yearPart = parts[0].filter { it.isDigit() }
        var y = yearPart.toLongOrNull() ?: return null
        if (isNegative) y = -y

        if (parts.size == 1) {
            // YYYYMMDD without delimiters
            if (!isNegative && parts[0].length == 8 && parts[0].all { it.isDigit() }) {
                val fullY = parts[0].substring(0, 4).toLongOrNull() ?: return null
                val m = parts[0].substring(4, 6).toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
                val d = parts[0].substring(6, 8).toLongOrNull()?.coerceIn(1L, 31L) ?: 1L
                val dateNum = fullY * 10000L + m * 100L + d
                val formatted = "$fullY-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
                return ParsedDate(formatted, fullY, dateNum)
            }

            // Simple year (e.g. 1936 or -509)
            val dateNum =
                if (y in 1000L..9999L) {
                    if (isStart) y * 10000L + 101L else y * 10000L + 1231L
                } else {
                    null
                }
            return ParsedDate(y.toString(), y, dateNum)
        }

        if (parts.size == 2) {
            val m = parts[1].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
            val dateNum =
                if (y in 1000L..9999L) {
                    val d = if (isStart) 1L else getDaysInMonth(y, m)
                    y * 10000L + m * 100L + d
                } else {
                    null
                }
            val formatted = "$y-${m.toString().padStart(2, '0')}"
            return ParsedDate(formatted, y, dateNum)
        }

        if (parts.size >= 3) {
            val m = parts[1].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
            val d = parts[2].filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 31L) ?: 1L
            val dateNum =
                if (y in 1000L..9999L) {
                    y * 10000L + m * 100L + d
                } else {
                    null
                }
            val formatted = "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            return ParsedDate(formatted, y, dateNum)
        }

        return null
    }

    private fun getDaysInMonth(
        year: Long,
        month: Long,
    ): Long {
        return when (month) {
            1L, 3L, 5L, 7L, 8L, 10L, 12L -> 31L
            4L, 6L, 9L, 11L -> 30L
            2L -> if ((year % 4L == 0L && year % 100L != 0L) || (year % 400L == 0L)) 29L else 28L
            else -> 31L
        }
    }

    /**
     * Comparator for ordering catalog sections:
     * 1. Temporal sections (or sections with start dates/years) come first, ordered chronologically by start date/year, then end date/year.
     * 2. Non-temporal sections (e.g. specialty, thematic) come after temporal sections, ordered by sortOrder.
     * 3. Section name (case-insensitive) serves as the final tie-breaker.
     */
    val SECTION_COMPARATOR: Comparator<CatalogSectionModel> =
        Comparator { a, b ->
            val aIsTemporal = a.sectionType.isBlank() || a.sectionType == CatalogSectionModel.TYPE_TEMPORAL || a.startDateNum != null || a.startYear != null
            val bIsTemporal = b.sectionType.isBlank() || b.sectionType == CatalogSectionModel.TYPE_TEMPORAL || b.startDateNum != null || b.startYear != null
            if (aIsTemporal != bIsTemporal) {
                return@Comparator if (aIsTemporal) -1 else 1
            }
            if (aIsTemporal) {
                val aStart = a.startDateNum ?: a.startYear?.let { if (it in 1000..9999) it * 10000 + 101 else it } ?: Long.MAX_VALUE
                val bStart = b.startDateNum ?: b.startYear?.let { if (it in 1000..9999) it * 10000 + 101 else it } ?: Long.MAX_VALUE
                val startCmp = aStart.compareTo(bStart)
                if (startCmp != 0) return@Comparator startCmp

                val aEnd = a.endDateNum ?: a.endYear?.let { if (it in 1000..9999) it * 10000 + 1231 else it } ?: Long.MAX_VALUE
                val bEnd = b.endDateNum ?: b.endYear?.let { if (it in 1000..9999) it * 10000 + 1231 else it } ?: Long.MAX_VALUE
                val endCmp = aEnd.compareTo(bEnd)
                if (endCmp != 0) return@Comparator endCmp
            } else {
                val orderCmp = a.sortOrder.compareTo(b.sortOrder)
                if (orderCmp != 0) return@Comparator orderCmp
            }
            a.name.compareTo(b.name, ignoreCase = true)
        }

    /**
     * Orders a list of sections hierarchically:
     * Root sections are sorted using [SECTION_COMPARATOR].
     * Immediately following each root section are its child sub-sections, also sorted using [SECTION_COMPARATOR].
     * Any orphan sections (with an unknown parent ID) are appended at the end.
     */
    fun buildHierarchicalSectionList(sections: List<CatalogSectionModel>): List<CatalogSectionModel> {
        val roots = sections.filter { it.parentSectionId.isNullOrBlank() }.sortedWith(SECTION_COMPARATOR)
        val childrenByParent =
            sections
                .filter { !it.parentSectionId.isNullOrBlank() }
                .groupBy { it.parentSectionId!! }

        val result = mutableListOf<CatalogSectionModel>()
        for (root in roots) {
            result.add(root)
            val children = childrenByParent[root.id]?.sortedWith(SECTION_COMPARATOR).orEmpty()
            result.addAll(children)
        }
        val rootIds = roots.map { it.id }.toSet()
        val orphans =
            sections
                .filter { !it.parentSectionId.isNullOrBlank() && !rootIds.contains(it.parentSectionId) }
                .sortedWith(SECTION_COMPARATOR)
        result.addAll(orphans)
        return result
    }
}
