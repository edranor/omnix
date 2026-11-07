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

package org.edranor.omnix.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseDialogsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSwitchDatabaseDialog_displaysDatabasesAndCurrentIndicator() {
        var selectedDb: String? = null
        var dismissed = false

        composeTestRule.setContent {
            SwitchDatabaseDialog(
                availableDatabases = listOf("omnix.db", "special_stamps.db"),
                currentDatabase = "omnix.db",
                onDismiss = { dismissed = true },
                onDatabaseSelected = { selectedDb = it },
            )
        }

        // Verify title and subtitle
        composeTestRule.onNodeWithText("Switch Database").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 available in workspace").assertIsDisplayed()

        // Verify active database is labeled
        composeTestRule.onNodeWithText("omnix.db").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active").assertIsDisplayed()

        // Verify secondary database has switch button
        composeTestRule.onNodeWithText("special_stamps.db").assertIsDisplayed()
        composeTestRule.onNodeWithText("Switch").assertIsDisplayed()

        // Click switch button
        composeTestRule.onNodeWithText("Switch").performClick()
        assertEquals("special_stamps.db", selectedDb)
        assertFalse(dismissed)
    }

    @Test
    fun testSwitchDatabaseDialog_createNewDatabaseFlow() {
        var selectedDb: String? = null

        composeTestRule.setContent {
            SwitchDatabaseDialog(
                availableDatabases = listOf("omnix.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseSelected = { selectedDb = it },
            )
        }

        // Open create mode
        composeTestRule.onNodeWithText("New Database...").performClick()

        // Verify create mode header
        composeTestRule.onNodeWithText("Create New Database").assertIsDisplayed()

        // Enter new database name without .db
        composeTestRule.onNodeWithText("Database Name").performTextInput("my_collection")

        // Confirm creation
        composeTestRule.onNodeWithText("Create & Switch").performClick()

        assertEquals("my_collection.db", selectedDb)
    }

    @Test
    fun testSwitchDatabaseDialog_createNewDatabaseDuplicateValidation() {
        var selectedDb: String? = null

        composeTestRule.setContent {
            SwitchDatabaseDialog(
                availableDatabases = listOf("omnix.db", "coins.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseSelected = { selectedDb = it },
            )
        }

        // Open create mode
        composeTestRule.onNodeWithText("New Database...").performClick()

        // Enter duplicate database name
        composeTestRule.onNodeWithText("Database Name").performTextInput("coins")

        // Verify error message is shown
        composeTestRule.onNodeWithText("A database with this name already exists in the workspace").assertIsDisplayed()

        // Verify create button is disabled
        composeTestRule.onNodeWithText("Create & Switch").assertIsNotEnabled()
        assertEquals(null, selectedDb)
    }

    @Test
    fun testDeleteDatabaseDialog_disablesActiveDatabase() {
        var deletedDb: String? = null
        var dismissed = false

        composeTestRule.setContent {
            DeleteDatabaseDialog(
                availableDatabases = listOf("omnix.db", "old_archive.db"),
                currentDatabase = "omnix.db",
                onDismiss = { dismissed = true },
                onDatabaseDeleted = { deletedDb = it },
            )
        }

        // Verify title
        composeTestRule.onNodeWithText("Delete Database").assertIsDisplayed()

        // Verify active database is labeled and cannot be deleted
        composeTestRule.onNodeWithText("Active (cannot delete)").assertIsDisplayed()

        // Verify non-active database has delete button
        composeTestRule.onNodeWithText("old_archive.db").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").assertIsDisplayed()

        // Test dismiss button
        composeTestRule.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
        assertEquals(null, deletedDb)
    }

    @Test
    fun testDeleteDatabaseDialog_confirmationRequiresExactName() {
        var deletedDb: String? = null

        composeTestRule.setContent {
            DeleteDatabaseDialog(
                availableDatabases = listOf("omnix.db", "old_archive.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseDeleted = { deletedDb = it },
            )
        }

        // Click delete on old_archive.db
        composeTestRule.onNodeWithText("Delete").performClick()

        // Verify confirmation view appears
        composeTestRule.onNodeWithText("Confirm Permanent Deletion").assertIsDisplayed()
        composeTestRule.onNodeWithText("Permanently delete 'old_archive.db'?").assertIsDisplayed()

        // Confirm button should initially be disabled
        composeTestRule.onNodeWithText("Delete Database").assertIsNotEnabled()

        // Type mismatched name
        composeTestRule.onNodeWithText("old_archive.db").performTextInput("wrong_name")
        composeTestRule.onNodeWithText("Delete Database").assertIsNotEnabled()

        // Clear and type exact name
        composeTestRule.onNodeWithText("wrong_name").performTextInput("") // focus node
        // In compose tests, type the required text
        composeTestRule.setContent {
            DeleteDatabaseDialog(
                availableDatabases = listOf("omnix.db", "old_archive.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseDeleted = { deletedDb = it },
            )
        }
        composeTestRule.onNodeWithText("Delete").performClick()
        composeTestRule.onNodeWithText("old_archive.db").performTextInput("old_archive.db")
        composeTestRule.onNodeWithText("Delete Database").assertIsEnabled()
        composeTestRule.onNodeWithText("Delete Database").performClick()

        assertEquals("old_archive.db", deletedDb)
    }

    @Test
    fun testDeleteDatabaseDialog_cancelReturnsToList() {
        composeTestRule.setContent {
            DeleteDatabaseDialog(
                availableDatabases = listOf("omnix.db", "old_archive.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseDeleted = {},
            )
        }

        // Enter confirmation mode
        composeTestRule.onNodeWithText("Delete").performClick()
        composeTestRule.onNodeWithText("Confirm Permanent Deletion").assertIsDisplayed()

        // Click cancel
        composeTestRule.onNodeWithText("Cancel").performClick()

        // Verify returned to list mode
        composeTestRule.onNodeWithText("Delete Database").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").assertIsDisplayed()
    }

    @Test
    fun testDeleteDatabaseDialog_disablesDatabasesWithActiveStorefrontListings() {
        var deletedDb: String? = null

        composeTestRule.setContent {
            DeleteDatabaseDialog(
                availableDatabases = listOf("omnix.db", "coins.db", "scratch.db"),
                currentDatabase = "omnix.db",
                onDismiss = {},
                onDatabaseDeleted = { deletedDb = it },
                lockedDatabases = mapOf("coins.db" to "8102 Active Listings (cannot delete)"),
            )
        }

        // Verify lock badge is shown for coins.db even though it is not the active database
        composeTestRule.onNodeWithText("coins.db").assertIsDisplayed()
        composeTestRule.onNodeWithText("8102 Active Listings (cannot delete)").assertIsDisplayed()

        // Clicking on the locked coins.db card should not open confirmation view
        composeTestRule.onNodeWithText("coins.db").performClick()
        composeTestRule.onNodeWithText("Delete Database").assertIsDisplayed()
        assertEquals(null, deletedDb)
    }
}
