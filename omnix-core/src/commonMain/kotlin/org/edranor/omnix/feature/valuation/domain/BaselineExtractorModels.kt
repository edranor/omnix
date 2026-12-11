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
    val opencodeUrl: String = DEFAULT_OPENCODE_URL,
    val opencodeApiKey: String? = null,
    val saveOutputPath: String? = null,
    val saveImagePath: String? = null,
    val continuationParentCode: String? = null,
) {
    companion object {
        const val PROVIDER_OLLAMA = "ollama"
        const val PROVIDER_GEMINI = "gemini"
        const val PROVIDER_OPENCODE = "opencode"
        const val FORMAT_JSON = "json"
        const val FORMAT_CSV = "csv"
        const val DEFAULT_OLLAMA_URL = "http://127.0.0.1:11434"
        const val DEFAULT_OLLAMA_MODEL = "qwen2.5vl"
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_OPENCODE_URL = "https://opencode.ai/zen/go/v1"
        const val DEFAULT_OPENCODE_MODEL = "kimi-k2.5"
        const val SETTING_DEFAULT_VISION_PROVIDER = "default_vision_provider"
        const val SETTING_GEMINI_API_KEY = "gemini_api_key"
        const val SETTING_GEMINI_VISION_MODEL = "gemini_vision_model"
        const val SETTING_OLLAMA_VISION_MODEL = "ollama_vision_model"
        const val SETTING_OLLAMA_URL = "ollama_url"
        const val SETTING_OPENCODE_API_KEY = "opencode_api_key"
        const val SETTING_OPENCODE_URL = "opencode_url"
        const val SETTING_OPENCODE_VISION_MODEL = "opencode_vision_model"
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
    val savedImagePath: String? = null,
    val warnings: List<String> = emptyList(),
    val error: String? = null,
) {
    val isSuccess: Boolean get() = status.equals("success", ignoreCase = true) && !content.isNullOrBlank()
}

/**
 * Remembered user selections for the Import Catalog Baselines / Scan Page Image dialog.
 */
data class BaselineImportPreferences(
    val categoryId: String? = null,
    val countryId: String? = null,
    val publisherId: String? = null,
    val editionYear: String? = null,
    val currencyCode: String? = null,
    val mintState: String? = null,
    val scanMode: Boolean = false,
    val saveToFile: Boolean = false,
    val savePhoneImage: Boolean = false,
    val saveFormat: String = BaselineExtractorRequest.FORMAT_JSON,
    val aiProvider: String? = null,
) {
    companion object {
        const val KEY_CATEGORY_ID = "baseline_import_category_id"
        const val KEY_COUNTRY_ID = "baseline_import_country_id"
        const val KEY_PUBLISHER_ID = "baseline_import_publisher_id"
        const val KEY_EDITION_YEAR = "baseline_import_edition_year"
        const val KEY_CURRENCY = "baseline_import_currency"
        const val KEY_MINT_STATE = "baseline_import_mint_state"
        const val KEY_SCAN_MODE = "baseline_import_scan_mode"
        const val KEY_SAVE_TO_FILE = "baseline_import_save_to_file"
        const val KEY_SAVE_PHONE_IMAGE = "baseline_import_save_phone_image"
        const val KEY_SAVE_FORMAT = "baseline_import_save_format"
        const val KEY_AI_PROVIDER = "baseline_import_ai_provider"
        const val KEY_DEFAULT_EDITION_YEAR = "default_catalog_edition_year"
        const val KEY_QP_PUBLISHER_ID = "quick_pricing_publisher_id"
        const val KEY_QP_EDITION_YEAR = "quick_pricing_edition_year"
        const val KEY_QP_MARKET_STATE = "quick_pricing_market_state"
        const val KEY_QP_CURRENCY = "quick_pricing_currency"
        const val EDITION_YEAR_NONE = "none"
    }
}
