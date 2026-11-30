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
 * Interface managing system process execution, external editors, URLs, and plugins.
 */
interface PlatformProcessLauncher {
    /**
     * Launches the specified file in the text editor executable.
     */
    fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean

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
    ): String?

    /**
     * Indicates whether the host platform can spawn processes and execute local plugins.
     */
    val canExecutePlugins: Boolean get() = false
}
