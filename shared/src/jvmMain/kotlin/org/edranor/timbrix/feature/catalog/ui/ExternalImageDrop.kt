package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import javax.imageio.ImageIO

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
actual fun Modifier.onExternalImageDrop(
    onDragStateChanged: (Boolean) -> Unit,
    onDrop: (imageBytes: ByteArray) -> Unit,
): Modifier =
    composed {
        val target =
            remember(onDragStateChanged, onDrop) {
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
                        if (dragData is DragData.FilesList) {
                            val files = dragData.readFiles()
                            val firstFileUri = files.firstOrNull()
                            if (firstFileUri != null) {
                                try {
                                    println("Dropped file URI: $firstFileUri")
                                    // Handle file URI vs absolute path
                                    val file =
                                        if (firstFileUri.startsWith("file:/")) {
                                            File(URI(firstFileUri))
                                        } else {
                                            File(firstFileUri)
                                        }

                                    println("Resolved file: ${file.absolutePath}, exists=${file.exists()}")

                                    val originalImage = ImageIO.read(file)
                                    if (originalImage != null) {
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
                                        println("Successfully saved dropped image")
                                        return true
                                    } else {
                                        println("Failed to read image from file: ${file.absolutePath}")
                                    }
                                } catch (e: Exception) {
                                    println("Error processing dropped image: ${e.message}")
                                    e.printStackTrace()
                                }
                            }
                        }
                        return false
                    }
                }
            }

        this.dragAndDropTarget(
            shouldStartDragAndDrop = { event -> event.dragData() is DragData.FilesList },
            target = target,
        )
    }
