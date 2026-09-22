package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.visible_fields
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsEvents
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsState
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.TableColumn
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Reorderable fields list and "Add Field" menu for Table and Card layouts.
 *
 * @param state The column settings state containing visible and available columns.
 * @param events The column settings events for reordering and configuring columns.
 * @param modifier The layout modifier.
 */
@Composable
fun ColumnSettingsFieldsSection(
    state: ColumnSettingsState,
    events: ColumnSettingsEvents,
    modifier: Modifier = Modifier,
) {
    val lazyListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            val displayColumns = state.visibleColumns
            val fromCol = displayColumns.getOrNull(from.index)
            val toCol = displayColumns.getOrNull(to.index)
            if (fromCol != null && toCol != null) {
                events.onReorder(
                    state.availableColumns.indexOf(fromCol),
                    state.availableColumns.indexOf(toCol),
                )
            }
        }

    var fieldsExpanded by remember { mutableStateOf(true) }

    Column(modifier = modifier) {
        if (state.layoutMode == LayoutMode.CARD) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { fieldsExpanded = !fieldsExpanded }
                        .padding(vertical = Dimens.paddingSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(Res.string.visible_fields), style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (fieldsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (fieldsExpanded) "Collapse" else "Expand",
                )
            }
        } else {
            fieldsExpanded = true
        }

        AnimatedVisibility(
            visible = fieldsExpanded,
            modifier = Modifier.weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Box {
                        var addMenuExpanded by remember { mutableStateOf(false) }
                        TooltipIconButton(text = "Add Field", onClick = { addMenuExpanded = true }) {
                            Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add Field")
                        }

                        DropdownMenu(
                            expanded = addMenuExpanded,
                            onDismissRequest = { addMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 400.dp),
                        ) {
                            val addableColumnsList =
                                state.availableColumns.filter {
                                    !state.visibleColumns.contains(it)
                                }.sortedBy { it.title.lowercase() }
                            if (addableColumnsList.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No more fields to add") },
                                    onClick = { addMenuExpanded = false },
                                )
                            } else {
                                addableColumnsList.forEach { col ->
                                    DropdownMenuItem(
                                        text = { Text("  + ${col.title}") },
                                        onClick = {
                                            events.onToggle(col)
                                            addMenuExpanded = false
                                        },
                                    )
                                }
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("  + Spacer") },
                                onClick = {
                                    events.onAddSpacer()
                                    addMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                val displayColumns = state.visibleColumns

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f),
                ) {
                    itemsIndexed(displayColumns, key = { _, col -> col.id }) { _, column ->
                        ReorderableItem(reorderableState, key = column.id) { isDragging ->
                            val isChecked = state.visibleColumns.contains(column)

                            val titleEligibleColumns =
                                if (state.layoutMode == LayoutMode.TABLE) {
                                    state.visibleColumns.filter { it.internalName != "variant" }
                                } else {
                                    state.visibleColumns.filter {
                                        it.internalName != "variant" && it.internalName != "image"
                                    }
                                }
                            val titleEligibleIndex = titleEligibleColumns.indexOf(column)

                            val isTitleField =
                                if (titleEligibleIndex >= 0) {
                                    if (state.layoutMode == LayoutMode.TABLE) {
                                        titleEligibleIndex < state.tableTitleFieldCount
                                    } else {
                                        titleEligibleIndex < state.cardTitleFieldCount
                                    }
                                } else {
                                    false
                                }
                            val isRepeatedInBody =
                                if (state.layoutMode == LayoutMode.TABLE) {
                                    state.tableRepeatedTitleColumnIds.contains(column.id)
                                } else {
                                    state.cardRepeatedTitleColumnIds.contains(column.id)
                                }

                            val weight = state.columnWeights[column.id] ?: column.weight
                            val align = state.columnAlignments[column.id] ?: column.alignment
                            val abbreviation = state.columnAbbreviations[column.id]
                            val mapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
                            val wrap =
                                state.columnWraps[column.id]
                                    ?: state.columnWraps[column.internalName]
                                    ?: mapping?.let { state.columnWraps[it] }
                                    ?: column.wrap
                            val reserveSpace =
                                state.columnReserveSpaces[column.id]
                                    ?: state.columnReserveSpaces[column.internalName]
                                    ?: mapping?.let { state.columnReserveSpaces[it] }
                                    ?: column.reserveSpace

                            ColumnSettingsRow(
                                column = column,
                                isChecked = isChecked,
                                isTitleField = isTitleField,
                                isRepeatedInBody = isRepeatedInBody,
                                weight = weight,
                                align = align,
                                abbreviation = abbreviation,
                                wrap = wrap,
                                reserveSpace = reserveSpace,
                                isCardLayout = state.layoutMode == LayoutMode.CARD,
                                isDragging = isDragging,
                                showAdvancedSettings = state.layoutMode == LayoutMode.TABLE,
                                dragHandleModifier = Modifier.draggableHandle(),
                                onColumnToggle = events.onToggle,
                                onToggleRepeatInBody = { col ->
                                    if (state.layoutMode == LayoutMode.TABLE) {
                                        events.onToggleTableRepeatTitleColumn(col)
                                    } else {
                                        events.onToggleCardRepeatTitleColumn(col)
                                    }
                                },
                                onColumnWeightChange = events.onWeightChange,
                                onColumnAlignmentToggle = events.onAlignmentToggle,
                                onAbbreviationChange = events.onAbbreviationChange,
                                onWrapChange = events.onWrapChange,
                                onReserveSpaceChange = events.onReserveSpaceChange,
                            )
                        }
                    }
                }
            }
        }
    }
}
