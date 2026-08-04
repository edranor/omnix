package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.timbrix.shared.domain.CatalogModel
import org.edranor.timbrix.shared.domain.CategoryModel
import org.edranor.timbrix.shared.domain.CountryModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CrudColumn
import org.edranor.timbrix.ui.components.CrudListEditor

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryEditor(
    countries: List<CountryModel>,
    catalogs: List<CatalogModel>,
    categories: List<CategoryModel>,
    editingCountry: CountryModel?,
    deletingCountry: CountryModel?,
    isAdding: Boolean,
    appError: String?,
    countryDefaultCatalogs: Map<String, String>,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CountryModel?) -> Unit,
    onAttemptDelete: (CountryModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (
        name: String,
        code: String,
        shortName: String,
        defaultCatalogs: Map<String, String?>,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CountryModel>("Name", 2f) { Text(it.name) },
            CrudColumn<CountryModel>("ISO Code", 1f) { Text(it.code ?: "-") },
            CrudColumn<CountryModel>("Short Name", 1f) { Text(it.shortName ?: "-") },
        )

    CrudListEditor(
        title = "Manage Countries",
        items = countries,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCountry != null) {
                var name by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.name ?: "") }
                var code by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.code ?: "") }
                var shortName by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.shortName ?: "") }

                var defaultCatalogs by remember(isAdding, editingCountry, countryDefaultCatalogs) {
                    mutableStateOf(countryDefaultCatalogs)
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Country" else "Edit Country") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name (e.g. United Kingdom)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text("ISO Code (e.g. GB)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = shortName,
                                onValueChange = { shortName = it },
                                label = { Text("Short Name (e.g. UK)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )

                            categories.forEach { category ->
                                var dropdownExpanded by remember { mutableStateOf(false) }
                                val currentCatalogId = defaultCatalogs[category.id]

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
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
                        Button(onClick = { onSave(name, code, shortName, defaultCatalogs) }) { Text("Save") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) { Text("Cancel") }
                    },
                )
            }

            if (deletingCountry != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Country") },
                    text = { Text("Are you sure you want to delete '${deletingCountry.name}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text("OK") }
                    },
                )
            }
        },
    )
}
