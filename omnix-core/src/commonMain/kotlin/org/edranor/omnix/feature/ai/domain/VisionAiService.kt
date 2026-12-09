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

package org.edranor.omnix.feature.ai.domain

import org.edranor.omnix.core.domain.tools.AiIdentificationData
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest

/**
 * Supported AI vision backend protocols for item image identification and catalog page scanning.
 */
enum class VisionAiProvider(
    val id: String,
    val displayName: String,
    val requiresApiKey: Boolean,
) {
    GEMINI(BaselineExtractorRequest.PROVIDER_GEMINI, "Google Gemini", requiresApiKey = true),
    OLLAMA(BaselineExtractorRequest.PROVIDER_OLLAMA, "Local Ollama", requiresApiKey = false),
    OPENCODE(BaselineExtractorRequest.PROVIDER_OPENCODE, "OpenCode Go", requiresApiKey = true),
    ;

    companion object {
        /** Resolves a [VisionAiProvider] from its persisted ID, or returns null if unrecognized. */
        fun fromId(raw: String?): VisionAiProvider? {
            val norm = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == norm }
        }
    }
}

/**
 * Resolved runtime configuration for executing a vision AI request against a specific backend.
 */
data class VisionAiConfig(
    val provider: VisionAiProvider,
    val model: String,
    val apiKey: String? = null,
    val baseUrl: String? = null,
    val categoryName: String? = null,
) {
    companion object {
        /**
         * Resolves the active [VisionAiConfig] from [settingsRepository].
         *
         * Priority when no explicit provider is saved:
         * 1. OpenCode Go (if an OpenCode API key is configured)
         * 2. Google Gemini (if a Gemini API key is configured)
         * 3. Local Ollama
         */
        fun resolveFromSettings(
            settingsRepository: SettingsRepository?,
            providerOverride: VisionAiProvider? = null,
            explicitApiKeyOverride: String? = null,
        ): VisionAiConfig {
            val geminiKey = settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY)?.trim().orEmpty()
            val opencodeKey = settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY)?.trim().orEmpty()
            val savedProvider =
                VisionAiProvider.fromId(
                    settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_DEFAULT_VISION_PROVIDER),
                )

            val provider =
                providerOverride
                    ?: savedProvider
                    ?: when {
                        opencodeKey.isNotEmpty() -> VisionAiProvider.OPENCODE
                        geminiKey.isNotEmpty() -> VisionAiProvider.GEMINI
                        else -> VisionAiProvider.OLLAMA
                    }

            return when (provider) {
                VisionAiProvider.GEMINI -> {
                    val model =
                        settingsRepository
                            ?.getSetting(
                                BaselineExtractorRequest.SETTING_GEMINI_VISION_MODEL,
                                BaselineExtractorRequest.DEFAULT_GEMINI_MODEL,
                            )?.trim()
                            ?.ifEmpty { BaselineExtractorRequest.DEFAULT_GEMINI_MODEL }
                            ?: BaselineExtractorRequest.DEFAULT_GEMINI_MODEL
                    VisionAiConfig(
                        provider = VisionAiProvider.GEMINI,
                        model = model,
                        apiKey = explicitApiKeyOverride?.trim()?.ifEmpty { null } ?: geminiKey.ifEmpty { null },
                    )
                }
                VisionAiProvider.OPENCODE -> {
                    val model =
                        settingsRepository
                            ?.getSetting(
                                BaselineExtractorRequest.SETTING_OPENCODE_VISION_MODEL,
                                BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL,
                            )?.trim()
                            ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL }
                            ?: BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL
                    val baseUrl =
                        settingsRepository
                            ?.getSetting(
                                BaselineExtractorRequest.SETTING_OPENCODE_URL,
                                BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
                            )?.trim()
                            ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }
                            ?: BaselineExtractorRequest.DEFAULT_OPENCODE_URL
                    VisionAiConfig(
                        provider = VisionAiProvider.OPENCODE,
                        model = model,
                        apiKey = explicitApiKeyOverride?.trim()?.ifEmpty { null } ?: opencodeKey.ifEmpty { null },
                        baseUrl = baseUrl,
                    )
                }
                VisionAiProvider.OLLAMA -> {
                    val model =
                        settingsRepository
                            ?.getSetting(
                                BaselineExtractorRequest.SETTING_OLLAMA_VISION_MODEL,
                                BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
                            )?.trim()
                            ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL }
                            ?: BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL
                    val baseUrl =
                        settingsRepository
                            ?.getSetting(
                                BaselineExtractorRequest.SETTING_OLLAMA_URL,
                                BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
                            )?.trim()
                            ?.ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }
                            ?: BaselineExtractorRequest.DEFAULT_OLLAMA_URL
                    VisionAiConfig(
                        provider = VisionAiProvider.OLLAMA,
                        model = model,
                        baseUrl = baseUrl,
                    )
                }
            }
        }
    }
}

/**
 * Multi-provider AI Vision service supporting Google Gemini, Local Ollama, and OpenCode Go /
 * OpenAI-compatible vision endpoints for collectible item identification.
 *
 * Extends [GeminiAiService] so legacy callers remain binary- and source-compatible.
 */
interface VisionAiService : GeminiAiService {
    /**
     * Identifies a collectible item from raw image bytes using the provider specified in [config].
     */
    suspend fun identifyItem(
        imageBytes: ByteArray,
        config: VisionAiConfig,
        itemContext: ReferenceItemModel? = null,
    ): Result<AiIdentificationData>

    /**
     * Identifies a collectible item from a base64 image string or data URI using [config].
     */
    suspend fun identifyItemFromBase64(
        base64Data: String,
        config: VisionAiConfig,
        itemContext: ReferenceItemModel? = null,
    ): Result<AiIdentificationData>
}
