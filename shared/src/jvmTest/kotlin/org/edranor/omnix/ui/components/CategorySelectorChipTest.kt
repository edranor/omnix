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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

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

        composeTestRule.onNodeWithText("Category: Stamps").assertIsDisplayed()
    }

    @Test
    fun testCategorySelectorChip_multipleCategories_displaysAndSwitches() {
        var selectedCatId = ""

        composeTestRule.setContent {
            CategorySelectorChip(
                categories = listOf(cat1, cat2),
                activeCategoryId = "cat-1",
                onSelectCategory = { selectedCatId = it },
            )
        }

        composeTestRule.onNodeWithText("Category: Stamps").assertIsDisplayed()
        composeTestRule.onNodeWithText("Category: Stamps").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Coins").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coins").performClick()
        composeTestRule.waitForIdle()

        assertEquals("cat-2", selectedCatId)
    }
}
