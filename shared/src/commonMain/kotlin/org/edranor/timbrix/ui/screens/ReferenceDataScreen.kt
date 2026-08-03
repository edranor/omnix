package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import org.edranor.timbrix.presentation.CatalogsViewModel
import org.edranor.timbrix.presentation.CategoriesViewModel
import org.edranor.timbrix.presentation.ConditionsViewModel
import org.edranor.timbrix.presentation.CountriesViewModel
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.domain.CatalogsRepository
import org.edranor.timbrix.shared.domain.CategoriesRepository
import org.edranor.timbrix.shared.domain.ConditionsRepository
import org.edranor.timbrix.shared.domain.CountriesRepository
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.TooltipIconButton

/**
 * The screen for managing application reference data.
 *
 * It provides a split-pane layout with a list of tables on the left and
 * an editor for the selected table on the right. Supported editors include
 * Catalogs, Countries, Categories, and Conditions.
 *
 * @param repository The repository for accessing collectibles data.
 * @param onBack Callback invoked when the user navigates back.
 * @param viewModel The ViewModel providing state for this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ReferenceDataScreen(
    database: TimbrixDatabase?,
    onBack: () -> Unit,
) {
    var selectedTable by remember { mutableStateOf("Catalogs") }
    val tables = listOf("Catalogs", "Countries", "Categories", "Conditions")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reference Data") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            )
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Master Pane (Left)
            Column(modifier = Modifier.width(Dimens.sidePanelWidth).fillMaxHeight().padding(Dimens.paddingMedium)) {
                Text("Tables", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = Dimens.paddingMedium))
                tables.forEach { table ->
                    TextButton(
                        onClick = { selectedTable = table },
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingExtraSmall),
                    ) {
                        Text(
                            table,
                            color = if (selectedTable == table) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Divider
            Box(
                modifier =
                    Modifier.width(
                        Dimens.dividerThickness,
                    ).fillMaxHeight().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            )

            // Detail Pane (Right)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingMedium)) {
                when (selectedTable) {
                    "Catalogs" -> {
                        val catalogsViewModel: CatalogsViewModel = viewModel { CatalogsViewModel(database?.let { CatalogsRepository(it) }) }
                        CatalogEditor(catalogsViewModel)
                    }
                    "Countries" -> {
                        val countriesViewModel: CountriesViewModel =
                            viewModel {
                                CountriesViewModel(
                                    database?.let { CountriesRepository(it) },
                                    database?.let { CatalogsRepository(it) },
                                )
                            }
                        CountryEditor(countriesViewModel)
                    }
                    "Categories" -> {
                        val categoriesViewModel: CategoriesViewModel =
                            viewModel { CategoriesViewModel(database?.let { CategoriesRepository(it) }) }
                        CategoryEditor(categoriesViewModel)
                    }
                    "Conditions" -> {
                        val conditionsViewModel: ConditionsViewModel =
                            viewModel { ConditionsViewModel(database?.let { ConditionsRepository(it) }) }
                        ConditionEditor(conditionsViewModel)
                    }
                    else -> Text("Editor for $selectedTable coming soon...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/**
 * Editor for managing Catalog reference data.
 *
 * @param viewModel The ViewModel handling catalog operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogEditor(viewModel: CatalogsViewModel) {
    val catalogs by viewModel.catalogs.collectAsState(initial = emptyList())
    val editingCatalog by viewModel.editingCatalog.collectAsState()
    val deletingCatalog by viewModel.deletingCatalog.collectAsState()
    val isAdding by viewModel.isAddingCatalog.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Catalogs", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Catalog", onClick = { viewModel.setAddingCatalog(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Catalog")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text(
                                "Default",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(catalogs) { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cat.code, modifier = Modifier.weight(1f))
                            Text(cat.name, modifier = Modifier.weight(2f))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TooltipIconButton(
                                    text = if (cat.isSystemDefault) "System Default" else "Set as Default",
                                    onClick = {
                                        viewModel.setCatalogAsSystemDefault(cat.id)
                                    },
                                ) {
                                    if (cat.isSystemDefault) {
                                        Icon(Icons.Filled.Star, contentDescription = "Default", tint = MaterialTheme.colorScheme.primary)
                                    } else {
                                        Icon(Icons.Outlined.StarBorder, contentDescription = "Not Default")
                                    }
                                }
                            }
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCatalog(cat) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCatalog(cat) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCatalog != null) {
        var code by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.code ?: "") }
        var name by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.name ?: "") }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCatalog(false)
                viewModel.setEditingCatalog(null)
            },
            title = { Text(if (isAdding) "Add Catalog" else "Edit Catalog") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "Code (e.g. Sg)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCatalog(code, name) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCatalog(false)
                    viewModel.setEditingCatalog(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCatalog != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCatalog() },
            title = { Text("Delete Catalog") },
            text = { Text("Are you sure you want to delete '${deletingCatalog?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCatalog() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCatalog() }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { viewModel.clearError() }) { Text("OK") }
            },
        )
    }
}

/**
 * Editor for managing Country reference data.
 *
 * @param viewModel The ViewModel handling country operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryEditor(viewModel: CountriesViewModel) {
    val countries by viewModel.countries.collectAsState(initial = emptyList())
    val catalogs by viewModel.catalogs.collectAsState(initial = emptyList())

    val editingCountry by viewModel.editingCountry.collectAsState()
    val deletingCountry by viewModel.deletingCountry.collectAsState()
    val isAdding by viewModel.isAddingCountry.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Countries", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Country", onClick = { viewModel.setAddingCountry(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Country")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text("ISO Code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Short Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Def Catalog", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(countries) { country ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(country.name, modifier = Modifier.weight(2f))
                            Text(country.code ?: "-", modifier = Modifier.weight(1f))
                            Text(country.shortName ?: "-", modifier = Modifier.weight(1f))
                            Text(catalogs.find { it.id == country.defaultCatalogId }?.code ?: "-", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCountry(country) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCountry(country) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCountry != null) {
        var name by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.name ?: "") }
        var code by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.code ?: "") }
        var shortName by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.shortName ?: "") }
        var defaultCatalogId by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.defaultCatalogId) }
        var dropdownExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCountry(false)
                viewModel.setEditingCountry(null)
            },
            title = { Text(if (isAdding) "Add Country" else "Edit Country") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = {
                        Text(
                            "Full Name (e.g. United Kingdom)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "ISO Code (e.g. GB)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = shortName, onValueChange = {
                        shortName = it
                    }, label = {
                        Text(
                            "Short Name (e.g. UK)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))

                    Box {
                        val selectedCode = catalogs.find { it.id == defaultCatalogId }?.code ?: "None"
                        Button(onClick = { dropdownExpanded = true }) {
                            Text("Default Catalog: $selectedCode")
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    defaultCatalogId = null
                                    dropdownExpanded = false
                                },
                            )
                            catalogs.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("${cat.code} - ${cat.name}") },
                                    onClick = {
                                        defaultCatalogId = cat.id
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCountry(name, code, shortName, defaultCatalogId) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCountry(false)
                    viewModel.setEditingCountry(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCountry != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCountry() },
            title = { Text("Delete Country") },
            text = { Text("Are you sure you want to delete '${deletingCountry?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCountry() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCountry() }) { Text("Cancel") }
            },
        )
    }
}

/**
 * Editor for managing Category reference data.
 *
 * @param viewModel The ViewModel handling category operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CategoryEditor(viewModel: CategoriesViewModel) {
    val categories by viewModel.categories.collectAsState(initial = emptyList())

    val editingCategory by viewModel.editingCategory.collectAsState()
    val deletingCategory by viewModel.deletingCategory.collectAsState()
    val isAdding by viewModel.isAddingCategory.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Categories", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Category", onClick = { viewModel.setAddingCategory(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Category")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Name", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text("UI Schema", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(categories) { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.name, modifier = Modifier.weight(2f))
                            Text(category.uiSchema ?: "{}", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCategory(category) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCategory(category) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCategory != null) {
        var name by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
        var uiSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.uiSchema ?: "") }
        var validationSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.validationSchema ?: "") }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCategory(false)
                viewModel.setEditingCategory(null)
            },
            title = { Text(if (isAdding) "Add Category" else "Edit Category") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = {
                        Text(
                            "Name (e.g. stamps)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = uiSchema, onValueChange = {
                        uiSchema = it
                    }, label = {
                        Text(
                            "UI Schema (JSON)",
                        )
                    }, singleLine = false, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = validationSchema, onValueChange = {
                        validationSchema = it
                    }, label = { Text("Validation Schema (JSON)") }, singleLine = false, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCategory(name, uiSchema, validationSchema) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCategory(false)
                    viewModel.setEditingCategory(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCategory != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCategory() },
            title = { Text("Delete Category") },
            text = { Text("Are you sure you want to delete '${deletingCategory?.name}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCategory() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCategory() }) { Text("Cancel") }
            },
        )
    }
}

/**
 * Editor for managing Condition reference data.
 *
 * @param viewModel The ViewModel handling condition operations.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ConditionEditor(viewModel: ConditionsViewModel) {
    val conditions by viewModel.conditions.collectAsState(initial = emptyList())

    val editingCondition by viewModel.editingCondition.collectAsState()
    val deletingCondition by viewModel.deletingCondition.collectAsState()
    val isAdding by viewModel.isAddingCondition.collectAsState()
    val appError by viewModel.appError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Conditions", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Condition", onClick = { viewModel.setAddingCondition(true) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Condition")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Description", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(2f))
                            Text(
                                "Actions",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider()
                    }
                    items(conditions) { condition ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.spacingLarge),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(condition.code, modifier = Modifier.weight(1f))
                            Text(condition.description ?: "-", modifier = Modifier.weight(2f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { viewModel.setEditingCondition(condition) },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { viewModel.attemptDeleteCondition(condition) },
                                ) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }

    if (isAdding || editingCondition != null) {
        var code by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.code ?: "") }
        var description by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.description ?: "") }

        AlertDialog(
            onDismissRequest = {
                viewModel.setAddingCondition(false)
                viewModel.setEditingCondition(null)
            },
            title = { Text(if (isAdding) "Add Condition" else "Edit Condition") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = {
                        Text(
                            "Code (e.g. MNH)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall))
                    OutlinedTextField(value = description, onValueChange = {
                        description = it
                    }, label = { Text("Description (e.g. Mint Never Hinged)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveCondition(code, description) }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setAddingCondition(false)
                    viewModel.setEditingCondition(null)
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCondition != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCondition() },
            title = { Text("Delete Condition") },
            text = { Text("Are you sure you want to delete '${deletingCondition?.code}'?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmDeleteCondition() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCondition() }) { Text("Cancel") }
            },
        )
    }
}
