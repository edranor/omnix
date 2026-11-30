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

import kotlinx.coroutines.flow.first
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Encapsulates the elements planned for a page during multi-page population.
 *
 * @property page The page model (either existing or newly generated).
 * @property isNewPage True if this page needs to be inserted into the repository.
 * @property elements The ordered elements (including row breaks) allocated to this page.
 * @property itemCount Number of distinct item elements allocated to this page.
 */
data class PagePopulationPlan(
    val page: PageModel,
    val isNewPage: Boolean,
    val elements: List<PageElementModel>,
    val itemCount: Int,
)

/**
 * Layout engine calculating element positions, spacing, and automatic line wraps for page set pages.
 *
 * @param referenceItemsRepository Repository for looking up physical item dimensions.
 */
class PageSetAutoLayoutEngine(
    private val referenceItemsRepository: ReferenceItemsRepository,
) {
    /**
     * Calculates and applies automatic row breaking across elements on a page based on page set margins,
     * element dimensions, and optional layout hints.
     *
     * @param pageSet The parent page set model containing page dimensions and margins.
     * @param elements List of visual elements to layout.
     * @param layoutHint Optional layout hint specifying row counts, max items per row, or geometric shapes.
     * @param groupBySize Optional override to start a new row whenever stamp size changes.
     * @return Re-sequenced list of elements including injected `LINE_BREAK` elements.
     */
    suspend fun applyAutoLayout(
        pageSet: PageSetModel,
        elements: List<PageElementModel>,
        layoutHint: String? = null,
        groupBySize: Boolean? = null,
    ): List<PageElementModel> {
        val targetPageId = elements.firstOrNull()?.pageId ?: ""
        val rows = partitionIntoRows(pageSet, elements, layoutHint, groupBySize)
        return flattenRowsToElements(targetPageId, rows)
    }

    /**
     * Partitions a list of elements into visual rows based on usable page width and layout hint constraints.
     */
    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth")
    suspend fun partitionIntoRows(
        pageSet: PageSetModel,
        elements: List<PageElementModel>,
        layoutHint: String? = null,
        groupBySize: Boolean? = null,
    ): List<List<PageElementModel>> {
        val usableWidth = (pageSet.pageWidth ?: 215.9) - (pageSet.leftMargin ?: 20.0) - (pageSet.rightMargin ?: 20.0)
        val hSpacing = pageSet.horizontalSpacing ?: 5.0
        val mountSize = pageSet.mountBorderSize ?: 2.0

        val hasLineBreaks = elements.any { it.elementType == PageElementType.LINE_BREAK }
        if (layoutHint.isNullOrBlank() && groupBySize != true && hasLineBreaks) {
            return partitionByExistingLineBreaks(elements)
        }

        val itemsAndSpacers = elements.filter { it.elementType != PageElementType.LINE_BREAK }
        val effectiveHint = layoutHint?.takeIf { it.isNotBlank() } ?: pageSet.defaultLayoutHint
        val shouldGroupBySize = groupBySize ?: (pageSet.defaultGroupBySize || PageLayoutHintResolver.isGroupBySize(effectiveHint))
        if (shouldGroupBySize) {
            return partitionGroupedBySize(usableWidth, hSpacing, mountSize, itemsAndSpacers, effectiveHint)
        }

        val itemCount = itemsAndSpacers.count { it.elementType == PageElementType.ITEM || it.elementType == PageElementType.IMAGE }
        val maxFitCapacity = max(1, (usableWidth / 25.0).toInt().coerceIn(1, 8))
        val targetRowCounts =
            if (!effectiveHint.isNullOrBlank()) {
                PageLayoutHintResolver.resolveRowCounts(itemCount, effectiveHint, maxFitPerRow = maxFitCapacity)
            } else {
                null
            }

        val rows = mutableListOf<List<PageElementModel>>()
        var currentRow = mutableListOf<PageElementModel>()
        var currentRowWidth = 0.0
        var currentRowPlanIndex = 0
        var itemsInCurrentRow = 0

        for (element in itemsAndSpacers) {
            val elemWidth = computeElementWidth(element, usableWidth, mountSize)
            val isItemLike = element.elementType == PageElementType.ITEM || element.elementType == PageElementType.IMAGE
            val rowCap = targetRowCounts?.getOrNull(currentRowPlanIndex) ?: Int.MAX_VALUE

            val exceedsItemCapacity = isItemLike && itemsInCurrentRow >= rowCap
            val exceedsWidthCapacity = currentRowWidth > 0 && (currentRowWidth + hSpacing + elemWidth) > usableWidth

            if (currentRowWidth > 0 && (exceedsItemCapacity || exceedsWidthCapacity)) {
                rows.add(currentRow)
                currentRow = mutableListOf(element)
                currentRowWidth = elemWidth
                itemsInCurrentRow = if (isItemLike) 1 else 0
                currentRowPlanIndex++
            } else {
                if (currentRowWidth > 0) {
                    currentRowWidth += hSpacing + elemWidth
                } else {
                    currentRowWidth = elemWidth
                }
                if (isItemLike) {
                    itemsInCurrentRow++
                }
                currentRow.add(element)
            }

            if (element.elementType == PageElementType.TEXT) {
                rows.add(currentRow)
                currentRow = mutableListOf()
                currentRowWidth = 0.0
                itemsInCurrentRow = 0
                currentRowPlanIndex++
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }
        return rows
    }

    /**
     * Calculates the estimated usable vertical content height (in mm) for element rows on a page.
     */
    fun computeUsableContentHeight(
        pageSet: PageSetModel,
        page: PageModel? = null,
    ): Double {
        val pageHeight = page?.pageHeight ?: pageSet.pageHeight ?: 279.4
        val topMargin = pageSet.topMargin ?: 20.0
        val bottomMargin = pageSet.bottomMargin ?: 20.0

        var topOffsets = 0.0
        if (!pageSet.title.isNullOrBlank() || !page?.title.isNullOrBlank()) {
            topOffsets += 14.0
        }
        if (!pageSet.subtitle.isNullOrBlank() || !page?.subtitle.isNullOrBlank()) {
            topOffsets += 10.0
        }
        if (!page?.sectionTitle.isNullOrBlank()) {
            topOffsets += 10.0
        }
        if (!page?.sectionIntro.isNullOrBlank()) {
            topOffsets += 15.0
        }
        var bottomOffsets = 0.0
        if (!page?.sectionSummary.isNullOrBlank()) {
            val spacing = page.sectionSummarySpacing ?: pageSet.sectionSummarySpacing
            bottomOffsets += 15.0 + spacing
        }
        if (!pageSet.footnote.isNullOrBlank() || !page?.footnote.isNullOrBlank()) {
            bottomOffsets += 8.0
        }

        return (pageHeight - topMargin - bottomMargin - topOffsets - bottomOffsets).coerceAtLeast(40.0)
    }

    /**
     * Plans multi-page population by calculating vertical page capacity and distributing overflowing
     * element rows across subsequent pages, creating new pages in the page set sequence as needed.
     */
    suspend fun planMultiPagePopulation(
        pageSet: PageSetModel,
        startPage: PageModel,
        existingPages: List<PageModel>,
        rawElements: List<PageElementModel>,
        layoutHint: String? = null,
        groupBySize: Boolean? = null,
    ): List<PagePopulationPlan> {
        val vSpacing = pageSet.verticalSpacing ?: 5.0
        val mountSize = pageSet.mountBorderSize ?: 2.0

        val itemsAndSpacers = rawElements.filter { it.elementType != PageElementType.LINE_BREAK }
        if (itemsAndSpacers.isEmpty()) {
            return listOf(
                PagePopulationPlan(
                    page = startPage,
                    isNewPage = false,
                    elements = emptyList(),
                    itemCount = 0,
                ),
            )
        }

        val effectiveGroupBySize = groupBySize ?: startPage.groupBySize
        val rows = partitionIntoRows(pageSet, itemsAndSpacers, layoutHint, groupBySize = effectiveGroupBySize)
        val rowHeights =
            rows.map { row ->
                row.maxOfOrNull {
                    computeElementHeight(it, mountSize) + (if (it.elementType == PageElementType.ITEM) 6.0 else 0.0)
                } ?: 30.0
            }

        val startPageUsableHeight = computeUsableContentHeight(pageSet, startPage)
        val totalRowsHeight = computeRowsTotalHeight(rowHeights, vSpacing)

        if (totalRowsHeight <= startPageUsableHeight) {
            val pageElements = flattenRowsToElements(startPage.id, rows)
            val count = pageElements.count { it.elementType == PageElementType.ITEM }
            return listOf(
                PagePopulationPlan(
                    page = startPage,
                    isNewPage = false,
                    elements = pageElements,
                    itemCount = count,
                ),
            )
        }

        return planDistributedMultiPages(
            pageSet = pageSet,
            startPage = startPage,
            existingPages = existingPages,
            rows = rows,
            rowHeights = rowHeights,
            vSpacing = vSpacing,
            layoutHint = layoutHint,
            groupBySize = effectiveGroupBySize,
        )
    }

    private fun planDistributedMultiPages(
        pageSet: PageSetModel,
        startPage: PageModel,
        existingPages: List<PageModel>,
        rows: List<List<PageElementModel>>,
        rowHeights: List<Double>,
        vSpacing: Double,
        layoutHint: String?,
        groupBySize: Boolean? = null,
    ): List<PagePopulationPlan> {
        val hasSummary = !startPage.sectionSummary.isNullOrBlank()
        val originalSummary = startPage.sectionSummary
        val originalSummarySpacing = startPage.sectionSummarySpacing

        val page1 =
            if (hasSummary) {
                startPage.copy(sectionSummary = null, sectionSummarySpacing = null)
            } else {
                startPage
            }

        val plans = mutableListOf<PagePopulationPlan>()
        var currentPage = page1
        var currentIsNew = false
        var currentRows = mutableListOf<List<PageElementModel>>()
        var accumulatedHeight = 0.0
        var currentUsableHeight = computeUsableContentHeight(pageSet, currentPage)

        for (i in rows.indices) {
            val row = rows[i]
            val rowHeight = rowHeights[i]
            val additionalHeight = if (currentRows.isEmpty()) rowHeight else (vSpacing + rowHeight)

            if (currentRows.isNotEmpty() && (accumulatedHeight + additionalHeight) > currentUsableHeight) {
                plans.add(createPlan(currentPage, currentIsNew, currentRows))

                val (nextPage, isNew) = resolveNextPage(currentPage, startPage, existingPages, layoutHint, groupBySize)
                currentPage = nextPage
                currentIsNew = isNew
                currentRows = mutableListOf(row)
                accumulatedHeight = rowHeight

                val remainingHeight = computeRowsTotalHeight(rowHeights.subList(i, rowHeights.size), vSpacing)
                val pageWithSummary =
                    if (hasSummary) {
                        currentPage.copy(sectionSummary = originalSummary, sectionSummarySpacing = originalSummarySpacing)
                    } else {
                        currentPage
                    }
                val usableWithSummary = computeUsableContentHeight(pageSet, pageWithSummary)

                if (hasSummary && remainingHeight <= usableWithSummary) {
                    currentPage = pageWithSummary
                    currentUsableHeight = usableWithSummary
                } else {
                    currentUsableHeight = computeUsableContentHeight(pageSet, currentPage)
                }
            } else {
                currentRows.add(row)
                accumulatedHeight += additionalHeight
            }
        }

        if (currentRows.isNotEmpty()) {
            val finalPage =
                if (hasSummary && currentPage.sectionSummary.isNullOrBlank()) {
                    currentPage.copy(sectionSummary = originalSummary, sectionSummarySpacing = originalSummarySpacing)
                } else {
                    currentPage
                }
            plans.add(createPlan(finalPage, currentIsNew, currentRows))
        }

        return plans
    }

    private fun computeRowsTotalHeight(
        heights: List<Double>,
        vSpacing: Double,
    ): Double {
        var total = 0.0
        for (h in heights) {
            total += if (total == 0.0) h else (vSpacing + h)
        }
        return total
    }

    private fun createPlan(
        page: PageModel,
        isNew: Boolean,
        rows: List<List<PageElementModel>>,
    ): PagePopulationPlan {
        val pageElements = flattenRowsToElements(page.id, rows)
        val count = pageElements.count { it.elementType == PageElementType.ITEM }
        return PagePopulationPlan(
            page = page,
            isNewPage = isNew,
            elements = pageElements,
            itemCount = count,
        )
    }

    private fun resolveNextPage(
        currentPage: PageModel,
        startPage: PageModel,
        existingPages: List<PageModel>,
        layoutHint: String?,
        groupBySize: Boolean? = null,
    ): Pair<PageModel, Boolean> {
        val nextSeq = currentPage.sequence + 1
        val existingNext = existingPages.find { it.sequence == nextSeq }
        return if (existingNext != null) {
            val inheritedTitle = formatContinuationText(existingNext.title)
            val inheritedSectionTitle = formatContinuationText(startPage.sectionTitle)
            val updated =
                existingNext.copy(
                    title = inheritedTitle ?: existingNext.title,
                    sectionTitle = inheritedSectionTitle ?: existingNext.sectionTitle,
                    sectionIntro = null,
                    sectionSummary = null,
                    groupBySize = groupBySize ?: startPage.groupBySize,
                )
            updated to false
        } else {
            startPage.createContinuationPage(nextSeq, layoutHintOverride = layoutHint) to true
        }
    }

    private fun formatContinuationText(text: String?): String? {
        if (text.isNullOrBlank()) return text
        return if (!text.endsWith("(continued)") && !text.endsWith("(cont.)")) "$text (continued)" else text
    }

    private fun flattenRowsToElements(
        pageId: String,
        rows: List<List<PageElementModel>>,
    ): List<PageElementModel> {
        val result = mutableListOf<PageElementModel>()
        var seq = 1L
        rows.forEachIndexed { idx, row ->
            if (idx > 0) {
                result.add(
                    PageElementModel(
                        id = "break_" + org.edranor.omnix.core.utils.generateUuidString(),
                        pageId = pageId,
                        sequence = seq++,
                        elementType = PageElementType.LINE_BREAK,
                    ),
                )
            }
            for (elem in row) {
                result.add(
                    elem.copy(
                        id = if (elem.id.isBlank()) ("el_" + org.edranor.omnix.core.utils.generateUuidString()) else elem.id,
                        pageId = pageId,
                        sequence = seq++,
                    ),
                )
            }
        }
        return result
    }

    private suspend fun computeElementWidth(
        element: PageElementModel,
        usableWidth: Double,
        mountSize: Double,
    ): Double {
        return when (element.elementType) {
            PageElementType.ITEM -> computeItemElementWidth(element, mountSize)
            PageElementType.IMAGE -> {
                val baseW = element.width ?: 20.0
                val borderOffset = if (element.showBorder) (mountSize * 2) else 0.0
                baseW + borderOffset
            }
            PageElementType.SPACER -> element.width ?: 10.0
            PageElementType.TEXT, PageElementType.PARAGRAPH, PageElementType.VSPACER -> usableWidth
            PageElementType.LINE_BREAK -> 0.0
        }
    }

    private suspend fun computeItemElementWidth(
        element: PageElementModel,
        mountSize: Double,
    ): Double {
        val baseWidth = element.width ?: 24.0
        val defaultWidth = baseWidth + (mountSize * 2)
        val refId = element.referenceItemId ?: return defaultWidth
        val refItem = referenceItemsRepository.getReferenceItemById(refId).first() ?: return defaultWidth
        return try {
            val details = refItem.details
            val sizeStr = details["Size"] ?: details["Format"] ?: return defaultWidth
            val parsed = parseDimensions(sizeStr) ?: return defaultWidth
            parsed.first + (mountSize * 2)
        } catch (_: Exception) {
            defaultWidth
        }
    }

    private fun partitionByExistingLineBreaks(elements: List<PageElementModel>): List<List<PageElementModel>> {
        val rows = mutableListOf<List<PageElementModel>>()
        var currentRow = mutableListOf<PageElementModel>()
        for (element in elements) {
            when (element.elementType) {
                PageElementType.LINE_BREAK -> {
                    if (currentRow.isNotEmpty()) {
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                }
                PageElementType.TEXT, PageElementType.PARAGRAPH, PageElementType.VSPACER -> {
                    if (currentRow.isNotEmpty()) {
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    rows.add(listOf(element))
                }
                else -> {
                    currentRow.add(element)
                }
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }
        return rows
    }

    private suspend fun partitionGroupedBySize(
        usableWidth: Double,
        hSpacing: Double,
        mountSize: Double,
        elements: List<PageElementModel>,
        layoutHint: String?,
    ): List<List<PageElementModel>> {
        val rows = mutableListOf<List<PageElementModel>>()
        val currentSegment = mutableListOf<PageElementModel>()

        for (elem in elements) {
            if (isBlockElement(elem.elementType)) {
                if (currentSegment.isNotEmpty()) {
                    rows.addAll(layoutSegmentBySize(currentSegment, usableWidth, hSpacing, mountSize, layoutHint))
                    currentSegment.clear()
                }
                rows.add(listOf(elem))
            } else {
                currentSegment.add(elem)
            }
        }
        if (currentSegment.isNotEmpty()) {
            rows.addAll(layoutSegmentBySize(currentSegment, usableWidth, hSpacing, mountSize, layoutHint))
        }
        return rows
    }

    private fun isBlockElement(type: PageElementType): Boolean =
        type == PageElementType.TEXT || type == PageElementType.PARAGRAPH || type == PageElementType.VSPACER

    private suspend fun layoutSegmentBySize(
        segment: List<PageElementModel>,
        usableWidth: Double,
        hSpacing: Double,
        mountSize: Double,
        layoutHint: String?,
    ): List<List<PageElementModel>> {
        if (segment.isEmpty()) return emptyList()

        // Partition segment into contiguous runs of identical size keys to preserve strict sequence
        val contiguousRuns = mutableListOf<MutableList<PageElementModel>>()
        var currentRun = mutableListOf<PageElementModel>()
        var currentRunKey: String? = null

        for (element in segment) {
            val key = computeElementSizeKey(element, mountSize)
            if (currentRun.isNotEmpty() && key != currentRunKey) {
                contiguousRuns.add(currentRun)
                currentRun = mutableListOf()
            }
            currentRun.add(element)
            currentRunKey = key
        }
        if (currentRun.isNotEmpty()) {
            contiguousRuns.add(currentRun)
        }

        val segmentRows = mutableListOf<List<PageElementModel>>()
        val cleanedHint = layoutHint?.trim()?.lowercase() ?: ""
        val userMax = PageLayoutHintResolver.parseMaxPerRow(layoutHint)
        val isBalanced = cleanedHint == "balanced" || cleanedHint.startsWith("balanced")

        for (runElements in contiguousRuns) {
            val maxElemWidth = runElements.maxOfOrNull { computeElementWidth(it, usableWidth, mountSize) } ?: 24.0
            val physicalFit = max(1, ((usableWidth + hSpacing) / (maxElemWidth + hSpacing)).toInt())
            val effectiveCap = if (userMax != null) max(1, min(userMax, physicalFit)) else physicalFit

            val rowCounts =
                if (isBalanced) {
                    PageLayoutHintResolver.balancedRowCounts(runElements.size, effectiveCap)
                } else {
                    val counts = mutableListOf<Int>()
                    var remaining = runElements.size
                    while (remaining > 0) {
                        val count = min(remaining, effectiveCap)
                        counts.add(count)
                        remaining -= count
                    }
                    counts
                }

            var offset = 0
            for (count in rowCounts) {
                segmentRows.add(runElements.subList(offset, offset + count))
                offset += count
            }
        }
        return segmentRows
    }

    private suspend fun computeElementSizeKey(
        element: PageElementModel,
        mountSize: Double,
    ): String {
        return when (element.elementType) {
            PageElementType.ITEM -> {
                val w = computeItemElementWidth(element, mountSize)
                val h = computeItemElementHeight(element, mountSize)
                "${round(w).toInt()}x${round(h).toInt()}"
            }
            PageElementType.IMAGE -> {
                val baseW = element.width ?: 20.0
                val borderW = if (element.showBorder) (mountSize * 2) else 0.0
                val baseH = element.height ?: 20.0
                val borderH = if (element.showBorder) (mountSize * 2) else 0.0
                "${round(baseW + borderW).toInt()}x${round(baseH + borderH).toInt()}"
            }
            PageElementType.SPACER -> "spacer"
            else -> "other"
        }
    }

    /**
     * Calculates the estimated physical height (in mm) of an element including mounts, captions, or borders.
     *
     * @param element The page element model.
     * @param mountSize The border/mount size in mm.
     * @return Physical element height in millimeters.
     */
    suspend fun computeElementHeight(
        element: PageElementModel,
        mountSize: Double,
    ): Double {
        return when (element.elementType) {
            PageElementType.ITEM -> computeItemElementHeight(element, mountSize)
            PageElementType.IMAGE -> {
                val baseH = element.height ?: 20.0
                val borderOffset = if (element.showBorder) (mountSize * 2) else 0.0
                baseH + borderOffset
            }
            PageElementType.SPACER -> 10.0
            PageElementType.TEXT, PageElementType.PARAGRAPH -> 12.0
            PageElementType.VSPACER -> element.height ?: 10.0
            PageElementType.LINE_BREAK -> 0.0
        }
    }

    private suspend fun computeItemElementHeight(
        element: PageElementModel,
        mountSize: Double,
    ): Double {
        val baseHeight = element.height ?: 30.0
        val defaultHeight = baseHeight + (mountSize * 2)
        val refId = element.referenceItemId ?: return defaultHeight
        val refItem = referenceItemsRepository.getReferenceItemById(refId).first() ?: return defaultHeight
        return try {
            val details = refItem.details
            val sizeStr = details["Size"] ?: details["Format"] ?: return defaultHeight
            val parsed = parseDimensions(sizeStr) ?: return defaultHeight
            parsed.second + (mountSize * 2)
        } catch (_: Exception) {
            defaultHeight
        }
    }

    private fun parseDimensions(sizeString: String): Pair<Double, Double>? {
        val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
        val match = regex.find(sizeString)
        if (match != null) {
            val w = match.groupValues[1].toDoubleOrNull()
            val h = match.groupValues[2].toDoubleOrNull()
            if (w != null && h != null) {
                return Pair(w, h)
            }
        }
        return null
    }
}

typealias AlbumAutoLayoutEngine = PageSetAutoLayoutEngine
