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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.removeCascadingFilters

/**
 * Represents a single search condition in the advanced search builder.
 *
 * @property entity The entity type (e.g., "Item", "Country").
 * @property attribute The specific attribute of the entity to search on.
 * @property operator The comparison operator (e.g., "=", "LIKE").
 * @property value The value to compare against.
 * @property logicalOp The logical operator connecting this condition to the next one (e.g., "AND", "OR").
 */
data class SearchCondition(
    var entity: String = "Item",
    var attribute: String = "Title",
    var operator: String = "=",
    var value: String = "",
    // the operator connecting to the next row
    var logicalOp: String = "AND",
)

/**
 * A dialog for building advanced search queries with multiple conditions.
 *
 * @param initialQuery The initial search query string to parse and display.
 * @param onDismissRequest Callback invoked when the user dismisses the dialog.
 * @param onApplyQuery Callback invoked with the final query string when the user applies the search.
 * @param fetchSuggestions Optional callback to fetch autocomplete suggestions for a given field and context.
 * @param fetchMatchCount Optional callback to fetch the number of items matching the current query.
 * @param dynamicDetailFields A list of dynamic detail fields to include in the search options.
 * @param showInventoryFields True to include inventory-specific search fields.
 * @param savedFilters List of saved filters available to be inserted into the search builder.
 */
@Composable
fun AdvancedSearchDialog(
    initialQuery: String = "",
    onDismissRequest: () -> Unit,
    onApplyQuery: (String) -> Unit,
    fetchSuggestions: (suspend (String, String) -> List<String>)? = null,
    fetchMatchCount: (suspend (String) -> Long)? = null,
    dynamicDetailFields: List<String> = emptyList(),
    showInventoryFields: Boolean = false,
    savedFilters: List<SavedDatasetModel> = emptyList(),
) {
    val fieldGroups =
        remember(dynamicDetailFields, showInventoryFields) {
            SearchBuilderHelper.getFieldGroups(dynamicDetailFields, showInventoryFields)
        }

    val operators = SearchBuilderHelper.OPERATORS
    val logicalOps = SearchBuilderHelper.LOGICAL_OPS

    val initialConditions =
        remember(initialQuery) {
            SearchBuilderHelper.parseQueryToConditions(initialQuery, fieldGroups)
        }

    var conditions by remember(initialConditions) { mutableStateOf(initialConditions) }

    val currentQueryStr =
        remember(conditions) {
            SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        }

    var matchCount by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(currentQueryStr) {
        if (currentQueryStr.isNotBlank() && fetchMatchCount != null) {
            matchCount = fetchMatchCount(currentQueryStr)
        } else {
            matchCount = null
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            modifier =
                Modifier
                    .width(900.dp)
                    .heightIn(max = 760.dp)
                    .padding(16.dp)
                    .dialogKeyboardShortcuts(
                        onDismiss = onDismissRequest,
                        onConfirm = {
                            onApplyQuery(currentQueryStr)
                            onDismissRequest()
                        },
                    ),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.FilterAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Search Builder",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (matchCount != null) {
                                    val isInvalid = matchCount == -1L
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color =
                                            if (isInvalid) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                    ) {
                                        Text(
                                            text = if (isInvalid) "Invalid Query" else "$matchCount items matched",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color =
                                                if (isInvalid) {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Construct multi-condition queries with field suggestions and instant AST validation",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismissRequest,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Body Area
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Column Headers
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "GROUP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FIELD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "OPERATOR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SEARCH VALUE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(2f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CONNECTOR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(40.dp)) // For delete icon alignment
                    }

                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .pageUpDownScroll(listState, autoFocus = false),
                    ) {
                        itemsIndexed(conditions) { index, condition ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Entity
                                SimpleDropdown(
                                    options = fieldGroups.keys.toList(),
                                    selected = condition.entity,
                                    onSelected = { newEntity ->
                                        val newAttr = fieldGroups[newEntity]?.keys?.firstOrNull() ?: ""
                                        val newField = fieldGroups[newEntity]?.get(newAttr)
                                        val defaultVal = if (newField == "status") "OWNED" else ""
                                        val allowedOps = SearchBuilderHelper.getOperatorsForField(newEntity, newAttr)
                                        val newOp = if (condition.operator in allowedOps) condition.operator else allowedOps.first()
                                        conditions =
                                            conditions.toMutableList().apply {
                                                this[index] =
                                                    condition.copy(
                                                        entity = newEntity,
                                                        attribute = newAttr,
                                                        operator = newOp,
                                                        value = defaultVal,
                                                    )
                                            }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Attribute
                                val attrOptions = fieldGroups[condition.entity]?.keys?.toList() ?: emptyList()
                                SimpleDropdown(
                                    options = attrOptions,
                                    selected = condition.attribute,
                                    onSelected = { newAttr ->
                                        val newField = fieldGroups[condition.entity]?.get(newAttr)
                                        val defaultVal = if (newField == "status") "OWNED" else ""
                                        val allowedOps = SearchBuilderHelper.getOperatorsForField(condition.entity, newAttr)
                                        val newOp = if (condition.operator in allowedOps) condition.operator else allowedOps.first()
                                        conditions =
                                            conditions.toMutableList().apply {
                                                this[index] = condition.copy(attribute = newAttr, operator = newOp, value = defaultVal)
                                            }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Operator
                                val rowOperators = SearchBuilderHelper.getOperatorsForField(condition.entity, condition.attribute)
                                SimpleDropdown(
                                    options = rowOperators,
                                    selected = if (condition.operator in rowOperators) condition.operator else rowOperators.first(),
                                    onSelected = { newOp ->
                                        conditions = conditions.toMutableList().apply { this[index] = condition.copy(operator = newOp) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Value
                                val field = fieldGroups[condition.entity]?.get(condition.attribute) ?: "title"
                                val previousConditions = conditions.take(index)
                                val previousQueryString =
                                    previousConditions.joinToString(" ") { cond ->
                                        val rawField = cond.attribute
                                        val colField = if (rawField.contains(" ")) "`$rawField`" else rawField
                                        val isListOp = cond.operator == "IN" || cond.operator == "NOT IN"
                                        val v = if (isListOp) "(${cond.value})" else "\"${cond.value}\""
                                        val conditionStr =
                                            if (cond.attribute.equals("Free Text", ignoreCase = true) || rawField == "free_text") {
                                                "\"${cond.value}\""
                                            } else if (cond.operator == "IS NULL" || cond.operator == "IS NOT NULL") {
                                                "$colField ${cond.operator}"
                                            } else {
                                                "$colField ${cond.operator} $v"
                                            }
                                        "$conditionStr ${if (cond !== previousConditions.last()) cond.logicalOp else ""}"
                                    }.trim()

                                if (condition.operator == "IS NULL" || condition.operator == "IS NOT NULL") {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                        modifier = Modifier.weight(2f).height(40.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.CenterStart,
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Text(
                                                text = "No value required",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            )
                                        }
                                    }
                                } else if (field == "status" && condition.operator != "IN" && condition.operator != "NOT IN") {
                                    SimpleDropdown(
                                        options = SearchBuilderHelper.INVENTORY_STATUS_OPTIONS,
                                        selected = condition.value.ifBlank { "OWNED" },
                                        onSelected = { newVal ->
                                            conditions = conditions.toMutableList().apply { this[index] = condition.copy(value = newVal) }
                                        },
                                        modifier = Modifier.weight(2f),
                                    )
                                } else {
                                    ValueFieldWithSuggestions(
                                        value = condition.value,
                                        onValueChange = { newVal ->
                                            conditions = conditions.toMutableList().apply { this[index] = condition.copy(value = newVal) }
                                        },
                                        field = field,
                                        previousConditionsStr = previousQueryString,
                                        fetchSuggestions = fetchSuggestions,
                                        placeholder =
                                            if (condition.attribute.equals("Free Text", ignoreCase = true) || field == "free_text") {
                                                "Keywords (e.g. Machin 14p)"
                                            } else if (condition.operator == "IN" || condition.operator == "NOT IN") {
                                                "(Val1, Val2)"
                                            } else {
                                                "Value"
                                            },
                                        modifier = Modifier.weight(2f),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))

                                if (index < conditions.size - 1) {
                                    // Logical Operator to next
                                    SimpleDropdown(
                                        options = logicalOps,
                                        selected = condition.logicalOp,
                                        onSelected = { newLogOp ->
                                            conditions = conditions.toMutableList().apply { this[index] = condition.copy(logicalOp = newLogOp) }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                IconButton(
                                    onClick = {
                                        conditions = conditions.toMutableList().apply { removeAt(index) }
                                        // Ensure we have at least one empty condition if deleted all
                                        if (conditions.isEmpty()) {
                                            conditions = listOf(SearchCondition())
                                        }
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove Condition",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Structured Action Toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    conditions = conditions + SearchCondition()
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Condition")
                            }

                            var filterMenuExpanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton(
                                    onClick = { filterMenuExpanded = true },
                                    enabled = savedFilters.isNotEmpty(),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.CollectionsBookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Saved Filter")
                                }

                                if (savedFilters.isNotEmpty()) {
                                    DropdownMenu(
                                        expanded = filterMenuExpanded,
                                        onDismissRequest = { filterMenuExpanded = false },
                                        modifier = Modifier.heightIn(max = 350.dp),
                                    ) {
                                        savedFilters.forEach { filter ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(filter.name, style = MaterialTheme.typography.bodyMedium)
                                                        val cleanQuery = removeCascadingFilters(filter.queryString).trim()
                                                        if (cleanQuery.isNotBlank() && cleanQuery != filter.name) {
                                                            Text(
                                                                cleanQuery,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    filterMenuExpanded = false
                                                    val cleanQuery = removeCascadingFilters(filter.queryString)
                                                    val parsed = SearchBuilderHelper.parseQueryToConditions(cleanQuery, fieldGroups)
                                                    conditions = SearchBuilderHelper.appendConditions(conditions, parsed)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (conditions.size > 1 || conditions.first().value.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    conditions = listOf(SearchCondition())
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear All")
                            }
                        }
                    }

                    // Live Query Syntax Preview Bar
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Query Preview:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = currentQueryStr.ifBlank { "(matches all items)" },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color =
                                    if (currentQueryStr.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                maxLines = 2,
                            )
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (matchCount != null) {
                            val isInvalid = matchCount == -1L
                            Text(
                                text = if (isInvalid) "Invalid Query expression" else "$matchCount matching items",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color =
                                    if (isInvalid) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    onApplyQuery(currentQueryStr)
                                    onDismissRequest()
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("Apply Search")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A simple dropdown menu component for selecting an option from a list.
 *
 * @param options The list of options to display.
 * @param selected The currently selected option.
 * @param onSelected Callback invoked when an option is selected.
 * @param modifier The modifier to apply to this component.
 */
@Composable
fun SimpleDropdown(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(40.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

/**
 * A text field component with autocomplete suggestions for values.
 *
 * @param value The current value in the text field.
 * @param onValueChange Callback invoked when the value changes.
 * @param field The field being searched on (used for fetching suggestions).
 * @param previousConditionsStr The previous query string context (used for fetching context-aware suggestions).
 * @param fetchSuggestions Callback to fetch autocomplete suggestions.
 * @param placeholder The placeholder text to display when empty.
 * @param modifier The modifier to apply to this component.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun ValueFieldWithSuggestions(
    value: String,
    onValueChange: (String) -> Unit,
    field: String,
    previousConditionsStr: String,
    fetchSuggestions: (suspend (String, String) -> List<String>)?,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var suggestions by remember(field, previousConditionsStr) { mutableStateOf<List<String>>(emptyList()) }
    var selectedIndex by remember { mutableStateOf(-1) }
    var textFieldWidth by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val filteredSuggestions =
        remember(suggestions, value) {
            suggestions.filter { it.contains(value, ignoreCase = true) }
        }

    LaunchedEffect(filteredSuggestions) {
        selectedIndex = -1
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0 && filteredSuggestions.isNotEmpty()) {
            val itemHeightPx = with(density) { 48.dp.toPx() }
            val targetScroll = (selectedIndex * itemHeightPx).toInt()
            val viewportHeightPx = with(density) { 240.dp.toPx() }
            if (targetScroll < scrollState.value) {
                scrollState.scrollTo(targetScroll)
            } else if (targetScroll + itemHeightPx > scrollState.value + viewportHeightPx) {
                scrollState.scrollTo((targetScroll + itemHeightPx - viewportHeightPx).toInt())
            }
        }
    }

    var isFocused by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border =
                BorderStroke(
                    width = 1.dp,
                    color =
                        if (isFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                        },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .onSizeChanged { textFieldWidth = it.width },
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = {
                        onValueChange(it)
                        expanded = true
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isFocused = focusState.isFocused
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        if (fetchSuggestions != null) {
                                            val results = fetchSuggestions(field, previousConditionsStr)
                                            suggestions = results
                                            if (results.isNotEmpty()) {
                                                expanded = true
                                            }
                                        }
                                    }
                                } else {
                                    // Small delay to allow clicking a dropdown item
                                    coroutineScope.launch {
                                        kotlinx.coroutines.delay(150)
                                        expanded = false
                                    }
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                if (expanded && filteredSuggestions.isNotEmpty()) {
                                    when (event.key) {
                                        Key.DirectionDown -> {
                                            selectedIndex = (selectedIndex + 1).coerceAtMost(filteredSuggestions.size - 1)
                                            true
                                        }
                                        Key.DirectionUp -> {
                                            selectedIndex = (selectedIndex - 1).coerceAtLeast(0)
                                            true
                                        }
                                        Key.Enter, Key.NumPadEnter -> {
                                            if (selectedIndex in filteredSuggestions.indices) {
                                                onValueChange(filteredSuggestions[selectedIndex])
                                                expanded = false
                                                selectedIndex = -1
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        Key.Escape -> {
                                            expanded = false
                                            selectedIndex = -1
                                            true
                                        }
                                        else -> false
                                    }
                                } else if (!expanded && event.key == Key.DirectionDown && filteredSuggestions.isNotEmpty()) {
                                    expanded = true
                                    selectedIndex = 0
                                    true
                                } else {
                                    false
                                }
                            },
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 2.dp),
                ) {
                    if (value.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onValueChange("")
                                selectedIndex = -1
                            },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Clear,
                                contentDescription = "Clear value",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (!expanded && suggestions.isEmpty() && fetchSuggestions != null) {
                                coroutineScope.launch {
                                    val results = fetchSuggestions(field, previousConditionsStr)
                                    suggestions = results
                                    expanded = results.isNotEmpty()
                                }
                            } else {
                                expanded = !expanded
                            }
                        },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            if (expanded) Icons.Outlined.ArrowDropUp else Icons.Outlined.ArrowDropDown,
                            contentDescription = "Toggle suggestions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (expanded && filteredSuggestions.isNotEmpty()) {
            val textFieldWidthDp = with(density) { textFieldWidth.toDp() }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier =
                    Modifier
                        .width(textFieldWidthDp)
                        .heightIn(max = 240.dp),
                properties = PopupProperties(focusable = false),
                scrollState = scrollState,
            ) {
                filteredSuggestions.forEachIndexed { idx, option ->
                    val isSelected = idx == selectedIndex
                    DropdownMenuItem(
                        text = {
                            Text(
                                option,
                                color =
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                            )
                        },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                            selectedIndex = -1
                        },
                        modifier =
                            if (isSelected) {
                                Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                            } else {
                                Modifier
                            },
                    )
                }
            }
        }
    }
}
