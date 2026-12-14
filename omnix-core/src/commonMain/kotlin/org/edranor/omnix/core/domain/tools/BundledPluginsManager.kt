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

package org.edranor.omnix.core.domain.tools

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.supportsLocalPlugins

/**
 * Service managing built-in core plugins bundled in Compose resources,
 * handling extraction to the user's filesystem and registration into Custom Tools.
 *
 * @param fileSystemManager Manages application directory paths and filesystem read/write.
 * @param json JSON serializer for parsing manifest metadata.
 * @param dispatcher Coroutine dispatcher for background I/O operations.
 * @param manifestResourcePath Resource path to the built-in plugins manifest JSON.
 * @param supportsPlugins Whether host platform supports local plugin execution.
 */
class BundledPluginsManager(
    private val fileSystemManager: FileSystemManager,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val manifestResourcePath: String = "files/plugins/manifest.json",
    private val supportsPlugins: Boolean = supportsLocalPlugins,
) {
    @kotlin.concurrent.Volatile
    private var cachedDefinitions: List<BuiltInPluginDefinition>? = null
    private val mutex = Mutex()

    /**
     * Loads the built-in plugins manifest from Compose resources.
     *
     * @return List of available [BuiltInPluginDefinition] entries.
     */
    suspend fun getAvailablePlugins(): List<BuiltInPluginDefinition> =
        withContext(dispatcher) {
            if (!supportsPlugins) {
                return@withContext emptyList()
            }
            cachedDefinitions?.let { return@withContext it }
            mutex.withLock {
                cachedDefinitions?.let { return@withLock it }
                val definitions =
                    try {
                        val raw = BundledResources.readBytes(manifestResourcePath).decodeToString()
                        val parsed = json.decodeFromString<List<BuiltInPluginDefinition>>(raw)
                        cachedDefinitions = parsed
                        parsed
                    } catch (e: Exception) {
                        OmnixLogger.e("BundledPluginsManager", "Failed to load or parse plugins manifest: ${e.message}", e)
                        emptyList()
                    }
                definitions
            }
        }

    /**
     * Unpacks bundled plugin files from Compose resources to the user's plugins directory.
     *
     * @param overwrite If false, skips files that already exist on disk to preserve user changes.
     * @return Number of files successfully extracted or updated.
     */
    suspend fun extractPlugins(overwrite: Boolean = false): Int =
        withContext(dispatcher) {
            if (!supportsPlugins) {
                return@withContext 0
            }
            val plugins = getAvailablePlugins()
            val targetDir = fileSystemManager.getDefaultPluginsDir()
            val allFiles = plugins.flatMap { it.files }.distinct()
            var extractedCount = 0

            for (relPath in allFiles) {
                if (extractFile(targetDir, relPath, overwrite)) {
                    extractedCount++
                }
            }
            extractedCount
        }

    private suspend fun extractFile(
        targetDir: String,
        relPath: String,
        overwrite: Boolean,
    ): Boolean =
        withContext(dispatcher) {
            val bytes = BundledResources.readBytes("files/plugins/$relPath")
            if (!overwrite && fileSystemManager.fileExists(targetDir, relPath)) {
                if (relPath.startsWith("samples/")) {
                    return@withContext false
                }
                val existingText = fileSystemManager.readTextFile(targetDir, relPath)
                if (existingText != null && existingText == bytes.decodeToString()) {
                    return@withContext false
                }
            }
            try {
                val success = fileSystemManager.writeBinaryFile(targetDir, relPath, bytes)
                if (!success) {
                    OmnixLogger.w("BundledPluginsManager", "Failed to write $relPath to $targetDir")
                }
                success
            } catch (e: Exception) {
                OmnixLogger.e("BundledPluginsManager", "Failed to extract $relPath: ${e.message}", e)
                false
            }
        }

    /**
     * Creates a [CustomTool] domain model pre-configured from a built-in plugin definition.
     *
     * @param plugin The built-in plugin metadata.
     * @return A ready-to-save [CustomTool] instance.
     */
    fun createCustomTool(plugin: BuiltInPluginDefinition): CustomTool {
        return CustomTool(
            id = plugin.id,
            name = plugin.name,
            type = CustomToolType.LOCAL_PLUGIN,
            path = plugin.executable,
            arguments = plugin.arguments,
            showInRowMenu = plugin.showInRowMenu,
            showInTableContext = plugin.showInTableContext,
            showInDetailContext = plugin.showInDetailContext,
            hook = plugin.hook,
            outputExtension = plugin.outputExtension,
            inputFields = plugin.inputFields,
            categories = plugin.categories,
        )
    }

    /**
     * Checks if a built-in plugin is currently configured in the user's custom tools list.
     *
     * @param plugin The plugin to check.
     * @param configuredTools Currently configured custom tools.
     * @return true if an existing tool matches this built-in plugin ID or name/argument signature.
     */
    fun isPluginInstalled(
        plugin: BuiltInPluginDefinition,
        configuredTools: List<CustomTool>,
    ): Boolean {
        return configuredTools.any { it.id == plugin.id || (it.name == plugin.name && it.arguments == plugin.arguments) }
    }

    /**
     * Backfills default `categories` onto already-installed built-in plugins whose persisted
     * configuration predates category scoping.
     */
    suspend fun syncBuiltInCategories(customToolsManager: CustomToolsManager) {
        val manifest = getAvailablePlugins().associateBy { it.id }
        if (manifest.isEmpty()) return
        for (tool in customToolsManager.tools.value) {
            val builtIn = manifest[tool.id] ?: continue
            if (tool.categories.isEmpty() && builtIn.categories.isNotEmpty()) {
                customToolsManager.updateTool(tool.copy(categories = builtIn.categories))
            }
        }
    }
}
