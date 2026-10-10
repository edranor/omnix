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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/**
 * Column definition for a generic CRUD data table.
 *
 * @param T The item model type.
 * @property header Header label text for this column.
 * @property weight Flex layout weight determining relative column width.
 * @property cellContent Composable lambda rendering the cell content for an item.
 */
data class CrudColumn<T>(
    val header: String,
    val weight: Float,
    val cellContent: @Composable (T) -> Unit,
)

/**
 * Generic CRUD List Editor component supporting full-width airy list mode and focused Breadcrumb Drill-Down detail mode.
 *
 * @param T The item model type.
 * @param title Title of the CRUD section.
 * @param items List of records.
 * @param columns Column definitions for table rendering.
 * @param actionsWeight Flex weight for the actions column.
 * @param onAddClick Optional callback for adding a new item.
 * @param onEditClick Optional callback for editing an existing item.
 * @param onDeleteClick Optional callback for deleting an item.
 * @param customActions Optional composable slot for additional per-row action buttons.
 * @param headerContent Optional composable slot next to the title.
 * @param dialogContent Composable slot for legacy or modal dialogs (e.g. Delete confirmations).
 * @param inspectorContent Composable slot for the detail editor panel (rendered full-screen in drill-down mode).
 * @param selectedItem Currently selected record to highlight in the table.
 * @param onRowClick Optional callback when clicking a table row.
 * @param inspectorWidth Optional width of the inspector panel (preserved for compatibility).
 * @param searchFilterEnabled Whether the quick search filter box is enabled.
 * @param filterPredicate Optional custom predicate for filtering items by the query string.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun <T> CrudListEditor(
    title: String,
    items: List<T>,
    columns: List<CrudColumn<T>>,
    actionsWeight: Float = 1f,
    onAddClick: (() -> Unit)? = null,
    onEditClick: ((T) -> Unit)? = null,
    onDeleteClick: ((T) -> Unit)? = null,
    customActions: @Composable (androidx.compose.foundation.layout.RowScope.(T) -> Unit)? = null,
    headerContent: @Composable (() -> Unit)? = null,
    dialogContent: @Composable () -> Unit = {},
    inspectorContent: (@Composable () -> Unit)? = null,
    selectedItem: T? = null,
    onRowClick: ((T) -> Unit)? = null,
    inspectorWidth: Dp = 380.dp,
    searchFilterEnabled: Boolean = true,
    filterPredicate: ((T, String) -> Boolean)? = null,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredItems =
        remember(items, searchQuery, filterPredicate) {
            if (searchQuery.isBlank()) {
                items
            } else {
                val query = searchQuery.trim()
                items.filter { item ->
                    filterPredicate?.invoke(item, query) ?: item.toString().contains(query, ignoreCase = true)
                }
            }
        }

    Box(modifier = Modifier.fillMaxSize()) {
        if (inspectorContent != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(),
                ) {
                    inspectorContent()
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            val countText =
                                if (searchFilterEnabled && searchQuery.isNotBlank()) {
                                    "${filteredItems.size}/${items.size}"
                                } else {
                                    "${items.size}"
                                }
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (headerContent != null) {
                            Spacer(modifier = Modifier.width(Dimens.spacingMedium))
                            headerContent()
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (searchFilterEnabled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.width(220.dp).height(36.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Filter records...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle =
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .semantics { contentDescription = "Search filter" },
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(20.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear search",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (onAddClick != null) {
                            FilledTonalButton(
                                onClick = onAddClick,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(Res.string.add), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    columns.forEach { col ->
                        Text(
                            text = col.header.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(col.weight),
                        )
                    }
                    if (onEditClick != null || onDeleteClick != null || customActions != null) {
                        Text(
                            text = stringResource(Res.string.actions).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(actionsWeight),
                            textAlign = TextAlign.End,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .pageUpDownScroll(listState),
                ) {
                    items(filteredItems) { item ->
                        val isSelected = selectedItem == item
                        Surface(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = onRowClick != null || onEditClick != null) {
                                        (onRowClick ?: onEditClick)?.invoke(item)
                                    },
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    Color.Transparent
                                },
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProvideTextStyle(
                                    value =
                                        MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                ) {
                                    columns.forEachIndexed { index, col ->
                                        Box(
                                            modifier = Modifier.weight(col.weight),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            if (index == 0) {
                                                ProvideTextStyle(
                                                    value =
                                                        MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        ),
                                                ) {
                                                    col.cellContent(item)
                                                }
                                            } else {
                                                col.cellContent(item)
                                            }
                                        }
                                    }
                                }
                                if (onEditClick != null || onDeleteClick != null || customActions != null) {
                                    Row(
                                        modifier = Modifier.weight(actionsWeight),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        customActions?.invoke(this, item)
                                        if (onEditClick != null) {
                                            TooltipIconButton(
                                                text = "Edit",
                                                onClick = { onEditClick(item) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Edit,
                                                    contentDescription = "Edit",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        if (onDeleteClick != null) {
                                            TooltipIconButton(
                                                text = "Delete",
                                                onClick = { onDeleteClick(item) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                }
            }
        }

        dialogContent()
    }
}
