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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.ExpandableSection
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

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
    onGeneratePdf: ((PageModel) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val defaultColSpacing = pageSet?.horizontalSpacing ?: 5.0
    val defaultRowSpacing = pageSet?.verticalSpacing ?: 5.0
    val defaultColSpacingLabel = "Default ($defaultColSpacing mm)"
    val defaultRowSpacingLabel = "Default ($defaultRowSpacing mm)"

    var pageName by remember { mutableStateOf(page.name ?: "") }
    var pageHeader by remember { mutableStateOf(page.header ?: "") }
    var pageTitle by remember { mutableStateOf(page.title ?: "") }
    var pageSubtitle by remember { mutableStateOf(page.subtitle ?: "") }
    var pageSectionTitle by remember { mutableStateOf(page.sectionTitle ?: "") }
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
    var titleFontFamily by remember { mutableStateOf(page.titleFontFamily ?: "") }
    var titleFontSize by remember { mutableStateOf(page.titleFontSize?.toString() ?: "") }
    var fontFamily by remember { mutableStateOf(page.fontFamily ?: "") }
    var fontSize by remember { mutableStateOf(page.fontSize?.toString() ?: "") }
    var itemFontFamily by remember { mutableStateOf(page.itemFontFamily ?: "") }
    var itemFontSize by remember { mutableStateOf(page.itemFontSize?.toString() ?: "") }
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

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun buildUpdatedPage(): PageModel =
        page.copy(
            name = pageName.takeIf { it.isNotBlank() },
            header = pageHeader.takeIf { it.isNotBlank() },
            title = pageTitle.takeIf { it.isNotBlank() },
            subtitle = pageSubtitle.takeIf { it.isNotBlank() },
            sectionTitle = pageSectionTitle.takeIf { it.isNotBlank() },
            setId = selectedSetId,
            filterId = selectedFilterId,
            datasetId = selectedFilterId,
            rowSpacing = rowSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            colSpacing = colSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            titleFontFamily = titleFontFamily.takeIf { it.isNotBlank() },
            titleFontSize = titleFontSize.toDoubleOrNull(),
            fontFamily = fontFamily.takeIf { it.isNotBlank() },
            fontSize = fontSize.toDoubleOrNull(),
            itemFontFamily = itemFontFamily.takeIf { it.isNotBlank() },
            itemFontSize = itemFontSize.toDoubleOrNull(),
            pageWidth = pageWidth.toDoubleOrNull(),
            pageHeight = pageHeight.toDoubleOrNull(),
            templateFilename = templateFilename?.takeIf { it.isNotBlank() },
        )

    val hasChanges = buildUpdatedPage() != page

    val performSave = {
        if (hasChanges) {
            onSave(buildUpdatedPage())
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
                            text = "Edit Page Attributes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Configure page name, source collections, typography, and layout overrides",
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
                        label = "Page Name",
                        value = pageName,
                        onValueChange = { pageName = it },
                        placeholder = "e.g. Page 1",
                        modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Header (Optional)",
                        value = pageHeader,
                        onValueChange = { pageHeader = it },
                        placeholder = pageSet?.header?.takeIf { it.isNotBlank() } ?: "Album default header (above border)",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Page Title (Optional)",
                        value = pageTitle,
                        onValueChange = { pageTitle = it },
                        placeholder = pageSet?.title?.takeIf { it.isNotBlank() } ?: "Album default title",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Page Subtitle (Optional)",
                        value = pageSubtitle,
                        onValueChange = { pageSubtitle = it },
                        placeholder = pageSet?.subtitle?.takeIf { it.isNotBlank() } ?: "Album default subtitle",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Section Title (Optional)",
                        value = pageSectionTitle,
                        onValueChange = { pageSectionTitle = it },
                        placeholder = "e.g. Definitives 1939",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val candidateSets =
                            remember(collectibleSets, pageSet?.countryId, pageSet?.sectionId) {
                                val countryId = pageSet?.countryId
                                val sectionId = pageSet?.sectionId
                                val filtered =
                                    collectibleSets.filter { set ->
                                        val matchesCountry = countryId.isNullOrBlank() || set.countryId == countryId
                                        val matchesSection = sectionId.isNullOrBlank() || set.sectionId == sectionId
                                        matchesCountry && matchesSection
                                    }
                                if (filtered.isNotEmpty()) {
                                    filtered.sortedBy { it.name.lowercase() }
                                } else {
                                    collectibleSets.sortedBy { it.name.lowercase() }
                                }
                            }
                        val activeSetName = collectibleSets.find { it.id == selectedSetId }?.name ?: "None"
                        DesktopDropdownField(
                            label = "Source Set",
                            value = activeSetName,
                            expanded = setDropdownExpanded,
                            onExpandedChange = { setDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    selectedSetId = null
                                    setDropdownExpanded = false
                                },
                            )
                            candidateSets.forEach { set ->
                                DropdownMenuItem(
                                    text = { Text(set.name) },
                                    onClick = {
                                        selectedSetId = set.id
                                        if (pageName.isBlank()) {
                                            pageName = set.name
                                        }
                                        setDropdownExpanded = false
                                    },
                                )
                            }
                        }

                        val activeFilterName = savedFilters.find { it.id == selectedFilterId }?.name ?: "None"
                        DesktopDropdownField(
                            label = "Source Filter",
                            value = activeFilterName,
                            expanded = filterDropdownExpanded,
                            onExpandedChange = { filterDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        FontFamilyDropdown(
                            fontFamily = titleFontFamily,
                            onFontFamilyChange = { titleFontFamily = it },
                            customFonts = customFonts,
                            modifier = Modifier.weight(1f),
                            labelText = "Title Font Family",
                            defaultOptionLabel = "Inherit (${pageSet?.titleFont ?: "TB"})",
                        )
                        DesktopFormField(
                            label = "Title Font Size",
                            value = titleFontSize,
                            onValueChange = { titleFontSize = it },
                            placeholder = "Default (${pageSet?.titleFontSize ?: 20.0} pt)",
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
                            fontFamily = fontFamily,
                            onFontFamilyChange = { fontFamily = it },
                            customFonts = customFonts,
                            modifier = Modifier.weight(1f),
                            labelText = "Page Text Font Family",
                        )
                        DesktopFormField(
                            label = "Page Text Font Size",
                            value = fontSize,
                            onValueChange = { fontSize = it },
                            placeholder = "Default (${pageSet?.pageFontSize ?: 10.0} pt)",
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
                            fontFamily = itemFontFamily,
                            onFontFamilyChange = { itemFontFamily = it },
                            customFonts = customFonts,
                            modifier = Modifier.weight(1f),
                            labelText = "Item Font Family",
                        )
                        DesktopFormField(
                            label = "Item Font Size",
                            value = itemFontSize,
                            onValueChange = { itemFontSize = it },
                            placeholder = "Default (${pageSet?.itemFontSize ?: 8.0} pt)",
                            suffix = "pt",
                            modifier = Modifier.width(140.dp),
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
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                DesktopFormField(
                                    label = "Horiz. Space (mm)",
                                    value = colSpacing,
                                    onValueChange = { colSpacing = it },
                                    placeholder = defaultColSpacingLabel,
                                    suffix = "mm",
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
                                )
                                if (colSpacing.isNotBlank() && colSpacing != defaultColSpacingLabel) {
                                    IconButton(
                                        onClick = { colSpacing = defaultColSpacingLabel },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Reset to default",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                DesktopFormField(
                                    label = "Vert. Space (mm)",
                                    value = rowSpacing,
                                    onValueChange = { rowSpacing = it },
                                    placeholder = defaultRowSpacingLabel,
                                    suffix = "mm",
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
                                )
                                if (rowSpacing.isNotBlank() && rowSpacing != defaultRowSpacingLabel) {
                                    IconButton(
                                        onClick = { rowSpacing = defaultRowSpacingLabel },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Reset to default",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        val pageSetDefaultPreset = pageSet?.let { PageSizePreset.fromDimensions(it.pageWidth, it.pageHeight) }
                        val defaultLabel = "Default (${pageSetDefaultPreset?.displayName ?: "US Letter"})"
                        DesktopDropdownField(
                            label = "Page Size Preset",
                            value = selectedPreset?.displayName ?: defaultLabel,
                            expanded = presetDropdownExpanded,
                            onExpandedChange = { presetDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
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

                        if (selectedPreset == PageSizePreset.CUSTOM) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DesktopFormField(
                                    label = "Width (mm)",
                                    value = pageWidth,
                                    onValueChange = {
                                        pageWidth = it
                                        selectedPreset = PageSizePreset.CUSTOM
                                    },
                                    placeholder = pageSet?.pageWidth?.toString() ?: "215.9",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                                DesktopFormField(
                                    label = "Height (mm)",
                                    value = pageHeight,
                                    onValueChange = {
                                        pageHeight = it
                                        selectedPreset = PageSizePreset.CUSTOM
                                    },
                                    placeholder = pageSet?.pageHeight?.toString() ?: "279.4",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        val pageSetDefaultTemplate =
                            pageSet?.templateFilename?.takeIf { it.isNotBlank() }
                                ?: org.edranor.omnix.core.utils.BuiltInTemplates.DEFAULT_TEMPLATE_NAME
                        val defaultTemplateLabel = "Default ($pageSetDefaultTemplate)"
                        DesktopDropdownField(
                            label = "Page Template",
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

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onGeneratePdf != null) {
                            OutlinedButton(
                                onClick = {
                                    val updated = buildUpdatedPage()
                                    if (updated != page) {
                                        onSave(updated)
                                    }
                                    onGeneratePdf(updated)
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate PDF")
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Text("Cancel")
                            }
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
}
