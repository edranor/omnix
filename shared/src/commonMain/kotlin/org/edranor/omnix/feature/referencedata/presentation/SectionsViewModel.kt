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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository

/**
 * UI state for reference data sections management.
 *
 * @property appError Error message to display, if any.
 * @property editingSection Catalog section currently open in the edit dialog.
 * @property deletingSection Catalog section currently staged for deletion confirmation.
 * @property isAddingSection Whether the add section dialog is visible.
 * @property selectedCategoryId Currently selected category filter for section filtering.
 * @property selectedCountryId Currently selected country filter for section filtering.
 */
data class SectionsViewState(
    val appError: String? = null,
    val editingSection: CatalogSectionModel? = null,
    val deletingSection: CatalogSectionModel? = null,
    val isAddingSection: Boolean = false,
    val selectedCategoryId: String? = null,
    val selectedCountryId: String? = null,
)

/**
 * ViewModel responsible for managing catalog sections in the reference data screen.
 *
 * @param repository Repository for catalog section entities.
 * @param countriesRepository Repository for country entities.
 * @param categoriesRepository Repository for category entities.
 * @param countryGroupRepository Repository for country groups, optional.
 * @param defaultDispatcher Coroutine dispatcher for background queries.
 */
class SectionsViewModel(
    private val repository: CatalogSectionRepository,
    private val countriesRepository: CountriesRepository,
    private val categoriesRepository: CategoriesRepository,
    private val countryGroupRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository? = null,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /** User intents supported by [SectionsViewModel]. */
    sealed interface Intent {
        /** Clears the error message. */
        data object ClearError : Intent

        /** Sets whether the add section dialog is visible. */
        data class SetAddingSection(val isAdding: Boolean) : Intent

        /** Sets the section currently being edited. */
        data class SetEditingSection(val section: CatalogSectionModel?) : Intent

        /** Initiates section deletion confirmation. */
        data class AttemptDeleteSection(val section: CatalogSectionModel) : Intent

        /** Confirms and executes section deletion. */
        data object ConfirmDeleteSection : Intent

        /** Cancels pending section deletion. */
        data object CancelDeleteSection : Intent

        /** Saves a new or modified catalog section. */
        data class SaveSection(val section: CatalogSectionModel) : Intent

        /** Creates a new country group from selected countries and saves the section scoped to it. */
        data class SaveSectionWithNewGroup(
            val section: CatalogSectionModel,
            val groupName: String,
            val memberCountryIds: List<String>,
        ) : Intent

        /** Filters sections by category. */
        data class SelectCategory(val categoryId: String?) : Intent

        /** Filters sections by country. */
        data class SelectCountry(val countryId: String?) : Intent
    }

    /** Internal actions for state reductions within [SectionsViewModel]. */
    sealed interface Action {
        /** Clears the error in state. */
        data object ClearError : Action

        /** Updates the adding section flag. */
        data class SetAddingSection(val isAdding: Boolean) : Action

        /** Updates the editing section model. */
        data class SetEditingSection(val section: CatalogSectionModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String) : Action

        /** Sets the section to delete in state. */
        data class SetDeletingSection(val section: CatalogSectionModel?) : Action

        /** Sets the active category filter in state. */
        data class SetSelectedCategory(val categoryId: String?) : Action

        /** Sets the active country filter in state. */
        data class SetSelectedCountry(val countryId: String?) : Action
    }

    private val _state = MutableStateFlow(SectionsViewState())

    /** Observable flow of the section management UI state. */
    val state: StateFlow<SectionsViewState> = _state.asStateFlow()

    /** Flow of all catalog sections in the repository. */
    val sections = repository.getAllSections()

    /** Flow of all countries available for associating with sections. */
    val countries = countriesRepository.getAllCountries()

    /** Flow of all categories available for associating with sections. */
    val categories = categoriesRepository.getAllCategories()

    /** Flow of all country groups available for associating with sections. */
    val countryGroups = countryGroupRepository?.getAllGroups() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    /**
     * Processes a [SectionsViewModel.Intent] to execute section operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> clearError()
            is Intent.SetAddingSection -> setAddingSection(intent.isAdding)
            is Intent.SetEditingSection -> setEditingSection(intent.section)
            is Intent.AttemptDeleteSection -> attemptDeleteSection(intent.section)
            is Intent.ConfirmDeleteSection -> confirmDeleteSection()
            is Intent.CancelDeleteSection -> cancelDeleteSection()
            is Intent.SaveSection -> saveSection(intent.section)
            is Intent.SaveSectionWithNewGroup ->
                saveSectionWithNewGroup(intent.section, intent.groupName, intent.memberCountryIds)
            is Intent.SelectCategory -> selectCategory(intent.categoryId)
            is Intent.SelectCountry -> selectCountry(intent.countryId)
        }
    }

    private fun reduce(
        state: SectionsViewState,
        action: Action,
    ): SectionsViewState =
        when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingSection -> state.copy(isAddingSection = action.isAdding)
            is Action.SetEditingSection -> state.copy(editingSection = action.section)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.SetDeletingSection -> state.copy(deletingSection = action.section)
            is Action.SetSelectedCategory -> state.copy(selectedCategoryId = action.categoryId)
            is Action.SetSelectedCountry -> state.copy(selectedCountryId = action.countryId)
        }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun clearError() {
        updateState(Action.ClearError)
    }

    private fun setAddingSection(isAdding: Boolean) {
        updateState(Action.SetAddingSection(isAdding))
    }

    private fun setEditingSection(section: CatalogSectionModel?) {
        updateState(Action.SetEditingSection(section))
    }

    private fun selectCategory(categoryId: String?) {
        updateState(Action.SetSelectedCategory(categoryId))
    }

    private fun selectCountry(countryId: String?) {
        updateState(Action.SetSelectedCountry(countryId))
    }

    private fun attemptDeleteSection(section: CatalogSectionModel) {
        updateState(Action.SetDeletingSection(section))
    }

    private fun confirmDeleteSection() {
        val target = _state.value.deletingSection ?: return
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    repository.deleteSection(target.id)
                }
                updateState(Action.SetDeletingSection(null))
                if (_state.value.editingSection?.id == target.id) {
                    updateState(Action.SetEditingSection(null))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error deleting section: ${e.message}"))
            }
        }
    }

    private fun cancelDeleteSection() {
        updateState(Action.SetDeletingSection(null))
    }

    private fun saveSection(section: CatalogSectionModel) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    repository.saveSection(section)
                }
                updateState(Action.SetAddingSection(false))
                updateState(Action.SetEditingSection(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving section: ${e.message}"))
            }
        }
    }

    private fun saveSectionWithNewGroup(
        section: CatalogSectionModel,
        groupName: String,
        memberCountryIds: List<String>,
    ) {
        val groupRepo = countryGroupRepository
        if (groupRepo == null) {
            saveSection(section.copy(countryIds = memberCountryIds))
            return
        }
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    val newGroupId =
                        groupRepo.saveGroup(
                            org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                                id = "",
                                name = groupName.trim(),
                                memberCountryIds = memberCountryIds.distinct().sorted(),
                            ),
                        )
                    repository.saveSection(
                        section.copy(
                            countryId = null,
                            countryGroupId = newGroupId,
                            appliesToAllCountries = false,
                            countryIds = emptyList(),
                            countryGroupIds = listOf(newGroupId),
                        ),
                    )
                }
                updateState(Action.SetAddingSection(false))
                updateState(Action.SetEditingSection(null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError("Error saving section: ${e.message}"))
            }
        }
    }
}
