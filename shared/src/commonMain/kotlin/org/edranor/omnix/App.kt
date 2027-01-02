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
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.resources.registerComposeBundledResources
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.edranor.omnix.feature.catalog.ui.CatalogScreen
import org.edranor.omnix.feature.catalog.ui.ItemDetailsScreenHost
import org.edranor.omnix.feature.referencedata.ui.ReferenceDataScreen
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.SettingsScreen
import org.edranor.omnix.theme.DarkColors
import org.edranor.omnix.theme.LightColors
import org.edranor.omnix.theme.scaled
import org.edranor.omnix.ui.components.navigation.AppNavigationDrawer
import org.edranor.omnix.ui.components.navigation.DrawerConfigurationActions
import org.edranor.omnix.ui.components.navigation.DrawerDatabaseActions
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.InventoryAllocationTab
import org.edranor.omnix.ui.navigation.ItemDetailsSource
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.edranor.omnix.ui.navigation.NavigationShortcutsMode
import org.edranor.omnix.ui.navigation.NavigationStack
import org.edranor.omnix.ui.navigation.handleNavigationKeyEvent
import org.edranor.omnix.ui.navigation.rememberNavigationStack
import org.koin.compose.KoinApplication
import org.koin.compose.KoinContext
import org.koin.core.Koin
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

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
 * @param onDatabaseReloaded Callback invoked when the active database has been reloaded.
 */
@Suppress("FunctionName")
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
    onDatabaseReloaded: () -> Unit = {},
) {
    RegisterBundledResourcesOnce()
    val isDark = isSystemInDarkTheme()
    val colors =
        if (isDark) {
            DarkColors
        } else {
            LightColors
        }

    val koinContent: @Composable () -> Unit = {
        val hookCoordinator = org.koin.compose.koinInject<org.edranor.omnix.core.domain.tools.PluginHookCoordinator>()
        androidx.compose.runtime.DisposableEffect(hookCoordinator) {
            hookCoordinator.start()
            onDispose { hookCoordinator.stop() }
        }

        val reportsCoordinator = org.koin.compose.koinInject<org.edranor.omnix.feature.reports.domain.ReportsAutomationCoordinator>()
        androidx.compose.runtime.DisposableEffect(reportsCoordinator) {
            reportsCoordinator.start()
            onDispose { reportsCoordinator.stop() }
        }

        val storefrontSyncOrchestrator = org.koin.compose.koinInject<org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator>()
        androidx.compose.runtime.DisposableEffect(storefrontSyncOrchestrator) {
            storefrontSyncOrchestrator.start()
            onDispose { storefrontSyncOrchestrator.stop() }
        }

        val bundledPluginsManager = org.koin.compose.koinInject<org.edranor.omnix.core.domain.tools.BundledPluginsManager>()
        val customToolsManager = org.koin.compose.koinInject<org.edranor.omnix.core.domain.tools.CustomToolsManager>()
        androidx.compose.runtime.LaunchedEffect(bundledPluginsManager, customToolsManager) {
            initializeBundledPlugins(
                extractPlugins = { bundledPluginsManager.extractPlugins(overwrite = false) },
                syncBuiltInCategories = { bundledPluginsManager.syncBuiltInCategories(customToolsManager) },
            )
        }

        val coreSchemaManager = org.koin.compose.koinInject<org.edranor.omnix.feature.catalog.domain.CoreSchemaManager>()
        val settingsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.settings.presentation.SettingsViewModel>()

        val appShellSettings by collectAppShellSettings(settingsViewModel.state)
        val fontScale = appShellSettings.fontScaleMultiplier

        val scaledTypography =
            remember(fontScale) {
                androidx.compose.material3.Typography().scaled(fontScale)
            }

        MaterialTheme(colorScheme = colors, typography = scaledTypography) {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val navigationStack = rememberNavigationStack(AppDestination.Catalog)
            val currentDestination = navigationStack.currentDestination
            var shellState by remember { mutableStateOf(AppShellState()) }

            when (val activeDialog = shellState.activeDialog) {
                AppDialog.CoreSchemaEditor -> {
                    val catalogViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
                    org.edranor.omnix.feature.settings.ui.CoreSchemaEditorDialog(
                        coreSchemaManager = coreSchemaManager,
                        onSaved = {
                            catalogViewModel.triggerReapplySchema()
                            shellState = shellState.dismissDialog()
                        },
                        onDismissRequest = { shellState = shellState.dismissDialog() },
                    )
                }
                AppDialog.ImportOverridesEditor -> {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = { shellState = shellState.dismissDialog() },
                        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
                            org.edranor.omnix.feature.referencedata.ui.ImportOverridesEditor(
                                onClose = { shellState = shellState.dismissDialog() },
                            )
                        }
                    }
                }
                AppDialog.MobileSync -> {
                    if (supportsLocalApiServer) {
                        org.edranor.omnix.feature.sync.ui.MobileSyncDialog(
                            onDismiss = { shellState = shellState.dismissDialog() },
                        )
                    } else {
                        org.edranor.omnix.feature.sync.ui.MobileSyncReceiverDialog(
                            onDismiss = { shellState = shellState.dismissDialog() },
                            onDatabaseReloaded = onDatabaseReloaded,
                        )
                    }
                }
                AppDialog.Export -> {
                    val exportCatalogViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
                    val datasetsViewModel = org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel>()
                    org.edranor.omnix.feature.catalog.ui.ExportDialog(
                        viewModel = exportCatalogViewModel,
                        datasetsViewModel = datasetsViewModel,
                        onDismiss = { shellState = shellState.dismissDialog() },
                        onExportRequested = onExportRequested,
                    )
                }
                AppDialog.About -> {
                    AboutDialog(onDismiss = { shellState = shellState.dismissDialog() })
                }
                AppDialog.EZEntry -> {
                    org.edranor.omnix.feature.inventory.ui.ezentry.EZEntryDialog(
                        onDismiss = { shellState = shellState.dismissDialog() },
                    )
                }
                is AppDialog.DirectEditInventory -> {
                    org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                        referenceItemId = "",
                        inventoryItemId = activeDialog.inventoryItemId,
                        initialStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                        onDismiss = { shellState = shellState.dismissDialog() },
                    )
                }
                null -> Unit
            }

            val shortcutsMode = appShellSettings.navigationShortcutsMode
            val navigateToDestination: (AppDestination) -> Unit = { dest ->
                if (drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                }
                navigateFromAppShell(navigationStack, dest)
            }

            val appEventBus = org.koin.compose.koinInject<org.edranor.omnix.core.eventbus.AppEventBus>()
            androidx.compose.runtime.LaunchedEffect(appEventBus) {
                appEventBus.openItemEvents.collect { event ->
                    if (drawerState.isOpen) {
                        scope.launch { drawerState.close() }
                    }
                    shellState = handleOpenItemEvent(shellState, navigationStack, event)
                }
            }

            if (shellState.isCompanionModeActive) {
                org.edranor.omnix.companion.ui.CompanionShell(
                    onExitCompanionMode = { shellState = shellState.exitCompanionMode() },
                    onDatabaseReloaded = onDatabaseReloaded,
                )
            } else {
                androidx.compose.material3.Surface(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .onPreviewKeyEvent { event ->
                                handleNavigationKeyEvent(
                                    keyEvent = event,
                                    mode = shortcutsMode,
                                    onNavigate = navigateToDestination,
                                    onOpenEZEntry = { shellState = shellState.openDialog(AppDialog.EZEntry) },
                                )
                            },
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppNavigationDrawer(
                        drawerState = drawerState,
                        currentDestination = currentDestination,
                        onNavigate = navigateToDestination,
                        navigationShortcutsMode = shortcutsMode,
                        onEnterCompanionMode = { shellState = shellState.enterCompanionMode() },
                        onOpenEZEntry = { shellState = shellState.openDialog(AppDialog.EZEntry) },
                        databaseActions =
                            DrawerDatabaseActions(
                                onImportRequested = onImportRequested,
                                onBulkImageImportRequested = onBulkImageImportRequested,
                                onExportRequested = { shellState = shellState.openDialog(AppDialog.Export) },
                                onBackupRequested = onBackupRequested,
                                onRestoreRequested = onRestoreRequested,
                                onSwitchDatabaseRequested = onSwitchDatabaseRequested,
                                onDeleteDatabaseRequested = onDeleteDatabaseRequested,
                                onSyncRequested = { shellState = shellState.openDialog(AppDialog.MobileSync) },
                            ),
                        configurationActions =
                            DrawerConfigurationActions(
                                onShowCoreSchemaEditor = { shellState = shellState.openDialog(AppDialog.CoreSchemaEditor) },
                                onShowImportOverridesEditor = { shellState = shellState.openDialog(AppDialog.ImportOverridesEditor) },
                            ),
                        onShowAboutDialog = { shellState = shellState.openDialog(AppDialog.About) },
                        onExitRequested = onExitRequested,
                    ) {
                        when (val dest = currentDestination) {
                            is AppDestination.Catalog ->
                                CatalogScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack =
                                        if (dest.hasReturnPath) {
                                            { navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog) }
                                        } else {
                                            null
                                        },
                                    onViewItem = { itemId, edit ->
                                        navigationStack.navigateTo(AppDestination.ItemDetails(itemId, edit))
                                    },
                                    onImportRequested = { onImportRequested() },
                                    onExportCsvRequested = onExportRequested,
                                    onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Inventory(clearThemeFilter = true)) },
                                    onNavigateToSets = {
                                        navigationStack.navigateTo(
                                            AppDestination.Sets(
                                                initialCategoryId = dest.initialCategoryId,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    onOpenValuationComps = { categoryId ->
                                        navigationStack.navigateTo(
                                            AppDestination.ValuationWorkbench(
                                                initialCategoryId = categoryId ?: dest.initialCategoryId,
                                                initialTab = org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.COMPARABLE_SALES,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    initialSearchQuery = dest.initialSearchQuery,
                                    initialCategoryId = dest.initialCategoryId,
                                    clearThemeFilter = dest.clearThemeFilter,
                                )

                            is AppDestination.Inventory ->
                                org.edranor.omnix.feature.inventory.ui.InventoryListScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onOpenEZEntry = { shellState = shellState.openDialog(AppDialog.EZEntry) },
                                    onBack =
                                        if (dest.hasReturnPath) {
                                            { navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog) }
                                        } else {
                                            null
                                        },
                                    onViewItem = { itemId ->
                                        navigationStack.navigateTo(
                                            AppDestination.ItemDetails(
                                                itemId = itemId,
                                                startInEditMode = false,
                                                source = ItemDetailsSource.Inventory,
                                                initialTab = ItemDetailsTab.Inventory,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    onNavigateToSets = {
                                        navigationStack.navigateTo(
                                            AppDestination.Sets(
                                                initialCategoryId = dest.initialCategoryId,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    onOpenValuationAssistant = { categoryId, _ ->
                                        navigationStack.navigateTo(
                                            AppDestination.ValuationWorkbench(
                                                initialCategoryId = categoryId ?: dest.initialCategoryId,
                                                initialTab = org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.RULES_AND_BATCH,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    onOpenValuationComps = { categoryId ->
                                        navigationStack.navigateTo(
                                            AppDestination.ValuationWorkbench(
                                                initialCategoryId = categoryId ?: dest.initialCategoryId,
                                                initialTab = org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.COMPARABLE_SALES,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    initialSearchQuery = dest.initialSearchQuery,
                                    initialCategoryId = dest.initialCategoryId,
                                    clearThemeFilter = dest.clearThemeFilter,
                                    onExportRequested = onExportRequested,
                                    onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Catalog(clearThemeFilter = true)) },
                                )
                            is AppDestination.Sets -> {
                                org.edranor.omnix.feature.catalog.ui.SetsScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                    initialCategoryId = dest.initialCategoryId,
                                    initialSetId = dest.initialSetId,
                                    onViewInCatalog = { set ->
                                        navigationStack.navigateTo(
                                            AppDestination.Catalog(
                                                initialSearchQuery = "set:\"${set.name}\"",
                                                initialCategoryId = set.categoryId,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    onViewInInventory = { set ->
                                        navigationStack.navigateTo(
                                            AppDestination.Inventory(
                                                initialSearchQuery = "set:\"${set.name}\"",
                                                initialCategoryId = set.categoryId,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                )
                            }
                            is AppDestination.Sections -> {
                                org.edranor.omnix.feature.referencedata.ui.SectionsScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                )
                            }
                            is AppDestination.Themes -> {
                                org.edranor.omnix.feature.referencedata.ui.ThemesScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                )
                            }
                            is AppDestination.Locations -> {
                                org.edranor.omnix.feature.referencedata.ui.LocationsScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                )
                            }
                            is AppDestination.ReferenceData -> {
                                ReferenceDataScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                )
                            }
                            is AppDestination.DefaultGrading -> {
                                org.edranor.omnix.feature.settings.ui.DefaultGradingScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onNavigateBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                )
                            }
                            is AppDestination.BlueprintManager ->
                                org.edranor.omnix.feature.catalog.ui.BlueprintManagerScreen(
                                    viewModel = org.koin.compose.viewmodel.koinViewModel(),
                                    modifier = Modifier.fillMaxSize(),
                                    onClose = { navigationStack.popBack(fallback = AppDestination.Catalog) },
                                )
                            is AppDestination.Settings -> {
                                SettingsScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                    onManageRules = {
                                        navigationStack.navigateTo(
                                            AppDestination.TransformationRules(returnDestination = AppDestination.Settings),
                                        )
                                    },
                                    onSelectDirectory = onSelectDirectory,
                                    onSelectFile = onSelectFile,
                                )
                            }
                            is AppDestination.Templates ->
                                org.edranor.omnix.feature.reports.ui.TemplateManagementScreen(
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                )
                            is AppDestination.Reports -> {
                                org.edranor.omnix.feature.reports.ui.ReportsScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                    initialCategoryId = dest.initialCategoryId,
                                    onExportRequested = onExportRequested,
                                )
                            }
                            is AppDestination.ValuationWorkbench -> {
                                val valuationCatalogViewModel =
                                    org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
                                val valuationInventoryViewModel =
                                    org.koin.compose.viewmodel.koinViewModel<org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel>()
                                val valuationCatalogState by valuationCatalogViewModel.state.collectAsState()
                                val valuationInventoryState by valuationInventoryViewModel.state.collectAsState()
                                val preferInventory = dest.returnDestination is AppDestination.Inventory
                                val activeCategoryId =
                                    dest.initialCategoryId
                                        ?: if (preferInventory) {
                                            valuationInventoryState.activeCategoryId ?: valuationCatalogState.activeCategoryId
                                        } else {
                                            valuationCatalogState.activeCategoryId ?: valuationInventoryState.activeCategoryId
                                        }
                                org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchScreen(
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    onOpenReferenceItem = { refId ->
                                        navigationStack.navigateTo(
                                            AppDestination.ItemDetails(
                                                itemId = refId,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                    initialCategoryId = activeCategoryId,
                                    initialTab = dest.initialTab,
                                    onSelectFile = onSelectFile,
                                    onSelectDirectory = onSelectDirectory,
                                )
                            }
                            is AppDestination.TransformationRules ->
                                org.edranor.omnix.feature.catalog.ui.TransformationRulesScreen(onBack = {
                                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                })
                            is AppDestination.ItemDetails ->
                                ItemDetailsScreenHost(
                                    dest = dest,
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    onSearchInCatalog = { query ->
                                        navigationStack.navigateTo(
                                            AppDestination.Catalog(
                                                initialSearchQuery = query,
                                            ),
                                        )
                                    },
                                    onViewInInventory = { invId, categoryId, searchQuery ->
                                        val returnDest = dest.copy(initialTab = ItemDetailsTab.Inventory)
                                        navigationStack.replaceCurrent(returnDest)
                                        navigationStack.navigateTo(
                                            AppDestination.Inventory(
                                                initialSearchQuery = searchQuery ?: "id:\"${invId.trim().replace("\"", "")}\"",
                                                initialCategoryId = categoryId,
                                                returnDestination = returnDest,
                                                clearThemeFilter = true,
                                            ),
                                        )
                                    },
                                    onOpenValuationAssistant = { categoryId, workbenchTab, returnTab, invId ->
                                        val returnDest =
                                            dest.copy(
                                                initialTab = returnTab,
                                                initialInventoryItemIdToEdit = invId,
                                                initialAllocationTabIndex =
                                                    if (invId != null) {
                                                        InventoryAllocationTab.VALUATION.tabIndex
                                                    } else {
                                                        InventoryAllocationTab.DETAILS.tabIndex
                                                    },
                                                openRequestId = if (invId != null) dest.openRequestId + 1 else dest.openRequestId,
                                            )
                                        navigationStack.replaceCurrent(returnDest)
                                        navigationStack.navigateTo(
                                            AppDestination.ValuationWorkbench(
                                                initialCategoryId = categoryId,
                                                initialTab = workbenchTab,
                                                returnDestination = returnDest,
                                            ),
                                        )
                                    },
                                )
                            is AppDestination.PageSets -> {
                                org.edranor.omnix.feature.reports.ui.PageSetListScreen(
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = {
                                        navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                                    },
                                    backLabel = "Back",
                                    onOpenPage = { pageId, pageSetId ->
                                        navigationStack.navigateTo(AppDestination.PageEditor(pageId, pageSetId))
                                    },
                                    onManageTemplates = {
                                        navigationStack.navigateTo(
                                            AppDestination.Templates(returnDestination = AppDestination.PageSets(dest.returnDestination)),
                                        )
                                    },
                                )
                            }
                            is AppDestination.PageSetEditor -> {
                                org.edranor.omnix.feature.reports.ui.PageSetListScreen(
                                    initialPageSetId = dest.pageSetId,
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    onBack = { navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog) },
                                    backLabel = "Back",
                                    onOpenPage = { pageId, pageSetId ->
                                        navigationStack.navigateTo(AppDestination.PageEditor(pageId, pageSetId))
                                    },
                                    onManageTemplates = {
                                        navigationStack.navigateTo(
                                            templatesDestinationFrom(dest),
                                        )
                                    },
                                )
                            }
                            is AppDestination.PageEditor ->
                                org.edranor.omnix.feature.reports.ui.PageEditorScreen(
                                    pageId = dest.pageId,
                                    pageSetId = dest.pageSetId,
                                    onBack = { navigationStack.popBack(fallback = AppDestination.PageSetEditor(dest.pageSetId)) },
                                    onOpenPage = { navigationStack.navigateTo(AppDestination.PageEditor(it, dest.pageSetId)) },
                                    onViewItemDetail = {
                                        navigationStack.navigateTo(
                                            AppDestination.ItemDetails(
                                                itemId = it,
                                                startInEditMode = false,
                                                initialTab = ItemDetailsTab.Inventory,
                                                returnDestination = dest,
                                            ),
                                        )
                                    },
                                )
                        }
                    }
                }
            }
        }
    }

    EnsureViewModelStoreOwner {
        if (koin != null) {
            @Suppress("DEPRECATION")
            KoinContext(koin, content = koinContent)
        } else {
            KoinApplication(
                configuration =
                    koinConfiguration {
                        modules(appModule, repositoryModule, platformModule)
                    },
                content = koinContent,
            )
        }
    }
}

internal data class AppShellSettings(
    val fontScaleMultiplier: Float,
    val navigationShortcutsMode: NavigationShortcutsMode,
)

@Composable
internal fun collectAppShellSettings(settingsFlow: StateFlow<SettingsViewState>): State<AppShellSettings> =
    remember(settingsFlow) {
        settingsFlow
            .map { state ->
                AppShellSettings(
                    fontScaleMultiplier = state.fontScaleMultiplier,
                    navigationShortcutsMode = state.navigationShortcutsMode,
                )
            }.distinctUntilChanged()
    }.collectAsState(
        initial =
            AppShellSettings(
                fontScaleMultiplier = settingsFlow.value.fontScaleMultiplier,
                navigationShortcutsMode = settingsFlow.value.navigationShortcutsMode,
            ),
    )

@Suppress("FunctionName")
@Composable
internal fun RegisterBundledResourcesOnce(register: () -> Unit = ::registerComposeBundledResources) {
    remember {
        register()
        Unit
    }
}

internal suspend fun initializeBundledPlugins(
    extractPlugins: suspend () -> Unit,
    syncBuiltInCategories: suspend () -> Unit,
    onError: (Exception) -> Unit = { e ->
        OmnixLogger.e("App", "Failed to initialize bundled plugins: ${e.message}", e)
    },
) {
    try {
        extractPlugins()
        syncBuiltInCategories()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onError(e)
    }
}

internal fun navigateFromAppShell(
    navigationStack: NavigationStack,
    destination: AppDestination,
) {
    if (destination is AppDestination.Catalog) {
        navigationStack.resetTo(destination)
    } else {
        navigationStack.navigateTo(destination)
    }
}

internal fun templatesDestinationFrom(source: AppDestination.PageSetEditor): AppDestination.Templates =
    AppDestination.Templates(returnDestination = source)

@Suppress("FunctionName")
@Composable
internal fun EnsureViewModelStoreOwner(
    existingOwner: ViewModelStoreOwner? = LocalViewModelStoreOwner.current,
    createFallbackStore: () -> ViewModelStore = { ViewModelStore() },
    content: @Composable () -> Unit,
) {
    if (existingOwner != null) {
        content()
    } else {
        val fallbackViewModelStore = remember { createFallbackStore() }
        val fallbackViewModelStoreOwner =
            remember(fallbackViewModelStore) {
                object : ViewModelStoreOwner {
                    override val viewModelStore: ViewModelStore = fallbackViewModelStore
                }
            }
        DisposableEffect(fallbackViewModelStore) {
            onDispose { fallbackViewModelStore.clear() }
        }
        CompositionLocalProvider(LocalViewModelStoreOwner provides fallbackViewModelStoreOwner) {
            content()
        }
    }
}
