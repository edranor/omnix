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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Supported format identifier for Omnix Market Comps (OMC) JSON feeds. */
const val OMC_FORMAT_V1: String = "omnix_market_comps_v1"

/**
 * Root Omnix Market Comps (OMC) document (`"format": "omnix_market_comps_v1"`).
 */
@Serializable
data class OmcDocument(
    val format: String = "",
    val generator: String? = null,
    @SerialName("generated_at")
    val generatedAt: String? = null,
    @SerialName("source_name")
    val sourceName: String = "",
    @SerialName("source_type")
    val sourceType: String = "auction",
    @SerialName("auction_house")
    val auctionHouse: String? = null,
    @SerialName("event_date")
    val eventDate: String = "",
    val currency: String = "GBP",
    @SerialName("buyers_premium_pct")
    val buyersPremiumPct: Double = 0.0,
    @SerialName("default_catalog_system")
    val defaultCatalogSystem: String? = null,
    val comps: List<OmcCompEntry> = emptyList(),
)

/**
 * Single realized comparable sale entry inside an [OmcDocument].
 */
@Serializable
data class OmcCompEntry(
    @SerialName("lot_number")
    val lotNumber: String = "",
    val country: String = "",
    val section: String? = null,
    @SerialName("catalog_system")
    val catalogSystem: String? = null,
    @SerialName("catalog_code")
    val catalogCode: String? = null,
    @SerialName("range_start")
    val rangeStart: String? = null,
    @SerialName("range_end")
    val rangeEnd: String? = null,
    @SerialName("item_count")
    val itemCount: Int? = null,
    @SerialName("lot_scope")
    val lotScope: String = "single",
    @SerialName("market_state")
    val marketState: String = "used",
    @SerialName("sale_price")
    val salePrice: Double = 0.0,
    @SerialName("shipping_cost")
    val shippingCost: Double = 0.0,
    val currency: String? = null,
    @SerialName("sale_date")
    val saleDate: String? = null,
    val estimate: Double? = null,
    @SerialName("catalog_value")
    val catalogValue: Double? = null,
    @SerialName("has_faults")
    val hasFaults: Boolean = false,
    @SerialName("fault_tags")
    val faultTags: List<String> = emptyList(),
    @SerialName("grade_label")
    val gradeLabel: String? = null,
    val description: String = "",
    @SerialName("source_url")
    val sourceUrl: String? = null,
)

/**
 * JSON IPC stdin payload sent from Omnix to a [org.edranor.omnix.core.domain.tools.ToolHook.OMC_EXTRACTOR]
 * preprocessor plugin (such as the bundled `upa_to_omc.py`).
 */
@Serializable
data class OmcExtractorRequest(
    @SerialName("catalogue_pdf")
    val cataloguePdf: String,
    @SerialName("results_pdf")
    val resultsPdf: String,
    @SerialName("output_path")
    val outputPath: String? = null,
    @SerialName("default_catalog_system")
    val defaultCatalogSystem: String = "SG",
    @SerialName("include_non_comparable")
    val includeNonComparable: Boolean = false,
) {
    companion object {
        const val DEFAULT_SCRIPT_NAME: String = "upa_to_omc.py"
    }
}

/**
 * Summary counts returned by an OMC preprocessor plugin.
 */
@Serializable
data class OmcExtractorSummary(
    @SerialName("source_name")
    val sourceName: String = "",
    @SerialName("event_date")
    val eventDate: String = "",
    @SerialName("catalogue_lots_parsed")
    val catalogueLotsParsed: Int = 0,
    @SerialName("results_lots_parsed")
    val resultsLotsParsed: Int = 0,
    @SerialName("joined_sold_lots")
    val joinedSoldLots: Int = 0,
    @SerialName("emitted_comps")
    val emittedComps: Int = 0,
    @SerialName("single_item_lots")
    val singleItemLots: Int = 0,
    @SerialName("set_lots")
    val setLots: Int = 0,
)

/**
 * JSON IPC stdout response returned by an OMC preprocessor plugin.
 */
@Serializable
data class OmcExtractorResponse(
    val status: String = "error",
    @SerialName("omc_json")
    val omcJson: String? = null,
    @SerialName("output_path")
    val outputPath: String? = null,
    val summary: OmcExtractorSummary? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
) {
    val isOk: Boolean get() = status.equals("ok", ignoreCase = true) && !omcJson.isNullOrBlank()
}

/**
 * Configuration controlling how an OMC feed is matched against the workspace catalog.
 */
data class OmcImportOptions(
    val categoryId: String? = null,
    val includeSets: Boolean = true,
    val includeFaultyByDefault: Boolean = false,
    val defaultCatalogSystemOverride: String? = null,
)

/** Match/duplication status for a single OMC preview row. */
enum class OmcMatchStatus {
    NEW,
    DUPLICATE,
}

/** Outcome of parsing an OMC JSON payload before catalog matching. */
data class OmcParseResult(
    val document: OmcDocument? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
)

/**
 * Single-item comparable sale matched to a workspace [org.edranor.omnix.feature.catalog.domain.ReferenceItemModel].
 */
data class OmcSingleMatchPreviewRow(
    val rowKey: String,
    val referenceItemId: String,
    val title: String,
    val countryName: String,
    val matchedCatalogCode: String,
    val rawCatalogCode: String,
    val lotNumber: String,
    val marketState: String,
    val salePrice: Double,
    val shippingCost: Double,
    val currencyCode: String,
    val saleDate: String,
    val sourceName: String,
    val sourceUrl: String?,
    val gradeLabel: String?,
    val catalogValue: Double?,
    val hasFaults: Boolean,
    val faultTags: List<String>,
    val description: String,
    val status: OmcMatchStatus,
) {
    val defaultSelected: Boolean get() = status == OmcMatchStatus.NEW && !hasFaults
}

/**
 * Complete-set comparable sale matched to a workspace [org.edranor.omnix.feature.catalog.domain.CollectibleSetModel].
 */
data class OmcSetMatchPreviewRow(
    val rowKey: String,
    val setId: String,
    val setName: String,
    val countryName: String,
    val lotNumber: String,
    val rawCatalogRange: String,
    val matchedMemberCount: Int,
    val totalSetMemberCount: Int,
    val marketState: String,
    val salePrice: Double,
    val currencyCode: String,
    val saleDate: String,
    val sourceName: String,
    val catalogValue: Double?,
    val hasFaults: Boolean,
    val faultTags: List<String>,
    val description: String,
    val status: OmcMatchStatus,
) {
    val defaultSelected: Boolean get() = status == OmcMatchStatus.NEW && !hasFaults
}

/**
 * An OMC entry that could not be matched to a catalog item or set.
 */
data class OmcUnmatchedRow(
    val lotNumber: String,
    val country: String,
    val rawCatalogCode: String,
    val lotScope: String,
    val marketState: String,
    val salePrice: Double,
    val currencyCode: String,
    val reason: String,
)

/**
 * Pre-flight preview of a proposed inventory valuation update derived from approved OMC comps or set sales.
 */
data class OmcInventoryApplyPreviewItem(
    val inventoryItemId: String,
    val referenceItemId: String,
    val title: String,
    val catalogCode: String?,
    val marketState: String,
    val currentValue: Double?,
    val currentCurrency: String,
    val proposedValue: Double,
    val proposedCurrency: String,
    val basis: ValuationBasis,
    val explanation: String,
    val isLockedOrProtected: Boolean,
    val lockReason: String? = null,
)

/**
 * Full pre-flight preview produced by [OmcImportEngine.buildPreview].
 */
data class OmcImportPreview(
    val sourceName: String,
    val eventDate: String,
    val currency: String,
    val totalEntriesInFeed: Int,
    val singleMatches: List<OmcSingleMatchPreviewRow>,
    val setMatches: List<OmcSetMatchPreviewRow>,
    val unmatchedRows: List<OmcUnmatchedRow>,
    val parseWarnings: List<String> = emptyList(),
    val error: String? = null,
) {
    val newSingleCount: Int get() = singleMatches.count { it.status == OmcMatchStatus.NEW }
    val duplicateSingleCount: Int get() = singleMatches.count { it.status == OmcMatchStatus.DUPLICATE }
    val newSetCount: Int get() = setMatches.count { it.status == OmcMatchStatus.NEW }
    val duplicateSetCount: Int get() = setMatches.count { it.status == OmcMatchStatus.DUPLICATE }
    val faultyMatchCount: Int get() = singleMatches.count { it.hasFaults } + setMatches.count { it.hasFaults }
}
