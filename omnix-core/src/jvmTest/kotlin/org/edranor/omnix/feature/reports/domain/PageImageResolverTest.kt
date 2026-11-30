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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PageImageResolverTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var imageRepository: ImageRepository
    private val testTargetDir =
        File(
            System.getProperty("java.io.tmpdir"),
            "omnix_img_test_${System.currentTimeMillis()}",
        ).apply { mkdirs() }

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        imageRepository = ImageRepository(database, testDispatcher)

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

    @After
    fun tearDown() {
        testTargetDir.deleteRecursively()
    }

    @Test
    fun testNonImageElementsRemainUnchanged() =
        runTest(testDispatcher) {
            val launcher = ExternalToolsLauncher()
            val textElem =
                PageElementModel(
                    id = "elem1",
                    pageId = "page1",
                    elementType = PageElementType.TEXT,
                    textContent = "Hello World",
                    sequence = 1,
                )

            val resolved =
                PageImageResolver.resolveImageElements(
                    elements = listOf(textElem),
                    targetDir = testTargetDir.absolutePath,
                    imageRepository = null,
                    externalToolsLauncher = launcher,
                )

            assertEquals(1, resolved.size)
            assertEquals(textElem, resolved[0])
        }

    @Test
    fun testDbImageElementResolvedToRelativePath() =
        runTest(testDispatcher) {
            val launcher = ExternalToolsLauncher()
            val blobId = "60b1d8be-0bb5-4c47-9c80-224494e9f13e"
            val fakeBytes = byteArrayOf(1, 2, 3, 4)
            imageRepository.insertImage(
                itemId = "item1",
                imageData = fakeBytes,
                imageId = blobId,
            )

            val imgElem =
                PageElementModel(
                    id = "elem_img",
                    pageId = "page1",
                    elementType = PageElementType.IMAGE,
                    imagePath = "db://image/$blobId",
                    sequence = 1,
                )

            val resolved =
                PageImageResolver.resolveImageElements(
                    elements = listOf(imgElem),
                    targetDir = testTargetDir.absolutePath,
                    imageRepository = imageRepository,
                    externalToolsLauncher = launcher,
                )

            assertEquals(1, resolved.size)
            val resolvedPath = resolved[0].imagePath
            assertNotNull(resolvedPath)

            // Strict AlbumEasy requirement: image paths MUST be relative filenames
            assertFalse(resolvedPath.startsWith("/"), "Image path must not be an absolute path: $resolvedPath")
            assertFalse(resolvedPath.contains(testTargetDir.absolutePath), "Image path must not include targetDir")
            assertEquals("img_60b1d8be_0bb5_4c47_9c80_224494e9f13e.png", resolvedPath)

            // Verify the binary file was actually written to targetDir
            val writtenFile = File(testTargetDir, resolvedPath)
            assertTrue(writtenFile.exists(), "Binary image file should exist in targetDir")
            assertEquals(4, writtenFile.length())
        }

    @Test
    fun testExternalImageCopiedAndResolvedToRelativePath() =
        runTest(testDispatcher) {
            val launcher = ExternalToolsLauncher()
            // Create an external source file
            val externalSource = File(System.getProperty("java.io.tmpdir"), "external_watermark_source.png")
            externalSource.writeBytes(byteArrayOf(9, 8, 7))

            val imgElem =
                PageElementModel(
                    id = "elem_ext",
                    pageId = "page1",
                    elementType = PageElementType.IMAGE,
                    imagePath = externalSource.absolutePath,
                    sequence = 1,
                )

            val resolved =
                PageImageResolver.resolveImageElements(
                    elements = listOf(imgElem),
                    targetDir = testTargetDir.absolutePath,
                    imageRepository = null,
                    externalToolsLauncher = launcher,
                )

            assertEquals(1, resolved.size)
            val resolvedPath = resolved[0].imagePath
            assertNotNull(resolvedPath)

            // Strict AlbumEasy requirement: must be a relative filename
            assertFalse(resolvedPath.startsWith("/"), "Resolved path must not be absolute: $resolvedPath")
            assertTrue(resolvedPath.startsWith("ext_"), "Resolved path should have ext_ prefix")
            assertTrue(resolvedPath.endsWith("external_watermark_source.png"), "Resolved path should contain filename")

            // Verify copied file exists in targetDir
            val copiedFile = File(testTargetDir, resolvedPath)
            assertTrue(copiedFile.exists(), "Copied file should exist in targetDir")
            assertEquals(3, copiedFile.length())

            externalSource.delete()
        }
}
