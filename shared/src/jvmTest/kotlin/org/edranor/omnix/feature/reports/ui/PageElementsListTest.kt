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
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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

        composeTestRule.onNodeWithText("Text").assertIsDisplayed()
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

        composeTestRule.onNodeWithText("SG 123").assertIsDisplayed()
        composeTestRule.onNodeWithText("1924 • 1d").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issued: 1924, Denomination: 1d").assertDoesNotExist()
    }

    @Test
    fun testPageElementsList_doubleClickText_triggersOnEdit() {
        var editedElement: PageElementModel? = null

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
                onDelete = {},
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithText("Sample Text").performTouchInput { doubleClick() }
        assertNotNull(editedElement)
        assertEquals("elem_edit_test", editedElement.id)

        composeTestRule.onNodeWithContentDescription("Edit Element").assertIsDisplayed().performClick()
        assertEquals("elem_edit_test", editedElement.id)
    }

    @Test
    fun testPageElementsList_doubleClickItem_triggersOnViewItemDetail() {
        var viewedItemId: String? = null

        val refItem =
            ReferenceItemModel(
                id = "ref_target",
                title = "Penny Black",
                catalogCode = "SG 1",
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_click",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.ITEM,
                referenceItemId = "ref_target",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_target" to refItem),
                onViewItemDetail = { viewedItemId = it },
                onDelete = {},
                onEdit = {},
            )
        }

        composeTestRule.onNodeWithText("SG 1").performTouchInput { doubleClick() }
        assertEquals("ref_target", viewedItemId)

        composeTestRule.onNodeWithContentDescription("View Catalog Item Details").assertDoesNotExist()

        viewedItemId = null
        composeTestRule.onNodeWithContentDescription("Edit Catalog Item").assertIsDisplayed().performClick()
        assertEquals("ref_target", viewedItemId)
    }

    @Test
    fun testPageElementsList_actionButtons_changeCatalogItemAndDelete() {
        var changedElement: PageElementModel? = null
        var deletedId: String? = null

        val refItem =
            ReferenceItemModel(
                id = "ref_change",
                title = "Two Pence Blue",
                catalogCode = "SG 5",
            )
        val itemElem =
            PageElementModel(
                id = "elem_change_test",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.ITEM,
                referenceItemId = "ref_change",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_change" to refItem),
                onViewItemDetail = {},
                onDelete = { deletedId = it },
                onEdit = {},
                onChangeItem = { changedElement = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("Change Catalog Item").assertIsDisplayed().performClick()
        assertNotNull(changedElement)
        assertEquals("elem_change_test", changedElement.id)

        composeTestRule.onNodeWithContentDescription("Delete Element").assertIsDisplayed().performClick()
        assertEquals("elem_change_test", deletedId)
    }

    @Test
    fun testPageElementsList_hoveredElementId_rendersHighlightedCard() {
        val textElem =
            PageElementModel(
                id = "elem_hover_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Highlighted Element",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = {},
                hoveredElementId = "elem_hover_1",
            )
        }

        composeTestRule.onNodeWithText("Highlighted Element").assertIsDisplayed()
    }

    @Test
    fun testPageElementsList_singleClick_triggersOnSelectElement() {
        var selectedId: String? = null
        val textElem =
            PageElementModel(
                id = "elem_select_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Selectable Text",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = {},
                onSelectElement = { selectedId = it },
            )
        }

        composeTestRule.onNodeWithText("Selectable Text").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("elem_select_1", selectedId)
    }

    @Test
    fun testPageElementsList_singleClickOnSelectedElement_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val textElem =
            PageElementModel(
                id = "elem_select_edit",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Selected In List",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = { editedElement = it },
                selectedElementId = "elem_select_edit",
            )
        }

        composeTestRule.onNodeWithText("Selected In List").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("elem_select_edit", editedElement?.id)
    }

    @Test
    fun testPageElementsList_singleClickOnSelectedItem_triggersOnViewItemDetail() {
        var viewedItemId: String? = null
        val itemElem =
            PageElementModel(
                id = "elem_select_stamp",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.ITEM,
                referenceItemId = "ref_target",
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_target",
                title = "Penny Black",
                catalogCode = "SG 1",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_target" to refItem),
                onViewItemDetail = { viewedItemId = it },
                onDelete = {},
                onEdit = {},
                selectedElementId = "elem_select_stamp",
            )
        }

        composeTestRule.onNodeWithText("SG 1").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("ref_target", viewedItemId)
    }

    @Test
    fun testPageElementsList_deleteButton_callsOnRequestDeleteWhenProvided() {
        var requestedDeleteId: String? = null
        var directDeleteId: String? = null

        val textElem =
            PageElementModel(
                id = "elem_del_req",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.TEXT,
                textContent = "Delete Me",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = { directDeleteId = it },
                onEdit = {},
                onRequestDelete = { requestedDeleteId = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("Delete Element").performClick()
        assertEquals("elem_del_req", requestedDeleteId)
        assertEquals(null, directDeleteId)
    }

    @Test
    fun testPageElementsList_imageElement_displaysOnlySize() {
        val imageElem =
            PageElementModel(
                id = "elem_img_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = PageElementType.IMAGE,
                width = 25.0,
                height = 35.0,
                showBorder = false,
                imageCaption = "Sample caption",
            )

        composeTestRule.setContent {
            PageElementsList(
                elements = listOf(imageElem),
                itemDetails = emptyMap(),
                onViewItemDetail = {},
                onDelete = {},
                onEdit = {},
            )
        }

        composeTestRule.onNodeWithText("Image").assertIsDisplayed()
        composeTestRule.onNodeWithText("25.0 × 35.0 mm").assertIsDisplayed()
        composeTestRule.onNodeWithText("No frame", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Frame", substring = true).assertDoesNotExist()
    }
}
