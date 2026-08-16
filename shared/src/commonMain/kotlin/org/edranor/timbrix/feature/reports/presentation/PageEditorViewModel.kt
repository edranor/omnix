package org.edranor.timbrix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.generateUuidString
import org.edranor.timbrix.database.Page_element
import org.edranor.timbrix.feature.reports.data.AlbumRepository
import org.edranor.timbrix.feature.reports.domain.AlbumAutoLayoutEngine

class PageEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val autoLayoutEngine: AlbumAutoLayoutEngine,
) : ViewModel() {
    private val _elements = MutableStateFlow<List<Page_element>>(emptyList())
    val elements: StateFlow<List<Page_element>> = _elements.asStateFlow()

    private var currentPageId: String? = null

    fun loadPageElements(pageId: String) {
        currentPageId = pageId
        viewModelScope.launch {
            _elements.value = albumRepository.getElementsForPage(pageId)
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
            _elements.value = albumRepository.getElementsForPage(pageId)
        }
    }

    fun deleteElement(id: String) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            albumRepository.deleteElement(id)
            _elements.value = albumRepository.getElementsForPage(pageId)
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
            }
        }
    }

    fun moveElementUp(index: Int) {
        val pageId = currentPageId ?: return
        if (index <= 0) return
        val list = _elements.value.toMutableList()
        val temp = list[index]
        list[index] = list[index - 1]
        list[index - 1] = temp

        viewModelScope.launch {
            val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
            albumRepository.savePageElements(pageId, updated)
            _elements.value = updated
        }
    }

    fun moveElementDown(index: Int) {
        val pageId = currentPageId ?: return
        if (index >= _elements.value.size - 1) return
        val list = _elements.value.toMutableList()
        val temp = list[index]
        list[index] = list[index + 1]
        list[index + 1] = temp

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
            val currentElements = _elements.value
            val newElements = autoLayoutEngine.applyAutoLayout(album, currentElements)
            albumRepository.savePageElements(pageId, newElements)
            _elements.value = albumRepository.getElementsForPage(pageId)
        }
    }
}
