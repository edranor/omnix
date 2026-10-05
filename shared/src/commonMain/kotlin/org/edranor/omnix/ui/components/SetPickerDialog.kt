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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine

/**
 * Dedicated modal dialog for searching, filtering by section, and selecting collectible sets
 * in large catalog or inventory collections.
 *
 * @param collectibleSets All available collectible sets in the current scope.
 * @param selectedSetId Currently selected set ID, or null if all sets are selected.
 * @param availableSections Candidate catalog sections for the active category and country.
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
    sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    onSelectSet: (CollectibleSetModel?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSectionFilterId by remember { mutableStateOf<String?>(null) }

    // Map each set to its resolved section for filtering and badges
    val setsWithSection =
        remember(collectibleSets, availableSections) {
            collectibleSets.map { set ->
                val resolved = sectionResolutionEngine.resolveSectionForSet(set, availableSections)
                set to resolved
            }
        }

    val filteredSets =
        remember(setsWithSection, searchQuery, selectedSectionFilterId) {
            setsWithSection.filter { (set, section) ->
                val matchesSection =
                    when (selectedSectionFilterId) {
                        null -> true
                        "__unassigned__" -> section == null
                        else -> section?.id == selectedSectionFilterId
                    }
                val matchesSearch =
                    if (searchQuery.isBlank()) {
                        true
                    } else {
                        set.name.contains(searchQuery, ignoreCase = true) ||
                            set.code?.contains(searchQuery, ignoreCase = true) == true ||
                            section?.name?.contains(searchQuery, ignoreCase = true) == true
                    }
                matchesSection && matchesSearch
            }
        }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
                Modifier
                    .widthIn(min = 360.dp, max = 560.dp)
                    .heightIn(min = 450.dp, max = 650.dp)
                    .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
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
                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by name, code, or section...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Section Filter Chips (if sections exist)
                if (availableSections.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = selectedSectionFilterId == null,
                            onClick = { selectedSectionFilterId = null },
                            label = { Text("All Sections") },
                        )
                        availableSections.forEach { section ->
                            val label = section.displayName?.takeIf { it.isNotBlank() } ?: section.name
                            FilterChip(
                                selected = selectedSectionFilterId == section.id,
                                onClick = {
                                    selectedSectionFilterId =
                                        if (selectedSectionFilterId == section.id) null else section.id
                                },
                                label = { Text(label) },
                            )
                        }
                        val hasUnassigned = setsWithSection.any { it.second == null }
                        if (hasUnassigned) {
                            FilterChip(
                                selected = selectedSectionFilterId == "__unassigned__",
                                onClick = {
                                    selectedSectionFilterId =
                                        if (selectedSectionFilterId == "__unassigned__") null else "__unassigned__"
                                },
                                label = { Text("Other / Unassigned") },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()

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
                                                if (section != null) {
                                                    val secName =
                                                        section.displayName?.takeIf { it.isNotBlank() } ?: section.name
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

                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
