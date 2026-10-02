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
)

/**
 * Visual search query and results payload.
 *
 * @property queryImageBase64 Data URI string of the query thumbnail image.
 * @property queryPhash 64-bit DCT perceptual hash.
 * @property queryDhash 64-bit gradient difference hash.
 * @property matches Ranked list of visual match candidates.
 * @property queryAspectRatio Width-to-height ratio of the query image if available.
 */
data class VisualSearchPayload(
    val queryImageBase64: String?,
    val queryPhash: Long,
    val queryDhash: Long,
    val matches: List<VisualMatchResult> = emptyList(),
    val queryAspectRatio: Double? = null,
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
     * @param maxDistance Maximum allowed combined or average Hamming distance (default 26).
     * @param limit Maximum number of candidate matches to return (default 25).
     * @return Ranked list of matching items sorted by highest similarity score first.
     */
    fun findSimilar(
        queryPhash: Long,
        queryDhash: Long,
        queryAspectRatio: Double? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        return findSimilar(listOf(queryPhash), listOf(queryDhash), queryAspectRatio, maxDistance, limit)
    }

    /**
     * Finds catalog items matching across multiple query hashes (e.g. multi-orientation rotations and cropped candidates).
     *
     * @param queryPhashes Collection of 64-bit DCT pHashes to test (evaluating closest distance).
     * @param queryDhashes Collection of 64-bit gradient dHashes to test (evaluating closest distance).
     * @param queryAspectRatio Width-to-height ratio of the query image.
     * @param maxDistance Maximum allowed combined or average Hamming distance (default 26, ~60% cutoff).
     * @param limit Maximum number of candidate matches to return (default 25).
     * @return Ranked list of matching items sorted by highest similarity score first.
     */
    fun findSimilar(
        queryPhashes: List<Long>,
        queryDhashes: List<Long>,
        queryAspectRatio: Double? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        val entries = queries.getAllImageIndexEntries().executeAsList()
        if (entries.isEmpty() || queryPhashes.isEmpty() || queryDhashes.isEmpty()) return emptyList()

        // Fast Hamming distance evaluation using single-cycle POPCNT countOneBits()
        val candidateMatches = mutableListOf<ScoredEntry>()
        for (entry in entries) {
            val pDist = queryPhashes.minOf { (entry.phash xor it).countOneBits() }
            val dDist = queryDhashes.minOf { (entry.dhash xor it).countOneBits() }
            val avgDist = (pDist + dDist) / 2.0

            if (avgDist <= maxDistance) {
                // Calculate normalized similarity score in [0.0, 1.0]
                val phashSim = 1.0 - (pDist.toDouble() / 64.0)
                val dhashSim = 1.0 - (dDist.toDouble() / 64.0)

                val compositeScore =
                    if (queryAspectRatio != null && queryAspectRatio > 0.0 && entry.aspect_ratio > 0.0) {
                        val aspectDiff = abs(queryAspectRatio - entry.aspect_ratio) / maxOf(queryAspectRatio, entry.aspect_ratio)
                        val arSim = maxOf(0.0, 1.0 - (aspectDiff * 2.0))
                        (phashSim * 0.50) + (dhashSim * 0.30) + (arSim * 0.20)
                    } else {
                        (phashSim * 0.60) + (dhashSim * 0.40)
                    }

                candidateMatches.add(
                    ScoredEntry(
                        imageHash = entry.image_hash,
                        similarityScore = compositeScore,
                        phashDistance = pDist,
                        dhashDistance = dDist,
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
    )
}
