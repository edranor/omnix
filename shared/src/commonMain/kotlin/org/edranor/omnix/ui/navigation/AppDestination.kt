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

package org.edranor.omnix.ui.navigation

/**
 * Represents the main navigation destinations within the application.
 */
sealed class AppDestination {
    /** Destination for the collectible items catalog screen. */
    data object Catalog : AppDestination()

    /** Destination for the global reference data management screen. */
    data object ReferenceData : AppDestination()

    /** Destination for global application settings. */
    data object Settings : AppDestination()

    /** Destination for the custom transformation rules management screen. */
    data object TransformationRules : AppDestination()

    /** Destination for category grading scale defaults. */
    data object DefaultGrading : AppDestination()

    /** Destination for layout blueprint import and export screen. */
    data object BlueprintManager : AppDestination()

    /** Destination for user inventory instances and collection tracking. */
    data object Inventory : AppDestination()

    /** Destination for report and page set templates management. */
    data class Templates(val returnDestination: AppDestination? = null) : AppDestination()

    /** Destination for the page sets list screen. */
    data object PageSets : AppDestination()

    /** Legacy alias for the page sets list screen. */
    @Deprecated("Use PageSets instead")
    data object Albums : AppDestination()

    /** Destination for editing a specific page set. */
    data class PageSetEditor(val pageSetId: String) : AppDestination()

    /** Legacy alias for editing a specific page set. */
    @Deprecated("Use PageSetEditor instead")
    data class AlbumEditor(val albumId: String) : AppDestination()

    /** Destination for editing a specific printable page within a page set. */
    data class PageEditor(val pageId: String, val pageSetId: String) : AppDestination() {
        val albumId: String get() = pageSetId
    }

    /** Destination for viewing and editing item details. */
    data class ItemDetails(
        val itemId: String,
        val startInEditMode: Boolean = false,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()
}
