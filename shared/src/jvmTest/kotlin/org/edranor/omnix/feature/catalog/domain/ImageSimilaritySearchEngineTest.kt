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
import org.edranor.omnix.database.CollectiblesQueries
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImageSimilaritySearchEngineTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var queries: CollectiblesQueries
    private lateinit var searchEngine: ImageSimilaritySearchEngine

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        queries = database.collectiblesQueries
        searchEngine = ImageSimilaritySearchEngine(database)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testEmptyDatabaseReturnsEmptyMatches() {
        val matches =
            searchEngine.findSimilar(
                queryPhash = 0x1234567890ABCDEFL,
                queryDhash = 0x0FEDCBA098765432L,
            )
        assertTrue(matches.isEmpty(), "Expected empty matches on empty index")
    }

    @Test
    fun testExactMatchYieldsScore1AndDistance0() {
        // Insert reference item
        queries.insertReferenceItem(
            id = "item_penny_black",
            category_id = "stamps",
            country_id = null,
            title = "Great Britain 1840 Penny Black",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "test_src",
            data_source_item_id = "1",
            details = "{}",
        )

        // Insert image
        queries.insertImageBlob(
            hash = "img_hash_penny",
            image_data = byteArrayOf(1, 2, 3),
        )

        queries.insertReferenceItemImage(
            id = "rel_1",
            reference_item_id = "item_penny_black",
            image_hash = "img_hash_penny",
            original_filename = "penny_black.jpg",
            caption = "Penny Black",
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )

        val targetPhash = 0x1A2B3C4D5E6F7081L
        val targetDhash = 0x2B3C4D5E6F708192L

        // Insert index entry
        queries.insertImageIndex(
            image_hash = "img_hash_penny",
            width = 300L,
            height = 400L,
            aspect_ratio = 0.75,
            phash = targetPhash,
            dhash = targetDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 50L,
        )

        val matches =
            searchEngine.findSimilar(
                queryPhash = targetPhash,
                queryDhash = targetDhash,
            )

        assertEquals(1, matches.size)
        val match = matches.first()
        assertEquals("item_penny_black", match.itemId)
        assertEquals("img_hash_penny", match.imageHash)
        assertEquals("Great Britain 1840 Penny Black", match.title)
        assertEquals(0, match.phashDistance)
        assertEquals(0, match.dhashDistance)
        assertEquals(1.0, match.similarityScore, 0.001)
    }

    @Test
    fun testRankingBySimilarityScore() {
        // Setup 3 items
        val basePhash = 0x1111111111111111L
        val baseDhash = 0x2222222222222222L

        for (i in 1..3) {
            queries.insertReferenceItem(
                id = "item_$i",
                category_id = "stamps",
                country_id = null,
                title = "Stamp $i",
                issue_year = 1900L + i,
                issue_date = "190$i-01-01",
                issue_date_num = (1900L + i) * 10000 + 101,
                face_value = "${i}d",
                face_value_num = i.toDouble(),
                denomination_id = null,
                data_source_id = "test_src",
                data_source_item_id = "$i",
                details = "{}",
            )

            queries.insertImageBlob(hash = "hash_$i", image_data = byteArrayOf(i.toByte()))
            queries.insertReferenceItemImage(
                id = "rel_$i",
                reference_item_id = "item_$i",
                image_hash = "hash_$i",
                original_filename = "stamp_$i.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
        }

        // item_1 has 1 bit flipped in phash (very close)
        queries.insertImageIndex(
            image_hash = "hash_1",
            width = 100L,
            height = 100L,
            aspect_ratio = 1.0,
            phash = basePhash xor 0x1L,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
        )

        // item_2 has 5 bits flipped in phash (moderately close)
        queries.insertImageIndex(
            image_hash = "hash_2",
            width = 100L,
            height = 100L,
            aspect_ratio = 1.0,
            phash = basePhash xor 0x1FL,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
        )

        // item_3 has 32 bits flipped (distant, should be filtered out by maxDistance = 15)
        queries.insertImageIndex(
            image_hash = "hash_3",
            width = 100L,
            height = 100L,
            aspect_ratio = 1.0,
            phash = basePhash xor 0xFFFFFFFFL,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
        )

        val matches =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                maxDistance = 15,
            )

        assertEquals(2, matches.size, "Item 3 should be excluded by maxDistance")
        assertEquals("item_1", matches[0].itemId, "Closest item should be first")
        assertEquals("item_2", matches[1].itemId, "Second closest item should be second")
        assertTrue(matches[0].similarityScore > matches[1].similarityScore)
    }

    @Test
    fun testMultiHashRotationsFindsBestMatch() {
        // Setup catalog item with specific target hash
        val catalogPhash = 0xAAAAAAAAAAAAAAAA_uL.toLong()
        val catalogDhash = 0x5555555555555555_uL.toLong()

        queries.insertReferenceItem(
            id = "item_rotated",
            category_id = "stamps",
            country_id = null,
            title = "Penny Black Rotated",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "test_src",
            data_source_item_id = "rot1",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_rot", image_data = byteArrayOf(1, 2, 3))
        queries.insertReferenceItemImage(
            id = "rel_rot",
            reference_item_id = "item_rotated",
            image_hash = "hash_rot",
            original_filename = "penny.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_rot",
            width = 200L,
            height = 200L,
            aspect_ratio = 1.0,
            phash = catalogPhash,
            dhash = catalogDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 20L,
        )

        // Query image taken at 90-degree angle: primary orientation is distant (e.g. 34 bits flipped)
        val rotatedPhash90 = catalogPhash xor 0xFFFFFFFF00000000_uL.toLong() // 32 bits flipped
        val rotatedDhash90 = catalogDhash xor 0xFFFFFFFF00000000_uL.toLong()

        // Rotated orientation matching exactly (0 bits flipped)
        val rotatedPhash0 = catalogPhash
        val rotatedDhash0 = catalogDhash

        val matches =
            searchEngine.findSimilar(
                queryPhashes = listOf(rotatedPhash90, rotatedPhash0),
                queryDhashes = listOf(rotatedDhash90, rotatedDhash0),
                maxDistance = 25,
            )

        assertEquals(1, matches.size, "Should match based on rotated candidate")
        assertEquals("item_rotated", matches[0].itemId)
        assertEquals(0, matches[0].phashDistance)
        assertEquals(0, matches[0].dhashDistance)
        assertEquals(1.0, matches[0].similarityScore, 0.001)
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    @Test
    fun testQueryImageBase64Decoding() {
        // Valid 1x1 PNG data URI with mime whitespace
        val b64 = "data:image/png;base64, iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg== \n"
        val rawB64 = if (b64.contains(",")) b64.substringAfter(",") else b64
        val cleanB64 = rawB64.filterNot { it.isWhitespace() }
        val bytes = kotlin.io.encoding.Base64.Mime.decode(cleanB64)
        val bitmap = org.edranor.omnix.core.utils.decodeImageBitmap(bytes, targetSize = 512)
        kotlin.test.assertNotNull(bitmap, "Expected decoded ImageBitmap from Base64 string")
    }
}
