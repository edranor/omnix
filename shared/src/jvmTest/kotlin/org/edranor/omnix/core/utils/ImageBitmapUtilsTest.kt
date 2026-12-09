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

package org.edranor.omnix.core.utils

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ImageBitmapUtilsTest {
    private fun createTestImageBytes(
        width: Int,
        height: Int,
    ): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        try {
            // Draw alternating 2x2 grid pattern (halftone simulation)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    val color = if ((x + y) % 2 == 0) Color.WHITE else Color.BLACK
                    image.setRGB(x, y, color.rgb)
                }
            }
        } finally {
            g.dispose()
        }
        val baos = ByteArrayOutputStream()
        ImageIO.write(image, "png", baos)
        return baos.toByteArray()
    }

    @Test
    fun testDecodeImageBitmapDownscalesProgressively() {
        val originalBytes = createTestImageBytes(200, 200)
        val targetSize = 50

        val bitmap = decodeImageBitmap(originalBytes, targetSize = targetSize)
        assertNotNull(bitmap)
        assertEquals(50, bitmap.width)
        assertEquals(50, bitmap.height)
    }

    @Test
    fun testDecodeImageBitmapKeepsOriginalSizeWhenTargetIsLarger() {
        val originalBytes = createTestImageBytes(100, 100)
        val targetSize = 300

        val bitmap = decodeImageBitmap(originalBytes, targetSize = targetSize)
        assertNotNull(bitmap)
        assertEquals(100, bitmap.width)
        assertEquals(100, bitmap.height)
    }

    @Test
    fun testDecodeImageBitmapWithNullTargetSizePreservesDimensions() {
        val originalBytes = createTestImageBytes(80, 120)

        val bitmap = decodeImageBitmap(originalBytes, targetSize = null)
        assertNotNull(bitmap)
        assertEquals(80, bitmap.width)
        assertEquals(120, bitmap.height)
    }

    @Test
    fun testDecodeImageBitmapReturnsNullOnCorruptBytes() {
        val corruptBytes = byteArrayOf(0x00, 0x12, 0x34, 0x56)

        val bitmap = decodeImageBitmap(corruptBytes, targetSize = 100)
        assertNull(bitmap)
    }

    @Test
    fun testReadLocalImageFileBytesLoadsAndDecodesImage() {
        val originalBytes = createTestImageBytes(64, 48)
        val tempFile = File.createTempFile("omnix-scan-preview-", ".png")
        try {
            tempFile.writeBytes(originalBytes)
            val loaded = readLocalImageFileBytes(tempFile.absolutePath)
            assertNotNull(loaded)
            val bitmap = decodeImageBitmap(loaded, targetSize = null)
            assertNotNull(bitmap)
            assertEquals(64, bitmap.width)
            assertEquals(48, bitmap.height)
        } finally {
            tempFile.delete()
        }
        assertNull(readLocalImageFileBytes(tempFile.absolutePath))
    }
}
