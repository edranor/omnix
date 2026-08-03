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

/**
 * ViewModel managing the state for the Reference Data screen.
 *
 * This class handles CRUD operations and state for various reference data tables,
 * including Catalogs, Countries, Categories, and Conditions. It communicates with
 * the [CollectiblesRepository] to persist changes.
 *
 * @property repository The repository for accessing and modifying collectibles data.
 */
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

    /**
     * Selects the active reference data table to display.
     *
     * @param table The name of the table to select.
     */
    fun selectTable(table: String) {
        _selectedTable.value = table
    }

    /**
     * Clears the current application error state.
     */
    fun clearError() {
        _appError.value = null
    }

    // --- Catalog Actions ---

    /**
     * Updates the state indicating whether a new catalog is being added.
     *
     * @param isAdding True if adding a new catalog, false otherwise.
     */
    fun setAddingCatalog(isAdding: Boolean) {
        _isAddingCatalog.value = isAdding
    }

    /**
     * Sets the catalog currently being edited.
     *
     * @param catalog The catalog to edit, or null to clear the selection.
     */
    fun setEditingCatalog(catalog: CatalogModel?) {
        _editingCatalog.value = catalog
    }

    /**
     * Attempts to delete a catalog, checking for references before confirming.
     * Sets an error if the catalog is in use.
     *
     * @param catalog The catalog to delete.
     */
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

    /**
     * Confirms the deletion of the currently selected catalog.
     */
    fun confirmDeleteCatalog() {
        _deletingCatalog.value?.let { cat ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCatalog(cat.id)
                _deletingCatalog.value = null
            }
        }
    }

    /**
     * Cancels the deletion of a catalog.
     */
    fun cancelDeleteCatalog() {
        _deletingCatalog.value = null
    }

    /**
     * Saves a new or edited catalog.
     *
     * @param code The catalog code.
     * @param name The catalog name.
     */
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

    /**
     * Sets the specified catalog as the system default.
     *
     * @param id The ID of the catalog to set as default.
     */
    fun setCatalogAsSystemDefault(id: String) {
        viewModelScope.launch(Dispatchers.Default) { repository?.setCatalogAsSystemDefault(id) }
    }

    // --- Country Actions ---

    /**
     * Updates the state indicating whether a new country is being added.
     *
     * @param isAdding True if adding a new country, false otherwise.
     */
    fun setAddingCountry(isAdding: Boolean) {
        _isAddingCountry.value = isAdding
    }

    /**
     * Sets the country currently being edited.
     *
     * @param country The country to edit, or null to clear the selection.
     */
    fun setEditingCountry(country: CountryModel?) {
        _editingCountry.value = country
    }

    /**
     * Attempts to delete a country, checking for references before confirming.
     * Sets an error if the country is in use.
     *
     * @param country The country to delete.
     */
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

    /**
     * Confirms the deletion of the currently selected country.
     */
    fun confirmDeleteCountry() {
        _deletingCountry.value?.let { country ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCountry(country.id)
                _deletingCountry.value = null
            }
        }
    }

    /**
     * Cancels the deletion of a country.
     */
    fun cancelDeleteCountry() {
        _deletingCountry.value = null
    }

    /**
     * Saves a new or edited country.
     *
     * @param name The country name.
     * @param code The country code.
     * @param shortName The country's short name.
     * @param defaultCatalogId The default catalog ID for this country.
     */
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

    /**
     * Updates the state indicating whether a new category is being added.
     *
     * @param isAdding True if adding a new category, false otherwise.
     */
    fun setAddingCategory(isAdding: Boolean) {
        _isAddingCategory.value = isAdding
    }

    /**
     * Sets the category currently being edited.
     *
     * @param category The category to edit, or null to clear the selection.
     */
    fun setEditingCategory(category: CategoryModel?) {
        _editingCategory.value = category
    }

    /**
     * Attempts to delete a category, checking for references before confirming.
     * Sets an error if the category is in use.
     *
     * @param category The category to delete.
     */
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

    /**
     * Confirms the deletion of the currently selected category.
     */
    fun confirmDeleteCategory() {
        _deletingCategory.value?.let { category ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCategory(category.id)
                _deletingCategory.value = null
            }
        }
    }

    /**
     * Cancels the deletion of a category.
     */
    fun cancelDeleteCategory() {
        _deletingCategory.value = null
    }

    /**
     * Saves a new or edited category.
     *
     * @param name The category name.
     * @param uiSchema The UI schema JSON string.
     * @param validationSchema The validation schema JSON string.
     */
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

    /**
     * Updates the state indicating whether a new condition is being added.
     *
     * @param isAdding True if adding a new condition, false otherwise.
     */
    fun setAddingCondition(isAdding: Boolean) {
        _isAddingCondition.value = isAdding
    }

    /**
     * Sets the condition currently being edited.
     *
     * @param condition The condition to edit, or null to clear the selection.
     */
    fun setEditingCondition(condition: ConditionModel?) {
        _editingCondition.value = condition
    }

    /**
     * Attempts to delete a condition, checking for references before confirming.
     * Sets an error if the condition is in use.
     *
     * @param condition The condition to delete.
     */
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

    /**
     * Confirms the deletion of the currently selected condition.
     */
    fun confirmDeleteCondition() {
        _deletingCondition.value?.let { condition ->
            viewModelScope.launch(Dispatchers.Default) {
                repository?.deleteCondition(condition.id)
                _deletingCondition.value = null
            }
        }
    }

    /**
     * Cancels the deletion of a condition.
     */
    fun cancelDeleteCondition() {
        _deletingCondition.value = null
    }

    /**
     * Saves a new or edited condition.
     *
     * @param code The condition code.
     * @param description The condition description.
     */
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
