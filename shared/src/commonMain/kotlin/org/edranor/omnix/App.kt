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

package org.edranor.omnix

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.edranor.omnix.feature.catalog.ui.CatalogScreen
import org.edranor.omnix.feature.referencedata.ui.ReferenceDataScreen
import org.edranor.omnix.feature.settings.ui.SettingsScreen
import org.edranor.omnix.theme.DarkColors
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.theme.LightColors
import org.edranor.omnix.theme.scaled
import org.koin.compose.KoinApplication
import org.koin.compose.KoinContext
import org.koin.core.Koin
import org.koin.dsl.module

/**
 * Represents the main navigation destinations within the application.
 */
sealed class AppDestination {
    data object Catalog : AppDestination()

    data object ReferenceData : AppDestination()

    data object Settings : AppDestination()

    data object TransformationRules : AppDestination()

    data object DefaultGrading : AppDestination()

    data object BlueprintManager : AppDestination()

    data object Inventory : AppDestination()

    data class Templates(val returnDestination: AppDestination? = null) : AppDestination()

    /** Destination for the page sets list screen. */
    data object PageSets : AppDestination()

    @Deprecated("Use PageSets instead")
    data object Albums : AppDestination()

    /** Destination for editing a specific page set. */
    data class PageSetEditor(val pageSetId: String) : AppDestination()

    @Deprecated("Use PageSetEditor instead")
    data class AlbumEditor(val albumId: String) : AppDestination()

    data class PageEditor(val pageId: String, val pageSetId: String) : AppDestination() {
        val albumId: String get() = pageSetId
    }

    data class ItemDetails(
        val itemId: String,
        val startInEditMode: Boolean = false,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()
}

/**
 * The main entry point composable for the Omnix application.
 *
 * It sets up the material theme, navigation drawer, DI context, and routing between
 * the primary screens (Catalog, Inventory, Reference Data, and Settings).
 *
 * @param platformModule Platform-specific Koin module to inject dependencies.
 * @param onImportRequested Callback invoked when the user selects the import action.
 * @param onBulkImageImportRequested Callback invoked when the user selects the bulk image import action.
 * @param onBackupRequested Callback invoked when the user requests a database backup.
 * @param onRestoreRequested Callback invoked when the user requests a database restore.
 * @param onExportRequested Callback invoked when the user requests a database export.
 * @param onSwitchDatabaseRequested Callback invoked to switch to a different database.
 * @param onDeleteDatabaseRequested Callback invoked to delete a database.
 * @param onExitRequested Callback invoked to exit the application.
 * @param onSelectDirectory Callback invoked to select a directory for settings or exports.
 * @param onSelectFile Callback invoked to select a file for settings or imports.
 * @param koin Pre-built Koin instance to use instead of starting a new one inside the composable. Required on iOS to prevent Koin initialization exceptions.
 */
@Suppress("FunctionName", "DEPRECATION")
@Composable
fun App(
    platformModule: org.koin.core.module.Module = module { },
    onImportRequested: () -> Boolean = { false },
    onBulkImageImportRequested: () -> Unit = {},
    onBackupRequested: () -> Unit = {},
    onRestoreRequested: () -> Unit = {},
    onExportRequested: (String, String) -> Unit = { _, _ -> },
    onSwitchDatabaseRequested: (() -> Unit)? = null,
    onDeleteDatabaseRequested: (() -> Unit)? = null,
    onExitRequested: (() -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    koin: Koin? = null,
) {
    val isDark = isSystemInDarkTheme()
    val colors =
        if (isDark) {
            DarkColors
        } else {
            LightColors
        }

    val koinContent: @Composable () -> Unit = {
        val catalogViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
        val settingsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.settings.presentation.SettingsViewModel>()

        var showCoreSchemaEditor by remember { mutableStateOf(false) }
        var showImportOverridesEditor by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            val schema = catalogViewModel.getCoreSchema()
            org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
                schema.map {
                    org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)
                }
        }

        val settingsState by settingsViewModel.state.collectAsState()
        val fontScale = settingsState.fontScaleMultiplier

        val scaledTypography =
            remember(fontScale) {
                androidx.compose.material3.Typography().scaled(fontScale)
            }

        MaterialTheme(colorScheme = colors, typography = scaledTypography) {
            if (showCoreSchemaEditor) {
                org.edranor.omnix.feature.settings.ui.CoreSchemaEditorDialog(
                    coreSchemaManager = catalogViewModel.coreSchemaManager,
                    onSaved = {
                        val resolvedSchema = catalogViewModel.getCoreSchema()
                        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
                            resolvedSchema.map {
                                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)
                            }
                        showCoreSchemaEditor = false
                    },
                    onDismissRequest = { showCoreSchemaEditor = false },
                )
            }
            if (showImportOverridesEditor) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { showImportOverridesEditor = false },
                    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
                        org.edranor.omnix.feature.referencedata.ui.ImportOverridesEditor(
                            onClose = { showImportOverridesEditor = false },
                        )
                    }
                }
            }
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.Catalog) }
            var showExportDialog by remember { mutableStateOf(false) }
            var showAboutDialog by remember { mutableStateOf(false) }

            if (showExportDialog) {
                val exportCatalogViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
                val datasetsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel>()
                org.edranor.omnix.feature.catalog.ui.ExportDialog(
                    viewModel = exportCatalogViewModel,
                    datasetsViewModel = datasetsViewModel,
                    onDismiss = { showExportDialog = false },
                    onExportRequested = onExportRequested,
                )
            }

            if (showAboutDialog) {
                AboutDialog(onDismiss = { showAboutDialog = false })
            }

            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    modifier = Modifier.fillMaxSize(),
                    drawerContent = {
                        ModalDrawerSheet(modifier = Modifier.width(Dimens.menuWidth).verticalScroll(rememberScrollState())) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Start,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                androidx.compose.material3.IconButton(onClick = { scope.launch { drawerState.close() } }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Menu")
                                }
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Icon(
                                    painter = org.edranor.omnix.ui.omnixLogoPainter(),
                                    contentDescription = "Omnix Logo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Text("Omnix Menu", style = MaterialTheme.typography.titleLarge)
                            }
                            HorizontalDivider()
                            NavigationDrawerItem(
                                label = { Text("Catalog") },
                                selected = currentDestination == AppDestination.Catalog,
                                onClick = {
                                    currentDestination = AppDestination.Catalog
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )

                            NavigationDrawerItem(
                                label = { Text("Inventory") },
                                selected = currentDestination == AppDestination.Inventory,
                                onClick = {
                                    currentDestination = AppDestination.Inventory
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            var pageSetsMenuExpanded by remember { mutableStateOf(false) }
                            NavigationDrawerItem(
                                label = { Text("Page Sets & Reports") },
                                selected =
                                    currentDestination == AppDestination.PageSets ||
                                        currentDestination == AppDestination.Albums ||
                                        currentDestination is AppDestination.Templates ||
                                        currentDestination is AppDestination.PageSetEditor ||
                                        currentDestination is AppDestination.AlbumEditor ||
                                        currentDestination is AppDestination.PageEditor,
                                onClick = { pageSetsMenuExpanded = !pageSetsMenuExpanded },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                                badge = {
                                    Icon(
                                        imageVector = if (pageSetsMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                    )
                                },
                            )
                            if (pageSetsMenuExpanded) {
                                NavigationDrawerItem(
                                    label = { Text("Page Sets") },
                                    selected =
                                        currentDestination == AppDestination.PageSets ||
                                            currentDestination == AppDestination.Albums ||
                                            currentDestination is AppDestination.PageSetEditor ||
                                            currentDestination is AppDestination.AlbumEditor ||
                                            currentDestination is AppDestination.PageEditor,
                                    onClick = {
                                        currentDestination = AppDestination.PageSets
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Page Templates") },
                                    selected = currentDestination is AppDestination.Templates,
                                    onClick = {
                                        currentDestination = AppDestination.Templates(returnDestination = AppDestination.Catalog)
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            var databaseMenuExpanded by remember { mutableStateOf(false) }
                            NavigationDrawerItem(
                                label = { Text("Database") },
                                selected = false,
                                onClick = { databaseMenuExpanded = !databaseMenuExpanded },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                                badge = {
                                    Icon(
                                        imageVector = if (databaseMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                    )
                                },
                            )
                            if (databaseMenuExpanded) {
                                Text(
                                    "IMPORT & EXPORT",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 32.dp, top = 8.dp, bottom = 4.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Import Data...") },
                                    selected = false,
                                    onClick = { onImportRequested() },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Bulk Import Images...") },
                                    selected = false,
                                    onClick = { onBulkImageImportRequested() },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Export Data...") },
                                    selected = false,
                                    onClick = { showExportDialog = true },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )

                                HorizontalDivider(modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 8.dp, bottom = 4.dp))
                                Text(
                                    "MANAGEMENT",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 32.dp, top = 8.dp, bottom = 4.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Backup Database...") },
                                    selected = false,
                                    onClick = { onBackupRequested() },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Restore Database...") },
                                    selected = false,
                                    onClick = { onRestoreRequested() },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                if (onSwitchDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Switch Database...") },
                                        selected = false,
                                        onClick = { onSwitchDatabaseRequested() },
                                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }
                                if (onDeleteDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Database...") },
                                        selected = false,
                                        onClick = { onDeleteDatabaseRequested() },
                                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            var configurationMenuExpanded by remember { mutableStateOf(false) }
                            NavigationDrawerItem(
                                label = { Text("Configuration") },
                                selected =
                                    currentDestination == AppDestination.ReferenceData ||
                                        currentDestination == AppDestination.DefaultGrading ||
                                        currentDestination == AppDestination.BlueprintManager,
                                onClick = { configurationMenuExpanded = !configurationMenuExpanded },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                                badge = {
                                    Icon(
                                        imageVector = if (configurationMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                    )
                                },
                            )
                            if (configurationMenuExpanded) {
                                NavigationDrawerItem(
                                    label = { Text("Reference Data") },
                                    selected = currentDestination == AppDestination.ReferenceData,
                                    onClick = {
                                        currentDestination = AppDestination.ReferenceData
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Grading Schemas") },
                                    selected = currentDestination == AppDestination.DefaultGrading,
                                    onClick = {
                                        currentDestination = AppDestination.DefaultGrading
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                HorizontalDivider(modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 8.dp, bottom = 4.dp))
                                var advancedMenuExpanded by remember { mutableStateOf(false) }
                                NavigationDrawerItem(
                                    label = { Text("Advanced") },
                                    selected = false,
                                    onClick = { advancedMenuExpanded = !advancedMenuExpanded },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    badge = {
                                        Icon(
                                            imageVector = if (advancedMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                        )
                                    },
                                )
                                if (advancedMenuExpanded) {
                                    NavigationDrawerItem(
                                        label = { Text("Import/Export UI Layouts") },
                                        selected = currentDestination == AppDestination.BlueprintManager,
                                        onClick = {
                                            currentDestination = AppDestination.BlueprintManager
                                            scope.launch { drawerState.close() }
                                        },
                                        modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                    NavigationDrawerItem(
                                        label = { Text("Default Item Fields...") },
                                        selected = false,
                                        onClick = {
                                            showCoreSchemaEditor = true
                                            scope.launch { drawerState.close() }
                                        },
                                        modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                    NavigationDrawerItem(
                                        label = { Text("Import Overrides (Global)...") },
                                        selected = false,
                                        onClick = {
                                            showImportOverridesEditor = true
                                            scope.launch { drawerState.close() }
                                        },
                                        modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                            NavigationDrawerItem(
                                label = { Text("Settings") },
                                selected = currentDestination == AppDestination.Settings,
                                onClick = {
                                    currentDestination = AppDestination.Settings
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )
                            NavigationDrawerItem(
                                label = { Text("About") },
                                selected = false,
                                onClick = {
                                    showAboutDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )
                            if (onExitRequested != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                                NavigationDrawerItem(
                                    label = { Text("Exit Omnix") },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        onExitRequested()
                                    },
                                    modifier = Modifier.padding(Dimens.paddingSmall),
                                )
                            }
                        }
                    },
                ) {
                    when (val dest = currentDestination) {
                        is AppDestination.Catalog ->
                            CatalogScreen(
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onViewItem = { itemId, edit -> currentDestination = AppDestination.ItemDetails(itemId, edit) },
                                onImportRequested = {
                                    scope.launch { onImportRequested() }
                                },
                                onExportCsvRequested = onExportRequested,
                                onQuickSwitch = { currentDestination = AppDestination.Inventory },
                            )

                        is AppDestination.Inventory ->
                            org.edranor.omnix.feature.inventory.ui.InventoryListScreen(
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onViewItem = { itemId ->
                                    currentDestination =
                                        AppDestination.ItemDetails(
                                            itemId = itemId,
                                            startInEditMode = false,
                                            returnDestination = AppDestination.Inventory,
                                        )
                                },
                                onExportRequested = onExportRequested,
                                onQuickSwitch = { currentDestination = AppDestination.Catalog },
                            )
                        is AppDestination.ReferenceData ->
                            ReferenceDataScreen(
                                onBack = {
                                    currentDestination = AppDestination.Catalog
                                },
                            )
                        is AppDestination.DefaultGrading ->
                            org.edranor.omnix.feature.settings.ui.DefaultGradingScreen(
                                onNavigateBack = {
                                    currentDestination = AppDestination.Catalog
                                },
                            )
                        is AppDestination.BlueprintManager ->
                            org.edranor.omnix.feature.catalog.ui.BlueprintManagerScreen(
                                viewModel = org.koin.compose.viewmodel.koinViewModel(),
                                modifier = Modifier.fillMaxSize(),
                                onClose = { currentDestination = AppDestination.Catalog },
                            )
                        is AppDestination.Settings ->
                            SettingsScreen(
                                onBack = {
                                    currentDestination = AppDestination.Catalog
                                },
                                onManageRules = { currentDestination = AppDestination.TransformationRules },
                                onSelectDirectory = onSelectDirectory,
                                onSelectFile = onSelectFile,
                            )
                        is AppDestination.Templates ->
                            org.edranor.omnix.feature.reports.ui.TemplateManagementScreen(
                                onBack = {
                                    currentDestination = dest.returnDestination ?: AppDestination.Catalog
                                },
                            )
                        is AppDestination.TransformationRules ->
                            org.edranor.omnix.feature.catalog.ui.TransformationRulesScreen(onBack = {
                                currentDestination = AppDestination.Settings
                            })
                        is AppDestination.ItemDetails -> {
                            val itemViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel>()
                            val catalogViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
                            val layoutViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel>()
                            val settingsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.settings.presentation.SettingsViewModel>()
                            val datasetsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel>()

                            val catalogState by catalogViewModel.state.collectAsState()
                            val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()
                            val layoutState by layoutViewModel.state.collectAsState()
                            val itemSettingsState by settingsViewModel.state.collectAsState()
                            val showCatalogsAsTab = itemSettingsState.showCatalogsAsTab
                            val showTagsAsTab = itemSettingsState.showTagsAsTab

                            var coreSchema by remember {
                                mutableStateOf(
                                    emptyList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>(),
                                )
                            }
                            LaunchedEffect(Unit) {
                                coreSchema = catalogViewModel.getCoreSchema()
                            }

                            val isFromInventory = dest.returnDestination is AppDestination.Inventory
                            val inventoryViewModel =
                                if (isFromInventory) {
                                    org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel>()
                                } else {
                                    null
                                }
                            val inventoryState = inventoryViewModel?.state?.collectAsState()?.value
                            val itemState by itemViewModel.state.collectAsState()

                            org.edranor.omnix.feature.catalog.ui.ReferenceItemDetailsScreen(
                                itemId = dest.itemId,
                                startInEditMode = dest.startInEditMode,
                                onBack = { currentDestination = dest.returnDestination ?: AppDestination.Catalog },
                                state = itemState,
                                onIntent = itemViewModel::processIntent,
                                uiEvents = itemViewModel.uiEvents,
                                onLoadImageBlob = itemViewModel::loadImageBlob,
                                onGetOrphanKeys = itemViewModel::getOrphanKeys,
                                onSearchReferenceItem = itemViewModel::searchReferenceItems,
                                searchQuery = if (isFromInventory && inventoryState != null) inventoryState.searchQuery else catalogState.searchQuery,
                                sortQuery = if (isFromInventory && inventoryState != null) inventoryState.sortQuery else catalogState.sortQuery,
                                activeCategoryId = if (isFromInventory && inventoryState != null) inventoryState.activeCategoryId else catalogState.activeCategoryId,
                                activeDatabaseName = if (isFromInventory && inventoryState != null) inventoryState.activeDatabaseName else catalogState.activeDatabaseName,
                                categories = if (isFromInventory && inventoryState != null) inventoryState.categories else catalogState.categories,
                                savedDatasets = savedDatasets,
                                totalCount = catalogState.totalItems,
                                databaseTotalItems = catalogState.databaseTotalItems,
                                layoutState = layoutState,
                                onUpdateDetailSettings = layoutViewModel.layoutManager::updateDetailSettings,
                                onUpdateEditSettings = layoutViewModel.layoutManager::updateEditSettings,
                                onReloadLayout = layoutViewModel::reloadLayout,
                                onResetToBlueprint = layoutViewModel.layoutManager::resetToBlueprint,
                                onSetActiveCategory = layoutViewModel::setActiveCategory,
                                showCatalogsAsTab = showCatalogsAsTab,
                                showTagsAsTab = showTagsAsTab,
                                onUpdateShowTagsAsTab = {
                                    settingsViewModel.processIntent(
                                        org.edranor.omnix.feature.settings.presentation.SettingsViewModel.Intent.UpdateShowTagsAsTab(it),
                                    )
                                },
                                onUpdateShowCatalogsAsTab = {
                                    settingsViewModel.processIntent(
                                        org.edranor.omnix.feature.settings.presentation.SettingsViewModel.Intent.UpdateShowCatalogsAsTab(
                                            it,
                                        ),
                                    )
                                },
                                coreSchema = coreSchema,
                            )
                        }
                        is AppDestination.PageSets, is AppDestination.Albums ->
                            org.edranor.omnix.feature.reports.ui.PageSetListScreen(
                                onBack = { currentDestination = AppDestination.Catalog },
                                onViewPageSet = { currentDestination = AppDestination.PageSetEditor(it) },
                                onManageTemplates = {
                                    currentDestination = AppDestination.Templates(returnDestination = AppDestination.PageSets)
                                },
                            )
                        is AppDestination.PageSetEditor ->
                            org.edranor.omnix.feature.reports.ui.PageSetEditorScreen(
                                pageSetId = dest.pageSetId,
                                onBack = { currentDestination = AppDestination.PageSets },
                                onOpenPage = { pageId -> currentDestination = AppDestination.PageEditor(pageId, dest.pageSetId) },
                                viewModel = org.koin.compose.viewmodel.koinViewModel(),
                            )
                        is AppDestination.AlbumEditor ->
                            org.edranor.omnix.feature.reports.ui.PageSetEditorScreen(
                                pageSetId = dest.albumId,
                                onBack = { currentDestination = AppDestination.PageSets },
                                onOpenPage = { pageId -> currentDestination = AppDestination.PageEditor(pageId, dest.albumId) },
                                viewModel = org.koin.compose.viewmodel.koinViewModel(),
                            )
                        is AppDestination.PageEditor ->
                            org.edranor.omnix.feature.reports.ui.PageEditorScreen(
                                pageId = dest.pageId,
                                pageSetId = dest.pageSetId,
                                onBack = { currentDestination = AppDestination.PageSetEditor(dest.pageSetId) },
                                onOpenPage = { currentDestination = AppDestination.PageEditor(it, dest.pageSetId) },
                                onViewItemDetail = { currentDestination = AppDestination.ItemDetails(it, false, dest) },
                            )
                    }
                }
            }
        }
    }

    if (koin != null) {
        KoinContext(koin, content = koinContent)
    } else {
        KoinApplication(
            application = {
                modules(appModule, repositoryModule, platformModule)
            },
            content = koinContent,
        )
    }
}
