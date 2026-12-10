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
 * Parses quick-entry lists of observed marketplace sale prices (e.g. `"12.50, £14.00, 11.25"` or
 * newline/whitespace-separated amounts) into positive numeric prices for rapid comp logging.
 */
object QuickCompPriceParser {
    private val currencyCodePrefixRegex =
        Regex("^(?:GBP|USD|EUR|CAD|AUD|NZD|CHF|JPY)\\s*", RegexOption.IGNORE_CASE)
    private val currencySymbolRegex = Regex("[£$€¥]")
    private val splitRegex = Regex("[,;\\s]+")

    /**
     * Extracts positive finite sale prices from [rawInput].
     * Non-numeric tokens and zero/negative numbers are ignored.
     */
    fun parsePrices(rawInput: String): List<Double> {
        val cleaned =
            rawInput
                .replace(currencySymbolRegex, " ")
                .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned
            .split(splitRegex)
            .mapNotNull { token ->
                val stripped = token.trim().replace(currencyCodePrefixRegex, "")
                val parsed = stripped.toDoubleOrNull() ?: return@mapNotNull null
                parsed.takeIf { it.isFinite() && it > 0.0 }
            }
    }
}
