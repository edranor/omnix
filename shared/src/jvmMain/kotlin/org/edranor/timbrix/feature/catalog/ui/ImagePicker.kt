package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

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
                kotlinx.coroutines.delay(300)
                javax.swing.SwingUtilities.invokeLater {
                    val activeFrame =
                        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow as? Frame
                            ?: java.awt.Frame.getFrames().firstOrNull { it.isActive }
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
                            } catch (e: Exception) {
                                e.printStackTrace()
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
