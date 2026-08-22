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
import org.edranor.omnix.feature.catalog.data.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.Page_element
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumAutoLayoutEngine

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
    private val externalToolsLauncher = org.edranor.omnix.core.utils.ExternalToolsLauncher()
    private val _elements = MutableStateFlow<List<Page_element>>(emptyList())
    val elements: StateFlow<List<Page_element>> = _elements.asStateFlow()

    private val _itemDetails = MutableStateFlow<Map<String, ReferenceItemModel>>(emptyMap())
    val itemDetails: StateFlow<Map<String, ReferenceItemModel>> = _itemDetails.asStateFlow()

    private val _availableInventoryItemCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val availableInventoryItemCounts: StateFlow<Map<String, Int>> = _availableInventoryItemCounts.asStateFlow()

    private var currentPageId: String? = null

    private val _album = MutableStateFlow<org.edranor.omnix.database.Printable_album?>(null)
    val album: StateFlow<org.edranor.omnix.database.Printable_album?> = _album.asStateFlow()

    private val _pages = MutableStateFlow<List<org.edranor.omnix.database.Printable_page>>(emptyList())
    val pages: StateFlow<List<org.edranor.omnix.database.Printable_page>> = _pages.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val savedDatasets: StateFlow<List<SavedDatasetModel>> =
        categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.flatMapLatest { categoryId ->
            if (categoryId != null) {
                referenceItemsRepository.getSavedDatasets(categoryId, listOf("CATALOG"))
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pickerSearchQuery = MutableStateFlow("")
    val pickerSearchQuery: StateFlow<String> = _pickerSearchQuery.asStateFlow()

    private val _pickerItems = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val pickerItems: StateFlow<List<ReferenceItemModel>> = _pickerItems.asStateFlow()

    private val _pickerDataset = MutableStateFlow<SavedDatasetModel?>(null)
    val pickerDataset: StateFlow<SavedDatasetModel?> = _pickerDataset.asStateFlow()

    fun setPickerDataset(dataset: SavedDatasetModel?) {
        _pickerDataset.value = dataset
        searchPickerItems(dataset?.queryString ?: "")
    }

    fun searchPickerItems(query: String = _pickerSearchQuery.value) {
        _pickerSearchQuery.value = query
        viewModelScope.launch {
            val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
            if (catId != null) {
                val sortQuery = _pickerDataset.value?.sortQuery ?: ""
                val sortAst = org.edranor.omnix.domain.query.SortParser(sortQuery).parse()

                val newItems =
                    if (query.isBlank()) {
                        referenceItemsRepository.searchByAstPaged(null, 100, 0, catId, sortAst)
                    } else {
                        try {
                            val ast = QueryParser(query).parse() ?: throw IllegalArgumentException("Empty parse result")
                            referenceItemsRepository.searchByAstPaged(ast, 100, 0, catId, sortAst)
                        } catch (e: Exception) {
                            println("Search parse error: ${e.message}, falling back to legacy search.")
                            referenceItemsRepository.searchReferenceItemsPaged(query, 100, 0, catId).firstOrNull() ?: emptyList()
                        }
                    }
                _pickerItems.value = newItems
            } else {
                _pickerItems.value = emptyList()
            }
        }
    }

    fun addItems(referenceItemIds: List<String>) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val currentList = albumRepository.getElementsForPage(pageId)
            val maxSeq = currentList.maxOfOrNull { it.sequence } ?: 0L
            var nextSeq = maxSeq + 1

            for (refId in referenceItemIds) {
                val newElem =
                    Page_element(
                        id = "el_" + generateUuidString(),
                        page_id = pageId,
                        sequence = nextSeq++,
                        element_type = "ITEM",
                        inventory_item_id = null,
                        reference_item_id = refId,
                        width = null,
                        text_content = null,
                        text_alignment = null,
                        h_position = null,
                        v_position = null,
                    )
                albumRepository.insertElement(newElem)
            }
            loadPageElements(pageId, _album.value?.id ?: "")
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository.getImageBlob(id)
    }

    fun clearMessage() {
        _message.value = null
    }

    fun generatePagePdf() {
        val albumData = _album.value ?: return
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val albumPath = settingsRepository.albumEasyPath.first()
            var templatesLoc = settingsRepository.templatesLocation.first()
            if (templatesLoc.isBlank()) {
                templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
            }
            val editorLoc = settingsRepository.editorDocumentsLocation.first()

            if (albumPath.isBlank()) {
                _message.value = "Error: AlbumEasy Executable Path is not configured in Settings."
                return@launch
            }

            val templateFile = albumData.template_filename
            val templateContent =
                if (templateFile != null && templateFile.isNotBlank()) {
                    val content = externalToolsLauncher.readTextFile(templatesLoc, templateFile)
                    if (content == null) {
                        _message.value = "Warning: Could not read template file '$templateFile'."
                        ""
                    } else {
                        content
                    }
                } else {
                    ""
                }

            val page = albumRepository.getPagesForAlbum(albumData.id).find { it.id == pageId }
            if (page == null) {
                _message.value = "Error: Could not load page."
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
                _message.value = "Page PDF generated successfully."
                val pdfPath = fullFilePath.replace(".txt", ".pdf")
                externalToolsLauncher.launchTextEditor("", pdfPath)
            } else {
                _message.value = "Error generating PDF: ${result.message}"
            }
        }
    }

    fun loadPageElements(
        pageId: String,
        albumId: String,
    ) {
        currentPageId = pageId
        viewModelScope.launch {
            val a = albumRepository.getAlbumById(albumId)
            _album.value = a
            _pages.value = albumRepository.getPagesForAlbum(albumId)
            val elems = albumRepository.getElementsForPage(pageId)
            _elements.value = elems
            fetchItemDetails(elems)

            // Set default dataset for Add Item dialog
            val pages = albumRepository.getPagesForAlbum(albumId)
            val p = pages.find { it.id == pageId }
            val datasetId = p?.dataset_id ?: a?.dataset_id
            if (datasetId != null) {
                val allDatasets = albumRepository.getAllSavedDatasets().first()
                val ds = allDatasets.find { it.id == datasetId }
                if (ds != null) {
                    val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id ?: return@launch
                    val dsModel = referenceItemsRepository.getSavedDatasets(catId, listOf("CATALOG")).first().find { it.id == datasetId }
                    if (dsModel != null) {
                        setPickerDataset(dsModel)
                    }
                }
            }
        }
    }

    private fun fetchItemDetails(elementsList: List<Page_element>) {
        viewModelScope.launch {
            val ids = elementsList.mapNotNull { it.reference_item_id }.distinct()
            ids.forEach { id ->
                if (!_itemDetails.value.containsKey(id)) {
                    launch {
                        val model = referenceItemsRepository.getReferenceItemById(id).firstOrNull()
                        if (model != null) {
                            _itemDetails.value = _itemDetails.value + (id to model)
                        }
                    }
                }
                launch {
                    val availableItems =
                        inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(id).firstOrNull() ?: emptyList()
                    _availableInventoryItemCounts.value = _availableInventoryItemCounts.value + (id to availableItems.size)
                }
            }
        }
    }

    fun addElement(
        type: String,
        referenceItemId: String? = null,
        width: Double? = null,
        textContent: String? = null,
        textAlignment: String? = null,
    ) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val currentSeq = _elements.value.maxOfOrNull { it.sequence } ?: 0
            val newElement =
                Page_element(
                    id = "elem_" + generateUuidString(),
                    page_id = pageId,
                    sequence = currentSeq + 1,
                    element_type = type,
                    inventory_item_id = null,
                    reference_item_id = referenceItemId,
                    width = width,
                    text_content = textContent,
                    text_alignment = textAlignment,
                    h_position = null,
                    v_position = null,
                )
            albumRepository.insertElement(newElement)
            val elems = albumRepository.getElementsForPage(pageId)
            _elements.value = elems
            fetchItemDetails(elems)
        }
    }

    fun deleteElement(id: String) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            albumRepository.deleteElement(id)
            val elems = albumRepository.getElementsForPage(pageId)
            _elements.value = elems
            fetchItemDetails(elems)
        }
    }

    fun updateElement(element: Page_element) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val list = _elements.value.toMutableList()
            val index = list.indexOfFirst { it.id == element.id }
            if (index != -1) {
                list[index] = element
                albumRepository.savePageElements(pageId, list)
                _elements.value = list
                fetchItemDetails(list)
            }
        }
    }

    fun reorderElements(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val pageId = currentPageId ?: return
        if (fromIndex !in _elements.value.indices || toIndex !in _elements.value.indices) return
        val list = _elements.value.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)

        viewModelScope.launch {
            val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
            albumRepository.savePageElements(pageId, updated)
            _elements.value = updated
        }
    }

    fun applyAutoLayout(albumId: String) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val album = albumRepository.getAlbumById(albumId) ?: return@launch
            val currentElements = albumRepository.getElementsForPage(pageId)
            val newElements = autoLayoutEngine.applyAutoLayout(album, currentElements)
            albumRepository.savePageElements(pageId, newElements)
            val elems = albumRepository.getElementsForPage(pageId)
            _elements.value = elems
            fetchItemDetails(elems)
        }
    }

    fun autoMountAllSlots() {
        viewModelScope.launch {
            val elems = _elements.value
            for (element in elems) {
                if (element.element_type == "ITEM" && element.inventory_item_id == null && element.reference_item_id != null) {
                    val availableItems =
                        inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(
                            element.reference_item_id,
                        ).firstOrNull()
                    val firstAvailable = availableItems?.firstOrNull()
                    if (firstAvailable != null) {
                        mountItem(element.id, firstAvailable.id)
                    }
                }
            }
        }
    }

    fun getAvailableItemsForMounting(
        referenceItemId: String,
    ): kotlinx.coroutines.flow.Flow<List<org.edranor.omnix.feature.inventory.domain.InventoryItemModel>> {
        return inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId)
    }

    fun autoMountSlot(elementId: String) {
        viewModelScope.launch {
            val element = _elements.value.find { it.id == elementId } ?: return@launch
            if (element.element_type == "ITEM" && element.reference_item_id != null) {
                val availableItems =
                    inventoryRepository.getUnmountedOwnedInventoryItemsForReferenceItem(
                        element.reference_item_id,
                    ).firstOrNull()
                val firstAvailable = availableItems?.firstOrNull()
                if (firstAvailable != null) {
                    mountItem(element.id, firstAvailable.id)
                }
            }
        }
    }

    fun mountItem(
        elementId: String,
        inventoryItemId: String,
    ) {
        viewModelScope.launch {
            val pageId = currentPageId ?: return@launch
            val albumId = _album.value?.id ?: return@launch
            val element = _elements.value.find { it.id == elementId } ?: return@launch

            // Interceptor: unmount from all other pages and delete location mappings
            albumRepository.unmountAndClearLocations(inventoryItemId, elementId)

            val updatedElement = element.copy(inventory_item_id = inventoryItemId)
            albumRepository.updateElement(updatedElement)
            loadPageElements(pageId, albumId)
        }
    }

    fun unmountItem(elementId: String) {
        viewModelScope.launch {
            val pageId = currentPageId ?: return@launch
            val albumId = _album.value?.id ?: return@launch
            val element = _elements.value.find { it.id == elementId } ?: return@launch
            val updatedElement = element.copy(inventory_item_id = null)
            albumRepository.updateElement(updatedElement)
            loadPageElements(pageId, albumId)
        }
    }
}
