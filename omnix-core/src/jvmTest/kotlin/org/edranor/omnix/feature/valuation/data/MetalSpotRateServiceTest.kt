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

import com.russhwolf.settings.MapSettings
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MetalSpotRateServiceTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var service: MetalSpotRateService

    @Before
    fun setup() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port

        registerJson("/price/XAU", """{"symbol":"XAU","name":"Gold","price":2650.45,"currency":"USD","updatedAt":"2026-12-07T15:00:00Z"}""")
        registerJson("/price/XAG", """{"symbol":"XAG","name":"Silver","price":31.25,"updatedAt":"2026-12-07T15:00:00Z"}""")
        registerJson("/price/XPT", """{"symbol":"XPT","name":"Platinum","price":980.10,"currency":"USD"}""")
        registerJson("/price/XPD", """{"symbol":"XPD","name":"Palladium","price":1025.00,"currency":"USD"}""")

        registerJson("/partial/XAU", """{"symbol":"XAU","price":2700.00,"currency":"USD"}""")
        server.createContext("/partial/XAG") { exchange ->
            exchange.sendResponseHeaders(500, 0)
            exchange.close()
        }

        server.createContext("/fail") { exchange ->
            exchange.sendResponseHeaders(503, 0)
            exchange.close()
        }

        registerJson(
            "/batch/object",
            """{"currency":"GBP","rates":{"XAU":2100.50,"GBP_IGNORE":1.0,"GBPXAG":24.80,"platinum":780.00}}""",
        )

        registerJson(
            "/batch/array",
            """[{"symbol":"XAU","price":2655.0,"currency":"USD"},{"metal":"XAG","price":31.5,"currency":"USD"},{"symbol":"BTC","price":95000.0}]""",
        )

        server.start()

        settingsRepository = SettingsRepository(MapSettings())
        service = MetalSpotRateService(settingsRepository = settingsRepository)
    }

    private fun registerJson(
        path: String,
        json: String,
    ) {
        server.createContext(path) { exchange ->
            val bytes = json.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.write(bytes)
            exchange.close()
        }
    }

    @After
    fun teardown() {
        server.stop(0)
    }

    @Test
    fun testResolveUrlSubstitutesPlaceholders() {
        val template = "https://example.com/spot/{metal}/{currency}"
        assertEquals("https://example.com/spot/XAU/GBP", service.resolveUrl(template, "xau", "gbp"))
        val upperTemplate = "https://example.com/spot/{METAL}?c={CURRENCY}"
        assertEquals("https://example.com/spot/XAG?c=USD", service.resolveUrl(upperTemplate, "XAG", ""))
    }

    @Test
    fun testSettingsDefaultUpdateAndReset() {
        assertEquals(SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL, settingsRepository.spotMetalRatesUrl.value)
        settingsRepository.updateSpotMetalRatesUrl("https://custom.example/spot/{metal}")
        assertEquals("https://custom.example/spot/{metal}", settingsRepository.spotMetalRatesUrl.value)
        settingsRepository.resetSpotMetalRatesUrl()
        assertEquals(SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL, settingsRepository.spotMetalRatesUrl.value)
    }

    @Test
    fun testFetchPerMetalSuccess() =
        runTest {
            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/price/{metal}")

            val result = service.fetchSpotRates()
            assertTrue(result.isSuccess)
            val fetchResult = result.getOrThrow()
            assertEquals("127.0.0.1", fetchResult.sourceName)
            assertEquals(4, fetchResult.rates.size)

            val byCode = fetchResult.rates.associateBy { it.metalCode }
            assertEquals(2650.45, byCode["XAU"]!!.pricePerTroyOz, 0.001)
            assertEquals("USD", byCode["XAU"]!!.currencyCode)
            assertEquals(31.25, byCode["XAG"]!!.pricePerTroyOz, 0.001)
            assertEquals("USD", byCode["XAG"]!!.currencyCode)
            assertEquals(980.10, byCode["XPT"]!!.pricePerTroyOz, 0.001)
            assertEquals(1025.00, byCode["XPD"]!!.pricePerTroyOz, 0.001)
        }

    @Test
    fun testFetchPerMetalPartialSuccess() =
        runTest {
            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/partial/{metal}")

            val result = service.fetchSpotRates(metalCodes = listOf("XAU", "XAG"))
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow().rates
            assertEquals(1, rates.size)
            assertEquals("XAU", rates.first().metalCode)
            assertEquals(2700.00, rates.first().pricePerTroyOz, 0.001)
        }

    @Test
    fun testFetchBatchObjectSuccess() =
        runTest {
            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/batch/object")

            val result = service.fetchSpotRates()
            assertTrue(result.isSuccess)
            val byCode = result.getOrThrow().rates.associateBy { it.metalCode }
            assertEquals(3, byCode.size)
            assertEquals(2100.50, byCode["XAU"]!!.pricePerTroyOz, 0.001)
            assertEquals("GBP", byCode["XAU"]!!.currencyCode)
            assertEquals(24.80, byCode["XAG"]!!.pricePerTroyOz, 0.001)
            assertEquals(780.00, byCode["XPT"]!!.pricePerTroyOz, 0.001)
        }

    @Test
    fun testFetchBatchArrayFiltersAllowedMetals() =
        runTest {
            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/batch/array")

            val result = service.fetchSpotRates()
            assertTrue(result.isSuccess)
            val byCode = result.getOrThrow().rates.associateBy { it.metalCode }
            assertEquals(2, byCode.size)
            assertEquals(2655.0, byCode["XAU"]!!.pricePerTroyOz, 0.001)
            assertEquals(31.5, byCode["XAG"]!!.pricePerTroyOz, 0.001)
        }

    @Test
    fun testFetchFailsOnBlankUrlOrServerError() =
        runTest {
            settingsRepository.updateSpotMetalRatesUrl("")
            assertTrue(service.fetchSpotRates().isFailure)

            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/fail")
            assertTrue(service.fetchSpotRates().isFailure)
        }

    @Test
    fun testConvertToTargetCurrency() {
        val usdGold =
            MetalSpotRateModel(
                metalCode = "XAU",
                pricePerTroyOz = 2650.00,
                currencyCode = "USD",
                sourceName = "api.gold-api.com",
            )
        // Base = GBP (1.0), USD rateToBase = 0.80 -> 2650 USD * 0.80 = 2120.00 GBP
        val ratesToBase = mapOf("GBP" to 1.0, "USD" to 0.80)

        val converted = MetalSpotRateService.convertToTargetCurrency(usdGold, "GBP", ratesToBase)
        assertEquals("GBP", converted.currencyCode)
        assertEquals(2120.00, converted.pricePerTroyOz, 0.001)
        assertEquals("api.gold-api.com", converted.sourceName)

        // Same currency returns unchanged
        val same = MetalSpotRateService.convertToTargetCurrency(usdGold, "USD", ratesToBase)
        assertEquals(usdGold, same)

        // Missing exchange rate gracefully keeps original USD quote
        val fallback = MetalSpotRateService.convertToTargetCurrency(usdGold, "EUR", ratesToBase)
        assertEquals(usdGold, fallback)
    }

    @Test
    fun testFetchSpotRatesRethrowsCancellationException() =
        runBlocking {
            server.createContext("/slow") { exchange ->
                try {
                    Thread.sleep(5_000)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } finally {
                    exchange.close()
                }
            }
            settingsRepository.updateSpotMetalRatesUrl("http://127.0.0.1:$port/slow")

            var caughtCancellation = false
            val job =
                launch {
                    try {
                        service.fetchSpotRates()
                    } catch (ce: CancellationException) {
                        caughtCancellation = true
                        throw ce
                    }
                }
            kotlinx.coroutines.delay(50)
            job.cancel("cancelled by test")
            job.join()
            assertTrue(caughtCancellation, "CancellationException should propagate instead of returning Result.failure")
        }
}
