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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.PluginHookCoordinator
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel
import org.edranor.omnix.feature.catalog.ui.ExportDialog
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog
import org.edranor.omnix.feature.inventory.ui.ezentry.EZEntryDialog
import org.edranor.omnix.feature.referencedata.ui.ImportOverridesEditor
import org.edranor.omnix.feature.reports.domain.ReportsAutomationCoordinator
import org.edranor.omnix.feature.settings.ui.CoreSchemaEditorDialog
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.feature.sync.ui.MobileSyncDialog
import org.edranor.omnix.feature.sync.ui.MobileSyncReceiverDialog
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Manages application-scoped background coordinators and one-time startup plugin extraction.
 */
@Suppress("FunctionName")
@Composable
internal fun AppLifecycleEffects() {
    val hookCoordinator = koinInject<PluginHookCoordinator>()
    DisposableEffect(hookCoordinator) {
        hookCoordinator.start()
        onDispose { hookCoordinator.stop() }
    }

    val reportsCoordinator = koinInject<ReportsAutomationCoordinator>()
    DisposableEffect(reportsCoordinator) {
        reportsCoordinator.start()
        onDispose { reportsCoordinator.stop() }
    }

    val storefrontSyncOrchestrator = koinInject<StorefrontSyncOrchestrator>()
    DisposableEffect(storefrontSyncOrchestrator) {
        storefrontSyncOrchestrator.start()
        onDispose { storefrontSyncOrchestrator.stop() }
    }

    val bundledPluginsManager = koinInject<BundledPluginsManager>()
    val customToolsManager = koinInject<CustomToolsManager>()
    LaunchedEffect(bundledPluginsManager, customToolsManager) {
        initializeBundledPlugins(
            extractPlugins = { bundledPluginsManager.extractPlugins(overwrite = false) },
            syncBuiltInCategories = { bundledPluginsManager.syncBuiltInCategories(customToolsManager) },
        )
    }
}

/**
 * Hosts the currently active global [AppDialog], if any.
 */
@Suppress("FunctionName")
@Composable
internal fun AppDialogsHost(
    activeDialog: AppDialog?,
    coreSchemaManager: CoreSchemaManager,
    onDismiss: () -> Unit,
    onExportRequested: (String, String) -> Unit,
    onDatabaseReloaded: () -> Unit,
) {
    when (activeDialog) {
        AppDialog.CoreSchemaEditor -> {
            val catalogViewModel = koinViewModel<CatalogViewModel>()
            CoreSchemaEditorDialog(
                coreSchemaManager = coreSchemaManager,
                onSaved = {
                    catalogViewModel.triggerReapplySchema()
                    onDismiss()
                },
                onDismissRequest = onDismiss,
            )
        }
        AppDialog.ImportOverridesEditor -> {
            Dialog(
                onDismissRequest = onDismiss,
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ImportOverridesEditor(onClose = onDismiss)
                }
            }
        }
        AppDialog.MobileSync -> {
            if (supportsLocalApiServer) {
                MobileSyncDialog(onDismiss = onDismiss)
            } else {
                MobileSyncReceiverDialog(
                    onDismiss = onDismiss,
                    onDatabaseReloaded = onDatabaseReloaded,
                )
            }
        }
        AppDialog.Export -> {
            val exportCatalogViewModel = koinViewModel<CatalogViewModel>()
            val datasetsViewModel = koinViewModel<SavedDatasetsViewModel>()
            ExportDialog(
                viewModel = exportCatalogViewModel,
                datasetsViewModel = datasetsViewModel,
                onDismiss = onDismiss,
                onExportRequested = onExportRequested,
            )
        }
        AppDialog.About -> {
            AboutDialog(onDismiss = onDismiss)
        }
        AppDialog.EZEntry -> {
            EZEntryDialog(onDismiss = onDismiss)
        }
        is AppDialog.DirectEditInventory -> {
            InventoryAllocationDialog(
                referenceItemId = "",
                inventoryItemId = activeDialog.inventoryItemId,
                initialStatus = InventoryStatus.OWNED,
                onDismiss = onDismiss,
            )
        }
        null -> Unit
    }
}
