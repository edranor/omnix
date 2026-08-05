package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit {
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    return remember {
        {
            println("[ImagePicker] Opening FileDialog...")
            val dialog = FileDialog(null as Frame?, "Select Item Image", FileDialog.LOAD)
            dialog.isVisible = true
            val dir = dialog.directory
            val fname = dialog.file
            println("[ImagePicker] FileDialog closed. dir='$dir', fname='$fname', filesCount=${dialog.files.size}")
            val selectedFile =
                dialog.files.firstOrNull()
                    ?: if (!dir.isNullOrBlank() && !fname.isNullOrBlank()) {
                        File(dir, fname)
                    } else {
                        null
                    }
            println("[ImagePicker] Resolved selectedFile: $selectedFile (exists=${selectedFile?.exists()})")
            if (selectedFile != null && selectedFile.exists() && selectedFile.isFile) {
                try {
                    val bytes = selectedFile.readBytes()
                    println("[ImagePicker] Read ${bytes.size} bytes from file. Invoking onImagePicked...")
                    currentOnImagePicked(bytes)
                } catch (e: Exception) {
                    println("[ImagePicker] Error reading file bytes: ${e.message}")
                    e.printStackTrace()
                }
            }
        }
    }
}
