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

import io.ktor.util.date.GMTDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.TemplateEngine
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

private val parametersJson = Json { ignoreUnknownKeys = true }

/**
 * Use case coordinating report aggregation, privacy sanitization, and output rendering.
 *
 * Supports both [ReportExecutionMode.SINGLE_FILE] (HTML, CSV, Markdown, Text) and
 * [ReportExecutionMode.DIRECTORY_BUNDLE] (Astro/Hugo static website generation).
 */
@Suppress("LongParameterList")
class GenerateReportUseCase(
    private val inventoryRepository: InventoryRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val imageRepository: ImageRepository? = null,
    private val pageSetRepository: org.edranor.omnix.feature.reports.domain.repository.PageSetRepository? = null,
    private val templateEngine: TemplateEngine,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * Executes the report and returns the execution result.
     *
     * @param report The report definition to run.
     * @param categoryId Optional category ID filter.
     * @param targetPageSetId Optional target Page Set ID for PAGE_SET reports.
     * @param customParameters Optional parameter overrides.
     * @return [Result] containing [ReportExecutionResult] on success.
     */
    suspend operator fun invoke(
        report: ReportDefinitionModel,
        categoryId: String? = null,
        targetPageSetId: String? = null,
        customParameters: Map<String, Any?> = emptyMap(),
    ): Result<ReportExecutionResult> =
        withContext(dispatcher) {
            runCatching {
                val effectiveParams = resolveEffectiveParameters(report, customParameters)
                val redactFinancials = effectiveParams["redact_financials"] as? Boolean ?: false
                val redactLocations = effectiveParams["redact_locations"] as? Boolean ?: false
                val redactCertNumbers = effectiveParams["redact_cert_numbers"] as? Boolean ?: false
                val redactPrivateNotes = effectiveParams["redact_private_notes"] as? Boolean ?: false

                val effectiveCategory = categoryId ?: report.categoryId
                val (query, sortQuery) = resolveQueryAndSort(report)

                val items =
                    fetchReportItems(
                        report = report,
                        effectiveCategory = effectiveCategory,
                        query = query,
                        sortQuery = sortQuery,
                        redactFinancials = redactFinancials,
                        redactLocations = redactLocations,
                        redactCertNumbers = redactCertNumbers,
                        redactPrivateNotes = redactPrivateNotes,
                    )

                val (currencyCode, currencySymbol) = resolveCurrency()
                val summary = computeSummary(items, redactFinancials)

                val now = GMTDate()
                val monthNum = (now.month.ordinal + 1).toString().padStart(2, '0')
                val dayNum = now.dayOfMonth.toString().padStart(2, '0')
                val hourNum = now.hours.toString().padStart(2, '0')
                val minNum = now.minutes.toString().padStart(2, '0')
                val secNum = now.seconds.toString().padStart(2, '0')
                val timestampStr = "${now.year}${monthNum}${dayNum}_${hourNum}${minNum}$secNum"
                val humanTimestamp = "${now.year}-$monthNum-$dayNum $hourNum:$minNum"

                val reportContext =
                    mapOf(
                        "id" to report.id,
                        "name" to report.name,
                        "description" to (report.description ?: ""),
                        "type" to report.reportType.name,
                        "format" to report.outputFormat.name,
                        "executionMode" to report.executionMode.name,
                        "generatedAt" to humanTimestamp,
                    )

                val currencyContext =
                    mapOf(
                        "code" to currencyCode,
                        "symbol" to currencySymbol,
                    )

                val extraContext = mutableMapOf<String, Any?>()
                if (report.reportType == ReportType.PAGE_SET) {
                    extraContext.putAll(buildPageSetContext(targetPageSetId))
                }

                when (report.executionMode) {
                    ReportExecutionMode.SINGLE_FILE ->
                        renderSingleFileReport(
                            report = report,
                            items = items,
                            summary = summary,
                            effectiveParams = effectiveParams,
                            reportContext = reportContext,
                            currencyContext = currencyContext,
                            extraContext = extraContext,
                            timestampStr = timestampStr,
                            humanTimestamp = humanTimestamp,
                        )

                    ReportExecutionMode.DIRECTORY_BUNDLE ->
                        renderDirectoryBundleReport(
                            report = report,
                            items = items,
                            summary = summary,
                            effectiveParams = effectiveParams,
                            reportContext = reportContext,
                            currencyContext = currencyContext,
                            currencyCode = currencyCode,
                            redactFinancials = redactFinancials,
                            redactLocations = redactLocations,
                            timestampStr = timestampStr,
                            humanTimestamp = humanTimestamp,
                        )
                }
            }
        }

    private suspend fun fetchReportItems(
        report: ReportDefinitionModel,
        effectiveCategory: String?,
        query: String,
        sortQuery: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
    ): List<MutableMap<String, Any?>> {
        val rawInventoryItems =
            inventoryRepository.searchInventoryItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = sortQuery,
            )

        if (rawInventoryItems.isNotEmpty()) {
            return rawInventoryItems.map { details ->
                mapInventoryItemToContext(
                    details = details,
                    defaultCategoryName = report.categoryName,
                    redactFinancials = redactFinancials,
                    redactLocations = redactLocations,
                    redactCertNumbers = redactCertNumbers,
                    redactPrivateNotes = redactPrivateNotes,
                )
            }
        }

        val refItems =
            referenceItemsRepository.searchReferenceItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = sortQuery,
            ).firstOrNull() ?: emptyList()

        return refItems.map { ref -> mapReferenceItemToContext(ref, report.categoryName) }
    }

    private fun mapReferenceItemToContext(
        ref: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
        defaultCategoryName: String?,
    ): MutableMap<String, Any?> =
        mutableMapOf(
            "id" to ref.id,
            "referenceId" to ref.id,
            "catalogCode" to (ref.catalogCode ?: ref.allCatalogs.firstOrNull()?.value ?: ""),
            "title" to ref.title,
            "categoryName" to (ref.categoryName ?: defaultCategoryName ?: ""),
            "countryName" to (ref.countryName ?: ""),
            "issueYear" to (ref.issueYear?.toString() ?: ""),
            "status" to "CATALOG",
            "conditionCode" to "",
            "conditionName" to "",
            "locationName" to "",
            "quantity" to 1,
            "purchasePrice" to null,
            "currentValue" to null,
            "costAdditional" to null,
            "unrealizedGainLoss" to null,
            "soldPrice" to null,
            "realizedGainLoss" to null,
            "acquisitionDate" to null,
            "acquiredFrom" to null,
            "certService" to null,
            "certNumber" to null,
            "certGrade" to null,
            "imageHash" to ref.primaryImage,
            "imagePath" to "",
            "details" to ref.details,
        )

    private fun renderSingleFileReport(
        report: ReportDefinitionModel,
        items: List<MutableMap<String, Any?>>,
        summary: Map<String, Any?>,
        effectiveParams: Map<String, Any?>,
        reportContext: Map<String, Any?>,
        currencyContext: Map<String, Any?>,
        extraContext: Map<String, Any?>,
        timestampStr: String,
        humanTimestamp: String,
    ): ReportExecutionResult {
        val reportsDir = externalToolsLauncher.getGeneratedReportsDir()
        val safeName = report.name.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifBlank { "report" }

        val fullContext: MutableMap<String, Any?> =
            mutableMapOf(
                "report" to reportContext,
                "currency" to currencyContext,
                "summary" to summary,
                "items" to items,
                "parameters" to effectiveParams,
            )
        fullContext.putAll(extraContext)

        val rendered = templateEngine.render(report.templateContent, fullContext)
        if (rendered.startsWith("Error rendering template:")) {
            error(rendered.lines().first())
        }
        val filename = "${safeName}_$timestampStr${report.outputFormat.extension}"
        val written = externalToolsLauncher.writeTextFile(reportsDir, filename, rendered)

        val fullPath =
            if (written) {
                if (reportsDir.endsWith("/") || reportsDir.endsWith("\\")) {
                    "$reportsDir$filename"
                } else {
                    "$reportsDir/$filename"
                }
            } else {
                null
            }

        return ReportExecutionResult(
            report = report,
            renderedContent = rendered,
            outputFormat = report.outputFormat,
            executionMode = report.executionMode,
            generatedFilePath = fullPath,
            generatedDirectoryPath = null,
            itemCount = items.size,
            generatedAt = humanTimestamp,
        )
    }

    private suspend fun renderDirectoryBundleReport(
        report: ReportDefinitionModel,
        items: List<MutableMap<String, Any?>>,
        summary: Map<String, Any?>,
        effectiveParams: Map<String, Any?>,
        reportContext: Map<String, Any?>,
        currencyContext: Map<String, Any?>,
        currencyCode: String,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        timestampStr: String,
        humanTimestamp: String,
    ): ReportExecutionResult {
        val reportsDir = externalToolsLauncher.getGeneratedReportsDir()
        val safeName = report.name.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifBlank { "report" }
        val bundleDirName = "${safeName}_$timestampStr"
        val bundleDirPath =
            if (reportsDir.endsWith("/") || reportsDir.endsWith("\\")) {
                "$reportsDir$bundleDirName"
            } else {
                "$reportsDir/$bundleDirName"
            }

        val exportedImageCount = exportBundleImages(items, bundleDirPath)

        for (item in items) {
            val itemContext =
                mapOf(
                    "item" to item,
                    "report" to reportContext,
                    "currency" to currencyContext,
                    "parameters" to effectiveParams,
                )
            val itemMarkdown = templateEngine.render(report.templateContent, itemContext)
            if (itemMarkdown.startsWith("Error rendering template:")) {
                error(itemMarkdown.lines().first())
            }
            val itemId = (item["id"] as? String)?.replace(Regex("[^a-zA-Z0-9_-]"), "_") ?: "item"
            externalToolsLauncher.writeTextFile(
                directoryPath = "$bundleDirPath/content/items",
                filename = "$itemId.md",
                content = itemMarkdown,
            )
        }

        val manifest =
            buildJsonObject {
                put("name", report.name)
                put("description", report.description ?: "")
                put("generatedAt", humanTimestamp)
                put("totalItems", items.size)
                put("totalQuantity", summary["totalQuantity"] as? Int ?: 0)
                put("currency", currencyCode)
                put("redactedFinancials", redactFinancials)
                put("redactedLocations", redactLocations)
                put("exportedImages", exportedImageCount)
            }.toString()

        externalToolsLauncher.writeTextFile(
            directoryPath = "$bundleDirPath/content",
            filename = "site_manifest.json",
            content = manifest,
        )

        val readme =
            """
            # ${report.name} - Static Website Bundle
            Generated by Omnix on $humanTimestamp.

            ## Content Directory Structure
            - `content/items/*.md`: Individual markdown item articles with YAML frontmatter.
            - `content/site_manifest.json`: Collection manifest and aggregated statistics.
            - `public/images/items/`: High-resolution collectible photography assets.

            ## Deployment with Astro or Hugo
            Copy `content/` and `public/` directly into your Astro or Hugo project root.
            """.trimIndent()

        externalToolsLauncher.writeTextFile(
            directoryPath = bundleDirPath,
            filename = "README.md",
            content = readme,
        )

        val summaryText =
            "Static Site Bundle exported successfully.\n" +
                "Directory: $bundleDirPath\n" +
                "Items Exported: ${items.size}\n" +
                "Images Exported: $exportedImageCount\n" +
                "Structure: content/items/*.md, content/site_manifest.json, public/images/items/"

        return ReportExecutionResult(
            report = report,
            renderedContent = summaryText,
            outputFormat = report.outputFormat,
            executionMode = report.executionMode,
            generatedFilePath = null,
            generatedDirectoryPath = bundleDirPath,
            itemCount = items.size,
            generatedAt = humanTimestamp,
        )
    }

    private suspend fun exportBundleImages(
        items: List<MutableMap<String, Any?>>,
        bundleDirPath: String,
    ): Int {
        var count = 0
        for (item in items) {
            val hash = item["imageHash"] as? String
            if (!hash.isNullOrBlank() && imageRepository != null) {
                val blob = imageRepository.getImageBlob(hash)
                if (blob != null) {
                    val imgFilename = "$hash.jpg"
                    externalToolsLauncher.writeBinaryFile(
                        directoryPath = "$bundleDirPath/public/images/items",
                        filename = imgFilename,
                        content = blob,
                    )
                    item["imagePath"] = "/images/items/$imgFilename"
                    count++
                }
            }
        }
        return count
    }

    private fun resolveEffectiveParameters(
        report: ReportDefinitionModel,
        customParameters: Map<String, Any?>,
    ): Map<String, Any?> {
        val defaultRedact = report.reportType == ReportType.CATALOG || report.executionMode == ReportExecutionMode.DIRECTORY_BUNDLE
        val parsedSchema =
            try {
                if (report.parametersSchema.isNotBlank()) {
                    val elem = parametersJson.parseToJsonElement(report.parametersSchema)
                    if (elem is JsonObject) {
                        elem.mapValues { (_, v) -> v.jsonPrimitive.booleanOrNull }
                    } else {
                        emptyMap()
                    }
                } else {
                    emptyMap()
                }
            } catch (_: Exception) {
                emptyMap()
            }

        return mapOf(
            "redact_financials" to (
                customParameters["redact_financials"] as? Boolean
                    ?: parsedSchema["redact_financials"]
                    ?: defaultRedact
            ),
            "redact_locations" to (
                customParameters["redact_locations"] as? Boolean
                    ?: parsedSchema["redact_locations"]
                    ?: defaultRedact
            ),
            "redact_cert_numbers" to (
                customParameters["redact_cert_numbers"] as? Boolean
                    ?: parsedSchema["redact_cert_numbers"]
                    ?: defaultRedact
            ),
            "redact_private_notes" to (
                customParameters["redact_private_notes"] as? Boolean
                    ?: parsedSchema["redact_private_notes"]
                    ?: defaultRedact
            ),
        ) + customParameters
    }

    private suspend fun buildPageSetContext(targetPageSetId: String?): Map<String, Any?> {
        if (targetPageSetId == null) error("PAGE_SET report requires targetPageSetId")
        val pageSetRepo = pageSetRepository ?: error("PageSetRepository not provided")
        val pageSet = pageSetRepo.getPageSetById(targetPageSetId) ?: error("PageSet not found")
        val rawPages = pageSetRepo.getPagesForPageSet(targetPageSetId)
        val reportsDir = externalToolsLauncher.getGeneratedReportsDir()

        val pagesWithElements =
            rawPages.map { page ->
                val elements = pageSetRepo.getElementsForPage(page.id)
                val resolvedElements =
                    PageImageResolver.resolveImageElements(
                        elements = elements,
                        targetDir = reportsDir,
                        imageRepository = imageRepository,
                        externalToolsLauncher = externalToolsLauncher,
                    )
                mapOf(
                    "id" to page.id,
                    "title" to page.name,
                    "elements" to
                        resolvedElements.map { elem ->
                            mapOf(
                                "id" to elem.id,
                                "type" to elem.elementType.name,
                                "text" to elem.textContent,
                                "item" to
                                    if (elem.elementType == PageElementType.ITEM) {
                                        mapOf(
                                            "title" to (elem.referenceTitle ?: ""),
                                            "countryName" to (elem.referenceCountryName ?: ""),
                                            "issueYear" to (elem.referenceYear?.toString() ?: ""),
                                            "catalogCode" to "",
                                            "imagePath" to elem.imagePath,
                                        )
                                    } else {
                                        null
                                    },
                            )
                        },
                )
            }
        return mapOf("page_set" to mapOf("id" to pageSet.id, "name" to pageSet.name), "pages" to pagesWithElements)
    }

    private suspend fun resolveQueryAndSort(report: ReportDefinitionModel): Pair<String, String?> {
        if (!report.queryOverride.isNullOrBlank()) {
            return Pair(report.queryOverride, null)
        }
        if (!report.datasetId.isNullOrBlank() && savedDatasetsRepository != null) {
            val datasets = savedDatasetsRepository.getAllSavedDatasetViews().firstOrNull()
            val match = datasets?.find { it.id == report.datasetId }
            if (match != null) {
                return Pair(match.queryString, match.sortQuery)
            }
        }
        val defaultSort =
            when (report.id) {
                "sys_rep_location_audit" -> "location ASC, catalog_code ASC"
                "sys_rep_wantlist" -> "country ASC, catalog_code ASC"
                else -> null
            }
        val defaultQuery =
            when {
                report.id == "sys_rep_wantlist" || report.reportType == ReportType.WANTLIST -> "status = WANTED"
                else -> ""
            }
        return Pair(defaultQuery, defaultSort)
    }

    private fun mapInventoryItemToContext(
        details: InventoryItemDetailsModel,
        defaultCategoryName: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
    ): MutableMap<String, Any?> {
        val inv = details.inventoryItem
        val ref = details.referenceItem
        val baseDetails = ref?.details ?: emptyMap()
        val combinedDetails = if (redactPrivateNotes) baseDetails else baseDetails + details.inventoryCustomAttributes

        val result =
            mutableMapOf<String, Any?>(
                "id" to inv.id,
                "referenceId" to (inv.referenceItemId ?: ""),
                "catalogCode" to (ref?.catalogCode ?: ref?.allCatalogs?.firstOrNull()?.value ?: ""),
                "title" to (ref?.title ?: "Item ${inv.id}"),
                "categoryName" to (ref?.categoryName ?: defaultCategoryName ?: ""),
                "countryName" to (ref?.countryName ?: ""),
                "issueYear" to (ref?.issueYear?.toString() ?: ""),
                "status" to inv.status.name,
                "conditionCode" to (details.conditionCode ?: inv.conditionCode ?: ""),
                "conditionName" to (details.conditionName ?: inv.conditionName ?: ""),
                "locationName" to if (redactLocations) "" else (details.locationSummaries ?: ""),
                "quantity" to (details.inventoryQuantity ?: 1),
                "acquisitionDate" to (inv.acquisitionDate ?: ""),
                "imageHash" to (inv.inventoryImage ?: ref?.primaryImage),
                "imagePath" to "",
                "details" to combinedDetails,
            )

        result.putAll(extractFinancialDetails(details, redactFinancials))
        result.putAll(extractCertificationDetails(inv, redactCertNumbers))
        return result
    }

    private fun extractFinancialDetails(
        details: InventoryItemDetailsModel,
        redactFinancials: Boolean,
    ): Map<String, Any?> =
        if (redactFinancials) {
            mapOf(
                "purchasePrice" to null,
                "currentValue" to null,
                "costAdditional" to null,
                "unrealizedGainLoss" to null,
                "soldPrice" to null,
                "realizedGainLoss" to null,
                "acquiredFrom" to null,
            )
        } else {
            val inv = details.inventoryItem
            mapOf(
                "purchasePrice" to details.purchasePrice,
                "currentValue" to details.currentValue,
                "costAdditional" to inv.financialDetails?.costAdditional,
                "unrealizedGainLoss" to details.unrealizedGainLoss,
                "soldPrice" to details.soldPrice,
                "realizedGainLoss" to details.realizedGainLoss,
                "acquiredFrom" to (inv.acquiredFrom ?: ""),
            )
        }

    private fun extractCertificationDetails(
        inv: org.edranor.omnix.feature.inventory.domain.InventoryItemModel,
        redactCertNumbers: Boolean,
    ): Map<String, String?> {
        val cert = inv.certification
        val certNum = if (redactCertNumbers) null else cert?.certNumber
        return mapOf(
            "certService" to (cert?.service ?: ""),
            "certNumber" to certNum,
            "certGrade" to (cert?.grade ?: ""),
        )
    }

    private suspend fun resolveCurrency(): Pair<String, String> {
        var code = "USD"
        var symbol = "$"
        val currencies = currenciesRepository?.getAllCurrencies()?.firstOrNull()
        val base = currencies?.firstOrNull { it.isBase } ?: currencies?.firstOrNull()
        if (base != null) {
            code = base.code
            symbol = base.symbol ?: base.code
        }
        return Pair(code, symbol)
    }

    private fun computeSummary(
        items: List<Map<String, Any?>>,
        redactFinancials: Boolean,
    ): Map<String, Any?> {
        val totalItems = items.size
        val totalQuantity = items.sumOf { (it["quantity"] as? Number)?.toInt() ?: 1 }
        val totalPurchaseCost = if (redactFinancials) 0.0 else items.sumOf { (it["purchasePrice"] as? Number)?.toDouble() ?: 0.0 }
        val totalCurrentValue = if (redactFinancials) 0.0 else items.sumOf { (it["currentValue"] as? Number)?.toDouble() ?: 0.0 }
        val totalUnrealizedGain = if (redactFinancials) 0.0 else (totalCurrentValue - totalPurchaseCost)
        val totalSoldPrice = if (redactFinancials) 0.0 else items.sumOf { (it["soldPrice"] as? Number)?.toDouble() ?: 0.0 }
        val totalRealizedGain = if (redactFinancials) 0.0 else items.sumOf { (it["realizedGainLoss"] as? Number)?.toDouble() ?: 0.0 }
        val ownedCount = items.count { it["status"] == "OWNED" }
        val wantedCount = items.count { it["status"] == "WANTED" }
        val soldCount = items.count { it["status"] == "SOLD" }

        return mapOf(
            "totalItems" to totalItems,
            "totalQuantity" to totalQuantity,
            "totalPurchaseCost" to totalPurchaseCost,
            "totalCurrentValue" to totalCurrentValue,
            "totalUnrealizedGain" to totalUnrealizedGain,
            "totalSoldPrice" to totalSoldPrice,
            "totalRealizedGain" to totalRealizedGain,
            "ownedCount" to ownedCount,
            "wantedCount" to wantedCount,
            "soldCount" to soldCount,
        )
    }
}
