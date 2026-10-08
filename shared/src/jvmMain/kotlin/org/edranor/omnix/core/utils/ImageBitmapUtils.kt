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

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

actual fun decodeImageBitmap(
    bytes: ByteArray,
    targetSize: Int?,
): ImageBitmap? {
    return try {
        if (targetSize != null) {
            val original = ImageIO.read(ByteArrayInputStream(bytes)) ?: return null
            val scale = minOf(targetSize.toDouble() / original.width, targetSize.toDouble() / original.height)
            if (scale < 1.0) {
                val newWidth = (original.width * scale).toInt().coerceAtLeast(1)
                val newHeight = (original.height * scale).toInt().coerceAtLeast(1)
                val resized = scaleProgressive(original, newWidth, newHeight)
                val baos = ByteArrayOutputStream()
                ImageIO.write(resized, "png", baos)
                Image.makeFromEncoded(baos.toByteArray()).toComposeImageBitmap()
            } else {
                Image.makeFromEncoded(bytes).toComposeImageBitmap()
            }
        } else {
            Image.makeFromEncoded(bytes).toComposeImageBitmap()
        }
    } catch (e: Exception) {
        null
    }
}

private fun scaleProgressive(
    original: BufferedImage,
    targetWidth: Int,
    targetHeight: Int,
): BufferedImage {
    var w = original.width
    var h = original.height
    var current = original

    while (w > targetWidth || h > targetHeight) {
        val nextW = if (w > targetWidth) maxOf(targetWidth, w / 2) else w
        val nextH = if (h > targetHeight) maxOf(targetHeight, h / 2) else h

        val temp = BufferedImage(nextW, nextH, BufferedImage.TYPE_INT_ARGB)
        val g = temp.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.drawImage(current, 0, 0, nextW, nextH, null)
        } finally {
            g.dispose()
        }

        current = temp
        w = nextW
        h = nextH
    }

    return current
}
