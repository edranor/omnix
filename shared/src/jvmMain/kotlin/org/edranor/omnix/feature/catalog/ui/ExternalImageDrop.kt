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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.MemoryCacheImageOutputStream

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
actual fun Modifier.onExternalImageDrop(
    onDragStateChanged: (Boolean) -> Unit,
    onDrop: (imageBytes: ByteArray) -> Unit,
): Modifier =
    composed {
        val coroutineScope = rememberCoroutineScope()
        val target =
            remember(onDragStateChanged, onDrop, coroutineScope) {
                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) {
                        onDragStateChanged(true)
                    }

                    override fun onExited(event: DragAndDropEvent) {
                        onDragStateChanged(false)
                    }

                    override fun onEnded(event: DragAndDropEvent) {
                        onDragStateChanged(false)
                    }

                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        onDragStateChanged(false)
                        val dragData = event.dragData()
                        if (dragData !is DragData.FilesList) return false

                        val files = dragData.readFiles()
                        if (files.isEmpty()) return false
                        val firstFileUri = files.first()

                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                val file =
                                    if (firstFileUri.startsWith("file:/")) {
                                        File(URI(firstFileUri))
                                    } else {
                                        File(firstFileUri)
                                    }

                                val originalImage = ImageIO.read(file) ?: return@launch
                                val maxDimension = 800.0
                                val scale = minOf(1.0, maxDimension / maxOf(originalImage.width, originalImage.height))
                                val newWidth = (originalImage.width * scale).toInt()
                                val newHeight = (originalImage.height * scale).toInt()

                                val resizedImage = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB)
                                val g = resizedImage.createGraphics()
                                g.drawImage(originalImage, 0, 0, newWidth, newHeight, null)
                                g.dispose()

                                val baos = ByteArrayOutputStream()
                                ImageIO.write(resizedImage, "jpg", baos)
                                onDrop(baos.toByteArray())
                            } catch (e: java.io.IOException) {
                                // Ignore IO exceptions during drop
                            } catch (e: IllegalArgumentException) {
                                // Ignore invalid image arguments
                            }
                        }
                        return true
                    }
                }
            }

        this.dragAndDropTarget(
            shouldStartDragAndDrop = { event -> event.dragData() is DragData.FilesList },
            target = target,
        )
    }

actual val supportsExternalImageDrop: Boolean = true

/** Enables multi-file external image drag-and-drop on desktop, scaling only when exceeding maxDimensionPx. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
actual fun Modifier.onExternalMultiImageDrop(
    maxDimensionPx: Int,
    onDragStateChanged: (Boolean) -> Unit,
    onDrop: (List<DroppedImageFile>) -> Unit,
): Modifier =
    composed {
        val coroutineScope = rememberCoroutineScope()
        val target =
            remember(maxDimensionPx, onDragStateChanged, onDrop, coroutineScope) {
                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) {
                        onDragStateChanged(true)
                    }

                    override fun onExited(event: DragAndDropEvent) {
                        onDragStateChanged(false)
                    }

                    override fun onEnded(event: DragAndDropEvent) {
                        onDragStateChanged(false)
                    }

                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        onDragStateChanged(false)
                        val dragData = event.dragData()
                        if (dragData !is DragData.FilesList) return false
                        val files = dragData.readFiles()
                        if (files.isEmpty()) return false

                        coroutineScope.launch(Dispatchers.IO) {
                            val encoded =
                                files.mapNotNull { fileUri ->
                                    encodeHighResDroppedFile(fileUri, maxDimensionPx)
                                }
                            if (encoded.isNotEmpty()) {
                                withContext(Dispatchers.Main) {
                                    onDrop(encoded)
                                }
                            }
                        }
                        return true
                    }
                }
            }

        this.dragAndDropTarget(
            shouldStartDragAndDrop = { event -> event.dragData() is DragData.FilesList },
            target = target,
        )
    }

private fun encodeHighResDroppedFile(
    fileUri: String,
    maxDimensionPx: Int,
): DroppedImageFile? {
    return try {
        val file =
            if (fileUri.startsWith("file:/")) {
                File(URI(fileUri))
            } else {
                File(fileUri)
            }
        val original = ImageIO.read(file) ?: return null
        val maxSide = maxOf(original.width, original.height)
        val scale = if (maxSide > maxDimensionPx) maxDimensionPx.toDouble() / maxSide else 1.0
        val newW = (original.width * scale).toInt().coerceAtLeast(1)
        val newH = (original.height * scale).toInt().coerceAtLeast(1)

        val outputImage = BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB)
        val g = outputImage.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.drawImage(original, 0, 0, newW, newH, null)
        g.dispose()

        val jpegBytes = encodeDroppedJpeg(outputImage)
        DroppedImageFile(bytes = jpegBytes, filename = file.name)
    } catch (_: Exception) {
        null
    }
}

private fun encodeDroppedJpeg(outputImage: BufferedImage): ByteArray {
    val baos = ByteArrayOutputStream()
    val writers = ImageIO.getImageWritersByFormatName("jpg")
    if (!writers.hasNext()) {
        ImageIO.write(outputImage, "jpg", baos)
        return baos.toByteArray()
    }
    val writer = writers.next()
    try {
        val param =
            writer.defaultWriteParam.apply {
                if (canWriteCompressed()) {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = 0.90f
                }
            }
        MemoryCacheImageOutputStream(baos).use { mcios ->
            writer.output = mcios
            writer.write(null, IIOImage(outputImage, null, null), param)
        }
    } finally {
        writer.dispose()
    }
    return baos.toByteArray()
}
