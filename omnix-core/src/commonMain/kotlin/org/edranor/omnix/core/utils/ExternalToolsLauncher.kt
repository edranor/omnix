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
 * Expected file operations for interacting with physical files and external tools.
 */
expect class ExternalToolsLauncher() {
    /**
     * Lists the names of all `.jinja` template files in the given directory path.
     */
    fun listTemplates(directoryPath: String): List<String>

    /**
     * Lists the names of all `.json` files in the given directory path.
     *
     * @param directoryPath Absolute path to the directory.
     * @return List of JSON file names.
     */
    fun listJsonFiles(directoryPath: String): List<String>

    /**
     * Creates a template in the target directory with custom or default content.
     * If content is null, copies the user's active `default.jinja` (or factory default).
     * @return true if successful, false if failed.
     */
    fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String? = null,
    ): Boolean

    /**
     * Resets or overwrites `default.jinja` in the target directory with the pristine factory default.
     * @return true if successful, false otherwise.
     */
    fun resetDefaultTemplate(directoryPath: String): Boolean

    /**
     * Ensures that `default.jinja` exists in the target directory, creating it from the factory default if missing.
     * @return true if default template exists or was created, false otherwise.
     */
    fun ensureDefaultTemplateExists(directoryPath: String): Boolean

    /**
     * Copies a bundled default template to the target directory.
     * @return true if successful, false if it already exists or failed.
     */
    fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean

    /**
     * Deletes the specified file in the given directory.
     */
    fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean

    /**
     * Reads the contents of a text file.
     * @return The file contents as a string, or null if the file doesn't exist or an error occurs.
     */
    fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String?

    /**
     * Writes text content to a file.
     * @return true if successful, false otherwise.
     */
    fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean

    /**
     * Checks whether a file exists in the directory.
     * @return true if the file exists, false otherwise.
     */
    fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean

    /**
     * Writes binary content to a file.
     * @return true if successful, false otherwise.
     */
    fun writeBinaryFile(
        directoryPath: String,
        filename: String,
        content: ByteArray,
    ): Boolean

    /**
     * Copies a file to a target directory.
     *
     * @param sourcePath Path to the source file.
     * @param targetDirectory Directory to copy the file into.
     * @param targetFilename Destination file name.
     * @return true if successful, false otherwise.
     */
    fun copyFile(
        sourcePath: String,
        targetDirectory: String,
        targetFilename: String,
    ): Boolean

    /**
     * Launches the specified file in the text editor executable.
     * If editorPath is empty, it may fall back to the OS default opener or fail.
     * @return true if launched successfully.
     */
    fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean

    /**
     * Gets the default directory used for incoming import files.
     */
    fun getImportDir(): String

    /**
     * Gets the default directory used for outgoing exported files.
     */
    fun getExportDir(): String

    /**
     * Gets the directory used for storing table and report layouts.
     *
     * @return Path string to the layouts directory.
     */
    fun getLayoutsDir(): String

    /**
     * Gets the directory used for storing reference data JSON overrides.
     */
    fun getReferenceDataDir(): String

    /**
     * Gets the platform system temporary files directory.
     *
     * @return Path string to the temporary directory.
     */
    fun getTempDir(): String

    /**
     * Gets the default location for generated album and report files (e.g., Documents/Omnix/Data/Generated).
     */
    fun getGeneratedReportsDir(): String

    /**
     * Gets the default location for templates (e.g., Documents/Omnix/Config/Templates).
     */
    fun getDefaultTemplatesDir(): String

    /**
     * Gets the default location for plugins (e.g., Documents/Omnix/Config/Plugins).
     */
    fun getDefaultPluginsDir(): String

    /**
     * Launches a URL in the default web browser.
     */
    fun launchUrl(url: String): Boolean

    /**
     * Launches an external command/executable with arguments.
     */
    fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String> = emptyMap(),
    ): Boolean

    /**
     * Executes a plugin and returns its stdout output.
     */
    fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String? = null,
        environment: Map<String, String> = emptyMap(),
    ): String?

    /**
     * Checks whether the host platform supports launching and executing local external plugins.
     */
    fun canExecutePlugins(): Boolean
}
