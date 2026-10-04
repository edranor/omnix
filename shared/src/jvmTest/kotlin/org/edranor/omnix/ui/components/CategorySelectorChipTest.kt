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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class CategorySelectorChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val cat1 = CategoryModel(id = "cat-1", name = "Stamps")
    private val cat2 = CategoryModel(id = "cat-2", name = "Coins")

    @Test
    fun testCategorySelectorChip_singleCategory_displaysActiveCategory() {
        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1),
                activeCategoryId = "cat-1",
                onSelectCategory = {},
            )
        }

        composeTestRule.onNodeWithText("Stamps").assertIsDisplayed()
    }

    @Test
    fun testCategorySelectorChip_unselected_displaysAllCategories() {
        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1, cat2),
                activeCategoryId = null,
                onSelectCategory = {},
            )
        }

        composeTestRule.onNodeWithText("All Categories").assertIsDisplayed()
    }

    @Test
    fun testCategorySelectorChip_multipleCategories_displaysAndSwitches() {
        var selectedCatId: String? = ""

        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1, cat2),
                activeCategoryId = "cat-1",
                onSelectCategory = { selectedCatId = it },
            )
        }

        composeTestRule.onNodeWithText("Stamps").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Coins").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coins").performClick()
        composeTestRule.waitForIdle()

        assertEquals("cat-2", selectedCatId)
    }

    @Test
    fun testCategorySelectorChip_switchToAllCategories() {
        var selectedCatId: String? = "cat-1"

        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1, cat2),
                activeCategoryId = "cat-1",
                onSelectCategory = { selectedCatId = it },
            )
        }

        composeTestRule.onNodeWithText("Stamps").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All Categories").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Categories").performClick()
        composeTestRule.waitForIdle()

        assertNull(selectedCatId)
    }

    @Test
    fun testCategorySelectorChip_noInlineClearButton() {
        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1, cat2),
                activeCategoryId = "cat-1",
                onSelectCategory = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Clear category filter").assertDoesNotExist()
    }

    @Test
    fun testCategorySelectorChip_moreThanSevenCategories_showsSearch() {
        val manyCats = (1..10).map { i -> CategoryModel(id = "cat-$i", name = "Category $i") }

        composeTestRule.setContent {
            CategorySelectorChip(
                categories = manyCats,
                activeCategoryId = null,
                onSelectCategory = {},
            )
        }

        composeTestRule.onNodeWithText("All Categories").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Search categories...").assertIsDisplayed()
    }
}
