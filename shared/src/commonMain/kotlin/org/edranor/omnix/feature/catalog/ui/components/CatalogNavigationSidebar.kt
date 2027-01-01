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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionDateUtils
import org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.formatSectionStartYear
import org.edranor.omnix.ui.components.formatSectionYears
import org.edranor.omnix.ui.components.rememberDelayedTooltipState

/**
 * Navigation mode for the catalog sidebar.
 */
enum class CatalogSidebarMode {
    GEOGRAPHIC,
    THEMATIC,
}

/**
 * Hierarchical tree navigation sidebar for the catalog screen, organizing
 * catalog items by Country Group -> Country -> Section / Era, or by Theme hierarchy.
 *
 * Provides desktop-class master-detail navigation with fast tree filtering
 * and responsive collapsible layout.
 */
@Composable
fun CatalogNavigationSidebar(
    countries: List<CountryModel>,
    countryGroups: List<CountryGroupModel>,
    selectedCountryId: String?,
    selectedCountryGroupId: String?,
    selectedSectionId: String?,
    allSections: List<CatalogSectionModel>,
    totalItemsCount: Long,
    itemCountsByCountry: Map<String?, Long>,
    itemCountsBySection: Map<String, Long> = emptyMap(),
    itemCountsByCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    onSelectAll: () -> Unit,
    onSelectCountry: (CountryModel) -> Unit,
    onSelectCountryGroup: (CountryGroupModel) -> Unit,
    onSelectSection: (CountryModel?, CatalogSectionModel) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Countries / Sections",
    allItemsLabel: String = "All Items",
    onCloseSidebar: (() -> Unit)? = null,
    sidebarMode: CatalogSidebarMode = CatalogSidebarMode.GEOGRAPHIC,
    onSidebarModeChange: ((CatalogSidebarMode) -> Unit)? = null,
    themes: List<ThemeModel> = emptyList(),
    selectedThemeId: String? = null,
    thematicMetrics: Map<String, ThemeInventoryMetrics> = emptyMap(),
    onSelectTheme: ((ThemeModel?) -> Unit)? = null,
) {
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val expandedThemes = remember { mutableStateMapOf<String, Boolean>() }
    var geoFilterQuery by remember { mutableStateOf("") }
    var thematicFilterQuery by remember { mutableStateOf("") }
    val filterQuery = if (sidebarMode == CatalogSidebarMode.THEMATIC) thematicFilterQuery else geoFilterQuery
    val updateFilterQuery: (String) -> Unit = { newValue ->
        if (sidebarMode == CatalogSidebarMode.THEMATIC) {
            thematicFilterQuery = newValue
        } else {
            geoFilterQuery = newValue
        }
    }
    val trimmedFilter = filterQuery.trim()
    val isSearching = trimmedFilter.isNotBlank()
    val parsedFilter = remember(filterQuery) { parseSidebarFilterQuery(filterQuery) }

    val sectionCountsByCountry =
        remember(itemCountsByCountryAndSection) {
            itemCountsByCountryAndSection.entries
                .groupBy({ it.key.first }, { it.key.second to it.value })
                .mapValues { (_, entries) -> entries.toMap() }
        }

    // Filter countries that have items (or show all if no item counts exist yet)
    val visibleCountries =
        remember(countries, itemCountsByCountry) {
            val hasCounts = itemCountsByCountry.isNotEmpty()
            countries
                .filter { country -> !hasCounts || (itemCountsByCountry[country.id] ?: 0L) > 0L }
                .sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }

    val unassignedItemsCount = itemCountsByCountry[null] ?: 0L

    // Filter country groups that contain member countries with items
    val visibleCountryGroups =
        remember(countryGroups, visibleCountries) {
            countryGroups.filter { group ->
                val memberSet = group.memberCountryIds.toSet()
                visibleCountries.any { it.id in memberSet }
            }.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }

    val allGroupedCountryIds =
        remember(visibleCountryGroups) {
            visibleCountryGroups.flatMap { it.memberCountryIds }.toSet()
        }

    val ungroupedCountries =
        remember(visibleCountries, allGroupedCountryIds, visibleCountryGroups) {
            if (visibleCountryGroups.isEmpty()) {
                visibleCountries
            } else {
                visibleCountries.filter { it.id !in allGroupedCountryIds }
            }
        }

    val activateBestMatch = {
        if (sidebarMode == CatalogSidebarMode.THEMATIC) {
            if (trimmedFilter.equals("All Items", ignoreCase = true)) {
                onSelectTheme?.invoke(null)
            } else if (isSearching) {
                val nodes = buildVisibleThematicTree(themes, expandedThemes, trimmedFilter)
                nodes.firstOrNull()?.let { onSelectTheme?.invoke(it.theme) }
            }
        } else if (trimmedFilter.equals("All Items", ignoreCase = true) || trimmedFilter.equals(allItemsLabel, ignoreCase = true)) {
            onSelectAll()
        } else if (isSearching) {
            val matchingCountries =
                visibleCountries.filter { country ->
                    matchesCatalogCountry(
                        country = country,
                        parsedFilter = parsedFilter,
                        allSections = allSections,
                        countryGroups = countryGroups,
                        countrySectionCounts = sectionCountsByCountry[country.id].orEmpty(),
                        selectedCountryId = selectedCountryId,
                    )
                }
            val countrySectionsMap =
                matchingCountries.associate { country ->
                    val counts =
                        sectionCountsByCountry[country.id]
                            ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()
                    val effectiveSelectedSectionId = if (selectedCountryId == country.id) selectedSectionId else null
                    val countrySections =
                        sectionsForCountryBranch(
                            countryId = country.id,
                            allSections = allSections,
                            countryGroups = countryGroups,
                            countrySectionCounts = counts,
                            effectiveSelectedSectionId = effectiveSelectedSectionId,
                        )
                    val rawNodes = buildCountrySectionNodes(countrySections, counts, effectiveSelectedSectionId)
                    val countryMatchesSelf = matchesCatalogCountrySelf(country, parsedFilter.countryQuery ?: trimmedFilter)
                    val filteredNodes = filterCatalogSectionNodes(rawNodes, parsedFilter, countryMatchesSelf)
                    country.id to filteredNodes
                }
            val target = findBestSidebarNavigationTarget(matchingCountries, countrySectionsMap, parsedFilter)
            if (target != null) {
                if (target.section != null) {
                    onSelectSection(target.country, target.section)
                } else {
                    onSelectCountry(target.country)
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            // Header: Title and optional close button
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onCloseSidebar != null) {
                        TooltipIconButton(
                            text = "Collapse sidebar",
                            onClick = onCloseSidebar,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                                contentDescription = "Collapse sidebar",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (onCloseSidebar != null) {
                    TooltipIconButton(
                        text = "Collapse sidebar",
                        onClick = onCloseSidebar,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Collapse sidebar",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (onSidebarModeChange != null || themes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = sidebarMode == CatalogSidebarMode.GEOGRAPHIC,
                        onClick = { onSidebarModeChange?.invoke(CatalogSidebarMode.GEOGRAPHIC) },
                        label = { Text("Geographic", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = sidebarMode == CatalogSidebarMode.THEMATIC,
                        onClick = { onSidebarModeChange?.invoke(CatalogSidebarMode.THEMATIC) },
                        label = { Text("Thematic", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Topic,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // Quick Search / Filter Input (36.dp height)
            var isFilterFocused by remember { mutableStateOf(false) }
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .padding(horizontal = 2.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border =
                    BorderStroke(
                        width = 1.dp,
                        color =
                            if (isFilterFocused) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            },
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = TooltipAnchorPosition.Above,
                            ),
                        tooltip = {
                            PlainTooltip {
                                Text(
                                    if (sidebarMode == CatalogSidebarMode.THEMATIC) {
                                        "Filter themes by name or description"
                                    } else {
                                        "Filter by name, code, or 'Country / Section' path"
                                    },
                                )
                            }
                        },
                        state = rememberDelayedTooltipState(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = updateFilterQuery,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (filterQuery.isEmpty()) {
                                    Text(
                                        text =
                                            if (sidebarMode == CatalogSidebarMode.THEMATIC) {
                                                "Filter themes..."
                                            } else {
                                                "Filter countries / sections..."
                                            },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { activateBestMatch() }),
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onFocusChanged { isFilterFocused = it.isFocused }
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                                    ) {
                                        activateBestMatch()
                                        true
                                    } else {
                                        false
                                    }
                                },
                    )
                    if (filterQuery.isNotBlank()) {
                        IconButton(
                            onClick = { updateFilterQuery("") },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Navigation Tree List
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (sidebarMode == CatalogSidebarMode.THEMATIC) {
                    val showAllThemes =
                        !isSearching ||
                            "All Thematic Items".contains(trimmedFilter, ignoreCase = true) ||
                            "All Items".contains(trimmedFilter, ignoreCase = true)
                    if (showAllThemes) {
                        val isAllSelected = selectedThemeId == null
                        item(key = "__all_thematic_items__") {
                            CatalogTreeItemRow(
                                title = "All Thematic Items",
                                icon = Icons.Outlined.FolderOpen,
                                count = totalItemsCount,
                                isSelected = isAllSelected,
                                indentLevel = 0,
                                onClick = {
                                    onSelectTheme?.invoke(null)
                                },
                            )
                        }

                        item(key = "__thematic_divider__") {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }

                    val visibleThematicNodes = buildVisibleThematicTree(themes, expandedThemes, trimmedFilter)

                    if (visibleThematicNodes.isEmpty() && themes.isEmpty()) {
                        item(key = "__empty_themes__") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No themes created yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else if (visibleThematicNodes.isEmpty() && isSearching) {
                        item(key = "__no_theme_matches__") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "No matching themes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = { updateFilterQuery("") }) {
                                    Text(
                                        text = "Clear filter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    } else {
                        visibleThematicNodes.forEach { node ->
                            val theme = node.theme
                            val metrics = thematicMetrics[theme.id]
                            val isSelected = selectedThemeId == theme.id
                            val count = metrics?.ownedCopyCount ?: (if (theme.totalCatalogItems > 0) theme.totalCatalogItems else null)
                            val subtitle = metrics?.let { "${it.ownedDistinctItems}/${it.totalCatalogItems}" }

                            item(key = "theme_${theme.id}") {
                                CatalogTreeItemRow(
                                    title = theme.name,
                                    icon = if (node.hasChildren) Icons.Outlined.Folder else Icons.Outlined.Topic,
                                    subtitle = subtitle,
                                    count = count,
                                    isSelected = isSelected,
                                    indentLevel = node.depth,
                                    hasChildren = node.hasChildren,
                                    isExpanded = node.isExpanded,
                                    tooltip = theme.description,
                                    onToggleExpand =
                                        if (node.hasChildren) {
                                            {
                                                expandedThemes[theme.id] = !(expandedThemes[theme.id] ?: false)
                                            }
                                        } else {
                                            null
                                        },
                                    onClick = {
                                        onSelectTheme?.invoke(theme)
                                    },
                                )
                            }
                        }
                    }
                } else {
                    // Root: "All Items" (or category-scoped e.g. "All Banknotes")
                    val showAllItems =
                        !isSearching ||
                            allItemsLabel.contains(trimmedFilter, ignoreCase = true) ||
                            "All Items".contains(trimmedFilter, ignoreCase = true)
                    if (showAllItems) {
                        val isAllSelected = selectedCountryId == null && selectedCountryGroupId == null && selectedSectionId == null
                        item(key = "__all_items__") {
                            CatalogTreeItemRow(
                                title = allItemsLabel,
                                icon = Icons.Outlined.FolderOpen,
                                count = totalItemsCount,
                                isSelected = isAllSelected,
                                indentLevel = 0,
                                onClick = onSelectAll,
                            )
                        }

                        item(key = "__divider__") {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }

                    // Render Country Groups
                    visibleCountryGroups.forEach { group ->
                        val memberSet = group.memberCountryIds.toSet()
                        val groupCountries = visibleCountries.filter { it.id in memberSet }
                        val groupItemsCount = groupCountries.sumOf { itemCountsByCountry[it.id] ?: 0L }

                        val groupMatchesSelf =
                            !isSearching ||
                                (
                                    !parsedFilter.isPathQuery && (
                                        group.name.contains(trimmedFilter, ignoreCase = true) ||
                                            (group.displayName?.contains(trimmedFilter, ignoreCase = true) == true) ||
                                            (group.code?.contains(trimmedFilter, ignoreCase = true) == true)
                                    )
                                )

                        val visibleGroupCountries =
                            if (!isSearching || groupMatchesSelf) {
                                groupCountries
                            } else {
                                groupCountries.filter { country ->
                                    matchesCatalogCountry(
                                        country = country,
                                        parsedFilter = parsedFilter,
                                        allSections = allSections,
                                        countryGroups = countryGroups,
                                        countrySectionCounts = sectionCountsByCountry[country.id].orEmpty(),
                                        selectedCountryId = selectedCountryId,
                                    )
                                }
                            }

                        if (visibleGroupCountries.isNotEmpty() || groupMatchesSelf) {
                            val isGroupExpanded =
                                if (isSearching) {
                                    true
                                } else {
                                    expandedGroups[group.id] ?: (selectedCountryGroupId == group.id || (selectedCountryId != null && memberSet.contains(selectedCountryId)))
                                }

                            val isGroupSelected = selectedCountryGroupId == group.id && selectedCountryId == null && selectedSectionId == null

                            item(key = "group_${group.id}") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    CatalogTreeItemRow(
                                        title = group.displayName?.takeIf { it.isNotBlank() } ?: group.name,
                                        icon = Icons.Outlined.Language,
                                        count = groupItemsCount,
                                        isSelected = isGroupSelected,
                                        indentLevel = 0,
                                        hasChildren = visibleGroupCountries.isNotEmpty(),
                                        isExpanded = isGroupExpanded,
                                        onToggleExpand = {
                                            expandedGroups[group.id] = !isGroupExpanded
                                        },
                                        onClick = {
                                            onSelectCountryGroup(group)
                                        },
                                    )

                                    if (isGroupExpanded) {
                                        visibleGroupCountries.forEach { country ->
                                            val countryCount = itemCountsByCountry[country.id] ?: 0L
                                            val countrySectionCounts =
                                                sectionCountsByCountry[country.id]
                                                    ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()
                                            val effectiveSelectedSectionId = if (selectedCountryId == country.id) selectedSectionId else null
                                            val countrySections =
                                                sectionsForCountryBranch(
                                                    countryId = country.id,
                                                    allSections = allSections,
                                                    countryGroups = countryGroups,
                                                    countrySectionCounts = countrySectionCounts,
                                                    effectiveSelectedSectionId = effectiveSelectedSectionId,
                                                )
                                            val isCountryExpanded =
                                                if (isSearching) {
                                                    true
                                                } else {
                                                    expandedCountries[country.id] ?: (selectedCountryId == country.id)
                                                }

                                            CatalogCountryTreeBranch(
                                                country = country,
                                                countryCount = countryCount,
                                                countrySections = countrySections,
                                                itemCountsBySection = countrySectionCounts,
                                                selectedCountryId = selectedCountryId,
                                                selectedSectionId = selectedSectionId,
                                                isExpanded = isCountryExpanded,
                                                onToggleExpand = {
                                                    expandedCountries[country.id] = !isCountryExpanded
                                                },
                                                onSelectCountry = onSelectCountry,
                                                onSelectSection = onSelectSection,
                                                indentLevel = 1,
                                                filterQuery = filterQuery,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Render Ungrouped Countries
                    val visibleUngroupedCountries =
                        if (!isSearching) {
                            ungroupedCountries
                        } else {
                            ungroupedCountries.filter { country ->
                                matchesCatalogCountry(
                                    country = country,
                                    parsedFilter = parsedFilter,
                                    allSections = allSections,
                                    countryGroups = countryGroups,
                                    countrySectionCounts = sectionCountsByCountry[country.id].orEmpty(),
                                    selectedCountryId = selectedCountryId,
                                )
                            }
                        }

                    visibleUngroupedCountries.forEach { country ->
                        val countryCount = itemCountsByCountry[country.id] ?: 0L
                        val countrySectionCounts =
                            sectionCountsByCountry[country.id]
                                ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()
                        val effectiveSelectedSectionId = if (selectedCountryId == country.id) selectedSectionId else null
                        val countrySections =
                            sectionsForCountryBranch(
                                countryId = country.id,
                                allSections = allSections,
                                countryGroups = countryGroups,
                                countrySectionCounts = countrySectionCounts,
                                effectiveSelectedSectionId = effectiveSelectedSectionId,
                            )
                        val isCountryExpanded =
                            if (isSearching) {
                                true
                            } else {
                                expandedCountries[country.id] ?: (selectedCountryId == country.id)
                            }

                        item(key = "country_${country.id}") {
                            CatalogCountryTreeBranch(
                                country = country,
                                countryCount = countryCount,
                                countrySections = countrySections,
                                itemCountsBySection = countrySectionCounts,
                                selectedCountryId = selectedCountryId,
                                selectedSectionId = selectedSectionId,
                                isExpanded = isCountryExpanded,
                                onToggleExpand = {
                                    expandedCountries[country.id] = !isCountryExpanded
                                },
                                onSelectCountry = onSelectCountry,
                                onSelectSection = onSelectSection,
                                indentLevel = 0,
                                filterQuery = filterQuery,
                            )
                        }
                    }

                    // Unassigned Items Branch
                    if (unassignedItemsCount > 0L) {
                        val unassignedTitle = "Other / Universal Items"
                        val showUnassigned =
                            !isSearching || unassignedTitle.contains(trimmedFilter, ignoreCase = true)

                        if (showUnassigned) {
                            val isUniversalSelected = selectedCountryId == "" && selectedCountryGroupId == null
                            item(key = "__unassigned_items__") {
                                CatalogTreeItemRow(
                                    title = unassignedTitle,
                                    icon = Icons.Outlined.Folder,
                                    count = unassignedItemsCount,
                                    isSelected = isUniversalSelected,
                                    indentLevel = 0,
                                    onClick = { onSelectCountry(CountryModel(id = "", name = "Universal")) },
                                )
                            }
                        }
                    }

                    val hasAnyMatches =
                        showAllItems ||
                            visibleCountryGroups.isNotEmpty() ||
                            visibleUngroupedCountries.isNotEmpty() ||
                            unassignedItemsCount > 0L
                    if (isSearching && !hasAnyMatches) {
                        item(key = "__no_matches__") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "No matching countries or sections",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = { updateFilterQuery("") },
                                ) {
                                    Text(
                                        text = "Clear filter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Parsed components of a sidebar navigation search/filter query.
 */
internal data class ParsedSidebarFilter(
    val rawQuery: String,
    val isPathQuery: Boolean,
    val countryQuery: String?,
    val sectionQuery: String?,
)

private val PATH_DELIMITERS = listOf('|', '/', '>')
private val ROMAN_NUMERAL_REGEX =
    Regex("^(?=[MDCLXVI])M*(C[MD]|D?C*)(X[CL]|L?X*)(I[XV]|V?I*)$", RegexOption.IGNORE_CASE)

internal fun isRomanNumeral(word: String): Boolean {
    if (word.isBlank()) return false
    return ROMAN_NUMERAL_REGEX.matches(word)
}

internal fun extractSectionAcronym(name: String): String {
    val words = name.trim().split(Regex("[\\s_\\-]+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    return words.joinToString("") { word ->
        if (isRomanNumeral(word)) {
            word.uppercase()
        } else {
            word.first().uppercase()
        }
    }
}

internal fun parseSidebarFilterQuery(query: String): ParsedSidebarFilter {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        return ParsedSidebarFilter(rawQuery = query, isPathQuery = false, countryQuery = null, sectionQuery = null)
    }

    val delimiter = PATH_DELIMITERS.firstOrNull { trimmed.contains(it) }
    if (delimiter == null) {
        return ParsedSidebarFilter(rawQuery = query, isPathQuery = false, countryQuery = trimmed, sectionQuery = trimmed)
    }

    val left = trimmed.substringBefore(delimiter).trim()
    val right = trimmed.substringAfter(delimiter).trim()
    return ParsedSidebarFilter(
        rawQuery = query,
        isPathQuery = true,
        countryQuery = left.ifEmpty { null },
        sectionQuery = right.ifEmpty { null },
    )
}

/**
 * Checks whether the country itself (name, display name, or code) matches the filter string.
 */
internal fun matchesCatalogCountrySelf(
    country: CountryModel,
    filter: String,
): Boolean {
    val trimmed = filter.trim()
    if (trimmed.isBlank()) return true
    return country.name.contains(trimmed, ignoreCase = true) ||
        (country.displayName?.contains(trimmed, ignoreCase = true) == true) ||
        (country.code?.contains(trimmed, ignoreCase = true) == true)
}

/**
 * Checks whether a country or any of its sections match the filter query.
 */
internal fun matchesCatalogCountry(
    country: CountryModel,
    filter: String,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
    countrySectionCounts: Map<String, Long> = emptyMap(),
    selectedCountryId: String? = null,
): Boolean {
    val parsed = parseSidebarFilterQuery(filter)
    return matchesCatalogCountry(country, parsed, allSections, countryGroups, countrySectionCounts, selectedCountryId)
}

private fun sectionsForCountryBranch(
    countryId: String,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel>,
    countrySectionCounts: Map<String, Long>,
    effectiveSelectedSectionId: String?,
): List<CatalogSectionModel> =
    allSections
        .filter { sec ->
            sec.appliesToCountry(countryId, countryGroups) ||
                (countrySectionCounts[sec.id] ?: 0L) > 0L ||
                sec.id == effectiveSelectedSectionId
        }
        .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))

internal fun matchesCatalogCountry(
    country: CountryModel,
    parsedFilter: ParsedSidebarFilter,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
    countrySectionCounts: Map<String, Long> = emptyMap(),
    selectedCountryId: String? = null,
): Boolean {
    if (!parsedFilter.isPathQuery) {
        val query = parsedFilter.rawQuery.trim()
        if (query.isBlank()) return true
        if (matchesCatalogCountrySelf(country, query)) return true
        val cSections =
            allSections.filter { sec ->
                sec.appliesToCountry(country.id, countryGroups) || (countrySectionCounts[sec.id] ?: 0L) > 0L
            }
        return cSections.any { sec ->
            val count = countrySectionCounts[sec.id] ?: 0L
            if (countrySectionCounts.isNotEmpty() && count == 0L && sec.countryId.isNullOrBlank()) {
                false
            } else {
                matchesCatalogSection(sec, query)
            }
        }
    }

    val cQuery = parsedFilter.countryQuery
    val sQuery = parsedFilter.sectionQuery

    if (cQuery != null) {
        if (!matchesCatalogCountrySelf(country, cQuery)) return false
    } else {
        if (selectedCountryId != null && country.id != selectedCountryId) {
            return false
        }
    }

    if (sQuery == null) {
        return true
    }

    val cSections =
        allSections.filter { sec ->
            sec.appliesToCountry(country.id, countryGroups) || (countrySectionCounts[sec.id] ?: 0L) > 0L
        }
    return cSections.any { sec ->
        val count = countrySectionCounts[sec.id] ?: 0L
        if (countrySectionCounts.isNotEmpty() && count == 0L && sec.countryId.isNullOrBlank()) {
            false
        } else {
            matchesCatalogSection(sec, sQuery)
        }
    }
}

/**
 * Hierarchy node representing a parent catalog section and its nested sub-sections.
 */
internal data class SectionHierarchyNode(
    val section: CatalogSectionModel,
    val children: List<CatalogSectionModel>,
    val totalCount: Long,
)

/**
 * Checks whether a catalog section matches the filter query by title, years, code, id, or acronym.
 */
internal fun matchesCatalogSection(
    sec: CatalogSectionModel,
    filterQuery: String,
): Boolean {
    val trimmed = filterQuery.trim()
    if (trimmed.isBlank()) return true
    val title = sec.displayName?.takeIf { it.isNotBlank() } ?: sec.name
    val years = formatSectionYears(sec)
    if (title.contains(trimmed, ignoreCase = true) || years.contains(trimmed, ignoreCase = true)) return true
    if (sec.code?.contains(trimmed, ignoreCase = true) == true) return true
    if (sec.id.contains(trimmed, ignoreCase = true)) return true

    val nameAcronym = extractSectionAcronym(sec.name)
    if (nameAcronym.isNotEmpty() && nameAcronym.contains(trimmed, ignoreCase = true)) return true

    val displayName = sec.displayName
    if (displayName != null) {
        val dispAcronym = extractSectionAcronym(displayName)
        if (dispAcronym.isNotEmpty() && dispAcronym.contains(trimmed, ignoreCase = true)) return true
    }

    return false
}

/**
 * Filters section hierarchy nodes.
 */
internal fun filterCatalogSectionNodes(
    sectionNodes: List<SectionHierarchyNode>,
    filterQuery: String,
    countryMatchesSelf: Boolean,
): List<SectionHierarchyNode> {
    val parsed = parseSidebarFilterQuery(filterQuery)
    return filterCatalogSectionNodes(sectionNodes, parsed, countryMatchesSelf)
}

internal fun filterCatalogSectionNodes(
    sectionNodes: List<SectionHierarchyNode>,
    parsedFilter: ParsedSidebarFilter,
    countryMatchesSelf: Boolean,
): List<SectionHierarchyNode> {
    if (!parsedFilter.isPathQuery) {
        val query = parsedFilter.rawQuery.trim()
        if (query.isBlank() || countryMatchesSelf) return sectionNodes
        return sectionNodes.mapNotNull { node ->
            val rootMatches = matchesCatalogSection(node.section, query)
            val matchingChildren = node.children.filter { matchesCatalogSection(it, query) }
            if (rootMatches || matchingChildren.isNotEmpty()) {
                node.copy(
                    children = if (rootMatches) node.children else matchingChildren,
                )
            } else {
                null
            }
        }
    }

    val sQuery = parsedFilter.sectionQuery
    if (sQuery.isNullOrBlank()) {
        return sectionNodes
    }

    return sectionNodes.mapNotNull { node ->
        val rootMatches = matchesCatalogSection(node.section, sQuery)
        val matchingChildren = node.children.filter { matchesCatalogSection(it, sQuery) }
        if (rootMatches || matchingChildren.isNotEmpty()) {
            node.copy(
                children = if (rootMatches) node.children else matchingChildren,
            )
        } else {
            null
        }
    }
}

/**
 * Builds the hierarchical section nodes for a country (root sections with nested sub-sections).
 */
internal fun buildCountrySectionNodes(
    countrySections: List<CatalogSectionModel>,
    itemCountsBySection: Map<String, Long>,
    selectedSectionId: String?,
): List<SectionHierarchyNode> {
    val roots =
        countrySections
            .filter { it.parentSectionId.isNullOrBlank() }
            .sortedWith(SectionDateUtils.SECTION_COMPARATOR)
    val childrenByParent =
        countrySections
            .filter { !it.parentSectionId.isNullOrBlank() }
            .groupBy { it.parentSectionId!! }
    val rootIds = roots.map { it.id }.toSet()
    val orphans =
        countrySections
            .filter { !it.parentSectionId.isNullOrBlank() && it.parentSectionId !in rootIds }
            .sortedWith(SectionDateUtils.SECTION_COMPARATOR)

    return (roots + orphans).mapNotNull { root ->
        val directCount = itemCountsBySection[root.id] ?: 0L
        val allChildren =
            childrenByParent[root.id]
                ?.sortedWith(SectionDateUtils.SECTION_COMPARATOR)
                .orEmpty()
        val children =
            allChildren.filter { child ->
                (itemCountsBySection[child.id] ?: 0L) > 0L || child.id == selectedSectionId
            }
        val childrenCount = allChildren.sumOf { itemCountsBySection[it.id] ?: 0L }
        val totalCount = directCount + childrenCount

        val isRootSelected = root.id == selectedSectionId
        val hasSelectedChild = allChildren.any { it.id == selectedSectionId }

        if (totalCount > 0L || isRootSelected || hasSelectedChild) {
            SectionHierarchyNode(
                section = root,
                children = children,
                totalCount = totalCount,
            )
        } else {
            null
        }
    }
}

internal data class TreeNavigationTarget(
    val country: CountryModel,
    val section: CatalogSectionModel?,
)

private fun collectVisibleCountrySections(
    visibleCountries: List<CountryModel>,
    countrySectionsMap: Map<String, List<SectionHierarchyNode>>,
): List<Pair<CountryModel, CatalogSectionModel>> {
    val result = mutableListOf<Pair<CountryModel, CatalogSectionModel>>()
    for (country in visibleCountries) {
        val nodes = countrySectionsMap[country.id].orEmpty()
        for (node in nodes) {
            result.add(country to node.section)
            for (child in node.children) {
                result.add(country to child)
            }
        }
    }
    return result
}

/**
 * Finds the best matching navigation target in the tree when Enter is pressed in the filter input.
 */
internal fun findBestSidebarNavigationTarget(
    visibleCountries: List<CountryModel>,
    countrySectionsMap: Map<String, List<SectionHierarchyNode>>,
    parsedFilter: ParsedSidebarFilter,
): TreeNavigationTarget? {
    if (visibleCountries.isEmpty()) return null

    val trimmedRaw = parsedFilter.rawQuery.trim()

    // If user searched a plain country query (e.g. "Great Britain" or "GB"), prioritize selecting the country
    if (!parsedFilter.isPathQuery && trimmedRaw.isNotBlank()) {
        val exactCountryMatch =
            visibleCountries.firstOrNull { country ->
                country.name.equals(trimmedRaw, ignoreCase = true) ||
                    country.displayName?.equals(trimmedRaw, ignoreCase = true) == true ||
                    country.code?.equals(trimmedRaw, ignoreCase = true) == true
            }
        if (exactCountryMatch != null) {
            return TreeNavigationTarget(exactCountryMatch, null)
        }
    }

    val sectionQuery = if (parsedFilter.isPathQuery) parsedFilter.sectionQuery else trimmedRaw.takeIf { it.isNotBlank() }

    // If there is a section query, look for matching sections
    if (!sectionQuery.isNullOrBlank()) {
        val allVisibleSections = collectVisibleCountrySections(visibleCountries, countrySectionsMap)
        if (allVisibleSections.isNotEmpty()) {
            // 1. Try exact match on code, acronym, or title
            val exactMatch =
                allVisibleSections.firstOrNull { (_, sec) ->
                    val displayName = sec.displayName
                    sec.code?.equals(sectionQuery, ignoreCase = true) == true ||
                        extractSectionAcronym(sec.name).equals(sectionQuery, ignoreCase = true) ||
                        (displayName != null && extractSectionAcronym(displayName).equals(sectionQuery, ignoreCase = true)) ||
                        sec.name.equals(sectionQuery, ignoreCase = true) ||
                        (displayName?.equals(sectionQuery, ignoreCase = true) == true)
                }
            if (exactMatch != null) {
                return TreeNavigationTarget(exactMatch.first, exactMatch.second)
            }

            // 2. Try partial match on section (preferring sections that directly match)
            val partialMatch =
                allVisibleSections.firstOrNull { (_, sec) ->
                    matchesCatalogSection(sec, sectionQuery)
                }
            if (partialMatch != null) {
                return TreeNavigationTarget(partialMatch.first, partialMatch.second)
            }

            // 3. Return first visible section
            return TreeNavigationTarget(allVisibleSections.first().first, allVisibleSections.first().second)
        }
    }

    // Default: target the first visible country
    val country = visibleCountries.first()
    return TreeNavigationTarget(country, null)
}

/**
 * Sub-branch of the tree rendering a Country and its nested Catalog Sections.
 */
@Composable
private fun CatalogCountryTreeBranch(
    country: CountryModel,
    countryCount: Long,
    countrySections: List<CatalogSectionModel>,
    itemCountsBySection: Map<String, Long>,
    selectedCountryId: String?,
    selectedSectionId: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectCountry: (CountryModel) -> Unit,
    onSelectSection: (CountryModel, CatalogSectionModel) -> Unit,
    indentLevel: Int,
    filterQuery: String,
) {
    val trimmedFilter = filterQuery.trim()
    val isSearching = trimmedFilter.isNotBlank()
    val parsedFilter = remember(filterQuery) { parseSidebarFilterQuery(filterQuery) }
    val countryMatches = matchesCatalogCountrySelf(country, parsedFilter.countryQuery ?: trimmedFilter)
    val isCountrySelected = selectedCountryId == country.id && selectedSectionId == null
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }

    // Build hierarchical tree nodes: root sections with their child sub-sections
    val effectiveSelectedSectionId = if (selectedCountryId == country.id) selectedSectionId else null
    val sectionNodes =
        remember(countrySections, itemCountsBySection, effectiveSelectedSectionId) {
            buildCountrySectionNodes(countrySections, itemCountsBySection, effectiveSelectedSectionId)
        }

    val visibleNodes =
        remember(sectionNodes, parsedFilter, countryMatches) {
            filterCatalogSectionNodes(sectionNodes, parsedFilter, countryMatches)
        }

    val hasChildren = visibleNodes.isNotEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        CatalogTreeItemRow(
            title = country.displayName?.takeIf { it.isNotBlank() } ?: country.name,
            icon = Icons.Outlined.Public,
            count = countryCount,
            isSelected = isCountrySelected,
            indentLevel = indentLevel,
            hasChildren = hasChildren,
            isExpanded = isExpanded,
            onToggleExpand = onToggleExpand,
            onClick = { onSelectCountry(country) },
        )

        if (isExpanded && hasChildren) {
            visibleNodes.forEach { node ->
                val rootSection = node.section
                val hasSubSections = node.children.isNotEmpty()
                val hasSelectedChild =
                    selectedCountryId == country.id && node.children.any { it.id == selectedSectionId }
                val isNodeExpanded =
                    if (isSearching || hasSelectedChild) {
                        true
                    } else {
                        expandedSections[rootSection.id] ?: true
                    }

                val isRootSelected = selectedCountryId == country.id && selectedSectionId == rootSection.id
                val rootYears = formatSectionYears(rootSection)
                val rootStartYear = formatSectionStartYear(rootSection)
                val rootTitle = rootSection.displayName?.takeIf { it.isNotBlank() } ?: rootSection.name
                val rootTooltip = if (rootYears.isNotBlank()) "$rootTitle: $rootYears" else rootTitle

                CatalogTreeItemRow(
                    title = rootTitle,
                    subtitle = rootStartYear?.let { "($it)" },
                    tooltip = rootTooltip,
                    icon = if (hasSubSections && isNodeExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                    count = node.totalCount,
                    isSelected = isRootSelected,
                    indentLevel = indentLevel + 1,
                    hasChildren = hasSubSections,
                    isExpanded = isNodeExpanded,
                    onToggleExpand =
                        if (hasSubSections) {
                            { expandedSections[rootSection.id] = !isNodeExpanded }
                        } else {
                            null
                        },
                    onClick = { onSelectSection(country, rootSection) },
                )

                if (isNodeExpanded && hasSubSections) {
                    node.children.forEach { child ->
                        val childCount = itemCountsBySection[child.id] ?: 0L
                        val isChildSelected = selectedCountryId == country.id && selectedSectionId == child.id
                        val childYears = formatSectionYears(child)
                        val childStartYear = formatSectionStartYear(child)
                        val childTitle = child.displayName?.takeIf { it.isNotBlank() } ?: child.name
                        val childTooltip = if (childYears.isNotBlank()) "$childTitle: $childYears" else childTitle

                        CatalogTreeItemRow(
                            title = childTitle,
                            subtitle = childStartYear?.let { "($it)" },
                            tooltip = childTooltip,
                            icon = Icons.Outlined.Folder,
                            count = childCount,
                            isSelected = isChildSelected,
                            indentLevel = indentLevel + 2,
                            hasChildren = false,
                            isExpanded = false,
                            onClick = { onSelectSection(country, child) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable row item for tree navigation nodes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogTreeItemRow(
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    count: Long? = null,
    isSelected: Boolean,
    indentLevel: Int = 0,
    hasChildren: Boolean = false,
    isExpanded: Boolean = false,
    tooltip: String? = null,
    onToggleExpand: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val indentPadding = (indentLevel * 14).dp
    val backgroundColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(6.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = indentPadding)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Active selection indicator bar
                if (isSelected) {
                    Box(
                        modifier =
                            Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(MaterialTheme.colorScheme.primary),
                    )
                } else {
                    Spacer(Modifier.width(3.dp))
                }

                if (hasChildren && onToggleExpand != null) {
                    Box(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .clickable(onClick = onToggleExpand),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            modifier = Modifier.size(16.dp),
                            tint = contentColor.copy(alpha = 0.7f),
                        )
                    }
                } else {
                    Spacer(Modifier.width(20.dp))
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.8f),
                )

                val titleComposable = @Composable {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (isSelected) {
                                        contentColor.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (!tooltip.isNullOrBlank()) {
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = TooltipAnchorPosition.Above,
                            ),
                        tooltip = { PlainTooltip { Text(tooltip) } },
                        state = rememberDelayedTooltipState(),
                    ) {
                        titleComposable()
                    }
                } else {
                    titleComposable()
                }
            }

            if (count != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                    modifier = Modifier.padding(start = 6.dp),
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Node in the flattened thematic navigation tree.
 */
data class ThematicTreeNode(
    val theme: ThemeModel,
    val depth: Int,
    val hasChildren: Boolean,
    val isExpanded: Boolean,
)

/**
 * Builds a flattened, hierarchical list of visible thematic tree nodes respecting
 * expansion state and optional name/description search filtering.
 */
@Suppress("NestedBlockDepth")
fun buildVisibleThematicTree(
    themes: List<ThemeModel>,
    expandedThemes: Map<String, Boolean>,
    filter: String,
): List<ThematicTreeNode> {
    val trimmed = filter.trim()
    val byParent = themes.groupBy { it.parentThemeId }
    val themesById = themes.associateBy { it.id }

    if (trimmed.isNotEmpty()) {
        val matchingIds =
            themes.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    (it.description?.contains(trimmed, ignoreCase = true) == true)
            }.map { it.id }.toSet()

        val visibleIds = mutableSetOf<String>()
        matchingIds.forEach { id ->
            var curr: ThemeModel? = themesById[id]
            while (curr != null) {
                visibleIds.add(curr.id)
                curr = curr.parentThemeId?.let { themesById[it] }
            }
        }

        val result = mutableListOf<ThematicTreeNode>()

        fun collect(
            parentId: String?,
            depth: Int,
        ) {
            val children =
                byParent[parentId].orEmpty().filter { it.id in visibleIds }
                    .sortedBy { it.name.lowercase() }
            for (child in children) {
                val hasChildren = byParent[child.id].orEmpty().any { it.id in visibleIds }
                result.add(
                    ThematicTreeNode(
                        theme = child,
                        depth = depth,
                        hasChildren = hasChildren,
                        isExpanded = true,
                    ),
                )
                collect(child.id, depth + 1)
            }
        }
        collect(null, 0)
        return result
    } else {
        val result = mutableListOf<ThematicTreeNode>()

        fun collect(
            parentId: String?,
            depth: Int,
        ) {
            val children = byParent[parentId].orEmpty().sortedBy { it.name.lowercase() }
            for (child in children) {
                val hasChildren = byParent[child.id].orEmpty().isNotEmpty()
                val isExpanded = expandedThemes[child.id] ?: false
                result.add(
                    ThematicTreeNode(
                        theme = child,
                        depth = depth,
                        hasChildren = hasChildren,
                        isExpanded = isExpanded,
                    ),
                )
                if (hasChildren && isExpanded) {
                    collect(child.id, depth + 1)
                }
            }
        }
        collect(null, 0)
        return result
    }
}
