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
import org.edranor.timbrix.feature.catalog.data.CatalogsRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel

class CategoriesViewModel(
    private val repository: CategoriesRepository?,
    private val catalogsRepository: CatalogsRepository?,
) : ViewModel() {
    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    val categories = repository?.getAllCategories() ?: flowOf(emptyList())
    val catalogs = catalogsRepository?.getAllCatalogs() ?: flowOf(emptyList())

    private val _editingCategory = MutableStateFlow<CategoryModel?>(null)
    val editingCategory: StateFlow<CategoryModel?> = _editingCategory.asStateFlow()
    private val _deletingCategory = MutableStateFlow<CategoryModel?>(null)
    val deletingCategory: StateFlow<CategoryModel?> = _deletingCategory.asStateFlow()
    private val _isAddingCategory = MutableStateFlow(false)
    val isAddingCategory: StateFlow<Boolean> = _isAddingCategory.asStateFlow()

    fun clearError() {
        _appError.value = null
    }

    fun setAddingCategory(isAdding: Boolean) {
        _isAddingCategory.value = isAdding
    }

    fun setEditingCategory(category: CategoryModel?) {
        _editingCategory.value = category
    }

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

    fun cancelDeleteCategory() {
        _deletingCategory.value = null
    }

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
