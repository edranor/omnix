package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import org.edranor.timbrix.shared.domain.CategoryModel
import org.edranor.timbrix.shared.domain.CountryModel
import org.edranor.timbrix.shared.domain.DenominationModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CrudColumn
import org.edranor.timbrix.ui.components.CrudListEditor
import org.edranor.timbrix.ui.components.TooltipIconButton

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun DenominationEditor(
    denominations: List<DenominationModel>,
    countries: List<CountryModel>,
    categories: List<CategoryModel>,
    editingSymbolDenomination: DenominationModel?,
    editingDenomination: DenominationModel?,
    appError: String?,
    onSetEditingSymbol: (DenominationModel?) -> Unit,
    onSetEditingDenomination: (DenominationModel?) -> Unit,
    onUpdateDetails: (
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
    ) -> Unit,
    onCreateMappingRule: (
        originalId: String,
        targetId: String,
        categoryId: String,
        multiplier: Double,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<DenominationModel>("Original Name", 2f) { Text(it.name) },
            CrudColumn<DenominationModel>("Display Name", 2f) { Text(it.displayName ?: "-") },
            CrudColumn<DenominationModel>("Symbol", 1f) { Text(it.symbol ?: "-") },
            CrudColumn<DenominationModel>("Country", 2f) {
                val country = countries.find { c -> c.id == it.countryId }
                val countryDisplay = country?.shortName?.takeIf { s -> s.isNotBlank() } ?: country?.name ?: "Unknown"
                Text(countryDisplay)
            },
        )

    CrudListEditor(
        title = "Manage Denominations",
        items = denominations,
        columns = columns,
        onAddClick = null,
        onEditClick = null,
        onDeleteClick = null,
        customActions = { denomination ->
            TooltipIconButton(
                text = "Edit Details",
                onClick = { onSetEditingSymbol(denomination) },
            ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit Details") }
            TooltipIconButton(
                text = "Create Rule",
                onClick = { onSetEditingDenomination(denomination) },
            ) { Icon(Icons.Default.Add, contentDescription = "Create Rule") }
        },
        dialogContent = {
            if (editingSymbolDenomination != null) {
                var symbol by remember { mutableStateOf(editingSymbolDenomination.symbol ?: "") }
                var displayName by remember { mutableStateOf(editingSymbolDenomination.displayName ?: "") }
                var isSymbolPrefix by remember { mutableStateOf(editingSymbolDenomination.isSymbolPrefix) }
                AlertDialog(
                    onDismissRequest = { onSetEditingSymbol(null) },
                    title = { Text("Edit Details for '${editingSymbolDenomination.name}'") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Display Name (e.g. Farthing)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = symbol,
                                onValueChange = { symbol = it },
                                label = { Text("Symbol (e.g. £, $, d)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                androidx.compose.material3.Checkbox(
                                    checked = isSymbolPrefix,
                                    onCheckedChange = { isSymbolPrefix = it },
                                )
                                Text("Symbol is a prefix (e.g. £1 vs 1d)")
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            onUpdateDetails(
                                editingSymbolDenomination.id,
                                symbol.takeIf { it.isNotBlank() },
                                displayName.takeIf { it.isNotBlank() },
                                isSymbolPrefix,
                            )
                        }) { Text("Save") }
                    },
                    dismissButton = {
                        TextButton(onClick = { onSetEditingSymbol(null) }) { Text("Cancel") }
                    },
                )
            }

            if (editingDenomination != null) {
                val targetCandidates =
                    denominations.filter {
                        it.countryId == editingDenomination.countryId && it.id != editingDenomination.id
                    }
                var targetDenominationId by remember { mutableStateOf<String?>(null) }
                var categoryId by remember { mutableStateOf<String?>(null) }
                var multiplierString by remember { mutableStateOf("1.0") }

                var targetDropdownExpanded by remember { mutableStateOf(false) }
                var categoryDropdownExpanded by remember { mutableStateOf(false) }

                AlertDialog(
                    onDismissRequest = {
                        onSetEditingDenomination(null)
                    },
                    title = { Text("Map '${editingDenomination.name}' to Base Denomination") },
                    text = {
                        Column {
                            Text(
                                "This will convert all existing items using '${editingDenomination.name}' " +
                                    "to the target denomination by multiplying their face value. " +
                                    "It will also create an import rule for future imports.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                Text("Category:", modifier = Modifier.weight(1f))
                                Box {
                                    val selectedName = categories.find { it.id == categoryId }?.name ?: "Select Category"
                                    Button(onClick = { categoryDropdownExpanded = true }) {
                                        Text(selectedName)
                                    }
                                    DropdownMenu(
                                        expanded = categoryDropdownExpanded,
                                        onDismissRequest = { categoryDropdownExpanded = false },
                                    ) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.name) },
                                                onClick = {
                                                    categoryId = cat.id
                                                    categoryDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                Text("Target:", modifier = Modifier.weight(1f))
                                Box {
                                    val selectedName = targetCandidates.find { it.id == targetDenominationId }?.name ?: "Select Target"
                                    Button(onClick = { targetDropdownExpanded = true }) {
                                        Text(selectedName)
                                    }
                                    DropdownMenu(
                                        expanded = targetDropdownExpanded,
                                        onDismissRequest = { targetDropdownExpanded = false },
                                    ) {
                                        targetCandidates.forEach { den ->
                                            DropdownMenuItem(
                                                text = { Text(den.name) },
                                                onClick = {
                                                    targetDenominationId = den.id
                                                    targetDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = multiplierString,
                                onValueChange = { multiplierString = it },
                                label = { Text("Multiplier (e.g. 0.25)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                        }
                    },
                    confirmButton = {
                        val parsedMultiplier = multiplierString.toDoubleOrNull()
                        Button(
                            onClick = {
                                if (targetDenominationId != null && categoryId != null && parsedMultiplier != null) {
                                    onCreateMappingRule(
                                        editingDenomination.id,
                                        targetDenominationId!!,
                                        categoryId!!,
                                        parsedMultiplier,
                                    )
                                }
                            },
                            enabled = targetDenominationId != null && categoryId != null && parsedMultiplier != null,
                        ) { Text("Create Rule") }
                    },
                    dismissButton = {
                        TextButton(onClick = { onSetEditingDenomination(null) }) { Text("Cancel") }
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
