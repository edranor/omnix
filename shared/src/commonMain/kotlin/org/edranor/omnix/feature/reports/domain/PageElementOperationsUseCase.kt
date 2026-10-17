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
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * Use case coordinating element addition, updates, deletion, reordering, and auto-layout on page set pages.
 *
 * @property pageSetRepository Repository for page element records.
 * @property autoLayoutEngine Engine computing automatic positioning coordinates.
 */
class PageElementOperationsUseCase(
    private val pageSetRepository: PageSetRepository,
    private val autoLayoutEngine: PageSetAutoLayoutEngine,
) {
    /**
     * Appends collectible items as elements to a page set page, optionally after a specific element.
     *
     * @param pageId Target page ID.
     * @param referenceItemIds List of reference item IDs to insert.
     * @param insertAfterElementId Optional element ID after which new items will be inserted.
     * @return Updated list of [PageElementModel] for the page.
     */
    suspend fun addItems(
        pageId: String,
        referenceItemIds: List<String>,
        insertAfterElementId: String? = null,
    ): List<PageElementModel> {
        val currentList = pageSetRepository.getElementsForPage(pageId)
        val insertIndex =
            if (insertAfterElementId != null) {
                currentList.indexOfFirst { it.id == insertAfterElementId }
            } else {
                -1
            }

        val newElements =
            referenceItemIds.map { refId ->
                PageElementModel(
                    id = "el_" + generateUuidString(),
                    pageId = pageId,
                    sequence = 0L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = refId,
                    width = null,
                    textContent = null,
                    textAlignment = null,
                    hPosition = null,
                    vPosition = null,
                )
            }

        if (insertIndex != -1) {
            val list = currentList.toMutableList()
            list.addAll(insertIndex + 1, newElements)
            val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
            pageSetRepository.savePageElements(pageId, updated)
            return updated
        } else {
            val maxSeq = currentList.maxOfOrNull { it.sequence } ?: 0L
            var nextSeq = maxSeq + 1
            for (elem in newElements) {
                pageSetRepository.insertElement(elem.copy(sequence = nextSeq++))
            }
            return pageSetRepository.getElementsForPage(pageId)
        }
    }

    /**
     * Adds an arbitrary element (text, header, spacer, item) to a page, optionally after a specific element.
     *
     * @param pageId Target page ID.
     * @param currentElements Current element list.
     * @param type Element type identifier ([PageElementType]).
     * @param referenceItemId Optional reference item ID.
     * @param width Optional custom width.
     * @param height Optional custom height or vertical spacing.
     * @param textContent Optional text content for text elements.
     * @param textAlignment Optional alignment ([PageElementAlignment]).
     * @param fontFamily Optional font family for text elements.
     * @param fontSize Optional font size for text elements.
     * @param hPosition Optional custom horizontal coordinate offset.
     * @param padding Optional left or block padding in millimeters.
     * @param vspace Optional vertical space below the element in millimeters.
     * @param rightPadding Optional right padding in millimeters.
     * @param imagePath Optional image URI or local file path for image elements.
     * @param imageCaption Optional caption below the image.
     * @param showBorder Whether to draw a frame/border around the image element.
     * @param insertAfterElementId Optional element ID after which the new element will be inserted.
     * @return Updated list of [PageElementModel] for the page.
     */
    @Suppress("LongParameterList")
    suspend fun addElement(
        pageId: String,
        currentElements: List<PageElementModel>,
        type: PageElementType,
        referenceItemId: String? = null,
        width: Double? = null,
        height: Double? = null,
        textContent: String? = null,
        textAlignment: PageElementAlignment? = null,
        fontFamily: String? = null,
        fontSize: Double? = null,
        hPosition: Double? = null,
        padding: Double? = null,
        vspace: Double? = null,
        rightPadding: Double? = null,
        imagePath: String? = null,
        imageCaption: String? = null,
        showBorder: Boolean = false,
        insertAfterElementId: String? = null,
    ): List<PageElementModel> {
        val insertIndex =
            if (insertAfterElementId != null) {
                currentElements.indexOfFirst { it.id == insertAfterElementId }
            } else {
                -1
            }

        val newElement =
            PageElementModel(
                id = "elem_" + generateUuidString(),
                pageId = pageId,
                sequence = 0L,
                elementType = type,
                referenceItemId = referenceItemId,
                width = width,
                height = height,
                textContent = textContent,
                textAlignment = textAlignment,
                hPosition = hPosition,
                vPosition = null,
                padding = padding,
                vspace = vspace,
                rightPadding = rightPadding,
                fontFamily = fontFamily,
                fontSize = fontSize,
                imagePath = imagePath,
                imageCaption = imageCaption,
                showBorder = showBorder,
            )

        if (insertIndex != -1) {
            val list = currentElements.toMutableList()
            list.add(insertIndex + 1, newElement)
            val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
            pageSetRepository.savePageElements(pageId, updated)
            return updated
        } else {
            val currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0L
            pageSetRepository.insertElement(newElement.copy(sequence = currentSeq + 1))
            return pageSetRepository.getElementsForPage(pageId)
        }
    }

    /**
     * Deletes a page element from a page.
     *
     * @param pageId Parent page ID.
     * @param elementId The element ID to remove.
     * @return Updated list of [PageElementModel].
     */
    suspend fun deleteElement(
        pageId: String,
        elementId: String,
    ): List<PageElementModel> {
        pageSetRepository.deleteElement(elementId)
        return pageSetRepository.getElementsForPage(pageId)
    }

    /**
     * Restores a previously deleted element back onto a page, re-inserting it in its sequence order.
     *
     * @param pageId Parent page ID.
     * @param element The element model to restore.
     * @return Updated list of [PageElementModel].
     */
    suspend fun restoreElement(
        pageId: String,
        element: PageElementModel,
    ): List<PageElementModel> {
        val currentElements = pageSetRepository.getElementsForPage(pageId)
        val list = currentElements.toMutableList()
        val insertIndex = list.indexOfFirst { it.sequence >= element.sequence }
        if (insertIndex != -1) {
            list.add(insertIndex, element)
        } else {
            list.add(element)
        }
        val updated = list.mapIndexed { i, elem -> elem.copy(sequence = i + 1L) }
        pageSetRepository.savePageElements(pageId, updated)
        return updated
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
            pageSetRepository.savePageElements(pageId, list)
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
        pageSetRepository.savePageElements(pageId, updated)
        return updated
    }

    /**
     * Applies automatic grid/flow layout positioning across all elements on a page.
     *
     * @param pageSet Parent page set containing dimensional parameters.
     * @param pageId Target page ID.
     * @param layoutHint Optional layout hint specifying row counts, max items per row, or geometric shapes.
     * @param groupBySize Optional override to start a new row whenever stamp size changes.
     * @return Updated list of [PageElementModel] with computed layout coordinates.
     */
    suspend fun applyAutoLayout(
        pageSet: PageSetModel,
        pageId: String,
        layoutHint: String? = null,
        groupBySize: Boolean? = null,
    ): List<PageElementModel> {
        val currentElements = pageSetRepository.getElementsForPage(pageId)
        val allPages = pageSetRepository.getPagesForPageSet(pageSet.id)
        val page = allPages.find { it.id == pageId } ?: return emptyList()
        val effectiveHint = layoutHint ?: page.layoutHint ?: pageSet.defaultLayoutHint
        val effectiveGroupBySize = groupBySize ?: page.groupBySize
        val plans =
            autoLayoutEngine.planMultiPagePopulation(
                pageSet = pageSet,
                startPage = page,
                existingPages = allPages,
                rawElements = currentElements,
                layoutHint = effectiveHint,
                groupBySize = effectiveGroupBySize,
            )
        for (plan in plans) {
            if (plan.isNewPage) {
                pageSetRepository.insertPage(plan.page)
            } else {
                pageSetRepository.updatePage(plan.page)
            }
            pageSetRepository.savePageElements(plan.page.id, plan.elements)
        }
        return pageSetRepository.getElementsForPage(pageId)
    }

    /**
     * Splits elements into row groups matching the visual layout structure on an album page.
     */
    internal fun groupElementsByRows(elements: List<PageElementModel>): List<List<PageElementModel>> {
        val rows = mutableListOf<List<PageElementModel>>()
        var currentRow = mutableListOf<PageElementModel>()

        for (element in elements) {
            when (element.elementType) {
                PageElementType.LINE_BREAK -> {
                    if (currentRow.isNotEmpty()) {
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    currentRow.add(element)
                }
                PageElementType.TEXT, PageElementType.PARAGRAPH, PageElementType.VSPACER -> {
                    if (currentRow.isNotEmpty()) {
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    rows.add(listOf(element))
                }
                PageElementType.ITEM, PageElementType.SPACER, PageElementType.IMAGE -> {
                    currentRow.add(element)
                }
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }
        return rows
    }

    /**
     * Cleans up redundant, adjacent, or orphaned line breaks from an elements list.
     */
    internal fun cleanupRedundantLineBreaks(elements: List<PageElementModel>): List<PageElementModel> {
        val result = mutableListOf<PageElementModel>()
        for (elem in elements) {
            if (elem.elementType == PageElementType.LINE_BREAK) {
                if (result.isEmpty()) continue
                val prevType = result.last().elementType
                if (isStandaloneRowType(prevType)) {
                    continue
                }
            }
            result.add(elem)
        }
        while (result.isNotEmpty() && result.last().elementType == PageElementType.LINE_BREAK) {
            result.removeAt(result.size - 1)
        }
        return result
    }

    /**
     * Moves an element into a new standalone row at [targetRowIndex], inserting necessary line breaks.
     *
     * @param pageId Parent page ID.
     * @param currentElements Current elements on the page.
     * @param elementId ID of the element to move to a new row.
     * @param targetRowIndex The 0-based target row position.
     * @return Updated element list with refreshed sequences, or null if element not found.
     */
    suspend fun moveElementToNewRow(
        pageId: String,
        currentElements: List<PageElementModel>,
        elementId: String,
        targetRowIndex: Int,
    ): List<PageElementModel>? {
        val elementToMove = currentElements.find { it.id == elementId } ?: return null

        val withoutElement = currentElements.filter { it.id != elementId }
        val cleanedList = cleanupRedundantLineBreaks(withoutElement)
        val remainingRows = groupElementsByRows(cleanedList)
        val targetIdx = targetRowIndex.coerceIn(0, remainingRows.size)

        val result = mutableListOf<PageElementModel>()

        fun createLineBreak(): PageElementModel =
            PageElementModel(
                id = "elem_" + generateUuidString(),
                pageId = pageId,
                sequence = 0L,
                elementType = PageElementType.LINE_BREAK,
            )

        for (i in 0 until targetIdx) {
            result.addAll(remainingRows[i])
        }

        val prevElem = result.lastOrNull()
        if (prevElem != null && isInlineElementType(prevElem.elementType)) {
            result.add(createLineBreak())
        }

        result.add(elementToMove)

        val nextRowFirstElem = remainingRows.getOrNull(targetIdx)?.firstOrNull()
        if (nextRowFirstElem != null && isInlineElementType(nextRowFirstElem.elementType)) {
            result.add(createLineBreak())
        }

        for (i in targetIdx until remainingRows.size) {
            result.addAll(remainingRows[i])
        }

        val finalElements =
            cleanupRedundantLineBreaks(result).mapIndexed { idx, elem ->
                elem.copy(sequence = idx + 1L)
            }

        pageSetRepository.savePageElements(pageId, finalElements)
        return finalElements
    }

    private fun isStandaloneRowType(type: PageElementType): Boolean =
        when (type) {
            PageElementType.LINE_BREAK,
            PageElementType.TEXT,
            PageElementType.PARAGRAPH,
            PageElementType.VSPACER,
            -> true
            else -> false
        }

    private fun isInlineElementType(type: PageElementType): Boolean =
        when (type) {
            PageElementType.ITEM,
            PageElementType.IMAGE,
            PageElementType.SPACER,
            -> true
            else -> false
        }
}
