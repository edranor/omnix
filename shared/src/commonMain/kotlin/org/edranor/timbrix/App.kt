package org.edranor.timbrix

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.timbrix.di.appModule
import org.edranor.timbrix.di.repositoryModule
import org.edranor.timbrix.feature.catalog.ui.CatalogScreen
import org.edranor.timbrix.feature.referencedata.ui.ReferenceDataScreen
import org.edranor.timbrix.feature.settings.ui.SettingsScreen
import org.edranor.timbrix.theme.DarkColors
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.theme.LightColors
import org.edranor.timbrix.theme.scaled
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

    data object Inventory : AppDestination()

    data object Templates : AppDestination()

    data object Albums : AppDestination()

    data class AlbumEditor(val albumId: String) : AppDestination()

    data class PageEditor(val pageId: String, val albumId: String) : AppDestination()

    data class ItemDetails(
        val itemId: String,
        val startInEditMode: Boolean = false,
        val returnDestination: AppDestination? = null,
    ) : AppDestination()
}

/**
 * The main entry point composable for the Timbrix application.
 *
 * It sets up the material theme, navigation drawer, DI context, and routing between
 * the primary screens (Catalog, Inventory, Reference Data, and Settings).
 *
 * @param platformModule Platform-specific Koin module to inject dependencies.
 * @param onImportRequested Callback invoked when the user selects the import action.
 * @param onBackupRequested Callback invoked when the user requests a database backup.
 * @param onRestoreRequested Callback invoked when the user requests a database restore.
 * @param onExportRequested Callback invoked when the user requests a database export.
 * @param onSwitchDatabaseRequested Callback invoked to switch to a different database.
 * @param onDeleteDatabaseRequested Callback invoked to delete a database.
 * @param onDeleteDataFileRequested Callback invoked to delete an exported data file.
 * @param onExitRequested Callback invoked to exit the application.
 * @param onSelectDirectory Callback invoked to select a directory for settings or exports.
 * @param koin Pre-built Koin instance to use instead of starting a new one.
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
    onDeleteDataFileRequested: (() -> Unit)? = null,
    onExitRequested: (() -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    /**
     * Pre-built Koin instance to use instead of starting a new one inside the composable.
     * Required on iOS to prevent Koin initialization exceptions from crossing the
     * Kotlin/Native → Objective-C boundary and triggering terminateWithUnhandledException.
     * Leave null on Android/Desktop where KoinApplication manages the lifecycle.
     */
    koin: Koin? = null,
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

    val koinContent: @Composable () -> Unit = {
        val settingsRepository = org.koin.compose.koinInject<org.edranor.timbrix.data.repository.SettingsRepository>()
        val fontScale by settingsRepository.fontScaleMultiplier.collectAsState()

        val albumRepository = org.koin.compose.koinInject<org.edranor.timbrix.feature.reports.data.AlbumRepository>()
        val albums by albumRepository.getAllAlbumsFlow().collectAsState(emptyList())

        val scaledTypography =
            remember(fontScale) {
                androidx.compose.material3.Typography().scaled(fontScale)
            }

        MaterialTheme(colorScheme = colors, typography = scaledTypography) {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.Catalog) }
            var showExportDialog by remember { mutableStateOf(false) }

            if (showExportDialog) {
                val catalogViewModel = org.koin.compose.koinInject<org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel>()
                org.edranor.timbrix.feature.catalog.ui.ExportDialog(
                    viewModel = catalogViewModel,
                    onDismiss = { showExportDialog = false },
                    onExportRequested = onExportRequested,
                )
            }

            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    modifier = Modifier.fillMaxSize(),
                    drawerContent = {
                        ModalDrawerSheet(modifier = Modifier.width(Dimens.menuWidth)) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Start,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                androidx.compose.material3.IconButton(onClick = { scope.launch { drawerState.close() } }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Menu")
                                }
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                Text("Timbrix Menu", style = MaterialTheme.typography.titleLarge)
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
                            var csvMenuExpanded by remember { mutableStateOf(false) }
                            NavigationDrawerItem(
                                label = { Text("Import/Export Data") },
                                selected = false,
                                onClick = { csvMenuExpanded = !csvMenuExpanded },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                                badge = {
                                    Icon(
                                        imageVector = if (csvMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                    )
                                },
                            )
                            if (csvMenuExpanded) {
                                NavigationDrawerItem(
                                    label = { Text("Import Data...") },
                                    selected = false,
                                    onClick = {
                                        if (!onImportRequested()) {
                                            // do nothing, import requested
                                        }
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Bulk Import Images...") },
                                    selected = false,
                                    onClick = {
                                        onBulkImageImportRequested()
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Export Data...") },
                                    selected = false,
                                    onClick = {
                                        showExportDialog = true
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                if (onDeleteDataFileRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Data File...") },
                                        selected = false,
                                        onClick = {
                                            onDeleteDataFileRequested()
                                        },
                                        modifier =
                                            Modifier.padding(
                                                start = 32.dp,
                                                end = Dimens.paddingSmall,
                                                top = Dimens.paddingSmall,
                                                bottom = Dimens.paddingSmall,
                                            ),
                                    )
                                }
                            }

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
                                NavigationDrawerItem(
                                    label = { Text("Backup Database...") },
                                    selected = false,
                                    onClick = {
                                        onBackupRequested()
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Restore Database...") },
                                    selected = false,
                                    onClick = {
                                        onRestoreRequested()
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                if (onSwitchDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Switch Database...") },
                                        selected = false,
                                        onClick = {
                                            onSwitchDatabaseRequested()
                                        },
                                        modifier =
                                            Modifier.padding(
                                                start = 32.dp,
                                                end = Dimens.paddingSmall,
                                                top = Dimens.paddingSmall,
                                                bottom = Dimens.paddingSmall,
                                            ),
                                    )
                                }
                                if (onDeleteDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Database...") },
                                        selected = false,
                                        onClick = {
                                            onDeleteDatabaseRequested()
                                        },
                                        modifier =
                                            Modifier.padding(
                                                start = 32.dp,
                                                end = Dimens.paddingSmall,
                                                top = Dimens.paddingSmall,
                                                bottom = Dimens.paddingSmall,
                                            ),
                                    )
                                }
                            }
                            var albumsMenuExpanded by remember { mutableStateOf(false) }
                            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                            NavigationDrawerItem(
                                label = { Text("Albums") },
                                selected = false,
                                onClick = { albumsMenuExpanded = !albumsMenuExpanded },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                                badge = {
                                    Icon(
                                        imageVector = if (albumsMenuExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                    )
                                },
                            )
                            if (albumsMenuExpanded) {
                                NavigationDrawerItem(
                                    label = { Text("Manage Albums...") },
                                    selected = currentDestination == AppDestination.Albums,
                                    onClick = {
                                        currentDestination = AppDestination.Albums
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                                albums.forEach { album ->
                                    NavigationDrawerItem(
                                        label = { Text(album.name) },
                                        selected =
                                            currentDestination is AppDestination.AlbumEditor &&
                                                (currentDestination as AppDestination.AlbumEditor).albumId == album.id,
                                        onClick = {
                                            currentDestination = AppDestination.AlbumEditor(album.id)
                                            scope.launch { drawerState.close() }
                                        },
                                        modifier =
                                            Modifier.padding(
                                                start = 32.dp,
                                                end = Dimens.paddingSmall,
                                                top = Dimens.paddingSmall,
                                                bottom = Dimens.paddingSmall,
                                            ),
                                    )
                                }
                                NavigationDrawerItem(
                                    label = { Text("Templates") },
                                    selected = currentDestination == AppDestination.Templates,
                                    onClick = {
                                        currentDestination = AppDestination.Templates
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier =
                                        Modifier.padding(
                                            start = 32.dp,
                                            end = Dimens.paddingSmall,
                                            top = Dimens.paddingSmall,
                                            bottom = Dimens.paddingSmall,
                                        ),
                                )
                            }
                            NavigationDrawerItem(
                                label = { Text("Reference Data") },
                                selected = currentDestination == AppDestination.ReferenceData,
                                onClick = {
                                    currentDestination = AppDestination.ReferenceData
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )
                            NavigationDrawerItem(
                                label = { Text("Settings") },
                                selected = currentDestination == AppDestination.Settings,
                                onClick = {
                                    currentDestination = AppDestination.Settings
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(Dimens.paddingSmall),
                            )
                            if (onExitRequested != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                                NavigationDrawerItem(
                                    label = { Text("Exit Timbrix") },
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
                            org.edranor.timbrix.feature.inventory.ui.InventoryListScreen(
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onViewItem = { itemId -> currentDestination = AppDestination.ItemDetails(itemId, false) },
                                onExportRequested = onExportRequested,
                                onQuickSwitch = { currentDestination = AppDestination.Catalog },
                            )
                        is AppDestination.ReferenceData ->
                            ReferenceDataScreen(
                                onBack = {
                                    currentDestination = AppDestination.Catalog
                                },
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
                            org.edranor.timbrix.feature.reports.ui.TemplateManagementScreen(
                                onBack = {
                                    currentDestination = AppDestination.Albums
                                },
                            )
                        is AppDestination.TransformationRules ->
                            org.edranor.timbrix.feature.catalog.ui.TransformationRulesScreen(onBack = {
                                currentDestination = AppDestination.Settings
                            })
                        is AppDestination.ItemDetails ->
                            org.edranor.timbrix.feature.catalog.ui.ReferenceItemDetailsScreen(
                                itemId = dest.itemId,
                                startInEditMode = dest.startInEditMode,
                                onBack = { currentDestination = dest.returnDestination ?: AppDestination.Catalog },
                            )
                        is AppDestination.Albums ->
                            org.edranor.timbrix.feature.reports.ui.AlbumListScreen(
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onViewAlbum = { currentDestination = AppDestination.AlbumEditor(it) },
                                onManageTemplates = { currentDestination = AppDestination.Templates },
                            )
                        is AppDestination.AlbumEditor ->
                            org.edranor.timbrix.feature.reports.ui.AlbumEditorScreen(
                                albumId = dest.albumId,
                                onBack = { currentDestination = AppDestination.Albums },
                                onOpenPage = { pageId -> currentDestination = AppDestination.PageEditor(pageId, dest.albumId) },
                            )
                        is AppDestination.PageEditor ->
                            org.edranor.timbrix.feature.reports.ui.AlbumPageEditorScreen(
                                pageId = dest.pageId,
                                albumId = dest.albumId,
                                onBack = { currentDestination = AppDestination.AlbumEditor(dest.albumId) },
                                onOpenPage = { currentDestination = AppDestination.PageEditor(it, dest.albumId) },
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
