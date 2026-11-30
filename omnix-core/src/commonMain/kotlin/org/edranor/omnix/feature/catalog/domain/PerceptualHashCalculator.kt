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

/**
 * Extracted perceptual features of a query image for visual similarity matching.
 *
 * @property phash Primary 64-bit DCT perceptual hash.
 * @property dhash Primary 64-bit gradient difference hash.
 * @property rotationPhashes List of pHashes computed across 4 rotational orientations (0°, 90°, 180°, 270°).
 * @property rotationDhashes List of dHashes computed across 4 rotational orientations (0°, 90°, 180°, 270°).
 * @property aspectRatio Width-to-height ratio of the query image.
 * @property thumbnailBase64 Base64 data URI of the downscaled thumbnail image for UI preview.
 */
data class PerceptualFeatures(
    val phash: Long,
    val dhash: Long,
    val rotationPhashes: List<Long>,
    val rotationDhashes: List<Long>,
    val aspectRatio: Double,
    val thumbnailBase64: String?,
    val colorHistogram: ByteArray? = null,
    val orbDescriptors: ByteArray? = null,
    val cartouchePhash: Long? = null,
    val cartoucheDhash: Long? = null,
    val detectedText: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PerceptualFeatures) return false
        if (phash != other.phash) return false
        if (dhash != other.dhash) return false
        if (rotationPhashes != other.rotationPhashes) return false
        if (rotationDhashes != other.rotationDhashes) return false
        if (aspectRatio != other.aspectRatio) return false
        if (thumbnailBase64 != other.thumbnailBase64) return false
        if (colorHistogram != null) {
            if (other.colorHistogram == null) return false
            if (!colorHistogram.contentEquals(other.colorHistogram)) return false
        } else if (other.colorHistogram != null) {
            return false
        }
        if (orbDescriptors != null) {
            if (other.orbDescriptors == null) return false
            if (!orbDescriptors.contentEquals(other.orbDescriptors)) return false
        } else if (other.orbDescriptors != null) {
            return false
        }
        if (cartouchePhash != other.cartouchePhash) return false
        if (cartoucheDhash != other.cartoucheDhash) return false
        if (detectedText != other.detectedText) return false
        return true
    }

    override fun hashCode(): Int {
        var result = phash.hashCode()
        result = 31 * result + dhash.hashCode()
        result = 31 * result + rotationPhashes.hashCode()
        result = 31 * result + rotationDhashes.hashCode()
        result = 31 * result + aspectRatio.hashCode()
        result = 31 * result + (thumbnailBase64?.hashCode() ?: 0)
        result = 31 * result + (colorHistogram?.contentHashCode() ?: 0)
        result = 31 * result + (orbDescriptors?.contentHashCode() ?: 0)
        result = 31 * result + (cartouchePhash?.hashCode() ?: 0)
        result = 31 * result + (cartoucheDhash?.hashCode() ?: 0)
        result = 31 * result + (detectedText?.hashCode() ?: 0)
        return result
    }
}

/**
 * Service contract for computing perceptual image hashes (pHash, dHash, multi-rotation) natively.
 */
interface PerceptualHashCalculator {
    /**
     * Extracts visual similarity features from raw image binary bytes.
     *
     * @param imageBytes Raw image file bytes (JPEG, PNG, WebP, etc.).
     * @return Extracted [PerceptualFeatures], or null if the image could not be decoded.
     */
    fun extractFeatures(imageBytes: ByteArray): PerceptualFeatures?
}
