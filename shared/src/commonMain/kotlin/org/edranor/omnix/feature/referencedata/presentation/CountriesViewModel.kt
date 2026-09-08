package org.edranor.omnix.feature.referencedata.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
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
    sealed interface Intent {
        data object ClearError : Intent

        data class SetAddingCountry(val isAdding: Boolean) : Intent

        data class SetEditingCountry(val country: CountryModel?) : Intent

        data class AttemptDeleteCountry(val country: CountryModel) : Intent

        data object ConfirmDeleteCountry : Intent

        data object CancelDeleteCountry : Intent

        data class SaveCountry(
            val name: String,
            val code: String,
            val shortName: String,
            val defaultCatalogs: Map<String, String?>,
        ) : Intent
    }

    sealed interface Action {
        data object ClearError : Action

        data class SetAddingCountry(val isAdding: Boolean) : Action

        data class SetEditingCountry(val country: CountryModel?) : Action

        data class SetAppError(val error: String) : Action

        data class SetDeletingCountry(val country: CountryModel?) : Action
    }

    private val _state = MutableStateFlow(CountriesViewState())
    val state: StateFlow<CountriesViewState> = _state.asStateFlow()

    /** Flow of all countries available in the repository. */
    val countries = repository?.getAllCountries() ?: flowOf(emptyList())

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository?.getAllPublishers() ?: flowOf(emptyList())

    /** Flow of all categories available in the repository. */
    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingCountry -> setAddingCountry(intent.isAdding)
            is Intent.SetEditingCountry -> setEditingCountry(intent.country)
            is Intent.AttemptDeleteCountry -> attemptDeleteCountry(intent.country)
            is Intent.ConfirmDeleteCountry -> confirmDeleteCountry()
            is Intent.CancelDeleteCountry -> cancelDeleteCountry()
            is Intent.SaveCountry -> saveCountry(intent.name, intent.code, intent.shortName, intent.defaultCatalogs)
        }
    }

    private fun reduce(
        state: CountriesViewState,
        action: Action,
    ): CountriesViewState {
        return when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingCountry -> state.copy(isAddingCountry = action.isAdding)
            is Action.SetEditingCountry -> state.copy(editingCountry = action.country)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.SetDeletingCountry -> state.copy(deletingCountry = action.country)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    /** Clears the current application error. */
    private fun clearError() {
        updateState(Action.ClearError)
    }

    /** Sets the state for whether a new country is being added. */
    private fun setAddingCountry(isAdding: Boolean) {
        updateState(Action.SetAddingCountry(isAdding))
    }

    /** Sets the country that is currently being edited. */
    private fun setEditingCountry(country: CountryModel?) {
        updateState(Action.SetEditingCountry(country))
    }

    /**
     * Attempts to delete a country by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the country for deletion confirmation.
     */
    private fun attemptDeleteCountry(country: CountryModel) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.Default) { repository?.countCountryItems(country.id) ?: 0 }
            if (count > 0) {
                updateState(Action.SetAppError("Cannot delete: This country is assigned to $count item(s)."))
            } else {
                updateState(Action.SetDeletingCountry(country))
            }
        }
    }

    /** Confirms the deletion of the currently marked country and removes it from the repository. */
    private fun confirmDeleteCountry() {
        _state.value.deletingCountry?.let { country ->
            viewModelScope.launch {
                withContext(Dispatchers.Default) {
                    repository?.deleteCountry(country.id)
                }
                updateState(Action.SetDeletingCountry(null))
            }
        }
    }

    /** Cancels the deletion process for the currently marked country. */
    private fun cancelDeleteCountry() {
        updateState(Action.SetDeletingCountry(null))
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
    private fun saveCountry(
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
                updateState(Action.SetAddingCountry(false))
                updateState(Action.SetEditingCountry(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving country: ${e.message}"))
            }
        }
    }
}
