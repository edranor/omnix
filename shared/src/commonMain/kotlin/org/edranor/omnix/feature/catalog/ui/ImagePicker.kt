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

/**
 * Returns a launcher function that opens a system file picker for images.
 * When an image file is selected, [onPathPicked] is invoked with the absolute file path of the image.
 *
 * @param onPathPicked Callback invoked with the selected image's absolute file path.
 * @return A lambda function that, when invoked, launches the image picker.
 */
@Composable
expect fun rememberImagePathPickerLauncher(onPathPicked: (String) -> Unit): () -> Unit
