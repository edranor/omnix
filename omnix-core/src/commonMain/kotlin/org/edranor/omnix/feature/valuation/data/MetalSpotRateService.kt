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

package org.edranor.omnix.feature.valuation.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import kotlin.math.round

/**
 * Result of fetching precious-metal spot prices from an online endpoint.
 *
 * @property rates Successfully parsed spot rates per troy ounce.
 * @property sourceName Human-readable source label (typically the endpoint host).
 */
data class MetalSpotFetchResult(
    val rates: List<MetalSpotRateModel>,
    val sourceName: String,
)

/**
 * Fetches live precious-metal spot prices (XAU, XAG, XPT, XPD) from a configurable HTTP endpoint.
 *
 * Supports both per-metal URL templates containing `{metal}` (e.g.,
 * `https://api.gold-api.com/price/{metal}`) and batch JSON endpoints returning multiple metals in a
 * single response.
 */
class MetalSpotRateService(
    private val settingsRepository: SettingsRepository,
    private val client: HttpClient =
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                socketTimeoutMillis = REQUEST_TIMEOUT_MS
            }
        },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * Resolves an endpoint URL template by substituting `{metal}` and `{currency}` placeholders.
     */
    fun resolveUrl(
        template: String,
        metalCode: String,
        currencyCode: String = DEFAULT_CURRENCY,
    ): String {
        val cleanMetal = metalCode.trim().uppercase()
        val cleanCurrency = currencyCode.trim().uppercase().ifBlank { DEFAULT_CURRENCY }
        return template
            .replace("{metal}", cleanMetal)
            .replace("{METAL}", cleanMetal)
            .replace("{currency}", cleanCurrency)
            .replace("{CURRENCY}", cleanCurrency)
            .trim()
    }

    /**
     * Fetches spot rates for [metalCodes] using the URL configured in [settingsRepository].
     *
     * @param metalCodes Precious metal ISO codes to fetch (defaults to XAU, XAG, XPT, XPD).
     * @param currencyCode Fallback currency code if the API response omits currency (defaults to USD).
     */
    suspend fun fetchSpotRates(
        metalCodes: List<String> = DEFAULT_METALS,
        currencyCode: String = DEFAULT_CURRENCY,
    ): Result<MetalSpotFetchResult> =
        withContext(dispatcher) {
            val template = settingsRepository.spotMetalRatesUrl.value.trim()
            if (template.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Spot metal rates URL is blank"))
            }

            val templateHasCurrency = template.contains("{currency}", ignoreCase = true)
            val fallbackCurrency =
                if (templateHasCurrency) {
                    currencyCode.trim().uppercase().ifBlank { DEFAULT_CURRENCY }
                } else {
                    DEFAULT_CURRENCY
                }
            val sourceName = extractSourceName(template)

            val isPerMetal = template.contains("{metal}", ignoreCase = true)
            if (isPerMetal) {
                fetchPerMetal(template, metalCodes, fallbackCurrency, sourceName)
            } else {
                fetchBatch(template, metalCodes, fallbackCurrency, sourceName)
            }
        }

    private suspend fun fetchPerMetal(
        template: String,
        metalCodes: List<String>,
        currencyCode: String,
        sourceName: String,
    ): Result<MetalSpotFetchResult> {
        val fetched = mutableListOf<MetalSpotRateModel>()
        var lastError: Throwable? = null

        for (rawCode in metalCodes) {
            val code = rawCode.trim().uppercase()
            if (code.isBlank()) continue
            val url = resolveUrl(template, code, currencyCode)
            fetchSingleMetal(url, code, currencyCode, sourceName).fold(
                onSuccess = { fetched.add(it) },
                onFailure = { lastError = it },
            )
        }

        return if (fetched.isNotEmpty()) {
            Result.success(MetalSpotFetchResult(rates = fetched, sourceName = sourceName))
        } else {
            Result.failure(lastError ?: IllegalStateException("No spot rates could be fetched"))
        }
    }

    private suspend fun fetchSingleMetal(
        url: String,
        code: String,
        currencyCode: String,
        sourceName: String,
    ): Result<MetalSpotRateModel> =
        try {
            val response = client.get(url)
            if (!response.status.isSuccess()) {
                Result.failure(IllegalStateException("HTTP ${response.status.value} for $code"))
            } else {
                val parsed = parseSingleMetalResponse(response.bodyAsText(), code, currencyCode, sourceName)
                if (parsed != null) {
                    Result.success(parsed)
                } else {
                    Result.failure(IllegalStateException("Could not parse spot price for $code"))
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            OmnixLogger.w(TAG, "Failed to fetch spot rate for $code from $url: ${e.message}")
            Result.failure(e)
        }

    private suspend fun fetchBatch(
        template: String,
        metalCodes: List<String>,
        currencyCode: String,
        sourceName: String,
    ): Result<MetalSpotFetchResult> {
        val url = resolveUrl(template, "", currencyCode)
        return try {
            val response = client.get(url)
            if (!response.status.isSuccess()) {
                return Result.failure(IllegalStateException("HTTP ${response.status.value}: ${response.status.description}"))
            }
            val body = response.bodyAsText()
            val allowedCodes = metalCodes.map { it.trim().uppercase() }.toSet()
            val parsed = parseBatchResponse(body, allowedCodes, currencyCode, sourceName)
            if (parsed.isNotEmpty()) {
                Result.success(MetalSpotFetchResult(rates = parsed, sourceName = sourceName))
            } else {
                Result.failure(IllegalStateException("No valid metal spot prices found in response"))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            OmnixLogger.w(TAG, "Failed to fetch batch spot rates from $url: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Parses a single-metal JSON payload (such as `api.gold-api.com/price/XAU`).
     */
    internal fun parseSingleMetalResponse(
        bodyText: String,
        expectedMetalCode: String,
        defaultCurrency: String = DEFAULT_CURRENCY,
        sourceName: String = "Online",
    ): MetalSpotRateModel? {
        val root = runCatching { Json.parseToJsonElement(bodyText) }.getOrNull() ?: return null
        if (root !is JsonObject) return null
        return parseMetalObject(
            obj = root,
            fallbackMetalCode = expectedMetalCode,
            defaultCurrency = defaultCurrency,
            sourceName = sourceName,
        )
    }

    /**
     * Parses a multi-metal JSON payload (supports `{rates:{...}}`, `{XAU:..., XAG:...}`, or `[{symbol, price}, ...]`).
     */
    internal fun parseBatchResponse(
        bodyText: String,
        allowedMetalCodes: Set<String> = DEFAULT_METALS.toSet(),
        defaultCurrency: String = DEFAULT_CURRENCY,
        sourceName: String = "Online",
    ): List<MetalSpotRateModel> {
        val root = runCatching { Json.parseToJsonElement(bodyText) }.getOrNull() ?: return emptyList()
        return when (root) {
            is JsonArray -> parseBatchArray(root, allowedMetalCodes, defaultCurrency, sourceName)
            is JsonObject -> parseBatchObject(root, allowedMetalCodes, defaultCurrency, sourceName)
            else -> emptyList()
        }
    }

    private fun parseBatchArray(
        array: JsonArray,
        allowedMetalCodes: Set<String>,
        defaultCurrency: String,
        sourceName: String,
    ): List<MetalSpotRateModel> =
        array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val parsed = parseMetalObject(obj, fallbackMetalCode = null, defaultCurrency = defaultCurrency, sourceName = sourceName)
            parsed?.takeIf { allowedMetalCodes.isEmpty() || it.metalCode in allowedMetalCodes }
        }

    private fun parseBatchObject(
        root: JsonObject,
        allowedMetalCodes: Set<String>,
        defaultCurrency: String,
        sourceName: String,
    ): List<MetalSpotRateModel> {
        val responseCurrency =
            root.stringField("currency", "base", "base_code")?.uppercase()?.ifBlank { null }
                ?: defaultCurrency
        val updatedAt = root.stringField("updatedAt", "updated_at", "date")

        val ratesContainer =
            (root["rates"] as? JsonObject)
                ?: (root["metals"] as? JsonObject)
                ?: (root["data"] as? JsonObject)?.let { (it["rates"] as? JsonObject) ?: it }
                ?: root

        val results = mutableListOf<MetalSpotRateModel>()
        for ((rawKey, value) in ratesContainer) {
            val metalCode = normalizeMetalKey(rawKey, responseCurrency) ?: continue
            if (allowedMetalCodes.isNotEmpty() && metalCode !in allowedMetalCodes) continue
            val price = extractPriceFromElement(value) ?: continue
            if (price <= 0.0) continue
            results.add(
                MetalSpotRateModel(
                    metalCode = metalCode,
                    pricePerTroyOz = price,
                    currencyCode = responseCurrency,
                    sourceName = sourceName,
                    updatedAt = updatedAt,
                ),
            )
        }
        return results
    }

    private fun parseMetalObject(
        obj: JsonObject,
        fallbackMetalCode: String?,
        defaultCurrency: String,
        sourceName: String,
    ): MetalSpotRateModel? {
        val rawSymbol = obj.stringField("symbol", "metal", "metal_code", "code") ?: fallbackMetalCode
        val metalCode = rawSymbol?.trim()?.uppercase()?.takeIf { it.isNotBlank() } ?: return null
        val price =
            obj.doubleField("price", "price_per_troy_oz", "spot", "rate", "ask", "value")
                ?.takeIf { it > 0.0 }
                ?: return null
        val currency =
            obj.stringField("currency", "currency_code")?.trim()?.uppercase()?.ifBlank { null }
                ?: defaultCurrency
        val updatedAt = obj.stringField("updatedAt", "updated_at", "date")
        return MetalSpotRateModel(
            metalCode = metalCode,
            pricePerTroyOz = price,
            currencyCode = currency,
            sourceName = sourceName,
            updatedAt = updatedAt,
        )
    }

    private fun extractPriceFromElement(element: JsonElement): Double? =
        when (element) {
            is JsonPrimitive -> element.doubleOrNull
            is JsonObject -> element.doubleField("price", "spot", "rate", "ask", "value")
            else -> null
        }

    private fun normalizeMetalKey(
        rawKey: String,
        currency: String,
    ): String? {
        val upper = rawKey.trim().uppercase()
        if (upper in METAL_NAME_TO_CODE) return METAL_NAME_TO_CODE[upper]
        if (upper.length == 3 && upper.startsWith("X")) return upper
        if (upper.length == 6 && upper.startsWith(currency)) {
            val suffix = upper.substring(3)
            if (suffix.startsWith("X")) return suffix
        }
        return null
    }

    private fun extractSourceName(urlTemplate: String): String =
        runCatching { Url(resolveUrl(urlTemplate, "XAU", DEFAULT_CURRENCY)).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "Online"

    private fun JsonObject.stringField(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key ->
            (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        }

    private fun JsonObject.doubleField(vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { key ->
            this[key]?.jsonPrimitive?.doubleOrNull
        }

    companion object {
        private const val TAG = "MetalSpotRateService"
        private const val REQUEST_TIMEOUT_MS = 15_000L
        private const val CONNECT_TIMEOUT_MS = 10_000L
        const val DEFAULT_CURRENCY = "USD"
        val DEFAULT_METALS: List<String> = listOf("XAU", "XAG", "XPT", "XPD")

        private val METAL_NAME_TO_CODE =
            mapOf(
                "GOLD" to "XAU",
                "SILVER" to "XAG",
                "PLATINUM" to "XPT",
                "PALLADIUM" to "XPD",
            )

        /**
         * Converts [rate] into [targetCurrency] using [ratesToBase] when available.
         * Returns [rate] unchanged if currencies already match or no conversion rate exists.
         */
        fun convertToTargetCurrency(
            rate: MetalSpotRateModel,
            targetCurrency: String,
            ratesToBase: Map<String, Double>,
        ): MetalSpotRateModel {
            val cleanTarget = targetCurrency.trim().uppercase()
            if (cleanTarget.isBlank() || rate.currencyCode.equals(cleanTarget, ignoreCase = true)) {
                return rate
            }
            val converted =
                ValuationWorkbenchEngine.convertCurrency(
                    amount = rate.pricePerTroyOz,
                    fromCurrency = rate.currencyCode,
                    toCurrency = cleanTarget,
                    ratesToBase = ratesToBase,
                ) ?: return rate
            if (converted <= 0.0) return rate
            val rounded = round(converted * 100.0) / 100.0
            return rate.copy(
                pricePerTroyOz = rounded,
                currencyCode = cleanTarget,
            )
        }
    }
}
