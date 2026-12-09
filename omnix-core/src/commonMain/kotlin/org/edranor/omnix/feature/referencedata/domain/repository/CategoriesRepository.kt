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

package org.edranor.omnix.feature.referencedata.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CategorySummaryModel

/**
 * Domain interface for managing category reference data.
 */
interface CategoriesRepository {
    /**
     * Ensures a category with the specified code exists, creating it if necessary.
     *
     * @param code Unique category code.
     * @param name Category display name.
     * @param defaultCatalogId Optional default publisher catalog ID.
     * @return Category record ID.
     */
    fun ensureCategoryExists(
        code: String,
        name: String,
        defaultCatalogId: String? = null,
    ): String

    /**
     * Inserts or updates a category record.
     *
     * @param category The category model to upsert.
     */
    fun upsertCategory(category: CategoryModel)

    /**
     * Observes all categories with pagination.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @return Flow emitting list of [CategoryModel].
     */
    fun getAllCategories(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CategoryModel>>

    /**
     * Creates a new category record.
     *
     * @param code Category code.
     * @param name Category name.
     * @param schemaDefinition Optional raw JSON schema definition.
     * @param defaultCatalogId Optional default catalog ID.
     * @param displayName Optional display name.
     * @param defaultEditionYear Optional default edition year for the default catalog.
     */
    fun addCategory(
        code: String?,
        name: String,
        schemaDefinition: String? = null,
        defaultCatalogId: String? = null,
        displayName: String? = null,
        defaultEditionYear: Int? = null,
    )

    /**
     * Updates an existing category's properties.
     *
     * @param id Category ID.
     * @param code Updated code.
     * @param name Updated name.
     * @param schemaDefinition Updated raw JSON schema.
     * @param defaultCatalogId Updated default catalog ID.
     * @param inventorySchemaDefinition Updated raw JSON inventory schema.
     * @param displayName Updated display name.
     * @param defaultEditionYear Optional default edition year for the default catalog.
     */
    fun updateCategory(
        id: String,
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
        inventorySchemaDefinition: String? = null,
        displayName: String? = null,
        defaultEditionYear: Int? = null,
    )

    /**
     * Updates category metadata and structured field schema.
     *
     * @param id Category ID.
     * @param code Category code.
     * @param name Category name.
     * @param schema List of [FieldDefinition] describing category attributes.
     * @param defaultCatalogId Default catalog ID.
     */
    fun updateCategorySchema(
        id: String,
        code: String?,
        name: String,
        schema: List<FieldDefinition>,
        defaultCatalogId: String?,
    )

    /**
     * Updates category metadata and structured inventory field schema.
     *
     * @param id Category ID.
     * @param code Category code.
     * @param name Category name.
     * @param inventorySchema List of [FieldDefinition] describing inventory attributes.
     * @param defaultCatalogId Default catalog ID.
     */
    fun updateCategoryInventorySchema(
        id: String,
        code: String?,
        name: String,
        inventorySchema: List<FieldDefinition>,
        defaultCatalogId: String?,
    )

    /**
     * Deletes a category by ID.
     *
     * @param id Category ID to delete.
     */
    fun deleteCategory(id: String)

    /**
     * Counts the total items linked to a category.
     *
     * @param categoryId Category ID.
     * @return Item count.
     */
    fun countCategoryItems(categoryId: String): Long

    /**
     * Retrieves a category synchronously by ID.
     *
     * @param id Category ID.
     * @return [CategoryModel] or null if not found.
     */
    fun getCategoryById(id: String): CategoryModel?

    /**
     * Retrieves a category synchronously by code.
     *
     * @param code Category code.
     * @return [CategoryModel] or null if not found.
     */
    fun getCategoryByCode(code: String): CategoryModel?

    /**
     * Retrieves a category synchronously by name or display name.
     *
     * @param name Category name or display name.
     * @return [CategoryModel] or null if not found.
     */
    fun getCategoryByName(name: String): CategoryModel?

    /**
     * Retrieves a category synchronously matching code, name, or display name.
     *
     * @param query Search string to match.
     * @return [CategoryModel] or null if not found.
     */
    fun getCategoryByCodeOrName(query: String): CategoryModel?

    /**
     * Observes all category summaries with item counts.
     *
     * @return Flow emitting list of [CategorySummaryModel].
     */
    fun getAllCategorySummaries(): Flow<List<CategorySummaryModel>>

    /**
     * Observes a category summary by ID.
     *
     * @param id Category ID.
     * @return Flow emitting [CategorySummaryModel] or null if not found.
     */
    fun getCategorySummaryById(id: String): Flow<CategorySummaryModel?>

    /**
     * Observes a category summary by code.
     *
     * @param code Category code.
     * @return Flow emitting [CategorySummaryModel] or null if not found.
     */
    fun getCategorySummaryByCode(code: String): Flow<CategorySummaryModel?>

    /**
     * Retrieves a category summary synchronously by ID.
     *
     * @param id Category ID.
     * @return [CategorySummaryModel] or null if not found.
     */
    fun getCategorySummaryByIdSync(id: String): CategorySummaryModel?

    /**
     * Retrieves a category summary synchronously by code.
     *
     * @param code Category code.
     * @return [CategorySummaryModel] or null if not found.
     */
    fun getCategorySummaryByCodeSync(code: String): CategorySummaryModel?
}
