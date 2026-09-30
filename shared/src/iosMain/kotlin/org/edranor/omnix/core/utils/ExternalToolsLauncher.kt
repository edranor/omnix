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

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
actual class ExternalToolsLauncher {
    actual fun listJsonFiles(directoryPath: String): List<String> = emptyList()

    actual fun listTemplates(directoryPath: String): List<String> = emptyList()

    /** Creates a template file in the specified directory. */
    actual fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String?,
    ): Boolean = false

    /** Resets the default template in the specified directory to the factory default. */
    actual fun resetDefaultTemplate(directoryPath: String): Boolean = false

    /** Ensures that default.jinja exists in the specified directory. */
    actual fun ensureDefaultTemplateExists(directoryPath: String): Boolean = false

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? = null

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean = false

    /**
     * Checks if a file exists in the specified directory on iOS.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @return true if the file exists, false otherwise.
     */
    actual fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean = platform.Foundation.NSFileManager.defaultManager.fileExistsAtPath("$directoryPath/$filename")

    /**
     * Writes binary content to a file on iOS.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @param content Binary byte array content.
     * @return true if successful, false otherwise.
     */
    actual fun writeBinaryFile(
        directoryPath: String,
        filename: String,
        content: ByteArray,
    ): Boolean = false

    /**
     * Copies a file to a target directory on iOS.
     *
     * @param sourcePath Path to the source file.
     * @param targetDirectory Directory to copy the file into.
     * @param targetFilename Destination file name.
     * @return true if successful, false otherwise.
     */
    actual fun copyFile(
        sourcePath: String,
        targetDirectory: String,
        targetFilename: String,
    ): Boolean = false

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = false

    actual fun getLayoutsDir(): String {
        return ""
    }

    /** Gets the directory for reference data profiles and blueprints. */
    actual fun getReferenceDataDir(): String {
        return ""
    }

    /** Gets the directory for importing data files. */
    actual fun getImportDir(): String {
        return ""
    }

    /** Gets the directory for exporting data files. */
    actual fun getExportDir(): String {
        return ""
    }

    actual fun getTempDir(): String {
        return platform.Foundation.NSTemporaryDirectory()
    }

    /** Gets the directory for generated album and report files. */
    actual fun getGeneratedReportsDir(): String {
        val paths =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            )
        val documentDirectory =
            paths.firstOrNull()?.toString() ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Omnix/Data/Generated"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }

    actual fun getDefaultTemplatesDir(): String {
        val documentDirectory =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            ).firstOrNull() as? String ?: "."
        val dir = "$documentDirectory/Omnix/Config/Templates"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }

    actual fun getDefaultPluginsDir(): String {
        val documentDirectory =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            ).firstOrNull() as? String ?: "."
        val dir = "$documentDirectory/Omnix/Config/Plugins"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }
        return dir
    }

    actual fun launchUrl(url: String): Boolean {
        // Implementation for iOS using UIApplication.sharedApplication().openURL() could go here
        return false
    }

    /** Launches an external command/executable with arguments and optional environment. */
    actual fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String>,
    ): Boolean {
        return false
    }

    /** Executes an external plugin script communicating via stdin/stdout. */
    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
    ): String? {
        return null
    }
}
