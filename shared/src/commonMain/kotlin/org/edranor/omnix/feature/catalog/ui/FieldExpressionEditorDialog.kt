package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition

@Composable
fun FieldExpressionEditorDialog(
    initialExpression: String,
    allFields: List<FieldDefinition>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialExpression,
                selection = TextRange(initialExpression.length),
            ),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Expression Editor") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp, max = 500.dp)) {
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    label = { Text("Expression Template") },
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("Click a field below to insert it at the cursor position.") },
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Available Fields:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(allFields.sortedBy { it.label ?: it.name }) { field ->
                        TextButton(
                            onClick = {
                                val fieldToken = "\${${field.name}}"
                                val currentText = textFieldValue.text
                                val cursorStart = textFieldValue.selection.start
                                val cursorEnd = textFieldValue.selection.end

                                val newText = currentText.substring(0, cursorStart) + fieldToken + currentText.substring(cursorEnd)
                                val newCursorPos = cursorStart + fieldToken.length

                                textFieldValue =
                                    TextFieldValue(
                                        text = newText,
                                        selection = TextRange(newCursorPos),
                                    )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(field.label ?: field.name, modifier = Modifier.weight(1f))
                                Text(
                                    field.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(textFieldValue.text) }) {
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
