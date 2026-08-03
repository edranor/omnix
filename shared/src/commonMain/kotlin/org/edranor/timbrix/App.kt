package org.edranor.timbrix

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.edranor.timbrix.shared.domain.CatalogModel
import org.edranor.timbrix.shared.domain.CategoryModel
import org.edranor.timbrix.shared.domain.CollectiblesRepository
import org.edranor.timbrix.shared.domain.ConditionModel
import org.edranor.timbrix.shared.domain.CountryModel

enum class AppDestination {
    CATALOG,
    REFERENCE_DATA,
}

val PrimaryBlue = Color(0xFF1976D2)
val PrimaryDarkBlue = Color(0xFF004BA0)
val SecondaryTeal = Color(0xFF009688)

val LightColors =
    lightColorScheme(
        primary = PrimaryBlue,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD3E3FD),
        onPrimaryContainer = Color(0xFF041E49),
        secondary = SecondaryTeal,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCE8E4),
        onSecondaryContainer = Color(0xFF003730),
        background = Color.White,
        surface = Color.White,
        surfaceVariant = Color(0xFFFAFAFA),
    )

val DarkColors =
    darkColorScheme(
        primary = Color(0xFFA8C7FA),
        onPrimary = Color(0xFF062E6F),
        primaryContainer = PrimaryDarkBlue,
        onPrimaryContainer = Color(0xFFD3E3FD),
        secondary = Color(0xFF80CBC4),
        onSecondary = Color(0xFF003730),
        secondaryContainer = SecondaryTeal,
        onSecondaryContainer = Color(0xFFCCE8E4),
    )

@Suppress("FunctionName")
@Composable
fun App(
    repository: CollectiblesRepository? = null,
    onImportRequested: () -> Unit = {},
) {
    val isDark = isSystemInDarkTheme()
    val colors =
        if (isDark) {
            DarkColors
        } else {
            LightColors.copy(
                background = Color.White,
                surface = Color.White,
                surfaceVariant = Color(0xFFFAFAFA),
            )
        }

    MaterialTheme(colorScheme = colors) {
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        var currentDestination by remember { mutableStateOf(AppDestination.CATALOG) }
        var appError by remember { mutableStateOf<String?>(null) }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                    Text("Timbrix Menu", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider()
                    NavigationDrawerItem(
                        label = { Text("Stamp Catalog") },
                        selected = currentDestination == AppDestination.CATALOG,
                        onClick = {
                            currentDestination = AppDestination.CATALOG
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(8.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Reference Data") },
                        selected = currentDestination == AppDestination.REFERENCE_DATA,
                        onClick = {
                            currentDestination = AppDestination.REFERENCE_DATA
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(8.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Import Data...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onImportRequested()
                        },
                        modifier = Modifier.padding(8.dp),
                    )
                }
            },
        ) {
            when (currentDestination) {
                AppDestination.CATALOG -> CatalogScreen(repository, onOpenDrawer = { scope.launch { drawerState.open() } })
                AppDestination.REFERENCE_DATA -> ReferenceDataScreen(repository, onBack = { currentDestination = AppDestination.CATALOG })
            }
        }
    }
}

@Suppress("FunctionName")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    repository: CollectiblesRepository?,
    onOpenDrawer: () -> Unit,
) {
    var isTableView by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var currentPage by remember { mutableStateOf(0) }
    val pageSize = 100L

    LaunchedEffect(searchQuery) {
        currentPage = 0
    }

    val items by remember(searchQuery, currentPage, repository) {
        val offset = currentPage * pageSize
        if (searchQuery.isBlank()) {
            repository?.getCatalogItemsPaged(pageSize, offset)
        } else {
            repository?.searchCatalogItemsPaged(searchQuery, pageSize, offset)
        } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val totalItems by remember(searchQuery, repository) {
        if (searchQuery.isBlank()) {
            repository?.getCatalogItemsCount()
        } else {
            repository?.searchCatalogItemsCount(searchQuery)
        } ?: kotlinx.coroutines.flow.flowOf(0L)
    }.collectAsState(initial = 0L)

    val totalPages = if (totalItems == 0L) 1 else ((totalItems + pageSize - 1) / pageSize).toInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catalog") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Text("☰", style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    TextButton(onClick = { isTableView = !isTableView }) {
                        Text(
                            if (isTableView) "Switch to Cards" else "Switch to Table",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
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
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                placeholder = { Text("Search by title or year...") },
                singleLine = true,
            )

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val message =
                        if (searchQuery.isBlank()) {
                            "No items in the database yet.\nUse the Importer to add some!"
                        } else {
                            "No matching items found."
                        }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            } else {
                if (isTableView) {
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val defaultCatNames = items.mapNotNull { it.defaultCatalogName }.distinct()
                            val isMixed = defaultCatNames.size > 1
                            val catalogHeader =
                                when {
                                    defaultCatNames.isEmpty() -> "Catalog"
                                    !isMixed -> "Catalog(${defaultCatNames.first()})"
                                    else -> "Catalog(*)"
                                }

                            CatalogTableRow(
                                country = "Country",
                                catalog = catalogHeader,
                                year = "Issued",
                                title = "Title",
                                value = "FV",
                                colnectNo = "Colnect",
                                isHeader = true,
                                repository = repository,
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                if (currentPage > 0) {
                                    item {
                                        PaginationControls(
                                            currentPage = currentPage,
                                            totalPages = totalPages,
                                            onNext = { if (currentPage < totalPages - 1) currentPage++ },
                                            onPrev = { if (currentPage > 0) currentPage-- },
                                        )
                                    }
                                }
                                items(items) { item ->
                                    val displayCat =
                                        if (isMixed && item.defaultCatalogName != null) {
                                            "${item.defaultCatalogName} ${item.catalogCode ?: "-"}"
                                        } else {
                                            item.catalogCode ?: "-"
                                        }
                                    CatalogTableRow(
                                        country = item.displayCountry ?: "-",
                                        catalog = displayCat,
                                        year = item.issueDate ?: item.issueYear?.toString() ?: "Unknown",
                                        title = item.title,
                                        value = item.faceValue ?: "N/A",
                                        colnectNo = item.colnectId ?: "-",
                                        isHeader = false,
                                        item = item,
                                        repository = repository,
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                }
                                if (currentPage < totalPages - 1) {
                                    item {
                                        PaginationControls(
                                            currentPage = currentPage,
                                            totalPages = totalPages,
                                            onNext = { if (currentPage < totalPages - 1) currentPage++ },
                                            onPrev = { if (currentPage > 0) currentPage-- },
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            if (currentPage > 0) {
                                item {
                                    PaginationControls(
                                        currentPage = currentPage,
                                        totalPages = totalPages,
                                        onNext = { if (currentPage < totalPages - 1) currentPage++ },
                                        onPrev = { if (currentPage > 0) currentPage-- },
                                    )
                                }
                            }
                            items(items) { item ->
                                CatalogItemCard(item, repository)
                            }
                            if (currentPage < totalPages - 1) {
                                item {
                                    PaginationControls(
                                        currentPage = currentPage,
                                        totalPages = totalPages,
                                        onNext = { if (currentPage < totalPages - 1) currentPage++ },
                                        onPrev = { if (currentPage > 0) currentPage-- },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("FunctionName")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceDataScreen(
    repository: CollectiblesRepository?,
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
            Column(modifier = Modifier.width(200.dp).fillMaxHeight().padding(16.dp)) {
                Text("Tables", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 16.dp))
                tables.forEach { table ->
                    TextButton(
                        onClick = { selectedTable = table },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Text(
                            table,
                            color = if (selectedTable == table) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Divider
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            )

            // Detail Pane (Right)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
                when (selectedTable) {
                    "Catalogs" -> CatalogEditor(repository)
                    "Countries" -> CountryEditor(repository)
                    "Categories" -> CategoryEditor(repository)
                    "Conditions" -> ConditionEditor(repository)
                    else -> Text("Editor for $selectedTable coming soon...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Suppress("FunctionName")
@Composable
fun CatalogEditor(repository: CollectiblesRepository?) {
    val catalogs by remember(repository) {
        repository?.getAllCatalogs() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var editingCatalog by remember { mutableStateOf<CatalogModel?>(null) }
    var deletingCatalog by remember { mutableStateOf<CatalogModel?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    var appError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Catalogs", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Catalog", onClick = { isAdding = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Catalog")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.code, modifier = Modifier.weight(1f))
                            Text(cat.name, modifier = Modifier.weight(2f))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TooltipIconButton(
                                    text = if (cat.isSystemDefault) "System Default" else "Set as Default",
                                    onClick = {
                                        scope.launch(Dispatchers.Default) {
                                            repository?.setCatalogAsSystemDefault(cat.id)
                                        }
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
                                    onClick = { editingCatalog = cat },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = {
                                        scope.launch(Dispatchers.Default) {
                                            val count = repository?.countCatalogItems(cat.id) ?: 0
                                            if (count > 0) {
                                                appError = "Cannot delete: This catalog is used by $count item(s)."
                                            } else {
                                                deletingCatalog = cat
                                            }
                                        }
                                    },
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
                isAdding = false
                editingCatalog = null
            },
            title = { Text(if (isAdding) "Add Catalog" else "Edit Catalog") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = { Text("Code (e.g. Sg)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch(Dispatchers.Default) {
                        try {
                            if (isAdding) {
                                repository?.addCatalog(code, name)
                            } else {
                                repository?.updateCatalog(editingCatalog!!.id, code, name)
                            }
                            isAdding = false
                            editingCatalog = null
                        } catch (e: Exception) {
                            appError = "Error saving catalog: ${e.message}"
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    isAdding = false
                    editingCatalog = null
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCatalog != null) {
        AlertDialog(
            onDismissRequest = { deletingCatalog = null },
            title = { Text("Delete Catalog") },
            text = { Text("Are you sure you want to delete '${deletingCatalog?.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        val cat = deletingCatalog!!
                        scope.launch(Dispatchers.Default) {
                            repository?.deleteCatalog(cat.id)
                            deletingCatalog = null
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCatalog = null }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { appError = null },
            title = { Text("Cannot Delete") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { appError = null }) { Text("OK") }
            },
        )
    }
}

@Suppress("FunctionName")
@Composable
fun CountryEditor(repository: CollectiblesRepository?) {
    val countries by remember(repository) {
        repository?.getAllCountries() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val catalogs by remember(repository) {
        repository?.getAllCatalogs() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var editingCountry by remember { mutableStateOf<CountryModel?>(null) }
    var deletingCountry by remember { mutableStateOf<CountryModel?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    var appError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Countries", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Country", onClick = { isAdding = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Country")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(country.name, modifier = Modifier.weight(2f))
                            Text(country.code ?: "-", modifier = Modifier.weight(1f))
                            Text(country.shortName ?: "-", modifier = Modifier.weight(1f))
                            Text(catalogs.find { it.id == country.defaultCatalogId }?.code ?: "-", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { editingCountry = country },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = {
                                        scope.launch(Dispatchers.Default) {
                                            val count = repository?.countCountryItems(country.id) ?: 0
                                            if (count > 0) {
                                                appError = "Cannot delete: This country is assigned to $count item(s)."
                                            } else {
                                                deletingCountry = country
                                            }
                                        }
                                    },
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
                isAdding = false
                editingCountry = null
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
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = { Text("ISO Code (e.g. GB)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = shortName, onValueChange = {
                        shortName = it
                    }, label = {
                        Text(
                            "Short Name (e.g. UK)",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))

                    Box {
                        val selectedCode = catalogs.find { it.id == defaultCatalogId }?.code ?: "None"
                        Button(onClick = { dropdownExpanded = true }) {
                            Text("Default Catalog: $selectedCode")
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    defaultCatalogId = null
                                    dropdownExpanded = false
                                },
                            )
                            catalogs.forEach { cat ->
                                androidx.compose.material3.DropdownMenuItem(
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
                Button(onClick = {
                    scope.launch(Dispatchers.Default) {
                        try {
                            if (isAdding) {
                                repository?.addCountry(
                                    name,
                                    code.takeIf { it.isNotBlank() },
                                    shortName.takeIf { it.isNotBlank() },
                                    defaultCatalogId,
                                )
                            } else {
                                repository?.updateCountry(
                                    editingCountry!!.id,
                                    name,
                                    code.takeIf {
                                        it.isNotBlank()
                                    },
                                    shortName.takeIf { it.isNotBlank() },
                                    defaultCatalogId,
                                )
                            }
                            isAdding = false
                            editingCountry = null
                        } catch (e: Exception) {
                            appError = "Error saving country: ${e.message}"
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    isAdding = false
                    editingCountry = null
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCountry != null) {
        AlertDialog(
            onDismissRequest = { deletingCountry = null },
            title = { Text("Delete Country") },
            text = { Text("Are you sure you want to delete '${deletingCountry?.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        val country = deletingCountry!!
                        scope.launch(Dispatchers.Default) {
                            repository?.deleteCountry(country.id)
                            deletingCountry = null
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCountry = null }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { appError = null },
            title = { Text("Cannot Delete") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { appError = null }) { Text("OK") }
            },
        )
    }
}

@Suppress("FunctionName")
@Composable
fun PaginationControls(
    currentPage: Int,
    totalPages: Int,
    onNext: () -> Unit,
    onPrev: () -> Unit,
) {
    if (totalPages <= 1) return

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (currentPage > 0) {
                TextButton(onClick = onPrev) {
                    Text("< Previous")
                }
            }
        }

        Text(
            text = "Page ${currentPage + 1} of $totalPages",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (currentPage < totalPages - 1) {
                TextButton(onClick = onNext) {
                    Text("Next >")
                }
            }
        }
    }
}

@Suppress("FunctionName")
@Composable
fun CatalogTableRow(
    country: String,
    catalog: String,
    year: String,
    title: String,
    value: String,
    colnectNo: String,
    isHeader: Boolean = false,
    item: org.edranor.timbrix.shared.domain.CatalogItemModel? = null,
    repository: org.edranor.timbrix.shared.domain.CollectiblesRepository? = null,
) {
    val weightCountry = 1.5f
    val weightCatalog = 1.5f
    val weightYear = 1.2f
    val weightTitle = 1.5f
    val weightVariant = 1.0f
    val weightValue = 0.8f
    val weightColnect = 1f

    val textStyle = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(country, modifier = Modifier.weight(weightCountry), style = textStyle, color = color, maxLines = 1)
        Text(catalog, modifier = Modifier.weight(weightCatalog), style = textStyle, color = color, maxLines = 1)
        Text(year, modifier = Modifier.weight(weightYear), style = textStyle, color = color, maxLines = 1)
        Text(title, modifier = Modifier.weight(weightTitle), style = textStyle, color = color, maxLines = 1)
        Box(modifier = Modifier.weight(weightVariant)) {
            if (isHeader) {
                Text("Variant", style = textStyle, color = color, maxLines = 1)
            } else if (item != null) {
                org.edranor.timbrix.shared.ui.VariantBadges(item, repository = repository)
            }
        }
        Text(value, modifier = Modifier.weight(weightValue), style = textStyle, color = color, maxLines = 1)
        Text(colnectNo, modifier = Modifier.weight(weightColnect), style = textStyle, color = color, maxLines = 1)
    }
}

@Suppress("FunctionName")
@Composable
fun CatalogItemCard(
    item: org.edranor.timbrix.shared.domain.CatalogItemModel,
    repository: org.edranor.timbrix.shared.domain.CollectiblesRepository? = null,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                org.edranor.timbrix.shared.ui.VariantBadges(item, repository = repository)
            }
            Spacer(modifier = Modifier.height(4.dp))

            if (item.displayCountry != null) {
                Text(
                    text = "Country: ${item.displayCountry}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (item.colnectId != null) {
                Text(
                    text = "Colnect: ${item.colnectId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (item.catalogCode != null) {
                Text(
                    text = "Catalog: ${item.catalogCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Issued: ${item.issueDate ?: item.issueYear?.toString() ?: "Unknown"}",
                style = MaterialTheme.typography.bodyMedium,
            )

            if (item.faceValue != null) {
                Text(
                    text = "FV: ${item.faceValue}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Suppress("FunctionName")
@Composable
fun CategoryEditor(repository: CollectiblesRepository?) {
    val categories by remember(repository) {
        repository?.getAllCategories() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var editingCategory by remember { mutableStateOf<CategoryModel?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryModel?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    var appError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Categories", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Category", onClick = { isAdding = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Category")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(category.name, modifier = Modifier.weight(2f))
                            Text(category.uiSchema ?: "{}", modifier = Modifier.weight(1f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { editingCategory = category },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = {
                                        scope.launch(Dispatchers.Default) {
                                            val count = repository?.countCategoryItems(category.id) ?: 0
                                            if (count > 0) {
                                                appError = "Cannot delete: This category is assigned to $count item(s)."
                                            } else {
                                                deletingCategory = category
                                            }
                                        }
                                    },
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
                isAdding = false
                editingCategory = null
            },
            title = { Text(if (isAdding) "Add Category" else "Edit Category") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                    }, label = { Text("Name (e.g. stamps)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = uiSchema, onValueChange = {
                        uiSchema = it
                    }, label = { Text("UI Schema (JSON)") }, singleLine = false, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = validationSchema, onValueChange = {
                        validationSchema = it
                    }, label = { Text("Validation Schema (JSON)") }, singleLine = false, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch(Dispatchers.Default) {
                        try {
                            if (isAdding) {
                                repository?.addCategory(
                                    name,
                                    uiSchema.takeIf { it.isNotBlank() },
                                    validationSchema.takeIf { it.isNotBlank() },
                                )
                            } else {
                                repository?.updateCategory(
                                    editingCategory!!.id,
                                    name,
                                    uiSchema.takeIf { it.isNotBlank() },
                                    validationSchema.takeIf { it.isNotBlank() },
                                )
                            }
                            isAdding = false
                            editingCategory = null
                        } catch (e: Exception) {
                            appError = "Error saving category: ${e.message}"
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    isAdding = false
                    editingCategory = null
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCategory != null) {
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("Delete Category") },
            text = { Text("Are you sure you want to delete '${deletingCategory?.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        val category = deletingCategory!!
                        scope.launch(Dispatchers.Default) {
                            repository?.deleteCategory(category.id)
                            deletingCategory = null
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { appError = null },
            title = { Text("Cannot Delete") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { appError = null }) { Text("OK") }
            },
        )
    }
}

@Suppress("FunctionName")
@Composable
fun ConditionEditor(repository: CollectiblesRepository?) {
    val conditions by remember(repository) {
        repository?.getAllConditions() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var editingCondition by remember { mutableStateOf<ConditionModel?>(null) }
    var deletingCondition by remember { mutableStateOf<ConditionModel?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    var appError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Manage Conditions", style = MaterialTheme.typography.headlineSmall)
                TooltipIconButton(text = "Add Condition", onClick = { isAdding = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Condition")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(condition.code, modifier = Modifier.weight(1f))
                            Text(condition.description ?: "-", modifier = Modifier.weight(2f))
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { editingCondition = condition },
                                ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = {
                                        scope.launch(Dispatchers.Default) {
                                            val count = repository?.countConditionItems(condition.id) ?: 0
                                            if (count > 0) {
                                                appError = "Cannot delete: This condition is used by $count item(s)."
                                            } else {
                                                deletingCondition = condition
                                            }
                                        }
                                    },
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
                isAdding = false
                editingCondition = null
            },
            title = { Text(if (isAdding) "Add Condition" else "Edit Condition") },
            text = {
                Column {
                    OutlinedTextField(value = code, onValueChange = {
                        code = it
                    }, label = { Text("Code (e.g. MNH)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    OutlinedTextField(value = description, onValueChange = {
                        description = it
                    }, label = { Text("Description (e.g. Mint Never Hinged)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch(Dispatchers.Default) {
                        try {
                            if (isAdding) {
                                repository?.addCondition(code, description.takeIf { it.isNotBlank() })
                            } else {
                                repository?.updateCondition(editingCondition!!.id, code, description.takeIf { it.isNotBlank() })
                            }
                            isAdding = false
                            editingCondition = null
                        } catch (e: Exception) {
                            appError = "Error saving condition: ${e.message}"
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    isAdding = false
                    editingCondition = null
                }) { Text("Cancel") }
            },
        )
    }

    if (deletingCondition != null) {
        AlertDialog(
            onDismissRequest = { deletingCondition = null },
            title = { Text("Delete Condition") },
            text = { Text("Are you sure you want to delete '${deletingCondition?.code}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        val condition = deletingCondition!!
                        scope.launch(Dispatchers.Default) {
                            repository?.deleteCondition(condition.id)
                            deletingCondition = null
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCondition = null }) { Text("Cancel") }
            },
        )
    }

    if (appError != null) {
        AlertDialog(
            onDismissRequest = { appError = null },
            title = { Text("Cannot Delete") },
            text = { Text(appError!!) },
            confirmButton = {
                Button(onClick = { appError = null }) { Text("OK") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming")
fun TooltipIconButton(
    text: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick) {
            icon()
        }
    }
}
