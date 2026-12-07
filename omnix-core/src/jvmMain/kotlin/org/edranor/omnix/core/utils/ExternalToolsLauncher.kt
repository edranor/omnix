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

import org.edranor.omnix.core.logging.OmnixLogger
import java.awt.Desktop
import java.io.File
import java.net.URI

actual class ExternalToolsLauncher {
    actual fun listJsonFiles(directoryPath: String): List<String> {
        val dir = java.io.File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".json") }?.map { it.name } ?: emptyList()
    }

    actual fun listTemplates(directoryPath: String): List<String> {
        val dir = File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".omnix") || name.endsWith(".jinja") }?.map { it.name } ?: emptyList()
    }

    /** Creates a template file in the specified directory. */
    actual fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String?,
    ): Boolean {
        val dir = File(directoryPath)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, filename)
        val textToWrite =
            content ?: run {
                val defaultFile = File(dir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
                if (defaultFile.exists()) {
                    defaultFile.readText()
                } else {
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                }
            }
        return try {
            file.writeText(textToWrite)
            true
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to create template $filename", e)
            false
        }
    }

    /** Resets the default template in the specified directory to the factory default. */
    actual fun resetDefaultTemplate(directoryPath: String): Boolean {
        val dir = File(directoryPath)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
        return try {
            file.writeText(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE)
            true
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to reset default template", e)
            false
        }
    }

    /** Ensures that the templates directory exists and cleans up obsolete uncustomized factory templates. */
    actual fun ensureDefaultTemplateExists(directoryPath: String): Boolean {
        val dir = File(directoryPath)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
        if (file.exists()) {
            try {
                val content = file.readText()
                val isFactoryTemplate = content.contains("album title=page_set.name") && content.contains("for el in p.elements")
                val isOutdatedFactoryTemplate = isFactoryTemplate && (!content.contains("show_issue_year") || !content.contains("section_intro_spacing") || !content.contains("footer_center"))
                if (isOutdatedFactoryTemplate && !content.contains("# USER_CUSTOMIZED")) {
                    file.delete()
                }
            } catch (_: Exception) {
                // Non-fatal if read or cleanup fails
            }
        }
        return true
    }

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean = createTemplate(directoryPath, filename, null)

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean {
        val file = File(directoryPath, filename)
        return if (file.exists()) file.delete() else false
    }

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? {
        val file = File(directoryPath, filename)
        if (!file.exists() || !file.isFile) {
            return null
        }
        return try {
            file.readText()
        } catch (e: Exception) {
            null
        }
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        return try {
            val file = File(directoryPath, filename)
            file.parentFile?.mkdirs()
            file.writeText(content)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Checks if a file exists in the specified directory on JVM.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @return true if the file exists, false otherwise.
     */
    actual fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean = File(directoryPath, filename).exists()

    /**
     * Writes binary content to a file on JVM.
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
    ): Boolean {
        return try {
            val file = File(directoryPath, filename)
            file.parentFile?.mkdirs()
            file.writeBytes(content)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Copies a file to a target directory on JVM.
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
    ): Boolean {
        return try {
            val src = File(sourcePath)
            if (!src.exists()) return false
            val dest = File(targetDirectory, targetFilename)
            if (src.canonicalPath == dest.canonicalPath) return true
            dest.parentFile?.mkdirs()
            src.copyTo(dest, overwrite = true)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun isTestingEnvironment(): Boolean {
        return System.getProperty("org.gradle.test.worker") != null ||
            System.getProperty("omnix.test") != null
    }

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean {
        if (isTestingEnvironment()) {
            return true
        }
        return try {
            if (editorPath.isNotBlank() && File(editorPath).exists()) {
                val pb = ProcessBuilder(editorPath, filePath)
                pb.start()
                true
            } else {
                // Fallback to desktop default open if editorPath not set or invalid
                val file = File(filePath)
                if (file.exists()) {
                    openLocalFile(file)
                } else if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(file)
                    true
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to open file $filePath", e)
            false
        }
    }

    private fun openLocalFile(file: File): Boolean {
        val os = System.getProperty("os.name", "").lowercase()
        return try {
            if (os.contains("mac")) {
                val pb = ProcessBuilder("open", file.absolutePath)
                pb.start()
                try {
                    val safePath = file.absolutePath.replace("\"", "\\\"")
                    val script =
                        """
                        tell application "System Events"
                            set appPath to default application of (file "$safePath")
                            set appName to name of appPath
                        end tell
                        tell application appName to activate
                        """.trimIndent()
                    ProcessBuilder("osascript", "-e", script).start()
                } catch (_: Exception) {
                    // Non-fatal if activation script fails
                }
                true
            } else if (os.contains("win")) {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(file)
                    true
                } else {
                    ProcessBuilder("cmd.exe", "/c", "start", "", file.absolutePath).start()
                    true
                }
            } else {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(file)
                    true
                } else {
                    ProcessBuilder("xdg-open", file.absolutePath).start()
                    true
                }
            }
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to open local file ${file.absolutePath}", e)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                try {
                    Desktop.getDesktop().open(file)
                    true
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
        }
    }

    private fun resolveAppSubDir(subPath: String): String {
        if (isTestingEnvironment()) {
            val testDir = File(getTempDir(), "omnix_test_home/$subPath")
            if (!testDir.exists()) {
                testDir.mkdirs()
            }
            return testDir.absolutePath
        }
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, subPath)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        if (dir.exists() && dir.canWrite()) {
            return dir.absolutePath
        }
        val fallback = File(getTempDir(), "omnix_home/$subPath")
        if (!fallback.exists()) {
            fallback.mkdirs()
        }
        return fallback.absolutePath
    }

    actual fun getLayoutsDir(): String = resolveAppSubDir("Documents/Omnix/Config/Layouts")

    /** Gets the directory for reference data profiles and blueprints. */
    actual fun getReferenceDataDir(): String = resolveAppSubDir("Documents/Omnix/Config/ReferenceData")

    /** Gets the directory for importing data files. */
    actual fun getImportDir(): String = resolveAppSubDir("Documents/Omnix/Data/Imports")

    /** Gets the directory for exporting data files. */
    actual fun getExportDir(): String = resolveAppSubDir("Documents/Omnix/Data/Exports")

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    /** Gets the directory for generated album and report files. */
    actual fun getGeneratedReportsDir(): String = resolveAppSubDir("Documents/Omnix/Data/Generated")

    actual fun getDefaultTemplatesDir(): String = resolveAppSubDir("Documents/Omnix/Config/Templates")

    actual fun getDefaultPluginsDir(): String = resolveAppSubDir("Documents/Omnix/Config/Plugins")

    actual fun launchUrl(url: String): Boolean {
        if (isTestingEnvironment()) {
            return true
        }
        return try {
            if (url.startsWith("file://")) {
                val rawPath = url.removePrefix("file://")
                val decodedPath =
                    try {
                        java.net.URLDecoder.decode(rawPath, "UTF-8")
                    } catch (_: Exception) {
                        rawPath
                    }
                val file = File(decodedPath).takeIf { it.exists() } ?: File(rawPath)
                if (file.exists()) {
                    return openLocalFile(file)
                }
            }
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                val safeUrl = url.trim().replace(" ", "%20").replace("\n", "").replace("\r", "")
                Desktop.getDesktop().browse(URI(safeUrl))
                true
            } else {
                false
            }
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to open url $url", e)
            false
        }
    }

    private fun resolveCommandArg(arg: String): String {
        val f = File(arg)
        if (f.isAbsolute || f.exists()) return arg
        val inPlugins = File("plugins", arg)
        if (inPlugins.exists()) return inPlugins.absolutePath
        val inDefaultPlugins = File(getDefaultPluginsDir(), arg)
        if (inDefaultPlugins.exists()) return inDefaultPlugins.absolutePath
        return arg
    }

    /** Launches an external command/executable with arguments and optional environment. */
    actual fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String>,
    ): Boolean {
        return try {
            val commandList =
                buildList {
                    add(executable)
                    addAll(args.map { resolveCommandArg(it) })
                }
            val pb = ProcessBuilder(commandList)
            if (environment.isNotEmpty()) {
                pb.environment().putAll(environment)
            }
            val process = pb.inheritIO().start()
            ProcessRegistry.register(process)
            true
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to launch command $executable", e)
            false
        }
    }

    private fun writeStdinSilently(
        process: Process,
        stdin: String,
    ) {
        try {
            process.outputStream.bufferedWriter().use { writer ->
                writer.write(stdin)
                writer.flush()
            }
        } catch (_: Exception) {
            // Ignore broken pipe or closed stream if child process closed stdin or exited early
        }
    }

    private fun readProcessOutput(process: Process): String {
        return process.inputStream.bufferedReader().use { it.readText() }
    }

    /** Executes an external plugin script communicating via stdin/stdout. */
    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
        environment: Map<String, String>,
    ): String? {
        return try {
            val resolvedExecutable = resolveCommandArg(executable)
            val resolvedArgs = args.map { resolveCommandArg(it) }
            val commandList = mutableListOf(resolvedExecutable)
            commandList.addAll(resolvedArgs)
            val dir = if (!workingDir.isNullOrBlank()) File(workingDir) else File(getDefaultPluginsDir())
            val pb =
                ProcessBuilder(commandList)
                    .directory(dir)
                    .redirectErrorStream(true) // merge stderr into stdout for diagnostics
            if (environment.isNotEmpty()) {
                pb.environment().putAll(environment)
            }
            val process = pb.start()
            ProcessRegistry.register(process)

            try {
                val stdinThread =
                    kotlin.concurrent.thread(start = true, isDaemon = true, name = "PluginStdinWriter") {
                        writeStdinSilently(process, stdin)
                    }
                val outputReader =
                    java.util.concurrent.CompletableFuture.supplyAsync {
                        readProcessOutput(process)
                    }
                process.waitFor()
                val output =
                    try {
                        outputReader.get(1500, java.util.concurrent.TimeUnit.MILLISECONDS)
                    } catch (_: Exception) {
                        null
                    }
                try {
                    stdinThread.join(500)
                } catch (_: Exception) {
                }
                output
            } finally {
                ProcessRegistry.unregister(process)
            }
        } catch (e: Exception) {
            OmnixLogger.e("ExternalToolsLauncher", "Failed to execute plugin $executable", e)
            null
        }
    }

    /** Checks whether the host platform supports launching and executing local external plugins. */
    actual fun canExecutePlugins(): Boolean = true
}

/**
 * Thread-safe registry for external OS processes spawned by Omnix.
 * Enables clean termination of all child processes upon application shutdown or window close.
 */
object ProcessRegistry {
    private val activeProcesses = java.util.Collections.synchronizedSet(mutableSetOf<Process>())

    /** Registers a newly spawned [Process] to be tracked. */
    fun register(process: Process) {
        activeProcesses.add(process)
        process.onExit().thenAccept {
            activeProcesses.remove(process)
        }
    }

    /** Unregisters a [Process] that has completed its execution. */
    fun unregister(process: Process) {
        activeProcesses.remove(process)
    }

    /** Returns a snapshot of currently active and tracked [Process] handles. */
    fun getActiveProcesses(): Set<Process> = synchronized(activeProcesses) { activeProcesses.toSet() }

    /**
     * Gracefully terminates all active registered processes, escalating to force-kill
     * if a process does not terminate within [gracePeriodMs].
     */
    fun terminateAll(gracePeriodMs: Long = 1000L) {
        val targets =
            synchronized(activeProcesses) {
                val list = activeProcesses.toList()
                activeProcesses.clear()
                list
            }
        for (process in targets) {
            terminateProcess(process, gracePeriodMs)
        }
    }

    private fun terminateProcess(
        process: Process,
        gracePeriodMs: Long,
    ) {
        if (!process.isAlive) return
        try {
            process.destroy()
            if (!process.waitFor(gracePeriodMs, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                process.destroyForcibly()
            }
        } catch (_: Exception) {
            process.destroyForcibly()
        }
    }
}
