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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.theme.Dimens

/**
 * Dialog for creating a new printable page set with custom page dimensions, margins, and template.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePageSetDialog(
    templates: List<String>,
    onCreate: (
        name: String,
        templateFilename: String?,
        title: String?,
        pageWidth: Double,
        pageHeight: Double,
        topMargin: Double,
        bottomMargin: Double,
        leftMargin: Double,
        rightMargin: Double,
        horizontalSpacing: Double,
        verticalSpacing: Double,
        mountBorderSize: Double,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var newPageSetName by remember { mutableStateOf("") }
    var newPageSetTitle by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(PageSizePreset.US_LETTER) }
    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var newPageWidth by remember { mutableStateOf("215.9") }
    var newPageHeight by remember { mutableStateOf("279.4") }
    var newTopMargin by remember { mutableStateOf("20.0") }
    var newBottomMargin by remember { mutableStateOf("20.0") }
    var newLeftMargin by remember { mutableStateOf("20.0") }
    var newRightMargin by remember { mutableStateOf("20.0") }
    var newHSpacing by remember { mutableStateOf("5.0") }
    var newVSpacing by remember { mutableStateOf("5.0") }
    var newMountBorder by remember { mutableStateOf("2.0") }

    var selectedTemplate by remember { mutableStateOf<String?>(null) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Page Set") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text("Page Set Name:")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = newPageSetName,
                    onValueChange = { newPageSetName = it },
                    singleLine = true,
                    placeholder = { Text("e.g. My Stamps 2026") },
                    modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                    keyboardOptions =
                        KeyboardOptions(
                            imeAction = ImeAction.Next,
                        ),
                )
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Text("Page Set Title (used in page_set.title):")
                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = newPageSetTitle,
                    onValueChange = { newPageSetTitle = it },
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
                                        newPageWidth = preset.widthMm.toString()
                                        newPageHeight = preset.heightMm.toString()
                                    }
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = newPageWidth,
                        onValueChange = {
                            newPageWidth = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Width (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newPageHeight,
                        onValueChange = {
                            newPageHeight = it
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
                        value = newTopMargin,
                        onValueChange = { newTopMargin = it },
                        label = { Text("Top Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newBottomMargin,
                        onValueChange = { newBottomMargin = it },
                        label = { Text("Bottom Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = newLeftMargin,
                        onValueChange = { newLeftMargin = it },
                        label = { Text("Left Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newRightMargin,
                        onValueChange = { newRightMargin = it },
                        label = { Text("Right Margin (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    OutlinedTextField(
                        value = newHSpacing,
                        onValueChange = { newHSpacing = it },
                        label = { Text("Horiz. Space (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newVSpacing,
                        onValueChange = { newVSpacing = it },
                        label = { Text("Vert. Space (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                OutlinedTextField(
                    value = newMountBorder,
                    onValueChange = { newMountBorder = it },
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
                        value = selectedTemplate ?: "None",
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
                                selectedTemplate = null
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
                                    selectedTemplate = template
                                    templateDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (newPageSetName.isNotBlank()) {
                    val w = newPageWidth.toDoubleOrNull() ?: selectedPreset.widthMm
                    val h = newPageHeight.toDoubleOrNull() ?: selectedPreset.heightMm
                    val topM = newTopMargin.toDoubleOrNull() ?: 20.0
                    val botM = newBottomMargin.toDoubleOrNull() ?: 20.0
                    val leftM = newLeftMargin.toDoubleOrNull() ?: 20.0
                    val rightM = newRightMargin.toDoubleOrNull() ?: 20.0
                    val hSpace = newHSpacing.toDoubleOrNull() ?: 5.0
                    val vSpace = newVSpacing.toDoubleOrNull() ?: 5.0
                    val mBorder = newMountBorder.toDoubleOrNull() ?: 2.0
                    onCreate(
                        newPageSetName,
                        selectedTemplate,
                        newPageSetTitle.ifBlank { null },
                        w,
                        h,
                        topM,
                        botM,
                        leftM,
                        rightM,
                        hSpace,
                        vSpace,
                        mBorder,
                    )
                }
            }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
