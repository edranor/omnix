package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.feature.settings.presentation.CustomScriptsIntent
import org.edranor.omnix.feature.settings.presentation.CustomScriptsViewModel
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
            FilledTonalButton(
                onClick = {
                    editingScript =
                        CustomScriptModel(
                            0,
                            "",
                            "/**\n * Cleansing hook called for each item during CSV import.\n * Return modified item, or return null to drop the item.\n */\nfunction cleanItem(item) {\n    return item;\n}\n",
                        )
                    isEditing = true
                },
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Script")
            }
        }

        Text(
            text = "Configure custom Javascript scripts to process imports.",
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
                    text = "No scripts configured.",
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
                                Text(text = script.name, style = MaterialTheme.typography.titleSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TooltipIconButton(
                                    text = "Edit ${script.name}",
                                    onClick = {
                                        editingScript = script
                                        isEditing = true
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${script.name}", modifier = Modifier.size(18.dp))
                                }
                                TooltipIconButton(
                                    text = "Delete ${script.name}",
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

    if (isEditing && editingScript != null) {
        CustomScriptEditorDialog(
            script = editingScript!!,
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
                    .widthIn(min = 540.dp, max = 640.dp)
                    .fillMaxWidth(0.55f)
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
                        placeholder = "e.g. MyCustomImporter",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesktopFormField(
                            label = "Load from File (Absolute Path)",
                            value = filePath,
                            onValueChange = {
                                filePath = it
                                errorMessage = null
                            },
                            placeholder = "Select or enter file path...",
                            isError = errorMessage != null,
                            errorMessage = errorMessage,
                            modifier = Modifier.weight(1f),
                        )

                        if (onSelectFile != null) {
                            OutlinedButton(
                                onClick = {
                                    onSelectFile("Select Script File", filePath) { selectedPath ->
                                        handleFileLoaded(selectedPath)
                                    }
                                },
                                modifier = Modifier.padding(top = 22.dp).height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = "Browse Script File",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browse", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (filePath.isNotBlank()) {
                                    handleFileLoaded(filePath)
                                } else if (onSelectFile != null) {
                                    onSelectFile("Select Script File", filePath) { selectedPath ->
                                        handleFileLoaded(selectedPath)
                                    }
                                }
                            },
                            enabled = filePath.isNotBlank() || onSelectFile != null,
                            modifier = Modifier.padding(top = 22.dp).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        ) {
                            Text("Load", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    DesktopFormField(
                        label = "Javascript Content",
                        value = content,
                        onValueChange = { content = it },
                        placeholder = "Enter Javascript code...",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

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
                            onSave(CustomScriptModel(script.id, name.trim(), content))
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
