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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel

data class PageEditorViewState(
    val elements: List<PageElementModel> = emptyList(),
    val itemDetails: Map<String, ReferenceItemModel> = emptyMap(),
    val availableInventoryItemCounts: Map<String, Int> = emptyMap(),
    val album: AlbumModel? = null,
    val pages: List<PageModel> = emptyList(),
    val message: String? = null,
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val pickerSearchQuery: String = "",
    val pickerItems: List<ReferenceItemModel> = emptyList(),
    val pickerDataset: SavedDatasetModel? = null,
)

class PageEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val autoLayoutEngine: AlbumAutoLayoutEngine,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: org.edranor.omnix.data.repository.SettingsRepository,
    private val albumEasyGenerator: org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator,
    private val albumEasyRunner: org.edranor.omnix.feature.reports.domain.AlbumEasyRunner,
    private val categoriesRepository: org.edranor.omnix.feature.referencedata.data.CategoriesRepository,
    private val inventoryRepository: org.edranor.omnix.feature.inventory.data.InventoryRepository,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(PageEditorViewState())
    val state: StateFlow<PageEditorViewState> = _state.asStateFlow()

    private var currentPageId: String? = null

    sealed interface Action {
        data class SetElements(val elements: List<PageElementModel>) : Action

        data class SetItemDetails(val itemDetails: Map<String, ReferenceItemModel>) : Action

        data class SetAvailableInventoryItemCounts(val availableInventoryItemCounts: Map<String, Int>) : Action

        data class SetAlbum(val album: AlbumModel?) : Action

        data class SetPages(val pages: List<PageModel>) : Action

        data class SetMessage(val message: String?) : Action

        data class SetSavedDatasets(val savedDatasets: List<SavedDatasetModel>) : Action

        data class SetPickerSearchQuery(val query: String) : Action

        data class SetPickerItems(val items: List<ReferenceItemModel>) : Action

        data class SetPickerDataset(val dataset: SavedDatasetModel?) : Action

        data class SetPickerDatasetIntent(val dataset: SavedDatasetModel?) : Action

        data class SearchPickerItems(val query: String) : Action

        data class AddItems(val referenceItemIds: List<String>) : Action

        object ClearMessage : Action

        object GeneratePagePdf : Action

        data class LoadPageElements(val pageId: String, val albumId: String) : Action

        data class AddElement(val type: String, val referenceItemId: String? = null, val width: Double? = null, val textContent: String? = null, val textAlignment: String? = null) : Action

        data class DeleteElement(val id: String) : Action

        data class UpdateElement(val element: PageElementModel) : Action

        data class ReorderElements(val fromIndex: Int, val toIndex: Int) : Action

        data class ApplyAutoLayout(val albumId: String) : Action

        object AutoMountAllSlots : Action

        data class AutoMountSlot(val elementId: String) : Action

        data class MountItem(val elementId: String, val inventoryItemId: String) : Action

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

    fun processIntent(action: Action) {
        when (action) {
            is Action.SetPickerDatasetIntent -> {
                _state.update { reduce(it, Action.SetPickerDataset(action.dataset)) }
                processIntent(Action.SearchPickerItems(action.dataset?.queryString ?: ""))
            }
            is Action.SearchPickerItems -> {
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
            is Action.AddItems -> {
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    val currentList = albumRepository.getElementsForPage(pageId)
                    val maxSeq = currentList.maxOfOrNull { it.sequence } ?: 0L
                    var nextSeq = maxSeq + 1

                    for (refId in action.referenceItemIds) {
                        val newElem =
                            PageElementModel(
                                id = "el_" + generateUuidString(),
                                pageId = pageId,
                                sequence = nextSeq++,
                                elementType = "ITEM",
                                inventoryItemId = null,
                                referenceItemId = refId,
                                width = null,
                                textContent = null,
                                textAlignment = null,
                                hPosition = null,
                                vPosition = null,
                            )
                        albumRepository.insertElement(newElem)
                    }
                    processIntent(Action.LoadPageElements(pageId, _state.value.album?.id ?: ""))
                }
            }
            is Action.ClearMessage -> {
                _state.update { reduce(it, Action.SetMessage(null)) }
            }
            is Action.GeneratePagePdf -> {
                val albumData = _state.value.album ?: return
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    val albumPath = settingsRepository.albumEasyPath.first()
                    var templatesLoc = settingsRepository.templatesLocation.first()
                    if (templatesLoc.isBlank()) {
                        templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
                    }
                    val editorLoc = settingsRepository.editorDocumentsLocation.first()

                    if (albumPath.isBlank()) {
                        _state.update { reduce(it, Action.SetMessage("Error: AlbumEasy Executable Path is not configured in Settings.")) }
                        return@launch
                    }

                    val templateFile = albumData.templateFilename
                    val templateContent =
                        if (templateFile != null && templateFile.isNotBlank()) {
                            val content = externalToolsLauncher.readTextFile(templatesLoc, templateFile)
                            if (content == null) {
                                _state.update { reduce(it, Action.SetMessage("Warning: Could not read template file '$templateFile'.")) }
                                ""
                            } else {
                                content
                            }
                        } else {
                            ""
                        }

                    val page = albumRepository.getPagesForAlbum(albumData.id).find { it.id == pageId }
                    if (page == null) {
                        _state.update { reduce(it, Action.SetMessage("Error: Could not load page.")) }
                        return@launch
                    }
                    val elems = albumRepository.getElementsForPage(pageId)

                    val txtContent =
                        albumEasyGenerator.generateContent(
                            albumData,
                            listOf(Pair(page, elems)),
                            templateContent,
                        )

                    val albumEasyOutLoc = settingsRepository.albumEasyOutputLocation.first()
                    val tempDir = albumEasyOutLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() } }
                    val tempFile = "${albumData.name.replace(" ", "_")}_Page_${page.sequence}.txt"

                    externalToolsLauncher.writeTextFile(tempDir, tempFile, txtContent)

                    val fullFilePath =
                        if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                            "$tempDir$tempFile"
                        } else {
                            "$tempDir/$tempFile"
                        }

                    val result = albumEasyRunner.generatePdf(albumPath, fullFilePath)
                    if (result.success) {
                        _state.update { reduce(it, Action.SetMessage("Page PDF generated successfully.")) }
                        val pdfPath = fullFilePath.replace(".txt", ".pdf")
                        externalToolsLauncher.launchTextEditor("", pdfPath)
                    } else {
                        _state.update { reduce(it, Action.SetMessage("Error generating PDF: ${result.message}")) }
                    }
                }
            }
            is Action.LoadPageElements -> {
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
            is Action.AddElement -> {
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    val currentSeq = _state.value.elements.maxOfOrNull { it.sequence } ?: 0
                    val newElement =
                        PageElementModel(
                            id = "elem_" + generateUuidString(),
                            pageId = pageId,
                            sequence = currentSeq + 1,
                            elementType = action.type,
                            inventoryItemId = null,
                            referenceItemId = action.referenceItemId,
                            width = action.width,
                            textContent = action.textContent,
                            textAlignment = action.textAlignment,
                            hPosition = null,
                            vPosition = null,
                        )
                    albumRepository.insertElement(newElement)
                    val elems = albumRepository.getElementsForPage(pageId)
                    _state.update { reduce(it, Action.SetElements(elems)) }
                    fetchItemDetails(elems)
                }
            }
            is Action.DeleteElement -> {
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    albumRepository.deleteElement(action.id)
                    val elems = albumRepository.getElementsForPage(pageId)
                    _state.update { reduce(it, Action.SetElements(elems)) }
                    fetchItemDetails(elems)
                }
            }
            is Action.UpdateElement -> {
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    val list = _state.value.elements.toMutableList()
                    val index = list.indexOfFirst { it.id == action.element.id }
                    if (index != -1) {
                        list[index] = action.element
                        albumRepository.savePageElements(pageId, list)
                        _state.update { reduce(it, Action.SetElements(list)) }
                        fetchItemDetails(list)
                    }
                }
            }
            is Action.ReorderElements -> {
                val pageId = currentPageId ?: return
                if (action.fromIndex !in _state.value.elements.indices || action.toIndex !in _state.value.elements.indices) return
                val list = _state.value.elements.toMutableList()
                val item = list.removeAt(action.fromIndex)
                list.add(action.toIndex, item)

                viewModelScope.launch {
                    val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
                    albumRepository.savePageElements(pageId, updated)
                    _state.update { reduce(it, Action.SetElements(updated)) }
                }
            }
            is Action.ApplyAutoLayout -> {
                val pageId = currentPageId ?: return
                viewModelScope.launch {
                    val album = albumRepository.getAlbumById(action.albumId) ?: return@launch
                    val currentElements = albumRepository.getElementsForPage(pageId)
                    val newElements = autoLayoutEngine.applyAutoLayout(album, currentElements)
                    albumRepository.savePageElements(pageId, newElements)
                    val elems = albumRepository.getElementsForPage(pageId)
                    _state.update { reduce(it, Action.SetElements(elems)) }
                    fetchItemDetails(elems)
                }
            }
            is Action.AutoMountAllSlots -> {
                viewModelScope.launch {
                    val elems = _state.value.elements
                    for (element in elems) {
                        if (element.elementType == "ITEM" && element.inventoryItemId == null && element.referenceItemId != null) {
                            val availableItems =
                                inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(
                                    element.referenceItemId,
                                ).firstOrNull()
                            val firstAvailable = availableItems?.firstOrNull()
                            if (firstAvailable != null) {
                                processIntent(Action.MountItem(element.id, firstAvailable.id))
                            }
                        }
                    }
                }
            }
            is Action.AutoMountSlot -> {
                viewModelScope.launch {
                    val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch
                    if (element.elementType == "ITEM" && element.referenceItemId != null) {
                        val availableItems =
                            inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(
                                element.referenceItemId,
                            ).firstOrNull()
                        val firstAvailable = availableItems?.firstOrNull()
                        if (firstAvailable != null) {
                            processIntent(Action.MountItem(element.id, firstAvailable.id))
                        }
                    }
                }
            }
            is Action.MountItem -> {
                viewModelScope.launch {
                    val pageId = currentPageId ?: return@launch
                    val albumId = _state.value.album?.id ?: return@launch
                    val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch

                    // Interceptor: unmount from all other pages and delete location mappings
                    albumRepository.unmountAndClearLocations(action.inventoryItemId, action.elementId)

                    val updatedElement = element.copy(inventoryItemId = action.inventoryItemId)
                    albumRepository.updateElement(updatedElement)
                    processIntent(Action.LoadPageElements(pageId, albumId))
                }
            }
            is Action.UnmountItem -> {
                viewModelScope.launch {
                    val pageId = currentPageId ?: return@launch
                    val albumId = _state.value.album?.id ?: return@launch
                    val element = _state.value.elements.find { it.id == action.elementId } ?: return@launch
                    val updatedElement = element.copy(inventoryItemId = null)
                    albumRepository.updateElement(updatedElement)
                    processIntent(Action.LoadPageElements(pageId, albumId))
                }
            }
            else -> {
                _state.update { reduce(it, action) }
            }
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

    fun getAvailableItemsForMounting(
        referenceItemId: String,
    ): kotlinx.coroutines.flow.Flow<List<org.edranor.omnix.feature.inventory.domain.InventoryItemModel>> {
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
