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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * UI state for selecting an album and page to mount a reference item or inventory item.
 *
 * @property albums Available albums.
 * @property pages Pages in the selected album.
 * @property selectedAlbum Currently selected album.
 * @property selectedPage Currently selected destination page.
 * @property isConfirmMode Whether user is confirming addition to the last used page.
 */
data class AddToAlbumViewState(
    val albums: List<AlbumModel> = emptyList(),
    val pages: List<PageModel> = emptyList(),
    val selectedAlbum: AlbumModel? = null,
    val selectedPage: PageModel? = null,
    val isConfirmMode: Boolean = false,
)

/**
 * User intents for selecting target album and page and mounting item elements.
 */
sealed interface AddToAlbumIntent {
    object LoadInitialState : AddToAlbumIntent

    data class SelectAlbum(val albumId: String) : AddToAlbumIntent

    data class SelectPage(val pageId: String) : AddToAlbumIntent

    object EnterSelectionMode : AddToAlbumIntent

    data class AddReferenceItemToPage(val referenceItemId: String, val inventoryItemId: String?, val onSuccess: () -> Unit) : AddToAlbumIntent
}

/**
 * Internal state mutation actions for the Add to Album workflow.
 */
sealed interface AddToAlbumAction {
    data class InitialStateLoaded(
        val albums: List<AlbumModel>,
        val pages: List<PageModel>,
        val selectedAlbum: AlbumModel?,
        val selectedPage: PageModel?,
        val isConfirmMode: Boolean,
    ) : AddToAlbumAction

    data class AlbumSelected(
        val selectedAlbum: AlbumModel,
        val pages: List<PageModel>,
        val selectedPage: PageModel?,
    ) : AddToAlbumAction

    data class PageSelected(val selectedPage: PageModel?) : AddToAlbumAction

    object SelectionModeEntered : AddToAlbumAction
}

/**
 * ViewModel managing the workflow of mounting a catalog or inventory item onto an album page.
 *
 * @param albumRepository Repository for accessing and modifying albums and pages.
 * @param settingsRepository Repository for persisting and retrieving last used album and page selections.
 */
class AddToAlbumViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddToAlbumViewState())
    val state: StateFlow<AddToAlbumViewState> = _state.asStateFlow()

    init {
        processIntent(AddToAlbumIntent.LoadInitialState)
    }

    /**
     * Dispatches user intents for album and page selection and mounting.
     *
     * @param intent The [AddToAlbumIntent] to process.
     */
    fun processIntent(intent: AddToAlbumIntent) {
        when (intent) {
            is AddToAlbumIntent.LoadInitialState -> handleLoadInitialState()
            is AddToAlbumIntent.SelectAlbum -> handleSelectAlbum(intent.albumId)
            is AddToAlbumIntent.SelectPage -> handleSelectPage(intent.pageId)
            is AddToAlbumIntent.EnterSelectionMode -> reduce(AddToAlbumAction.SelectionModeEntered)
            is AddToAlbumIntent.AddReferenceItemToPage ->
                handleAddReferenceItemToPage(
                    intent.referenceItemId,
                    intent.inventoryItemId,
                    intent.onSuccess,
                )
        }
    }

    private fun reduce(action: AddToAlbumAction) {
        _state.update { currentState ->
            when (action) {
                is AddToAlbumAction.InitialStateLoaded ->
                    currentState.copy(
                        albums = action.albums,
                        pages = action.pages,
                        selectedAlbum = action.selectedAlbum,
                        selectedPage = action.selectedPage,
                        isConfirmMode = action.isConfirmMode,
                    )
                is AddToAlbumAction.AlbumSelected ->
                    currentState.copy(
                        selectedAlbum = action.selectedAlbum,
                        pages = action.pages,
                        selectedPage = action.selectedPage,
                    )
                is AddToAlbumAction.PageSelected ->
                    currentState.copy(
                        selectedPage = action.selectedPage,
                    )
                is AddToAlbumAction.SelectionModeEntered -> currentState.copy(isConfirmMode = false)
            }
        }
    }

    private fun handleLoadInitialState() {
        viewModelScope.launch {
            val allAlbums = albumRepository.getAllAlbums()

            if (allAlbums.isNotEmpty()) {
                val lastAlbumId = settingsRepository.lastSelectedAlbumId.value
                val lastPageId = settingsRepository.lastSelectedPageId.value

                var initialAlbum = allAlbums.find { it.id == lastAlbumId }
                var initialPage: PageModel? = null
                var pages = emptyList<PageModel>()
                var isConfirmMode = false

                if (initialAlbum != null) {
                    pages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    initialPage = pages.find { it.id == lastPageId }

                    if (initialPage != null) {
                        isConfirmMode = true
                    } else if (pages.isNotEmpty()) {
                        initialPage = pages.first()
                    }
                } else {
                    initialAlbum = allAlbums.first()
                    pages = albumRepository.getPagesForAlbum(initialAlbum.id)
                    initialPage = pages.firstOrNull()
                }

                reduce(AddToAlbumAction.InitialStateLoaded(allAlbums, pages, initialAlbum, initialPage, isConfirmMode))
            } else {
                reduce(AddToAlbumAction.InitialStateLoaded(allAlbums, emptyList(), null, null, false))
            }
        }
    }

    /** Selects the target album by its identifier and loads its pages. */
    fun selectAlbum(albumId: String) {
        processIntent(AddToAlbumIntent.SelectAlbum(albumId))
    }

    private fun handleSelectAlbum(albumId: String) {
        viewModelScope.launch {
            val album = _state.value.albums.find { it.id == albumId } ?: return@launch
            val albumPages = albumRepository.getPagesForAlbum(album.id)
            reduce(AddToAlbumAction.AlbumSelected(album, albumPages, albumPages.firstOrNull()))
        }
    }

    /** Selects the target page within the current album. */
    fun selectPage(pageId: String) {
        processIntent(AddToAlbumIntent.SelectPage(pageId))
    }

    private fun handleSelectPage(pageId: String) {
        val page = _state.value.pages.find { it.id == pageId }
        reduce(AddToAlbumAction.PageSelected(page))
    }

    /** Switches the UI into explicit album and page picker selection mode. */
    fun enterSelectionMode() {
        processIntent(AddToAlbumIntent.EnterSelectionMode)
    }

    /** Mounts the given reference and optional inventory item onto the selected page. */
    fun addReferenceItemToPage(
        referenceItemId: String,
        inventoryItemId: String? = null,
        onSuccess: () -> Unit,
    ) {
        processIntent(AddToAlbumIntent.AddReferenceItemToPage(referenceItemId, inventoryItemId, onSuccess))
    }

    private fun handleAddReferenceItemToPage(
        referenceItemId: String,
        inventoryItemId: String?,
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
