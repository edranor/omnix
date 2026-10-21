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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var imageRepository: ImageRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        val dispatcher = UnconfinedTestDispatcher()
        imageRepository = ImageRepository(database, dispatcher)

        // Seed parent category and reference item for foreign keys
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertReferenceItem(
            id = "item1",
            category_id = "cat1",
            country_id = null,
            title = "Test Item",
            issue_year = 2020,
            issue_date = "2020-01-01",
            issue_date_num = 20200101L,
            face_value = "1.0",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = "t1",
            details = "{}",
        )
    }

    @Test
    fun testInsertAndRetrieveImageBlob() =
        runTest {
            val bytes = byteArrayOf(1, 2, 3, 4, 5)
            val imageId =
                imageRepository.insertImage(
                    itemId = "item1",
                    imageData = bytes,
                    originalFilename = "front.png",
                    isPrimary = true,
                )

            val retrievedBlob = imageRepository.getImageBlob(imageId)
            assertNotNull(retrievedBlob)
            assertEquals(bytes.toList(), retrievedBlob.toList())

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1, images.size)
            assertEquals("front.png", images[0].originalFilename)
            assertEquals(1L, images[0].isPrimary)
        }

    @Test
    fun testBlobDeduplication() =
        runTest {
            val identicalBytes = byteArrayOf(42, 43, 44)
            imageRepository.insertImage("item1", identicalBytes, "copy1.png")
            imageRepository.insertImage("item1", identicalBytes, "copy2.png")

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(2, images.size)

            val blobCount = database.collectiblesQueries.countImages().executeAsOne()
            assertEquals(1L, blobCount, "Identical image blobs must share the same hash in the images table")
        }

    @Test
    fun testPrimaryImageSwitching() =
        runTest {
            val id1 = imageRepository.insertImage("item1", byteArrayOf(1), "first.png", isPrimary = true)
            val id2 = imageRepository.insertImage("item1", byteArrayOf(2), "second.png", isPrimary = false)

            var images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1L, images.first { it.id == id1 }.isPrimary)
            assertEquals(0L, images.first { it.id == id2 }.isPrimary)

            imageRepository.setPrimaryImage("item1", id2)

            images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(0L, images.first { it.id == id1 }.isPrimary)
            assertEquals(1L, images.first { it.id == id2 }.isPrimary)
        }

    @Test
    fun testSortOrderAndAltImage() =
        runTest {
            val id = imageRepository.insertImage("item1", byteArrayOf(1), "test.png", sortOrder = 5)
            imageRepository.setAltImage(id, true)
            imageRepository.updateImageSortOrder(id, 10)

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1, images.size)
            assertEquals(1L, images[0].isAltImage)
            assertEquals(10L, images[0].sortOrder)
        }

    @Test
    fun testDeleteImage() =
        runTest {
            val id = imageRepository.insertImage("item1", byteArrayOf(1), "to_delete.png")
            var images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1, images.size)

            imageRepository.deleteReferenceItemImage(id)
            images = imageRepository.getImagesForReferenceItem("item1").first()
            assertTrue(images.isEmpty())
            assertNull(imageRepository.getImageBlob(id))
        }

    @Test
    fun testInsertImageWithCaption() =
        runTest {
            val imageId =
                imageRepository.insertImage(
                    itemId = "item1",
                    imageData = byteArrayOf(10, 20),
                    originalFilename = "specimen.png",
                    caption = "Mint specimen copy",
                )

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            val image = images.first { it.id == imageId }
            assertEquals("Mint specimen copy", image.caption)
        }

    @Test
    fun testUpdateImageCaption() =
        runTest {
            val imageId = imageRepository.insertImage("item1", byteArrayOf(30), "photo.png")
            var images = imageRepository.getImagesForReferenceItem("item1").first()
            assertNull(images.first { it.id == imageId }.caption)

            imageRepository.updateImageCaption(imageId, "Updated photo note")
            images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals("Updated photo note", images.first { it.id == imageId }.caption)

            imageRepository.updateImageCaption(imageId, null)
            images = imageRepository.getImagesForReferenceItem("item1").first()
            assertNull(images.first { it.id == imageId }.caption)
        }

    @Test
    fun testGetImageByOriginalFilename() =
        runTest {
            assertNull(imageRepository.getImageByOriginalFilename("item1", "test.png"))

            imageRepository.insertImage("item1", byteArrayOf(1), "test.png")
            val image = imageRepository.getImageByOriginalFilename("item1", "test.png")
            assertNotNull(image)
            assertEquals("test.png", image.originalFilename)
            assertEquals("item1", image.referenceItemId)

            assertNull(imageRepository.getImageByOriginalFilename("item1", "other.png"))
            assertNull(imageRepository.getImageByOriginalFilename("item999", "test.png"))
        }

    @Test
    fun testGetImagesListForReferenceItem() =
        runTest {
            assertTrue(imageRepository.getImagesListForReferenceItem("item1").isEmpty())

            imageRepository.insertImage("item1", byteArrayOf(1), "first.png", sortOrder = 1)
            imageRepository.insertImage("item1", byteArrayOf(2), "second.png", sortOrder = 2)

            val list = imageRepository.getImagesListForReferenceItem("item1")
            assertEquals(2, list.size)
            assertEquals(listOf("first.png", "second.png"), list.map { it.originalFilename })
        }

    @Test
    fun testGetImageBlobUsesMemoryCacheAndEvictsOnDelete() =
        runTest {
            val bytes = byteArrayOf(9, 8, 7, 6)
            val imageId = imageRepository.insertImage("item1", bytes, "cached.png")

            // First fetch caches the blob in ImageMemoryCache
            val firstFetch = imageRepository.getImageBlob(imageId)
            assertNotNull(firstFetch)
            assertEquals(bytes.toList(), firstFetch.toList())

            // Mutate SQLite directly behind the repository's back to prove it serves from memory cache
            database.collectiblesQueries.deleteReferenceItemImage(imageId)

            // The cached blob must still be available from memory
            val cachedFetch = imageRepository.getImageBlob(imageId)
            assertNotNull(cachedFetch, "Expected blob to be retrieved from memory cache")
            assertEquals(bytes.toList(), cachedFetch.toList())

            // Now deleting through repository explicitly purges the memory cache
            imageRepository.deleteReferenceItemImage(imageId)
            val purgedFetch = imageRepository.getImageBlob(imageId)
            assertNull(purgedFetch, "Blob must be purged from memory cache on repository deletion")
        }
}
