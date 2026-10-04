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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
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
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

/**
 * Compact chip and dropdown selector for switching categories in top app bars.
 * If only one or zero categories exist, this component remains hidden to avoid visual clutter.
 *
 * @param categories List of available categories.
 * @param activeCategoryId ID of the currently active category, or null for all categories.
 * @param onSelectCategory Callback invoked when a category is selected or cleared.
 * @param modifier Optional modifier for the component.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySelectorChip(
    categories: List<CategoryModel>,
    activeCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) return

    val activeCategory =
        remember(categories, activeCategoryId) {
            categories.find { it.id == activeCategoryId }
        }

    val isCategoryActive = activeCategory != null
    var showMenu by remember { mutableStateOf(false) }
    var categorySearch by remember { mutableStateOf("") }

    val sortedCategories =
        remember(categories) {
            categories.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }
    val visibleCategories =
        remember(sortedCategories, categorySearch) {
            if (categorySearch.isBlank()) {
                sortedCategories
            } else {
                sortedCategories.filter {
                    val dName = it.displayName?.takeIf { d -> d.isNotBlank() }
                    it.name.contains(categorySearch, ignoreCase = true) ||
                        (dName != null && dName.contains(categorySearch, ignoreCase = true))
                }
            }
        }

    val containerColor =
        if (isCategoryActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }

    val contentColor =
        if (isCategoryActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val border =
        if (isCategoryActive) {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    val categoryDisplayName =
        activeCategory?.let {
            it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name
        }
    val labelText = categoryDisplayName ?: "All Categories"
    val tooltipText =
        if (isCategoryActive) {
            "Category: $categoryDisplayName (Click to change)"
        } else {
            "Select category (All Categories)"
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
                modifier = Modifier.height(32.dp),
                color = containerColor,
                contentColor = contentColor,
                border = border,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showMenu = true }
                            .padding(start = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (isCategoryActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCategoryActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select Category",
                        modifier = Modifier.size(18.dp),
                        tint = if (isCategoryActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        OmnixDropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                showMenu = false
                categorySearch = ""
            },
            modifier = Modifier.widthIn(min = 240.dp, max = 360.dp),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All Categories",
                        fontWeight = if (!isCategoryActive) FontWeight.Bold else FontWeight.Normal,
                        color =
                            if (!isCategoryActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                    )
                },
                leadingIcon = {
                    if (!isCategoryActive) {
                        Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Outlined.Category, contentDescription = null)
                    }
                },
                onClick = {
                    showMenu = false
                    categorySearch = ""
                    onSelectCategory(null)
                },
            )

            if (categories.size > 7) {
                OutlinedTextField(
                    value = categorySearch,
                    onValueChange = { categorySearch = it },
                    placeholder = { Text("Search categories...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                )
            }

            if (visibleCategories.isNotEmpty()) {
                HorizontalDivider()
            }

            visibleCategories.forEach { cat ->
                val isSelected = cat.id == activeCategoryId
                val catDisplayName = cat.displayName?.takeIf { it.isNotBlank() } ?: cat.name
                DropdownMenuItem(
                    text = {
                        Text(
                            text = catDisplayName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        )
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                        } else {
                            Icon(imageVector = Icons.Outlined.Category, contentDescription = null)
                        }
                    },
                    onClick = {
                        showMenu = false
                        categorySearch = ""
                        onSelectCategory(cat.id)
                    },
                )
            }
        }
    }
}
