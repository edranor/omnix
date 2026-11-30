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

package org.edranor.omnix.feature.inventory.domain.ezentry

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BritishCoinConcordanceResolverTest {
    private val resolver = BritishCoinConcordanceResolver()
    private val sanitizer = CoinIntakeSanitizer()

    @Test
    fun `resolves 1942 Half Crown to Spink 4080 KM 856 and 500 silver`() =
        runTest {
            val draft = sanitizer.sanitize("UK 1942 Half Crown")
            val results = resolver.search(draft, "COINS")

            assertEquals(1, results.size)
            val hit = results.first()
            assertEquals(CatalogSource.OFFLINE_CONCORDANCE, hit.source)
            assertEquals("S.4080", hit.catalogCode)
            assertTrue(hit.publisherCodes.contains("KM" to "KM# 856"))
            assertTrue(hit.publisherCodes.contains("S" to "S.4080"))
            assertEquals("Silver (.500 Silver, 50% Cu)", hit.composition)
            assertEquals(14.14, hit.weightG)
            assertEquals(32.3, hit.diameterMm)
        }

    @Test
    fun `resolves 1953 Half Crown Coronation and 1921 Penny`() =
        runTest {
            val cor1953 = resolver.search(sanitizer.sanitize("UK 1953 2/6"), "COINS")
            assertEquals(1, cor1953.size)
            assertEquals("S.4145", cor1953.first().catalogCode)
            assertTrue(cor1953.first().publisherCodes.contains("KM" to "KM# 893"))

            val penny1921 = resolver.search(sanitizer.sanitize("GB 1921 1d"), "COINS")
            assertEquals(1, penny1921.size)
            assertEquals("S.4051", penny1921.first().catalogCode)
            assertTrue(penny1921.first().publisherCodes.contains("KM" to "KM# 810"))
        }

    @Test
    fun `ignores non-GB countries and non-coin categories`() =
        runTest {
            val usDraft = sanitizer.sanitize("US 1942 1 Cent")
            assertTrue(resolver.search(usDraft, "COINS").isEmpty())
            assertTrue(resolver.search(sanitizer.sanitize("UK 1942 Half Crown"), "STAMPS").isEmpty())
        }
}
