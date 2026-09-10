package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.edranor.omnix.database.Custom_script as CustomScript
import org.edranor.omnix.feature.settings.presentation.CustomScriptsIntent
import org.edranor.omnix.feature.settings.presentation.CustomScriptsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CustomScriptsSettingsPanel(viewModel: CustomScriptsViewModel = koinViewModel()) {
    val state = viewModel.state.collectAsState()
    val scripts = state.value.scripts
    var editingScript by remember { mutableStateOf<CustomScript?>(null) }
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
            Button(
                onClick = {
                    editingScript = CustomScript(0, "", "")
                    isEditing = true
                },
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add", tint = Color.Black)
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
            Text(
                text = "No scripts configured.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            scripts.forEach { script ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = script.name, style = MaterialTheme.typography.titleSmall)
                        }
                        Row {
                            IconButton(onClick = {
                                editingScript = script
                                isEditing = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = Color.Black)
                            }
                            IconButton(onClick = { viewModel.processIntent(CustomScriptsIntent.RemoveScript(script.id)) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = Color.Black)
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
                    viewModel.processIntent(CustomScriptsIntent.AddScript(updatedScript.name, updatedScript.script_content))
                } else {
                    viewModel.processIntent(
                        CustomScriptsIntent.UpdateScript(updatedScript.id, updatedScript.name, updatedScript.script_content),
                    )
                }
                isEditing = false
            },
        )
    }
}

@Composable
fun CustomScriptEditorDialog(
    script: CustomScript,
    onDismiss: () -> Unit,
    onSave: (CustomScript) -> Unit,
) {
    var name by remember { mutableStateOf(script.name) }
    var content by remember { mutableStateOf(script.script_content) }
    var filePath by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (script.id == 0L) "Add Script" else "Edit Script") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Script Name") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = filePath,
                        onValueChange = { filePath = it },
                        label = { Text("Load from File (Absolute Path)") },
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (filePath.isNotBlank()) {
                                content = org.edranor.omnix.util.FileReader.readFileContent(filePath)
                            }
                        },
                    ) {
                        Text("Load")
                    }
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Javascript Content") },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    maxLines = 10,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(CustomScript(script.id, name, content))
                },
                enabled = name.isNotBlank() && content.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
