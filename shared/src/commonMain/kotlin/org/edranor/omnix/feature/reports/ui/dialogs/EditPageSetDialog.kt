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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.theme.Dimens
import kotlin.jvm.JvmName

/**
 * Representation of a saved dataset entry for selection within page set settings.
 */
data class PageSetDatasetItem(
    val id: String,
    val name: String,
)

/**
 * Dialog for editing page set properties such as margins, spacing, template, and default dataset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPageSetDialog(
    pageSet: PageSetModel,
    savedDatasets: List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>,
    templates: List<String>,
    onSave: (PageSetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    EditPageSetDialogContent(
        pageSet = pageSet,
        savedDatasets = savedDatasets.map { PageSetDatasetItem(it.id, it.name) },
        templates = templates,
        onSave = onSave,
        onDismiss = onDismiss,
    )
}

/**
 * Overload accepting catalog [org.edranor.omnix.feature.catalog.domain.SavedDatasetModel].
 */
@JvmName("EditPageSetDialogCatalog")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPageSetDialog(
    pageSet: PageSetModel,
    savedDatasets: List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>,
    templates: List<String>,
    onSave: (PageSetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    EditPageSetDialogContent(
        pageSet = pageSet,
        savedDatasets = savedDatasets.map { PageSetDatasetItem(it.id, it.name) },
        templates = templates,
        onSave = onSave,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPageSetDialogContent(
    pageSet: PageSetModel,
    savedDatasets: List<PageSetDatasetItem>,
    templates: List<String>,
    onSave: (PageSetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(pageSet.name) }
    var title by remember { mutableStateOf(pageSet.title ?: "") }
    var selectedPreset by remember { mutableStateOf(PageSizePreset.fromDimensions(pageSet.pageWidth, pageSet.pageHeight)) }
    var width by remember { mutableStateOf(pageSet.pageWidth.toString()) }
    var height by remember { mutableStateOf(pageSet.pageHeight.toString()) }
    var topMargin by remember { mutableStateOf(pageSet.topMargin.toString()) }
    var bottomMargin by remember { mutableStateOf(pageSet.bottomMargin.toString()) }
    var leftMargin by remember { mutableStateOf(pageSet.leftMargin.toString()) }
    var rightMargin by remember { mutableStateOf(pageSet.rightMargin.toString()) }
    var hSpacing by remember { mutableStateOf(pageSet.horizontalSpacing.toString()) }
    var vSpacing by remember { mutableStateOf(pageSet.verticalSpacing.toString()) }
    var mountBorder by remember { mutableStateOf(pageSet.mountBorderSize.toString()) }
    var templateFilename by remember { mutableStateOf(pageSet.templateFilename) }
    var datasetId by remember { mutableStateOf(pageSet.datasetId) }

    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var datasetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Page Set Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text("Page Set Name:")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("e.g. My Stamps 2026") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Text("Page Set Title (used in page_set.title):")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Great Britain King George VI") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.size(Dimens.spacingMedium))

                Text("Page Size Preset:")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                ExposedDropdownMenuBox(
                    expanded = presetDropdownExpanded,
                    onExpandedChange = { presetDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedPreset.displayName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded) },
                        modifier =
                            Modifier.menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true,
                            ).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = presetDropdownExpanded,
                        onDismissRequest = { presetDropdownExpanded = false },
                    ) {
                        PageSizePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.displayName) },
                                onClick = {
                                    selectedPreset = preset
                                    presetDropdownExpanded = false
                                    if (preset != PageSizePreset.CUSTOM) {
                                        width = preset.widthMm.toString()
                                        height = preset.heightMm.toString()
                                    }
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = width,
                        onValueChange = {
                            width = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Width (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = {
                            height = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Height (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = topMargin,
                        onValueChange = { topMargin = it },
                        label = { Text("Top Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = bottomMargin,
                        onValueChange = { bottomMargin = it },
                        label = { Text("Bottom Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = leftMargin,
                        onValueChange = { leftMargin = it },
                        label = { Text("Left Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rightMargin,
                        onValueChange = { rightMargin = it },
                        label = { Text("Right Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = hSpacing,
                        onValueChange = { hSpacing = it },
                        label = { Text("Horiz. Space (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = vSpacing,
                        onValueChange = { vSpacing = it },
                        label = { Text("Vert. Space (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = mountBorder,
                    onValueChange = { mountBorder = it },
                    label = { Text("Mount Border (mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                Text("Select a Template (optional):")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                ExposedDropdownMenuBox(
                    expanded = templateDropdownExpanded,
                    onExpandedChange = { templateDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = templateFilename ?: "None",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded) },
                        modifier =
                            Modifier.menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true,
                            ).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = templateDropdownExpanded,
                        onDismissRequest = { templateDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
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

                Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                Text("Select Default Dataset (optional):")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                ExposedDropdownMenuBox(
                    expanded = datasetDropdownExpanded,
                    onExpandedChange = { datasetDropdownExpanded = it },
                ) {
                    val datasetName = savedDatasets.find { it.id == datasetId }?.name ?: "None"
                    OutlinedTextField(
                        value = datasetName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = datasetDropdownExpanded) },
                        modifier =
                            Modifier.menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true,
                            ).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = datasetDropdownExpanded,
                        onDismissRequest = { datasetDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = {
                                datasetId = null
                                datasetDropdownExpanded = false
                            },
                        )
                        savedDatasets.forEach { dataset ->
                            DropdownMenuItem(
                                text = { Text(dataset.name) },
                                onClick = {
                                    datasetId = dataset.id
                                    datasetDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    val hSpace = hSpacing.toDoubleOrNull() ?: pageSet.horizontalSpacing
                    val vSpace = vSpacing.toDoubleOrNull() ?: pageSet.verticalSpacing
                    val mBorder = mountBorder.toDoubleOrNull() ?: pageSet.mountBorderSize
                    val pw = width.toDoubleOrNull() ?: pageSet.pageWidth
                    val ph = height.toDoubleOrNull() ?: pageSet.pageHeight
                    val topM = topMargin.toDoubleOrNull() ?: pageSet.topMargin
                    val botM = bottomMargin.toDoubleOrNull() ?: pageSet.bottomMargin
                    val leftM = leftMargin.toDoubleOrNull() ?: pageSet.leftMargin
                    val rightM = rightMargin.toDoubleOrNull() ?: pageSet.rightMargin
                    onSave(
                        pageSet.copy(
                            name = name,
                            title = title.ifBlank { null },
                            templateFilename = templateFilename,
                            datasetId = datasetId,
                            pageWidth = pw,
                            pageHeight = ph,
                            topMargin = topM,
                            bottomMargin = botM,
                            leftMargin = leftM,
                            rightMargin = rightM,
                            horizontalSpacing = hSpace,
                            verticalSpacing = vSpace,
                            mountBorderSize = mBorder,
                        ),
                    )
                }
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
