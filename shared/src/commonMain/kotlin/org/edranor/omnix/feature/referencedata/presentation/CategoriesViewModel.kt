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

package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

/**
 * ViewModel responsible for managing categories in the reference data section.
 * It provides state flows for the list of categories and catalogs, and manages
 * the UI state for adding, editing, and deleting categories.
 */
class CategoriesViewModel(
    private val repository: CategoriesRepository?,
    private val publishersRepository: PublishersRepository?,
    private val referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository?,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : ViewModel() {
    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }

    init {
        println("CategoriesViewModel INIT")
        println("repository: $repository")
        println("publishersRepository: $publishersRepository")
        println("referenceItemsRepository: $referenceItemsRepository")
    }

    private val _appError = MutableStateFlow<String?>(null)

    /** StateFlow containing the current application error message, or null if no error. */
    val appError: StateFlow<String?> = _appError.asStateFlow()

    /** Flow of all categories available in the repository. */
    val categories = repository?.getAllCategories() ?: flowOf(emptyList())

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository?.getAllPublishers() ?: flowOf(emptyList())

    private val _editingCategory = MutableStateFlow<CategoryModel?>(null)

    /** StateFlow holding the category currently being edited, or null if none. */
    val editingCategory: StateFlow<CategoryModel?> = _editingCategory.asStateFlow()
    private val _deletingCategory = MutableStateFlow<CategoryModel?>(null)

    /** StateFlow holding the category currently being confirmed for deletion, or null if none. */
    val deletingCategory: StateFlow<CategoryModel?> = _deletingCategory.asStateFlow()
    private val _isAddingCategory = MutableStateFlow(false)

    /** StateFlow indicating whether the UI is currently in the state of adding a new category. */
    val isAddingCategory: StateFlow<Boolean> = _isAddingCategory.asStateFlow()

    /** Clears the current application error. */
    fun clearError() {
        _appError.value = null
    }

    /** Sets the state for whether a new category is being added. */
    fun setAddingCategory(isAdding: Boolean) {
        _isAddingCategory.value = isAdding
    }

    /** Sets the category that is currently being edited. */
    fun setEditingCategory(category: CategoryModel?) {
        if (category != null && coreSchemaManager != null) {
            val schemaStr = category.schemaDefinition ?: "[]"
            val schemaFields =
                try {
                    jsonParser.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(schemaStr)
                } catch (e: Exception) {
                    emptyList()
                }
            val normalized = coreSchemaManager.normalizeCategorySchema(schemaFields)
            val normalizedStr =
                kotlinx.serialization.json.Json.encodeToString(
                    kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                    normalized,
                )
            _editingCategory.value = category.copy(schemaDefinition = normalizedStr)
        } else {
            _editingCategory.value = category
        }
    }

    /**
     * Attempts to delete a category by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the category for deletion confirmation.
     */
    fun attemptDeleteCategory(category: CategoryModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countCategoryItems(category.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This category is assigned to $count item(s)."
            } else {
                _deletingCategory.value = category
            }
        }
    }

    /** Confirms the deletion of the currently marked category and removes it from the repository. */
    fun confirmDeleteCategory() {
        _deletingCategory.value?.let { category ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deleteCategory(category.id)
                }
                _deletingCategory.value = null
            }
        }
    }

    /** Cancels the deletion process for the currently marked category. */
    fun cancelDeleteCategory() {
        _deletingCategory.value = null
    }

    /**
     * Saves the current category being added or edited.
     *
     * @param name The name of the category.
     * @param schemaDefinition The schema definition JSON string.
     * @param defaultCatalogId The optional default catalog ID for this category.
     */
    suspend fun getOrphanKeys(categoryId: String): List<String> =
        withContext(defaultDispatcher) {
            println("Fetching orphans for categoryId: $categoryId")
            if (referenceItemsRepository == null) {
                println("ERROR: referenceItemsRepository is NULL!")
            }
            val allKeys = referenceItemsRepository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
            println("Found allKeys: $allKeys")

            val category =
                repository?.getCategoryById(categoryId) ?: return@withContext emptyList<String>().also {
                    println("ERROR: category is NULL!")
                }

            val existingKeys =
                try {
                    Json { ignoreUnknownKeys = true }.decodeFromString<List<FieldDefinition>>(category.schemaDefinition)
                        .map { it.name.lowercase() }
                        .toSet()
                } catch (e: Exception) {
                    println("ERROR decoding schema: ${e.message}")
                    emptySet()
                }
            println("Existing keys: $existingKeys")

            val orphans = allKeys.filter { it.lowercase() !in existingKeys }.sorted()
            println("Returning orphans: $orphans")
            orphans
        }

    fun saveCategory(
        code: String,
        name: String,
        schemaDefinition: String,
        defaultCatalogId: String?,
        reapplySchema: Boolean = false,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_isAddingCategory.value) {
                        repository?.addCategory(
                            code,
                            name,
                            schemaDefinition.takeIf { it.isNotBlank() },
                            defaultCatalogId,
                        )
                    } else {
                        _editingCategory.value?.let { category ->
                            repository?.updateCategory(
                                category.id,
                                code,
                                name,
                                schemaDefinition.takeIf { it.isNotBlank() },
                                defaultCatalogId,
                            )
                            if (reapplySchema) {
                                triggerReapplySchema(category.id)
                            }
                        }
                    }
                }
                _isAddingCategory.value = false
                _editingCategory.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving category: ${e.message}"
            }
        }
    }

    fun triggerReapplySchema(categoryId: String) {
        viewModelScope.launch {
            val category = repository?.getCategoryById(categoryId) ?: return@launch
            val schemaStr = category.schemaDefinition
            val schema =
                try {
                    val jsonArray =
                        kotlinx.serialization.json.Json.parseToJsonElement(if (schemaStr.isBlank()) "[]" else schemaStr).let {
                            if (it is kotlinx.serialization.json.JsonArray) it else kotlinx.serialization.json.JsonArray(emptyList())
                        }
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            referenceItemsRepository?.reapplySchemaToCategory(categoryId, schema)
        }
    }

    suspend fun inferSchemaForCategory(
        categoryId: String,
        currentSchema: String,
    ): String {
        return kotlinx.coroutines.withContext(defaultDispatcher) {
            val keys = referenceItemsRepository?.inferSchemaKeysFromData(categoryId) ?: emptyList()
            if (keys.isEmpty()) return@withContext currentSchema

            val currentFields =
                try {
                    val jsonArray =
                        kotlinx.serialization.json.Json.parseToJsonElement(
                            if (currentSchema.isBlank()) "[]" else currentSchema,
                        ).let {
                            if (it is kotlinx.serialization.json.JsonArray) it else kotlinx.serialization.json.JsonArray(emptyList())
                        }
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        jsonArray,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            val existingFieldNames = currentFields.map { it.name }.toSet()
            val existingAliases = currentFields.flatMap { it.import_aliases ?: emptyList() }.toSet()
            val newFields =
                keys.filter { it !in existingFieldNames && it !in existingAliases && it != "_user_added_keys" }.sorted().map { key ->
                    org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                        name = key,
                        type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    )
                }

            if (newFields.isEmpty()) return@withContext currentSchema

            val allFields = currentFields + newFields
            prettyJson.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                allFields,
            )
        }
    }
}
