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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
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
                    Text("Search Builder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = false).pageUpDownScroll(listState, autoFocus = false),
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
                                            this[index] = condition.copy(entity = newEntity, attribute = newAttr, operator = newOp, value = defaultVal)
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
                                    val field = if (rawField.contains(" ")) "`$rawField`" else rawField
                                    val isListOp = cond.operator == "IN" || cond.operator == "NOT IN"
                                    val v = if (isListOp) "(${cond.value})" else "\"${cond.value}\""
                                    val conditionStr =
                                        if (cond.attribute.equals("Free Text", ignoreCase = true) || rawField == "free_text") {
                                            "\"${cond.value}\""
                                        } else if (cond.operator == "IS NULL" || cond.operator == "IS NOT NULL") {
                                            "$field ${cond.operator}"
                                        } else {
                                            "$field ${cond.operator} $v"
                                        }
                                    "$conditionStr ${if (cond !== previousConditions.last()) cond.logicalOp else ""}"
                                }.trim()

                            if (condition.operator == "IS NULL" || condition.operator == "IS NOT NULL") {
                                Spacer(modifier = Modifier.weight(2f))
                            } else if (field == "status") {
                                SimpleDropdown(
                                    options = listOf("OWNED", "WANTED", "SOLD", "TRADED", "IN_TRANSIT"),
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

                            IconButton(onClick = {
                                conditions = conditions.toMutableList().apply { removeAt(index) }
                                // Ensure we have at least one empty condition if deleted all
                                if (conditions.isEmpty()) {
                                    conditions = listOf(SearchCondition())
                                }
                            }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove Condition")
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            conditions = conditions + SearchCondition()
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add Condition")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Condition")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        var filterMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            TextButton(
                                onClick = { filterMenuExpanded = true },
                                enabled = savedFilters.isNotEmpty(),
                            ) {
                                Icon(
                                    Icons.Outlined.CollectionsBookmark,
                                    contentDescription = "Add Saved Filter",
                                )
                                Spacer(modifier = Modifier.width(4.dp))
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
                        TextButton(onClick = {
                            conditions = listOf(SearchCondition())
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (matchCount != null) {
                        Text(
                            text = if (matchCount == -1L) "Invalid Query" else "$matchCount items matched",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (matchCount == -1L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row {
                        TextButton(onClick = onDismissRequest) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(onClick = {
                            onApplyQuery(currentQueryStr)
                            onDismissRequest()
                        }) {
                            Text("Apply Search")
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
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(8.dp),
        ) {
            Text(selected, maxLines = 1)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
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

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            singleLine = true,
            trailingIcon = {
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
                        )
                    }
                } else {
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
                            Icons.Outlined.ArrowDropDown,
                            contentDescription = "Toggle suggestions",
                        )
                    }
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { textFieldWidth = it.width }
                    .onFocusChanged { focusState ->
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
            placeholder = { Text(placeholder) },
        )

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
