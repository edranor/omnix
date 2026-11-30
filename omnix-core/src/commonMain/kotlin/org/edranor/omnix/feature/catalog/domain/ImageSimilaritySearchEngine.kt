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

import org.edranor.omnix.database.GetAllImageIndexEntries
import org.edranor.omnix.database.GetItemsForImageHashes
import org.edranor.omnix.database.OmnixDatabase
import kotlin.math.abs

/** Normalized word, number, and year tokens extracted from OCR/catalog text. */
data class TextTokens(
    val values: Set<String>,
    val units: Set<String>,
    val words: Set<String>,
)

/** Detailed text similarity scoring breakdown for visual search ranking. */
data class TextMatchInfo(
    val similarity: Double?,
    val matchedSummary: String?,
)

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
 * @property cartoucheSimilarity Sub-hash similarity of denomination / cartouche and margin inscriptions between 0.0 and 1.0.
 * @property textSimilarity Normalized text match confidence score between 0.0 and 1.0.
 * @property matchedText Summary of matched text tokens.
 */
data class VisualMatchResult(
    val itemId: String,
    val imageHash: String,
    val title: String? = null,
    val catalogCode: String?,
    val issueYear: Long?,
    val countryName: String?,
    val primaryImagePath: String?,
    val similarityScore: Double,
    val phashDistance: Int,
    val dhashDistance: Int,
    val colorSimilarity: Double? = null,
    val orbMatches: Int? = null,
    val cartoucheSimilarity: Double? = null,
    val textSimilarity: Double? = null,
    val matchedText: String? = null,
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
 * @property queryCartouchePhash 64-bit cartouche / denomination tablet hash if available.
 * @property queryCartoucheDhash 64-bit top margin / country inscription hash if available.
 * @property queryText Detected OCR text / denomination tokens from query image.
 */
data class VisualSearchPayload(
    val queryImageBase64: String?,
    val queryPhash: Long,
    val queryDhash: Long,
    val matches: List<VisualMatchResult> = emptyList(),
    val queryAspectRatio: Double? = null,
    val queryColorHistBase64: String? = null,
    val queryOrbDescriptorsBase64: String? = null,
    val queryCartouchePhash: Long? = null,
    val queryCartoucheDhash: Long? = null,
    val queryText: String? = null,
    val queryPhashes: List<Long>? = null,
    val queryDhashes: List<Long>? = null,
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
     * @param queryCartouchePhash 64-bit cartouche / value tablet hash from query image.
     * @param queryCartoucheDhash 64-bit top margin inscription hash from query image.
     * @param queryText Detected OCR text tokens from query image.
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
        queryCartouchePhash: Long? = null,
        queryCartoucheDhash: Long? = null,
        queryText: String? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        return findSimilar(
            listOf(queryPhash),
            listOf(queryDhash),
            queryAspectRatio,
            queryColorHist,
            queryOrbDescriptors,
            queryCartouchePhash,
            queryCartoucheDhash,
            queryText,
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
     * @param queryCartouchePhash 64-bit cartouche / value tablet hash from query image.
     * @param queryCartoucheDhash 64-bit top margin inscription hash from query image.
     * @param queryText Detected OCR text tokens from query image.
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
        queryCartouchePhash: Long? = null,
        queryCartoucheDhash: Long? = null,
        queryText: String? = null,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): List<VisualMatchResult> {
        val entries = queries.getAllImageIndexEntries().executeAsList()
        if (entries.isEmpty() || queryPhashes.isEmpty() || queryDhashes.isEmpty()) return emptyList()

        val queryFloats = decodeColorHistogram(queryColorHist)
        val queryOrb = parseOrbDescriptors(queryOrbDescriptors)
        val queryTokens = parseTokens(queryText)

        val prioritizedEntries = filterCloseCandidates(entries, queryPhashes, queryDhashes, maxDistance)
        if (prioritizedEntries.isEmpty()) return emptyList()

        val candidateHashes = prioritizedEntries.map { it.entry.image_hash }.distinct()
        val itemDetails = queries.getItemsForImageHashes(candidateHashes).executeAsList()
        val detailsByHash = itemDetails.associateBy { it.image_hash }

        val maxOrbCandidates = 25
        val candidateMatches = mutableListOf<ScoredEntry>()
        for ((idx, candidate) in prioritizedEntries.withIndex()) {
            val detail = detailsByHash[candidate.entry.image_hash] ?: continue
            val orbToUse = if (idx < maxOrbCandidates) queryOrb else null
            candidateMatches.add(
                scoreCandidate(
                    candidate = candidate,
                    detail = detail,
                    queryPhashCount = queryPhashes.size,
                    queryAspectRatio = queryAspectRatio,
                    queryFloats = queryFloats,
                    queryOrb = orbToUse,
                    queryTokens = queryTokens,
                    queryCartouchePhash = queryCartouchePhash,
                    queryCartoucheDhash = queryCartoucheDhash,
                ),
            )
        }

        if (candidateMatches.isEmpty()) return emptyList()

        return candidateMatches
            .sortedByDescending { it.similarityScore }
            .distinctBy { it.detail.id }
            .take(limit)
            .map { match ->
                VisualMatchResult(
                    itemId = match.detail.id,
                    imageHash = match.imageHash,
                    title = match.detail.title,
                    catalogCode = match.detail.catalog_code,
                    issueYear = match.detail.issue_year,
                    countryName = match.detail.country_name,
                    primaryImagePath = match.detail.primary_image_path,
                    similarityScore = match.similarityScore,
                    phashDistance = match.phashDistance,
                    dhashDistance = match.dhashDistance,
                    colorSimilarity = match.colorSimilarity,
                    orbMatches = match.orbMatches,
                    cartoucheSimilarity = match.cartoucheSimilarity,
                    textSimilarity = match.textSimilarity,
                    matchedText = match.matchedText,
                )
            }
    }

    private data class CloseCandidate(
        val entry: GetAllImageIndexEntries,
        val pDistMinIndex: Int,
        val pDist: Int,
        val dDist: Int,
    )

    private data class ScoredEntry(
        val detail: GetItemsForImageHashes,
        val imageHash: String,
        val similarityScore: Double,
        val phashDistance: Int,
        val dhashDistance: Int,
        val colorSimilarity: Double? = null,
        val orbMatches: Int? = null,
        val cartoucheSimilarity: Double? = null,
        val textSimilarity: Double? = null,
        val matchedText: String? = null,
    )

    private fun filterCloseCandidates(
        entries: List<GetAllImageIndexEntries>,
        queryPhashes: List<Long>,
        queryDhashes: List<Long>,
        maxDistance: Int,
    ): List<CloseCandidate> {
        val closeEntries = mutableListOf<CloseCandidate>()
        for (entry in entries) {
            val pDistMinIndex =
                queryPhashes.indices.minByOrNull { (entry.phash xor queryPhashes[it]).countOneBits() } ?: 0
            val pDist = (entry.phash xor queryPhashes[pDistMinIndex]).countOneBits()
            val dDist = queryDhashes.minOf { (entry.dhash xor it).countOneBits() }
            val avgDist = (pDist + dDist) / 2.0

            if (avgDist <= maxDistance) {
                closeEntries.add(CloseCandidate(entry, pDistMinIndex, pDist, dDist))
            }
        }
        val sorted = closeEntries.sortedBy { it.pDist + it.dDist }
        return if (sorted.size > 50) {
            sorted.take(50)
        } else {
            sorted
        }
    }

    private fun scoreCandidate(
        candidate: CloseCandidate,
        detail: GetItemsForImageHashes,
        queryPhashCount: Int,
        queryAspectRatio: Double?,
        queryFloats: FloatArray?,
        queryOrb: List<OrbDescriptor>?,
        queryTokens: TextTokens,
        queryCartouchePhash: Long?,
        queryCartoucheDhash: Long?,
    ): ScoredEntry {
        val entry = candidate.entry
        val effectiveQueryAr =
            if (isPerpendicularOrientationMatch(queryPhashCount, candidate.pDistMinIndex, queryAspectRatio)) {
                1.0 / queryAspectRatio!!
            } else {
                queryAspectRatio
            }
        val phashSim = 1.0 - (candidate.pDist.toDouble() / 64.0)
        val dhashSim = 1.0 - (candidate.dDist.toDouble() / 64.0)
        val arSim = computeAspectRatioSimilarity(effectiveQueryAr, entry.aspect_ratio)
        val colorSim = computeColorSimilarity(queryFloats, entry.color_hist)
        val orbMatches = computeOrbGoodMatches(queryOrb, entry.orb_descriptors)
        val orbSim = computeOrbSimilarity(orbMatches, queryOrb != null)

        val cartoucheSim =
            computeCartoucheSimilarity(
                queryCartouchePhash = queryCartouchePhash,
                queryCartoucheDhash = queryCartoucheDhash,
                entryCartouchePhash = entry.cartouche_phash,
                entryCartoucheDhash = entry.cartouche_dhash,
            )

        val candidateText =
            buildString {
                if (!detail.face_value.isNullOrBlank()) append(detail.face_value).append(" ")
                if (!detail.denomination_name.isNullOrBlank()) append(detail.denomination_name).append(" ")
                if (detail.issue_year != null) append(detail.issue_year).append(" ")
                if (!detail.title.isNullOrBlank()) append(detail.title).append(" ")
            }
        val candidateTokens = parseTokens(candidateText)
        val textMatch = computeTextSimilarity(queryTokens, candidateTokens, detail.country_name)

        val compositeScore =
            calculateCompositeScore(
                phashSim = phashSim,
                dhashSim = dhashSim,
                arSim = arSim,
                colorSim = colorSim,
                orbSim = orbSim,
                cartoucheSim = cartoucheSim,
                textSim = textMatch.similarity,
            )

        return ScoredEntry(
            detail = detail,
            imageHash = entry.image_hash,
            similarityScore = compositeScore,
            phashDistance = candidate.pDist,
            dhashDistance = candidate.dDist,
            colorSimilarity = colorSim,
            orbMatches = orbMatches,
            cartoucheSimilarity = cartoucheSim,
            textSimilarity = textMatch.similarity,
            matchedText = textMatch.matchedSummary,
        )
    }

    /** 256-bit ORB keypoint descriptor represented as four 64-bit words. */
    data class OrbDescriptor(
        val l0: Long,
        val l1: Long,
        val l2: Long,
        val l3: Long,
        val x: Int = 0,
        val y: Int = 0,
        val hasCoords: Boolean = false,
    )

    /** Parses packed 32-byte binary ORB descriptors into [OrbDescriptor] instances. */
    fun parseOrbDescriptors(bytes: ByteArray?): List<OrbDescriptor>? {
        if (bytes == null || bytes.size < 32) return null
        val is36 = (bytes.size % 36 == 0)
        val stride = if (is36) 36 else 32
        val count = bytes.size / stride
        val list = ArrayList<OrbDescriptor>(count)
        for (i in 0 until count) {
            val offset = i * stride
            val x: Int
            val y: Int
            val desOffset: Int
            val hasCoords: Boolean
            if (is36) {
                x = (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
                y = (bytes[offset + 2].toInt() and 0xFF) or ((bytes[offset + 3].toInt() and 0xFF) shl 8)
                desOffset = offset + 4
                hasCoords = true
            } else {
                x = 0
                y = 0
                desOffset = offset
                hasCoords = false
            }
            list.add(
                OrbDescriptor(
                    l0 = readLongLe(bytes, desOffset),
                    l1 = readLongLe(bytes, desOffset + 8),
                    l2 = readLongLe(bytes, desOffset + 16),
                    l3 = readLongLe(bytes, desOffset + 24),
                    x = x,
                    y = y,
                    hasCoords = hasCoords,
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

    private data class MatchRecord(val dx: Int, val dy: Int, val hasCoords: Boolean)

    private fun findBestDescriptorMatch(
        q: OrbDescriptor,
        candidateDescriptors: List<OrbDescriptor>,
    ): OrbDescriptor? {
        var bestDist = Int.MAX_VALUE
        var secondBestDist = Int.MAX_VALUE
        var bestC: OrbDescriptor? = null

        for (c in candidateDescriptors) {
            val dist =
                (q.l0 xor c.l0).countOneBits() +
                    (q.l1 xor c.l1).countOneBits() +
                    (q.l2 xor c.l2).countOneBits() +
                    (q.l3 xor c.l3).countOneBits()

            if (dist < bestDist) {
                secondBestDist = bestDist
                bestDist = dist
                bestC = c
            } else if (dist < secondBestDist) {
                secondBestDist = dist
            }
        }

        return if (bestDist < 50 && (bestDist.toDouble() < 0.75 * secondBestDist.toDouble())) {
            bestC
        } else {
            null
        }
    }

    private fun findMaxSpatialInliers(withCoords: List<MatchRecord>): Int {
        var maxInliers = 0
        for (m1 in withCoords) {
            var inliers = 0
            for (m2 in withCoords) {
                if (abs(m1.dx - m2.dx) <= 35 && abs(m1.dy - m2.dy) <= 35) {
                    inliers++
                }
            }
            if (inliers > maxInliers) {
                maxInliers = inliers
            }
        }
        return maxInliers
    }

    /** Counts Lowe ratio-test good ORB descriptor matches between query and candidate bytes. */
    fun computeOrbGoodMatches(
        queryDescriptors: List<OrbDescriptor>?,
        candidateBytes: ByteArray?,
        maxMatches: Int = 25,
    ): Int? {
        if (queryDescriptors.isNullOrEmpty() || candidateBytes == null || candidateBytes.size < 32) {
            return null
        }
        val candidateDescriptors = parseOrbDescriptors(candidateBytes)
        if (candidateDescriptors.isNullOrEmpty() || candidateDescriptors.size < 2) {
            return null
        }

        val matches = mutableListOf<MatchRecord>()
        for (q in queryDescriptors) {
            val bestC = findBestDescriptorMatch(q, candidateDescriptors) ?: continue
            val hasCoords = q.hasCoords && bestC.hasCoords
            matches.add(MatchRecord(bestC.x - q.x, bestC.y - q.y, hasCoords))
            if (matches.size >= maxMatches * 2) {
                break
            }
        }

        if (matches.isEmpty()) return 0

        val withCoords = matches.filter { it.hasCoords }
        if (withCoords.size >= 4) {
            return minOf(findMaxSpatialInliers(withCoords), maxMatches)
        }

        return minOf(matches.size, maxMatches)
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

    /** Returns true when a multi-orientation match corresponds to a 90/270-degree rotation. */
    fun isPerpendicularOrientationMatch(
        queryPhashCount: Int,
        matchedOrientationIndex: Int,
        aspectRatio: Double?,
    ): Boolean {
        if (queryPhashCount < 4 || aspectRatio == null || aspectRatio <= 0.0) return false
        val orientation = matchedOrientationIndex % 4
        return orientation == 1 || orientation == 3
    }

    private fun computeAspectRatioSimilarity(
        queryAspectRatio: Double?,
        entryAspectRatio: Double,
    ): Double? {
        if (queryAspectRatio == null || queryAspectRatio <= 0.0 || entryAspectRatio <= 0.0) return null
        val aspectDiff = abs(queryAspectRatio - entryAspectRatio) / maxOf(queryAspectRatio, entryAspectRatio)
        return maxOf(0.0, 1.0 - (aspectDiff * 2.0))
    }

    private fun calculateVisualScore(
        phashSim: Double,
        dhashSim: Double,
        arSim: Double?,
        colorSim: Double?,
        orbSim: Double? = null,
    ): Double =
        when {
            arSim != null && colorSim != null && orbSim != null ->
                (phashSim * 0.25) + (dhashSim * 0.15) + (arSim * 0.10) + (colorSim * 0.25) + (orbSim * 0.25)
            arSim != null && colorSim != null ->
                (phashSim * 0.35) + (dhashSim * 0.25) + (arSim * 0.15) + (colorSim * 0.25)
            arSim != null && orbSim != null ->
                (phashSim * 0.40) + (dhashSim * 0.25) + (arSim * 0.15) + (orbSim * 0.20)
            colorSim != null && orbSim != null ->
                (phashSim * 0.30) + (dhashSim * 0.20) + (colorSim * 0.25) + (orbSim * 0.25)
            arSim != null ->
                (phashSim * 0.50) + (dhashSim * 0.30) + (arSim * 0.20)
            colorSim != null ->
                (phashSim * 0.45) + (dhashSim * 0.30) + (colorSim * 0.25)
            orbSim != null ->
                (phashSim * 0.50) + (dhashSim * 0.30) + (orbSim * 0.20)
            else ->
                (phashSim * 0.60) + (dhashSim * 0.40)
        }

    internal fun computeCartoucheSimilarity(
        queryCartouchePhash: Long?,
        queryCartoucheDhash: Long?,
        entryCartouchePhash: Long,
        entryCartoucheDhash: Long,
    ): Double? {
        if (queryCartouchePhash == null || queryCartouchePhash == 0L || entryCartouchePhash == 0L) {
            return null
        }
        val botDist = (entryCartouchePhash xor queryCartouchePhash).countOneBits()
        val topDist =
            if (queryCartoucheDhash != null && queryCartoucheDhash != 0L && entryCartoucheDhash != 0L) {
                (entryCartoucheDhash xor queryCartoucheDhash).countOneBits()
            } else {
                botDist
            }
        val avgDist = (botDist * 0.7) + (topDist * 0.3)
        return (1.0 - (avgDist / 64.0)).coerceIn(0.0, 1.0)
    }

    /** Combines perceptual hash, aspect ratio, color, ORB, cartouche, and text similarities. */
    fun calculateCompositeScore(
        phashSim: Double,
        dhashSim: Double,
        arSim: Double?,
        colorSim: Double?,
        orbSim: Double? = null,
        cartoucheSim: Double? = null,
        textSim: Double? = null,
    ): Double {
        val visualScore = calculateVisualScore(phashSim, dhashSim, arSim, colorSim, orbSim)
        val scoreWithCartouche =
            if (cartoucheSim != null) {
                (visualScore * 0.75) + (cartoucheSim * 0.25)
            } else {
                visualScore
            }

        // Color conflict gating: When colors starkly clash (< 20%) and there is no overriding
        // high-confidence ORB spatial feature confirmation (>= 70%), penalize the score so
        // completely wrong-colored stamps (e.g. green or red vs purple) cannot reach top results.
        val colorPenalty =
            when {
                colorSim == null || colorSim >= 0.20 -> 1.0
                orbSim != null && orbSim >= 0.70 -> 1.0
                colorSim < 0.10 -> 0.65 + (colorSim / 0.10) * 0.15
                else -> 0.80 + ((colorSim - 0.10) / 0.10) * 0.20
            }
        val gatedScore = scoreWithCartouche * colorPenalty

        val hasStrongVisualConfirmation =
            (orbSim != null && orbSim >= 0.70) ||
                (gatedScore >= 0.80 && colorSim != null && colorSim >= 0.75)

        return when {
            textSim == null -> gatedScore
            textSim >= 0.4 -> {
                val textWeight = if (gatedScore < 0.50) 0.08 else 0.15
                (gatedScore * (1.0 - textWeight) + textSim * textWeight).coerceIn(0.0, 1.0)
            }
            hasStrongVisualConfirmation -> gatedScore
            else -> (gatedScore * 0.70).coerceIn(0.0, 1.0)
        }
    }
}

private val SLASH_FRACTION_REGEX = Regex("""(\d+)/-""")
private val NUM_THEN_LETTER_REGEX = Regex("""(\d+(?:-\d+/\d+|\.\d+|/\d+)?)([a-zA-Z]+)""")
private val LETTER_THEN_NUM_REGEX = Regex("""([a-zA-Z]+)(\d+)""")
private val TOKEN_SPLIT_REGEX = Regex("""[^A-Z0-9/.\-]+""")
private val COMPOUND_FRACTION_PARSER = Regex("""^(\d+)-(\d+)/(\d+)$""")

internal val NUMBER_WORDS: Map<String, String> =
    mapOf(
        "HALF" to "1/2",
        "ONE" to "1",
        "TWO" to "2",
        "THREE" to "3",
        "FOUR" to "4",
        "FIVE" to "5",
        "SIX" to "6",
        "SEVEN" to "7",
        "EIGHT" to "8",
        "NINE" to "9",
        "TEN" to "10",
        "ELEVEN" to "11",
        "TWELVE" to "12",
        "THIRTEEN" to "13",
        "FOURTEEN" to "14",
        "FIFTEEN" to "15",
        "SIXTEEN" to "16",
        "SEVENTEEN" to "17",
        "EIGHTEEN" to "18",
        "NINETEEN" to "19",
        "TWENTY" to "20",
        "THIRTY" to "30",
        "FORTY" to "40",
        "FIFTY" to "50",
        "SIXTY" to "60",
        "SEVENTY" to "70",
        "EIGHTY" to "80",
        "NINETY" to "90",
        "HUNDRED" to "100",
    )

internal val UNIT_WORDS: Map<String, String> =
    mapOf(
        "SHILLING" to "S",
        "SHILLINGS" to "S",
        "SHIL" to "S",
        "SH" to "S",
        "S" to "S",
        "PENNY" to "D",
        "PENCE" to "D",
        "PENNIES" to "D",
        "D" to "D",
        "CENT" to "C",
        "CENTS" to "C",
        "C" to "C",
        "CT" to "C",
        "CTS" to "C",
        "POUND" to "L",
        "POUNDS" to "L",
        "DOLLAR" to "USD",
        "DOLLARS" to "USD",
        "FRANC" to "FR",
        "FRANCS" to "FR",
        "PFENNIG" to "PF",
        "MARK" to "MK",
        "MARKS" to "MK",
    )

/** Tokenizes raw OCR or catalog text into normalized [TextTokens]. */
fun parseTokens(text: String?): TextTokens {
    if (text.isNullOrBlank()) return TextTokens(emptySet(), emptySet(), emptySet())

    val cleaned =
        text
            .replace(Regex("""(\d+)½"""), "$1-1/2")
            .replace(Regex("""(\d+)¼"""), "$1-1/4")
            .replace(Regex("""(\d+)¾"""), "$1-3/4")
            .replace(Regex("""(\d+)⅓"""), "$1-1/3")
            .replace(Regex("""(\d+)⅔"""), "$1-2/3")
            .replace(Regex("""(\d+)⅛"""), "$1-1/8")
            .replace(Regex("""(\d+)⅜"""), "$1-3/8")
            .replace(Regex("""(\d+)⅝"""), "$1-5/8")
            .replace(Regex("""(\d+)⅞"""), "$1-7/8")
            .replace("½", "1/2")
            .replace("¼", "1/4")
            .replace("¾", "3/4")
            .replace("⅓", "1/3")
            .replace("⅔", "2/3")
            .replace("⅛", "1/8")
            .replace("⅜", "3/8")
            .replace("⅝", "5/8")
            .replace("⅞", "7/8")
            .replace(Regex("""(\d+)\s+(\d+/\d+)"""), "$1-$2")
            .replace(Regex("""(\d+)'(\d+)"""), "$1/$2")
            .replace(SLASH_FRACTION_REGEX, "$1 s")
            .replace(NUM_THEN_LETTER_REGEX, "$1 $2")
            .replace(LETTER_THEN_NUM_REGEX, "$1 $2")

    val rawTokens =
        cleaned.uppercase()
            .split(TOKEN_SPLIT_REGEX)
            .map { it.trim('.') }
            .filter { it.isNotBlank() }

    val values = mutableSetOf<String>()
    val units = mutableSetOf<String>()
    val words = mutableSetOf<String>()

    for (token in rawTokens) {
        val numWord = NUMBER_WORDS[token]
        if (numWord != null) {
            values.add(numWord)
            continue
        }

        val unitWord = UNIT_WORDS[token]
        if (unitWord != null) {
            units.add(unitWord)
            continue
        }

        val compoundMatch = COMPOUND_FRACTION_PARSER.matchEntire(token)
        if (compoundMatch != null) {
            val whole = compoundMatch.groupValues[1]
            val num = compoundMatch.groupValues[2].toDoubleOrNull() ?: 1.0
            val den = compoundMatch.groupValues[3].toDoubleOrNull() ?: 2.0
            val dec = whole.toDouble() + (num / den)
            values.add(token)
            values.add("$whole ${compoundMatch.groupValues[2]}/${compoundMatch.groupValues[3]}")
            values.add(if (dec % 1.0 == 0.0) dec.toInt().toString() else dec.toString())
            continue
        }

        val normalized = if (token.endsWith(".0") && token.length > 2) token.removeSuffix(".0") else token
        val intVal = normalized.toIntOrNull()
        if (normalized.length == 4 && normalized.all { it.isDigit() }) {
            words.add(normalized)
        } else if (normalized.all { it.isDigit() || it in "/.-" }) {
            // Discard multi-digit noise (barcodes, serial numbers) while keeping genuine stamp denominations
            if (intVal == null || intVal <= 500) {
                values.add(normalized)
            }
        } else if (token.length >= 3) {
            words.add(token)
        }
    }

    return TextTokens(values, units, words)
}

/** Maps raw ORB good-match count into a normalized 0..1 similarity score. */
fun computeOrbSimilarity(
    orbMatches: Int?,
    hasQueryOrb: Boolean,
): Double? {
    if (orbMatches == null) return if (hasQueryOrb) 0.0 else null
    return when {
        orbMatches >= 20 -> 1.0
        orbMatches >= 15 -> 0.88 + ((orbMatches - 15) / 5.0) * 0.12
        orbMatches >= 10 -> 0.70 + ((orbMatches - 10) / 5.0) * 0.18
        orbMatches >= 5 -> 0.45 + ((orbMatches - 5) / 5.0) * 0.25
        orbMatches > 0 -> orbMatches * 0.09
        else -> 0.0
    }.coerceIn(0.0, 1.0)
}

/** Computes text similarity between query OCR tokens and candidate catalog tokens. */
fun computeTextSimilarity(
    queryTokens: TextTokens,
    candidateTokens: TextTokens,
    candidateCountry: String? = null,
): TextMatchInfo {
    if (queryTokens.values.isEmpty() && queryTokens.units.isEmpty() && queryTokens.words.isEmpty()) {
        return TextMatchInfo(null, null)
    }
    if (candidateTokens.values.isEmpty() && candidateTokens.units.isEmpty() && candidateTokens.words.isEmpty()) {
        return TextMatchInfo(null, null)
    }

    val hasQueryValues = queryTokens.values.isNotEmpty()
    val hasCandidateValues = candidateTokens.values.isNotEmpty()
    val matchingValues = queryTokens.values.intersect(candidateTokens.values)

    val hasQueryUnits = queryTokens.units.isNotEmpty()
    val hasCandidateUnits = candidateTokens.units.isNotEmpty()
    val matchingUnits = queryTokens.units.intersect(candidateTokens.units)

    if (hasQueryValues && hasCandidateValues && matchingValues.isEmpty()) {
        return TextMatchInfo(similarity = 0.0, matchedSummary = null)
    }

    val unitsConflict = hasQueryUnits && hasCandidateUnits && matchingUnits.isEmpty()
    if (unitsConflict && matchingValues.isEmpty()) {
        return TextMatchInfo(similarity = 0.0, matchedSummary = null)
    }

    var score = 0.0
    val matchedParts = mutableListOf<String>()

    if (matchingValues.isNotEmpty()) {
        score += 0.60
        matchedParts.addAll(matchingValues)
    }
    if (matchingUnits.isNotEmpty()) {
        score += 0.40
        matchedParts.addAll(matchingUnits)
    }

    val matchingWords = queryTokens.words.intersect(candidateTokens.words)
    if (matchingWords.isNotEmpty()) {
        val wordBonus = (matchingWords.size.toDouble() / queryTokens.words.size.toDouble()) * 0.20
        score = minOf(1.0, score + wordBonus)
        matchedParts.addAll(matchingWords)
    }

    if (!candidateCountry.isNullOrBlank()) {
        val targetCountry = candidateCountry.trim()
        val hasCountryMatch =
            queryTokens.words.any { word ->
                val resolved = StampInscriptionRegistry.lookupCountry(word)
                resolved != null && resolved.equals(targetCountry, ignoreCase = true)
            }
        if (hasCountryMatch) {
            score = minOf(1.0, score + 0.35)
            matchedParts.add(targetCountry)
        }
    }

    if (score == 0.0) {
        return TextMatchInfo(null, null)
    }

    val summary = matchedParts.distinct().joinToString(" ")
    return TextMatchInfo(similarity = score.coerceIn(0.0, 1.0), matchedSummary = summary)
}
