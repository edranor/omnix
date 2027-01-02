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
 * Tab destinations available within the item details screen.
 *
 * @property tabName The display title for the tab in the UI.
 */
enum class ItemDetailsTab(val tabName: String) {
    /** General item information and attribute details. */
    Details("Details"),

    /** Item images and gallery. */
    Images("Images"),

    /** Catalog listings and cross-references. */
    Catalogs("Catalogs"),

    /** Item tags and categorization labels. */
    Tags("Tags"),

    /** Related major, minor, and overprint variants. */
    Variants("Variants"),

    /** Parent collectible sets. */
    Sets("Sets"),

    /** Inventory instances and collection status. */
    Inventory("Inventory"),

    /** Notes on the item. */
    Notes("Notes"),
}

/**
 * Tab destinations available within the Valuation Assistant workbench screen.
 *
 * @property tabIndex Zero-based tab index in [org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchScreen].
 */
enum class ValuationWorkbenchTab(val tabIndex: Int) {
    /** Triage queue of high-impact valuation items needing attention. */
    NEEDS_ATTENTION(0),

    /** Realization % and bulk-floor rules with selective batch apply preview. */
    RULES_AND_BATCH(1),

    /** Inline catalog baseline pricing grid and page scanner. */
    CATALOG_PRICING(2),

    /** Comparable sales overview, OMC importer/converters, and metal spot rates. */
    COMPARABLE_SALES(3),
}

/**
 * Sidebar tab destinations available within [org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog].
 *
 * @property tabIndex Zero-based sidebar tab index.
 */
enum class InventoryAllocationTab(val tabIndex: Int) {
    /** Core item allocation details (status, condition, quantity, location). */
    DETAILS(0),

    /** Purchase price, acquisition, and sale financials. */
    FINANCIALS(1),

    /** Valuation breakdown and assisted valuation panel. */
    VALUATION(2),

    /** Third-party grading and certification details. */
    CERTIFICATION(3),

    /** Item-specific photos. */
    ITEM_PHOTOS(4),

    /** Allocation notes. */
    NOTES(5),

    /** Storefront selling options. */
    SELLING(6),
}

/**
 * Represents the main navigation destinations within the application.
 */
sealed class AppDestination {
    /**
     * Destination for the collectible items catalog screen.
     *
     * @property initialSearchQuery Optional search query to filter catalog upon navigation.
     * @property initialCategoryId Optional category identifier to switch to upon navigation.
     * @property returnDestination Optional destination to return to when navigating back.
     */
    open class Catalog(
        open val initialSearchQuery: String? = null,
        open val initialCategoryId: String? = null,
        open val returnDestination: AppDestination? = null,
        open val clearThemeFilter: Boolean = false,
    ) : AppDestination() {
        companion object : Catalog(null, null, null, false)

        /**
         * Whether this catalog destination has initial query or category filter criteria.
         */
        val hasInitialFilter: Boolean
            get() = initialSearchQuery != null || initialCategoryId != null

        /**
         * Whether navigating back from this catalog view should be enabled.
         */
        val hasReturnPath: Boolean
            get() = returnDestination != null || hasInitialFilter

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Catalog) return false
            return initialSearchQuery == other.initialSearchQuery &&
                initialCategoryId == other.initialCategoryId &&
                returnDestination == other.returnDestination &&
                clearThemeFilter == other.clearThemeFilter
        }

        override fun hashCode(): Int {
            var result = initialSearchQuery?.hashCode() ?: 0
            result = 31 * result + (initialCategoryId?.hashCode() ?: 0)
            result = 31 * result + (returnDestination?.hashCode() ?: 0)
            result = 31 * result + clearThemeFilter.hashCode()
            return result
        }

        override fun toString(): String =
            "Catalog(initialSearchQuery=$initialSearchQuery, initialCategoryId=$initialCategoryId, returnDestination=$returnDestination, clearThemeFilter=$clearThemeFilter)"
    }

    /**
     * Destination for collectible sets, series, completeness tracking, and set valuation.
     *
     * @property initialCategoryId Optional initial category ID to filter sets by.
     * @property initialSetId Optional initial set ID to select/open in the sets view.
     * @property returnDestination Optional destination to navigate back to when closing this view.
     */
    data class Sets(
        val initialCategoryId: String? = null,
        val initialSetId: String? = null,
        val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        /**
         * Whether navigating back from this sets view should be enabled.
         */
        val hasReturnPath: Boolean
            get() = returnDestination != null
    }

    /**
     * Destination for managing catalog sections (geographic eras, reigns, and sub-sections).
     *
     * @property returnDestination Optional destination to navigate back to upon returning from sections.
     */
    open class Sections(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : Sections(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Sections) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "Sections(returnDestination=$returnDestination)"
    }

    /**
     * Destination for managing topical themes and nested theme hierarchies.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from themes.
     */
    open class Themes(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : Themes(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Themes) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "Themes(returnDestination=$returnDestination)"
    }

    /**
     * Destination for managing physical inventory storage locations (albums, stockbooks, boxes, safes).
     *
     * @property returnDestination Optional destination to navigate back to upon returning from locations.
     */
    open class Locations(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : Locations(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Locations) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "Locations(returnDestination=$returnDestination)"
    }

    /**
     * Destination for the global reference data management screen.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from reference data.
     */
    open class ReferenceData(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : ReferenceData(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ReferenceData) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "ReferenceData(returnDestination=$returnDestination)"
    }

    /**
     * Destination for global application settings.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from settings.
     */
    open class Settings(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : Settings(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Settings) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "Settings(returnDestination=$returnDestination)"
    }

    /**
     * Destination for the custom transformation rules management screen.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from transformation rules.
     */
    open class TransformationRules(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : TransformationRules(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is TransformationRules) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "TransformationRules(returnDestination=$returnDestination)"
    }

    /**
     * Destination for category grading scale defaults.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from default grading.
     */
    open class DefaultGrading(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : DefaultGrading(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is DefaultGrading) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "DefaultGrading(returnDestination=$returnDestination)"
    }

    /** Destination for layout blueprint import and export screen. */
    data object BlueprintManager : AppDestination()

    /**
     * Destination for user inventory instances and collection tracking.
     *
     * @property initialSearchQuery Optional search query to filter inventory upon navigation.
     * @property initialCategoryId Optional category identifier to switch to upon navigation.
     * @property returnDestination Optional destination to navigate back to when closing this inventory view.
     */
    data class Inventory(
        val initialSearchQuery: String? = null,
        val initialCategoryId: String? = null,
        val returnDestination: AppDestination? = null,
        val clearThemeFilter: Boolean = false,
    ) : AppDestination() {
        /**
         * Whether this inventory destination has initial query or category filter criteria.
         */
        val hasInitialFilter: Boolean
            get() = initialSearchQuery != null || initialCategoryId != null

        /**
         * Whether navigating back from this inventory view should be enabled.
         */
        val hasReturnPath: Boolean
            get() = returnDestination != null || hasInitialFilter
    }

    /**
     * Destination for report and page set templates management.
     *
     * @property returnDestination Optional destination to navigate back to upon closing the template screen when the stack is at base.
     */
    data class Templates(val returnDestination: AppDestination? = null) : AppDestination()

    /**
     * Destination for templated reports and static website creator.
     *
     * @property initialCategoryId Optional initial category ID to filter by.
     * @property returnDestination Optional destination to navigate back to upon closing or returning from reports.
     */
    data class Reports(
        val initialCategoryId: String? = null,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()

    /**
     * Destination for the Collector-Assisted Valuation Workbench (Triage, Rules & Batch Apply, Quick-Pricing Grid).
     *
     * @property initialCategoryId Optional category ID to pre-select in Catalog Pricing.
     * @property initialTab Initial tab to open in the Valuation Assistant.
     * @property returnDestination Optional destination to navigate back to upon closing the workbench.
     */
    data class ValuationWorkbench(
        val initialCategoryId: String? = null,
        val initialTab: ValuationWorkbenchTab = ValuationWorkbenchTab.NEEDS_ATTENTION,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()

    /**
     * Destination for the page sets list screen.
     *
     * @property returnDestination Optional destination to navigate back to upon returning from page sets.
     */
    open class PageSets(
        open val returnDestination: AppDestination? = null,
    ) : AppDestination() {
        companion object : PageSets(null)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PageSets) return false
            return returnDestination == other.returnDestination
        }

        override fun hashCode(): Int = returnDestination?.hashCode() ?: 0

        override fun toString(): String = "PageSets(returnDestination=$returnDestination)"
    }

    /**
     * Destination for editing a specific page set.
     *
     * @property pageSetId Unique identifier of the page set being edited.
     * @property returnDestination Optional destination to navigate back to upon returning from page set editor.
     */
    data class PageSetEditor(
        val pageSetId: String,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()

    /**
     * Destination for editing a specific printable page within a page set.
     *
     * @property pageId Unique identifier of the specific page within the page set.
     * @property pageSetId Unique identifier of the parent page set containing this page.
     */
    data class PageEditor(val pageId: String, val pageSetId: String) : AppDestination()

    /**
     * Destination for viewing and editing item details.
     *
     * @property itemId Unique identifier of the collectible catalog or inventory item.
     * @property startInEditMode Whether the item details screen should immediately open in edit mode.
     * @property source The origin context from which the item details screen was opened.
     * @property returnDestination Optional destination to navigate back to when closing the details view.
     * @property initialTab The initially active tab on the item details screen.
     * @property initialInventoryItemIdToEdit Optional inventory item ID to open immediately in the allocation editor.
     * @property initialAllocationTabIndex Initial sidebar tab index when opening [initialInventoryItemIdToEdit].
     * @property openRequestId Monotonic request token used to re-trigger external open/edit requests for the same item.
     */
    data class ItemDetails(
        val itemId: String,
        val startInEditMode: Boolean = false,
        val source: ItemDetailsSource = ItemDetailsSource.Catalog,
        val returnDestination: AppDestination? = null,
        val initialTab: ItemDetailsTab =
            if (source == ItemDetailsSource.Inventory) {
                ItemDetailsTab.Inventory
            } else {
                ItemDetailsTab.Details
            },
        val initialInventoryItemIdToEdit: String? = null,
        val initialAllocationTabIndex: Int = 0,
        val openRequestId: Long = 0L,
    ) : AppDestination()
}
