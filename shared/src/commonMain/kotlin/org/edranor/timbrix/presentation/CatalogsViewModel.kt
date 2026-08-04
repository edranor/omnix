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
import kotlinx.coroutines.withContext
import org.edranor.timbrix.shared.domain.CatalogModel
import org.edranor.timbrix.shared.domain.CatalogsRepository

class CatalogsViewModel(private val repository: CatalogsRepository?) : ViewModel() {
    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    val catalogs = repository?.getAllCatalogs() ?: flowOf(emptyList())

    private val _editingCatalog = MutableStateFlow<CatalogModel?>(null)
    val editingCatalog: StateFlow<CatalogModel?> = _editingCatalog.asStateFlow()

    private val _deletingCatalog = MutableStateFlow<CatalogModel?>(null)
    val deletingCatalog: StateFlow<CatalogModel?> = _deletingCatalog.asStateFlow()

    private val _isAddingCatalog = MutableStateFlow(false)
    val isAddingCatalog: StateFlow<Boolean> = _isAddingCatalog.asStateFlow()

    fun clearError() {
        _appError.value = null
    }

    fun setAddingCatalog(isAdding: Boolean) {
        _isAddingCatalog.value = isAdding
    }

    fun setEditingCatalog(catalog: CatalogModel?) {
        _editingCatalog.value = catalog
    }

    fun attemptDeleteCatalog(catalog: CatalogModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countCatalogItems(catalog.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This catalog is used by $count item(s)."
            } else {
                _deletingCatalog.value = catalog
            }
        }
    }

    fun confirmDeleteCatalog() {
        _deletingCatalog.value?.let { cat ->
            viewModelScope.launch {
                withContext(Dispatchers.Default) {
                    repository?.deleteCatalog(cat.id)
                }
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
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    if (_isAddingCatalog.value) {
                        repository?.addCatalog(code, name)
                    } else {
                        _editingCatalog.value?.let { cat ->
                            repository?.updateCatalog(cat.id, code, name)
                        }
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
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                repository?.setCatalogAsSystemDefault(id)
            }
        }
    }
}
