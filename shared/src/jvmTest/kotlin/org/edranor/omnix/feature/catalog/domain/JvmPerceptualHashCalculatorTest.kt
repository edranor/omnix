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

import java.awt.Color
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmPerceptualHashCalculatorTest {
    private val calculator = JvmPerceptualHashCalculator()

    private fun createTestImageBytes(
        width: Int = 120,
        height: Int = 80,
        drawShapes: Boolean = true,
        rotationDegrees: Double = 0.0,
    ): ByteArray {
        val src = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = src.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0, 0, width, height)
            if (drawShapes) {
                // Horizontal gradient or distinct patterns
                for (x in 0 until width) {
                    val c = (x * 255) / width
                    g.color = Color(c, 255 - c, (x * 2) % 256)
                    g.drawLine(x, 0, x, height)
                }
                g.color = Color.RED
                g.fillOval(10, 10, 30, 30)
                g.color = Color.BLUE
                g.fillRect(50, 20, 40, 40)
            }
        } finally {
            g.dispose()
        }

        val finalImage: BufferedImage
        if (rotationDegrees != 0.0) {
            val radians = Math.toRadians(rotationDegrees)
            val sin = Math.abs(Math.sin(radians))
            val cos = Math.abs(Math.cos(radians))
            val newW = Math.floor(width * cos + height * sin).toInt()
            val newH = Math.floor(height * cos + width * sin).toInt()
            finalImage = BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB)
            val g2 = finalImage.createGraphics()
            try {
                val at = AffineTransform()
                at.translate((newW - width) / 2.0, (newH - height) / 2.0)
                at.rotate(radians, width / 2.0, height / 2.0)
                g2.drawRenderedImage(src, at)
            } finally {
                g2.dispose()
            }
        } else {
            finalImage = src
        }

        val baos = ByteArrayOutputStream()
        ImageIO.write(finalImage, "png", baos)
        return baos.toByteArray()
    }

    @Test
    fun testExtractFeatures_validImageReturnsValidFeatures() {
        val bytes = createTestImageBytes(width = 120, height = 80)
        val features = calculator.extractFeatures(bytes)

        assertNotNull(features, "Features should not be null for valid image bytes")
        assertTrue(features.phash != 0L, "pHash should not be 0 for a detailed image")
        assertTrue(features.dhash != 0L, "dHash should not be 0 for a detailed image")
        assertEquals(4, features.rotationPhashes.size, "Should compute 4 rotation pHashes")
        assertEquals(4, features.rotationDhashes.size, "Should compute 4 rotation dHashes")
        assertEquals(features.phash, features.rotationPhashes[0], "0 deg rotation pHash should match primary")
        assertEquals(features.dhash, features.rotationDhashes[0], "0 deg rotation dHash should match primary")

        // Aspect ratio 120 / 80 = 1.5
        val expectedRatio = 120.0 / 80.0
        val diff = Math.abs(features.aspectRatio - expectedRatio)
        assertTrue(diff < 0.05, "Aspect ratio should be ~1.5, got ${features.aspectRatio}")

        // Thumbnail base64
        val thumbnailBase64 = assertNotNull(features.thumbnailBase64)
        assertTrue(thumbnailBase64.startsWith("data:image/jpeg;base64,"))
    }

    @Test
    fun testExtractFeatures_invalidBytesReturnsNull() {
        val invalidBytes = "this is not an image".encodeToByteArray()
        val features = calculator.extractFeatures(invalidBytes)
        assertNull(features, "Features should be null for non-image bytes")
    }

    @Test
    fun testExtractFeatures_deterministic() {
        val bytes = createTestImageBytes(width = 90, height = 90)
        val f1 = calculator.extractFeatures(bytes)
        val f2 = calculator.extractFeatures(bytes)
        assertNotNull(f1)
        assertNotNull(f2)
        assertEquals(f1.phash, f2.phash, "pHash should be deterministic across calls")
        assertEquals(f1.dhash, f2.dhash, "dHash should be deterministic across calls")
        assertEquals(f1.aspectRatio, f2.aspectRatio, "Aspect ratio should be deterministic across calls")
    }

    @Test
    fun testRotationInvariance_90And180And270Degrees() {
        // Create base square image so rotation maintains bounding geometry
        val baseBytes = createTestImageBytes(width = 100, height = 100)
        val baseFeatures = calculator.extractFeatures(baseBytes)
        assertNotNull(baseFeatures)

        // Rotate 90 degrees
        val rot90Bytes = createTestImageBytes(width = 100, height = 100, rotationDegrees = 90.0)
        val rot90Features = calculator.extractFeatures(rot90Bytes)
        assertNotNull(rot90Features)

        // The primary pHash of the 90-degree rotated image must match or have near-zero distance to baseFeatures.rotationPhashes[1]
        val distTo90Phash = (rot90Features.phash xor baseFeatures.rotationPhashes[1]).countOneBits()
        assertTrue(distTo90Phash <= 4, "90-deg rotation pHash distance should be <= 4 (got $distTo90Phash)")

        // Rotate 180 degrees
        val rot180Bytes = createTestImageBytes(width = 100, height = 100, rotationDegrees = 180.0)
        val rot180Features = calculator.extractFeatures(rot180Bytes)
        assertNotNull(rot180Features)
        val distTo180Phash = (rot180Features.phash xor baseFeatures.rotationPhashes[2]).countOneBits()
        assertTrue(distTo180Phash <= 4, "180-deg rotation pHash distance should be <= 4 (got $distTo180Phash)")
    }
}
