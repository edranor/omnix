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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.reports.domain.AlbumAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.GeneratePagePdfUseCase
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementMountingUseCase
import org.edranor.omnix.feature.reports.domain.PageElementOperationsUseCase
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * ViewModel managing page-level element layout, item mounting/unmounting, auto-layout flow, and PDF generation.
 *
 * @param albumRepository Repository for albums and pages.
 * @param autoLayoutEngine Engine calculating element positions and spacing.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param settingsRepository Repository for application settings.
 * @param albumEasyGenerator Markup generator for AlbumEasy.
 * @param albumEasyRunner Process runner for AlbumEasy.
 * @param categoriesRepository Repository for categories.
 * @param inventoryRepository Repository for inventory items.
 * @param pagePdfGenerationUseCase Use case generating page PDF documents.
 * @param pageElementMountingUseCase Use case handling mounting and unmounting physical inventory items.
 * @param pageElementOperationsUseCase Use case managing element CRUD and layout operations.
 */
@Suppress("TooManyFunctions")
class PageEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val autoLayoutEngine: AlbumAutoLayoutEngine,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
    private val categoriesRepository: CategoriesRepository,
    private val inventoryRepository: InventoryRepository,
    private val pagePdfGenerationUseCase: GeneratePagePdfUseCase =
        GeneratePagePdfUseCase(albumRepository, settingsRepository, albumEasyGenerator, albumEasyRunner),
    private val pageElementMountingUseCase: PageElementMountingUseCase =
        PageElementMountingUseCase(albumRepository, inventoryRepository),
    private val pageElementOperationsUseCase: PageElementOperationsUseCase =
        PageElementOperationsUseCase(albumRepository, autoLayoutEngine),
) : ViewModel() {
    private val _state = MutableStateFlow(PageEditorViewState())

    /**
     * Flow of the page editor view state.
     */
    val state: StateFlow<PageEditorViewState> = _state.asStateFlow()

    private var currentPageId: String? = null

    /**
     * Actions supported by [PageEditorViewModel].
     */
    sealed interface Action {
        /** Updates elements on the page. */
        data class SetElements(val elements: List<PageElementModel>) : Action

        /** Updates the cached map of item details. */
        data class SetItemDetails(val itemDetails: Map<String, ReferenceItemModel>) : Action

        /** Updates counts of available unmounted inventory items. */
        data class SetAvailableInventoryItemCounts(val availableInventoryItemCounts: Map<String, Int>) : Action

        /** Sets the active album model. */
        data class SetAlbum(val album: AlbumModel?) : Action

        /** Sets the list of pages belonging to the album. */
        data class SetPages(val pages: List<PageModel>) : Action

        /** Sets the feedback or error message in state. */
        data class SetMessage(val message: String?) : Action

        /** Sets available saved datasets in state. */
        data class SetSavedDatasets(val savedDatasets: List<SavedDatasetModel>) : Action

        /** Sets search query string for the item picker modal. */
        data class SetPickerSearchQuery(val query: String) : Action

        /** Sets matching items displayed in the item picker modal. */
        data class SetPickerItems(val items: List<ReferenceItemModel>) : Action

        /** Sets the dataset chosen in the picker modal. */
        data class SetPickerDataset(val dataset: SavedDatasetModel?) : Action

        /** Action intent requesting to filter the picker by a dataset. */
        data class SetPickerDatasetIntent(val dataset: SavedDatasetModel?) : Action

        /** Performs search query for catalog items in the picker modal. */
        data class SearchPickerItems(val query: String) : Action

        /** Adds a list of items to the page as new elements. */
        data class AddItems(val referenceItemIds: List<String>) : Action

        /** Clears the feedback message. */
        object ClearMessage : Action

        /** Triggers rendering of the active page to PDF. */
        object GeneratePagePdf : Action

        /** Loads elements for the specified page and album. */
        data class LoadPageElements(val pageId: String, val albumId: String) : Action

        /** Adds a new visual element to the page. */
        data class AddElement(
            val type: String,
            val referenceItemId: String? = null,
            val width: Double? = null,
            val textContent: String? = null,
            val textAlignment: String? = null,
        ) : Action

        /** Deletes an element from the page. */
        data class DeleteElement(val id: String) : Action

        /** Updates the configuration of an element. */
        data class UpdateElement(val element: PageElementModel) : Action

        /** Reorders an element from one index to another. */
        data class ReorderElements(val fromIndex: Int, val toIndex: Int) : Action

        /** Computes and applies automatic layout and row breaks. */
        data class ApplyAutoLayout(val albumId: String) : Action

        /** Automatically mounts available inventory items to all slots. */
        object AutoMountAllSlots : Action

        /** Automatically mounts an available inventory item to a specific slot. */
        data class AutoMountSlot(val elementId: String) : Action

        /** Mounts a specific physical inventory item to an element slot. */
        data class MountItem(val elementId: String, val inventoryItemId: String) : Action

        /** Unmounts the inventory item from an element slot. */
        data class UnmountItem(val elementId: String) : Action
    }

    init {
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.flatMapLatest { categoryId ->
                if (categoryId != null) {
                    referenceItemsRepository.getSavedDatasets(categoryId, listOf("CATALOG"))
                } else {
                    flowOf(emptyList())
                }
            }.collect { datasets ->
                _state.update { reduce(it, Action.SetSavedDatasets(datasets)) }
            }
        }
    }

    /**
     * Processes an [Action] to mutate page editor state or execute layout/mounting routines.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.SetPickerDatasetIntent -> handleSetPickerDataset(action)
            is Action.SearchPickerItems -> handleSearchPickerItems(action)
            is Action.AddItems -> handleAddItems(action)
            is Action.ClearMessage -> handleClearMessage()
            is Action.GeneratePagePdf -> handleGeneratePagePdf()
            is Action.LoadPageElements -> handleLoadPageElements(action)
            is Action.AddElement -> handleAddElement(action)
            is Action.DeleteElement -> handleDeleteElement(action)
            is Action.UpdateElement -> handleUpdateElement(action)
            is Action.ReorderElements -> handleReorderElements(action)
            is Action.ApplyAutoLayout -> handleApplyAutoLayout(action)
            is Action.AutoMountAllSlots -> handleAutoMountAllSlots()
            is Action.AutoMountSlot -> handleAutoMountSlot(action)
            is Action.MountItem -> handleMountItem(action)
            is Action.UnmountItem -> handleUnmountItem(action)
            else -> _state.update { reduce(it, action) }
        }
    }

    private fun handleSetPickerDataset(action: Action.SetPickerDatasetIntent) {
        _state.update { reduce(it, Action.SetPickerDataset(action.dataset)) }
        processIntent(Action.SearchPickerItems(action.dataset?.queryString ?: ""))
    }

    private fun handleSearchPickerItems(action: Action.SearchPickerItems) {
        _state.update { reduce(it, Action.SetPickerSearchQuery(action.query)) }
        viewModelScope.launch {
            val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
            if (catId != null) {
                val newItems = referenceItemsRepository.searchReferenceItemsPaged(action.query, 100, 0, catId).firstOrNull() ?: emptyList()
                _state.update { reduce(it, Action.SetPickerItems(newItems)) }
            } else {
                _state.update { reduce(it, Action.SetPickerItems(emptyList())) }
            }
        }
    }

    private fun handleAddItems(action: Action.AddItems) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.addItems(pageId, action.referenceItemIds)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
        }
    }

    private fun handleClearMessage() {
        _state.update { reduce(it, Action.SetMessage(null)) }
    }

    private fun handleGeneratePagePdf() {
        val albumData = _state.value.album ?: return
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val result = pagePdfGenerationUseCase.generatePagePdf(albumData, pageId)
            _state.update { reduce(it, Action.SetMessage(result.message)) }
        }
    }

    private fun handleLoadPageElements(action: Action.LoadPageElements) {
        currentPageId = action.pageId
        viewModelScope.launch {
            val a = albumRepository.getAlbumById(action.albumId)
            _state.update { reduce(it, Action.SetAlbum(a)) }
            _state.update { reduce(it, Action.SetPages(albumRepository.getPagesForAlbum(action.albumId))) }
            val elems = albumRepository.getElementsForPage(action.pageId)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)

            // Set default dataset for Add Item dialog
            val pages = albumRepository.getPagesForAlbum(action.albumId)
            val p = pages.find { it.id == action.pageId }
            val datasetId = p?.datasetId ?: a?.datasetId
            if (datasetId != null) {
                val allDatasets = albumRepository.getAllSavedDatasets().first()
                val ds = allDatasets.find { it.id == datasetId }
                if (ds != null) {
                    val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id ?: return@launch
                    val dsModel =
                        referenceItemsRepository.getSavedDatasets(
                            catId,
                            listOf("CATALOG"),
                        ).first().find { it.id == datasetId }
                    if (dsModel != null) {
                        processIntent(Action.SetPickerDatasetIntent(dsModel))
                    }
                }
            }
        }
    }

    private fun handleAddElement(action: Action.AddElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems =
                pageElementOperationsUseCase.addElement(
                    pageId = pageId,
                    currentElements = _state.value.elements,
                    type = action.type,
                    referenceItemId = action.referenceItemId,
                    width = action.width,
                    textContent = action.textContent,
                    textAlignment = action.textAlignment,
                )
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
        }
    }

    private fun handleDeleteElement(action: Action.DeleteElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.deleteElement(pageId, action.id)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
        }
    }

    private fun handleUpdateElement(action: Action.UpdateElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val updated = pageElementOperationsUseCase.updateElement(pageId, _state.value.elements, action.element)
            if (updated != null) {
                _state.update { reduce(it, Action.SetElements(updated)) }
                fetchItemDetails(updated)
            }
        }
    }

    private fun handleReorderElements(action: Action.ReorderElements) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val updated = pageElementOperationsUseCase.reorderElements(pageId, _state.value.elements, action.fromIndex, action.toIndex)
            if (updated != null) {
                _state.update { reduce(it, Action.SetElements(updated)) }
            }
        }
    }

    private fun handleApplyAutoLayout(action: Action.ApplyAutoLayout) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val album = albumRepository.getAlbumById(action.albumId) ?: return@launch
            val elems = pageElementOperationsUseCase.applyAutoLayout(album, pageId)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
        }
    }

    private fun handleAutoMountAllSlots() {
        viewModelScope.launch {
            val elems = _state.value.elements
            for (element in elems) {
                if (element.elementType == "ITEM" && element.inventoryItemId == null && element.referenceItemId != null) {
                    val availableId = pageElementMountingUseCase.findAvailableItemForElement(element)
                    if (availableId != null) {
                        processIntent(Action.MountItem(element.id, availableId))
                    }
                }
            }
        }
    }

    private fun handleAutoMountSlot(action: Action.AutoMountSlot) {
        viewModelScope.launch {
            val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch
            val availableId = pageElementMountingUseCase.findAvailableItemForElement(element)
            if (availableId != null) {
                processIntent(Action.MountItem(element.id, availableId))
            }
        }
    }

    private fun handleMountItem(action: Action.MountItem) {
        viewModelScope.launch {
            val pageId = currentPageId ?: return@launch
            val albumId = _state.value.album?.id ?: return@launch
            val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch

            pageElementMountingUseCase.mountItem(element, action.inventoryItemId)
            processIntent(Action.LoadPageElements(pageId, albumId))
        }
    }

    private fun handleUnmountItem(action: Action.UnmountItem) {
        viewModelScope.launch {
            val pageId = currentPageId ?: return@launch
            val albumId = _state.value.album?.id ?: return@launch
            val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch

            pageElementMountingUseCase.unmountItem(element)
            processIntent(Action.LoadPageElements(pageId, albumId))
        }
    }

    private fun fetchItemDetails(elementsList: List<PageElementModel>) {
        viewModelScope.launch {
            val ids = elementsList.mapNotNull { it.referenceItemId }.distinct()
            ids.forEach { id ->
                if (!_state.value.itemDetails.containsKey(id)) {
                    launch {
                        val model = referenceItemsRepository.getReferenceItemById(id).firstOrNull()
                        if (model != null) {
                            val currentMap = _state.value.itemDetails
                            _state.update { reduce(it, Action.SetItemDetails(currentMap + (id to model))) }
                        }
                    }
                }
                launch {
                    val availableItems =
                        inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(id).firstOrNull() ?: emptyList()
                    val currentMap = _state.value.availableInventoryItemCounts
                    _state.update { reduce(it, Action.SetAvailableInventoryItemCounts(currentMap + (id to availableItems.size))) }
                }
            }
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository.getImageBlob(id)
    }

    fun getAvailableItemsForMounting(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId)
    }

    private fun reduce(
        state: PageEditorViewState,
        action: Action,
    ): PageEditorViewState {
        return when (action) {
            is Action.SetElements -> state.copy(elements = action.elements)
            is Action.SetItemDetails -> state.copy(itemDetails = action.itemDetails)
            is Action.SetAvailableInventoryItemCounts -> state.copy(availableInventoryItemCounts = action.availableInventoryItemCounts)
            is Action.SetAlbum -> state.copy(album = action.album)
            is Action.SetPages -> state.copy(pages = action.pages)
            is Action.SetMessage -> state.copy(message = action.message)
            is Action.SetSavedDatasets -> state.copy(savedDatasets = action.savedDatasets)
            is Action.SetPickerSearchQuery -> state.copy(pickerSearchQuery = action.query)
            is Action.SetPickerItems -> state.copy(pickerItems = action.items)
            is Action.SetPickerDataset -> state.copy(pickerDataset = action.dataset)
            else -> state
        }
    }
}
