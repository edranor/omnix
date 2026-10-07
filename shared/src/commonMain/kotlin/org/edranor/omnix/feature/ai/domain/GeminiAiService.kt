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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Service for identifying unknown collectible items and postage stamps using Google Gemini Vision AI.
 */
interface GeminiAiService {
    /**
     * Identifies a collectible item from its raw image bytes.
     *
     * @param imageBytes JPEG/PNG/WebP image binary data.
     * @param apiKey Google Gemini API key.
     * @param itemContext Optional reference item context for disambiguation.
     * @return Result containing [AiIdentificationData] on success or an exception on failure.
     */
    suspend fun identifyStamp(
        imageBytes: ByteArray,
        apiKey: String,
        itemContext: ReferenceItemModel? = null,
    ): Result<AiIdentificationData>

    /**
     * Identifies a collectible item from a base64-encoded image string or data URI.
     *
     * @param base64Data Base64 string (with or without data URI header).
     * @param apiKey Google Gemini API key.
     * @param itemContext Optional reference item context for disambiguation.
     * @return Result containing [AiIdentificationData] on success or an exception on failure.
     */
    suspend fun identifyStampFromBase64(
        base64Data: String,
        apiKey: String,
        itemContext: ReferenceItemModel? = null,
    ): Result<AiIdentificationData>
}
