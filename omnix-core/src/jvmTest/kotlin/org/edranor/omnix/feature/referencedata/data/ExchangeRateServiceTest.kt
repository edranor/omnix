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

import com.russhwolf.settings.MapSettings
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExchangeRateServiceTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var service: ExchangeRateService

    @Before
    fun setup() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port

        server.createContext("/api/primary/latest/GBP") { exchange ->
            val json =
                """
                {
                    "result": "success",
                    "base_code": "GBP",
                    "rates": {
                        "USD": 1.305,
                        "EUR": 1.182
                    }
                }
                """.trimIndent()
            val bytes = json.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.write(bytes)
            exchange.close()
        }

        server.createContext("/api/primary/fail/GBP") { exchange ->
            exchange.sendResponseHeaders(500, 0)
            exchange.close()
        }

        server.createContext("/api/secondary/latest") { exchange ->
            val json =
                """
                {
                    "base": "GBP",
                    "rates": {
                        "USD": 1.310,
                        "EUR": 1.185
                    }
                }
                """.trimIndent()
            val bytes = json.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.write(bytes)
            exchange.close()
        }

        server.start()

        settingsRepository = SettingsRepository(MapSettings())
        service = ExchangeRateService(settingsRepository = settingsRepository)
    }

    @After
    fun teardown() {
        server.stop(0)
    }

    @Test
    fun testResolveUrlSubstitutesBaseCurrency() {
        val template = "https://example.com/api/{base}/rates"
        assertEquals("https://example.com/api/GBP/rates", service.resolveUrl(template, "gbp"))
        assertEquals("https://example.com/api/EUR/rates", service.resolveUrl(template, "EUR"))
    }

    @Test
    fun testFetchRatesFromPrimarySuccess() =
        runTest {
            settingsRepository.updateExchangeRatesPrimaryUrl("http://127.0.0.1:$port/api/primary/latest/{base}")
            settingsRepository.updateExchangeRatesSecondaryUrl("http://127.0.0.1:$port/api/secondary/latest?base={base}")

            val result = service.fetchRates("GBP")
            assertTrue(result.isSuccess)
            val fetchResult = result.getOrThrow()
            assertFalse(fetchResult.isFallback)
            assertEquals("http://127.0.0.1:$port/api/primary/latest/GBP", fetchResult.sourceUrl)
            assertEquals(0.766284, fetchResult.rates["USD"]!!, 0.000001)
            assertEquals(0.846024, fetchResult.rates["EUR"]!!, 0.000001)
            assertEquals(1.0, fetchResult.rates["GBP"])
        }

    @Test
    fun testFetchRatesFallbackToSecondaryWhenPrimaryFails() =
        runTest {
            settingsRepository.updateExchangeRatesPrimaryUrl("http://127.0.0.1:$port/api/primary/fail/{base}")
            settingsRepository.updateExchangeRatesSecondaryUrl("http://127.0.0.1:$port/api/secondary/latest?base={base}")

            val result = service.fetchRates("GBP")
            assertTrue(result.isSuccess)
            val fetchResult = result.getOrThrow()
            assertTrue(fetchResult.isFallback)
            assertEquals(0.763359, fetchResult.rates["USD"]!!, 0.000001)
            assertEquals(0.843882, fetchResult.rates["EUR"]!!, 0.000001)
        }

    @Test
    fun testTestScriptDryRun() =
        runTest {
            val url = "http://127.0.0.1:$port/api/primary/latest/{base}"
            val script = DefaultExchangeRateScript.FALLBACK_SCRIPT
            val result = service.testScript(url, "GBP", script)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(0.766284, rates["USD"]!!, 0.000001)
        }
}
