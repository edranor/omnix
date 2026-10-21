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

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuickJsExchangeRateParserTest {
    private val parser = QuickJsExchangeRateParser()
    private val defaultScript = DefaultExchangeRateScript.FALLBACK_SCRIPT

    @Test
    fun testParseExchangeRateApiResponse() =
        runTest {
            val json =
                """
                {
                    "result": "success",
                    "provider": "https://www.exchangerate-api.com",
                    "base_code": "GBP",
                    "rates": {
                        "GBP": 1,
                        "USD": 1.305,
                        "EUR": 1.182,
                        "CAD": 1.785
                    }
                }
                """.trimIndent()

            val result = parser.parse(json, "GBP", defaultScript)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(1.0, rates["GBP"])
            assertEquals(0.766284, rates["USD"]!!, 0.000001)
            assertEquals(0.846024, rates["EUR"]!!, 0.000001)
            assertEquals(0.560224, rates["CAD"]!!, 0.000001)
        }

    @Test
    fun testParseFrankfurterResponse() =
        runTest {
            val json =
                """
                {
                    "amount": 1.0,
                    "base": "GBP",
                    "date": "2026-10-21",
                    "rates": {
                        "EUR": 1.182,
                        "USD": 1.305,
                        "JPY": 195.42
                    }
                }
                """.trimIndent()

            val result = parser.parse(json, "GBP", defaultScript)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(1.0, rates["GBP"])
            assertEquals(0.846024, rates["EUR"]!!, 0.000001)
            assertEquals(0.766284, rates["USD"]!!, 0.000001)
            assertEquals(0.005117, rates["JPY"]!!, 0.000001)
        }

    @Test
    fun testParseStringNumericRates() =
        runTest {
            val json =
                """
                {
                    "date": "2026-10-21",
                    "base": "USD",
                    "rates": {
                        "EUR": "0.92",
                        "GBP": "0.77"
                    }
                }
                """.trimIndent()

            val result = parser.parse(json, "USD", defaultScript)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(1.0, rates["USD"])
            assertEquals(1.086957, rates["EUR"]!!, 0.000001)
            assertEquals(1.298701, rates["GBP"]!!, 0.000001)
        }

    @Test
    fun testUserCustomScriptWithMultiplier() =
        runTest {
            val customScript =
                """
                function parseExchangeRates(responseText, baseCurrency) {
                    var data = JSON.parse(responseText);
                    var res = {};
                    for (var k in data.rates) {
                        // Apply custom 5% buffer margin
                        res[k.toUpperCase()] = parseFloat(data.rates[k]) * 1.05;
                    }
                    res[baseCurrency.toUpperCase()] = 1.0;
                    return JSON.stringify(res);
                }
                """.trimIndent()

            val json = """{"rates": {"USD": 1.00, "EUR": 2.00}}"""
            val result = parser.parse(json, "USD", customScript)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(1.0, rates["USD"])
            assertEquals(2.10, rates["EUR"]!!, 0.001)
        }

    @Test
    fun testParseInvertsQuotesToRateToBase() =
        runTest {
            // When base is GBP, 1 GBP = 1.19 EUR and 1.33 USD
            val json = """{"base": "GBP", "rates": {"EUR": 1.19, "USD": 1.33}}"""
            val result = parser.parse(json, "GBP", defaultScript)
            assertTrue(result.isSuccess)
            val rates = result.getOrThrow()
            assertEquals(1.0, rates["GBP"])
            // 1 EUR = 1 / 1.19 ≈ 0.840336 GBP (rate to base)
            assertEquals(0.840336, rates["EUR"]!!, 0.000001)
            // 1 USD = 1 / 1.33 ≈ 0.75188 GBP (rate to base)
            assertEquals(0.751880, rates["USD"]!!, 0.000001)
        }

    @Test
    fun testMalformedJsonReturnsFailure() =
        runTest {
            val malformed = "<html>Not Found</html>"
            val result = parser.parse(malformed, "GBP", defaultScript)
            assertTrue(result.isFailure)
        }
}
