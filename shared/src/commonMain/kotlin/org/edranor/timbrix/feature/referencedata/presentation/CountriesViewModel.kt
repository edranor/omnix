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
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.domain.CountryModel

class CountriesViewModel(
    private val repository: CountriesRepository?,
    private val catalogsRepository: CatalogsRepository?,
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    val countries = repository?.getAllCountries() ?: flowOf(emptyList())
    val catalogs = catalogsRepository?.getAllCatalogs() ?: flowOf(emptyList())
    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    private val _editingCountry = MutableStateFlow<CountryModel?>(null)
    val editingCountry: StateFlow<CountryModel?> = _editingCountry.asStateFlow()
    private val _deletingCountry = MutableStateFlow<CountryModel?>(null)
    val deletingCountry: StateFlow<CountryModel?> = _deletingCountry.asStateFlow()
    private val _isAddingCountry = MutableStateFlow(false)
    val isAddingCountry: StateFlow<Boolean> = _isAddingCountry.asStateFlow()

    fun clearError() {
        _appError.value = null
    }

    fun setAddingCountry(isAdding: Boolean) {
        _isAddingCountry.value = isAdding
    }

    fun setEditingCountry(country: CountryModel?) {
        _editingCountry.value = country
    }

    fun attemptDeleteCountry(country: CountryModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countCountryItems(country.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This country is assigned to $count item(s)."
            } else {
                _deletingCountry.value = country
            }
        }
    }

    fun confirmDeleteCountry() {
        _deletingCountry.value?.let { country ->
            viewModelScope.launch {
                withContext(Dispatchers.Default) {
                    repository?.deleteCountry(country.id)
                }
                _deletingCountry.value = null
            }
        }
    }

    fun cancelDeleteCountry() {
        _deletingCountry.value = null
    }

    fun getCountryDefaultCatalogs(countryId: String): Map<String, String> {
        return repository?.getCountryDefaultCatalogs(countryId) ?: emptyMap()
    }

    fun saveCountry(
        name: String,
        code: String,
        shortName: String,
        defaultCatalogs: Map<String, String?>,
    ) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    val countryId =
                        if (_isAddingCountry.value) {
                            repository?.addCountry(
                                name,
                                code.takeIf { it.isNotBlank() },
                                shortName.takeIf { it.isNotBlank() },
                            )
                        } else {
                            _editingCountry.value?.let { country ->
                                repository?.updateCountry(
                                    country.id,
                                    name,
                                    code.takeIf { it.isNotBlank() },
                                    shortName.takeIf { it.isNotBlank() },
                                )
                                country.id
                            }
                        }

                    if (countryId != null && repository != null) {
                        defaultCatalogs.forEach { (categoryId, catalogId) ->
                            repository.setCountryDefaultCatalog(countryId, categoryId, catalogId)
                        }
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
}
