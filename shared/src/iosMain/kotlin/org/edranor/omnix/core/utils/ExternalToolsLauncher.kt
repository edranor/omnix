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

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = false

    actual fun getLayoutsDir(): String {
        return ""
    }

    actual fun getTransferDir(): String {
        return ""
    }

    actual fun getTempDir(): String {
        return platform.Foundation.NSTemporaryDirectory()
    }

    actual fun getDefaultEditorTempDir(): String {
        val paths =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            )
        val documentDirectory =
            paths.firstOrNull()?.toString() ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Omnix/tmp"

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
        val dir = "$documentDirectory/Omnix/Templates"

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
        val dir = "$documentDirectory/Omnix/Plugins"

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

    actual fun launchCommand(
        executable: String,
        args: List<String>,
    ): Boolean {
        return false
    }

    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
    ): String? {
        return null
    }
}
