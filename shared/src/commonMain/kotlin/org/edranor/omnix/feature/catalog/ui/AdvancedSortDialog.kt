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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.ui.components.pageUpDownScroll
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Represents a single sort condition in the advanced sort builder.
 *
 * @property entity The entity type being sorted (e.g., "Item").
 * @property attribute The specific attribute of the entity to sort by.
 * @property isAscending True if sorting in ascending order, false for descending.
 * @property id A unique identifier for this sort condition.
 */
data class SortCondition(
    val entity: String = "Item",
    val attribute: String = "Title",
    val isAscending: Boolean = true,
    val id: Long = kotlin.random.Random.nextLong(),
)

/**
 * A dialog for building advanced sort queries with multiple sort conditions.
 *
 * @param initialSortQuery The initial sort query string to parse and display.
 * @param onDismissRequest Callback invoked when the user dismisses the dialog.
 * @param onApplySort Callback invoked with the final sort query string when the user applies the sort.
 * @param dynamicDetailFields A list of dynamic detail fields to include in the sort options.
 */
@Composable
fun AdvancedSortDialog(
    initialSortQuery: String = "",
    onDismissRequest: () -> Unit,
    onApplySort: (String) -> Unit,
    dynamicDetailFields: List<String> = emptyList(),
    showInventoryFields: Boolean = false,
) {
    val fieldGroups =
        remember(dynamicDetailFields, showInventoryFields) {
            val detailsMap = dynamicDetailFields.distinct().sorted().associateWith { it }

            val groups =
                mutableMapOf(
                    "Item" to
                        mapOf(
                            "Title" to "title",
                            "Year" to "year",
                            "Issued" to "issued",
                            "Face Value" to "face_value",
                            "Face Value Num" to "face_value_num",
                            "Catalog Code" to "catalog.code",
                        ),
                    "Country" to
                        mapOf(
                            "Display Name" to "country.display_name",
                            "Name" to "country.name",
                            "Code" to "country.code",
                            "Short Name" to "country.short_name",
                        ),
                    "Source" to
                        mapOf(
                            "Name" to "source.name",
                            "Code" to "source.code",
                            "Source Ref" to "source.ref",
                        ),
                    "Details" to detailsMap,
                )

            if (showInventoryFields) {
                groups["Inventory"] =
                    mapOf(
                        "Status" to "status",
                        "Purchase Price" to "purchase_price",
                        "Acquisition Date" to "acquisition_date",
                        "Quantity" to "quantity",
                        "Location" to "location_name",
                        "Condition" to "condition_code",
                        "Condition Code" to "condition_code",
                        "Condition Name" to "condition_name",
                    )
            }

            groups.toMap()
        }

    val directions = listOf("Ascending" to true, "Descending" to false)

    val initialConditions =
        remember(initialSortQuery) {
            if (initialSortQuery.isBlank()) {
                listOf(SortCondition())
            } else {
                val parsed = org.edranor.omnix.domain.query.SortParser(initialSortQuery).parse()
                if (parsed.isEmpty()) {
                    listOf(SortCondition())
                } else {
                    parsed.map { sortExpr ->
                        var foundEntity = "Item"
                        var foundAttr = sortExpr.field
                        val cleanSortField =
                            sortExpr.field.trim()
                                .removeSurrounding("`")
                                .removeSurrounding("\"")
                                .removePrefix("i.")
                                .removePrefix("riv.")
                                .removePrefix("details.")
                                .trim()
                        outer@ for ((entity, attrs) in fieldGroups) {
                            for ((attr, field) in attrs) {
                                if (matchesSortField(field, cleanSortField) || matchesSortField(attr, cleanSortField)) {
                                    foundEntity = entity
                                    foundAttr = attr
                                    break@outer
                                }
                            }
                        }
                        SortCondition(
                            entity = foundEntity,
                            attribute = foundAttr,
                            isAscending = sortExpr.isAscending,
                        )
                    }
                }
            }
        }

    var conditions by remember(initialConditions) { mutableStateOf(initialConditions) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.padding(16.dp).widthIn(max = 1000.dp).fillMaxWidth(),
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sort Builder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val lazyListState = rememberLazyListState()
                val reorderableState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        conditions =
                            conditions.toMutableList().apply {
                                add(to.index, removeAt(from.index))
                            }
                    }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f, fill = false).pageUpDownScroll(lazyListState, autoFocus = false),
                ) {
                    itemsIndexed(conditions, key = { _, condition -> condition.id }) { index, condition ->
                        ReorderableItem(reorderableState, key = condition.id) { isDragging ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(),
                                ) {
                                    Icon(Icons.Outlined.DragIndicator, contentDescription = "Reorder")
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                // Entity
                                SimpleDropdown(
                                    options = fieldGroups.keys.toList(),
                                    selected = condition.entity,
                                    onSelected = { newEntity ->
                                        val newAttr = fieldGroups[newEntity]?.keys?.firstOrNull() ?: ""
                                        conditions =
                                            conditions.toMutableList().apply {
                                                this[index] = condition.copy(entity = newEntity, attribute = newAttr)
                                            }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                // Attribute
                                val attrOptions = fieldGroups[condition.entity]?.keys?.toList() ?: emptyList()
                                SimpleDropdown(
                                    options = attrOptions,
                                    selected = condition.attribute,
                                    onSelected = { newAttr ->
                                        conditions = conditions.toMutableList().apply { this[index] = condition.copy(attribute = newAttr) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Direction
                                val selectedDirLabel = if (condition.isAscending) "Ascending" else "Descending"
                                SimpleDropdown(
                                    options = directions.map { it.first },
                                    selected = selectedDirLabel,
                                    onSelected = { newDirLabel ->
                                        val newIsAscending = directions.find { it.first == newDirLabel }?.second ?: true
                                        conditions =
                                            conditions.toMutableList().apply {
                                                this[index] = condition.copy(isAscending = newIsAscending)
                                            }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(onClick = {
                                    conditions = conditions.toMutableList().apply { removeAt(index) }
                                    if (conditions.isEmpty()) {
                                        conditions = listOf(SortCondition())
                                    }
                                }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove Condition")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        conditions = conditions + SortCondition()
                    }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Condition")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Condition")
                    }

                    if (conditions.size > 1) {
                        TextButton(onClick = {
                            conditions = listOf(SortCondition())
                        }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear All")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(onClick = {
                        val queryStr =
                            conditions.filter { it.attribute.isNotBlank() }.joinToString(", ") { cond ->
                                val rawField = fieldGroups[cond.entity]?.get(cond.attribute) ?: cond.attribute
                                val actualField = if (rawField.contains(" ")) "`$rawField`" else rawField
                                val dir = if (cond.isAscending) "ASC" else "DESC"
                                "$actualField $dir"
                            }
                        onApplySort(queryStr)
                        onDismissRequest()
                    }) {
                        Text("Apply Sort")
                    }
                }
            }
        }
    }
}

private fun matchesSortField(
    candidate: String,
    target: String,
): Boolean {
    if (candidate.equals(target, ignoreCase = true)) return true
    val normCandidate = candidate.replace(".", " ").replace("_", " ")
    val normTarget = target.replace(".", " ").replace("_", " ")
    return normCandidate.equals(normTarget, ignoreCase = true)
}
