package org.edranor.timbrix.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.edranor.timbrix.shared.domain.CatalogModel
import org.edranor.timbrix.shared.domain.CategoryModel
import org.edranor.timbrix.shared.domain.CollectiblesRepository
import org.edranor.timbrix.shared.domain.ConditionModel
import org.edranor.timbrix.shared.domain.CountryModel

class ReferenceDataViewModel(private val repository: CollectiblesRepository?) : ViewModel() {
    private val _selectedTable = MutableStateFlow("Catalogs")
    val selectedTable: StateFlow<String> = _selectedTable.asStateFlow()

    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    val catalogs = repository?.getAllCatalogs() ?: flowOf(emptyList())
    val countries = repository?.getAllCountries() ?: flowOf(emptyList())
    val categories = repository?.getAllCategories() ?: flowOf(emptyList())
    val conditions = repository?.getAllConditions() ?: flowOf(emptyList())

    // Catalog state
    private val _editingCatalog = MutableStateFlow<CatalogModel?>(null)
    val editingCatalog: StateFlow<CatalogModel?> = _editingCatalog.asStateFlow()
    private val _deletingCatalog = MutableStateFlow<CatalogModel?>(null)
    val deletingCatalog: StateFlow<CatalogModel?> = _deletingCatalog.asStateFlow()
    private val _isAddingCatalog = MutableStateFlow(false)
    val isAddingCatalog: StateFlow<Boolean> = _isAddingCatalog.asStateFlow()

    // Country state
    private val _editingCountry = MutableStateFlow<CountryModel?>(null)
    val editingCountry: StateFlow<CountryModel?> = _editingCountry.asStateFlow()
    private val _deletingCountry = MutableStateFlow<CountryModel?>(null)
    val deletingCountry: StateFlow<CountryModel?> = _deletingCountry.asStateFlow()
    private val _isAddingCountry = MutableStateFlow(false)
    val isAddingCountry: StateFlow<Boolean> = _isAddingCountry.asStateFlow()

    // Category state
    private val _editingCategory = MutableStateFlow<CategoryModel?>(null)
    val editingCategory: StateFlow<CategoryModel?> = _editingCategory.asStateFlow()
    private val _deletingCategory = MutableStateFlow<CategoryModel?>(null)
    val deletingCategory: StateFlow<CategoryModel?> = _deletingCategory.asStateFlow()
    private val _isAddingCategory = MutableStateFlow(false)
    val isAddingCategory: StateFlow<Boolean> = _isAddingCategory.asStateFlow()

    // Condition state
    private val _editingCondition = MutableStateFlow<ConditionModel?>(null)
    val editingCondition: StateFlow<ConditionModel?> = _editingCondition.asStateFlow()
    private val _deletingCondition = MutableStateFlow<ConditionModel?>(null)
    val deletingCondition: StateFlow<ConditionModel?> = _deletingCondition.asStateFlow()
    private val _isAddingCondition = MutableStateFlow(false)
    val isAddingCondition: StateFlow<Boolean> = _isAddingCondition.asStateFlow()

    fun selectTable(table: String) {
        _selectedTable.value = table
    }

    fun clearError() {
        _appError.value = null
    }

    // --- Catalog Actions ---
    fun setAddingCatalog(isAdding: Boolean) {
        _isAddingCatalog.value = isAdding
    }

    fun setEditingCatalog(catalog: CatalogModel?) {
        _editingCatalog.value = catalog
    }

    fun attemptDeleteCatalog(catalog: CatalogModel) {
        viewModelScope.launch(Dispatchers.Default) {
            val count = repository?.countCatalogItems(catalog.id) ?: 0
            if (count > 0) {
                _appError.value = "Cannot delete: This catalog is used by $count item(s)."
            } else {
                _deletingCatalog.value = catalog
            }
        }
    }

    fun confirmDeleteCatalog() {
        _deletingCatalog.value?.let { cat ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCatalog(cat.id)
                _deletingCatalog.value = null
            }
        }
    }

    fun cancelDeleteCatalog() {
        _deletingCatalog.value = null
    }

    fun saveCatalog(
        code: String,
        name: String,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                if (_isAddingCatalog.value) {
                    repository?.addCatalog(code, name)
                } else {
                    _editingCatalog.value?.let { cat ->
                        repository?.updateCatalog(cat.id, code, name)
                    }
                }
                _isAddingCatalog.value = false
                _editingCatalog.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving catalog: ${e.message}"
            }
        }
    }

    fun setCatalogAsSystemDefault(id: String) {
        viewModelScope.launch(Dispatchers.Default) { repository?.setCatalogAsSystemDefault(id) }
    }

    // --- Country Actions ---
    fun setAddingCountry(isAdding: Boolean) {
        _isAddingCountry.value = isAdding
    }

    fun setEditingCountry(country: CountryModel?) {
        _editingCountry.value = country
    }

    fun attemptDeleteCountry(country: CountryModel) {
        viewModelScope.launch(Dispatchers.Default) {
            val count = repository?.countCountryItems(country.id) ?: 0
            if (count > 0) {
                _appError.value = "Cannot delete: This country is assigned to $count item(s)."
            } else {
                _deletingCountry.value = country
            }
        }
    }

    fun confirmDeleteCountry() {
        _deletingCountry.value?.let { country ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCountry(country.id)
                _deletingCountry.value = null
            }
        }
    }

    fun cancelDeleteCountry() {
        _deletingCountry.value = null
    }

    fun saveCountry(
        name: String,
        code: String,
        shortName: String,
        defaultCatalogId: String?,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                if (_isAddingCountry.value) {
                    repository?.addCountry(name, code.takeIf { it.isNotBlank() }, shortName.takeIf { it.isNotBlank() }, defaultCatalogId)
                } else {
                    _editingCountry.value?.let { country ->
                        repository?.updateCountry(
                            country.id,
                            name,
                            code.takeIf { it.isNotBlank() },
                            shortName.takeIf { it.isNotBlank() },
                            defaultCatalogId,
                        )
                    }
                }
                _isAddingCountry.value = false
                _editingCountry.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving country: ${e.message}"
            }
        }
    }

    // --- Category Actions ---
    fun setAddingCategory(isAdding: Boolean) {
        _isAddingCategory.value = isAdding
    }

    fun setEditingCategory(category: CategoryModel?) {
        _editingCategory.value = category
    }

    fun attemptDeleteCategory(category: CategoryModel) {
        viewModelScope.launch(Dispatchers.Default) {
            val count = repository?.countCategoryItems(category.id) ?: 0
            if (count > 0) {
                _appError.value = "Cannot delete: This category is assigned to $count item(s)."
            } else {
                _deletingCategory.value = category
            }
        }
    }

    fun confirmDeleteCategory() {
        _deletingCategory.value?.let { category ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCategory(category.id)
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
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                if (_isAddingCategory.value) {
                    repository?.addCategory(name, uiSchema.takeIf { it.isNotBlank() }, validationSchema.takeIf { it.isNotBlank() })
                } else {
                    _editingCategory.value?.let { category ->
                        repository?.updateCategory(
                            category.id,
                            name,
                            uiSchema.takeIf { it.isNotBlank() },
                            validationSchema.takeIf { it.isNotBlank() },
                        )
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

    // --- Condition Actions ---
    fun setAddingCondition(isAdding: Boolean) {
        _isAddingCondition.value = isAdding
    }

    fun setEditingCondition(condition: ConditionModel?) {
        _editingCondition.value = condition
    }

    fun attemptDeleteCondition(condition: ConditionModel) {
        viewModelScope.launch(Dispatchers.Default) {
            val count = repository?.countConditionItems(condition.id) ?: 0
            if (count > 0) {
                _appError.value = "Cannot delete: This condition is used by $count item(s)."
            } else {
                _deletingCondition.value = condition
            }
        }
    }

    fun confirmDeleteCondition() {
        _deletingCondition.value?.let { condition ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCondition(condition.id)
                _deletingCondition.value = null
            }
        }
    }

    fun cancelDeleteCondition() {
        _deletingCondition.value = null
    }

    fun saveCondition(
        code: String,
        description: String,
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                if (_isAddingCondition.value) {
                    repository?.addCondition(code, description.takeIf { it.isNotBlank() })
                } else {
                    _editingCondition.value?.let { condition ->
                        repository?.updateCondition(condition.id, code, description.takeIf { it.isNotBlank() })
                    }
                }
                _isAddingCondition.value = false
                _editingCondition.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving condition: ${e.message}"
            }
        }
    }
}
