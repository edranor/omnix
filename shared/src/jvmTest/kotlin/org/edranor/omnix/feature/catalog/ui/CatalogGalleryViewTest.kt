/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.TableRowData
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogGalleryViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String = "item-1",
        title: String = "Penny Black",
    ) = ReferenceItemModel(
        id = id,
        categoryId = null,
        countryId = null,
        title = title,
    )

    @Test
    fun testCatalogGalleryView_isOwnedImageTrue_rendersOwnedBadgeUnderneathImage() {
        val dummyItem = createDummyItem()
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = dummyItem.id
                override val referenceItem: ReferenceItemModel get() = dummyItem
                override val isOwnedImage: Boolean get() = true
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onNodeWithText("Owned").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Owned Copy Photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Owned Copy").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(0)
    }

    @Test
    fun testCatalogGalleryView_isOwnedImageFalse_rendersCatalogBadgeUnderneathImage() {
        val dummyItem = createDummyItem()
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = dummyItem.id
                override val referenceItem: ReferenceItemModel get() = dummyItem
                override val isOwnedImage: Boolean get() = false
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Owned Copy").assertCountEquals(0)
        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Catalog Image").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_showImagesFalse_isOwnedImageTrue_doesNotRenderBadges() {
        val dummyItem = createDummyItem()
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = dummyItem.id
                override val referenceItem: ReferenceItemModel get() = dummyItem
                override val isOwnedImage: Boolean get() = true
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = false,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Owned Copy").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(0)
        composeTestRule.onNodeWithText("Penny Black").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_showImagesFalse_isOwnedImageFalse_doesNotRenderBadges() {
        val dummyItem = createDummyItem()
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = dummyItem.id
                override val referenceItem: ReferenceItemModel get() = dummyItem
                override val isOwnedImage: Boolean get() = false
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = false,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(0)
        composeTestRule.onNodeWithText("Penny Black").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_referenceItemNull_isOwnedImageTrue_doesNotRenderBadges() {
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = "item-no-ref"
                override val referenceItem: ReferenceItemModel? get() = null
                override val isOwnedImage: Boolean get() = true
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Owned Copy").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(0)
    }

    @Test
    fun testCatalogGalleryView_referenceItemNull_isOwnedImageFalse_doesNotRenderBadges() {
        val tableRowItem =
            object : TableRowData {
                override val id: String get() = "item-no-ref"
                override val referenceItem: ReferenceItemModel? get() = null
                override val isOwnedImage: Boolean get() = false
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(tableRowItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(0)
    }

    @Test
    fun testCatalogImageBadge_rendersIconAndText() {
        composeTestRule.setContent {
            MaterialTheme {
                CatalogImageBadge()
            }
        }

        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Catalog Image").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_mixedItems_rendersBothOwnedAndCatalogBadges() {
        val ownedItem = createDummyItem(id = "owned-1", title = "Owned Stamp")
        val catalogItem = createDummyItem(id = "cat-1", title = "Catalog Stamp")

        val ownedRow =
            object : TableRowData {
                override val id: String get() = ownedItem.id
                override val referenceItem: ReferenceItemModel get() = ownedItem
                override val isOwnedImage: Boolean get() = true
            }
        val catalogRow =
            object : TableRowData {
                override val id: String get() = catalogItem.id
                override val referenceItem: ReferenceItemModel get() = catalogItem
                override val isOwnedImage: Boolean get() = false
            }

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(ownedRow, catalogRow),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Catalog").assertCountEquals(1)
        composeTestRule.onNodeWithText("Owned Stamp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog Stamp").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_directReferenceItemModel_rendersCatalogBadge() {
        val dummyItem = createDummyItem(id = "direct-1", title = "Direct Ref Item")

        composeTestRule.setContent {
            MaterialTheme {
                CatalogGalleryView(
                    items = listOf(dummyItem),
                    captionFieldId = "title",
                    allColumns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title")),
                    onNextPage = {},
                    itemSize = 140f,
                    forceSquareAspect = false,
                    showImages = true,
                )
            }
        }

        composeTestRule.onAllNodesWithText("Owned").assertCountEquals(0)
        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Catalog Image").assertIsDisplayed()
        composeTestRule.onNodeWithText("Direct Ref Item").assertIsDisplayed()
    }

    @Test
    fun testCatalogImageBadgeAndOwnedBadge_haveIdenticalHeight() {
        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    OwnedCopyBadge(modifier = Modifier.testTag("owned_badge"))
                    CatalogImageBadge(modifier = Modifier.testTag("catalog_badge"))
                }
            }
        }

        val ownedBounds = composeTestRule.onNodeWithTag("owned_badge").getUnclippedBoundsInRoot()
        val catalogBounds = composeTestRule.onNodeWithTag("catalog_badge").getUnclippedBoundsInRoot()

        val ownedHeight = ownedBounds.bottom - ownedBounds.top
        val catalogHeight = catalogBounds.bottom - catalogBounds.top

        assertEquals(ownedHeight, catalogHeight)
    }
}
