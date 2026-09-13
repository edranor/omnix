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
     * Launches the specified file in the text editor executable.
     * If editorPath is empty, it may fall back to the OS default opener or fail.
     * @return true if launched successfully.
     */
    fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean

    /**
     * Gets the system temporary directory.
     */
    fun getTransferDir(): String

    /**
     * Gets the directory used for storing table and report layouts.
     *
     * @return Path string to the layouts directory.
     */
    fun getLayoutsDir(): String

    /**
     * Gets the platform system temporary files directory.
     *
     * @return Path string to the temporary directory.
     */
    fun getTempDir(): String

    /**
     * Gets the default location for editor documents (e.g., Documents/Omnix/tmp).
     */
    fun getDefaultEditorTempDir(): String

    /**
     * Gets the default location for templates (e.g., Documents/Omnix/Templates).
     */
    fun getDefaultTemplatesDir(): String

    /**
     * Gets the default location for plugins (e.g., Documents/Omnix/Plugins).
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
    ): Boolean

    /**
     * Executes a plugin and returns its stdout output.
     */
    fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
    ): String?
}
