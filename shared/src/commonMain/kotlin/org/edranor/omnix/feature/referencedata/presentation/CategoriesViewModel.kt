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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.serialization.AppPrettyJson
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository

/**
 * UI state for reference data category management.
 *
 * @property appError User-facing error message, if any.
 * @property editingCategory Category currently open in the edit dialog.
 * @property deletingCategory Category currently awaiting deletion confirmation.
 * @property isAddingCategory Whether the add category dialog is open.
 */
data class CategoriesViewState(
    val appError: String? = null,
    val editingCategory: CategoryModel? = null,
    val deletingCategory: CategoryModel? = null,
    val isAddingCategory: Boolean = false,
)

/**
 * ViewModel responsible for managing categories in the reference data section.
 * It provides state flows for the list of categories and catalogs, and manages
 * the UI state for adding, editing, and deleting categories.
 *
 * @param repository Repository for category management.
 * @param publishersRepository Repository for publisher catalogs.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param defaultDispatcher Coroutine dispatcher for background tasks.
 * @param coreSchemaManager Manager resolving core schema rules.
 */
class CategoriesViewModel(
    private val repository: CategoriesRepository,
    private val publishersRepository: PublishersRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
    private val coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager? = null,
) : ViewModel() {
    private val prettyJson = AppPrettyJson

    /**
     * User intents supported by [CategoriesViewModel].
     */
    sealed interface Intent {
        /** Clears the active error message. */
        data object ClearError : Intent

        /** Sets whether the add category modal is active. */
        data class SetAddingCategory(val isAdding: Boolean) : Intent

        /** Sets the category currently being edited. */
        data class SetEditingCategory(val category: CategoryModel?) : Intent

        /** Initiates category deletion, verifying that items do not reference it. */
        data class AttemptDeleteCategory(val category: CategoryModel) : Intent

        /** Confirms and executes category deletion. */
        data object ConfirmDeleteCategory : Intent

        /** Cancels pending category deletion. */
        data object CancelDeleteCategory : Intent

        /** Saves a category's code, name, schema, optional default catalog, and optional display name. */
        data class SaveCategory(
            val code: String,
            val name: String,
            val schemaDefinition: String,
            val defaultCatalogId: String?,
            val reapplySchema: Boolean = false,
            val inventorySchemaDefinition: String? = null,
            val displayName: String? = null,
            val closeOnSave: Boolean = true,
            val defaultEditionYear: Int? = null,
        ) : Intent

        /** Triggers schema reapplication for all items within a category. */
        data class TriggerReapplySchema(val categoryId: String) : Intent
    }

    /**
     * Internal actions for state reductions within [CategoriesViewModel].
     */
    sealed interface Action {
        /** Clears the error message in state. */
        data object ClearError : Action

        /** Updates the adding category flag in state. */
        data class SetAddingCategory(val isAdding: Boolean) : Action

        /** Updates the editing category in state. */
        data class SetEditingCategory(val category: CategoryModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String) : Action

        /** Sets the category pending deletion in state. */
        data class SetDeletingCategory(val category: CategoryModel?) : Action
    }

    private val _state = MutableStateFlow(CategoriesViewState())

    /**
     * Observable flow of the category management UI state.
     */
    val state: StateFlow<CategoriesViewState> = _state.asStateFlow()

    /** Flow of all categories available in the repository. */
    val categories = repository.getAllCategories()

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository.getAllPublishers()

    /**
     * Processes a [CategoriesViewModel.Intent] to execute category management operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingCategory -> setAddingCategory(intent.isAdding)
            is Intent.SetEditingCategory -> setEditingCategory(intent.category)
            is Intent.AttemptDeleteCategory -> attemptDeleteCategory(intent.category)
            is Intent.ConfirmDeleteCategory -> confirmDeleteCategory()
            is Intent.CancelDeleteCategory -> cancelDeleteCategory()
            is Intent.SaveCategory ->
                saveCategory(
                    intent.code,
                    intent.name,
                    intent.schemaDefinition,
                    intent.defaultCatalogId,
                    intent.reapplySchema,
                    intent.inventorySchemaDefinition,
                    intent.displayName,
                    intent.closeOnSave,
                    intent.defaultEditionYear,
                )
            is Intent.TriggerReapplySchema -> triggerReapplySchema(intent.categoryId)
        }
    }

    private fun reduce(
        state: CategoriesViewState,
        action: Action,
    ): CategoriesViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingCategory -> state.copy(isAddingCategory = action.isAdding)
            is Action.SetEditingCategory -> state.copy(editingCategory = action.category)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.SetDeletingCategory -> state.copy(deletingCategory = action.category)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    /** Clears the current application error. */
    private fun clearError() {
        updateState(Action.ClearError)
    }

    /** Sets the state for whether a new category is being added. */
    private fun setAddingCategory(isAdding: Boolean) {
        updateState(Action.SetAddingCategory(isAdding))
    }

    /** Sets the category that is currently being edited. */
    private fun setEditingCategory(category: CategoryModel?) {
        if (category != null && coreSchemaManager != null) {
            val schemaStr = category.schemaDefinition ?: "[]"
            val schemaFields = coreSchemaManager.parseSchema(schemaStr)
            val normalized = coreSchemaManager.normalizeCategorySchema(schemaFields)
            val normalizedStr = coreSchemaManager.encodeSchema(normalized)
            updateState(Action.SetEditingCategory(category.copy(schemaDefinition = normalizedStr)))
        } else {
            updateState(Action.SetEditingCategory(category))
        }
    }

    /**
     * Attempts to delete a category by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the category for deletion confirmation.
     */
    private fun attemptDeleteCategory(category: CategoryModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository.countCategoryItems(category.id) }
            if (count > 0) {
                updateState(Action.SetAppError("Cannot delete: This category is assigned to $count item(s)."))
            } else {
                updateState(Action.SetDeletingCategory(category))
            }
        }
    }

    /** Confirms the deletion of the currently marked category and removes it from the repository. */
    private fun confirmDeleteCategory() {
        _state.value.deletingCategory?.let { category ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository.deleteCategory(category.id)
                }
                updateState(Action.SetDeletingCategory(null))
            }
        }
    }

    /** Cancels the deletion process for the currently marked category. */
    private fun cancelDeleteCategory() {
        updateState(Action.SetDeletingCategory(null))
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
            val allKeys = referenceItemsRepository.getDynamicKeysForCategory(categoryId)

            val category =
                repository.getCategoryById(categoryId) ?: return@withContext emptyList<String>()

            val existingKeys =
                try {
                    AppJson.decodeFromString<List<FieldDefinition>>(category.schemaDefinition)
                        .map { it.name.lowercase() }
                        .toSet()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptySet()
                }

            val orphans = allKeys.filter { it.lowercase() !in existingKeys }.sorted()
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
            AppJson.parseToJsonElement(schemaStr)
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun saveCategory(
        code: String,
        name: String,
        schemaDefinition: String,
        defaultCatalogId: String?,
        reapplySchema: Boolean = false,
        inventorySchemaDefinition: String? = null,
        displayName: String? = null,
        closeOnSave: Boolean = true,
        defaultEditionYear: Int? = null,
    ) {
        viewModelScope.launch {
            try {
                var updatedCategory: CategoryModel? = null
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCategory) {
                        repository.addCategory(
                            code = code,
                            name = name,
                            schemaDefinition = schemaDefinition.takeIf { it.isNotBlank() },
                            defaultCatalogId = defaultCatalogId,
                            displayName = displayName,
                            defaultEditionYear = defaultEditionYear,
                        )
                        if (!closeOnSave) {
                            updatedCategory = repository.getCategoryByCodeOrName(code) ?: repository.getCategoryByCodeOrName(name)
                        }
                    } else {
                        _state.value.editingCategory?.let { category ->
                            repository.updateCategory(
                                id = category.id,
                                code = code,
                                name = name,
                                schemaDefinition = schemaDefinition.takeIf { it.isNotBlank() },
                                defaultCatalogId = defaultCatalogId,
                                inventorySchemaDefinition = inventorySchemaDefinition ?: category.inventorySchemaDefinition,
                                displayName = displayName,
                                defaultEditionYear = defaultEditionYear,
                            )
                            if (reapplySchema) {
                                triggerReapplySchema(category.id)
                            }
                            updatedCategory = repository.getCategoryById(category.id)
                        }
                    }
                }
                if (closeOnSave) {
                    updateState(Action.SetAddingCategory(false))
                    updateState(Action.SetEditingCategory(null))
                } else if (updatedCategory != null) {
                    updateState(Action.SetAddingCategory(false))
                    updateState(Action.SetEditingCategory(updatedCategory))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving category: ${e.message}"))
            }
        }
    }

    private fun triggerReapplySchema(categoryId: String) {
        viewModelScope.launch {
            val category = repository.getCategoryById(categoryId) ?: return@launch
            val schemaStr = category.schemaDefinition
            val schema = coreSchemaManager?.parseSchema(schemaStr) ?: emptyList()

            referenceItemsRepository.reapplySchemaToCategory(categoryId, schema)
        }
    }

    suspend fun inferSchemaForCategory(
        categoryId: String,
        currentSchema: String,
    ): String {
        return kotlinx.coroutines.withContext(defaultDispatcher) {
            val keys = referenceItemsRepository.inferSchemaKeysFromData(categoryId)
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
