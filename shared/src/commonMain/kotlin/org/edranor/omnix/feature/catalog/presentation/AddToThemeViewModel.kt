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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository

/**
 * UI state for selecting or creating a theme to assign catalog items to.
 *
 * @property availableThemes Existing catalog themes.
 * @property selectedThemeId Identifier of the selected existing theme, if any.
 * @property isCreatingNewTheme Whether the user is creating a new theme on the fly.
 * @property newThemeName Name for the new theme to create.
 * @property newThemeParentId Optional parent theme identifier for hierarchical categorization.
 * @property newThemeDescription Optional notes/description for the new theme.
 * @property isLoading Whether theme operations or data loading are in progress.
 * @property errorMessage Optional error message describing a failed operation.
 */
data class AddToThemeViewState(
    val availableThemes: List<ThemeModel> = emptyList(),
    val selectedThemeId: String? = null,
    val isCreatingNewTheme: Boolean = false,
    val newThemeName: String = "",
    val newThemeParentId: String? = null,
    val newThemeDescription: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * ViewModel managing the state and operations for adding one or multiple reference items to a theme.
 */
class AddToThemeViewModel(
    private val themeRepository: ThemeRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddToThemeViewState())

    /** Observes the current UI state. */
    val state: StateFlow<AddToThemeViewState> = _state.asStateFlow()

    /**
     * Loads available themes and selects the specified initial theme if present.
     *
     * @param initialThemeId Optional theme identifier to pre-select.
     */
    fun loadThemes(initialThemeId: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            themeRepository.getAllThemesFlow().collect { themes ->
                _state.update { current ->
                    val selected =
                        initialThemeId?.takeIf { id -> themes.any { it.id == id } }
                            ?: current.selectedThemeId?.takeIf { id -> themes.any { it.id == id } }
                            ?: themes.firstOrNull()?.id
                    current.copy(
                        availableThemes = themes,
                        selectedThemeId = selected,
                        isCreatingNewTheme = themes.isEmpty() || current.isCreatingNewTheme,
                        isLoading = false,
                    )
                }
            }
        }
    }

    /** Selects an existing theme by [themeId]. */
    fun selectTheme(themeId: String?) {
        _state.update { it.copy(selectedThemeId = themeId, errorMessage = null) }
    }

    /** Toggles between selecting an existing theme and creating a new theme. */
    fun setIsCreatingNewTheme(isCreating: Boolean) {
        _state.update { it.copy(isCreatingNewTheme = isCreating, errorMessage = null) }
    }

    /** Updates the name for the new theme being created. */
    fun setNewThemeName(name: String) {
        _state.update { it.copy(newThemeName = name, errorMessage = null) }
    }

    /** Updates the parent theme identifier for the new theme being created. */
    fun setNewThemeParentId(parentId: String?) {
        _state.update { it.copy(newThemeParentId = parentId, errorMessage = null) }
    }

    /** Updates the description for the new theme being created. */
    fun setNewThemeDescription(description: String) {
        _state.update { it.copy(newThemeDescription = description, errorMessage = null) }
    }

    /**
     * Saves or links the given [referenceItemIds] to the selected or newly created theme.
     *
     * @param referenceItemIds The identifiers of the reference items to add.
     * @param onSuccess Callback invoked with the assigned theme's name upon successful persistence.
     */
    fun saveItemsToTheme(
        referenceItemIds: List<String>,
        onSuccess: (themeName: String) -> Unit,
    ) {
        if (referenceItemIds.isEmpty()) {
            _state.update { it.copy(errorMessage = "No items selected to add to theme.") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val currentState = _state.value
                val targetThemeId: String
                val targetThemeName: String

                if (currentState.isCreatingNewTheme) {
                    val name = currentState.newThemeName.trim()
                    if (name.isBlank()) {
                        _state.update { it.copy(isLoading = false, errorMessage = "Theme name cannot be empty.") }
                        return@launch
                    }

                    // Check if theme with same name already exists (case-insensitive)
                    val existing = currentState.availableThemes.find { it.name.equals(name, ignoreCase = true) }
                    if (existing != null) {
                        targetThemeId = existing.id
                        targetThemeName = existing.name
                    } else {
                        val newId = generateUuidString()
                        val newTheme =
                            ThemeModel(
                                id = newId,
                                name = name,
                                parentThemeId = currentState.newThemeParentId?.takeIf { it.isNotBlank() },
                                description = currentState.newThemeDescription.takeIf { it.isNotBlank() },
                            )
                        themeRepository.insertTheme(newTheme)
                        targetThemeId = newId
                        targetThemeName = name
                    }
                } else {
                    val selectedId = currentState.selectedThemeId
                    val theme = currentState.availableThemes.find { it.id == selectedId }
                    if (theme == null) {
                        _state.update { it.copy(isLoading = false, errorMessage = "Please select a theme.") }
                        return@launch
                    }
                    targetThemeId = theme.id
                    targetThemeName = theme.name
                }

                themeRepository.addItemsToTheme(targetThemeId, referenceItemIds)
                _state.update { it.copy(isLoading = false) }
                onSuccess(targetThemeName)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to add items to theme.",
                    )
                }
            }
        }
    }
}
