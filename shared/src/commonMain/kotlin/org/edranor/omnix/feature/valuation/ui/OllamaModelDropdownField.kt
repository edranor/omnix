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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.valuation.data.OllamaModelsClient

/**
 * Editable Ollama model selector backed by live `GET <ollamaUrl>/api/tags` discovery.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun OllamaModelDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    ollamaUrl: String,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "e.g. qwen3-vl:8b-instruct",
    enabled: Boolean = true,
) {
    RemoteModelOptionsDropdownField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        copy =
            RemoteModelDropdownCopy(
                providerName = "Ollama",
                placeholder = placeholder,
                emptyMessage = "No models installed in Ollama",
            ),
        reloadKey = ollamaUrl,
        fetchModelOptions = {
            OllamaModelsClient.fetchInstalledModelInfo(ollamaUrl).map { models ->
                models.map { info ->
                    RemoteModelOption(
                        id = info.name,
                        badge = if (info.supportsVision) "Vision" else "Text-only",
                        isWarning = !info.supportsVision,
                    )
                }
            }
        },
        modifier = modifier,
        enabled = enabled,
        warningMessage = { currentValue, options ->
            val trimmed = currentValue.trim()
            if (trimmed.isEmpty()) {
                null
            } else {
                val matched = options.firstOrNull { it.id.equals(trimmed, ignoreCase = true) }
                val isTextOnly = matched?.isWarning ?: !OllamaModelsClient.isLikelyVisionModel(trimmed)
                if (isTextOnly) {
                    "Text-only model — image scanning requires a vision model (e.g. qwen2.5vl, qwen3-vl, gemma3)."
                } else {
                    null
                }
            }
        },
    )
}
