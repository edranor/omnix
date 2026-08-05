package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame

@Composable
actual fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit {
    return {
        val dialog = FileDialog(null as Frame?, "Select Item Image", FileDialog.LOAD)
        dialog.file = "*.png;*.jpg;*.jpeg;*.gif;*.webp"
        dialog.isVisible = true
        val selectedFile = dialog.files.firstOrNull()
        if (selectedFile != null && selectedFile.exists()) {
            val bytes = selectedFile.readBytes()
            onImagePicked(bytes)
        }
    }
}
