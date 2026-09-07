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
data class CategoriesViewState(
    val appError: String? = null,
    val editingCategory: CategoryModel? = null,
    val deletingCategory: CategoryModel? = null,
    val isAddingCategory: Boolean = false,
)

class CategoriesViewModel(
    private val repository: CategoriesRepository?,
    private val publishersRepository: PublishersRepository?,
    private val referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository?,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : ViewModel() {
    private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }

    init {
        println("CategoriesViewModel INIT")
        println("repository: $repository")
        println("publishersRepository: $publishersRepository")
        println("referenceItemsRepository: $referenceItemsRepository")
    }

    private val _state = MutableStateFlow(CategoriesViewState())
    val state: StateFlow<CategoriesViewState> = _state.asStateFlow()

    /** Flow of all categories available in the repository. */
    val categories = repository?.getAllCategories() ?: flowOf(emptyList())

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository?.getAllPublishers() ?: flowOf(emptyList())

    /** Clears the current application error. */
    fun clearError() {
        _state.value = _state.value.copy(appError = null)
    }

    /** Sets the state for whether a new category is being added. */
    fun setAddingCategory(isAdding: Boolean) {
        _state.value = _state.value.copy(isAddingCategory = isAdding)
    }

    /** Sets the category that is currently being edited. */
    fun setEditingCategory(category: CategoryModel?) {
        if (category != null && coreSchemaManager != null) {
            val schemaStr = category.schemaDefinition ?: "[]"
            val schemaFields = coreSchemaManager.parseSchema(schemaStr)
            val normalized = coreSchemaManager.normalizeCategorySchema(schemaFields)
            val normalizedStr = coreSchemaManager.encodeSchema(normalized)
            _state.value = _state.value.copy(editingCategory = category.copy(schemaDefinition = normalizedStr))
        } else {
            _state.value = _state.value.copy(editingCategory = category)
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
                _state.value = _state.value.copy(appError = "Cannot delete: This category is assigned to $count item(s).")
            } else {
                _state.value = _state.value.copy(deletingCategory = category)
            }
        }
    }

    /** Confirms the deletion of the currently marked category and removes it from the repository. */
    fun confirmDeleteCategory() {
        _state.value.deletingCategory?.let { category ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deleteCategory(category.id)
                }
                _state.value = _state.value.copy(deletingCategory = null)
            }
        }
    }

    /** Cancels the deletion process for the currently marked category. */
    fun cancelDeleteCategory() {
        _state.value = _state.value.copy(deletingCategory = null)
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

    fun validateSchema(schemaStr: String): Boolean {
        if (schemaStr.isBlank() || schemaStr == "[]") return true
        if (coreSchemaManager != null) {
            val schema = coreSchemaManager.parseSchema(schemaStr)
            return schema.isNotEmpty()
        }
        // Fallback if no schema manager
        return try {
            Json.parseToJsonElement(schemaStr)
            true
        } catch (e: Exception) {
            false
        }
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
                    if (_state.value.isAddingCategory) {
                        repository?.addCategory(
                            code,
                            name,
                            schemaDefinition.takeIf { it.isNotBlank() },
                            defaultCatalogId,
                        )
                    } else {
                        _state.value.editingCategory?.let { category ->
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
                _state.value = _state.value.copy(isAddingCategory = false, editingCategory = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(appError = "Error saving category: ${e.message}")
            }
        }
    }

    fun triggerReapplySchema(categoryId: String) {
        viewModelScope.launch {
            val category = repository?.getCategoryById(categoryId) ?: return@launch
            val schemaStr = category.schemaDefinition
            val schema = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()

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

            val currentFields = coreSchemaManager?.parseSchema(currentSchema) ?: emptyList()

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
