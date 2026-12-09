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

package org.edranor.omnix.feature.valuation.domain

import kotlinx.serialization.Serializable

/**
 * JSON IPC stdin payload sent from Omnix to a [org.edranor.omnix.core.domain.tools.ToolHook.BASELINE_EXTRACTOR]
 * plugin to clean a catalog page photo and extract structured catalog baseline prices.
 *
 * Either [imageBase64] (from phone `/camera` or clipboard paste) or [imagePath] (from a local file)
 * must be supplied.
 */
@Serializable
data class BaselineExtractorRequest(
    val imageBase64: String? = null,
    val imagePath: String? = null,
    val mimeType: String = "image/jpeg",
    val publisherName: String? = null,
    val countryName: String? = null,
    val editionYear: Int? = null,
    val currencyCode: String = "GBP",
    val defaultMintState: String = "mint_unhinged",
    val outputFormat: String = "json",
    val aiProvider: String = "ollama",
    val aiModel: String? = null,
    val ollamaUrl: String = DEFAULT_OLLAMA_URL,
    val geminiApiKey: String? = null,
    val saveOutputPath: String? = null,
) {
    companion object {
        const val PROVIDER_OLLAMA = "ollama"
        const val PROVIDER_GEMINI = "gemini"
        const val FORMAT_JSON = "json"
        const val FORMAT_CSV = "csv"
        const val DEFAULT_OLLAMA_URL = "http://127.0.0.1:11434"
        const val DEFAULT_OLLAMA_MODEL = "qwen2.5vl"
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    }
}

/**
 * JSON IPC stdout response returned by a [org.edranor.omnix.core.domain.tools.ToolHook.BASELINE_EXTRACTOR]
 * plugin. [content] contains standard Omnix CSV or JSON baseline data ready for
 * [CatalogBaselineImportEngine.parseAuto].
 */
@Serializable
data class BaselineExtractorResponse(
    val status: String,
    val format: String = BaselineExtractorRequest.FORMAT_JSON,
    val content: String? = null,
    val savedPath: String? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
) {
    val isSuccess: Boolean get() = status.equals("success", ignoreCase = true) && !content.isNullOrBlank()
}
