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

import org.edranor.omnix.database.OmnixDatabase
import kotlin.math.abs

/**
 * Result model representing a visual similarity match between a query image and a catalog item.
 *
 * @property itemId Reference item ID in the catalog.
 * @property imageHash Hash identifier of the matching image.
 * @property title Item title / description.
 * @property catalogCode Catalog identification code (e.g. Scott, Stanley Gibbons, Michel).
 * @property issueYear Year of issue if available.
 * @property countryName Issuing country name.
 * @property primaryImagePath URI path to the item's primary thumbnail.
 * @property similarityScore Composite visual match confidence score between 0.0 and 1.0 (higher is better).
 * @property phashDistance Hamming distance between DCT perceptual hashes (0 to 64).
 * @property dhashDistance Hamming distance between gradient difference hashes (0 to 64).
 * @property colorSimilarity Cosine similarity of 3D HSV color histograms between 0.0 and 1.0.
 * @property orbMatches Number of verified ORB keypoint correspondences using Lowe's ratio test.
 */
data class VisualMatchResult(
    val itemId: String,
    val imageHash: String,
    val title: String,
    val catalogCode: String?,
    val issueYear: Long?,
    val countryName: String?,
    val primaryImagePath: String?,
    val similarityScore: Double,
    val phashDistance: Int,
    val dhashDistance: Int,
    val colorSimilarity: Double? = null,
    val orbMatches: Int? = null,
)

/**
 * Visual search query and results payload.
 *
 * @property queryImageBase64 Data URI string of the query thumbnail image.
 * @property queryPhash 64-bit DCT perceptual hash.
 * @property queryDhash 64-bit gradient difference hash.
 * @property matches Ranked list of visual match candidates.
 * @property queryAspectRatio Width-to-height ratio of the query image if available.
 * @property queryColorHistBase64 Base64-encoded HSV color histogram of the query image if available.
 * @property queryOrbDescriptorsBase64 Base64-encoded ORB descriptors of the query image if available.
 */
data class VisualSearchPayload(
    val queryImageBase64: String?,
    val queryPhash: Long,
    val queryDhash: Long,
    val matches: List<VisualMatchResult> = emptyList(),
    val queryAspectRatio: Double? = null,
    val queryColorHistBase64: String? = null,
    val queryOrbDescriptorsBase64: String? = null,
)

/**
 * Pure Kotlin visual search engine performing sub-millisecond Hamming distance matching
 * over precomputed 64-bit perceptual image hashes.
 */
class ImageSimilaritySearchEngine(
    private val database: OmnixDatabase,
) {
    private val queries = database.collectiblesQueries

    /**
     * Finds catalog items matching the given 64-bit perceptual hashes.
     *
     * @param queryPhash 64-bit signed integer representing DCT pHash.
     * @param queryDhash 64-bit signed integer representing gradient dHash.
     * @param queryAspectRatio Width-to-height ratio of the query image.
     * @param queryColorHist 256-byte normalized 3D HSV color histogram of query image.
     * @param queryOrbDescriptors Raw 32-byte binary ORB descriptors of the query image.
     * @param maxDistance Maximum allowed combined or average Hamming distance (default 26).
     * @param limit Maximum number of candidate matches to return (default 25).
     * @return Ranked list of matching items sorted by highest similarity score first.
     */
    fun findSimilar(
        queryPhash: Long,
        queryDhash: Long,
        queryAspectRatio: Double? = null,
        queryColorHist: ByteArray? = null,
        queryOrbDescriptors: ByteArray? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        return findSimilar(
            listOf(queryPhash),
            listOf(queryDhash),
            queryAspectRatio,
            queryColorHist,
            queryOrbDescriptors,
            maxDistance,
            limit,
        )
    }

    /**
     * Finds catalog items matching across multiple query hashes (e.g. multi-orientation rotations and cropped candidates).
     *
     * @param queryPhashes Collection of 64-bit DCT pHashes to test (evaluating closest distance).
     * @param queryDhashes Collection of 64-bit gradient dHashes to test (evaluating closest distance).
     * @param queryAspectRatio Width-to-height ratio of the query image.
     * @param queryColorHist 256-byte normalized 3D HSV color histogram of query image.
     * @param queryOrbDescriptors Raw 32-byte binary ORB descriptors of the query image.
     * @param maxDistance Maximum allowed combined or average Hamming distance (default 26, ~60% cutoff).
     * @param limit Maximum number of candidate matches to return (default 25).
     * @return Ranked list of matching items sorted by highest similarity score first.
     */
    fun findSimilar(
        queryPhashes: List<Long>,
        queryDhashes: List<Long>,
        queryAspectRatio: Double? = null,
        queryColorHist: ByteArray? = null,
        queryOrbDescriptors: ByteArray? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        val entries = queries.getAllImageIndexEntries().executeAsList()
        if (entries.isEmpty() || queryPhashes.isEmpty() || queryDhashes.isEmpty()) return emptyList()

        val queryFloats = decodeColorHistogram(queryColorHist)
        val queryOrb = parseOrbDescriptors(queryOrbDescriptors)

        // Fast Hamming distance evaluation using single-cycle POPCNT countOneBits()
        val candidateMatches = mutableListOf<ScoredEntry>()
        for (entry in entries) {
            val pDistMinIndex =
                queryPhashes.indices.minByOrNull { (entry.phash xor queryPhashes[it]).countOneBits() } ?: 0
            val pDist = (entry.phash xor queryPhashes[pDistMinIndex]).countOneBits()
            val dDist = queryDhashes.minOf { (entry.dhash xor it).countOneBits() }
            val avgDist = (pDist + dDist) / 2.0

            if (avgDist <= maxDistance) {
                val effectiveQueryAr =
                    if (isPerpendicularOrientationMatch(queryPhashes.size, pDistMinIndex, queryAspectRatio)) {
                        1.0 / queryAspectRatio!!
                    } else {
                        queryAspectRatio
                    }
                val phashSim = 1.0 - (pDist.toDouble() / 64.0)
                val dhashSim = 1.0 - (dDist.toDouble() / 64.0)
                val arSim = computeAspectRatioSimilarity(effectiveQueryAr, entry.aspect_ratio)
                val colorSim = computeColorSimilarity(queryFloats, entry.color_hist)
                val orbMatches = computeOrbGoodMatches(queryOrb, entry.orb_descriptors)
                val orbSim = orbMatches?.let { (it.toDouble() / 25.0).coerceIn(0.0, 1.0) }
                val compositeScore = calculateCompositeScore(phashSim, dhashSim, arSim, colorSim, orbSim)

                candidateMatches.add(
                    ScoredEntry(
                        imageHash = entry.image_hash,
                        similarityScore = compositeScore,
                        phashDistance = pDist,
                        dhashDistance = dDist,
                        colorSimilarity = colorSim,
                        orbMatches = orbMatches,
                    ),
                )
            }
        }

        if (candidateMatches.isEmpty()) return emptyList()

        // Sort descending by similarity score, take top candidates
        val topCandidates =
            candidateMatches
                .sortedByDescending { it.similarityScore }
                .take(limit)

        // Resolve item metadata from reference_item_view
        val imageHashes = topCandidates.map { it.imageHash }
        val itemDetails = queries.getItemsForImageHashes(imageHashes).executeAsList()
        val detailsByHash = itemDetails.associateBy { it.image_hash }

        val results = mutableListOf<VisualMatchResult>()
        for (candidate in topCandidates) {
            val detail = detailsByHash[candidate.imageHash] ?: continue
            results.add(
                VisualMatchResult(
                    itemId = detail.id,
                    imageHash = candidate.imageHash,
                    title = detail.title,
                    catalogCode = detail.catalog_code,
                    issueYear = detail.issue_year,
                    countryName = detail.country_name,
                    primaryImagePath = detail.primary_image_path,
                    similarityScore = candidate.similarityScore,
                    phashDistance = candidate.phashDistance,
                    dhashDistance = candidate.dhashDistance,
                    colorSimilarity = candidate.colorSimilarity,
                    orbMatches = candidate.orbMatches,
                ),
            )
        }

        return results
    }

    private data class ScoredEntry(
        val imageHash: String,
        val similarityScore: Double,
        val phashDistance: Int,
        val dhashDistance: Int,
        val colorSimilarity: Double? = null,
        val orbMatches: Int? = null,
    )

    private data class OrbDescriptor(
        val l0: Long,
        val l1: Long,
        val l2: Long,
        val l3: Long,
    )

    private fun parseOrbDescriptors(bytes: ByteArray?): List<OrbDescriptor>? {
        if (bytes == null || bytes.size < 32) return null
        val count = bytes.size / 32
        val list = ArrayList<OrbDescriptor>(count)
        for (i in 0 until count) {
            val offset = i * 32
            list.add(
                OrbDescriptor(
                    readLongLe(bytes, offset),
                    readLongLe(bytes, offset + 8),
                    readLongLe(bytes, offset + 16),
                    readLongLe(bytes, offset + 24),
                ),
            )
        }
        return list
    }

    private fun readLongLe(
        bytes: ByteArray,
        offset: Int,
    ): Long {
        var result = 0L
        for (i in 0 until 8) {
            result = result or ((bytes[offset + i].toLong() and 0xFFL) shl (i * 8))
        }
        return result
    }

    private fun computeOrbGoodMatches(
        queryDescriptors: List<OrbDescriptor>?,
        candidateBytes: ByteArray?,
    ): Int? {
        if (queryDescriptors.isNullOrEmpty() || candidateBytes == null || candidateBytes.size < 32) {
            return null
        }
        val candidateDescriptors = parseOrbDescriptors(candidateBytes)
        if (candidateDescriptors.isNullOrEmpty() || candidateDescriptors.size < 2) {
            return null
        }

        var goodMatches = 0
        for (q in queryDescriptors) {
            var bestDist = Int.MAX_VALUE
            var secondBestDist = Int.MAX_VALUE

            for (c in candidateDescriptors) {
                val dist =
                    (q.l0 xor c.l0).countOneBits() +
                        (q.l1 xor c.l1).countOneBits() +
                        (q.l2 xor c.l2).countOneBits() +
                        (q.l3 xor c.l3).countOneBits()

                if (dist < bestDist) {
                    secondBestDist = bestDist
                    bestDist = dist
                } else if (dist < secondBestDist) {
                    secondBestDist = dist
                }
            }

            // Lowe's ratio test: distance < 50 bits and distinct from second nearest neighbor
            if (bestDist < 50 && (bestDist.toDouble() < 0.75 * secondBestDist.toDouble())) {
                goodMatches++
            }
        }
        return goodMatches
    }

    private fun decodeColorHistogram(bytes: ByteArray?): FloatArray? {
        if (bytes == null || bytes.size < 256) return null
        return FloatArray(64) { i ->
            val offset = i * 4
            val bits =
                (bytes[offset].toInt() and 0xFF) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 3].toInt() and 0xFF) shl 24)
            Float.fromBits(bits)
        }
    }

    private fun computeColorSimilarity(
        queryFloats: FloatArray?,
        dbBytes: ByteArray,
    ): Double? {
        if (queryFloats == null || dbBytes.size < 256) return null
        var dot = 0.0
        for (i in 0 until 64) {
            val offset = i * 4
            val dbBits =
                (dbBytes[offset].toInt() and 0xFF) or
                    ((dbBytes[offset + 1].toInt() and 0xFF) shl 8) or
                    ((dbBytes[offset + 2].toInt() and 0xFF) shl 16) or
                    ((dbBytes[offset + 3].toInt() and 0xFF) shl 24)
            dot += queryFloats[i] * Float.fromBits(dbBits)
        }
        return dot.coerceIn(0.0, 1.0)
    }

    private fun isPerpendicularOrientationMatch(
        queryPhashCount: Int,
        matchedOrientationIndex: Int,
        aspectRatio: Double?,
    ): Boolean {
        if (queryPhashCount < 4 || aspectRatio == null || aspectRatio <= 0.0) return false
        return matchedOrientationIndex == 1 || matchedOrientationIndex == 3
    }

    private fun computeAspectRatioSimilarity(
        queryAspectRatio: Double?,
        entryAspectRatio: Double,
    ): Double? {
        if (queryAspectRatio == null || queryAspectRatio <= 0.0 || entryAspectRatio <= 0.0) return null
        val aspectDiff = abs(queryAspectRatio - entryAspectRatio) / maxOf(queryAspectRatio, entryAspectRatio)
        return maxOf(0.0, 1.0 - (aspectDiff * 2.0))
    }

    private fun calculateCompositeScore(
        phashSim: Double,
        dhashSim: Double,
        arSim: Double?,
        colorSim: Double?,
        orbSim: Double? = null,
    ): Double =
        when {
            arSim != null && colorSim != null && orbSim != null ->
                (phashSim * 0.35) + (dhashSim * 0.20) + (arSim * 0.15) + (colorSim * 0.15) + (orbSim * 0.15)
            arSim != null && colorSim != null ->
                (phashSim * 0.40) + (dhashSim * 0.25) + (arSim * 0.15) + (colorSim * 0.20)
            arSim != null && orbSim != null ->
                (phashSim * 0.45) + (dhashSim * 0.25) + (arSim * 0.15) + (orbSim * 0.15)
            colorSim != null && orbSim != null ->
                (phashSim * 0.45) + (dhashSim * 0.25) + (colorSim * 0.15) + (orbSim * 0.15)
            arSim != null ->
                (phashSim * 0.50) + (dhashSim * 0.30) + (arSim * 0.20)
            colorSim != null ->
                (phashSim * 0.50) + (dhashSim * 0.25) + (colorSim * 0.25)
            orbSim != null ->
                (phashSim * 0.55) + (dhashSim * 0.30) + (orbSim * 0.15)
            else ->
                (phashSim * 0.60) + (dhashSim * 0.40)
        }
}
