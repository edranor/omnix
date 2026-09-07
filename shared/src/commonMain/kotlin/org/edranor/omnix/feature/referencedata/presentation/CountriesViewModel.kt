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
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel

data class CountriesViewState(
    val appError: String? = null,
    val editingCountry: CountryModel? = null,
    val deletingCountry: CountryModel? = null,
    val isAddingCountry: Boolean = false,
)

/**
 * ViewModel responsible for managing countries in the reference data section.
 * It provides state flows for the list of countries, catalogs, and categories,
 * and manages the UI state for adding, editing, and deleting countries.
 */
class CountriesViewModel(
    private val repository: CountriesRepository?,
    private val publishersRepository: PublishersRepository?,
    private val categoriesRepository: CategoriesRepository?,
) : ViewModel() {
    private val _state = MutableStateFlow(CountriesViewState())
    val state: StateFlow<CountriesViewState> = _state.asStateFlow()

    /** Flow of all countries available in the repository. */
    val countries = repository?.getAllCountries() ?: flowOf(emptyList())

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository?.getAllPublishers() ?: flowOf(emptyList())

    /** Flow of all categories available in the repository. */
    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    /** Clears the current application error. */
    fun clearError() {
        _state.value = _state.value.copy(appError = null)
    }

    /** Sets the state for whether a new country is being added. */
    fun setAddingCountry(isAdding: Boolean) {
        _state.value = _state.value.copy(isAddingCountry = isAdding)
    }

    /** Sets the country that is currently being edited. */
    fun setEditingCountry(country: CountryModel?) {
        _state.value = _state.value.copy(editingCountry = country)
    }

    /**
     * Attempts to delete a country by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the country for deletion confirmation.
     */
    fun attemptDeleteCountry(country: CountryModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countCountryItems(country.id) ?: 0 }
            if (count > 0) {
                _state.value = _state.value.copy(appError = "Cannot delete: This country is assigned to $count item(s).")
            } else {
                _state.value = _state.value.copy(deletingCountry = country)
            }
        }
    }

    /** Confirms the deletion of the currently marked country and removes it from the repository. */
    fun confirmDeleteCountry() {
        _state.value.deletingCountry?.let { country ->
            viewModelScope.launch {
                withContext(Dispatchers.Default) {
                    repository?.deleteCountry(country.id)
                }
                _state.value = _state.value.copy(deletingCountry = null)
            }
        }
    }

    /** Cancels the deletion process for the currently marked country. */
    fun cancelDeleteCountry() {
        _state.value = _state.value.copy(deletingCountry = null)
    }

    /** Returns a map of category IDs to their default catalog IDs for the specified country. */
    fun getCountryDefaultPublishers(countryId: String): Map<String, String> {
        return repository?.getCountryDefaultPublishers(countryId) ?: emptyMap()
    }

    /**
     * Saves the current country being added or edited.
     *
     * @param name The name of the country.
     * @param code The country code.
     * @param shortName The short name of the country.
     * @param defaultCatalogs A map assigning default catalog IDs to category IDs for this country.
     */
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
                        if (_state.value.isAddingCountry) {
                            repository?.addCountry(
                                name,
                                code.takeIf { it.isNotBlank() },
                                shortName.takeIf { it.isNotBlank() },
                            )
                        } else {
                            _state.value.editingCountry?.let { country ->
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
                            repository.setCountryDefaultPublisher(countryId, categoryId, catalogId)
                        }
                    }
                }
                _state.value = _state.value.copy(isAddingCountry = false, editingCountry = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(appError = "Error saving country: ${e.message}")
            }
        }
    }
}
