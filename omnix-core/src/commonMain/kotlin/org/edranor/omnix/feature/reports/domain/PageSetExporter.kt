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
import kotlinx.serialization.encodeToString
import org.edranor.omnix.core.serialization.AppPrettyJson
import org.edranor.omnix.core.utils.getFormattedTimestamp
import org.edranor.omnix.exporter.JsonExporter
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * Handles exporting [PageSetModel] instances to portable [PageSetExportBundle] formats.
 *
 * Decouples internal database IDs using multi-attribute [PageItemLocator]s and supports
 * both lightweight layout files (`.omnix-pageset.json`) and standalone bundles (`.omnix-pageset-bundle.json`).
 */
class PageSetExporter(
    private val pageSetRepository: PageSetRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val jsonExporter: JsonExporter,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
) {
    private val json = AppPrettyJson

    /**
     * Inspects a page set and calculates high-level statistics for export dialog confirmation.
     *
     * @param pageSetId Identifier of the page set.
     * @return [PageSetExportSummary] with page and item counts.
     */
    suspend fun getPageSetExportSummary(pageSetId: String): PageSetExportSummary {
        val pageSet =
            pageSetRepository.getPageSetById(pageSetId)
                ?: error("Page set with id $pageSetId not found")
        val pages = pageSetRepository.getPagesForPageSet(pageSetId)
        var totalItems = 0
        pages.forEach { page ->
            val elements = pageSetRepository.getElementsForPage(page.id)
            totalItems += elements.count { it.elementType == PageElementType.ITEM }
        }
        return PageSetExportSummary(
            pageSetName = pageSet.name,
            pageCount = pages.size,
            itemCount = totalItems,
        )
    }

    /**
     * Exports a page set to a strongly-typed [PageSetExportBundle].
     *
     * @param pageSetId Identifier of the page set.
     * @param includeCatalogItemsAndImages If true, packages all catalog item records and images into the bundle.
     * @return The populated [PageSetExportBundle].
     */
    @Suppress("LongMethod")
    suspend fun exportPageSet(
        pageSetId: String,
        includeCatalogItemsAndImages: Boolean,
    ): PageSetExportBundle {
        val pageSet =
            pageSetRepository.getPageSetById(pageSetId)
                ?: error("Page set with id $pageSetId not found")
        val pages = pageSetRepository.getPagesForPageSet(pageSetId)

        val allElementsWithPage =
            pages.map { page ->
                page to pageSetRepository.getElementsForPage(page.id)
            }

        val allRefIds =
            allElementsWithPage.flatMap { (_, elements) ->
                elements.mapNotNull { it.referenceItemId }
            }.distinct()

        val refItemsById =
            if (allRefIds.isNotEmpty()) {
                referenceItemsRepository.getReferenceItemsByIds(allRefIds).first().associateBy { it.id }
            } else {
                emptyMap()
            }

        val datasetsById = savedDatasetsRepository?.getAllDatasets()?.associateBy { it.id } ?: emptyMap()

        val pageExportDataList =
            allElementsWithPage.map { (page, elements) ->
                val datasetName = page.datasetId?.let { dsId -> datasetsById[dsId]?.name }
                val elementExportList =
                    elements.map { element ->
                        buildElementExportData(element, refItemsById[element.referenceItemId])
                    }

                PageExportData(
                    sequence = page.sequence,
                    name = page.name,
                    datasetName = datasetName,
                    templateFilename = page.templateFilename,
                    rowSpacing = page.rowSpacing,
                    colSpacing = page.colSpacing,
                    fontFamily = page.fontFamily,
                    fontSize = page.fontSize,
                    itemFontFamily = page.itemFontFamily,
                    itemFontSize = page.itemFontSize,
                    pageWidth = page.pageWidth,
                    pageHeight = page.pageHeight,
                    elements = elementExportList,
                    title = page.title,
                    titleFontFamily = page.titleFontFamily,
                    titleFontSize = page.titleFontSize,
                    header = page.header,
                    subtitle = page.subtitle,
                    sectionTitle = page.sectionTitle,
                    sectionIntro = page.sectionIntro,
                    sectionSummary = page.sectionSummary,
                    footnote = page.footnote,
                    pageFooter = page.pageFooter,
                    titleTopOffset = page.titleTopOffset,
                    titleSpacing = page.titleSpacing,
                    subtitleSpacing = page.subtitleSpacing,
                    sectionTitleSpacing = page.sectionTitleSpacing,
                    sectionIntroSpacing = page.sectionIntroSpacing,
                    sectionSummarySpacing = page.sectionSummarySpacing,
                    footnoteBottomOffset = page.footnoteBottomOffset,
                    searchQuery = page.searchQuery,
                    sortQuery = page.sortQuery,
                    layoutHint = page.layoutHint,
                    groupBySize = page.groupBySize,
                    showCatalogCode = page.showCatalogCode,
                    showIssueYear = page.showIssueYear,
                )
            }

        val embeddedItems =
            if (includeCatalogItemsAndImages && refItemsById.isNotEmpty()) {
                jsonExporter.buildExportItems(refItemsById.values.toList(), includeImages = true)
            } else {
                null
            }

        val pageSetExportData =
            PageSetExportData(
                name = pageSet.name,
                countryId = pageSet.countryId,
                sectionId = pageSet.sectionId,
                themeId = pageSet.themeId,
                templateFilename = pageSet.templateFilename,
                pageWidth = pageSet.pageWidth,
                pageHeight = pageSet.pageHeight,
                topMargin = pageSet.topMargin,
                bottomMargin = pageSet.bottomMargin,
                leftMargin = pageSet.leftMargin,
                rightMargin = pageSet.rightMargin,
                horizontalSpacing = pageSet.horizontalSpacing,
                verticalSpacing = pageSet.verticalSpacing,
                mountBorderSize = pageSet.mountBorderSize,
                defaultHeader = pageSet.defaultHeader,
                defaultSubHeader = pageSet.defaultSubHeader,
                defaultFooter = pageSet.defaultFooter,
                header = pageSet.header,
                headerFont = pageSet.headerFont,
                headerFontSize = pageSet.headerFontSize,
                pageFont = pageSet.pageFont,
                pageFontSize = pageSet.pageFontSize,
                itemFont = pageSet.itemFont,
                itemFontSize = pageSet.itemFontSize,
                mountColor = pageSet.mountColor,
                title = pageSet.title,
                titleFont = pageSet.titleFont,
                titleFontSize = pageSet.titleFontSize,
                subtitle = pageSet.subtitle,
                subtitleFont = pageSet.subtitleFont,
                subtitleFontSize = pageSet.subtitleFontSize,
                sectionTitleFont = pageSet.sectionTitleFont,
                sectionTitleFontSize = pageSet.sectionTitleFontSize,
                footnote = pageSet.footnote,
                pageFooter = pageSet.pageFooter,
                headerAlign = pageSet.headerAlign,
                pageFooterAlign = pageSet.pageFooterAlign,
                titleTopOffset = pageSet.titleTopOffset,
                titleSpacing = pageSet.titleSpacing,
                subtitleSpacing = pageSet.subtitleSpacing,
                sectionTitleSpacing = pageSet.sectionTitleSpacing,
                sectionIntroSpacing = pageSet.sectionIntroSpacing,
                sectionSummarySpacing = pageSet.sectionSummarySpacing,
                footnoteBottomOffset = pageSet.footnoteBottomOffset,
                defaultLayoutHint = pageSet.defaultLayoutHint,
                defaultGroupBySize = pageSet.defaultGroupBySize,
            )

        return PageSetExportBundle(
            format = "OmnixPageSet",
            version = "1.0",
            exportedAt = getFormattedTimestamp(),
            pageSet = pageSetExportData,
            pages = pageExportDataList,
            embeddedItems = embeddedItems,
        )
    }

    /**
     * Serializes a page set directly to a JSON string.
     *
     * @param pageSetId Identifier of the page set.
     * @param includeCatalogItemsAndImages If true, packages all catalog item records and images into the bundle.
     * @return Serialized JSON string.
     */
    suspend fun exportPageSetJson(
        pageSetId: String,
        includeCatalogItemsAndImages: Boolean,
    ): String {
        val bundle = exportPageSet(pageSetId, includeCatalogItemsAndImages)
        return json.encodeToString(bundle)
    }

    /**
     * Determines the suggested filename for an exported page set.
     *
     * @param pageSetName The display name of the page set.
     * @param includeCatalogItemsAndImages Whether the export is a full bundle or layout-only.
     * @return Recommended filename string.
     */
    fun getExportFileName(
        pageSetName: String,
        includeCatalogItemsAndImages: Boolean,
    ): String {
        val sanitized =
            pageSetName
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .replace(Regex("_+"), "_")
                .trim('_')
                .ifBlank { "pageset" }
        val extension = if (includeCatalogItemsAndImages) "omnix-pageset-bundle.json" else "omnix-pageset.json"
        return "$sanitized.$extension"
    }

    private fun buildElementExportData(
        element: PageElementModel,
        refItem: ReferenceItemModel?,
    ): PageElementExportData {
        val locator =
            if (element.elementType == PageElementType.ITEM) {
                buildItemLocator(element, refItem)
            } else {
                null
            }

        val (w, h) =
            if (element.elementType == PageElementType.ITEM) {
                resolveItemDimensions(element, refItem)
            } else {
                Pair(element.width, element.height)
            }

        return PageElementExportData(
            sequence = element.sequence,
            elementType = element.elementType.name,
            width = w,
            height = h,
            textContent = element.textContent,
            textAlignment = element.textAlignment?.code,
            hPosition = element.hPosition,
            vPosition = element.vPosition,
            padding = element.padding,
            vspace = element.vspace,
            rightPadding = element.rightPadding,
            fontFamily = element.fontFamily,
            fontSize = element.fontSize,
            imagePath = element.imagePath,
            imageCaption = element.imageCaption,
            showBorder = element.showBorder,
            itemLocator = locator,
        )
    }

    private fun resolveItemDimensions(
        element: PageElementModel,
        refItem: ReferenceItemModel?,
    ): Pair<Double, Double> {
        var w = element.width
        var h = element.height
        if (w == null || h == null) {
            val sizeStr = refItem?.details?.get("Size") ?: refItem?.details?.get("Format")
            val parsed = sizeStr?.let { parseDimensions(it) }
            if (parsed != null) {
                if (w == null) w = parsed.first
                if (h == null) h = parsed.second
            }
        }
        return Pair(w ?: 40.0, h ?: 40.0)
    }

    private fun buildItemLocator(
        element: PageElementModel,
        refItem: ReferenceItemModel?,
    ): PageItemLocator {
        if (refItem != null) {
            val catalogCodes =
                refItem.allCatalogs.map {
                    CatalogCodeExportData(
                        publisherCode = it.code,
                        publisherName = it.name,
                        codeValue = it.value,
                    )
                }.ifEmpty {
                    if (!refItem.catalogCode.isNullOrBlank()) {
                        listOf(
                            CatalogCodeExportData(
                                publisherCode = refItem.defaultCatalogName ?: "",
                                publisherName = refItem.defaultCatalogFullName ?: "",
                                codeValue = refItem.catalogCode,
                            ),
                        )
                    } else {
                        emptyList()
                    }
                }

            val formattedFaceValue =
                refItem.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" }
                    ?: refItem.faceValue

            return PageItemLocator(
                originalReferenceItemId = refItem.id,
                dataSourceId = refItem.dataSourceId?.value,
                dataSourceItemId = refItem.dataSourceItemId,
                catalogCodes = catalogCodes,
                categoryCode = refItem.categoryCode,
                categoryName = refItem.categoryName,
                countryCode = refItem.countryCode,
                countryName = refItem.countryName,
                title = refItem.title,
                issueYear = refItem.issueYear,
                issueDate = refItem.issueDate,
                faceValue = formattedFaceValue,
                rawFaceValue = refItem.faceValue,
                faceValueNum = refItem.faceValueNum,
                primaryImagePath = refItem.primaryImage,
            )
        } else {
            return PageItemLocator(
                originalReferenceItemId = element.referenceItemId,
                title = element.referenceTitle,
                faceValue = element.referenceFaceValue,
                rawFaceValue = element.referenceFaceValue,
                faceValueNum = null,
                issueYear = element.referenceYear,
                issueDate = element.referenceDate,
                countryName = element.referenceCountryName,
                primaryImagePath = element.referenceImagePath,
            )
        }
    }

    companion object {
        /**
         * Parses millimeter dimensions from a string formatted like "25 x 30" or "25.0x30.0".
         */
        fun parseDimensions(sizeString: String): Pair<Double, Double>? {
            val parts = sizeString.split("x", "X").map { it.trim() }
            if (parts.size == 2) {
                val w = parts[0].toDoubleOrNull()
                val h = parts[1].toDoubleOrNull()
                if (w != null && h != null) return Pair(w, h)
            }
            val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
            val match = regex.find(sizeString)
            if (match != null) {
                val w = match.groupValues[1].toDoubleOrNull()
                val h = match.groupValues[2].toDoubleOrNull()
                if (w != null && h != null) return Pair(w, h)
            }
            return null
        }
    }
}
