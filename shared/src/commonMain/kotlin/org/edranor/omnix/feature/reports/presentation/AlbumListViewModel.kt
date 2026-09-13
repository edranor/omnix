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

package org.edranor.omnix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * UI state for the album list and creation screen.
 *
 * @property albums List of existing albums.
 * @property templates Available template filenames.
 * @property datasets Saved query datasets.
 * @property message User feedback or error notification, if any.
 */
data class AlbumListViewState(
    val albums: List<AlbumModel> = emptyList(),
    val templates: List<String> = emptyList(),
    val datasets: List<SavedDatasetModel> = emptyList(),
    val message: String? = null,
)

/**
 * ViewModel managing the collection of albums (listing, creating, editing metadata, and deleting).
 *
 * @param albumRepository Repository for album entities.
 * @param settingsRepository Repository for global application settings.
 */
class AlbumListViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(AlbumListViewState())

    /**
     * Observable state flow representing current album list view state.
     */
    val state: StateFlow<AlbumListViewState> = _state.asStateFlow()

    /**
     * Actions supported by [AlbumListViewModel].
     */
    sealed interface Action {
        /** Updates the list of albums in state. */
        data class SetAlbums(val albums: List<AlbumModel>) : Action

        /** Updates available templates in state. */
        data class SetTemplates(val templates: List<String>) : Action

        /** Updates available saved datasets in state. */
        data class SetDatasets(val datasets: List<SavedDatasetModel>) : Action

        /** Sets the user feedback message in state. */
        data class SetMessage(val message: String?) : Action

        /** Triggers loading of albums from the repository. */
        object LoadAlbums : Action

        /** Triggers loading of template files from disk. */
        object LoadTemplates : Action

        /** Triggers loading of saved query datasets. */
        object LoadDatasets : Action

        /** Clears the feedback message. */
        object ClearMessage : Action

        /** Creates a new album with the given name and template. */
        data class CreateAlbum(val name: String, val templateFilename: String?) : Action

        /** Deletes an album by its identifier. */
        data class DeleteAlbum(val id: String) : Action

        /** Updates an existing album's metadata. */
        data class UpdateAlbum(val updatedAlbum: AlbumModel) : Action
    }

    init {
        processIntent(Action.LoadAlbums)
        processIntent(Action.LoadTemplates)
        processIntent(Action.LoadDatasets)
    }

    /**
     * Processes an [Action] to mutate view state or perform album repository operations.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.LoadDatasets -> handleLoadDatasets(action)
            is Action.LoadAlbums -> handleLoadAlbums(action)
            is Action.LoadTemplates -> handleLoadTemplates(action)
            is Action.ClearMessage -> handleClearMessage(action)
            is Action.CreateAlbum -> handleCreateAlbum(action)
            is Action.DeleteAlbum -> handleDeleteAlbum(action)
            is Action.UpdateAlbum -> handleUpdateAlbum(action)
            else -> {
                _state.update { reduce(it, action) }
            }
        }
    }

    private fun handleLoadDatasets(action: Action.LoadDatasets) {
        viewModelScope.launch {
            albumRepository.getAllSavedDatasets().collect { d ->
                _state.update { reduce(it, Action.SetDatasets(d)) }
            }
        }
    }

    private fun handleLoadAlbums(action: Action.LoadAlbums) {
        viewModelScope.launch {
            val albums = albumRepository.getAllAlbums()
            _state.update { reduce(it, Action.SetAlbums(albums)) }
        }
    }

    private fun handleLoadTemplates(action: Action.LoadTemplates) {
        viewModelScope.launch {
            if (settingsRepository == null) return@launch
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isNotBlank()) {
                    val files = externalToolsLauncher.listTemplates(path)
                    _state.update { reduce(it, Action.SetTemplates(files)) }
                } else {
                    _state.update { reduce(it, Action.SetTemplates(emptyList())) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun handleClearMessage(action: Action.ClearMessage) {
        _state.update { reduce(it, Action.SetMessage(null)) }
    }

    private fun handleCreateAlbum(action: Action.CreateAlbum) {
        viewModelScope.launch {
            try {
                val album =
                    AlbumModel(
                        id = "album_" + generateUuidString(),
                        name = action.name,
                        templateFilename = action.templateFilename,
                        pageWidth = 215.9,
                        pageHeight = 279.4,
                        topMargin = 20.0,
                        bottomMargin = 20.0,
                        leftMargin = 20.0,
                        rightMargin = 20.0,
                        horizontalSpacing = 5.0,
                        verticalSpacing = 5.0,
                        mountBorderSize = 2.0,
                        defaultHeader = action.name,
                        defaultSubHeader = null,
                        defaultFooter = null,
                        datasetId = null,
                    )
                albumRepository.insertAlbum(album)
                processIntent(Action.LoadAlbums)
                _state.update { reduce(it, Action.SetMessage("Album created successfully.")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error creating album: ${e.message}")) }
            }
        }
    }

    private fun handleDeleteAlbum(action: Action.DeleteAlbum) {
        viewModelScope.launch {
            try {
                albumRepository.deleteAlbum(action.id)
                processIntent(Action.LoadAlbums)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetMessage("Error deleting album: ${e.message}")) }
            }
        }
    }

    private fun handleUpdateAlbum(action: Action.UpdateAlbum) {
        viewModelScope.launch {
            try {
                albumRepository.updateAlbum(action.updatedAlbum)
                processIntent(Action.LoadAlbums)
                _state.update { reduce(it, Action.SetMessage("Album updated successfully.")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error updating album: ${e.message}")) }
            }
        }
    }

    private fun reduce(
        state: AlbumListViewState,
        action: Action,
    ): AlbumListViewState {
        return when (action) {
            is Action.SetAlbums -> state.copy(albums = action.albums)
            is Action.SetTemplates -> state.copy(templates = action.templates)
            is Action.SetDatasets -> state.copy(datasets = action.datasets)
            is Action.SetMessage -> state.copy(message = action.message)
            else -> state
        }
    }
}
