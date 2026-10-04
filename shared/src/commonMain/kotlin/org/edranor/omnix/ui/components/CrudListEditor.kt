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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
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
 * Generic CRUD List Editor component to remove duplication across reference data screens.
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
    dialogContent: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    if (headerContent != null) {
                        Spacer(modifier = Modifier.width(Dimens.spacingMedium))
                        headerContent()
                    }
                }
                if (onAddClick != null) {
                    TooltipIconButton(text = stringResource(Res.string.add), onClick = onAddClick) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium)
                            .pageUpDownScroll(listState),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            columns.forEach { col ->
                                Text(col.header, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(col.weight))
                            }
                            if (onEditClick != null || onDeleteClick != null || customActions != null) {
                                Text(
                                    stringResource(Res.string.actions),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(actionsWeight),
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                    items(items) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            columns.forEach { col ->
                                Box(modifier = Modifier.weight(col.weight)) {
                                    col.cellContent(item)
                                }
                            }
                            if (onEditClick != null || onDeleteClick != null || customActions != null) {
                                Row(modifier = Modifier.weight(actionsWeight), horizontalArrangement = Arrangement.End) {
                                    customActions?.invoke(this, item)
                                    if (onEditClick != null) {
                                        TooltipIconButton(
                                            text = stringResource(Res.string.edit),
                                            onClick = { onEditClick(item) },
                                        ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                    }
                                    if (onDeleteClick != null) {
                                        TooltipIconButton(
                                            text = stringResource(Res.string.delete),
                                            onClick = { onDeleteClick(item) },
                                        ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    dialogContent()
}
