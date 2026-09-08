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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel

data class DataSourcesViewState(
    val appError: String? = null,
    val editingDataSource: DataSourceModel? = null,
    val isAddingDataSource: Boolean = false,
    val deletingDataSource: DataSourceModel? = null,
    val dataSources: List<DataSourceModel> = emptyList(),
)

class DataSourcesViewModel(
    private val repository: DataSourcesRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    sealed interface Intent {
        data class SetAddingDataSource(val isAdding: Boolean) : Intent

        data class SetEditingDataSource(val source: DataSourceModel?) : Intent

        data class AttemptDeleteDataSource(val source: DataSourceModel) : Intent

        data object CancelDeleteDataSource : Intent

        data object ConfirmDeleteDataSource : Intent

        data object ClearError : Intent

        data class SaveDataSource(val id: String, val name: String, val code: String?) : Intent
    }

    sealed interface Action {
        data class SetAddingDataSource(val isAdding: Boolean) : Action

        data class SetEditingDataSource(val source: DataSourceModel?) : Action

        data class SetDeletingDataSource(val source: DataSourceModel?) : Action

        data class SetAppError(val error: String?) : Action

        data object ClearError : Action

        data class SetDataSources(val dataSources: List<DataSourceModel>) : Action
    }

    private val _state = MutableStateFlow(DataSourcesViewState())
    val state: StateFlow<DataSourcesViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllDataSources().collect {
                updateState(Action.SetDataSources(it))
            }
        }
    }

    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.SetAddingDataSource -> setAddingDataSource(intent.isAdding)
            is Intent.SetEditingDataSource -> setEditingDataSource(intent.source)
            is Intent.AttemptDeleteDataSource -> attemptDeleteDataSource(intent.source)
            is Intent.CancelDeleteDataSource -> cancelDeleteDataSource()
            is Intent.ConfirmDeleteDataSource -> confirmDeleteDataSource()
            is Intent.ClearError -> clearError()
            is Intent.SaveDataSource -> saveDataSource(intent.id, intent.name, intent.code)
        }
    }

    private fun reduce(
        state: DataSourcesViewState,
        action: Action,
    ): DataSourcesViewState {
        return when (action) {
            is Action.SetAddingDataSource ->
                state.copy(
                    isAddingDataSource = action.isAdding,
                    editingDataSource = if (action.isAdding) null else state.editingDataSource,
                )
            is Action.SetEditingDataSource ->
                state.copy(
                    editingDataSource = action.source,
                    isAddingDataSource = if (action.source != null) false else state.isAddingDataSource,
                )
            is Action.SetDeletingDataSource -> state.copy(deletingDataSource = action.source)
            is Action.SetAppError -> state.copy(appError = action.error)
            is Action.ClearError -> state.copy(appError = null)
            is Action.SetDataSources -> state.copy(dataSources = action.dataSources)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun setAddingDataSource(isAdding: Boolean) {
        updateState(Action.SetAddingDataSource(isAdding))
    }

    private fun setEditingDataSource(source: DataSourceModel?) {
        updateState(Action.SetEditingDataSource(source))
    }

    private fun attemptDeleteDataSource(source: DataSourceModel) {
        updateState(Action.SetDeletingDataSource(source))
    }

    private fun cancelDeleteDataSource() {
        updateState(Action.SetDeletingDataSource(null))
    }

    private fun confirmDeleteDataSource() {
        val source = _state.value.deletingDataSource ?: return
        viewModelScope.launch {
            try {
                repository.deleteDataSource(source.id)
                updateState(Action.SetDeletingDataSource(null))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError(e.message ?: "Failed to delete data source"))
                updateState(Action.SetDeletingDataSource(null))
            }
        }
    }

    private fun clearError() {
        updateState(Action.ClearError)
    }

    private fun saveDataSource(
        id: String,
        name: String,
        code: String?,
    ) {
        viewModelScope.launch {
            try {
                if (_state.value.isAddingDataSource) {
                    repository.addDataSource(id, name, code)
                    updateState(Action.SetAddingDataSource(false))
                } else if (_state.value.editingDataSource != null) {
                    repository.updateDataSource(id, name, code)
                    updateState(Action.SetEditingDataSource(null))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState(Action.SetAppError(e.message ?: "Failed to save data source"))
            }
        }
    }
}
