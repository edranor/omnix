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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.feature.ai.domain.VisionAiProvider
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.valuation.ui.OllamaModelDropdownField
import org.edranor.omnix.feature.valuation.ui.OpenCodeModelDropdownField
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings tab for managing inbound local APIs (Clipper receiver, mobile camera bridge)
 * and outbound cloud integrations / API keys.
 */
@Composable
fun SettingsApisTab(
    state: SettingsViewState,
    onUpdateApiServerEnabled: (Boolean) -> Unit,
    onUpdateApiServerPort: (Int) -> Unit,
    onRestartApiServer: () -> Unit,
    onUpdateGeminiApiKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateOpenCodeApiKey: (String) -> Unit = {},
    onUpdateDefaultVisionProvider: (String) -> Unit = {},
    onUpdateNumistaApiKey: (String) -> Unit = {},
    onUpdateAiVisionSettings: (
        geminiModel: String,
        ollamaModel: String,
        ollamaUrl: String,
        opencodeModel: String,
        opencodeUrl: String,
    ) -> Unit = { _, _, _, _, _ -> },
    externalToolsLauncher: ExternalToolsLauncher = remember { ExternalToolsLauncher() },
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Local API & Clipper Receiver Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Local API & Clipper Receiver",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Allows the Chrome Clipper extension, mobile camera bridge, and automation tools to communicate with Omnix.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Toggle Row
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Enable Local API Server",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Listens on 127.0.0.1 for incoming requests from browser extensions and local tools.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Switch(
                        checked = state.apiServerEnabled,
                        onCheckedChange = onUpdateApiServerEnabled,
                    )
                }

                if (state.apiServerEnabled) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        thickness = 1.dp,
                    )

                    var isEditingPort by remember { mutableStateOf(false) }
                    var portInput by remember(state.apiServerPort) { mutableStateOf(state.apiServerPort.toString()) }

                    // Port & Status Row
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Server Port & Status",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            val statusText =
                                when (state.apiServerStatus) {
                                    ApiServerStatus.RUNNING ->
                                        "Active — Listening on http://127.0.0.1:${state.apiServerBoundPort}"
                                    ApiServerStatus.STOPPED ->
                                        "Stopped"
                                    ApiServerStatus.ERROR ->
                                        "Error: ${state.apiServerLastError ?: "Failed to bind to port ${state.apiServerPort}"}"
                                }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    when (state.apiServerStatus) {
                                        ApiServerStatus.RUNNING -> MaterialTheme.colorScheme.primary
                                        ApiServerStatus.ERROR -> MaterialTheme.colorScheme.error
                                        ApiServerStatus.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            OutlinedButton(
                                onClick = { isEditingPort = true },
                                modifier = Modifier.height(36.dp),
                            ) {
                                Text("Port: ${state.apiServerPort}")
                            }

                            if (state.apiServerStatus == ApiServerStatus.ERROR) {
                                TooltipIconButton(
                                    text = "Retry starting API server",
                                    onClick = onRestartApiServer,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Restart Server",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isEditingPort) {
                        Dialog(
                            onDismissRequest = { isEditingPort = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                shadowElevation = 8.dp,
                                modifier =
                                    Modifier
                                        .widthIn(min = 440.dp, max = 500.dp)
                                        .fillMaxWidth(0.45f)
                                        .padding(16.dp),
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 18.dp),
                                ) {
                                    // Pinned Header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Configure API Server Port",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        TooltipIconButton(
                                            text = "Close",
                                            onClick = { isEditingPort = false },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Close",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(16.dp))

                                    val parsed = portInput.toIntOrNull()
                                    val isPortValid = parsed != null && parsed in 1024..65535

                                    DesktopFormField(
                                        label = "Port Number",
                                        value = portInput,
                                        onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                                        placeholder = "8765",
                                        helperText = if (isPortValid) "TCP port number (1024 - 65535, default 8765)" else null,
                                        isError = portInput.isNotBlank() && !isPortValid,
                                        errorMessage = if (portInput.isNotBlank() && !isPortValid) "Port must be a valid number between 1024 and 65535" else null,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedButton(
                                            onClick = { isEditingPort = false },
                                            modifier = Modifier.height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                        ) {
                                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (parsed != null && isPortValid) {
                                                    onUpdateApiServerPort(parsed)
                                                    isEditingPort = false
                                                }
                                            },
                                            enabled = isPortValid,
                                            modifier = Modifier.height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                        ) {
                                            Text("Save", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // AI & External Integrations Card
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
                    key = state.geminiApiKey,
                    icon = Icons.Default.AutoAwesome,
                    portalUrl = "https://aistudio.google.com",
                    portalTooltip = "Open Google AI Studio",
                    onUpdateKey = onUpdateGeminiApiKey,
                    externalToolsLauncher = externalToolsLauncher,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                // OpenCode Go / Zen Credential Row
                ApiKeyCredentialRow(
                    title = "OpenCode Go / Zen API",
                    description = "Catalog page scanning via your OpenCode Go subscription (Kimi, GLM, Qwen vision models)",
                    key = state.opencodeApiKey,
                    icon = Icons.Default.AutoAwesome,
                    portalUrl = "https://opencode.ai/console",
                    portalTooltip = "Open OpenCode Console",
                    onUpdateKey = onUpdateOpenCodeApiKey,
                    externalToolsLauncher = externalToolsLauncher,
                    keyPlaceholder = "sk-...",
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                // Numista REST API v3 Credential Row
                ApiKeyCredentialRow(
                    title = "Numista Catalog API",
                    description = "On-demand world coin reference lookup in Omnix EZEntry (KM/Y/N# codes & specs)",
                    key = state.numistaApiKey,
                    icon = Icons.Outlined.Search,
                    portalUrl = "https://en.numista.com/api/doc/index.php",
                    portalTooltip = "Open Numista API Portal",
                    onUpdateKey = onUpdateNumistaApiKey,
                    externalToolsLauncher = externalToolsLauncher,
                    keyPlaceholder = "Numista-Api-Key...",
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                AiVisionModelsSettingsSection(
                    defaultVisionProvider = state.defaultVisionProvider,
                    geminiModel = state.geminiVisionModel,
                    ollamaModel = state.ollamaVisionModel,
                    ollamaUrl = state.ollamaUrl,
                    opencodeModel = state.opencodeVisionModel,
                    opencodeUrl = state.opencodeUrl,
                    opencodeApiKey = state.opencodeApiKey,
                    onUpdateDefaultVisionProvider = onUpdateDefaultVisionProvider,
                    onSave = onUpdateAiVisionSettings,
                )
            }
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun AiVisionModelsSettingsSection(
    defaultVisionProvider: String,
    geminiModel: String,
    ollamaModel: String,
    ollamaUrl: String,
    opencodeModel: String,
    opencodeUrl: String,
    opencodeApiKey: String,
    onUpdateDefaultVisionProvider: (String) -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
) {
    var geminiInput by remember(geminiModel) { mutableStateOf(geminiModel) }
    var ollamaModelInput by remember(ollamaModel) { mutableStateOf(ollamaModel) }
    var ollamaUrlInput by remember(ollamaUrl) { mutableStateOf(ollamaUrl) }
    var opencodeModelInput by remember(opencodeModel) { mutableStateOf(opencodeModel) }
    var opencodeUrlInput by remember(opencodeUrl) { mutableStateOf(opencodeUrl) }
    val hasChanges =
        geminiInput.trim() != geminiModel ||
            ollamaModelInput.trim() != ollamaModel ||
            ollamaUrlInput.trim() != ollamaUrl ||
            opencodeModelInput.trim() != opencodeModel ||
            opencodeUrlInput.trim() != opencodeUrl

    Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "AI Vision Provider & Model Defaults",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Active provider for Item Image Search and default models for catalog page scanning.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Active Provider:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChip(
                selected = defaultVisionProvider.isBlank(),
                onClick = { onUpdateDefaultVisionProvider("") },
                label = { Text("Auto") },
            )
            VisionAiProvider.entries.forEach { provider ->
                FilterChip(
                    selected = defaultVisionProvider.equals(provider.id, ignoreCase = true),
                    onClick = { onUpdateDefaultVisionProvider(provider.id) },
                    label = { Text(provider.displayName) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = geminiInput,
                onValueChange = { geminiInput = it },
                label = { Text("Default Gemini Model") },
                placeholder = { Text("e.g. gemini-2.5-flash") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OllamaModelDropdownField(
                value = ollamaModelInput,
                onValueChange = { ollamaModelInput = it },
                ollamaUrl = ollamaUrlInput,
                label = "Default Ollama Vision Model",
                placeholder = "e.g. qwen2.5vl",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OpenCodeModelDropdownField(
                value = opencodeModelInput,
                onValueChange = { opencodeModelInput = it },
                opencodeUrl = opencodeUrlInput,
                apiKey = opencodeApiKey,
                label = "Default OpenCode Model",
                placeholder = "e.g. kimi-k2.5",
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = opencodeUrlInput,
                onValueChange = { opencodeUrlInput = it },
                label = { Text("OpenCode Base URL") },
                placeholder = { Text("https://opencode.ai/zen/go/v1") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = ollamaUrlInput,
                onValueChange = { ollamaUrlInput = it },
                label = { Text("Local Ollama URL") },
                placeholder = { Text("http://127.0.0.1:11434") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                enabled = hasChanges,
                onClick = {
                    onSave(
                        geminiInput,
                        ollamaModelInput,
                        ollamaUrlInput,
                        opencodeModelInput,
                        opencodeUrlInput,
                    )
                },
            ) {
                Text("Save Models")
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
    keyPlaceholder: String = "AIzaSy...",
) {
    var isEditingKey by remember { mutableStateOf(false) }
    var keyInput by remember(key) { mutableStateOf(key) }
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (isEditingKey) {
        Dialog(
            onDismissRequest = { isEditingKey = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 8.dp,
                modifier =
                    Modifier
                        .widthIn(min = 480.dp, max = 560.dp)
                        .fillMaxWidth(0.5f)
                        .padding(16.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                ) {
                    // Pinned Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Configure $title API Key",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TooltipIconButton(
                            text = "Close",
                            onClick = { isEditingKey = false },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Enter or paste your API key below. Leave blank to remove credentials.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "API Key",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().height(36.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (keyInput.isEmpty()) {
                                            Text(
                                                text = keyPlaceholder,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            )
                                        }
                                        BasicTextField(
                                            value = keyInput,
                                            onValueChange = { keyInput = it },
                                            singleLine = true,
                                            textStyle =
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            visualTransformation =
                                                if (isKeyVisible) {
                                                    VisualTransformation.None
                                                } else {
                                                    PasswordVisualTransformation()
                                                },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    TooltipIconButton(
                                        text = if (isKeyVisible) "Hide API Key" else "Show API Key",
                                        onClick = { isKeyVisible = !isKeyVisible },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector =
                                                if (isKeyVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                            contentDescription = if (isKeyVisible) "Hide API Key" else "Show API Key",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { isEditingKey = false },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onUpdateKey(keyInput.trim())
                                isEditingKey = false
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Text("Save", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
