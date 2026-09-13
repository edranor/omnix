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
 * Enumeration representing catalog variant relationship types.
 */
enum class VariantType(
    val key: String,
    val displayName: String,
) {
    MAJOR("major", "Major"),
    MINOR("minor", "Minor"),
    OVERPRINT("overprint", "Overprint"),
    ;

    /**
     * Generates a cache key combining the variant type, data source ID, and root source reference.
     */
    fun cacheKey(
        sourceId: String,
        sourceRef: String,
    ): String = "${key}_${sourceId}_$sourceRef"

    /**
     * Generates a legacy cache key omitting the data source ID for backwards compatibility.
     */
    fun legacyCacheKey(sourceRef: String): String = "${key}_$sourceRef"

    companion object {
        /**
         * Resolves a [VariantType] from a string key (case-insensitive).
         *
         * @param key String identifier (e.g. "major", "minor").
         * @return Matching [VariantType] or null.
         */
        fun fromKey(key: String): VariantType? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}
