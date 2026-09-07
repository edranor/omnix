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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel

data class AddToAlbumViewState(
    val albums: List<AlbumModel> = emptyList(),
    val pages: List<PageModel> = emptyList(),
    val selectedAlbum: AlbumModel? = null,
    val selectedPage: PageModel? = null,
    val isConfirmMode: Boolean = false,
)

class AddToAlbumViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddToAlbumViewState())
    val state: StateFlow<AddToAlbumViewState> = _state.asStateFlow()

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val allAlbums = albumRepository.getAllAlbums()
            _state.value = _state.value.copy(albums = allAlbums)

            if (allAlbums.isNotEmpty()) {
                val lastAlbumId = settingsRepository.lastSelectedAlbumId.value
                val lastPageId = settingsRepository.lastSelectedPageId.value

                var initialAlbum = allAlbums.find { it.id == lastAlbumId }
                var initialPage: PageModel? = null

                if (initialAlbum != null) {
                    val albumPages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    _state.value = _state.value.copy(pages = albumPages)
                    initialPage = albumPages.find { it.id == lastPageId }

                    if (initialPage != null) {
                        // Both album and page exist from previous selection, show confirm mode
                        _state.value = _state.value.copy(isConfirmMode = true)
                    } else if (albumPages.isNotEmpty()) {
                        initialPage = albumPages.first()
                    }
                } else {
                    initialAlbum = allAlbums.first()
                    val albumPages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    _state.value = _state.value.copy(pages = albumPages)
                    initialPage = albumPages.firstOrNull()
                }

                _state.value = _state.value.copy(selectedAlbum = initialAlbum, selectedPage = initialPage)
            }
        }
    }

    fun selectAlbum(albumId: String) {
        viewModelScope.launch {
            val album = _state.value.albums.find { it.id == albumId } ?: return@launch
            val albumPages = albumRepository.getPagesForAlbum(album.id)
            _state.value =
                _state.value.copy(
                    selectedAlbum = album,
                    pages = albumPages,
                    selectedPage = albumPages.firstOrNull(),
                )
        }
    }

    fun selectPage(pageId: String) {
        _state.value =
            _state.value.copy(
                selectedPage = _state.value.pages.find { it.id == pageId },
            )
    }

    fun enterSelectionMode() {
        _state.value = _state.value.copy(isConfirmMode = false)
    }

    fun addReferenceItemToPage(
        referenceItemId: String,
        inventoryItemId: String? = null,
        onSuccess: () -> Unit,
    ) {
        val pageId = _state.value.selectedPage?.id ?: return
        val albumId = _state.value.selectedAlbum?.id ?: return

        viewModelScope.launch {
            val currentElements = albumRepository.getElementsForPage(pageId)
            val currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0

            val newElement =
                PageElementModel(
                    id = "elem_" + generateUuidString(),
                    pageId = pageId,
                    sequence = currentSeq + 1,
                    elementType = "item",
                    inventoryItemId = inventoryItemId,
                    referenceItemId = referenceItemId,
                    width = 0.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 0.0,
                    vPosition = 0.0,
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
