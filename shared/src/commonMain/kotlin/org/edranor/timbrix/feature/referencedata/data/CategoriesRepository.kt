package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel
import org.edranor.timbrix.feature.referencedata.domain.toDomainModel

/**
 * Repository for managing category reference data in the database.
 * Handles CRUD operations for categories like stamps, coins, banknotes, etc.
 */
class CategoriesRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Ensures a category exists in the database. If it doesn't exist, it inserts it with the default UI schema.
     *
     * @param id The unique string ID for the category (e.g., "stamps").
     * @param name The display name of the category (e.g., "Stamps").
     * @param defaultCatalogId The optional ID of a default catalog for this category.
     */
    fun ensureCategoryExists(
        id: String,
        name: String,
        defaultCatalogId: String? = null,
    ) {
        val defaultSchema =
            """
            [
              {
                "name": "Themes",
                "type": "tags",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_details": true,
                    "in_editor": true
                }
              },
              {
                "name": "Series",
                "type": "text",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_details": true,
                    "in_editor": true
                }
              },
              {
                "name": "Colors",
                "type": "text",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_details": true,
                    "in_editor": true
                }
              },
              {
                "name": "Printers",
                "type": "text",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_details": true,
                    "in_editor": true
                }
              },
              {
                "name": "Tags",
                "type": "derived",
                "template": "{Themes}",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_details": true,
                    "in_editor": false
                }
              }
            ]
            """.trimIndent()
        val schemaToInsert = if (queries.getAllCategories(1, 0).executeAsList().isEmpty()) defaultSchema else "[]"
        queries.insertCategory(id, name, schemaToInsert, defaultCatalogId)
    }

    /**
     * Inserts or updates a category in the database.
     *
     * @param category The category model to upsert.
     */
    fun upsertCategory(category: org.edranor.timbrix.feature.referencedata.domain.CategoryModel) {
        queries.upsertCategory(
            category.id,
            category.name,
            category.schemaDefinition,
            category.defaultCatalogId,
        )
    }

    /**
     * Retrieves a paginated flow of all categories.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [CategoryModel] objects.
     */
    fun getAllCategories(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CategoryModel>> {
        return queries.getAllCategories(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Adds a new category to the database, automatically generating an ID based on the name.
     *
     * @param name The display name of the category.
     * @param schemaDefinition The JSON string representing the schema for the category's dynamic properties.
     * @param defaultCatalogId The optional ID of a default catalog for this category.
     */
    fun addCategory(
        name: String,
        schemaDefinition: String? = null,
        defaultCatalogId: String? = null,
    ) {
        val newId = "cat_${name.hashCode().toUInt()}"
        val finalSchema = if (schemaDefinition.isNullOrBlank()) "[]" else schemaDefinition
        queries.insertCategory(newId, name, finalSchema, defaultCatalogId)
    }

    /**
     * Updates an existing category in the database.
     *
     * @param id The ID of the category to update.
     * @param name The new display name of the category.
     * @param schemaDefinition The new schema definition JSON string.
     * @param defaultCatalogId The new default catalog ID.
     */
    fun updateCategory(
        id: String,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
    ) {
        queries.updateCategory(name, schemaDefinition ?: "[]", defaultCatalogId, id)
    }

    /**
     * Deletes a category from the database by its ID.
     *
     * @param id The ID of the category to delete.
     */
    fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    /**
     * Counts the number of items associated with a specific category.
     *
     * @param categoryId The ID of the category.
     * @return The number of items linked to this category.
     */
    fun countCategoryItems(categoryId: String): Long {
        return queries.countCategoryItems(categoryId).executeAsOne()
    }

    /**
     * Retrieves a category by its ID.
     *
     * @param id The ID of the category.
     * @return The [CategoryModel] or null if not found.
     */
    fun getCategoryById(id: String): CategoryModel? {
        return queries.getAllCategories(1000, 0).executeAsList().find { it.id == id }?.toDomainModel()
    }
}
