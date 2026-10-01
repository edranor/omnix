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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.ui.components.ExpandableSection

/**
 * Dialog for editing page attributes such as name, custom dimensions, and horizontal and vertical spacing overrides.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPageAttributesDialog(
    page: PageModel,
    pageSet: PageSetModel?,
    templates: List<String> = emptyList(),
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    savedFilters: List<SavedDatasetModel> = emptyList(),
    onSave: (PageModel) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultColSpacing = pageSet?.horizontalSpacing ?: 5.0
    val defaultRowSpacing = pageSet?.verticalSpacing ?: 5.0
    val defaultColSpacingLabel = "Default ($defaultColSpacing mm)"
    val defaultRowSpacingLabel = "Default ($defaultRowSpacing mm)"

    var pageName by remember { mutableStateOf(page.name ?: "") }
    var selectedSetId by remember { mutableStateOf(page.setId) }
    var selectedFilterId by remember { mutableStateOf(page.filterId) }
    var setDropdownExpanded by remember { mutableStateOf(false) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
    var rowSpacing by remember {
        mutableStateOf(page.rowSpacing?.toString() ?: defaultRowSpacingLabel)
    }
    var colSpacing by remember {
        mutableStateOf(page.colSpacing?.toString() ?: defaultColSpacingLabel)
    }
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
    var advancedExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Page Attributes") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = pageName,
                    onValueChange = { pageName = it },
                    label = { Text("Page Name") },
                    placeholder = { Text("e.g. Page 1") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                if (collectibleSets.isNotEmpty() || savedFilters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (collectibleSets.isNotEmpty()) {
                            val activeSetName = collectibleSets.find { it.id == selectedSetId }?.name ?: "None"
                            ExposedDropdownMenuBox(
                                expanded = setDropdownExpanded,
                                onExpandedChange = { setDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeSetName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Source Set") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = setDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(
                                    expanded = setDropdownExpanded,
                                    onDismissRequest = { setDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None") },
                                        onClick = {
                                            selectedSetId = null
                                            setDropdownExpanded = false
                                        },
                                    )
                                    collectibleSets.forEach { set ->
                                        DropdownMenuItem(
                                            text = { Text(set.name) },
                                            onClick = {
                                                selectedSetId = set.id
                                                setDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        if (savedFilters.isNotEmpty()) {
                            val activeFilterName = savedFilters.find { it.id == selectedFilterId }?.name ?: "None"
                            ExposedDropdownMenuBox(
                                expanded = filterDropdownExpanded,
                                onExpandedChange = { filterDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeFilterName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Source Filter") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(
                                    expanded = filterDropdownExpanded,
                                    onDismissRequest = { filterDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None") },
                                        onClick = {
                                            selectedFilterId = null
                                            filterDropdownExpanded = false
                                        },
                                    )
                                    savedFilters.forEach { filter ->
                                        DropdownMenuItem(
                                            text = { Text(filter.name) },
                                            onClick = {
                                                selectedFilterId = filter.id
                                                filterDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FontFamilyDropdown(
                        fontFamily = fontFamily,
                        onFontFamilyChange = { fontFamily = it },
                        customFonts = customFonts,
                        modifier = Modifier.weight(1f),
                        label = { Text("Item Font Family") },
                    )
                    OutlinedTextField(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        label = { Text("Item Font Size") },
                        placeholder = { Text("10.0") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                ExpandableSection(
                    title = "Advanced Overrides",
                    expanded = advancedExpanded,
                    onToggle = { advancedExpanded = !advancedExpanded },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = colSpacing,
                            onValueChange = { colSpacing = it },
                            label = { Text("Horiz. Space (mm)") },
                            placeholder = { Text(defaultColSpacingLabel) },
                            trailingIcon =
                                if (colSpacing.isNotBlank() && colSpacing != defaultColSpacingLabel) {
                                    {
                                        IconButton(onClick = { colSpacing = defaultColSpacingLabel }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Reset to default",
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            if (colSpacing == defaultColSpacingLabel) {
                                                colSpacing = ""
                                            }
                                        } else {
                                            if (colSpacing.isBlank()) {
                                                colSpacing = defaultColSpacingLabel
                                            }
                                        }
                                    },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = rowSpacing,
                            onValueChange = { rowSpacing = it },
                            label = { Text("Vert. Space (mm)") },
                            placeholder = { Text(defaultRowSpacingLabel) },
                            trailingIcon =
                                if (rowSpacing.isNotBlank() && rowSpacing != defaultRowSpacingLabel) {
                                    {
                                        IconButton(onClick = { rowSpacing = defaultRowSpacingLabel }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Reset to default",
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            if (rowSpacing == defaultRowSpacingLabel) {
                                                rowSpacing = ""
                                            }
                                        } else {
                                            if (rowSpacing.isBlank()) {
                                                rowSpacing = defaultRowSpacingLabel
                                            }
                                        }
                                    },
                            singleLine = true,
                        )
                    }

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
                                        } else {
                                            if (pageWidth.isBlank()) {
                                                pageWidth = pageSet?.pageWidth?.toString() ?: PageSizePreset.US_LETTER.widthMm.toString()
                                            }
                                            if (pageHeight.isBlank()) {
                                                pageHeight = pageSet?.pageHeight?.toString() ?: PageSizePreset.US_LETTER.heightMm.toString()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (selectedPreset == PageSizePreset.CUSTOM) {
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    page.copy(
                        name = pageName.takeIf { it.isNotBlank() },
                        setId = selectedSetId,
                        filterId = selectedFilterId,
                        rowSpacing = rowSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
                        colSpacing = colSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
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
