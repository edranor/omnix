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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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

/**
 * Visual chip and dropdown selector for filtering catalog and inventory items by catalog section.
 *
 * @param catalogSections List of catalog sections for the active category and country.
 * @param selectedSectionId Active catalog section identifier filter, or null for all sections.
 * @param selectedCountryId Active country identifier, used to display appropriate guidance when no country is selected.
 * @param onSelectSection Callback invoked when a catalog section is selected or cleared.
 * @param modifier Optional modifier for the component.
 * @param categoryId Active category identifier for associating newly created sections.
 * @param categoryName Display name of the active category (e.g. "Stamps").
 * @param countries List of available countries for section scope association.
 * @param countryGroups List of available country groups for section scope association.
 * @param onSaveSection Callback invoked when a new section is saved via the quick-add dialog.
 * @param onSaveSectionWithNewGroup Optional callback to create a new country group and save a section scoped to it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionSelectorChip(
    catalogSections: List<CatalogSectionModel>,
    selectedSectionId: String?,
    selectedCountryId: String?,
    onSelectSection: (CatalogSectionModel?) -> Unit,
    modifier: Modifier = Modifier,
    categoryId: String? = null,
    categoryName: String? = null,
    countries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    onSaveSection: ((CatalogSectionModel) -> Unit)? = null,
    onSaveSectionWithNewGroup: ((section: CatalogSectionModel, newGroupName: String, memberCountryIds: List<String>) -> Unit)? = null,
) {
    val activeSection =
        remember(catalogSections, selectedSectionId) {
            catalogSections.find { it.id == selectedSectionId }
        }
    val isSectionActive = activeSection != null

    var showMenu by remember { mutableStateOf(false) }
    var sectionSearch by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val visibleSections =
        remember(catalogSections, sectionSearch) {
            if (sectionSearch.isBlank()) {
                org.edranor.omnix.feature.catalog.domain.SectionDateUtils.buildHierarchicalSectionList(catalogSections)
            } else {
                catalogSections.filter {
                    it.name.contains(sectionSearch, ignoreCase = true)
                }
            }
        }

    val containerColor =
        if (isSectionActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }

    val contentColor =
        if (isSectionActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val border =
        if (isSectionActive) {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    val labelText = activeSection?.let { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name } ?: "All Sections"

    val tooltipText =
        if (activeSection != null) {
            val years = formatSectionYears(activeSection)
            if (years.isNotBlank()) {
                "Section: ${activeSection.name} ($years) (Click to change)"
            } else {
                "Section: ${activeSection.name} (Click to change)"
            }
        } else {
            "Select section or reign (All Sections)"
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
                        imageVector = Icons.Outlined.ViewTimeline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSectionActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select section",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        OmnixDropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                showMenu = false
                sectionSearch = ""
            },
            modifier = Modifier.widthIn(min = 280.dp, max = 450.dp),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All Sections",
                        fontWeight = if (!isSectionActive) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    if (!isSectionActive) {
                        Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Outlined.ViewTimeline, contentDescription = null)
                    }
                },
                onClick = {
                    showMenu = false
                    sectionSearch = ""
                    onSelectSection(null)
                },
            )

            if (catalogSections.size > 7) {
                OutlinedTextField(
                    value = sectionSearch,
                    onValueChange = { sectionSearch = it },
                    placeholder = { Text("Search sections...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                )
            }

            if (catalogSections.isNotEmpty()) {
                HorizontalDivider()
            }

            if (selectedCountryId == null && catalogSections.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Select a country to view sections",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    enabled = false,
                    onClick = {},
                )
            }

            visibleSections.forEach { section ->
                val isSelected = section.id == selectedSectionId
                val isChild = !section.parentSectionId.isNullOrBlank()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isChild) "↳ ${section.name}" else section.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                        } else {
                            Icon(imageVector = Icons.Outlined.ViewTimeline, contentDescription = null)
                        }
                    },
                    onClick = {
                        showMenu = false
                        sectionSearch = ""
                        onSelectSection(section)
                    },
                )
            }

            if (selectedCountryId != null && onSaveSection != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Add Section...",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        showMenu = false
                        sectionSearch = ""
                        showAddDialog = true
                    },
                )
            }
        }

        if (showAddDialog) {
            CreateEditSectionDialog(
                categoryId = categoryId ?: "",
                categoryName = categoryName,
                countryId = selectedCountryId ?: "",
                countries = countries,
                countryGroups = countryGroups,
                availableSections = catalogSections,
                onDismissRequest = { showAddDialog = false },
                onSave = { newSection ->
                    showAddDialog = false
                    onSaveSection?.invoke(newSection)
                },
                onSaveWithNewGroup =
                    onSaveSectionWithNewGroup?.let { saveWithGroup ->
                        { newSection, groupName, memberIds ->
                            showAddDialog = false
                            saveWithGroup(newSection, groupName, memberIds)
                        }
                    },
            )
        }
    }
}

/** Formats the start and end years or dates of a section into a human-readable display string. */
fun formatSectionYears(section: CatalogSectionModel): String {
    val start = section.startDate?.takeIf { it.isNotBlank() } ?: section.startYear?.toString()
    val end = section.endDate?.takeIf { it.isNotBlank() } ?: section.endYear?.toString()
    return formatDateRange(start, end)
}

/**
 * Formats the effective start and end dates of a section when at least one effective override date is set,
 * falling back to the section's display start/end date for any unset bound. Returns null when no effective dates are set.
 */
fun formatEffectiveSectionDates(section: CatalogSectionModel): String? {
    val effStart = section.effectiveStartDate?.takeIf { it.isNotBlank() }
    val effEnd = section.effectiveEndDate?.takeIf { it.isNotBlank() }
    if (effStart == null && effEnd == null) return null
    val start = effStart ?: section.startDate?.takeIf { it.isNotBlank() } ?: section.startYear?.toString()
    val end = effEnd ?: section.endDate?.takeIf { it.isNotBlank() } ?: section.endYear?.toString()
    return formatDateRange(start, end).takeIf { it.isNotBlank() }
}

private fun formatDateRange(
    start: String?,
    end: String?,
): String {
    val hasDateDetails =
        (start != null && start.removePrefix("-").contains('-')) ||
            (end != null && end.removePrefix("-").contains('-'))
    val separator = if (hasDateDetails) " to " else "–"
    return when {
        start != null && end != null -> if (start == end) start else "$start$separator$end"
        start != null -> if (hasDateDetails) "$start to present" else "$start–present"
        end != null -> "until $end"
        else -> ""
    }
}

/** Formats the start year of a section into a display string (e.g. "1910"), or null if no start date is defined. */
fun formatSectionStartYear(section: CatalogSectionModel): String? {
    val year = section.startYear ?: (section.startDateNum?.let { it / 10000 })
    if (year != null) return year.toString()
    val date = section.startDate?.takeIf { it.isNotBlank() } ?: return null
    val match = Regex("""\b(-?\d{1,4})\b""").find(date)
    return match?.value ?: date
}

/** Extracts a section or section_id filter token from a query string. */
fun extractSectionToken(query: String): String? {
    val sectionRegex =
        Regex("(section|section_name|section\\.name|section_id|section\\.id)\\s*[:=]\\s*(\"[^\"]*\"|'[^']*'|\\S+)", RegexOption.IGNORE_CASE)
    return sectionRegex.find(query)?.value
}

/** Removes section and section_id filter clauses from a search query string. */
fun removeSectionFilter(query: String): String {
    if (query.isBlank()) return ""
    val sectionRegex =
        Regex("(section|section_name|section\\.name|section_id|section\\.id)\\s*[:=]\\s*(\"[^\"]*\"|'[^']*'|\\S+)", RegexOption.IGNORE_CASE)
    var updated = query.replace(sectionRegex, "").trim()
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

/** Finds the active catalog section from a search query string. */
fun findActiveSection(
    sections: List<CatalogSectionModel>,
    searchQuery: String,
): CatalogSectionModel? {
    if (searchQuery.isBlank()) return null
    return sections.find { section ->
        searchQuery.contains("section:\"${section.name}\"", ignoreCase = true) ||
            searchQuery.contains("section:${section.name}", ignoreCase = true) ||
            searchQuery.contains("section_id:\"${section.id}\"", ignoreCase = true) ||
            searchQuery.contains("section_id:${section.id}", ignoreCase = true)
    }
}

/** Applies a section filter token to an existing query string. */
fun applySectionFilter(
    currentQuery: String,
    sectionName: String,
    onSetSearchQuery: (String) -> Unit,
) {
    val token = "section:\"$sectionName\""
    val clean = removeSectionFilter(currentQuery)
    if (clean.isBlank()) {
        onSetSearchQuery(token)
    } else {
        onSetSearchQuery("$clean AND $token")
    }
}

/** Clears the section filter clause from a search query. */
fun clearSectionFilter(
    currentQuery: String,
    onSetSearchQuery: (String) -> Unit,
) {
    onSetSearchQuery(removeSectionFilter(currentQuery))
}
