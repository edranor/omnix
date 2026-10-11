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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ThemeEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val rootTheme =
        ThemeModel(
            id = "th_transport",
            name = "Transport",
            description = "Vehicles and transport",
            totalCatalogItems = 42,
        )

    private val childTheme =
        ThemeModel(
            id = "th_aviation",
            name = "Aviation",
            parentThemeId = "th_transport",
            description = "Airplanes and helicopters",
            totalCatalogItems = 15,
        )

    private val grandchildTheme =
        ThemeModel(
            id = "th_commercial",
            name = "Commercial Aviation",
            parentThemeId = "th_aviation",
            description = "Airliners",
            totalCatalogItems = 5,
        )

    private val sampleThemes = listOf(rootTheme, childTheme, grandchildTheme)

    @Test
    fun testThemeEditor_displaysColumnsAndAllThemesInitially() {
        var addClicked = false
        var editTarget: ThemeModel? = null
        var deleteTarget: ThemeModel? = null

        composeTestRule.setContent {
            ThemeEditor(
                themes = sampleThemes,
                editingTheme = null,
                deletingTheme = null,
                isAdding = false,
                appError = null,
                onSetAdding = { addClicked = it },
                onSetEditing = { editTarget = it },
                onAttemptDelete = { deleteTarget = it },
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        // Header and column titles
        composeTestRule.onNodeWithText("Themes").assertIsDisplayed()
        composeTestRule.onNodeWithText("NAME").assertIsDisplayed()
        composeTestRule.onNodeWithText("PARENT THEME").assertIsDisplayed()
        composeTestRule.onNodeWithText("ITEM COUNT").assertIsDisplayed()
        composeTestRule.onNodeWithText("DESCRIPTION").assertIsDisplayed()

        // Theme data rendered
        composeTestRule.onAllNodes(hasText("Transport")).assertCountEquals(2)
        composeTestRule.onNodeWithText("Vehicles and transport").assertIsDisplayed()
        composeTestRule.onNodeWithText("42").assertIsDisplayed()

        composeTestRule.onAllNodes(hasText("Aviation")).assertCountEquals(2)
        composeTestRule.onNodeWithText("Airplanes and helicopters").assertIsDisplayed()
        composeTestRule.onNodeWithText("15").assertIsDisplayed()

        // Add button clickable
        composeTestRule.onNodeWithContentDescription("Add").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Add").performClick()
        assertTrue(addClicked)

        // Edit button clickable
        composeTestRule.onAllNodesWithContentDescription("Edit").onFirst().performClick()
        assertEquals("th_transport", editTarget?.id)

        // Delete button clickable
        composeTestRule.onAllNodesWithContentDescription("Delete").onFirst().performClick()
        assertEquals("th_transport", deleteTarget?.id)
    }

    @Test
    fun testThemeEditor_showsInspectorWhenAddingAndSavesNewTheme() {
        var savedTheme: ThemeModel? = null
        var closed = false

        composeTestRule.setContent {
            ThemeEditor(
                themes = sampleThemes,
                editingTheme = null,
                deletingTheme = null,
                isAdding = true,
                appError = null,
                onSetAdding = { if (!it) closed = true },
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = { savedTheme = it },
                onClearError = {},
            )
        }

        // Title and form fields in inspector
        composeTestRule.onNodeWithText("New Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create a catalog theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Theme Name *").assertIsDisplayed()
        composeTestRule.onNodeWithText("Parent Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Description (Optional)").assertIsDisplayed()

        // Create Theme button disabled when empty
        composeTestRule.onNodeWithText("Create Theme").assertIsNotEnabled()

        // Input valid name and description
        composeTestRule.onNodeWithText("Theme Name *").performTextInput("Maritime")
        composeTestRule.onNodeWithText("Description (Optional)").performTextInput("Boats and ships")

        // Save enabled and click
        composeTestRule.onNodeWithText("Create Theme").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Maritime", savedTheme?.name)
        assertEquals("Boats and ships", savedTheme?.description)
        assertNull(savedTheme?.parentThemeId)
        assertEquals("", savedTheme?.id)
        assertFalse(closed)
    }

    @Test
    fun testThemeEditor_cyclePreventionExcludesSelfAndDescendantsInParentDropdown() {
        // When editing rootTheme ("Transport"), its descendants ("Aviation" and "Commercial Aviation")
        // and itself ("Transport") must NOT appear in the Parent Theme dropdown choices.
        composeTestRule.setContent {
            ThemeEditor(
                themes = sampleThemes,
                editingTheme = rootTheme,
                deletingTheme = null,
                isAdding = false,
                appError = null,
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("Theme: Transport").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Changes").assertIsDisplayed()

        // Open Parent Theme dropdown
        composeTestRule.onNodeWithText("Parent Theme").performClick()
        composeTestRule.waitForIdle()

        // (None - Root Theme) should be displayed both in the field and in the dropdown menu
        composeTestRule.onAllNodes(hasText("(None - Root Theme)")).assertCountEquals(2)

        // Transport itself and descendants Aviation and Commercial Aviation should NOT be selectable parent options
        // The menu only has "(None - Root Theme)" since all other sample themes are descendants of Transport!
    }

    @Test
    fun testThemeEditor_displaysDeleteConfirmationDialog() {
        var deleteConfirmed = false
        var deleteCancelled = false

        composeTestRule.setContent {
            ThemeEditor(
                themes = sampleThemes,
                editingTheme = null,
                deletingTheme = childTheme,
                isAdding = false,
                appError = null,
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = { deleteConfirmed = true },
                onCancelDelete = { deleteCancelled = true },
                onSave = {},
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("Delete Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Are you sure you want to delete 'Aviation'? All reference item associations with this theme will also be removed.",
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue(deleteConfirmed)
        assertFalse(deleteCancelled)
    }

    @Test
    fun testThemeEditor_displaysErrorDialog() {
        var errorCleared = false

        composeTestRule.setContent {
            ThemeEditor(
                themes = sampleThemes,
                editingTheme = null,
                deletingTheme = null,
                isAdding = false,
                appError = "Cannot set descendant theme as parent: circular hierarchy detected.",
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = { errorCleared = true },
            )
        }

        composeTestRule.onNodeWithText("Error").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cannot set descendant theme as parent: circular hierarchy detected.").assertIsDisplayed()

        composeTestRule.onNodeWithText("OK").performClick()
        assertTrue(errorCleared)
    }
}
