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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalTestApi::class)
class PageElementsListTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageElementsList_textElement_displaysContentWithoutPrefix() {
        val textElem =
            PageElementModel(
                id = "elem_txt_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Great Britain",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = {},
            )
        }

        composeTestRule.onNodeWithText("1. Text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("Text: Great Britain").assertDoesNotExist()
    }

    @Test
    fun testPageElementsList_itemElement_displaysDateAndFaceValueWithoutLabels() {
        val refItem =
            ReferenceItemModel(
                id = "ref_1",
                title = "1d King George V",
                catalogCode = "SG 123",
                issueDate = "1924",
                faceValue = "1d",
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.ITEM,
                referenceItemId = "ref_1",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_1" to refItem),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = {},
            )
        }

        composeTestRule.onNodeWithText("1. SG 123").assertIsDisplayed()
        composeTestRule.onNodeWithText("1924 • 1d").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issued: 1924, Denomination: 1d").assertDoesNotExist()
    }

    @Test
    fun testPageElementsList_actionButtons_triggersEditAndDelete() {
        var editedElement: PageElementModel? = null
        var deletedId: String? = null

        val textElem =
            PageElementModel(
                id = "elem_edit_test",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Sample Text",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = { deletedId = it },
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("Edit Element").assertIsDisplayed().performClick()
        assertNotNull(editedElement)
        assertEquals("elem_edit_test", editedElement.id)

        composeTestRule.onNodeWithContentDescription("Delete Element").assertIsDisplayed().performClick()
        assertEquals("elem_edit_test", deletedId)
    }
}
