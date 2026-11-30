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

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.logging.OmnixLogger

/**
 * Parser that executes user-definable or built-in JavaScript in an embedded QuickJS sandbox
 * to transform raw online exchange rate API responses into standard currency rate mappings.
 *
 * @param dispatcher Coroutine dispatcher for QuickJS evaluation.
 */
class QuickJsExchangeRateParser(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * Executes the JavaScript parser against raw response text for a given base currency.
     *
     * @param responseText Raw string returned from external HTTP endpoint.
     * @param baseCurrency Base currency ISO code (e.g., "GBP").
     * @param script JavaScript code containing `parseExchangeRates(responseText, baseCurrency)`.
     * @return [Result] containing map of currency codes to exchange rates to base.
     */
    suspend fun parse(
        responseText: String,
        baseCurrency: String,
        script: String,
    ): Result<Map<String, Double>> =
        withContext(dispatcher) {
            var js: QuickJs? = null
            try {
                js = QuickJs.create(dispatcher)
                js.evaluate<Any>(script)

                val responseJsonLiteral = Json.encodeToString(responseText)
                val baseCurrencyJsonLiteral = Json.encodeToString(baseCurrency)

                val evalCode =
                    """
                    if (typeof parseExchangeRates !== 'function') {
                        throw new Error("Missing function parseExchangeRates(responseText, baseCurrency)");
                    }
                    parseExchangeRates($responseJsonLiteral, $baseCurrencyJsonLiteral);
                    """.trimIndent()

                val jsonOutput = js.evaluate<String>(evalCode)
                if (jsonOutput.isNullOrBlank()) {
                    return@withContext Result.failure(IllegalStateException("JavaScript parser returned empty result"))
                }

                val parsedElement = Json.parseToJsonElement(jsonOutput)
                val jsonObject = parsedElement.jsonObject
                val rates = mutableMapOf<String, Double>()

                for ((key, value) in jsonObject) {
                    val rate = value.jsonPrimitive.doubleOrNull
                    if (rate != null && rate > 0.0) {
                        rates[key.trim().uppercase()] = rate
                    }
                }

                if (rates.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("No valid exchange rates extracted"))
                }

                rates[baseCurrency.trim().uppercase()] = 1.0
                Result.success(rates)
            } catch (e: Exception) {
                OmnixLogger.e("QuickJsExchangeRateParser", "QuickJS execution failed: ${e.message}", e)
                Result.failure(e)
            } finally {
                js?.close()
            }
        }
}
