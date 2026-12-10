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

/**
 * Outcome of checking whether a collectible's printed face value can legitimately serve as a
 * liquid redeemable floor (legal tender or valid postage).
 */
data class FaceValueValidityResult(
    val isValid: Boolean,
    val reason: String? = null,
)

/**
 * Guards against emitting misleading Face Value Floor suggestions on demonetized currencies,
 * pre-decimal issues, used/cancelled postage stamps, or explicitly demonetized items.
 */
object FaceValueValidityGuard {
    private val CANCELLED_POSTAGE_STATES = setOf("used", "cto", "on_cover")

    private val DEMONETIZED_CURRENCY_CODES =
        setOf(
            // Pre-Euro legacy national currencies
            "DEM", "FRF", "ITL", "ESP", "NLG", "BEF", "ATS", "PTE", "IEP", "FIM",
            "GRD", "LUF", "CYP", "MTL", "SIT", "SKK", "EEK", "LVL", "LTL", "HRK",
            // Other obsolete / redenominated historical ISO codes
            "CSK", "SUR", "DDM", "YUM", "YUD", "YUN", "RUR", "TRL", "ROL", "PLZ",
            "ZWD", "ZWR", "ZWL", "VEB", "VEF", "SDP", "SDD", "GHC", "MZM", "BGL",
            "BYB", "BYR", "AZM", "TMM", "MGF", "SRG", "LSD", "GBP_PRE_DECIMAL",
        )

    private val CURRENCY_INTRODUCTION_YEARS =
        mapOf(
            "GBP" to 1971,
            "EUR" to 1999,
            "AUD" to 1966,
            "NZD" to 1967,
            "ZAR" to 1961,
            "RUB" to 1998,
            "TRY" to 2005,
            "RON" to 2005,
            "PLN" to 1995,
            "BRL" to 1994,
            "MXN" to 1993,
        )

    private val OBSOLETE_DENOMINATION_TOKENS =
        setOf(
            "farthing", "farthings", "halfpenny", "halfpence", "threepence", "sixpence",
            "shilling", "shillings", "florin", "florins", "groat", "guinea", "guineas",
            "pfennig", "pfennige", "reichsmark", "rentenmark", "kreuzer", "heller",
            "peseta", "pesetas", "drachma", "drachmae", "escudo", "escudos",
            "gulden", "markka", "tolar", "tolarjev", "kuna", "groschen",
        )

    private val PRE_DECIMAL_LSD_REGEX =
        Regex(
            "(?i)(?:^|[\\s(])(?:\\d+(?:[.,/]\\d+)?|\\d*[½¼¾⅓⅔])\\s*d(?:\\b|$)" +
                "|\\b\\d+\\s*/\\s*(?:-|—)" +
                "|^\\s*\\d+\\s*/\\s*(?:3|6|9|10|11)\\s*$",
        )

    private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

    private val TRUTHY = setOf("true", "yes", "1")
    private val FALSY = setOf("false", "no", "0")
    private val DEMONETIZED_STATUS_KEYWORDS = setOf("demonetized", "withdrawn", "invalidated")

    /**
     * Evaluates whether a Face Value Floor suggestion is valid for the described specimen.
     *
     * Explicit item detail overrides (`demonetized`, `valid_postage`, `legal_tender`, `face_value_valid`)
     * take precedence over heuristic checks.
     */
    @Suppress("ReturnCount")
    fun evaluate(
        faceValueCurrency: String?,
        faceValueText: String? = null,
        denominationName: String? = null,
        issueYear: Int? = null,
        marketState: String? = null,
        itemDetails: Map<String, String> = emptyMap(),
    ): FaceValueValidityResult {
        checkExplicitOverrides(itemDetails)?.let { return it }

        val normalizedState = marketState?.trim()?.lowercase()
        if (normalizedState in CANCELLED_POSTAGE_STATES) {
            return FaceValueValidityResult(false, "Cancelled or used postage cannot be redeemed at face value")
        }

        val normalizedCurrency =
            faceValueCurrency?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                ?: return FaceValueValidityResult(false, "Missing face value currency")

        if (normalizedCurrency in DEMONETIZED_CURRENCY_CODES) {
            return FaceValueValidityResult(false, "Demonetized currency ($normalizedCurrency)")
        }

        val introYear = CURRENCY_INTRODUCTION_YEARS[normalizedCurrency]
        if (issueYear != null && introYear != null && issueYear < introYear) {
            return FaceValueValidityResult(
                false,
                "Issue year $issueYear precedes $normalizedCurrency decimalization/introduction ($introYear)",
            )
        }

        checkObsoleteDenominationText(faceValueText, denominationName)?.let { return it }

        return FaceValueValidityResult(true)
    }

    private fun checkExplicitOverrides(itemDetails: Map<String, String>): FaceValueValidityResult? {
        if (itemDetails.isEmpty()) return null
        val normalized = itemDetails.entries.associate { (k, v) -> k.trim().lowercase() to v.trim().lowercase() }

        val demonetized = normalized["demonetized"]
        if (demonetized in TRUTHY) {
            return FaceValueValidityResult(false, "Marked as demonetized")
        }

        val validityFlag =
            normalized["valid_postage"]
                ?: normalized["legal_tender"]
                ?: normalized["face_value_valid"]
        if (validityFlag in FALSY) {
            return FaceValueValidityResult(false, "Marked as invalid for face-value redemption")
        }
        if (validityFlag in TRUTHY) {
            return FaceValueValidityResult(true)
        }

        val statusText = normalized["currency_status"] ?: normalized["postage_status"] ?: normalized["status"]
        if (statusText != null && DEMONETIZED_STATUS_KEYWORDS.any { it in statusText }) {
            return FaceValueValidityResult(false, "Marked as $statusText")
        }
        return null
    }

    private fun checkObsoleteDenominationText(
        faceValueText: String?,
        denominationName: String?,
    ): FaceValueValidityResult? {
        val combined = listOfNotNull(faceValueText, denominationName).joinToString(" ").trim()
        if (combined.isEmpty()) return null
        if (PRE_DECIMAL_LSD_REGEX.containsMatchIn(combined)) {
            return FaceValueValidityResult(false, "Pre-decimal denomination ($combined)")
        }
        val tokens = combined.lowercase().split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }
        val obsolete = tokens.firstOrNull { it in OBSOLETE_DENOMINATION_TOKENS }
        if (obsolete != null) {
            return FaceValueValidityResult(false, "Obsolete denomination ($obsolete)")
        }
        return null
    }
}
