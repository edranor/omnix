/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.TableRowData
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogGalleryViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String = "item-1",
        title: String = "Penny Black",
        catalogCode: String? = null,
        faceValue: String? = null,
    ) = ReferenceItemModel(
        id = id,
        categoryId = null,
        countryId = null,
        title = title,
        catalogCode = catalogCode,
        faceValue = faceValue,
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

    @Test
    fun testCatalogGalleryView_cardsInRow_haveEqualHeight() {
        val item1 = createDummyItem(id = "item-1", title = "Short Title")
        val item2 =
            createDummyItem(
                id = "item-2",
                title = "A Much Longer Stamp Title That Wraps Across Multiple Lines To Test Row Alignment",
                catalogCode = "SG-123",
                faceValue = "1d",
            )
        val item3 =
            createDummyItem(
                id = "item-3",
                title = "Medium Title",
                catalogCode = "SG-456",
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title", coreMapping = "title"),
                TableColumn.CoreDetail("catalogCode", "Catalog Code", coreMapping = "catalog_code"),
                TableColumn.CoreDetail("faceValue", "Face Value", coreMapping = "face_value"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(item1, item2, item3),
                        captionFieldId = "title",
                        captionFieldId2 = "catalogCode",
                        captionFieldId3 = "faceValue",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                    )
                }
            }
        }

        val bounds1 = composeTestRule.onNodeWithTag("gallery_card_item-1").getUnclippedBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("gallery_card_item-2").getUnclippedBoundsInRoot()
        val bounds3 = composeTestRule.onNodeWithTag("gallery_card_item-3").getUnclippedBoundsInRoot()

        val height1 = bounds1.bottom - bounds1.top
        val height2 = bounds2.bottom - bounds2.top
        val height3 = bounds3.bottom - bounds3.top

        assertEquals(height1.value, height2.value, 2.0f)
        assertEquals(height2.value, height3.value, 2.0f)
        assertEquals(bounds1.top.value, bounds2.top.value, 1.0f)
        assertEquals(bounds1.bottom.value, bounds2.bottom.value, 2.0f)
        assertEquals(bounds2.bottom.value, bounds3.bottom.value, 2.0f)

        // Verify portrait aspect ratio matches GALLERY_CARD_ASPECT_RATIO
        val width1 = bounds1.right - bounds1.left
        val ratio1 = width1.value / height1.value
        assertEquals(GALLERY_CARD_ASPECT_RATIO, ratio1, 0.02f)

        // Verify captions and badges render
        composeTestRule.onNodeWithText("Short Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("SG-123").assertIsDisplayed()
        composeTestRule.onNodeWithText("1d").assertIsDisplayed()
        composeTestRule.onNodeWithText("SG-456").assertIsDisplayed()
    }

    @Test
    fun testCatalogGalleryView_forceSquareAspect_cardsInRow_haveEqualHeight() {
        val item1 = createDummyItem(id = "item-1", title = "Square Item 1")
        val item2 =
            createDummyItem(
                id = "item-2",
                title = "Square Item 2 with Multi-line Long Title",
                catalogCode = "SQ-123",
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title", coreMapping = "title"),
                TableColumn.CoreDetail("catalogCode", "Catalog Code", coreMapping = "catalog_code"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(item1, item2),
                        captionFieldId = "title",
                        captionFieldId2 = "catalogCode",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = true,
                        showImages = true,
                    )
                }
            }
        }

        val bounds1 = composeTestRule.onNodeWithTag("gallery_card_item-1").getUnclippedBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("gallery_card_item-2").getUnclippedBoundsInRoot()

        val height1 = bounds1.bottom - bounds1.top
        val height2 = bounds2.bottom - bounds2.top

        assertEquals(height1, height2)
        assertEquals(bounds1.top, bounds2.top)
        assertEquals(bounds1.bottom, bounds2.bottom)
    }

    @Test
    fun testCatalogGalleryView_mixedNullReferenceItem_cardsInRow_haveEqualHeight() {
        val itemWithRef = createDummyItem(id = "item-with-ref", title = "Has Ref")
        val itemWithoutRef =
            object : TableRowData {
                override val id: String get() = "item-no-ref"
                override val referenceItem: ReferenceItemModel? get() = null
                override val isOwnedImage: Boolean get() = false
            }

        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(itemWithRef, itemWithoutRef),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                    )
                }
            }
        }

        val bounds1 = composeTestRule.onNodeWithTag("gallery_card_item-with-ref").getUnclippedBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("gallery_card_item-no-ref").getUnclippedBoundsInRoot()

        val height1 = bounds1.bottom - bounds1.top
        val height2 = bounds2.bottom - bounds2.top

        assertEquals(height1, height2)
        assertEquals(bounds1.top, bounds2.top)
        assertEquals(bounds1.bottom, bounds2.bottom)
    }

    @Test
    fun testCatalogGalleryView_showImagesFalse_cardsWrapContent() {
        val item1 = createDummyItem(id = "item-1", title = "Short")
        val item2 =
            createDummyItem(
                id = "item-2",
                title = "A Very Long Stamp Title That Easily Takes Multiple Lines In Text Display",
                catalogCode = "SG-123",
                faceValue = "1d",
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("title", "Title", coreMapping = "title"),
                TableColumn.CoreDetail("catalogCode", "Catalog Code", coreMapping = "catalog_code"),
                TableColumn.CoreDetail("faceValue", "Face Value", coreMapping = "face_value"),
            )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(item1, item2),
                        captionFieldId = "title",
                        captionFieldId2 = "catalogCode",
                        captionFieldId3 = "faceValue",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = false,
                    )
                }
            }
        }

        val bounds1 = composeTestRule.onNodeWithTag("gallery_card_item-1").getUnclippedBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("gallery_card_item-2").getUnclippedBoundsInRoot()

        val height1 = bounds1.bottom - bounds1.top
        val height2 = bounds2.bottom - bounds2.top

        // When showImages is false, the card does not force fixed aspect ratio, so 3 captions is taller than 1
        assertTrue(height2 > height1)
    }

    private fun createTestImageBytes(
        width: Int,
        height: Int,
    ): ByteArray {
        val bufferedImage = java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val baos = java.io.ByteArrayOutputStream()
        javax.imageio.ImageIO.write(bufferedImage, "png", baos)
        return baos.toByteArray()
    }

    @Test
    fun testCatalogGalleryView_aspectMatchedMount_portraitAndLandscapeImages_haveEqualCardHeightAndMatchedMounts() {
        val portraitItem =
            createDummyItem(id = "item-portrait", title = "Portrait Stamp").copy(
                primaryImage = "db://image/portrait-blob",
            )
        val landscapeItem =
            createDummyItem(id = "item-landscape", title = "Landscape Stamp").copy(
                primaryImage = "db://image/landscape-blob",
            )

        val portraitBytes = createTestImageBytes(100, 200)
        val landscapeBytes = createTestImageBytes(200, 100)

        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(portraitItem, landscapeItem),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        onLoadImageBlob = { id ->
                            when (id) {
                                "portrait-blob" -> portraitBytes
                                "landscape-blob" -> landscapeBytes
                                else -> null
                            }
                        },
                    )
                }
            }
        }

        // 1. Verify cards in the row still have identical height
        val cardBounds1 = composeTestRule.onNodeWithTag("gallery_card_item-portrait").getUnclippedBoundsInRoot()
        val cardBounds2 = composeTestRule.onNodeWithTag("gallery_card_item-landscape").getUnclippedBoundsInRoot()
        val cardHeight1 = cardBounds1.bottom - cardBounds1.top
        val cardHeight2 = cardBounds2.bottom - cardBounds2.top
        assertEquals(cardHeight1, cardHeight2)

        // 2. Verify inner mount shapes match image aspect ratios
        val mount1 = composeTestRule.onNodeWithTag("catalog_item_image_mount_item-portrait").getUnclippedBoundsInRoot()
        val mount2 = composeTestRule.onNodeWithTag("catalog_item_image_mount_item-landscape").getUnclippedBoundsInRoot()

        val mount1W = mount1.right - mount1.left
        val mount1H = mount1.bottom - mount1.top
        val mount2W = mount2.right - mount2.left
        val mount2H = mount2.bottom - mount2.top

        // Portrait mount: height > width
        assertTrue(mount1H > mount1W, "Expected portrait mount height ($mount1H) > width ($mount1W)")

        // Landscape mount: width > height
        assertTrue(mount2W > mount2H, "Expected landscape mount width ($mount2W) > height ($mount2H)")
    }

    @Test
    fun testCatalogGalleryView_aspectMatchedMount_forceSquareAspectTrue_mountsAreSquare() {
        val portraitItem =
            createDummyItem(id = "item-sq-portrait", title = "Portrait Stamp").copy(
                primaryImage = "db://image/sq-portrait-blob",
            )
        val landscapeItem =
            createDummyItem(id = "item-sq-landscape", title = "Landscape Stamp").copy(
                primaryImage = "db://image/sq-landscape-blob",
            )

        val portraitBytes = createTestImageBytes(100, 200)
        val landscapeBytes = createTestImageBytes(200, 100)

        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(portraitItem, landscapeItem),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = true,
                        showImages = true,
                        onLoadImageBlob = { id ->
                            when (id) {
                                "sq-portrait-blob" -> portraitBytes
                                "sq-landscape-blob" -> landscapeBytes
                                else -> null
                            }
                        },
                    )
                }
            }
        }

        val mount1 = composeTestRule.onNodeWithTag("catalog_item_image_mount_item-sq-portrait").getUnclippedBoundsInRoot()
        val mount2 = composeTestRule.onNodeWithTag("catalog_item_image_mount_item-sq-landscape").getUnclippedBoundsInRoot()

        val mount1W = mount1.right - mount1.left
        val mount1H = mount1.bottom - mount1.top
        val mount2W = mount2.right - mount2.left
        val mount2H = mount2.bottom - mount2.top

        // When forceSquareAspect is true, both mounts should be square (within 1dp floating point rounding)
        assertEquals(mount1W.value, mount1H.value, 1.0f)
        assertEquals(mount2W.value, mount2H.value, 1.0f)
    }

    @Test
    fun testClassifyItemShape_boundaries() {
        // Portrait boundaries (< 0.92f)
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(0.5f, forceSquareAspect = false))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(0.919f, forceSquareAspect = false))

        // Square boundaries (0.92f..1.08f)
        assertEquals(ItemShape.SQUARE, classifyItemShape(0.92f, forceSquareAspect = false))
        assertEquals(ItemShape.SQUARE, classifyItemShape(1.0f, forceSquareAspect = false))
        assertEquals(ItemShape.SQUARE, classifyItemShape(1.08f, forceSquareAspect = false))

        // Landscape boundaries (> 1.08f)
        assertEquals(ItemShape.LANDSCAPE, classifyItemShape(1.081f, forceSquareAspect = false))
        assertEquals(ItemShape.LANDSCAPE, classifyItemShape(2.0f, forceSquareAspect = false))

        // Fallbacks
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(null, forceSquareAspect = false))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(Float.NaN, forceSquareAspect = false))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(Float.POSITIVE_INFINITY, forceSquareAspect = false))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(-1.0f, forceSquareAspect = false))

        // When forceSquareAspect is true, all classify as SQUARE
        assertEquals(ItemShape.SQUARE, classifyItemShape(0.5f, forceSquareAspect = true))
        assertEquals(ItemShape.SQUARE, classifyItemShape(1.0f, forceSquareAspect = true))
        assertEquals(ItemShape.SQUARE, classifyItemShape(2.0f, forceSquareAspect = true))
        assertEquals(ItemShape.SQUARE, classifyItemShape(null, forceSquareAspect = true))
    }

    @Test
    fun testResolveItemAspectRatio() {
        val portraitItem = createDummyItem(id = "p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val squareItem = createDummyItem(id = "s1").copy(details = mapOf("Size" to "30x30"))
        val landscapeItem = createDummyItem(id = "l1").copy(details = mapOf("Format" to "40 x 20 mm"))
        val widthHeightItem = createDummyItem(id = "wh1").copy(details = mapOf("Width" to "60mm", "Height" to "30mm"))
        val banknoteItem = createDummyItem(id = "b1").copy(categoryName = "Banknotes")
        val plainItem = createDummyItem(id = "plain")

        // Unconventional dimension formats: uppercase X, multiplication sign \u00D7, comma decimal, asterisk
        val upperXItem = createDummyItem(id = "ux").copy(details = mapOf("Size" to "20 X 40 mm"))
        val timesItem = createDummyItem(id = "tx").copy(details = mapOf("Size" to "40 \u00D7 20 mm"))
        val asteriskItem = createDummyItem(id = "ax").copy(details = mapOf("Size" to "30 * 30 mm"))
        val commaDecimalItem = createDummyItem(id = "cd").copy(details = mapOf("Size" to "36,5 x 26,0 mm"))
        val commaWidthHeightItem = createDummyItem(id = "cwh").copy(details = mapOf("Width" to "36,5 mm", "Height" to "26,0 mm"))

        assertEquals(0.5f, resolveItemAspectRatio(portraitItem))
        assertEquals(1.0f, resolveItemAspectRatio(squareItem))
        assertEquals(2.0f, resolveItemAspectRatio(landscapeItem))
        assertEquals(2.0f, resolveItemAspectRatio(widthHeightItem))
        assertEquals(1.75f, resolveItemAspectRatio(banknoteItem))
        assertEquals(null, resolveItemAspectRatio(plainItem))

        assertEquals(0.5f, resolveItemAspectRatio(upperXItem))
        assertEquals(2.0f, resolveItemAspectRatio(timesItem))
        assertEquals(1.0f, resolveItemAspectRatio(asteriskItem))
        assertEquals(36.5f / 26.0f, resolveItemAspectRatio(commaDecimalItem)!!, 0.001f)
        assertEquals(36.5f / 26.0f, resolveItemAspectRatio(commaWidthHeightItem)!!, 0.001f)
    }

    @Test
    fun testChunkItemsByShape_noBreak_fillsMaxColumnsContinuously() {
        val p1 = createDummyItem("p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val p2 = createDummyItem("p2").copy(details = mapOf("Size" to "20 x 40 mm"))
        val s1 = createDummyItem("s1").copy(details = mapOf("Size" to "30 x 30 mm"))
        val l1 = createDummyItem("l1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val s2 = createDummyItem("s2").copy(details = mapOf("Size" to "30 x 30 mm"))

        val items = listOf(p1, p2, s1, l1, s2)
        val rows =
            chunkItemsByShape(
                items = items,
                maxColumns = 3,
                breakOnShapeChange = false,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )

        assertEquals(2, rows.size)
        assertEquals(listOf(p1, p2, s1), rows[0])
        assertEquals(listOf(l1, s2), rows[1])
    }

    @Test
    fun testChunkItemsByShape_breaksOnPortraitToSquare() {
        val p1 = createDummyItem("p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val p2 = createDummyItem("p2").copy(details = mapOf("Size" to "20 x 40 mm"))
        val s1 = createDummyItem("s1").copy(details = mapOf("Size" to "30 x 30 mm"))
        val s2 = createDummyItem("s2").copy(details = mapOf("Size" to "30 x 30 mm"))

        val items = listOf(p1, p2, s1, s2)
        val rows =
            chunkItemsByShape(
                items = items,
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )

        assertEquals(2, rows.size)
        assertEquals(listOf(p1, p2), rows[0])
        assertEquals(listOf(s1, s2), rows[1])
    }

    @Test
    fun testChunkItemsByShape_breaksOnSquareToLandscape() {
        val s1 = createDummyItem("s1").copy(details = mapOf("Size" to "30 x 30 mm"))
        val l1 = createDummyItem("l1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val l2 = createDummyItem("l2").copy(details = mapOf("Size" to "40 x 20 mm"))

        val items = listOf(s1, l1, l2)
        val rows =
            chunkItemsByShape(
                items = items,
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )

        assertEquals(2, rows.size)
        assertEquals(listOf(s1), rows[0])
        assertEquals(listOf(l1, l2), rows[1])
    }

    @Test
    fun testChunkItemsByShape_forceSquareAspectTrue_neverBreaksOnShape() {
        val p1 = createDummyItem("p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val s1 = createDummyItem("s1").copy(details = mapOf("Size" to "30 x 30 mm"))
        val l1 = createDummyItem("l1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val p2 = createDummyItem("p2").copy(details = mapOf("Size" to "20 x 40 mm"))

        val items = listOf(p1, s1, l1, p2)
        val rows =
            chunkItemsByShape(
                items = items,
                maxColumns = 3,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = true) },
            )

        // When forceSquareAspect is true, all items are SQUARE, so rows fill to maxColumns (3) then 1
        assertEquals(2, rows.size)
        assertEquals(listOf(p1, s1, l1), rows[0])
        assertEquals(listOf(p2), rows[1])
    }

    @Test
    fun testCatalogGalleryView_breakRowOnShapeChangeTrue_rendersCenteredRows() {
        val p1 = createDummyItem("item-p1", title = "Portrait 1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val p2 = createDummyItem("item-p2", title = "Portrait 2").copy(details = mapOf("Size" to "20 x 40 mm"))
        val s1 = createDummyItem("item-s1", title = "Square 1").copy(details = mapOf("Size" to "30 x 30 mm"))

        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = listOf(p1, p2, s1),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                    )
                }
            }
        }

        // Verify all 3 cards are displayed
        composeTestRule.onNodeWithTag("gallery_card_item-p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gallery_card_item-p2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gallery_card_item-s1").assertIsDisplayed()

        // Verify square card in the 2nd row is horizontally centered in the 500dp container
        val s1Bounds = composeTestRule.onNodeWithTag("gallery_card_item-s1").getUnclippedBoundsInRoot()
        val leftMargin = s1Bounds.left.value
        val rightMargin = 500f - s1Bounds.right.value
        assertEquals(leftMargin, rightMargin, 2.0f)

        // Verify equal height within row 1 (portrait)
        val p1Bounds = composeTestRule.onNodeWithTag("gallery_card_item-p1").getUnclippedBoundsInRoot()
        val p2Bounds = composeTestRule.onNodeWithTag("gallery_card_item-p2").getUnclippedBoundsInRoot()
        val p1Height = p1Bounds.bottom - p1Bounds.top
        val p2Height = p2Bounds.bottom - p2Bounds.top
        assertEquals(p1Height.value, p2Height.value, 1.0f)

        // Verify shape-adaptive height across rows (square card is shorter than portrait card)
        val s1Height = s1Bounds.bottom - s1Bounds.top
        assertTrue(s1Height < p1Height, "Square card should have shape-adaptive height shorter than portrait card")
    }

    @Test
    fun testCatalogGalleryView_pagination_breakRowOnShapeChangeTrue() {
        var pageRequested = false
        val items =
            (1..6).map { i ->
                createDummyItem("item-$i", title = "Stamp $i").copy(details = mapOf("Size" to "20 x 40 mm"))
            }
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(500.dp)) {
                    CatalogGalleryView(
                        items = items,
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = { pageRequested = true },
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertTrue(pageRequested)
    }

    @Test
    fun testChunkItemsByShape_edgeCases() {
        // Empty list
        val emptyRows =
            chunkItemsByShape(
                items = emptyList<ReferenceItemModel>(),
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { ItemShape.PORTRAIT },
            )
        assertTrue(emptyRows.isEmpty())

        // Single item
        val singleItem = createDummyItem("p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val singleRows =
            chunkItemsByShape(
                items = listOf(singleItem),
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )
        assertEquals(1, singleRows.size)
        assertEquals(listOf(singleItem), singleRows[0])

        // Alternating shapes: each shape change triggers a new row
        val p1 = createDummyItem("p1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val s1 = createDummyItem("s1").copy(details = mapOf("Size" to "30 x 30 mm"))
        val l1 = createDummyItem("l1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val alternatingRows =
            chunkItemsByShape(
                items = listOf(p1, s1, l1),
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )
        assertEquals(3, alternatingRows.size)
        assertEquals(listOf(p1), alternatingRows[0])
        assertEquals(listOf(s1), alternatingRows[1])
        assertEquals(listOf(l1), alternatingRows[2])
    }

    @Test
    fun testResolveItemAspectRatio_variousFormatsAndAttributes() {
        // Dimension with unit between numbers: "40 mm x 20 mm"
        val itemMm = createDummyItem("mm1").copy(details = mapOf("Size" to "40 mm x 20 mm"))
        assertEquals(2.0f, resolveItemAspectRatio(itemMm))
        assertEquals(ItemShape.LANDSCAPE, classifyItemShape(resolveItemAspectRatio(itemMm), forceSquareAspect = false))

        // Dimension with unit attached: "40mm x 20mm"
        val itemAttached = createDummyItem("mm2").copy(details = mapOf("Size" to "40mm x 20mm"))
        assertEquals(2.0f, resolveItemAspectRatio(itemAttached))

        // Dimension with comma and multiplication symbol: "40,5 × 20,5 mm"
        val itemComma = createDummyItem("comma").copy(details = mapOf("Size" to "40,5 × 20,5 mm"))
        val ratioComma = resolveItemAspectRatio(itemComma)
        assertNotNull(ratioComma)
        assertTrue(ratioComma > 1.9f)

        // Case-insensitive keys in details
        val itemLower = createDummyItem("low").copy(details = mapOf("dimensions" to "20 x 40"))
        assertEquals(0.5f, resolveItemAspectRatio(itemLower))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(resolveItemAspectRatio(itemLower), forceSquareAspect = false))

        // Orientation attribute
        val itemHoriz = createDummyItem("h1").copy(details = mapOf("Orientation" to "Horizontal"))
        assertEquals(1.4f, resolveItemAspectRatio(itemHoriz))
        assertEquals(ItemShape.LANDSCAPE, classifyItemShape(resolveItemAspectRatio(itemHoriz), forceSquareAspect = false))

        val itemVert = createDummyItem("v1").copy(details = mapOf("Orientation" to "Vertical"))
        assertEquals(0.7f, resolveItemAspectRatio(itemVert))
        assertEquals(ItemShape.PORTRAIT, classifyItemShape(resolveItemAspectRatio(itemVert), forceSquareAspect = false))

        // Shape attribute
        val itemRound = createDummyItem("r1").copy(details = mapOf("Shape" to "Round"))
        assertEquals(1.0f, resolveItemAspectRatio(itemRound))
        assertEquals(ItemShape.SQUARE, classifyItemShape(resolveItemAspectRatio(itemRound), forceSquareAspect = false))

        // Format descriptive
        val itemFmt = createDummyItem("fmt").copy(details = mapOf("Format" to "Horizontal"))
        assertEquals(1.4f, resolveItemAspectRatio(itemFmt))

        // Inventory custom attributes case-insensitive
        val invRow =
            object : TableRowData {
                override val id: String get() = "inv1"
                override val referenceItem: ReferenceItemModel? get() = null
                override val inventoryCustomAttributes: Map<String, String> get() = mapOf("size" to "50 mm x 25 mm")
            }
        assertEquals(2.0f, resolveItemAspectRatio(invRow))

        // Diameter
        val itemDiam = createDummyItem("d1").copy(details = mapOf("Diameter" to "25 mm"))
        assertEquals(1.0f, resolveItemAspectRatio(itemDiam))

        // Inches and quotes in dimensions
        val itemInches = createDummyItem("inch").copy(details = mapOf("Size" to "2\" x 1\""))
        assertEquals(2.0f, resolveItemAspectRatio(itemInches))
        val itemInWord = createDummyItem("inWord").copy(details = mapOf("Size" to "2 in x 1 in"))
        assertEquals(2.0f, resolveItemAspectRatio(itemInWord))

        // Dynamic detail column with casing mismatch between jsonKey and details map
        val dynamicCol =
            TableColumn.DynamicDetail(
                jsonKey = "size",
                label = "Dimensions",
            )
        val itemCased = createDummyItem("cased").copy(details = mapOf("Size" to "40 x 20 mm"))
        val resolved = resolveGalleryFieldValue("size", itemCased, listOf(dynamicCol))
        assertEquals("40 x 20 mm", resolved)
        assertEquals(2.0f, resolveItemAspectRatio(itemCased, listOf(dynamicCol)))
    }

    @Test
    fun testChunkItemsByShape_orientationAndUnitDimensions() {
        val landscapeWithUnits = createDummyItem("l1").copy(details = mapOf("Size" to "40 mm x 20 mm"))
        val portraitWithOrientation = createDummyItem("p1").copy(details = mapOf("Orientation" to "Vertical"))
        val squareWithShape = createDummyItem("s1").copy(details = mapOf("Shape" to "Circular"))

        val rows =
            chunkItemsByShape(
                items = listOf(landscapeWithUnits, portraitWithOrientation, squareWithShape),
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
            )
        assertEquals(3, rows.size)
        assertEquals(listOf(landscapeWithUnits), rows[0])
        assertEquals(listOf(portraitWithOrientation), rows[1])
        assertEquals(listOf(squareWithShape), rows[2])
    }

    @Test
    fun testCatalogGalleryView_scrollStateSynchronization() {
        val portraits = (1..10).map { createDummyItem("p$it", title = "P$it").copy(details = mapOf("Size" to "20 x 40 mm")) }
        val squares = (1..10).map { createDummyItem("s$it", title = "S$it").copy(details = mapOf("Size" to "30 x 30 mm")) }
        val items = portraits + squares
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        lateinit var capturedGridState: androidx.compose.foundation.lazy.grid.LazyGridState
        lateinit var capturedListState: androidx.compose.foundation.lazy.LazyListState

        composeTestRule.setContent {
            // Index 10 is the first square item, which will be in row 4 (portraits in rows 0..3)
            val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = 10)
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            capturedGridState = gridState
            capturedListState = listState

            MaterialTheme {
                Box(modifier = Modifier.width(500.dp).height(300.dp)) {
                    CatalogGalleryView(
                        items = items,
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                        gridState = gridState,
                        listState = listState,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Since initialFirstVisibleItemIndex was 10 (s1, which is in row 4), listState should have aligned to row 4
        assertEquals(4, capturedListState.firstVisibleItemIndex)
    }

    @Test
    fun testGetGalleryCardAspectRatio_continuousGrid_returnsFixedPortraitAspect() {
        assertEquals(0.72f, getGalleryCardAspectRatio(ItemShape.PORTRAIT, breakRowOnShapeChange = false))
        assertEquals(0.72f, getGalleryCardAspectRatio(ItemShape.SQUARE, breakRowOnShapeChange = false))
        assertEquals(0.72f, getGalleryCardAspectRatio(ItemShape.LANDSCAPE, breakRowOnShapeChange = false))
        assertEquals(0.72f, getGalleryCardAspectRatio(null, breakRowOnShapeChange = false))
    }

    @Test
    fun testGetGalleryCardAspectRatio_rowBreakMode_adaptsToShape() {
        assertEquals(0.72f, getGalleryCardAspectRatio(ItemShape.PORTRAIT, breakRowOnShapeChange = true))
        assertEquals(0.88f, getGalleryCardAspectRatio(ItemShape.SQUARE, breakRowOnShapeChange = true))
        assertEquals(1.12f, getGalleryCardAspectRatio(ItemShape.LANDSCAPE, breakRowOnShapeChange = true))
        assertEquals(0.72f, getGalleryCardAspectRatio(null, breakRowOnShapeChange = true))
    }

    @Test
    fun testGetGalleryCardWidth_continuousGrid_returnsBaseWidth() {
        val baseWidth = 140.dp
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, ItemShape.PORTRAIT, breakRowOnShapeChange = false))
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, ItemShape.SQUARE, breakRowOnShapeChange = false))
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, ItemShape.LANDSCAPE, breakRowOnShapeChange = false))
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, null, breakRowOnShapeChange = false))
    }

    @Test
    fun testGetGalleryCardWidth_rowBreakMode_adaptsToShape() {
        val baseWidth = 140.dp
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, ItemShape.PORTRAIT, breakRowOnShapeChange = true))
        assertEquals(baseWidth * 1.10f, getGalleryCardWidth(baseWidth, ItemShape.SQUARE, breakRowOnShapeChange = true))
        assertEquals(baseWidth * 1.35f, getGalleryCardWidth(baseWidth, ItemShape.LANDSCAPE, breakRowOnShapeChange = true))
        assertEquals(baseWidth, getGalleryCardWidth(baseWidth, null, breakRowOnShapeChange = true))
    }

    @Test
    fun testChunkItemsByShape_maxColumnsForShape_chunksCorrectly() {
        val pItems = (1..6).map { createDummyItem("p$it").copy(details = mapOf("Size" to "20 x 40 mm")) }
        val lItems = (1..6).map { createDummyItem("l$it").copy(details = mapOf("Size" to "40 x 20 mm")) }
        val allItems = pItems + lItems

        // Suppose portrait fits 6 per row, but landscape only fits 4 per row
        val maxColumnsForShape = { shape: ItemShape ->
            when (shape) {
                ItemShape.PORTRAIT -> 6
                ItemShape.LANDSCAPE -> 4
                ItemShape.SQUARE -> 5
            }
        }

        val rows =
            chunkItemsByShape(
                items = allItems,
                maxColumns = 6,
                breakOnShapeChange = true,
                getItemShape = { classifyItemShape(resolveItemAspectRatio(it), forceSquareAspect = false) },
                maxColumnsForShape = maxColumnsForShape,
            )

        // Row 1: 6 portrait items
        // Row 2: 4 landscape items
        // Row 3: 2 landscape items
        assertEquals(3, rows.size)
        assertEquals(6, rows[0].size)
        assertEquals(4, rows[1].size)
        assertEquals(2, rows[2].size)
    }

    @Test
    fun testCatalogGalleryView_breakRowOnShapeChangeTrue_rowHeightsAndWidthsAdaptToShape() {
        val p1 = createDummyItem("p1", title = "Portrait 1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val p2 = createDummyItem("p2", title = "Portrait 2").copy(details = mapOf("Size" to "20 x 40 mm"))
        val l1 = createDummyItem("l1", title = "Landscape 1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val l2 = createDummyItem("l2", title = "Landscape 2").copy(details = mapOf("Size" to "40 x 20 mm"))
        val items = listOf(p1, p2, l1, l2)
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(600.dp)) {
                    CatalogGalleryView(
                        items = items,
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                    )
                }
            }
        }

        val boundsP1 = composeTestRule.onNodeWithTag("gallery_card_p1").getUnclippedBoundsInRoot()
        val boundsP2 = composeTestRule.onNodeWithTag("gallery_card_p2").getUnclippedBoundsInRoot()
        val boundsL1 = composeTestRule.onNodeWithTag("gallery_card_l1").getUnclippedBoundsInRoot()
        val boundsL2 = composeTestRule.onNodeWithTag("gallery_card_l2").getUnclippedBoundsInRoot()

        val widthP1 = boundsP1.right - boundsP1.left
        val widthL1 = boundsL1.right - boundsL1.left
        val heightP1 = boundsP1.bottom - boundsP1.top
        val heightP2 = boundsP2.bottom - boundsP2.top
        val heightL1 = boundsL1.bottom - boundsL1.top
        val heightL2 = boundsL2.bottom - boundsL2.top

        // 1. Within each row, all cards have identical height
        assertEquals(heightP1.value, heightP2.value, 0.5f, "Cards in portrait row must have equal height")
        assertEquals(heightL1.value, heightL2.value, 0.5f, "Cards in landscape row must have equal height")

        // 2. Landscape card width is expanded relative to portrait card width (~1.35x)
        assertTrue(widthL1 > widthP1, "Landscape card width ($widthL1) should be wider than portrait card width ($widthP1)")

        // 3. Across rows, landscape row is more compact vertically than portrait row
        assertTrue(heightL1 < heightP1, "Landscape card height ($heightL1) should be less than portrait card height ($heightP1)")
    }

    @Test
    fun testCatalogGalleryView_rowSpacing_adjustsVerticalGap() {
        val p1 = createDummyItem("p1", title = "P1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val l1 = createDummyItem("l1", title = "L1").copy(details = mapOf("Size" to "40 x 20 mm"))
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(600.dp)) {
                    CatalogGalleryView(
                        items = listOf(p1, l1),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                        rowSpacing = 24f,
                    )
                }
            }
        }

        val boundsP1 = composeTestRule.onNodeWithTag("gallery_card_p1").getUnclippedBoundsInRoot()
        val boundsL1 = composeTestRule.onNodeWithTag("gallery_card_l1").getUnclippedBoundsInRoot()

        val gap = (boundsL1.top - boundsP1.bottom).value
        assertEquals(24f, gap, 1.0f)
    }

    @Test
    fun testCatalogGalleryView_columnSpacing_adjustsHorizontalGap() {
        val p1 = createDummyItem("p1", title = "P1").copy(details = mapOf("Size" to "20 x 40 mm"))
        val p2 = createDummyItem("p2", title = "P2").copy(details = mapOf("Size" to "20 x 40 mm"))
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(600.dp)) {
                    CatalogGalleryView(
                        items = listOf(p1, p2),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                        columnSpacing = 20f,
                    )
                }
            }
        }

        val boundsP1 = composeTestRule.onNodeWithTag("gallery_card_p1").getUnclippedBoundsInRoot()
        val boundsP2 = composeTestRule.onNodeWithTag("gallery_card_p2").getUnclippedBoundsInRoot()

        val gap = (boundsP2.left - boundsP1.right).value
        assertEquals(20f, gap, 1.0f)
    }

    @Test
    fun testCatalogGalleryView_breakRowOnShapeChangeTrue_fullRowOfColumns_equalWidthAndNoSqueezing() {
        val items = (1..9).map { createDummyItem("col-$it", title = "Stamp $it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        // Available row width = 1380 - 24 = 1356dp
        // maxColumns = (1356 + 12) / (140 + 12) = 1368 / 152 = 9
        // totalGaps = 8 * 12 = 96dp
        // actualCardWidth = (1356 - 96) / 9 = 1260 / 9 = 140dp
        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.requiredWidth(1380.dp)) {
                    CatalogGalleryView(
                        items = items,
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                        columnSpacing = 12f,
                        rowSpacing = 12f,
                    )
                }
            }
        }

        val widths =
            (1..9).map { i ->
                val bounds = composeTestRule.onNodeWithTag("gallery_card_col-$i").getUnclippedBoundsInRoot()
                (bounds.right - bounds.left).value
            }

        // Verify all 9 cards have equal width and none (including the 9th column) is squeezed
        val expectedWidth = 140f
        for (i in 0 until 9) {
            assertEquals(expectedWidth, widths[i], 1.0f, "Card ${i + 1} width should be equal to expected width")
        }
        assertEquals(widths[0], widths[8], 1.0f, "The 9th card must have equal width to the 1st card and not be squeezed")
    }

    @Test
    fun testChunkItemsByShape_withImageDetectedAspectRatios_breaksRowsWhenMetadataAbsent() {
        val p1 = createDummyItem("p1", title = "P1")
        val p2 = createDummyItem("p2", title = "P2")
        val l1 = createDummyItem("l1", title = "L1")
        val s1 = createDummyItem("s1", title = "S1")

        val detectedImageRatios =
            mapOf(
                "p1" to 0.7f,
                "p2" to 0.75f,
                "l1" to 1.5f,
                "s1" to 1.0f,
            )

        val items = listOf(p1, p2, l1, s1)
        val rows =
            chunkItemsByShape(
                items = items,
                maxColumns = 4,
                breakOnShapeChange = true,
                getItemShape = { item ->
                    val detectedRatio = detectedImageRatios[item.id]
                    val ratio = resolveItemAspectRatio(item) ?: detectedRatio
                    classifyItemShape(ratio, forceSquareAspect = false)
                },
            )

        assertEquals(3, rows.size)
        assertEquals(listOf(p1, p2), rows[0])
        assertEquals(listOf(l1), rows[1])
        assertEquals(listOf(s1), rows[2])
    }

    @Test
    fun testCatalogGalleryView_imageDetectedAspectRatios_breaksRowsWhenMetadataAbsent() {
        val p1 = createDummyItem("img-p1", title = "Img Portrait").copy(primaryImage = "db://image/blob-p1")
        val l1 = createDummyItem("img-l1", title = "Img Landscape").copy(primaryImage = "db://image/blob-l1")
        val portraitBytes = createTestImageBytes(100, 200)
        val landscapeBytes = createTestImageBytes(200, 100)

        val columns = listOf(TableColumn.CoreDetail("title", "Title", coreMapping = "title"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(600.dp)) {
                    CatalogGalleryView(
                        items = listOf(p1, l1),
                        captionFieldId = "title",
                        allColumns = columns,
                        onNextPage = {},
                        itemSize = 140f,
                        forceSquareAspect = false,
                        showImages = true,
                        breakRowOnShapeChange = true,
                        onLoadImageBlob = { id ->
                            when (id) {
                                "blob-p1" -> portraitBytes
                                "blob-l1" -> landscapeBytes
                                else -> null
                            }
                        },
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Verify portrait and landscape cards are in separate rows after detecting image aspect ratios
        val p1Bounds = composeTestRule.onNodeWithTag("gallery_card_img-p1").getUnclippedBoundsInRoot()
        val l1Bounds = composeTestRule.onNodeWithTag("gallery_card_img-l1").getUnclippedBoundsInRoot()

        assertTrue(l1Bounds.top >= p1Bounds.bottom, "Landscape card should break to next row below portrait card")
    }
}
