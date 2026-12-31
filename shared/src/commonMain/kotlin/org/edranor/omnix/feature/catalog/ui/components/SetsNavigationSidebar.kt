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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.formatSectionStartYear
import org.edranor.omnix.ui.components.formatSectionYears
import org.edranor.omnix.ui.components.rememberDelayedTooltipState

/**
 * Hierarchical tree sidebar navigation for collectible sets, organizing
 * sets by Country Group -> Country -> Catalog Section / Era -> Sets.
 *
 * Designed to provide a desktop-class and iPad-ergonomic master-detail navigation
 * with quick search and collapsible hierarchy.
 */
@Composable
fun SetsNavigationSidebar(
    countries: List<CountryModel>,
    countryGroups: List<CountryGroupModel>,
    selectedCountryId: String?,
    selectedCountryGroupId: String?,
    selectedSectionId: String?,
    allSets: List<SetCompletenessResult>,
    allSections: List<CatalogSectionModel>,
    onSelectAll: () -> Unit,
    onSelectCountry: (CountryModel) -> Unit,
    onSelectCountryGroup: (CountryGroupModel) -> Unit,
    onSelectSection: (CountryModel?, CatalogSectionModel) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    sectionResolutionEngine: SectionResolutionEngine = remember { SectionResolutionEngine() },
) {
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var filterQuery by remember { mutableStateOf("") }
    val trimmedFilter = filterQuery.trim()
    val isSearching = trimmedFilter.isNotBlank()

    // Group all sets by country
    val setsByCountryId =
        remember(allSets, allSections, countryGroups) {
            val map = mutableMapOf<String?, MutableList<SetCompletenessResult>>()
            for (result in allSets) {
                val directCountryId = result.set.countryId
                if (directCountryId != null) {
                    map.getOrPut(directCountryId) { mutableListOf() }.add(result)
                } else {
                    val resolvedSection = sectionResolutionEngine.resolveSectionForSet(result.set, allSections, countryGroups)
                    val sectionCountryId = resolvedSection?.countryId
                    map.getOrPut(sectionCountryId) { mutableListOf() }.add(result)
                }
            }
            map
        }

    // Filter countries that have sets
    val visibleCountries =
        remember(countries, setsByCountryId) {
            countries
                .filter { country -> (setsByCountryId[country.id]?.size ?: 0) > 0 }
                .sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }

    // Sets without any assigned country
    val unassignedCountrySets =
        remember(setsByCountryId) {
            setsByCountryId[null] ?: emptyList()
        }

    // Filter country groups that contain member countries with sets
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

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            // First item: Back to Catalog / Inventory
            if (onBack != null) {
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = {
                        Text(
                            text = backLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    selected = false,
                    onClick = onBack,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    colors =
                        NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }

            // Compact Quick Filter Input (34dp height)
            Surface(
                modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 2.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (filterQuery.isEmpty()) {
                            Text(
                                text = "Filter sets...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                        BasicTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (filterQuery.isNotBlank()) {
                        IconButton(
                            onClick = { filterQuery = "" },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Clear filter",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Navigation Tree List
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Root: "All Sets"
                val showAllSets = !isSearching || "All Sets".contains(trimmedFilter, ignoreCase = true)
                if (showAllSets) {
                    val isAllSelected = selectedCountryId == null && selectedCountryGroupId == null && selectedSectionId == null
                    item(key = "__all_sets__") {
                        TreeItemRow(
                            title = "All Sets",
                            icon = Icons.Outlined.FolderOpen,
                            count = allSets.size,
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
                    val groupSetsCount = groupCountries.sumOf { setsByCountryId[it.id]?.size ?: 0 }

                    val groupMatchesSelf =
                        !isSearching ||
                            group.name.contains(trimmedFilter, ignoreCase = true) ||
                            (group.displayName?.contains(trimmedFilter, ignoreCase = true) == true) ||
                            (group.code?.contains(trimmedFilter, ignoreCase = true) == true)

                    val visibleGroupCountries =
                        if (!isSearching || groupMatchesSelf) {
                            groupCountries
                        } else {
                            groupCountries.filter { country ->
                                val referencedIds =
                                    setsByCountryId[country.id]
                                        ?.mapNotNull { res ->
                                            res.set.sectionId
                                                ?: sectionResolutionEngine.resolveSectionForSet(res.set, allSections, countryGroups)?.id
                                        }
                                        ?.toSet()
                                        .orEmpty()
                                matchesCountry(country, trimmedFilter, allSections, countryGroups, referencedIds)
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
                                TreeItemRow(
                                    title = group.displayName?.takeIf { it.isNotBlank() } ?: group.name,
                                    icon = Icons.Outlined.Language,
                                    count = groupSetsCount,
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
                                        val countrySets = setsByCountryId[country.id] ?: emptyList()
                                        val countrySections =
                                            sectionsForSetsCountryBranch(
                                                countryId = country.id,
                                                countrySets = countrySets,
                                                allSections = allSections,
                                                countryGroups = countryGroups,
                                                sectionResolutionEngine = sectionResolutionEngine,
                                            )
                                        val isCountryExpanded =
                                            if (isSearching) {
                                                true
                                            } else {
                                                expandedCountries[country.id] ?: (selectedCountryId == country.id)
                                            }

                                        CountryTreeBranch(
                                            country = country,
                                            countrySets = countrySets,
                                            countrySections = countrySections,
                                            selectedCountryId = selectedCountryId,
                                            selectedSectionId = selectedSectionId,
                                            isExpanded = isCountryExpanded,
                                            onToggleExpand = {
                                                expandedCountries[country.id] = !isCountryExpanded
                                            },
                                            onSelectCountry = onSelectCountry,
                                            onSelectSection = onSelectSection,
                                            sectionResolutionEngine = sectionResolutionEngine,
                                            allSections = allSections,
                                            countryGroups = countryGroups,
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
                            val referencedIds =
                                setsByCountryId[country.id]
                                    ?.mapNotNull { res ->
                                        res.set.sectionId
                                            ?: sectionResolutionEngine.resolveSectionForSet(res.set, allSections, countryGroups)?.id
                                    }
                                    ?.toSet()
                                    .orEmpty()
                            matchesCountry(country, trimmedFilter, allSections, countryGroups, referencedIds)
                        }
                    }

                visibleUngroupedCountries.forEach { country ->
                    val countrySets = setsByCountryId[country.id] ?: emptyList()
                    val countrySections =
                        sectionsForSetsCountryBranch(
                            countryId = country.id,
                            countrySets = countrySets,
                            allSections = allSections,
                            countryGroups = countryGroups,
                            sectionResolutionEngine = sectionResolutionEngine,
                        )
                    val isCountryExpanded =
                        if (isSearching) {
                            true
                        } else {
                            expandedCountries[country.id] ?: (selectedCountryId == country.id)
                        }

                    item(key = "country_${country.id}") {
                        CountryTreeBranch(
                            country = country,
                            countrySets = countrySets,
                            countrySections = countrySections,
                            selectedCountryId = selectedCountryId,
                            selectedSectionId = selectedSectionId,
                            isExpanded = isCountryExpanded,
                            onToggleExpand = {
                                expandedCountries[country.id] = !isCountryExpanded
                            },
                            onSelectCountry = onSelectCountry,
                            onSelectSection = onSelectSection,
                            sectionResolutionEngine = sectionResolutionEngine,
                            allSections = allSections,
                            countryGroups = countryGroups,
                            indentLevel = 0,
                            filterQuery = filterQuery,
                        )
                    }
                }

                // Unassigned Country Sets
                val unassignedTitle = "Other / Universal Sets"
                val showUnassigned =
                    unassignedCountrySets.isNotEmpty() &&
                        (!isSearching || unassignedTitle.contains(trimmedFilter, ignoreCase = true))

                if (showUnassigned) {
                    val isUniversalSelected = selectedCountryId == SetsViewModel.UNIVERSAL_COUNTRY_ID
                    item(key = "__unassigned_country__") {
                        TreeItemRow(
                            title = unassignedTitle,
                            icon = Icons.Outlined.Folder,
                            count = unassignedCountrySets.size,
                            isSelected = isUniversalSelected,
                            indentLevel = 0,
                            onClick = { onSelectCountry(SetsViewModel.UniversalCountry) },
                        )
                    }
                }

                val hasAnyMatches =
                    showAllSets ||
                        visibleCountryGroups.isNotEmpty() ||
                        visibleUngroupedCountries.isNotEmpty() ||
                        showUnassigned
                if (isSearching && !hasAnyMatches) {
                    item(key = "__no_matches__") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No matching items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sectionsForSetsCountryBranch(
    countryId: String,
    countrySets: List<SetCompletenessResult>,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel>,
    sectionResolutionEngine: SectionResolutionEngine,
): List<CatalogSectionModel> {
    val referencedSectionIds =
        countrySets.mapNotNull { res ->
            res.set.sectionId ?: sectionResolutionEngine.resolveSectionForSet(res.set, allSections, countryGroups)?.id
        }.toSet()
    return allSections
        .filter { sec -> sec.appliesToCountry(countryId, countryGroups) || sec.id in referencedSectionIds }
        .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))
}

/**
 * Checks whether a country or any of its sections match the filter string.
 */
private fun matchesCountry(
    country: CountryModel,
    filter: String,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
    referencedSectionIds: Set<String> = emptySet(),
): Boolean {
    if (filter.isBlank()) return true
    if (country.name.contains(filter, ignoreCase = true)) return true
    if (country.displayName?.contains(filter, ignoreCase = true) == true) return true
    if (country.code?.contains(filter, ignoreCase = true) == true) return true
    val cSections =
        allSections.filter { sec ->
            sec.appliesToCountry(country.id, countryGroups) || sec.id in referencedSectionIds
        }
    return cSections.any { sec ->
        val title = sec.displayName?.takeIf { it.isNotBlank() } ?: sec.name
        val years = formatSectionYears(sec)
        title.contains(filter, ignoreCase = true) || years.contains(filter, ignoreCase = true)
    }
}

/**
 * Hierarchy node representing a parent catalog section and its nested sub-sections with sets.
 */
private data class SetsSectionNode(
    val section: CatalogSectionModel,
    val directSets: List<SetCompletenessResult>,
    val children: List<Pair<CatalogSectionModel, List<SetCompletenessResult>>>,
    val totalSetsCount: Int,
)

/**
 * Branch representing a single country and its nested sections.
 */
@Composable
private fun CountryTreeBranch(
    country: CountryModel,
    countrySets: List<SetCompletenessResult>,
    countrySections: List<CatalogSectionModel>,
    selectedCountryId: String?,
    selectedSectionId: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectCountry: (CountryModel) -> Unit,
    onSelectSection: (CountryModel?, CatalogSectionModel) -> Unit,
    sectionResolutionEngine: SectionResolutionEngine,
    allSections: List<CatalogSectionModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
    indentLevel: Int,
    filterQuery: String,
    modifier: Modifier = Modifier,
) {
    val trimmedFilter = filterQuery.trim()
    val isSearching = trimmedFilter.isNotBlank()

    val countryTitle = country.displayName?.takeIf { it.isNotBlank() } ?: country.name
    val countryMatchesSelf =
        !isSearching ||
            country.name.contains(trimmedFilter, ignoreCase = true) ||
            (country.displayName?.contains(trimmedFilter, ignoreCase = true) == true) ||
            (country.code?.contains(trimmedFilter, ignoreCase = true) == true)

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }

    // Sections for this country that have sets
    val sectionsWithSets =
        remember(countrySections, countrySets, allSections, countryGroups) {
            countrySections.mapNotNull { section ->
                val sectionSets =
                    countrySets.filter { result ->
                        val resolved = sectionResolutionEngine.resolveSectionForSet(result.set, allSections, countryGroups)
                        resolved?.id == section.id || result.set.sectionId == section.id
                    }
                if (sectionSets.isNotEmpty()) section to sectionSets else null
            }
        }

    val sectionsMap = remember(sectionsWithSets) { sectionsWithSets.toMap() }

    val sectionNodes =
        remember(countrySections, sectionsMap) {
            val roots =
                countrySections
                    .filter { it.parentSectionId.isNullOrBlank() }
                    .sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)
            val childrenByParent =
                countrySections
                    .filter { !it.parentSectionId.isNullOrBlank() }
                    .groupBy { it.parentSectionId!! }
            val rootIds = roots.map { it.id }.toSet()
            val orphans =
                countrySections
                    .filter { !it.parentSectionId.isNullOrBlank() && it.parentSectionId !in rootIds }
                    .sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)

            (roots + orphans).mapNotNull { root ->
                val rootSets = sectionsMap[root] ?: emptyList()
                val children =
                    childrenByParent[root.id]
                        ?.sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)
                        .orEmpty()
                val childrenWithSets =
                    children.mapNotNull { child ->
                        val childSets = sectionsMap[child] ?: emptyList()
                        if (childSets.isNotEmpty()) child to childSets else null
                    }
                val totalCount = (rootSets + childrenWithSets.flatMap { it.second }).distinctBy { it.set.id }.size
                if (totalCount > 0) {
                    SetsSectionNode(
                        section = root,
                        directSets = rootSets,
                        children = childrenWithSets,
                        totalSetsCount = totalCount,
                    )
                } else {
                    null
                }
            }
        }

    val visibleNodes =
        remember(sectionNodes, trimmedFilter, countryMatchesSelf) {
            if (!isSearching || countryMatchesSelf) {
                sectionNodes
            } else {
                sectionNodes.mapNotNull { node ->
                    val rootTitle = node.section.displayName?.takeIf { it.isNotBlank() } ?: node.section.name
                    val rootYears = formatSectionYears(node.section)
                    val rootMatches = rootTitle.contains(trimmedFilter, ignoreCase = true) || rootYears.contains(trimmedFilter, ignoreCase = true)
                    val matchingChildren =
                        node.children.filter { (child, _) ->
                            val childTitle = child.displayName?.takeIf { it.isNotBlank() } ?: child.name
                            val childYears = formatSectionYears(child)
                            childTitle.contains(trimmedFilter, ignoreCase = true) || childYears.contains(trimmedFilter, ignoreCase = true)
                        }
                    if (rootMatches || matchingChildren.isNotEmpty()) {
                        node.copy(
                            children = if (rootMatches) node.children else matchingChildren,
                        )
                    } else {
                        null
                    }
                }
            }
        }

    // Unassigned section within country
    val unassignedSets =
        remember(countrySets, allSections, countryGroups) {
            countrySets.filter { result ->
                val resolved = sectionResolutionEngine.resolveSectionForSet(result.set, allSections, countryGroups)
                resolved == null && result.set.sectionId == null
            }
        }
    val showUnassigned =
        unassignedSets.isNotEmpty() &&
            (!isSearching || countryMatchesSelf || "Other Sets".contains(trimmedFilter, ignoreCase = true))

    val hasChildren = visibleNodes.isNotEmpty() || showUnassigned
    val isCountrySelected = selectedCountryId == country.id && selectedSectionId == null

    Column(modifier = modifier.fillMaxWidth()) {
        TreeItemRow(
            title = countryTitle,
            icon = Icons.Outlined.Public,
            count = countrySets.size,
            isSelected = isCountrySelected,
            indentLevel = indentLevel,
            hasChildren = hasChildren,
            isExpanded = isExpanded,
            onToggleExpand = onToggleExpand,
            onClick = { onSelectCountry(country) },
        )

        // If expanded, show sections that have sets
        if (isExpanded) {
            visibleNodes.forEach { node ->
                val rootSection = node.section
                val hasSubSections = node.children.isNotEmpty()
                val hasSelectedChild =
                    selectedCountryId == country.id && node.children.any { (child, _) -> child.id == selectedSectionId }
                val isNodeExpanded =
                    if (isSearching || hasSelectedChild) {
                        true
                    } else {
                        expandedSections[rootSection.id] ?: true
                    }

                val isSectionSelected = selectedCountryId == country.id && selectedSectionId == rootSection.id
                val years = formatSectionYears(rootSection)
                val startYear = formatSectionStartYear(rootSection)
                val sectionTitle = rootSection.displayName?.takeIf { it.isNotBlank() } ?: rootSection.name
                val fullSectionTitle = if (!startYear.isNullOrBlank()) "$sectionTitle ($startYear)" else sectionTitle
                val sectionTooltip = if (years.isNotBlank()) "$sectionTitle: $years" else sectionTitle

                TreeItemRow(
                    title = fullSectionTitle,
                    tooltip = sectionTooltip,
                    icon = if (hasSubSections && isNodeExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                    count = node.totalSetsCount,
                    isSelected = isSectionSelected,
                    indentLevel = indentLevel + 1,
                    hasChildren = hasSubSections,
                    isExpanded = isNodeExpanded,
                    onToggleExpand =
                        if (hasSubSections) {
                            { expandedSections[rootSection.id] = !isNodeExpanded }
                        } else {
                            null
                        },
                    onClick = {
                        onSelectSection(country, rootSection)
                    },
                )

                if (isNodeExpanded && hasSubSections) {
                    node.children.forEach { (child, childSets) ->
                        val isChildSelected = selectedCountryId == country.id && selectedSectionId == child.id
                        val childYears = formatSectionYears(child)
                        val childStartYear = formatSectionStartYear(child)
                        val childTitle = child.displayName?.takeIf { it.isNotBlank() } ?: child.name
                        val fullChildTitle = if (!childStartYear.isNullOrBlank()) "↳ $childTitle ($childStartYear)" else "↳ $childTitle"
                        val childTooltip = if (childYears.isNotBlank()) "$childTitle: $childYears" else childTitle

                        TreeItemRow(
                            title = fullChildTitle,
                            tooltip = childTooltip,
                            icon = Icons.Outlined.Folder,
                            count = childSets.size,
                            isSelected = isChildSelected,
                            indentLevel = indentLevel + 2,
                            onClick = {
                                onSelectSection(country, child)
                            },
                        )
                    }
                }
            }

            if (showUnassigned) {
                TreeItemRow(
                    title = "Other Sets",
                    icon = Icons.Outlined.Folder,
                    count = unassignedSets.size,
                    isSelected = selectedCountryId == country.id && selectedSectionId == null,
                    indentLevel = indentLevel + 1,
                    onClick = {
                        onSelectCountry(country)
                    },
                )
            }
        }
    }
}

/**
 * Single selectable row in the hierarchical tree.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TreeItemRow(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    indentLevel: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    subtitle: String? = null,
    tooltip: String? = null,
    hasChildren: Boolean = false,
    isExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
) {
    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        }

    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val leadingPadding = (indentLevel * 16).dp

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = leadingPadding, end = 2.dp, top = 1.dp, bottom = 1.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                if (hasChildren && onToggleExpand != null) {
                    Box(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .clickable { onToggleExpand() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            modifier = Modifier.size(16.dp),
                            tint = contentColor.copy(alpha = 0.7f),
                        )
                    }
                } else if (indentLevel > 0) {
                    Spacer(Modifier.width(16.dp))
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.7f),
                )

                val titleComposable = @Composable {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = false)) {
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
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Count badge
            if (count != null) {
                Surface(
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(
                                alpha = 0.15f,
                            )
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(start = 4.dp),
                ) {
                    Text(
                        text = "$count",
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
