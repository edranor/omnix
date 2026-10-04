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

package org.edranor.omnix.ui.components

/**
 * Removes country, section, and set filter tokens from a search query string,
 * leaving only user-entered ad-hoc keywords and other criteria.
 *
 * @param query The composite search query string.
 * @return Query string with cascading filter tokens removed.
 */
fun removeCascadingFilters(query: String): String {
    return removeSetFilter(removeSectionFilter(removeCountryFilter(query)))
}

/**
 * Combines an ad-hoc search query with active cascading filter tokens (country, section, set).
 * Avoids duplicating tokens if the filter query already contains them.
 *
 * @param filterQuery Base ad-hoc query string.
 * @param countryToken Optional active country token (e.g. `country:"..."`).
 * @param sectionToken Optional active section token (e.g. `section:"..."`).
 * @param setToken Optional active set token (e.g. `set:"..."`).
 * @return Composite query string containing base query and cascading tokens joined by AND.
 */
fun combineQueryWithCascadingFilters(
    filterQuery: String,
    countryToken: String? = null,
    sectionToken: String? = null,
    setToken: String? = null,
): String {
    var composite = filterQuery.trim()

    if (!countryToken.isNullOrBlank() && extractCountryToken(composite) == null) {
        composite = if (composite.isBlank()) countryToken else "$composite AND $countryToken"
    }

    if (!sectionToken.isNullOrBlank() && extractSectionToken(composite) == null) {
        composite = if (composite.isBlank()) sectionToken else "$composite AND $sectionToken"
    }

    if (!setToken.isNullOrBlank() && extractSetToken(composite) == null) {
        composite = if (composite.isBlank()) setToken else "$composite AND $setToken"
    }

    return composite.trim()
}
