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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import org.edranor.timbrix.presentation.CountriesViewModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

/**
 * Editor for managing Country reference data.
 *
 * @param viewModel The ViewModel handling country operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryEditor(viewModel: CountriesViewModel) {
    val countries by viewModel.countries.collectAsState(initial = emptyList())
    val catalogs by viewModel.catalogs.collectAsState(initial = emptyList())
    val categories by viewModel.categories.collectAsState(initial = emptyList())

    val editingCountry by viewModel.editingCountry.collectAsState()
    val deletingCountry by viewModel.deletingCountry.collectAsState()
    val isAdding by viewModel.isAddingCountry.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Countries", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Country", onClick = { viewModel.setAddingCountry(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Country")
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
                            Text("ISO Code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Short Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(countries) { country ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(country.name, modifier = Modifier.weight(2f))
                            Text(country.code ?: "-", modifier = Modifier.weight(1f))
                            Text(country.shortName ?: "-", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCountry(country) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCountry(country) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCountry != null) {
        var name by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.name ?: "") }
        var code by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.code ?: "") }
        var shortName by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.shortName ?: "") }
        
        var defaultCatalogs by remember(isAdding, editingCountry) {
            mutableStateOf(
                editingCountry?.let { viewModel.getCountryDefaultCatalogs(it.id) } ?: emptyMap()
            )
        }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCountry(false)
                viewModel.setEditingCountry(null)
            },
            title = { Text(if (isAdding) "Add Country" else "Edit Country") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = {
                        Text(
                            "Full Name (e.g. United Kingdom)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "ISO Code (e.g. GB)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = shortName, onValueChange = {
                        shortName = it
                    }, label = {
                        Text(
                            "Short Name (e.g. UK)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))

                    categories.forEach { category ->
                        var dropdownExpanded by remember { mutableStateOf(false) }
                        val currentCatalogId = defaultCatalogs[category.id]
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall)
                        ) {
                            Text("${category.name} Default:", modifier = Modifier.weight(1f))
                            Box {
                                val selectedCode = catalogs.find { it.id == currentCatalogId }?.code ?: "None"
                                Button(onClick = { dropdownExpanded = true }) {
                                    Text(selectedCode)
                                }
                                DropdownMenu(
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None") },
                                        onClick = {
                                            val newMap = defaultCatalogs.toMutableMap()
                                            newMap.remove(category.id)
                                            defaultCatalogs = newMap
                                            dropdownExpanded = false
                                        },
                                    )
                                    catalogs.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text("${cat.code} - ${cat.name}") },
                                            onClick = {
                                                val newMap = defaultCatalogs.toMutableMap()
                                                newMap[category.id] = cat.id
                                                defaultCatalogs = newMap
                                                dropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCountry(name, code, shortName, defaultCatalogs) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCountry(false)
                    viewModel.setEditingCountry(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCountry != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCountry() },
            title = { Text("Delete Country") },
            text = { Text("Are you sure you want to delete '${deletingCountry?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCountry() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCountry() }) { Text("Cancel") }
            },
        )
    }
}
