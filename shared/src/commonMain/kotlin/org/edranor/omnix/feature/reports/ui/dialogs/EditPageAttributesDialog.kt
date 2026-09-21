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

package org.edranor.omnix.feature.reports.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset

/**
 * Dialog for editing page attributes such as title, header, footer, custom dimensions, and row spacing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPageAttributesDialog(
    page: PageModel,
    pageSet: PageSetModel?,
    templates: List<String> = emptyList(),
    onSave: (PageModel) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(page.title ?: "") }
    var header by remember { mutableStateOf(page.header ?: "") }
    var subHeader by remember { mutableStateOf(page.subHeader ?: "") }
    var footer by remember { mutableStateOf(page.footer ?: "") }
    var rowSpacing by remember { mutableStateOf(page.rowSpacing?.toString() ?: "") }
    var fontFamily by remember { mutableStateOf(page.fontFamily ?: "") }
    var fontSize by remember { mutableStateOf(page.fontSize?.toString() ?: "") }
    var pageWidth by remember { mutableStateOf(page.pageWidth?.toString() ?: "") }
    var pageHeight by remember { mutableStateOf(page.pageHeight?.toString() ?: "") }
    var templateFilename by remember { mutableStateOf(page.templateFilename) }

    var selectedPreset by remember {
        mutableStateOf(
            if (page.pageWidth != null && page.pageHeight != null) {
                PageSizePreset.fromDimensions(page.pageWidth, page.pageHeight)
            } else {
                null
            },
        )
    }
    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Page Attributes") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Page Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = { Text("Header") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = subHeader,
                    onValueChange = { subHeader = it },
                    label = { Text("Sub-header") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("Footer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Text("Page Size (optional override):", style = MaterialTheme.typography.bodyMedium)
                val pageSetDefaultPreset = pageSet?.let { PageSizePreset.fromDimensions(it.pageWidth, it.pageHeight) }
                val defaultLabel = "Default (${pageSetDefaultPreset?.displayName ?: "US Letter"})"
                ExposedDropdownMenuBox(
                    expanded = presetDropdownExpanded,
                    onExpandedChange = { presetDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedPreset?.displayName ?: defaultLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Page Size Preset") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded) },
                        modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = presetDropdownExpanded,
                        onDismissRequest = { presetDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(defaultLabel) },
                            onClick = {
                                selectedPreset = null
                                pageWidth = ""
                                pageHeight = ""
                                presetDropdownExpanded = false
                            },
                        )
                        PageSizePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.displayName) },
                                onClick = {
                                    selectedPreset = preset
                                    presetDropdownExpanded = false
                                    if (preset != PageSizePreset.CUSTOM) {
                                        pageWidth = preset.widthMm.toString()
                                        pageHeight = preset.heightMm.toString()
                                    }
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = pageWidth,
                        onValueChange = {
                            pageWidth = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Width (mm)") },
                        placeholder = { Text(pageSet?.pageWidth?.toString() ?: "215.9") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = pageHeight,
                        onValueChange = {
                            pageHeight = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Height (mm)") },
                        placeholder = { Text(pageSet?.pageHeight?.toString() ?: "279.4") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = rowSpacing,
                    onValueChange = { rowSpacing = it },
                    label = { Text("Row Spacing (mm)") },
                    placeholder = { Text("Default (${pageSet?.verticalSpacing ?: 5.0} mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = fontFamily,
                        onValueChange = { fontFamily = it },
                        label = { Text("Font Family") },
                        placeholder = { Text("HN") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        label = { Text("Font Size") },
                        placeholder = { Text("10.0") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                Text("Template (optional override):", style = MaterialTheme.typography.bodyMedium)
                val pageSetDefaultTemplate = pageSet?.templateFilename?.takeIf { it.isNotBlank() } ?: "default.jinja"
                val defaultTemplateLabel = "Default ($pageSetDefaultTemplate)"
                ExposedDropdownMenuBox(
                    expanded = templateDropdownExpanded,
                    onExpandedChange = { templateDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = templateFilename?.takeIf { it.isNotBlank() } ?: defaultTemplateLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Page Template") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded) },
                        modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = templateDropdownExpanded,
                        onDismissRequest = { templateDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(defaultTemplateLabel) },
                            onClick = {
                                templateFilename = null
                                templateDropdownExpanded = false
                            },
                        )
                        val availableTemplates =
                            if (templates.isEmpty()) {
                                listOf(org.edranor.omnix.core.utils.BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
                            } else {
                                templates
                            }
                        availableTemplates.forEach { template ->
                            DropdownMenuItem(
                                text = { Text(template) },
                                onClick = {
                                    templateFilename = template
                                    templateDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    page.copy(
                        title = title.takeIf { it.isNotBlank() },
                        header = header.takeIf { it.isNotBlank() },
                        subHeader = subHeader.takeIf { it.isNotBlank() },
                        footer = footer.takeIf { it.isNotBlank() },
                        rowSpacing = rowSpacing.toDoubleOrNull(),
                        fontFamily = fontFamily.takeIf { it.isNotBlank() },
                        fontSize = fontSize.toDoubleOrNull(),
                        pageWidth = pageWidth.toDoubleOrNull(),
                        pageHeight = pageHeight.toDoubleOrNull(),
                        templateFilename = templateFilename?.takeIf { it.isNotBlank() },
                    ),
                )
            }) {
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
