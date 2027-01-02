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
import org.edranor.omnix.feature.valuation.data.OpenCodeModelsClient

/**
 * Editable OpenCode Go / Zen model selector backed by live `GET <opencodeUrl>/models` discovery.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun OpenCodeModelDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    opencodeUrl: String,
    apiKey: String? = null,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "e.g. kimi-k2.5",
    enabled: Boolean = true,
    hasApiKey: Boolean = !apiKey.isNullOrBlank(),
    onFetchModels: (suspend () -> Result<List<String>>)? = null,
) {
    RemoteModelDropdownField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        copy =
            RemoteModelDropdownCopy(
                providerName = "OpenCode",
                placeholder = placeholder,
                emptyMessage = "No models returned by OpenCode",
                preConditionError = if (!hasApiKey) "Add OpenCode API key in Settings" else null,
            ),
        reloadKey = opencodeUrl to (apiKey ?: hasApiKey),
        fetchModels = {
            onFetchModels?.invoke() ?: OpenCodeModelsClient.fetchAvailableModels(opencodeUrl, apiKey)
        },
        modifier = modifier,
        enabled = enabled,
    )
}
