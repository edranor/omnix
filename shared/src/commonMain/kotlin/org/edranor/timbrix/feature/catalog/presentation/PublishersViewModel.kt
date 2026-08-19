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

package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.domain.PublisherModel

/**
 * ViewModel responsible for managing the list of catalogs and handling operations
 * such as adding, editing, and deleting catalogs.
 *
 * @property repository Repository for performing CRUD operations on catalogs.
 */
class PublishersViewModel(
    private val repository: PublishersRepository?,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _appError = MutableStateFlow<String?>(null)

    /** State containing the current application error message, if any. */
    val appError: StateFlow<String?> = _appError.asStateFlow()

    /** Flow of all available catalogs. */
    val catalogs = repository?.getAllPublishers() ?: flowOf(emptyList())

    private val _editingCatalog = MutableStateFlow<PublisherModel?>(null)

    /** State representing the catalog currently being edited, or null if none. */
    val editingCatalog: StateFlow<PublisherModel?> = _editingCatalog.asStateFlow()

    private val _deletingCatalog = MutableStateFlow<PublisherModel?>(null)

    /** State representing the catalog currently pending deletion confirmation, or null if none. */
    val deletingCatalog: StateFlow<PublisherModel?> = _deletingCatalog.asStateFlow()

    private val _isAddingCatalog = MutableStateFlow(false)

    /** State indicating whether the user is currently in the process of adding a new catalog. */
    val isAddingCatalog: StateFlow<Boolean> = _isAddingCatalog.asStateFlow()

    /** Clears the current application error message. */
    fun clearError() {
        _appError.value = null
    }

    /**
     * Toggles the state of adding a new catalog.
     *
     * @param isAdding True if adding a new catalog, false otherwise.
     */
    fun setAddingPublisher(isAdding: Boolean) {
        _isAddingCatalog.value = isAdding
    }

    /**
     * Sets the catalog to be edited.
     *
     * @param catalog The catalog to edit, or null to clear the selection.
     */
    fun setEditingPublisher(catalog: PublisherModel?) {
        _editingCatalog.value = catalog
    }

    /**
     * Initiates the deletion process for a catalog. Validates if the catalog
     * can be deleted (e.g., has no associated items).
     *
     * @param catalog The catalog to attempt to delete.
     */
    fun attemptDeletePublisher(catalog: PublisherModel) {
        viewModelScope.launch {
            val count = withContext(defaultDispatcher) { repository?.countReferenceItems(catalog.id) ?: 0 }
            if (count > 0) {
                _appError.value = "Cannot delete: This catalog is used by $count item(s)."
            } else {
                _deletingCatalog.value = catalog
            }
        }
    }

    /** Confirms and executes the deletion of the catalog currently pending deletion. */
    fun confirmDeletePublisher() {
        _deletingCatalog.value?.let { cat ->
            viewModelScope.launch {
                withContext(defaultDispatcher) {
                    repository?.deletePublisher(cat.id)
                }
                _deletingCatalog.value = null
            }
        }
    }

    /** Cancels the pending deletion of a catalog. */
    fun cancelDeletePublisher() {
        _deletingCatalog.value = null
    }

    /**
     * Saves a new or edited catalog.
     *
     * @param code The code of the catalog.
     * @param name The name of the catalog.
     */
    fun savePublisher(
        code: String,
        name: String,
    ) {
        viewModelScope.launch {
            try {
                withContext(defaultDispatcher) {
                    if (_isAddingCatalog.value) {
                        repository?.addPublisher(code, name)
                    } else {
                        _editingCatalog.value?.let { cat ->
                            repository?.updatePublisher(cat.id, code, name)
                        }
                    }
                }
                _isAddingCatalog.value = false
                _editingCatalog.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appError.value = "Error saving catalog: ${e.message}"
            }
        }
    }
}
