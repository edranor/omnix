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
 * Constants and utility methods for the fixed fields that exist across all categories.
 */
object FixedFields {
    val TITLE = "Title"
    val CATALOG_REF = "Catalog Ref"
    val PUBLISHER = "Publisher"
    val COUNTRY = "Country"
    val ISSUE_DATE = "Issue Date"
    val FACE_VALUE = "Face Value"
    val DENOMINATION = "Denomination"
    val VARIANT_DESCRIPTION = "Variant Description"
    val SOURCE_REF = "Source ref"
    val DATA_SOURCE = "Data Source"
    val DATA_SOURCE_CODE = "Data Source Code"

    val ALL =
        listOf(
            TITLE,
            CATALOG_REF,
            PUBLISHER,
            COUNTRY,
            ISSUE_DATE,
            FACE_VALUE,
            DENOMINATION,
            VARIANT_DESCRIPTION,
            SOURCE_REF,
            DATA_SOURCE,
            DATA_SOURCE_CODE,
        )

    /**
     * Checks if the given field name belongs to the set of fixed fields.
     *
     * @param name The name of the field to check.
     * @return True if it is a fixed field, false otherwise.
     */
    fun isFixedField(name: String): Boolean {
        return ALL.any { it.equals(name, ignoreCase = true) }
    }

    /**
     * Gets the default data type for a given fixed field.
     *
     * @param name The name of the field.
     * @return The default data type ("number" or "text").
     */
    fun getDefaultType(name: String): String {
        return when (name) {
            FACE_VALUE -> "number"
            else -> "text"
        }
    }
}
