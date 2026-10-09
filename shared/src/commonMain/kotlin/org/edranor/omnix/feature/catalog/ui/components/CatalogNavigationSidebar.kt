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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.formatSectionStartYear
import org.edranor.omnix.ui.components.formatSectionYears
import org.edranor.omnix.ui.components.rememberDelayedTooltipState

/**
 * Hierarchical tree navigation sidebar for the catalog screen, organizing
 * catalog items by Country Group -> Country -> Section / Era.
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
    onCloseSidebar: (() -> Unit)? = null,
) {
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var filterQuery by remember { mutableStateOf("") }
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
        if (trimmedFilter.equals("All Items", ignoreCase = true)) {
            onSelectAll()
        } else if (isSearching) {
            val matchingCountries =
                visibleCountries.filter { country ->
                    matchesCatalogCountry(
                        country = country,
                        parsedFilter = parsedFilter,
                        allSections = allSections,
                        countrySectionCounts = sectionCountsByCountry[country.id].orEmpty(),
                        selectedCountryId = selectedCountryId,
                    )
                }
            val countrySectionsMap =
                matchingCountries.associate { country ->
                    val countrySections =
                        allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
                            .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))
                    val counts =
                        sectionCountsByCountry[country.id]
                            ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()
                    val rawNodes = buildCountrySectionNodes(countrySections, counts, selectedSectionId)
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
                        text = "Sections",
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

            // Quick Search / Filter Input
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter tree...", style = MaterialTheme.typography.bodySmall) },
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (filterQuery.isNotBlank()) {
                        IconButton(
                            onClick = { filterQuery = "" },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { activateBestMatch() }),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 4.dp)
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

            Spacer(Modifier.height(2.dp))

            // Navigation Tree List
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Root: "All Items"
                val showAllItems = !isSearching || "All Items".contains(trimmedFilter, ignoreCase = true)
                if (showAllItems) {
                    val isAllSelected = selectedCountryId == null && selectedCountryGroupId == null && selectedSectionId == null
                    item(key = "__all_items__") {
                        CatalogTreeItemRow(
                            title = "All Items",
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
                                        val countrySections =
                                            allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
                                                .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))
                                        val isCountryExpanded =
                                            if (isSearching) {
                                                true
                                            } else {
                                                expandedCountries[country.id] ?: (selectedCountryId == country.id)
                                            }

                                        val countrySectionCounts =
                                            sectionCountsByCountry[country.id]
                                                ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()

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
                                countrySectionCounts = sectionCountsByCountry[country.id].orEmpty(),
                                selectedCountryId = selectedCountryId,
                            )
                        }
                    }

                visibleUngroupedCountries.forEach { country ->
                    val countryCount = itemCountsByCountry[country.id] ?: 0L
                    val countrySections =
                        allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
                            .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))
                    val isCountryExpanded =
                        if (isSearching) {
                            true
                        } else {
                            expandedCountries[country.id] ?: (selectedCountryId == country.id)
                        }

                    val countrySectionCounts =
                        sectionCountsByCountry[country.id]
                            ?: if (sectionCountsByCountry.isEmpty()) itemCountsBySection else emptyMap()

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
                        val isUniversalSelected = selectedCountryId == null && selectedCountryGroupId == null && selectedSectionId != null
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
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No matching sections",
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
    countrySectionCounts: Map<String, Long> = emptyMap(),
    selectedCountryId: String? = null,
): Boolean {
    val parsed = parseSidebarFilterQuery(filter)
    return matchesCatalogCountry(country, parsed, allSections, countrySectionCounts, selectedCountryId)
}

internal fun matchesCatalogCountry(
    country: CountryModel,
    parsedFilter: ParsedSidebarFilter,
    allSections: List<CatalogSectionModel>,
    countrySectionCounts: Map<String, Long> = emptyMap(),
    selectedCountryId: String? = null,
): Boolean {
    if (!parsedFilter.isPathQuery) {
        val query = parsedFilter.rawQuery.trim()
        if (query.isBlank()) return true
        if (matchesCatalogCountrySelf(country, query)) return true
        val cSections = allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
        return cSections.any { sec ->
            val count = countrySectionCounts[sec.id] ?: 0L
            if (countrySectionCounts.isNotEmpty() && count == 0L) {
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

    val cSections = allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
    return cSections.any { sec ->
        val count = countrySectionCounts[sec.id] ?: 0L
        if (countrySectionCounts.isNotEmpty() && count == 0L) {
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

    if (sec.displayName != null) {
        val dispAcronym = extractSectionAcronym(sec.displayName)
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
                    sec.code?.equals(sectionQuery, ignoreCase = true) == true ||
                        extractSectionAcronym(sec.name).equals(sectionQuery, ignoreCase = true) ||
                        (sec.displayName != null && extractSectionAcronym(sec.displayName).equals(sectionQuery, ignoreCase = true)) ||
                        sec.name.equals(sectionQuery, ignoreCase = true) ||
                        (sec.displayName?.equals(sectionQuery, ignoreCase = true) == true)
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
    val sectionNodes =
        remember(countrySections, itemCountsBySection, selectedSectionId) {
            buildCountrySectionNodes(countrySections, itemCountsBySection, selectedSectionId)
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
                val hasSelectedChild = node.children.any { it.id == selectedSectionId }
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
                val fullRootTitle =
                    if (!rootStartYear.isNullOrBlank()) {
                        "$rootTitle ($rootStartYear)"
                    } else {
                        rootTitle
                    }
                val rootTooltip = if (rootYears.isNotBlank()) "$rootTitle: $rootYears" else rootTitle

                CatalogTreeItemRow(
                    title = fullRootTitle,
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
                        val fullChildTitle =
                            if (!childStartYear.isNullOrBlank()) {
                                "↳ $childTitle ($childStartYear)"
                            } else {
                                "↳ $childTitle"
                            }
                        val childTooltip = if (childYears.isNotBlank()) "$childTitle: $childYears" else childTitle

                        CatalogTreeItemRow(
                            title = fullChildTitle,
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
