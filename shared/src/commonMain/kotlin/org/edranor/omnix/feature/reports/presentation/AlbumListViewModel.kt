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
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumModel

class AlbumListViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()
    private val _albums = MutableStateFlow<List<AlbumModel>>(emptyList())
    val albums: StateFlow<List<AlbumModel>> = _albums.asStateFlow()

    private val _templates = MutableStateFlow<List<String>>(emptyList())
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _datasets = MutableStateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>>(emptyList())
    val datasets: StateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>> = _datasets.asStateFlow()

    init {
        loadAlbums()
        loadTemplates()
        loadDatasets()
    }

    private fun loadDatasets() {
        viewModelScope.launch {
            albumRepository.getAllSavedDatasets().collect { d ->
                _datasets.value = d
            }
        }
    }

    fun loadAlbums() {
        viewModelScope.launch {
            _albums.value = albumRepository.getAllAlbums()
        }
    }

    private fun loadTemplates() {
        viewModelScope.launch {
            if (settingsRepository == null) return@launch
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isNotBlank()) {
                    val files = externalToolsLauncher.listTemplates(path)
                    _templates.value = files
                } else {
                    _templates.value = emptyList()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun createAlbum(
        name: String,
        templateFilename: String?,
    ) {
        viewModelScope.launch {
            try {
                val album =
                    AlbumModel(
                        id = "album_" + generateUuidString(),
                        name = name,
                        templateFilename = templateFilename,
                        // Default US Letter width in mm
                        pageWidth = 215.9,
                        // Default US Letter height in mm
                        pageHeight = 279.4,
                        topMargin = 20.0,
                        bottomMargin = 20.0,
                        leftMargin = 20.0,
                        rightMargin = 20.0,
                        horizontalSpacing = 5.0,
                        verticalSpacing = 5.0,
                        mountBorderSize = 2.0,
                        defaultHeader = name,
                        defaultSubHeader = null,
                        defaultFooter = null,
                        datasetId = null,
                    )
                albumRepository.insertAlbum(album)
                loadAlbums()
                _message.value = "Album created successfully."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _message.value = "Error creating album: ${e.message}"
            }
        }
    }

    fun deleteAlbum(id: String) {
        viewModelScope.launch {
            try {
                albumRepository.deleteAlbum(id)
                loadAlbums()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Error deleting album: ${e.message}"
            }
        }
    }

    fun updateAlbum(updatedAlbum: AlbumModel) {
        viewModelScope.launch {
            try {
                albumRepository.updateAlbum(updatedAlbum)
                loadAlbums()
                _message.value = "Album updated successfully."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _message.value = "Error updating album: ${e.message}"
            }
        }
    }
}
