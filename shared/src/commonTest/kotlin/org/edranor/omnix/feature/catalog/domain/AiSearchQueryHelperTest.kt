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

package org.edranor.omnix.feature.catalog.domain

import org.edranor.omnix.core.domain.tools.AiIdentificationData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AiSearchQueryHelperTest {
    @Test
    fun testComputeDefaultQueryPrioritizesCountryAndSeriesOverYear() {
        val dataWithSeries =
            AiIdentificationData(
                country = "Great Britain",
                year = "1940",
                denomination = "3d",
                series = "Stamp Centenary Issue",
                catalogNumber = "SG 484",
            )

        val defaultQuery = AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataWithSeries)
        assertEquals("Great Britain Stamp Centenary", defaultQuery)
        assertFalse(defaultQuery.contains("3d"), "Default query must never include fragile denomination strings")

        // When series is absent, falls back to Country + Year
        val dataNoSeries =
            AiIdentificationData(
                country = "Great Britain",
                year = "1940",
                denomination = "3d",
                series = null,
                catalogNumber = "SG 484",
            )
        val fallbackQuery = AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataNoSeries)
        assertEquals("Great Britain 1940", fallbackQuery)
    }

    @Test
    fun testComputeDefaultQueryFallbacks() {
        // 1. Missing year, but has catalog number
        val dataNoYear =
            AiIdentificationData(
                country = "Great Britain",
                year = null,
                catalogNumber = "SG 484, Scott 257",
            )
        assertEquals("SG 484", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataNoYear))

        // 2. Missing country and year, but has series
        val dataSeriesOnly =
            AiIdentificationData(
                series = "Stamp Centenary Issue",
            )
        assertEquals("Stamp Centenary", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataSeriesOnly))

        // 3. Country only
        val dataCountryOnly =
            AiIdentificationData(
                country = "France",
            )
        assertEquals("France", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataCountryOnly))

        // 4. Year only
        val dataYearOnly =
            AiIdentificationData(
                year = "1953",
            )
        assertEquals("1953", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataYearOnly))

        // 5. Empty data
        val dataEmpty = AiIdentificationData()
        assertEquals("", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataEmpty))
    }

    @Test
    fun testSplitCatalogNumbers() {
        assertEquals(listOf("SG 484"), AiSearchQueryHelper.splitCatalogNumbers("SG 484"))
        assertEquals(listOf("SG 484", "Scott 257"), AiSearchQueryHelper.splitCatalogNumbers("SG 484, Scott 257"))
        assertEquals(listOf("SG 484", "Michel 224"), AiSearchQueryHelper.splitCatalogNumbers("SG 484 / Michel 224"))
        assertEquals(
            listOf("SG 484", "Yvert 300", "Scott 257"),
            AiSearchQueryHelper.splitCatalogNumbers("SG 484; Yvert 300 | Scott 257"),
        )
        assertTrue(AiSearchQueryHelper.splitCatalogNumbers(null).isEmpty())
        assertTrue(AiSearchQueryHelper.splitCatalogNumbers("   ").isEmpty())
    }

    @Test
    fun testCleanSeries() {
        assertEquals("Stamp Centenary", AiSearchQueryHelper.cleanSeries("Stamp Centenary Issue"))
        assertEquals("Wilding", AiSearchQueryHelper.cleanSeries("Wilding Series"))
        assertEquals("Machin", AiSearchQueryHelper.cleanSeries("Machin"))
        assertEquals("Set of 1940", AiSearchQueryHelper.cleanSeries("Set of 1940"))
        assertEquals("", AiSearchQueryHelper.cleanSeries(null))
        assertEquals("", AiSearchQueryHelper.cleanSeries(""))
    }

    @Test
    fun testGetSearchOptionsProvidesComprehensiveActionableFilters() {
        val data =
            AiIdentificationData(
                country = "Great Britain",
                year = "1940",
                denomination = "3d",
                series = "Stamp Centenary Issue",
                catalogNumber = "SG 484, Scott 257",
            )

        val options = AiSearchQueryHelper.getSearchOptions(data)

        // Must include Country & Year
        assertTrue(options.any { it.label == "Great Britain (1940)" && it.query == "Great Britain 1940" })

        // Must include individual catalog codes
        assertTrue(options.any { it.label == "Cat #: SG 484" && it.query == "SG 484" })
        assertTrue(options.any { it.label == "Cat #: Scott 257" && it.query == "Scott 257" })

        // Must include Series
        assertTrue(options.any { it.label == "Series: Stamp Centenary" && it.query == "Stamp Centenary" })

        // None of the actionable search options should contain "3d"
        assertFalse(options.any { it.query.contains("3d") })
    }
}
