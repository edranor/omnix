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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ImageManipulationUtilsTest {
    private fun createQuadrantPng(
        width: Int = 120,
        height: Int = 80,
    ): ByteArray {
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color.RED
        g.fillRect(0, 0, width / 2, height / 2)
        g.color = Color.BLUE
        g.fillRect(width / 2, 0, width / 2, height / 2)
        g.color = Color.GREEN
        g.fillRect(0, height / 2, width / 2, height / 2)
        g.color = Color.YELLOW
        g.fillRect(width / 2, height / 2, width / 2, height / 2)
        g.dispose()
        val baos = ByteArrayOutputStream()
        ImageIO.write(img, "png", baos)
        return baos.toByteArray()
    }

    @Test
    fun `rotateImage90Clockwise swaps dimensions and rotates quadrants`() {
        val png = createQuadrantPng(120, 80)
        val rotatedBytes = rotateImage90Clockwise(png)
        assertNotNull(rotatedBytes)

        val rotatedImg = ImageIO.read(ByteArrayInputStream(rotatedBytes))
        assertNotNull(rotatedImg)
        assertEquals(80, rotatedImg.width)
        assertEquals(120, rotatedImg.height)

        // Top-left (RED in 120x80) moves to top-right in 80x120
        val topRightPixel = Color(rotatedImg.getRGB(rotatedImg.width - 10, 10))
        assert(topRightPixel.red > 200 && topRightPixel.blue < 60) {
            "Expected top-right pixel to be predominantly red, got $topRightPixel"
        }
    }

    @Test
    fun `cropImageCenterSquare produces square equal to min dimension`() {
        val png = createQuadrantPng(120, 80)
        val croppedBytes = cropImageCenterSquare(png)
        assertNotNull(croppedBytes)

        val croppedImg = ImageIO.read(ByteArrayInputStream(croppedBytes))
        assertNotNull(croppedImg)
        assertEquals(80, croppedImg.width)
        assertEquals(80, croppedImg.height)
    }
}
