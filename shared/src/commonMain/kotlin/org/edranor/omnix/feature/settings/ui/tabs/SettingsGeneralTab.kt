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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.theme.Dimens
import kotlin.math.roundToInt

/**
 * Settings tab for general application configuration including font scaling,
 * retroactive data formatting migrations, backup on exit, and external text editor path.
 */
@Composable
fun SettingsGeneralTab(
    state: SettingsViewState,
    onManageRules: () -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onUpdateFontScale: (Float) -> Unit,
    onReapplyFormattingRules: () -> Unit,
    onUpdateTextEditorPath: (String) -> Unit,
    onUpdateBackupOnExit: (Boolean) -> Unit,
    onUpdateGeminiApiKey: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Font Scale Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Text(
                    text = "Font Scale",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                )

                val fontScale = state.fontScaleMultiplier
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("A", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = fontScale,
                        onValueChange = onUpdateFontScale,
                        valueRange = 0.8f..1.5f,
                        steps = 6,
                        modifier = Modifier.weight(1f).padding(horizontal = Dimens.paddingMedium),
                    )
                    Text("A", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Current Scale: ${((fontScale * 10).roundToInt()) / 10f}x",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.padding(Dimens.paddingSmall))

                if (state.isMigrating || state.migrationProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { state.migrationProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Data Transformation Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Text(
                    text = "Data Formatting",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                        "Retroactively re-calculate computed fields (like Size) for all items " +
                            "in the database based on current import rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = onManageRules,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = "Manage Transformation Rules",
                        modifier = Modifier.padding(end = Dimens.paddingSmall),
                    )
                    Text("Manage Transformation Rules")
                }

                OutlinedButton(
                    onClick = onReapplyFormattingRules,
                    enabled = !state.isMigrating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Re-apply Formatting Rules",
                        modifier = Modifier.padding(end = Dimens.paddingSmall),
                    )
                    Text("Re-apply Formatting Rules")
                }
            }
        }

        // Backup & Data Safety Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Text(
                    text = "Backup & Data Safety",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingSmall),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = Dimens.paddingMedium)) {
                        Text(
                            text = "Backup on Exit",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Automatically create a timestamped backup copy whenever the application closes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.backupOnExit,
                        onCheckedChange = onUpdateBackupOnExit,
                    )
                }
            }
        }

        // Google Gemini AI Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Google Gemini AI Integration",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                Text(
                    text = "API Key",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                )
                OutlinedTextField(
                    value = state.geminiApiKey,
                    onValueChange = onUpdateGeminiApiKey,
                    placeholder = { Text("Enter Google Gemini API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                Text(
                    text = "Used for stamp identification and catalog lookup. Obtain a free key at https://aistudio.google.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // External Editors Card
        if (onSelectFile != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.paddingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    Text(
                        text = "External Editors",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Text(
                        text = "Text Editor Executable Path",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = Dimens.paddingSmall),
                    )
                    val textEditorPath = state.textEditorPath
                    OutlinedTextField(
                        value = textEditorPath,
                        onValueChange = onUpdateTextEditorPath,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onSelectFile("Select Text Editor Executable", textEditorPath) { newPath ->
                                        onUpdateTextEditorPath(newPath)
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    contentDescription = "Browse Text Editor Location",
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
