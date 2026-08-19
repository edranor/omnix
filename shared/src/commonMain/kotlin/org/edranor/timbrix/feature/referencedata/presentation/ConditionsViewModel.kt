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
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.ConditionsRepository
import org.edranor.timbrix.feature.referencedata.domain.ConditionModel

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
    private val _appError = MutableStateFlow<String?>(null)

    /** StateFlow containing the current application error message, or null if no error. */
    val appError: StateFlow<String?> = _appError.asStateFlow()

    /** Flow of all conditions available in the repository. */
    val conditions = repository?.getAllConditions() ?: flowOf(emptyList())

    val categories = categoriesRepository?.getAllCategories() ?: flowOf(emptyList())

    private val _editingCondition = MutableStateFlow<ConditionModel?>(null)

    /** StateFlow holding the condition currently being edited, or null if none. */
    val editingCondition: StateFlow<ConditionModel?> = _editingCondition.asStateFlow()
    private val _deletingCondition = MutableStateFlow<ConditionModel?>(null)

    /** StateFlow holding the condition currently being confirmed for deletion, or null if none. */
    val deletingCondition: StateFlow<ConditionModel?> = _deletingCondition.asStateFlow()
    private val _isAddingCondition = MutableStateFlow(false)

    /** StateFlow indicating whether the UI is currently in the state of adding a new condition. */
    val isAddingCondition: StateFlow<Boolean> = _isAddingCondition.asStateFlow()

    /** Clears the current application error. */
    fun clearError() {
        _appError.value = null
    }

    /** Sets the state for whether a new condition is being added. */
    fun setAddingCondition(isAdding: Boolean) {
        _isAddingCondition.value = isAdding
    }

    /** Sets the condition that is currently being edited. */
    fun setEditingCondition(condition: ConditionModel?) {
        _editingCondition.value = condition
    }

    /**
     * Attempts to delete a condition by first checking if it is assigned to any items.
     * If it is used, an error is set; otherwise, it marks the condition for deletion confirmation.
     */
    fun attemptDeleteCondition(condition: ConditionModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countConditionItems(condition.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This condition is used by $count item(s)."
            } else {
                _deletingCondition.value = condition
            }
        }
    }

    /** Confirms the deletion of the currently marked condition and removes it from the repository. */
    fun confirmDeleteCondition() {
        _deletingCondition.value?.let { condition ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deleteCondition(condition.id)
                }
                _deletingCondition.value = null
            }
        }
    }

    /** Cancels the deletion process for the currently marked condition. */
    fun cancelDeleteCondition() {
        _deletingCondition.value = null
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
                    if (_isAddingCondition.value) {
                        repository?.addCondition(code, description.takeIf { it.isNotBlank() }, categoryId)
                    } else {
                        _editingCondition.value?.let { condition ->
                            repository?.updateCondition(condition.id, code, description.takeIf { it.isNotBlank() }, categoryId)
                        }
                    }
                }
                _isAddingCondition.value = false
                _editingCondition.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving condition: ${e.message}"
            }
        }
    }
}
