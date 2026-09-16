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

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * Use case coordinator for reading, modifying, and synchronizing category schemas.
 *
 * @property categoriesRepository Repository for category definitions.
 * @property coreSchemaManager Helper for parsing and normalizing field schemas.
 * @property referenceItemsRepository Optional repository for reference items schema migration.
 */
class CategorySchemaUseCases(
    private val categoriesRepository: CategoriesRepository?,
    private val coreSchemaManager: CoreSchemaManager,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
) {
    /**
     * Retrieves the parsed and normalized schema for a category.
     *
     * @param categoryId Category ID.
     * @return List of [FieldDefinition] representing fields for the category.
     */
    fun getCategorySchema(categoryId: String?): List<FieldDefinition> {
        if (categoryId == null) return emptyList()
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return emptyList()
        return try {
            if (category.schemaDefinition.isNotBlank()) {
                val raw = coreSchemaManager.parseSchema(category.schemaDefinition)
                coreSchemaManager.normalizeCategorySchema(raw)
            } else {
                emptyList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Serializes and persists a new field schema for a category.
     *
     * @param categoryId Category ID.
     * @param newSchema The new list of [FieldDefinition].
     */
    fun updateCategorySchema(
        categoryId: String?,
        newSchema: List<FieldDefinition>,
    ) {
        if (categoryId == null) return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            Json.encodeToString(
                ListSerializer(FieldDefinition.serializer()),
                newSchema,
            )
        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = newSchemaStr,
            defaultCatalogId = category.defaultCatalogId,
        )
    }

    /**
     * Persists category schema changes as the blueprint definition.
     *
     * @param categoryId Category ID.
     * @param newSchema The new list of [FieldDefinition].
     * @param onSuccess Callback executed upon successful persistence.
     */
    suspend fun saveCategorySchemaAsBlueprint(
        categoryId: String?,
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        updateCategorySchema(categoryId, newSchema)
        onSuccess()
    }

    /**
     * Retrieves the parsed and normalized inventory schema for a category.
     *
     * @param categoryId Category ID.
     * @return List of [FieldDefinition] representing inventory fields for the category.
     */
    fun getInventorySchema(categoryId: String?): List<FieldDefinition> {
        if (categoryId == null) return emptyList()
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return emptyList()
        return try {
            val schemaStr = category.inventorySchemaDefinition
            val raw =
                if (schemaStr.isNotBlank() && schemaStr != "[]") {
                    coreSchemaManager.parseSchema(schemaStr)
                } else {
                    emptyList()
                }
            coreSchemaManager.normalizeInventorySchema(raw)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Serializes and persists a new inventory field schema for a category.
     *
     * @param categoryId Category ID.
     * @param newSchema The new list of [FieldDefinition].
     */
    fun updateInventorySchema(
        categoryId: String?,
        newSchema: List<FieldDefinition>,
    ) {
        if (categoryId == null) return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return

        val newSchemaStr =
            Json.encodeToString(
                ListSerializer(FieldDefinition.serializer()),
                newSchema,
            )
        categoriesRepository.updateCategory(
            id = category.id,
            code = category.code,
            name = category.name,
            schemaDefinition = category.schemaDefinition,
            defaultCatalogId = category.defaultCatalogId,
            inventorySchemaDefinition = newSchemaStr,
        )
    }

    /**
     * Persists category inventory schema changes as the blueprint definition.
     *
     * @param categoryId Category ID.
     * @param newSchema The new list of [FieldDefinition].
     * @param onSuccess Callback executed upon successful persistence.
     */
    suspend fun saveInventorySchemaAsBlueprint(
        categoryId: String?,
        newSchema: List<FieldDefinition>,
        onSuccess: () -> Unit = {},
    ) {
        updateInventorySchema(categoryId, newSchema)
        onSuccess()
    }

    /**
     * Suggests category-specific inventory fields based on category metadata.
     *
     * @param categoryId Category ID.
     * @return List of suggested field names.
     */
    fun getSuggestedInventoryFields(categoryId: String?): List<String> {
        if (categoryId == null) return listOf("Certification Number", "Grading Company", "Provenance", "Comments")
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return listOf("Certification Number", "Grading Company", "Provenance", "Comments")
        val code = category.code?.lowercase() ?: ""
        return when {
            code.contains("stamp") -> listOf("Gum", "Centering", "Faults", "Certification Number", "Grading Company")
            code.contains("coin") -> listOf("Strike", "Luster", "Eye Appeal", "Certification Number", "Grading Company")
            else -> listOf("Certification Number", "Grading Company", "Provenance", "Comments")
        }
    }

    /**
     * Triggers schema reapplication across all existing items in a category.
     *
     * @param categoryId Category ID.
     */
    suspend fun triggerReapplySchema(categoryId: String?) {
        if (categoryId == null) return
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return
        val schemaStr = category.schemaDefinition
        val schema =
            try {
                if (schemaStr.isNotBlank()) {
                    val raw = coreSchemaManager.parseSchema(schemaStr)
                    coreSchemaManager.normalizeCategorySchema(raw)
                } else {
                    emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }

        referenceItemsRepository?.reapplySchemaToCategory(categoryId, schema)
    }

    /**
     * Computes orphan keys: dynamic JSON keys present in item data but not defined in the schema.
     *
     * @param categoryId Category ID.
     * @return List of orphan key names.
     */
    suspend fun getOrphanKeys(categoryId: String?): List<String> =
        withContext(Dispatchers.Default) {
            if (categoryId == null) return@withContext emptyList()
            val allKeys = referenceItemsRepository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
            val category = categoriesRepository?.getCategoryById(categoryId) ?: return@withContext emptyList()
            val existingKeys =
                try {
                    if (category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                        coreSchemaManager.parseSchema(category.schemaDefinition).map { it.name.lowercase() }.toSet()
                    } else {
                        emptySet()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptySet()
                }
            allKeys.filter { it.lowercase() !in existingKeys }.sorted()
        }

    /**
     * Returns all distinct dynamic detail keys across both database items and schema definitions.
     *
     * @param categoryId Category ID.
     * @return Distinct sorted list of detail keys.
     */
    suspend fun getDynamicDetails(categoryId: String?): List<String> {
        if (categoryId == null) return emptyList()
        val dbKeys = referenceItemsRepository?.getDistinctDetailKeys(categoryId) ?: emptyList()
        val schemaDynamicKeys =
            valCategoryKeys(categoryId)
        return (dbKeys + schemaDynamicKeys).distinct().sorted()
    }

    private fun valCategoryKeys(categoryId: String): List<String> {
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return emptyList()
        if (category.schemaDefinition.isBlank() || category.schemaDefinition == "[]") return emptyList()
        return try {
            val schemaFields = coreSchemaManager.parseSchema(category.schemaDefinition).map { it.name }
            val coreKeys = coreSchemaManager.getCoreSchema().map { it.name }.toSet()
            schemaFields - coreKeys
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }
}
