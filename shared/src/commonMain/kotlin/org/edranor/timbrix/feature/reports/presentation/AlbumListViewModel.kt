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

package org.edranor.timbrix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.ExternalToolsLauncher
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.feature.reports.data.AlbumRepository

class AlbumListViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()
    private val _albums = MutableStateFlow<List<Printable_album>>(emptyList())
    val albums: StateFlow<List<Printable_album>> = _albums.asStateFlow()

    private val _templates = MutableStateFlow<List<String>>(emptyList())
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _datasets = MutableStateFlow<List<org.edranor.timbrix.database.Saved_dataset>>(emptyList())
    val datasets: StateFlow<List<org.edranor.timbrix.database.Saved_dataset>> = _datasets.asStateFlow()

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
                    Printable_album(
                        id = "album_" + generateUuidString(),
                        owner_user_id = null,
                        name = name,
                        template_filename = templateFilename,
                        // Default US Letter width in mm
                        page_width = 215.9,
                        // Default US Letter height in mm
                        page_height = 279.4,
                        top_margin = 20.0,
                        bottom_margin = 20.0,
                        left_margin = 20.0,
                        right_margin = 20.0,
                        horizontal_spacing = 5.0,
                        vertical_spacing = 5.0,
                        mount_border_size = 2.0,
                        default_header = name,
                        default_sub_header = null,
                        default_footer = null,
                        dataset_id = null,
                        created_at = null,
                    )
                albumRepository.insertAlbum(album)
                loadAlbums()
                _message.value = "Album created successfully."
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
            } catch (e: Exception) {
                _message.value = "Error deleting album: ${e.message}"
            }
        }
    }

    fun updateAlbum(updatedAlbum: Printable_album) {
        viewModelScope.launch {
            try {
                albumRepository.updateAlbum(updatedAlbum)
                loadAlbums()
                _message.value = "Album updated successfully."
            } catch (e: Exception) {
                e.printStackTrace()
                _message.value = "Error updating album: ${e.message}"
            }
        }
    }
}
