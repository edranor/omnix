/**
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

/**
 * Omnix Built-in Exchange Rate Parser
 *
 * Auto-detects and extracts currency exchange rates from major public APIs
 * (ExchangeRate-API, Frankfurter, Fixer, APILayer, etc.).
 *
 * @param {string} responseText - Raw response text returned from the HTTP endpoint.
 * @param {string} baseCurrency - The 3-letter ISO code of the active base currency (e.g., "GBP").
 * @returns {string} JSON-stringified object mapping 3-letter currency codes to numeric rates to base.
 */
function parseExchangeRates(responseText, baseCurrency) {
    if (!responseText || typeof responseText !== 'string') {
        throw new Error("Empty or invalid response received");
    }

    var data = JSON.parse(responseText);

    // Auto-detect dictionary across standard APIs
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
            // Strip currency pair prefixes (e.g., 'GBPUSD' -> 'USD')
            if (code.length === 6 && baseCurrency && code.startsWith(baseCurrency.toUpperCase())) {
                code = code.substring(3);
            }
            if (code.length === 3) {
                // Public endpoints return foreign currency units per 1 unit of base currency (e.g., 1 GBP = 1.33 USD).
                // Omnix rateToBase is the conversion multiplier to base (i.e., 1 USD = (1 / 1.33) ≈ 0.75188 GBP).
                var rateToBase = 1.0 / val;
                if (rateToBase >= 0.0001) {
                    result[code] = Math.round(rateToBase * 1000000) / 1000000;
                } else {
                    result[code] = rateToBase;
                }
            }
        }
    }

    // Anchor base currency rate to 1.0
    if (baseCurrency) {
        result[baseCurrency.toUpperCase().trim()] = 1.0;
    }

    return JSON.stringify(result);
}
