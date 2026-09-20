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

import org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
