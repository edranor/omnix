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
 * Default implementation of [PlatformProcessLauncher] delegating to [ExternalToolsLauncher].
 */
class DefaultPlatformProcessLauncher(
    private val launcher: ExternalToolsLauncher = ExternalToolsLauncher(),
) : PlatformProcessLauncher {
    override fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = launcher.launchTextEditor(editorPath, filePath)

    override fun launchUrl(url: String): Boolean = launcher.launchUrl(url)

    override fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String>,
    ): Boolean = launcher.launchCommand(executable, args, environment)

    override fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
    ): String? = launcher.executePlugin(executable, args, stdin, workingDir)

    override val canExecutePlugins: Boolean get() = launcher.canExecutePlugins()
}
