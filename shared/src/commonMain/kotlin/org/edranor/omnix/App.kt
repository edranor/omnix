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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import org.edranor.omnix.companion.ui.CompanionShell
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.resources.registerComposeBundledResources
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.theme.DarkColors
import org.edranor.omnix.theme.LightColors
import org.edranor.omnix.theme.scaled
import org.edranor.omnix.ui.components.navigation.AppNavigationDrawer
import org.edranor.omnix.ui.components.navigation.DrawerConfigurationActions
import org.edranor.omnix.ui.components.navigation.DrawerDatabaseActions
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.NavigationShortcutsMode
import org.edranor.omnix.ui.navigation.NavigationStack
import org.edranor.omnix.ui.navigation.handleNavigationKeyEvent
import org.edranor.omnix.ui.navigation.rememberNavigationStack
import org.koin.compose.KoinApplication
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

/**
 * Host platform callbacks supplied to [App] for file/directory pickers, database lifecycle,
 * and import/export operations.
 *
 * @property onImportRequested Callback invoked when the user selects the import action.
 * @property onBulkImageImportRequested Callback invoked when the user selects the bulk image import action.
 * @property onBackupRequested Callback invoked when the user requests a database backup.
 * @property onRestoreRequested Callback invoked when the user requests a database restore.
 * @property onExportRequested Callback invoked when the user requests a database export.
 * @property onSwitchDatabaseRequested Callback invoked to switch to a different database.
 * @property onDeleteDatabaseRequested Callback invoked to delete a database.
 * @property onExitRequested Callback invoked to exit the application.
 * @property onSelectDirectory Callback invoked to select a directory for settings or exports.
 * @property onSelectFile Callback invoked to select a file for settings or imports.
 * @property onDatabaseReloaded Callback invoked when the active database has been reloaded.
 */
data class AppHostActions(
    val onImportRequested: () -> Boolean = { false },
    val onBulkImageImportRequested: () -> Unit = {},
    val onBackupRequested: () -> Unit = {},
    val onRestoreRequested: () -> Unit = {},
    val onExportRequested: (String, String) -> Unit = { _, _ -> },
    val onSwitchDatabaseRequested: (() -> Unit)? = null,
    val onDeleteDatabaseRequested: (() -> Unit)? = null,
    val onExitRequested: (() -> Unit)? = null,
    val onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onDatabaseReloaded: () -> Unit = {},
)

/**
 * The main entry point composable for the Omnix application.
 *
 * It sets up the material theme, navigation drawer, DI context, and routing between
 * the primary screens (Catalog, Inventory, Reference Data, and Settings).
 *
 * @param platformModule Platform-specific Koin module to inject dependencies.
 * @param koin Pre-built Koin instance to use instead of starting a new one inside the composable. Required on iOS to prevent Koin initialization exceptions.
 * @param hostActions Platform callbacks for import/export, database management, and file pickers.
 */
@Suppress("FunctionName")
@Composable
fun App(
    platformModule: Module = module { },
    koin: Koin? = null,
    hostActions: AppHostActions = AppHostActions(),
) {
    RegisterBundledResourcesOnce()
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors

    EnsureViewModelStoreOwner {
        val renderContent: @Composable () -> Unit = {
            AppContent(
                colors = colors,
                hostActions = hostActions,
            )
        }

        if (koin != null) {
            @Suppress("DEPRECATION")
            KoinContext(koin, content = renderContent)
        } else {
            KoinApplication(
                configuration =
                    koinConfiguration {
                        modules(appModule, repositoryModule, platformModule)
                    },
                content = renderContent,
            )
        }
    }
}

@Suppress("FunctionName")
@Composable
private fun AppContent(
    colors: ColorScheme,
    hostActions: AppHostActions,
) {
    AppLifecycleEffects()

    val coreSchemaManager = koinInject<CoreSchemaManager>()
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val appShellSettings by collectAppShellSettings(settingsViewModel.state)
    val fontScale = appShellSettings.fontScaleMultiplier
    val shortcutsMode = appShellSettings.navigationShortcutsMode

    val scaledTypography =
        remember(fontScale) {
            Typography().scaled(fontScale)
        }

    MaterialTheme(colorScheme = colors, typography = scaledTypography) {
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val navigationStack = rememberNavigationStack(AppDestination.Catalog)
        val currentDestination = navigationStack.currentDestination
        var shellState by remember { mutableStateOf(AppShellState()) }

        val toggleDrawer: () -> Unit =
            remember(scope, drawerState) {
                {
                    scope.launch {
                        if (drawerState.isOpen) drawerState.close() else drawerState.open()
                    }
                }
            }

        val navigateToDestination: (AppDestination) -> Unit =
            remember(drawerState, scope, navigationStack) {
                { dest ->
                    if (drawerState.isOpen) {
                        scope.launch { drawerState.close() }
                    }
                    navigateFromAppShell(navigationStack, dest)
                }
            }

        AppDialogsHost(
            activeDialog = shellState.activeDialog,
            coreSchemaManager = coreSchemaManager,
            onDismiss = { shellState = shellState.dismissDialog() },
            hostActions = hostActions,
        )

        val appEventBus = koinInject<AppEventBus>()
        LaunchedEffect(appEventBus) {
            appEventBus.openItemEvents.collect { event ->
                if (drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                }
                shellState = handleOpenItemEvent(shellState, navigationStack, event)
            }
        }

        if (shellState.isCompanionModeActive) {
            CompanionShell(
                onExitCompanionMode = { shellState = shellState.exitCompanionMode() },
                onDatabaseReloaded = hostActions.onDatabaseReloaded,
            )
        } else {
            Surface(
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
                            onImportRequested = hostActions.onImportRequested,
                            onBulkImageImportRequested = hostActions.onBulkImageImportRequested,
                            onExportRequested = { shellState = shellState.openDialog(AppDialog.Export) },
                            onBackupRequested = hostActions.onBackupRequested,
                            onRestoreRequested = hostActions.onRestoreRequested,
                            onSwitchDatabaseRequested = hostActions.onSwitchDatabaseRequested,
                            onDeleteDatabaseRequested = hostActions.onDeleteDatabaseRequested,
                            onSyncRequested = { shellState = shellState.openDialog(AppDialog.MobileSync) },
                        ),
                    configurationActions =
                        DrawerConfigurationActions(
                            onShowCoreSchemaEditor = { shellState = shellState.openDialog(AppDialog.CoreSchemaEditor) },
                            onShowImportOverridesEditor = { shellState = shellState.openDialog(AppDialog.ImportOverridesEditor) },
                        ),
                    onShowAboutDialog = { shellState = shellState.openDialog(AppDialog.About) },
                    onExitRequested = hostActions.onExitRequested,
                ) {
                    AppDestinationHost(
                        currentDestination = currentDestination,
                        navigationStack = navigationStack,
                        onOpenDrawer = toggleDrawer,
                        onOpenEZEntry = { shellState = shellState.openDialog(AppDialog.EZEntry) },
                        hostActions = hostActions,
                    )
                }
            }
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
