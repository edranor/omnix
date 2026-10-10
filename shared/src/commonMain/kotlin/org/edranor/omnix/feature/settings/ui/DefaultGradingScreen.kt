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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.inventory.domain.ConditionGradeDefault
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.settings.presentation.DefaultGradingIntent
import org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Modern desktop master-detail screen for configuring default condition grades
 * and inventory schema blueprints across categories.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultGradingScreen(
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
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
                navigationIcon = {
                    if (onOpenDrawer != null) {
                        TooltipIconButton(
                            text = "Main Menu",
                            onClick = onOpenDrawer,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Main Menu",
                            )
                        }
                    } else {
                        TooltipIconButton(
                            text = backLabel,
                            onClick = onNavigateBack,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                title = { Text("Grading Schemas") },
                actions = {
                    TooltipIconButton(
                        text = "Add Category Blueprint",
                        onClick = { showAddCategoryDialog = true },
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Category Blueprint")
                    }
                    TooltipIconButton(
                        text = "Reset to Factory Defaults",
                        onClick = { showResetConfirmDialog = true },
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset to Factory Defaults")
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
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = backLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        selected = false,
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(44.dp),
                        colors =
                            NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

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
                DesktopFormField(
                    label = "Category Name *",
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    placeholder = "e.g. Banknotes, Postcards",
                )
            },
            confirmButton = {
                Button(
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
                    enabled = newCatName.trim().isNotBlank(),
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
    var selectedTab by remember(category) { mutableStateOf(0) }

    var isAddingCondition by remember(category) { mutableStateOf(false) }
    var editingCondition by remember(category) { mutableStateOf<ConditionGradeDefault?>(null) }
    var deletingCondition by remember(category) { mutableStateOf<ConditionGradeDefault?>(null) }

    var isAddingField by remember(category) { mutableStateOf(false) }
    var editingField by remember(category) { mutableStateOf<InventoryFieldDefinition?>(null) }
    var deletingField by remember(category) { mutableStateOf<InventoryFieldDefinition?>(null) }

    if (isAddingCondition || editingCondition != null) {
        ConditionGradeInspectorPane(
            isAdding = isAddingCondition,
            condition = editingCondition,
            category = category,
            onClose = {
                isAddingCondition = false
                editingCondition = null
            },
            onSave = { code, description ->
                val updatedList = conditions.toMutableList()
                val newCondition = ConditionGradeDefault(code, description)
                val index = if (editingCondition != null) updatedList.indexOf(editingCondition) else -1
                if (index >= 0) {
                    updatedList[index] = newCondition
                } else {
                    updatedList.add(newCondition)
                }
                onSaveConditions(updatedList)
                isAddingCondition = false
                editingCondition = null
            },
            onDelete =
                if (!isAddingCondition && editingCondition != null) {
                    { deletingCondition = editingCondition }
                } else {
                    null
                },
        )
    } else if (isAddingField || editingField != null) {
        InventoryFieldInspectorPane(
            isAdding = isAddingField,
            field = editingField,
            category = category,
            onClose = {
                isAddingField = false
                editingField = null
            },
            onSave = { name, label, type, allowedValues, required ->
                val updatedList = fields.toMutableList()
                val newField =
                    editingField?.copy(
                        name = name,
                        label = label ?: name,
                        type = type,
                        allowed_values = allowedValues,
                        required = required,
                    ) ?: InventoryFieldDefinition(
                        name = name,
                        label = label ?: name,
                        type = type,
                        allowed_values = allowedValues,
                        required = required,
                    )
                val index = if (editingField != null) updatedList.indexOf(editingField) else -1
                if (index >= 0) {
                    updatedList[index] = newField
                } else {
                    updatedList.add(newField)
                }
                onSaveFields(updatedList)
                isAddingField = false
                editingField = null
            },
            onDelete =
                if (!isAddingField && editingField != null) {
                    { deletingField = editingField }
                } else {
                    null
                },
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Section
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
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
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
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

            // Info Banner
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Selector
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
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

            // Tab Content
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                if (selectedTab == 0) {
                    val conditionColumns =
                        listOf(
                            CrudColumn<ConditionGradeDefault>("Code", 1.2f) {
                                Text(
                                    text = it.code,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            },
                            CrudColumn<ConditionGradeDefault>("Description", 3f) {
                                Text(it.description)
                            },
                        )

                    CrudListEditor(
                        title = "Condition Grades",
                        items = conditions,
                        columns = conditionColumns,
                        onAddClick = { isAddingCondition = true },
                        onEditClick = { editingCondition = it },
                        onDeleteClick = { deletingCondition = it },
                        onRowClick = { editingCondition = it },
                    )
                } else {
                    val fieldColumns =
                        listOf(
                            CrudColumn<InventoryFieldDefinition>("Field Name", 2f) {
                                Column {
                                    Text(
                                        text = it.label ?: it.name,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (it.label != null && it.label != it.name) {
                                        Text(
                                            text = "Key: ${it.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                            CrudColumn<InventoryFieldDefinition>("Type", 1.2f) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text =
                                            if (it.type == FieldDataType.LIST) {
                                                "Dropdown"
                                            } else {
                                                it.type.name.replaceFirstChar { char -> char.uppercase() }
                                            },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            },
                            CrudColumn<InventoryFieldDefinition>("Allowed Values", 2.5f) {
                                Text(
                                    text = it.allowed_values?.joinToString(", ") ?: "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            CrudColumn<InventoryFieldDefinition>("Required", 1f) {
                                Text(
                                    text = if (it.required) "Yes" else "No",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color =
                                        if (it.required) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            },
                        )

                    CrudListEditor(
                        title = "Inventory Fields",
                        items = fields,
                        columns = fieldColumns,
                        onAddClick = { isAddingField = true },
                        onEditClick = { editingField = it },
                        onDeleteClick = { deletingField = it },
                        onRowClick = { editingField = it },
                    )
                }
            }
        }
    }

    // Confirmation dialogs
    deletingCondition?.let { condition ->
        AlertDialog(
            onDismissRequest = { deletingCondition = null },
            title = { Text("Delete Condition Grade") },
            text = {
                Text("Are you sure you want to delete '${condition.code}' (${condition.description})?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = conditions.filter { it != condition }
                        onSaveConditions(updated)
                        if (editingCondition == condition) {
                            editingCondition = null
                            isAddingCondition = false
                        }
                        deletingCondition = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCondition = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    deletingField?.let { field ->
        AlertDialog(
            onDismissRequest = { deletingField = null },
            title = { Text("Delete Inventory Field") },
            text = {
                Text("Are you sure you want to delete '${field.label ?: field.name}'?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = fields.filter { it != field }
                        onSaveFields(updated)
                        if (editingField == field) {
                            editingField = null
                            isAddingField = false
                        }
                        deletingField = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingField = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Separate screen inspector pane for creating and editing a Condition Grade.
 */
@Composable
private fun ConditionGradeInspectorPane(
    isAdding: Boolean,
    condition: ConditionGradeDefault?,
    category: String,
    onClose: () -> Unit,
    onSave: (code: String, description: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var code by remember(isAdding, condition) { mutableStateOf(condition?.code ?: "") }
    var description by remember(isAdding, condition) { mutableStateOf(condition?.description ?: "") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
        ) {
            DesktopInspectorHeader(
                parentTitle = "${category.replaceFirstChar { it.uppercase() }} Conditions",
                title = if (isAdding) "New Condition Grade" else (condition?.code ?: "Edit Condition"),
                subtitle =
                    if (isAdding) {
                        "Define a default condition grade for ${category.replaceFirstChar { it.uppercase() }}"
                    } else {
                        condition?.description ?: "Condition grade specification"
                    },
                onClose = onClose,
            )

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Grade Code *",
                    value = code,
                    onValueChange = { code = it },
                    placeholder = "e.g. MNH, MH, USED, VF",
                    focusRequester = focusRequester,
                )

                DesktopFormField(
                    label = "Description *",
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "e.g. Mint Never Hinged",
                )
            }

            DesktopInspectorFooter(
                onCancel = onClose,
                onSave = {
                    val trimmedCode = code.trim()
                    val trimmedDesc = description.trim()
                    if (trimmedCode.isNotBlank() && trimmedDesc.isNotBlank()) {
                        onSave(trimmedCode, trimmedDesc)
                    }
                },
                onDelete = onDelete,
                saveEnabled = code.trim().isNotBlank() && description.trim().isNotBlank(),
                saveText = if (isAdding) "Add Condition" else "Save Changes",
            )
        }
    }
}

/**
 * Separate screen inspector pane for creating and editing a custom Inventory Field definition.
 */
@Composable
private fun InventoryFieldInspectorPane(
    isAdding: Boolean,
    field: InventoryFieldDefinition?,
    category: String,
    onClose: () -> Unit,
    onSave: (name: String, label: String?, type: FieldDataType, allowedValues: List<String>?, required: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(isAdding, field) { mutableStateOf(field?.name ?: "") }
    var label by remember(isAdding, field) { mutableStateOf(field?.label ?: "") }
    var selectedType by remember(isAdding, field) { mutableStateOf(field?.type ?: FieldDataType.TEXT) }
    var allowedValuesText by remember(isAdding, field) {
        mutableStateOf(field?.allowed_values?.joinToString(", ") ?: "")
    }
    var required by remember(isAdding, field) { mutableStateOf(field?.required ?: false) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val typeLabel =
        when (selectedType) {
            FieldDataType.LIST -> "Dropdown (List)"
            FieldDataType.TEXT -> "Text"
            FieldDataType.NUMBER -> "Number"
            else -> selectedType.name.replaceFirstChar { it.uppercase() }
        }

    val isValid =
        name.trim().isNotBlank() &&
            (selectedType != FieldDataType.LIST || allowedValuesText.trim().isNotBlank())

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
        ) {
            DesktopInspectorHeader(
                parentTitle = "${category.replaceFirstChar { it.uppercase() }} Inventory Fields",
                title = if (isAdding) "New Inventory Field" else (field?.label ?: field?.name ?: "Edit Field"),
                subtitle =
                    if (isAdding) {
                        "Define custom inventory attribute for ${category.replaceFirstChar { it.uppercase() }}"
                    } else {
                        "Field key: ${field?.name}"
                    },
                onClose = onClose,
            )

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Field Name (Key) *",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. centering, gum_condition, strike",
                    focusRequester = focusRequester,
                    helperText = "Internal key identifying this field",
                )

                DesktopFormField(
                    label = "Display Label",
                    value = label,
                    onValueChange = { label = it },
                    placeholder = "e.g. Centering Grade, Gum Condition (optional)",
                    helperText = "Human-readable label shown in item inspector",
                )

                DesktopDropdownField(
                    label = "Data Type *",
                    value = typeLabel,
                    expanded = typeDropdownExpanded,
                    onExpandedChange = { typeDropdownExpanded = it },
                ) {
                    DropdownMenuItem(
                        text = { Text("Text") },
                        onClick = {
                            selectedType = FieldDataType.TEXT
                            typeDropdownExpanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Dropdown (List)") },
                        onClick = {
                            selectedType = FieldDataType.LIST
                            typeDropdownExpanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Number") },
                        onClick = {
                            selectedType = FieldDataType.NUMBER
                            typeDropdownExpanded = false
                        },
                    )
                }

                if (selectedType == FieldDataType.LIST) {
                    DesktopFormField(
                        label = "Allowed Values (comma-separated) *",
                        value = allowedValuesText,
                        onValueChange = { allowedValuesText = it },
                        placeholder = "e.g. Superb, XF, VF, F, VG",
                        helperText = "Enter options separated by commas",
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { required = !required }
                            .padding(vertical = 4.dp),
                ) {
                    Checkbox(
                        checked = required,
                        onCheckedChange = { required = it },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Required Field",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Item cannot be saved without a value for this field",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            DesktopInspectorFooter(
                onCancel = onClose,
                onSave = {
                    val trimmedName = name.trim()
                    if (isValid) {
                        val allowedVals =
                            if (selectedType == FieldDataType.LIST) {
                                allowedValuesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            } else {
                                null
                            }
                        onSave(trimmedName, label.trim().ifBlank { null }, selectedType, allowedVals, required)
                    }
                },
                onDelete = onDelete,
                saveEnabled = isValid,
                saveText = if (isAdding) "Add Field" else "Save Changes",
            )
        }
    }
}
