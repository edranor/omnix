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
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository

/**
 * UI state for reference data data source management.
 *
 * @property appError User feedback error message, if any.
 * @property editingDataSource Data source currently being edited, or null.
 * @property isAddingDataSource Whether the add data source dialog is open.
 * @property deletingDataSource Data source pending deletion confirmation, or null.
 * @property dataSources Current list of all configured data sources.
 */
data class DataSourcesViewState(
    val appError: String? = null,
    val editingDataSource: DataSourceModel? = null,
    val isAddingDataSource: Boolean = false,
    val deletingDataSource: DataSourceModel? = null,
    val dataSources: List<DataSourceModel> = emptyList(),
)

/**
 * ViewModel managing reference data sources (creating, editing, and deleting external catalog sources).
 *
 * @param repository Repository for data source entities.
 * @param defaultDispatcher Coroutine dispatcher for background tasks.
 */
class DataSourcesViewModel(
    private val repository: DataSourcesRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    /**
     * User intents supported by [DataSourcesViewModel].
     */
    sealed interface Intent {
        /** Sets whether the add data source dialog is visible. */
        data class SetAddingDataSource(val isAdding: Boolean) : Intent

        /** Sets the data source currently being edited. */
        data class SetEditingDataSource(val source: DataSourceModel?) : Intent

        /** Initiates data source deletion, checking for dependent items. */
        data class AttemptDeleteDataSource(val source: DataSourceModel) : Intent

        /** Cancels pending data source deletion. */
        data object CancelDeleteDataSource : Intent

        /** Confirms and executes data source deletion. */
        data object ConfirmDeleteDataSource : Intent

        /** Clears the current error message. */
        data object ClearError : Intent

        /** Saves a data source's id, name, and optional code. */
        data class SaveDataSource(val id: String, val name: String, val code: String?) : Intent
    }

    /**
     * Internal actions for state reductions within [DataSourcesViewModel].
     */
    sealed interface Action {
        /** Updates the adding data source flag in state. */
        data class SetAddingDataSource(val isAdding: Boolean) : Action

        /** Updates the editing data source in state. */
        data class SetEditingDataSource(val source: DataSourceModel?) : Action

        /** Sets the data source pending deletion in state. */
        data class SetDeletingDataSource(val source: DataSourceModel?) : Action

        /** Sets an error message in state. */
        data class SetAppError(val error: String?) : Action

        /** Clears the error message in state. */
        data object ClearError : Action

        /** Updates the list of data sources in state. */
        data class SetDataSources(val dataSources: List<DataSourceModel>) : Action
    }

    private val _state = MutableStateFlow(DataSourcesViewState())

    /**
     * Observable state flow representing current data sources view state.
     */
    val state: StateFlow<DataSourcesViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllDataSources().collect {
                updateState(Action.SetDataSources(it))
            }
        }
    }

    /**
     * Processes a [DataSourcesViewModel.Intent] to execute data source operations.
     *
     * @param intent The intent to execute.
     */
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
