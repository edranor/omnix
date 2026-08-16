package org.edranor.timbrix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.feature.reports.data.AlbumRepository

class AlbumListViewModel(
    private val albumRepository: AlbumRepository,
) : ViewModel() {
    private val _albums = MutableStateFlow<List<Printable_album>>(emptyList())
    val albums: StateFlow<List<Printable_album>> = _albums.asStateFlow()

    init {
        loadAlbums()
    }

    fun loadAlbums() {
        viewModelScope.launch {
            _albums.value = albumRepository.getAllAlbums()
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
}
