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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.feature.settings.presentation.StandalonePluginRunResult
import org.edranor.omnix.feature.settings.presentation.replaceDirectoryInPath
import org.edranor.omnix.feature.settings.presentation.suggestPluginOutputPath
import org.edranor.omnix.ui.components.OmnixDialogSurface

/**
 * Generic modal dialog for launching a standalone or preprocessor [CustomTool] plugin from
 * **Settings > Tools**, dynamically rendering inputs declared by the plugin.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
internal fun RunPluginDialog(
    tool: CustomTool,
    description: String?,
    defaultDir: String,
    resolveInputFields: suspend (CustomTool) -> List<PluginInputField>,
    onRunPlugin: suspend (
        tool: CustomTool,
        fields: List<PluginInputField>,
        values: Map<String, String>,
        rawJsonOverride: String?,
    ) -> StandalonePluginRunResult,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onUseOutputPath: ((String) -> Unit)? = null,
    useOutputPathLabel: String = "Import Generated File",
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var fields by remember(tool.id) { mutableStateOf<List<PluginInputField>>(emptyList()) }
    var isLoadingSchema by remember(tool.id) { mutableStateOf(true) }
    var values by remember(tool.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var manuallyEditedKeys by remember(tool.id) { mutableStateOf<Set<String>>(emptySet()) }
    var rawJsonInput by remember(tool.id) { mutableStateOf("{\n  \n}") }

    var isRunning by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var runResult by remember { mutableStateOf<StandalonePluginRunResult?>(null) }

    LaunchedEffect(tool.id) {
        isLoadingSchema = true
        val resolved = resolveInputFields(tool)
        fields = resolved
        values =
            buildMap {
                resolved.forEach { field ->
                    field.defaultValue?.let { put(field.key, it) }
                }
            }
        isLoadingSchema = false
    }

    fun updateFieldValue(
        fieldKey: String,
        newValue: String,
    ) {
        val updated = values.toMutableMap()
        updated[fieldKey] = newValue
        manuallyEditedKeys = manuallyEditedKeys + fieldKey

        // Auto-suggest dependent output file paths unless already edited by the user
        fields
            .filter { it.suggestFromKey == fieldKey && it.key !in manuallyEditedKeys }
            .forEach { target ->
                val ext = target.suggestExtension?.takeIf { it.isNotBlank() } ?: ".json"
                if (newValue.isNotBlank()) {
                    updated[target.key] = suggestPluginOutputPath(newValue, ext)
                }
            }
        values = updated
        validationError = null
    }

    fun launchPlugin() {
        val missing =
            fields.filter { field ->
                field.required &&
                    field.type != PluginInputField.TYPE_BOOLEAN &&
                    values[field.key].isNullOrBlank()
            }
        if (missing.isNotEmpty()) {
            validationError = "Please fill in required field(s): ${missing.joinToString(", ") { it.label }}."
            return
        }
        validationError = null
        runResult = null
        scope.launch {
            isRunning = true
            runResult =
                onRunPlugin(
                    tool,
                    fields,
                    values,
                    if (fields.isEmpty()) rawJsonInput else null,
                )
            isRunning = false
        }
    }

    Dialog(
        onDismissRequest = { if (!isRunning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .widthIn(min = 540.dp, max = 760.dp)
                    .heightIn(max = 760.dp)
                    .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Run Plugin: ${tool.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (!description.isNullOrBlank()) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { if (!isRunning) onDismiss() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()

                if (isLoadingSchema || isRunning) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isLoadingSchema) "Loading plugin inputs..." else "Running ${tool.name}...",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (fields.isEmpty()) {
                            Text(
                                text = "This plugin does not declare structured input fields. Provide a JSON stdin payload below:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = rawJsonInput,
                                onValueChange = { rawJsonInput = it },
                                label = { Text("JSON Request Payload (stdin)") },
                                minLines = 5,
                                maxLines = 10,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            fields.forEach { field ->
                                PluginInputFieldRow(
                                    field = field,
                                    value = values[field.key].orEmpty(),
                                    defaultDir =
                                        values[field.suggestFromKey]
                                            ?.substringBeforeLast('/', defaultDir)
                                            ?.ifBlank { defaultDir }
                                            ?: defaultDir,
                                    onValueChange = { updateFieldValue(field.key, it) },
                                    onSelectFile = onSelectFile,
                                    onSelectDirectory = onSelectDirectory,
                                )
                            }
                        }

                        validationError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        runResult?.let { result ->
                            RunPluginResultBanner(
                                result = result,
                                showOmcManualHint = tool.hook == ToolHook.OMC_EXTRACTOR && onUseOutputPath == null,
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(enabled = !isRunning, onClick = onDismiss) {
                        Text(if (runResult?.isOk == true) "Close" else "Cancel")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val generatedOutput = runResult?.takeIf { it.isOk }?.outputPath?.takeIf { it.isNotBlank() }
                        if (generatedOutput != null && onUseOutputPath != null) {
                            OutlinedButton(
                                enabled = !isRunning,
                                onClick = ::launchPlugin,
                            ) {
                                Text("Run Again")
                            }
                            Button(
                                enabled = !isRunning,
                                onClick = { onUseOutputPath(generatedOutput) },
                            ) {
                                Text(useOutputPathLabel)
                            }
                        } else {
                            Button(
                                enabled = !isLoadingSchema && !isRunning,
                                onClick = ::launchPlugin,
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Run Plugin")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun PluginInputFieldRow(
    field: PluginInputField,
    value: String,
    defaultDir: String,
    onValueChange: (String) -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
) {
    val labelText = if (field.required) field.label else "${field.label} (optional)"
    when (field.type) {
        PluginInputField.TYPE_BOOLEAN -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = value.equals("true", ignoreCase = true),
                    onCheckedChange = { checked -> onValueChange(checked.toString()) },
                )
                Spacer(Modifier.width(6.dp))
                Text(text = field.label, style = MaterialTheme.typography.bodyMedium)
            }
        }
        PluginInputField.TYPE_FILE -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(labelText) },
                    placeholder = field.placeholder?.let { ph -> { Text(ph) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (onSelectFile != null) {
                    OutlinedButton(
                        onClick = {
                            onSelectFile("Select ${field.label}", value.ifBlank { defaultDir }, onValueChange)
                        },
                    ) {
                        Text("Browse...")
                    }
                }
            }
        }
        PluginInputField.TYPE_OUTPUT_FILE -> {
            val defaultName = "output${field.suggestExtension?.ifBlank { null } ?: ".json"}"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(labelText) },
                    placeholder = field.placeholder?.let { ph -> { Text(ph) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (onSelectDirectory != null) {
                    OutlinedButton(
                        onClick = {
                            val currentDir = value.substringBeforeLast('/', defaultDir).ifBlank { defaultDir }
                            onSelectDirectory("Select Output Folder", currentDir) { pickedDir ->
                                onValueChange(replaceDirectoryInPath(value, pickedDir, defaultName))
                            }
                        },
                    ) {
                        Text("Folder...")
                    }
                }
            }
        }
        PluginInputField.TYPE_DIRECTORY -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(labelText) },
                    placeholder = field.placeholder?.let { ph -> { Text(ph) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (onSelectDirectory != null) {
                    OutlinedButton(
                        onClick = {
                            onSelectDirectory("Select ${field.label}", value.ifBlank { defaultDir }, onValueChange)
                        },
                    ) {
                        Text("Browse...")
                    }
                }
            }
        }
        else -> {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(labelText) },
                placeholder = field.placeholder?.let { ph -> { Text(ph) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun RunPluginResultBanner(
    result: StandalonePluginRunResult,
    showOmcManualHint: Boolean,
) {
    val containerColor =
        if (result.isOk) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
    val contentColor =
        if (result.isOk) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text =
                    if (result.isOk) {
                        result.message ?: "Plugin completed successfully."
                    } else {
                        result.error ?: "Plugin execution failed."
                    },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
            )
            if (result.isOk && !result.outputPath.isNullOrBlank()) {
                Text(
                    text = "Saved to: ${result.outputPath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                )
                if (showOmcManualHint) {
                    Text(
                        text =
                            "Next step: Open Valuation Assistant > Comparable Sales & Spot > " +
                                "Import Market Comps (OMC) to load this file.",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                    )
                }
            }
            result.warnings.take(5).forEach { warning ->
                Text(
                    text = "Warning: $warning",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                )
            }
        }
    }
}
