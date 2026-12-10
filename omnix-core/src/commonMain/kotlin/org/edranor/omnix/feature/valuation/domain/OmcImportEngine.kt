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

package org.edranor.omnix.feature.valuation.domain

import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SetValuationEngine
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import kotlin.math.abs

/**
 * Context bundle passed to [OmcImportEngine.buildPreview] containing workspace reference data.
 */
data class OmcPreviewContext(
    val referenceItems: List<ReferenceItemModel>,
    val countries: List<CountryModel>,
    val publishers: List<PublisherModel>,
    val countryDefaultCatalogs: List<CountryDefaultCatalog> = emptyList(),
    val existingCompsByRefId: Map<String, List<MarketCompModel>> = emptyMap(),
    val sets: List<CollectibleSetModel> = emptyList(),
    val setMembersBySetId: Map<String, Set<String>> = emptyMap(),
    val existingSetValuationsBySetId: Map<String, List<CollectibleSetValuationModel>> = emptyMap(),
)

/**
 * Context bundle passed to [OmcImportEngine.buildInventoryApplyPreview] for computing specimen updates.
 */
data class OmcApplyPreviewContext(
    val inventoryItems: List<InventoryItemModel>,
    val referenceItemsById: Map<String, ReferenceItemModel>,
    val existingCompsByRefId: Map<String, List<MarketCompModel>>,
    val setItemsBySetId: Map<String, List<CollectibleSetItemModel>>,
    val baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
    val conditionsById: Map<Long, ConditionModel> = emptyMap(),
    val ratesToBase: Map<String, Double> = emptyMap(),
    val baseCurrency: String = "USD",
    val protectedStorefrontIds: Set<String> = emptySet(),
    val valuationRoundingStep: Double = ValuationWorkbenchEngine.DEFAULT_VALUATION_ROUNDING_STEP,
    val todayIso: String? = null,
)

/**
 * Pure Kotlin domain engine for parsing, matching, and applying Omnix Market Comps (OMC)
 * feeds (`"format": "omnix_market_comps_v1"`).
 */
@Suppress("TooManyFunctions")
object OmcImportEngine {
    private val omcJson = Json { ignoreUnknownKeys = true }

    private val OWNED_STATUSES =
        setOf(
            InventoryStatus.OWNED,
            InventoryStatus.FOR_SALE,
            InventoryStatus.IN_TRANSIT,
        )

    private val STATE_ALIASES: Map<String, String> =
        mapOf(
            "u" to "used",
            "used" to "used",
            "fu" to "used",
            "vfu" to "used",
            "cto" to "cto",
            "um" to "mint_unhinged",
            "umm" to "mint_unhinged",
            "mnh" to "mint_unhinged",
            "mint_unhinged" to "mint_unhinged",
            "mh" to "mint_hinged",
            "mm" to "mint_hinged",
            "lmm" to "mint_hinged",
            "mint_hinged" to "mint_hinged",
            "mng" to "mint_no_gum",
            "mint_no_gum" to "mint_no_gum",
            "c" to "on_cover",
            "cover" to "on_cover",
            "fdc" to "on_cover",
            "on_cover" to "on_cover",
        )

    /**
     * Parses and validates an Omnix Market Comps JSON payload (`"format": "omnix_market_comps_v1"`).
     */
    fun parseOmcJson(rawContent: String): OmcParseResult {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return OmcParseResult(error = "OMC file is empty.")
        }
        val doc =
            try {
                omcJson.decodeFromString<OmcDocument>(trimmed)
            } catch (e: Exception) {
                return OmcParseResult(error = "Invalid OMC JSON: ${e.message ?: "parse error"}")
            }
        if (!doc.format.equals(OMC_FORMAT_V1, ignoreCase = true)) {
            val found = doc.format.ifBlank { "<missing>" }
            return OmcParseResult(error = "Unsupported format '$found'. Expected '$OMC_FORMAT_V1'.")
        }
        val warnings = mutableListOf<String>()
        if (doc.comps.isEmpty()) {
            warnings.add("OMC document contains 0 comparable sale entries.")
        }
        return OmcParseResult(document = doc, warnings = warnings)
    }

    /**
     * Matches parsed OMC entries against workspace reference items and collectible sets,
     * computing deduplication status and fault flags for pre-flight user approval.
     */
    fun buildPreview(
        parseResult: OmcParseResult,
        context: OmcPreviewContext,
        options: OmcImportOptions = OmcImportOptions(),
    ): OmcImportPreview {
        val doc = parseResult.document
        if (doc == null || parseResult.error != null) {
            return OmcImportPreview(
                sourceName = "",
                eventDate = "",
                currency = "GBP",
                totalEntriesInFeed = 0,
                singleMatches = emptyList(),
                setMatches = emptyList(),
                unmatchedRows = emptyList(),
                parseWarnings = parseResult.warnings,
                error = parseResult.error ?: "Unable to parse OMC document.",
            )
        }

        val scopedRefs =
            context.referenceItems.filter { ref ->
                options.categoryId.isNullOrBlank() || ref.categoryId?.value == options.categoryId
            }
        val scopedSets =
            context.sets.filter { set ->
                options.categoryId.isNullOrBlank() || set.categoryId == options.categoryId
            }
        val catalogIndex = OmcStrictCatalogIndex(scopedRefs, context.publishers, context.countryDefaultCatalogs)
        val setMatcher = OmcSetRangeMatcher(scopedSets, context.setMembersBySetId, scopedRefs.associateBy { it.id }, catalogIndex)

        val defaultSource = doc.sourceName.trim().ifBlank { doc.auctionHouse?.trim().orEmpty().ifBlank { "Auction Import" } }
        val defaultCurrency = doc.currency.trim().uppercase().ifBlank { "GBP" }
        val defaultDate = doc.eventDate.trim()
        val defaultSystem =
            options.defaultCatalogSystemOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: doc.defaultCatalogSystem?.trim()?.takeIf { it.isNotEmpty() }

        val runtime =
            PreviewMatchRuntime(
                countryResolver = OmcCountryResolver(context.countries),
                catalogIndex = catalogIndex,
                setMatcher = setMatcher,
                existingCompsByRefId = context.existingCompsByRefId,
                existingSetValuationsBySetId = context.existingSetValuationsBySetId,
                defaultSource = defaultSource,
                defaultCurrency = defaultCurrency,
                defaultDate = defaultDate,
                defaultSystem = defaultSystem,
                includeSets = options.includeSets,
            )

        for (entry in doc.comps) {
            processOmcEntry(entry, runtime)
        }

        return OmcImportPreview(
            sourceName = defaultSource,
            eventDate = defaultDate,
            currency = defaultCurrency,
            totalEntriesInFeed = doc.comps.size,
            singleMatches = runtime.singleMatches.distinctBy { it.rowKey },
            setMatches = runtime.setMatches.distinctBy { it.rowKey },
            unmatchedRows = runtime.unmatched,
            parseWarnings = parseResult.warnings,
        )
    }

    /**
     * Computes pre-flight inventory valuation updates resulting from committing [selectedSingles]
     * and [selectedSets].
     */
    fun buildInventoryApplyPreview(
        selectedSingles: List<OmcSingleMatchPreviewRow>,
        selectedSets: List<OmcSetMatchPreviewRow>,
        context: OmcApplyPreviewContext,
    ): List<OmcInventoryApplyPreviewItem> {
        val ownedItems = context.inventoryItems.filter { it.status in OWNED_STATUSES }
        if (ownedItems.isEmpty()) return emptyList()

        val resultByInvId = linkedMapOf<String, OmcInventoryApplyPreviewItem>()
        val compsByRef = context.existingCompsByRefId.mapValues { it.value.toMutableList() }.toMutableMap()
        val itemsByRef = ownedItems.groupBy { it.referenceItemId }

        collectSingleCompApplyProposals(selectedSingles, itemsByRef, compsByRef, context, resultByInvId)
        collectSetProrataApplyProposals(selectedSets, itemsByRef, compsByRef, context, resultByInvId)

        return resultByInvId.values.sortedWith(
            compareBy<OmcInventoryApplyPreviewItem> { it.isLockedOrProtected }
                .thenBy { it.title.lowercase() },
        )
    }

    /** Converts an approved [OmcSingleMatchPreviewRow] into a persistable [MarketCompModel]. */
    fun toMarketCompModel(row: OmcSingleMatchPreviewRow): MarketCompModel =
        MarketCompModel(
            referenceItemId = row.referenceItemId,
            marketState = row.marketState,
            gradeLabel = row.gradeLabel,
            salePrice = row.salePrice,
            shippingCost = row.shippingCost,
            currencyCode = row.currencyCode,
            saleDate = row.saleDate,
            sourceName = row.sourceName,
            sourceUrl = row.sourceUrl,
            isExcluded = false,
            isPinned = false,
            notes = formatCompNotes(row.lotNumber, row.description, row.catalogValue, row.faultTags),
        )

    /** Builds a deterministic note string containing `Lot #<lotNumber>` for deduplication. */
    fun formatCompNotes(
        lotNumber: String,
        description: String,
        catalogValue: Double?,
        faultTags: List<String>,
    ): String {
        val parts = mutableListOf<String>()
        if (lotNumber.isNotBlank()) parts.add("Lot #$lotNumber")
        if (catalogValue != null && catalogValue > 0.0) {
            parts.add("Cat. £${org.edranor.omnix.core.utils.formatTwoDecimals(catalogValue)}")
        }
        if (faultTags.isNotEmpty()) parts.add("Faults: ${faultTags.joinToString(", ")}")
        if (description.isNotBlank()) parts.add(description.take(220))
        return parts.joinToString(" | ")
    }

    /** Formats notes for a persisted [CollectibleSetValuationModel] from an OMC set lot. */
    fun formatSetValuationNotes(row: OmcSetMatchPreviewRow): String {
        val parts = mutableListOf(row.sourceName)
        if (row.lotNumber.isNotBlank()) parts.add("Lot #${row.lotNumber}")
        parts.add("State: ${row.marketState}")
        if (row.rawCatalogRange.isNotBlank()) parts.add("Range: ${row.rawCatalogRange}")
        if (row.faultTags.isNotEmpty()) parts.add("Faults: ${row.faultTags.joinToString(", ")}")
        return parts.joinToString(" | ")
    }

    private data class PreviewMatchRuntime(
        val countryResolver: OmcCountryResolver,
        val catalogIndex: OmcStrictCatalogIndex,
        val setMatcher: OmcSetRangeMatcher,
        val existingCompsByRefId: Map<String, List<MarketCompModel>>,
        val existingSetValuationsBySetId: Map<String, List<CollectibleSetValuationModel>>,
        val defaultSource: String,
        val defaultCurrency: String,
        val defaultDate: String,
        val defaultSystem: String?,
        val includeSets: Boolean,
        val singleMatches: MutableList<OmcSingleMatchPreviewRow> = mutableListOf(),
        val setMatches: MutableList<OmcSetMatchPreviewRow> = mutableListOf(),
        val unmatched: MutableList<OmcUnmatchedRow> = mutableListOf(),
    )

    private fun processOmcEntry(
        entry: OmcCompEntry,
        rt: PreviewMatchRuntime,
    ) {
        if (entry.salePrice <= 0.0) return
        val scope = entry.lotScope.trim().lowercase().ifBlank { "single" }
        if (scope != "single" && !(rt.includeSets && scope == "set")) return

        val currency = entry.currency?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: rt.defaultCurrency
        val saleDate = entry.saleDate?.trim()?.takeIf { it.isNotEmpty() } ?: rt.defaultDate
        val marketState = normalizeMarketState(entry.marketState)
        val catalogSystem = entry.catalogSystem?.trim()?.takeIf { it.isNotEmpty() } ?: rt.defaultSystem
        val rawCode = entry.catalogCode?.trim().orEmpty()

        val resolvedCountryIds = rt.countryResolver.resolveCountryIds(entry.country)
        if (entry.country.isNotBlank() && resolvedCountryIds.isEmpty()) {
            rt.unmatched.add(
                OmcUnmatchedRow(
                    lotNumber = entry.lotNumber,
                    country = entry.country,
                    rawCatalogCode = rawCode,
                    lotScope = scope,
                    marketState = marketState,
                    salePrice = entry.salePrice,
                    currencyCode = currency,
                    reason = "Country '${entry.country}' not in workspace",
                ),
            )
            return
        }

        if (scope == "single") {
            matchSingleEntry(entry, resolvedCountryIds, catalogSystem, marketState, currency, saleDate, rt)
        } else if (scope == "set") {
            matchSetEntry(entry, resolvedCountryIds, catalogSystem, marketState, currency, saleDate, rt)
        }
    }

    @Suppress("LongParameterList")
    private fun matchSingleEntry(
        entry: OmcCompEntry,
        resolvedCountryIds: Set<String>,
        catalogSystem: String?,
        marketState: String,
        currency: String,
        saleDate: String,
        rt: PreviewMatchRuntime,
    ) {
        val rawCode = entry.catalogCode?.trim().orEmpty()
        if (rawCode.isEmpty()) {
            rt.unmatched.add(
                OmcUnmatchedRow(
                    entry.lotNumber,
                    entry.country,
                    "",
                    "single",
                    marketState,
                    entry.salePrice,
                    currency,
                    "Missing catalog code",
                ),
            )
            return
        }

        val candidates = rt.catalogIndex.findMatches(rawCode, resolvedCountryIds, catalogSystem)
        when {
            candidates.isEmpty() ->
                rt.unmatched.add(
                    OmcUnmatchedRow(
                        entry.lotNumber,
                        entry.country,
                        rawCode,
                        "single",
                        marketState,
                        entry.salePrice,
                        currency,
                        "No matching item for ${catalogSystem ?: "catalog"} '$rawCode'",
                    ),
                )
            candidates.size > 1 ->
                rt.unmatched.add(
                    OmcUnmatchedRow(
                        entry.lotNumber,
                        entry.country,
                        rawCode,
                        "single",
                        marketState,
                        entry.salePrice,
                        currency,
                        "Ambiguous (${candidates.size} items match '$rawCode')",
                    ),
                )
            else -> {
                val ref = candidates.first()
                val isDup =
                    rt.existingCompsByRefId[ref.id].orEmpty().any { comp ->
                        isDuplicateComp(comp, rt.defaultSource, entry.lotNumber, saleDate, marketState, entry.salePrice)
                    }
                rt.singleMatches.add(
                    OmcSingleMatchPreviewRow(
                        rowKey = "single|${ref.id}|${rt.defaultSource}|${entry.lotNumber}|$marketState",
                        referenceItemId = ref.id,
                        title = ref.displayTitle.ifBlank { ref.title ?: "Untitled Item" },
                        countryName = ref.displayCountry ?: entry.country,
                        matchedCatalogCode = rt.catalogIndex.bestDisplayCode(ref, catalogSystem) ?: ref.catalogCode ?: rawCode,
                        rawCatalogCode = rawCode,
                        lotNumber = entry.lotNumber,
                        marketState = marketState,
                        salePrice = entry.salePrice,
                        shippingCost = entry.shippingCost,
                        currencyCode = currency,
                        saleDate = saleDate,
                        sourceName = rt.defaultSource,
                        sourceUrl = entry.sourceUrl,
                        gradeLabel = entry.gradeLabel,
                        catalogValue = entry.catalogValue,
                        hasFaults = entry.hasFaults,
                        faultTags = entry.faultTags,
                        description = entry.description,
                        status = if (isDup) OmcMatchStatus.DUPLICATE else OmcMatchStatus.NEW,
                    ),
                )
            }
        }
    }

    @Suppress("LongParameterList")
    private fun matchSetEntry(
        entry: OmcCompEntry,
        resolvedCountryIds: Set<String>,
        catalogSystem: String?,
        marketState: String,
        currency: String,
        saleDate: String,
        rt: PreviewMatchRuntime,
    ) {
        val rawRange = entry.catalogCode?.trim().orEmpty()
        val parsedRange = OmcNormalization.parseRangeBounds(entry.rangeStart, entry.rangeEnd, rawRange)
        if (parsedRange == null) {
            rt.unmatched.add(
                OmcUnmatchedRow(
                    entry.lotNumber,
                    entry.country,
                    rawRange,
                    "set",
                    marketState,
                    entry.salePrice,
                    currency,
                    "Unparseable set range '$rawRange'",
                ),
            )
            return
        }

        val matches = rt.setMatcher.findMatchingSets(parsedRange, resolvedCountryIds, catalogSystem, entry.itemCount)
        when {
            matches.isEmpty() ->
                rt.unmatched.add(
                    OmcUnmatchedRow(
                        entry.lotNumber,
                        entry.country,
                        rawRange,
                        "set",
                        marketState,
                        entry.salePrice,
                        currency,
                        "No matching CollectibleSet for range ${parsedRange.display}",
                    ),
                )
            matches.size > 1 ->
                rt.unmatched.add(
                    OmcUnmatchedRow(
                        entry.lotNumber,
                        entry.country,
                        rawRange,
                        "set",
                        marketState,
                        entry.salePrice,
                        currency,
                        "Ambiguous set range (${matches.size} sets match ${parsedRange.display})",
                    ),
                )
            else -> {
                val match = matches.first()
                val isDup =
                    rt.existingSetValuationsBySetId[match.set.id].orEmpty().any { v ->
                        v.valuationType.equals("MARKET", ignoreCase = true) &&
                            v.notes.orEmpty().contains(rt.defaultSource, ignoreCase = true) &&
                            (entry.lotNumber.isBlank() || v.notes.orEmpty().contains("Lot #${entry.lotNumber}", ignoreCase = true))
                    }
                rt.setMatches.add(
                    OmcSetMatchPreviewRow(
                        rowKey = "set|${match.set.id}|${rt.defaultSource}|${entry.lotNumber}|$marketState",
                        setId = match.set.id,
                        setName = match.set.name,
                        countryName = entry.country,
                        lotNumber = entry.lotNumber,
                        rawCatalogRange = rawRange.ifBlank { parsedRange.display },
                        matchedMemberCount = match.matchedMembers,
                        totalSetMemberCount = match.totalMembers,
                        marketState = marketState,
                        salePrice = entry.salePrice,
                        currencyCode = currency,
                        saleDate = saleDate,
                        sourceName = rt.defaultSource,
                        catalogValue = entry.catalogValue,
                        hasFaults = entry.hasFaults,
                        faultTags = entry.faultTags,
                        description = entry.description,
                        status = if (isDup) OmcMatchStatus.DUPLICATE else OmcMatchStatus.NEW,
                    ),
                )
            }
        }
    }

    private fun collectSingleCompApplyProposals(
        selectedSingles: List<OmcSingleMatchPreviewRow>,
        itemsByRef: Map<String?, List<InventoryItemModel>>,
        compsByRef: MutableMap<String, MutableList<MarketCompModel>>,
        context: OmcApplyPreviewContext,
        resultByInvId: MutableMap<String, OmcInventoryApplyPreviewItem>,
    ) {
        val touchedRefStates = mutableSetOf<Pair<String, String>>()
        for (row in selectedSingles) {
            val stateNorm = row.marketState.trim().lowercase()
            touchedRefStates.add(row.referenceItemId to stateNorm)
            if (row.status == OmcMatchStatus.NEW) {
                compsByRef.getOrPut(row.referenceItemId) { mutableListOf() }.add(toMarketCompModel(row))
            }
        }
        for ((refId, stateNorm) in touchedRefStates) {
            val ref = context.referenceItemsById[refId] ?: continue
            val allComps = compsByRef[refId].orEmpty()
            for (inv in itemsByRef[refId].orEmpty()) {
                val proposal = buildSingleCompProposal(inv, ref, stateNorm, allComps, context) ?: continue
                resultByInvId[inv.id] = proposal
            }
        }
    }

    private fun buildSingleCompProposal(
        inv: InventoryItemModel,
        ref: ReferenceItemModel,
        stateNorm: String,
        allComps: List<MarketCompModel>,
        context: OmcApplyPreviewContext,
    ): OmcInventoryApplyPreviewItem? {
        val itemState = resolveInventoryMarketState(inv, context.conditionsById) ?: return null
        if (!itemState.equals(stateNorm, ignoreCase = true)) return null
        val invCurr = inv.currency?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val targetCurrency = invCurr ?: context.baseCurrency
        val summary =
            ValuationWorkbenchEngine
                .summarizeCompsByState(
                    comps = allComps,
                    targetCurrency = targetCurrency,
                    ratesToBase = context.ratesToBase,
                    roundingStep = context.valuationRoundingStep,
                    todayIso = context.todayIso,
                ).firstOrNull { it.marketState.equals(stateNorm, ignoreCase = true) }
                ?: return null
        val proposed = summary.median
        if (isNoOpChange(inv.currentValue, invCurr ?: targetCurrency, proposed, targetCurrency)) return null
        val (locked, lockReason) = resolveLockState(inv, context.protectedStorefrontIds)
        return OmcInventoryApplyPreviewItem(
            inventoryItemId = inv.id,
            referenceItemId = ref.id,
            title = ref.displayTitle.ifBlank { ref.title ?: "Untitled Item" },
            catalogCode = ref.catalogCode ?: ref.allCatalogs.firstOrNull()?.value,
            marketState = stateNorm,
            currentValue = inv.currentValue,
            currentCurrency = invCurr ?: targetCurrency,
            proposedValue = proposed,
            proposedCurrency = targetCurrency,
            basis = ValuationBasis.COMPS_MEDIAN,
            explanation = "Median of ${summary.includedCount} comparable sale(s) (${MarketStates.displayName(stateNorm)})",
            isLockedOrProtected = locked,
            lockReason = lockReason,
        )
    }

    private fun collectSetProrataApplyProposals(
        selectedSets: List<OmcSetMatchPreviewRow>,
        itemsByRef: Map<String?, List<InventoryItemModel>>,
        compsByRef: Map<String, List<MarketCompModel>>,
        context: OmcApplyPreviewContext,
        resultByInvId: MutableMap<String, OmcInventoryApplyPreviewItem>,
    ) {
        for (setRow in selectedSets) {
            val setItems = context.setItemsBySetId[setRow.setId].orEmpty()
            if (setItems.isEmpty()) continue
            val stateNorm = setRow.marketState.trim().lowercase()
            val enrichedItems = enrichSetItemsWithBaselines(setItems, stateNorm, context.baselinesByRefId)
            val setCurrency = setRow.currencyCode.trim().uppercase().ifBlank { context.baseCurrency }
            val allocated = SetValuationEngine.distributeValuation(setRow.salePrice, enrichedItems, mode = "AUTO")
            applySetAllocations(allocated, setRow, stateNorm, setCurrency, itemsByRef, compsByRef, context, resultByInvId)
        }
    }

    @Suppress("LongParameterList")
    private fun applySetAllocations(
        allocated: Map<String, Double>,
        setRow: OmcSetMatchPreviewRow,
        stateNorm: String,
        setCurrency: String,
        itemsByRef: Map<String?, List<InventoryItemModel>>,
        compsByRef: Map<String, List<MarketCompModel>>,
        context: OmcApplyPreviewContext,
        resultByInvId: MutableMap<String, OmcInventoryApplyPreviewItem>,
    ) {
        for ((refId, allocAmount) in allocated) {
            if (allocAmount <= 0.0) continue
            val ref = context.referenceItemsById[refId] ?: continue
            val hasDirectComp =
                compsByRef[refId].orEmpty().any { !it.isExcluded && it.marketState.equals(stateNorm, ignoreCase = true) }
            if (hasDirectComp) continue
            for (inv in itemsByRef[refId].orEmpty()) {
                if (inv.id in resultByInvId) continue
                val proposal =
                    buildSetProrataProposal(inv, ref, setRow, stateNorm, setCurrency, allocAmount, context) ?: continue
                resultByInvId[inv.id] = proposal
            }
        }
    }

    @Suppress("LongParameterList")
    private fun buildSetProrataProposal(
        inv: InventoryItemModel,
        ref: ReferenceItemModel,
        setRow: OmcSetMatchPreviewRow,
        stateNorm: String,
        setCurrency: String,
        allocAmount: Double,
        context: OmcApplyPreviewContext,
    ): OmcInventoryApplyPreviewItem? {
        val itemState = resolveInventoryMarketState(inv, context.conditionsById) ?: return null
        if (!itemState.equals(stateNorm, ignoreCase = true)) return null
        val invCurr = inv.currency?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val targetCurrency = invCurr ?: context.baseCurrency
        val converted =
            ValuationWorkbenchEngine.convertCurrency(
                amount = allocAmount,
                fromCurrency = setCurrency,
                toCurrency = targetCurrency,
                ratesToBase = context.ratesToBase,
            ) ?: return null
        val proposed = ValuationWorkbenchEngine.roundToStep(converted, context.valuationRoundingStep)
        if (isNoOpChange(inv.currentValue, invCurr ?: targetCurrency, proposed, targetCurrency)) return null
        val (locked, lockReason) = resolveLockState(inv, context.protectedStorefrontIds)
        return OmcInventoryApplyPreviewItem(
            inventoryItemId = inv.id,
            referenceItemId = ref.id,
            title = ref.displayTitle.ifBlank { ref.title ?: "Untitled Item" },
            catalogCode = ref.catalogCode ?: ref.allCatalogs.firstOrNull()?.value,
            marketState = stateNorm,
            currentValue = inv.currentValue,
            currentCurrency = invCurr ?: targetCurrency,
            proposedValue = proposed,
            proposedCurrency = targetCurrency,
            basis = ValuationBasis.SET_PRORATA,
            explanation = "Pro-rata from set '${setRow.setName}' (${setRow.sourceName}${lotSuffix(setRow.lotNumber)})",
            isLockedOrProtected = locked,
            lockReason = lockReason,
        )
    }

    @Suppress("LongParameterList")
    private fun isDuplicateComp(
        existing: MarketCompModel,
        sourceName: String,
        lotNumber: String,
        saleDate: String,
        marketState: String,
        salePrice: Double,
    ): Boolean {
        if (!existing.sourceName.equals(sourceName, ignoreCase = true)) return false
        if (lotNumber.isNotBlank()) {
            val notes = existing.notes.orEmpty()
            if (notes.contains("Lot #$lotNumber", ignoreCase = true) ||
                notes.contains("Lot $lotNumber", ignoreCase = true)
            ) {
                return true
            }
        }
        return existing.saleDate == saleDate &&
            existing.marketState.equals(marketState, ignoreCase = true) &&
            abs(existing.salePrice - salePrice) < 0.005
    }

    private fun enrichSetItemsWithBaselines(
        setItems: List<CollectibleSetItemModel>,
        marketState: String,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
    ): List<CollectibleSetItemModel> =
        setItems.map { item ->
            if ((item.catalogPrice ?: 0.0) > 0.0) {
                item
            } else {
                val baseline =
                    ValuationWorkbenchEngine.selectPreferredBaseline(
                        baselines = baselinesByRefId[item.referenceItemId].orEmpty(),
                        marketState = marketState,
                    )
                if (baseline != null && baseline.catalogValue > 0.0) {
                    item.copy(catalogPrice = baseline.catalogValue)
                } else {
                    item
                }
            }
        }

    private fun resolveInventoryMarketState(
        item: InventoryItemModel,
        conditionsById: Map<Long, ConditionModel>,
    ): String? {
        val cond = item.conditionId?.let { conditionsById[it] }
        return ValuationWorkbenchEngine.resolveMarketState(
            explicitMarketState = cond?.marketState,
            conditionCode = cond?.code ?: item.conditionCode,
            conditionDescription = cond?.description,
            certService = item.certification?.service,
            certGrade = item.certification?.grade,
        )
    }

    private fun resolveLockState(
        item: InventoryItemModel,
        protectedStorefrontIds: Set<String>,
    ): Pair<Boolean, String?> =
        when {
            item.valuationLocked -> true to "Valuation locked"
            item.id in protectedStorefrontIds -> true to "Active Storefront listing"
            else -> false to null
        }

    private fun isNoOpChange(
        currentValue: Double?,
        currentCurrency: String,
        proposedValue: Double,
        proposedCurrency: String,
    ): Boolean =
        currentValue != null &&
            currentCurrency.equals(proposedCurrency, ignoreCase = true) &&
            abs(currentValue - proposedValue) < 0.005

    private fun lotSuffix(lotNumber: String): String = if (lotNumber.isNotBlank()) " Lot #$lotNumber" else ""

    internal fun normalizeMarketState(raw: String): String {
        val norm = raw.trim().lowercase().replace('-', '_').replace(' ', '_')
        return STATE_ALIASES[norm] ?: norm.ifEmpty { ValuationTriageEngine.DEFAULT_MARKET_STATE }
    }
}
