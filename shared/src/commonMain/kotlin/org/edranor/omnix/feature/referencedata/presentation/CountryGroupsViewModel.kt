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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository

/**
 * UI state for country groups reference data management.
 *
 * @property appError Error message to display, if any.
 * @property editingGroup Country group model being edited, or null.
 * @property deletingGroup Country group pending deletion, or null.
 * @property deletingGroupSectionCount Number of catalog sections currently scoped to [deletingGroup].
 * @property isAddingGroup Whether the add group dialog is visible.
 */
data class CountryGroupsViewState(
    val appError: String? = null,
    val editingGroup: CountryGroupModel? = null,
    val deletingGroup: CountryGroupModel? = null,
    val deletingGroupSectionCount: Int = 0,
    val isAddingGroup: Boolean = false,
)

/**
 * ViewModel managing country groups and their memberships.
 */
class CountryGroupsViewModel(
    private val repository: CountryGroupRepository,
    private val countriesRepository: CountriesRepository,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /** Reactive flow of all country groups. */
    val groups: Flow<List<CountryGroupModel>> = repository.getAllGroups()

    /** Reactive flow of all available countries. */
    val countries: Flow<List<CountryModel>> = countriesRepository.getAllCountries()

    private val _state = MutableStateFlow(CountryGroupsViewState())
    val state: StateFlow<CountryGroupsViewState> = _state.asStateFlow()

    /** Supported user intents. */
    sealed interface Intent {
        /** Clears the current error message. */
        data object ClearError : Intent

        /** Sets whether the add group dialog is visible. */
        data class SetAddingGroup(val isAdding: Boolean) : Intent

        /** Sets the group currently being edited. */
        data class SetEditingGroup(val group: CountryGroupModel?) : Intent

        /** Initiates deletion confirmation for a group. */
        data class AttemptDeleteGroup(val group: CountryGroupModel) : Intent

        /** Confirms and executes group deletion. */
        data class ConfirmDeleteGroup(val deleteScopedSections: Boolean = false) : Intent

        /** Cancels the pending group deletion. */
        data object CancelDeleteGroup : Intent

        /** Saves or updates a country group. */
        data class SaveGroup(val group: CountryGroupModel) : Intent
    }

    private sealed interface Action {
        data object ClearError : Action

        data class SetAddingGroup(val isAdding: Boolean) : Action

        data class SetEditingGroup(val group: CountryGroupModel?) : Action

        data class SetDeletingGroup(
            val group: CountryGroupModel?,
            val scopedSectionCount: Int = 0,
        ) : Action

        data class SetError(val error: String) : Action
    }

    /**
     * Processes a user [intent] to update state or trigger side effects.
     *
     * @param intent The intent to process.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            Intent.ClearError -> reduce(Action.ClearError)
            is Intent.SetAddingGroup -> reduce(Action.SetAddingGroup(intent.isAdding))
            is Intent.SetEditingGroup -> reduce(Action.SetEditingGroup(intent.group))
            is Intent.AttemptDeleteGroup -> attemptDelete(intent.group)
            Intent.CancelDeleteGroup -> reduce(Action.SetDeletingGroup(null, 0))
            is Intent.ConfirmDeleteGroup -> confirmDelete(intent.deleteScopedSections)
            is Intent.SaveGroup -> saveGroup(intent.group)
        }
    }

    private fun reduce(action: Action) {
        _state.update { current ->
            when (action) {
                Action.ClearError -> current.copy(appError = null)
                is Action.SetAddingGroup -> current.copy(isAddingGroup = action.isAdding, appError = null)
                is Action.SetEditingGroup -> current.copy(editingGroup = action.group, appError = null)
                is Action.SetDeletingGroup ->
                    current.copy(
                        deletingGroup = action.group,
                        deletingGroupSectionCount = action.scopedSectionCount,
                        appError = null,
                    )
                is Action.SetError -> current.copy(appError = action.error)
            }
        }
    }

    private fun saveGroup(group: CountryGroupModel) {
        val trimmedName = group.name.trim()
        if (trimmedName.isEmpty()) {
            reduce(Action.SetError("Country group name cannot be blank."))
            return
        }
        val trimmedCode = group.code?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedGroup =
            group.copy(
                name = trimmedName,
                displayName = group.displayName?.trim()?.takeIf { it.isNotEmpty() },
                code = trimmedCode,
                description = group.description?.trim()?.takeIf { it.isNotEmpty() },
            )
        viewModelScope.launch {
            try {
                val duplicateError =
                    withContext(defaultDispatcher) {
                        val existingGroups = repository.getAllGroups().firstOrNull().orEmpty()
                        when {
                            existingGroups.any {
                                it.id != normalizedGroup.id &&
                                    it.name.trim().equals(trimmedName, ignoreCase = true)
                            } -> "A country group with the name '$trimmedName' already exists."
                            trimmedCode != null &&
                                existingGroups.any {
                                    it.id != normalizedGroup.id &&
                                        it.code?.trim().equals(trimmedCode, ignoreCase = true)
                                } -> "A country group with the code '$trimmedCode' already exists."
                            else -> {
                                repository.saveGroup(normalizedGroup)
                                null
                            }
                        }
                    }
                if (duplicateError != null) {
                    reduce(Action.SetError(duplicateError))
                    return@launch
                }
                reduce(Action.SetAddingGroup(false))
                reduce(Action.SetEditingGroup(null))
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val rawMessage = e.message.orEmpty()
                val friendlyMessage =
                    when {
                        rawMessage.contains("country_group.name", ignoreCase = true) ->
                            "A country group with the name '$trimmedName' already exists."
                        rawMessage.contains("country_group.code", ignoreCase = true) && trimmedCode != null ->
                            "A country group with the code '$trimmedCode' already exists."
                        else -> e.message ?: "Failed to save country group"
                    }
                reduce(Action.SetError(friendlyMessage))
            }
        }
    }

    private fun attemptDelete(group: CountryGroupModel) {
        viewModelScope.launch {
            val scopedCount =
                try {
                    withContext(defaultDispatcher) {
                        catalogSectionRepository?.getSectionsByCountryGroup(group.id)?.firstOrNull()?.size ?: 0
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    0
                }
            reduce(Action.SetDeletingGroup(group, scopedCount))
        }
    }

    private fun confirmDelete(deleteScopedSections: Boolean) {
        val group = _state.value.deletingGroup ?: return
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    repository.deleteGroup(group.id, deleteScopedSections = deleteScopedSections)
                }
                reduce(Action.SetDeletingGroup(null, 0))
                if (_state.value.editingGroup?.id == group.id) {
                    reduce(Action.SetEditingGroup(null))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reduce(Action.SetError(e.message ?: "Failed to delete country group"))
            }
        }
    }
}
