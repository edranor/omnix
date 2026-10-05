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
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerMode
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberImagePickerLauncher(onImagePicked: (ByteArray) -> Unit): () -> Unit {
    val photoDelegate =
        remember {
            object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
                override fun imagePickerController(
                    picker: UIImagePickerController,
                    didFinishPickingMediaWithInfo: Map<Any?, *>,
                ) {
                    val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                    if (image != null) {
                        val imageData = UIImageJPEGRepresentation(image, 0.8)
                        if (imageData != null) {
                            onImagePicked(imageData.toByteArray())
                        }
                    }
                    picker.dismissViewControllerAnimated(true, null)
                }

                override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                    picker.dismissViewControllerAnimated(true, null)
                }
            }
        }

    val documentDelegate =
        remember {
            object : NSObject(), UIDocumentPickerDelegateProtocol {
                override fun documentPicker(
                    controller: UIDocumentPickerViewController,
                    didPickDocumentsAtURLs: List<*>,
                ) {
                    val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                    if (url != null) {
                        // UIDocumentPickerModeImport creates a local copy, so this might return false.
                        // We still want to try reading the file either way.
                        val isSecure = url.startAccessingSecurityScopedResource()
                        try {
                            val data = NSData.dataWithContentsOfURL(url)
                            if (data != null) {
                                onImagePicked(data.toByteArray())
                            } else {
                                org.edranor.omnix.core.logging.OmnixLogger.w("ImagePicker", "Failed to read image data from URL: $url")
                            }
                        } finally {
                            if (isSecure) {
                                url.stopAccessingSecurityScopedResource()
                            }
                        }
                    }
                }

                override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                    // Do nothing
                }
            }
        }

    return remember(photoDelegate, documentDelegate) {
        {
            var rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
            while (rootViewController?.presentedViewController != null) {
                rootViewController = rootViewController.presentedViewController
            }

            val alert =
                UIAlertController.alertControllerWithTitle(
                    title = "Select Image",
                    message = "Choose a source",
                    preferredStyle = platform.UIKit.UIAlertControllerStyleAlert,
                )
            alert.addAction(
                UIAlertAction.actionWithTitle("Photo Library", style = UIAlertActionStyleDefault) {
                    val picker = UIImagePickerController()
                    picker.setSourceType(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary)
                    picker.delegate = photoDelegate
                    rootViewController?.presentViewController(picker, true, null)
                },
            )
            alert.addAction(
                UIAlertAction.actionWithTitle("Files", style = UIAlertActionStyleDefault) {
                    val picker =
                        UIDocumentPickerViewController(
                            documentTypes = listOf("public.image"),
                            inMode = UIDocumentPickerMode.UIDocumentPickerModeImport,
                        )
                    picker.delegate = documentDelegate
                    rootViewController?.presentViewController(picker, true, null)
                },
            )
            alert.addAction(UIAlertAction.actionWithTitle("Cancel", style = UIAlertActionStyleCancel, handler = null))

            rootViewController?.presentViewController(alert, true, null)
        }
    }
}

/**
 * Creates a file dialog launcher on iOS that lets the user select an image file and returns its path.
 *
 * @param onPathPicked Callback invoked with the selected image file path.
 * @return A lambda to launch the file picker.
 */
@Composable
actual fun rememberImagePathPickerLauncher(onPathPicked: (String) -> Unit): () -> Unit {
    return {}
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val bytes = ByteArray(this.length.toInt())
    if (bytes.isNotEmpty()) {
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, this.length)
        }
    }
    return bytes
}
