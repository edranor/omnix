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

package org.edranor.omnix.feature.catalog.domain

import java.io.File

/**
 * Helper utility for resolving and validating importable image files, data files, and SQLite databases.
 */
object BulkImportFileFilter {
    /**
     * File extensions supported for catalog image imports.
     */
    val SUPPORTED_IMAGE_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp")

    /**
     * File extensions supported for data imports (CSV, JSON).
     */
    val SUPPORTED_DATA_EXTENSIONS: Set<String> = setOf("csv", "json")

    /**
     * Standard file extension for Omnix SQLite database files.
     */
    const val DATABASE_EXTENSION: String = "db"

    /**
     * Case-insensitive filename ordering with an ordinal (uppercase-first) tie-breaker.
     */
    val FILE_NAME_ORDER: Comparator<String> =
        compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { it }.thenBy { it }

    /**
     * Checks if the provided file is a valid image based on its extension.
     *
     * @param file The file to inspect.
     * @return `true` if the file has a supported image extension; `false` otherwise.
     */
    fun isSupportedImageFile(file: File): Boolean {
        return file.isFile && file.extension.lowercase() in SUPPORTED_IMAGE_EXTENSIONS
    }

    /**
     * Checks if the provided file is a valid data file (CSV or JSON).
     *
     * @param file The file to inspect.
     * @return `true` if the file has a supported data extension; `false` otherwise.
     */
    fun isSupportedDataFile(file: File): Boolean {
        return file.isFile && file.extension.lowercase() in SUPPORTED_DATA_EXTENSIONS
    }

    /**
     * Checks if the provided file has a SQLite database extension.
     *
     * @param file The file to inspect.
     * @return `true` if the file is a database file; `false` otherwise.
     */
    fun isDatabaseFile(file: File): Boolean {
        return file.isFile && file.extension.lowercase() == DATABASE_EXTENSION
    }

    /**
     * Resolves the list of image files to import based on user selection.
     * If a single file is selected, expands to all supported images in its parent directory.
     *
     * @param selectedFiles Array of files selected by the user.
     * @return List of matching [File] instances ready for import.
     */
    fun resolveImagesToProcess(selectedFiles: Array<File>?): List<File> {
        if (selectedFiles.isNullOrEmpty()) return emptyList()

        return if (selectedFiles.size == 1) {
            val singleFile = selectedFiles.first()
            singleFile.parentFile?.listFiles()?.filter { isSupportedImageFile(it) } ?: emptyList()
        } else {
            selectedFiles.filter { isSupportedImageFile(it) }
        }
    }

    /**
     * Lists all supported data file names within a given directory.
     *
     * @param directory The folder to search within.
     * @return List of filenames matching supported data extensions.
     */
    fun resolveAvailableDataFiles(directory: File): List<String> {
        if (!directory.exists() || !directory.isDirectory) return emptyList()
        return directory.listFiles { file -> isSupportedDataFile(file) }
            ?.map { it.name }
            ?.sortedWith(FILE_NAME_ORDER)
            ?: emptyList()
    }

    /**
     * Lists all SQLite database file names within a given directory.
     *
     * @param directory The folder to search within.
     * @return List of database filenames.
     */
    fun resolveAvailableDatabaseFiles(directory: File): List<String> {
        if (!directory.exists() || !directory.isDirectory) return emptyList()
        return directory.listFiles { file -> isDatabaseFile(file) }
            ?.map { it.name }
            ?.sortedWith(FILE_NAME_ORDER)
            ?: emptyList()
    }
}
