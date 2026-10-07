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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
            aspect_ratio = 0.75,
            phash = targetPhash,
            dhash = targetDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 50L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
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
            aspect_ratio = 1.0,
            phash = basePhash xor 0x1L,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // item_2 has 5 bits flipped in phash (moderately close)
        queries.insertImageIndex(
            image_hash = "hash_2",
            aspect_ratio = 1.0,
            phash = basePhash xor 0x1FL,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // item_3 has 32 bits flipped (distant, should be filtered out by maxDistance = 15)
        queries.insertImageIndex(
            image_hash = "hash_3",
            aspect_ratio = 1.0,
            phash = basePhash xor 0xFFFFFFFFL,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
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
            aspect_ratio = 1.0,
            phash = catalogPhash,
            dhash = catalogDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 20L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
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

    @Test
    fun testConfidenceThresholdPartitioning() {
        val basePhash = 0x5555555555555555L
        val baseDhash = 0x3333333333333333L

        fun insertTestItem(
            id: String,
            bitFlips: Int,
        ) {
            queries.insertReferenceItem(
                id = id,
                category_id = "stamps",
                country_id = null,
                title = "Item $id",
                issue_year = 1970,
                issue_date = null,
                issue_date_num = null,
                face_value = "10p",
                face_value_num = 10.0,
                denomination_id = null,
                data_source_id = "test",
                data_source_item_id = id,
                details = "{}",
            )
            queries.insertImageBlob(hash = "hash_$id", image_data = byteArrayOf(1))
            queries.insertReferenceItemImage(
                id = "rel_$id",
                reference_item_id = id,
                image_hash = "hash_$id",
                original_filename = "$id.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            val mask = if (bitFlips == 0) 0L else (1L shl bitFlips) - 1L
            queries.insertImageIndex(
                image_hash = "hash_$id",
                aspect_ratio = 1.0,
                phash = basePhash xor mask,
                dhash = baseDhash xor mask,
                color_hist = ByteArray(256),
                orb_descriptors = null,
                orb_keypoint_count = 10L,
                cartouche_phash = 0L,
                cartouche_dhash = 0L,
            )
        }

        insertTestItem("high_conf", 6) // ~90.6% similarity
        insertTestItem("borderline_conf", 18) // ~71.9% similarity
        insertTestItem("low_conf", 22) // ~65.6% similarity
        insertTestItem("noise_item", 30) // ~53.1% similarity (> maxDistance 26)

        val results = searchEngine.findSimilar(queryPhash = basePhash, queryDhash = baseDhash)

        // Noise item (>26 bit distance) should be filtered out by default maxDistance=26
        assertEquals(3, results.size, "Should find high, borderline, and low confidence items, filtering out noise")
        assertEquals("high_conf", results[0].itemId)
        assertEquals("borderline_conf", results[1].itemId)
        assertEquals("low_conf", results[2].itemId)

        // Partitioning at 70% threshold
        val highSet = results.filter { it.similarityScore >= 0.70 }
        val lowSet = results.filter { it.similarityScore < 0.70 }

        assertEquals(2, highSet.size, "Expected 2 items with similarity >= 70%")
        assertTrue(highSet.any { it.itemId == "high_conf" })
        assertTrue(highSet.any { it.itemId == "borderline_conf" })

        assertEquals(1, lowSet.size, "Expected 1 item with similarity < 70%")
        assertEquals("low_conf", lowSet.first().itemId)
        assertTrue(lowSet.first().similarityScore < 0.70)
    }

    @Test
    fun testAspectRatioGating() {
        val basePhash = 0x5555555555555555L
        val baseDhash = 0x3333333333333333L

        fun insertItemWithAspect(
            id: String,
            bitFlips: Int,
            aspectRatio: Double,
        ) {
            queries.insertReferenceItem(
                id = id,
                category_id = "stamps",
                country_id = null,
                title = "Stamp $id",
                issue_year = 1975,
                issue_date = null,
                issue_date_num = null,
                face_value = "10p",
                face_value_num = 10.0,
                denomination_id = null,
                data_source_id = "test",
                data_source_item_id = id,
                details = "{}",
            )
            queries.insertImageBlob(hash = "hash_$id", image_data = byteArrayOf(1))
            queries.insertReferenceItemImage(
                id = "rel_$id",
                reference_item_id = id,
                image_hash = "hash_$id",
                original_filename = "$id.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            val mask = if (bitFlips == 0) 0L else (1L shl bitFlips) - 1L
            queries.insertImageIndex(
                image_hash = "hash_$id",
                aspect_ratio = aspectRatio,
                phash = basePhash xor mask,
                dhash = baseDhash xor mask,
                color_hist = ByteArray(256),
                orb_descriptors = null,
                orb_keypoint_count = 10L,
                cartouche_phash = 0L,
                cartouche_dhash = 0L,
            )
        }

        // Vertical stamp (aspect ratio 0.75): has slightly closer raw hash match (12 bit flips)
        insertItemWithAspect("vertical_stamp", bitFlips = 12, aspectRatio = 0.75)
        // Horizontal stamp (aspect ratio 1.40): has slightly more bit flips (14 bit flips)
        insertItemWithAspect("horizontal_stamp", bitFlips = 14, aspectRatio = 1.40)

        // Without aspect ratio gating: vertical stamp ranks #1 because of closer hash match
        val unguidedResults =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = null,
            )
        assertEquals(2, unguidedResults.size)
        assertEquals("vertical_stamp", unguidedResults[0].itemId)
        assertEquals("horizontal_stamp", unguidedResults[1].itemId)

        // With aspect ratio gating for a horizontal query (1.43):
        // Horizontal stamp matches aspect ratio closely, ranking #1 and above 70%.
        // Vertical stamp is penalized for aspect mismatch, dropping to #2 and below 70%.
        val guidedResults =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.43,
            )
        assertEquals(2, guidedResults.size)
        assertEquals("horizontal_stamp", guidedResults[0].itemId)
        assertEquals("vertical_stamp", guidedResults[1].itemId)
        assertTrue(guidedResults[0].similarityScore >= 0.70, "Horizontal stamp should score >= 70% with aspect match")
        assertTrue(guidedResults[1].similarityScore < 0.70, "Vertical stamp should be penalized below 70%")
    }

    @Test
    fun testColorReRanking() {
        val basePhash = 0x7777777777777777L
        val baseDhash = 0x1111111111111111L

        fun makeHist(activeBin: Int): ByteArray {
            val bytes = ByteArray(256)
            val bits = (1.0f).toBits()
            val offset = activeBin * 4
            bytes[offset] = (bits and 0xFF).toByte()
            bytes[offset + 1] = ((bits shr 8) and 0xFF).toByte()
            bytes[offset + 2] = ((bits shr 16) and 0xFF).toByte()
            bytes[offset + 3] = ((bits shr 24) and 0xFF).toByte()
            return bytes
        }

        fun insertItemWithColor(
            id: String,
            histBytes: ByteArray,
        ) {
            queries.insertReferenceItem(
                id = id,
                category_id = "stamps",
                country_id = null,
                title = "Item $id",
                issue_year = 1970,
                issue_date = null,
                issue_date_num = null,
                face_value = "5p",
                face_value_num = 5.0,
                denomination_id = null,
                data_source_id = "test",
                data_source_item_id = id,
                details = "{}",
            )
            queries.insertImageBlob(hash = "hash_$id", image_data = byteArrayOf(1))
            queries.insertReferenceItemImage(
                id = "rel_$id",
                reference_item_id = id,
                image_hash = "hash_$id",
                original_filename = "$id.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            queries.insertImageIndex(
                image_hash = "hash_$id",
                aspect_ratio = 1.0,
                phash = basePhash,
                dhash = baseDhash,
                color_hist = histBytes,
                orb_descriptors = null,
                orb_keypoint_count = 10L,
                cartouche_phash = 0L,
                cartouche_dhash = 0L,
            )
        }

        val redHist = makeHist(0)
        val blueHist = makeHist(32)

        insertItemWithColor("stamp_red", redHist)
        insertItemWithColor("stamp_blue", blueHist)

        // Query with Blue histogram
        val blueQueryResults =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryColorHist = blueHist,
            )

        assertEquals(2, blueQueryResults.size)
        // Blue stamp should rank #1 due to color histogram match
        assertEquals("stamp_blue", blueQueryResults[0].itemId)
        assertEquals(1.0, blueQueryResults[0].colorSimilarity!!, 0.001)
        assertEquals(1.0, blueQueryResults[0].similarityScore, 0.001)

        // Red stamp should rank #2 with lower composite score (suppressed by color conflict gate)
        assertEquals("stamp_red", blueQueryResults[1].itemId)
        assertEquals(0.0, blueQueryResults[1].colorSimilarity!!, 0.001)
        assertEquals(0.4875, blueQueryResults[1].similarityScore, 0.001)

        // Inverse test: Query with Red histogram
        val redQueryResults =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryColorHist = redHist,
            )

        assertEquals(2, redQueryResults.size)
        assertEquals("stamp_red", redQueryResults[0].itemId)
        assertEquals(1.0, redQueryResults[0].colorSimilarity!!, 0.001)
        assertEquals(1.0, redQueryResults[0].similarityScore, 0.001)

        assertEquals("stamp_blue", redQueryResults[1].itemId)
        assertEquals(0.0, redQueryResults[1].colorSimilarity!!, 0.001)
        assertEquals(0.4875, redQueryResults[1].similarityScore, 0.001)
    }

    @Test
    fun testOrbFeatureMatchingDisambiguation() {
        val basePhash = 0x1234567812345678L
        val baseDhash = 0x7765432177654321L

        // Generate distinct 32-byte descriptors
        fun makeDescriptors(
            count: Int,
            seed: Int,
        ): ByteArray {
            val rng = kotlin.random.Random(seed)
            return rng.nextBytes(count * 32)
        }

        fun makeUnitColorHist(): ByteArray {
            val bytes = ByteArray(256)
            val bits = 1.0f.toBits()
            bytes[0] = (bits and 0xFF).toByte()
            bytes[1] = ((bits shr 8) and 0xFF).toByte()
            bytes[2] = ((bits shr 16) and 0xFF).toByte()
            bytes[3] = ((bits shr 24) and 0xFF).toByte()
            return bytes
        }

        val testColorHist = makeUnitColorHist()
        val orbItem1 = makeDescriptors(25, 0)
        val orbItem2 = makeDescriptors(25, 200)

        fun insertItemWithOrb(
            id: String,
            orbBytes: ByteArray,
        ) {
            queries.insertReferenceItem(
                id = id,
                category_id = "stamps",
                country_id = null,
                title = "Item $id",
                issue_year = 2000L,
                issue_date = "2000-01-01",
                issue_date_num = 20000101L,
                face_value = "10p",
                face_value_num = 0.10,
                denomination_id = null,
                data_source_id = "test",
                data_source_item_id = id,
                details = "{}",
            )
            queries.insertImageBlob(hash = "hash_$id", image_data = byteArrayOf(1))
            queries.insertReferenceItemImage(
                id = "rel_$id",
                reference_item_id = id,
                image_hash = "hash_$id",
                original_filename = "$id.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            queries.insertImageIndex(
                image_hash = "hash_$id",
                aspect_ratio = 1.0,
                phash = basePhash,
                dhash = baseDhash,
                color_hist = testColorHist,
                orb_descriptors = orbBytes,
                orb_keypoint_count = 25L,
                cartouche_phash = 0L,
                cartouche_dhash = 0L,
            )
        }

        insertItemWithOrb("stamp_variant_a", orbItem1)
        insertItemWithOrb("stamp_variant_b", orbItem2)

        // Query with Variant A ORB descriptors
        val resultsA =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryColorHist = testColorHist,
                queryOrbDescriptors = orbItem1,
            )

        assertEquals(2, resultsA.size)
        // Variant A matches all 25 descriptors and ranks #1
        assertEquals("stamp_variant_a", resultsA[0].itemId)
        assertEquals(25, resultsA[0].orbMatches)
        assertEquals(1.0, resultsA[0].similarityScore, 0.001)

        // Variant B has 0 Lowe matches and ranks #2 with lower composite score
        assertEquals("stamp_variant_b", resultsA[1].itemId)
        assertEquals(0, resultsA[1].orbMatches)
        assertEquals(0.75, resultsA[1].similarityScore, 0.001)

        // Inverse test: Query with Variant B ORB descriptors
        val resultsB =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryColorHist = testColorHist,
                queryOrbDescriptors = orbItem2,
            )

        assertEquals(2, resultsB.size)
        assertEquals("stamp_variant_b", resultsB[0].itemId)
        assertEquals(25, resultsB[0].orbMatches)
        assertEquals(1.0, resultsB[0].similarityScore, 0.001)

        assertEquals("stamp_variant_a", resultsB[1].itemId)
        assertEquals(0, resultsB[1].orbMatches)
        assertEquals(0.75, resultsB[1].similarityScore, 0.001)
    }

    @Test
    fun testOrbDescriptorMatchingEarlyExitOnSaturation() {
        val basePhash = 0x1234567812345678L
        val baseDhash = 0x7765432177654321L

        val rng = kotlin.random.Random(42)
        val fiftyDescriptors = rng.nextBytes(50 * 32)

        queries.insertReferenceItem(
            id = "stamp_early_exit",
            category_id = "stamps",
            country_id = null,
            title = "Item Early Exit",
            issue_year = 2000L,
            issue_date = "2000-01-01",
            issue_date_num = 20000101L,
            face_value = "10p",
            face_value_num = 0.10,
            denomination_id = null,
            data_source_id = "test",
            data_source_item_id = "early_exit",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_early_exit", image_data = byteArrayOf(1))
        queries.insertReferenceItemImage(
            id = "rel_early_exit",
            reference_item_id = "stamp_early_exit",
            image_hash = "hash_early_exit",
            original_filename = "early_exit.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_early_exit",
            aspect_ratio = 1.0,
            phash = basePhash,
            dhash = baseDhash,
            color_hist = ByteArray(256),
            orb_descriptors = fiftyDescriptors,
            orb_keypoint_count = 50L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // Query with identical 50 descriptors. Matches should cap at saturation (25) to avoid extra computation
        val results =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryOrbDescriptors = fiftyDescriptors,
            )

        assertEquals(1, results.size)
        assertEquals("stamp_early_exit", results[0].itemId)
        assertEquals(25, results[0].orbMatches)
        assertEquals(1.0, results[0].similarityScore, 0.001)
    }

    @Test
    fun testSidewaysPhotoOrientationAspectMatching() {
        val landscapePhash = 0x1234567812345678L
        val landscapeDhash = 0x7765432177654321L

        queries.insertReferenceItem(
            id = "stamp_landscape",
            category_id = "stamps",
            country_id = null,
            title = "National Theatre Landscape",
            issue_year = 1976,
            issue_date = "1976-01-01",
            issue_date_num = 19760101L,
            face_value = "10p",
            face_value_num = 0.10,
            denomination_id = null,
            data_source_id = "test",
            data_source_item_id = "landscape1",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_landscape", image_data = byteArrayOf(1, 2, 3))
        queries.insertReferenceItemImage(
            id = "rel_landscape",
            reference_item_id = "stamp_landscape",
            image_hash = "hash_landscape",
            original_filename = "theatre.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_landscape",
            aspect_ratio = 1.5,
            phash = landscapePhash,
            dhash = landscapeDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // Query taken sideways (portrait phone orientation: width < height -> aspect ratio 200/300 = 0.6667)
        // Multi-orientation hashes: rot0 (different), rot90 (exact match!), rot180 (different), rot270 (different)
        val rot0Phash = landscapePhash xor -0x100000000L
        val rot90Phash = landscapePhash
        val rot180Phash = landscapePhash xor 0x00000000FFFFFFFFL
        val rot270Phash = landscapePhash xor 0x1111111111111111L

        val results =
            searchEngine.findSimilar(
                queryPhashes = listOf(rot0Phash, rot90Phash, rot180Phash, rot270Phash),
                queryDhashes = listOf(landscapeDhash),
                queryAspectRatio = 200.0 / 300.0,
            )

        assertEquals(1, results.size)
        val match = results[0]
        assertEquals("stamp_landscape", match.itemId)
        assertEquals(0, match.phashDistance)
        assertEquals(0, match.dhashDistance)
        assertEquals(1.0, match.similarityScore, 0.001)
    }

    @Test
    fun testTokenNormalizationAndDenominationEquivalence() {
        val tokens1 = parseTokens("POSTAGE ONE SHILLING")
        assertTrue("1" in tokens1.values)
        assertTrue("S" in tokens1.units)
        assertTrue("POSTAGE" in tokens1.words)

        val tokens2 = parseTokens("1s")
        assertTrue("1" in tokens2.values)
        assertTrue("S" in tokens2.units)

        val tokens3 = parseTokens("11d")
        assertTrue("11" in tokens3.values)
        assertTrue("D" in tokens3.units)

        val tokens4 = parseTokens("ELEVEN PENCE")
        assertTrue("11" in tokens4.values)
        assertTrue("D" in tokens4.units)

        val tokens5 = parseTokens("1/-")
        assertTrue("1" in tokens5.values)
        assertTrue("S" in tokens5.units)

        val tokens6 = parseTokens("1.0")
        assertTrue("1" in tokens6.values)
    }

    @Test
    fun testComputeTextSimilarityMatchesAndConflicts() {
        val qTokens = parseTokens("POSTAGE ONE SHILLING")
        val matchTokens = parseTokens("1s King George V")
        val conflictTokens = parseTokens("11d King George V")

        val matchInfo = computeTextSimilarity(qTokens, matchTokens)
        assertEquals(1.0, matchInfo.similarity!!, 0.001)
        val summary = matchInfo.matchedSummary
        assertNotNull(summary)
        assertTrue(summary.contains("1"))
        assertTrue(summary.contains("S"))

        val conflictInfo = computeTextSimilarity(qTokens, conflictTokens)
        assertEquals(0.0, conflictInfo.similarity!!, 0.001)
        assertNull(conflictInfo.matchedSummary)

        val emptyInfo = computeTextSimilarity(qTokens, parseTokens(null))
        assertNull(emptyInfo.similarity)
    }

    @Test
    fun testDenominationDisambiguationBetweenIdenticalDies() {
        val identicalPhash = 0x4848484848484848L
        val identicalDhash = 0x2424242424242424L

        // GB 475: 1s Brown
        queries.insertReferenceItem(
            id = "stamp_gb_475_1s",
            category_id = "stamps",
            country_id = null,
            title = "King George V 1s Brown",
            issue_year = 1924,
            issue_date = "1924-01-01",
            issue_date_num = 19240101L,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "colnect",
            data_source_item_id = "475",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_1s", image_data = byteArrayOf(1, 2, 3))
        queries.insertReferenceItemImage(
            id = "rel_1s",
            reference_item_id = "stamp_gb_475_1s",
            image_hash = "hash_1s",
            original_filename = "1s.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_1s",
            aspect_ratio = 200.0 / 240.0,
            phash = identicalPhash,
            dhash = identicalDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // GB 474a: 11d Red-brown (identical die artwork, but 11d denomination)
        queries.insertReferenceItem(
            id = "stamp_gb_474a_11d",
            category_id = "stamps",
            country_id = null,
            title = "King George V 11d Red-brown",
            issue_year = 1924,
            issue_date = "1924-01-01",
            issue_date_num = 19240101L,
            face_value = "11",
            face_value_num = 11.0,
            denomination_id = null,
            data_source_id = "colnect",
            data_source_item_id = "474a",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_11d", image_data = byteArrayOf(4, 5, 6))
        queries.insertReferenceItemImage(
            id = "rel_11d",
            reference_item_id = "stamp_gb_474a_11d",
            image_hash = "hash_11d",
            original_filename = "11d.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_11d",
            aspect_ratio = 200.0 / 240.0,
            phash = identicalPhash,
            dhash = identicalDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // 1. Search with OCR text "POSTAGE ONE SHILLING"
        val results1s =
            searchEngine.findSimilar(
                queryPhash = identicalPhash,
                queryDhash = identicalDhash,
                queryAspectRatio = 200.0 / 240.0,
                queryText = "POSTAGE ONE SHILLING",
            )

        assertEquals(2, results1s.size)
        // 1s stamp must rank #1 with high confidence and text match info
        assertEquals("stamp_gb_475_1s", results1s[0].itemId)
        assertEquals(1.0, results1s[0].textSimilarity!!, 0.001)
        assertNotNull(results1s[0].matchedText)
        assertEquals(1.0, results1s[0].similarityScore, 0.001)

        // 11d stamp has conflicting denomination and is penalized
        assertEquals("stamp_gb_474a_11d", results1s[1].itemId)
        assertEquals(0.0, results1s[1].textSimilarity!!, 0.001)
        assertEquals(0.70, results1s[1].similarityScore, 0.001)

        // 2. Inverse search with OCR text "ELEVEN PENCE"
        val results11d =
            searchEngine.findSimilar(
                queryPhash = identicalPhash,
                queryDhash = identicalDhash,
                queryAspectRatio = 200.0 / 240.0,
                queryText = "ELEVEN PENCE",
            )

        assertEquals(2, results11d.size)
        // 11d stamp must rank #1
        assertEquals("stamp_gb_474a_11d", results11d[0].itemId)
        assertEquals(1.0, results11d[0].textSimilarity!!, 0.001)
        assertEquals(1.0, results11d[0].similarityScore, 0.001)

        // 1s stamp has conflicting denomination and is penalized
        assertEquals("stamp_gb_475_1s", results11d[1].itemId)
        assertEquals(0.0, results11d[1].textSimilarity!!, 0.001)
        assertEquals(0.70, results11d[1].similarityScore, 0.001)
    }

    @Test
    fun testPhilatelicStampInscriptionCountryResolution() {
        assertEquals("Switzerland", StampInscriptionRegistry.lookupCountry("HELVETIA"))
        assertEquals("Switzerland", StampInscriptionRegistry.lookupCountry("Helvetie"))
        assertEquals("Hungary", StampInscriptionRegistry.lookupCountry("MAGYARORSZAG"))
        assertEquals("Hungary", StampInscriptionRegistry.lookupCountry("MAGYAR"))
        assertEquals("Finland", StampInscriptionRegistry.lookupCountry("SUOMI"))
        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("DEUTSCHES"))
        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("DDR"))
        assertEquals("Russia", StampInscriptionRegistry.lookupCountry("CCCP"))
        assertEquals("Spain", StampInscriptionRegistry.lookupCountry("CORREOS"))
        assertEquals("Spain", StampInscriptionRegistry.lookupCountry("ESPAÑA"))
        assertEquals("Greece", StampInscriptionRegistry.lookupCountry("ΕΛΛΑΣ"))
        assertEquals("Japan", StampInscriptionRegistry.lookupCountry("NIPPON"))

        // Cross-matching: query with "HELVETIA 10" against Swiss catalog item
        val swissTokens = parseTokens("10")
        val qTokens = parseTokens("HELVETIA 10")
        val matchInfo = computeTextSimilarity(qTokens, swissTokens, candidateCountry = "Switzerland")
        assertTrue((matchInfo.similarity ?: 0.0) > 0.8)
        val summary = matchInfo.matchedSummary
        assertNotNull(summary)
        assertTrue(summary.contains("Switzerland"))
    }

    @Test
    fun testMathematicalCartoucheDisambiguationBetweenIdenticalDies() {
        val identicalPhash = 0x4848484848484848L
        val identicalDhash = 0x2424242424242424L
        val topInscriptionHash = 0x5555555555555555_uL.toLong()

        val cartouche1s = 0xAAAAAAAAAAAAAAAA_uL.toLong()
        val cartouche11d = 0xAAAA5555AAAA5555_uL.toLong() // 32 bits different on bottom tablet

        // GB 1s: King George V
        queries.insertReferenceItem(
            id = "stamp_cart_1s",
            category_id = "stamps",
            country_id = null,
            title = "King George V 1s",
            issue_year = 1924,
            issue_date = "1924-01-01",
            issue_date_num = 19240101L,
            face_value = "1/-",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "colnect",
            data_source_item_id = "c1s",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_c1s", image_data = byteArrayOf(1, 1, 1))
        queries.insertReferenceItemImage(
            id = "rel_c1s",
            reference_item_id = "stamp_cart_1s",
            image_hash = "hash_c1s",
            original_filename = "c1s.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_c1s",
            aspect_ratio = 200.0 / 240.0,
            phash = identicalPhash,
            dhash = identicalDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = cartouche1s,
            cartouche_dhash = topInscriptionHash,
        )

        // GB 11d: King George V (identical die artwork, but 11d tablet)
        queries.insertReferenceItem(
            id = "stamp_cart_11d",
            category_id = "stamps",
            country_id = null,
            title = "King George V 11d",
            issue_year = 1924,
            issue_date = "1924-01-01",
            issue_date_num = 19240101L,
            face_value = "11d",
            face_value_num = 11.0,
            denomination_id = null,
            data_source_id = "colnect",
            data_source_item_id = "c11d",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_c11d", image_data = byteArrayOf(2, 2, 2))
        queries.insertReferenceItemImage(
            id = "rel_c11d",
            reference_item_id = "stamp_cart_11d",
            image_hash = "hash_c11d",
            original_filename = "c11d.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_c11d",
            aspect_ratio = 200.0 / 240.0,
            phash = identicalPhash,
            dhash = identicalDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 10L,
            cartouche_phash = cartouche11d,
            cartouche_dhash = topInscriptionHash,
        )

        // 1. Query with 1s cartouche hash (pure mathematical)
        val results1s =
            searchEngine.findSimilar(
                queryPhash = identicalPhash,
                queryDhash = identicalDhash,
                queryAspectRatio = 200.0 / 240.0,
                queryCartouchePhash = cartouche1s,
                queryCartoucheDhash = topInscriptionHash,
            )

        assertEquals(2, results1s.size)
        // 1s stamp must rank #1 due to exact cartouche hash match
        assertEquals("stamp_cart_1s", results1s[0].itemId)
        assertEquals(1.0, results1s[0].cartoucheSimilarity!!, 0.001)
        assertEquals(1.0, results1s[0].similarityScore, 0.001)

        // 11d stamp ranks #2 with lower cartouche similarity score
        assertEquals("stamp_cart_11d", results1s[1].itemId)
        assertTrue(results1s[1].cartoucheSimilarity!! < 0.70)
        assertTrue(results1s[0].similarityScore > results1s[1].similarityScore)

        // 2. Inverse query with 11d cartouche hash
        val results11d =
            searchEngine.findSimilar(
                queryPhash = identicalPhash,
                queryDhash = identicalDhash,
                queryAspectRatio = 200.0 / 240.0,
                queryCartouchePhash = cartouche11d,
                queryCartoucheDhash = topInscriptionHash,
            )

        assertEquals(2, results11d.size)
        // 11d stamp must rank #1
        assertEquals("stamp_cart_11d", results11d[0].itemId)
        assertEquals(1.0, results11d[0].cartoucheSimilarity!!, 0.001)
        assertEquals(1.0, results11d[0].similarityScore, 0.001)

        // 1s stamp ranks #2
        assertEquals("stamp_cart_1s", results11d[1].itemId)
        assertTrue(results11d[1].cartoucheSimilarity!! < 0.70)
        assertTrue(results11d[0].similarityScore > results11d[1].similarityScore)
    }

    @Test
    fun testOrbCandidatePoolGating() {
        val basePhash = 0x1234567812345678L
        val baseDhash = 0x7765432177654321L
        val rng = kotlin.random.Random(99)
        val queryOrbBytes = rng.nextBytes(25 * 32)

        // Insert 30 items with increasing Hamming distances (all having matching ORB descriptors)
        for (i in 0 until 30) {
            val flippedBits = i
            var phashForI = basePhash
            for (bit in 0 until flippedBits) {
                phashForI = phashForI xor (1L shl bit)
            }

            queries.insertReferenceItem(
                id = "stamp_gating_$i",
                category_id = "stamps",
                country_id = null,
                title = "Gating Stamp $i",
                issue_year = 2000L,
                issue_date = "2000-01-01",
                issue_date_num = 20000101L,
                face_value = "10p",
                face_value_num = 0.10,
                denomination_id = null,
                data_source_id = "test",
                data_source_item_id = "gating_$i",
                details = "{}",
            )
            queries.insertImageBlob(hash = "hash_gating_$i", image_data = byteArrayOf(i.toByte()))
            queries.insertReferenceItemImage(
                id = "rel_gating_$i",
                reference_item_id = "stamp_gating_$i",
                image_hash = "hash_gating_$i",
                original_filename = "gating_$i.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            queries.insertImageIndex(
                image_hash = "hash_gating_$i",
                aspect_ratio = 1.0,
                phash = phashForI,
                dhash = baseDhash,
                color_hist = ByteArray(256),
                orb_descriptors = queryOrbBytes,
                orb_keypoint_count = 25L,
                cartouche_phash = 0L,
                cartouche_dhash = 0L,
            )
        }

        // Limit = 5 -> maxOrbCandidates = 25.
        // Return 30 items with maxDistance = 35 so all 30 qualify for candidate matches.
        val results =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.0,
                queryOrbDescriptors = queryOrbBytes,
                maxDistance = 35,
                limit = 30,
            )

        // The top 25 closest candidates should have evaluated ORB
        assertTrue(results.size >= 26)
        for (i in 0 until 25) {
            assertNotNull(results[i].orbMatches)
        }
        // Candidates beyond the 25th closest should have skipped heavy ORB calculation
        assertNull(results[25].orbMatches)
    }

    @Test
    fun testSpatialGeometricConsistencyFilter() {
        fun makePackedKeypoints(coords: List<Pair<Int, Int>>): ByteArray {
            val buf = ByteArray(coords.size * 36)
            for (i in coords.indices) {
                val offset = i * 36
                val (x, y) = coords[i]
                buf[offset] = (x and 0xFF).toByte()
                buf[offset + 1] = ((x shr 8) and 0xFF).toByte()
                buf[offset + 2] = (y and 0xFF).toByte()
                buf[offset + 3] = ((y shr 8) and 0xFF).toByte()
                for (b in 0 until 32) {
                    buf[offset + 4 + b] = (i * 17 + b).toByte()
                }
            }
            return buf
        }

        val queryCoords = (0 until 10).map { Pair(it * 30 + 50, it * 20 + 50) }
        val queryBytes = makePackedKeypoints(queryCoords)
        val queryDescriptors = searchEngine.parseOrbDescriptors(queryBytes)

        // Case 1: Geometrically consistent candidate (all keypoints translated by dx=10, dy=15)
        val coherentCoords = queryCoords.map { Pair(it.first + 10, it.second + 15) }
        val coherentBytes = makePackedKeypoints(coherentCoords)
        val coherentMatches = searchEngine.computeOrbGoodMatches(queryDescriptors, coherentBytes)
        // All 10 points share coherent translation (dx=10, dy=15)
        assertEquals(10, coherentMatches)

        // Case 2: Incoherent candidate (keypoints have same descriptors but completely random coordinates)
        val scatteredCoords = (0 until 10).map { Pair((it * 137) % 450, (it * 283) % 450) }
        val scatteredBytes = makePackedKeypoints(scatteredCoords)
        val scatteredMatches = searchEngine.computeOrbGoodMatches(queryDescriptors, scatteredBytes)
        // Spatial consensus filter rejects the scattered outliers
        assertTrue(scatteredMatches!! < 5, "Scattered keypoints should have low spatial consensus score, got $scatteredMatches")
    }

    @Test
    fun testUnevaluatedOrbCandidateCannotLeapfrogVerifiedOrbMatch() {
        val basePhash = 0x1122334455667788L
        val baseDhash = 0x7766554433221100L
        val rng = kotlin.random.Random(123)
        val queryOrbBytes = rng.nextBytes(25 * 32)

        // Make two histograms: color 0 has 1.0 similarity with query, color 1 has 0.5
        fun makeHist(offset: Int): ByteArray {
            val bytes = ByteArray(256)
            val bits = 1.0f.toBits()
            bytes[offset * 4] = (bits and 0xFF).toByte()
            bytes[offset * 4 + 1] = ((bits shr 8) and 0xFF).toByte()
            bytes[offset * 4 + 2] = ((bits shr 16) and 0xFF).toByte()
            bytes[offset * 4 + 3] = ((bits shr 24) and 0xFF).toByte()
            return bytes
        }
        val queryHist = makeHist(0)
        val highColorHist = makeHist(0) // 100% color match
        val lowColorHist = makeHist(1) // 0% color match

        // Candidate 1: Genuine item. Strong ORB match (all 25 keypoints), lower color match
        queries.insertReferenceItem(
            id = "stamp_genuine_orb",
            category_id = "stamps",
            country_id = null,
            title = "Genuine ORB Match",
            issue_year = 1940,
            issue_date = "1940-01-01",
            issue_date_num = 19400101L,
            face_value = "2d",
            face_value_num = 2.0,
            denomination_id = null,
            data_source_id = "test",
            data_source_item_id = "gen1",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_gen", image_data = byteArrayOf(1, 2, 3))
        queries.insertReferenceItemImage(
            id = "rel_gen",
            reference_item_id = "stamp_genuine_orb",
            image_hash = "hash_gen",
            original_filename = "gen.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_gen",
            aspect_ratio = 1.25,
            phash = basePhash,
            dhash = baseDhash,
            color_hist = lowColorHist,
            orb_descriptors = queryOrbBytes,
            orb_keypoint_count = 25L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // Candidate 2: Imposter item. Has high color match, but NO ORB descriptors (or not in top pool)
        // With previous 40% color weight and no ORB penalty, an imposter could leapfrog.
        queries.insertReferenceItem(
            id = "stamp_imposter_color",
            category_id = "stamps",
            country_id = null,
            title = "Imposter Color Match",
            issue_year = 1941,
            issue_date = "1941-01-01",
            issue_date_num = 19410101L,
            face_value = "2 1/2d",
            face_value_num = 2.5,
            denomination_id = null,
            data_source_id = "test",
            data_source_item_id = "imp1",
            details = "{}",
        )
        queries.insertImageBlob(hash = "hash_imp", image_data = byteArrayOf(4, 5, 6))
        queries.insertReferenceItemImage(
            id = "rel_imp",
            reference_item_id = "stamp_imposter_color",
            image_hash = "hash_imp",
            original_filename = "imp.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        // Impostor item with 2 bits difference in hash, high color match, but no ORB keypoints
        queries.insertImageIndex(
            image_hash = "hash_imp",
            aspect_ratio = 1.25,
            phash = basePhash xor 0x3L,
            dhash = baseDhash xor 0x3L,
            color_hist = highColorHist,
            orb_descriptors = null,
            orb_keypoint_count = 0L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        val results =
            searchEngine.findSimilar(
                queryPhash = basePhash,
                queryDhash = baseDhash,
                queryAspectRatio = 1.25,
                queryColorHist = queryHist,
                queryOrbDescriptors = queryOrbBytes,
            )

        assertEquals(2, results.size)
        // Genuine ORB match must rank #1 over the color-only imposter
        assertEquals("stamp_genuine_orb", results[0].itemId)
        assertEquals("stamp_imposter_color", results[1].itemId)
        assertTrue(results[0].similarityScore > results[1].similarityScore)
    }

    @Test
    fun testOrbMatchesSaturationCurve() {
        assertEquals(0.0, computeOrbSimilarity(0, hasQueryOrb = true)!!, 0.001)
        assertEquals(0.45, computeOrbSimilarity(5, hasQueryOrb = true)!!, 0.001)
        assertEquals(0.70, computeOrbSimilarity(10, hasQueryOrb = true)!!, 0.001)
        assertEquals(0.88, computeOrbSimilarity(15, hasQueryOrb = true)!!, 0.001)
        // 17 matches represents overwhelming spatial geometric match and scores >= 0.92
        val sim17 = computeOrbSimilarity(17, hasQueryOrb = true)!!
        assertTrue(sim17 >= 0.92, "17 ORB matches should score >= 0.92, got $sim17")
        assertEquals(1.0, computeOrbSimilarity(20, hasQueryOrb = true)!!, 0.001)
        assertEquals(1.0, computeOrbSimilarity(25, hasQueryOrb = true)!!, 0.001)
    }

    @Test
    fun testFourDigitYearCategorizedAsWordNotDenomination() {
        val tokens = parseTokens("1840 2D 1940")
        assertEquals(setOf("2"), tokens.values)
        assertEquals(setOf("D"), tokens.units)
        assertTrue(tokens.words.contains("1840"), "1840 should be parsed as word token, not denomination")
        assertTrue(tokens.words.contains("1940"), "1940 should be parsed as word token, not denomination")

        // Candidate has face_value 2, issue_year 1940
        val candidateTokens = parseTokens("2 1940 Centenary postage stamp")
        val textMatch = computeTextSimilarity(tokens, candidateTokens, "United Kingdom")
        assertNotNull(textMatch.similarity)
        assertEquals(0.70, textMatch.similarity!!, 0.001)
        assertTrue(textMatch.matchedSummary!!.contains("2"))
        assertTrue(textMatch.matchedSummary!!.contains("1940"))
    }

    @Test
    fun testVulgarFractionAndCompoundDenominationParsing() {
        val halfTokens = parseTokens("1½d Postage Due")
        assertTrue(halfTokens.values.contains("1-1/2") || halfTokens.values.contains("1.5"), "Values was: ${halfTokens.values}")
        assertTrue(!halfTokens.values.contains("1"), "1½ must NOT parse as isolated 1; values was: ${halfTokens.values}")

        // Pre-decimal shilling and pence notation: 2'6
        val shillingTokens = parseTokens("2'6 King George VI")
        assertTrue(shillingTokens.values.contains("2/6"), "2'6 must parse as 2/6")
        assertTrue(!shillingTokens.values.contains("2"), "2'6 must NOT parse as isolated 2")
        assertTrue(!shillingTokens.values.contains("6"), "2'6 must NOT parse as isolated 6")

        // 4-digit tokens like 8084 are parsed as words/years, never as denomination values
        val noiseTokens = parseTokens("13 3 8084")
        assertTrue(noiseTokens.values.contains("3"))
        assertTrue(noiseTokens.values.contains("13"))
        assertTrue(!noiseTokens.values.contains("8084"), "8084 must not be treated as a denomination value")

        // Query detecting "1" must conflict with candidate 1½d, not match it
        val queryTokens = parseTokens("1")
        val matchResult = computeTextSimilarity(queryTokens, halfTokens, null)
        assertEquals(0.0, matchResult.similarity, "1 vs 1½ must be a denomination conflict, not a match")
    }

    @Test
    fun testHighVisualConfidenceExemptFromOcrPenalty() {
        // High confidence visual match (composite >= 0.70), but OCR misread caused conflict (textSim = 0.0)
        val score =
            searchEngine.calculateCompositeScore(
                phashSim = 0.85,
                dhashSim = 0.85,
                arSim = 1.0,
                colorSim = 0.85,
                orbSim = 1.0,
                cartoucheSim = 0.75,
                textSim = 0.0,
            )
        // Must NOT be slashed by 30% down to ~0.60
        assertTrue(
            score >= 0.80,
            "High confidence visual match (0.85+) must not be slashed by 30% OCR penalty; got $score",
        )
    }

    @Test
    fun testColorConflictGatingPenalizesWrongColorStamps() {
        // Candidate with 0% color similarity (e.g. Red vs Violet) and 0 ORB points
        val scoreWithWrongColor =
            searchEngine.calculateCompositeScore(
                phashSim = 0.60,
                dhashSim = 0.60,
                arSim = 1.0,
                colorSim = 0.0,
                orbSim = 0.0,
                cartoucheSim = 0.60,
                textSim = null,
            )
        // Visual baseline is ~0.50-0.55; with color conflict gate (0.65x) it must drop <= 0.38
        assertTrue(
            scoreWithWrongColor <= 0.38,
            "0% color match with 0 ORB matches must be penalized by color gate; got $scoreWithWrongColor",
        )
    }

    @Test
    fun testDeduplicatesMultipleImagesForSameItem() {
        val queryPhash = 0x5555555555555555L
        val queryDhash = 0x3333333333333333L

        queries.insertReferenceItem(
            id = "stamp_multi_img",
            category_id = "stamps",
            country_id = null,
            title = "Multi Image Stamp",
            issue_year = 1948,
            issue_date = "1948-04-26",
            issue_date_num = 19480426L,
            face_value = "2 1/2d",
            face_value_num = 2.5,
            denomination_id = null,
            data_source_id = "colnect",
            data_source_item_id = "multi_1",
            details = "{}",
        )

        // Image 1: High similarity (identical phash)
        queries.insertImageBlob(hash = "hash_img_1", image_data = byteArrayOf(1, 2, 3))
        queries.insertReferenceItemImage(
            id = "rel_img_1",
            reference_item_id = "stamp_multi_img",
            image_hash = "hash_img_1",
            original_filename = "front1.jpg",
            caption = null,
            is_primary = 1L,
            is_alt_image = 0L,
            sort_order = 0L,
        )
        queries.insertImageIndex(
            image_hash = "hash_img_1",
            aspect_ratio = 1.0,
            phash = queryPhash,
            dhash = queryDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 0L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        // Image 2: Moderate similarity (distance = 4)
        val image2Phash = queryPhash xor 0x000000000000000FL
        queries.insertImageBlob(hash = "hash_img_2", image_data = byteArrayOf(4, 5, 6))
        queries.insertReferenceItemImage(
            id = "rel_img_2",
            reference_item_id = "stamp_multi_img",
            image_hash = "hash_img_2",
            original_filename = "front2.jpg",
            caption = null,
            is_primary = 0L,
            is_alt_image = 1L,
            sort_order = 1L,
        )
        queries.insertImageIndex(
            image_hash = "hash_img_2",
            aspect_ratio = 1.0,
            phash = image2Phash,
            dhash = queryDhash,
            color_hist = ByteArray(256),
            orb_descriptors = null,
            orb_keypoint_count = 0L,
            cartouche_phash = 0L,
            cartouche_dhash = 0L,
        )

        val results =
            searchEngine.findSimilar(
                queryPhash = queryPhash,
                queryDhash = queryDhash,
            )

        assertEquals(1, results.size, "Must return exactly 1 result for the item, not duplicate per image")
        assertEquals("stamp_multi_img", results[0].itemId)
        assertEquals("hash_img_1", results[0].imageHash, "Must select the highest-scoring image")
    }

    @Test
    fun testPerpendicularOrientationMatchWithMultipleCandidates() {
        // Candidate 0: 0, 1 (rot 90), 2 (rot 180), 3 (rot 270)
        assertTrue(searchEngine.isPerpendicularOrientationMatch(8, 1, 1.5))
        assertTrue(searchEngine.isPerpendicularOrientationMatch(8, 3, 1.5))
        kotlin.test.assertFalse(searchEngine.isPerpendicularOrientationMatch(8, 0, 1.5))
        kotlin.test.assertFalse(searchEngine.isPerpendicularOrientationMatch(8, 2, 1.5))

        // Candidate 1 (offset by 4): 4, 5 (rot 90), 6 (rot 180), 7 (rot 270)
        assertTrue(searchEngine.isPerpendicularOrientationMatch(8, 5, 1.5), "Index 5 (candidate 1, rot 90) must be perpendicular")
        assertTrue(searchEngine.isPerpendicularOrientationMatch(8, 7, 1.5), "Index 7 (candidate 1, rot 270) must be perpendicular")
        kotlin.test.assertFalse(searchEngine.isPerpendicularOrientationMatch(8, 4, 1.5))
        kotlin.test.assertFalse(searchEngine.isPerpendicularOrientationMatch(8, 6, 1.5))
    }

    @Test
    fun testCalculateCompositeScoreStrongVisualPreservesScoreAgainstTextNoise() {
        // A candidate with strong visual confirmation should not be severely degraded when text is noisy / unread
        val strongScoreWithNoText =
            searchEngine.calculateCompositeScore(
                phashSim = 0.85,
                dhashSim = 0.85,
                arSim = 0.90,
                colorSim = 0.95,
                textSim = null,
            )
        val strongScoreWithConflictingText =
            searchEngine.calculateCompositeScore(
                phashSim = 0.85,
                dhashSim = 0.85,
                arSim = 0.90,
                colorSim = 0.95,
                textSim = 0.0,
            )
        assertEquals(
            strongScoreWithNoText,
            strongScoreWithConflictingText,
            0.001,
            "Strong visual confirmation must preserve score when text is noisy",
        )
    }
}
