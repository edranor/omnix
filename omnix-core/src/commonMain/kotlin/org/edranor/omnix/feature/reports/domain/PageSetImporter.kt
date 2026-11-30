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
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.exporter.OmnixExportData
import org.edranor.omnix.exporter.OmnixExportItem
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository
import org.edranor.omnix.importer.OmnixJsonImporter
import kotlin.io.encoding.Base64

/**
 * Handles importing portable [PageSetExportBundle] files into the local database.
 *
 * Performs multi-tier catalog item resolution (Local UID -> Source ID -> Publisher Code -> Natural Match),
 * graceful fallback for unlinked layout boxes, embedded catalog/image processing, and
 * automatic name collision suffixing.
 */
class PageSetImporter(
    private val pageSetRepository: PageSetRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val omnixJsonImporter: OmnixJsonImporter,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val imageRepository: ImageRepository? = null,
    private val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus =
        org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
) {
    private val json = AppJson

    /**
     * Parses and validates raw JSON text into a [PageSetExportBundle].
     *
     * @param jsonContent String content of the exported file.
     * @return [Result] wrapping the parsed bundle or an error.
     */
    fun parseBundle(jsonContent: String): Result<PageSetExportBundle> {
        return runCatching {
            val cleanContent = jsonContent.replace("\uFEFF", "")
            val bundle = json.decodeFromString<PageSetExportBundle>(cleanContent)
            if (bundle.format != "OmnixPageSet") {
                error("Invalid format signature: '${bundle.format}'. Expected 'OmnixPageSet'.")
            }
            bundle
        }
    }

    /**
     * Previews a bundle prior to import, calculating proposed name (resolving collisions)
     * and summarizing contained pages and items.
     *
     * @param bundle The parsed [PageSetExportBundle].
     * @return [PageSetImportPreview] detailing proposed import actions.
     */
    suspend fun previewImport(bundle: PageSetExportBundle): PageSetImportPreview {
        val existingSets = pageSetRepository.getAllPageSets()
        val existingNames = existingSets.map { it.name.trim() }.toSet()
        val proposedName = resolveNonCollidingName(bundle.pageSet.name, existingNames)

        val totalItems =
            bundle.pages.sumOf { page ->
                page.elements.count { it.elementType.equals("ITEM", ignoreCase = true) }
            }

        return PageSetImportPreview(
            originalName = bundle.pageSet.name,
            proposedName = proposedName,
            pageCount = bundle.pages.size,
            totalItemsCount = totalItems,
            hasEmbeddedItems = !bundle.embeddedItems.isNullOrEmpty(),
            embeddedItemsCount = bundle.embeddedItems?.size ?: 0,
        )
    }

    /**
     * Imports an entire [PageSetExportBundle] into the target database.
     *
     * @param bundle The page set bundle to import.
     * @param importMissingCatalogItems Whether to unpack embedded catalog records and images.
     * @return [PageSetImportResult] containing completion metrics and diagnostics.
     */
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importPageSet(
        bundle: PageSetExportBundle,
        importMissingCatalogItems: Boolean = true,
    ): PageSetImportResult {
        val errors = mutableListOf<String>()
        var newCatalogItemsImported = 0

        // 1. Process bundled catalog data and images if present
        if (importMissingCatalogItems && !bundle.embeddedItems.isNullOrEmpty()) {
            val missingItems = mutableListOf<OmnixExportItem>()
            for (embeddedItem in bundle.embeddedItems) {
                val locator = buildLocatorFromExportItem(embeddedItem)
                val existingId = resolveReferenceItemId(locator)
                if (existingId != null) {
                    // Item already exists in target DB. Attach bundled images if needed!
                    embeddedItem.images?.forEachIndexed { index, img ->
                        val bytes = Base64.decode(img.base64Data)
                        val existingImages = imageRepository?.getImagesListForReferenceItem(existingId) ?: emptyList()
                        val hasPrimary = existingImages.any { it.isPrimary == 1L }
                        val shouldBePrimary = img.isPrimary || (!hasPrimary && index == 0)
                        imageRepository?.insertImage(
                            itemId = existingId,
                            imageData = bytes,
                            imageId = img.id,
                            isPrimary = shouldBePrimary,
                        )
                    }
                } else {
                    missingItems.add(embeddedItem)
                }
            }

            if (missingItems.isNotEmpty()) {
                try {
                    val categoryName =
                        missingItems.firstOrNull()?.exportCategory?.category?.name
                            ?: missingItems.firstOrNull()?.item?.categoryName
                            ?: "General"
                    val exportData =
                        OmnixExportData(
                            source = "Omnix",
                            version = bundle.version,
                            dbSchemaVersion = org.edranor.omnix.database.OmnixDatabase.Schema.version,
                            categoryName = categoryName,
                            items = missingItems,
                        )
                    val importResult = omnixJsonImporter.importExportData(exportData)
                    newCatalogItemsImported = importResult.importedCount
                    errors.addAll(importResult.errors)
                } catch (e: Exception) {
                    errors.add("Failed to import embedded items: ${e.message}")
                }
            }
        }

        // 2. Resolve name collisions for the Page Set
        val existingSets = pageSetRepository.getAllPageSets()
        val existingNames = existingSets.map { it.name.trim() }.toSet()
        val resolvedPageSetName = resolveNonCollidingName(bundle.pageSet.name, existingNames)

        // 3. Create fresh Page Set record
        val newPageSetId = generateUuidString()
        val pageSetModel =
            PageSetModel(
                id = newPageSetId,
                name = resolvedPageSetName,
                countryId = bundle.pageSet.countryId,
                sectionId = bundle.pageSet.sectionId,
                themeId = bundle.pageSet.themeId,
                templateFilename = bundle.pageSet.templateFilename,
                pageWidth = bundle.pageSet.pageWidth,
                pageHeight = bundle.pageSet.pageHeight,
                topMargin = bundle.pageSet.topMargin,
                bottomMargin = bundle.pageSet.bottomMargin,
                leftMargin = bundle.pageSet.leftMargin,
                rightMargin = bundle.pageSet.rightMargin,
                horizontalSpacing = bundle.pageSet.horizontalSpacing,
                verticalSpacing = bundle.pageSet.verticalSpacing,
                mountBorderSize = bundle.pageSet.mountBorderSize,
                defaultHeader = bundle.pageSet.defaultHeader,
                defaultSubHeader = bundle.pageSet.defaultSubHeader,
                defaultFooter = bundle.pageSet.defaultFooter,
                header = bundle.pageSet.header,
                headerFont = bundle.pageSet.headerFont ?: "Times",
                headerFontSize = bundle.pageSet.headerFontSize ?: 10.0,
                pageFont = bundle.pageSet.pageFont ?: "Helvetica",
                pageFontSize = bundle.pageSet.pageFontSize ?: 10.0,
                itemFont = bundle.pageSet.itemFont ?: "Helvetica",
                itemFontSize = bundle.pageSet.itemFontSize ?: 8.0,
                mountColor = bundle.pageSet.mountColor ?: "Black",
                title = bundle.pageSet.title,
                titleFont = bundle.pageSet.titleFont ?: "Times",
                titleFontSize = bundle.pageSet.titleFontSize ?: 20.0,
                subtitle = bundle.pageSet.subtitle,
                subtitleFont = bundle.pageSet.subtitleFont ?: "Times",
                subtitleFontSize = bundle.pageSet.subtitleFontSize ?: 14.0,
                sectionTitleFont = bundle.pageSet.sectionTitleFont ?: "Times",
                sectionTitleFontSize = bundle.pageSet.sectionTitleFontSize ?: 12.0,
                footnote = bundle.pageSet.footnote,
                pageFooter = bundle.pageSet.pageFooter,
                headerAlign = bundle.pageSet.headerAlign,
                pageFooterAlign = bundle.pageSet.pageFooterAlign,
                titleTopOffset = bundle.pageSet.titleTopOffset,
                titleSpacing = bundle.pageSet.titleSpacing,
                subtitleSpacing = bundle.pageSet.subtitleSpacing,
                sectionTitleSpacing = bundle.pageSet.sectionTitleSpacing,
                sectionIntroSpacing = bundle.pageSet.sectionIntroSpacing,
                sectionSummarySpacing = bundle.pageSet.sectionSummarySpacing,
                footnoteBottomOffset = bundle.pageSet.footnoteBottomOffset,
                defaultLayoutHint = bundle.pageSet.defaultLayoutHint,
                defaultGroupBySize = bundle.pageSet.defaultGroupBySize,
            )
        pageSetRepository.insertPageSet(pageSetModel)

        // 4. Resolve saved datasets if present
        val availableDatasets = savedDatasetsRepository?.getAllDatasets() ?: emptyList()

        var itemsLinkedCount = 0
        var itemsUnlinkedCount = 0

        // 5. Import Pages and Elements
        for (pageData in bundle.pages) {
            val newPageId = generateUuidString()
            val matchedDatasetId =
                pageData.datasetName?.let { dsName ->
                    availableDatasets.firstOrNull { it.name.equals(dsName, ignoreCase = true) }?.id
                }

            val pageModel =
                PageModel(
                    id = newPageId,
                    pageSetId = newPageSetId,
                    sequence = pageData.sequence,
                    name = pageData.name,
                    datasetId = matchedDatasetId,
                    templateFilename = pageData.templateFilename,
                    rowSpacing = pageData.rowSpacing,
                    colSpacing = pageData.colSpacing,
                    fontFamily = pageData.fontFamily,
                    fontSize = pageData.fontSize,
                    itemFontFamily = pageData.itemFontFamily,
                    itemFontSize = pageData.itemFontSize,
                    pageWidth = pageData.pageWidth,
                    pageHeight = pageData.pageHeight,
                    title = pageData.title,
                    titleFontFamily = pageData.titleFontFamily,
                    titleFontSize = pageData.titleFontSize,
                    header = pageData.header,
                    subtitle = pageData.subtitle,
                    sectionTitle = pageData.sectionTitle,
                    sectionIntro = pageData.sectionIntro,
                    sectionSummary = pageData.sectionSummary,
                    footnote = pageData.footnote,
                    pageFooter = pageData.pageFooter,
                    titleTopOffset = pageData.titleTopOffset,
                    titleSpacing = pageData.titleSpacing,
                    subtitleSpacing = pageData.subtitleSpacing,
                    sectionTitleSpacing = pageData.sectionTitleSpacing,
                    sectionIntroSpacing = pageData.sectionIntroSpacing,
                    sectionSummarySpacing = pageData.sectionSummarySpacing,
                    footnoteBottomOffset = pageData.footnoteBottomOffset,
                    searchQuery = pageData.searchQuery,
                    sortQuery = pageData.sortQuery,
                    layoutHint = pageData.layoutHint,
                    groupBySize = pageData.groupBySize,
                    showCatalogCode = pageData.showCatalogCode,
                    showIssueYear = pageData.showIssueYear,
                )
            pageSetRepository.insertPage(pageModel)

            val elementModels =
                pageData.elements.map { elementData ->
                    val newElementId = generateUuidString()
                    val isItem = elementData.elementType.equals("ITEM", ignoreCase = true)

                    if (isItem) {
                        val resolvedRefId = resolveReferenceItemId(elementData.itemLocator)
                        if (resolvedRefId != null) {
                            itemsLinkedCount++
                            val targetItem = referenceItemsRepository.getReferenceItemById(resolvedRefId).first()
                            val effectiveImagePath = elementData.imagePath ?: targetItem?.primaryImage
                            val effectiveCaption = elementData.imageCaption ?: targetItem?.faceValue
                            PageElementModel(
                                id = newElementId,
                                pageId = newPageId,
                                sequence = elementData.sequence,
                                elementType = PageElementType.ITEM,
                                referenceItemId = resolvedRefId,
                                width = elementData.width,
                                height = elementData.height,
                                textContent = elementData.textContent,
                                textAlignment = elementData.textAlignment?.let { PageElementAlignment.fromString(it) },
                                hPosition = elementData.hPosition,
                                vPosition = elementData.vPosition,
                                padding = elementData.padding,
                                vspace = elementData.vspace,
                                rightPadding = elementData.rightPadding,
                                fontFamily = elementData.fontFamily,
                                fontSize = elementData.fontSize,
                                imagePath = effectiveImagePath,
                                imageCaption = effectiveCaption,
                                showBorder = elementData.showBorder,
                            )
                        } else {
                            itemsUnlinkedCount++
                            val loc = elementData.itemLocator
                            PageElementModel(
                                id = newElementId,
                                pageId = newPageId,
                                sequence = elementData.sequence,
                                elementType = PageElementType.ITEM,
                                referenceItemId = null,
                                width = elementData.width ?: 40.0,
                                height = elementData.height ?: 40.0,
                                textContent = elementData.textContent ?: loc?.title,
                                textAlignment = elementData.textAlignment?.let { PageElementAlignment.fromString(it) },
                                hPosition = elementData.hPosition,
                                vPosition = elementData.vPosition,
                                padding = elementData.padding,
                                vspace = elementData.vspace,
                                rightPadding = elementData.rightPadding,
                                fontFamily = loc?.issueYear?.toString() ?: elementData.fontFamily,
                                fontSize = elementData.fontSize,
                                imagePath = loc?.primaryImagePath ?: elementData.imagePath,
                                imageCaption = loc?.faceValue ?: elementData.imageCaption,
                                showBorder = elementData.showBorder,
                                referenceTitle = loc?.title,
                                referenceFaceValue = loc?.faceValue,
                                referenceYear = loc?.issueYear,
                                referenceDate = loc?.issueDate,
                                referenceCountryName = loc?.countryName,
                                referenceImagePath = loc?.primaryImagePath,
                            )
                        }
                    } else {
                        PageElementModel(
                            id = newElementId,
                            pageId = newPageId,
                            sequence = elementData.sequence,
                            elementType = PageElementType.fromString(elementData.elementType),
                            referenceItemId = null,
                            width = elementData.width,
                            height = elementData.height,
                            textContent = elementData.textContent,
                            textAlignment = elementData.textAlignment?.let { PageElementAlignment.fromString(it) },
                            hPosition = elementData.hPosition,
                            vPosition = elementData.vPosition,
                            padding = elementData.padding,
                            vspace = elementData.vspace,
                            rightPadding = elementData.rightPadding,
                            fontFamily = elementData.fontFamily,
                            fontSize = elementData.fontSize,
                            imagePath = elementData.imagePath,
                            imageCaption = elementData.imageCaption,
                            showBorder = elementData.showBorder,
                        )
                    }
                }

            pageSetRepository.savePageElements(newPageId, elementModels)
        }

        if (newCatalogItemsImported > 0 || !bundle.embeddedItems.isNullOrEmpty()) {
            appEventBus.notifyReferenceItemUpdated()
        }

        return PageSetImportResult(
            pageSetId = newPageSetId,
            pageSetName = resolvedPageSetName,
            pageCount = bundle.pages.size,
            itemsLinkedCount = itemsLinkedCount,
            itemsUnlinkedCount = itemsUnlinkedCount,
            newCatalogItemsImported = newCatalogItemsImported,
            errors = errors,
        )
    }

    /**
     * Resolves a non-colliding name by appending `(Imported)`, `(Imported 2)`, etc.
     */
    fun resolveNonCollidingName(
        baseName: String,
        existingNames: Set<String>,
    ): String {
        val trimmed = baseName.trim()
        if (trimmed !in existingNames) return trimmed
        val firstCandidate = "$trimmed (Imported)"
        if (firstCandidate !in existingNames) return firstCandidate
        var index = 2
        while (true) {
            val candidate = "$trimmed (Imported $index)"
            if (candidate !in existingNames) return candidate
            index++
        }
    }

    private suspend fun resolveReferenceItemId(locator: PageItemLocator?): String? {
        if (locator == null) return null
        return resolveByLocalUid(locator)
            ?: resolveBySourceId(locator)
            ?: resolveByCatalogCode(locator)
            ?: resolveByNaturalKey(locator)
    }

    private suspend fun resolveByLocalUid(locator: PageItemLocator): String? {
        if (locator.originalReferenceItemId.isNullOrBlank()) return null
        val existingItem = referenceItemsRepository.getReferenceItemById(locator.originalReferenceItemId).first() ?: return null

        // Prevent accidental cross-database UID collisions from mislinking different collectibles
        if (!locator.dataSourceItemId.isNullOrBlank() && !existingItem.dataSourceItemId.isNullOrBlank()) {
            if (existingItem.dataSourceItemId != locator.dataSourceItemId) return null
        }
        if (!locator.title.isNullOrBlank()) {
            if (!existingItem.displayTitle.trim().equals(locator.title.trim(), ignoreCase = true) &&
                existingItem.title?.trim()?.equals(locator.title.trim(), ignoreCase = true) != true
            ) {
                return null
            }
        }
        return existingItem.id
    }

    private suspend fun resolveBySourceId(locator: PageItemLocator): String? {
        if (locator.dataSourceItemId.isNullOrBlank()) return null
        val sourceIdsToTry =
            listOfNotNull(
                locator.dataSourceId?.ifBlank { null },
                "src_colnect",
                "colnect",
            ).distinct()

        for (sourceId in sourceIdsToTry) {
            val matchedId =
                referenceItemsRepository.getReferenceItemIdBySource(
                    sourceId = sourceId,
                    sourceRef = locator.dataSourceItemId,
                )
            if (matchedId != null) return matchedId
        }
        return null
    }

    private fun resolveByCatalogCode(locator: PageItemLocator): String? {
        return locator.catalogCodes.firstNotNullOfOrNull { codeData ->
            resolveSingleCatalogCode(codeData, locator)
        }
    }

    private fun resolveSingleCatalogCode(
        codeData: CatalogCodeExportData,
        locator: PageItemLocator,
    ): String? {
        if (codeData.codeValue.isBlank()) return null
        val pubCodesToTry =
            listOfNotNull(
                codeData.publisherCode.ifBlank { null },
                codeData.publisherName.ifBlank { null },
            ).distinct()

        for (pubCode in pubCodesToTry) {
            val scopedMatch =
                referenceItemsRepository.getReferenceItemIdByPublisherCode(
                    publisherCode = pubCode,
                    codeValue = codeData.codeValue,
                    countryCode = locator.countryCode,
                    countryName = locator.countryName,
                    categoryCode = locator.categoryCode,
                )
            if (scopedMatch != null) return scopedMatch

            if (locator.countryCode != null || locator.countryName != null || locator.categoryCode != null) {
                val relaxedMatch =
                    referenceItemsRepository.getReferenceItemIdByPublisherCode(
                        publisherCode = pubCode,
                        codeValue = codeData.codeValue,
                        countryCode = null,
                        countryName = null,
                        categoryCode = null,
                    )
                if (relaxedMatch != null) return relaxedMatch
            }
        }
        return null
    }

    private suspend fun resolveByNaturalKey(locator: PageItemLocator): String? {
        if (locator.title.isNullOrBlank()) return null
        val rawFace = locator.rawFaceValue ?: org.edranor.omnix.domain.utils.FractionalMath.extractRawFaceValue(locator.faceValue)
        val faceNum = locator.faceValueNum ?: rawFace?.let { org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(it) }

        // 1. Exact match with country, year, category, and face value
        val exactMatch =
            referenceItemsRepository.getReferenceItemIdByNaturalKey(
                countryCode = locator.countryCode,
                countryName = locator.countryName,
                issueYear = locator.issueYear,
                title = locator.title,
                categoryCode = locator.categoryCode,
                faceValue = rawFace,
                faceValueNum = faceNum,
            )
        if (exactMatch != null) return exactMatch

        // 2. Fallback without year (if local item lacked issue_year)
        if (locator.issueYear != null) {
            val withoutYear =
                referenceItemsRepository.getReferenceItemIdByNaturalKey(
                    countryCode = locator.countryCode,
                    countryName = locator.countryName,
                    issueYear = null,
                    title = locator.title,
                    categoryCode = locator.categoryCode,
                    faceValue = rawFace,
                    faceValueNum = faceNum,
                )
            if (withoutYear != null) return withoutYear
        }

        // 3. Fallback without category
        if (locator.categoryCode != null) {
            val withoutCategory =
                referenceItemsRepository.getReferenceItemIdByNaturalKey(
                    countryCode = locator.countryCode,
                    countryName = locator.countryName,
                    issueYear = locator.issueYear,
                    title = locator.title,
                    categoryCode = null,
                    faceValue = rawFace,
                    faceValueNum = faceNum,
                )
            if (withoutCategory != null) return withoutCategory
        }

        return null
    }

    private fun buildLocatorFromExportItem(exportItem: OmnixExportItem): PageItemLocator {
        val item = exportItem.item
        val catalogCodes =
            item.allCatalogs.map {
                CatalogCodeExportData(
                    publisherCode = it.code,
                    publisherName = it.name,
                    codeValue = it.value,
                )
            }.ifEmpty {
                if (!item.catalogCode.isNullOrBlank()) {
                    listOf(
                        CatalogCodeExportData(
                            publisherCode = item.defaultCatalogName ?: "",
                            publisherName = item.defaultCatalogFullName ?: "",
                            codeValue = item.catalogCode,
                        ),
                    )
                } else {
                    emptyList()
                }
            }

        return PageItemLocator(
            originalReferenceItemId = item.id,
            dataSourceId = item.dataSourceId?.value ?: exportItem.source?.id,
            dataSourceItemId = item.dataSourceItemId,
            catalogCodes = catalogCodes,
            categoryCode = exportItem.exportCategory?.category?.code ?: item.categoryCode,
            categoryName = exportItem.exportCategory?.category?.name ?: item.categoryName,
            countryCode = exportItem.country?.code ?: item.countryCode,
            countryName = exportItem.country?.name ?: item.countryName,
            title = item.title,
            issueYear = item.issueYear,
            issueDate = item.issueDate,
            faceValue = item.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" } ?: item.faceValue,
            rawFaceValue = item.faceValue,
            faceValueNum = item.faceValueNum,
            primaryImagePath = item.primaryImage,
        )
    }
}
