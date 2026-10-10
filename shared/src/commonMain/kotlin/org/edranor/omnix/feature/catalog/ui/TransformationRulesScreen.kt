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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesIntent
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

/**
 * Modern screen allowing users to manage data Transformation Rules.
 * These rules are executed when importing raw catalog data or retroactively formatting existing data.
 * The rules evaluate expressions (such as mapping `Width` and `Height` into `Size`) and
 * can optionally target specific data sources or categories.
 *
 * @param onBack Callback invoked when the user presses the close/back button.
 * @param viewModel The view model managing state for rules, categories, and data sources.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransformationRulesScreen(
    onBack: () -> Unit,
    viewModel: TransformationRulesViewModel = koinViewModel(),
) {
    val state = viewModel.state.collectAsState()
    val rules = state.value.rules

    var showEditDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<TransformationRule?>(null) }

    val dataSources = state.value.dataSources
    val categories = state.value.categories

    if (showEditDialog) {
        RuleEditorDialog(
            rule = editingRule,
            dataSources = dataSources,
            categories = categories,
            onDismiss = { showEditDialog = false },
            onSave = { target, expr, req, src, cat ->
                val currentEditingRule = editingRule
                if (currentEditingRule == null) {
                    viewModel.processIntent(TransformationRulesIntent.AddRule(target, expr, req, src, cat))
                } else {
                    viewModel.processIntent(TransformationRulesIntent.UpdateRule(currentEditingRule.id, target, expr, req, src, cat))
                }
                showEditDialog = false
            },
        )
    }

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    TooltipIconButton(
                        text = "Back",
                        onClick = onBack,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = { Text("Data Transformation Rules") },
                actions = {
                    TooltipIconButton(
                        text = "Add Rule",
                        onClick = {
                            editingRule = null
                            showEditDialog = true
                        },
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add Rule")
                    }
                },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = gradientColors,
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { paddingValues ->
        val isApplying = state.value.isApplying

        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (isApplying) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Info Header Banner
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingMedium),
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Rules dynamically evaluate and format attributes (e.g. \${Width}x\${Height}mm into Size) during catalog imports or bulk transforms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (rules.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                    ) {
                        Text(
                            "No transformation rules configured.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = {
                                editingRule = null
                                showEditDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Rule")
                        }
                    }
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .pageUpDownScroll(listState),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    items(rules) { rule ->
                        RuleCard(
                            rule = rule,
                            onEdit = {
                                editingRule = rule
                                showEditDialog = true
                            },
                            onDelete = { viewModel.processIntent(TransformationRulesIntent.DeleteRule(rule.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: TransformationRule,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingLarge)) {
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
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = rule.targetField,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Row {
                    TooltipIconButton(
                        text = "Edit",
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(
                        text = "Delete",
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

            // Expression Pill
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Expression: ${rule.expression}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            if (rule.requiredFields.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                Text(
                    text = "Requires: " + rule.requiredFields.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!rule.sourceId.isNullOrBlank() || !rule.categoryName.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!rule.sourceId.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Source: ${rule.sourceId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    if (!rule.categoryName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Category: ${rule.categoryName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleEditorDialog(
    rule: TransformationRule?,
    dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>,
    categories: List<org.edranor.omnix.feature.referencedata.domain.CategoryModel>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String?) -> Unit,
) {
    var targetField by remember { mutableStateOf(rule?.targetField ?: "") }
    var expression by remember { mutableStateOf(rule?.expression ?: "") }
    var requiredFields by remember { mutableStateOf(rule?.requiredFields?.joinToString(", ") ?: "") }
    var sourceId by remember { mutableStateOf(rule?.sourceId ?: "") }
    var categoryName by remember { mutableStateOf(rule?.categoryName ?: "") }

    var sourceExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (rule == null) "Add Rule" else "Edit Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                OutlinedTextField(
                    value = targetField,
                    onValueChange = { targetField = it },
                    label = { Text("Target Field (e.g. Size)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Source Dropdown
                androidx.compose.material3.ExposedDropdownMenuBox(
                    expanded = sourceExpanded,
                    onExpandedChange = { sourceExpanded = it },
                ) {
                    OutlinedTextField(
                        value = dataSources.find { it.id == sourceId }?.name ?: sourceId.ifEmpty { "Any Source" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Source ID (Optional)") },
                        trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded) },
                        colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier =
                            Modifier.menuAnchor(
                                type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            ).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = sourceExpanded,
                        onDismissRequest = { sourceExpanded = false },
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Any Source") },
                            onClick = {
                                sourceId = ""
                                sourceExpanded = false
                            },
                        )
                        dataSources.forEach { src ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(src.name) },
                                onClick = {
                                    sourceId = src.id
                                    sourceExpanded = false
                                },
                            )
                        }
                    }
                }

                // Category Dropdown
                androidx.compose.material3.ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it },
                ) {
                    OutlinedTextField(
                        value = categoryName.ifEmpty { "Any Category" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Category (Optional)") },
                        trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier =
                            Modifier.menuAnchor(
                                type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            ).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Any Category") },
                            onClick = {
                                categoryName = ""
                                categoryExpanded = false
                            },
                        )
                        categories.forEach { cat ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    categoryName = cat.name
                                    categoryExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = expression,
                    onValueChange = { expression = it },
                    label = { Text("Expression (e.g. \${Width}x\${Height}mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Required Fields as Pills
                val availableFields =
                    remember(expression) {
                        val regex = Regex("\\$\\{([^}]+)\\}")
                        regex.findAll(expression).map { it.groupValues[1] }.toList().distinct()
                    }

                var currentRequiredField by remember { mutableStateOf("") }
                var requiredExpanded by remember { mutableStateOf(false) }

                val requiredList = requiredFields.split(",").map { it.trim() }.filter { it.isNotBlank() }

                Column {
                    Text("Required Fields:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.padding(Dimens.paddingSmall / 2))

                    if (requiredList.isNotEmpty()) {
                        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            requiredList.forEach { field ->
                                androidx.compose.material3.InputChip(
                                    selected = true,
                                    onClick = {
                                        requiredFields = requiredList.filter { it != field }.joinToString(", ")
                                    },
                                    label = { Text(field) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Remove",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.padding(Dimens.paddingSmall))
                    }

                    val filteredAvailable = availableFields.filter { !requiredList.contains(it) }

                    androidx.compose.material3.ExposedDropdownMenuBox(
                        expanded = requiredExpanded && filteredAvailable.isNotEmpty(),
                        onExpandedChange = { requiredExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = currentRequiredField,
                            onValueChange = { currentRequiredField = it },
                            label = { Text("Add Required Field...") },
                            trailingIcon = {
                                Row {
                                    if (filteredAvailable.isNotEmpty()) {
                                        androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = requiredExpanded)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (currentRequiredField.isNotBlank() && !requiredList.contains(currentRequiredField.trim())) {
                                                requiredFields =
                                                    if (requiredFields.isBlank()) {
                                                        currentRequiredField.trim()
                                                    } else {
                                                        "$requiredFields, ${currentRequiredField.trim()}"
                                                    }
                                                currentRequiredField = ""
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Add")
                                    }
                                }
                            },
                            colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            singleLine = true,
                            modifier =
                                Modifier.menuAnchor(
                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                ).fillMaxWidth(),
                        )

                        if (filteredAvailable.isNotEmpty()) {
                            ExposedDropdownMenu(
                                expanded = requiredExpanded,
                                onDismissRequest = { requiredExpanded = false },
                            ) {
                                filteredAvailable.forEach { field ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(field) },
                                        onClick = {
                                            requiredFields = if (requiredFields.isBlank()) field else "$requiredFields, $field"
                                            currentRequiredField = ""
                                            requiredExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(targetField, expression, requiredFields, sourceId, categoryName) },
                enabled = targetField.isNotBlank() && expression.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
