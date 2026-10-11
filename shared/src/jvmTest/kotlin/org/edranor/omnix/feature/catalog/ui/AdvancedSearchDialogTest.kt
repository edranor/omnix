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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdvancedSearchDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAdvancedSearchDialog_rendersHeadersAndPreview() {
        composeTestRule.setContent {
            AdvancedSearchDialog(
                initialQuery = "title = Machin",
                onDismissRequest = {},
                onApplyQuery = {},
                fetchMatchCount = { 12L },
            )
        }

        // Header and badge
        composeTestRule.onNodeWithText("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("12 items matched").assertIsDisplayed()

        // Column headers
        composeTestRule.onNodeWithText("GROUP").assertIsDisplayed()
        composeTestRule.onNodeWithText("FIELD").assertIsDisplayed()
        composeTestRule.onNodeWithText("OPERATOR").assertIsDisplayed()
        composeTestRule.onNodeWithText("SEARCH VALUE").assertIsDisplayed()
        composeTestRule.onNodeWithText("CONNECTOR").assertIsDisplayed()

        // Query preview card
        composeTestRule.onNodeWithText("Query Preview:").assertIsDisplayed()
        composeTestRule.onNodeWithText("title = Machin").assertIsDisplayed()
    }

    @Test
    fun testAdvancedSearchDialog_appliesQuery() {
        var appliedQuery: String? = null
        var dismissed = false

        composeTestRule.setContent {
            AdvancedSearchDialog(
                initialQuery = "year = 1982",
                onDismissRequest = { dismissed = true },
                onApplyQuery = { appliedQuery = it },
            )
        }

        composeTestRule.onNodeWithText("Apply Search").performClick()

        assertEquals("year = 1982", appliedQuery)
        assertTrue(dismissed)
    }

    @Test
    fun testAdvancedSearchDialog_addConditionAndClearAll() {
        composeTestRule.setContent {
            AdvancedSearchDialog(
                initialQuery = "Title = 'Stamp'",
                onDismissRequest = {},
                onApplyQuery = {},
            )
        }

        // Click Add Condition
        composeTestRule.onNodeWithText("Add Condition").performClick()

        // Clear All should now be visible and clickable
        composeTestRule.onNodeWithText("Clear All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All").performClick()

        // After Clear All, query preview displays "(matches all items)"
        composeTestRule.onNodeWithText("(matches all items)").assertIsDisplayed()
    }

    @Test
    fun testAdvancedSearchDialog_cancelDismisses() {
        var dismissed = false

        composeTestRule.setContent {
            AdvancedSearchDialog(
                initialQuery = "",
                onDismissRequest = { dismissed = true },
                onApplyQuery = {},
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }
}
