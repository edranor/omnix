@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.util.sha256
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BulkImageImportUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var useCase: BulkImageImportUseCase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        val repository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver)
        val imageRepository = org.edranor.omnix.feature.catalog.data.ImageRepository(database)
        useCase = BulkImageImportUseCase(repository, imageRepository)

        // Setup initial data for testing

        // Insert category and country to satisfy constraints if needed
        database.collectiblesQueries.insertCategory("CAT-1", "code", "Stamps", "[]", "[]", null)

        // Insert a datasource
        database.collectiblesQueries.insertDataSource("DS-1", "Colnect", "Cn")

        // Insert a reference item
        database.collectiblesQueries.insertReferenceItem(
            id = "ITEM-1",
            category_id = "CAT-1",
            country_id = null,
            title = "Test Item",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = "DS-1",
            data_source_item_id = "12345",
            details = "{}",
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `test valid filename imports successfully and creates new image`() =
        runBlocking {
            val result = useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))
            assertNull(result) // Success returns null

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size)
            assertEquals("front", images[0].original_filename)
            assertEquals(1L, images[0].is_primary)
            assertEquals(0L, images[0].is_alt_image)
            assertEquals(0L, images[0].sort_order)
            // Check image data
            val imageData = database.collectiblesQueries.getReferenceItemImageBlob(images[0].id).executeAsOneOrNull()
            assertEquals(3, imageData?.size)
        }

    @Test
    fun `test unmatched filename returns error`() =
        runBlocking {
            val result = useCase.processImage("unmatched_coin.jpg", byteArrayOf())
            assertEquals("No matching item found for 'unmatched_coin.jpg'", result)
        }

    @Test
    fun `test direct catalog image filename matches from item details`() =
        runBlocking {
            // Reference item with explicit image filename in details
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-OCF",
                category_id = "CAT-1",
                country_id = null,
                title = "Canada 1 Cent 1935",
                issue_year = 1935L,
                issue_date = null,
                issue_date_num = null,
                face_value = "1 Cent",
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-1",
                data_source_item_id = "19",
                details = """{"Images": "CANADA  1 CENT 1935  .jpg"}""",
            )

            val result = useCase.processImage("CANADA  1 CENT 1935  .jpg", byteArrayOf(10, 20, 30))
            assertNull(result, "Should successfully import matched image: $result")

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-OCF").executeAsList()
            assertEquals(1, images.size)
            assertEquals("CANADA  1 CENT 1935  ", images[0].original_filename)
            assertEquals(1L, images[0].is_primary)
        }

    @Test
    fun `test direct SKU match without datasource prefix`() =
        runBlocking {
            val result = useCase.processImage("12345.jpg", byteArrayOf(7, 8, 9))
            assertNull(result, "Should match ITEM-1 whose data_source_item_id is 12345: $result")

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size)
            assertEquals("12345", images[0].original_filename)
        }

    @Test
    fun `test unknown data source returns error`() =
        runBlocking {
            val result = useCase.processImage("UnknownSource-12345-front.jpg", byteArrayOf())
            assertEquals("Data source 'UnknownSource' not found", result)
        }

    @Test
    fun `test unknown reference item returns error`() =
        runBlocking {
            val result = useCase.processImage("Colnect-99999-front.jpg", byteArrayOf())
            assertEquals("Item with matching ref not found for '99999-front'", result)
        }

    @Test
    fun `test valid filename updates existing image`() =
        runBlocking {
            // First insert
            useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))

            // Second insert with same original filename
            val result =
                useCase.processImage(
                    "Colnect-12345-front.jpg",
                    byteArrayOf(4, 5, 6),
                    org.edranor.omnix.feature.catalog.domain.ImportConflictResolution.REPLACE,
                )
            assertNull(result) // Success returns null

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size) // Should still be 1
            assertEquals("front", images[0].original_filename)

            // Check image data was updated
            val updatedDataImage = database.collectiblesQueries.getImageByOriginalFilename("ITEM-1", "front").executeAsOneOrNull()
            assertNotNull(updatedDataImage)
            val updatedData = database.collectiblesQueries.getReferenceItemImageBlob(updatedDataImage.id).executeAsOneOrNull()
            assertEquals(3, updatedData?.size)
            assertEquals(4.toByte(), updatedData?.get(0))
        }

    @Test
    fun `test multiple images increment sort_order and set flags correctly`() =
        runBlocking {
            val result1 = useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1))
            assertNull(result1)

            val result2 = useCase.processImage("Colnect-12345-back.jpg", byteArrayOf(2))
            assertNull(result2)

            val result3 = useCase.processImage("Colnect-12345-detail.jpg", byteArrayOf(3))
            assertNull(result3)

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(3, images.size)

            assertEquals("front", images[0].original_filename)
            assertEquals(1L, images[0].is_primary)
            assertEquals(0L, images[0].is_alt_image)
            assertEquals(0L, images[0].sort_order)

            assertEquals("back", images[1].original_filename)
            assertEquals(0L, images[1].is_primary)
            assertEquals(1L, images[1].is_alt_image)
            assertEquals(1L, images[1].sort_order)

            assertEquals("detail", images[2].original_filename)
            assertEquals(0L, images[2].is_primary)
            assertEquals(0L, images[2].is_alt_image)
            assertEquals(2L, images[2].sort_order)
        }

    @Test
    fun `test alt image imported first gets primary flag overridden by later normal image`() =
        runBlocking {
            val result1 = useCase.processImage("Colnect-12345-back.jpg", byteArrayOf(1))
            assertNull(result1)

            val imagesAfterFirst = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, imagesAfterFirst.size)
            assertEquals(1L, imagesAfterFirst[0].is_primary)
            assertEquals(1L, imagesAfterFirst[0].is_alt_image)

            val result2 = useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(2))
            assertNull(result2)

            val imagesAfterSecond = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(2, imagesAfterSecond.size)

            val backImage = imagesAfterSecond.find { it.original_filename == "back" }
            assertNotNull(backImage)
            assertEquals(0L, backImage.is_primary)
            assertEquals(1L, backImage.is_alt_image)

            val frontImage = imagesAfterSecond.find { it.original_filename == "front" }
            assertNotNull(frontImage)
            assertEquals(1L, frontImage.is_primary)
            assertEquals(0L, frontImage.is_alt_image)
        }

    @Test
    fun `test filename matches item with hash suffix`() =
        runBlocking {
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-HASH",
                category_id = "CAT-1",
                country_id = null,
                title = "Test Item Hash",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-1",
                data_source_item_id = "54321_abcdef123456",
                details = "{}",
            )

            val result = useCase.processImage("Colnect-54321-front.jpg", byteArrayOf(9, 9, 9))
            assertNull(result)

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-HASH").executeAsList()
            assertEquals(1, images.size)
            assertEquals("front", images[0].original_filename)
        }

    @Test
    fun `test processImageWithResult returns IMPORTED for newly added image`() =
        runBlocking {
            val result = useCase.processImageWithResult("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))
            assertEquals(ImageImportOutcome.IMPORTED, result.outcome)
            assertEquals("Imported successfully", result.message)

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size)
        }

    @Test
    fun `test processImageWithResult returns UPDATED when REPLACE conflict resolution is chosen`() =
        runBlocking {
            // Initial insert
            useCase.processImageWithResult("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))

            // Replace
            val updateResult =
                useCase.processImageWithResult(
                    "Colnect-12345-front.jpg",
                    byteArrayOf(4, 5, 6),
                    ImportConflictResolution.REPLACE,
                )
            assertEquals(ImageImportOutcome.UPDATED, updateResult.outcome)
            assertEquals("Updated existing image", updateResult.message)

            val updatedDataImage = database.collectiblesQueries.getImageByOriginalFilename("ITEM-1", "front").executeAsOneOrNull()
            assertNotNull(updatedDataImage)
            val updatedData = database.collectiblesQueries.getReferenceItemImageBlob(updatedDataImage.id).executeAsOneOrNull()
            assertEquals(4.toByte(), updatedData?.get(0))
        }

    @Test
    fun `test processImageWithResult returns SKIPPED_DUPLICATE when IGNORE conflict resolution is chosen`() =
        runBlocking {
            // Initial insert
            useCase.processImageWithResult("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))

            // Attempt duplicate with IGNORE
            val duplicateResult =
                useCase.processImageWithResult(
                    "Colnect-12345-front.jpg",
                    byteArrayOf(7, 8, 9),
                    ImportConflictResolution.IGNORE,
                )
            assertEquals(ImageImportOutcome.SKIPPED_DUPLICATE, duplicateResult.outcome)
            assertEquals("Skipped (already exists)", duplicateResult.message)
        }

    @Test
    fun `test processImageWithResult returns UNMATCHED_REF when item does not exist`() =
        runBlocking {
            val result = useCase.processImageWithResult("Colnect-99999-front.jpg", byteArrayOf(1))
            assertEquals(ImageImportOutcome.UNMATCHED_REF, result.outcome)
            assertEquals("Item with matching ref not found for '99999-front'", result.message)
        }

    @Test
    fun `test processImageWithResult returns FAILED on format errors or unknown sources`() =
        runBlocking {
            val noExtResult = useCase.processImageWithResult("Colnect-12345", byteArrayOf(1))
            assertEquals(ImageImportOutcome.FAILED, noExtResult.outcome)
            assertEquals("Invalid filename format (no extension)", noExtResult.message)

            val unknownSourceResult = useCase.processImageWithResult("UnknownSource-12345-front.jpg", byteArrayOf(1))
            assertEquals(ImageImportOutcome.FAILED, unknownSourceResult.outcome)
            assertEquals("Data source 'UnknownSource' not found", unknownSourceResult.message)

            val unmatchedResult = useCase.processImageWithResult("no_match_item.jpg", byteArrayOf(1))
            assertEquals(ImageImportOutcome.UNMATCHED_REF, unmatchedResult.outcome)
            assertEquals("No matching item found for 'no_match_item.jpg'", unmatchedResult.message)
        }

    @Test
    fun `test processImageWithResult propagates ImageRightsStatus to images table`() =
        runBlocking {
            val bytes = byteArrayOf(10, 20, 30)
            val result =
                useCase.processImageWithResult(
                    fileName = "Colnect-12345-restricted.jpg",
                    imageData = bytes,
                    rightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
                )
            assertEquals(ImageImportOutcome.IMPORTED, result.outcome)

            val hash = bytes.sha256()
            val rightsInDb = database.collectiblesQueries.getImageRightsStatusByHash(hash).executeAsOne()
            assertEquals("THIRD_PARTY_RESTRICTED", rightsInDb)
        }

    @Test
    fun `test drupal duplicate suffix _0 matches catalog image filename without suffix`() =
        runBlocking {
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-THAI-34915",
                category_id = "CAT-1",
                country_id = null,
                title = null,
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = "10 Baht",
                face_value_num = 10.0,
                denomination_id = null,
                data_source_id = "DS-1",
                data_source_item_id = "34915",
                details = """{"Images":"THAI 10B FP 34915.jpg"}""",
            )

            val result = useCase.processImageWithResult("THAI 10B FP 34915_0.jpg", byteArrayOf(11, 22, 33))
            assertEquals(ImageImportOutcome.IMPORTED, result.outcome)

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-THAI-34915").executeAsList()
            assertEquals(1, images.size)
            assertEquals("THAI 10B FP 34915", images[0].original_filename)
            assertEquals(1L, images[0].is_primary)
        }

    @Test
    fun `test processBatch matches in memory skips disk reads for unmatched and duplicates and batches writes`() =
        runBlocking {
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-MULTI",
                category_id = "CAT-1",
                country_id = null,
                title = "Brazil Note",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = "1000 Cruzados",
                face_value_num = 1000.0,
                denomination_id = null,
                data_source_id = "DS-1",
                data_source_item_id = "35190",
                details = """{"Images":"BRASIL 1000CRU OBV.jpg; BRASIL 1000CRU REV.jpg"}""",
            )

            var unmatchedReadCalled = false
            var duplicateReadCalled = false
            val resultsByIndex = mutableMapOf<Int, BulkImageResult>()

            // First pass: import two matched images, one _0 suffix match, one unmatched, one unsupported extension
            val firstPassInputs =
                listOf(
                    BulkImageInput(0, "BRASIL 1000CRU OBV.jpg") { byteArrayOf(1, 2, 3) },
                    BulkImageInput(1, "BRASIL 1000CRU REV_0.jpg") { byteArrayOf(4, 5, 6) },
                    BulkImageInput(2, "Colnect-12345-front.jpg") { byteArrayOf(7, 8, 9) },
                    BulkImageInput(3, "totally_unknown_file.jpg") {
                        unmatchedReadCalled = true
                        byteArrayOf(9, 9, 9)
                    },
                    BulkImageInput(4, "notes.txt") { byteArrayOf(0) },
                )

            useCase.processBatch(
                items = firstPassInputs,
                conflictResolution = ImportConflictResolution.IGNORE,
                rightsStatus = ImageRightsStatus.OWNED,
                batchSize = 2,
                onBatchCompleted = { batch -> batch.forEach { (idx, res) -> resultsByIndex[idx] = res } },
            )

            assertEquals(ImageImportOutcome.IMPORTED, resultsByIndex[0]?.outcome)
            assertEquals(ImageImportOutcome.IMPORTED, resultsByIndex[1]?.outcome)
            assertEquals(ImageImportOutcome.IMPORTED, resultsByIndex[2]?.outcome)
            assertEquals(ImageImportOutcome.UNMATCHED_REF, resultsByIndex[3]?.outcome)
            assertEquals(ImageImportOutcome.FAILED, resultsByIndex[4]?.outcome)
            assertEquals(false, unmatchedReadCalled, "Unmatched file must not trigger disk read")

            val multiImages = database.collectiblesQueries.getImagesForReferenceItem("ITEM-MULTI").executeAsList()
            assertEquals(2, multiImages.size)

            // Second pass with IGNORE: duplicate must be skipped WITHOUT reading bytes from disk
            val secondPassResults = mutableMapOf<Int, BulkImageResult>()
            useCase.processBatch(
                items =
                    listOf(
                        BulkImageInput(0, "BRASIL 1000CRU OBV.jpg") {
                            duplicateReadCalled = true
                            byteArrayOf(99, 99, 99)
                        },
                    ),
                conflictResolution = ImportConflictResolution.IGNORE,
                onBatchCompleted = { batch -> batch.forEach { (idx, res) -> secondPassResults[idx] = res } },
            )
            assertEquals(ImageImportOutcome.SKIPPED_DUPLICATE, secondPassResults[0]?.outcome)
            assertEquals(false, duplicateReadCalled, "IGNORE duplicate must not trigger disk read")

            // Third pass with REPLACE: updates existing image blob
            val thirdPassResults = mutableMapOf<Int, BulkImageResult>()
            useCase.processBatch(
                items = listOf(BulkImageInput(0, "BRASIL 1000CRU OBV.jpg") { byteArrayOf(42, 43, 44, 45) }),
                conflictResolution = ImportConflictResolution.REPLACE,
                rightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
                onBatchCompleted = { batch -> batch.forEach { (idx, res) -> thirdPassResults[idx] = res } },
            )
            assertEquals(ImageImportOutcome.UPDATED, thirdPassResults[0]?.outcome)
            val updatedImg = database.collectiblesQueries.getImageByOriginalFilename("ITEM-MULTI", "BRASIL 1000CRU OBV").executeAsOne()
            val updatedBlob = database.collectiblesQueries.getReferenceItemImageBlob(updatedImg.id).executeAsOne()
            assertEquals(4, updatedBlob.size)
        }

    @Test
    fun `exact source item match does not also attach to hash-suffixed item`() =
        runBlocking {
            database.collectiblesQueries.insertCategory("CAT-COLL", "coll", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertDataSource("DS-COLL", "Colnect", "Cn")
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-EXACT-COLL",
                category_id = "CAT-COLL",
                country_id = null,
                title = "Exact",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-COLL",
                data_source_item_id = "12345",
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ITEM-HASH-COLL",
                category_id = "CAT-COLL",
                country_id = null,
                title = "Hash",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-COLL",
                data_source_item_id = "12345_a1b2c3d4",
                details = "{}",
            )

            useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1))

            assertEquals(1, database.collectiblesQueries.getImagesForReferenceItem("ITEM-EXACT-COLL").executeAsList().size)
            assertEquals(0, database.collectiblesQueries.getImagesForReferenceItem("ITEM-HASH-COLL").executeAsList().size)
        }
}
