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

package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository

/**
 * Resolves image elements on a printable page for AlbumEasy rendering.
 *
 * AlbumEasy requires all image paths to be relative to the directory containing
 * the album .txt data file. This helper extracts database blobs to the target directory
 * and copies external image files into the target directory, rewriting element image paths
 * to relative filenames.
 */
object PageImageResolver {
    /**
     * Resolves all [PageElementType.IMAGE] elements in [elements], ensuring files exist
     * in [targetDir] and returning updated elements referencing relative filenames.
     *
     * @param elements Elements on the page.
     * @param targetDir Output directory where AlbumEasy files and images reside.
     * @param imageRepository Optional repository for database image blobs.
     * @param externalToolsLauncher Tool launcher for file I/O operations.
     * @return List of elements with relative image paths.
     */
    suspend fun resolveImageElements(
        elements: List<PageElementModel>,
        targetDir: String,
        imageRepository: ImageRepository?,
        externalToolsLauncher: ExternalToolsLauncher,
    ): List<PageElementModel> {
        return elements.map { elem ->
            if (elem.elementType == PageElementType.IMAGE || elem.hasInlineImage) {
                val rawPath = elem.imagePath ?: ""
                if (rawPath.startsWith("db://image/")) {
                    val blobId = rawPath.removePrefix("db://image/")
                    val blobBytes = imageRepository?.getImageBlob(blobId)
                    if (blobBytes != null) {
                        val imgFileName = "img_${blobId.replace("-", "_")}.png"
                        externalToolsLauncher.writeBinaryFile(targetDir, imgFileName, blobBytes)
                        elem.copy(imagePath = imgFileName)
                    } else {
                        elem
                    }
                } else if (rawPath.isNotBlank()) {
                    val cleanPath = rawPath.removePrefix("file://")
                    val fileName = cleanPath.substringAfterLast('/').substringAfterLast('\\')
                    val nameHash = cleanPath.hashCode().toString().replace("-", "n")
                    val cleanFileName = fileName.filter { it.isLetterOrDigit() || it == '.' || it == '_' }
                    val sanitizedName = "ext_${nameHash}_${cleanFileName.ifBlank { "image.png" }}"
                    val copied = externalToolsLauncher.copyFile(cleanPath, targetDir, sanitizedName)
                    if (copied) {
                        elem.copy(imagePath = sanitizedName)
                    } else {
                        elem.copy(imagePath = fileName.ifBlank { rawPath })
                    }
                } else {
                    elem
                }
            } else {
                elem
            }
        }
    }
}
