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
import org.edranor.timbrix.presentation.CategoriesViewModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

/**
 * Editor for managing Category reference data.
 *
 * @param viewModel The ViewModel handling category operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CategoryEditor(viewModel: CategoriesViewModel) {
    val categories by viewModel.categories.collectAsState(initial = emptyList())
    val catalogs by viewModel.catalogs.collectAsState(initial = emptyList())

    val editingCategory by viewModel.editingCategory.collectAsState()
    val deletingCategory by viewModel.deletingCategory.collectAsState()
    val isAdding by viewModel.isAddingCategory.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Categories", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Category", onClick = { viewModel.setAddingCategory(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Category")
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
                            Text("Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text("UI Schema", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Def Catalog", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(categories) { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.name, modifier = Modifier.weight(2f))
                            Text(category.uiSchema ?: "{}", modifier = Modifier.weight(1f))
                            Text(catalogs.find { it.id == category.defaultCatalogId }?.code ?: "-", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCategory(category) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCategory(category) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCategory != null) {
        var name by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
        var uiSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.uiSchema ?: "") }
        var validationSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.validationSchema ?: "") }
        var defaultCatalogId by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.defaultCatalogId) }
        var dropdownExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCategory(false)
                viewModel.setEditingCategory(null)
            },
            title = { Text(if (isAdding) "Add Category" else "Edit Category") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = {
                        Text(
                            "Name (e.g. stamps)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = uiSchema, onValueChange = {
                        uiSchema = it
                    }, label = {
                        Text(
                            "UI Schema (JSON)",
                        )
                    }, singleLine = false, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = validationSchema, onValueChange = {
                        validationSchema = it
                    }, label = {
                        Text("Validation Schema (JSON)")
                    }, singleLine = false, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))

                    Box {
                        val selectedCode = catalogs.find { it.id == defaultCatalogId }?.code ?: "None"
                        Button(onClick = { dropdownExpanded = true }) {
                            Text("Global Default Catalog: $selectedCode")
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    defaultCatalogId = null
                                    dropdownExpanded = false
                                },
                            )
                            catalogs.forEach { cat ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("${cat.code} - ${cat.name}") },
                                    onClick = {
                                        defaultCatalogId = cat.id
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCategory(name, uiSchema, validationSchema, defaultCatalogId) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCategory(false)
                    viewModel.setEditingCategory(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCategory != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCategory() },
            title = { Text("Delete Category") },
            text = { Text("Are you sure you want to delete '${deletingCategory?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCategory() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCategory() }) { Text("Cancel") }
            },
        )
    }
}
