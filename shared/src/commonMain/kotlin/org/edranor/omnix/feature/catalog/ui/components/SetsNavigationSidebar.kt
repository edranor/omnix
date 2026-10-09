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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.formatSectionYears

/**
 * Hierarchical tree sidebar navigation for collectible sets, organizing
 * sets by Country -> Catalog Section / Era -> Sets.
 *
 * Designed to provide a desktop-class and iPad-ergonomic master-detail navigation.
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
    onCloseSidebar: (() -> Unit)? = null,
    sectionResolutionEngine: SectionResolutionEngine = remember { SectionResolutionEngine() },
) {
    var treeSearchQuery by remember { mutableStateOf("") }
    val expandedCountries = remember { mutableStateMapOf<String, Boolean>() }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    // Group all sets by country
    val setsByCountryId =
        remember(allSets, allSections) {
            val map = mutableMapOf<String?, MutableList<SetCompletenessResult>>()
            for (result in allSets) {
                val directCountryId = result.set.countryId
                if (directCountryId != null) {
                    map.getOrPut(directCountryId) { mutableListOf() }.add(result)
                } else {
                    val resolvedSection = sectionResolutionEngine.resolveSectionForSet(result.set, allSections)
                    val sectionCountryId = resolvedSection?.countryId
                    map.getOrPut(sectionCountryId) { mutableListOf() }.add(result)
                }
            }
            map
        }

    // Filter countries that have sets, or match the tree search query
    val visibleCountries =
        remember(countries, setsByCountryId, treeSearchQuery) {
            val list =
                countries.filter { country ->
                    val hasSets = (setsByCountryId[country.id]?.size ?: 0) > 0
                    val matchesQuery =
                        treeSearchQuery.isBlank() ||
                            country.name.contains(treeSearchQuery, ignoreCase = true) ||
                            country.displayName?.contains(treeSearchQuery, ignoreCase = true) == true
                    (hasSets || treeSearchQuery.isNotBlank()) && matchesQuery
                }
            list.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }

    // Sets without any assigned country
    val unassignedCountrySets =
        remember(setsByCountryId) {
            setsByCountryId[null] ?: emptyList()
        }

    Surface(
        color = MaterialTheme.colorScheme.surface,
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
                    Icon(
                        imageVector = Icons.Outlined.AccountTree,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Hierarchy",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (onCloseSidebar != null) {
                    IconButton(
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

            // Quick search filter for tree
            OutlinedTextField(
                value = treeSearchQuery,
                onValueChange = { treeSearchQuery = it },
                placeholder = {
                    Text(
                        "Search tree...",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                trailingIcon = {
                    if (treeSearchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { treeSearchQuery = "" },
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
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(8.dp),
            )

            Spacer(Modifier.height(4.dp))

            // Navigation Tree List
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Root: "All Sets"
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

                // Country items
                items(
                    count = visibleCountries.size,
                    key = { index -> visibleCountries[index].id },
                ) { index ->
                    val country = visibleCountries[index]
                    val countrySets = setsByCountryId[country.id] ?: emptyList()
                    val isCountrySelected = selectedCountryId == country.id && selectedSectionId == null
                    val isExpanded =
                        if (treeSearchQuery.isNotBlank()) {
                            true
                        } else {
                            (expandedCountries[country.id] ?: (selectedCountryId == country.id))
                        }

                    // Sections for this country
                    val countrySections =
                        remember(allSections, country.id) {
                            allSections.filter { it.countryId == country.id || it.appliesToAllCountries }
                                .sortedWith(compareBy({ it.sortOrder }, { it.startYear ?: Long.MAX_VALUE }, { it.name }))
                        }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        TreeItemRow(
                            title = country.displayName?.takeIf { it.isNotBlank() } ?: country.name,
                            icon = Icons.Outlined.Public,
                            count = countrySets.size,
                            isSelected = isCountrySelected,
                            indentLevel = 0,
                            hasChildren = countrySections.isNotEmpty(),
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedCountries[country.id] = !isExpanded
                            },
                            onClick = {
                                onSelectCountry(country)
                            },
                        )

                        // If expanded, show sections
                        if (isExpanded) {
                            countrySections.forEach { section ->
                                val sectionSets =
                                    countrySets.filter { result ->
                                        val resolved = sectionResolutionEngine.resolveSectionForSet(result.set, allSections)
                                        resolved?.id == section.id || result.set.sectionId == section.id
                                    }
                                val isSectionSelected = selectedCountryId == country.id && selectedSectionId == section.id
                                val years = formatSectionYears(section)
                                val sectionTitle =
                                    section.displayName?.takeIf { it.isNotBlank() } ?: section.name

                                TreeItemRow(
                                    title = sectionTitle,
                                    subtitle = if (years.isNotBlank()) years else null,
                                    icon = Icons.Outlined.Folder,
                                    count = sectionSets.size,
                                    isSelected = isSectionSelected,
                                    indentLevel = 1,
                                    onClick = {
                                        onSelectSection(country, section)
                                    },
                                )
                            }

                            // Unassigned section within country
                            val unassignedSets =
                                countrySets.filter { result ->
                                    val resolved = sectionResolutionEngine.resolveSectionForSet(result.set, allSections)
                                    resolved == null && result.set.sectionId == null
                                }
                            if (unassignedSets.isNotEmpty()) {
                                TreeItemRow(
                                    title = "Other Sets",
                                    icon = Icons.Outlined.Folder,
                                    count = unassignedSets.size,
                                    isSelected = selectedCountryId == country.id && selectedSectionId == null,
                                    indentLevel = 1,
                                    onClick = {
                                        onSelectCountry(country)
                                    },
                                )
                            }
                        }
                    }
                }

                // Unassigned Country Sets
                if (unassignedCountrySets.isNotEmpty()) {
                    item(key = "__unassigned_country__") {
                        TreeItemRow(
                            title = "Other / Universal Sets",
                            icon = Icons.Outlined.Folder,
                            count = unassignedCountrySets.size,
                            isSelected = false,
                            indentLevel = 0,
                            onClick = onSelectAll,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single selectable row in the hierarchical tree.
 */
@Composable
private fun TreeItemRow(
    title: String,
    icon: ImageVector,
    count: Int,
    isSelected: Boolean,
    indentLevel: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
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

    val leadingPadding = (indentLevel * 18).dp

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

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
