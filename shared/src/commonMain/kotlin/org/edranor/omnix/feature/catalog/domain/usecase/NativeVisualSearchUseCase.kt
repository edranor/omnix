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

import org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine
import org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator
import org.edranor.omnix.feature.catalog.domain.VisualSearchPayload
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Use case executing native visual similarity search over local catalog items using
 * in-memory perceptual image hashes and Hamming distance matching.
 *
 * Replaces legacy external Python bridge scripts with 100% native offline Kotlin execution.
 */
class NativeVisualSearchUseCase(
    private val perceptualHashCalculator: PerceptualHashCalculator,
    private val imageSimilaritySearchEngine: ImageSimilaritySearchEngine,
) {
    /**
     * Extracts multi-orientation perceptual hashes from [imageBytes] and finds visually matching
     * reference items in the active database.
     *
     * @param imageBytes Binary image data (JPEG, PNG, WebP).
     * @param maxDistance Maximum combined or average Hamming distance threshold.
     * @param limit Maximum number of candidate matches to return.
     * @return [VisualSearchPayload] containing query thumbnail and ranked matches, or null if image decoding failed.
     */
    @OptIn(ExperimentalEncodingApi::class)
    fun execute(
        imageBytes: ByteArray,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): VisualSearchPayload? {
        val features = perceptualHashCalculator.extractFeatures(imageBytes) ?: return null
        val matches =
            imageSimilaritySearchEngine.findSimilar(
                queryPhashes = features.rotationPhashes,
                queryDhashes = features.rotationDhashes,
                queryAspectRatio = features.aspectRatio,
                queryColorHist = features.colorHistogram,
                queryOrbDescriptors = features.orbDescriptors,
                queryCartouchePhash = features.cartouchePhash,
                queryCartoucheDhash = features.cartoucheDhash,
                queryText = features.detectedText,
                maxDistance = maxDistance,
                limit = limit,
            )

        val colorHistBase64 = features.colorHistogram?.let { Base64.encode(it) }
        val orbDescriptorsBase64 = features.orbDescriptors?.let { Base64.encode(it) }

        return VisualSearchPayload(
            queryImageBase64 = features.thumbnailBase64,
            queryPhash = features.phash,
            queryDhash = features.dhash,
            matches = matches,
            queryAspectRatio = features.aspectRatio,
            queryColorHistBase64 = colorHistBase64,
            queryOrbDescriptorsBase64 = orbDescriptorsBase64,
            queryCartouchePhash = features.cartouchePhash,
            queryCartoucheDhash = features.cartoucheDhash,
            queryText = features.detectedText,
            queryPhashes = features.rotationPhashes,
            queryDhashes = features.rotationDhashes,
        )
    }

    /**
     * Repeats a visual similarity search using the stored visual search payload.
     *
     * @param payload The existing [VisualSearchPayload].
     * @param maxDistance Maximum Hamming distance threshold.
     * @param limit Maximum number of candidate matches to return.
     * @return Updated [VisualSearchPayload] with newly ranked candidate matches.
     */
    @OptIn(ExperimentalEncodingApi::class)
    fun repeatSearch(
        payload: VisualSearchPayload,
        maxDistance: Int = 26,
        limit: Int = 25,
    ): VisualSearchPayload {
        val phashes =
            payload.queryPhashes?.takeIf { it.isNotEmpty() }
                ?: (payload.queryPhash?.let { listOf(it) } ?: emptyList())
        val dhashes =
            payload.queryDhashes?.takeIf { it.isNotEmpty() }
                ?: (payload.queryDhash?.let { listOf(it) } ?: emptyList())
        val colorHistBytes =
            payload.queryColorHistBase64?.let {
                try {
                    Base64.decode(it)
                } catch (_: Exception) {
                    null
                }
            }
        val orbDescriptors =
            payload.queryOrbDescriptorsBase64?.let {
                try {
                    Base64.decode(it)
                } catch (_: Exception) {
                    null
                }
            }

        val matches =
            imageSimilaritySearchEngine.findSimilar(
                queryPhashes = phashes,
                queryDhashes = dhashes,
                queryAspectRatio = payload.queryAspectRatio,
                queryColorHist = colorHistBytes,
                queryOrbDescriptors = orbDescriptors,
                queryCartouchePhash = payload.queryCartouchePhash,
                queryCartoucheDhash = payload.queryCartoucheDhash,
                queryText = payload.queryText,
                maxDistance = maxDistance,
                limit = limit,
            )
        return payload.copy(matches = matches)
    }
}
