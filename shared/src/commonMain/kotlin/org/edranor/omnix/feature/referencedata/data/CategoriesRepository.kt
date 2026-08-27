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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.toDomainModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Repository for managing category reference data in the database.
 * Handles CRUD operations for categories like stamps, coins, banknotes, etc.
 */
@OptIn(ExperimentalUuidApi::class)
class CategoriesRepository(
    private val database: OmnixDatabase,
    private val categoryGradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager,
    private val databaseSettingsRepository: org.edranor.omnix.data.repository.DatabaseSettingsRepository? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Ensures a category exists in the database by its code. If it doesn't exist, it inserts it with a UUID and the default UI schema.
     * Returns the category ID (either existing or newly created).
     */
    fun ensureCategoryExists(
        code: String,
        name: String,
        defaultCatalogId: String? = null,
    ): String {
        val existing = getCategoryByCode(code)
        if (existing != null) return existing.id

        val defaultStampSchema =
            """
            [
              {
                "name": "Themes",
                "type": "tags",
                "visibility": {
                    "ignored": false,
                    "in_lists": false,
                    "in_inventory": false,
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
                    "in_inventory": false,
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
                    "in_inventory": false,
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
                    "in_inventory": false,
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
                    "in_inventory": false,
                    "in_details": true,
                    "in_editor": false
                }
              }
            ]
            """.trimIndent()
        val isStamp = name.lowercase().contains("stamp") || code.lowercase().contains("stamp")
        val schemaToInsert = if (isStamp) defaultStampSchema else "[]"
        val inventorySchemaToInsert =
            categoryGradingDefaultsManager.getDefaultInventorySchemaJson(
                code,
            )

        val newId = Uuid.random().toString()
        queries.insertCategory(newId, code, name, schemaToInsert, inventorySchemaToInsert, defaultCatalogId)

        insertDefaultConditions(newId, code)

        return newId
    }

    private fun insertDefaultConditions(
        categoryId: String,
        categoryCode: String,
    ) {
        val conditions = categoryGradingDefaultsManager.getDefaultConditions(categoryCode)

        conditions.forEach { condition ->
            queries.insertCondition(condition.code, condition.description, categoryId)
        }
    }

    /**
     * Inserts or updates a category in the database.
     */
    fun upsertCategory(category: org.edranor.omnix.feature.referencedata.domain.CategoryModel) {
        val existing = category.code?.let { getCategoryByCode(it) }
        queries.upsertCategory(
            category.id,
            category.code,
            category.name,
            category.schemaDefinition,
            category.inventorySchemaDefinition,
            category.defaultCatalogId,
        )
        if (existing == null && category.code != null) {
            insertDefaultConditions(category.id, category.code)
        }
    }

    fun getAllCategories(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CategoryModel>> {
        return queries.getAllCategories(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel(categoryGradingDefaultsManager) } }
    }

    fun addCategory(
        code: String?,
        name: String,
        schemaDefinition: String? = null,
        defaultCatalogId: String? = null,
    ) {
        val newId = Uuid.random().toString()
        val finalCode = if (code.isNullOrBlank()) name.lowercase().replace(Regex("[^a-z0-9]"), "_") else code
        val factorySchema =
            if (databaseSettingsRepository != null) {
                org.edranor.omnix.feature.catalog.domain.CategoryDefaultsManager(
                    databaseSettingsRepository,
                ).getFactorySchemaDefinitionForCategory(name)
            } else {
                "[]"
            }
        val finalSchema = if (schemaDefinition.isNullOrBlank() || schemaDefinition == "[]") factorySchema else schemaDefinition
        val inventorySchemaToInsert =
            categoryGradingDefaultsManager.getDefaultInventorySchemaJson(
                finalCode,
            )

        queries.insertCategory(newId, finalCode, name, finalSchema, inventorySchemaToInsert, defaultCatalogId)
        insertDefaultConditions(newId, finalCode)
    }

    fun updateCategory(
        id: String,
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
    ) {
        val existing = getCategoryById(id)
        val invSchema = existing?.inventorySchemaDefinition ?: "[]"
        queries.updateCategory(code, name, schemaDefinition ?: "[]", invSchema, defaultCatalogId, id)
    }

    fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    fun countCategoryItems(categoryId: String): Long {
        return queries.countCategoryItems(categoryId).executeAsOne()
    }

    fun getCategoryById(id: String): CategoryModel? {
        return queries.getAllCategories(1000, 0).executeAsList().find { it.id == id }?.toDomainModel(categoryGradingDefaultsManager)
    }

    fun getCategoryByCode(code: String): CategoryModel? {
        return queries.getCategoryByCode(code).executeAsOneOrNull()?.toDomainModel(categoryGradingDefaultsManager)
    }
}
