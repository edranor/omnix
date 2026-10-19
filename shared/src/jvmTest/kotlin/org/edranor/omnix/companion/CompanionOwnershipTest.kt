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
}
