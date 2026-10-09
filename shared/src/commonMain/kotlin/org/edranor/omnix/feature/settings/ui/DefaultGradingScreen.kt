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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.inventory.domain.ConditionGradeDefault
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.settings.presentation.DefaultGradingIntent
import org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * Modern desktop master-detail screen for configuring default condition grades
 * and inventory schema blueprints across categories.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultGradingScreen(
    onNavigateBack: () -> Unit,
    viewModel: DefaultGradingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val allCategories =
        remember(state.config) {
            (
                state.config.defaultConditionsByCategory.keys +
                    state.config.defaultInventorySchemaByCategory.keys
            ).distinct().sorted()
        }

    var selectedCategory by remember(allCategories) {
        mutableStateOf(allCategories.firstOrNull() ?: "")
    }

    // Keep selectedCategory valid when categories change
    if (selectedCategory.isNotEmpty() && selectedCategory !in allCategories) {
        selectedCategory = allCategories.firstOrNull() ?: ""
    } else if (selectedCategory.isEmpty() && allCategories.isNotEmpty()) {
        selectedCategory = allCategories.first()
    }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Grading Schemas") },
                actions = {
                    IconButton(
                        onClick = { showAddCategoryDialog = true },
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Category Blueprint")
                    }
                    IconButton(
                        onClick = { showResetConfirmDialog = true },
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset to Factory Defaults")
                    }
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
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
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            // Master Pane (Left Sidebar)
            Surface(
                modifier =
                    Modifier
                        .width(220.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "CATEGORIES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    )

                    allCategories.forEach { categoryKey ->
                        val isSelected = categoryKey.equals(selectedCategory, ignoreCase = true)
                        val conditionCount = state.config.defaultConditionsByCategory[categoryKey]?.size ?: 0
                        val fieldCount = state.config.defaultInventorySchemaByCategory[categoryKey]?.size ?: 0

                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = categoryKey.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            badge = {
                                Text(
                                    text = "${conditionCount + fieldCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            },
                            selected = isSelected,
                            onClick = { selectedCategory = categoryKey },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(44.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        )
                    }

                    if (allCategories.isEmpty()) {
                        Text(
                            text = "No category schemas defined.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            // Detail Pane (Right Content)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                if (selectedCategory.isNotEmpty()) {
                    CategoryBlueprintDetailPane(
                        category = selectedCategory,
                        conditions = state.config.defaultConditionsByCategory[selectedCategory] ?: emptyList(),
                        fields = state.config.defaultInventorySchemaByCategory[selectedCategory] ?: emptyList(),
                        onSaveConditions = { updatedConditions ->
                            val newConfig =
                                state.config.copy(
                                    defaultConditionsByCategory = state.config.defaultConditionsByCategory + (selectedCategory to updatedConditions),
                                )
                            viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                            viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                        },
                        onSaveFields = { updatedFields ->
                            val newConfig =
                                state.config.copy(
                                    defaultInventorySchemaByCategory = state.config.defaultInventorySchemaByCategory + (selectedCategory to updatedFields),
                                )
                            viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                            viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                        },
                        onDeleteCategory = {
                            categoryToDelete = selectedCategory
                        },
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Select a category from the sidebar or click + to add one.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // Add Category Dialog
    if (showAddCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add Category Blueprint") },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newCatName.trim().lowercase()
                        if (trimmed.isNotBlank()) {
                            val newConfig =
                                state.config.copy(
                                    defaultConditionsByCategory = state.config.defaultConditionsByCategory + (trimmed to emptyList()),
                                    defaultInventorySchemaByCategory = state.config.defaultInventorySchemaByCategory + (trimmed to emptyList()),
                                )
                            viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                            viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                            selectedCategory = trimmed
                            showAddCategoryDialog = false
                        }
                    },
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Delete Category Confirmation Dialog
    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete '${cat.replaceFirstChar { it.uppercase() }}' Blueprint?") },
            text = {
                Text(
                    "Are you sure you want to delete the default grading blueprint for '$cat'? Existing items and categories in the database will not be affected.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newConfig =
                            state.config.copy(
                                defaultConditionsByCategory = state.config.defaultConditionsByCategory - cat,
                                defaultInventorySchemaByCategory = state.config.defaultInventorySchemaByCategory - cat,
                            )
                        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                        viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                        categoryToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Reset to Factory Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset to Factory Defaults?") },
            text = {
                Text(
                    "This will restore the built-in grading schemas and inventory attributes for stamps and coins. Any custom blueprints will be reset.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.processIntent(DefaultGradingIntent.ResetToFactory)
                        showResetConfirmDialog = false
                    },
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Right pane detail view rendering category grading conditions and advanced inventory fields.
 */
@Composable
private fun CategoryBlueprintDetailPane(
    category: String,
    conditions: List<ConditionGradeDefault>,
    fields: List<InventoryFieldDefinition>,
    onSaveConditions: (List<ConditionGradeDefault>) -> Unit,
    onSaveFields: (List<InventoryFieldDefinition>) -> Unit,
    onDeleteCategory: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
    ) {
        // Header Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = category.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Factory blueprints applied when this category is created or reset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedButton(
                onClick = onDeleteCategory,
                colors =
                    androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Blueprint")
            }
        }

        Spacer(modifier = Modifier.height(Dimens.paddingMedium))

        // Info Banner
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "These seed blueprints define the default condition scales and custom inventory attributes for new categories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.paddingMedium))

        // Tab Selector
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Conditions (${conditions.size})") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Advanced Fields (${fields.size})") },
            )
        }

        Spacer(modifier = Modifier.height(Dimens.paddingMedium))

        // Tab Content
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (selectedTab == 0) {
                ConditionsEditorTab(
                    conditions = conditions,
                    onSave = onSaveConditions,
                )
            } else {
                AdvancedFieldsEditorTab(
                    fields = fields,
                    onSave = onSaveFields,
                )
            }
        }
    }
}

/**
 * Embedded tab for adding, editing, and reordering Condition Grades.
 */
@Composable
private fun ConditionsEditorTab(
    conditions: List<ConditionGradeDefault>,
    onSave: (List<ConditionGradeDefault>) -> Unit,
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var codeInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Code Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(130.dp).height(36.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (codeInput.isEmpty()) {
                            Text(
                                text = "Code (e.g. MNH)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Description Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (descInput.isEmpty()) {
                            Text(
                                text = "Description (e.g. Mint Never Hinged)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = descInput,
                            onValueChange = { descInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Commit Button
                Button(
                    onClick = {
                        val trimmedCode = codeInput.trim()
                        val trimmedDesc = descInput.trim()
                        if (trimmedCode.isNotBlank() && trimmedDesc.isNotBlank()) {
                            val targetIndex = editingIndex
                            val updatedList = conditions.toMutableList()
                            val item = ConditionGradeDefault(trimmedCode, trimmedDesc)

                            if (targetIndex != null && targetIndex in updatedList.indices) {
                                updatedList[targetIndex] = item
                            } else {
                                updatedList.add(item)
                            }

                            onSave(updatedList)
                            codeInput = ""
                            descInput = ""
                            editingIndex = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = codeInput.isNotBlank() && descInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingIndex != null) "Update" else "Add")
                }

                if (editingIndex != null) {
                    OutlinedButton(
                        onClick = {
                            editingIndex = null
                            codeInput = ""
                            descInput = ""
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // List of Conditions
        if (conditions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No condition grades defined for this category.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(conditions) { index, condition ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                            ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = condition.code,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(100.dp),
                            )

                            Text(
                                text = condition.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )

                            IconButton(
                                onClick = {
                                    editingIndex = index
                                    codeInput = condition.code
                                    descInput = condition.description
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit Condition",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            IconButton(
                                onClick = {
                                    val updated = conditions.toMutableList().apply { removeAt(index) }
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        codeInput = ""
                                        descInput = ""
                                    }
                                    onSave(updated)
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete Condition",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Embedded tab for adding and editing category-specific Advanced Inventory Fields.
 */
@Composable
private fun AdvancedFieldsEditorTab(
    fields: List<InventoryFieldDefinition>,
    onSave: (List<InventoryFieldDefinition>) -> Unit,
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(FieldDataType.TEXT) }
    var allowedValuesInput by remember { mutableStateOf("") }
    var typeDropdownExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Field Name Input
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1f).height(36.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (nameInput.isEmpty()) {
                                Text(
                                    text = "Field Name (e.g. Gum, Strike, Luster)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                singleLine = true,
                                textStyle =
                                    MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Field Type Selector (36dp)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier =
                                Modifier
                                    .width(140.dp)
                                    .height(36.dp)
                                    .clickable { typeDropdownExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (selectedType == FieldDataType.LIST) "Dropdown" else selectedType.name.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = typeDropdownExpanded,
                            onDismissRequest = { typeDropdownExpanded = false },
                        ) {
                            listOf(FieldDataType.TEXT, FieldDataType.LIST, FieldDataType.NUMBER).forEach { type ->
                                val typeLabel =
                                    if (type == FieldDataType.LIST) {
                                        "Dropdown (List)"
                                    } else {
                                        type.name.replaceFirstChar { it.uppercase() }
                                    }
                                DropdownMenuItem(
                                    text = { Text(typeLabel) },
                                    onClick = {
                                        selectedType = type
                                        typeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    // Add / Update Button
                    Button(
                        onClick = {
                            val trimmedName = nameInput.trim()
                            if (trimmedName.isNotBlank()) {
                                val allowedVals =
                                    if (selectedType == FieldDataType.LIST) {
                                        allowedValuesInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    } else {
                                        null
                                    }

                                val field =
                                    InventoryFieldDefinition(
                                        name = trimmedName,
                                        type = selectedType,
                                        allowed_values = allowedVals,
                                    )

                                val updatedList = fields.toMutableList()
                                val targetIndex = editingIndex
                                if (targetIndex != null && targetIndex in updatedList.indices) {
                                    updatedList[targetIndex] = field
                                } else {
                                    updatedList.add(field)
                                }

                                onSave(updatedList)
                                nameInput = ""
                                allowedValuesInput = ""
                                selectedType = FieldDataType.TEXT
                                editingIndex = null
                            }
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                        enabled = nameInput.isNotBlank(),
                    ) {
                        Icon(
                            imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (editingIndex != null) "Update" else "Add Field")
                    }

                    if (editingIndex != null) {
                        OutlinedButton(
                            onClick = {
                                editingIndex = null
                                nameInput = ""
                                allowedValuesInput = ""
                                selectedType = FieldDataType.TEXT
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("Cancel")
                        }
                    }
                }

                // If Dropdown type is selected, show allowed values input
                if (selectedType == FieldDataType.LIST) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (allowedValuesInput.isEmpty()) {
                                Text(
                                    text = "Allowed Values (comma separated, e.g. Superb, XF, VF, F, VG)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = allowedValuesInput,
                                onValueChange = { allowedValuesInput = it },
                                singleLine = true,
                                textStyle =
                                    MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // List of Fields
        if (fields.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No custom inventory attributes configured for this category.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(fields) { index, field ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                            ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = field.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = if (field.type == FieldDataType.LIST) "Dropdown" else field.type.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                if (!field.allowed_values.isNullOrEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Values: " + field.allowed_values.joinToString(", "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    editingIndex = index
                                    nameInput = field.name
                                    selectedType = field.type
                                    allowedValuesInput = field.allowed_values?.joinToString(", ") ?: ""
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit Field",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            IconButton(
                                onClick = {
                                    val updated = fields.toMutableList().apply { removeAt(index) }
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        nameInput = ""
                                        allowedValuesInput = ""
                                        selectedType = FieldDataType.TEXT
                                    }
                                    onSave(updated)
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete Field",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
