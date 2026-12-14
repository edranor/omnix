package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ToolExecutor
import org.edranor.omnix.feature.catalog.domain.ToolUpdateHelper
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Use case for executing custom tools against single or multiple catalog items.
 *
 * @property toolExecutor Service for invoking external tools.
 * @property repository Repository for updating modified catalog items.
 * @property imageRepository Optional repository for storing images created by tools.
 * @property reportsRepository Optional repository for loading reports requested by plugins.
 * @property generateReportUseCase Optional use case for generating reports requested by plugins.
 * @property imageSimilaritySearchEngine Optional search engine for visual image similarity matching.
 */
class ExecuteToolUseCase(
    private val toolExecutor: ToolExecutor,
    private val repository: ReferenceItemsRepository,
    private val imageRepository: ImageRepository? = null,
    private val reportsRepository: ReportsRepository? = null,
    private val generateReportUseCase: GenerateReportUseCase? = null,
    private val imageSimilaritySearchEngine: org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine? = null,
) {
    /**
     * Executes a tool against an individual reference item and updates the item if instructed.
     *
     * @param tool The custom tool to execute.
     * @param item The target reference item.
     * @return [ExecuteToolResult] containing execution feedback and the updated item if modified.
     */
    suspend fun execute(
        tool: CustomTool,
        item: ReferenceItemModel,
    ): ExecuteToolResult {
        val response = toolExecutor.execute(tool, item) ?: return ExecuteToolResult(null, null, null)

        var errorMessage = response.errorMessage
        var displayMessage = response.displayMessage
        var updatedItem: ReferenceItemModel? = null

        val updates =
            if (response.action == "UPDATE_ITEM") {
                response.updates
            } else if (response.action == "UPDATE_ITEMS") {
                response.bulkUpdates?.get(item.id)
            } else {
                null
            }

        if (updates != null && updates.isNotEmpty()) {
            val intermediateItem = ToolUpdateHelper.applyUpdates(item, updates)
            val newDenomName = updates["denomination_name"]
            val isDenomChanged = newDenomName != null && newDenomName != item.denominationName
            val hasNewImage = updates.containsKey("new_image_base64")

            if (intermediateItem != item || isDenomChanged || hasNewImage) {
                applyUpdateToRepository(item, updates)
                errorMessage = processNewImage(intermediateItem, updates, errorMessage)
            }
            // Always reload from repository when the plugin signaled UPDATE_ITEM / UPDATE_ITEMS,
            // since plugins (e.g. enrich_catalog.py) may have written publisher codes directly to SQLite.
            updatedItem = repository.getReferenceItemById(item.id).firstOrNull()
        }

        val triggeredReports = triggerRequestedReports(response.triggerReports, response.reportParameters)
        val phash = response.phash
        val dhash = response.dhash
        val visualSearchPayload =
            if (response.action == "IMAGE_SEARCH" && phash != null && dhash != null) {
                val phashes = response.queryPhashes?.takeIf { it.isNotEmpty() } ?: listOf(phash)
                val dhashes = response.queryDhashes?.takeIf { it.isNotEmpty() } ?: listOf(dhash)
                val queryColorHist =
                    response.colorHistBase64?.let {
                        try {
                            Base64.decode(it)
                        } catch (_: Exception) {
                            null
                        }
                    }
                val queryOrbDescriptors =
                    response.orbDescriptorsBase64?.let {
                        try {
                            Base64.decode(it)
                        } catch (_: Exception) {
                            null
                        }
                    }
                val matches =
                    imageSimilaritySearchEngine?.findSimilar(
                        queryPhashes = phashes,
                        queryDhashes = dhashes,
                        queryAspectRatio = response.aspectRatio,
                        queryColorHist = queryColorHist,
                        queryOrbDescriptors = queryOrbDescriptors,
                        queryCartouchePhash = response.cartouchePhash,
                        queryCartoucheDhash = response.cartoucheDhash,
                        queryText = response.queryText,
                    ) ?: emptyList()
                org.edranor.omnix.feature.catalog.domain.VisualSearchPayload(
                    queryImageBase64 = response.queryImageBase64,
                    queryPhash = phash,
                    queryDhash = dhash,
                    matches = matches,
                    queryAspectRatio = response.aspectRatio,
                    queryColorHistBase64 = response.colorHistBase64,
                    queryOrbDescriptorsBase64 = response.orbDescriptorsBase64,
                    queryCartouchePhash = response.cartouchePhash,
                    queryCartoucheDhash = response.cartoucheDhash,
                    queryText = response.queryText,
                )
            } else {
                null
            }

        val aiIdentification = response.aiIdentification
        val aiQueryImageBase64 =
            if (response.action == "AI_IDENTIFY" || response.aiIdentification != null) {
                response.queryImageBase64
            } else {
                null
            }

        return ExecuteToolResult(
            errorMessage = errorMessage,
            displayMessage = displayMessage,
            updatedItem = updatedItem,
            triggeredReports = triggeredReports,
            visualSearchPayload = visualSearchPayload,
            aiIdentification = aiIdentification,
            aiQueryImageBase64 = aiQueryImageBase64,
        )
    }

    /**
     * Executes a tool against multiple reference items and applies bulk changes.
     *
     * @param tool The custom tool to execute.
     * @param items List of target reference items.
     * @return [ExecuteBulkResult] containing execution status and number of modified items.
     */
    suspend fun executeBulk(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ): ExecuteBulkResult {
        val response = toolExecutor.executeBulk(tool, items) ?: return ExecuteBulkResult(null, null, 0)
        val bulkUpdates = response.bulkUpdates
        val updatedCount =
            if (response.action == "UPDATE_ITEMS" && bulkUpdates != null) {
                applyBulkUpdates(items, bulkUpdates)
            } else {
                0
            }
        val triggeredReports = triggerRequestedReports(response.triggerReports, response.reportParameters)
        val phash = response.phash
        val dhash = response.dhash
        val visualSearchPayload =
            if (response.action == "IMAGE_SEARCH" && phash != null && dhash != null) {
                val phashes = response.queryPhashes?.takeIf { it.isNotEmpty() } ?: listOf(phash)
                val dhashes = response.queryDhashes?.takeIf { it.isNotEmpty() } ?: listOf(dhash)
                val queryColorHist =
                    response.colorHistBase64?.let {
                        try {
                            Base64.decode(it)
                        } catch (_: Exception) {
                            null
                        }
                    }
                val queryOrbDescriptors =
                    response.orbDescriptorsBase64?.let {
                        try {
                            Base64.decode(it)
                        } catch (_: Exception) {
                            null
                        }
                    }
                val matches =
                    imageSimilaritySearchEngine?.findSimilar(
                        queryPhashes = phashes,
                        queryDhashes = dhashes,
                        queryAspectRatio = response.aspectRatio,
                        queryColorHist = queryColorHist,
                        queryOrbDescriptors = queryOrbDescriptors,
                        queryCartouchePhash = response.cartouchePhash,
                        queryCartoucheDhash = response.cartoucheDhash,
                        queryText = response.queryText,
                    ) ?: emptyList()
                org.edranor.omnix.feature.catalog.domain.VisualSearchPayload(
                    queryImageBase64 = response.queryImageBase64,
                    queryPhash = phash,
                    queryDhash = dhash,
                    matches = matches,
                    queryAspectRatio = response.aspectRatio,
                    queryColorHistBase64 = response.colorHistBase64,
                    queryOrbDescriptorsBase64 = response.orbDescriptorsBase64,
                    queryCartouchePhash = response.cartouchePhash,
                    queryCartoucheDhash = response.cartoucheDhash,
                    queryText = response.queryText,
                )
            } else {
                null
            }

        val aiIdentification = response.aiIdentification
        val aiQueryImageBase64 =
            if (response.action == "AI_IDENTIFY" || response.aiIdentification != null) {
                response.queryImageBase64
            } else {
                null
            }

        return ExecuteBulkResult(
            errorMessage = response.errorMessage,
            displayMessage = response.displayMessage,
            updatedCount = updatedCount,
            triggeredReports = triggeredReports,
            visualSearchPayload = visualSearchPayload,
            aiIdentification = aiIdentification,
            aiQueryImageBase64 = aiQueryImageBase64,
        )
    }

    /**
     * Repeats a visual similarity search using the stored visual search payload.
     * Re-queries the catalog database using the existing extracted query features.
     *
     * @param payload The existing [org.edranor.omnix.feature.catalog.domain.VisualSearchPayload] containing query visual features.
     * @return Updated [org.edranor.omnix.feature.catalog.domain.VisualSearchPayload] with newly ranked candidate matches.
     */
    fun repeatVisualSearch(
        payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload,
    ): org.edranor.omnix.feature.catalog.domain.VisualSearchPayload? {
        val engine = imageSimilaritySearchEngine ?: return null
        val queryColorHist =
            payload.queryColorHistBase64?.let {
                try {
                    Base64.decode(it)
                } catch (_: Exception) {
                    null
                }
            }
        val queryOrbDescriptors =
            payload.queryOrbDescriptorsBase64?.let {
                try {
                    Base64.decode(it)
                } catch (_: Exception) {
                    null
                }
            }
        val matches =
            engine.findSimilar(
                queryPhash = payload.queryPhash,
                queryDhash = payload.queryDhash,
                queryAspectRatio = payload.queryAspectRatio,
                queryColorHist = queryColorHist,
                queryOrbDescriptors = queryOrbDescriptors,
                queryCartouchePhash = payload.queryCartouchePhash,
                queryCartoucheDhash = payload.queryCartoucheDhash,
                queryText = payload.queryText,
            ) ?: emptyList()

        return payload.copy(matches = matches)
    }

    private suspend fun applyBulkUpdates(
        items: List<ReferenceItemModel>,
        bulkUpdates: Map<String, Map<String, String>>,
    ): Int {
        var updatedCount = 0
        val itemMap = items.associateBy { it.id }
        for ((itemId, updates) in bulkUpdates) {
            val item = itemMap[itemId] ?: continue
            val intermediateItem = ToolUpdateHelper.applyUpdates(item, updates)
            val newDenomName = updates["denomination_name"]
            val isDenomChanged = newDenomName != null && newDenomName != item.denominationName
            if (intermediateItem != item || isDenomChanged) {
                applyUpdateToRepository(item, updates)
                updatedCount++
            }
        }
        return updatedCount
    }

    private suspend fun applyUpdateToRepository(
        item: ReferenceItemModel,
        updates: Map<String, String>,
    ): ReferenceItemModel {
        val intermediateItem = ToolUpdateHelper.applyUpdates(item, updates)

        val detailsJsonObject =
            kotlinx.serialization.json.JsonObject(
                intermediateItem.details.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
            )
        val detailsJsonString = detailsJsonObject.toString()

        var finalCountryId = intermediateItem.countryId?.value
        val newCountryName = updates["country_name"] ?: updates["country"]
        if (newCountryName != null && newCountryName != item.countryName) {
            finalCountryId = repository.getOrCreateCountryId(newCountryName)
        }

        var finalDenominationId = intermediateItem.denominationId?.value
        val newDenomName = updates["denomination_name"]
        val newDenomSymbol = updates["denomination_symbol"]
        if (newDenomName != null) {
            val cId = finalCountryId ?: intermediateItem.countryId?.value
            if (cId != null) {
                finalDenominationId = repository.getOrCreateDenominationId(newDenomName, cId, newDenomSymbol)
            }
        }

        repository.updateReferenceItem(
            id = intermediateItem.id,
            title = intermediateItem.title,
            subject = intermediateItem.subject,
            issueYear = intermediateItem.issueYear,
            issueDate = intermediateItem.issueDate,
            issueDateNum = intermediateItem.issueDateNum,
            faceValue = intermediateItem.faceValue,
            faceValueNum = intermediateItem.faceValueNum,
            faceValueInscription = intermediateItem.faceValueInscription,
            additionalText = intermediateItem.additionalText,
            denominationId = finalDenominationId,
            detailsJson = detailsJsonString,
            majorVariantRootSourceId = intermediateItem.majorVariantRootSourceId?.value,
            majorVariantRootSourceRef = intermediateItem.majorVariantRootSourceRef,
            minorVariantRootSourceId = intermediateItem.minorVariantRootSourceId?.value,
            minorVariantRootSourceRef = intermediateItem.minorVariantRootSourceRef,
            overprintRootSourceId = intermediateItem.overprintRootSourceId?.value,
            overprintRootSourceRef = intermediateItem.overprintRootSourceRef,
            catalogs = null,
            countryId = finalCountryId,
        )

        return intermediateItem
    }

    private suspend fun processNewImage(
        intermediateItem: ReferenceItemModel,
        updates: Map<String, String>,
        currentErrorMessage: String?,
    ): String? {
        val newImageBase64 = updates["new_image_base64"] ?: return currentErrorMessage
        val isStamp =
            intermediateItem.categoryId?.value?.contains("stamp", ignoreCase = true) == true ||
                intermediateItem.categoryCode?.contains("stamp", ignoreCase = true) == true ||
                intermediateItem.categoryName?.contains("stamp", ignoreCase = true) == true
        val isAltImage = isStamp && updates["new_image_is_alt_image"] == "1"

        return try {
            @OptIn(ExperimentalEncodingApi::class)
            val imageBytes = Base64.decode(newImageBase64)
            imageRepository?.insertImage(
                itemId = intermediateItem.id,
                imageData = imageBytes,
                isPrimary = false,
                isAltImage = if (isAltImage) 1L else 0L,
                sortOrder = 0,
            )
            currentErrorMessage
        } catch (e: Exception) {
            currentErrorMessage?.let { "$it\nFailed to process returned image: ${e.message}" }
                ?: "Failed to process returned image: ${e.message}"
        }
    }

    private suspend fun triggerRequestedReports(
        reportRequests: List<kotlinx.serialization.json.JsonElement>?,
        globalParameters: Map<String, kotlinx.serialization.json.JsonElement>? = null,
    ): List<String> {
        val repo = reportsRepository
        val generator = generateReportUseCase
        if (reportRequests.isNullOrEmpty() || repo == null || generator == null) {
            return emptyList()
        }
        val baseParams = globalParameters?.mapValues { it.value.toAny() } ?: emptyMap()
        val triggered = mutableListOf<String>()

        for (elem in reportRequests) {
            try {
                val (ref, itemParams) = parseReportRequest(elem)
                if (ref.isBlank()) continue
                val report = repo.getReportDefinitionByRef(ref) ?: continue
                if (report.allowPluginTrigger) {
                    generator.invoke(report, customParameters = baseParams + itemParams)
                    triggered.add(report.name)
                } else {
                    OmnixLogger.d(
                        "ExecuteToolUseCase",
                        "Report '${report.name}' has plugin triggers disabled (allowPluginTrigger = false)",
                    )
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                OmnixLogger.w("ExecuteToolUseCase", "Failed to trigger report from plugin response: ${e.message}")
            }
        }
        return triggered
    }

    private fun parseReportRequest(elem: kotlinx.serialization.json.JsonElement): Pair<String, Map<String, Any?>> =
        when (elem) {
            is kotlinx.serialization.json.JsonPrimitive -> elem.content to emptyMap()
            is kotlinx.serialization.json.JsonObject -> {
                val r =
                    elem["report"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                        ?: elem["code"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                        ?: elem["name"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                        ?: elem["id"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                        ?: ""
                val rawParams =
                    elem["parameters"] as? kotlinx.serialization.json.JsonObject
                        ?: elem["params"] as? kotlinx.serialization.json.JsonObject
                val p = rawParams?.mapValues { it.value.toAny() } ?: emptyMap()
                r to p
            }
            else -> "" to emptyMap()
        }
}

private fun kotlinx.serialization.json.JsonElement.toAny(): Any? =
    when (this) {
        is kotlinx.serialization.json.JsonPrimitive -> {
            if (isString) {
                content
            } else {
                content.toBooleanStrictOrNull()
                    ?: content.toLongOrNull()
                    ?: content.toDoubleOrNull()
                    ?: content
            }
        }
        is kotlinx.serialization.json.JsonArray -> map { it.toAny() }
        is kotlinx.serialization.json.JsonObject -> mapValues { it.value.toAny() }
        is kotlinx.serialization.json.JsonNull -> null
    }

/**
 * Result of executing a custom tool on an individual item.
 *
 * @property errorMessage Error message if execution failed.
 * @property displayMessage User-facing message to display.
 * @property updatedItem The updated reference item if modifications were made.
 * @property triggeredReports Names of reports triggered and executed by the plugin.
 * @property visualSearchPayload Visual similarity search results if plugin triggered an image search.
 * @property aiIdentification Philatelic stamp identification data from Gemini AI.
 * @property aiQueryImageBase64 Base64 data URI of the query stamp image used for AI identification.
 */
data class ExecuteToolResult(
    val errorMessage: String?,
    val displayMessage: String?,
    val updatedItem: ReferenceItemModel?,
    val triggeredReports: List<String> = emptyList(),
    val visualSearchPayload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload? = null,
    val aiIdentification: org.edranor.omnix.core.domain.tools.AiIdentificationData? = null,
    val aiQueryImageBase64: String? = null,
)

/**
 * Result of executing a custom tool in bulk across multiple items.
 *
 * @property errorMessage Error message if execution failed.
 * @property displayMessage User-facing message to display.
 * @property updatedCount Count of items updated by the tool.
 * @property triggeredReports Names of reports triggered and executed by the plugin.
 * @property visualSearchPayload Visual similarity search results if plugin triggered an image search.
 * @property aiIdentification Philatelic stamp identification data from Gemini AI.
 * @property aiQueryImageBase64 Base64 data URI of the query stamp image used for AI identification.
 */
data class ExecuteBulkResult(
    val errorMessage: String?,
    val displayMessage: String?,
    val updatedCount: Int,
    val triggeredReports: List<String> = emptyList(),
    val visualSearchPayload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload? = null,
    val aiIdentification: org.edranor.omnix.core.domain.tools.AiIdentificationData? = null,
    val aiQueryImageBase64: String? = null,
)
