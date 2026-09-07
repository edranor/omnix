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
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.ConditionModel

data class ConditionsViewState(
    val appError: String? = null,
    val editingCondition: ConditionModel? = null,
    val deletingCondition: ConditionModel? = null,
    val isAddingCondition: Boolean = false,
)

/**
 * ViewModel responsible for managing conditions in the reference data section.
 * It provides the state flow for the list of conditions and manages
 * the UI state for adding, editing, and deleting condition entries.
 */
class ConditionsViewModel(
    private val repository: ConditionsRepository?,
    private val categoriesRepository: CategoriesRepository?,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(ConditionsViewState())
    val state: StateFlow<ConditionsViewState> = _state.asStateFlow()

    /** Flow of all conditions available in the repository. */
    val conditions = repository?.getAllConditions() ?: flowOf(emptyList())

    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    /** Clears the current application error. */
    fun clearError() {
        _state.value = _state.value.copy(appError = null)
    }

    /** Sets the state for whether a new condition is being added. */
    fun setAddingCondition(isAdding: Boolean) {
        _state.value = _state.value.copy(isAddingCondition = isAdding)
    }

    /** Sets the condition that is currently being edited. */
    fun setEditingCondition(condition: ConditionModel?) {
        _state.value = _state.value.copy(editingCondition = condition)
    }

    /**
     * Attempts to delete a condition by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the condition for deletion confirmation.
     */
    fun attemptDeleteCondition(condition: ConditionModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countConditionItems(condition.id) ?: 0 }
            if (count > 0) {
                _state.value = _state.value.copy(appError = "Cannot delete: This condition is used by $count item(s).")
            } else {
                _state.value = _state.value.copy(deletingCondition = condition)
            }
        }
    }

    /** Confirms the deletion of the currently marked condition and removes it from the repository. */
    fun confirmDeleteCondition() {
        _state.value.deletingCondition?.let { condition ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deleteCondition(condition.id)
                }
                _state.value = _state.value.copy(deletingCondition = null)
            }
        }
    }

    /** Cancels the deletion process for the currently marked condition. */
    fun cancelDeleteCondition() {
        _state.value = _state.value.copy(deletingCondition = null)
    }

    /**
     * Saves the current condition being added or edited.
     *
     * @param code The code of the condition.
     * @param description The description of the condition.
     * @param categoryId The ID of the category this condition belongs to.
     */
    fun saveCondition(
        code: String,
        description: String,
        categoryId: String?,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCondition) {
                        repository?.addCondition(code, description.takeIf { it.isNotBlank() }, categoryId)
                    } else {
                        _state.value.editingCondition?.let { condition ->
                            repository?.updateCondition(condition.id, code, description.takeIf { it.isNotBlank() }, categoryId)
                        }
                    }
                }
                _state.value = _state.value.copy(isAddingCondition = false, editingCondition = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(appError = "Error saving condition: ${e.message}")
            }
        }
    }
}
