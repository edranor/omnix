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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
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
        val density = LocalDensity.current.density
        val currentOnDragStateChanged by rememberUpdatedState(onDragStateChanged)
        val currentOnDrop by rememberUpdatedState(onDrop)
        var boundsDp by remember { mutableStateOf<Rect?>(null) }

        val handleFiles: (List<File>) -> Unit =
            remember(coroutineScope) {
                { files ->
                    val firstFile = files.firstOrNull()
                    if (firstFile != null) {
                        coroutineScope.launch(Dispatchers.IO) {
                            val bytes = encodeStandardDroppedFile(firstFile) ?: return@launch
                            withContext(Dispatchers.Main) {
                                currentOnDrop(bytes)
                            }
                        }
                    }
                }
            }

        DisposableEffect(Unit) {
            val zoneId =
                DesktopExternalDropBridge.register(
                    boundsInWindowDp = { boundsDp },
                    onDragStateChanged = { dragging ->
                        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
                            currentOnDragStateChanged(dragging)
                        } else {
                            javax.swing.SwingUtilities.invokeLater { currentOnDragStateChanged(dragging) }
                        }
                    },
                    onDropFiles = handleFiles,
                )
            onDispose {
                DesktopExternalDropBridge.unregister(zoneId)
            }
        }

        val target =
            remember(coroutineScope) {
                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) {
                        currentOnDragStateChanged(true)
                    }

                    override fun onExited(event: DragAndDropEvent) {
                        currentOnDragStateChanged(false)
                    }

                    override fun onEnded(event: DragAndDropEvent) {
                        currentOnDragStateChanged(false)
                    }

                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        currentOnDragStateChanged(false)
                        val dragData = event.dragData()
                        if (dragData !is DragData.FilesList) return false
                        val files = dragData.readFiles().mapNotNull(::uriStringToFile)
                        if (files.isEmpty()) return false
                        handleFiles(files)
                        return true
                    }
                }
            }

        this
            .onGloballyPositioned { coords ->
                boundsDp =
                    if (coords.isAttached) {
                        val px = coords.boundsInWindow()
                        Rect(
                            left = px.left / density,
                            top = px.top / density,
                            right = px.right / density,
                            bottom = px.bottom / density,
                        )
                    } else {
                        null
                    }
            }.dragAndDropTarget(
                shouldStartDragAndDrop = { event -> event.dragData() is DragData.FilesList },
                target = target,
            )
    }

actual val supportsExternalImageDrop: Boolean = true

/** Registers a desktop modal barrier preventing external drops from reaching targets beneath a dialog. */
actual fun Modifier.externalDropModalBarrier(): Modifier =
    composed {
        DisposableEffect(Unit) {
            val barrierId = DesktopExternalDropBridge.registerModalBarrier()
            onDispose {
                DesktopExternalDropBridge.unregister(barrierId)
            }
        }
        this
    }

/** Enables multi-file external image drag-and-drop on desktop, scaling only when exceeding maxDimensionPx. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
actual fun Modifier.onExternalMultiImageDrop(
    maxDimensionPx: Int,
    onDragStateChanged: (Boolean) -> Unit,
    onDrop: (List<DroppedImageFile>) -> Unit,
): Modifier =
    composed {
        val coroutineScope = rememberCoroutineScope()
        val density = LocalDensity.current.density
        val currentOnDragStateChanged by rememberUpdatedState(onDragStateChanged)
        val currentOnDrop by rememberUpdatedState(onDrop)
        var boundsDp by remember { mutableStateOf<Rect?>(null) }

        val handleFiles: (List<File>) -> Unit =
            remember(maxDimensionPx, coroutineScope) {
                { files ->
                    if (files.isNotEmpty()) {
                        coroutineScope.launch(Dispatchers.IO) {
                            val encoded =
                                files.mapNotNull { file ->
                                    encodeHighResDroppedFile(file, maxDimensionPx)
                                }
                            if (encoded.isNotEmpty()) {
                                withContext(Dispatchers.Main) {
                                    currentOnDrop(encoded)
                                }
                            }
                        }
                    }
                }
            }

        DisposableEffect(maxDimensionPx) {
            val zoneId =
                DesktopExternalDropBridge.register(
                    boundsInWindowDp = { boundsDp },
                    onDragStateChanged = { dragging ->
                        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
                            currentOnDragStateChanged(dragging)
                        } else {
                            javax.swing.SwingUtilities.invokeLater { currentOnDragStateChanged(dragging) }
                        }
                    },
                    onDropFiles = handleFiles,
                )
            onDispose {
                DesktopExternalDropBridge.unregister(zoneId)
            }
        }

        val target =
            remember(maxDimensionPx, coroutineScope) {
                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) {
                        currentOnDragStateChanged(true)
                    }

                    override fun onExited(event: DragAndDropEvent) {
                        currentOnDragStateChanged(false)
                    }

                    override fun onEnded(event: DragAndDropEvent) {
                        currentOnDragStateChanged(false)
                    }

                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        currentOnDragStateChanged(false)
                        val dragData = event.dragData()
                        if (dragData !is DragData.FilesList) return false
                        val files = dragData.readFiles().mapNotNull(::uriStringToFile)
                        if (files.isEmpty()) return false
                        handleFiles(files)
                        return true
                    }
                }
            }

        this
            .onGloballyPositioned { coords ->
                boundsDp =
                    if (coords.isAttached) {
                        val px = coords.boundsInWindow()
                        Rect(
                            left = px.left / density,
                            top = px.top / density,
                            right = px.right / density,
                            bottom = px.bottom / density,
                        )
                    } else {
                        null
                    }
            }.dragAndDropTarget(
                shouldStartDragAndDrop = { event -> event.dragData() is DragData.FilesList },
                target = target,
            )
    }

private fun uriStringToFile(fileUri: String): File? =
    runCatching {
        if (fileUri.startsWith("file:")) {
            File(URI(fileUri))
        } else {
            File(fileUri)
        }
    }.getOrNull()

private fun encodeStandardDroppedFile(file: File): ByteArray? =
    try {
        val originalImage = ImageIO.read(file) ?: return null
        val maxDimension = 800.0
        val scale = minOf(1.0, maxDimension / maxOf(originalImage.width, originalImage.height))
        val newWidth = (originalImage.width * scale).toInt().coerceAtLeast(1)
        val newHeight = (originalImage.height * scale).toInt().coerceAtLeast(1)

        val resizedImage = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB)
        val g = resizedImage.createGraphics()
        g.drawImage(originalImage, 0, 0, newWidth, newHeight, null)
        g.dispose()

        val baos = ByteArrayOutputStream()
        ImageIO.write(resizedImage, "jpg", baos)
        baos.toByteArray()
    } catch (_: java.io.IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

private fun encodeHighResDroppedFile(
    file: File,
    maxDimensionPx: Int,
): DroppedImageFile? =
    try {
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
