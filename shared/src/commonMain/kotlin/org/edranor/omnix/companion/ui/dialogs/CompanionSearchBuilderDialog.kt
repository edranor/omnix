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

package org.edranor.omnix.companion.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.edranor.omnix.feature.catalog.ui.SearchBuilderHelper
import org.edranor.omnix.feature.catalog.ui.SearchCondition

/**
 * Common search field definition for mobile quick-selection.
 */
data class QuickSearchField(
    val entity: String,
    val attribute: String,
    val displayName: String,
)

val COMMON_SEARCH_FIELDS =
    listOf(
        QuickSearchField("Item", "Title", "Title / Subject"),
        QuickSearchField("Item", "Catalog Code", "Catalog Code"),
        QuickSearchField("Item", "Year", "Issue Year"),
        QuickSearchField("Country", "Name", "Country"),
        QuickSearchField("Item", "Set", "Collectible Set"),
        QuickSearchField("Details", "Color", "Color"),
        QuickSearchField("Details", "Perforation", "Perforation"),
        QuickSearchField("Details", "Watermark", "Watermark"),
        QuickSearchField("Item", "Face Value", "Face Value / Denom"),
        QuickSearchField("Item", "Free Text", "Free Text (All Fields)"),
        QuickSearchField("Item", "Theme", "Theme / Topic"),
    )

/**
 * Mobile-first search builder dialog for touch screens and phones.
 *
 * Provides a card-based visual rule editor allowing collectors to build complex
 * multi-attribute catalog queries with operators, values, and boolean connectors.
 *
 * @param initialQuery Active search query string to parse into rules.
 * @param dynamicDetails Optional custom schema fields discovered in the catalog.
 * @param onApplyQuery Callback invoked with the compiled canonical query string.
 * @param onDismiss Callback invoked when dismissing the dialog without applying.
 * @param fetchMatchCount Optional suspend function to count matches in real time.
 */
@Composable
fun CompanionSearchBuilderDialog(
    initialQuery: String,
    dynamicDetails: List<String> = emptyList(),
    onApplyQuery: (String) -> Unit,
    onDismiss: () -> Unit,
    fetchMatchCount: (suspend (String) -> Long)? = null,
) {
    val fieldGroups =
        remember(dynamicDetails) {
            SearchBuilderHelper.getFieldGroups(dynamicDetails, showInventoryFields = false)
        }

    val conditions = remember { mutableStateListOf<SearchCondition>() }

    LaunchedEffect(Unit) {
        val parsed = SearchBuilderHelper.parseQueryToConditions(initialQuery, fieldGroups)
        conditions.clear()
        if (parsed.isEmpty()) {
            conditions.add(SearchCondition(entity = "Item", attribute = "Title", operator = "LIKE", value = ""))
        } else {
            conditions.addAll(parsed)
        }
    }

    var matchCount by remember { mutableStateOf<Long?>(null) }
    var isCalculatingCount by remember { mutableStateOf(false) }

    // Debounce live match count evaluation
    LaunchedEffect(conditions.toList().map { Triple(it.attribute, it.operator, it.value) }) {
        if (fetchMatchCount == null) return@LaunchedEffect
        delay(350)
        val query = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
        if (query.isNotBlank()) {
            isCalculatingCount = true
            try {
                matchCount = fetchMatchCount(query)
            } catch (_: Exception) {
                matchCount = null
            } finally {
                isCalculatingCount = false
            }
        } else {
            matchCount = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .heightIn(max = 700.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Search Builder",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text =
                                        when {
                                            isCalculatingCount -> "Counting matches..."
                                            matchCount != null -> "$matchCount matching items"
                                            else -> "${conditions.size} rules active"
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Rules List
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(conditions) { index, condition ->
                            CompanionConditionCard(
                                index = index,
                                totalCount = conditions.size,
                                condition = condition,
                                fieldGroups = fieldGroups,
                                onUpdateCondition = { updated ->
                                    conditions[index] = updated
                                },
                                onDelete = {
                                    if (conditions.size > 1) {
                                        conditions.removeAt(index)
                                    } else {
                                        conditions[0] =
                                            SearchCondition(
                                                entity = "Item",
                                                attribute = "Title",
                                                operator = "LIKE",
                                                value = "",
                                            )
                                    }
                                },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Footer actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    conditions.add(
                                        SearchCondition(
                                            entity = "Item",
                                            attribute = "Title",
                                            operator = "LIKE",
                                            value = "",
                                        ),
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Rule")
                            }

                            TextButton(
                                onClick = {
                                    conditions.clear()
                                    conditions.add(
                                        SearchCondition(
                                            entity = "Item",
                                            attribute = "Title",
                                            operator = "LIKE",
                                            value = "",
                                        ),
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Clear")
                            }
                        }

                        Button(
                            onClick = {
                                val compiledQuery = SearchBuilderHelper.buildQueryString(conditions, fieldGroups)
                                onApplyQuery(compiledQuery)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Card representing a single search condition with field selector, operator, value, and connector.
 */
@Composable
private fun CompanionConditionCard(
    index: Int,
    totalCount: Int,
    condition: SearchCondition,
    fieldGroups: Map<String, Map<String, String>>,
    onUpdateCondition: (SearchCondition) -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Card Header: Rule # and Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rule ${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete Rule",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Field and Operator row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Field Selector Dropdown
                var fieldExpanded by remember { mutableStateOf(false) }
                val currentFieldLabel =
                    COMMON_SEARCH_FIELDS.firstOrNull { it.entity == condition.entity && it.attribute == condition.attribute }?.displayName
                        ?: condition.attribute

                Box(modifier = Modifier.weight(1.3f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(42.dp).clickable { fieldExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = currentFieldLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = fieldExpanded,
                        onDismissRequest = { fieldExpanded = false },
                    ) {
                        COMMON_SEARCH_FIELDS.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.displayName, style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    val ops = SearchBuilderHelper.getOperatorsForField(item.entity, item.attribute)
                                    val newOp = if (condition.operator in ops) condition.operator else ops.firstOrNull() ?: "="
                                    onUpdateCondition(
                                        condition.copy(
                                            entity = item.entity,
                                            attribute = item.attribute,
                                            operator = newOp,
                                        ),
                                    )
                                    fieldExpanded = false
                                },
                            )
                        }
                    }
                }

                // Operator Dropdown
                var opExpanded by remember { mutableStateOf(false) }
                val allowedOps =
                    remember(condition.entity, condition.attribute) {
                        SearchBuilderHelper.getOperatorsForField(condition.entity, condition.attribute)
                    }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(42.dp).clickable { opExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatOperatorLabel(condition.operator),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = opExpanded,
                        onDismissRequest = { opExpanded = false },
                    ) {
                        allowedOps.forEach { op ->
                            DropdownMenuItem(
                                text = { Text(formatOperatorLabel(op), style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    onUpdateCondition(condition.copy(operator = op))
                                    opExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            // Value Input (hidden for null check operators)
            val isNullOp = condition.operator == "IS NULL" || condition.operator == "IS NOT NULL"
            if (!isNullOp) {
                OutlinedTextField(
                    value = condition.value,
                    onValueChange = { onUpdateCondition(condition.copy(value = it)) },
                    placeholder = { Text("Enter search value...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Logical Connector to next rule
            if (index < totalCount - 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val isAnd = condition.logicalOp.equals("AND", ignoreCase = true)
                        FilterChip(
                            selected = isAnd,
                            onClick = { onUpdateCondition(condition.copy(logicalOp = "AND")) },
                            label = { Text("AND", style = MaterialTheme.typography.labelSmall) },
                        )
                        FilterChip(
                            selected = !isAnd,
                            onClick = { onUpdateCondition(condition.copy(logicalOp = "OR")) },
                            label = { Text("OR", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Converts raw SQL comparison operators into user-friendly collector display labels.
 */
fun formatOperatorLabel(op: String): String {
    return when (op.uppercase()) {
        "=" -> "Equals (=)"
        "!=" -> "Not Equal (!=)"
        "LIKE" -> "Contains"
        "INCLUDES" -> "Contains"
        "STARTSWITH" -> "Starts With"
        "ENDSWITH" -> "Ends With"
        ">" -> "Greater Than (>)"
        "<" -> "Less Than (<)"
        ">=" -> "At Least (>=)"
        "<=" -> "At Most (<=)"
        "IS NULL" -> "Is Empty"
        "IS NOT NULL" -> "Has Value"
        "IN" -> "One Of (List)"
        "NOT IN" -> "None Of (List)"
        else -> op
    }
}
