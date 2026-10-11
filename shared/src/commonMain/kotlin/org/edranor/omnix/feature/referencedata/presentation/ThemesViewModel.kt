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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository

/**
 * UI state for reference data themes management.
 *
 * @property appError Error message to display, if any.
 * @property editingTheme Theme model currently open in the edit inspector, or null.
 * @property deletingTheme Theme model currently pending deletion confirmation, or null.
 * @property isAddingTheme Whether the add theme inspector is visible.
 */
data class ThemesViewState(
    val appError: String? = null,
    val editingTheme: ThemeModel? = null,
    val deletingTheme: ThemeModel? = null,
    val isAddingTheme: Boolean = false,
)

/**
 * ViewModel managing catalog themes reference data, parent-child hierarchies, and metrics rollups.
 *
 * @param repository Repository for catalog themes and associations.
 * @param defaultDispatcher Coroutine dispatcher for background tasks.
 */
class ThemesViewModel(
    private val repository: ThemeRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /** User intents supported by [ThemesViewModel]. */
    sealed interface Intent {
        /** Clears the current error message. */
        data object ClearError : Intent

        /** Sets whether the add theme inspector is open. */
        data class SetAddingTheme(val isAdding: Boolean) : Intent

        /** Sets the theme currently being edited. */
        data class SetEditingTheme(val theme: ThemeModel?) : Intent

        /** Initiates deletion confirmation for a theme. */
        data class AttemptDeleteTheme(val theme: ThemeModel) : Intent

        /** Confirms and executes theme deletion. */
        data object ConfirmDeleteTheme : Intent

        /** Cancels pending theme deletion. */
        data object CancelDeleteTheme : Intent

        /** Saves a new or modified theme with cycle prevention. */
        data class SaveTheme(val theme: ThemeModel) : Intent
    }

    /** Internal state reduction actions. */
    sealed interface Action {
        /** Clears the application error. */
        data object ClearError : Action

        /** Updates the adding theme flag. */
        data class SetAddingTheme(val isAdding: Boolean) : Action

        /** Updates the editing theme model. */
        data class SetEditingTheme(val theme: ThemeModel?) : Action

        /** Updates the deleting theme model. */
        data class SetDeletingTheme(val theme: ThemeModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String) : Action
    }

    private val _state = MutableStateFlow(ThemesViewState())

    /** Observable flow of the themes management UI state. */
    val state: StateFlow<ThemesViewState> = _state.asStateFlow()

    /** Reactive flow of all themes enriched with inventory item count rollups. */
    val themes: Flow<List<ThemeModel>> =
        combine(
            repository.getAllThemesFlow(),
            repository.getInventoryCountsByThemeFlow().onStart { emit(emptyMap()) },
        ) { themeList, metricsMap ->
            themeList.map { theme ->
                val metrics = metricsMap[theme.id]
                if (metrics != null) {
                    theme.copy(
                        totalCatalogItems = metrics.totalCatalogItems,
                        ownedDistinctItems = metrics.ownedDistinctItems,
                        ownedCopyCount = metrics.ownedCopyCount,
                        wantedCopyCount = metrics.wantedCopyCount,
                        totalOwnedValue = metrics.totalOwnedValue,
                        totalCost = metrics.totalCost,
                    )
                } else {
                    theme
                }
            }
        }

    /**
     * Processes a [ThemesViewModel.Intent] to execute theme management operations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.ClearError -> updateState(Action.ClearError)
            is Intent.SetAddingTheme -> updateState(Action.SetAddingTheme(intent.isAdding))
            is Intent.SetEditingTheme -> updateState(Action.SetEditingTheme(intent.theme))
            is Intent.AttemptDeleteTheme -> updateState(Action.SetDeletingTheme(intent.theme))
            is Intent.ConfirmDeleteTheme -> confirmDeleteTheme()
            is Intent.CancelDeleteTheme -> updateState(Action.SetDeletingTheme(null))
            is Intent.SaveTheme -> saveTheme(intent.theme)
        }
    }

    private fun reduce(
        state: ThemesViewState,
        action: Action,
    ): ThemesViewState =
        when (action) {
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetAddingTheme ->
                state.copy(
                    isAddingTheme = action.isAdding,
                    editingTheme = if (action.isAdding) null else state.editingTheme,
                    appError = null,
                )
            is Action.SetEditingTheme ->
                state.copy(
                    editingTheme = action.theme,
                    isAddingTheme = if (action.theme != null) false else state.isAddingTheme,
                    appError = null,
                )
            is Action.SetDeletingTheme -> state.copy(deletingTheme = action.theme, appError = null)
            is Action.SetAppError -> state.copy(appError = action.error)
        }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun confirmDeleteTheme() {
        val theme = _state.value.deletingTheme ?: return
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    repository.deleteTheme(theme.id)
                }
                updateState(Action.SetDeletingTheme(null))
                if (_state.value.editingTheme?.id == theme.id) {
                    updateState(Action.SetEditingTheme(null))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                updateState(Action.SetAppError(e.message ?: "Failed to delete theme"))
            }
        }
    }

    private fun saveTheme(theme: ThemeModel) {
        val trimmedName = theme.name.trim()
        if (trimmedName.isBlank()) {
            updateState(Action.SetAppError("Theme name cannot be empty."))
            return
        }

        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    val isAdding = _state.value.isAddingTheme
                    val isNew = isAdding || theme.id.isBlank()
                    val allThemes = repository.getAllThemes()

                    val parentId = theme.parentThemeId?.trim()?.takeIf { it.isNotBlank() }

                    if (parentId != null) {
                        if (allThemes.none { it.id == parentId }) {
                            updateState(Action.SetAppError("Selected parent theme does not exist."))
                            return@withContext
                        }

                        if (!isNew) {
                            if (parentId == theme.id) {
                                updateState(Action.SetAppError("Cannot set theme as its own parent."))
                                return@withContext
                            }
                            val descendants = getDescendantThemeIds(theme.id, allThemes)
                            if (parentId in descendants) {
                                updateState(
                                    Action.SetAppError(
                                        "Cannot set descendant theme as parent: circular hierarchy detected.",
                                    ),
                                )
                                return@withContext
                            }
                        }
                    }

                    val duplicateName =
                        allThemes.any {
                            it.name.equals(trimmedName, ignoreCase = true) &&
                                (if (isNew) true else it.id != theme.id)
                        }
                    if (duplicateName) {
                        updateState(Action.SetAppError("A theme named '$trimmedName' already exists."))
                        return@withContext
                    }

                    val trimmedTheme =
                        theme.copy(
                            name = trimmedName,
                            parentThemeId = parentId,
                            description = theme.description?.trim()?.takeIf { it.isNotBlank() },
                        )

                    if (isNew) {
                        val newId = if (isAdding) generateUuidString() else trimmedTheme.id.ifBlank { generateUuidString() }
                        repository.insertTheme(trimmedTheme.copy(id = newId))
                    } else {
                        repository.updateTheme(trimmedTheme)
                    }

                    updateState(Action.SetAddingTheme(false))
                    updateState(Action.SetEditingTheme(null))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                updateState(Action.SetAppError(e.message ?: "Failed to save theme"))
            }
        }
    }
}

/**
 * Recursively resolves all descendant theme IDs for a given theme to prevent circular parent-child hierarchies.
 *
 * @param themeId The root theme identifier to find descendants for.
 * @param allThemes Complete list of known themes.
 * @return Set of theme IDs representing all direct and indirect descendants.
 */
fun getDescendantThemeIds(
    themeId: String,
    allThemes: List<ThemeModel>,
): Set<String> {
    val descendants = mutableSetOf<String>()
    val queue = ArrayDeque<String>()
    queue.add(themeId)
    while (queue.isNotEmpty()) {
        val currentId = queue.removeFirst()
        val directChildren = allThemes.filter { it.parentThemeId == currentId }.map { it.id }
        for (childId in directChildren) {
            if (descendants.add(childId)) {
                queue.add(childId)
            }
        }
    }
    return descendants
}
