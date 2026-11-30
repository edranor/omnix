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
 * Declarative definition of core autocompletion sources used to enrich items with autocomplete suggestions.
 */
enum class AutocompleteSource(
    val primaryKey: String,
    val aliases: List<String>,
    val selectListIdentifiers: List<String>,
) {
    COUNTRY(
        primaryKey = "Country",
        aliases = listOf("Country", "country", "country_name", "country name", "country.name"),
        selectListIdentifiers = listOf("country", "countries"),
    ),
    PUBLISHER(
        primaryKey = "Publisher",
        aliases = listOf("Publisher", "publisher", "publisher_name", "publisher name", "publisher.name", "default_catalog_name"),
        selectListIdentifiers = listOf("publisher", "publishers"),
    ),
    DENOMINATION(
        primaryKey = "Denomination",
        aliases = listOf("Denomination", "denomination", "denomination_name", "denomination name", "denomination.name"),
        selectListIdentifiers = listOf("denomination", "denominations"),
    ),
    ;

    /**
     * Checks if a given select_list identifier, field name, or core_mapping matches this autocomplete source.
     */
    fun matches(
        selectSource: String?,
        fieldName: String,
        coreMapping: String?,
    ): Boolean {
        val normSelect = selectSource?.lowercase()?.trim()
        val normName = fieldName.lowercase().trim()
        val normCore = coreMapping?.lowercase()?.trim()

        return (normSelect != null && selectListIdentifiers.contains(normSelect)) ||
            aliases.any { it.equals(normName, ignoreCase = true) } ||
            (normCore != null && aliases.any { it.equals(normCore, ignoreCase = true) })
    }

    companion object {
        /**
         * Resolves the matching [AutocompleteSource] for a field definition, or null if it's not a core source.
         */
        fun matchSource(
            selectSource: String?,
            fieldName: String,
            coreMapping: String?,
        ): AutocompleteSource? = entries.firstOrNull { it.matches(selectSource, fieldName, coreMapping) }
    }
}
