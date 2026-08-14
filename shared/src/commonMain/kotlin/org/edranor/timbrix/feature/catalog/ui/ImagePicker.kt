package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.runtime.Composable

/**
 * Returns a launcher function that opens a system file picker for images.
 * When an image file is selected, [onImagePicked] is invoked with the raw byte array of the image.
 *
 * @param onImagePicked Callback invoked with the selected image's raw byte array.
 * @return A lambda function that, when invoked, launches the image picker.
 */
@Composable
expect fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit
