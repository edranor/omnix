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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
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
 * A single selectable model entry in [RemoteModelOptionsDropdownField], with an optional
 * capability badge (e.g. "Vision" or "Text-only").
 */
internal data class RemoteModelOption(
    val id: String,
    val badge: String? = null,
    val isWarning: Boolean = false,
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
    RemoteModelOptionsDropdownField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        copy = copy,
        reloadKey = reloadKey,
        fetchModelOptions = {
            fetchModels().map { names -> names.map { RemoteModelOption(id = it) } }
        },
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * Shared editable AI model selector supporting capability badges and an optional inline
 * warning message below the field.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
internal fun RemoteModelOptionsDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    copy: RemoteModelDropdownCopy,
    reloadKey: Any?,
    fetchModelOptions: suspend () -> Result<List<RemoteModelOption>>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    warningMessage: (String, List<RemoteModelOption>) -> String? = { _, _ -> null },
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var availableModels by remember { mutableStateOf<List<RemoteModelOption>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun reloadModels() {
        scope.launch {
            isLoading = true
            loadError = null
            fetchModelOptions()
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

    val activeWarning = warningMessage(value, availableModels)

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            isError = activeWarning != null,
            label = { Text(label) },
            placeholder = { Text(copy.placeholder) },
            supportingText =
                activeWarning?.let { message ->
                    {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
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
                availableModels.forEach { option ->
                    val isSelected = option.id.equals(value.trim(), ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = option.id,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                )
                                option.badge?.let { badgeText ->
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color =
                                            if (option.isWarning) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                if (option.isWarning) {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            onValueChange(option.id)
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
