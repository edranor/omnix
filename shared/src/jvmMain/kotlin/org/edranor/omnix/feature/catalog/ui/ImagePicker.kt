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

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.SwingUtilities

@Composable
actual fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit {
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val (errorPath, setErrorPath) = remember { mutableStateOf<String?>(null) }

    if (errorPath != null) {
        AlertDialog(
            onDismissRequest = { setErrorPath(null) },
            title = { Text("File Not Found") },
            text = {
                Text(
                    "File does not exist or could not be read.\n\nPath:\n$errorPath\n\n" +
                        "Please check that the file path does not contain emojis or other unsupported non-standard characters.",
                )
            },
            confirmButton = {
                TextButton(onClick = { setErrorPath(null) }) {
                    Text("OK")
                }
            },
        )
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember(scope) {
        {
            scope.launch {
                delay(300)
                SwingUtilities.invokeLater {
                    val activeFrame =
                        java.awt.Frame.getFrames().firstOrNull { it.isActive }
                            ?: java.awt.Frame.getFrames().firstOrNull { it.isShowing && it.title.isNotEmpty() }

                    val dialog = FileDialog(activeFrame, "Select Item Image", FileDialog.LOAD)
                    dialog.isAlwaysOnTop = true
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val fname = dialog.file
                    val selectedFile =
                        dialog.files.firstOrNull()
                            ?: if (!dir.isNullOrBlank() && !fname.isNullOrBlank()) {
                                File(dir, fname)
                            } else {
                                null
                            }

                    if (selectedFile != null) {
                        if (selectedFile.exists() && selectedFile.isFile) {
                            try {
                                val bytes = selectedFile.readBytes()
                                currentOnImagePicked(bytes)
                            } catch (e: java.io.IOException) {
                            } catch (e: SecurityException) {
                                // Suppress
                            }
                        } else {
                            setErrorPath(selectedFile.absolutePath)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Creates a file dialog launcher on JVM that lets the user select an image file and returns its path.
 *
 * @param onPathPicked Callback invoked with the selected absolute image file path.
 * @return A lambda to launch the file picker dialog.
 */
@Composable
actual fun rememberImagePathPickerLauncher(onPathPicked: (String) -> Unit): () -> Unit {
    val currentOnPathPicked by rememberUpdatedState(onPathPicked)
    val (errorPath, setErrorPath) = remember { mutableStateOf<String?>(null) }

    if (errorPath != null) {
        AlertDialog(
            onDismissRequest = { setErrorPath(null) },
            title = { Text("File Not Found") },
            text = {
                Text(
                    "File does not exist or could not be read.\n\nPath:\n$errorPath\n\n" +
                        "Please check that the file path does not contain unsupported characters.",
                )
            },
            confirmButton = {
                TextButton(onClick = { setErrorPath(null) }) {
                    Text("OK")
                }
            },
        )
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember(scope) {
        {
            scope.launch {
                delay(300)
                SwingUtilities.invokeLater {
                    val activeFrame =
                        java.awt.Frame.getFrames().firstOrNull { it.isActive }
                            ?: java.awt.Frame.getFrames().firstOrNull { it.isShowing && it.title.isNotEmpty() }

                    val dialog = FileDialog(activeFrame, "Select Image File", FileDialog.LOAD)
                    dialog.isAlwaysOnTop = true
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val fname = dialog.file
                    val selectedFile =
                        dialog.files.firstOrNull()
                            ?: if (!dir.isNullOrBlank() && !fname.isNullOrBlank()) {
                                File(dir, fname)
                            } else {
                                null
                            }

                    if (selectedFile != null) {
                        if (selectedFile.exists() && selectedFile.isFile) {
                            currentOnPathPicked(selectedFile.absolutePath)
                        } else {
                            setErrorPath(selectedFile.absolutePath)
                        }
                    }
                }
            }
        }
    }
}
