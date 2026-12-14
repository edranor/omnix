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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.utils.AlphanumericComparator
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.core.utils.generateSvg
import org.edranor.omnix.core.utils.withDualCaseAliases
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessEvaluator
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAstBuilder
import org.edranor.omnix.feature.reports.domain.dsl.emitters.CsvReportEmitter
import org.edranor.omnix.feature.reports.domain.dsl.emitters.DirectPdfReportEmitter
import org.edranor.omnix.feature.reports.domain.dsl.emitters.HtmlReportEmitter
import org.edranor.omnix.feature.reports.domain.dsl.emitters.JsonReportEmitter
import org.edranor.omnix.feature.reports.domain.dsl.emitters.MarkdownReportEmitter
import org.edranor.omnix.feature.reports.domain.dsl.emitters.TextReportEmitter
import kotlin.coroutines.coroutineContext
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt

private val parametersJson = AppJson

/**
 * Use case coordinating report aggregation, privacy sanitization, and output rendering.
 *
 * Supports both [ReportExecutionMode.SINGLE_FILE] (PDF, HTML, CSV, Markdown, Text, Frameworks) and
 * [ReportExecutionMode.DIRECTORY_BUNDLE] (Astro/Hugo static website generation).
 */
@Suppress("LongParameterList", "LargeClass")
open class GenerateReportUseCase(
    private val inventoryRepository: InventoryRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val imageRepository: ImageRepository? = null,
    private val pageSetRepository: org.edranor.omnix.feature.reports.domain.repository.PageSetRepository? = null,
    private val collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository? = null,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val customToolsManager: org.edranor.omnix.core.domain.tools.CustomToolsManager? = null,
    private val bundledPluginsManager: org.edranor.omnix.core.domain.tools.BundledPluginsManager? = null,
    private val eventBus: OmnixEventBus? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    private val databaseSettingsRepository: org.edranor.omnix.domain.repository.DatabaseSettingsRepository? = null,
    private val valuationRepository: org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository? = null,
    private val publishersRepository: org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository? = null,
    private val categoriesRepository: org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository? = null,
    private val countriesRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository? = null,
    private val conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository? = null,
) {
    internal data class ReportValuationContext(
        val replacementSettings: org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings,
        val baselinesByRefId: Map<String, List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel>> = emptyMap(),
        val ratesToBase: Map<String, Double> = emptyMap(),
        val publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel> = emptyList(),
        val categories: List<org.edranor.omnix.feature.referencedata.domain.CategoryModel> = emptyList(),
        val countryDefaultCatalogs: List<org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog> = emptyList(),
        val conditionMultipliersById: Map<Long, Double> = emptyMap(),
        val conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel> = emptyMap(),
        val valuationRules: List<org.edranor.omnix.feature.valuation.domain.ValuationRuleModel> = emptyList(),
        val compsByRefId: Map<String, List<org.edranor.omnix.feature.valuation.domain.MarketCompModel>> = emptyMap(),
        val todayIso: String? = null,
        val baseCurrency: String = "USD",
    )

    private fun loadReplacementSettings(): org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.load(
            databaseSettingsRepository,
            settingsRepository,
        )

    private suspend fun loadReportValuationContext(): ReportValuationContext {
        val replacementSettings = loadReplacementSettings()
        val baselinesByRefId =
            valuationRepository
                ?.getAllCatalogBaselines()
                ?.firstOrNull()
                .orEmpty()
                .groupBy { it.referenceItemId }
        val valuationRules =
            valuationRepository
                ?.getAllValuationRules()
                ?.firstOrNull()
                .orEmpty()
        val compsByRefId =
            valuationRepository
                ?.getAllMarketComps()
                ?.firstOrNull()
                .orEmpty()
                .groupBy { it.referenceItemId }
        val todayIso = valuationRepository?.getCurrentUtcDate()
        val allCurrencies = currenciesRepository?.getAllCurrencies()?.firstOrNull().orEmpty()
        val ratesToBase = allCurrencies.associate { it.code.uppercase() to it.rateToBase }
        val baseCurrency = allCurrencies.firstOrNull { it.isBase }?.code ?: "USD"
        val allPublishers = publishersRepository?.getAllPublishers()?.firstOrNull().orEmpty()
        val pricingPublishers = allPublishers.filter { it.isPricingCatalog }.ifEmpty { allPublishers }
        val categories = categoriesRepository?.getAllCategories()?.firstOrNull().orEmpty()
        val countryDefaults = countriesRepository?.getAllCountryDefaultCatalogs().orEmpty()
        val conditionsList = conditionsRepository?.getAllConditions()?.firstOrNull().orEmpty()
        val conditionMultipliers = conditionsList.associate { it.id to it.valueMultiplier }
        val conditionsById = conditionsList.associateBy { it.id }
        return ReportValuationContext(
            replacementSettings = replacementSettings,
            baselinesByRefId = baselinesByRefId,
            ratesToBase = ratesToBase,
            publishers = pricingPublishers,
            categories = categories,
            countryDefaultCatalogs = countryDefaults,
            conditionMultipliersById = conditionMultipliers,
            conditionsById = conditionsById,
            valuationRules = valuationRules,
            compsByRefId = compsByRefId,
            todayIso = todayIso,
            baseCurrency = baseCurrency,
        )
    }

    companion object {
        const val GLOBAL_LARGE_THRESHOLD = 100
        const val LARGE_REPORT_THRESHOLD = 500
    }

    /**
     * Checks if a report matches large execution scope or item thresholds that should warrant confirmation.
     */
    open fun isLargeReport(
        targetType: ReportTargetType,
        itemCount: Int,
    ): Boolean = isLargeReport(targetType, itemCount, targetSetId = "explicit_set")

    /**
     * Checks if a report matches large execution scope or item thresholds that should warrant confirmation,
     * taking into account whether a specific target set is selected for SET reports, as well as optional
     * user-configured threshold and warning enablement settings.
     */
    open fun isLargeReport(
        targetType: ReportTargetType,
        itemCount: Int,
        targetSetId: String?,
        customThreshold: Int? = null,
        warningEnabled: Boolean = true,
    ): Boolean {
        if (!warningEnabled) return false
        val threshold = customThreshold ?: LARGE_REPORT_THRESHOLD
        val wideThreshold = minOf(threshold, maxOf(50, threshold / 5))
        val isWideScope =
            targetType == ReportTargetType.GLOBAL ||
                targetType == ReportTargetType.ALL_SETS ||
                (targetType == ReportTargetType.SET && targetSetId.isNullOrBlank())
        return (isWideScope && itemCount >= wideThreshold) ||
            (itemCount >= threshold)
    }

    /**
     * Estimates the number of items that will be evaluated or rendered by the given report configuration.
     */
    open suspend fun countReportItems(
        report: ReportDefinitionModel,
        categoryId: String? = null,
        targetPageSetId: String? = null,
        datasetIdOverride: String? = null,
        targetTypeOverride: ReportTargetType? = null,
        targetSetIdOverride: String? = null,
        sortQueryOverride: String? = null,
    ): Int =
        withContext(dispatcher) {
            val effectiveCategory = categoryId ?: report.categoryId
            val effectiveTargetType = targetTypeOverride ?: report.targetType
            val effectiveTargetSetId = targetSetIdOverride ?: report.targetSetId
            val (query, _) = resolveQueryAndSort(report, datasetIdOverride, sortQueryOverride)

            when (effectiveTargetType) {
                ReportTargetType.GLOBAL -> {
                    if (report.id == "sys_rep_completion_checklist" || report.code == "COMPLETION_CHECKLIST") {
                        val refCount = referenceItemsRepository.searchReferenceItemsCount(query, effectiveCategory).firstOrNull()?.toInt() ?: 0
                        if (refCount > 0) {
                            refCount
                        } else {
                            inventoryRepository.searchInventoryItemsCount(query, effectiveCategory).toInt()
                        }
                    } else {
                        val invCount = inventoryRepository.searchInventoryItemsCount(query, effectiveCategory).toInt()
                        if (invCount > 0) {
                            invCount
                        } else if (report.reportType == ReportType.CATALOG || report.id == "sys_rep_stock_book_labels") {
                            referenceItemsRepository.searchReferenceItemsCount(query, effectiveCategory).firstOrNull()?.toInt() ?: 0
                        } else {
                            0
                        }
                    }
                }
                ReportTargetType.SET -> {
                    if (effectiveTargetSetId.isNullOrBlank()) {
                        if (report.id == "sys_rep_completion_checklist" || report.code == "COMPLETION_CHECKLIST") {
                            val refCount = referenceItemsRepository.searchReferenceItemsCount(query, effectiveCategory).firstOrNull()?.toInt() ?: 0
                            if (refCount > 0) {
                                refCount
                            } else {
                                inventoryRepository.searchInventoryItemsCount(query, effectiveCategory).toInt()
                            }
                        } else {
                            inventoryRepository.searchInventoryItemsCount(query, effectiveCategory).toInt()
                        }
                    } else {
                        val (setItems, _) =
                            fetchSetReportItems(
                                report = report,
                                targetSetId = effectiveTargetSetId,
                                effectiveCategory = effectiveCategory,
                                query = query,
                                sortQuery = null,
                                redactFinancials = false,
                                redactLocations = false,
                                redactCertNumbers = false,
                                redactPrivateNotes = false,
                            )
                        setItems.size
                    }
                }
                ReportTargetType.ALL_SETS -> {
                    val (allSetsItems, _) =
                        fetchAllSetsReportItems(
                            report = report,
                            effectiveCategory = effectiveCategory,
                            query = query,
                            sortQuery = null,
                            redactFinancials = false,
                            redactLocations = false,
                            redactCertNumbers = false,
                            redactPrivateNotes = false,
                        )
                    allSetsItems.size
                }
                ReportTargetType.PAGE_SET -> {
                    val pageSetId = targetPageSetId ?: report.targetPageSetId
                    if (pageSetId.isNullOrBlank()) {
                        0
                    } else {
                        val ctx = buildPageSetContext(pageSetId)
                        val pages = ctx["pages"] as? List<*> ?: emptyList<Any>()
                        var elementCount = 0
                        for (p in pages) {
                            val pageMap = p as? Map<*, *> ?: continue
                            val elements = pageMap["elements"] as? List<*> ?: emptyList<Any>()
                            elementCount += elements.size
                        }
                        elementCount
                    }
                }
            }
        }

    /**
     * Executes the report and returns the execution result.
     *
     * @param report The report definition to run.
     * @param categoryId Optional category ID filter.
     * @param targetPageSetId Optional target Page Set ID for PAGE_SET reports.
     * @param customParameters Optional parameter overrides.
     * @param datasetIdOverride Optional dataset ID override to use instead of template dataset.
     * @param triggerCompletionHooksOverride Optional boolean override to enable or disable completion lifecycle hooks.
     * @param targetTypeOverride Optional scope/target type override (GLOBAL, SET, ALL_SETS, PAGE_SET).
     * @param targetSetIdOverride Optional target set ID override for SET reports.
     * @param sortQueryOverride Optional runtime sort clause override.
     * @param pluginIdOverride Optional plugin tool ID override for PLUGIN output format.
     * @return [Result] containing [ReportExecutionResult] on success.
     */
    @Suppress("LongMethod", "ComplexMethod")
    open suspend operator fun invoke(
        report: ReportDefinitionModel,
        categoryId: String? = null,
        targetPageSetId: String? = null,
        customParameters: Map<String, Any?> = emptyMap(),
        datasetIdOverride: String? = null,
        triggerCompletionHooksOverride: Boolean? = null,
        targetTypeOverride: ReportTargetType? = null,
        targetSetIdOverride: String? = null,
        sortQueryOverride: String? = null,
        pluginIdOverride: String? = null,
    ): Result<ReportExecutionResult> =
        withContext(dispatcher) {
            try {
                coroutineContext.ensureActive()
                val effectiveReport =
                    if ((report.templateContent.isBlank() || report.templateContent == BuiltInReports.PLACEHOLDER_TEMPLATE) && report.isSystem) {
                        val filename = BuiltInReports.getTemplateFilename(report.id)
                        if (filename != null) {
                            report.copy(templateContent = BuiltInReports.loadReportTemplate(filename))
                        } else {
                            report
                        }
                    } else {
                        report
                    }

                val effectiveParams = resolveEffectiveParameters(effectiveReport, customParameters)
                val redactFinancials = effectiveParams["redact_financials"] as? Boolean ?: false
                val redactLocations = effectiveParams["redact_locations"] as? Boolean ?: false
                val redactCertNumbers = effectiveParams["redact_cert_numbers"] as? Boolean ?: false
                val redactPrivateNotes = effectiveParams["redact_private_notes"] as? Boolean ?: false

                val effectiveCategory = categoryId ?: effectiveReport.categoryId
                val effectiveTargetType = targetTypeOverride ?: effectiveReport.targetType
                val effectiveTargetSetId = targetSetIdOverride ?: effectiveReport.targetSetId
                val effectiveTargetPageSetId = targetPageSetId ?: effectiveReport.targetPageSetId

                val (query, effectiveSortQuery) = resolveQueryAndSort(effectiveReport, datasetIdOverride, sortQueryOverride)

                val extraContext = mutableMapOf<String, Any?>()

                val items =
                    when (effectiveTargetType) {
                        ReportTargetType.PAGE_SET -> {
                            extraContext.putAll(buildPageSetContext(effectiveTargetPageSetId))
                            fetchReportItems(
                                report = effectiveReport,
                                effectiveCategory = effectiveCategory,
                                query = query,
                                sortQuery = effectiveSortQuery,
                                redactFinancials = redactFinancials,
                                redactLocations = redactLocations,
                                redactCertNumbers = redactCertNumbers,
                                redactPrivateNotes = redactPrivateNotes,
                            )
                        }
                        ReportTargetType.SET -> {
                            val (setItems, setCtx) =
                                fetchSetReportItems(
                                    report = effectiveReport,
                                    targetSetId = effectiveTargetSetId,
                                    effectiveCategory = effectiveCategory,
                                    query = query,
                                    sortQuery = effectiveSortQuery,
                                    redactFinancials = redactFinancials,
                                    redactLocations = redactLocations,
                                    redactCertNumbers = redactCertNumbers,
                                    redactPrivateNotes = redactPrivateNotes,
                                )
                            if (setCtx != null) {
                                extraContext["set"] = setCtx
                            }
                            setItems
                        }
                        ReportTargetType.ALL_SETS -> {
                            val (allSetsItems, setsCtx) =
                                fetchAllSetsReportItems(
                                    report = effectiveReport,
                                    effectiveCategory = effectiveCategory,
                                    query = query,
                                    sortQuery = effectiveSortQuery,
                                    redactFinancials = redactFinancials,
                                    redactLocations = redactLocations,
                                    redactCertNumbers = redactCertNumbers,
                                    redactPrivateNotes = redactPrivateNotes,
                                )
                            extraContext["sets"] = setsCtx
                            allSetsItems
                        }
                        ReportTargetType.GLOBAL -> {
                            fetchReportItems(
                                report = effectiveReport,
                                effectiveCategory = effectiveCategory,
                                query = query,
                                sortQuery = effectiveSortQuery,
                                redactFinancials = redactFinancials,
                                redactLocations = redactLocations,
                                redactCertNumbers = redactCertNumbers,
                                redactPrivateNotes = redactPrivateNotes,
                            )
                        }
                    }

                if (effectiveReport.executionMode == ReportExecutionMode.SINGLE_FILE && effectiveReport.outputFormat == ReportOutputFormat.HTML) {
                    resolveSingleFileImages(items)
                }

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
                        "id" to effectiveReport.id,
                        "name" to effectiveReport.name,
                        "description" to (effectiveReport.description ?: ""),
                        "type" to effectiveReport.reportType.name,
                        "format" to effectiveReport.outputFormat.name,
                        "executionMode" to effectiveReport.executionMode.name,
                        "targetType" to effectiveTargetType.name,
                        "generatedAt" to humanTimestamp,
                    ).withDualCaseAliases()

                val currencyContext =
                    mapOf(
                        "code" to currencyCode,
                        "symbol" to currencySymbol,
                    )

                if (effectiveReport.id == "sys_rep_stock_book_labels" ||
                    effectiveReport.templateContent.contains("stock_book_strip") ||
                    effectiveReport.templateContent.contains("stockBookRows")
                ) {
                    extraContext["stockBookRows"] = prepareStockBookRows(items, effectiveParams)
                }

                coroutineContext.ensureActive()
                val execResult =
                    when (effectiveReport.executionMode) {
                        ReportExecutionMode.SINGLE_FILE ->
                            renderSingleFileReport(
                                report = effectiveReport,
                                items = items,
                                summary = summary,
                                effectiveParams = effectiveParams,
                                reportContext = reportContext,
                                currencyContext = currencyContext,
                                extraContext = extraContext,
                                timestampStr = timestampStr,
                                humanTimestamp = humanTimestamp,
                                pluginIdOverride = pluginIdOverride,
                            )

                        ReportExecutionMode.DIRECTORY_BUNDLE ->
                            renderDirectoryBundleReport(
                                report = effectiveReport,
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

                val shouldTriggerHooks = triggerCompletionHooksOverride ?: report.triggerCompletionHooks
                if (shouldTriggerHooks) {
                    val outputPath = execResult.generatedFilePath ?: execResult.generatedDirectoryPath ?: ""
                    eventBus?.emit(
                        OmnixEvent.ReportCompleted(
                            reportId = report.id,
                            outputPath = outputPath,
                            success = true,
                        ),
                    )
                }
                Result.success(execResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val shouldTriggerHooks = triggerCompletionHooksOverride ?: report.triggerCompletionHooks
                if (shouldTriggerHooks) {
                    eventBus?.emit(
                        OmnixEvent.ReportCompleted(
                            reportId = report.id,
                            outputPath = "",
                            success = false,
                            errorMessage = e.message,
                        ),
                    )
                }
                Result.failure(e)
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
        if (report.id == "sys_rep_completion_checklist") {
            return fetchChecklistItems(
                report = report,
                effectiveCategory = effectiveCategory,
                query = query,
                sortQuery = sortQuery,
                redactFinancials = redactFinancials,
                redactLocations = redactLocations,
                redactCertNumbers = redactCertNumbers,
                redactPrivateNotes = redactPrivateNotes,
            )
        }

        val rawInventoryItems =
            inventoryRepository.searchInventoryItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = sortQuery,
            )

        if (rawInventoryItems.isNotEmpty()) {
            val valuationContext = loadReportValuationContext()
            val mapped =
                rawInventoryItems.map { details ->
                    mapInventoryItemToContext(
                        details = details,
                        defaultCategoryName = report.categoryName,
                        redactFinancials = redactFinancials,
                        redactLocations = redactLocations,
                        redactCertNumbers = redactCertNumbers,
                        redactPrivateNotes = redactPrivateNotes,
                        valuationContext = valuationContext,
                    )
                }
            return if (!sortQuery.isNullOrBlank()) {
                sortMappedItems(mapped, sortQuery)
            } else {
                mapped
            }
        }

        if (report.reportType != ReportType.CATALOG && report.id != "sys_rep_stock_book_labels") {
            return emptyList()
        }

        val refItems =
            referenceItemsRepository.searchReferenceItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = sortQuery,
            ).firstOrNull() ?: emptyList()

        val mappedRefs = refItems.map { ref -> mapReferenceItemToContext(ref, report.categoryName) }
        return if (!sortQuery.isNullOrBlank()) {
            sortMappedItems(mappedRefs, sortQuery)
        } else {
            mappedRefs
        }
    }

    private suspend fun fetchChecklistItems(
        report: ReportDefinitionModel,
        effectiveCategory: String?,
        query: String,
        sortQuery: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
    ): List<MutableMap<String, Any?>> {
        val refItems =
            referenceItemsRepository.searchReferenceItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = sortQuery,
            ).firstOrNull() ?: emptyList()

        val rawInventoryItems =
            inventoryRepository.searchInventoryItemsPaged(
                query = query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = null,
            )

        val valuationContext = loadReportValuationContext()

        if (refItems.isEmpty()) {
            val mapped =
                rawInventoryItems.map { details ->
                    mapInventoryItemToContext(
                        details = details,
                        defaultCategoryName = report.categoryName,
                        redactFinancials = redactFinancials,
                        redactLocations = redactLocations,
                        redactCertNumbers = redactCertNumbers,
                        redactPrivateNotes = redactPrivateNotes,
                        valuationContext = valuationContext,
                    )
                }
            return if (!sortQuery.isNullOrBlank()) {
                sortMappedItems(mapped, sortQuery)
            } else {
                mapped
            }
        }

        val invByRef =
            rawInventoryItems.filter { !it.inventoryItem.referenceItemId.isNullOrBlank() }
                .groupBy { it.inventoryItem.referenceItemId!! }

        val result = mutableListOf<MutableMap<String, Any?>>()
        val coveredInvIds = mutableSetOf<String>()

        for (ref in refItems) {
            val matchingInvs = invByRef[ref.id] ?: emptyList()
            if (matchingInvs.isEmpty()) {
                val refCtx = mapReferenceItemToContext(ref, report.categoryName)
                refCtx["status"] = "MISSING"
                result.add(refCtx)
            } else {
                val owned =
                    matchingInvs.firstOrNull {
                        it.inventoryItem.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED ||
                            it.inventoryItem.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.TRADED ||
                            it.inventoryItem.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.IN_TRANSIT
                    }
                val bestInv =
                    owned ?: matchingInvs.firstOrNull {
                        it.inventoryItem.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                    } ?: matchingInvs.first()

                coveredInvIds.add(bestInv.inventoryItem.id)
                val itemCtx =
                    mapInventoryItemToContext(
                        details = bestInv,
                        defaultCategoryName = report.categoryName,
                        redactFinancials = redactFinancials,
                        redactLocations = redactLocations,
                        redactCertNumbers = redactCertNumbers,
                        redactPrivateNotes = redactPrivateNotes,
                        valuationContext = valuationContext,
                    )
                if (owned != null) {
                    itemCtx["status"] = "OWNED"
                }
                result.add(itemCtx)
            }
        }

        for (inv in rawInventoryItems) {
            val refId = inv.inventoryItem.referenceItemId
            if (inv.inventoryItem.id !in coveredInvIds && (refId.isNullOrBlank() || refId !in invByRef)) {
                result.add(
                    mapInventoryItemToContext(
                        details = inv,
                        defaultCategoryName = report.categoryName,
                        redactFinancials = redactFinancials,
                        redactLocations = redactLocations,
                        redactCertNumbers = redactCertNumbers,
                        redactPrivateNotes = redactPrivateNotes,
                        valuationContext = valuationContext,
                    ),
                )
            }
        }

        return if (!sortQuery.isNullOrBlank()) {
            sortMappedItems(result, sortQuery)
        } else {
            result
        }
    }

    internal fun mapReferenceItemToContext(
        ref: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
        defaultCategoryName: String?,
    ): MutableMap<String, Any?> {
        val formattedFaceValue =
            ref.displayFaceValue.takeIf { it.isNotBlank() && it != "Unknown" }
                ?: ref.faceValue
                ?: ""

        val effectiveCountry =
            ref.countryShortName?.takeIf { it.isNotBlank() }
                ?: ref.displayCountry?.takeIf { it.isNotBlank() }
                ?: ref.countryName
                ?: ""

        return mutableMapOf(
            "id" to ref.id,
            "referenceId" to ref.id,
            "catalogCode" to (ref.catalogCode ?: ref.allCatalogs.firstOrNull()?.value ?: ""),
            "title" to ref.title,
            "subject" to (ref.subject ?: ""),
            "derivedTitle" to ref.derivedTitle,
            "faceValueInscription" to (ref.displayFaceValueInscription ?: ""),
            "additionalText" to (ref.additionalText ?: ""),
            "categoryName" to (ref.categoryName ?: defaultCategoryName ?: ""),
            "country" to effectiveCountry,
            "countryName" to effectiveCountry,
            "countryDisplayName" to effectiveCountry,
            "countryShortName" to effectiveCountry,
            "rawCountryName" to (ref.countryName ?: ""),
            "sectionId" to (ref.sectionId ?: ""),
            "sectionName" to (ref.sectionName ?: ""),
            "sectionDisplayName" to (ref.sectionDisplayName ?: ""),
            "issueYear" to (ref.issueYear?.toString() ?: ""),
            "faceValue" to formattedFaceValue,
            "face_value" to formattedFaceValue,
            "displayFaceValue" to formattedFaceValue,
            "display_face_value" to formattedFaceValue,
            "rawFaceValue" to (ref.faceValue ?: ""),
            "raw_face_value" to (ref.faceValue ?: ""),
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
            "isCertified" to false,
            "certService" to "",
            "certNumber" to null,
            "certGrade" to "",
            "certUrl" to null,
            "imageHash" to ref.primaryImage,
            "imagePath" to "",
            "details" to ref.details,
            "tags" to (ref.details["Tags"] ?: ref.details["Themes"] ?: ""),
        ).withDualCaseAliases().toMutableMap()
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
    private suspend fun renderSingleFileReport(
        report: ReportDefinitionModel,
        items: List<MutableMap<String, Any?>>,
        summary: Map<String, Any?>,
        effectiveParams: Map<String, Any?>,
        reportContext: Map<String, Any?>,
        currencyContext: Map<String, Any?>,
        extraContext: Map<String, Any?>,
        timestampStr: String,
        humanTimestamp: String,
        pluginIdOverride: String? = null,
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
                "topValuableItems" to (summary["topValuableItems"] ?: emptyList<Map<String, Any?>>()),
                "countryBreakdown" to (summary["countryBreakdown"] ?: emptyList<Map<String, Any?>>()),
                "conditionBreakdown" to (summary["conditionBreakdown"] ?: emptyList<Map<String, Any?>>()),
                "certifiedItems" to (summary["certifiedItems"] ?: emptyList<Map<String, Any?>>()),
                "duplicateItems" to (summary["duplicateItems"] ?: emptyList<Map<String, Any?>>()),
                "locationGroups" to (summary["locationGroups"] ?: emptyList<Map<String, Any?>>()),
            )
        fullContext.putAll(extraContext)

        val defaultTheme = settingsRepository?.defaultReportTheme?.value ?: "executive_navy"
        val forceThemeOverride = settingsRepository?.overrideReportTemplateTheme?.value ?: false
        val ast =
            try {
                OmnixReportAstBuilder.build(
                    dslSource = report.templateContent,
                    initialScope = fullContext,
                    defaultTheme = defaultTheme,
                    forceThemeOverride = forceThemeOverride,
                )
            } catch (e: Exception) {
                throw IllegalStateException("Error rendering template '${report.name}': ${e.message}", e)
            }

        val pluginTool =
            if (report.outputFormat == ReportOutputFormat.PLUGIN) {
                val targetPluginId =
                    pluginIdOverride ?: run {
                        val keys = extractSupportedFormatKeys(report.parametersSchema)
                        keys.firstOrNull { it.startsWith(ReportFormatDescriptor.PLUGIN_PREFIX) }
                            ?.removePrefix(ReportFormatDescriptor.PLUGIN_PREFIX)
                    }
                resolvePluginTool(targetPluginId)
                    ?: error("Plugin exporter '${targetPluginId ?: "unknown"}' not found or could not be loaded")
            } else {
                null
            }

        val extension =
            if (report.outputFormat == ReportOutputFormat.PLUGIN) {
                pluginTool?.outputExtension?.let { if (it.startsWith(".")) it else ".$it" }
                    ?: ReportOutputFormat.PLUGIN.extension
            } else {
                report.outputFormat.extension
            }

        val filename = "${safeName}_$timestampStr$extension"
        val fullPath =
            if (reportsDir.endsWith("/") || reportsDir.endsWith("\\")) {
                "$reportsDir$filename"
            } else {
                "$reportsDir/$filename"
            }

        val rendered: String =
            when (report.outputFormat) {
                ReportOutputFormat.PDF -> {
                    val pdfEmitter = DirectPdfReportEmitter()
                    val pdfResult = pdfEmitter.emitPdf(ast, fullPath, reportsDir)
                    if (!pdfResult.isSuccess) {
                        error(pdfResult.errorMessage ?: "Failed to generate Direct PDF")
                    }
                    "PDF generated successfully: ${pdfResult.outputPdfPath}"
                }
                ReportOutputFormat.HTML -> {
                    val html = HtmlReportEmitter().emit(ast)
                    externalToolsLauncher.writeTextFile(reportsDir, filename, html)
                    html
                }
                ReportOutputFormat.CSV -> {
                    val csv = CsvReportEmitter().emit(ast)
                    externalToolsLauncher.writeTextFile(reportsDir, filename, csv)
                    csv
                }
                ReportOutputFormat.MARKDOWN -> {
                    val md = MarkdownReportEmitter().emit(ast)
                    externalToolsLauncher.writeTextFile(reportsDir, filename, md)
                    md
                }
                ReportOutputFormat.JSON -> {
                    val json = JsonReportEmitter().emit(ast)
                    externalToolsLauncher.writeTextFile(reportsDir, filename, json)
                    json
                }
                ReportOutputFormat.TEXT -> {
                    val txt = TextReportEmitter().emit(ast)
                    externalToolsLauncher.writeTextFile(reportsDir, filename, txt)
                    txt
                }
                ReportOutputFormat.PLUGIN -> {
                    val tool = pluginTool ?: error("No plugin specified for PLUGIN report output format")
                    val jsonInput = JsonReportEmitter().emit(ast)
                    val baseArgs = org.edranor.omnix.core.utils.tokenizeCommandLine(tool.arguments)
                    val argsWithOut =
                        if (baseArgs.none { it == "--out" }) {
                            baseArgs + listOf("--out", fullPath)
                        } else {
                            baseArgs
                        }
                    val stdout =
                        externalToolsLauncher.executePlugin(
                            executable = tool.path,
                            args = argsWithOut,
                            stdin = jsonInput,
                            workingDir = null,
                        )

                    if (!stdout.isNullOrBlank() && stdout.trim().startsWith("{")) {
                        try {
                            val root = AppJson.parseToJsonElement(stdout).jsonObject
                            if (root["success"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.booleanOrNull } == false) {
                                val err =
                                    root["errorMessage"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                                        ?: "Plugin exporter failed"
                                error(err)
                            }
                        } catch (e: IllegalStateException) {
                            throw e
                        } catch (_: Exception) {
                            // Ignore non-error parse issues
                        }
                    }

                    val fileAlreadyWritten = externalToolsLauncher.fileExists(reportsDir, filename)
                    if (!fileAlreadyWritten && !stdout.isNullOrBlank()) {
                        val looksLikeJsonStatus =
                            stdout.trim().startsWith("{") &&
                                (stdout.contains("\"success\"") || stdout.contains("\"action\""))
                        if (!looksLikeJsonStatus) {
                            externalToolsLauncher.writeTextFile(reportsDir, filename, stdout)
                        }
                    }
                    stdout ?: "Plugin exporter executed successfully"
                }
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

    private suspend fun resolvePluginTool(pluginId: String?): org.edranor.omnix.core.domain.tools.CustomTool? {
        if (pluginId.isNullOrBlank()) return null
        val customTool = customToolsManager?.getTools()?.find { it.id == pluginId }
        val bundled = bundledPluginsManager?.getAvailablePlugins()?.find { it.id == pluginId }
        if (customTool != null) {
            return if (customTool.outputExtension.isNullOrBlank() && bundled?.outputExtension != null) {
                customTool.copy(outputExtension = bundled.outputExtension)
            } else {
                customTool
            }
        }
        if (bundled != null) {
            bundledPluginsManager.extractPlugins(overwrite = false)
            return bundledPluginsManager.createCustomTool(bundled)
        }
        return null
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

        val defaultTheme = settingsRepository?.defaultReportTheme?.value ?: "executive_navy"
        val forceThemeOverride = settingsRepository?.overrideReportTemplateTheme?.value ?: false
        val markdownEmitter = MarkdownReportEmitter()
        for (item in items) {
            val itemContext =
                mapOf(
                    "item" to item,
                    "report" to reportContext,
                    "currency" to currencyContext,
                    "parameters" to effectiveParams,
                )
            val itemAst =
                OmnixReportAstBuilder.build(
                    dslSource = report.templateContent,
                    initialScope = itemContext,
                    defaultTheme = defaultTheme,
                    forceThemeOverride = forceThemeOverride,
                )
            val itemMarkdown = markdownEmitter.emit(itemAst)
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

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun resolveImageDataUrl(rawPath: String?): String {
        if (rawPath.isNullOrBlank() || imageRepository == null) return ""
        val cleanHash = rawPath.removePrefix("db://image/")
        val blob = imageRepository.getImageBlob(cleanHash) ?: imageRepository.getImageBlob(rawPath)
        if (blob != null && blob.isNotEmpty()) {
            val mime = detectMimeType(blob)
            val base64Data = Base64.encode(blob)
            return "data:$mime;base64,$base64Data"
        }
        return if (rawPath.startsWith("http://") || rawPath.startsWith("https://") || rawPath.startsWith("data:")) {
            rawPath
        } else {
            ""
        }
    }

    private suspend fun resolveSingleFileImages(items: List<MutableMap<String, Any?>>) {
        if (imageRepository == null) return
        for (item in items) {
            coroutineContext.ensureActive()
            val hash = item["imageHash"] as? String
            val dataUrl = resolveImageDataUrl(hash)
            if (dataUrl.isNotBlank()) {
                item["imagePath"] = dataUrl
                item["image_path"] = dataUrl
            }
        }
    }

    private fun detectMimeType(bytes: ByteArray): String =
        when {
            isJpeg(bytes) -> "image/jpeg"
            isPng(bytes) -> "image/png"
            isGif(bytes) -> "image/gif"
            isWebp(bytes) -> "image/webp"
            else -> "image/jpeg"
        }

    private fun isJpeg(bytes: ByteArray): Boolean {
        if (bytes.size < 3) return false
        return bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
    }

    private fun isPng(bytes: ByteArray): Boolean {
        val pngMagic =
            byteArrayOf(
                0x89.toByte(),
                0x50.toByte(),
                0x4E.toByte(),
                0x47.toByte(),
                0x0D.toByte(),
                0x0A.toByte(),
                0x1A.toByte(),
                0x0A.toByte(),
            )
        return hasBytePrefix(bytes, pngMagic)
    }

    private fun isGif(bytes: ByteArray): Boolean {
        if (bytes.size < 3) return false
        return bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()
    }

    private fun isWebp(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val riff = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
        val webp = bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return riff && webp
    }

    private fun hasBytePrefix(
        source: ByteArray,
        prefix: ByteArray,
    ): Boolean {
        if (source.size < prefix.size) return false
        for (i in prefix.indices) {
            if (source[i] != prefix[i]) return false
        }
        return true
    }

    private suspend fun exportBundleImages(
        items: List<MutableMap<String, Any?>>,
        bundleDirPath: String,
    ): Int {
        var count = 0
        for (item in items) {
            coroutineContext.ensureActive()
            val hash = item["imageHash"] as? String
            if (!hash.isNullOrBlank() && imageRepository != null) {
                val cleanHash = hash.removePrefix("db://image/")
                val blob = imageRepository.getImageBlob(cleanHash) ?: imageRepository.getImageBlob(hash)
                if (blob != null) {
                    val safeFilename = cleanHash.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    val imgFilename = "$safeFilename.jpg"
                    externalToolsLauncher.writeBinaryFile(
                        directoryPath = "$bundleDirPath/public/images/items",
                        filename = imgFilename,
                        content = blob,
                    )
                    item["imagePath"] = "/images/items/$imgFilename"
                    item["image_path"] = "/images/items/$imgFilename"
                    count++
                }
            }
        }
        return count
    }

    private fun extractSchemaDefaults(schemaJson: String): Map<String, Any?> {
        if (schemaJson.isBlank() || schemaJson == "{}") return emptyMap()
        return try {
            val elem = parametersJson.parseToJsonElement(schemaJson)
            if (elem !is JsonObject) return emptyMap()
            val propertiesObj = (elem["properties"] as? JsonObject) ?: elem
            propertiesObj.mapNotNull { (key, value) ->
                val actualValue =
                    if (value is JsonObject && "default" in value) {
                        value["default"]
                    } else {
                        value
                    }
                val primitive = (actualValue as? kotlinx.serialization.json.JsonPrimitive) ?: return@mapNotNull null
                val parsed: Any? =
                    when {
                        primitive.booleanOrNull != null -> primitive.booleanOrNull
                        primitive.longOrNull != null -> primitive.longOrNull
                        primitive.doubleOrNull != null -> primitive.doubleOrNull
                        primitive.isString -> primitive.content
                        else -> null
                    }
                if (parsed != null) key to parsed else null
            }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun resolveEffectiveParameters(
        report: ReportDefinitionModel,
        customParameters: Map<String, Any?>,
    ): Map<String, Any?> {
        val defaultRedact = report.reportType == ReportType.CATALOG || report.executionMode == ReportExecutionMode.DIRECTORY_BUNDLE
        val parsedSchemaDefaults = extractSchemaDefaults(report.parametersSchema)

        val redactions =
            mapOf(
                "redact_financials" to (
                    customParameters["redact_financials"] as? Boolean
                        ?: parsedSchemaDefaults["redact_financials"] as? Boolean
                        ?: defaultRedact
                ),
                "redact_locations" to (
                    customParameters["redact_locations"] as? Boolean
                        ?: parsedSchemaDefaults["redact_locations"] as? Boolean
                        ?: defaultRedact
                ),
                "redact_cert_numbers" to (
                    customParameters["redact_cert_numbers"] as? Boolean
                        ?: parsedSchemaDefaults["redact_cert_numbers"] as? Boolean
                        ?: defaultRedact
                ),
                "redact_private_notes" to (
                    customParameters["redact_private_notes"] as? Boolean
                        ?: parsedSchemaDefaults["redact_private_notes"] as? Boolean
                        ?: defaultRedact
                ),
            )

        val result = (parsedSchemaDefaults + redactions + customParameters).toMutableMap()
        if ("row_width" in result && "row_width_mm" !in customParameters) {
            result["row_width_mm"] = result["row_width"]
        }
        if ("row_width_mm" in result && "row_width" !in customParameters) {
            result["row_width"] = result["row_width_mm"]
        }
        return result
    }

    private fun prepareStockBookRows(
        items: List<MutableMap<String, Any?>>,
        effectiveParams: Map<String, Any?>,
    ): List<Map<String, Any?>> {
        val rowWidthMm =
            (effectiveParams["row_width_mm"] as? Number)?.toDouble()
                ?: (effectiveParams["row_width"] as? Number)?.toDouble()
                ?: 195.0
        val stripHeightMm = (effectiveParams["strip_height_mm"] as? Number)?.toDouble() ?: 18.0
        val itemsPerRowConfig = (effectiveParams["items_per_row"] as? Number)?.toInt() ?: 0
        val groupByLocation = effectiveParams["group_by_location"] as? Boolean ?: true
        val showPricing = effectiveParams["show_pricing"] as? Boolean ?: false
        val showQr = effectiveParams["show_qr"] as? Boolean ?: false

        for (item in items) {
            val details = item["details"] as? Map<*, *>
            val fv = (item["displayFaceValue"] as? String ?: item["faceValue"] as? String ?: "").trim()
            val color = (details?.get("Colors") ?: details?.get("Color"))?.toString()?.trim() ?: ""
            val title = (item["title"] as? String ?: "").trim()
            val desc = color.ifBlank { title }
            val line1 = if (fv.isNotBlank() && desc.isNotBlank()) "$fv $desc" else fv.ifBlank { desc }

            val cat = (item["catalogCode"] as? String ?: "").trim()
            val year = (item["issueYear"]?.toString() ?: "").trim()
            val line2 =
                when {
                    cat.isNotBlank() && year.isNotBlank() -> "$cat, $year"
                    cat.isNotBlank() -> cat
                    year.isNotBlank() -> year
                    else -> (item["countryName"] as? String ?: item["country"] as? String ?: "").trim()
                }

            val priceVal =
                if (showPricing) {
                    val cv = item["currentValue"]
                    val pp = item["purchasePrice"]
                    when {
                        cv is Number -> cv.toString()
                        cv != null && cv.toString().isNotBlank() -> cv.toString()
                        pp is Number -> pp.toString()
                        pp != null && pp.toString().isNotBlank() -> pp.toString()
                        else -> ""
                    }
                } else {
                    ""
                }

            val condition = (item["conditionCode"] as? String ?: item["conditionName"] as? String ?: "").trim()
            val variety =
                (details?.get("Varieties") ?: details?.get("Variety") ?: details?.get("Phosphor") ?: details?.get("Watermark"))
                    ?.toString()?.trim() ?: ""
            val country = (item["countryName"] as? String ?: item["country"] as? String ?: "").trim()

            val line3Parts = mutableListOf<String>()
            if (variety.isNotBlank()) line3Parts.add(variety)
            if (condition.isNotBlank()) line3Parts.add(condition)
            if (priceVal.isNotBlank()) line3Parts.add(priceVal)
            if (line3Parts.isEmpty() && country.isNotBlank()) line3Parts.add(country)
            val line3 = line3Parts.joinToString(" • ")

            item["cellLine1"] = line1
            item["cellLine2"] = line2
            item["cellLine3"] = line3

            if (showQr && item["qrSvg"] == null) {
                val id = item["id"] as? String ?: item["referenceId"] as? String ?: ""
                item["qrSvg"] = QrCodeGenerator.generateSvg("omnix://item/$id", sizeMm = 12.0)
            }
        }

        val groups: List<Pair<String, List<MutableMap<String, Any?>>>> =
            if (groupByLocation) {
                val byLoc =
                    items.groupBy {
                        (it["locationName"] as? String)?.ifBlank { "Unassigned Location" } ?: "Unassigned Location"
                    }
                byLoc.map { it.key to it.value }
            } else {
                listOf("All Items" to items)
            }

        val resultRows = mutableListOf<Map<String, Any?>>()
        var overallRowIndex = 1

        for ((locName, groupItems) in groups) {
            val chunkSize =
                if (itemsPerRowConfig > 0) {
                    itemsPerRowConfig
                } else {
                    val ideal = (rowWidthMm / 40.0).toInt().coerceIn(3, 6)
                    if (groupItems.size <= 6) groupItems.size else ideal
                }

            val chunks = if (chunkSize > 0) groupItems.chunked(chunkSize) else listOf(groupItems)
            for (chunk in chunks) {
                val countInRow = chunk.size
                val cellWidth =
                    if (countInRow > 0) {
                        if (itemsPerRowConfig > 0) {
                            rowWidthMm / itemsPerRowConfig
                        } else {
                            rowWidthMm / countInRow
                        }
                    } else {
                        rowWidthMm
                    }

                resultRows.add(
                    mapOf(
                        "rowNumber" to overallRowIndex++,
                        "locationName" to locName,
                        "items" to chunk,
                        "itemCount" to countInRow,
                        "cellWidthMm" to ((cellWidth * 10.0).roundToInt() / 10.0),
                        "rowWidthMm" to rowWidthMm,
                        "stripHeightMm" to stripHeightMm,
                    ),
                )
            }
        }

        return resultRows
    }

    private suspend fun buildPageSetContext(targetPageSetId: String?): Map<String, Any?> {
        if (targetPageSetId == null) error("PAGE_SET report requires targetPageSetId")
        val pageSetRepo = pageSetRepository ?: error("PageSetRepository not provided")
        val pageSet = pageSetRepo.getPageSetById(targetPageSetId) ?: error("PageSet not found")
        val rawPages = pageSetRepo.getPagesForPageSet(targetPageSetId)

        val pagesWithElements =
            rawPages.map { page ->
                val elements = pageSetRepo.getElementsForPage(page.id)
                mapOf(
                    "id" to page.id,
                    "title" to page.name,
                    "elements" to
                        elements.map { elem ->
                            val rawImg = elem.imagePath?.takeIf { it.isNotBlank() } ?: elem.referenceImagePath
                            val resolvedImagePath = resolveImageDataUrl(rawImg)
                            mapOf(
                                "id" to elem.id,
                                "type" to elem.elementType.name,
                                "text" to elem.textContent,
                                "imagePath" to resolvedImagePath,
                                "image_path" to resolvedImagePath,
                                "item" to
                                    if (elem.elementType == PageElementType.ITEM) {
                                        val fv = elem.referenceFaceValue ?: ""
                                        mapOf(
                                            "title" to (elem.referenceTitle ?: ""),
                                            "country" to (elem.referenceCountryName ?: ""),
                                            "countryName" to (elem.referenceCountryName ?: ""),
                                            "countryDisplayName" to (elem.referenceCountryName ?: ""),
                                            "countryShortName" to (elem.referenceCountryName ?: ""),
                                            "rawCountryName" to (elem.referenceCountryName ?: ""),
                                            "issueYear" to (elem.referenceYear?.toString() ?: ""),
                                            "faceValue" to fv,
                                            "face_value" to fv,
                                            "displayFaceValue" to fv,
                                            "display_face_value" to fv,
                                            "rawFaceValue" to fv,
                                            "raw_face_value" to fv,
                                            "catalogCode" to "",
                                            "imagePath" to resolvedImagePath,
                                            "image_path" to resolvedImagePath,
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

    @Suppress("LongMethod")
    private suspend fun fetchSetReportItems(
        report: ReportDefinitionModel,
        targetSetId: String?,
        effectiveCategory: String?,
        query: String,
        sortQuery: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
    ): Pair<List<MutableMap<String, Any?>>, Map<String, Any?>?> {
        val repo = collectibleSetRepository
        if (repo == null || targetSetId.isNullOrBlank()) {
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
            return Pair(items, null)
        }

        val set = repo.getSetById(targetSetId).firstOrNull()
        if (set == null) {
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
            return Pair(items, null)
        }

        val setItems = repo.getSetItems(targetSetId).firstOrNull() ?: emptyList()
        val completeness = SetCompletenessEvaluator.evaluate(set, setItems)
        val effectiveCountry =
            set.countryDisplayName?.takeIf { it.isNotBlank() }
                ?: set.displayCountry?.takeIf { it.isNotBlank() }
                ?: set.countryName
                ?: ""
        val setContext =
            mapOf(
                "id" to set.id,
                "name" to set.name,
                "description" to (set.description ?: ""),
                "categoryName" to (set.categoryName ?: ""),
                "country" to effectiveCountry,
                "countryName" to effectiveCountry,
                "countryDisplayName" to effectiveCountry,
                "countryShortName" to effectiveCountry,
                "rawCountryName" to (set.countryName ?: ""),
                "setType" to set.setType,
                "totalItemsCount" to completeness.totalItemsCount,
                "totalCount" to completeness.totalItemsCount,
                "ownedItemsCount" to completeness.ownedItemsCount,
                "ownedCount" to completeness.ownedItemsCount,
                "missingItemsCount" to (completeness.totalItemsCount - completeness.ownedItemsCount),
                "missingCount" to (completeness.totalItemsCount - completeness.ownedItemsCount),
                "completenessPercentage" to completeness.completenessPercentage,
                "isComplete" to completeness.isComplete,
                "setValuation" to completeness.setValuation,
                "effectiveValuation" to completeness.effectiveValuation,
                "currency" to completeness.currency,
            ).withDualCaseAliases()

        val rawInventoryItems =
            inventoryRepository.searchInventoryItemsPaged(
                query = if (query.contains("status =", ignoreCase = true)) "" else query,
                limit = 100000L,
                offset = 0L,
                categoryId = effectiveCategory,
                sortQuery = null,
            )

        val invByRef =
            rawInventoryItems.filter { !it.inventoryItem.referenceItemId.isNullOrBlank() }
                .groupBy { it.inventoryItem.referenceItemId!! }

        val valuationContext = loadReportValuationContext()

        val mappedItems = mutableListOf<MutableMap<String, Any?>>()
        for (setItem in setItems) {
            val matchingInvs = invByRef[setItem.referenceItemId] ?: emptyList()
            val owned =
                matchingInvs.firstOrNull {
                    it.inventoryItem.status == InventoryStatus.OWNED ||
                        it.inventoryItem.status == InventoryStatus.TRADED ||
                        it.inventoryItem.status == InventoryStatus.IN_TRANSIT
                }
            val bestInv =
                owned ?: matchingInvs.firstOrNull {
                    it.inventoryItem.status == InventoryStatus.WANTED
                } ?: matchingInvs.firstOrNull()

            val itemCtx =
                if (bestInv != null) {
                    val ctx =
                        mapInventoryItemToContext(
                            details = bestInv,
                            defaultCategoryName = set.categoryName ?: report.categoryName,
                            redactFinancials = redactFinancials,
                            redactLocations = redactLocations,
                            redactCertNumbers = redactCertNumbers,
                            redactPrivateNotes = redactPrivateNotes,
                            valuationContext = valuationContext,
                        )
                    if (owned != null) {
                        ctx["status"] = "OWNED"
                    }
                    ctx
                } else {
                    val refCtx =
                        mapReferenceItemToContext(
                            ref = setItem.toReferenceItemModel(),
                            defaultCategoryName = set.categoryName ?: report.categoryName,
                        )
                    refCtx["status"] = "MISSING"
                    refCtx
                }

            itemCtx["sequenceOrder"] = setItem.sequenceOrder
            itemCtx["sequence_order"] = setItem.sequenceOrder
            mappedItems.add(itemCtx)
        }

        val filteredItems =
            when {
                query.contains("status = WANTED", ignoreCase = true) || report.id == "sys_rep_wantlist" || report.reportType == ReportType.WANTLIST -> {
                    mappedItems.filter { it["status"] == "WANTED" || it["status"] == "MISSING" }
                }
                query.contains("status = OWNED", ignoreCase = true) -> {
                    mappedItems.filter { it["status"] == "OWNED" }
                }
                query.contains("status = SOLD", ignoreCase = true) -> {
                    mappedItems.filter { it["status"] == "SOLD" }
                }
                else -> mappedItems
            }

        val finalItems =
            if (!sortQuery.isNullOrBlank()) {
                sortMappedItems(filteredItems, sortQuery)
            } else {
                filteredItems
            }

        return Pair(finalItems, setContext)
    }

    private suspend fun fetchAllSetsReportItems(
        report: ReportDefinitionModel,
        effectiveCategory: String?,
        query: String,
        sortQuery: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
    ): Pair<List<MutableMap<String, Any?>>, List<Map<String, Any?>>> {
        val repo = collectibleSetRepository
        if (repo == null) {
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
            return Pair(items, emptyList())
        }

        val allSets =
            if (!effectiveCategory.isNullOrBlank()) {
                repo.getSetsByCategory(effectiveCategory).firstOrNull() ?: emptyList()
            } else {
                repo.getAllSets().firstOrNull() ?: emptyList()
            }

        val setsContext = mutableListOf<Map<String, Any?>>()
        val allMappedItems = mutableListOf<MutableMap<String, Any?>>()

        for (set in allSets) {
            coroutineContext.ensureActive()
            val (items, setCtx) =
                fetchSetReportItems(
                    report = report,
                    targetSetId = set.id,
                    effectiveCategory = effectiveCategory,
                    query = query,
                    sortQuery = sortQuery,
                    redactFinancials = redactFinancials,
                    redactLocations = redactLocations,
                    redactCertNumbers = redactCertNumbers,
                    redactPrivateNotes = redactPrivateNotes,
                )
            allMappedItems.addAll(items)
            if (setCtx != null) {
                val fullSetCtx = setCtx.toMutableMap()
                fullSetCtx["items"] = items
                setsContext.add(fullSetCtx)
            }
        }

        val finalItems =
            if (!sortQuery.isNullOrBlank()) {
                sortMappedItems(allMappedItems, sortQuery)
            } else {
                allMappedItems
            }

        return Pair(finalItems, setsContext)
    }

    internal fun sortMappedItems(
        items: List<MutableMap<String, Any?>>,
        sortQuery: String,
    ): List<MutableMap<String, Any?>> {
        val clauses = sortQuery.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (clauses.isEmpty()) return items

        val comparators =
            clauses.mapNotNull { clause ->
                val parts = clause.split(Regex("\\s+"))
                val rawField = parts[0].trim()
                val isDesc = parts.getOrNull(1)?.equals("DESC", ignoreCase = true) == true

                val fieldKey =
                    when (rawField.lowercase()) {
                        "location", "location_name", "locationname" -> "locationName"
                        "catalog_code", "catalogcode", "catalog_number" -> "catalogCode"
                        "title", "name" -> "title"
                        "country", "country_name", "countryname", "country_display_name", "countrydisplayname", "country_short_name", "countryshortname" -> "countryName"
                        "year", "issue_year", "issueyear" -> "issueYear"
                        "face_value", "facevalue", "face_value_num" -> "faceValue"
                        "current_value", "currentvalue", "value" -> "currentValue"
                        "replacement_value", "replacementvalue" -> "replacementValue"
                        "purchase_price", "purchaseprice", "price", "cost" -> "purchasePrice"
                        "sold_date", "solddate", "i.sold_date" -> "soldDate"
                        "sold_price", "soldprice", "i.sold_price" -> "soldPrice"
                        "sequence_order", "sequenceorder" -> "sequenceOrder"
                        "status" -> "status"
                        "condition", "condition_code", "condition_name" -> "conditionCode"
                        else -> rawField
                    }

                Comparator<Map<String, Any?>> { a, b ->
                    val valA = a[fieldKey] ?: a[rawField]
                    val valB = b[fieldKey] ?: b[rawField]

                    val cmp =
                        when {
                            valA == null && valB == null -> 0
                            valA == null -> 1
                            valB == null -> -1
                            valA is Number && valB is Number -> valA.toDouble().compareTo(valB.toDouble())
                            valA is Number && valB is String -> (valA.toDouble()).compareTo(valB.toDoubleOrNull() ?: Double.MIN_VALUE)
                            valA is String && valB is Number -> (valA.toDoubleOrNull() ?: Double.MIN_VALUE).compareTo(valB.toDouble())
                            fieldKey == "catalogCode" -> AlphanumericComparator.compare(valA.toString(), valB.toString())
                            else -> valA.toString().compareTo(valB.toString(), ignoreCase = true)
                        }
                    if (isDesc) -cmp else cmp
                }
            }

        if (comparators.isEmpty()) return items

        val combinedComparator = comparators.reduce { acc, cmp -> acc.then(cmp) }
        return items.sortedWith(combinedComparator)
    }

    private suspend fun resolveQueryAndSort(
        report: ReportDefinitionModel,
        datasetIdOverride: String? = null,
        sortQueryOverride: String? = null,
    ): Pair<String, String?> {
        val targetDatasetId =
            if (datasetIdOverride != null) {
                datasetIdOverride.ifBlank { null }
            } else {
                report.datasetId
            }

        var query = ""
        var filterSortQuery: String? = null

        val reportQueryOverride = report.queryOverride
        if (datasetIdOverride != null) {
            if (datasetIdOverride.isNotBlank() && savedDatasetsRepository != null) {
                val datasets = savedDatasetsRepository.getAllSavedDatasetViews().firstOrNull()
                val match = datasets?.find { it.id == datasetIdOverride }
                if (match != null) {
                    query = match.queryString
                    filterSortQuery = match.sortQuery
                }
            } else if (datasetIdOverride.isBlank()) {
                query = getDefaultQuery(report)
            }
        } else if (!reportQueryOverride.isNullOrBlank()) {
            query = reportQueryOverride
        } else if (!targetDatasetId.isNullOrBlank() && savedDatasetsRepository != null) {
            val datasets = savedDatasetsRepository.getAllSavedDatasetViews().firstOrNull()
            val match = datasets?.find { it.id == targetDatasetId }
            if (match != null) {
                query = match.queryString
                filterSortQuery = match.sortQuery
            }
        } else {
            query = getDefaultQuery(report)
        }

        val reportSortQuery = report.sortQuery
        val effectiveSort: String? =
            if (sortQueryOverride != null) {
                sortQueryOverride.trim().ifBlank { null }
            } else if (!reportSortQuery.isNullOrBlank()) {
                reportSortQuery.trim()
            } else if (!filterSortQuery.isNullOrBlank()) {
                filterSortQuery.trim()
            } else {
                null
            }

        return Pair(query, effectiveSort)
    }

    private fun getDefaultQuery(report: ReportDefinitionModel): String =
        when {
            report.id == "sys_rep_wantlist" || report.reportType == ReportType.WANTLIST -> "status = WANTED"
            report.id == "sys_rep_tax_disposition" -> "status = SOLD"
            else -> ""
        }

    @Suppress("LongParameterList")
    internal fun mapInventoryItemToContext(
        details: InventoryItemDetailsModel,
        defaultCategoryName: String?,
        redactFinancials: Boolean,
        redactLocations: Boolean,
        redactCertNumbers: Boolean,
        redactPrivateNotes: Boolean,
        replacementSettings: org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings? = null,
        valuationContext: ReportValuationContext? = null,
    ): MutableMap<String, Any?> {
        val inv = details.inventoryItem
        val ref = details.referenceItem
        val baseDetails = ref?.details ?: emptyMap()
        val combinedDetails = if (redactPrivateNotes) baseDetails else baseDetails + details.inventoryCustomAttributes
        val formattedFaceValue =
            ref?.displayFaceValue?.takeIf { it.isNotBlank() && it != "Unknown" }
                ?: ref?.faceValue
                ?: ""

        val result =
            mutableMapOf<String, Any?>(
                "id" to inv.id,
                "sku" to (inv.sku ?: ""),
                "referenceId" to (inv.referenceItemId ?: ""),
                "title" to (ref?.title ?: "Item ${inv.id}"),
                "status" to inv.status.name,
                "conditionCode" to (details.conditionCode ?: inv.conditionCode ?: ""),
                "conditionName" to (details.conditionName ?: inv.conditionName ?: ""),
                "locationName" to if (redactLocations) "" else (details.locationSummaries ?: ""),
                "quantity" to (details.inventoryQuantity ?: 1),
                "acquisitionDate" to (inv.acquisitionDate ?: ""),
                "soldDate" to (inv.soldDate ?: ""),
                "soldTo" to (inv.soldTo ?: ""),
                "dispositionNotes" to if (redactPrivateNotes) "" else (inv.dispositionNotes ?: ""),
                "imageHash" to (inv.inventoryImage ?: ref?.primaryImage),
                "imagePath" to "",
                "details" to combinedDetails,
            )

        result.putAll(extractReferenceItemAttributes(ref, defaultCategoryName, formattedFaceValue))
        result.putAll(
            extractFinancialDetails(
                details = details,
                redactFinancials = redactFinancials,
                categoryId = ref?.categoryId?.value,
                countryId = ref?.countryId?.value,
                replacementSettings = valuationContext?.replacementSettings ?: replacementSettings,
                valuationContext = valuationContext,
            ),
        )
        result.putAll(extractCertificationDetails(inv, redactCertNumbers))
        return result.withDualCaseAliases().toMutableMap()
    }

    private fun extractReferenceItemAttributes(
        ref: ReferenceItemModel?,
        defaultCategoryName: String?,
        formattedFaceValue: String,
    ): Map<String, Any?> {
        val effectiveCountry =
            ref?.countryShortName?.takeIf { it.isNotBlank() }
                ?: ref?.displayCountry?.takeIf { it.isNotBlank() }
                ?: ref?.countryName
                ?: ""

        return mapOf(
            "derivedTitle" to (ref?.derivedTitle ?: ""),
            "subject" to (ref?.subject ?: ""),
            "faceValueInscription" to (ref?.displayFaceValueInscription ?: ""),
            "additionalText" to (ref?.additionalText ?: ""),
            "catalogCode" to (ref?.catalogCode ?: ref?.allCatalogs?.firstOrNull()?.value ?: ""),
            "catalogCodePrefix" to (ref?.catalogCodePrefix ?: ""),
            "catalogCodeNumber" to (ref?.catalogCodeNumber ?: ""),
            "catalogCodeSuffix" to (ref?.catalogCodeSuffix ?: ""),
            "categoryName" to (ref?.categoryName ?: defaultCategoryName ?: ""),
            "country" to effectiveCountry,
            "countryName" to effectiveCountry,
            "countryDisplayName" to effectiveCountry,
            "countryShortName" to effectiveCountry,
            "rawCountryName" to (ref?.countryName ?: ""),
            "sectionId" to (ref?.sectionId ?: ""),
            "sectionName" to (ref?.sectionName ?: ""),
            "sectionDisplayName" to (ref?.sectionDisplayName ?: ""),
            "issueYear" to (ref?.issueYear?.toString() ?: ""),
            "faceValue" to formattedFaceValue,
            "face_value" to formattedFaceValue,
            "displayFaceValue" to formattedFaceValue,
            "display_face_value" to formattedFaceValue,
            "rawFaceValue" to (ref?.faceValue ?: ""),
            "raw_face_value" to (ref?.faceValue ?: ""),
            "tags" to (ref?.details?.get("Tags") ?: ref?.details?.get("Themes") ?: ""),
        )
    }

    @Suppress("LongParameterList")
    private fun extractFinancialDetails(
        details: InventoryItemDetailsModel,
        redactFinancials: Boolean,
        categoryId: String? = null,
        countryId: String? = null,
        replacementSettings: org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings? = null,
        valuationContext: ReportValuationContext? = null,
    ): Map<String, Any?> =
        if (redactFinancials) {
            mapOf(
                "purchasePrice" to null,
                "currentValue" to null,
                "replacementValue" to null,
                "costAdditional" to null,
                "unrealizedGainLoss" to null,
                "soldPrice" to null,
                "realizedGainLoss" to null,
                "acquiredFrom" to null,
                "valuationConfidence" to null,
            )
        } else {
            val inv = details.inventoryItem
            val effectiveDefaults = (replacementSettings ?: loadReplacementSettings()).effectiveFor(categoryId)
            val condModel = inv.conditionId?.let { valuationContext?.conditionsById?.get(it) }
            val inferredMarketState =
                org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
                    .resolveMarketState(
                        explicitMarketState = condModel?.marketState,
                        conditionCode = details.conditionCode ?: inv.conditionCode ?: condModel?.code,
                        conditionDescription = condModel?.description,
                        certService = inv.certification?.service,
                        certGrade = inv.certification?.grade,
                    )
            val baselines = inv.referenceItemId?.let { valuationContext?.baselinesByRefId?.get(it) }.orEmpty()
            val preferredCatalogNames =
                if (valuationContext != null) {
                    org.edranor.omnix.feature.valuation.presentation.ValuationPreferencesStore
                        .resolvePreferredCatalogNames(
                            categoryId = categoryId,
                            countryId = countryId,
                            publishers = valuationContext.publishers,
                            categories = valuationContext.categories,
                            countryDefaultCatalogs = valuationContext.countryDefaultCatalogs,
                        )
                } else {
                    emptyList()
                }
            val itemCurrency = inv.currency ?: "USD"
            val itemBasis = org.edranor.omnix.feature.valuation.domain.ValuationBasis.fromCode(inv.valuationBasis)
            val crossStateFallback =
                org.edranor.omnix.feature.valuation.domain.CrossStateReplacementResolver
                    .resolveFallbackIfNeeded(
                        useCatalogBaseline =
                            (effectiveDefaults.useCatalogBaseline && inv.replacementValue == null) ||
                                itemBasis == org.edranor.omnix.feature.valuation.domain.ValuationBasis.CATALOG_RULE,
                        rules = valuationContext?.valuationRules.orEmpty(),
                        baselines = baselines,
                        categoryId = categoryId,
                        countryId = countryId,
                        issueYear = details.referenceItem?.issueYear?.toInt(),
                        marketState = inferredMarketState,
                        targetCurrency = itemCurrency,
                        ratesToBase = valuationContext?.ratesToBase.orEmpty(),
                        preferredCatalogNames = preferredCatalogNames,
                    )
            val resolvedReplacement =
                resolveReportItemReplacement(
                    details = details,
                    itemCurrency = itemCurrency,
                    inferredMarketState = inferredMarketState,
                    baselines = baselines,
                    preferredCatalogNames = preferredCatalogNames,
                    effectiveDefaults = effectiveDefaults,
                    valuationContext = valuationContext,
                    crossStateFallback = crossStateFallback,
                )
            val confidence =
                resolveReportItemConfidence(
                    details = details,
                    itemBasis = itemBasis,
                    itemCurrency = itemCurrency,
                    inferredMarketState = inferredMarketState,
                    baselines = baselines,
                    preferredCatalogNames = preferredCatalogNames,
                    effectiveDefaults = effectiveDefaults,
                    valuationContext = valuationContext,
                    fallbackBaseline = crossStateFallback?.baseline,
                )
            mapOf(
                "purchasePrice" to details.purchasePrice,
                "currentValue" to details.currentValue,
                "replacementValue" to resolvedReplacement,
                "costAdditional" to inv.financialDetails?.costAdditional,
                "unrealizedGainLoss" to details.unrealizedGainLoss,
                "soldPrice" to details.soldPrice,
                "realizedGainLoss" to details.realizedGainLoss,
                "acquiredFrom" to (inv.acquiredFrom ?: ""),
                "valuationConfidence" to confidence,
            )
        }

    @Suppress("LongParameterList")
    private fun resolveReportItemConfidence(
        details: InventoryItemDetailsModel,
        itemBasis: org.edranor.omnix.feature.valuation.domain.ValuationBasis,
        itemCurrency: String,
        inferredMarketState: String?,
        baselines: List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel>,
        preferredCatalogNames: List<String>,
        effectiveDefaults: org.edranor.omnix.feature.valuation.domain.ReplacementDefaults,
        valuationContext: ReportValuationContext?,
        fallbackBaseline: org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel?,
    ): String {
        val inv = details.inventoryItem
        val currentValueInBase =
            details.currentValue?.let { value ->
                org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.convertCurrency(
                    amount = value,
                    fromCurrency = itemCurrency,
                    toCurrency = valuationContext?.baseCurrency ?: itemCurrency,
                    ratesToBase = valuationContext?.ratesToBase.orEmpty(),
                ) ?: value
            }
        return org.edranor.omnix.feature.valuation.domain.ValuationConfidenceEvaluator
            .evaluate(
                currentValue = details.currentValue,
                basis = itemBasis,
                valuationLocked = inv.valuationLocked,
                valuationReviewedAt = inv.valuationReviewedAt,
                marketState = inferredMarketState,
                comps = inv.referenceItemId?.let { valuationContext?.compsByRefId?.get(it) }.orEmpty(),
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
                todayIso = valuationContext?.todayIso,
                fallbackBaseline = fallbackBaseline,
                isCertified = inv.certification != null,
                lowValueThreshold = effectiveDefaults.keyItemThreshold,
                currentValueInBase = currentValueInBase,
            ).level.displayLabel
    }

    @Suppress("LongParameterList")
    private fun resolveReportItemReplacement(
        details: InventoryItemDetailsModel,
        itemCurrency: String,
        inferredMarketState: String?,
        baselines: List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel>,
        preferredCatalogNames: List<String>,
        effectiveDefaults: org.edranor.omnix.feature.valuation.domain.ReplacementDefaults,
        valuationContext: ReportValuationContext?,
        crossStateFallback: org.edranor.omnix.feature.valuation.domain.CrossStateBaselineFallback?,
    ): Double? {
        val inv = details.inventoryItem
        return org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
            .resolveReplacementValue(
                targetCurrency = itemCurrency,
                ratesToBase = valuationContext?.ratesToBase.orEmpty(),
                defaults = effectiveDefaults,
                itemCurrency = itemCurrency,
                replacementValueOverride = inv.replacementValue,
                currentValue = details.currentValue,
                marketState = inferredMarketState,
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
                conditionMultiplier =
                    inv.conditionId?.let { valuationContext?.conditionMultipliersById?.get(it) }
                        ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER,
                unitsPerSpecimen = inv.unitsPerSpecimen,
                formatMultiplier = inv.formatMultiplier,
                crossStateFallback = crossStateFallback,
            )?.amount
    }

    private fun extractCertificationDetails(
        inv: org.edranor.omnix.feature.inventory.domain.InventoryItemModel,
        redactCertNumbers: Boolean,
    ): Map<String, Any?> {
        val cert = inv.certification
        val isCertified = cert != null && (!cert.service.isNullOrBlank() || !cert.certNumber.isNullOrBlank() || !cert.grade.isNullOrBlank())
        val certNum = if (redactCertNumbers) null else cert?.certNumber
        val certUrl = if (redactCertNumbers) null else cert?.url
        return mapOf(
            "isCertified" to isCertified,
            "certService" to (cert?.service ?: ""),
            "certNumber" to certNum,
            "certGrade" to (cert?.grade ?: ""),
            "certUrl" to certUrl,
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

    internal fun computeSummary(
        items: List<Map<String, Any?>>,
        redactFinancials: Boolean,
    ): Map<String, Any?> {
        val totalItems = items.size
        val totalQuantity = items.sumOf { (it["quantity"] as? Number)?.toInt() ?: 1 }
        val totalPurchaseCost = if (redactFinancials) 0.0 else items.sumOf { (it["purchasePrice"] as? Number)?.toDouble() ?: 0.0 }
        val totalCurrentValue = if (redactFinancials) 0.0 else items.sumOf { (it["currentValue"] as? Number)?.toDouble() ?: 0.0 }
        val totalReplacementValue = if (redactFinancials) 0.0 else items.sumOf { (it["replacementValue"] as? Number)?.toDouble() ?: 0.0 }
        val totalUnrealizedGain = if (redactFinancials) 0.0 else (totalCurrentValue - totalPurchaseCost)
        val totalSoldPrice = if (redactFinancials) 0.0 else items.sumOf { (it["soldPrice"] as? Number)?.toDouble() ?: 0.0 }
        val totalRealizedGain = if (redactFinancials) 0.0 else items.sumOf { (it["realizedGainLoss"] as? Number)?.toDouble() ?: 0.0 }
        val totalSoldCostBasis =
            if (redactFinancials) {
                0.0
            } else {
                items.filter { it["status"] == "SOLD" }.sumOf {
                    val purchase = (it["purchasePrice"] as? Number)?.toDouble() ?: 0.0
                    val additional = (it["costAdditional"] as? Number)?.toDouble() ?: 0.0
                    purchase + additional
                }
            }
        val ownedCount = items.count { it["status"] == "OWNED" }
        val wantedCount = items.count { it["status"] == "WANTED" }
        val soldCount = items.count { it["status"] == "SOLD" }
        val missingCount = items.count { it["status"] == "MISSING" }

        val netReturnPercentage =
            if (!redactFinancials && totalPurchaseCost > 0.0) {
                kotlin.math.round(((totalCurrentValue - totalPurchaseCost) / totalPurchaseCost) * 1000.0) / 10.0
            } else {
                0.0
            }

        val uniqueReferencesCount =
            items.mapNotNull { it["referenceId"] as? String }
                .filter { it.isNotBlank() }
                .distinct()
                .size
                .let { if (it > 0) it else totalItems }

        val certifiedItems =
            items.filter { item ->
                (item["isCertified"] as? Boolean) == true ||
                    !(item["certNumber"] as? String)?.trim().isNullOrEmpty() ||
                    !(item["certService"] as? String)?.trim().isNullOrEmpty()
            }

        val duplicateItems =
            items.filter { item ->
                val qty = (item["quantity"] as? Number)?.toInt() ?: 1
                val status = item["status"] as? String
                qty > 1 || status == "TRADED" || status == "FOR_SALE"
            }

        val (totalCertifiedValuation, totalCertifiedCost) = computeCertifiedTotals(certifiedItems, redactFinancials)
        val totalDuplicateValuation = computeDuplicateValuation(duplicateItems, redactFinancials)

        val completionPercentage =
            if (totalItems > 0) {
                kotlin.math.round((ownedCount.toDouble() / totalItems) * 1000.0) / 10.0
            } else {
                0.0
            }

        return mapOf(
            "totalItems" to totalItems,
            "totalQuantity" to totalQuantity,
            "totalPurchaseCost" to totalPurchaseCost,
            "totalCurrentValue" to totalCurrentValue,
            "totalReplacementValue" to totalReplacementValue,
            "totalUnrealizedGain" to totalUnrealizedGain,
            "totalSoldPrice" to totalSoldPrice,
            "totalRealizedGain" to totalRealizedGain,
            "totalSoldCostBasis" to totalSoldCostBasis,
            "ownedCount" to ownedCount,
            "wantedCount" to wantedCount,
            "soldCount" to soldCount,
            "missingCount" to missingCount,
            "netReturnPercentage" to netReturnPercentage,
            "uniqueReferencesCount" to uniqueReferencesCount,
            "topValuableItems" to computeTopValuableItems(items, redactFinancials),
            "countryBreakdown" to computeCountryBreakdown(items, totalItems, redactFinancials),
            "conditionBreakdown" to computeConditionBreakdown(items, totalItems),
            "certifiedItems" to certifiedItems,
            "certifiedCount" to certifiedItems.size,
            "totalCertifiedValuation" to totalCertifiedValuation,
            "totalCertifiedCost" to totalCertifiedCost,
            "duplicateItems" to duplicateItems,
            "duplicateCount" to duplicateItems.size,
            "totalDuplicateQuantity" to duplicateItems.sumOf { (it["quantity"] as? Number)?.toInt() ?: 1 },
            "totalDuplicateValuation" to totalDuplicateValuation,
            "locationGroups" to computeLocationGroups(items),
            "completionPercentage" to completionPercentage,
        ).withDualCaseAliases()
    }

    private fun computeCertifiedTotals(
        items: List<Map<String, Any?>>,
        redactFinancials: Boolean,
    ): Pair<Double, Double> {
        if (redactFinancials) return Pair(0.0, 0.0)
        val valSum =
            kotlin.math.round(
                items.sumOf { (it["currentValue"] as? Number)?.toDouble() ?: 0.0 } * 100.0,
            ) / 100.0
        val costSum =
            kotlin.math.round(
                items.sumOf { (it["purchasePrice"] as? Number)?.toDouble() ?: 0.0 } * 100.0,
            ) / 100.0
        return Pair(valSum, costSum)
    }

    private fun computeDuplicateValuation(
        items: List<Map<String, Any?>>,
        redactFinancials: Boolean,
    ): Double {
        if (redactFinancials) return 0.0
        return kotlin.math.round(
            items.sumOf {
                (it["currentValue"] as? Number)?.toDouble() ?: ((it["purchasePrice"] as? Number)?.toDouble() ?: 0.0)
            } * 100.0,
        ) / 100.0
    }

    private fun computeTopValuableItems(
        items: List<Map<String, Any?>>,
        redactFinancials: Boolean,
    ): List<Map<String, Any?>> {
        if (redactFinancials) return emptyList()
        return items.filter { (it["currentValue"] as? Number)?.toDouble() != null }
            .sortedByDescending { (it["currentValue"] as? Number)?.toDouble() ?: 0.0 }
            .take(10)
    }

    private fun computeCountryBreakdown(
        items: List<Map<String, Any?>>,
        totalItems: Int,
        redactFinancials: Boolean,
    ): List<Map<String, Any?>> =
        items.groupBy { (it["countryName"] as? String)?.ifBlank { "Unknown" } ?: "Unknown" }
            .map { (country, itemList) ->
                val count = itemList.size
                val valSum =
                    if (redactFinancials) {
                        0.0
                    } else {
                        kotlin.math.round(
                            itemList.sumOf {
                                (it["currentValue"] as? Number)?.toDouble() ?: 0.0
                            } * 100.0,
                        ) / 100.0
                    }
                val percentage = if (totalItems > 0) kotlin.math.round((count.toDouble() / totalItems) * 1000.0) / 10.0 else 0.0
                mapOf(
                    "country" to country,
                    "count" to count,
                    "totalValue" to valSum,
                    "percentage" to percentage,
                )
            }
            .sortedByDescending { (it["count"] as? Int) ?: 0 }

    private fun computeConditionBreakdown(
        items: List<Map<String, Any?>>,
        totalItems: Int,
    ): List<Map<String, Any?>> =
        items.groupBy {
            (it["conditionName"] as? String)?.ifBlank { null }
                ?: (it["conditionCode"] as? String)?.ifBlank { null }
                ?: "Unspecified"
        }
            .map { (condition, itemList) ->
                val count = itemList.size
                val percentage = if (totalItems > 0) kotlin.math.round((count.toDouble() / totalItems) * 1000.0) / 10.0 else 0.0
                mapOf(
                    "condition" to condition,
                    "count" to count,
                    "percentage" to percentage,
                )
            }
            .sortedByDescending { (it["count"] as? Int) ?: 0 }

    private fun computeLocationGroups(items: List<Map<String, Any?>>): List<Map<String, Any?>> =
        items.groupBy { (it["locationName"] as? String)?.ifBlank { "Unassigned Location" } ?: "Unassigned Location" }
            .map { (locName, locItems) ->
                mapOf(
                    "locationName" to locName,
                    "items" to locItems,
                    "count" to locItems.size,
                )
            }
}
