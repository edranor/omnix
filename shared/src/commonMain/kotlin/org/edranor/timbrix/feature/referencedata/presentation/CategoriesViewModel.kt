package org.edranor.timbrix.feature.referencedata.presentation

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
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel

/**
 * ViewModel responsible for managing categories in the reference data section.
 * It provides state flows for the list of categories and catalogs, and manages
 * the UI state for adding, editing, and deleting categories.
 */
class CategoriesViewModel(
    private val repository: CategoriesRepository?,
    private val publishersRepository: PublishersRepository?,
) : ViewModel() {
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
        _editingCategory.value = category
    }

    /**
     * Attempts to delete a category by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the category for deletion confirmation.
     */
    fun attemptDeleteCategory(category: CategoryModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countCategoryItems(category.id) ?: 0 }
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
                withContext(Dispatchers.Default) {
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
     * @param uiSchema The UI schema JSON string.
     * @param validationSchema The validation schema JSON string.
     * @param defaultCatalogId The optional default catalog ID for this category.
     */
    fun saveCategory(
        name: String,
        uiSchema: String,
        validationSchema: String,
        defaultCatalogId: String?,
    ) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    if (_isAddingCategory.value) {
                        repository?.addCategory(
                            name,
                            uiSchema.takeIf { it.isNotBlank() },
                            validationSchema.takeIf { it.isNotBlank() },
                            defaultCatalogId,
                        )
                    } else {
                        _editingCategory.value?.let { category ->
                            repository?.updateCategory(
                                category.id,
                                name,
                                uiSchema.takeIf { it.isNotBlank() },
                                validationSchema.takeIf { it.isNotBlank() },
                                defaultCatalogId,
                            )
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
}
