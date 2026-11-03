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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InventoryStatusFilterBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testExtractStatusFilter() {
        assertNull(extractStatusFilter(""))
        assertNull(extractStatusFilter("year:1950 AND country:FR"))
        assertEquals(InventoryStatus.OWNED, extractStatusFilter("status: OWNED"))
        assertEquals(InventoryStatus.WANTED, extractStatusFilter("status:\"WANTED\""))
        assertEquals(InventoryStatus.SOLD, extractStatusFilter("status: sold"))
        assertEquals(InventoryStatus.TRADED, extractStatusFilter("status:'TRADED'"))
        assertEquals(InventoryStatus.IN_TRANSIT, extractStatusFilter("inventory_status: IN_TRANSIT"))
        assertEquals(InventoryStatus.IN_TRANSIT, extractStatusFilter("status: \"In Transit\""))
        assertEquals(InventoryStatus.FOR_SALE, extractStatusFilter("status: FOR_SALE"))
        assertEquals(InventoryStatus.OWNED, extractStatusFilter("year:1950 AND status: OWNED"))
        assertNull(extractStatusFilter("status: NON_EXISTENT"))
    }

    @Test
    fun testRemoveStatusFilter() {
        assertEquals("", removeStatusFilter(""))
        assertEquals("year:1950", removeStatusFilter("year:1950"))
        assertEquals("", removeStatusFilter("status: OWNED"))
        assertEquals("year:1950", removeStatusFilter("year:1950 AND status: OWNED"))
        assertEquals("year:1950", removeStatusFilter("status: OWNED AND year:1950"))
        assertEquals("year:1950", removeStatusFilter("(status: OWNED) AND year:1950"))
        assertEquals("country:FR AND year:1950", removeStatusFilter("country:FR AND status: OWNED AND year:1950"))
    }

    @Test
    fun testApplyStatusFilter() {
        assertEquals("status: OWNED", applyStatusFilter("", InventoryStatus.OWNED))
        assertEquals("year:1950 AND status: WANTED", applyStatusFilter("year:1950", InventoryStatus.WANTED))
        assertEquals("year:1950 AND status: SOLD", applyStatusFilter("year:1950 AND status: OWNED", InventoryStatus.SOLD))
        assertEquals("year:1950", applyStatusFilter("year:1950 AND status: OWNED", null))
        assertEquals("", applyStatusFilter("status: OWNED", null))
    }

    @Test
    fun testStatusFilterBarRenderingAndInteractions() {
        var query = ""
        composeTestRule.setContent {
            InventoryStatusFilterBar(
                searchQuery = query,
                onSearchQueryChange = { query = it },
            )
        }

        // All status chips are displayed
        composeTestRule.onNodeWithText("All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Owned").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wanted").assertIsDisplayed()
        composeTestRule.onNodeWithText("For Sale").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sold").assertIsDisplayed()
        composeTestRule.onNodeWithText("Traded").assertIsDisplayed()
        composeTestRule.onNodeWithText("In Transit").assertIsDisplayed()

        // "All" is selected when query has no status filter
        composeTestRule.onNodeWithTag("status_chip_all").assertIsSelected()

        // Click "Wanted" chip
        composeTestRule.onNodeWithText("Wanted").performClick()
        assertEquals("status: WANTED", query)
    }

    @Test
    fun testStatusFilterBarSelectsActiveChipFromQuery() {
        var query = "year:1950 AND status: WANTED"
        composeTestRule.setContent {
            InventoryStatusFilterBar(
                searchQuery = query,
                onSearchQueryChange = { query = it },
            )
        }

        composeTestRule.onNodeWithTag("status_chip_wanted").assertIsSelected()

        // Clicking "All" removes the status filter while keeping the rest of the query
        composeTestRule.onNodeWithText("All").performClick()
        assertEquals("year:1950", query)
    }

    @Test
    fun testStatusFilterBarToggleDeselection() {
        var query = "status: OWNED"
        composeTestRule.setContent {
            InventoryStatusFilterBar(
                searchQuery = query,
                onSearchQueryChange = { query = it },
            )
        }

        composeTestRule.onNodeWithTag("status_chip_owned").assertIsSelected()

        // Clicking the already selected "Owned" chip toggles it off
        composeTestRule.onNodeWithTag("status_chip_owned").performClick()
        assertEquals("", query)
    }
}
