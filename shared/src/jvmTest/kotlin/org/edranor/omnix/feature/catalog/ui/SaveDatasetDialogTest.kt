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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SaveDatasetDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSaveDatasetDialog_displaysActiveCriteriaAndSavesNew() {
        var savedName: String? = null
        var savedSort: Boolean? = null
        var dismissed = false

        composeTestRule.setContent {
            SaveDatasetDialog(
                existingDatasets = emptyList(),
                hasActiveSort = true,
                onDismiss = { dismissed = true },
                onSaveNew = { name, sort ->
                    savedName = name
                    savedSort = sort
                },
                onUpdateExisting = { _, _ -> },
                currentQuery = "year = 2024",
                sortQuery = "title ASC",
            )
        }

        // Active criteria card displayed
        composeTestRule.onNodeWithText("Active Filter Criteria").assertIsDisplayed()
        composeTestRule.onNodeWithText("year = 2024").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("title ASC")[0].assertIsDisplayed()
        composeTestRule.onNodeWithText("Include active sort order").assertIsDisplayed()

        // Input new filter name
        composeTestRule.onNodeWithText("e.g. Inverted Watermarks").performTextInput("My 2024 Stamps")

        // Save
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("My 2024 Stamps", savedName)
        assertEquals(true, savedSort)
        assertFalse(dismissed)
    }

    @Test
    fun testSaveDatasetDialog_warnsOnDuplicateName() {
        val existing =
            listOf(
                SavedDatasetModel(
                    id = "1",
                    categoryId = "cat-1",
                    name = "Machins",
                    queryString = "title = 'Machin'",
                    sortQuery = null,
                    createdAt = null,
                ),
            )

        composeTestRule.setContent {
            SaveDatasetDialog(
                existingDatasets = existing,
                hasActiveSort = false,
                onDismiss = {},
                onSaveNew = { _, _ -> },
                onUpdateExisting = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("e.g. Inverted Watermarks").performTextInput("Machins")

        composeTestRule.onNodeWithText("A filter named 'Machins' already exists and will create a duplicate.").assertIsDisplayed()
    }

    @Test
    fun testSaveDatasetDialog_overwriteExistingMode() {
        val existing =
            listOf(
                SavedDatasetModel(
                    id = "dataset-1",
                    categoryId = "cat-1",
                    name = "First Filter",
                    queryString = "status = 'OWNED'",
                    sortQuery = null,
                    createdAt = null,
                ),
                SavedDatasetModel(
                    id = "dataset-2",
                    categoryId = "cat-1",
                    name = "Second Filter",
                    queryString = "year > 2000",
                    sortQuery = null,
                    createdAt = null,
                ),
            )
        var updatedId: String? = null
        var updatedSort: Boolean? = null

        composeTestRule.setContent {
            SaveDatasetDialog(
                existingDatasets = existing,
                hasActiveSort = false,
                onDismiss = {},
                onSaveNew = { _, _ -> },
                onUpdateExisting = { id, sort ->
                    updatedId = id
                    updatedSort = sort
                },
            )
        }

        // Switch to overwrite mode
        composeTestRule.onNodeWithText("Overwrite Existing").performClick()

        // First filter is default selected
        composeTestRule.onNodeWithText("First Filter").assertIsDisplayed()

        // Click Update
        composeTestRule.onNodeWithText("Update").performClick()

        assertEquals("dataset-1", updatedId)
        assertEquals(false, updatedSort)
    }

    @Test
    fun testSaveDatasetDialog_dismissInvokesCallback() {
        var dismissed = false

        composeTestRule.setContent {
            SaveDatasetDialog(
                existingDatasets = emptyList(),
                hasActiveSort = false,
                onDismiss = { dismissed = true },
                onSaveNew = { _, _ -> },
                onUpdateExisting = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }
}
