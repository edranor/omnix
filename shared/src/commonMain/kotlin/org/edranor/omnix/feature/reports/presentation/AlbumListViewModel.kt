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
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel

data class AlbumListViewState(
    val albums: List<AlbumModel> = emptyList(),
    val templates: List<String> = emptyList(),
    val datasets: List<SavedDatasetModel> = emptyList(),
    val message: String? = null,
)

class AlbumListViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(AlbumListViewState())
    val state: StateFlow<AlbumListViewState> = _state.asStateFlow()

    sealed interface Action {
        data class SetAlbums(val albums: List<AlbumModel>) : Action

        data class SetTemplates(val templates: List<String>) : Action

        data class SetDatasets(val datasets: List<SavedDatasetModel>) : Action

        data class SetMessage(val message: String?) : Action

        object LoadAlbums : Action

        object LoadTemplates : Action

        object LoadDatasets : Action

        object ClearMessage : Action

        data class CreateAlbum(val name: String, val templateFilename: String?) : Action

        data class DeleteAlbum(val id: String) : Action

        data class UpdateAlbum(val updatedAlbum: AlbumModel) : Action
    }

    init {
        processIntent(Action.LoadAlbums)
        processIntent(Action.LoadTemplates)
        processIntent(Action.LoadDatasets)
    }

    fun processIntent(action: Action) {
        when (action) {
            is Action.LoadDatasets -> {
                viewModelScope.launch {
                    albumRepository.getAllSavedDatasets().collect { d ->
                        _state.update { reduce(it, Action.SetDatasets(d)) }
                    }
                }
            }
            is Action.LoadAlbums -> {
                viewModelScope.launch {
                    val albums = albumRepository.getAllAlbums()
                    _state.update { reduce(it, Action.SetAlbums(albums)) }
                }
            }
            is Action.LoadTemplates -> {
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
            is Action.ClearMessage -> {
                _state.update { reduce(it, Action.SetMessage(null)) }
            }
            is Action.CreateAlbum -> {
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
            is Action.DeleteAlbum -> {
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
            is Action.UpdateAlbum -> {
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
            else -> {
                _state.update { reduce(it, action) }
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
