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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.feature.settings.presentation.CustomScriptsIntent
import org.edranor.omnix.feature.settings.presentation.CustomScriptsViewModel
import org.edranor.omnix.importer.CustomScriptPresets
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Settings panel for managing custom importer scripts.
 *
 * @param viewModel The view model managing script states and intents.
 * @param onSelectFile Optional callback for picking a script file from the filesystem.
 */
@Composable
fun CustomScriptsSettingsPanel(
    viewModel: CustomScriptsViewModel = koinViewModel(),
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
) {
    val state = viewModel.state.collectAsState()
    val scripts = state.value.scripts
    var editingScript by remember { mutableStateOf<CustomScriptModel?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var showPresetLibraryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Custom Importer Scripts",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showPresetLibraryDialog = true },
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preset Library")
                }

                FilledTonalButton(
                    onClick = {
                        editingScript =
                            CustomScriptModel(
                                0,
                                "",
                                "/**\n * Cleansing hook called for each item during CSV import.\n * Return modified item, or return null to drop the item.\n */\nfunction cleanItem(entry) {\n    return entry;\n}\n",
                            )
                        isEditing = true
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Script")
                }
            }
        }

        Text(
            text = "Configure custom JavaScript cleansing hooks to sanitize, normalize, and transform data during import.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (scripts.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = "No custom scripts configured. Use the Preset Library above to add built-in normalizers, or add a custom script.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    scripts.forEachIndexed { index, script ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                thickness = 1.dp,
                            )
                        }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = script.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val presetMatch = CustomScriptPresets.ALL_PRESETS.find { it.name == script.name }
                                val subtitle = presetMatch?.description ?: "JavaScript Cleansing Hook • cleanItem(entry)"
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TooltipIconButton(
                                    text = "Edit script",
                                    onClick = {
                                        editingScript = script
                                        isEditing = true
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${script.name}", modifier = Modifier.size(18.dp))
                                }
                                TooltipIconButton(
                                    text = "Delete script",
                                    onClick = { viewModel.processIntent(CustomScriptsIntent.RemoveScript(script.id)) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete ${script.name}",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val currentEditingScript = editingScript
    if (isEditing && currentEditingScript != null) {
        CustomScriptEditorDialog(
            script = currentEditingScript,
            onDismiss = { isEditing = false },
            onSave = { updatedScript ->
                if (updatedScript.id == 0L) {
                    viewModel.processIntent(CustomScriptsIntent.AddScript(updatedScript.name, updatedScript.script))
                } else {
                    viewModel.processIntent(
                        CustomScriptsIntent.UpdateScript(updatedScript.id, updatedScript.name, updatedScript.script),
                    )
                }
                isEditing = false
            },
            onSelectFile = onSelectFile,
        )
    }

    if (showPresetLibraryDialog) {
        PresetScriptsDialog(
            availablePresets = CustomScriptPresets.ALL_PRESETS,
            configuredScripts = scripts,
            onInstallPreset = { preset ->
                viewModel.processIntent(CustomScriptsIntent.AddScript(preset.name, preset.scriptContent))
            },
            onRemovePreset = { script ->
                viewModel.processIntent(CustomScriptsIntent.RemoveScript(script.id))
            },
            onDismiss = { showPresetLibraryDialog = false },
        )
    }
}

/**
 * Desktop modal dialog for browsing and installing built-in importer preset scripts.
 */
@Composable
fun PresetScriptsDialog(
    availablePresets: List<CustomScriptPresets.Preset>,
    configuredScripts: List<CustomScriptModel>,
    onInstallPreset: (CustomScriptPresets.Preset) -> Unit,
    onRemovePreset: (CustomScriptModel) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 600.dp, max = 740.dp)
                    .fillMaxWidth(0.65f)
                    .heightIn(max = 680.dp)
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
                    Column {
                        Text(
                            text = "Preset Scripts Library",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Built-in cleansing hooks bundled with Omnix. Click Enable to activate a preset for imports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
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
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    availablePresets.forEach { preset ->
                        val installedScript = configuredScripts.find { it.name == preset.name }
                        val isInstalled = installedScript != null
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors =
                                CardDefaults.cardColors(
                                    containerColor =
                                        if (isInstalled) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        },
                                ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (isInstalled) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            OutlinedButton(
                                                onClick = { onRemovePreset(installedScript) },
                                                modifier = Modifier.height(30.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            ) {
                                                Text("Remove", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { onInstallPreset(preset) },
                                            modifier = Modifier.height(30.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        ) {
                                            Text("Enable", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Function: cleanItem(entry) • Language: JavaScript (QuickJS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                // Pinned Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * Dialog for editing or adding a custom importer script.
 *
 * @param script The script to edit or an empty template for a new script.
 * @param onDismiss Callback invoked when the dialog is dismissed without saving.
 * @param onSave Callback invoked with the updated script details when saved.
 * @param onSelectFile Optional callback for browsing and selecting a script file.
 */
@Composable
fun CustomScriptEditorDialog(
    script: CustomScriptModel,
    onDismiss: () -> Unit,
    onSave: (CustomScriptModel) -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
) {
    var name by remember { mutableStateOf(script.name) }
    var content by remember { mutableStateOf(script.script) }
    var filePath by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val handleFileLoaded = { path: String ->
        filePath = path
        val readResult = org.edranor.omnix.util.FileReader.readFileContent(path)
        if (readResult.startsWith("Error reading file:")) {
            errorMessage = readResult
        } else {
            errorMessage = null
            content = readResult
            if (name.isBlank()) {
                val derivedName =
                    path
                        .substringAfterLast('/')
                        .substringAfterLast('\\')
                        .substringBeforeLast('.')
                if (derivedName.isNotBlank()) {
                    name = derivedName
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 600.dp, max = 740.dp)
                    .fillMaxWidth(0.65f)
                    .heightIn(max = 760.dp)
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
                        text = if (script.id == 0L) "Add Custom Script" else "Edit Custom Script",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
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

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DesktopFormField(
                        label = "Script Name",
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "e.g. British Pre-Decimal Normalizer",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Script Code (JavaScript)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        if (onSelectFile != null) {
                            OutlinedButton(
                                onClick = {
                                    onSelectFile("Select Custom Script", filePath) { selectedPath ->
                                        handleFileLoaded(selectedPath)
                                    }
                                },
                                modifier = Modifier.height(30.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    contentDescription = "Browse",
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load File…", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle =
                            LocalTextStyle.current.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                            ),
                    )

                    Text(
                        text = "The cleanItem(entry) function receives each item during CSV import. Return modified entry, or return null to drop the item.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Pinned Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(script.copy(name = name, script = content))
                        },
                        enabled = name.isNotBlank() && content.isNotBlank(),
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
