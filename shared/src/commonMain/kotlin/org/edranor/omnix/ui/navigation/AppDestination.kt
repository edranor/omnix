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
 * Source context from which [AppDestination.ItemDetails] was navigated to.
 */
enum class ItemDetailsSource {
    Catalog,
    Inventory,
}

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

    /**
     * Destination for report and page set templates management.
     *
     * @property returnDestination Optional destination to navigate back to upon closing the template screen when the stack is at base.
     */
    data class Templates(val returnDestination: AppDestination? = null) : AppDestination()

    /** Destination for the page sets list screen. */
    data object PageSets : AppDestination()

    /** Legacy alias for the page sets list screen. */
    @Deprecated("Use PageSets instead")
    data object Albums : AppDestination()

    /**
     * Destination for editing a specific page set.
     *
     * @property pageSetId Unique identifier of the page set being edited.
     */
    data class PageSetEditor(val pageSetId: String) : AppDestination()

    /**
     * Legacy alias for editing a specific page set.
     *
     * @property albumId Unique identifier of the page set (album) being edited.
     */
    @Deprecated("Use PageSetEditor instead")
    data class AlbumEditor(val albumId: String) : AppDestination()

    /**
     * Destination for editing a specific printable page within a page set.
     *
     * @property pageId Unique identifier of the specific page within the page set.
     * @property pageSetId Unique identifier of the parent page set containing this page.
     */
    data class PageEditor(val pageId: String, val pageSetId: String) : AppDestination() {
        /** Legacy property returning [pageSetId] for backwards compatibility. */
        val albumId: String get() = pageSetId
    }

    /**
     * Destination for viewing and editing item details.
     *
     * @property itemId Unique identifier of the collectible catalog or inventory item.
     * @property startInEditMode Whether the item details screen should immediately open in edit mode.
     * @property source The origin context from which the item details screen was opened.
     * @property returnDestination Optional destination to navigate back to when closing the details view.
     */
    data class ItemDetails(
        val itemId: String,
        val startInEditMode: Boolean = false,
        val source: ItemDetailsSource = ItemDetailsSource.Catalog,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()
}
