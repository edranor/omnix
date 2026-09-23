package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Dialog allowing users to edit formula templates and click on available fields to insert them.
 *
 * @param initialTemplate The initial template string to edit.
 * @param availableFields List of field names that can be inserted into the template.
 * @param onDismissRequest Callback invoked when the user dismisses the dialog without saving.
 * @param onSave Callback invoked with the updated template string when saved.
 * @param title The dialog title.
 * @param tokenFormatter Formatter function converting a field name into a token template expression (defaults to `{field}`).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FormulaEditorDialog(
    initialTemplate: String,
    availableFields: List<String>,
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
    title: String = "Formula Editor",
    tokenFormatter: (String) -> String = { "{$it}" },
) {
    var text by remember { mutableStateOf(initialTemplate) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    label = { Text("Template") },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Available Fields (click to insert):", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableFields.forEach { field ->
                        AssistChip(
                            onClick = { text += tokenFormatter(field) },
                            label = { Text(field) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
