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

package org.edranor.omnix.feature.referencedata.data

import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.resources.BundledResources

/**
 * Accessor for the built-in exchange rate parser script located in Compose resources.
 */
object DefaultExchangeRateScript {
    private const val RESOURCE_PATH = "files/exchange_rates/default_exchange_rate_parser.js"

    /**
     * In-memory fallback script used if resource loading fails (e.g., in unit tests).
     */
    const val FALLBACK_SCRIPT: String =
        """
function parseExchangeRates(responseText, baseCurrency) {
    if (!responseText || typeof responseText !== 'string') {
        throw new Error("Empty or invalid response received");
    }
    var data = JSON.parse(responseText);
    var rates = data.rates || data.conversion_rates || (data.data && data.data.rates) || data;
    if (!rates || typeof rates !== 'object') {
        throw new Error("Could not find exchange rates dictionary in response");
    }
    var result = {};
    for (var key in rates) {
        if (!rates.hasOwnProperty(key)) continue;
        var val = parseFloat(rates[key]);
        if (!isNaN(val) && val > 0) {
            var code = key.toUpperCase().trim();
            if (code.length === 6 && baseCurrency && code.startsWith(baseCurrency.toUpperCase())) {
                code = code.substring(3);
            }
            if (code.length === 3) {
                var rateToBase = 1.0 / val;
                if (rateToBase >= 0.0001) {
                    result[code] = Math.round(rateToBase * 1000000) / 1000000;
                } else {
                    result[code] = rateToBase;
                }
            }
        }
    }
    if (baseCurrency) {
        result[baseCurrency.toUpperCase().trim()] = 1.0;
    }
    return JSON.stringify(result);
}
"""

    /**
     * Loads the default parser JavaScript from Compose resources, or returns the fallback script.
     *
     * @return Full JavaScript source string.
     */
    suspend fun loadDefaultScript(): String {
        return try {
            BundledResources.readBytes(RESOURCE_PATH).decodeToString()
        } catch (e: Exception) {
            OmnixLogger.w("DefaultExchangeRateScript", "Falling back to embedded script: ${e.message}")
            FALLBACK_SCRIPT
        }
    }
}
