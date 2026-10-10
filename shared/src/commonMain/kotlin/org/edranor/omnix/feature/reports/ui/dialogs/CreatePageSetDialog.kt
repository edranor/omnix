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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.ExpandableSection
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

/**
 * Dialog for creating a new printable page set with custom page dimensions, margins, and template.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePageSetDialog(
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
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
        header: String?,
        headerFont: String?,
        headerFontSize: Double?,
        mountColor: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var newPageSetName by remember { mutableStateOf("") }
    var newPageSetHeader by remember { mutableStateOf("") }
    var newPageSetHeaderFont by remember { mutableStateOf("TB") }
    var newPageSetHeaderFontSize by remember { mutableStateOf("24.0") }
    var selectedPreset by remember { mutableStateOf(PageSizePreset.US_LETTER) }
    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var newPageWidth by remember { mutableStateOf(PageSizePreset.US_LETTER.widthMm.toString()) }
    var newPageHeight by remember { mutableStateOf(PageSizePreset.US_LETTER.heightMm.toString()) }
    var newTopMargin by remember { mutableStateOf(PageSizePreset.US_LETTER.topMarginMm.toString()) }
    var newBottomMargin by remember { mutableStateOf(PageSizePreset.US_LETTER.bottomMarginMm.toString()) }
    var newLeftMargin by remember { mutableStateOf(PageSizePreset.US_LETTER.leftMarginMm.toString()) }
    var newRightMargin by remember { mutableStateOf(PageSizePreset.US_LETTER.rightMarginMm.toString()) }
    var newHSpacing by remember { mutableStateOf("5.0") }
    var newVSpacing by remember { mutableStateOf("5.0") }
    var newMountBorder by remember { mutableStateOf("2.0") }
    var newMountColor by remember { mutableStateOf("Black") }

    var selectedTemplate by remember { mutableStateOf<String?>(null) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val performCreate = {
        if (newPageSetName.isNotBlank()) {
            val w = newPageWidth.toDoubleOrNull() ?: selectedPreset.widthMm
            val h = newPageHeight.toDoubleOrNull() ?: selectedPreset.heightMm
            val topM = newTopMargin.toDoubleOrNull() ?: selectedPreset.topMarginMm
            val botM = newBottomMargin.toDoubleOrNull() ?: selectedPreset.bottomMarginMm
            val leftM = newLeftMargin.toDoubleOrNull() ?: selectedPreset.leftMarginMm
            val rightM = newRightMargin.toDoubleOrNull() ?: selectedPreset.rightMarginMm
            val hSpace = newHSpacing.toDoubleOrNull() ?: 5.0
            val vSpace = newVSpacing.toDoubleOrNull() ?: 5.0
            val mBorder = newMountBorder.toDoubleOrNull() ?: 2.0
            val headerText = newPageSetHeader.ifBlank { null }
            val headerFontSizeVal = newPageSetHeaderFontSize.toDoubleOrNull() ?: 24.0
            onCreate(
                newPageSetName,
                selectedTemplate,
                headerText,
                w,
                h,
                topM,
                botM,
                leftM,
                rightM,
                hSpace,
                vSpace,
                mBorder,
                headerText,
                newPageSetHeaderFont,
                headerFontSizeVal,
                newMountColor,
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(560.dp)
                    .heightIn(max = 720.dp)
                    .padding(16.dp)
                    .dialogKeyboardShortcuts(
                        onDismiss = onDismiss,
                        onConfirm = performCreate,
                    ),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Create Page Set",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Set page dimensions, margins, and template",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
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
                    Text("Page Set Header (used in page_set.header):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = newPageSetHeader,
                        onValueChange = { newPageSetHeader = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Great Britain King George VI") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FontFamilyDropdown(
                            fontFamily = newPageSetHeaderFont,
                            onFontFamilyChange = { newPageSetHeaderFont = it },
                            customFonts = customFonts,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newPageSetHeaderFontSize,
                            onValueChange = { newPageSetHeaderFontSize = it },
                            label = { Text("Header Font Size") },
                            placeholder = { Text("24.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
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
                                            newTopMargin = preset.topMarginMm.toString()
                                            newBottomMargin = preset.bottomMarginMm.toString()
                                            newLeftMargin = preset.leftMarginMm.toString()
                                            newRightMargin = preset.rightMarginMm.toString()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (selectedPreset == PageSizePreset.CUSTOM) {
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
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))

                    ExpandableSection(
                        title = "Advanced Settings",
                        expanded = advancedExpanded,
                        onToggle = { advancedExpanded = !advancedExpanded },
                    ) {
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

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            OutlinedTextField(
                                value = newMountBorder,
                                onValueChange = { newMountBorder = it },
                                label = { Text("Mount Border (mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            org.edranor.omnix.feature.reports.ui.components.MountColorDropdown(
                                selectedColor = newMountColor,
                                onColorSelected = { newMountColor = it },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Button(
                            onClick = performCreate,
                            enabled = newPageSetName.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }
}
