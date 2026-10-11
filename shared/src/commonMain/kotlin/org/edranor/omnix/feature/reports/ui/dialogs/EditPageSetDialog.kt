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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSetScopeMode
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.ExpandableSection
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

/**
 * Dialog for editing page set properties such as margins, spacing, and template.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPageSetDialog(
    pageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    themes: List<ThemeModel> = emptyList(),
    onSave: (PageSetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(pageSet.name) }
    var scopeMode by remember {
        mutableStateOf(if (pageSet.themeId != null) PageSetScopeMode.THEMATIC else PageSetScopeMode.GEOGRAPHIC)
    }
    var selectedCountryId by remember { mutableStateOf(pageSet.countryId) }
    var selectedSectionId by remember { mutableStateOf(pageSet.sectionId) }
    var selectedThemeId by remember { mutableStateOf(pageSet.themeId) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var header by remember { mutableStateOf(pageSet.header ?: "") }
    var headerFont by remember { mutableStateOf(pageSet.headerFont ?: "TB") }
    var headerFontSize by remember { mutableStateOf((pageSet.headerFontSize ?: 24.0).toString()) }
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
    var mountColor by remember { mutableStateOf(pageSet.mountColor ?: "Black") }
    var templateFilename by remember { mutableStateOf(pageSet.templateFilename) }

    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val performSave = {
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
            val hText = header.ifBlank { null }
            val hSize = headerFontSize.toDoubleOrNull() ?: 24.0
            val effectiveCountryId = selectedCountryId
            val effectiveSectionId = if (scopeMode == PageSetScopeMode.GEOGRAPHIC) selectedSectionId else null
            val effectiveThemeId = if (scopeMode == PageSetScopeMode.THEMATIC) selectedThemeId else null
            onSave(
                pageSet.copy(
                    name = name,
                    countryId = effectiveCountryId,
                    sectionId = effectiveSectionId,
                    themeId = effectiveThemeId,
                    header = hText,
                    headerFont = headerFont,
                    headerFontSize = hSize,
                    templateFilename = templateFilename,
                    pageWidth = pw,
                    pageHeight = ph,
                    topMargin = topM,
                    bottomMargin = botM,
                    leftMargin = leftM,
                    rightMargin = rightM,
                    horizontalSpacing = hSpace,
                    verticalSpacing = vSpace,
                    mountBorderSize = mBorder,
                    mountColor = mountColor,
                ),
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
                        onConfirm = performSave,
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
                            text = "Page Set Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Configure page dimensions, layout margins, and template",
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
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        placeholder = { Text("e.g. My Stamps 2026") },
                        modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text(
                        text = "Album Scope Mode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = scopeMode == PageSetScopeMode.GEOGRAPHIC,
                            onClick = { scopeMode = PageSetScopeMode.GEOGRAPHIC },
                            label = { Text("Geographic") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = scopeMode == PageSetScopeMode.THEMATIC,
                            onClick = { scopeMode = PageSetScopeMode.THEMATIC },
                            label = { Text("Thematic") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Topic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    if (scopeMode == PageSetScopeMode.GEOGRAPHIC) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val activeCountryName =
                                countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                            ExposedDropdownMenuBox(
                                expanded = countryDropdownExpanded,
                                onExpandedChange = { countryDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeCountryName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Country Scope") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded)
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth().menuAnchor(
                                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        ),
                                )
                                ExposedDropdownMenu(
                                    expanded = countryDropdownExpanded,
                                    onDismissRequest = { countryDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Countries (None)") },
                                        onClick = {
                                            selectedCountryId = null
                                            countryDropdownExpanded = false
                                        },
                                    )
                                    countries.sortedBy { it.effectiveDisplayName.lowercase() }.forEach { country ->
                                        DropdownMenuItem(
                                            text = { Text(country.effectiveDisplayName) },
                                            onClick = {
                                                selectedCountryId = country.id
                                                countryDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            val activeSectionName =
                                catalogSections.find { it.id == selectedSectionId }?.name ?: "All Sections (None)"
                            ExposedDropdownMenuBox(
                                expanded = sectionDropdownExpanded,
                                onExpandedChange = { sectionDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeSectionName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Catalog Section Scope") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionDropdownExpanded)
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth().menuAnchor(
                                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        ),
                                )
                                ExposedDropdownMenu(
                                    expanded = sectionDropdownExpanded,
                                    onDismissRequest = { sectionDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Sections (None)") },
                                        onClick = {
                                            selectedSectionId = null
                                            sectionDropdownExpanded = false
                                        },
                                    )
                                    catalogSections.forEach { section ->
                                        DropdownMenuItem(
                                            text = { Text(section.name) },
                                            onClick = {
                                                selectedSectionId = section.id
                                                sectionDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val activeThemeName =
                                themes.find { it.id == selectedThemeId }?.name ?: "All Themes (None)"
                            ExposedDropdownMenuBox(
                                expanded = themeDropdownExpanded,
                                onExpandedChange = { themeDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeThemeName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Theme Scope") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = themeDropdownExpanded)
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth().menuAnchor(
                                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        ),
                                )
                                ExposedDropdownMenu(
                                    expanded = themeDropdownExpanded,
                                    onDismissRequest = { themeDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Themes (None)") },
                                        onClick = {
                                            selectedThemeId = null
                                            themeDropdownExpanded = false
                                        },
                                    )
                                    themes.sortedBy { it.name.lowercase() }.forEach { theme ->
                                        DropdownMenuItem(
                                            text = { Text(theme.name) },
                                            onClick = {
                                                selectedThemeId = theme.id
                                                themeDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            val activeCountryName =
                                countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                            ExposedDropdownMenuBox(
                                expanded = countryDropdownExpanded,
                                onExpandedChange = { countryDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
                            ) {
                                OutlinedTextField(
                                    value = activeCountryName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Country Scope (Optional)") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded)
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth().menuAnchor(
                                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        ),
                                )
                                ExposedDropdownMenu(
                                    expanded = countryDropdownExpanded,
                                    onDismissRequest = { countryDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Countries (None)") },
                                        onClick = {
                                            selectedCountryId = null
                                            countryDropdownExpanded = false
                                        },
                                    )
                                    countries.sortedBy { it.effectiveDisplayName.lowercase() }.forEach { country ->
                                        DropdownMenuItem(
                                            text = { Text(country.effectiveDisplayName) },
                                            onClick = {
                                                selectedCountryId = country.id
                                                countryDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text("Page Set Header (used in page_set.header):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = header,
                        onValueChange = { header = it },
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
                            fontFamily = headerFont,
                            onFontFamilyChange = { headerFont = it },
                            customFonts = customFonts,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = headerFontSize,
                            onValueChange = { headerFontSize = it },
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
                                            width = preset.widthMm.toString()
                                            height = preset.heightMm.toString()
                                            topMargin = preset.topMarginMm.toString()
                                            bottomMargin = preset.bottomMarginMm.toString()
                                            leftMargin = preset.leftMarginMm.toString()
                                            rightMargin = preset.rightMarginMm.toString()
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

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            OutlinedTextField(
                                value = mountBorder,
                                onValueChange = { mountBorder = it },
                                label = { Text("Mount Border (mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            org.edranor.omnix.feature.reports.ui.components.MountColorDropdown(
                                selectedColor = mountColor,
                                onColorSelected = { mountColor = it },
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
                            onClick = performSave,
                            enabled = name.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
