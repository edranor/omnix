package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoreSchemaEditorDialog(
    coreSchemaManager: CoreSchemaManager,
    onSaved: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    var isGlobalMode by remember { mutableStateOf(false) }

    val globalSchema = remember { coreSchemaManager.getGlobalSchema() ?: CoreSchemaManager.DEFAULT_SCHEMA }
    val dbSchema = remember { coreSchemaManager.getDatabaseSchema() }

    var editedSchema by remember(isGlobalMode) {
        mutableStateOf(if (isGlobalMode) globalSchema.sortedBy { it.name } else (dbSchema ?: globalSchema).sortedBy { it.name })
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.fillMaxWidth(0.9f),
        title = { Text("Core Fields Schema Mapping") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f)) {
                // Toggle
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                            ),
                        tooltip = {
                            PlainTooltip {
                                Text(
                                    "Editing LOCAL overrides. These apply ONLY to the currently active database.",
                                )
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        Text(
                            text = "Local Override",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.clickable { isGlobalMode = false }.padding(end = 8.dp),
                            color = if (!isGlobalMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isGlobalMode,
                        onCheckedChange = { isGlobalMode = it },
                    )
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                            ),
                        tooltip = {
                            PlainTooltip {
                                Text(
                                    "Editing GLOBAL fallbacks. These apply to all databases that don't have their own overrides.",
                                )
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        Text(
                            text = "Global Default",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.clickable { isGlobalMode = true }.padding(start = 8.dp),
                            color = if (isGlobalMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Core Property", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.3f))
                    Text("Alias", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.35f))
                    Text("Display Name", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.35f))
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    itemsIndexed(
                        items = editedSchema,
                        key = { _, item -> item.name },
                    ) { index, field ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = field.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(0.3f),
                            )

                            val alias = field.import_aliases?.firstOrNull() ?: field.name
                            OutlinedTextField(
                                value = alias,
                                onValueChange = { newAlias ->
                                    val newAliases = if (newAlias.isNotBlank()) listOf(newAlias) else emptyList()
                                    val newList = editedSchema.toMutableList()
                                    newList[index] = field.copy(import_aliases = newAliases)
                                    editedSchema = newList
                                },
                                label = null,
                                singleLine = true,
                                modifier = Modifier.weight(0.35f),
                            )

                            OutlinedTextField(
                                value = field.label ?: field.name,
                                onValueChange = { newLabel ->
                                    val newList = editedSchema.toMutableList()
                                    newList[index] = field.copy(label = newLabel)
                                    editedSchema = newList
                                },
                                label = null,
                                singleLine = true,
                                modifier = Modifier.weight(0.35f),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isGlobalMode && dbSchema != null) {
                    TextButton(
                        onClick = {
                            coreSchemaManager.saveDatabaseSchema(null)
                            onSaved()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Clear DB Override")
                    }
                }

                TextButton(
                    onClick = {
                        val allAliases = editedSchema.map { it.import_aliases?.firstOrNull() ?: it.name }
                        val duplicates = allAliases.groupBy { it }.filter { it.value.size > 1 }.keys
                        if (duplicates.isNotEmpty()) {
                            errorMessage = "Duplicate aliases found: ${duplicates.joinToString()}"
                        } else {
                            if (isGlobalMode) {
                                coreSchemaManager.saveGlobalSchema(editedSchema)
                            } else {
                                coreSchemaManager.saveDatabaseSchema(editedSchema)
                            }
                            onSaved()
                        }
                    },
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
