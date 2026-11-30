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
import kotlin.test.assertTrue

class AiSearchQueryHelperTest {
    @Test
    fun testComputeDefaultQueryHandlesDefinitivesAndCatalogNumbers() {
        // 1. With catalog code, prioritizes catalog code as most exact identifier
        val dataWithCatCode =
            AiIdentificationData(
                country = "Great Britain",
                year = "1971",
                denomination = "14p",
                series = "Machin Definitives",
                catalogNumber = "SG 846",
            )
        assertEquals("SG 846", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataWithCatCode))

        // 2. Without catalog code, but with series and denomination (definitive pattern)
        val dataDefinitiveNoCatCode =
            AiIdentificationData(
                country = "Great Britain",
                year = "1971",
                denomination = "14p",
                series = "Machin Definitives",
                catalogNumber = null,
            )
        assertEquals("set:\"Machin\" 14p", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataDefinitiveNoCatCode))

        // 3. Commemorative with country and year, but no denomination or catalog number
        val dataCommemorative =
            AiIdentificationData(
                country = "Great Britain",
                year = "1940",
                series = "Stamp Centenary Issue",
                catalogNumber = null,
            )
        assertEquals("Great Britain 1940", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataCommemorative))
    }

    @Test
    fun testComputeDefaultQueryFallbacks() {
        // 1. Missing year and denomination, but has catalog number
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
                series = "Machin Definitives",
            )
        assertEquals("set:\"Machin\"", AiSearchQueryHelper.computeDefaultCatalogSearchQuery(dataSeriesOnly))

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
        assertEquals("Machin", AiSearchQueryHelper.cleanSeries("Machin Definitives"))
        assertEquals("Machin", AiSearchQueryHelper.cleanSeries("Machin Definitive"))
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
                year = "1971",
                denomination = "14p",
                series = "Machin Definitives",
                catalogNumber = "SG 846, Scott 585",
            )

        val options = AiSearchQueryHelper.getSearchOptions(data)

        // Must include individual catalog codes
        assertTrue(options.any { it.label == "Cat #: SG 846" && it.query == "SG 846" })
        assertTrue(options.any { it.label == "Cat #: Scott 585" && it.query == "Scott 585" })

        // Must include Set + Denomination for definitives
        assertTrue(options.any { it.label == "Set: Machin 14p" && it.query == "set:\"Machin\" 14p" })

        // Must include Set alone
        assertTrue(options.any { it.label == "Set: Machin" && it.query == "set:\"Machin\"" })

        // Must include Country & Year
        assertTrue(options.any { it.label == "Great Britain (1971)" && it.query == "Great Britain 1971" })
    }
}
