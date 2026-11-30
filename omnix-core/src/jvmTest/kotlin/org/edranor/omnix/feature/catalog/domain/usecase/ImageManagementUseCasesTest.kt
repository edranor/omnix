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

package org.edranor.omnix.feature.catalog.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository as ImageRepositoryInterface

class ImageManagementUseCasesTest {
    private lateinit var database: OmnixDatabase
    private lateinit var imageRepository: ImageRepositoryInterface
    private lateinit var imageManagementUseCases: ImageManagementUseCases

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        val dispatcher = UnconfinedTestDispatcher()
        imageRepository = ImageRepository(database, dispatcher)
        imageManagementUseCases = ImageManagementUseCases(imageRepository)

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
    fun testAddImage_firstImageIsPrimary() =
        runTest {
            val bytes = byteArrayOf(1, 2, 3)
            imageManagementUseCases.addImage(
                itemId = "item1",
                imageData = bytes,
                isAltImage = false,
                caption = "First Image",
            )

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1, images.size)
            val img = images[0]
            assertEquals(1L, img.isPrimary)
            assertEquals("First Image", img.caption)
            assertEquals(0L, img.isAltImage)
            assertEquals(1L, img.sortOrder)
        }

    @Test
    fun testAddImage_secondImageIsNotPrimaryAndSortOrderIncrements() =
        runTest {
            val bytes1 = byteArrayOf(1, 2, 3)
            val bytes2 = byteArrayOf(4, 5, 6)

            imageManagementUseCases.addImage("item1", bytes1, isAltImage = false, caption = "Img 1")
            imageManagementUseCases.addImage("item1", bytes2, isAltImage = true, caption = "Img 2")

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(2, images.size)

            val img1 = images.first { it.caption == "Img 1" }
            val img2 = images.first { it.caption == "Img 2" }

            assertEquals(1L, img1.isPrimary)
            assertEquals(1L, img1.sortOrder)
            assertEquals(0L, img1.isAltImage)

            assertEquals(0L, img2.isPrimary)
            assertEquals(2L, img2.sortOrder)
            assertEquals(1L, img2.isAltImage)
        }

    @Test
    fun testUpdateImageCaption() =
        runTest {
            imageManagementUseCases.addImage("item1", byteArrayOf(1), false, "Initial Caption")
            val initial = imageRepository.getImagesForReferenceItem("item1").first()[0]

            imageManagementUseCases.updateImageCaption(initial.id, "Updated Caption")
            val updated = imageRepository.getImagesForReferenceItem("item1").first()[0]
            assertEquals("Updated Caption", updated.caption)

            imageManagementUseCases.updateImageCaption(initial.id, null)
            val cleared = imageRepository.getImagesForReferenceItem("item1").first()[0]
            assertNull(cleared.caption)
        }

    @Test
    fun testToggleAltImage() =
        runTest {
            imageManagementUseCases.addImage("item1", byteArrayOf(1), false)
            val img = imageRepository.getImagesForReferenceItem("item1").first()[0]
            assertEquals(0L, img.isAltImage)

            imageManagementUseCases.toggleAltImage(img.id, true)
            val toggledOn = imageRepository.getImagesForReferenceItem("item1").first()[0]
            assertEquals(1L, toggledOn.isAltImage)

            imageManagementUseCases.toggleAltImage(img.id, false)
            val toggledOff = imageRepository.getImagesForReferenceItem("item1").first()[0]
            assertEquals(0L, toggledOff.isAltImage)
        }

    @Test
    fun testSaveImage_defaultSettings() =
        runTest {
            imageManagementUseCases.saveImage("item1", byteArrayOf(7, 8, 9))
            val images = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(1, images.size)
            assertNotNull(images[0].id)
        }

    @Test
    fun testSetPrimaryImage() =
        runTest {
            imageManagementUseCases.addImage("item1", byteArrayOf(1), false, "Img 1")
            imageManagementUseCases.addImage("item1", byteArrayOf(2), false, "Img 2")

            val imagesBefore = imageRepository.getImagesForReferenceItem("item1").first()
            val img1 = imagesBefore.first { it.caption == "Img 1" }
            val img2 = imagesBefore.first { it.caption == "Img 2" }
            assertEquals(1L, img1.isPrimary)
            assertEquals(0L, img2.isPrimary)

            imageManagementUseCases.setPrimaryImage("item1", img2.id)

            val imagesAfter = imageRepository.getImagesForReferenceItem("item1").first()
            val updatedImg1 = imagesAfter.first { it.id == img1.id }
            val updatedImg2 = imagesAfter.first { it.id == img2.id }
            assertEquals(0L, updatedImg1.isPrimary)
            assertEquals(1L, updatedImg2.isPrimary)
        }

    @Test
    fun testReorderImages() =
        runTest {
            imageManagementUseCases.addImage("item1", byteArrayOf(1), false, "Img 1")
            imageManagementUseCases.addImage("item1", byteArrayOf(2), false, "Img 2")
            imageManagementUseCases.addImage("item1", byteArrayOf(3), false, "Img 3")

            val images = imageRepository.getImagesForReferenceItem("item1").first()
            val img1 = images.first { it.caption == "Img 1" }
            val img2 = images.first { it.caption == "Img 2" }
            val img3 = images.first { it.caption == "Img 3" }

            // Reorder: 3, 1, 2
            imageManagementUseCases.reorderImages("item1", listOf(img3.id, img1.id, img2.id))

            val reordered = imageRepository.getImagesForReferenceItem("item1").first()
            assertEquals(0L, reordered.first { it.id == img3.id }.sortOrder)
            assertEquals(1L, reordered.first { it.id == img1.id }.sortOrder)
            assertEquals(2L, reordered.first { it.id == img2.id }.sortOrder)
        }

    @Test
    fun testDeleteImage() =
        runTest {
            imageManagementUseCases.addImage("item1", byteArrayOf(1), false, "Img 1")
            val img = imageRepository.getImagesForReferenceItem("item1").first()[0]

            imageManagementUseCases.deleteImage(img.id)
            val remaining = imageRepository.getImagesForReferenceItem("item1").first()
            assertTrue(remaining.isEmpty())
        }
}
