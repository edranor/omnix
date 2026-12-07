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
    ): String? {
        // Stub for Android
        return null
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        // Stub for Android
        return false
    }

    /**
     * Checks if a file exists in the specified directory on Android.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @return true if the file exists, false otherwise.
     */
    actual fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean = java.io.File(directoryPath, filename).exists()

    /**
     * Writes binary content to a file on Android.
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
     * Copies a file to a target directory on Android.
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
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Config/Layouts")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    /** Gets the directory for reference data profiles and blueprints. */
    actual fun getReferenceDataDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Config/ReferenceData")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    /** Gets the directory for importing data files. */
    actual fun getImportDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Data/Imports")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    /** Gets the directory for exporting data files. */
    actual fun getExportDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Data/Exports")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    /** Gets the directory for generated album and report files. */
    actual fun getGeneratedReportsDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Data/Generated")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultTemplatesDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Config/Templates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultPluginsDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Config/Plugins")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun launchUrl(url: String): Boolean {
        // Implementation would use Context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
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

    /** Executes an external plugin script communicating via stdin/stdout (not supported on Android). */
    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
        environment: Map<String, String>,
    ): String? {
        return null
    }

    /** Checks whether the host platform supports launching and executing local external plugins. */
    actual fun canExecutePlugins(): Boolean = false
}
