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
                val newWidth = (original.width * scale).toInt()
                val newHeight = (original.height * scale).toInt()
                val resized = original.getScaledInstance(newWidth, newHeight, java.awt.Image.SCALE_SMOOTH)
                val buffered = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB)
                val g = buffered.createGraphics()
                g.drawImage(resized, 0, 0, null)
                g.dispose()
                val baos = ByteArrayOutputStream()
                ImageIO.write(buffered, "png", baos)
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
