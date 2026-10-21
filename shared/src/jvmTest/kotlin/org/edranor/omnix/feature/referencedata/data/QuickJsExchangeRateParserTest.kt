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
            assertEquals(1.305, rates["USD"])
            assertEquals(1.182, rates["EUR"])
            assertEquals(1.785, rates["CAD"])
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
            assertEquals(1.182, rates["EUR"])
            assertEquals(1.305, rates["USD"])
            assertEquals(195.42, rates["JPY"])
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
            assertEquals(0.92, rates["EUR"])
            assertEquals(0.77, rates["GBP"])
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
    fun testMalformedJsonReturnsFailure() =
        runTest {
            val malformed = "<html>Not Found</html>"
            val result = parser.parse(malformed, "GBP", defaultScript)
            assertTrue(result.isFailure)
        }
}
