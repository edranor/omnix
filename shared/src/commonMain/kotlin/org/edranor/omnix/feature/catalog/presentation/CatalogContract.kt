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
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

/**
 * Represents the scroll position (first visible item index and offset) for a catalog presentation mode.
 */
data class CatalogScrollPosition(
    val index: Int = 0,
    val offset: Int = 0,
)

/**
 * User intents and commands dispatched to the catalog view model.
 */
sealed interface CatalogIntent {
    data class SetActiveCategory(val categoryId: String?) : CatalogIntent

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

    /** Intent to exclude a specific reference item from view by appending to the search query. */
    data class ExcludeFromView(val itemId: String) : CatalogIntent

    /** Intent to restore a previously excluded reference item by removing it from the search query. */
    data class UndoExcludeFromView(val itemId: String) : CatalogIntent

    data class DeleteAllMatchingItems(val onSuccess: (() -> Unit)?, val onError: ((String) -> Unit)?) : CatalogIntent

    /**
     * Intent to add all matching catalog items to inventory at a specific location.
     *
     * @property locationId The target storage location ID.
     * @property onSuccess Callback invoked when the bulk add succeeds.
     * @property onError Callback invoked with an error message on failure.
     */
    data class BulkAddToInventory(
        val locationId: String,
        val onSuccess: (() -> Unit)? = null,
        val onError: ((String) -> Unit)? = null,
    ) : CatalogIntent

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
}
