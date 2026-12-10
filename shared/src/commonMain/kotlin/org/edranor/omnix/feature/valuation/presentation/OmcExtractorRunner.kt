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

package org.edranor.omnix.feature.valuation.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.supportsLocalPlugins
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.OmcExtractorRequest
import org.edranor.omnix.feature.valuation.domain.OmcExtractorResponse

private val omcExtractorJson = Json { ignoreUnknownKeys = true }

/**
 * Executes the configured [ToolHook.OMC_EXTRACTOR] plugin (defaulting to the bundled
 * `upa_to_omc.py --ipc`) on [Dispatchers.IO] to preprocess auction PDFs into an
 * Omnix Market Comps (`.omc.json`) payload.
 */
@Suppress("LongParameterList")
internal suspend fun executeOmcExtractorPlugin(
    request: OmcExtractorRequest,
    externalToolsLauncher: ExternalToolsLauncher?,
    bundledPluginsManager: BundledPluginsManager?,
    customToolsManager: CustomToolsManager?,
    settingsRepository: SettingsRepository?,
    tokenizeCommandLine: (String) -> List<String>,
): OmcExtractorResponse =
    withContext(Dispatchers.IO) {
        val launcher =
            externalToolsLauncher
                ?: return@withContext OmcExtractorResponse(
                    status = "error",
                    error = "Local plugin execution is not available on this platform.",
                )
        if (!supportsLocalPlugins) {
            return@withContext OmcExtractorResponse(
                status = "error",
                error = "Local Python plugins are only supported on desktop platforms.",
            )
        }

        bundledPluginsManager?.extractPlugins(overwrite = false)
        val customTool =
            customToolsManager?.tools?.value?.firstOrNull { it.hook == ToolHook.OMC_EXTRACTOR }
        val executable = customTool?.path?.ifBlank { null } ?: "python3"
        val args =
            customTool?.arguments?.ifBlank { null }?.let(tokenizeCommandLine)
                ?: listOf(OmcExtractorRequest.DEFAULT_SCRIPT_NAME, "--ipc")
        val workingDir =
            settingsRepository?.pluginsLocation?.value?.ifBlank { null }
                ?: launcher.getDefaultPluginsDir()

        val stdinJson = omcExtractorJson.encodeToString(OmcExtractorRequest.serializer(), request)
        val stdout =
            launcher.executePlugin(
                executable = executable,
                args = args,
                stdin = stdinJson,
                workingDir = workingDir,
            )
        if (stdout.isNullOrBlank()) {
            return@withContext OmcExtractorResponse(
                status = "error",
                error = "OMC preprocessor plugin returned no output. Check that python3 and pdftotext are installed.",
            )
        }
        val jsonPayload = extractJsonObjectPayload(stdout)
        runCatching {
            omcExtractorJson.decodeFromString(OmcExtractorResponse.serializer(), jsonPayload)
        }.getOrElse { err ->
            OmcExtractorResponse(
                status = "error",
                error = "Invalid OMC plugin response: ${err.message ?: stdout.take(240)}",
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
