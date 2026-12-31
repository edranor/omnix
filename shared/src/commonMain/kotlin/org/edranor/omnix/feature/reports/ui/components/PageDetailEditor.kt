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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageCandidateSetsResolver
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageLayoutHintResolver
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSelectionQueryHelper
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.presentation.ItemOwnershipInfo
import org.edranor.omnix.feature.reports.ui.CatalogPickerDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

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
    catalogSections: List<CatalogSectionModel> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    onSave: (PageModel) -> Unit,
    onAddPage: () -> Unit,
    onOpenPageDesigner: () -> Unit,
    onDelete: () -> Unit,
    onGeneratePdf: (() -> Unit)? = null,
    onExportAlbumEasyTxt: (() -> Unit)? = null,
    onPopulateFromSet: ((pageId: String, setId: String) -> Unit)? = null,
    onPopulatePageItems: (
        (
            pageId: String,
            setId: String?,
            filterId: String?,
            searchQuery: String?,
            explicitItemIds: List<String>?,
            sortQuery: String?,
            layoutHint: String?,
        ) -> Unit
    )? = null,
    fetchMatchCount: (suspend (String) -> Long)? = null,
    fetchSuggestions: (suspend (String, String) -> List<String>)? = null,
    onSearchPickerItems: (suspend (query: String, sort: String?) -> List<ReferenceItemModel>)? = null,
    loadElements: (suspend (String) -> List<PageElementModel>)? = null,
    loadTemplateContent: (suspend (String?) -> String?)? = null,
    loadItemDetails: (suspend (List<PageElementModel>) -> Map<String, ReferenceItemModel>)? = null,
    loadItemOwnership: (suspend (List<PageElementModel>) -> Map<String, ItemOwnershipInfo>)? = null,
    onApplyAutoLayout: (suspend (pageId: String, layoutHint: String?, groupBySize: Boolean?) -> List<PageElementModel>)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var showPreviewDialog by remember { mutableStateOf(false) }
    var templateFilename by remember(page.id) { mutableStateOf(page.templateFilename) }
    var pageElements by remember(page.id) { mutableStateOf<List<PageElementModel>>(emptyList()) }
    var itemDetails by remember(page.id) { mutableStateOf<Map<String, ReferenceItemModel>>(emptyMap()) }
    var itemOwnership by remember(page.id) { mutableStateOf<Map<String, ItemOwnershipInfo>>(emptyMap()) }
    var previewZoomScale by remember { mutableStateOf<Float?>(null) }
    var showStampPhotos by remember { mutableStateOf(true) }
    var progressModeEnabled by remember { mutableStateOf(false) }
    var templateContent by remember(templateFilename, parentPageSet.templateFilename) { mutableStateOf<String?>(null) }

    var pageName by remember(page.id) { mutableStateOf(page.name ?: "") }
    var pageHeaderText by remember(page.id) { mutableStateOf(page.header ?: "") }
    var pageTitleText by remember(page.id) { mutableStateOf(page.title ?: "") }
    var pageSubtitleText by remember(page.id) { mutableStateOf(page.subtitle ?: "") }
    var pageSectionTitleText by remember(page.id) { mutableStateOf(page.sectionTitle ?: "") }
    var sequence by remember(page.id) { mutableStateOf(page.sequence.toString()) }
    var selectedSetId by remember(page.id) { mutableStateOf(page.setId) }
    var selectedFilterId by remember(page.id) { mutableStateOf(page.filterId) }
    var pageSearchQuery by remember(page.id) { mutableStateOf(page.searchQuery ?: "") }
    var showSearchBuilder by remember(page.id) { mutableStateOf(false) }
    var pageSortQuery by remember(page.id) { mutableStateOf(page.sortQuery ?: "") }
    var pageLayoutHint by remember(page.id) { mutableStateOf(page.layoutHint ?: "") }
    var pageGroupBySize by remember(page.id) { mutableStateOf(page.groupBySize) }
    val isPresetMatch =
        remember(pageLayoutHint) {
            PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                it.second.equals(pageLayoutHint.trim(), ignoreCase = true)
            }
        }
    var showCustomPatternField by remember(page.id) {
        mutableStateOf(
            page.layoutHint?.isNotBlank() == true &&
                !PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                    it.second.equals((page.layoutHint ?: "").trim(), ignoreCase = true)
                },
        )
    }
    var lastAppliedHint by remember(page.id) { mutableStateOf(page.layoutHint) }
    var showSortBuilder by remember(page.id) { mutableStateOf(false) }
    var sortPresetsExpanded by remember(page.id) { mutableStateOf(false) }
    var layoutPresetsExpanded by remember(page.id) { mutableStateOf(false) }
    var matchCount by remember { mutableStateOf<Long?>(null) }
    var showCatalogPicker by remember { mutableStateOf(false) }
    var pickerSearchQuery by remember { mutableStateOf("") }
    var pickerSortQuery by remember { mutableStateOf("") }
    var pickerItems by remember { mutableStateOf<List<ReferenceItemModel>>(emptyList()) }

    LaunchedEffect(selectedSetId, selectedFilterId, pageSearchQuery, parentPageSet.countryId, parentPageSet.sectionId) {
        if (fetchMatchCount != null) {
            val effectiveQuery =
                PageSelectionQueryHelper.buildEffectiveQuery(
                    countryId = parentPageSet.countryId,
                    sectionId = parentPageSet.sectionId,
                    setId = selectedSetId,
                    filterId = selectedFilterId,
                    searchQuery = pageSearchQuery.ifBlank { null },
                    savedDatasets = savedDatasets,
                )
            if (effectiveQuery.isNotBlank()) {
                matchCount = fetchMatchCount(effectiveQuery)
            } else {
                matchCount = null
            }
        }
    }

    var setDropdownExpanded by remember { mutableStateOf(false) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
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
    var showCatalogCode by remember(page.id) { mutableStateOf(page.showCatalogCode) }
    var showIssueYear by remember(page.id) { mutableStateOf(page.showIssueYear) }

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
    var isLoadingElements by remember(page.id) { mutableStateOf(loadElements != null) }

    LaunchedEffect(page.id) {
        if (loadElements != null) {
            isLoadingElements = true
            val elems = loadElements(page.id)
            pageElements = elems
            if (loadItemDetails != null && elems.isNotEmpty()) {
                itemDetails = loadItemDetails(elems)
            }
            if (loadItemOwnership != null && elems.isNotEmpty()) {
                itemOwnership = loadItemOwnership(elems)
            }
            isLoadingElements = false
        } else {
            isLoadingElements = false
        }
    }

    LaunchedEffect(pageElements) {
        if (loadItemDetails != null && pageElements.isNotEmpty()) {
            itemDetails = loadItemDetails(pageElements)
        }
        if (loadItemOwnership != null && pageElements.isNotEmpty()) {
            itemOwnership = loadItemOwnership(pageElements)
        }
    }

    LaunchedEffect(templateFilename, parentPageSet.templateFilename) {
        if (loadTemplateContent != null) {
            templateContent = loadTemplateContent(templateFilename ?: parentPageSet.templateFilename)
        }
    }

    val effectiveElements = pageElements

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
            searchQuery = pageSearchQuery.ifBlank { null },
            sortQuery = pageSortQuery.ifBlank { null },
            layoutHint = pageLayoutHint.ifBlank { null },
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
            showCatalogCode = showCatalogCode,
            showIssueYear = showIssueYear,
            groupBySize = pageGroupBySize,
        )
    }

    LaunchedEffect(pageLayoutHint) {
        val currentTrimmed = pageLayoutHint.ifBlank { null }
        if (currentTrimmed != lastAppliedHint) {
            if (pageElements.any { it.elementType == PageElementType.ITEM }) {
                kotlinx.coroutines.delay(400)
                lastAppliedHint = currentTrimmed
                val updated = buildUpdatedPage().copy(layoutHint = currentTrimmed)
                onSave(updated)
                if (onApplyAutoLayout != null) {
                    val newElems = onApplyAutoLayout(page.id, currentTrimmed, pageGroupBySize)
                    if (newElems.isNotEmpty()) {
                        pageElements = newElems
                    }
                }
            }
        }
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
                }

                if (onExportAlbumEasyTxt != null) {
                    TooltipIconButton(
                        text = "Export AlbumEasy (.txt)",
                        onClick = onExportAlbumEasyTxt,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Export AlbumEasy (.txt)",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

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

                val hasSourceSelection =
                    !selectedSetId.isNullOrBlank() || !selectedFilterId.isNullOrBlank() || pageSearchQuery.isNotBlank() || pageSortQuery.isNotBlank()
                if (hasSourceSelection && onPopulatePageItems != null) {
                    TooltipIconButton(
                        text = "Populate Page Items",
                        onClick = {
                            val updated = buildUpdatedPage()
                            onSave(updated)
                            onPopulatePageItems(
                                page.id,
                                selectedSetId,
                                selectedFilterId,
                                pageSearchQuery.ifBlank { null },
                                null,
                                pageSortQuery.ifBlank { null },
                                pageLayoutHint.ifBlank { null },
                            )
                            scope.launch {
                                if (loadElements != null) {
                                    pageElements = loadElements(page.id)
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Populate Page Items",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else if (selectedSetId != null && onPopulateFromSet != null) {
                    TooltipIconButton(
                        text = "Populate Stamps from Set",
                        onClick = {
                            val updated = buildUpdatedPage()
                            onSave(updated)
                            onPopulateFromSet(page.id, selectedSetId!!)
                            scope.launch {
                                if (loadElements != null) {
                                    pageElements = loadElements(page.id)
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Populate Stamps from Set",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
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

                TooltipIconButton(
                    text = "Open in Page Designer",
                    onClick = onOpenPageDesigner,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open in Page Designer",
                        modifier = Modifier.size(20.dp),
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
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = { Text("Content") },
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                text = { Text("Typography & Spacing") },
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
                                text = "Live Page Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TooltipIconButton(
                                    text = if (progressModeEnabled) "Hide Progress Mode" else "Show Progress Mode",
                                    onClick = { progressModeEnabled = !progressModeEnabled },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Checklist,
                                        contentDescription = if (progressModeEnabled) "Hide Progress Mode" else "Show Progress Mode",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (progressModeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TooltipIconButton(
                                    text = if (showStampPhotos) "Hide Stamp Photos" else "Show Stamp Photos",
                                    onClick = { showStampPhotos = !showStampPhotos },
                                ) {
                                    Icon(
                                        imageVector = if (showStampPhotos) Icons.Outlined.Photo else Icons.Outlined.HideImage,
                                        contentDescription = if (showStampPhotos) "Hide Photos" else "Show Photos",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (showStampPhotos) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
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
                            if (isLoadingElements) {
                                PreviewLoadingIndicator()
                            } else {
                                PageVisualPreview(
                                    pageSet = parentPageSet,
                                    page = buildUpdatedPage(),
                                    elements = effectiveElements,
                                    itemDetails = itemDetails,
                                    itemOwnership = itemOwnership,
                                    progressModeEnabled = progressModeEnabled,
                                    showSpecimenPhotos = true,
                                    showStampPhotos = showStampPhotos,
                                    showLayoutIndicators = false,
                                    onLoadImageBlob = onLoadImageBlob,
                                    zoomScale = previewZoomScale,
                                    templateContent = resolvedTemplateContent,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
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
                                        text = "Page Information & Source",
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    ) {
                                        val candidateSets =
                                            remember(
                                                collectibleSets,
                                                parentPageSet.countryId,
                                                parentPageSet.sectionId,
                                                catalogSections,
                                                countries,
                                                countryGroups,
                                            ) {
                                                PageCandidateSetsResolver.resolveCandidateSets(
                                                    collectibleSets = collectibleSets,
                                                    countryId = parentPageSet.countryId,
                                                    sectionId = parentPageSet.sectionId,
                                                    catalogSections = catalogSections,
                                                    countries = countries,
                                                    countryGroups = countryGroups,
                                                )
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
                                            if (collectibleSets.size > candidateSets.size) {
                                                val otherSets =
                                                    collectibleSets.filterNot { cs -> candidateSets.any { it.id == cs.id } }
                                                        .sortedBy { it.name.lowercase() }
                                                if (otherSets.isNotEmpty()) {
                                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                                    Text(
                                                        text = "All Other Sets",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                    )
                                                    otherSets.forEach { itemSet ->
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

                                    DesktopFormField(
                                        label = "Search / Refine Query",
                                        value = pageSearchQuery,
                                        onValueChange = { pageSearchQuery = it },
                                        placeholder = "e.g. year:1935 face_value:1d or keyword (narrows set/filter)",
                                        trailingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                if (pageSearchQuery.isNotBlank()) {
                                                    IconButton(
                                                        onClick = { pageSearchQuery = "" },
                                                        modifier = Modifier.size(24.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = "Clear search",
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { showSearchBuilder = true },
                                                    modifier = Modifier.size(24.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Tune,
                                                        contentDescription = "Search Builder",
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    DesktopFormField(
                                        label = "Sort Order",
                                        value = pageSortQuery,
                                        onValueChange = { pageSortQuery = it },
                                        placeholder = "Default / Set Order (or select preset / open Sort Builder)",
                                        trailingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                if (pageSortQuery.isNotBlank()) {
                                                    IconButton(
                                                        onClick = { pageSortQuery = "" },
                                                        modifier = Modifier.size(24.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = "Clear sort",
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                                Box {
                                                    IconButton(
                                                        onClick = { sortPresetsExpanded = true },
                                                        modifier = Modifier.size(24.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.ArrowDropDown,
                                                            contentDescription = "Sort Presets",
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = sortPresetsExpanded,
                                                        onDismissRequest = { sortPresetsExpanded = false },
                                                    ) {
                                                        PageSelectionQueryHelper.DEFAULT_PAGE_SORT_PRESETS.forEach { (label, clause) ->
                                                            DropdownMenuItem(
                                                                text = { Text(label) },
                                                                onClick = {
                                                                    pageSortQuery = clause
                                                                    sortPresetsExpanded = false
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { showSortBuilder = true },
                                                    modifier = Modifier.size(24.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Tune,
                                                        contentDescription = "Sort Builder",
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    val layoutDropdownLabel =
                                        when {
                                            pageLayoutHint.isBlank() && !parentPageSet.defaultLayoutHint.isNullOrBlank() ->
                                                "Default (${PageLayoutHintResolver.getLayoutPresetLabel(parentPageSet.defaultLayoutHint)})"
                                            pageLayoutHint.isBlank() ->
                                                "Default / Flow"
                                            isPresetMatch ->
                                                PageLayoutHintResolver.getLayoutPresetLabel(pageLayoutHint)
                                            else ->
                                                "Custom Pattern ($pageLayoutHint)"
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
                                                if (pageLayoutHint.isNotBlank()) {
                                                    IconButton(
                                                        onClick = {
                                                            pageLayoutHint = ""
                                                            showCustomPatternField = false
                                                            lastAppliedHint = null
                                                            if (pageElements.any { it.elementType == PageElementType.ITEM }) {
                                                                val updated = buildUpdatedPage().copy(layoutHint = null)
                                                                onSave(updated)
                                                                if (onApplyAutoLayout != null) {
                                                                    scope.launch {
                                                                        val newElems = onApplyAutoLayout(page.id, null, pageGroupBySize)
                                                                        if (newElems.isNotEmpty()) {
                                                                            pageElements = newElems
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier.size(24.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = "Clear layout hint",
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
                                            val itemLabel =
                                                if (presetHint.isBlank() && !parentPageSet.defaultLayoutHint.isNullOrBlank()) {
                                                    "Default (Inherit: ${PageLayoutHintResolver.getLayoutPresetLabel(
                                                        parentPageSet.defaultLayoutHint,
                                                    )})"
                                                } else {
                                                    label
                                                }
                                            DropdownMenuItem(
                                                text = { Text(itemLabel) },
                                                onClick = {
                                                    val newHint = presetHint
                                                    pageLayoutHint = newHint
                                                    showCustomPatternField = false
                                                    layoutPresetsExpanded = false
                                                    val currentTrimmed = newHint.ifBlank { null }
                                                    lastAppliedHint = currentTrimmed
                                                    if (pageElements.any { it.elementType == PageElementType.ITEM }) {
                                                        val updated = buildUpdatedPage().copy(layoutHint = currentTrimmed)
                                                        onSave(updated)
                                                        if (onApplyAutoLayout != null) {
                                                            scope.launch {
                                                                val newElems = onApplyAutoLayout(page.id, currentTrimmed, pageGroupBySize)
                                                                if (newElems.isNotEmpty()) {
                                                                    pageElements = newElems
                                                                }
                                                            }
                                                        }
                                                    }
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

                                    if (showCustomPatternField || (pageLayoutHint.isNotBlank() && !isPresetMatch)) {
                                        DesktopFormField(
                                            label = "Custom Layout Pattern",
                                            value = pageLayoutHint,
                                            onValueChange = { pageLayoutHint = it },
                                            placeholder = "e.g. 3, 4, 3 or max:4 or 2, 4, 2",
                                            trailingIcon = {
                                                if (pageLayoutHint.isNotBlank()) {
                                                    IconButton(
                                                        onClick = { pageLayoutHint = "" },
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
                                                    val nextVal = !pageGroupBySize
                                                    pageGroupBySize = nextVal
                                                    val updated = buildUpdatedPage().copy(groupBySize = nextVal)
                                                    onSave(updated)
                                                    if (onApplyAutoLayout != null && pageElements.any { it.elementType == PageElementType.ITEM }) {
                                                        scope.launch {
                                                            val newElems =
                                                                onApplyAutoLayout(page.id, pageLayoutHint.ifBlank { null }, nextVal)
                                                            if (newElems.isNotEmpty()) {
                                                                pageElements = newElems
                                                            }
                                                        }
                                                    }
                                                },
                                    ) {
                                        Checkbox(
                                            checked = pageGroupBySize,
                                            onCheckedChange = { isChecked ->
                                                pageGroupBySize = isChecked
                                                val updated = buildUpdatedPage().copy(groupBySize = isChecked)
                                                onSave(updated)
                                                if (onApplyAutoLayout != null && pageElements.any { it.elementType == PageElementType.ITEM }) {
                                                    scope.launch {
                                                        val newElems =
                                                            onApplyAutoLayout(page.id, pageLayoutHint.ifBlank { null }, isChecked)
                                                        if (newElems.isNotEmpty()) {
                                                            pageElements = newElems
                                                        }
                                                    }
                                                }
                                            },
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = "Group row items by size",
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

                                    val hasSourceSelection =
                                        !selectedSetId.isNullOrBlank() ||
                                            !selectedFilterId.isNullOrBlank() ||
                                            pageSearchQuery.isNotBlank() ||
                                            pageSortQuery.isNotBlank() ||
                                            pageLayoutHint.isNotBlank()
                                    if (onPopulatePageItems != null || (selectedSetId != null && onPopulateFromSet != null)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    if (onPopulatePageItems != null) {
                                                        onPopulatePageItems(
                                                            page.id,
                                                            selectedSetId,
                                                            selectedFilterId,
                                                            pageSearchQuery.ifBlank { null },
                                                            null,
                                                            pageSortQuery.ifBlank { null },
                                                            pageLayoutHint.ifBlank { null },
                                                        )
                                                    } else if (selectedSetId != null && onPopulateFromSet != null) {
                                                        onPopulateFromSet(page.id, selectedSetId!!)
                                                    }
                                                    if (loadElements != null) {
                                                        scope.launch {
                                                            kotlinx.coroutines.delay(200)
                                                            var elems = loadElements(page.id)
                                                            if (elems.isEmpty()) {
                                                                kotlinx.coroutines.delay(300)
                                                                elems = loadElements(page.id)
                                                            }
                                                            if (elems.isNotEmpty()) {
                                                                pageElements = elems
                                                                if (loadItemDetails != null) {
                                                                    itemDetails = loadItemDetails(elems)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                enabled = hasSourceSelection || onPopulateFromSet != null,
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            ) {
                                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Populate Page Items",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }

                                            if (onSearchPickerItems != null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val initialQuery =
                                                            PageSelectionQueryHelper.buildEffectiveQuery(
                                                                countryId = parentPageSet.countryId,
                                                                sectionId = parentPageSet.sectionId,
                                                                setId = selectedSetId,
                                                                filterId = selectedFilterId,
                                                                searchQuery = pageSearchQuery.ifBlank { null },
                                                                savedDatasets = savedDatasets,
                                                            )
                                                        pickerSearchQuery = initialQuery
                                                        pickerSortQuery = pageSortQuery
                                                        showCatalogPicker = true
                                                        scope.launch {
                                                            pickerItems = onSearchPickerItems(initialQuery, pickerSortQuery)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                ) {
                                                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Pick Items...",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                            }

                                            if (matchCount != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    Text(
                                                        text = "$matchCount matching",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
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
                } else if (selectedTabIndex == 1) {
                    // Tab 1: Content
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        // Left Column: Page Headings, Titles & Footers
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
                                        text = "Page Headings & Titles",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )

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
                                }
                            }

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
                                        text = "Footers & Footnotes",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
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
                                }
                            }
                        }

                        // Right Column: Section Content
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
                                        text = "Section Content",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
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
                                }
                            }
                        }
                    }
                } else {
                    // Tab 2: Typography & Spacing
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

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.clickable { showCatalogCode = !showCatalogCode },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = showCatalogCode,
                                                onCheckedChange = { showCatalogCode = it },
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Show Catalog Code", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Row(
                                            modifier = Modifier.clickable { showIssueYear = !showIssueYear },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = showIssueYear,
                                                onCheckedChange = { showIssueYear = it },
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Show Issue Year", style = MaterialTheme.typography.bodyMedium)
                                        }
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

            when (selectedTabIndex) {
                0, 1, 2 -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(Dimens.paddingLarge),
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
                                text = "Page Preview — $pageTitle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (previewZoomScale != null) "Zoom: ${(previewZoomScale!! * 100).toInt()}%" else "Live preview with auto-fit rendering",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            TooltipIconButton(
                                text = if (progressModeEnabled) "Hide Progress Mode" else "Show Progress Mode",
                                onClick = { progressModeEnabled = !progressModeEnabled },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Checklist,
                                    contentDescription = if (progressModeEnabled) "Hide Progress Mode" else "Show Progress Mode",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (progressModeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = if (showStampPhotos) "Hide Stamp Photos" else "Show Stamp Photos",
                                onClick = { showStampPhotos = !showStampPhotos },
                            ) {
                                Icon(
                                    imageVector = if (showStampPhotos) Icons.Outlined.Photo else Icons.Outlined.HideImage,
                                    contentDescription = if (showStampPhotos) "Hide Photos" else "Show Photos",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (showStampPhotos) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                        if (isLoadingElements) {
                            PreviewLoadingIndicator()
                        } else {
                            PageVisualPreview(
                                pageSet = parentPageSet,
                                page = buildUpdatedPage(),
                                elements = effectiveElements,
                                itemDetails = itemDetails,
                                itemOwnership = itemOwnership,
                                progressModeEnabled = progressModeEnabled,
                                showSpecimenPhotos = true,
                                showStampPhotos = showStampPhotos,
                                showLayoutIndicators = false,
                                onLoadImageBlob = onLoadImageBlob,
                                zoomScale = previewZoomScale,
                                templateContent = resolvedTemplateContent,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    val catalogSavedDatasets =
        remember(savedDatasets) {
            savedDatasets.map {
                org.edranor.omnix.feature.catalog.domain.SavedDatasetModel(
                    id = it.id,
                    categoryId = "",
                    name = it.name,
                    queryString = it.queryString,
                    sortQuery = it.sortQuery,
                    createdAt = null,
                )
            }
        }

    if (showCatalogPicker && onSearchPickerItems != null) {
        CatalogPickerDialog(
            title = "Pick Items for Page",
            savedDatasets = catalogSavedDatasets,
            selectedDataset = null,
            collectibleSets = collectibleSets,
            countries = countries,
            catalogSections = catalogSections,
            items = pickerItems,
            searchQuery = pickerSearchQuery,
            sortQuery = pickerSortQuery,
            onSearchQueryChange = { newQuery ->
                pickerSearchQuery = newQuery
                scope.launch {
                    pickerItems = onSearchPickerItems(newQuery, pickerSortQuery)
                }
            },
            onSortQueryChange = { newSort ->
                pickerSortQuery = newSort
                scope.launch {
                    pickerItems = onSearchPickerItems(pickerSearchQuery, newSort)
                }
            },
            onDatasetSelected = { ds ->
                val setToken = if (selectedSetId != null) "set_id:\"$selectedSetId\"" else null
                val baseQuery = ds?.queryString ?: ""
                val query =
                    if (setToken != null) {
                        if (baseQuery.isNotBlank()) "$baseQuery AND $setToken" else setToken
                    } else {
                        baseQuery
                    }
                pickerSearchQuery = query
                scope.launch {
                    pickerItems = onSearchPickerItems(query, pickerSortQuery)
                }
            },
            onAddSelected = { pickedIds ->
                if (pickedIds.isNotEmpty() && onPopulatePageItems != null) {
                    val updated = buildUpdatedPage()
                    onSave(updated)
                    onPopulatePageItems(
                        page.id,
                        selectedSetId,
                        selectedFilterId,
                        pageSearchQuery.ifBlank { null },
                        pickedIds,
                        pageSortQuery.ifBlank { null },
                        pageLayoutHint.ifBlank { null },
                    )
                    if (loadElements != null) {
                        scope.launch {
                            kotlinx.coroutines.delay(200)
                            var elems = loadElements(page.id)
                            if (elems.isEmpty()) {
                                kotlinx.coroutines.delay(300)
                                elems = loadElements(page.id)
                            }
                            if (elems.isNotEmpty()) {
                                pageElements = elems
                                if (loadItemDetails != null) {
                                    itemDetails = loadItemDetails(elems)
                                }
                            }
                        }
                    }
                }
                showCatalogPicker = false
            },
            onLoadImageBlob = onLoadImageBlob,
            onDismiss = { showCatalogPicker = false },
            fetchSuggestions = fetchSuggestions ?: { _, _ -> emptyList() },
            fetchMatchCount = fetchMatchCount ?: { 0L },
        )
    }

    if (showSearchBuilder) {
        AdvancedSearchDialog(
            initialQuery = pageSearchQuery,
            onDismissRequest = { showSearchBuilder = false },
            onApplyQuery = { queryStr ->
                pageSearchQuery = queryStr
                showSearchBuilder = false
            },
            fetchSuggestions = fetchSuggestions,
            fetchMatchCount = { query ->
                val effectiveQuery =
                    PageSelectionQueryHelper.buildEffectiveQuery(
                        countryId = parentPageSet.countryId,
                        sectionId = parentPageSet.sectionId,
                        setId = selectedSetId,
                        filterId = selectedFilterId,
                        searchQuery = query.ifBlank { null },
                        savedDatasets = savedDatasets,
                    )
                if (fetchMatchCount != null && effectiveQuery.isNotBlank()) {
                    fetchMatchCount(effectiveQuery)
                } else {
                    0L
                }
            },
            showInventoryFields = false,
            savedFilters = catalogSavedDatasets,
        )
    }

    if (showSortBuilder) {
        AdvancedSortDialog(
            initialSortQuery = pageSortQuery,
            onDismissRequest = { showSortBuilder = false },
            onApplySort = { sortStr ->
                pageSortQuery = sortStr
                showSortBuilder = false
            },
        )
    }
}

@Composable
private fun PreviewLoadingIndicator() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp,
            )
            Text(
                text = "Loading items...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
