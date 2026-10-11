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

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertFalse

class TagsTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTagsTab_displaysAssignedTagsReadOnly_doesNotMutateOnClick() {
        var toggleTagCalled = false
        val item =
            ReferenceItemModel(
                id = "item-1",
                title = "Test Stamp",
                details = mapOf("Themes" to "Flora, Animals, History"),
            )

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = listOf("Flora", "Animals", "History", "Space", "Sports"),
                onToggleTag = { _, _ -> toggleTagCalled = true },
                tagsFieldName = "Themes",
                showUnassigned = false,
            )
        }

        // Assigned tags should be visible
        composeTestRule.onNodeWithText("Flora").assertIsDisplayed()
        composeTestRule.onNodeWithText("Animals").assertIsDisplayed()
        composeTestRule.onNodeWithText("History").assertIsDisplayed()

        // Clicking an assigned tag should NOT trigger onToggleTag
        composeTestRule.onNodeWithText("Flora").performClick()
        assertFalse(toggleTagCalled, "Clicking an assigned tag in read-only item view must not trigger tag mutation")

        // Unassigned tags must not be shown when showUnassigned = false
        composeTestRule.onNodeWithText("UNASSIGNED TAGS").assertDoesNotExist()
        composeTestRule.onNodeWithText("Space").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sports").assertDoesNotExist()
    }

    @Test
    fun testTagsTab_displaysUnassignedTags() {
        var addedTag: String? = null
        val item =
            ReferenceItemModel(
                id = "item-1",
                title = "Test Stamp",
                details = mapOf("Themes" to "Flora, Animals, History"),
            )

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = listOf("Flora", "Animals", "History", "Space", "Sports"),
                onToggleTag = { tag, assign -> if (assign) addedTag = tag },
                tagsFieldName = "Themes",
                showUnassigned = true,
            )
        }

        // Unassigned tags should be visible
        composeTestRule.onNodeWithText("UNASSIGNED TAGS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Space").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sports").assertIsDisplayed()

        // Clicking an unassigned tag should trigger onToggleTag
        composeTestRule.onNodeWithText("Space").performClick()
        kotlin.test.assertEquals("Space", addedTag)
    }

    @Test
    fun testTagsTab_resolvesTagsFromAliases() {
        val item =
            ReferenceItemModel(
                id = "item-2",
                title = "Test Stamp 2",
                details = mapOf("Tags" to "Monarchy, Royalty"),
            )

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = listOf("Monarchy", "Royalty"),
                tagsFieldName = "Themes",
                aliases = listOf("Tags"),
            )
        }

        composeTestRule.onNodeWithText("Monarchy").assertIsDisplayed()
        composeTestRule.onNodeWithText("Royalty").assertIsDisplayed()
    }

    @Test
    fun testTagsTab_emptyTags_displaysNoTagsAvailable() {
        val item = ReferenceItemModel(id = "item-empty", title = "Empty Tags Item")

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = emptyList(),
                tagsFieldName = "Themes",
            )
        }

        composeTestRule.onNodeWithText("No tags available").assertIsDisplayed()
    }

    @Test
    fun testTagsTab_resolvesTagsWhenItemHasTagsAndFieldNameIsThemesWithoutExplicitAlias() {
        val item =
            ReferenceItemModel(
                id = "item-transformed",
                title = "Transformed Item",
                details = mapOf("Tags" to "Space, Astronomy"),
            )

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = listOf("Space", "Astronomy"),
                tagsFieldName = "Themes",
            )
        }

        composeTestRule.onNodeWithText("Space").assertIsDisplayed()
        composeTestRule.onNodeWithText("Astronomy").assertIsDisplayed()
    }

    @Test
    fun testTagsTab_resolvesThemesWhenItemHasThemesAndFieldNameIsTagsWithoutExplicitAlias() {
        val item =
            ReferenceItemModel(
                id = "item-legacy",
                title = "Legacy Item",
                details = mapOf("Themes" to "Aviation, Aircraft"),
            )

        composeTestRule.setContent {
            TagsTab(
                item = item,
                allTags = listOf("Aviation", "Aircraft"),
                tagsFieldName = "Tags",
            )
        }

        composeTestRule.onNodeWithText("Aviation").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aircraft").assertIsDisplayed()
    }
}
