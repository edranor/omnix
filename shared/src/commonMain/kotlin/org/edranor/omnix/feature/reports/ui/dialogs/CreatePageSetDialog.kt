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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import org.edranor.omnix.feature.reports.domain.PageSetScopeMode
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.feature.reports.ui.components.MountColorDropdown
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.ExpandableSection
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

/**
 * Dialog for creating a new printable page set with custom page dimensions, margins, template, and scoping.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePageSetDialog(
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    themes: List<ThemeModel> = emptyList(),
    initialScopeMode: PageSetScopeMode = PageSetScopeMode.GEOGRAPHIC,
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
        countryId: String?,
        sectionId: String?,
        themeId: String?,
        titleFont: String?,
        titleFontSize: Double?,
        subtitle: String?,
        subtitleFont: String?,
        subtitleFontSize: Double?,
        sectionTitleFont: String?,
        sectionTitleFontSize: Double?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var newPageSetName by remember { mutableStateOf("") }
    var scopeMode by remember { mutableStateOf(initialScopeMode) }
    var selectedCountryId by remember { mutableStateOf<String?>(null) }
    var selectedSectionId by remember { mutableStateOf<String?>(null) }
    var selectedThemeId by remember { mutableStateOf<String?>(null) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var newPageSetHeader by remember { mutableStateOf("") }
    var newPageSetTitle by remember { mutableStateOf("") }
    var newPageSetTitleFont by remember { mutableStateOf("Times") }
    var newPageSetTitleFontSize by remember { mutableStateOf("20.0") }
    var newPageSetSubtitle by remember { mutableStateOf("") }
    var newPageSetSubtitleFont by remember { mutableStateOf("Times") }
    var newPageSetSubtitleFontSize by remember { mutableStateOf("14.0") }
    var newPageSetSectionTitleFont by remember { mutableStateOf("Times") }
    var newPageSetSectionTitleFontSize by remember { mutableStateOf("12.0") }
    var newPageSetHeaderFont by remember { mutableStateOf("Times") }
    var newPageSetHeaderFontSize by remember { mutableStateOf("10.0") }
    var newPageSetPageFont by remember { mutableStateOf("Helvetica") }
    var newPageSetPageFontSize by remember { mutableStateOf("10.0") }
    var newPageSetItemFont by remember { mutableStateOf("Helvetica") }
    var newPageSetItemFontSize by remember { mutableStateOf("8.0") }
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
            val titleText = newPageSetTitle.ifBlank { null }
            val subtitleText = newPageSetSubtitle.ifBlank { null }
            val headerFontSizeVal = newPageSetHeaderFontSize.toDoubleOrNull() ?: 10.0
            val titleFontSizeVal = newPageSetTitleFontSize.toDoubleOrNull() ?: 20.0
            val subtitleFontSizeVal = newPageSetSubtitleFontSize.toDoubleOrNull() ?: 14.0
            val sectionTitleFontSizeVal = newPageSetSectionTitleFontSize.toDoubleOrNull() ?: 12.0
            onCreate(
                newPageSetName,
                selectedTemplate,
                titleText,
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
                selectedCountryId,
                if (scopeMode == PageSetScopeMode.GEOGRAPHIC) selectedSectionId else null,
                if (scopeMode == PageSetScopeMode.THEMATIC) selectedThemeId else null,
                newPageSetTitleFont,
                titleFontSizeVal,
                subtitleText,
                newPageSetSubtitleFont,
                subtitleFontSizeVal,
                newPageSetSectionTitleFont,
                sectionTitleFontSizeVal,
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DesktopFormField(
                        label = "Page Set Name",
                        value = newPageSetName,
                        onValueChange = { newPageSetName = it },
                        placeholder = "e.g. My Stamps 2026",
                        modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Album Scope Mode",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                    }

                    if (scopeMode == PageSetScopeMode.GEOGRAPHIC) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val activeCountryName =
                                countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                            DesktopDropdownField(
                                label = "Country Scope",
                                value = activeCountryName,
                                expanded = countryDropdownExpanded,
                                onExpandedChange = { countryDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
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

                            val activeSectionName =
                                catalogSections.find { it.id == selectedSectionId }?.name ?: "All Sections (None)"
                            DesktopDropdownField(
                                label = "Catalog Section Scope",
                                value = activeSectionName,
                                expanded = sectionDropdownExpanded,
                                onExpandedChange = { sectionDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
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
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val activeThemeName =
                                themes.find { it.id == selectedThemeId }?.name ?: "All Themes (None)"
                            DesktopDropdownField(
                                label = "Theme Scope",
                                value = activeThemeName,
                                expanded = themeDropdownExpanded,
                                onExpandedChange = { themeDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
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

                            val activeCountryName =
                                countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                            DesktopDropdownField(
                                label = "Country Scope (Optional)",
                                value = activeCountryName,
                                expanded = countryDropdownExpanded,
                                onExpandedChange = { countryDropdownExpanded = it },
                                modifier = Modifier.weight(1f),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesktopFormField(
                            label = "Header Text (Optional)",
                            value = newPageSetHeader,
                            onValueChange = { newPageSetHeader = it },
                            placeholder = "e.g. v1 2026-10-14",
                            modifier = Modifier.weight(1f),
                        )
                        DesktopFormField(
                            label = "Page Title (Optional)",
                            value = newPageSetTitle,
                            onValueChange = { newPageSetTitle = it },
                            placeholder = "e.g. Great Britain",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DesktopFormField(
                        label = "Page Subtitle (Optional)",
                        value = newPageSetSubtitle,
                        onValueChange = { newPageSetSubtitle = it },
                        placeholder = "e.g. King George VI 1936-52",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopDropdownField(
                        label = "Page Size Preset",
                        value = selectedPreset.displayName,
                        expanded = presetDropdownExpanded,
                        onExpandedChange = { presetDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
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

                    if (selectedPreset == PageSizePreset.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Width (mm)",
                                value = newPageWidth,
                                onValueChange = {
                                    newPageWidth = it
                                    selectedPreset = PageSizePreset.CUSTOM
                                },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Height (mm)",
                                value = newPageHeight,
                                onValueChange = {
                                    newPageHeight = it
                                    selectedPreset = PageSizePreset.CUSTOM
                                },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    ExpandableSection(
                        title = "Advanced Settings",
                        expanded = advancedExpanded,
                        onToggle = { advancedExpanded = !advancedExpanded },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetHeaderFont,
                                onFontFamilyChange = { newPageSetHeaderFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Header Font",
                            )
                            DesktopFormField(
                                label = "Header Font Size",
                                value = newPageSetHeaderFontSize,
                                onValueChange = { newPageSetHeaderFontSize = it },
                                placeholder = "10.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetTitleFont,
                                onFontFamilyChange = { newPageSetTitleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Title Font",
                            )
                            DesktopFormField(
                                label = "Title Font Size",
                                value = newPageSetTitleFontSize,
                                onValueChange = { newPageSetTitleFontSize = it },
                                placeholder = "20.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetSubtitleFont,
                                onFontFamilyChange = { newPageSetSubtitleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Subtitle Font",
                            )
                            DesktopFormField(
                                label = "Subtitle Font Size",
                                value = newPageSetSubtitleFontSize,
                                onValueChange = { newPageSetSubtitleFontSize = it },
                                placeholder = "14.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetSectionTitleFont,
                                onFontFamilyChange = { newPageSetSectionTitleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Section Title Font",
                            )
                            DesktopFormField(
                                label = "Section Title Font Size",
                                value = newPageSetSectionTitleFontSize,
                                onValueChange = { newPageSetSectionTitleFontSize = it },
                                placeholder = "12.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetPageFont,
                                onFontFamilyChange = { newPageSetPageFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Page Text Font",
                            )
                            DesktopFormField(
                                label = "Page Text Font Size",
                                value = newPageSetPageFontSize,
                                onValueChange = { newPageSetPageFontSize = it },
                                placeholder = "10.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FontFamilyDropdown(
                                fontFamily = newPageSetItemFont,
                                onFontFamilyChange = { newPageSetItemFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Item Font",
                            )
                            DesktopFormField(
                                label = "Item Font Size",
                                value = newPageSetItemFontSize,
                                onValueChange = { newPageSetItemFontSize = it },
                                placeholder = "8.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        DesktopDropdownField(
                            label = "Template (Optional)",
                            value = selectedTemplate ?: "None",
                            expanded = templateDropdownExpanded,
                            onExpandedChange = { templateDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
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

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Top Margin (mm)",
                                value = newTopMargin,
                                onValueChange = { newTopMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Bottom Margin (mm)",
                                value = newBottomMargin,
                                onValueChange = { newBottomMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Left Margin (mm)",
                                value = newLeftMargin,
                                onValueChange = { newLeftMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Right Margin (mm)",
                                value = newRightMargin,
                                onValueChange = { newRightMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Horiz. Space (mm)",
                                value = newHSpacing,
                                onValueChange = { newHSpacing = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Vert. Space (mm)",
                                value = newVSpacing,
                                onValueChange = { newVSpacing = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Mount Border (mm)",
                                value = newMountBorder,
                                onValueChange = { newMountBorder = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            MountColorDropdown(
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
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Button(
                            onClick = performCreate,
                            enabled = newPageSetName.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible overload of [CreatePageSetDialog] without subtitle and section title parameters.
 */
@Composable
fun CreatePageSetDialog(
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    themes: List<ThemeModel> = emptyList(),
    initialScopeMode: PageSetScopeMode = PageSetScopeMode.GEOGRAPHIC,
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
        countryId: String?,
        sectionId: String?,
        themeId: String?,
        titleFont: String?,
        titleFontSize: Double?,
    ) -> Unit,
    onDismiss: () -> Unit,
) = CreatePageSetDialog(
    templates = templates,
    customFonts = customFonts,
    countries = countries,
    catalogSections = catalogSections,
    themes = themes,
    initialScopeMode = initialScopeMode,
    onCreate = { n, t, tit, w, h, tm, bm, lm, rm, hs, vs, mb, hdr, hf, hfs, mc, cId, sId, thId, tf, tfs, _, _, _, _, _ ->
        onCreate(n, t, tit, w, h, tm, bm, lm, rm, hs, vs, mb, hdr, hf, hfs, mc, cId, sId, thId, tf, tfs)
    },
    onDismiss = onDismiss,
)

/**
 * Backward-compatible overload of [CreatePageSetDialog] without country/section scoping parameters.
 */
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
) = CreatePageSetDialog(
    templates = templates,
    customFonts = customFonts,
    countries = emptyList(),
    catalogSections = emptyList(),
    themes = emptyList(),
    onCreate = { n, t, tit, w, h, tm, bm, lm, rm, hs, vs, mb, hdr, hf, hfs, mc, _, _, _, _, _, _, _, _, _, _ ->
        onCreate(n, t, tit, w, h, tm, bm, lm, rm, hs, vs, mb, hdr, hf, hfs, mc)
    },
    onDismiss = onDismiss,
)
