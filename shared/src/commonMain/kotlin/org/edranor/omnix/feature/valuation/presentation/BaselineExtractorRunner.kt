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
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse

private val baselineExtractorJson = Json { ignoreUnknownKeys = true }

/**
 * Resolves provider-scoped API credentials and base URLs from [settingsRepository] without
 * leaking one provider's API key when another provider is selected.
 */
internal fun resolveEffectiveExtractorRequest(
    request: BaselineExtractorRequest,
    settingsRepository: SettingsRepository?,
): BaselineExtractorRequest {
    val isGemini = request.aiProvider.equals(BaselineExtractorRequest.PROVIDER_GEMINI, ignoreCase = true)
    val isOpenCode = request.aiProvider.equals(BaselineExtractorRequest.PROVIDER_OPENCODE, ignoreCase = true)

    val effectiveGeminiKey =
        if (isGemini) {
            request.geminiApiKey?.trim()?.ifBlank { null }
                ?: settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY)?.trim()?.ifBlank { null }
        } else {
            null
        }
    val effectiveOpenCodeKey =
        if (isOpenCode) {
            request.opencodeApiKey?.trim()?.ifBlank { null }
                ?: settingsRepository
                    ?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY)
                    ?.trim()
                    ?.ifBlank { null }
        } else {
            null
        }
    val effectiveOpenCodeUrl =
        request.opencodeUrl.trim().ifBlank {
            settingsRepository
                ?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_URL, BaselineExtractorRequest.DEFAULT_OPENCODE_URL)
                ?.trim()
                ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }
                ?: BaselineExtractorRequest.DEFAULT_OPENCODE_URL
        }
    val effectiveOllamaUrl =
        request.ollamaUrl.trim().ifBlank {
            settingsRepository
                ?.getSetting(BaselineExtractorRequest.SETTING_OLLAMA_URL, BaselineExtractorRequest.DEFAULT_OLLAMA_URL)
                ?.trim()
                ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }
                ?: BaselineExtractorRequest.DEFAULT_OLLAMA_URL
        }

    return request.copy(
        geminiApiKey = effectiveGeminiKey,
        opencodeApiKey = effectiveOpenCodeKey,
        opencodeUrl = effectiveOpenCodeUrl,
        ollamaUrl = effectiveOllamaUrl,
    )
}

/**
 * Executes the configured [ToolHook.BASELINE_EXTRACTOR] plugin (defaulting to the bundled
 * `catalog_page_extractor.py`) on [Dispatchers.IO] with resolved provider credentials and URLs.
 */
@Suppress("LongParameterList")
internal suspend fun executeBaselineExtractorPlugin(
    request: BaselineExtractorRequest,
    externalToolsLauncher: ExternalToolsLauncher?,
    bundledPluginsManager: BundledPluginsManager?,
    customToolsManager: CustomToolsManager?,
    settingsRepository: SettingsRepository?,
    tokenizeCommandLine: (String) -> List<String>,
): BaselineExtractorResponse =
    withContext(Dispatchers.IO) {
        val launcher =
            externalToolsLauncher
                ?: return@withContext BaselineExtractorResponse(
                    status = "error",
                    error = "Local plugin execution is not available on this platform.",
                )
        if (!supportsLocalPlugins) {
            return@withContext BaselineExtractorResponse(
                status = "error",
                error = "Local Python plugins are only supported on desktop platforms.",
            )
        }

        bundledPluginsManager?.extractPlugins(overwrite = false)
        val customTool =
            customToolsManager?.tools?.value?.firstOrNull { it.hook == ToolHook.BASELINE_EXTRACTOR }
        val executable = customTool?.path?.ifBlank { null } ?: "python3"
        val args =
            customTool?.arguments?.ifBlank { null }?.let(tokenizeCommandLine)
                ?: listOf("catalog_page_extractor.py")
        val workingDir =
            settingsRepository?.pluginsLocation?.value?.ifBlank { null }
                ?: launcher.getDefaultPluginsDir()

        val effectiveRequest = resolveEffectiveExtractorRequest(request, settingsRepository)
        val stdinJson = baselineExtractorJson.encodeToString(BaselineExtractorRequest.serializer(), effectiveRequest)

        val stdout =
            launcher.executePlugin(
                executable = executable,
                args = args,
                stdin = stdinJson,
                workingDir = workingDir,
            )
        if (stdout.isNullOrBlank()) {
            return@withContext BaselineExtractorResponse(
                status = "error",
                error = "Catalog page extractor plugin returned no output. Check that python3 is installed.",
            )
        }
        runCatching {
            baselineExtractorJson.decodeFromString(BaselineExtractorResponse.serializer(), stdout.trim())
        }.getOrElse { err ->
            BaselineExtractorResponse(
                status = "error",
                error = "Invalid plugin response: ${err.message ?: stdout.take(200)}",
            )
        }
    }
