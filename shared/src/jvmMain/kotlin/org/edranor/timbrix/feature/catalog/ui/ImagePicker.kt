package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit {
    return {
        val dialog = FileDialog(null as Frame?, "Select Item Image", FileDialog.LOAD)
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
        if (selectedFile != null && selectedFile.exists() && selectedFile.isFile) {
            val bytes = selectedFile.readBytes()
            onImagePicked(bytes)
        }
    }
}
