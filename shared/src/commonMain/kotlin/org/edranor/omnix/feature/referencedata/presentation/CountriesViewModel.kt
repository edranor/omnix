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
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.storefront.domain.SalesChannelModel
import org.edranor.omnix.feature.storefront.domain.SalesChannelRegistry

/**
 * UI state for reference data countries management.
 *
 * @property appError Error message to display, if any.
 * @property editingCountry Country currently open in the edit dialog.
 * @property deletingCountry Country currently awaiting deletion confirmation.
 * @property isAddingCountry Whether the add country dialog is visible.
 */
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
 *
 * @param repository Repository for country entities.
 * @param publishersRepository Repository for publisher catalogs.
 * @param categoriesRepository Repository for category definitions.
 * @param settingsRepository Repository for application settings.
 * @param salesChannelRegistry Registry providing active sales channels.
 * @param appEventBus Optional event bus used to notify catalog views when countries are updated.
 */
class CountriesViewModel(
    private val repository: CountriesRepository,
    private val publishersRepository: PublishersRepository,
    private val categoriesRepository: CategoriesRepository,
    private val settingsRepository: SettingsRepository? = null,
    private val salesChannelRegistry: SalesChannelRegistry? = null,
    private val appEventBus: AppEventBus? = null,
) : ViewModel() {
    /**
     * User intents supported by [CountriesViewModel].
     */
    sealed interface Intent {
        /** Clears the error message. */
        data object ClearError : Intent

        /** Sets whether the add country dialog is visible. */
        data class SetAddingCountry(val isAdding: Boolean) : Intent

        /** Sets the country currently being edited. */
        data class SetEditingCountry(val country: CountryModel?) : Intent

        /** Initiates country deletion, verifying reference item usage. */
        data class AttemptDeleteCountry(val country: CountryModel) : Intent

        /** Confirms and executes country deletion. */
        data object ConfirmDeleteCountry : Intent

        /** Cancels pending country deletion. */
        data object CancelDeleteCountry : Intent

        /** Saves a country with its name, code, display name, and category default catalogs. */
        data class SaveCountry(
            val name: String,
            val code: String,
            val displayName: String,
            val defaultCatalogs: Map<String, String?>,
            val defaultChannel: String = "DIRECT",
            val defaultCatalogYears: Map<String, Int?> = emptyMap(),
        ) : Intent
    }

    /**
     * Internal actions for state reductions within [CountriesViewModel].
     */
    sealed interface Action {
        /** Clears the error message in state. */
        data object ClearError : Action

        /** Updates the adding country flag in state. */
        data class SetAddingCountry(val isAdding: Boolean) : Action

        /** Updates the editing country in state. */
        data class SetEditingCountry(val country: CountryModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String) : Action

        /** Sets the country pending deletion in state. */
        data class SetDeletingCountry(val country: CountryModel?) : Action
    }

    private val _state = MutableStateFlow(CountriesViewState())

    /**
     * Observable state flow representing current countries view state.
     */
    val state: StateFlow<CountriesViewState> = _state.asStateFlow()

    /** Flow of all countries available in the repository. */
    val countries = repository.getAllCountries()

    /** Flow of all catalogs available in the repository. */
    val catalogs = publishersRepository.getAllPublishers()

    /** Flow of all categories available in the repository. */
    val categories = categoriesRepository.getAllCategories()

    /** Observable state of whether Storefront integration is actively enabled. */
    val isStorefrontEnabled: StateFlow<Boolean> =
        settingsRepository?.isStorefrontEnabled ?: MutableStateFlow(false)

    /** Observable state of available sales channels. */
    val availableChannels: StateFlow<List<SalesChannelModel>> =
        salesChannelRegistry?.channels ?: MutableStateFlow(emptyList())

    /**
     * Processes a [CountriesViewModel.Intent] to execute country operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingCountry -> setAddingCountry(intent.isAdding)
            is Intent.SetEditingCountry -> setEditingCountry(intent.country)
            is Intent.AttemptDeleteCountry -> attemptDeleteCountry(intent.country)
            is Intent.ConfirmDeleteCountry -> confirmDeleteCountry()
            is Intent.CancelDeleteCountry -> cancelDeleteCountry()
            is Intent.SaveCountry ->
                saveCountry(
                    intent.name,
                    intent.code,
                    intent.displayName,
                    intent.defaultCatalogs,
                    intent.defaultChannel,
                    intent.defaultCatalogYears,
                )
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
            val count = withContext(Dispatchers.Default) { repository.countCountryItems(country.id) }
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
                    repository.deleteCountry(country.id)
                }
                if (_state.value.editingCountry?.id == country.id) {
                    updateState(Action.SetEditingCountry(null))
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
        return repository.getCountryDefaultPublishers(countryId)
    }

    /** Returns a map of category IDs to their optional default edition years for the specified country. */
    fun getCountryDefaultPublisherYears(countryId: String): Map<String, Int?> {
        return repository.getCountryDefaultPublisherYears(countryId)
    }

    /**
     * Saves the current country being added or edited.
     *
     * @param name The name of the country.
     * @param code The country code.
     * @param displayName The display name of the country.
     * @param defaultCatalogs A map assigning default catalog IDs to category IDs for this country.
     * @param defaultChannel The default sales channel for this country (defaults to `"DIRECT"`).
     * @param defaultCatalogYears Optional per-category default edition years for this country's catalogs.
     */
    private fun saveCountry(
        name: String,
        code: String,
        displayName: String,
        defaultCatalogs: Map<String, String?>,
        defaultChannel: String = "DIRECT",
        defaultCatalogYears: Map<String, Int?> = emptyMap(),
    ) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    val countryId =
                        if (_state.value.isAddingCountry) {
                            repository.addCountry(
                                name,
                                code.takeIf { it.isNotBlank() },
                                displayName.takeIf { it.isNotBlank() },
                                defaultChannel,
                            )
                        } else {
                            _state.value.editingCountry?.let { country ->
                                repository.updateCountry(
                                    country.id,
                                    name,
                                    code.takeIf { it.isNotBlank() },
                                    displayName.takeIf { it.isNotBlank() },
                                    defaultChannel,
                                )
                                country.id
                            }
                        }

                    if (countryId != null) {
                        defaultCatalogs.forEach { (categoryId, catalogId) ->
                            repository.setCountryDefaultPublisher(
                                countryId = countryId,
                                categoryId = categoryId,
                                catalogId = catalogId,
                                defaultEditionYear = if (catalogId != null) defaultCatalogYears[categoryId] else null,
                            )
                        }
                    }
                }
                appEventBus?.notifyReferenceItemUpdated()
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
