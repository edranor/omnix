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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.theme.Dimens

/**
 * Direct inline editor for configuring a specific Page's attributes, overrides, and designer launcher.
 * Uses a clean two-column desktop property grid.
 */
@Composable
internal fun PageDetailEditor(
    page: PageModel,
    parentPageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    savedDatasets: List<SavedDatasetModel> = emptyList(),
    onSave: (PageModel) -> Unit,
    onAddPage: () -> Unit,
    onOpenPageDesigner: () -> Unit,
    onDelete: () -> Unit,
    onGeneratePdf: (() -> Unit)? = null,
    onExportAlbumEasyTxt: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var pageName by remember(page.id) { mutableStateOf(page.name ?: "") }
    var pageHeaderText by remember(page.id) { mutableStateOf(page.header ?: "") }
    var pageTitleText by remember(page.id) { mutableStateOf(page.title ?: "") }
    var pageSubtitleText by remember(page.id) { mutableStateOf(page.subtitle ?: "") }
    var pageSectionTitleText by remember(page.id) { mutableStateOf(page.sectionTitle ?: "") }
    var sequence by remember(page.id) { mutableStateOf(page.sequence.toString()) }
    var selectedSetId by remember(page.id) { mutableStateOf(page.setId) }
    var selectedFilterId by remember(page.id) { mutableStateOf(page.filterId) }
    var setDropdownExpanded by remember { mutableStateOf(false) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
    var templateFilename by remember(page.id) { mutableStateOf(page.templateFilename) }
    var rowSpacing by remember(page.id) { mutableStateOf(page.rowSpacing?.toString() ?: "") }
    var colSpacing by remember(page.id) { mutableStateOf(page.colSpacing?.toString() ?: "") }
    var pageWidth by remember(page.id) { mutableStateOf(page.pageWidth?.toString() ?: "") }
    var pageHeight by remember(page.id) { mutableStateOf(page.pageHeight?.toString() ?: "") }
    var titleFontFamily by remember(page.id) { mutableStateOf(page.titleFontFamily ?: "") }
    var titleFontSize by remember(page.id) { mutableStateOf(page.titleFontSize?.toString() ?: "") }
    var fontFamily by remember(page.id) { mutableStateOf(page.fontFamily ?: "") }
    var fontSize by remember(page.id) { mutableStateOf(page.fontSize?.toString() ?: "") }
    var itemFontFamily by remember(page.id) { mutableStateOf(page.itemFontFamily ?: "") }
    var itemFontSize by remember(page.id) { mutableStateOf(page.itemFontSize?.toString() ?: "") }

    var pageSectionIntroText by remember(page.id) { mutableStateOf(page.sectionIntro ?: "") }
    var pageSectionSummaryText by remember(page.id) { mutableStateOf(page.sectionSummary ?: "") }
    var pageFootnoteText by remember(page.id) { mutableStateOf(page.footnote ?: "") }
    var pageFooterText by remember(page.id) { mutableStateOf(page.pageFooter ?: "") }
    var titleTopOffset by remember(page.id) { mutableStateOf(page.titleTopOffset?.toString() ?: "") }
    var titleSpacing by remember(page.id) { mutableStateOf(page.titleSpacing?.toString() ?: "") }
    var subtitleSpacing by remember(page.id) { mutableStateOf(page.subtitleSpacing?.toString() ?: "") }
    var sectionTitleSpacing by remember(page.id) { mutableStateOf(page.sectionTitleSpacing?.toString() ?: "") }
    var sectionIntroSpacing by remember(page.id) { mutableStateOf(page.sectionIntroSpacing?.toString() ?: "") }
    var sectionSummarySpacing by remember(page.id) { mutableStateOf(page.sectionSummarySpacing?.toString() ?: "") }
    var footnoteBottomOffset by remember(page.id) { mutableStateOf(page.footnoteBottomOffset?.toString() ?: "") }

    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var titleFontDropdownExpanded by remember { mutableStateOf(false) }
    var itemFontDropdownExpanded by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableStateOf(0) }

    val allFonts = remember(customFonts) { AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts) }
    val parentTitleFontName =
        AlbumEasyBuiltInFonts.findFontOption(parentPageSet.titleFont ?: "Times Bold", allFonts)?.displayName
            ?: (parentPageSet.titleFont ?: "Times Bold")
    val selectedTitleFontName =
        if (titleFontFamily.isNotBlank()) {
            AlbumEasyBuiltInFonts.findFontOption(titleFontFamily, allFonts)?.displayName ?: titleFontFamily
        } else {
            "Inherit ($parentTitleFontName)"
        }
    val parentPageFontName =
        AlbumEasyBuiltInFonts.findFontOption(parentPageSet.pageFont ?: "Helvetica Regular", allFonts)?.displayName
            ?: (parentPageSet.pageFont ?: "Helvetica Regular")
    val selectedFontName =
        if (fontFamily.isNotBlank()) {
            AlbumEasyBuiltInFonts.findFontOption(fontFamily, allFonts)?.displayName ?: fontFamily
        } else {
            "Inherit ($parentPageFontName)"
        }
    val parentItemFontName =
        AlbumEasyBuiltInFonts.findFontOption(parentPageSet.itemFont ?: "Helvetica Regular", allFonts)?.displayName
            ?: (parentPageSet.itemFont ?: "Helvetica Regular")
    val selectedItemFontName =
        if (itemFontFamily.isNotBlank()) {
            AlbumEasyBuiltInFonts.findFontOption(itemFontFamily, allFonts)?.displayName ?: itemFontFamily
        } else {
            "Inherit ($parentItemFontName)"
        }

    val pageTitle =
        if (page.name.isNullOrBlank() || page.name.equals("Page ${page.sequence}", ignoreCase = true)) {
            "Page ${page.sequence}"
        } else {
            "Page ${page.sequence} — ${page.name}"
        }

    fun buildUpdatedPage(): PageModel {
        return page.copy(
            name = pageName.ifBlank { null },
            header = pageHeaderText.ifBlank { null },
            title = pageTitleText.ifBlank { null },
            subtitle = pageSubtitleText.ifBlank { null },
            sectionTitle = pageSectionTitleText.ifBlank { null },
            sectionIntro = pageSectionIntroText.ifBlank { null },
            sectionSummary = pageSectionSummaryText.ifBlank { null },
            footnote = pageFootnoteText.ifBlank { null },
            pageFooter = pageFooterText.ifBlank { null },
            sequence = sequence.toLongOrNull() ?: page.sequence,
            setId = selectedSetId,
            filterId = selectedFilterId,
            datasetId = selectedFilterId,
            templateFilename = templateFilename,
            rowSpacing = rowSpacing.toDoubleOrNull(),
            colSpacing = colSpacing.toDoubleOrNull(),
            pageWidth = pageWidth.toDoubleOrNull(),
            pageHeight = pageHeight.toDoubleOrNull(),
            titleFontFamily = titleFontFamily.ifBlank { null },
            titleFontSize = titleFontSize.toDoubleOrNull(),
            fontFamily = fontFamily.ifBlank { null },
            fontSize = fontSize.toDoubleOrNull(),
            itemFontFamily = itemFontFamily.ifBlank { null },
            itemFontSize = itemFontSize.toDoubleOrNull(),
            titleTopOffset = titleTopOffset.toDoubleOrNull(),
            titleSpacing = titleSpacing.toDoubleOrNull(),
            subtitleSpacing = subtitleSpacing.toDoubleOrNull(),
            sectionTitleSpacing = sectionTitleSpacing.toDoubleOrNull(),
            sectionIntroSpacing = sectionIntroSpacing.toDoubleOrNull(),
            sectionSummarySpacing = sectionSummarySpacing.toDoubleOrNull(),
            footnoteBottomOffset = footnoteBottomOffset.toDoubleOrNull(),
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            // Detail Header & Action Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Page within page set: ${parentPageSet.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    if (onGeneratePdf != null) {
                        OutlinedButton(
                            onClick = onGeneratePdf,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate PDF", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (onExportAlbumEasyTxt != null) {
                        OutlinedButton(
                            onClick = onExportAlbumEasyTxt,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export AlbumEasy (.txt)", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    FilledTonalButton(
                        onClick = onAddPage,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Page")
                    }

                    OutlinedButton(
                        onClick = onOpenPageDesigner,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open in Page Designer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("General & Layout") },
                    icon = { Icon(Icons.Outlined.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Typography & Spacing") },
                    icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }

            if (selectedTabIndex == 0) {
                // Tab 0: General & Layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Left Column: Page Information
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Card 1: Page Information
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Page Information",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Page Name / Subtitle",
                                        value = pageName,
                                        onValueChange = { pageName = it },
                                        placeholder = "e.g. 1935 Silver Jubilee Issue",
                                        modifier = Modifier.weight(2.5f),
                                    )

                                    DesktopFormField(
                                        label = "Sequence",
                                        value = sequence,
                                        onValueChange = { sequence = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                DesktopFormField(
                                    label = "Header (Optional)",
                                    value = pageHeaderText,
                                    onValueChange = { pageHeaderText = it },
                                    placeholder = parentPageSet.header?.takeIf { it.isNotBlank() } ?: "Album default header (above border)",
                                )

                                DesktopFormField(
                                    label = "Page Title (Optional)",
                                    value = pageTitleText,
                                    onValueChange = { pageTitleText = it },
                                    placeholder = parentPageSet.title?.takeIf { it.isNotBlank() } ?: "Album default title",
                                )

                                DesktopFormField(
                                    label = "Page Subtitle (Optional)",
                                    value = pageSubtitleText,
                                    onValueChange = { pageSubtitleText = it },
                                    placeholder = parentPageSet.subtitle?.takeIf { it.isNotBlank() } ?: "Album default subtitle",
                                )

                                DesktopFormField(
                                    label = "Section Title (Optional)",
                                    value = pageSectionTitleText,
                                    onValueChange = { pageSectionTitleText = it },
                                    placeholder = "e.g. Definitives 1939",
                                )

                                DesktopFormField(
                                    label = "Section Intro (Optional)",
                                    value = pageSectionIntroText,
                                    onValueChange = { pageSectionIntroText = it },
                                    placeholder = "e.g. Narrative paragraph describing the stamp issue...",
                                    singleLine = false,
                                )

                                DesktopFormField(
                                    label = "Section Summary (Optional)",
                                    value = pageSectionSummaryText,
                                    onValueChange = { pageSectionSummaryText = it },
                                    placeholder = "e.g. Technical details, printings, or varieties summary...",
                                    singleLine = false,
                                )

                                DesktopFormField(
                                    label = "Footnote (Optional)",
                                    value = pageFootnoteText,
                                    onValueChange = { pageFootnoteText = it },
                                    placeholder = parentPageSet.footnote?.takeIf { it.isNotBlank() } ?: "Bottom-pinned footnote inside border (e.g. Continued on page 2)",
                                )

                                DesktopFormField(
                                    label = "Page Footer (Optional)",
                                    value = pageFooterText,
                                    onValueChange = { pageFooterText = it },
                                    placeholder = parentPageSet.pageFooter?.takeIf { it.isNotBlank() } ?: "Album default running footer (below border)",
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    val candidateSets =
                                        remember(collectibleSets, parentPageSet.countryId, parentPageSet.sectionId) {
                                            val filtered =
                                                collectibleSets.filter { itemSet ->
                                                    val matchesCountry =
                                                        parentPageSet.countryId.isNullOrBlank() ||
                                                            itemSet.countryId == parentPageSet.countryId
                                                    val matchesSection =
                                                        parentPageSet.sectionId.isNullOrBlank() ||
                                                            itemSet.sectionId == parentPageSet.sectionId
                                                    matchesCountry && matchesSection
                                                }
                                            if (filtered.isNotEmpty()) {
                                                filtered.sortedBy { it.name.lowercase() }
                                            } else {
                                                collectibleSets.sortedBy { it.name.lowercase() }
                                            }
                                        }
                                    val activeSetName =
                                        collectibleSets.find { it.id == selectedSetId }?.name ?: "None (Custom)"
                                    DesktopDropdownField(
                                        label = "Source Set",
                                        value = activeSetName,
                                        expanded = setDropdownExpanded,
                                        onExpandedChange = { setDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("None (Custom)") },
                                            onClick = {
                                                selectedSetId = null
                                                setDropdownExpanded = false
                                            },
                                        )
                                        candidateSets.forEach { itemSet ->
                                            DropdownMenuItem(
                                                text = { Text(itemSet.name) },
                                                onClick = {
                                                    selectedSetId = itemSet.id
                                                    if (pageName.isBlank()) {
                                                        pageName = itemSet.name
                                                    }
                                                    setDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    val activeFilterName =
                                        savedDatasets.find { it.id == selectedFilterId }?.name ?: "None (All Items)"
                                    DesktopDropdownField(
                                        label = "Source Filter",
                                        value = activeFilterName,
                                        expanded = filterDropdownExpanded,
                                        onExpandedChange = { filterDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("None (All Items)") },
                                            onClick = {
                                                selectedFilterId = null
                                                filterDropdownExpanded = false
                                            },
                                        )
                                        savedDatasets.forEach { ds ->
                                            DropdownMenuItem(
                                                text = { Text(ds.name) },
                                                onClick = {
                                                    selectedFilterId = ds.id
                                                    filterDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Dimensions Overrides & Template Override
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Card 2: Dimensions Overrides
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Dimensions Overrides (Optional)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Page Width Override",
                                        value = pageWidth,
                                        onValueChange = { pageWidth = it },
                                        placeholder = "Inherit (${parentPageSet.pageWidth ?: 210.0})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )

                                    DesktopFormField(
                                        label = "Page Height Override",
                                        value = pageHeight,
                                        onValueChange = { pageHeight = it },
                                        placeholder = "Inherit (${parentPageSet.pageHeight ?: 297.0})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // Card 3: Template Override
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Template Override",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                val defaultLabel = "Inherit (${parentPageSet.templateFilename ?: "None"})"
                                DesktopDropdownField(
                                    label = "Template Override",
                                    value = templateFilename ?: defaultLabel,
                                    expanded = templateDropdownExpanded,
                                    onExpandedChange = { templateDropdownExpanded = it },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(defaultLabel) },
                                        onClick = {
                                            templateFilename = null
                                            templateDropdownExpanded = false
                                        },
                                    )
                                    templates.forEach { filename ->
                                        DropdownMenuItem(
                                            text = { Text(filename) },
                                            onClick = {
                                                templateFilename = filename
                                                templateDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Typography & Spacing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Left Column: Page Typography
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Card 4: Page Typography
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Page Typography",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    DesktopDropdownField(
                                        label = "Title Font Family",
                                        value = selectedTitleFontName,
                                        expanded = titleFontDropdownExpanded,
                                        onExpandedChange = { titleFontDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Inherit ($parentTitleFontName)") },
                                            onClick = {
                                                titleFontFamily = ""
                                                titleFontDropdownExpanded = false
                                            },
                                        )
                                        allFonts.forEach { font ->
                                            DropdownMenuItem(
                                                text = { Text(font.displayName) },
                                                onClick = {
                                                    titleFontFamily = font.code
                                                    titleFontDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    DesktopFormField(
                                        label = "Title Font Size",
                                        value = titleFontSize,
                                        onValueChange = { titleFontSize = it },
                                        placeholder = "Inherit (${parentPageSet.titleFontSize ?: 20.0})",
                                        suffix = "pt",
                                        modifier = Modifier.width(140.dp),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    DesktopDropdownField(
                                        label = "Page Text Font Family",
                                        value = selectedFontName,
                                        expanded = fontDropdownExpanded,
                                        onExpandedChange = { fontDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Inherit ($parentPageFontName)") },
                                            onClick = {
                                                fontFamily = ""
                                                fontDropdownExpanded = false
                                            },
                                        )
                                        allFonts.forEach { font ->
                                            DropdownMenuItem(
                                                text = { Text(font.displayName) },
                                                onClick = {
                                                    fontFamily = font.code
                                                    fontDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    DesktopFormField(
                                        label = "Page Text Font Size",
                                        value = fontSize,
                                        onValueChange = { fontSize = it },
                                        placeholder = "Inherit (${parentPageSet.pageFontSize ?: 10.0})",
                                        suffix = "pt",
                                        modifier = Modifier.width(140.dp),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    DesktopDropdownField(
                                        label = "Item Font Family",
                                        value = selectedItemFontName,
                                        expanded = itemFontDropdownExpanded,
                                        onExpandedChange = { itemFontDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Inherit ($parentItemFontName)") },
                                            onClick = {
                                                itemFontFamily = ""
                                                itemFontDropdownExpanded = false
                                            },
                                        )
                                        allFonts.forEach { font ->
                                            DropdownMenuItem(
                                                text = { Text(font.displayName) },
                                                onClick = {
                                                    itemFontFamily = font.code
                                                    itemFontDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    DesktopFormField(
                                        label = "Item Font Size",
                                        value = itemFontSize,
                                        onValueChange = { itemFontSize = it },
                                        placeholder = "Inherit (${parentPageSet.itemFontSize ?: 8.0})",
                                        suffix = "pt",
                                        modifier = Modifier.width(140.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Right Column: Spacing Overrides
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Card 5: Spacing Overrides
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Spacing Overrides",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Col Spacing Override",
                                        value = colSpacing,
                                        onValueChange = { colSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.horizontalSpacing ?: 5.0})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )

                                    DesktopFormField(
                                        label = "Row Spacing Override",
                                        value = rowSpacing,
                                        onValueChange = { rowSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.verticalSpacing ?: 5.0})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = Dimens.spacingSmall),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )

                                Text(
                                    text = "Vertical Content Spacing Overrides",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Title Top Offset",
                                        value = titleTopOffset,
                                        onValueChange = { titleTopOffset = it },
                                        placeholder = "Inherit (${parentPageSet.titleTopOffset})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopFormField(
                                        label = "Title Spacing",
                                        value = titleSpacing,
                                        onValueChange = { titleSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.titleSpacing})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Subtitle Spacing",
                                        value = subtitleSpacing,
                                        onValueChange = { subtitleSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.subtitleSpacing})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopFormField(
                                        label = "Section Title Spacing",
                                        value = sectionTitleSpacing,
                                        onValueChange = { sectionTitleSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.sectionTitleSpacing})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Section Intro Spacing",
                                        value = sectionIntroSpacing,
                                        onValueChange = { sectionIntroSpacing = it },
                                        placeholder = "Inherit (${parentPageSet.sectionIntroSpacing})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopFormField(
                                        label = "Section Summary Spacing",
                                        value = sectionSummarySpacing,
                                        onValueChange = { sectionSummarySpacing = it },
                                        placeholder = "Inherit (${parentPageSet.sectionSummarySpacing})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    DesktopFormField(
                                        label = "Footnote Bottom Offset",
                                        value = footnoteBottomOffset,
                                        onValueChange = { footnoteBottomOffset = it },
                                        placeholder = "Inherit (${parentPageSet.footnoteBottomOffset})",
                                        suffix = "mm",
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Footer
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete Page",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Page")
                }

                Button(
                    onClick = { onSave(buildUpdatedPage()) },
                    enabled = buildUpdatedPage() != page,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
            }
        }
    }
}
