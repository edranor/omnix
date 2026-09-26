@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.edranor.omnix.feature.inventory.domain.ConditionGradeDefault
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import org.edranor.omnix.feature.settings.presentation.DefaultGradingIntent
import org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultGradingScreen(
    onNavigateBack: () -> Unit,
    viewModel: DefaultGradingViewModel = koinViewModel(),
) {
    val state = viewModel.state.collectAsState()
    val allCategories = (state.value.config.defaultConditionsByCategory.keys + state.value.config.defaultInventorySchemaByCategory.keys).distinct().sorted()

    var editingCategory by remember { mutableStateOf<String?>(null) }
    var showAddCategory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Default Grading Schemas") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddCategory = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Category")
                    }
                    IconButton(onClick = { viewModel.processIntent(DefaultGradingIntent.ResetToFactory) }) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset to Factory")
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Text(
                text = "Note: These 'factory' defaults only take effect when a category is created (manually or via import). Once a category exists, they are only used for a reset.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
            )
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .weight(1f)
                        .pageUpDownScroll(listState),
                contentPadding = PaddingValues(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                items(allCategories) { categoryStr ->
                    val conditions = state.value.config.defaultConditionsByCategory[categoryStr] ?: emptyList()
                    val fields = state.value.config.defaultInventorySchemaByCategory[categoryStr] ?: emptyList()

                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { editingCategory = categoryStr },
                    ) {
                        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = categoryStr.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = {
                                    val newConfig =
                                        state.value.config.copy(
                                            defaultConditionsByCategory = state.value.config.defaultConditionsByCategory - categoryStr,
                                            defaultInventorySchemaByCategory = state.value.config.defaultInventorySchemaByCategory - categoryStr,
                                        )
                                    viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                                    viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                                }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete Blueprint")
                                }
                            }
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                            Text(
                                text = "${conditions.size} Conditions, ${fields.size} Advanced Fields",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCategory) {
        var newCat by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Add Category Blueprint") },
            text = {
                OutlinedTextField(
                    value = newCat,
                    onValueChange = { newCat = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCat.isNotBlank()) {
                        val newConfig =
                            state.value.config.copy(
                                defaultConditionsByCategory = state.value.config.defaultConditionsByCategory + (newCat.lowercase() to emptyList()),
                                defaultInventorySchemaByCategory = state.value.config.defaultInventorySchemaByCategory + (newCat.lowercase() to emptyList()),
                            )
                        viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                        viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                        showAddCategory = false
                        editingCategory = newCat.lowercase()
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategory = false }) { Text("Cancel") }
            },
        )
    }

    editingCategory?.let { category ->
        val currentConditions = state.value.config.defaultConditionsByCategory[category] ?: emptyList()
        val currentFields = state.value.config.defaultInventorySchemaByCategory[category] ?: emptyList()

        var selectedTab by remember { mutableStateOf(0) }
        var tempConditions by remember { mutableStateOf(currentConditions) }
        var tempFields by remember { mutableStateOf(currentFields) }

        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("Edit ${category.replaceFirstChar { it.uppercase() }}") },
            text = {
                Column {
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Conditions") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Advanced Fields") })
                    }
                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        if (selectedTab == 0) {
                            // Conditions Tab
                            var newCode by remember { mutableStateOf("") }
                            var newDesc by remember { mutableStateOf("") }

                            tempConditions.forEachIndexed { index, cond ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cond.code, fontWeight = FontWeight.Bold)
                                        Text(cond.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = {
                                        newCode = cond.code
                                        newDesc = cond.description
                                        tempConditions = tempConditions.toMutableList().apply { removeAt(index) }
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = {
                                        tempConditions = tempConditions.toMutableList().apply { removeAt(index) }
                                    }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    OutlinedTextField(
                                        value = newCode,
                                        onValueChange = { newCode = it },
                                        label = { Text("Code (e.g. MNH)") },
                                        singleLine = true,
                                    )
                                    OutlinedTextField(
                                        value = newDesc,
                                        onValueChange = { newDesc = it },
                                        label = { Text("Description") },
                                        singleLine = true,
                                    )
                                }
                                IconButton(onClick = {
                                    if (newCode.isNotBlank() && newDesc.isNotBlank()) {
                                        tempConditions = tempConditions + ConditionGradeDefault(newCode.trim(), newDesc.trim())
                                        newCode = ""
                                        newDesc = ""
                                    }
                                }) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add Condition")
                                }
                            }
                        } else {
                            // Advanced Fields Tab
                            var newName by remember { mutableStateOf("") }
                            var isDropdown by remember { mutableStateOf(false) }
                            var allowedValuesStr by remember { mutableStateOf("") }

                            tempFields.forEachIndexed { index, field ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(field.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Type: ${field.type}${if (field.allowed_values != null) " (${field.allowed_values.joinToString()})" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    IconButton(onClick = {
                                        newName = field.name
                                        isDropdown = field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST
                                        allowedValuesStr = field.allowed_values?.joinToString(",") ?: ""
                                        tempFields = tempFields.toMutableList().apply { removeAt(index) }
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = {
                                        tempFields = tempFields.toMutableList().apply { removeAt(index) }
                                    }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newName,
                                        onValueChange = { newName = it },
                                        label = { Text("Field Name (e.g. Gum)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                    TextButton(onClick = { isDropdown = !isDropdown }) {
                                        Text(if (isDropdown) "Type: Dropdown" else "Type: Text")
                                    }
                                }
                                if (isDropdown) {
                                    OutlinedTextField(
                                        value = allowedValuesStr,
                                        onValueChange = { allowedValuesStr = it },
                                        label = { Text("Allowed Values (comma separated)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = {
                                        if (newName.isNotBlank()) {
                                            val field =
                                                InventoryFieldDefinition(
                                                    name = newName.trim(),
                                                    type = if (isDropdown) org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST else org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                                                    allowed_values =
                                                        if (isDropdown) {
                                                            allowedValuesStr.split(
                                                                ",",
                                                            ).map { it.trim() }.filter { it.isNotEmpty() }
                                                        } else {
                                                            null
                                                        },
                                                )
                                            tempFields = tempFields + field
                                            newName = ""
                                            allowedValuesStr = ""
                                        }
                                    }) {
                                        Text("Add Field")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newConfig =
                        state.value.config.copy(
                            defaultConditionsByCategory = state.value.config.defaultConditionsByCategory + (category to tempConditions),
                            defaultInventorySchemaByCategory = state.value.config.defaultInventorySchemaByCategory + (category to tempFields),
                        )
                    viewModel.processIntent(DefaultGradingIntent.UpdateConfig(newConfig))
                    viewModel.processIntent(DefaultGradingIntent.SaveConfig)
                    editingCategory = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("Cancel") }
            },
        )
    }
}
