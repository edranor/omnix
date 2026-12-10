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

import kotlinx.serialization.Serializable

/**
 * Provenance / basis recording how an inventory item's `current_value` was determined.
 */
@Serializable
enum class ValuationBasis(val displayLabel: String) {
    MANUAL("Manual Appraisal"),
    COMPS_MEDIAN("Comparable Sales"),
    CATALOG_RULE("Catalog Rule"),
    MELT_FLOOR("Melt Floor"),
    FACE_VALUE("Face Value"),
    PURCHASE_PRICE("Purchase Price"),
    SET_PRORATA("Set Pro-Rata"),
    BULK_FLOOR("Bulk Floor"),
    ;

    companion object {
        /** Resolves a [ValuationBasis] from its persisted code, defaulting to [MANUAL]. */
        fun fromCode(code: String?): ValuationBasis {
            if (code.isNullOrBlank()) return MANUAL
            return entries.firstOrNull { it.name.equals(code.trim(), ignoreCase = true) } ?: MANUAL
        }
    }
}

/**
 * Type of user-defined valuation rule.
 */
@Serializable
enum class ValuationRuleType {
    CATALOG_PERCENTAGE,
    BULK_FLOOR,
    ;

    companion object {
        /** Resolves a [ValuationRuleType] from its persisted code, defaulting to [CATALOG_PERCENTAGE]. */
        fun fromCode(code: String?): ValuationRuleType =
            entries.firstOrNull { it.name.equals(code?.trim(), ignoreCase = true) } ?: CATALOG_PERCENTAGE
    }
}

/**
 * Standard discrete market states used to stratify comps and catalog baselines.
 */
object MarketStates {
    val STAMP_STATES =
        listOf(
            "used" to "Used",
            "cto" to "CTO",
            "mint_no_gum" to "Mint No Gum",
            "mint_hinged" to "Mint Hinged (MH)",
            "mint_unhinged" to "Mint Never Hinged (MNH)",
            "on_cover" to "On Cover / FDC",
        )

    val COIN_STATES =
        listOf(
            "g_vg" to "Good / VG",
            "f_vf" to "Fine / VF",
            "xf_au" to "XF / AU",
            "unc_raw" to "UNC (Raw)",
            "graded_ms_pf" to "Graded (PCGS/NGC)",
        )

    val ALL_PRESETS: List<Pair<String, String>> = STAMP_STATES + COIN_STATES

    /** Returns a human-readable display label for a discrete market state [code]. */
    fun displayName(code: String): String {
        val normalized = code.trim().lowercase()
        return ALL_PRESETS.firstOrNull { it.first == normalized }?.second
            ?: code.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}

/**
 * A collector-logged comparable market sale for a reference item.
 */
@Serializable
data class MarketCompModel(
    val id: String = "",
    val referenceItemId: String,
    val marketState: String,
    val gradeLabel: String? = null,
    val salePrice: Double,
    val shippingCost: Double = 0.0,
    val currencyCode: String = "USD",
    val saleDate: String,
    val sourceName: String,
    val sourceUrl: String? = null,
    val isExcluded: Boolean = false,
    val isPinned: Boolean = false,
    val notes: String? = null,
    val createdAt: String? = null,
) {
    val totalPrice: Double get() = salePrice + shippingCost
}

/**
 * State-based catalog guide baseline for a reference item.
 */
@Serializable
data class CatalogBaselineModel(
    val id: String = "",
    val referenceItemId: String,
    val marketState: String,
    val catalogValue: Double,
    val currencyCode: String = "USD",
    val catalogSource: String,
    val updatedAt: String? = null,
)

/**
 * User-defined realization percentage or bulk-floor valuation rule.
 */
@Serializable
data class ValuationRuleModel(
    val id: String = "",
    val name: String,
    val categoryId: String? = null,
    val countryId: String? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val marketState: String? = null,
    val sourceBaselineState: String? = null,
    val catalogSourceFilter: String? = null,
    val ruleType: ValuationRuleType = ValuationRuleType.CATALOG_PERCENTAGE,
    val multiplier: Double? = null,
    val maxCatalogThreshold: Double? = null,
    val fixedFloorValue: Double? = null,
    val currencyCode: String = "USD",
    val priority: Int = 0,
    val createdAt: String? = null,
)

/**
 * Cached spot rate for a precious metal (e.g. XAU, XAG, XPT, XPD).
 */
@Serializable
data class MetalSpotRateModel(
    val metalCode: String,
    val pricePerTroyOz: Double,
    val currencyCode: String = "USD",
    val sourceName: String = "Manual",
    val updatedAt: String? = null,
)

/**
 * Append-only historical valuation entry for an inventory specimen.
 */
@Serializable
data class InventoryValuationHistoryModel(
    val id: String = "",
    val inventoryItemId: String,
    val valuationDate: String,
    val valuationDateNum: Long? = null,
    val value: Double,
    val currency: String = "USD",
    val valuationBasis: ValuationBasis = ValuationBasis.MANUAL,
    val notes: String? = null,
    val createdAt: String? = null,
)

/**
 * Configurable marketplace research link template for the Smart Comps Launcher.
 */
@Serializable
data class ResearchLinkTemplate(
    val id: String,
    val name: String,
    val urlTemplate: String,
    val categories: List<String> = emptyList(),
    val negativeKeywords: List<String> = DEFAULT_NEGATIVE_KEYWORDS,
    val enabled: Boolean = true,
) {
    companion object {
        val DEFAULT_NEGATIVE_KEYWORDS =
            listOf("lot", "mixture", "reprint", "facsimile", "replica", "copy", "album")
    }
}

/**
 * A resolved, ready-to-open marketplace research URL for a specific collectible item.
 */
data class ResolvedResearchLink(
    val templateId: String,
    val name: String,
    val url: String,
    val queryText: String,
)

/**
 * Currency-normalized statistical summary of logged comps for a single discrete market state.
 */
data class StateCompSummary(
    val marketState: String,
    val includedCount: Int,
    val excludedCount: Int,
    val median: Double,
    val low: Double,
    val high: Double,
    val currencyCode: String,
    val latestSaleDate: String?,
    val pinnedComp: MarketCompModel?,
    val recentCount: Int = includedCount,
    val isStale: Boolean = false,
)

/**
 * A transparent, auditable valuation suggestion surfaced in the Assisted Value Picker.
 */
data class ValuationSuggestion(
    val basis: ValuationBasis,
    val label: String,
    val amount: Double,
    val currencyCode: String,
    val explanation: String,
    val isStale: Boolean = false,
)

/**
 * Source explaining how a specimen's replacement / insurance value was resolved.
 */
@Serializable
enum class ReplacementValueSource(val displayLabel: String) {
    OVERRIDE("Manual Override"),
    CATALOG_BASELINE("Catalog Baseline"),
    DERIVED_FROM_RESALE("Derived from Resale"),
}

/**
 * Resolved replacement / insurance value for a physical inventory specimen.
 */
data class ResolvedReplacementValue(
    val amount: Double,
    val currencyCode: String,
    val source: ReplacementValueSource,
    val explanation: String,
)

/**
 * Trigger explaining how a portfolio-level valuation snapshot was captured.
 */
@Serializable
enum class PortfolioSnapshotTrigger(val displayLabel: String) {
    AUTO("Auto"),
    BATCH_APPLY("Batch Apply"),
    SPOT_UPDATE("Spot Update"),
    MANUAL("Manual"),
    ;

    companion object {
        /** Resolves a [PortfolioSnapshotTrigger] from its persisted code, defaulting to [AUTO]. */
        fun fromCode(code: String?): PortfolioSnapshotTrigger {
            if (code.isNullOrBlank()) return AUTO
            return entries.firstOrNull { it.name.equals(code.trim(), ignoreCase = true) } ?: AUTO
        }
    }
}

/**
 * Periodic portfolio-level valuation snapshot capturing resale, replacement, and cost totals
 * for either the entire workspace (`scopeKey == SCOPE_ALL`) or a specific category.
 */
@Serializable
data class PortfolioValuationSnapshotModel(
    val id: String = "",
    val snapshotDate: String,
    val scopeKey: String = SCOPE_ALL,
    val currencyCode: String = "USD",
    val ownedCount: Int = 0,
    val valuedCount: Int = 0,
    val totalResaleValue: Double = 0.0,
    val keyResaleValue: Double = 0.0,
    val bulkResaleValue: Double = 0.0,
    val totalReplacementValue: Double = 0.0,
    val totalCostBasis: Double = 0.0,
    val triggerSource: PortfolioSnapshotTrigger = PortfolioSnapshotTrigger.AUTO,
    val notes: String? = null,
    val createdAt: String? = null,
) {
    val unrealizedGainLoss: Double get() = totalResaleValue - totalCostBasis
    val coveragePercent: Int get() = if (ownedCount <= 0) 0 else ((valuedCount * 100) / ownedCount)

    companion object {
        const val SCOPE_ALL: String = "ALL"
    }
}
