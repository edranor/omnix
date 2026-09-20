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

package org.edranor.omnix.domain.query

/**
 * Utility helper for managing ad-hoc row exclusions via `id NOT IN (...)` query clauses.
 *
 * Allows appending item IDs to be excluded from view, de-duplicating them into a consolidated
 * exclusion clause, and removing IDs when exclusions are undone.
 */
object QueryExclusionHelper {
    private val EXCLUSION_REGEX = Regex("""(?i)\b(?:id|uuid|item_id|item_uuid)\b\s+NOT\s+IN\s*\(([^)]*)\)""")
    private val AND_PREFIX_REGEX = Regex("""(?i)\s*\bAND\s*$""")
    private val AND_SUFFIX_REGEX = Regex("""(?i)^\s*AND\s*""")
    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")

    /**
     * Appends an item ID to be excluded from the view.
     *
     * If an existing `id NOT IN (...)` or `uuid NOT IN (...)` clause is found, [idToExclude]
     * is merged into the clause (avoiding duplicates). Otherwise, a new clause is appended.
     *
     * @param currentQuery The active search query.
     * @param idToExclude The item ID (UUID) to exclude.
     * @return The updated search query string.
     */
    fun appendExclusion(
        currentQuery: String,
        idToExclude: String,
    ): String {
        val cleanId = idToExclude.trim().removeSurrounding("\"").removeSurrounding("'").trim()
        if (cleanId.isEmpty()) return currentQuery

        val allMatches = EXCLUSION_REGEX.findAll(currentQuery).toList()
        if (allMatches.any { parseIds(it.groupValues[1]).any { id -> id.equals(cleanId, ignoreCase = true) } }) {
            return currentQuery
        }

        return if (allMatches.isNotEmpty()) {
            val firstMatch = allMatches.first()
            val existingIds = parseIds(firstMatch.groupValues[1])
            val updatedIds = existingIds + cleanId
            val newClause = formatClause(updatedIds)
            currentQuery.replaceRange(firstMatch.range, newClause)
        } else {
            val trimmed = currentQuery.trim()
            val newClause = formatClause(listOf(cleanId))
            if (trimmed.isEmpty()) {
                newClause
            } else {
                "$trimmed AND $newClause"
            }
        }
    }

    /**
     * Removes an item ID from the exclusion clause (e.g. for undo).
     *
     * If no IDs remain in the exclusion clause after removal, the entire clause and its
     * connecting `AND` operator are cleanly removed from the query string.
     *
     * @param currentQuery The active search query.
     * @param idToRemove The item ID (UUID) to restore.
     * @return The updated search query string.
     */
    fun removeExclusion(
        currentQuery: String,
        idToRemove: String,
    ): String {
        val cleanId = idToRemove.trim().removeSurrounding("\"").removeSurrounding("'").trim()
        if (cleanId.isEmpty()) return currentQuery

        val match =
            EXCLUSION_REGEX.findAll(currentQuery).firstOrNull { matchResult ->
                parseIds(matchResult.groupValues[1]).any { it.equals(cleanId, ignoreCase = true) }
            } ?: return currentQuery

        val existingIds = parseIds(match.groupValues[1])
        val updatedIds = existingIds.filter { !it.equals(cleanId, ignoreCase = true) }

        if (updatedIds.isNotEmpty()) {
            val newClause = formatClause(updatedIds)
            return currentQuery.replaceRange(match.range, newClause)
        }

        // No IDs remain: cleanly remove the exclusion clause
        var prefix = currentQuery.substring(0, match.range.first)
        var suffix = currentQuery.substring(match.range.last + 1)

        // If directly wrapped in parentheses: e.g. (id NOT IN ('uuid1'))
        if (prefix.trimEnd().endsWith("(") && suffix.trimStart().startsWith(")")) {
            val openParenIdx = prefix.lastIndexOf('(')
            val closeParenIdx = suffix.indexOf(')')
            prefix = prefix.substring(0, openParenIdx)
            suffix = suffix.substring(closeParenIdx + 1)
        }

        if (AND_PREFIX_REGEX.containsMatchIn(prefix)) {
            prefix = prefix.replace(AND_PREFIX_REGEX, "")
        } else if (AND_SUFFIX_REGEX.containsMatchIn(suffix)) {
            suffix = suffix.replace(AND_SUFFIX_REGEX, "")
        }

        val result = (prefix + suffix).trim()
        return result.replace(MULTI_SPACE_REGEX, " ")
    }

    private fun parseIds(content: String): List<String> {
        return content.split(',')
            .map { it.trim().removeSurrounding("\"").removeSurrounding("'").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun formatClause(ids: Collection<String>): String {
        return "id NOT IN (" + ids.joinToString(", ") { "'$it'" } + ")"
    }
}
