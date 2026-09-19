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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.ui.components.pageUpDownScroll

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

    val operators = listOf("=", "!=", "<", ">", "<=", ">=", "LIKE", "STARTSWITH", "ENDSWITH", "INCLUDES", "IN", "IS NULL", "IS NOT NULL")
    val logicalOps = listOf("AND", "OR")

    val initialConditions =
        remember(initialQuery) {
            if (initialQuery.isBlank()) {
                listOf(SearchCondition())
            } else {
                try {
                    val ast =
                        org.edranor.omnix.domain.query.QueryParser(initialQuery).parse()
                            ?: return@remember listOf(SearchCondition())

                    fun flattenToConditions(
                        expr: org.edranor.omnix.domain.query.QueryExpr,
                        logOp: String = "",
                    ): List<SearchCondition> {
                        return when (expr) {
                            is org.edranor.omnix.domain.query.QueryExpr.And ->
                                flattenToConditions(expr.left, "AND") + flattenToConditions(expr.right, logOp)
                            is org.edranor.omnix.domain.query.QueryExpr.Or ->
                                flattenToConditions(expr.left, "OR") + flattenToConditions(expr.right, logOp)
                            is org.edranor.omnix.domain.query.QueryExpr.Condition -> {
                                var foundEntity = "Item"
                                var foundAttr = "Title"
                                for ((entity, attrs) in fieldGroups) {
                                    for ((attr, field) in attrs) {
                                        val normalizedExprField = expr.field.replace("`", "").trim()
                                        if (field.equals(normalizedExprField, ignoreCase = true) ||
                                            attr.equals(normalizedExprField, ignoreCase = true)
                                        ) {
                                            foundEntity = entity
                                            foundAttr = attr
                                            break
                                        }
                                    }
                                    if (foundAttr != "Title") break // Stop if found
                                }
                                val displayValue =
                                    if (expr.value is Double && expr.value % 1.0 == 0.0) {
                                        expr.value.toLong().toString()
                                    } else if (expr.value is Float && expr.value % 1.0f == 0.0f) {
                                        expr.value.toLong().toString()
                                    } else {
                                        expr.value.toString()
                                    }
                                listOf(
                                    SearchCondition(
                                        entity = foundEntity,
                                        attribute = foundAttr,
                                        operator = expr.operator,
                                        value = displayValue,
                                        logicalOp =
                                            logOp.ifEmpty {
                                                "AND"
                                            },
                                    ),
                                )
                            }
                            is org.edranor.omnix.domain.query.QueryExpr.TextSearch -> {
                                listOf(
                                    SearchCondition(
                                        entity = "Item",
                                        attribute = "Title",
                                        operator = "INCLUDES",
                                        value = expr.query,
                                        logicalOp =
                                            logOp.ifEmpty {
                                                "AND"
                                            },
                                    ),
                                )
                            }
                        }
                    }

                    val parsed = flattenToConditions(ast)
                    if (parsed.isNotEmpty()) parsed else listOf(SearchCondition())
                } catch (e: Exception) {
                    listOf(SearchCondition())
                }
            }
        }

    var conditions by remember(initialConditions) { mutableStateOf(initialConditions) }

    val currentQueryStr =
        remember(conditions) {
            conditions.filter { it.value.isNotBlank() || it.operator == "IS NULL" || it.operator == "IS NOT NULL" }.joinToString(
                " ",
            ) { cond ->
                val rawField = cond.attribute
                val actualField = if (rawField.contains(" ")) "`$rawField`" else rawField
                val isLast = conditions.last() == cond
                val opPart = if (isLast) "" else cond.logicalOp

                if (cond.operator == "IS NULL" || cond.operator == "IS NOT NULL") {
                    "$actualField ${cond.operator} $opPart".trim()
                } else {
                    val isStringOp = cond.operator in listOf("LIKE", "STARTSWITH", "ENDSWITH", "INCLUDES")
                    val isLikeOrHasSpace = cond.value.contains(Regex("[\\s'\"]")) || isStringOp
                    val isNotIn = cond.operator != "IN"
                    val valueStr = if (isLikeOrHasSpace && isNotIn) "\"${cond.value.replace("\"", "")}\"" else cond.value
                    "$actualField ${cond.operator} $valueStr $opPart".trim()
                }
            }.trim()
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
                                    conditions =
                                        conditions.toMutableList().apply {
                                            this[index] = condition.copy(entity = newEntity, attribute = newAttr, value = defaultVal)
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
                                    conditions =
                                        conditions.toMutableList().apply {
                                            this[index] = condition.copy(attribute = newAttr, value = defaultVal)
                                        }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            // Operator
                            SimpleDropdown(
                                options = operators,
                                selected = condition.operator,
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
                                    val v = if (cond.operator == "IN") "(${cond.value})" else "\"${cond.value}\""
                                    val conditionStr =
                                        if (cond.operator == "IS NULL" || cond.operator == "IS NOT NULL") {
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
                                    placeholder = if (condition.operator == "IN") "(Val1, Val2)" else "Value",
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
                    TextButton(onClick = {
                        conditions = conditions + SearchCondition()
                    }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Condition")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Condition")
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
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            singleLine = true,
            modifier =
                Modifier.fillMaxWidth().onFocusChanged { focusState ->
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
                },
            placeholder = { Text(placeholder) },
        )

        val filteredSuggestions = suggestions.filter { it.contains(value, ignoreCase = true) }

        if (expanded && filteredSuggestions.isNotEmpty()) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                properties = androidx.compose.ui.window.PopupProperties(focusable = false),
            ) {
                filteredSuggestions.take(20).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
