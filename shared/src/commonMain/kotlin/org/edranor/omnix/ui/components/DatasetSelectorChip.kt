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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
 * Visual pill and dropdown selector for active datasets and search filters in the top app bar.
 *
 * Displays a prominent colored pill with dataset name, item count, and 1-click clearance
 * when a saved dataset or search filter is active. When viewing all items, displays a subtle
 * "All Items" selector for switching between saved datasets or managing them.
 *
 * @param savedDatasets List of saved datasets available for the active category.
 * @param searchQuery Current search query filter string.
 * @param totalCount Number of items matching the active filter.
 * @param onSetSearchQuery Callback to update or clear the search query filter.
 * @param onShowSaveDataset Callback to open the dialog for saving the current filter as a dataset.
 * @param onShowManageDatasets Callback to open the dataset management dialog.
 * @param modifier Optional modifier for the component.
 * @param onSetSortQuery Optional callback to apply a dataset's sort configuration.
 */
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
    val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
    val isFilterActive = searchQuery.isNotBlank()

    var showMenu by remember { mutableStateOf(false) }

    val containerColor =
        when {
            currentDataset != null -> MaterialTheme.colorScheme.secondaryContainer
            isFilterActive -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        }

    val contentColor =
        when {
            currentDataset != null -> MaterialTheme.colorScheme.onSecondaryContainer
            isFilterActive -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    val border =
        if (!isFilterActive && currentDataset == null) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        } else {
            null
        }

    val labelText =
        when {
            currentDataset != null -> "${currentDataset.name} ($totalCount)"
            isFilterActive -> "Filtered ($totalCount)"
            else -> "All Items"
        }

    val leadingIcon =
        when {
            currentDataset != null -> Icons.Outlined.CollectionsBookmark
            isFilterActive -> Icons.Outlined.FilterAlt
            else -> Icons.Outlined.CollectionsBookmark
        }

    Box(modifier = modifier) {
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
                        .padding(start = 10.dp, end = if (isFilterActive) 4.dp else 8.dp),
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
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = "Select dataset",
                    modifier = Modifier.size(18.dp),
                )
                if (isFilterActive) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onSetSearchQuery("") }
                                .padding(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = if (currentDataset != null) "Clear dataset" else "Clear filter",
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            if (isFilterActive && currentDataset == null) {
                // Ad-hoc filter active
                DropdownMenuItem(
                    text = { Text("Save as Dataset...") },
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
                        onSetSearchQuery("")
                    },
                )
                if (savedDatasets.isNotEmpty()) {
                    HorizontalDivider()
                }
            } else {
                // Saved dataset active or All Items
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
                        onSetSearchQuery("")
                    },
                )
                if (savedDatasets.isNotEmpty()) {
                    HorizontalDivider()
                }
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
                        onSetSearchQuery(dataset.queryString)
                        if (dataset.sortQuery != null) {
                            onSetSortQuery?.invoke(dataset.sortQuery)
                        } else {
                            onSetSortQuery?.invoke("")
                        }
                    },
                )
            }

            HorizontalDivider()

            if (isFilterActive && currentDataset != null) {
                DropdownMenuItem(
                    text = { Text("Save Current Filter as Dataset...") },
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
                text = { Text("Manage Datasets...") },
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
