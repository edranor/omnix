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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesIntent
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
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
    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    var showEditDialog by remember { mutableStateOf(false) }

    if (showEditDialog) {
        RuleEditorDialog(
            rule = null,
            dataSources = state.value.dataSources,
            categories = state.value.categories,
            onDismiss = { showEditDialog = false },
            onSave = { target, expr, req, src, cat, removeSrc, applyNow ->
                viewModel.processIntent(
                    TransformationRulesIntent.AddRule(
                        targetField = target,
                        expression = expr,
                        requiredFields = req,
                        sourceId = src,
                        categoryName = cat,
                        removeSourceFields = removeSrc,
                        applyNow = applyNow,
                    ),
                )
                showEditDialog = false
            },
        )
    }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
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
                        text = "Re-apply Rules to Database",
                        onClick = {
                            viewModel.processIntent(TransformationRulesIntent.ReapplyRules)
                        },
                        enabled = !state.value.isApplying && state.value.rules.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Re-apply Rules to Database",
                        )
                    }
                    TooltipIconButton(
                        text = "Add Rule",
                        onClick = {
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
        TransformationRulesContent(
            showHeaderActions = false,
            useLazyColumn = true,
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            viewModel = viewModel,
        )
    }
}

/**
 * Embedded content for displaying and managing transformation rules, suitable for both
 * standalone screen usage and settings tabs.
 *
 * @param modifier The layout modifier.
 * @param showHeaderActions Whether to display the top action buttons (Add Rule, Re-apply).
 * @param useLazyColumn Whether to use a [LazyColumn] (true for standalone screens) or a regular [Column] (true when embedded in scrollable containers like Settings).
 * @param viewModel Injected [TransformationRulesViewModel].
 */
@Composable
fun TransformationRulesContent(
    modifier: Modifier = Modifier,
    showHeaderActions: Boolean = true,
    useLazyColumn: Boolean = false,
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
            onSave = { target, expr, req, src, cat, removeSrc, applyNow ->
                val currentEditingRule = editingRule
                if (currentEditingRule == null) {
                    viewModel.processIntent(
                        TransformationRulesIntent.AddRule(
                            targetField = target,
                            expression = expr,
                            requiredFields = req,
                            sourceId = src,
                            categoryName = cat,
                            removeSourceFields = removeSrc,
                            applyNow = applyNow,
                        ),
                    )
                } else {
                    viewModel.processIntent(
                        TransformationRulesIntent.UpdateRule(
                            id = currentEditingRule.id,
                            targetField = target,
                            expression = expr,
                            requiredFields = req,
                            sourceId = src,
                            categoryName = cat,
                            removeSourceFields = removeSrc,
                            applyNow = applyNow,
                        ),
                    )
                }
                showEditDialog = false
            },
        )
    }

    val isApplying = state.value.isApplying

    Column(modifier = modifier) {
        if (isApplying) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (showHeaderActions) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.processIntent(TransformationRulesIntent.ReapplyRules)
                    },
                    enabled = !isApplying && rules.isNotEmpty(),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Re-apply Rules to Database")
                }

                FilledTonalButton(
                    onClick = {
                        editingRule = null
                        showEditDialog = true
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Rule")
                }
            }
        }

        // Info Header Banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (useLazyColumn) Dimens.paddingLarge else 0.dp,
                        vertical = Dimens.paddingSmall,
                    ),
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
                    text = "Rules dynamically evaluate and format attributes (e.g. \${Width}x\${Height}mm into Size, or \${Themes} into Tags) during catalog imports or bulk transforms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (rules.isEmpty()) {
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (useLazyColumn) Dimens.paddingLarge else 0.dp,
                            vertical = Dimens.paddingSmall,
                        ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = "No transformation rules configured.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else if (useLazyColumn) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pageUpDownScroll(listState),
                contentPadding = PaddingValues(Dimens.paddingLarge),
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
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                rules.forEach { rule ->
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
                    if (rule.removeSourceFields) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "Removes source fields",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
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
    onSave: (String, String, String, String?, String?, Boolean, Boolean) -> Unit,
) {
    var targetField by remember { mutableStateOf(rule?.targetField ?: "") }
    var expression by remember { mutableStateOf(rule?.expression ?: "") }
    var requiredFields by remember { mutableStateOf(rule?.requiredFields?.joinToString(", ") ?: "") }
    var sourceId by remember { mutableStateOf(rule?.sourceId ?: "") }
    var categoryName by remember { mutableStateOf(rule?.categoryName ?: "") }
    var removeSourceFields by remember { mutableStateOf(rule?.removeSourceFields ?: false) }
    var applyNow by remember { mutableStateOf(true) }

    var sourceExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(540.dp)
                    .heightIn(max = 700.dp)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (rule == null) "Add Transformation Rule" else "Edit Transformation Rule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Configure pattern expression and data field mapping",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DesktopFormField(
                        label = "Target Field *",
                        value = targetField,
                        onValueChange = { targetField = it },
                        placeholder = "e.g. Size or Denomination",
                        helperText = "The field on the catalog item to write the computed value into",
                    )

                    // Source Dropdown
                    val currentSourceName =
                        dataSources.find { it.id == sourceId }?.name ?: sourceId.ifEmpty { "Any Source" }
                    DesktopDropdownField(
                        label = "Source (Optional)",
                        value = currentSourceName,
                        expanded = sourceExpanded,
                        onExpandedChange = { sourceExpanded = it },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Any Source") },
                            onClick = {
                                sourceId = ""
                                sourceExpanded = false
                            },
                        )
                        dataSources.forEach { src ->
                            DropdownMenuItem(
                                text = { Text(src.name) },
                                onClick = {
                                    sourceId = src.id
                                    sourceExpanded = false
                                },
                            )
                        }
                    }

                    // Category Dropdown
                    DesktopDropdownField(
                        label = "Category (Optional)",
                        value = categoryName.ifEmpty { "Any Category" },
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = it },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Any Category") },
                            onClick = {
                                categoryName = ""
                                categoryExpanded = false
                            },
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    categoryName = cat.name
                                    categoryExpanded = false
                                },
                            )
                        }
                    }

                    DesktopFormField(
                        label = "Expression *",
                        value = expression,
                        onValueChange = { expression = it },
                        placeholder = "e.g. \${Width}x\${Height}mm",
                        helperText = "Use \${FieldName} placeholders to substitute source values",
                    )

                    // Required Fields Section
                    val availableFields =
                        remember(expression) {
                            val regex = Regex("\\$\\{([^}]+)\\}")
                            regex.findAll(expression).map { it.groupValues[1] }.toList().distinct()
                        }

                    var currentRequiredField by remember { mutableStateOf("") }
                    var requiredExpanded by remember { mutableStateOf(false) }
                    val requiredList = requiredFields.split(",").map { it.trim() }.filter { it.isNotBlank() }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Required Fields",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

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
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        val filteredAvailable = availableFields.filter { !requiredList.contains(it) }

                        if (filteredAvailable.isNotEmpty()) {
                            DesktopDropdownField(
                                label = "Add Detected Placeholder Field",
                                value = "Select placeholder field to require...",
                                expanded = requiredExpanded,
                                onExpandedChange = { requiredExpanded = it },
                            ) {
                                filteredAvailable.forEach { field ->
                                    DropdownMenuItem(
                                        text = { Text(field) },
                                        onClick = {
                                            requiredFields =
                                                if (requiredFields.isBlank()) field else "$requiredFields, $field"
                                            requiredExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DesktopFormField(
                                label = "",
                                value = currentRequiredField,
                                onValueChange = { currentRequiredField = it },
                                placeholder = "Custom field name...",
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (currentRequiredField.isNotBlank() &&
                                        !requiredList.contains(currentRequiredField.trim())
                                    ) {
                                        requiredFields =
                                            if (requiredFields.isBlank()) {
                                                currentRequiredField.trim()
                                            } else {
                                                "$requiredFields, ${currentRequiredField.trim()}"
                                            }
                                        currentRequiredField = ""
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    // Remove Source Fields Checkbox Option
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { removeSourceFields = !removeSourceFields },
                    ) {
                        Checkbox(
                            checked = removeSourceFields,
                            onCheckedChange = { removeSourceFields = it },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Remove source fields from details",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Deletes referenced source fields from item details after target field is populated",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Apply to existing items Checkbox Option
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { applyNow = !applyNow },
                    ) {
                        Checkbox(
                            checked = applyNow,
                            onCheckedChange = { applyNow = it },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Apply rule to existing database items on save",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Retroactively formats matching items currently in the catalog",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))

                        Button(
                            onClick = {
                                onSave(
                                    targetField.trim(),
                                    expression.trim(),
                                    requiredFields.trim(),
                                    sourceId.ifBlank { null },
                                    categoryName.ifBlank { null },
                                    removeSourceFields,
                                    applyNow,
                                )
                            },
                            enabled = targetField.isNotBlank() && expression.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
