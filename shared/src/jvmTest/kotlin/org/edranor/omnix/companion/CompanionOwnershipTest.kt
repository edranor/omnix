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

package org.edranor.omnix.companion

import org.edranor.omnix.companion.domain.CompanionOwnershipStatus
import org.edranor.omnix.companion.domain.resolveOwnershipInfo
import org.edranor.omnix.companion.ui.CompanionDestination
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompanionOwnershipTest {
    @Test
    fun testResolveOwnershipInfo_emptySummaries_returnsNotOwned() {
        val info = resolveOwnershipInfo(emptyList())
        assertEquals(CompanionOwnershipStatus.NOT_OWNED, info.status)
        assertEquals(0, info.quantity)
        assertNull(info.condition)
        assertNull(info.totalCost)
    }

    @Test
    fun testResolveOwnershipInfo_onlyWantedSummaries_returnsWanted() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_w1",
                    status = "WANTED",
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_w2",
                    status = "WANTED",
                    quantity = 2.0,
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.WANTED, info.status)
        assertEquals(3, info.quantity)
        assertNull(info.condition)
    }

    @Test
    fun testResolveOwnershipInfo_ownedSummaries_returnsOwnedWithAggregatedTotals() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_o1",
                    status = "OWNED",
                    conditionName = "Mint Never Hinged",
                    purchasePrice = 45.0,
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_o2",
                    status = "OWNED",
                    conditionName = "Fine Used",
                    purchasePrice = 20.0,
                    quantity = 2.0,
                ),
                InventorySummaryModel(
                    id = "inv_w1",
                    status = "WANTED",
                    quantity = 1.0,
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        // Owned status takes precedence over wanted for catalog ownership badges
        assertEquals(CompanionOwnershipStatus.OWNED, info.status)
        assertEquals(3, info.quantity)
        assertEquals("Mint Never Hinged", info.condition)
        assertEquals(65.0, info.totalCost)
    }

    @Test
    fun testResolveOwnershipInfo_conditionCodeFallback() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_o1",
                    status = "OWNED",
                    conditionCode = "VF",
                    conditionName = null,
                    quantity = 1.0,
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.OWNED, info.status)
        assertEquals("VF", info.condition)
    }

    @Test
    fun testResolveOwnershipInfo_onlySoldSummaries_returnsSold() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_s1",
                    status = "SOLD",
                    soldDate = "2026-10-19",
                    soldTo = "John Doe",
                    quantity = 1.0,
                    financialDetails = FinancialDetails(soldPrice = 75.0),
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.SOLD, info.status)
        assertEquals(1, info.quantity)
        assertEquals(75.0, info.soldPrice)
        assertEquals("2026-10-19", info.soldDate)
        assertEquals("John Doe", info.soldTo)
    }

    @Test
    fun testResolveOwnershipInfo_ownedTakesPrecedenceOverSold() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_o1",
                    status = "OWNED",
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_s1",
                    status = "SOLD",
                    quantity = 1.0,
                    financialDetails = FinancialDetails(soldPrice = 50.0),
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.OWNED, info.status)
    }

    @Test
    fun testResolveOwnershipInfo_forSaleSummaries_returnsForSale() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_fs1",
                    status = "FOR_SALE",
                    quantity = 2.0,
                    purchasePrice = 30.0,
                    conditionName = "Fine",
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.FOR_SALE, info.status)
        assertEquals(2, info.quantity)
        assertEquals("Fine", info.condition)
        assertEquals(30.0, info.totalCost)
    }

    @Test
    fun testResolveOwnershipInfo_ownedTakesPrecedenceOverForSale() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_o1",
                    status = "OWNED",
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_fs1",
                    status = "FOR_SALE",
                    quantity = 1.0,
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.OWNED, info.status)
    }

    @Test
    fun testResolveOwnershipInfo_forSaleTakesPrecedenceOverWantedAndSold() {
        val summaries =
            listOf(
                InventorySummaryModel(
                    id = "inv_fs1",
                    status = "FOR_SALE",
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_w1",
                    status = "WANTED",
                    quantity = 1.0,
                ),
                InventorySummaryModel(
                    id = "inv_s1",
                    status = "SOLD",
                    quantity = 1.0,
                ),
            )

        val info = resolveOwnershipInfo(summaries)
        assertEquals(CompanionOwnershipStatus.FOR_SALE, info.status)
    }

    @Test
    fun testCompanionDestinations_containsExpectedTabs() {
        val destinations = CompanionDestination.entries
        assertEquals(4, destinations.size)
        assertEquals(CompanionDestination.CATALOG, destinations[0])
        assertEquals("Catalog", destinations[0].title)
        assertEquals(CompanionDestination.WANT_LIST, destinations[1])
        assertEquals("Want List", destinations[1].title)
        assertEquals(CompanionDestination.IDENTIFY, destinations[2])
        assertEquals("Identify", destinations[2].title)
        assertEquals(CompanionDestination.SYNC, destinations[3])
        assertEquals("Sync", destinations[3].title)
    }

    @Test
    fun testCollectibleSetsFilteringByCountryAndSection() {
        val engine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine()
        val sections =
            listOf(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_uk_kgv",
                    categoryId = "cat_stamps",
                    countryId = "country_gb",
                    name = "King George V",
                    startYear = 1910,
                    endYear = 1936,
                ),
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_fr_mari",
                    categoryId = "cat_stamps",
                    countryId = "country_fr",
                    name = "Marianne",
                    startYear = 1950,
                    endYear = 2000,
                ),
            )

        val sets =
            listOf(
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_gb_1",
                    categoryId = "cat_stamps",
                    name = "Silver Jubilee 1935",
                    countryId = "country_gb",
                    sectionId = "sec_uk_kgv",
                ),
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_gb_2",
                    categoryId = "cat_stamps",
                    name = "Unassigned UK Set",
                    countryId = "country_gb",
                    sectionId = null,
                ),
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_fr_1",
                    categoryId = "cat_stamps",
                    name = "France Red Cross",
                    countryId = "country_fr",
                    sectionId = "sec_fr_mari",
                ),
            )

        // Filter by country = country_gb
        val gbSets =
            sets.filter { set ->
                val matchesCountry =
                    set.countryId == "country_gb" ||
                        (set.countryId == null && set.sectionId != null && sections.any { it.id == set.sectionId && it.countryId == "country_gb" })
                matchesCountry
            }
        assertEquals(2, gbSets.size)
        assertEquals(listOf("set_gb_1", "set_gb_2"), gbSets.map { it.id })

        // Filter by country = country_gb AND section = sec_uk_kgv
        val kgvSets =
            sets.filter { set ->
                val matchesCountry =
                    set.countryId == "country_gb" ||
                        (set.countryId == null && set.sectionId != null && sections.any { it.id == set.sectionId && it.countryId == "country_gb" })
                val matchesSection =
                    run {
                        val resolved = engine.resolveSectionForSet(set, sections)
                        resolved?.id == "sec_uk_kgv" || set.sectionId == "sec_uk_kgv"
                    }
                matchesCountry && matchesSection
            }
        assertEquals(1, kgvSets.size)
        assertEquals("set_gb_1", kgvSets.first().id)
    }
}
