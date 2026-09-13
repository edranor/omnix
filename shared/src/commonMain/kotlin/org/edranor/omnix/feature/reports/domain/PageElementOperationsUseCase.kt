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

package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * Use case coordinating element addition, updates, deletion, reordering, and auto-layout on album pages.
 *
 * @property albumRepository Repository for album page element records.
 * @property autoLayoutEngine Engine computing automatic positioning coordinates.
 */
class PageElementOperationsUseCase(
    private val albumRepository: AlbumRepository,
    private val autoLayoutEngine: AlbumAutoLayoutEngine,
) {
    /**
     * Appends collectible items as elements to an album page.
     *
     * @param pageId Target album page ID.
     * @param referenceItemIds List of reference item IDs to insert.
     * @return Updated list of [PageElementModel] for the page.
     */
    suspend fun addItems(
        pageId: String,
        referenceItemIds: List<String>,
    ): List<PageElementModel> {
        val currentList = albumRepository.getElementsForPage(pageId)
        val maxSeq = currentList.maxOfOrNull { it.sequence } ?: 0L
        var nextSeq = maxSeq + 1

        for (refId in referenceItemIds) {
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
        return albumRepository.getElementsForPage(pageId)
    }

    /**
     * Adds an arbitrary element (text, header, spacer, item) to an album page.
     *
     * @param pageId Target album page ID.
     * @param currentElements Current element list.
     * @param type Element type identifier ("ITEM", "TEXT", etc.).
     * @param referenceItemId Optional reference item ID.
     * @param width Optional custom width.
     * @param textContent Optional text content for text elements.
     * @param textAlignment Optional alignment string ("LEFT", "CENTER", "RIGHT").
     * @return Updated list of [PageElementModel] for the page.
     */
    suspend fun addElement(
        pageId: String,
        currentElements: List<PageElementModel>,
        type: String,
        referenceItemId: String? = null,
        width: Double? = null,
        textContent: String? = null,
        textAlignment: String? = null,
    ): List<PageElementModel> {
        val currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0L
        val newElement =
            PageElementModel(
                id = "elem_" + generateUuidString(),
                pageId = pageId,
                sequence = currentSeq + 1,
                elementType = type,
                inventoryItemId = null,
                referenceItemId = referenceItemId,
                width = width,
                textContent = textContent,
                textAlignment = textAlignment,
                hPosition = null,
                vPosition = null,
            )
        albumRepository.insertElement(newElement)
        return albumRepository.getElementsForPage(pageId)
    }

    /**
     * Deletes a page element from an album page.
     *
     * @param pageId Parent page ID.
     * @param elementId The element ID to remove.
     * @return Updated list of [PageElementModel].
     */
    suspend fun deleteElement(
        pageId: String,
        elementId: String,
    ): List<PageElementModel> {
        albumRepository.deleteElement(elementId)
        return albumRepository.getElementsForPage(pageId)
    }

    /**
     * Updates an existing element in-place and persists changes.
     *
     * @param pageId Parent page ID.
     * @param currentElements Current element list.
     * @param element The modified element model.
     * @return Updated element list or null if not found.
     */
    suspend fun updateElement(
        pageId: String,
        currentElements: List<PageElementModel>,
        element: PageElementModel,
    ): List<PageElementModel>? {
        val list = currentElements.toMutableList()
        val index = list.indexOfFirst { it.id == element.id }
        if (index != -1) {
            list[index] = element
            albumRepository.savePageElements(pageId, list)
            return list
        }
        return null
    }

    /**
     * Reorders an element from [fromIndex] to [toIndex], updating sequence numbers.
     *
     * @param pageId Parent page ID.
     * @param currentElements Current element list.
     * @param fromIndex Source index.
     * @param toIndex Target index.
     * @return Updated list with new sequences or null if indices are out of bounds.
     */
    suspend fun reorderElements(
        pageId: String,
        currentElements: List<PageElementModel>,
        fromIndex: Int,
        toIndex: Int,
    ): List<PageElementModel>? {
        if (fromIndex !in currentElements.indices || toIndex !in currentElements.indices) return null
        val list = currentElements.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
        albumRepository.savePageElements(pageId, updated)
        return updated
    }

    /**
     * Applies automatic grid/flow layout positioning across all elements on an album page.
     *
     * @param album Parent album containing dimensional parameters.
     * @param pageId Target page ID.
     * @return Updated list of [PageElementModel] with computed layout coordinates.
     */
    suspend fun applyAutoLayout(
        album: AlbumModel,
        pageId: String,
    ): List<PageElementModel> {
        val currentElements = albumRepository.getElementsForPage(pageId)
        val newElements = autoLayoutEngine.applyAutoLayout(album, currentElements)
        albumRepository.savePageElements(pageId, newElements)
        return albumRepository.getElementsForPage(pageId)
    }
}
