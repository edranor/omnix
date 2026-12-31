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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Dedicated modal dialog for searching, filtering by section, and selecting collectible sets
 * in large catalog or inventory collections.
 *
 * @param collectibleSets All available collectible sets in the current scope.
 * @param selectedSetId Currently selected set ID, or null if all sets are selected.
 * @param availableSections Candidate catalog sections for the active category and country.
 * @param availableCountries Candidate countries for scoping and filtering sets.
 * @param availableCountryGroups Candidate country groups for resolving group-scoped sections.
 * @param sectionResolutionEngine Domain engine for mapping sets to catalog sections.
 * @param onSelectSet Callback invoked with the selected set, or null for "All Sets".
 * @param onDismissRequest Callback invoked when the user dismisses the dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetPickerDialog(
    collectibleSets: List<CollectibleSetModel>,
    selectedSetId: String?,
    availableSections: List<CatalogSectionModel> = emptyList(),
    availableCountries: List<CountryModel> = emptyList(),
    availableCountryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    onSelectSet: (CollectibleSetModel?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var selectedCountryId by remember { mutableStateOf<String?>(null) }
    var selectedSectionFilterId by remember { mutableStateOf<String?>(null) }

    val distinctCountries =
        remember(collectibleSets, availableCountries) {
            if (availableCountries.isNotEmpty()) {
                availableCountries.map { it.id to it.effectiveDisplayName }
            } else {
                collectibleSets
                    .mapNotNull { set ->
                        val id = set.countryId
                        val name =
                            set.countryDisplayName?.takeIf { it.isNotBlank() }
                                ?: set.countryName?.takeIf { it.isNotBlank() }
                        if (id != null && name != null) id to name else null
                    }
                    .distinctBy { it.first }
                    .sortedBy { it.second }
            }
        }

    val distinctSections =
        remember(collectibleSets, availableSections, availableCountryGroups, selectedCountryId) {
            if (availableSections.isNotEmpty()) {
                val currentCountryId = selectedCountryId
                val candidateSections =
                    if (currentCountryId != null) {
                        availableSections.filter { it.appliesToCountry(currentCountryId, availableCountryGroups) }
                    } else {
                        availableSections
                    }
                candidateSections.map { it.id to (it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name) }
            } else {
                val setsInCountry =
                    if (selectedCountryId != null) {
                        collectibleSets.filter { it.countryId == selectedCountryId }
                    } else {
                        collectibleSets
                    }
                setsInCountry
                    .mapNotNull { set ->
                        val id = set.sectionId
                        val name =
                            set.sectionDisplayName?.takeIf { it.isNotBlank() }
                                ?: set.sectionName?.takeIf { it.isNotBlank() }
                        if (id != null && name != null) id to name else null
                    }
                    .distinctBy { it.first }
                    .sortedBy { it.second }
            }
        }

    // Map each set to its resolved section for filtering and badges
    val setsWithSection =
        remember(collectibleSets, availableSections, availableCountryGroups) {
            collectibleSets.map { set ->
                val resolved = sectionResolutionEngine.resolveSectionForSet(set, availableSections, availableCountryGroups)
                set to resolved
            }
        }

    val filteredSets =
        remember(setsWithSection, searchQuery, selectedCountryId, selectedSectionFilterId) {
            setsWithSection.filter { (set, section) ->
                val matchesCountry =
                    selectedCountryId == null || set.countryId == selectedCountryId

                val matchesSection =
                    when (selectedSectionFilterId) {
                        null -> true
                        "__unassigned__" -> section == null && set.sectionId == null
                        else -> section?.id == selectedSectionFilterId || set.sectionId == selectedSectionFilterId
                    }

                val matchesSearch =
                    if (searchQuery.isBlank()) {
                        true
                    } else {
                        set.name.contains(searchQuery, ignoreCase = true) ||
                            set.code?.contains(searchQuery, ignoreCase = true) == true ||
                            section?.name?.contains(searchQuery, ignoreCase = true) == true ||
                            set.sectionName?.contains(searchQuery, ignoreCase = true) == true ||
                            set.countryName?.contains(searchQuery, ignoreCase = true) == true ||
                            set.countryDisplayName?.contains(searchQuery, ignoreCase = true) == true
                    }

                matchesCountry && matchesSection && matchesSearch
            }
        }

    val setsInSelectedCountry =
        remember(setsWithSection, selectedCountryId) {
            if (selectedCountryId == null) {
                setsWithSection
            } else {
                setsWithSection.filter { (set, _) -> set.countryId == selectedCountryId }
            }
        }

    val sectionCounts =
        remember(setsInSelectedCountry) {
            val counts = mutableMapOf<String?, Int>()
            setsInSelectedCountry.forEach { (set, section) ->
                val secId = section?.id ?: set.sectionId
                counts[secId] = (counts[secId] ?: 0) + 1
            }
            counts
        }

    val hasUnassigned =
        remember(setsInSelectedCountry) {
            setsInSelectedCountry.any { (set, section) ->
                section == null && set.sectionId == null
            }
        }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
                Modifier
                    .widthIn(min = 720.dp, max = 860.dp)
                    .fillMaxWidth(0.70f)
                    .heightIn(min = 540.dp, max = 740.dp)
                    .fillMaxHeight(0.85f)
                    .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Select Collectible Set",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "(${filteredSets.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismissRequest,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                // Two Panes: Left Sidebar + Right Sets List
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Left Sidebar
                    Column(
                        modifier =
                            Modifier
                                .width(230.dp)
                                .fillMaxHeight(),
                    ) {
                        // Country Filter (if more than 1 country)
                        if (distinctCountries.size > 1) {
                            Text(
                                text = "COUNTRY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            var countryMenuExpanded by remember { mutableStateOf(false) }
                            val currentCountryName =
                                distinctCountries.find { it.first == selectedCountryId }?.second ?: "All Countries"

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { countryMenuExpanded = true },
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = currentCountryName,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                DropdownMenu(
                                    expanded = countryMenuExpanded,
                                    onDismissRequest = { countryMenuExpanded = false },
                                    modifier = Modifier.widthIn(min = 230.dp),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Countries") },
                                        onClick = {
                                            selectedCountryId = null
                                            selectedSectionFilterId = null
                                            countryMenuExpanded = false
                                        },
                                        leadingIcon = {
                                            if (selectedCountryId == null) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                    )
                                    distinctCountries.forEach { (cId, cName) ->
                                        DropdownMenuItem(
                                            text = { Text(cName) },
                                            onClick = {
                                                selectedCountryId = cId
                                                selectedSectionFilterId = null
                                                countryMenuExpanded = false
                                            },
                                            leadingIcon = {
                                                if (selectedCountryId == cId) {
                                                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Sections Header
                        Text(
                            text = "SECTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        // Scrollable section items
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val isAllSectionsSelected = selectedSectionFilterId == null
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = if (isAllSectionsSelected) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "All Sections",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isAllSectionsSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                badge = {
                                    Text(
                                        text = setsInSelectedCountry.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (isAllSectionsSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                },
                                selected = isAllSectionsSelected,
                                onClick = { selectedSectionFilterId = null },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                colors =
                                    NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        unselectedContainerColor = Color.Transparent,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                            )

                            distinctSections.forEach { (secId, secLabel) ->
                                val isSelected = selectedSectionFilterId == secId
                                val count = sectionCounts[secId] ?: 0
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = secLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    badge = {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                        )
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        selectedSectionFilterId = if (selectedSectionFilterId == secId) null else secId
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(38.dp),
                                    colors =
                                        NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            unselectedContainerColor = Color.Transparent,
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                )
                            }

                            if (hasUnassigned) {
                                val isSelected = selectedSectionFilterId == "__unassigned__"
                                val count = sectionCounts[null] ?: 0
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Other / Unassigned",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    badge = {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                        )
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        selectedSectionFilterId = if (selectedSectionFilterId == "__unassigned__") null else "__unassigned__"
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(38.dp),
                                    colors =
                                        NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            unselectedContainerColor = Color.Transparent,
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                )
                            }
                        }
                    }

                    VerticalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    // Right Content: Search + Sets List
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    ) {
                        // Compact 36.dp Desktop Search Bar
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            color =
                                if (isSearchFocused) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                },
                            border =
                                BorderStroke(
                                    width = 1.dp,
                                    color =
                                        if (isSearchFocused) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        },
                                ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .onFocusChanged { isSearchFocused = it.isFocused },
                                    singleLine = true,
                                    textStyle =
                                        MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    decorationBox = { innerTextField ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search by name, code, country, or section...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                maxLines = 1,
                                            )
                                        }
                                        innerTextField()
                                    },
                                )
                                if (searchQuery.isNotEmpty()) {
                                    TooltipIconButton(
                                        text = "Clear search",
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Clear,
                                            contentDescription = "Clear search",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Sets List
                        if (filteredSets.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No sets match the criteria",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                // "All sets" clear selection option at the top of the list
                                item(key = "__all_sets__") {
                                    val isAllSetsActive = selectedSetId == null
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color =
                                            if (isAllSetsActive) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onSelectSet(null)
                                                    onDismissRequest()
                                                },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Icon(
                                                imageVector =
                                                    if (isAllSetsActive) {
                                                        Icons.Outlined.Check
                                                    } else {
                                                        Icons.Outlined.Folder
                                                    },
                                                contentDescription = null,
                                                tint =
                                                    if (isAllSetsActive) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "All Sets (Clear filter)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isAllSetsActive) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        }
                                    }
                                }

                                items(filteredSets, key = { it.first.id }) { (set, section) ->
                                    val isSelected = set.id == selectedSetId
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onSelectSet(set)
                                                    onDismissRequest()
                                                },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f, fill = false),
                                            ) {
                                                Icon(
                                                    imageVector =
                                                        if (isSelected) {
                                                            Icons.Outlined.Check
                                                        } else {
                                                            Icons.Outlined.Folder
                                                        },
                                                    contentDescription = null,
                                                    tint =
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = set.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = "${set.memberItemsCount} items",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        val countryLabel = set.countryDisplayName?.takeIf { it.isNotBlank() } ?: set.countryName
                                                        if (!countryLabel.isNullOrBlank()) {
                                                            Text(
                                                                text = "• $countryLabel",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                        val secName =
                                                            section?.displayName?.takeIf { it.isNotBlank() }
                                                                ?: section?.name
                                                                ?: set.sectionDisplayName?.takeIf { it.isNotBlank() }
                                                                ?: set.sectionName
                                                        if (!secName.isNullOrBlank()) {
                                                            Text(
                                                                text = "• $secName",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                            )
                                                        }
                                                        val yearRange = formatSetYears(set)
                                                        if (yearRange.isNotBlank()) {
                                                            Text(
                                                                text = "• $yearRange",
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
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Showing ${filteredSets.size} of ${collectibleSets.size} sets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onDismissRequest) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

/**
 * Formats start and end release years of a collectible set into a concise display string.
 *
 * @param set The collectible set to format years for.
 * @return Formatted year string (e.g. "1937–1948", "1953", or empty if no years defined).
 */
private fun formatSetYears(set: CollectibleSetModel): String {
    val start = set.startYear
    val end = set.endYear
    return when {
        start != null && end != null && start == end -> "$start"
        start != null && end != null -> "$start–$end"
        start != null -> "$start"
        end != null -> "$end"
        else -> ""
    }
}
