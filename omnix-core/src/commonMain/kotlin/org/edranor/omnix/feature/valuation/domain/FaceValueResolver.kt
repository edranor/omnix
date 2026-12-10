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

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Major-unit face value amount and ISO currency code resolved from a [ReferenceItemModel].
 */
data class ResolvedFaceValue(
    val amount: Double,
    val currencyCode: String,
)

/**
 * Conservatively converts a catalog item's printed face value (`faceValueNum`, denomination,
 * symbol, country, or explicit detail override) into a major-unit ISO currency amount.
 *
 * Returns `null` whenever currency or major/minor unit scaling is ambiguous, avoiding false
 * Face Value Floor suggestions (such as treating 50 pence as £50.00).
 */
object FaceValueResolver {
    private val ISO_CODE_REGEX = Regex("^[A-Z]{3}$")
    private val MINOR_UNIT_HINTS = setOf("cent", "cents", "penny", "pence", "rappen", "centime", "centimes")
    private val UK_COUNTRY_MARKERS = setOf("gb", "uk", "united kingdom", "great britain", "england", "isle of man", "jersey", "guernsey")
    private val US_COUNTRY_MARKERS = setOf("us", "usa", "united states", "united states of america")
    private val CA_COUNTRY_MARKERS = setOf("ca", "can", "canada")
    private val AU_COUNTRY_MARKERS = setOf("au", "aus", "australia")
    private val NZ_COUNTRY_MARKERS = setOf("nz", "nzl", "new zealand")
    private val CH_COUNTRY_MARKERS = setOf("ch", "che", "switzerland")
    private val JP_COUNTRY_MARKERS = setOf("jp", "jpn", "japan")
    private val NON_GBP_POUND_COUNTRIES =
        setOf("egypt", "lebanon", "syria", "sudan", "ireland", "cyprus", "malta")

    /**
     * Resolves [item]'s numeric face value into major currency units, or `null` if ambiguous.
     */
    fun resolve(item: ReferenceItemModel): ResolvedFaceValue? {
        val rawNum = item.faceValueNum?.takeIf { it > 0.0 } ?: return null
        val denom = item.denominationName?.trim()?.lowercase().orEmpty()
        val symbol = item.denominationSymbol?.trim().orEmpty()
        val faceText = item.faceValue?.trim().orEmpty()
        val countryTokens =
            listOfNotNull(item.countryCode, item.countryShortName, item.countryName)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }

        resolveExplicitDetailCurrency(item.details, denom)?.let { (code, divisor) ->
            return ResolvedFaceValue(amount = rawNum / divisor, currencyCode = code)
        }

        val resolved =
            resolveGbp(denom, symbol, faceText, countryTokens)
                ?: resolveEur(denom, symbol, faceText)
                ?: resolveDollarCurrency(denom, symbol, countryTokens)
                ?: resolveChfOrJpy(denom, symbol, countryTokens)
                ?: return null

        val (currencyCode, divisor) = resolved
        val amount = rawNum / divisor
        return if (amount > 0.0) ResolvedFaceValue(amount = amount, currencyCode = currencyCode) else null
    }

    private fun resolveExplicitDetailCurrency(
        details: Map<String, String>,
        denom: String,
    ): Pair<String, Double>? {
        val explicitCode =
            details.entries
                .firstOrNull { it.key.trim().lowercase() == "face_value_currency" }
                ?.value
                ?.trim()
                ?.uppercase()
                ?.takeIf { ISO_CODE_REGEX.matches(it) }
                ?: return null
        val divisor = if (MINOR_UNIT_HINTS.any { it in denom }) 100.0 else 1.0
        return explicitCode to divisor
    }

    private fun resolveGbp(
        denom: String,
        symbol: String,
        faceText: String,
        countryTokens: List<String>,
    ): Pair<String, Double>? {
        val isUk = matchesCountry(countryTokens, UK_COUNTRY_MARKERS)
        val isForeignPound = NON_GBP_POUND_COUNTRIES.any { marker -> countryTokens.any { marker in it } || marker in denom }
        val isGbpMajor =
            "pound sterling" in denom ||
                "british pound" in denom ||
                "gbp" in denom ||
                (("pound" in denom || symbol == "£" || faceText.startsWith("£")) && isUk && !isForeignPound)
        if (isGbpMajor) return "GBP" to 1.0

        val isDecimalPence =
            "new penny" in denom ||
                "new pence" in denom ||
                "british penny" in denom ||
                "british pence" in denom ||
                "decimal penny" in denom ||
                "decimal pence" in denom ||
                (isUk && (symbol.equals("p", ignoreCase = true) || faceText.lowercase().endsWith("p")))
        if (isDecimalPence) return "GBP" to 100.0

        return null
    }

    private fun resolveEur(
        denom: String,
        symbol: String,
        faceText: String,
    ): Pair<String, Double>? {
        if ("euro cent" in denom || "eurocent" in denom) return "EUR" to 100.0
        if ("euro" in denom && "cent" !in denom) return "EUR" to 1.0
        if (symbol == "€" || "€" in faceText) {
            return "EUR" to if ("cent" in denom) 100.0 else 1.0
        }
        return null
    }

    private fun resolveDollarCurrency(
        denom: String,
        symbol: String,
        countryTokens: List<String>,
    ): Pair<String, Double>? {
        val currencyCode =
            when {
                "united states" in denom || "u.s." in denom || "us dollar" in denom || "us cent" in denom -> "USD"
                "canadian" in denom -> "CAD"
                "australian" in denom -> "AUD"
                "new zealand" in denom -> "NZD"
                matchesCountry(countryTokens, US_COUNTRY_MARKERS) -> "USD"
                matchesCountry(countryTokens, CA_COUNTRY_MARKERS) -> "CAD"
                matchesCountry(countryTokens, AU_COUNTRY_MARKERS) -> "AUD"
                matchesCountry(countryTokens, NZ_COUNTRY_MARKERS) -> "NZD"
                else -> null
            } ?: return null

        val isMajor = "dollar" in denom || symbol == "$"
        val isMinor = "cent" in denom || symbol == "¢"
        return when {
            isMinor && !isMajor -> currencyCode to 100.0
            isMajor -> currencyCode to 1.0
            else -> null
        }
    }

    private fun resolveChfOrJpy(
        denom: String,
        symbol: String,
        countryTokens: List<String>,
    ): Pair<String, Double>? {
        val isSwiss = matchesCountry(countryTokens, CH_COUNTRY_MARKERS)
        val isSwissFrancByCountry = isSwiss && ("franc" in denom || symbol.equals("CHF", ignoreCase = true))
        if ("swiss franc" in denom || "chf" in denom || isSwissFrancByCountry) {
            return "CHF" to 1.0
        }
        val isSwissCentime = isSwiss && "centime" in denom
        if ("rappen" in denom || "swiss centime" in denom || isSwissCentime) {
            return "CHF" to 100.0
        }
        val isJapanYenSymbol = matchesCountry(countryTokens, JP_COUNTRY_MARKERS) && symbol == "¥"
        if ("yen" in denom || "jpy" in denom || isJapanYenSymbol) {
            return "JPY" to 1.0
        }
        return null
    }

    private fun matchesCountry(
        countryTokens: List<String>,
        markers: Set<String>,
    ): Boolean = countryTokens.any { token -> token in markers || markers.any { marker -> marker.length > 3 && marker in token } }
}
