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

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings tab for managing external service credentials and API keys.
 * Uses the compact divided-row pattern matching Locations and Tools.
 */
@Composable
fun SettingsApiKeysTab(
    geminiApiKey: String,
    onUpdateGeminiApiKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    externalToolsLauncher: ExternalToolsLauncher = remember { ExternalToolsLauncher() },
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "AI & External Integrations",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "API credentials for automated image identification, optical recognition, and cloud services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Google Gemini AI Credential Row
                ApiKeyCredentialRow(
                    title = "Google Gemini AI",
                    description = "Visual stamp search, optical character recognition, and catalog matching",
                    key = geminiApiKey,
                    icon = Icons.Default.AutoAwesome,
                    portalUrl = "https://aistudio.google.com",
                    portalTooltip = "Open Google AI Studio",
                    onUpdateKey = onUpdateGeminiApiKey,
                    externalToolsLauncher = externalToolsLauncher,
                )
            }
        }
    }
}

@Composable
private fun ApiKeyCredentialRow(
    title: String,
    description: String,
    key: String,
    icon: ImageVector,
    portalUrl: String?,
    portalTooltip: String,
    onUpdateKey: (String) -> Unit,
    externalToolsLauncher: ExternalToolsLauncher,
    modifier: Modifier = Modifier,
) {
    var isEditingKey by remember { mutableStateOf(false) }
    var keyInput by remember { mutableStateOf(key) }
    var isKeyVisible by remember { mutableStateOf(false) }
    val isConfigured = key.isNotBlank()

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                        )
                        .padding(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                    )

                    // Status Badge
                    Box(
                        modifier =
                            Modifier
                                .background(
                                    color =
                                        if (isConfigured) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    shape = MaterialTheme.shapes.extraSmall,
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (isConfigured) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint =
                                    if (isConfigured) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                            Text(
                                text = if (isConfigured) "Configured" else "Not Configured",
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (isConfigured) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                }

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Masked Key Preview
                val maskedPreview =
                    if (isConfigured) {
                        val tail = if (key.length >= 4) key.takeLast(4) else key
                        "Key: ••••••••••••$tail"
                    } else {
                        "No API key configured"
                    }
                Text(
                    text = maskedPreview,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (isConfigured) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                )
            }
        }

        // Action Buttons: Open Portal, Edit, Clear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (portalUrl != null) {
                TooltipIconButton(
                    text = portalTooltip,
                    onClick = { externalToolsLauncher.launchUrl(portalUrl) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = portalTooltip,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            TooltipIconButton(
                text = "Configure $title API Key",
                onClick = {
                    keyInput = key
                    isEditingKey = true
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $title API Key",
                    modifier = Modifier.size(18.dp),
                )
            }

            if (isConfigured) {
                TooltipIconButton(
                    text = "Clear $title API Key",
                    onClick = { onUpdateKey("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Clear $title API Key",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    if (isEditingKey) {
        AlertDialog(
            onDismissRequest = { isEditingKey = false },
            title = { Text("Configure $title API Key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter or paste your API key below. Leave blank to remove credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("API Key") },
                        placeholder = { Text("AIzaSy...") },
                        visualTransformation =
                            if (isKeyVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                        trailingIcon = {
                            IconButton(
                                onClick = { isKeyVisible = !isKeyVisible },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector =
                                        if (isKeyVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                    contentDescription = if (isKeyVisible) "Hide API Key" else "Show API Key",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions =
                            KeyboardActions(
                                onDone = {
                                    onUpdateKey(keyInput.trim())
                                    isEditingKey = false
                                },
                            ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateKey(keyInput.trim())
                        isEditingKey = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingKey = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
