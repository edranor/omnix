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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.ui.AdvancedSearchDialog
import org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageCandidateSetsResolver
import org.edranor.omnix.feature.reports.domain.PageLayoutHintResolver
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSelectionQueryHelper
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.CatalogPickerDialog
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
    catalogSections: List<CatalogSectionModel> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    onSave: (PageModel) -> Unit,
    onGeneratePdf: ((PageModel) -> Unit)? = null,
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
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val defaultColSpacing = pageSet?.horizontalSpacing ?: 5.0
    val defaultRowSpacing = pageSet?.verticalSpacing ?: 5.0
    val defaultColSpacingLabel = "Default ($defaultColSpacing mm)"
    val defaultRowSpacingLabel = "Default ($defaultRowSpacing mm)"

    var pageName by remember { mutableStateOf(page.name ?: "") }
    var pageHeader by remember { mutableStateOf(page.header ?: "") }
    var pageTitle by remember { mutableStateOf(page.title ?: "") }
    var pageSubtitle by remember { mutableStateOf(page.subtitle ?: "") }
    var pageSectionTitle by remember { mutableStateOf(page.sectionTitle ?: "") }
    var pageSectionIntro by remember { mutableStateOf(page.sectionIntro ?: "") }
    var pageSectionSummary by remember { mutableStateOf(page.sectionSummary ?: "") }
    var pageFootnote by remember { mutableStateOf(page.footnote ?: "") }
    var pageFooter by remember { mutableStateOf(page.pageFooter ?: "") }

    val defaultTitleTopOffset = pageSet?.titleTopOffset ?: 6.0
    val defaultTitleSpacing = pageSet?.titleSpacing ?: 3.0
    val defaultSubtitleSpacing = pageSet?.subtitleSpacing ?: 3.0
    val defaultSectionTitleSpacing = pageSet?.sectionTitleSpacing ?: 3.0
    val defaultSectionIntroSpacing = pageSet?.sectionIntroSpacing ?: 6.0
    val defaultSectionSummarySpacing = pageSet?.sectionSummarySpacing ?: 6.0
    val defaultFootnoteBottomOffset = pageSet?.footnoteBottomOffset ?: 4.0

    val defaultTitleTopOffsetLabel = "Default ($defaultTitleTopOffset mm)"
    val defaultTitleSpacingLabel = "Default ($defaultTitleSpacing mm)"
    val defaultSubtitleSpacingLabel = "Default ($defaultSubtitleSpacing mm)"
    val defaultSectionTitleSpacingLabel = "Default ($defaultSectionTitleSpacing mm)"
    val defaultSectionIntroSpacingLabel = "Default ($defaultSectionIntroSpacing mm)"
    val defaultSectionSummarySpacingLabel = "Default ($defaultSectionSummarySpacing mm)"
    val defaultFootnoteBottomOffsetLabel = "Default ($defaultFootnoteBottomOffset mm)"

    var titleTopOffset by remember {
        mutableStateOf(page.titleTopOffset?.toString() ?: defaultTitleTopOffsetLabel)
    }
    var titleSpacing by remember {
        mutableStateOf(page.titleSpacing?.toString() ?: defaultTitleSpacingLabel)
    }
    var subtitleSpacing by remember {
        mutableStateOf(page.subtitleSpacing?.toString() ?: defaultSubtitleSpacingLabel)
    }
    var sectionTitleSpacing by remember {
        mutableStateOf(page.sectionTitleSpacing?.toString() ?: defaultSectionTitleSpacingLabel)
    }
    var sectionIntroSpacing by remember {
        mutableStateOf(page.sectionIntroSpacing?.toString() ?: defaultSectionIntroSpacingLabel)
    }
    var sectionSummarySpacing by remember {
        mutableStateOf(page.sectionSummarySpacing?.toString() ?: defaultSectionSummarySpacingLabel)
    }
    var footnoteBottomOffset by remember {
        mutableStateOf(page.footnoteBottomOffset?.toString() ?: defaultFootnoteBottomOffsetLabel)
    }

    var selectedSetId by remember { mutableStateOf(page.setId) }
    var selectedFilterId by remember { mutableStateOf(page.filterId) }
    var searchQuery by remember { mutableStateOf(page.searchQuery ?: "") }
    var sortQuery by remember { mutableStateOf(page.sortQuery ?: "") }
    var layoutHint by remember { mutableStateOf(page.layoutHint ?: "") }
    var groupBySize by remember { mutableStateOf(page.groupBySize) }
    val isPresetMatch =
        remember(layoutHint) {
            PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                it.second.equals(layoutHint.trim(), ignoreCase = true)
            }
        }
    var showCustomPatternField by remember {
        mutableStateOf(
            page.layoutHint?.isNotBlank() == true &&
                !PageLayoutHintResolver.DEFAULT_PAGE_LAYOUT_PRESETS.any {
                    it.second.equals((page.layoutHint ?: "").trim(), ignoreCase = true)
                },
        )
    }
    var showSearchBuilder by remember { mutableStateOf(false) }
    var showSortBuilder by remember { mutableStateOf(false) }
    var sortPresetsExpanded by remember { mutableStateOf(false) }
    var layoutPresetsExpanded by remember { mutableStateOf(false) }
    var matchCount by remember { mutableStateOf<Long?>(null) }
    var showCatalogPicker by remember { mutableStateOf(false) }
    var pickerSearchQuery by remember { mutableStateOf("") }
    var pickerSortQuery by remember { mutableStateOf("") }
    var pickerItems by remember { mutableStateOf<List<ReferenceItemModel>>(emptyList()) }

    LaunchedEffect(selectedSetId, selectedFilterId, searchQuery, pageSet?.countryId, pageSet?.sectionId) {
        if (fetchMatchCount != null) {
            val effectiveQuery =
                PageSelectionQueryHelper.buildEffectiveQuery(
                    countryId = pageSet?.countryId,
                    sectionId = pageSet?.sectionId,
                    setId = selectedSetId,
                    filterId = selectedFilterId,
                    searchQuery = searchQuery.ifBlank { null },
                    savedDatasets = savedFilters,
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
    var showCatalogCode by remember { mutableStateOf(page.showCatalogCode) }
    var showIssueYear by remember { mutableStateOf(page.showIssueYear) }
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
            sectionIntro = pageSectionIntro.takeIf { it.isNotBlank() },
            sectionSummary = pageSectionSummary.takeIf { it.isNotBlank() },
            footnote = pageFootnote.takeIf { it.isNotBlank() },
            pageFooter = pageFooter.takeIf { it.isNotBlank() },
            setId = selectedSetId,
            filterId = selectedFilterId,
            datasetId = selectedFilterId,
            searchQuery = searchQuery.takeIf { it.isNotBlank() },
            sortQuery = sortQuery.takeIf { it.isNotBlank() },
            layoutHint = layoutHint.takeIf { it.isNotBlank() },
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
            titleTopOffset = titleTopOffset.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            titleSpacing = titleSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            subtitleSpacing = subtitleSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            sectionTitleSpacing = sectionTitleSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            sectionIntroSpacing = sectionIntroSpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            sectionSummarySpacing = sectionSummarySpacing.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            footnoteBottomOffset = footnoteBottomOffset.takeIf { !it.startsWith("Default", ignoreCase = true) }?.toDoubleOrNull(),
            showCatalogCode = showCatalogCode,
            showIssueYear = showIssueYear,
            groupBySize = groupBySize,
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

                    DesktopFormField(
                        label = "Section Intro (Optional)",
                        value = pageSectionIntro,
                        onValueChange = { pageSectionIntro = it },
                        placeholder = "e.g. Narrative paragraph describing the stamp issue...",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                    )

                    DesktopFormField(
                        label = "Section Summary (Optional)",
                        value = pageSectionSummary,
                        onValueChange = { pageSectionSummary = it },
                        placeholder = "e.g. Technical details, printings, or varieties summary...",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                    )

                    DesktopFormField(
                        label = "Footnote (Optional)",
                        value = pageFootnote,
                        onValueChange = { pageFootnote = it },
                        placeholder = pageSet?.footnote?.takeIf { it.isNotBlank() } ?: "Bottom-pinned footnote inside border (e.g. Continued on page 2)",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DesktopFormField(
                        label = "Page Footer (Optional)",
                        value = pageFooter,
                        onValueChange = { pageFooter = it },
                        placeholder = pageSet?.pageFooter?.takeIf { it.isNotBlank() } ?: "Album default running footer (below border)",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val candidateSets =
                            remember(collectibleSets, pageSet?.countryId, pageSet?.sectionId, catalogSections, countries, countryGroups) {
                                PageCandidateSetsResolver.resolveCandidateSets(
                                    collectibleSets = collectibleSets,
                                    countryId = pageSet?.countryId,
                                    sectionId = pageSet?.sectionId,
                                    catalogSections = catalogSections,
                                    countries = countries,
                                    countryGroups = countryGroups,
                                )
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

                    DesktopFormField(
                        label = "Search / Refine Query",
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "e.g. year:1935 face_value:1d or keyword (narrows set/filter)",
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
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
                        value = sortQuery,
                        onValueChange = { sortQuery = it },
                        placeholder = "Default / Set Order (or select preset / open Sort Builder)",
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (sortQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { sortQuery = "" },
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
                                                    sortQuery = clause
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
                            layoutHint.isBlank() && !pageSet?.defaultLayoutHint.isNullOrBlank() ->
                                "Default (${PageLayoutHintResolver.getLayoutPresetLabel(pageSet.defaultLayoutHint)})"
                            layoutHint.isBlank() ->
                                "Default / Flow"
                            isPresetMatch ->
                                PageLayoutHintResolver.getLayoutPresetLabel(layoutHint)
                            else ->
                                "Custom Pattern ($layoutHint)"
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
                                if (layoutHint.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            layoutHint = ""
                                            showCustomPatternField = false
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
                                if (presetHint.isBlank() && !pageSet?.defaultLayoutHint.isNullOrBlank()) {
                                    "Default (Inherit: ${PageLayoutHintResolver.getLayoutPresetLabel(pageSet.defaultLayoutHint)})"
                                } else {
                                    label
                                }
                            DropdownMenuItem(
                                text = { Text(itemLabel) },
                                onClick = {
                                    layoutHint = presetHint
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

                    if (showCustomPatternField || (layoutHint.isNotBlank() && !isPresetMatch)) {
                        DesktopFormField(
                            label = "Custom Layout Pattern",
                            value = layoutHint,
                            onValueChange = { layoutHint = it },
                            placeholder = "e.g. 3, 4, 3 or max:4 or 2, 4, 2",
                            trailingIcon = {
                                if (layoutHint.isNotBlank()) {
                                    IconButton(
                                        onClick = { layoutHint = "" },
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
                                .clickable { groupBySize = !groupBySize },
                    ) {
                        Checkbox(
                            checked = groupBySize,
                            onCheckedChange = { groupBySize = it },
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
                            searchQuery.isNotBlank() ||
                            sortQuery.isNotBlank() ||
                            layoutHint.isNotBlank()
                    if (onPopulatePageItems != null || (selectedSetId != null && onPopulateFromSet != null)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (onPopulatePageItems != null) {
                                        onPopulatePageItems(
                                            page.id,
                                            selectedSetId,
                                            selectedFilterId,
                                            searchQuery.ifBlank { null },
                                            null,
                                            sortQuery.ifBlank { null },
                                            layoutHint.ifBlank { null },
                                        )
                                    } else if (selectedSetId != null && onPopulateFromSet != null) {
                                        onPopulateFromSet(page.id, selectedSetId!!)
                                    }
                                },
                                enabled = hasSourceSelection || onPopulateFromSet != null,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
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
                                                countryId = pageSet?.countryId,
                                                sectionId = pageSet?.sectionId,
                                                setId = selectedSetId,
                                                filterId = selectedFilterId,
                                                searchQuery = searchQuery.ifBlank { null },
                                                savedDatasets = savedFilters,
                                            )
                                        pickerSearchQuery = initialQuery
                                        pickerSortQuery = sortQuery
                                        showCatalogPicker = true
                                        scope.launch {
                                            pickerItems = onSearchPickerItems(initialQuery, sortQuery.ifBlank { null })
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
                                    label = "Title Top Offset (mm)",
                                    value = titleTopOffset,
                                    onValueChange = { titleTopOffset = it },
                                    placeholder = defaultTitleTopOffsetLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (titleTopOffset == defaultTitleTopOffsetLabel) {
                                                        titleTopOffset = ""
                                                    }
                                                } else {
                                                    if (titleTopOffset.isBlank()) {
                                                        titleTopOffset = defaultTitleTopOffsetLabel
                                                    }
                                                }
                                            },
                                )
                                if (titleTopOffset.isNotBlank() && titleTopOffset != defaultTitleTopOffsetLabel) {
                                    IconButton(
                                        onClick = { titleTopOffset = defaultTitleTopOffsetLabel },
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
                                    label = "Title Spacing (mm)",
                                    value = titleSpacing,
                                    onValueChange = { titleSpacing = it },
                                    placeholder = defaultTitleSpacingLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (titleSpacing == defaultTitleSpacingLabel) {
                                                        titleSpacing = ""
                                                    }
                                                } else {
                                                    if (titleSpacing.isBlank()) {
                                                        titleSpacing = defaultTitleSpacingLabel
                                                    }
                                                }
                                            },
                                )
                                if (titleSpacing.isNotBlank() && titleSpacing != defaultTitleSpacingLabel) {
                                    IconButton(
                                        onClick = { titleSpacing = defaultTitleSpacingLabel },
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
                                    label = "Subtitle Spacing (mm)",
                                    value = subtitleSpacing,
                                    onValueChange = { subtitleSpacing = it },
                                    placeholder = defaultSubtitleSpacingLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (subtitleSpacing == defaultSubtitleSpacingLabel) {
                                                        subtitleSpacing = ""
                                                    }
                                                } else {
                                                    if (subtitleSpacing.isBlank()) {
                                                        subtitleSpacing = defaultSubtitleSpacingLabel
                                                    }
                                                }
                                            },
                                )
                                if (subtitleSpacing.isNotBlank() && subtitleSpacing != defaultSubtitleSpacingLabel) {
                                    IconButton(
                                        onClick = { subtitleSpacing = defaultSubtitleSpacingLabel },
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
                                    label = "Section Title Spacing (mm)",
                                    value = sectionTitleSpacing,
                                    onValueChange = { sectionTitleSpacing = it },
                                    placeholder = defaultSectionTitleSpacingLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (sectionTitleSpacing == defaultSectionTitleSpacingLabel) {
                                                        sectionTitleSpacing = ""
                                                    }
                                                } else {
                                                    if (sectionTitleSpacing.isBlank()) {
                                                        sectionTitleSpacing = defaultSectionTitleSpacingLabel
                                                    }
                                                }
                                            },
                                )
                                if (sectionTitleSpacing.isNotBlank() && sectionTitleSpacing != defaultSectionTitleSpacingLabel) {
                                    IconButton(
                                        onClick = { sectionTitleSpacing = defaultSectionTitleSpacingLabel },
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
                                    label = "Section Intro Spacing (mm)",
                                    value = sectionIntroSpacing,
                                    onValueChange = { sectionIntroSpacing = it },
                                    placeholder = defaultSectionIntroSpacingLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (sectionIntroSpacing == defaultSectionIntroSpacingLabel) {
                                                        sectionIntroSpacing = ""
                                                    }
                                                } else {
                                                    if (sectionIntroSpacing.isBlank()) {
                                                        sectionIntroSpacing = defaultSectionIntroSpacingLabel
                                                    }
                                                }
                                            },
                                )
                                if (sectionIntroSpacing.isNotBlank() && sectionIntroSpacing != defaultSectionIntroSpacingLabel) {
                                    IconButton(
                                        onClick = { sectionIntroSpacing = defaultSectionIntroSpacingLabel },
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
                                    label = "Section Summary Spacing (mm)",
                                    value = sectionSummarySpacing,
                                    onValueChange = { sectionSummarySpacing = it },
                                    placeholder = defaultSectionSummarySpacingLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (sectionSummarySpacing == defaultSectionSummarySpacingLabel) {
                                                        sectionSummarySpacing = ""
                                                    }
                                                } else {
                                                    if (sectionSummarySpacing.isBlank()) {
                                                        sectionSummarySpacing = defaultSectionSummarySpacingLabel
                                                    }
                                                }
                                            },
                                )
                                if (sectionSummarySpacing.isNotBlank() && sectionSummarySpacing != defaultSectionSummarySpacingLabel) {
                                    IconButton(
                                        onClick = { sectionSummarySpacing = defaultSectionSummarySpacingLabel },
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
                                    label = "Footnote Bottom Offset (mm)",
                                    value = footnoteBottomOffset,
                                    onValueChange = { footnoteBottomOffset = it },
                                    placeholder = defaultFootnoteBottomOffsetLabel,
                                    suffix = "mm",
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    if (footnoteBottomOffset == defaultFootnoteBottomOffsetLabel) {
                                                        footnoteBottomOffset = ""
                                                    }
                                                } else {
                                                    if (footnoteBottomOffset.isBlank()) {
                                                        footnoteBottomOffset = defaultFootnoteBottomOffsetLabel
                                                    }
                                                }
                                            },
                                )
                                if (footnoteBottomOffset.isNotBlank() && footnoteBottomOffset != defaultFootnoteBottomOffsetLabel) {
                                    IconButton(
                                        onClick = { footnoteBottomOffset = defaultFootnoteBottomOffsetLabel },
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
                            Spacer(modifier = Modifier.weight(1f))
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
                                templates.filter { it != pageSetDefaultTemplate }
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

    if (showCatalogPicker && onSearchPickerItems != null) {
        CatalogPickerDialog(
            title = "Pick Items for Page",
            savedDatasets = savedFilters,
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
                        searchQuery.ifBlank { null },
                        pickedIds,
                        sortQuery.ifBlank { null },
                        layoutHint.ifBlank { null },
                    )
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
            initialQuery = searchQuery,
            onDismissRequest = { showSearchBuilder = false },
            onApplyQuery = { queryStr ->
                searchQuery = queryStr
                showSearchBuilder = false
            },
            fetchSuggestions = fetchSuggestions,
            fetchMatchCount = { query ->
                val effectiveQuery =
                    PageSelectionQueryHelper.buildEffectiveQuery(
                        countryId = pageSet?.countryId,
                        sectionId = pageSet?.sectionId,
                        setId = selectedSetId,
                        filterId = selectedFilterId,
                        searchQuery = query.ifBlank { null },
                        savedDatasets = savedFilters,
                    )
                if (fetchMatchCount != null && effectiveQuery.isNotBlank()) {
                    fetchMatchCount(effectiveQuery)
                } else {
                    0L
                }
            },
            showInventoryFields = false,
            savedFilters = savedFilters,
        )
    }

    if (showSortBuilder) {
        AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { showSortBuilder = false },
            onApplySort = { queryStr ->
                sortQuery = queryStr
                showSortBuilder = false
            },
        )
    }
}
