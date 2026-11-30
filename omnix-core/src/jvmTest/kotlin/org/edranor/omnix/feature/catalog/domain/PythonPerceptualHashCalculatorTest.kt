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

import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PythonPerceptualHashCalculatorTest {
    private class FakeFallback(
        var callCount: Int = 0,
        val featuresToReturn: PerceptualFeatures? =
            PerceptualFeatures(
                phash = 999L,
                dhash = 888L,
                rotationPhashes = listOf(999L),
                rotationDhashes = listOf(888L),
                aspectRatio = 1.0,
                thumbnailBase64 = null,
            ),
    ) : PerceptualHashCalculator {
        override fun extractFeatures(imageBytes: ByteArray): PerceptualFeatures? {
            callCount++
            return featuresToReturn
        }
    }

    private fun createTestImageBytes(
        width: Int = 120,
        height: Int = 100,
        color: Color = Color.RED,
    ): ByteArray {
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = color
        g.fillRect(0, 0, width, height)
        g.color = Color.BLUE
        g.fillOval(20, 20, 40, 40)
        g.dispose()

        val baos = ByteArrayOutputStream()
        ImageIO.write(img, "png", baos)
        return baos.toByteArray()
    }

    @Test
    fun testExtractFeatures_emptyBytes_returnsNull() {
        val fallback = FakeFallback()
        val calculator = PythonPerceptualHashCalculator(fallbackCalculator = fallback)

        val result = calculator.extractFeatures(ByteArray(0))
        assertNull(result)
        assertEquals(0, fallback.callCount)
    }

    @Test
    fun testExtractFeatures_missingScript_fallsBackToJvm() {
        val fallback = FakeFallback()
        val calculator =
            PythonPerceptualHashCalculator(
                pluginDirProvider = { "/non/existent/path" },
                fallbackCalculator = fallback,
            )

        // If the script cannot be resolved at all (and default paths don't match or overridden), falls back
        val fakeExeCalculator =
            PythonPerceptualHashCalculator(
                pythonExecutable = "invalid_python_exe_12345",
                fallbackCalculator = fallback,
            )
        val imageBytes = createTestImageBytes()
        val result = fakeExeCalculator.extractFeatures(imageBytes)

        assertNotNull(result)
        assertEquals(999L, result.phash)
        assertTrue(fallback.callCount > 0)
    }

    @Test
    fun testExtractFeatures_realPythonIndexer_extractsFeatures() {
        val scriptPath = "shared/src/commonMain/composeResources/files/plugins"
        val scriptFile = File(scriptPath, "image_indexer.py")
        if (!scriptFile.exists()) {
            return // Skip if running in an environment where relative path differs
        }

        val fallback = FakeFallback()
        val calculator =
            PythonPerceptualHashCalculator(
                pluginDirProvider = { scriptFile.parentFile.absolutePath },
                fallbackCalculator = fallback,
            )

        val imageBytes = createTestImageBytes(width = 160, height = 120)
        val features = calculator.extractFeatures(imageBytes)

        assertNotNull(features)
        assertTrue(features.rotationPhashes.isNotEmpty())
        assertTrue(features.rotationDhashes.isNotEmpty())
        assertTrue(features.aspectRatio > 0.0)
        val colorHistogram = assertNotNull(features.colorHistogram)
        assertEquals(256, colorHistogram.size)
        assertTrue(features.thumbnailBase64?.startsWith("data:image/jpeg;base64,") == true)
        // Fallback should not have been called because python extraction succeeded
        assertEquals(0, fallback.callCount)
    }
}
