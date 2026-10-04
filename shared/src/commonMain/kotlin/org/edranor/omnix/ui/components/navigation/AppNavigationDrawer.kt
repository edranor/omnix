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

package org.edranor.omnix.ui.components.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.omnixLogoPainter

/**
 * Actions related to database import, export, backup, restore, and management in [AppNavigationDrawer].
 *
 * @property onImportRequested Callback invoked when the user selects Import Data.
 * @property onBulkImageImportRequested Callback invoked when the user selects Bulk Import Images.
 * @property onExportRequested Callback invoked when the user selects Export Data.
 * @property onBackupRequested Callback invoked when the user selects Backup Database.
 * @property onRestoreRequested Callback invoked when the user selects Restore Database.
 * @property onSwitchDatabaseRequested Optional callback to switch to a different database.
 * @property onDeleteDatabaseRequested Optional callback to delete a database.
 */
data class DrawerDatabaseActions(
    val onImportRequested: () -> Boolean,
    val onBulkImageImportRequested: () -> Unit = {},
    val onExportRequested: () -> Unit = {},
    val onBackupRequested: () -> Unit = {},
    val onRestoreRequested: () -> Unit = {},
    val onSwitchDatabaseRequested: (() -> Unit)? = null,
    val onDeleteDatabaseRequested: (() -> Unit)? = null,
)

/**
 * Actions related to advanced configuration dialogs in [AppNavigationDrawer].
 *
 * @property onShowCoreSchemaEditor Callback to show the Default Item Fields dialog.
 * @property onShowImportOverridesEditor Callback to show the Import Overrides dialog.
 */
data class DrawerConfigurationActions(
    val onShowCoreSchemaEditor: () -> Unit = {},
    val onShowImportOverridesEditor: () -> Unit = {},
)

/**
 * Omnix modal navigation drawer component managing the side navigation menu
 * across Catalog, Inventory, Page Sets, Database operations, Reference Data,
 * Configuration, Settings, and Exit.
 *
 * @param drawerState State controlling the open/close state of the drawer.
 * @param currentDestination The currently active navigation destination.
 * @param onNavigate Callback invoked when navigating to a new destination.
 * @param databaseActions Database import, export, backup, restore, and management actions.
 * @param configurationActions Advanced configuration and schema editor actions.
 * @param onShowAboutDialog Callback to show the About dialog.
 * @param onExitRequested Optional callback to exit the application.
 * @param modifier Modifier to apply to the navigation drawer container.
 * @param content The main screen content to display inside the drawer container.
 */
@Composable
fun AppNavigationDrawer(
    drawerState: DrawerState,
    currentDestination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    databaseActions: DrawerDatabaseActions,
    configurationActions: DrawerConfigurationActions = DrawerConfigurationActions(),
    onShowAboutDialog: () -> Unit,
    onExitRequested: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentDestination !is AppDestination.PageEditor,
        modifier = modifier.fillMaxSize(),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(Dimens.menuWidth).verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = Dimens.paddingMedium,
                                top = Dimens.paddingMedium,
                                bottom = Dimens.paddingMedium,
                                end = Dimens.paddingLarge,
                            ),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { scope.launch { drawerState.close() } }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Menu")
                    }
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text("Omnix Menu", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        painter = omnixLogoPainter(),
                        contentDescription = "Omnix Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("Catalog") },
                    selected = currentDestination is AppDestination.Catalog,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onNavigate(AppDestination.Catalog)
                    },
                    modifier = Modifier.padding(Dimens.paddingSmall),
                )

                NavigationDrawerItem(
                    label = { Text("Inventory") },
                    selected = currentDestination is AppDestination.Inventory,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onNavigate(AppDestination.Inventory())
                    },
                    modifier = Modifier.padding(Dimens.paddingSmall),
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                var collectionsMenuExpanded by remember { mutableStateOf(false) }
                NavigationDrawerItem(
                    label = { Text("Collections") },
                    selected =
                        currentDestination is AppDestination.Sets ||
                            currentDestination == AppDestination.PageSets ||
                            currentDestination is AppDestination.Templates ||
                            currentDestination is AppDestination.PageSetEditor ||
                            currentDestination is AppDestination.PageEditor,
                    onClick = { collectionsMenuExpanded = !collectionsMenuExpanded },
                    modifier = Modifier.padding(Dimens.paddingSmall),
                    badge = {
                        Icon(
                            imageVector = if (collectionsMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                        )
                    },
                )
                if (collectionsMenuExpanded) {
                    NavigationDrawerItem(
                        label = { Text("Sets") },
                        selected = currentDestination is AppDestination.Sets,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppDestination.Sets())
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Page Sets") },
                        selected =
                            currentDestination == AppDestination.PageSets ||
                                currentDestination is AppDestination.PageSetEditor ||
                                currentDestination is AppDestination.PageEditor,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppDestination.PageSets)
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Page Templates") },
                        selected = currentDestination is AppDestination.Templates,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppDestination.Templates(returnDestination = AppDestination.Catalog))
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                NavigationDrawerItem(
                    label = { Text("Reports") },
                    selected = currentDestination is AppDestination.Reports,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onNavigate(AppDestination.Reports())
                    },
                    modifier = Modifier.padding(Dimens.paddingSmall),
                )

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
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 32.dp, top = 8.dp, bottom = 4.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Import Data...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            databaseActions.onImportRequested()
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Bulk Import Images...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            databaseActions.onBulkImageImportRequested()
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Export Data...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            databaseActions.onExportRequested()
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )

                    HorizontalDivider(modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 8.dp, bottom = 4.dp))
                    Text(
                        "MANAGEMENT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 32.dp, top = 8.dp, bottom = 4.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Backup Database...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            databaseActions.onBackupRequested()
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Restore Database...") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            databaseActions.onRestoreRequested()
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    if (databaseActions.onSwitchDatabaseRequested != null) {
                        NavigationDrawerItem(
                            label = { Text("Switch Database...") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                databaseActions.onSwitchDatabaseRequested()
                            },
                            modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        )
                    }
                    if (databaseActions.onDeleteDatabaseRequested != null) {
                        NavigationDrawerItem(
                            label = { Text("Delete Database...") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                databaseActions.onDeleteDatabaseRequested()
                            },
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
                            scope.launch { drawerState.close() }
                            onNavigate(AppDestination.ReferenceData)
                        },
                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Grading Schemas") },
                        selected = currentDestination == AppDestination.DefaultGrading,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigate(AppDestination.DefaultGrading)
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
                                scope.launch { drawerState.close() }
                                onNavigate(AppDestination.BlueprintManager)
                            },
                            modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("Default Item Fields...") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                configurationActions.onShowCoreSchemaEditor()
                            },
                            modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("Import Overrides (Global)...") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                configurationActions.onShowImportOverridesEditor()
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
                        scope.launch { drawerState.close() }
                        onNavigate(AppDestination.Settings)
                    },
                    modifier = Modifier.padding(Dimens.paddingSmall),
                )
                NavigationDrawerItem(
                    label = { Text("About") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onShowAboutDialog()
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
        content = content,
    )
}
