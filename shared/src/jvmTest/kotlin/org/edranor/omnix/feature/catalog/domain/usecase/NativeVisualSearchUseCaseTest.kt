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
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine
import org.edranor.omnix.feature.catalog.domain.PerceptualFeatures
import org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator
import org.edranor.omnix.feature.catalog.domain.VisualSearchPayload
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NativeVisualSearchUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var searchEngine: ImageSimilaritySearchEngine

    private class FakeHashCalculator(
        val featuresToReturn: PerceptualFeatures? = null,
    ) : PerceptualHashCalculator {
        override fun extractFeatures(imageBytes: ByteArray): PerceptualFeatures? = featuresToReturn
    }

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        searchEngine = ImageSimilaritySearchEngine(database)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testExecute_decodingFails_returnsNull() {
        val calc = FakeHashCalculator(featuresToReturn = null)
        val useCase = NativeVisualSearchUseCase(calc, searchEngine)

        val result = useCase.execute("bad bytes".encodeToByteArray())
        assertNull(result)
    }

    @Test
    fun testExecute_validFeatures_returnsVisualSearchPayload() {
        val testPhash = 0x1A2B3C4D5E6F7081L
        val testDhash = 0x2B3C4D5E6F708192L

        database.collectiblesQueries.insertReferenceItem(
            id = "stamp_1",
            category_id = "stamps",
            country_id = null,
            title = "Test Stamp 1",
            issue_year = 1920,
            issue_date = "1920-01-01",
            issue_date_num = 19200101,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "test_src",
            data_source_item_id = "1",
            details = "{}",
        )
        database.collectiblesQueries.insertImageBlob(
            hash = "img_hash_stamp_1",
            image_data = byteArrayOf(1, 2, 3),
        )
        database.collectiblesQueries.insertReferenceItemImage(
            id = "rel_1",
            reference_item_id = "stamp_1",
            image_hash = "img_hash_stamp_1",
            original_filename = "stamp_1.jpg",
            caption = "Stamp 1",
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        database.collectiblesQueries.insertImageIndex(
            image_hash = "img_hash_stamp_1",
            aspect_ratio = 1.25,
            phash = testPhash,
            dhash = testDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 50L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        val fakeFeatures =
            PerceptualFeatures(
                phash = testPhash,
                dhash = testDhash,
                rotationPhashes = listOf(testPhash, 0L, 0L, 0L),
                rotationDhashes = listOf(testDhash, 0L, 0L, 0L),
                aspectRatio = 1.25,
                thumbnailBase64 = "data:image/jpeg;base64,thumb",
            )
        val calc = FakeHashCalculator(featuresToReturn = fakeFeatures)
        val useCase = NativeVisualSearchUseCase(calc, searchEngine)

        val payload = useCase.execute(ByteArray(10))
        assertNotNull(payload)
        assertEquals("data:image/jpeg;base64,thumb", payload.queryImageBase64)
        assertEquals(testPhash, payload.queryPhash)
        assertEquals(testDhash, payload.queryDhash)
        assertEquals(1, payload.matches.size)
        assertEquals("stamp_1", payload.matches[0].itemId)
        assertEquals(0, payload.matches[0].phashDistance)
        assertEquals(0, payload.matches[0].dhashDistance)
    }

    @Test
    fun testRepeatSearch_reQueriesEngine() {
        val testPhash = 0x1111222233334444L
        val testDhash = 0x5555666677778888L
        val calc = FakeHashCalculator()
        val useCase = NativeVisualSearchUseCase(calc, searchEngine)

        val initialPayload =
            VisualSearchPayload(
                queryImageBase64 = "data:image/jpeg;base64,test",
                queryPhash = testPhash,
                queryDhash = testDhash,
                matches = emptyList(),
                queryAspectRatio = 1.0,
            )

        // Seed a match
        database.collectiblesQueries.insertReferenceItem(
            id = "item_repeat",
            category_id = "stamps",
            country_id = null,
            title = "Item Repeat",
            issue_year = 1920,
            issue_date = "1920-01-01",
            issue_date_num = 19200101,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "test_src",
            data_source_item_id = "2",
            details = "{}",
        )
        database.collectiblesQueries.insertImageBlob(
            hash = "img_hash_repeat",
            image_data = byteArrayOf(4, 5, 6),
        )
        database.collectiblesQueries.insertReferenceItemImage(
            id = "rel_2",
            reference_item_id = "item_repeat",
            image_hash = "img_hash_repeat",
            original_filename = "repeat.jpg",
            caption = "Repeat",
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        database.collectiblesQueries.insertImageIndex(
            image_hash = "img_hash_repeat",
            aspect_ratio = 1.0,
            phash = testPhash,
            dhash = testDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 50L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        val updated = useCase.repeatSearch(initialPayload)
        assertEquals(1, updated.matches.size)
        assertEquals("item_repeat", updated.matches[0].itemId)
    }

    @Test
    fun testExecute_richFeatures_passesOrbCartoucheTextAndPopulatesPayload() {
        val testPhash = 0x1234567812345678L
        val testDhash = 0x2345678923456789L
        val cartPhash = 0x3456789034567890L
        val cartDhash = 0x4567890145678901L
        val fakeOrb = ByteArray(36) { 0x55.toByte() }

        val fakeFeatures =
            PerceptualFeatures(
                phash = testPhash,
                dhash = testDhash,
                rotationPhashes = listOf(testPhash),
                rotationDhashes = listOf(testDhash),
                aspectRatio = 1.4,
                thumbnailBase64 = "data:image/jpeg;base64,rich",
                colorHistogram = ByteArray(256),
                orbDescriptors = fakeOrb,
                cartouchePhash = cartPhash,
                cartoucheDhash = cartDhash,
                detectedText = "2 1/2 D",
            )
        val calc = FakeHashCalculator(featuresToReturn = fakeFeatures)
        val useCase = NativeVisualSearchUseCase(calc, searchEngine)

        val payload = useCase.execute(ByteArray(10))
        assertNotNull(payload)
        assertEquals("data:image/jpeg;base64,rich", payload.queryImageBase64)
        assertEquals(testPhash, payload.queryPhash)
        assertEquals(testDhash, payload.queryDhash)
        assertEquals(cartPhash, payload.queryCartouchePhash)
        assertEquals(cartDhash, payload.queryCartoucheDhash)
        assertEquals("2 1/2 D", payload.queryText)
        assertNotNull(payload.queryOrbDescriptorsBase64)
        assertNotNull(payload.queryColorHistBase64)
        assertEquals(listOf(testPhash), payload.queryPhashes)
        assertEquals(listOf(testDhash), payload.queryDhashes)
    }
}
