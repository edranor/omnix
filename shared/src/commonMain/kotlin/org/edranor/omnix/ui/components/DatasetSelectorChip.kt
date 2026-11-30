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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel

/**
 * Visual pill and dropdown selector for active filters in the top app bar.
 *
 * Displays a prominent colored pill with filter name and 1-click clearance
 * when a saved filter or search filter is active. When viewing all items, displays a subtle
 * "Filter: All Items" selector for switching between saved filters or managing them.
 *
 * @param savedDatasets List of saved filters available for the active category.
 * @param searchQuery Current search query filter string.
 * @param totalCount Number of items matching the active filter.
 * @param onSetSearchQuery Callback to update or clear the search query filter.
 * @param onShowSaveDataset Callback to open the dialog for saving the current filter.
 * @param onShowManageDatasets Callback to open the filter management dialog.
 * @param modifier Optional modifier for the component.
 * @param onSetSortQuery Optional callback to apply a filter's sort configuration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatasetSelectorChip(
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    totalCount: Long,
    onSetSearchQuery: (String) -> Unit,
    onShowSaveDataset: () -> Unit,
    onShowManageDatasets: () -> Unit,
    modifier: Modifier = Modifier,
    onSetSortQuery: ((String) -> Unit)? = null,
) {
    val nonCascadingQuery = removeCascadingFilters(searchQuery)
    val setToken = extractSetToken(searchQuery)
    val countryToken = extractCountryToken(searchQuery)
    val sectionToken = extractSectionToken(searchQuery)
    val currentDataset = savedDatasets.find { it.queryString == nonCascadingQuery && nonCascadingQuery.isNotEmpty() }
    val isFilterActive = nonCascadingQuery.isNotBlank()

    var showMenu by remember { mutableStateOf(false) }

    val containerColor =
        when {
            currentDataset != null -> MaterialTheme.colorScheme.secondaryContainer
            isFilterActive -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surface
        }

    val contentColor =
        when {
            currentDataset != null -> MaterialTheme.colorScheme.onSecondaryContainer
            isFilterActive -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }

    val border =
        when {
            currentDataset != null -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
            isFilterActive -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
            else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    val labelText =
        when {
            currentDataset != null -> "Filter: ${currentDataset.name}"
            isFilterActive -> "Filter: Filtered ($totalCount)"
            else -> "Filter: All Items"
        }

    val leadingIcon =
        when {
            currentDataset != null -> Icons.Outlined.CollectionsBookmark
            isFilterActive -> Icons.Outlined.FilterAlt
            else -> Icons.Outlined.FilterAlt
        }

    val tooltipText =
        when {
            currentDataset != null -> "Filter: ${currentDataset.name} (Click to change)"
            isFilterActive -> "Filter: Filtered ($totalCount items) (Click to change)"
            else -> "Select saved filter (All Items)"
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
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isFilterActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                    if (isFilterActive) {
                        Box(
                            modifier =
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val composite = combineQueryWithCascadingFilters("", countryToken, sectionToken, setToken)
                                        onSetSearchQuery(composite)
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear filter",
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select filter",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        OmnixDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All items",
                        fontWeight = if (!isFilterActive) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    if (!isFilterActive) {
                        Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Outlined.CollectionsBookmark, contentDescription = null)
                    }
                },
                onClick = {
                    showMenu = false
                    val composite = combineQueryWithCascadingFilters("", countryToken, sectionToken, setToken)
                    onSetSearchQuery(composite)
                },
            )

            if (savedDatasets.isNotEmpty()) {
                HorizontalDivider()
            }

            savedDatasets.forEach { dataset ->
                val isSelected = dataset.id == currentDataset?.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = dataset.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                        } else {
                            Icon(imageVector = Icons.Outlined.CollectionsBookmark, contentDescription = null)
                        }
                    },
                    onClick = {
                        showMenu = false
                        val newQuery = combineQueryWithCascadingFilters(dataset.queryString, countryToken, sectionToken, setToken)
                        onSetSearchQuery(newQuery)
                        val sortQuery = dataset.sortQuery
                        if (sortQuery != null) {
                            onSetSortQuery?.invoke(sortQuery)
                        } else {
                            onSetSortQuery?.invoke("")
                        }
                    },
                )
            }

            HorizontalDivider()

            if (isFilterActive && currentDataset == null) {
                DropdownMenuItem(
                    text = { Text("Save as Filter...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onShowSaveDataset()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Clear Filter") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FilterAltOff,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        if (setToken != null) {
                            onSetSearchQuery(setToken)
                        } else {
                            onSetSearchQuery("")
                        }
                    },
                )
            } else if (isFilterActive && currentDataset != null) {
                DropdownMenuItem(
                    text = { Text("Save Current Filter...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onShowSaveDataset()
                    },
                )
            }

            DropdownMenuItem(
                text = { Text("Manage Saved Filters...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.DisplaySettings,
                        contentDescription = null,
                    )
                },
                onClick = {
                    showMenu = false
                    onShowManageDatasets()
                },
            )
        }
    }
}
