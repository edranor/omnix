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

import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * JVM fallback implementation of [PerceptualHashCalculator] computing 64-bit DCT perceptual hash (pHash)
 * and gradient difference hash (dHash) with multi-orientation rotation invariance.
 *
 * Operates purely in-memory using standard Java ImageIO and linear algebra without native dependencies.
 */
class JvmPerceptualHashCalculator : PerceptualHashCalculator {
    override fun extractFeatures(imageBytes: ByteArray): PerceptualFeatures? {
        val originalImg =
            try {
                ByteArrayInputStream(imageBytes).use { ImageIO.read(it) }
            } catch (_: Exception) {
                null
            } ?: return null

        val w = originalImg.width
        val h = originalImg.height
        if (w <= 0 || h <= 0) return null

        val aspectRatio = w.toDouble() / h.toDouble()

        // Generate 4 rotation variants (0°, 90°, 180°, 270°)
        val angles = listOf(0, 90, 180, 270)
        val rotatedImages = angles.map { rotateImage(originalImg, it) }

        val pHashes = rotatedImages.map { computePhash(it) }
        val dHashes = rotatedImages.map { computeDhash(it) }

        val thumbB64 = createThumbnailBase64(originalImg)

        return PerceptualFeatures(
            phash = pHashes[0],
            dhash = dHashes[0],
            rotationPhashes = pHashes,
            rotationDhashes = dHashes,
            aspectRatio = aspectRatio,
            thumbnailBase64 = thumbB64,
        )
    }

    /**
     * Computes a 64-bit gradient difference hash (dHash) over a 9x8 downscaled grayscale raster.
     */
    internal fun computeDhash(img: BufferedImage): Long {
        val resized = BufferedImage(9, 8, BufferedImage.TYPE_BYTE_GRAY)
        val g = resized.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(img, 0, 0, 9, 8, null)
        g.dispose()

        val raster = resized.raster
        var hash = 0L
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = raster.getSample(x, y, 0)
                val right = raster.getSample(x + 1, y, 0)
                hash = (hash shl 1) or (if (left > right) 1L else 0L)
            }
        }
        return hash
    }

    /**
     * Computes a 64-bit DCT perceptual hash (pHash) over a 32x32 downscaled grayscale raster.
     */
    internal fun computePhash(img: BufferedImage): Long {
        val resized = BufferedImage(32, 32, BufferedImage.TYPE_BYTE_GRAY)
        val g = resized.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(img, 0, 0, 32, 32, null)
        g.dispose()

        val raster = resized.raster
        val a = Array(32) { DoubleArray(32) }
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                a[y][x] = raster.getSample(x, y, 0).toDouble()
            }
        }

        // 2D DCT: D = C * A * C^T
        val temp = Array(32) { DoubleArray(32) }
        for (i in 0 until 32) {
            for (j in 0 until 32) {
                var sum = 0.0
                for (k in 0 until 32) {
                    sum += DCT_MATRIX[i][k] * a[k][j]
                }
                temp[i][j] = sum
            }
        }

        val dct = Array(32) { DoubleArray(32) }
        for (i in 0 until 32) {
            for (j in 0 until 32) {
                var sum = 0.0
                for (k in 0 until 32) {
                    sum += temp[i][k] * DCT_MATRIX[j][k]
                }
                dct[i][j] = sum
            }
        }

        // Top-left 8x8 coefficients
        val lowFreq = DoubleArray(64)
        var idx = 0
        for (u in 0 until 8) {
            for (v in 0 until 8) {
                lowFreq[idx++] = dct[u][v]
            }
        }

        val sorted = lowFreq.clone()
        sorted.sort()
        val median = (sorted[31] + sorted[32]) / 2.0

        var hash = 0L
        for (u in 0 until 8) {
            for (v in 0 until 8) {
                hash = (hash shl 1) or (if (dct[u][v] > median) 1L else 0L)
            }
        }
        return hash
    }

    private fun rotateImage(
        src: BufferedImage,
        angleDeg: Int,
    ): BufferedImage {
        if (angleDeg == 0) return src
        val w = src.width
        val h = src.height
        val (targetW, targetH) =
            when (angleDeg) {
                90, 270 -> Pair(h, w)
                else -> Pair(w, h)
            }

        val rotated = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
        val g2d = rotated.createGraphics()
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)

        val transform = AffineTransform()
        when (angleDeg) {
            90 -> {
                transform.translate(h.toDouble(), 0.0)
                transform.rotate(Math.toRadians(90.0))
            }
            180 -> {
                transform.translate(w.toDouble(), h.toDouble())
                transform.rotate(Math.toRadians(180.0))
            }
            270 -> {
                transform.translate(0.0, w.toDouble())
                transform.rotate(Math.toRadians(270.0))
            }
        }
        g2d.drawImage(src, transform, null)
        g2d.dispose()
        return rotated
    }

    private fun createThumbnailBase64(img: BufferedImage): String? {
        return try {
            val maxDim = 320
            val w = img.width
            val h = img.height
            val scale = if (max(w, h) > maxDim) maxDim.toDouble() / max(w, h) else 1.0
            val tw = (w * scale).roundToInt().coerceAtLeast(1)
            val th = (h * scale).roundToInt().coerceAtLeast(1)

            val thumb = BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB)
            val g = thumb.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(img, 0, 0, tw, th, null)
            g.dispose()

            val baos = ByteArrayOutputStream()
            ImageIO.write(thumb, "jpg", baos)
            "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(baos.toByteArray())
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val N = 32

        /**
         * Precomputed 32x32 DCT-II transformation matrix.
         */
        val DCT_MATRIX: Array<DoubleArray> =
            Array(N) { u ->
                DoubleArray(N) { x ->
                    if (u == 0) {
                        1.0 / sqrt(N.toDouble())
                    } else {
                        sqrt(2.0 / N.toDouble()) * cos((2.0 * x + 1.0) * u * PI / (2.0 * N))
                    }
                }
            }
    }
}
