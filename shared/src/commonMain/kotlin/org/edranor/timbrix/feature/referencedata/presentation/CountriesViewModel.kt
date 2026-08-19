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
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.domain.CountryModel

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
    private val _appError = MutableStateFlow<String?>(null)

    /** StateFlow containing the current application error message, or null if no error. */
    val appError: StateFlow<String?> = _appError.asStateFlow()

    /** Flow of all countries available in the repository. */
    val countries = repository?.getAllCountries() ?: flowOf(emptyList())

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository?.getAllPublishers() ?: flowOf(emptyList())

    /** Flow of all categories available in the repository. */
    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    private val _editingCountry = MutableStateFlow<CountryModel?>(null)

    /** StateFlow holding the country currently being edited, or null if none. */
    val editingCountry: StateFlow<CountryModel?> = _editingCountry.asStateFlow()
    private val _deletingCountry = MutableStateFlow<CountryModel?>(null)

    /** StateFlow holding the country currently being confirmed for deletion, or null if none. */
    val deletingCountry: StateFlow<CountryModel?> = _deletingCountry.asStateFlow()
    private val _isAddingCountry = MutableStateFlow(false)

    /** StateFlow indicating whether the UI is currently in the state of adding a new country. */
    val isAddingCountry: StateFlow<Boolean> = _isAddingCountry.asStateFlow()

    /** Clears the current application error. */
    fun clearError() {
        _appError.value = null
    }

    /** Sets the state for whether a new country is being added. */
    fun setAddingCountry(isAdding: Boolean) {
        _isAddingCountry.value = isAdding
    }

    /** Sets the country that is currently being edited. */
    fun setEditingCountry(country: CountryModel?) {
        _editingCountry.value = country
    }

    /**
     * Attempts to delete a country by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the country for deletion confirmation.
     */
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

    /** Confirms the deletion of the currently marked country and removes it from the repository. */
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

    /** Cancels the deletion process for the currently marked country. */
    fun cancelDeleteCountry() {
        _deletingCountry.value = null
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
                            repository.setCountryDefaultPublisher(countryId, categoryId, catalogId)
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
