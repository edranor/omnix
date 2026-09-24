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

package org.edranor.omnix.feature.reports.domain

import java.io.File

actual class AlbumEasyRunner {
    actual fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): AlbumEasyResult {
        if (executablePath.isBlank() || sourceFilePath.isBlank()) return AlbumEasyResult(false, "Executable or source file path is blank")

        val executable = File(executablePath)
        val sourceFile = File(sourceFilePath)

        if (!executable.exists()) return AlbumEasyResult(false, "Executable not found at path: $executablePath")
        if (!sourceFile.exists()) return AlbumEasyResult(false, "Source file not found at path: $sourceFilePath")

        return try {
            val processBuilder = ProcessBuilder(executable.absolutePath, "-c", sourceFile.absolutePath)
            processBuilder.directory(sourceFile.parentFile)

            // Fix for Linux: AlbumEasy raw binary needs bundled Qt libraries.
            val libDir = File(executable.parentFile, "qt")
            if (libDir.exists() && libDir.isDirectory) {
                val env = processBuilder.environment()
                val lib = libDir.absolutePath
                env["LD_PRELOAD"] = "$lib/libQt5Core.so.5 $lib/libQt5DBus.so.5 $lib/libQt5Gui.so.5 " +
                    "$lib/libQt5Help.so.5 $lib/libQt5PrintSupport.so.5 $lib/libQt5Sql.so.5 " +
                    "$lib/libQt5Network.so.5 $lib/libQt5Widgets.so.5 $lib/libQt5XcbQpa.so.5 " +
                    "$lib/libicui18n.so.56 $lib/libicuuc.so.56 $lib/libicudata.so.56"
                env["QT_PLUGIN_PATH"] = "$lib/plugins"
                env["QT_QPA_PLATFORM_PLUGIN_PATH"] = "$lib/plugins/platforms"
            }

            processBuilder.redirectErrorStream(true) // Merge error stream into input stream

            val process = processBuilder.start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()

            val hasSyntaxError =
                output.contains("Warnings/Errors in file", ignoreCase = true) ||
                    output.contains("Error:", ignoreCase = true) ||
                    output.contains("Error in line", ignoreCase = true)

            if (exitCode == 0 && !hasSyntaxError) {
                AlbumEasyResult(true, output.ifBlank { "Success" })
            } else {
                AlbumEasyResult(false, output.ifBlank { "AlbumEasy exited with code $exitCode" })
            }
        } catch (e: java.io.IOException) {
            AlbumEasyResult(false, "IO Exception occurred: ${e.message}")
        } catch (e: InterruptedException) {
            AlbumEasyResult(false, "Interrupted: ${e.message}")
        } catch (e: SecurityException) {
            // Suppress
            AlbumEasyResult(false, "Exception occurred: ${e.message}")
        }
    }

    /**
     * Executes AlbumEasy GUI with the given source `.txt` file loaded.
     */
    actual fun openInGui(
        executablePath: String,
        sourceFilePath: String,
    ): AlbumEasyResult {
        if (executablePath.isBlank() || sourceFilePath.isBlank()) return AlbumEasyResult(false, "Executable or source file path is blank")

        val executable = File(executablePath)
        val sourceFile = File(sourceFilePath)

        if (!executable.exists()) return AlbumEasyResult(false, "Executable not found at path: $executablePath")
        if (!sourceFile.exists()) return AlbumEasyResult(false, "Source file not found at path: $sourceFilePath")

        return try {
            try {
                java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
                    java.awt.datatransfer.StringSelection(sourceFile.absolutePath),
                    null,
                )
            } catch (e: Exception) {
                // ignore clipboard errors
            }

            val processBuilder = ProcessBuilder(executable.absolutePath)
            processBuilder.directory(sourceFile.parentFile)

            // Fix for Linux: AlbumEasy raw binary needs bundled Qt libraries.
            val libDir = File(executable.parentFile, "qt")
            if (libDir.exists() && libDir.isDirectory) {
                val env = processBuilder.environment()
                val lib = libDir.absolutePath
                env["LD_PRELOAD"] = "$lib/libQt5Core.so.5 $lib/libQt5DBus.so.5 $lib/libQt5Gui.so.5 " +
                    "$lib/libQt5Help.so.5 $lib/libQt5PrintSupport.so.5 $lib/libQt5Sql.so.5 " +
                    "$lib/libQt5Network.so.5 $lib/libQt5Widgets.so.5 $lib/libQt5XcbQpa.so.5 " +
                    "$lib/libicui18n.so.56 $lib/libicuuc.so.56 $lib/libicudata.so.56"
                env["QT_PLUGIN_PATH"] = "$lib/plugins"
                env["QT_QPA_PLATFORM_PLUGIN_PATH"] = "$lib/plugins/platforms"
            }

            processBuilder.start()
            AlbumEasyResult(true, "Successfully launched AlbumEasy GUI")
        } catch (e: Exception) {
            AlbumEasyResult(false, "Failed to launch GUI: ${e.message}")
        }
    }
}
