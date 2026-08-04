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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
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
import org.edranor.timbrix.presentation.CatalogsViewModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

/**
 * Editor for managing Catalog reference data.
 *
 * @param viewModel The ViewModel handling catalog operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogEditor(viewModel: CatalogsViewModel) {
    val catalogs by viewModel.catalogs.collectAsState(initial = emptyList())
    val editingCatalog by viewModel.editingCatalog.collectAsState()
    val deletingCatalog by viewModel.deletingCatalog.collectAsState()
    val isAdding by viewModel.isAddingCatalog.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Catalogs", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Catalog", onClick = { viewModel.setAddingCatalog(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Catalog")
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
                            Text("Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text(
                                "Default",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(catalogs) { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cat.code, modifier = Modifier.weight(1f))
                            Text(cat.name, modifier = Modifier.weight(2f))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TooltipIconButton(
                                    text = if (cat.isSystemDefault) "System Default" else "Set as Default",
                                    onClick = {
                                        viewModel.setCatalogAsSystemDefault(cat.id)
                                    },
                                ) {
                                    if (cat.isSystemDefault) {
                                        Icon(Icons.Filled.Star, contentDescription = "Default", tint = MaterialTheme.colorScheme.primary)
                                    } else {
                                        Icon(Icons.Outlined.StarBorder, contentDescription = "Not Default")
                                    }
                                }
                            }
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCatalog(cat) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCatalog(cat) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCatalog != null) {
        var code by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.code ?: "") }
        var name by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.name ?: "") }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCatalog(false)
                viewModel.setEditingCatalog(null)
            },
            title = { Text(if (isAdding) "Add Catalog" else "Edit Catalog") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "Code (e.g. Sg)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCatalog(code, name) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCatalog(false)
                    viewModel.setEditingCatalog(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCatalog != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCatalog() },
            title = { Text("Delete Catalog") },
            text = { Text("Are you sure you want to delete '${deletingCatalog?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCatalog() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCatalog() }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { viewModel.clearError() }) { Text("OK") }
            },
        )
    }
}
