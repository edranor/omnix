/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.valuation.domain.ResearchLinkBuilder
import org.edranor.omnix.feature.valuation.domain.ResearchLinkTemplate
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel

/**
 * Settings card for configuring the marketplace research link pills shown in Specimen Valuation
 * and Reference Item Market Data (enable/disable built-ins, edit URLs such as `ebay.co.uk`, or add custom sites).
 */
@Composable
@Suppress("LongMethod")
internal fun ResearchLinkTemplatesCard(viewModel: ValuationWorkbenchViewModel) {
    val valState by viewModel.state.collectAsState()
    val templates = valState.researchLinkTemplates
    val isCustomized = templates != ResearchLinkBuilder.DEFAULT_TEMPLATES

    var editingTemplate by remember { mutableStateOf<ResearchLinkTemplate?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Marketplace Research Links",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Customize the quick-search pills shown in Specimen Valuation and Market Data. Toggle sites on/off, adjust regional URLs (e.g. ebay.co.uk), or add custom marketplaces using {query}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            templates.forEachIndexed { index, tpl ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                ResearchLinkTemplateRow(
                    template = tpl,
                    onToggleEnabled = { enabled ->
                        val updated = templates.map { if (it.id == tpl.id) it.copy(enabled = enabled) else it }
                        viewModel.updateResearchLinkTemplates(updated)
                    },
                    onEdit = { editingTemplate = tpl },
                    onDelete = {
                        viewModel.updateResearchLinkTemplates(templates.filterNot { it.id == tpl.id })
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = isCustomized,
                    onClick = { viewModel.resetResearchLinkTemplates() },
                ) {
                    Text("Reset Defaults")
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { showAddDialog = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Marketplace")
                }
            }
        }
    }

    if (showAddDialog || editingTemplate != null) {
        AddEditResearchLinkDialog(
            existing = editingTemplate,
            onDismiss = {
                showAddDialog = false
                editingTemplate = null
            },
            onSave = { saved ->
                val updated =
                    if (editingTemplate != null) {
                        templates.map { if (it.id == saved.id) saved else it }
                    } else {
                        templates + saved
                    }
                viewModel.updateResearchLinkTemplates(updated)
                showAddDialog = false
                editingTemplate = null
            },
        )
    }
}

@Composable
private fun ResearchLinkTemplateRow(
    template: ResearchLinkTemplate,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val scopeLabel =
        if (template.categories.isEmpty()) {
            "All categories"
        } else {
            template.categories.joinToString(", ")
        }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Switch(
            checked = template.enabled,
            onCheckedChange = onToggleEnabled,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color =
                    if (template.enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            Text(
                text = "${template.urlTemplate} • $scopeLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit ${template.name}", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, contentDescription = "Delete ${template.name}", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AddEditResearchLinkDialog(
    existing: ResearchLinkTemplate?,
    onDismiss: () -> Unit,
    onSave: (ResearchLinkTemplate) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var urlTemplate by remember(existing) { mutableStateOf(existing?.urlTemplate.orEmpty()) }
    var categoriesText by remember(existing) { mutableStateOf(existing?.categories?.joinToString(", ").orEmpty()) }
    var negativeKeywordsText by remember(existing) {
        mutableStateOf(existing?.negativeKeywords?.joinToString(", ").orEmpty())
    }

    val cleanUrl = urlTemplate.trim()
    val urlValid =
        (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) && cleanUrl.contains("{query}")
    val canSave = name.isNotBlank() && urlValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Marketplace Link" else "Edit Marketplace Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name (e.g. eBay UK Sold)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = urlTemplate,
                    onValueChange = { urlTemplate = it },
                    label = { Text("URL Template (must include {query})") },
                    placeholder = { Text("https://www.ebay.co.uk/sch/i.html?_nkw={query}&LH_Sold=1&LH_Complete=1") },
                    isError = urlTemplate.isNotBlank() && !urlValid,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = categoriesText,
                    onValueChange = { categoriesText = it },
                    label = { Text("Categories (comma-separated, blank = all)") },
                    placeholder = { Text("e.g. stamps, covers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = negativeKeywordsText,
                    onValueChange = { negativeKeywordsText = it },
                    label = { Text("Excluded Keywords (comma-separated, optional)") },
                    placeholder = { Text("e.g. lot, reprint, facsimile") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val parsedCategories =
                        categoriesText
                            .split(',')
                            .map { it.trim().lowercase() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                    val parsedNegatives =
                        negativeKeywordsText
                            .split(',')
                            .map { it.trim().removePrefix("-") }
                            .filter { it.isNotEmpty() }
                            .distinct()
                    val slug =
                        name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "custom" }
                    onSave(
                        ResearchLinkTemplate(
                            id = existing?.id ?: "custom_$slug",
                            name = name.trim(),
                            urlTemplate = cleanUrl,
                            categories = parsedCategories,
                            negativeKeywords = parsedNegatives,
                            enabled = existing?.enabled ?: true,
                        ),
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
