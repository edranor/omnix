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

package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Represents the scroll position (first visible item index and offset) for a catalog presentation mode.
 */
data class CatalogScrollPosition(
    val index: Int = 0,
    val offset: Int = 0,
)

/**
 * Configuration options for bulk adding items to inventory.
 *
 * @property locationId Target storage location ID (required for OWNED status).
 * @property quantity Quantity allocated per item (default 1).
 * @property conditionId Optional condition grade ID to assign.
 * @property status Inventory status (defaults to [InventoryStatus.OWNED]).
 * @property purchasePrice Optional purchase price per item (or total lump-sum price if [isLumpSumLot] is true).
 * @property currentValue Optional current estimated value per item.
 * @property acquiredFrom Optional source or vendor name.
 * @property acquisitionDate Optional acquisition date string (YYYY-MM-DD).
 * @property isLumpSumLot Whether to group items into an acquisition lot with pro-rata cost distribution.
 * @property lotName Optional name for the acquisition lot.
 * @property lotType Classification of the acquisition lot (default [LotType.SET]).
 * @property allocationMethod Method for distributing the lump-sum purchase price ([LotAllocationMethod.CATALOG_RATIO] or [LotAllocationMethod.EQUAL_SPLIT]).
 * @property additionalCost Optional additional fees/shipping allocated across items.
 */
data class BulkAddToInventoryOptions(
    val locationId: String?,
    val quantity: Int = 1,
    val conditionId: Long? = null,
    val status: InventoryStatus = InventoryStatus.OWNED,
    val purchasePrice: Double? = null,
    val currentValue: Double? = null,
    val acquiredFrom: String? = null,
    val acquisitionDate: String? = null,
    val isLumpSumLot: Boolean = false,
    val lotName: String? = null,
    val lotType: org.edranor.omnix.feature.inventory.domain.LotType = org.edranor.omnix.feature.inventory.domain.LotType.SET,
    val allocationMethod: org.edranor.omnix.feature.inventory.domain.LotAllocationMethod = org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.CATALOG_RATIO,
    val additionalCost: Double? = null,
)

/**
 * User intents and commands dispatched to the catalog view model.
 */
sealed interface CatalogIntent {
    data class SetActiveCategory(val categoryId: String?) : CatalogIntent

    /** Sets the active country filter. */
    data class SelectCountry(val country: CountryModel?) : CatalogIntent

    /** Sets the active country group filter. */
    data class SelectCountryGroup(val countryGroup: org.edranor.omnix.feature.referencedata.domain.CountryGroupModel?) : CatalogIntent

    /** Sets the active catalog section filter. */
    data class SelectSection(val section: CatalogSectionModel?) : CatalogIntent

    /** Sets the active country and catalog section atomically. */
    data class SelectCountryAndSection(
        val country: CountryModel?,
        val section: CatalogSectionModel?,
    ) : CatalogIntent

    /** Sets the active collectible set filter. */
    data class SelectSet(val set: CollectibleSetModel?) : CatalogIntent

    data class SetSortQuery(val query: String) : CatalogIntent

    data class SetSearchQuery(val query: String) : CatalogIntent

    data class SetPage(val page: Int) : CatalogIntent

    data class ExecuteTool(val tool: CustomTool, val item: ReferenceItemModel) : CatalogIntent

    data class ExecuteToolOnMultiple(val tool: CustomTool, val items: List<ReferenceItemModel>) : CatalogIntent

    data class LoadVariants(val type: VariantType, val sourceId: String, val sourceRef: String) : CatalogIntent

    data class LoadMajorVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class LoadMinorVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class LoadOverprintVariants(val sourceId: String, val sourceRef: String) : CatalogIntent

    data class SaveImage(val itemId: String, val imageData: ByteArray) : CatalogIntent

    data class DeleteReferenceItem(val id: String, val onError: ((String) -> Unit)?) : CatalogIntent

    /** Intent to remove an item from a collectible set. */
    data class RemoveItemFromSet(val setId: String, val referenceItemId: String) : CatalogIntent

    /** Intent to add an item to a collectible set (e.g. for undoing removal). */
    data class AddItemToSet(val setId: String, val referenceItemId: String) : CatalogIntent

    /** Intent to remove an item from a theme. */
    data class RemoveItemFromTheme(val themeId: String, val referenceItemId: String) : CatalogIntent

    /** Intent to add an item to a theme (e.g. for undoing removal). */
    data class AddItemToTheme(val themeId: String, val referenceItemId: String) : CatalogIntent

    /** Intent to exclude a specific reference item from view by appending to the search query. */
    data class ExcludeFromView(val itemId: String) : CatalogIntent

    /** Intent to restore a previously excluded reference item by removing it from the search query. */
    data class UndoExcludeFromView(val itemId: String) : CatalogIntent

    data class DeleteAllMatchingItems(val onSuccess: (() -> Unit)?, val onError: ((String) -> Unit)?) : CatalogIntent

    /**
     * Intent to add all matching catalog items to inventory with the specified options.
     *
     * @property options Configuration options including location, condition, quantity, financials, and status.
     * @property onSuccess Callback invoked when the bulk add succeeds.
     * @property onError Callback invoked with an error message on failure.
     */
    data class BulkAddToInventory(
        val options: BulkAddToInventoryOptions,
        val onSuccess: (() -> Unit)? = null,
        val onError: ((String) -> Unit)? = null,
    ) : CatalogIntent {
        constructor(
            locationId: String,
            onSuccess: (() -> Unit)? = null,
            onError: ((String) -> Unit)? = null,
        ) : this(
            options = BulkAddToInventoryOptions(locationId = locationId),
            onSuccess = onSuccess,
            onError = onError,
        )
    }

    /**
     * Intent to add all matching catalog items to the user's wishlist.
     *
     * @property onSuccess Callback invoked when the bulk add succeeds.
     * @property onError Callback invoked with an error message on failure.
     */
    data class BulkAddToWishlist(
        val onSuccess: (() -> Unit)? = null,
        val onError: ((String) -> Unit)? = null,
    ) : CatalogIntent

    data class UpdateCategorySchema(val newSchema: List<FieldDefinition>) : CatalogIntent

    /**
     * Intent to update the inventory schema for the active category.
     *
     * @property newSchema The updated list of [FieldDefinition] entries for inventory items.
     */
    data class UpdateCategoryInventorySchema(val newSchema: List<FieldDefinition>) : CatalogIntent

    object TriggerReapplySchema : CatalogIntent

    data class SaveCategorySchemaAsBlueprint(
        val newSchema: List<FieldDefinition>,
        val onSuccess: () -> Unit,
    ) : CatalogIntent

    /**
     * Intent to save the category's inventory schema as a reusable layout blueprint.
     *
     * @property newSchema The updated list of [FieldDefinition] entries for inventory items.
     * @property onSuccess Callback executed when saving the blueprint succeeds.
     */
    data class SaveCategoryInventorySchemaAsBlueprint(
        val newSchema: List<FieldDefinition>,
        val onSuccess: () -> Unit,
    ) : CatalogIntent

    /**
     * Intent to display or update the visual similarity search results dialog.
     *
     * @property payload The visual search results payload, or null if dismissing.
     */
    data class SetVisualSearchResults(
        val payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload?,
    ) : CatalogIntent

    /**
     * Intent to dismiss the visual similarity search results dialog.
     */
    data object ClearVisualSearchResults : CatalogIntent

    /**
     * Intent to repeat the visual similarity search with the current search payload.
     */
    data object RepeatVisualSearch : CatalogIntent

    /**
     * Intent to dismiss the Gemini AI stamp identification dialog.
     */
    data object DismissAiIdentificationDialog : CatalogIntent

    /**
     * Intent to set the active AI stamp identification data and display its dialog.
     *
     * @property data The identification findings returned by Gemini Vision AI.
     * @property queryImageBase64 Optional query image base64 data URI.
     */
    data class SetAiIdentification(
        val data: org.edranor.omnix.core.domain.tools.AiIdentificationData?,
        val queryImageBase64: String? = null,
    ) : CatalogIntent

    /**
     * Intent to set the visibility of the sections navigation sidebar.
     */
    data class SetSidebarVisible(val visible: Boolean) : CatalogIntent

    /**
     * Intent to toggle the visibility of the sections navigation sidebar.
     */
    data object ToggleSidebar : CatalogIntent

    /** Intent to set the visibility of the active selection bar. */
    data class SetSelectionBarVisible(val visible: Boolean) : CatalogIntent

    /** Intent to toggle the visibility of the active selection bar. */
    data object ToggleSelectionBar : CatalogIntent

    /** Sets the sidebar navigation mode (geographic vs thematic). */
    data class SetSidebarMode(val mode: org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode) : CatalogIntent

    /** Sets the active theme filter. */
    data class SelectTheme(val themeId: String?) : CatalogIntent

    /** Toggles filtering to show only missing items in the current collection scope. */
    data class SetFilterMissingFromCollection(val filter: Boolean) : CatalogIntent

    /** Clears all active filters including search query, geographic, thematic, and missing filters. */
    data object ClearAllFilters : CatalogIntent

    /** Clears active geographic and set filters. */
    data object ClearGeographicFilters : CatalogIntent
}

/**
 * Internal state-mutation actions dispatched within the catalog presentation layer.
 */
sealed interface CatalogAction {
    data class CustomToolsUpdated(val tools: List<CustomTool>) : CatalogAction

    data class CategoriesUpdated(val categories: List<CategoryModel>) : CatalogAction

    data class ActiveDatabaseNameUpdated(val dbName: String) : CatalogAction

    data class DatabaseTotalItemsUpdated(val count: Long) : CatalogAction

    data class TotalItemsUpdated(val count: Long) : CatalogAction

    data class ItemsUpdated(val items: List<ReferenceItemModel>) : CatalogAction

    data class ActiveCategorySet(val categoryId: String?) : CatalogAction

    data class SortQuerySet(val query: String) : CatalogAction

    data class SearchQuerySet(val query: String) : CatalogAction

    data class PageSet(val page: Int) : CatalogAction

    data class VariantCacheUpdated(val key: String, val list: List<ReferenceItemModel>) : CatalogAction

    data class DynamicDetailsUpdated(val keys: List<String>) : CatalogAction

    /**
     * Updates the visual similarity search results in view state.
     *
     * @property payload The visual search payload, or null if dismissed.
     */
    data class SetVisualSearchResults(val payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload?) : CatalogAction

    /**
     * Updates the Gemini AI stamp identification results in view state.
     *
     * @property data Identification data, or null if cleared.
     * @property queryImageBase64 Optional query image thumbnail data URI.
     */
    data class SetAiIdentification(
        val data: org.edranor.omnix.core.domain.tools.AiIdentificationData?,
        val queryImageBase64: String? = null,
    ) : CatalogAction

    /** Updates the selected country ID filter. */
    data class CountrySelected(val countryId: String?) : CatalogAction

    /** Updates the selected country group ID filter. */
    data class CountryGroupSelected(val countryGroupId: String?) : CatalogAction

    /** Updates the selected catalog section ID filter. */
    data class SectionSelected(val sectionId: String?) : CatalogAction

    /** Updates the selected collectible set ID filter. */
    data class SetSelected(val setId: String?) : CatalogAction

    /** Updates the list of available catalog sections for the active country and category. */
    data class CatalogSectionsUpdated(val sections: List<CatalogSectionModel>) : CatalogAction

    /** Updates the list of all available catalog sections for the active category across countries. */
    data class AllSectionsUpdated(val sections: List<CatalogSectionModel>) : CatalogAction

    /** Updates item counts grouped by country and section. */
    data class ItemCountsUpdated(
        val byCountry: Map<String?, Long>,
        val bySection: Map<String, Long>,
        val byCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    ) : CatalogAction

    /** Updates the list of available countries. */
    data class CountriesUpdated(val countries: List<CountryModel>) : CatalogAction

    /** Updates the list of available country groups. */
    data class CountryGroupsUpdated(
        val countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel>,
    ) : CatalogAction

    /** Updates sidebar visibility state. */
    data class SidebarVisibilityChanged(val visible: Boolean) : CatalogAction

    /** Updates active selection bar visibility state. */
    data class SelectionBarVisibilityChanged(val visible: Boolean) : CatalogAction

    /** Updates sidebar mode state. */
    data class SidebarModeChanged(val mode: org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode) : CatalogAction

    /** Updates active theme selection. */
    data class ThemeSelected(val themeId: String?) : CatalogAction

    /** Updates missing items filter flag. */
    data class FilterMissingChanged(val filter: Boolean) : CatalogAction

    /** Updates available themes list. */
    data class ThemesUpdated(val themes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel>) : CatalogAction

    /** Updates thematic metrics map. */
    data class ThematicMetricsUpdated(
        val metrics: Map<String, org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics>,
    ) : CatalogAction

    /** Updates total count of reference items having at least one theme. */
    data class ThematicTotalItemsUpdated(val count: Long) : CatalogAction

    /** Resets all active search, geographic, thematic, and missing filters. */
    data object AllFiltersCleared : CatalogAction

    /** Resets active geographic and set filters. */
    data object GeographicFiltersCleared : CatalogAction
}
