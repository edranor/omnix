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
 * Default implementation of [FileSystemManager] delegating to [ExternalToolsLauncher].
 */
class DefaultFileSystemManager(
    private val launcher: ExternalToolsLauncher = ExternalToolsLauncher(),
) : FileSystemManager {
    override fun listTemplates(directoryPath: String): List<String> = launcher.listTemplates(directoryPath)

    override fun listJsonFiles(directoryPath: String): List<String> = launcher.listJsonFiles(directoryPath)

    override fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean = launcher.deleteFile(directoryPath, filename)

    override fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? = launcher.readTextFile(directoryPath, filename)

    override fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean = launcher.writeTextFile(directoryPath, filename, content)

    override fun writeBinaryFile(
        directoryPath: String,
        filename: String,
        content: ByteArray,
    ): Boolean = launcher.writeBinaryFile(directoryPath, filename, content)

    override fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean = launcher.fileExists(directoryPath, filename)

    override fun getImportDir(): String = launcher.getImportDir()

    override fun getExportDir(): String = launcher.getExportDir()

    override fun getLayoutsDir(): String = launcher.getLayoutsDir()

    override fun getReferenceDataDir(): String = launcher.getReferenceDataDir()

    override fun getTempDir(): String = launcher.getTempDir()

    override fun getGeneratedReportsDir(): String = launcher.getGeneratedReportsDir()

    override fun getDefaultTemplatesDir(): String = launcher.getDefaultTemplatesDir()

    override fun getDefaultPluginsDir(): String = launcher.getDefaultPluginsDir()
}
