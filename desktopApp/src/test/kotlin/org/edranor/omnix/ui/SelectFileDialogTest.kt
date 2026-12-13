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

package org.edranor.omnix.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * UI tests for [SelectFileDialog] OCF file detection and sold-inventory opt-in behavior.
 */
class SelectFileDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun includeSoldCheckboxAppearsOnlyForOcfSelectionAndPassesToggleState() {
        var selectedFilesResult: List<String>? = null
        var includeSoldResult: Boolean? = null
        var skipExistingResult: Boolean? = null
        var includeVariantsResult: Boolean? = null

        composeRule.setContent {
            MaterialTheme {
                SelectFileDialog(
                    title = "Import Data",
                    availableFiles = listOf("colnect_stamps.csv", "shop_migration.json"),
                    isOcfFileDetector = { fileName -> fileName.endsWith(".json", ignoreCase = true) },
                    onDismiss = {},
                    onFileSelected = { files, _, includeSold, skipExisting, includeVariants ->
                        selectedFilesResult = files
                        includeSoldResult = includeSold
                        skipExistingResult = skipExisting
                        includeVariantsResult = includeVariants
                    },
                )
            }
        }

        // Skip existing items and Include variants checkboxes are always visible
        composeRule.onNodeWithText("Skip existing items").assertIsDisplayed()
        composeRule.onNodeWithText("Include variants").assertIsDisplayed()

        // Initially nothing is selected: OCF checkbox is hidden
        composeRule.onNodeWithText("Include sold inventory items").assertDoesNotExist()

        // Selecting a non-OCF CSV keeps OCF checkbox hidden, then deselect it before choosing OCF JSON
        composeRule.onNodeWithText("colnect_stamps.csv").performMouseInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Include sold inventory items").assertDoesNotExist()
        composeRule.onNodeWithText("colnect_stamps.csv").performMouseInput { click() }
        composeRule.waitForIdle()

        // Selecting an OCF JSON reveals the checkbox (default checked -> true), skipExisting defaults to false, includeVariants defaults to true
        composeRule.onNodeWithText("shop_migration.json").performMouseInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Include sold inventory items").assertIsDisplayed()

        composeRule.onNodeWithText("Import (1)").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("shop_migration.json"), selectedFilesResult)
        assertTrue(includeSoldResult ?: false)
        assertFalse(skipExistingResult ?: true)
        assertTrue(includeVariantsResult ?: false)

        // Toggle includeSold off, skipExisting on, includeVariants off -> passes false / true / false
        selectedFilesResult = null
        includeSoldResult = null
        skipExistingResult = null
        includeVariantsResult = null
        composeRule.onNodeWithText("Include sold inventory items").performClick()
        composeRule.onNodeWithText("Skip existing items").performClick()
        composeRule.onNodeWithText("Include variants").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Import (1)").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("shop_migration.json"), selectedFilesResult)
        assertFalse(includeSoldResult ?: true)
        assertTrue(skipExistingResult ?: false)
        assertFalse(includeVariantsResult ?: true)
    }
}
