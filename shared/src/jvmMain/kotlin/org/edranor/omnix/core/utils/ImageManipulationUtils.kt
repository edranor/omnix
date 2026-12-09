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

import java.awt.Graphics2D
import java.awt.Image
import java.awt.RenderingHints
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.MemoryCacheImageOutputStream

actual val supportsClipboardImagePaste: Boolean = true

/** Reads an image from the desktop system clipboard and returns JPEG bytes, or null if none is available. */
actual fun readClipboardImageBytes(): ByteArray? {
    return try {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        val contents = clipboard.getContents(null) ?: return null
        when {
            contents.isDataFlavorSupported(DataFlavor.imageFlavor) -> {
                val img = contents.getTransferData(DataFlavor.imageFlavor) as? Image ?: return null
                val buffered = toBufferedRgb(img)
                encodeJpeg(buffered, 0.90f)
            }
            contents.isDataFlavorSupported(DataFlavor.javaFileListFlavor) -> {
                @Suppress("UNCHECKED_CAST")
                val files = contents.getTransferData(DataFlavor.javaFileListFlavor) as? List<File> ?: return null
                val firstImg = files.firstNotNullOfOrNull { f -> ImageIO.read(f) } ?: return null
                encodeJpeg(toRgb(firstImg), 0.90f)
            }
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

/** Rotates encoded image bytes 90 degrees clockwise and returns JPEG bytes, or null on failure. */
actual fun rotateImage90Clockwise(bytes: ByteArray): ByteArray? {
    return try {
        val src = ImageIO.read(ByteArrayInputStream(bytes)) ?: return null
        val dest = BufferedImage(src.height, src.width, BufferedImage.TYPE_INT_RGB)
        val g: Graphics2D = dest.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        val tx = AffineTransform()
        tx.translate(src.height.toDouble(), 0.0)
        tx.rotate(Math.PI / 2.0)
        g.drawImage(src, tx, null)
        g.dispose()
        encodeJpeg(dest, 0.90f)
    } catch (_: Exception) {
        null
    }
}

/** Center-crops encoded image bytes into a square and returns JPEG bytes, or null on failure. */
actual fun cropImageCenterSquare(bytes: ByteArray): ByteArray? {
    return try {
        val src = ImageIO.read(ByteArrayInputStream(bytes)) ?: return null
        val size = minOf(src.width, src.height)
        if (size <= 0) return null
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        val sub = src.getSubimage(x, y, size, size)
        encodeJpeg(toRgb(sub), 0.90f)
    } catch (_: Exception) {
        null
    }
}

/** Reads raw bytes from a local filesystem image [path], or returns null if the file cannot be read. */
actual fun readLocalImageFileBytes(path: String): ByteArray? =
    runCatching { File(path).takeIf { it.isFile && it.canRead() }?.readBytes() }.getOrNull()

private fun toBufferedRgb(img: Image): BufferedImage {
    if (img is BufferedImage && img.type == BufferedImage.TYPE_INT_RGB) return img
    val w = img.getWidth(null).coerceAtLeast(1)
    val h = img.getHeight(null).coerceAtLeast(1)
    val out = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    val g = out.createGraphics()
    g.drawImage(img, 0, 0, null)
    g.dispose()
    return out
}

private fun toRgb(src: BufferedImage): BufferedImage {
    if (src.type == BufferedImage.TYPE_INT_RGB) return src
    val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_RGB)
    val g = out.createGraphics()
    g.drawImage(src, 0, 0, null)
    g.dispose()
    return out
}

private fun encodeJpeg(
    image: BufferedImage,
    quality: Float,
): ByteArray {
    val baos = ByteArrayOutputStream()
    val writers = ImageIO.getImageWritersByFormatName("jpg")
    if (!writers.hasNext()) {
        ImageIO.write(image, "jpg", baos)
        return baos.toByteArray()
    }
    val writer = writers.next()
    try {
        val param = buildJpegWriteParam(writer, quality)
        MemoryCacheImageOutputStream(baos).use { mcios ->
            writer.output = mcios
            writer.write(null, IIOImage(image, null, null), param)
        }
    } finally {
        writer.dispose()
    }
    return baos.toByteArray()
}

private fun buildJpegWriteParam(
    writer: javax.imageio.ImageWriter,
    quality: Float,
): ImageWriteParam =
    writer.defaultWriteParam.apply {
        if (canWriteCompressed()) {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = quality
        }
    }
