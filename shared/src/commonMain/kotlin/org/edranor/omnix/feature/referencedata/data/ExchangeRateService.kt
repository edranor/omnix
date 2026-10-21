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

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Result of fetching and parsing exchange rates from an external online service.
 *
 * @property rates Map of 3-letter currency codes to their rate relative to the base currency.
 * @property sourceUrl The URL endpoint that succeeded.
 * @property isFallback True if the primary source failed and the secondary fallback source succeeded.
 */
data class ExchangeRateFetchResult(
    val rates: Map<String, Double>,
    val sourceUrl: String,
    val isFallback: Boolean,
)

/**
 * Service that queries online exchange rate endpoints and parses responses using an embedded QuickJS script.
 * Supports primary and secondary (fallback) endpoints with user-definable URL templates and JavaScript parsers.
 *
 * @param settingsRepository Repository holding configurable URLs and custom parser scripts.
 * @param parser QuickJS script parser engine.
 * @param client HTTP client for executing network requests.
 * @param dispatcher Coroutine dispatcher for network and parsing operations.
 */
class ExchangeRateService(
    private val settingsRepository: SettingsRepository,
    private val parser: QuickJsExchangeRateParser = QuickJsExchangeRateParser(),
    private val client: HttpClient =
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 15_000L
                connectTimeoutMillis = 10_000L
                socketTimeoutMillis = 15_000L
            }
        },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * Resolves an endpoint URL template by substituting `{base}` with the given base currency code.
     */
    fun resolveUrl(
        template: String,
        baseCurrency: String,
    ): String {
        val cleanBase = baseCurrency.trim().uppercase()
        return template.replace("{base}", cleanBase).replace("{BASE}", cleanBase).trim()
    }

    /**
     * Fetches exchange rates for the given base currency, trying the primary URL first and falling back
     * to the secondary URL if the primary fails.
     *
     * @param baseCurrency Target base currency ISO code (e.g., "GBP").
     * @return [Result] containing [ExchangeRateFetchResult] on success or exception on failure.
     */
    suspend fun fetchRates(baseCurrency: String): Result<ExchangeRateFetchResult> =
        withContext(dispatcher) {
            val cleanBase = baseCurrency.trim().uppercase()
            if (cleanBase.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Base currency cannot be blank"))
            }

            val script =
                settingsRepository.exchangeRatesCustomScript.value.ifBlank {
                    DefaultExchangeRateScript.loadDefaultScript()
                }

            val primaryTemplate = settingsRepository.exchangeRatesPrimaryUrl.value
            val primaryUrl = resolveUrl(primaryTemplate, cleanBase)

            var primaryError: Throwable? = null
            if (primaryUrl.isNotBlank()) {
                try {
                    val response = client.get(primaryUrl)
                    if (response.status.isSuccess()) {
                        val bodyText = response.bodyAsText()
                        val parseResult = parser.parse(bodyText, cleanBase, script)
                        if (parseResult.isSuccess) {
                            return@withContext Result.success(
                                ExchangeRateFetchResult(
                                    rates = parseResult.getOrThrow(),
                                    sourceUrl = primaryUrl,
                                    isFallback = false,
                                ),
                            )
                        } else {
                            primaryError = parseResult.exceptionOrNull()
                        }
                    } else {
                        primaryError = IllegalStateException("HTTP error ${response.status.value}: ${response.status.description}")
                    }
                } catch (e: Exception) {
                    primaryError = e
                }
            }

            OmnixLogger.w(
                "ExchangeRateService",
                "Primary source failed ($primaryUrl): ${primaryError?.message}. Attempting secondary source...",
            )

            val secondaryTemplate = settingsRepository.exchangeRatesSecondaryUrl.value
            val secondaryUrl = resolveUrl(secondaryTemplate, cleanBase)

            if (secondaryUrl.isBlank()) {
                return@withContext Result.failure(
                    primaryError ?: IllegalStateException("Primary source failed and secondary URL is empty"),
                )
            }

            try {
                val response = client.get(secondaryUrl)
                if (response.status.isSuccess()) {
                    val bodyText = response.bodyAsText()
                    val parseResult = parser.parse(bodyText, cleanBase, script)
                    if (parseResult.isSuccess) {
                        return@withContext Result.success(
                            ExchangeRateFetchResult(
                                rates = parseResult.getOrThrow(),
                                sourceUrl = secondaryUrl,
                                isFallback = true,
                            ),
                        )
                    } else {
                        val secondaryError = parseResult.exceptionOrNull()
                        val msg =
                            "All exchange rate sources failed.\n" +
                                "Primary ($primaryUrl): ${primaryError?.message}\n" +
                                "Secondary ($secondaryUrl): ${secondaryError?.message}"
                        return@withContext Result.failure(IllegalStateException(msg))
                    }
                } else {
                    val msg =
                        "All exchange rate sources failed.\n" +
                            "Primary: ${primaryError?.message}\n" +
                            "Secondary: HTTP ${response.status.value}"
                    return@withContext Result.failure(IllegalStateException(msg))
                }
            } catch (e: Exception) {
                val msg =
                    "All exchange rate sources failed.\n" +
                        "Primary: ${primaryError?.message}\n" +
                        "Secondary: ${e.message}"
                return@withContext Result.failure(IllegalStateException(msg))
            }
        }

    /**
     * Executes a dry-run test of a specific URL and JavaScript parser script without saving rates to database.
     *
     * @param url Endpoint URL template.
     * @param baseCurrency Base currency code.
     * @param script JavaScript parser source code.
     * @return [Result] containing map of parsed rates.
     */
    suspend fun testScript(
        url: String,
        baseCurrency: String,
        script: String,
    ): Result<Map<String, Double>> =
        withContext(dispatcher) {
            val cleanBase = baseCurrency.trim().uppercase()
            val resolvedUrl = resolveUrl(url, cleanBase)
            try {
                val response = client.get(resolvedUrl)
                if (!response.status.isSuccess()) {
                    val statusMsg = "HTTP ${response.status.value}: ${response.status.description}"
                    return@withContext Result.failure(IllegalStateException(statusMsg))
                }
                val bodyText = response.bodyAsText()
                parser.parse(bodyText, cleanBase, script)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
