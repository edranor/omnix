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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageLayoutHintResolver
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSetScopeMode
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Direct inline editor for configuring or creating a Page Set's properties, geometry, margins, and styles.
 * Uses a clean two-column desktop property grid.
 */
@Composable
internal fun PageSetDetailEditor(
    pageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    countries: List<CountryModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    themes: List<ThemeModel> = emptyList(),
    isCreating: Boolean = false,
    initialScopeMode: PageSetScopeMode =
        if (pageSet.themeId != null) PageSetScopeMode.THEMATIC else PageSetScopeMode.GEOGRAPHIC,
    onSave: (PageSetModel) -> Unit,
    onGeneratePdf: () -> Unit = {},
    onExportAlbumEasyTxt: () -> Unit = {},
    onAddPage: () -> Unit = {},
    onExport: () -> Unit = {},
    onDelete: () -> Unit = {},
    onCancelCreate: () -> Unit = {},
    loadTemplateContent: (suspend (String?) -> String?)? = null,
    modifier: Modifier = Modifier,
) {
    var name by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.name) }
    var scopeMode by remember(pageSet.id, isCreating, initialScopeMode) {
        mutableStateOf(
            if (isCreating) {
                initialScopeMode
            } else if (pageSet.themeId != null) {
                PageSetScopeMode.THEMATIC
            } else {
                PageSetScopeMode.GEOGRAPHIC
            },
        )
    }
    var selectedCountryId by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.countryId) }
    var selectedSectionId by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.sectionId) }
    var selectedThemeId by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.themeId) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var exportMenuExpanded by remember { mutableStateOf(false) }
    var title by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.title ?: "") }
    var titleFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.titleFont ?: "Times") }
    var titleFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.titleFontSize ?: 20.0).toString()) }
    var subtitle by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.subtitle ?: "") }
    var subtitleFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.subtitleFont ?: "Times") }
    var subtitleFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.subtitleFontSize ?: 14.0).toString()) }
    var sectionTitleFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.sectionTitleFont ?: "Times") }
    var sectionTitleFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.sectionTitleFontSize ?: 12.0).toString()) }
    var header by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.header ?: "") }
    var headerAlign by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.headerAlign) }
    var headerFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.headerFont ?: "Times") }
    var headerFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.headerFontSize ?: 10.0).toString()) }
    var footnote by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.footnote ?: "") }
    var pageFooter by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.pageFooter ?: "") }
    var pageFooterAlign by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.pageFooterAlign) }
    var pageFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.pageFont ?: "Helvetica") }
    var pageFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.pageFontSize ?: 10.0).toString()) }
    var itemFont by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.itemFont ?: "Helvetica") }
    var itemFontSize by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.itemFontSize ?: 8.0).toString()) }

    var titleTopOffset by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.titleTopOffset.toString()) }
    var titleSpacing by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.titleSpacing.toString()) }
    var subtitleSpacing by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.subtitleSpacing.toString()) }
    var sectionTitleSpacing by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.sectionTitleSpacing.toString()) }
    var sectionIntroSpacing by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.sectionIntroSpacing.toString()) }
    var sectionSummarySpacing by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.sectionSummarySpacing.toString()) }
    var footnoteBottomOffset by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.footnoteBottomOffset.toString()) }

    var selectedPreset by remember(pageSet.id, isCreating) {
        mutableStateOf(PageSizePreset.fromDimensions(pageSet.pageWidth, pageSet.pageHeight))
    }
    var width by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.pageWidth ?: 210.0).toString()) }
    var height by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.pageHeight ?: 297.0).toString()) }
    var topMargin by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.topMargin ?: 20.0).toString()) }
    var bottomMargin by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.bottomMargin ?: 20.0).toString()) }
    var leftMargin by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.leftMargin ?: 20.0).toString()) }
    var rightMargin by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.rightMargin ?: 20.0).toString()) }
    var hSpacing by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.horizontalSpacing ?: 5.0).toString()) }
    var vSpacing by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.verticalSpacing ?: 5.0).toString()) }
    var mountBorder by remember(pageSet.id, isCreating) { mutableStateOf((pageSet.mountBorderSize ?: 0.5).toString()) }
    var mountColor by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.mountColor ?: "Black") }
    var defaultLayoutHint by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.defaultLayoutHint ?: "") }
    var defaultGroupBySize by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.defaultGroupBySize) }
    val isPresetMatch =
        remember(defaultLayoutHint) {
            PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                it.second.equals(defaultLayoutHint.trim(), ignoreCase = true)
            }
        }
    var showCustomPatternField by remember(pageSet.id, isCreating) {
        mutableStateOf(
            pageSet.defaultLayoutHint?.isNotBlank() == true &&
                !PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                    it.second.equals((pageSet.defaultLayoutHint ?: "").trim(), ignoreCase = true)
                },
        )
    }
    var templateFilename by remember(pageSet.id, isCreating) { mutableStateOf(pageSet.templateFilename) }

    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var layoutPresetsExpanded by remember { mutableStateOf(false) }
    var mountColorDropdownExpanded by remember { mutableStateOf(false) }
    var headerAlignDropdownExpanded by remember { mutableStateOf(false) }
    var pageFooterAlignDropdownExpanded by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var titleFontDropdownExpanded by remember { mutableStateOf(false) }
    var subtitleFontDropdownExpanded by remember { mutableStateOf(false) }
    var sectionTitleFontDropdownExpanded by remember { mutableStateOf(false) }
    var pageFontDropdownExpanded by remember { mutableStateOf(false) }
    var itemFontDropdownExpanded by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var previewZoomScale by remember { mutableStateOf<Float?>(null) }
    var templateContent by remember(templateFilename) { mutableStateOf<String?>(null) }

    LaunchedEffect(templateFilename) {
        if (loadTemplateContent != null) {
            templateContent = loadTemplateContent(templateFilename)
        }
    }

    val samplePreviewPage =
        remember(
            pageSet.id,
            title,
            subtitle,
            header,
            footnote,
            pageFooter,
        ) {
            PageModel(
                id = "preview_sample",
                pageSetId = pageSet.id,
                name = name.ifBlank { "Sample Page" },
                header = header.ifBlank { null },
                title = title.ifBlank { null },
                subtitle = subtitle.ifBlank { null },
                sectionTitle = "Sample Section",
                sectionIntro = "Narrative intro describing the stamps and issue background...",
                sectionSummary = "Technical summary detailing printings and watermark variations.",
                footnote = footnote.ifBlank { null },
                pageFooter = pageFooter.ifBlank { null },
                sequence = 1,
            )
        }

    val sampleElements =
        remember {
            listOf(
                PageElementModel(
                    id = "sample_elem_1",
                    pageId = "preview_sample",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    width = 24.0,
                    height = 30.0,
                    referenceFaceValue = "½d",
                    referenceYear = 1935,
                    referenceTitle = "Definitive Issue ½d",
                ),
                PageElementModel(
                    id = "sample_elem_2",
                    pageId = "preview_sample",
                    sequence = 2L,
                    elementType = PageElementType.ITEM,
                    width = 24.0,
                    height = 30.0,
                    referenceFaceValue = "1d",
                    referenceYear = 1935,
                    referenceTitle = "Definitive Issue 1d",
                ),
                PageElementModel(
                    id = "sample_elem_3",
                    pageId = "preview_sample",
                    sequence = 3L,
                    elementType = PageElementType.ITEM,
                    width = 24.0,
                    height = 30.0,
                    referenceFaceValue = "2½d",
                    referenceYear = 1935,
                    referenceTitle = "Definitive Issue 2½d",
                ),
            )
        }

    val nameFocusRequester = remember { FocusRequester() }
    LaunchedEffect(pageSet.id, isCreating) {
        if (isCreating) {
            nameFocusRequester.requestFocus()
        }
    }

    val allFonts = remember(customFonts) { AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts) }
    val selectedFontName =
        AlbumEasyBuiltInFonts.findFontOption(headerFont, allFonts)?.displayName ?: headerFont
    val selectedTitleFontName =
        AlbumEasyBuiltInFonts.findFontOption(titleFont, allFonts)?.displayName ?: titleFont
    val selectedSubtitleFontName =
        AlbumEasyBuiltInFonts.findFontOption(subtitleFont, allFonts)?.displayName ?: subtitleFont
    val selectedSectionTitleFontName =
        AlbumEasyBuiltInFonts.findFontOption(sectionTitleFont, allFonts)?.displayName ?: sectionTitleFont
    val selectedPageFontName =
        AlbumEasyBuiltInFonts.findFontOption(pageFont, allFonts)?.displayName ?: pageFont
    val selectedItemFontName =
        AlbumEasyBuiltInFonts.findFontOption(itemFont, allFonts)?.displayName ?: itemFont

    fun buildUpdatedModel(): PageSetModel {
        val effectiveCountryId = selectedCountryId
        val effectiveSectionId = if (scopeMode == PageSetScopeMode.GEOGRAPHIC) selectedSectionId else null
        val effectiveThemeId = if (scopeMode == PageSetScopeMode.THEMATIC) selectedThemeId else null
        return pageSet.copy(
            name = name.trim().ifBlank { pageSet.name },
            countryId = effectiveCountryId,
            sectionId = effectiveSectionId,
            themeId = effectiveThemeId,
            title = title.ifBlank { null },
            titleFont = if (pageSet.titleFont == null && (titleFont == "Times" || titleFont == "Times Regular")) null else titleFont,
            titleFontSize = if (pageSet.titleFontSize == null && titleFontSize == "20.0") null else titleFontSize.toDoubleOrNull() ?: pageSet.titleFontSize ?: 20.0,
            subtitle = subtitle.ifBlank { null },
            subtitleFont = if (pageSet.subtitleFont == null && (subtitleFont == "Times" || subtitleFont == "Times Regular")) null else subtitleFont,
            subtitleFontSize = if (pageSet.subtitleFontSize == null && subtitleFontSize == "14.0") null else subtitleFontSize.toDoubleOrNull() ?: pageSet.subtitleFontSize ?: 14.0,
            sectionTitleFont = if (pageSet.sectionTitleFont == null && (sectionTitleFont == "Times" || sectionTitleFont == "Times Regular")) null else sectionTitleFont,
            sectionTitleFontSize = if (pageSet.sectionTitleFontSize == null && sectionTitleFontSize == "12.0") null else sectionTitleFontSize.toDoubleOrNull() ?: pageSet.sectionTitleFontSize ?: 12.0,
            header = header.ifBlank { null },
            headerAlign = headerAlign.ifBlank { pageSet.headerAlign },
            headerFont = if (pageSet.headerFont == null && (headerFont == "Times" || headerFont == "Times Regular")) null else headerFont,
            headerFontSize = if (pageSet.headerFontSize == null && headerFontSize == "10.0") null else headerFontSize.toDoubleOrNull() ?: pageSet.headerFontSize ?: 10.0,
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
            pageFontSize = if (pageSet.pageFontSize == null && pageFontSize == "10.0") null else pageFontSize.toDoubleOrNull() ?: pageSet.pageFontSize ?: 10.0,
            itemFont = if (pageSet.itemFont == null && (itemFont == "Helvetica" || itemFont == "Helvetica Regular")) null else itemFont,
            itemFontSize = if (pageSet.itemFontSize == null && itemFontSize == "8.0") null else itemFontSize.toDoubleOrNull() ?: pageSet.itemFontSize ?: 8.0,
            pageWidth = if (pageSet.pageWidth == null && width == "210.0") null else width.toDoubleOrNull() ?: pageSet.pageWidth,
            pageHeight = if (pageSet.pageHeight == null && height == "297.0") null else height.toDoubleOrNull() ?: pageSet.pageHeight,
            topMargin = if (pageSet.topMargin == null && topMargin == "20.0") null else topMargin.toDoubleOrNull() ?: pageSet.topMargin,
            bottomMargin = if (pageSet.bottomMargin == null && bottomMargin == "20.0") null else bottomMargin.toDoubleOrNull() ?: pageSet.bottomMargin,
            leftMargin = if (pageSet.leftMargin == null && leftMargin == "20.0") null else leftMargin.toDoubleOrNull() ?: pageSet.leftMargin,
            rightMargin = if (pageSet.rightMargin == null && rightMargin == "20.0") null else rightMargin.toDoubleOrNull() ?: pageSet.rightMargin,
            horizontalSpacing = if (pageSet.horizontalSpacing == null && hSpacing == "5.0") null else hSpacing.toDoubleOrNull() ?: pageSet.horizontalSpacing,
            verticalSpacing = if (pageSet.verticalSpacing == null && vSpacing == "5.0") null else vSpacing.toDoubleOrNull() ?: pageSet.verticalSpacing,
            mountBorderSize = if (pageSet.mountBorderSize == null && mountBorder == "0.5") null else mountBorder.toDoubleOrNull() ?: pageSet.mountBorderSize,
            mountColor = if (pageSet.mountColor == null && mountColor == "Black") null else mountColor,
            defaultLayoutHint = defaultLayoutHint.trim().ifBlank { null },
            defaultGroupBySize = defaultGroupBySize,
            templateFilename = templateFilename?.takeIf { it.isNotBlank() },
        )
    }

    val headerTitle =
        if (isCreating) {
            name.trim().ifBlank { "New Page Set" }
        } else {
            name.trim().ifBlank { pageSet.name }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        // Detail Header & Action Toolbar
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        if (isCreating) {
                            "Create a new Page Set & configure album properties"
                        } else {
                            "Page Set Configuration & Album Properties"
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
            ) {
                TooltipIconButton(
                    text = "Open Preview in Window",
                    onClick = { showPreviewDialog = true },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = "Open Preview in Window",
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (!isCreating) {
                    TooltipIconButton(
                        text = "Generate PDF",
                        onClick = onGeneratePdf,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = "Generate PDF",
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    TooltipIconButton(
                        text = "Add Page",
                        onClick = onAddPage,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add Page",
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Box {
                        TooltipIconButton(
                            text = "Export",
                            onClick = { exportMenuExpanded = true },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Export",
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = exportMenuExpanded,
                            onDismissRequest = { exportMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export Page Set (JSON / Bundle)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    onExport()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export AlbumEasy (.txt)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    onExportAlbumEasyTxt()
                                },
                            )
                        }
                    }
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
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = { Text("Content") },
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                text = { Text("Typography & Mounts") },
            )
            Tab(
                selected = selectedTabIndex == 3,
                onClick = { selectedTabIndex = 3 },
                text = { Text("Preview") },
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val resolvedTemplateContent =
                templateContent ?: BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE

            @Composable
            fun PreviewCard(cardModifier: Modifier = Modifier) {
                Card(
                    modifier = cardModifier,
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(Dimens.paddingSmall),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Live Album Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                TooltipIconButton(
                                    text = "Zoom Out",
                                    onClick = {
                                        val current = previewZoomScale ?: 1.0f
                                        previewZoomScale = (current - 0.15f).coerceAtLeast(0.4f)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ZoomOut,
                                        contentDescription = "Zoom Out",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                TooltipIconButton(
                                    text = "Fit to Preview",
                                    onClick = { previewZoomScale = null },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FitScreen,
                                        contentDescription = "Fit to Preview",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (previewZoomScale == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TooltipIconButton(
                                    text = "Zoom In",
                                    onClick = {
                                        val current = previewZoomScale ?: 1.0f
                                        previewZoomScale = (current + 0.15f).coerceAtMost(2.5f)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ZoomIn,
                                        contentDescription = "Zoom In",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                TooltipIconButton(
                                    text = "Open Preview in Separate Window",
                                    onClick = { showPreviewDialog = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Open Preview in Separate Window",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            PageVisualPreview(
                                pageSet = buildUpdatedModel(),
                                page = samplePreviewPage,
                                elements = sampleElements,
                                itemDetails = emptyMap(),
                                templateContent = resolvedTemplateContent,
                                zoomScale = previewZoomScale,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }

            @Composable
            fun TabContent() {
                if (selectedTabIndex == 0) {
                    // Tab 0: General & Layout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Left Column: General Settings
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
                            // Card 1: General Settings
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
                                        text = "General Settings",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopFormField(
                                            label = "Page Set Name",
                                            value = name,
                                            onValueChange = { name = it },
                                            placeholder = "e.g. British Empire",
                                            focusRequester = nameFocusRequester,
                                            modifier = Modifier.weight(1.5f),
                                        )

                                        DesktopDropdownField(
                                            label = "AlbumEasy Template",
                                            value = templateFilename ?: "None (Built-in Default)",
                                            expanded = templateDropdownExpanded,
                                            onExpandedChange = { templateDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("None (Built-in Default)") },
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Album Scope Mode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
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
                                        )
                                    }

                                    if (scopeMode == PageSetScopeMode.GEOGRAPHIC) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                }
                            }

                            // Card 2: Default Layout Hint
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
                                        text = "Default Layout Hint",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    val layoutDropdownLabel =
                                        when {
                                            defaultLayoutHint.isBlank() -> "Default / Flow"
                                            isPresetMatch -> PageLayoutHintResolver.getLayoutPresetLabel(defaultLayoutHint)
                                            else -> "Custom Pattern ($defaultLayoutHint)"
                                        }

                                    DesktopDropdownField(
                                        label = "Layout Hint",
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
                                                .clickable {
                                                    defaultGroupBySize = !defaultGroupBySize
                                                },
                                    ) {
                                        Checkbox(
                                            checked = defaultGroupBySize,
                                            onCheckedChange = { isChecked ->
                                                defaultGroupBySize = isChecked
                                            },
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
                                }
                            }
                        }

                        // Right Column: Paper Dimensions & Page Margins
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
                            // Card 3: Paper & Dimensions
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
                                        text = "Paper & Page Dimensions",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    DesktopDropdownField(
                                        label = "Page Size Preset",
                                        value = selectedPreset.displayName,
                                        expanded = presetDropdownExpanded,
                                        onExpandedChange = { presetDropdownExpanded = it },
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    ) {
                                        DesktopFormField(
                                            label = "Page Width",
                                            value = width,
                                            onValueChange = {
                                                width = it
                                                selectedPreset = PageSizePreset.CUSTOM
                                            },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                        DesktopFormField(
                                            label = "Page Height",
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
                            }

                            // Card 4: Margins (Compact 2x2 grid)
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
                                        text = "Page Margins",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    ) {
                                        DesktopFormField(
                                            label = "Top Margin",
                                            value = topMargin,
                                            onValueChange = { topMargin = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                        DesktopFormField(
                                            label = "Bottom Margin",
                                            value = bottomMargin,
                                            onValueChange = { bottomMargin = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    ) {
                                        DesktopFormField(
                                            label = "Left (Binding Side)",
                                            value = leftMargin,
                                            onValueChange = { leftMargin = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                        DesktopFormField(
                                            label = "Right Margin",
                                            value = rightMargin,
                                            onValueChange = { rightMargin = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTabIndex == 1) {
                    // Tab 1: Content
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Left Column: Running Headers & Footers
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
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
                                        text = "Running Headers & Footers",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    DesktopFormField(
                                        label = "Header (Optional)",
                                        value = header,
                                        onValueChange = { header = it },
                                        placeholder = "Running header above border",
                                    )

                                    val activeHeaderAlignLabel =
                                        when (headerAlign.trim().uppercase()) {
                                            "L", "LEFT" -> "Left"
                                            "R", "RIGHT" -> "Right"
                                            else -> "Center"
                                        }
                                    DesktopDropdownField(
                                        label = "Header Align",
                                        value = activeHeaderAlignLabel,
                                        expanded = headerAlignDropdownExpanded,
                                        onExpandedChange = { headerAlignDropdownExpanded = it },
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

                                    DesktopFormField(
                                        label = "Page Footer (Optional)",
                                        value = pageFooter,
                                        onValueChange = { pageFooter = it },
                                        placeholder = "Running footer below border",
                                    )

                                    val activeFooterAlignLabel =
                                        when (pageFooterAlign.trim().uppercase()) {
                                            "L", "LEFT" -> "Left"
                                            "R", "RIGHT" -> "Right"
                                            else -> "Center"
                                        }
                                    DesktopDropdownField(
                                        label = "Footer Align",
                                        value = activeFooterAlignLabel,
                                        expanded = pageFooterAlignDropdownExpanded,
                                        onExpandedChange = { pageFooterAlignDropdownExpanded = it },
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
                            }
                        }

                        // Right Column: Page Titles & Footnotes
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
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
                                        text = "Page Titles & Footnotes",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    DesktopFormField(
                                        label = "Page Title (Optional)",
                                        value = title,
                                        onValueChange = { title = it },
                                        placeholder = "Default page title",
                                    )

                                    DesktopFormField(
                                        label = "Page Subtitle (Optional)",
                                        value = subtitle,
                                        onValueChange = { subtitle = it },
                                        placeholder = "Default page subtitle",
                                    )

                                    DesktopFormField(
                                        label = "Footnote (Optional)",
                                        value = footnote,
                                        onValueChange = { footnote = it },
                                        placeholder = "Bottom-pinned footnote inside border",
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Tab 2: Typography & Mounts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Left Column: Typography
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
                            // Card 4: Typography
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
                                        text = "Typography",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopDropdownField(
                                            label = "Header Font",
                                            value = selectedFontName,
                                            expanded = fontDropdownExpanded,
                                            onExpandedChange = { fontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        headerFont = font.code
                                                        fontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        DesktopFormField(
                                            label = "Header Font Size",
                                            value = headerFontSize,
                                            onValueChange = { headerFontSize = it },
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
                                            label = "Title Font",
                                            value = selectedTitleFontName,
                                            expanded = titleFontDropdownExpanded,
                                            onExpandedChange = { titleFontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        titleFont = font.code
                                                        titleFontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopDropdownField(
                                            label = "Subtitle Font",
                                            value = selectedSubtitleFontName,
                                            expanded = subtitleFontDropdownExpanded,
                                            onExpandedChange = { subtitleFontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        subtitleFont = font.code
                                                        subtitleFontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopDropdownField(
                                            label = "Section Title Font",
                                            value = selectedSectionTitleFontName,
                                            expanded = sectionTitleFontDropdownExpanded,
                                            onExpandedChange = { sectionTitleFontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        sectionTitleFont = font.code
                                                        sectionTitleFontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopDropdownField(
                                            label = "Page Text Font",
                                            value = selectedPageFontName,
                                            expanded = pageFontDropdownExpanded,
                                            onExpandedChange = { pageFontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        pageFont = font.code
                                                        pageFontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        DesktopFormField(
                                            label = "Page Text Font Size",
                                            value = pageFontSize,
                                            onValueChange = { pageFontSize = it },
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
                                            label = "Item Font",
                                            value = selectedItemFontName,
                                            expanded = itemFontDropdownExpanded,
                                            onExpandedChange = { itemFontDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            allFonts.forEach { font ->
                                                DropdownMenuItem(
                                                    text = { Text(font.displayName) },
                                                    onClick = {
                                                        itemFont = font.code
                                                        itemFontDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        DesktopFormField(
                                            label = "Item Font Size",
                                            value = itemFontSize,
                                            onValueChange = { itemFontSize = it },
                                            suffix = "pt",
                                            modifier = Modifier.width(140.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Right Column: Mounts & Element Spacing
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        ) {
                            // Card 5: Mounts & Element Spacing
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
                                        text = "Mounts & Element Spacing",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopFormField(
                                            label = "Mount Border Padding",
                                            value = mountBorder,
                                            onValueChange = { mountBorder = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )

                                        DesktopDropdownField(
                                            label = "Mount Color",
                                            value = mountColor,
                                            expanded = mountColorDropdownExpanded,
                                            onExpandedChange = { mountColorDropdownExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            listOf("Black", "Clear", "White").forEach { color ->
                                                DropdownMenuItem(
                                                    text = { Text(color) },
                                                    onClick = {
                                                        mountColor = color
                                                        mountColorDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        DesktopFormField(
                                            label = "Horizontal Item Spacing",
                                            value = hSpacing,
                                            onValueChange = { hSpacing = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )

                                        DesktopFormField(
                                            label = "Vertical Item Spacing",
                                            value = vSpacing,
                                            onValueChange = { vSpacing = it },
                                            suffix = "mm",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            // Card 6: Vertical Content Spacing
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
                                        text = "Vertical Content Spacing (mm)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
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
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTabIndex) {
                0, 1, 2 -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingMedium),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        TabContent()
                    }
                }
                3 -> {
                    PreviewCard(cardModifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium))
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
                if (isCreating) {
                    OutlinedButton(
                        onClick = onCancelCreate,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = { onSave(buildUpdatedModel()) },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Page Set")
                    }
                } else {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete Page Set",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Page Set")
                    }

                    Button(
                        onClick = { onSave(buildUpdatedModel()) },
                        enabled = name.isNotBlank() && buildUpdatedModel() != pageSet,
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

    if (showPreviewDialog) {
        val resolvedTemplateContent =
            templateContent ?: BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        Dialog(
            onDismissRequest = { showPreviewDialog = false },
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnClickOutside = true,
                ),
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxSize(0.92f)
                        .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Page Set Preview — $headerTitle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (previewZoomScale == null) "Live preview with auto-fit rendering" else "Zoom: ${(previewZoomScale!! * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            TooltipIconButton(
                                text = "Zoom Out",
                                onClick = {
                                    val current = previewZoomScale ?: 1.0f
                                    previewZoomScale = (current - 0.15f).coerceAtLeast(0.4f)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ZoomOut,
                                    contentDescription = "Zoom Out",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            TooltipIconButton(
                                text = "Fit to Preview",
                                onClick = { previewZoomScale = null },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FitScreen,
                                    contentDescription = "Fit to Preview",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (previewZoomScale == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = "Zoom In",
                                onClick = {
                                    val current = previewZoomScale ?: 1.0f
                                    previewZoomScale = (current + 0.15f).coerceAtMost(2.5f)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ZoomIn,
                                    contentDescription = "Zoom In",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TooltipIconButton(
                                text = "Close Preview",
                                onClick = { showPreviewDialog = false },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close Preview",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(16.dp),
                    ) {
                        PageVisualPreview(
                            pageSet = buildUpdatedModel(),
                            page = samplePreviewPage,
                            elements = sampleElements,
                            itemDetails = emptyMap(),
                            templateContent = resolvedTemplateContent,
                            zoomScale = previewZoomScale,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
