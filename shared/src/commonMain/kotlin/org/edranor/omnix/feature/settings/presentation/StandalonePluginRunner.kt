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

package org.edranor.omnix.feature.settings.presentation

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.domain.repository.SettingsRepository

private val standalonePluginJson = Json { ignoreUnknownKeys = true }

/**
 * Outcome of executing a standalone or preprocessor plugin via JSON stdin/stdout IPC.
 */
data class StandalonePluginRunResult(
    val isOk: Boolean,
    val message: String? = null,
    val outputPath: String? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
)

@Serializable
internal data class PluginDescriptorResponse(
    val name: String? = null,
    val description: String? = null,
    val inputs: List<PluginInputField> = emptyList(),
)

@Serializable
internal data class StandalonePluginIpcResponse(
    val status: String? = null,
    val success: Boolean? = null,
    val message: String? = null,
    @SerialName("display_message")
    val displayMessageSnake: String? = null,
    val displayMessage: String? = null,
    @SerialName("output_path")
    val outputPath: String? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
    val errorMessage: String? = null,
)

/**
 * Resolves declarative [PluginInputField] definitions for [tool], falling back to the bundled
 * manifest definition with the same [CustomTool.id] if the persisted tool has no stored fields.
 */
internal fun resolveEffectivePluginInputFields(
    tool: CustomTool,
    bundledPlugins: List<BuiltInPluginDefinition>,
): List<PluginInputField> {
    if (tool.inputFields.isNotEmpty()) return tool.inputFields
    return bundledPlugins.firstOrNull { it.id == tool.id }?.inputFields.orEmpty()
}

/**
 * Builds the JSON stdin payload sent to a standalone plugin from [fields] and user-entered [values].
 * When [fields] is empty, [rawJsonOverride] is returned (defaulting to `"{}"`).
 */
internal fun buildPluginStdinPayload(
    fields: List<PluginInputField>,
    values: Map<String, String>,
    rawJsonOverride: String? = null,
): String {
    if (fields.isEmpty()) {
        return rawJsonOverride?.trim()?.ifBlank { "{}" } ?: "{}"
    }
    val entries = linkedMapOf<String, JsonPrimitive>()
    var hasOutputFileField = false
    for (field in fields) {
        val raw = values[field.key]
        if (field.type == PluginInputField.TYPE_OUTPUT_FILE) {
            hasOutputFileField = true
        }
        when (field.type) {
            PluginInputField.TYPE_BOOLEAN -> {
                val boolVal = raw?.trim()?.equals("true", ignoreCase = true) ?: (field.defaultValue?.equals("true", ignoreCase = true) == true)
                entries[field.key] = JsonPrimitive(boolVal)
            }
            else -> {
                val trimmed = raw?.trim().orEmpty()
                if (trimmed.isNotEmpty()) {
                    entries[field.key] = JsonPrimitive(trimmed)
                }
            }
        }
    }
    if (hasOutputFileField) {
        entries["omit_inline_json"] = JsonPrimitive(true)
    }
    return JsonObject(entries).toString()
}

/**
 * Probes a standalone plugin by invoking it with `--describe` (replacing `--ipc` if present) to
 * discover dynamic [PluginInputField] definitions for user-authored plugins not listed in `manifest.json`.
 */
@Suppress("LongParameterList")
internal suspend fun probePluginInputFields(
    tool: CustomTool,
    processLauncher: PlatformProcessLauncher?,
    fileSystemManager: FileSystemManager?,
    bundledPluginsManager: BundledPluginsManager?,
    settingsRepository: SettingsRepository?,
    tokenizeCommandLine: (String) -> List<String>,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): List<PluginInputField> =
    withContext(dispatcher) {
        val launcher = processLauncher ?: return@withContext emptyList()
        if (!launcher.canExecutePlugins) return@withContext emptyList()
        val executable = tool.path.trim()
        if (executable.isEmpty()) return@withContext emptyList()

        bundledPluginsManager?.extractPlugins(overwrite = false)
        val rawArgs = tokenizeCommandLine(tool.arguments).filter { it != "--ipc" }
        val describeArgs = rawArgs + "--describe"
        val workingDir = resolvePluginWorkingDir(settingsRepository, fileSystemManager)

        val stdout =
            runCatching {
                launcher.executePlugin(
                    executable = executable,
                    args = describeArgs,
                    stdin = "",
                    workingDir = workingDir,
                )
            }.getOrNull()

        if (stdout.isNullOrBlank()) return@withContext emptyList()
        val jsonPayload = extractJsonObjectPayload(stdout)
        runCatching {
            standalonePluginJson.decodeFromString(PluginDescriptorResponse.serializer(), jsonPayload).inputs
        }.getOrDefault(emptyList())
    }

/**
 * Executes a standalone or preprocessor [tool] via JSON stdin/stdout IPC on [dispatcher].
 */
@Suppress("LongParameterList")
internal suspend fun executeStandalonePlugin(
    tool: CustomTool,
    fields: List<PluginInputField>,
    inputValues: Map<String, String>,
    rawJsonOverride: String? = null,
    processLauncher: PlatformProcessLauncher?,
    fileSystemManager: FileSystemManager?,
    bundledPluginsManager: BundledPluginsManager?,
    settingsRepository: SettingsRepository?,
    tokenizeCommandLine: (String) -> List<String>,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): StandalonePluginRunResult =
    withContext(dispatcher) {
        val launcher =
            processLauncher
                ?: return@withContext StandalonePluginRunResult(
                    isOk = false,
                    error = "Local plugin execution is not available on this platform.",
                )
        if (!launcher.canExecutePlugins) {
            return@withContext StandalonePluginRunResult(
                isOk = false,
                error = "Local plugins are only supported on desktop platforms.",
            )
        }
        val executable = tool.path.trim()
        if (executable.isEmpty()) {
            return@withContext StandalonePluginRunResult(
                isOk = false,
                error = "Plugin executable path is not configured.",
            )
        }

        bundledPluginsManager?.extractPlugins(overwrite = false)
        val args = tokenizeCommandLine(tool.arguments)
        val workingDir = resolvePluginWorkingDir(settingsRepository, fileSystemManager)
        val stdinJson = buildPluginStdinPayload(fields, inputValues, rawJsonOverride)

        val stdout =
            launcher.executePlugin(
                executable = executable,
                args = args,
                stdin = stdinJson,
                workingDir = workingDir,
            )
        if (stdout.isNullOrBlank()) {
            return@withContext StandalonePluginRunResult(
                isOk = false,
                error = "Plugin '${tool.name}' returned no output. Verify the executable and dependencies are installed.",
            )
        }

        parseStandalonePluginResponse(stdout)
    }

/**
 * Parses a JSON IPC stdout payload from a standalone plugin into a [StandalonePluginRunResult].
 */
internal fun parseStandalonePluginResponse(stdout: String): StandalonePluginRunResult {
    val jsonPayload = extractJsonObjectPayload(stdout)
    val parsed =
        runCatching {
            standalonePluginJson.decodeFromString(StandalonePluginIpcResponse.serializer(), jsonPayload)
        }.getOrElse { err ->
            return StandalonePluginRunResult(
                isOk = false,
                error = "Invalid plugin response: ${err.message ?: stdout.take(240)}",
            )
        }

    val isOk =
        when {
            parsed.status != null -> parsed.status.equals("ok", ignoreCase = true)
            parsed.success != null -> parsed.success
            else -> parsed.error.isNullOrBlank() && parsed.errorMessage.isNullOrBlank()
        }
    val userMessage =
        parsed.message?.ifBlank { null }
            ?: parsed.displayMessage?.ifBlank { null }
            ?: parsed.displayMessageSnake?.ifBlank { null }
    val errorText =
        parsed.error?.ifBlank { null }
            ?: parsed.errorMessage?.ifBlank { null }

    return if (isOk) {
        StandalonePluginRunResult(
            isOk = true,
            message = userMessage ?: "Plugin completed successfully.",
            outputPath = parsed.outputPath?.ifBlank { null },
            warnings = parsed.warnings,
        )
    } else {
        StandalonePluginRunResult(
            isOk = false,
            error = errorText ?: userMessage ?: "Plugin execution failed.",
            warnings = parsed.warnings,
        )
    }
}

/**
 * Extracts the JSON object payload from plugin stdout, tolerating any leading diagnostic lines.
 */
internal fun extractJsonObjectPayload(stdout: String): String {
    val trimmed = stdout.trim()
    val startIdx = trimmed.indexOf('{')
    val endIdx = trimmed.lastIndexOf('}')
    return if (startIdx >= 0 && endIdx > startIdx) {
        trimmed.substring(startIdx, endIdx + 1)
    } else {
        trimmed
    }
}

/**
 * Suggests an output file path in the same directory as [sourcePath], replacing its extension
 * with [targetExtension] (e.g. `".omc.json"`).
 */
internal fun suggestPluginOutputPath(
    sourcePath: String,
    targetExtension: String,
): String {
    val trimmed = sourcePath.trim()
    if (trimmed.isEmpty()) return ""
    val sep = maxOf(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'))
    val dir = if (sep >= 0) trimmed.substring(0, sep + 1) else ""
    val fileName = if (sep >= 0) trimmed.substring(sep + 1) else trimmed
    val dotIdx = fileName.lastIndexOf('.')
    val baseName = if (dotIdx > 0) fileName.substring(0, dotIdx) else fileName
    val stem =
        baseName
            .replace(Regex("[-_ ]?Catalogue$", RegexOption.IGNORE_CASE), "")
            .ifBlank { "output" }
    val ext = if (targetExtension.startsWith(".")) targetExtension else ".$targetExtension"
    return "$dir$stem$ext"
}

/**
 * Updates the directory portion of [currentPath] to [newDirectory] while preserving its filename
 * (or falling back to [defaultFileName] when [currentPath] has no filename).
 */
internal fun replaceDirectoryInPath(
    currentPath: String,
    newDirectory: String,
    defaultFileName: String = "output.omc.json",
): String {
    val dirTrimmed = newDirectory.trim().trimEnd('/', '\\')
    val sepChar = if (dirTrimmed.contains('\\') && !dirTrimmed.contains('/')) '\\' else '/'
    val trimmedCurrent = currentPath.trim()
    val sep = maxOf(trimmedCurrent.lastIndexOf('/'), trimmedCurrent.lastIndexOf('\\'))
    val fileName =
        if (trimmedCurrent.isEmpty()) {
            defaultFileName
        } else if (sep >= 0) {
            trimmedCurrent.substring(sep + 1).ifBlank { defaultFileName }
        } else {
            trimmedCurrent
        }
    return if (dirTrimmed.isEmpty()) fileName else "$dirTrimmed$sepChar$fileName"
}

private fun resolvePluginWorkingDir(
    settingsRepository: SettingsRepository?,
    fileSystemManager: FileSystemManager?,
): String? =
    settingsRepository?.pluginsLocation?.value?.ifBlank { null }
        ?: fileSystemManager?.getDefaultPluginsDir()
