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
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel

class DataSourcesViewModel(
    private val repository: DataSourcesRepository,
    private val defaultDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default,
) : ViewModel() {
    val dataSources = repository.getAllDataSources()

    private val _editingDataSource = MutableStateFlow<DataSourceModel?>(null)
    val editingDataSource: StateFlow<DataSourceModel?> = _editingDataSource.asStateFlow()

    private val _isAddingDataSource = MutableStateFlow(false)
    val isAddingDataSource: StateFlow<Boolean> = _isAddingDataSource.asStateFlow()

    private val _deletingDataSource = MutableStateFlow<DataSourceModel?>(null)
    val deletingDataSource: StateFlow<DataSourceModel?> = _deletingDataSource.asStateFlow()

    private val _appError = MutableStateFlow<String?>(null)
    val appError: StateFlow<String?> = _appError.asStateFlow()

    fun setAddingDataSource(isAdding: Boolean) {
        _isAddingDataSource.value = isAdding
        if (isAdding) _editingDataSource.value = null
    }

    fun setEditingDataSource(source: DataSourceModel?) {
        _editingDataSource.value = source
        if (source != null) _isAddingDataSource.value = false
    }

    fun attemptDeleteDataSource(source: DataSourceModel) {
        _deletingDataSource.value = source
    }

    fun cancelDeleteDataSource() {
        _deletingDataSource.value = null
    }

    fun confirmDeleteDataSource() {
        val source = _deletingDataSource.value ?: return
        viewModelScope.launch {
            try {
                repository.deleteDataSource(source.id)
                _deletingDataSource.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = e.message ?: "Failed to delete data source"
                _deletingDataSource.value = null
            }
        }
    }

    fun clearError() {
        _appError.value = null
    }

    fun saveDataSource(
        id: String,
        name: String,
        code: String?,
    ) {
        viewModelScope.launch {
            try {
                if (_isAddingDataSource.value) {
                    repository.addDataSource(id, name, code)
                    _isAddingDataSource.value = false
                } else if (_editingDataSource.value != null) {
                    repository.updateDataSource(id, name, code)
                    _editingDataSource.value = null
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = e.message ?: "Failed to save data source"
            }
        }
    }
}
