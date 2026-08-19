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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.Page_element
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.Printable_page
import org.edranor.timbrix.feature.reports.data.AlbumRepository

class AddToAlbumViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _albums = MutableStateFlow<List<Printable_album>>(emptyList())
    val albums: StateFlow<List<Printable_album>> = _albums.asStateFlow()

    private val _pages = MutableStateFlow<List<Printable_page>>(emptyList())
    val pages: StateFlow<List<Printable_page>> = _pages.asStateFlow()

    private val _selectedAlbum = MutableStateFlow<Printable_album?>(null)
    val selectedAlbum: StateFlow<Printable_album?> = _selectedAlbum.asStateFlow()

    private val _selectedPage = MutableStateFlow<Printable_page?>(null)
    val selectedPage: StateFlow<Printable_page?> = _selectedPage.asStateFlow()

    private val _isConfirmMode = MutableStateFlow(false)
    val isConfirmMode: StateFlow<Boolean> = _isConfirmMode.asStateFlow()

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val allAlbums = albumRepository.getAllAlbums()
            _albums.value = allAlbums

            if (allAlbums.isNotEmpty()) {
                val lastAlbumId = settingsRepository.lastSelectedAlbumId.value
                val lastPageId = settingsRepository.lastSelectedPageId.value

                var initialAlbum = allAlbums.find { it.id == lastAlbumId }
                var initialPage: Printable_page? = null

                if (initialAlbum != null) {
                    val albumPages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    _pages.value = albumPages
                    initialPage = albumPages.find { it.id == lastPageId }

                    if (initialPage != null) {
                        // Both album and page exist from previous selection, show confirm mode
                        _isConfirmMode.value = true
                    } else if (albumPages.isNotEmpty()) {
                        initialPage = albumPages.first()
                    }
                } else {
                    initialAlbum = allAlbums.first()
                    val albumPages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    _pages.value = albumPages
                    initialPage = albumPages.firstOrNull()
                }

                _selectedAlbum.value = initialAlbum
                _selectedPage.value = initialPage
            }
        }
    }

    fun selectAlbum(albumId: String) {
        viewModelScope.launch {
            val album = _albums.value.find { it.id == albumId } ?: return@launch
            _selectedAlbum.value = album
            val albumPages = albumRepository.getPagesForAlbum(album.id)
            _pages.value = albumPages
            _selectedPage.value = albumPages.firstOrNull()
        }
    }

    fun selectPage(pageId: String) {
        _selectedPage.value = _pages.value.find { it.id == pageId }
    }

    fun enterSelectionMode() {
        _isConfirmMode.value = false
    }

    fun addReferenceItemToPage(
        referenceItemId: String,
        inventoryItemId: String? = null,
        onSuccess: () -> Unit,
    ) {
        val pageId = _selectedPage.value?.id ?: return
        val albumId = _selectedAlbum.value?.id ?: return

        viewModelScope.launch {
            val currentElements = albumRepository.getElementsForPage(pageId)
            val currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0

            val newElement =
                Page_element(
                    id = "elem_" + generateUuidString(),
                    page_id = pageId,
                    sequence = currentSeq + 1,
                    element_type = "item",
                    inventory_item_id = inventoryItemId,
                    reference_item_id = referenceItemId,
                    width = 0.0,
                    text_content = null,
                    text_alignment = null,
                    h_position = 0.0,
                    v_position = 0.0,
                )

            albumRepository.insertElement(newElement)

            // If we are adding a physical inventory item directly to an album, unmount it from previous slots and clear standard locations
            if (inventoryItemId != null) {
                albumRepository.unmountAndClearLocations(inventoryItemId, newElement.id)
            }

            settingsRepository.updateLastSelectedAlbumId(albumId)
            settingsRepository.updateLastSelectedPageId(pageId)

            onSuccess()
        }
    }
}
