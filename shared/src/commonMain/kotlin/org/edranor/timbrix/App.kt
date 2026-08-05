package org.edranor.timbrix

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.di.appModule
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.ui.CatalogScreen
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.ConditionsRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.edranor.timbrix.feature.referencedata.ui.ReferenceDataScreen
import org.edranor.timbrix.feature.settings.ui.SettingsScreen
import org.edranor.timbrix.theme.DarkColors
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.theme.LightColors
import org.koin.compose.KoinApplication
import org.koin.dsl.module

/**
 * Represents the main navigation destinations within the application.
 */
enum class AppDestination {
    CATALOG,
    REFERENCE_DATA,
    SETTINGS,
}

/**
 * The main composable for the Timbrix application.
 *
 * It sets up the material theme, navigation drawer, and routing between
 * the primary screens (Catalog and Reference Data).
 *
 * @param repository The repository for accessing collectibles data. Defaults to null.
 * @param onImportRequested Callback invoked when the user selects the import action.
 */
@Suppress("FunctionName")
@Composable
fun App(
    platformModule: org.koin.core.module.Module = module { },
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

    val repositoryModule =
        module {
            factory { ReferenceItemsRepository(get()) }
            factory { CategoriesRepository(get()) }
            factory { PublishersRepository(get()) }
            factory { CountriesRepository(get()) }
            factory { DataSourcesRepository(get()) }
            factory { SettingsRepository(get()) }
            factory { ConditionsRepository(get()) }
        }

    MaterialTheme(colorScheme = colors) {
        KoinApplication(application = {
            modules(
                appModule,
                repositoryModule,
                platformModule,
            )
        }) {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            var currentDestination by remember { mutableStateOf(AppDestination.CATALOG) }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(Dimens.menuWidth)) {
                        Text("Timbrix Menu", modifier = Modifier.padding(Dimens.paddingMedium), style = MaterialTheme.typography.titleLarge)
                        HorizontalDivider()
                        NavigationDrawerItem(
                            label = { Text("Catalog") },
                            selected = currentDestination == AppDestination.CATALOG,
                            onClick = {
                                currentDestination = AppDestination.CATALOG
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(Dimens.paddingSmall),
                        )
                        NavigationDrawerItem(
                            label = { Text("Reference Data") },
                            selected = currentDestination == AppDestination.REFERENCE_DATA,
                            onClick = {
                                currentDestination = AppDestination.REFERENCE_DATA
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(Dimens.paddingSmall),
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                        NavigationDrawerItem(
                            label = { Text("Settings") },
                            selected = currentDestination == AppDestination.SETTINGS,
                            onClick = {
                                currentDestination = AppDestination.SETTINGS
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(Dimens.paddingSmall),
                        )
                        NavigationDrawerItem(
                            label = { Text("Import Data...") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onImportRequested()
                            },
                            modifier = Modifier.padding(Dimens.paddingSmall),
                        )
                    }
                },
            ) {
                when (currentDestination) {
                    AppDestination.CATALOG -> CatalogScreen(onOpenDrawer = { scope.launch { drawerState.open() } })
                    AppDestination.REFERENCE_DATA -> ReferenceDataScreen(onBack = { currentDestination = AppDestination.CATALOG })
                    AppDestination.SETTINGS -> SettingsScreen(onBack = { currentDestination = AppDestination.CATALOG })
                }
            }
        }
    }
}
