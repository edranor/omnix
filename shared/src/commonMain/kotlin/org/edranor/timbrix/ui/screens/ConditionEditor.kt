package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import org.edranor.timbrix.presentation.ConditionsViewModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

/**
 * Editor for managing Condition reference data.
 *
 * @param viewModel The ViewModel handling condition operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ConditionEditor(viewModel: ConditionsViewModel) {
    val conditions by viewModel.conditions.collectAsState(initial = emptyList())

    val editingCondition by viewModel.editingCondition.collectAsState()
    val deletingCondition by viewModel.deletingCondition.collectAsState()
    val isAdding by viewModel.isAddingCondition.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Conditions", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Condition", onClick = { viewModel.setAddingCondition(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Condition")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Description", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(conditions) { condition ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(condition.code, modifier = Modifier.weight(1f))
                            Text(condition.description ?: "-", modifier = Modifier.weight(2f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCondition(condition) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCondition(condition) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCondition != null) {
        var code by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.code ?: "") }
        var description by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.description ?: "") }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCondition(false)
                viewModel.setEditingCondition(null)
            },
            title = { Text(if (isAdding) "Add Condition" else "Edit Condition") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "Code (e.g. MNH)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = description, onValueChange = {
                        description = it
                    }, label = { Text("Description (e.g. Mint Never Hinged)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCondition(code, description) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCondition(false)
                    viewModel.setEditingCondition(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCondition != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCondition() },
            title = { Text("Delete Condition") },
            text = { Text("Are you sure you want to delete '${deletingCondition?.code}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCondition() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCondition() }) { Text("Cancel") }
            },
        )
    }
}
