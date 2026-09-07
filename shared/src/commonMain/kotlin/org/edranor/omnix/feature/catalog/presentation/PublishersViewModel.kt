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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel

data class PublishersViewState(
    val appError: String? = null,
    val editingCatalog: PublisherModel? = null,
    val deletingCatalog: PublisherModel? = null,
    val isAddingCatalog: Boolean = false,
)

class PublishersViewModel(
    private val repository: PublishersRepository?,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(PublishersViewState())
    val state: StateFlow<PublishersViewState> = _state.asStateFlow()

    val catalogs = repository?.getAllPublishers() ?: flowOf(emptyList())

    fun clearError() {
        _state.update { it.copy(appError = null) }
    }

    fun setAddingPublisher(isAdding: Boolean) {
        _state.update { it.copy(isAddingCatalog = isAdding) }
    }

    fun setEditingPublisher(catalog: PublisherModel?) {
        _state.update { it.copy(editingCatalog = catalog) }
    }

    fun attemptDeletePublisher(catalog: PublisherModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countReferenceItems(catalog.id) ?: 0 }
            if (count > 0) {
                _state.update { it.copy(appError = "Cannot delete: This catalog is used by $count item(s).") }
            } else {
                _state.update { it.copy(deletingCatalog = catalog) }
            }
        }
    }

    fun confirmDeletePublisher() {
        _state.value.deletingCatalog?.let { cat ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deletePublisher(cat.id)
                }
                _state.update { it.copy(deletingCatalog = null) }
            }
        }
    }

    fun cancelDeletePublisher() {
        _state.update { it.copy(deletingCatalog = null) }
    }

    fun savePublisher(
        code: String,
        name: String,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_state.value.isAddingCatalog) {
                        repository?.addPublisher(code, name)
                    } else {
                        _state.value.editingCatalog?.let { cat ->
                            repository?.updatePublisher(cat.id, code, name)
                        }
                    }
                }
                _state.update { it.copy(isAddingCatalog = false, editingCatalog = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(appError = "Error saving catalog: ${e.message}") }
            }
        }
    }
}
