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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Display labels and status copy for [RemoteModelDropdownField].
 */
internal data class RemoteModelDropdownCopy(
    val providerName: String,
    val placeholder: String,
    val emptyMessage: String = "No models returned by $providerName",
    val preConditionError: String? = null,
)

/**
 * Shared editable AI model selector backed by live remote model discovery (used by both
 * Ollama `/api/tags` and OpenCode Go `/models`).
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun RemoteModelDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    copy: RemoteModelDropdownCopy,
    reloadKey: Any?,
    fetchModels: suspend () -> Result<List<String>>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var availableModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun reloadModels() {
        scope.launch {
            isLoading = true
            loadError = null
            fetchModels()
                .onSuccess { models ->
                    availableModels = models
                    if (models.isEmpty()) {
                        loadError = copy.emptyMessage
                    }
                }.onFailure { err ->
                    availableModels = emptyList()
                    loadError = err.message ?: "Could not reach ${copy.providerName}"
                }
            isLoading = false
        }
    }

    LaunchedEffect(reloadKey, copy.preConditionError) {
        if (copy.preConditionError == null) {
            reloadModels()
        } else {
            availableModels = emptyList()
            loadError = copy.preConditionError
        }
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(copy.placeholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(
                            enabled = enabled,
                            onClick = { reloadModels() },
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Refresh ${copy.providerName} models",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        enabled = enabled,
                        onClick = { expanded = true },
                    ) {
                        Icon(
                            Icons.Outlined.ArrowDropDown,
                            contentDescription = "Select ${copy.providerName} model",
                        )
                    }
                }
            },
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (availableModels.isNotEmpty()) {
                availableModels.forEach { modelName ->
                    val isSelected = modelName.equals(value.trim(), ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = modelName,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color =
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                            )
                        },
                        onClick = {
                            onValueChange(modelName)
                            expanded = false
                        },
                    )
                }
            } else {
                DropdownMenuItem(
                    enabled = false,
                    text = {
                        Text(
                            text =
                                when {
                                    isLoading -> "Loading models from ${copy.providerName}..."
                                    !loadError.isNullOrBlank() -> "${copy.providerName} unavailable ($loadError)"
                                    else -> copy.emptyMessage
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                )
            }
        }
    }
}
