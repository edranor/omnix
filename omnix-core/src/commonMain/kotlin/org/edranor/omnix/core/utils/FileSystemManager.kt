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

package org.edranor.omnix.core.utils

/**
 * Interface managing filesystem directory locations and file operations.
 */
interface FileSystemManager {
    /** Lists template files in the directory. */
    fun listTemplates(directoryPath: String): List<String>

    /** Lists JSON files in the directory. */
    fun listJsonFiles(directoryPath: String): List<String>

    /** Deletes the specified file. */
    fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean

    /** Reads file text content. */
    fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String?

    /** Writes text content to file. */
    fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean

    /** Writes binary content to file. */
    fun writeBinaryFile(
        directoryPath: String,
        filename: String,
        content: ByteArray,
    ): Boolean

    /** Checks whether the specified file exists. */
    fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean

    /** Directory for importing data. */
    fun getImportDir(): String

    /** Directory for exporting data. */
    fun getExportDir(): String

    /** Directory storing table and report layouts. */
    fun getLayoutsDir(): String

    /** Directory storing reference data overrides. */
    fun getReferenceDataDir(): String

    /** Platform system temporary directory. */
    fun getTempDir(): String

    /** Default location for generated album reports. */
    fun getGeneratedReportsDir(): String

    /** Default location for AlbumEasy templates. */
    fun getDefaultTemplatesDir(): String

    /** Default location for external plugins. */
    fun getDefaultPluginsDir(): String
}
