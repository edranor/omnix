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

import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.ui.GalleryLightboxItem
import org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnifiedGalleryImageTest {
    @Test
    fun testCatalogProvenanceBadge() {
        val catalogItem =
            UnifiedGalleryImage.Catalog(
                model = null,
                id = "cat-1",
                imagePath = "db://image/cat-1",
                caption = "Front",
                isPrimary = true,
            )

        assertEquals("Cat.", catalogItem.provenanceBadge)
        assertFalse(catalogItem.isOwned)
        assertTrue(catalogItem.isPrimary)
    }

    @Test
    fun testOwnedCopyProvenanceBadgeWithConditionAndLocation() {
        val model =
            OwnedCopyImageModel(
                id = "img-1",
                inventoryItemId = "inv-1",
                imageHash = "hash1",
                originalFilename = "photo.jpg",
                conditionCode = "MNH",
                locationName = "Album 1",
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)

        assertEquals("Inv: MNH • Album 1", ownedItem.provenanceBadge)
        assertTrue(ownedItem.isOwned)
        assertEquals("db://image/img-1", ownedItem.imagePath)
    }

    @Test
    fun testOwnedCopyProvenanceBadgeWithConditionOnly() {
        val model =
            OwnedCopyImageModel(
                id = "img-2",
                inventoryItemId = "inv-1",
                imageHash = "hash2",
                originalFilename = "photo.jpg",
                conditionCode = "VF",
                locationName = null,
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)

        assertEquals("Inv: VF", ownedItem.provenanceBadge)
    }

    @Test
    fun testOwnedCopyProvenanceBadgeWithLocationOnly() {
        val model =
            OwnedCopyImageModel(
                id = "img-3",
                inventoryItemId = "inv-1",
                imageHash = "hash3",
                originalFilename = "photo.jpg",
                conditionCode = null,
                locationName = "Safe Box",
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)

        assertEquals("Inv: Safe Box", ownedItem.provenanceBadge)
    }

    @Test
    fun testOwnedCopyProvenanceBadgeWithNoDetails() {
        val model =
            OwnedCopyImageModel(
                id = "img-4",
                inventoryItemId = "inv-1",
                imageHash = "hash4",
                originalFilename = "photo.jpg",
                conditionCode = null,
                locationName = null,
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)

        assertEquals("Inv.", ownedItem.provenanceBadge)
    }

    @Test
    fun testOwnedCopyProvenanceBadgeWithBlankDetails() {
        val model =
            OwnedCopyImageModel(
                id = "img-5",
                inventoryItemId = "inv-1",
                imageHash = "hash5",
                originalFilename = "photo.jpg",
                conditionCode = "  ",
                locationName = "",
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)

        assertEquals("Inv.", ownedItem.provenanceBadge)
    }

    @Test
    fun testOriginalFilenameOnCatalogItem() {
        val catalogItemWithoutModel =
            UnifiedGalleryImage.Catalog(
                model = null,
                id = "cat-1",
                imagePath = "db://image/cat-1",
                caption = "Front",
                isPrimary = true,
            )
        assertEquals(null, catalogItemWithoutModel.originalFilename)

        val refImage =
            org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel(
                id = "ref-img-1",
                referenceItemId = "ref-1",
                originalFilename = "catalog_front.png",
                imageData = null,
                isPrimary = 1L,
                isAltImage = 0L,
                sortOrder = 0L,
                createdAt = null,
                caption = "Front",
            )
        val catalogItemWithModel =
            UnifiedGalleryImage.Catalog(
                model = refImage,
                id = refImage.id,
                imagePath = "db://image/${refImage.id}",
                caption = refImage.caption,
                isPrimary = true,
            )
        assertEquals("catalog_front.png", catalogItemWithModel.originalFilename)
    }

    @Test
    fun testOriginalFilenameOnOwnedCopyItem() {
        val model =
            OwnedCopyImageModel(
                id = "img-owned",
                inventoryItemId = "inv-1",
                imageHash = "hash-owned",
                originalFilename = "my_specimen_scan.jpg",
            )
        val ownedItem = UnifiedGalleryImage.OwnedCopy(model)
        assertEquals("my_specimen_scan.jpg", ownedItem.originalFilename)
    }

    @Test
    fun testDisplayCaptionOnCatalogItem() {
        // Explicit caption takes precedence
        val itemWithExplicitCaption =
            UnifiedGalleryImage.Catalog(
                model = null,
                id = "cat-1",
                imagePath = "db://image/cat-1",
                caption = "Custom Catalog Caption",
                isPrimary = true,
            )
        assertEquals("Custom Catalog Caption", itemWithExplicitCaption.displayCaption)

        // Null caption falls back to formatted originalFilename
        val refImageColnect =
            ReferenceItemImageModel(
                id = "ref-1",
                referenceItemId = "ref-item-1",
                originalFilename = "colnect-12345-front.jpg",
                imageData = null,
                isPrimary = 1L,
                isAltImage = 0L,
                sortOrder = 0L,
                createdAt = null,
                caption = null,
            )
        val itemWithColnectFallback =
            UnifiedGalleryImage.Catalog(
                model = refImageColnect,
                id = refImageColnect.id,
                imagePath = "db://image/${refImageColnect.id}",
                caption = null,
                isPrimary = true,
            )
        assertEquals("Front", itemWithColnectFallback.displayCaption)

        // Blank caption also falls back to formatted originalFilename
        val itemWithBlankCaption =
            UnifiedGalleryImage.Catalog(
                model = refImageColnect,
                id = refImageColnect.id,
                imagePath = "db://image/${refImageColnect.id}",
                caption = "   ",
                isPrimary = true,
            )
        assertEquals("Front", itemWithBlankCaption.displayCaption)

        // Technical root without descriptor produces null fallback
        val refImageRoot =
            ReferenceItemImageModel(
                id = "ref-2",
                referenceItemId = "ref-item-1",
                originalFilename = "colnect-12345-root.jpg",
                imageData = null,
                isPrimary = 0L,
                isAltImage = 0L,
                sortOrder = 1L,
                createdAt = null,
                caption = null,
            )
        val itemWithRootFallback =
            UnifiedGalleryImage.Catalog(
                model = refImageRoot,
                id = refImageRoot.id,
                imagePath = "db://image/${refImageRoot.id}",
                caption = null,
                isPrimary = false,
            )
        assertNull(itemWithRootFallback.displayCaption)
    }

    @Test
    fun testDisplayCaptionOnOwnedCopyItem() {
        // Explicit caption takes precedence
        val modelExplicit =
            OwnedCopyImageModel(
                id = "img-1",
                inventoryItemId = "inv-1",
                imageHash = "hash1",
                originalFilename = "watermark_inverted.png",
                caption = "My Custom Scan",
            )
        assertEquals("My Custom Scan", UnifiedGalleryImage.OwnedCopy(modelExplicit).displayCaption)

        // Null caption falls back to formatted filename
        val modelFallback =
            OwnedCopyImageModel(
                id = "img-2",
                inventoryItemId = "inv-1",
                imageHash = "hash2",
                originalFilename = "watermark_inverted.png",
                caption = null,
            )
        assertEquals("Watermark Inverted", UnifiedGalleryImage.OwnedCopy(modelFallback).displayCaption)

        // Camera generic filename is suppressed to null
        val modelCamera =
            OwnedCopyImageModel(
                id = "img-3",
                inventoryItemId = "inv-1",
                imageHash = "hash3",
                originalFilename = "IMG_0042.jpg",
                caption = null,
            )
        assertNull(UnifiedGalleryImage.OwnedCopy(modelCamera).displayCaption)
    }

    @Test
    fun testDisplayCaptionOnGalleryLightboxItem() {
        val itemWithCaption =
            GalleryLightboxItem(
                imagePath = "db://image/1",
                provenanceBadge = "Cat.",
                caption = "Explicit Lightbox Caption",
                originalFilename = "colnect-123-front.jpg",
            )
        assertEquals("Explicit Lightbox Caption", itemWithCaption.displayCaption)

        val itemWithFallback =
            GalleryLightboxItem(
                imagePath = "db://image/2",
                provenanceBadge = "Cat.",
                caption = null,
                originalFilename = "colnect-123-front.jpg",
            )
        assertEquals("Front", itemWithFallback.displayCaption)

        val itemSuppressed =
            GalleryLightboxItem(
                imagePath = "db://image/3",
                provenanceBadge = "Inv.",
                caption = "  ",
                originalFilename = "photo.jpg",
            )
        assertNull(itemSuppressed.displayCaption)
    }
}
