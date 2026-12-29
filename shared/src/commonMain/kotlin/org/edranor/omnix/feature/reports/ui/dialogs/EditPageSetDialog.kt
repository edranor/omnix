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
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageLayoutHintResolver
import org.edranor.omnix.feature.reports.domain.PageSetModel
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
    var title by remember { mutableStateOf(pageSet.title ?: "") }
    var titleFont by remember { mutableStateOf(pageSet.titleFont ?: "Times") }
    var titleFontSize by remember { mutableStateOf((pageSet.titleFontSize ?: 20.0).toString()) }
    var subtitle by remember { mutableStateOf(pageSet.subtitle ?: "") }
    var subtitleFont by remember { mutableStateOf(pageSet.subtitleFont ?: "Times") }
    var subtitleFontSize by remember { mutableStateOf((pageSet.subtitleFontSize ?: 14.0).toString()) }
    var sectionTitleFont by remember { mutableStateOf(pageSet.sectionTitleFont ?: "Times") }
    var sectionTitleFontSize by remember { mutableStateOf((pageSet.sectionTitleFontSize ?: 12.0).toString()) }
    var header by remember { mutableStateOf(pageSet.header ?: "") }
    var headerAlign by remember { mutableStateOf(pageSet.headerAlign) }
    var headerFont by remember { mutableStateOf(pageSet.headerFont ?: "Times") }
    var headerFontSize by remember { mutableStateOf((pageSet.headerFontSize ?: 10.0).toString()) }
    var footnote by remember { mutableStateOf(pageSet.footnote ?: "") }
    var pageFooter by remember { mutableStateOf(pageSet.pageFooter ?: "") }
    var pageFooterAlign by remember { mutableStateOf(pageSet.pageFooterAlign) }

    var titleTopOffset by remember { mutableStateOf(pageSet.titleTopOffset.toString()) }
    var titleSpacing by remember { mutableStateOf(pageSet.titleSpacing.toString()) }
    var subtitleSpacing by remember { mutableStateOf(pageSet.subtitleSpacing.toString()) }
    var sectionTitleSpacing by remember { mutableStateOf(pageSet.sectionTitleSpacing.toString()) }
    var sectionIntroSpacing by remember { mutableStateOf(pageSet.sectionIntroSpacing.toString()) }
    var sectionSummarySpacing by remember { mutableStateOf(pageSet.sectionSummarySpacing.toString()) }
    var footnoteBottomOffset by remember { mutableStateOf(pageSet.footnoteBottomOffset.toString()) }

    var pageFont by remember { mutableStateOf(pageSet.pageFont ?: "Helvetica") }
    var pageFontSize by remember { mutableStateOf((pageSet.pageFontSize ?: 10.0).toString()) }
    var itemFont by remember { mutableStateOf(pageSet.itemFont ?: "Helvetica") }
    var itemFontSize by remember { mutableStateOf((pageSet.itemFontSize ?: 8.0).toString()) }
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
    var defaultLayoutHint by remember { mutableStateOf(pageSet.defaultLayoutHint ?: "") }
    var defaultGroupBySize by remember { mutableStateOf(pageSet.defaultGroupBySize) }
    val isPresetMatch =
        remember(defaultLayoutHint) {
            PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                it.second.equals(defaultLayoutHint.trim(), ignoreCase = true)
            }
        }
    var showCustomPatternField by remember {
        mutableStateOf(
            pageSet.defaultLayoutHint?.isNotBlank() == true &&
                !PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                    it.second.equals((pageSet.defaultLayoutHint ?: "").trim(), ignoreCase = true)
                },
        )
    }
    var templateFilename by remember { mutableStateOf(pageSet.templateFilename) }

    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var layoutPresetsExpanded by remember { mutableStateOf(false) }
    var headerAlignDropdownExpanded by remember { mutableStateOf(false) }
    var pageFooterAlignDropdownExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun buildUpdatedPageSet(): PageSetModel {
        val hSpace = if (pageSet.horizontalSpacing == null && hSpacing == "5.0") null else hSpacing.toDoubleOrNull() ?: pageSet.horizontalSpacing
        val vSpace = if (pageSet.verticalSpacing == null && vSpacing == "5.0") null else vSpacing.toDoubleOrNull() ?: pageSet.verticalSpacing
        val mBorder = if (pageSet.mountBorderSize == null && mountBorder == "0.5") null else mountBorder.toDoubleOrNull() ?: pageSet.mountBorderSize
        val pw = if (pageSet.pageWidth == null && width == "210.0") null else width.toDoubleOrNull() ?: pageSet.pageWidth
        val ph = if (pageSet.pageHeight == null && height == "297.0") null else height.toDoubleOrNull() ?: pageSet.pageHeight
        val topM = if (pageSet.topMargin == null && topMargin == "20.0") null else topMargin.toDoubleOrNull() ?: pageSet.topMargin
        val botM = if (pageSet.bottomMargin == null && bottomMargin == "20.0") null else bottomMargin.toDoubleOrNull() ?: pageSet.bottomMargin
        val leftM = if (pageSet.leftMargin == null && leftMargin == "20.0") null else leftMargin.toDoubleOrNull() ?: pageSet.leftMargin
        val rightM = if (pageSet.rightMargin == null && rightMargin == "20.0") null else rightMargin.toDoubleOrNull() ?: pageSet.rightMargin
        val hText = header.ifBlank { null }
        val tText = title.ifBlank { null }
        val subText = subtitle.ifBlank { null }
        val hSize = if (pageSet.headerFontSize == null && headerFontSize == "10.0") null else headerFontSize.toDoubleOrNull() ?: pageSet.headerFontSize ?: 10.0
        val tSize = if (pageSet.titleFontSize == null && titleFontSize == "20.0") null else titleFontSize.toDoubleOrNull() ?: pageSet.titleFontSize ?: 20.0
        val subSize = if (pageSet.subtitleFontSize == null && subtitleFontSize == "14.0") null else subtitleFontSize.toDoubleOrNull() ?: pageSet.subtitleFontSize ?: 14.0
        val secSize = if (pageSet.sectionTitleFontSize == null && sectionTitleFontSize == "12.0") null else sectionTitleFontSize.toDoubleOrNull() ?: pageSet.sectionTitleFontSize ?: 12.0
        val pSize = if (pageSet.pageFontSize == null && pageFontSize == "10.0") null else pageFontSize.toDoubleOrNull() ?: pageSet.pageFontSize ?: 10.0
        val iSize = if (pageSet.itemFontSize == null && itemFontSize == "8.0") null else itemFontSize.toDoubleOrNull() ?: pageSet.itemFontSize ?: 8.0
        val effectiveCountryId = selectedCountryId
        val effectiveSectionId = if (scopeMode == PageSetScopeMode.GEOGRAPHIC) selectedSectionId else null
        val effectiveThemeId = if (scopeMode == PageSetScopeMode.THEMATIC) selectedThemeId else null
        return pageSet.copy(
            name = name.trim(),
            countryId = effectiveCountryId,
            sectionId = effectiveSectionId,
            themeId = effectiveThemeId,
            title = tText,
            titleFont = if (pageSet.titleFont == null && (titleFont == "Times" || titleFont == "Times Regular")) null else titleFont,
            titleFontSize = tSize,
            subtitle = subText,
            subtitleFont = if (pageSet.subtitleFont == null && (subtitleFont == "Times" || subtitleFont == "Times Regular")) null else subtitleFont,
            subtitleFontSize = subSize,
            sectionTitleFont = if (pageSet.sectionTitleFont == null && (sectionTitleFont == "Times" || sectionTitleFont == "Times Regular")) null else sectionTitleFont,
            sectionTitleFontSize = secSize,
            header = hText,
            headerAlign = headerAlign.ifBlank { pageSet.headerAlign },
            headerFont = if (pageSet.headerFont == null && (headerFont == "Times" || headerFont == "Times Regular")) null else headerFont,
            headerFontSize = hSize,
            footnote = footnote.ifBlank { null },
            pageFooter = pageFooter.ifBlank { null },
            pageFooterAlign = pageFooterAlign.ifBlank { pageSet.pageFooterAlign },
            titleTopOffset = titleTopOffset.toDoubleOrNull() ?: pageSet.titleTopOffset,
            titleSpacing = titleSpacing.toDoubleOrNull() ?: pageSet.titleSpacing,
            subtitleSpacing = subtitleSpacing.toDoubleOrNull() ?: pageSet.subtitleSpacing,
            sectionTitleSpacing = sectionTitleSpacing.toDoubleOrNull() ?: pageSet.sectionTitleSpacing,
            sectionIntroSpacing = sectionIntroSpacing.toDoubleOrNull() ?: pageSet.sectionIntroSpacing,
            sectionSummarySpacing = sectionSummarySpacing.toDoubleOrNull() ?: pageSet.sectionSummarySpacing,
            footnoteBottomOffset = footnoteBottomOffset.toDoubleOrNull() ?: pageSet.footnoteBottomOffset,
            pageFont = if (pageSet.pageFont == null && (pageFont == "Helvetica" || pageFont == "Helvetica Regular")) null else pageFont,
            pageFontSize = pSize,
            itemFont = if (pageSet.itemFont == null && (itemFont == "Helvetica" || itemFont == "Helvetica Regular")) null else itemFont,
            itemFontSize = iSize,
            templateFilename = templateFilename?.takeIf { it.isNotBlank() },
            pageWidth = pw,
            pageHeight = ph,
            topMargin = topM,
            bottomMargin = botM,
            leftMargin = leftM,
            rightMargin = rightM,
            horizontalSpacing = hSpace,
            verticalSpacing = vSpace,
            mountBorderSize = mBorder,
            mountColor = if (pageSet.mountColor == null && mountColor == "Black") null else mountColor,
            defaultLayoutHint = defaultLayoutHint.trim().ifBlank { null },
            defaultGroupBySize = defaultGroupBySize,
        )
    }

    val hasChanges = name.isNotBlank() && buildUpdatedPageSet() != pageSet

    val performSave = {
        if (hasChanges) {
            onSave(buildUpdatedPageSet())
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DesktopFormField(
                        label = "Page Set Name",
                        value = name,
                        onValueChange = { name = it },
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
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        DesktopFormField(
                            label = "Header Text (Optional)",
                            value = header,
                            onValueChange = { header = it },
                            placeholder = "e.g. v1 2026-10-14",
                            modifier = Modifier.weight(2f),
                        )

                        val activeHeaderAlignLabel =
                            when (headerAlign.trim().uppercase()) {
                                "L", "LEFT" -> "Left"
                                "R", "RIGHT" -> "Right"
                                else -> "Center"
                            }
                        DesktopDropdownField(
                            label = "Alignment",
                            value = activeHeaderAlignLabel,
                            expanded = headerAlignDropdownExpanded,
                            onExpandedChange = { headerAlignDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            listOf("Left" to "L", "Center" to "C", "Right" to "R").forEach { (label, code) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        headerAlign = code
                                        headerAlignDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    DesktopFormField(
                        label = "Page Title (Optional)",
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "e.g. Great Britain",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Page Subtitle (Optional)",
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        placeholder = "e.g. King George VI 1936-52",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Footnote (Optional)",
                        value = footnote,
                        onValueChange = { footnote = it },
                        placeholder = "Footnote text inside bottom border",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        DesktopFormField(
                            label = "Page Footer (Optional)",
                            value = pageFooter,
                            onValueChange = { pageFooter = it },
                            placeholder = "Running footer below bottom border",
                            modifier = Modifier.weight(2f),
                        )

                        val activeFooterAlignLabel =
                            when (pageFooterAlign.trim().uppercase()) {
                                "L", "LEFT" -> "Left"
                                "R", "RIGHT" -> "Right"
                                else -> "Center"
                            }
                        DesktopDropdownField(
                            label = "Alignment",
                            value = activeFooterAlignLabel,
                            expanded = pageFooterAlignDropdownExpanded,
                            onExpandedChange = { pageFooterAlignDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            listOf("Left" to "L", "Center" to "C", "Right" to "R").forEach { (label, code) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        pageFooterAlign = code
                                        pageFooterAlignDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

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

                    if (selectedPreset == PageSizePreset.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Width (mm)",
                                value = width,
                                onValueChange = {
                                    width = it
                                    selectedPreset = PageSizePreset.CUSTOM
                                },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Height (mm)",
                                value = height,
                                onValueChange = {
                                    height = it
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
                                fontFamily = headerFont,
                                onFontFamilyChange = { headerFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Header Font",
                            )
                            DesktopFormField(
                                label = "Header Font Size",
                                value = headerFontSize,
                                onValueChange = { headerFontSize = it },
                                placeholder = "24.0",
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
                                fontFamily = titleFont,
                                onFontFamilyChange = { titleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Title Font",
                            )
                            DesktopFormField(
                                label = "Title Font Size",
                                value = titleFontSize,
                                onValueChange = { titleFontSize = it },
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
                                fontFamily = subtitleFont,
                                onFontFamilyChange = { subtitleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Subtitle Font",
                            )
                            DesktopFormField(
                                label = "Subtitle Font Size",
                                value = subtitleFontSize,
                                onValueChange = { subtitleFontSize = it },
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
                                fontFamily = sectionTitleFont,
                                onFontFamilyChange = { sectionTitleFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Section Title Font",
                            )
                            DesktopFormField(
                                label = "Section Title Font Size",
                                value = sectionTitleFontSize,
                                onValueChange = { sectionTitleFontSize = it },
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
                                fontFamily = pageFont,
                                onFontFamilyChange = { pageFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Page Text Font",
                            )
                            DesktopFormField(
                                label = "Page Text Font Size",
                                value = pageFontSize,
                                onValueChange = { pageFontSize = it },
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
                                fontFamily = itemFont,
                                onFontFamilyChange = { itemFont = it },
                                customFonts = customFonts,
                                modifier = Modifier.weight(1f),
                                labelText = "Item Font",
                            )
                            DesktopFormField(
                                label = "Item Font Size",
                                value = itemFontSize,
                                onValueChange = { itemFontSize = it },
                                placeholder = "8.0",
                                suffix = "pt",
                                modifier = Modifier.width(140.dp),
                            )
                        }

                        Text(
                            text = "Vertical Content Spacing (mm)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DesktopFormField(
                                label = "Title Top Gap",
                                value = titleTopOffset,
                                onValueChange = { titleTopOffset = it },
                                placeholder = "6.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Title Spacing",
                                value = titleSpacing,
                                onValueChange = { titleSpacing = it },
                                placeholder = "5.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DesktopFormField(
                                label = "Subtitle Spacing",
                                value = subtitleSpacing,
                                onValueChange = { subtitleSpacing = it },
                                placeholder = "3.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Section Title Spacing",
                                value = sectionTitleSpacing,
                                onValueChange = { sectionTitleSpacing = it },
                                placeholder = "3.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DesktopFormField(
                                label = "Section Intro Spacing",
                                value = sectionIntroSpacing,
                                onValueChange = { sectionIntroSpacing = it },
                                placeholder = "3.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Section Summary Spacing",
                                value = sectionSummarySpacing,
                                onValueChange = { sectionSummarySpacing = it },
                                placeholder = "3.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DesktopFormField(
                                label = "Footnote Bottom Gap",
                                value = footnoteBottomOffset,
                                onValueChange = { footnoteBottomOffset = it },
                                placeholder = "2.0",
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val defaultTemplateLabel = "Default (${BuiltInTemplates.DEFAULT_TEMPLATE_NAME})"
                        DesktopDropdownField(
                            label = "Template (Optional)",
                            value = templateFilename?.takeIf { it.isNotBlank() } ?: defaultTemplateLabel,
                            expanded = templateDropdownExpanded,
                            onExpandedChange = { templateDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DropdownMenuItem(
                                text = { Text(defaultTemplateLabel) },
                                onClick = {
                                    templateFilename = null
                                    templateDropdownExpanded = false
                                },
                            )
                            val customTemplates = templates.filter { it != BuiltInTemplates.DEFAULT_TEMPLATE_NAME }
                            customTemplates.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template) },
                                    onClick = {
                                        templateFilename = template
                                        templateDropdownExpanded = false
                                    },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Top Margin (mm)",
                                value = topMargin,
                                onValueChange = { topMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Bottom Margin (mm)",
                                value = bottomMargin,
                                onValueChange = { bottomMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Left Margin (mm)",
                                value = leftMargin,
                                onValueChange = { leftMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Right Margin (mm)",
                                value = rightMargin,
                                onValueChange = { rightMargin = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val layoutDropdownLabel =
                            when {
                                defaultLayoutHint.isBlank() -> "Default / Flow"
                                isPresetMatch -> PageLayoutHintResolver.getLayoutPresetLabel(defaultLayoutHint)
                                else -> "Custom Pattern ($defaultLayoutHint)"
                            }

                        DesktopDropdownField(
                            label = "Default Layout Hint",
                            value = layoutDropdownLabel,
                            expanded = layoutPresetsExpanded,
                            onExpandedChange = { layoutPresetsExpanded = it },
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (defaultLayoutHint.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                defaultLayoutHint = ""
                                                showCustomPatternField = false
                                            },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear default layout hint",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { layoutPresetsExpanded = !layoutPresetsExpanded },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ArrowDropDown,
                                            contentDescription = "Layout Presets",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.forEach { (label, presetHint) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        defaultLayoutHint = presetHint
                                        showCustomPatternField = false
                                        layoutPresetsExpanded = false
                                    },
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text("Custom Pattern...") },
                                onClick = {
                                    showCustomPatternField = true
                                    layoutPresetsExpanded = false
                                },
                            )
                        }

                        if (showCustomPatternField || (defaultLayoutHint.isNotBlank() && !isPresetMatch)) {
                            DesktopFormField(
                                label = "Custom Layout Pattern",
                                value = defaultLayoutHint,
                                onValueChange = { defaultLayoutHint = it },
                                placeholder = "e.g. 3, 4, 3 or max:4 or 2, 4, 2",
                                trailingIcon = {
                                    if (defaultLayoutHint.isNotBlank()) {
                                        IconButton(
                                            onClick = { defaultLayoutHint = "" },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear custom layout pattern",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = Dimens.spacingSmall),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = Dimens.spacingSmall)
                                    .clickable { defaultGroupBySize = !defaultGroupBySize },
                        ) {
                            Checkbox(
                                checked = defaultGroupBySize,
                                onCheckedChange = { defaultGroupBySize = it },
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Group row items by size (default for new pages)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "Starts a new row whenever stamp dimensions change",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Horiz. Space (mm)",
                                value = hSpacing,
                                onValueChange = { hSpacing = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            DesktopFormField(
                                label = "Vert. Space (mm)",
                                value = vSpacing,
                                onValueChange = { vSpacing = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            DesktopFormField(
                                label = "Mount Border (mm)",
                                value = mountBorder,
                                onValueChange = { mountBorder = it },
                                suffix = "mm",
                                modifier = Modifier.weight(1f),
                            )
                            MountColorDropdown(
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
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Button(
                            onClick = performSave,
                            enabled = hasChanges,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
