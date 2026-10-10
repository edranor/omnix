@file:Suppress("ktlint:standard:max-line-length")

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

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class CrudListEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    data class TestItem(val id: Int, val name: String)

    @Test
    fun testCrudListEditor_rendersCorrectly() {
        var addClicked = false
        var editClicked = false
        var deleteClicked = false

        val items =
            listOf(
                TestItem(1, "Item A"),
                TestItem(2, "Item B"),
            )

        val columns =
            listOf(
                CrudColumn<TestItem>("ID", 0.2f) { Text(it.id.toString()) },
                CrudColumn<TestItem>("Name", 0.8f) { Text(it.name) },
            )

        composeTestRule.setContent {
            CrudListEditor(
                title = "Test List",
                items = items,
                columns = columns,
                onAddClick = { addClicked = true },
                onEditClick = { editClicked = true },
                onDeleteClick = { deleteClicked = true },
                dialogContent = {
                    Text("Dialog Content")
                },
            )
        }

        // Verify Title and Columns are displayed
        composeTestRule.onNodeWithText("Test List").assertIsDisplayed()
        composeTestRule.onNodeWithText("ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("NAME").assertIsDisplayed()

        // Verify Items are displayed
        composeTestRule.onNodeWithText("Item A").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item B").assertIsDisplayed()

        // Verify dialog content is rendered
        composeTestRule.onNodeWithText("Dialog Content").assertIsDisplayed()

        // Test Add click
        composeTestRule.onNodeWithContentDescription("Add").performClick()
        assertTrue(addClicked)

        // Test Edit click (first item)
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Edit"))[0].performClick()
        assertTrue(editClicked)

        // Test Delete click (first item)
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Delete"))[0].performClick()
        assertTrue(deleteClicked)
    }

    @Test
    fun testCrudListEditor_rendersInspectorPanelWhenActive() {
        val items =
            listOf(
                TestItem(1, "Item A"),
                TestItem(2, "Item B"),
            )
        val columns =
            listOf(
                CrudColumn<TestItem>("ID", 0.3f) { Text(it.id.toString()) },
                CrudColumn<TestItem>("Name", 0.7f) { Text(it.name) },
            )

        composeTestRule.setContent {
            CrudListEditor(
                title = "Test List",
                items = items,
                columns = columns,
                selectedItem = items[0],
                inspectorContent = {
                    Text("Inspector Panel Active")
                },
            )
        }

        // Verify Inspector is rendered in drill-down view
        composeTestRule.onNodeWithText("Inspector Panel Active").assertIsDisplayed()
    }

    @Test
    fun testCrudListEditor_rowClickCallback() {
        var rowClicked: TestItem? = null
        val items =
            listOf(
                TestItem(1, "Item A"),
                TestItem(2, "Item B"),
            )
        val columns =
            listOf(
                CrudColumn<TestItem>("ID", 0.3f) { Text(it.id.toString()) },
                CrudColumn<TestItem>("Name", 0.7f) { Text(it.name) },
            )

        composeTestRule.setContent {
            CrudListEditor(
                title = "Test List",
                items = items,
                columns = columns,
                onRowClick = { rowClicked = it },
            )
        }

        // Verify row click triggers callback
        composeTestRule.onNodeWithText("Item B").performClick()
        assertTrue(rowClicked?.id == 2)
    }

    @Test
    fun testCrudListEditor_searchFilter() {
        val items =
            listOf(
                TestItem(101, "Apple"),
                TestItem(102, "Banana"),
                TestItem(103, "Cherry"),
            )
        val columns =
            listOf(
                CrudColumn<TestItem>("ID", 0.3f) { Text(it.id.toString()) },
                CrudColumn<TestItem>("Name", 0.7f) { Text(it.name) },
            )

        composeTestRule.setContent {
            CrudListEditor(
                title = "Fruits",
                items = items,
                columns = columns,
            )
        }

        // Initially all items displayed and badge shows 3
        composeTestRule.onNodeWithText("Apple").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banana").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cherry").assertIsDisplayed()
        composeTestRule.onNodeWithText("3").assertIsDisplayed()

        // Type filter query "Ban"
        composeTestRule.onNodeWithContentDescription("Search filter").performTextInput("Ban")

        // Banana displayed, others filtered out, badge shows 1/3
        composeTestRule.onNodeWithText("Banana").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apple").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cherry").assertDoesNotExist()
        composeTestRule.onNodeWithText("1/3").assertIsDisplayed()

        // Clear search
        composeTestRule.onNodeWithContentDescription("Clear search").performClick()

        // All items restored
        composeTestRule.onNodeWithText("Apple").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banana").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cherry").assertIsDisplayed()
        composeTestRule.onNodeWithText("3").assertIsDisplayed()
    }
}
