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
import org.edranor.timbrix.presentation.DenominationsViewModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun DenominationEditor(viewModel: DenominationsViewModel) {
    val denominations by viewModel.denominations.collectAsState(initial = emptyList())
    val countries by viewModel.countries.collectAsState(initial = emptyList())
    val categories by viewModel.categories.collectAsState(initial = emptyList())

    val editingDenomination by viewModel.editingDenomination.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Denominations", style = MaterialTheme.typography.headlineSmall)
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
                            Text("Symbol", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Country", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(denominations) { denomination ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val displayNameText =
                                if (!denomination.displayName.isNullOrBlank()) {
                                    "${denomination.name} (${denomination.displayName})"
                                } else {
                                    denomination.name
                                }
                            Text(displayNameText, modifier = Modifier.weight(2f))
                            Text(denomination.symbol ?: "-", modifier = Modifier.weight(1f))
                            val country = countries.find { it.id == denomination.countryId }
                            val countryDisplay = country?.shortName?.takeIf { it.isNotBlank() } ?: country?.name ?: "Unknown"
                            Text(countryDisplay, modifier = Modifier.weight(2f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit Details",
                                    onClick = { viewModel.setEditingSymbolDenomination(denomination) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit Details") }
                                TooltipIconButton(
                                    text = "Create Rule",
                                    onClick = { viewModel.setEditingDenomination(denomination) },
                                ) { Icon(Icons.Default.Add, contentDescription = "Create Rule") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    val editingSymbolDenomination by viewModel.editingSymbolDenomination.collectAsState()

    if (editingSymbolDenomination != null) {
        var symbol by remember { mutableStateOf(editingSymbolDenomination?.symbol ?: "") }
        var displayName by remember { mutableStateOf(editingSymbolDenomination?.displayName ?: "") }
        var isSymbolPrefix by remember { mutableStateOf(editingSymbolDenomination?.isSymbolPrefix ?: false) }
        AlertDialog(
            onDismissRequest = { viewModel.setEditingSymbolDenomination(null) },
            title = { Text("Edit Details for '${editingSymbolDenomination?.name}'") },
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
                    viewModel.updateDetails(
                        editingSymbolDenomination!!.id,
                        symbol.takeIf { it.isNotBlank() },
                        displayName.takeIf { it.isNotBlank() },
                        isSymbolPrefix,
                    )
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setEditingSymbolDenomination(null) }) { Text("Cancel") }
            },
        )
    }

    if (editingDenomination != null) {
        val targetCandidates = denominations.filter { it.countryId == editingDenomination?.countryId && it.id != editingDenomination?.id }
        var targetDenominationId by remember { mutableStateOf<String?>(null) }
        var categoryId by remember { mutableStateOf<String?>(null) }
        var multiplierString by remember { mutableStateOf("1.0") }

        var targetDropdownExpanded by remember { mutableStateOf(false) }
        var categoryDropdownExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                viewModel.setEditingDenomination(null)
            },
            title = { Text("Map '${editingDenomination?.name}' to Base Denomination") },
            text = {
                Column {
                    Text(
                        "This will convert all existing items using '${editingDenomination?.name}' " +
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
                            viewModel.applyRule(editingDenomination!!, targetDenominationId!!, categoryId!!, parsedMultiplier)
                        }
                    },
                    enabled = targetDenominationId != null && categoryId != null && parsedMultiplier != null,
                ) { Text("Apply Rule") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setEditingDenomination(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(appError ?: "") },
            confirmButton = {
                Button(onClick = { viewModel.clearError() }) { Text("OK") }
            },
        )
    }
}
