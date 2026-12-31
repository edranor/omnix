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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine

/**
 * Visual pill and dropdown selector for filtering items by collectible sets in the top app bar.
 *
 * When a set filter is active, displays a colored pill with set name and dropdown indicator.
 * When no set filter is active, displays an "All Sets" selector for choosing from available sets.
 *
 * @param collectibleSets List of collectible sets available for the active category.
 * @param searchQuery Current search query filter string.
 * @param totalCount Current total count of items matching the active search/filters.
 * @param onSetSearchQuery Callback to update or clear the search query filter.
 * @param selectedSetId Optional explicit active set identifier.
 * @param onSelectSet Optional callback invoked when a set is selected or cleared.
 * @param onShowSaveSet Callback to save the current selection as a new or existing set.
 * @param modifier Optional modifier for the component.
 * @param onNavigateToSets Optional callback to navigate to the Sets management screen.
 * @param countryId Optional active country identifier for filtering available sets.
 * @param countryGroupId Optional active country group identifier for filtering available sets.
 * @param sectionId Optional active section identifier for filtering available sets.
 * @param availableSections Available catalog sections for resolving set sections.
 * @param countryGroups Available country groups for resolving group-scoped sections.
 * @param sectionResolutionEngine Engine for resolving sections for sets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetSelectorChip(
    collectibleSets: List<CollectibleSetModel>,
    searchQuery: String,
    totalCount: Long = 0L,
    onSetSearchQuery: (String) -> Unit = {},
    selectedSetId: String? = null,
    onSelectSet: ((CollectibleSetModel?) -> Unit)? = null,
    onShowSaveSet: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onNavigateToSets: (() -> Unit)? = null,
    countryId: String? = null,
    countryGroupId: String? = null,
    sectionId: String? = null,
    availableSections: List<CatalogSectionModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
) {
    val currentSet =
        remember(collectibleSets, selectedSetId, searchQuery) {
            collectibleSets.find { it.id == selectedSetId }
                ?: findActiveSet(collectibleSets, searchQuery)
        }
    val isSetActive = currentSet != null

    val filteredSets =
        remember(collectibleSets, countryId, countryGroupId, sectionId, availableSections, countryGroups) {
            val groupMemberIds =
                if (countryId == null && countryGroupId != null) {
                    countryGroups.find { it.id == countryGroupId }?.memberCountryIds?.toSet().orEmpty()
                } else {
                    emptySet()
                }
            collectibleSets.filter { set ->
                val matchesCountry =
                    when {
                        countryId != null ->
                            set.countryId == countryId ||
                                (
                                    set.countryId == null &&
                                        set.sectionId != null &&
                                        availableSections.any { it.id == set.sectionId && it.countryId == countryId }
                                )
                        countryGroupId != null ->
                            set.countryId in groupMemberIds ||
                                (
                                    set.countryId == null &&
                                        set.sectionId != null &&
                                        availableSections.any {
                                            it.id == set.sectionId &&
                                                (it.effectiveCountryGroupId == countryGroupId || it.countryId in groupMemberIds)
                                        }
                                )
                        else -> true
                    }
                val matchesSection =
                    sectionId == null ||
                        run {
                            val resolved = sectionResolutionEngine.resolveSectionForSet(set, availableSections, countryGroups)
                            resolved?.id == sectionId || set.sectionId == sectionId
                        }
                matchesCountry && matchesSection
            }
        }

    var showMenu by remember { mutableStateOf(false) }
    var searchFilter by remember { mutableStateOf("") }
    var showPickerDialog by remember { mutableStateOf(false) }
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }

    val displayedSets =
        remember(filteredSets, searchFilter) {
            if (searchFilter.isBlank()) {
                filteredSets
            } else {
                filteredSets.filter {
                    it.name.contains(searchFilter, ignoreCase = true) ||
                        it.code?.contains(searchFilter, ignoreCase = true) == true
                }
            }
        }

    val isGroupedBySection = sectionId == null && availableSections.isNotEmpty()

    val setsBySection =
        remember(displayedSets, availableSections, countryGroups, isGroupedBySection) {
            if (!isGroupedBySection) {
                emptyMap()
            } else {
                val map = mutableMapOf<CatalogSectionModel?, MutableList<CollectibleSetModel>>()
                for (set in displayedSets) {
                    val resolved = sectionResolutionEngine.resolveSectionForSet(set, availableSections, countryGroups)
                    map.getOrPut(resolved) { mutableListOf() }.add(set)
                }
                val ordered = LinkedHashMap<CatalogSectionModel?, List<CollectibleSetModel>>()
                for (sec in availableSections) {
                    val list = map[sec]
                    if (!list.isNullOrEmpty()) {
                        ordered[sec] = list
                    }
                }
                val unassigned = map[null]
                if (!unassigned.isNullOrEmpty()) {
                    ordered[null] = unassigned
                }
                ordered
            }
        }

    val containerColor =
        if (isSetActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }

    val contentColor =
        if (isSetActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val border =
        if (isSetActive) {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    val labelText = if (currentSet != null) "Set: ${currentSet.name}" else "All Sets"

    val tooltipText =
        if (currentSet != null) {
            "Set: ${currentSet.name} (${currentSet.memberItemsCount} items) (Click to change)"
        } else {
            "Select collectible set (All Sets)"
        }

    Box(modifier = modifier) {
        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    positioning = TooltipAnchorPosition.Above,
                ),
            tooltip = { PlainTooltip { Text(tooltipText) } },
            state = rememberTooltipState(),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                contentColor = contentColor,
                border = border,
                modifier = Modifier.height(32.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showMenu = true }
                            .padding(start = 10.dp, end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSetActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                    if (isSetActive) {
                        Box(
                            modifier =
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onSelectSet?.invoke(null)
                                        clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear set filter",
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select set",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        OmnixDropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                showMenu = false
                searchFilter = ""
            },
            modifier = Modifier.widthIn(min = 380.dp, max = 560.dp).heightIn(max = 520.dp),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All sets",
                        fontWeight = if (!isSetActive) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    if (!isSetActive) {
                        Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Outlined.Folder, contentDescription = null)
                    }
                },
                onClick = {
                    showMenu = false
                    searchFilter = ""
                    if (onSelectSet != null) {
                        onSelectSet(null)
                    }
                    clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                },
            )

            if (filteredSets.size > 7) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    placeholder = { Text("Search sets...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    trailingIcon = {
                        if (searchFilter.isNotEmpty()) {
                            IconButton(
                                onClick = { searchFilter = "" },
                                modifier = Modifier.size(24.dp),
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                )
            }

            if (filteredSets.size >= 15) {
                DropdownMenuItem(
                    text = { Text("Browse All Sets...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        searchFilter = ""
                        showPickerDialog = true
                    },
                )
            }

            if (filteredSets.isNotEmpty()) {
                HorizontalDivider()
            }

            if (isGroupedBySection) {
                setsBySection.forEach { (section, setsInSection) ->
                    val sectionKey = section?.id ?: "__unassigned__"
                    val sectionTitle =
                        section?.let {
                            val name = it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name
                            val years = formatSectionYears(it)
                            if (years.isNotBlank()) "$name ($years)" else name
                        } ?: "Other Sets"

                    val containsCurrentSet = setsInSection.any { it.id == currentSet?.id }
                    val defaultExpanded = filteredSets.size <= 15 || containsCurrentSet
                    val isExpanded =
                        if (searchFilter.isNotBlank()) true else (expandedSections[sectionKey] ?: defaultExpanded)

                    SectionDropdownHeader(
                        title = sectionTitle,
                        count = setsInSection.size,
                        isExpanded = isExpanded,
                        onToggle = {
                            expandedSections[sectionKey] = !isExpanded
                        },
                    )

                    if (isExpanded) {
                        val orderedSets =
                            org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils.buildHierarchicalSetList(
                                setsInSection,
                            )
                        orderedSets.forEach { set ->
                            val isChild = !set.parentSetId.isNullOrBlank()
                            SetDropdownItem(
                                set = set,
                                isSelected = set.id == currentSet?.id,
                                isIndented = true,
                                isSubSet = isChild,
                                onClick = {
                                    showMenu = false
                                    searchFilter = ""
                                    if (onSelectSet != null) {
                                        onSelectSet(set)
                                        clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                                    } else {
                                        applySetFilter(searchQuery, set.name, onSetSearchQuery)
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                val orderedSets = org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils.buildHierarchicalSetList(displayedSets)
                orderedSets.forEach { set ->
                    val isChild = !set.parentSetId.isNullOrBlank()
                    SetDropdownItem(
                        set = set,
                        isSelected = set.id == currentSet?.id,
                        isIndented = isChild,
                        isSubSet = isChild,
                        onClick = {
                            showMenu = false
                            searchFilter = ""
                            if (onSelectSet != null) {
                                onSelectSet(set)
                                clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                            } else {
                                applySetFilter(searchQuery, set.name, onSetSearchQuery)
                            }
                        },
                    )
                }
            }

            if (onShowSaveSet != null && totalCount > 0) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Save Selection as Set...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onShowSaveSet()
                    },
                )
            }

            if (onNavigateToSets != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Manage Sets...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesomeMosaic,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onNavigateToSets()
                    },
                )
            }
        }

        if (showPickerDialog) {
            SetPickerDialog(
                collectibleSets = filteredSets,
                selectedSetId = currentSet?.id,
                availableSections = availableSections,
                availableCountryGroups = countryGroups,
                sectionResolutionEngine = sectionResolutionEngine,
                onSelectSet = { set ->
                    if (onSelectSet != null) {
                        onSelectSet(set)
                        clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                    } else if (set != null) {
                        applySetFilter(searchQuery, set.name, onSetSearchQuery)
                    } else {
                        clearSetFilter(searchQuery, currentSet, onSetSearchQuery)
                    }
                },
                onDismissRequest = { showPickerDialog = false },
            )
        }
    }
}

/**
 * Collapsible section header row rendered within the set selector dropdown.
 *
 * @param title Formatted title for the section (including year range if available).
 * @param count Number of sets residing in this section.
 * @param isExpanded Whether the section is currently expanded to reveal member sets.
 * @param onToggle Callback invoked when the user clicks the header to expand or collapse.
 */
@Composable
private fun SectionDropdownHeader(
    title: String,
    count: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "($count)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Single set entry within the set selector dropdown menu.
 *
 * @param set The collectible set model to display.
 * @param isSelected Whether this set is the currently selected set.
 * @param isIndented Whether to apply leading indentation when nested under a section header.
 * @param isSubSet Whether this set is a child sub-set of another set.
 * @param onClick Callback invoked when the user selects this set.
 */
@Composable
private fun SetDropdownItem(
    set: CollectibleSetModel,
    isSelected: Boolean,
    isIndented: Boolean,
    isSubSet: Boolean = false,
    onClick: () -> Unit,
) {
    val leadingPad = (if (isIndented) 12.dp else 0.dp) + (if (isSubSet) 16.dp else 0.dp)
    DropdownMenuItem(
        modifier = if (leadingPad > 0.dp) Modifier.padding(start = leadingPad) else Modifier,
        text = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isSubSet) "↳ ${set.name}" else set.name,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = " (${set.memberItemsCount})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        leadingIcon = {
            if (isSelected) {
                Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
            } else {
                Icon(imageVector = Icons.Outlined.Folder, contentDescription = null)
            }
        },
        onClick = onClick,
    )
}

internal fun extractSetToken(query: String): String? {
    val setRegex =
        Regex("(set|set_name|set\\.name|set_id|set\\.id)\\s*[:=]\\s*(\"[^\"]*\"|'[^']*'|\\S+)", RegexOption.IGNORE_CASE)
    return setRegex.find(query)?.value
}

internal fun removeSetFilter(
    query: String,
    activeSet: CollectibleSetModel? = null,
): String {
    if (query.isBlank()) return ""
    var updated = query
    if (activeSet != null) {
        if (activeSet.name.isNotBlank()) {
            val escapedName = Regex.escape(activeSet.name)
            val nameRegex =
                Regex("(set|set_name|set\\.name)\\s*[:=]\\s*(\"?$escapedName\"?|'$escapedName')", RegexOption.IGNORE_CASE)
            updated = updated.replace(nameRegex, "")
        }
        if (activeSet.id.isNotBlank()) {
            val escapedId = Regex.escape(activeSet.id)
            val idRegex =
                Regex("(set_id|set\\.id)\\s*[:=]\\s*(\"?$escapedId\"?|'$escapedId')", RegexOption.IGNORE_CASE)
            updated = updated.replace(idRegex, "")
        }
    }
    val setRegex =
        Regex("(set|set_name|set\\.name|set_id|set\\.id)\\s*[:=]\\s*(\"[^\"]*\"|'[^']*'|\\S+)", RegexOption.IGNORE_CASE)
    updated = updated.replace(setRegex, "").trim()
    var prev: String
    do {
        prev = updated
        updated = updated.replace(Regex("\\(\\s*\\)"), "").trim()
        updated = updated.replace(Regex("^\\s*(AND|OR)\\s+", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("\\s+(AND|OR)\\s*$", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("\\s+(AND|OR)\\s+(AND|OR)\\s+", RegexOption.IGNORE_CASE), " AND ")
    } while (updated != prev)
    return updated.trim()
}

internal fun findActiveSet(
    collectibleSets: List<CollectibleSetModel>,
    searchQuery: String,
): CollectibleSetModel? {
    if (searchQuery.isBlank()) return null
    return collectibleSets.find { set ->
        searchQuery.equals("set:\"${set.name}\"", ignoreCase = true) ||
            searchQuery.equals("set:${set.name}", ignoreCase = true) ||
            searchQuery.equals("set_id:\"${set.id}\"", ignoreCase = true) ||
            searchQuery.equals("set_id:${set.id}", ignoreCase = true) ||
            searchQuery.contains("set:\"${set.name}\"", ignoreCase = true) ||
            searchQuery.contains("set:${set.name}", ignoreCase = true)
    }
}

internal fun applySetFilter(
    currentQuery: String,
    setName: String,
    onSetSearchQuery: (String) -> Unit,
) {
    val setToken = "set:\"$setName\""
    val clean = currentQuery.trim()
    if (clean.isBlank()) {
        onSetSearchQuery(setToken)
        return
    }

    // Replace any existing set:"..." or set:... token if present
    val setRegex = Regex("(set|set_id):\\s*(\"[^\"]*\"|\\S+)", RegexOption.IGNORE_CASE)
    if (setRegex.containsMatchIn(clean)) {
        val replaced = clean.replace(setRegex, setToken).trim()
        onSetSearchQuery(replaced)
    } else {
        onSetSearchQuery("$clean AND $setToken")
    }
}

internal fun clearSetFilter(
    currentQuery: String,
    activeSet: CollectibleSetModel?,
    onSetSearchQuery: (String) -> Unit,
) {
    onSetSearchQuery(removeSetFilter(currentQuery, activeSet))
}

/**
 * Combines an ad-hoc or saved filter query with an active set token.
 *
 * @param filterQuery Filter criteria without set clause.
 * @param setToken Active set clause (e.g. `set:"..."`).
 * @return Composite query string.
 */
internal fun combineQueryWithSet(
    filterQuery: String,
    setToken: String?,
): String {
    val cleanFilter = filterQuery.trim()
    return when {
        setToken.isNullOrBlank() -> cleanFilter
        cleanFilter.isBlank() -> setToken
        else -> "$cleanFilter AND $setToken"
    }
}
