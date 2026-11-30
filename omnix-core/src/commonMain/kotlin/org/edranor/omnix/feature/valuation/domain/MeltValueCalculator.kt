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

import kotlin.math.round

/**
 * Parsed precious metal specification for a coin, medal, or bullion item.
 */
data class PreciousMetalSpec(
    val metalCode: String,
    val weightGrams: Double,
    val fineness: Double,
) {
    val fineTroyOz: Double
        get() = (weightGrams * fineness) / MeltValueCalculator.GRAMS_PER_TROY_OUNCE
}

/**
 * Deterministic precious-metal melt floor calculator.
 */
object MeltValueCalculator {
    const val GRAMS_PER_TROY_OUNCE: Double = 31.1034768

    /**
     * Calculates exact melt value in [targetCurrency] given a [PreciousMetalSpec],
     * matching [MetalSpotRateModel], and currency `rate_to_base` map.
     */
    fun calculateMeltValue(
        spec: PreciousMetalSpec,
        spotRate: MetalSpotRateModel,
        targetCurrency: String,
        currencyRatesToBase: Map<String, Double>,
    ): Double? {
        if (spec.weightGrams <= 0.0 || spec.fineness <= 0.0 || spec.fineness > 1.0) return null
        if (spotRate.pricePerTroyOz <= 0.0) return null

        val rawMeltInSpotCurrency = spec.fineTroyOz * spotRate.pricePerTroyOz
        val converted =
            ValuationWorkbenchEngine.convertCurrency(
                amount = rawMeltInSpotCurrency,
                fromCurrency = spotRate.currencyCode,
                toCurrency = targetCurrency,
                ratesToBase = currencyRatesToBase,
            ) ?: return null
        return roundCents(converted)
    }

    /**
     * Attempts to extract a [PreciousMetalSpec] from a reference item's dynamic `details` map
     * (e.g. `Weight: "26.73 g"`, `Composition: "Silver (.900)"` or `Fineness: "0.925"`).
     */
    fun extractSpecFromDetails(details: Map<String, String>): PreciousMetalSpec? {
        val lowerMap = details.entries.associate { (k, v) -> k.trim().lowercase() to v.trim() }

        val weightRaw =
            lowerMap["weight"]
                ?: lowerMap["weight (g)"]
                ?: lowerMap["weight_g"]
                ?: lowerMap["mass"]
                ?: return null
        val weightGrams = parseFirstPositiveNumber(weightRaw) ?: return null

        val compositionText =
            listOfNotNull(
                lowerMap["composition"],
                lowerMap["metal"],
                lowerMap["material"],
                lowerMap["alloy"],
            ).joinToString(" ")
        if (compositionText.isBlank()) return null

        val metalCode = detectMetalCode(compositionText) ?: return null

        val finenessRaw = lowerMap["fineness"] ?: lowerMap["purity"]
        val fineness =
            parseFineness(finenessRaw)
                ?: parseFineness(compositionText)
                ?: return null

        return PreciousMetalSpec(
            metalCode = metalCode,
            weightGrams = weightGrams,
            fineness = fineness,
        )
    }

    internal fun detectMetalCode(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("gold") || lower.contains("xau") || lower.contains(" au ") -> "XAU"
            lower.contains("silver") || lower.contains("xag") || lower.contains(" ag ") -> "XAG"
            lower.contains("platinum") || lower.contains("xpt") -> "XPT"
            lower.contains("palladium") || lower.contains("xpd") -> "XPD"
            else -> null
        }
    }

    /**
     * Parses fineness from formats such as `"0.900"`, `".925"`, `"925/1000"`, `"90%"`, or `"Silver (.900)"`.
     */
    internal fun parseFineness(text: String?): Double? {
        if (text.isNullOrBlank()) return null

        // Format: 925/1000 or 900/1000
        Regex("(\\d{2,4})\\s*/\\s*1000").find(text)?.let { match ->
            val v = match.groupValues[1].toDoubleOrNull()?.div(1000.0)
            if (v != null && v in 0.01..1.0) return v
        }

        // Format: 90% or 92.5%
        Regex("(\\d{1,3}(?:\\.\\d+)?)\\s*%").find(text)?.let { match ->
            val v = match.groupValues[1].toDoubleOrNull()?.div(100.0)
            if (v != null && v in 0.01..1.0) return v
        }

        // Format: 0.900 or .925
        Regex("(?:^|[^\\d])(0?\\.\\d{2,4})(?:[^\\d]|$)").find(text)?.let { match ->
            val v = match.groupValues[1].toDoubleOrNull()
            if (v != null && v in 0.01..1.0) return v
        }

        // Format: standalone 3-digit millesimal fineness like "925" or "999" (only when text is short/numeric)
        if (text.trim().matches(Regex("\\d{3,4}"))) {
            val raw = text.trim().toDoubleOrNull()
            if (raw != null && raw in 100.0..1000.0) return raw / 1000.0
        }

        return null
    }

    private fun parseFirstPositiveNumber(text: String): Double? {
        val normalized = text.replace(',', '.')
        val match = Regex("(\\d+(?:\\.\\d+)?)").find(normalized) ?: return null
        return match.groupValues[1].toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    internal fun roundCents(value: Double): Double = round(value * 100.0) / 100.0
}
