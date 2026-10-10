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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.settings.ui.tabs.SettingsAlbumEasyTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsApisTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsGeneralTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsLocationsTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsReportTriggersTab
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Application settings and preferences screen with category tabs for general options,
 * database and tool locations, custom scripts/tools, AlbumEasy integration, APIs, and report triggers.
 *
 * @param onBack Callback invoked to navigate back to the previous screen.
 * @param onOpenDrawer Optional callback to open the navigation drawer.
 * @param backLabel Label text for the back navigation button.
 * @param onManageRules Callback invoked to navigate to transformation rules management.
 * @param onSelectDirectory Optional callback to open a native directory picker.
 * @param onSelectFile Optional callback to open a native file picker.
 * @param viewModel Injected [SettingsViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    onManageRules: () -> Unit = {},
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isMigrating = state.isMigrating
    val migrationProgress = state.migrationProgress
    val showMigrationCompleteDialog = state.showMigrationCompleteDialog

    if (showMigrationCompleteDialog) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        AlertDialog(
            onDismissRequest = { viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog) },
            title = { Text("Success") },
            text = { Text("Formatting rules applied.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog) },
                    modifier =
                        Modifier
                            .focusRequester(focusRequester)
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                    viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog)
                                    true
                                } else {
                                    false
                                }
                            },
                ) {
                    Text("OK")
                }
            },
        )
    }

    val categories =
        remember(onSelectDirectory) {
            if (onSelectDirectory != null) {
                listOf(
                    SettingsCategory(
                        id = "general",
                        title = "General",
                        subtitle = "Application preferences, formatting rules, and backup behavior",
                        icon = Icons.Outlined.Settings,
                    ),
                    SettingsCategory(
                        id = "locations",
                        title = "Locations",
                        subtitle = "File system directories for databases, backups, templates, and plugins",
                        icon = Icons.Outlined.Folder,
                    ),
                    SettingsCategory(
                        id = "albumeasy",
                        title = "AlbumEasy",
                        subtitle = "AlbumEasy page generator executable, output paths, and custom fonts",
                        icon = Icons.Outlined.Description,
                    ),
                    SettingsCategory(
                        id = "tools",
                        title = "Tools",
                        subtitle = "External launchers, context tools, and bundled plugin library",
                        icon = Icons.Outlined.Build,
                    ),
                    SettingsCategory(
                        id = "triggers",
                        title = "Report Triggers",
                        subtitle = "Configure automated report execution on domain lifecycle events",
                        icon = Icons.Outlined.PlayCircle,
                    ),
                    SettingsCategory(
                        id = "apis",
                        title = "APIs",
                        subtitle = "Local API server, Clipper receiver, and external service credentials",
                        icon = Icons.Outlined.Hub,
                    ),
                    SettingsCategory(
                        id = "importers",
                        title = "Importers",
                        subtitle = "Custom JavaScript importer scripts for processing external data files",
                        icon = Icons.Outlined.FileDownload,
                    ),
                )
            } else {
                listOf(
                    SettingsCategory(
                        id = "general",
                        title = "General",
                        subtitle = "Application preferences, formatting rules, and backup behavior",
                        icon = Icons.Outlined.Settings,
                    ),
                    SettingsCategory(
                        id = "tools",
                        title = "Tools",
                        subtitle = "External launchers, context tools, and bundled plugin library",
                        icon = Icons.Outlined.Build,
                    ),
                    SettingsCategory(
                        id = "triggers",
                        title = "Report Triggers",
                        subtitle = "Configure automated report execution on domain lifecycle events",
                        icon = Icons.Outlined.PlayCircle,
                    ),
                    SettingsCategory(
                        id = "apis",
                        title = "APIs",
                        subtitle = "Local API server, Clipper receiver, and external service credentials",
                        icon = Icons.Outlined.Hub,
                    ),
                    SettingsCategory(
                        id = "importers",
                        title = "Importers",
                        subtitle = "Custom JavaScript importer scripts for processing external data files",
                        icon = Icons.Outlined.FileDownload,
                    ),
                )
            }
        }
    var selectedCategoryIndex by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onOpenDrawer != null) {
                        TooltipIconButton(
                            text = "Main Menu",
                            onClick = onOpenDrawer,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Main Menu",
                            )
                        }
                    } else {
                        TooltipIconButton(
                            text = backLabel,
                            onClick = onBack,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                title = { Text("Settings") },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { paddingValues ->
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            Surface(
                modifier =
                    Modifier
                        .width(220.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = backLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        selected = false,
                        onClick = onBack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(44.dp),
                        colors =
                            NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    categories.forEachIndexed { index, category ->
                        val selected = selectedCategoryIndex == index
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            selected = selected,
                            onClick = { selectedCategoryIndex = index },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(44.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        )
                    }
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            val currentCategory = categories.getOrElse(selectedCategoryIndex) { categories.first() }
            val detailScrollState = key(currentCategory.id) { rememberScrollState() }

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium)
                            .verticalScroll(detailScrollState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = currentCategory.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = currentCategory.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    when (currentCategory.id) {
                        "general" -> {
                            SettingsGeneralTab(
                                state = state,
                                onManageRules = onManageRules,
                                onSelectFile = onSelectFile,
                                onUpdateFontScale = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateFontScaleMultiplier(it))
                                },
                                onReapplyFormattingRules = {
                                    viewModel.processIntent(SettingsViewModel.Intent.ReapplyFormattingRules)
                                },
                                onUpdateTextEditorPath = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateTextEditorPath(it))
                                },
                                onUpdateBackupOnExit = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateBackupOnExit(it))
                                },
                            )
                        }
                        "locations" -> {
                            if (onSelectDirectory != null) {
                                SettingsLocationsTab(
                                    state = state,
                                    onSelectDirectory = onSelectDirectory,
                                    onUpdateDefaultDatabaseLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultDatabaseLocation(it))
                                    },
                                    onUpdateDefaultBackupLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultBackupLocation(it))
                                    },
                                    onUpdateDefaultImportLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultImportLocation(it))
                                    },
                                    onUpdateDefaultExportLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultExportLocation(it))
                                    },
                                    onUpdateEditorDocumentsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateEditorDocumentsLocation(it))
                                    },
                                    onUpdateDefaultLayoutsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultLayoutsLocation(it))
                                    },
                                    onUpdateTemplatesLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateTemplatesLocation(it))
                                    },
                                    onUpdateReferenceDataLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateReferenceDataLocation(it))
                                    },
                                    onUpdatePluginsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdatePluginsLocation(it))
                                    },
                                )
                            }
                        }
                        "albumeasy" -> {
                            val locationsTabIndex = categories.indexOfFirst { it.id == "locations" }
                            SettingsAlbumEasyTab(
                                state = state,
                                onSelectFile = onSelectFile,
                                onSelectDirectory = onSelectDirectory,
                                onNavigateToLocations = {
                                    if (locationsTabIndex >= 0) selectedCategoryIndex = locationsTabIndex
                                },
                                onUpdateAlbumEasyPath = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyPath(it))
                                },
                                onUpdateAlbumEasyOutputLocation = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyOutputLocation(it))
                                },
                                onAddFont = {
                                    viewModel.processIntent(SettingsViewModel.Intent.AddAlbumEasyCustomFont(it))
                                },
                                onUpdateFont = { oldAlias, font ->
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyCustomFont(oldAlias, font))
                                },
                                onDeleteFont = {
                                    viewModel.processIntent(SettingsViewModel.Intent.DeleteAlbumEasyCustomFont(it))
                                },
                            )
                        }
                        "tools" -> {
                            CustomToolsSettingsPanel()
                        }
                        "triggers" -> {
                            SettingsReportTriggersTab()
                        }
                        "apis" -> {
                            SettingsApisTab(
                                state = state,
                                onUpdateApiServerEnabled = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateApiServerEnabled(it))
                                },
                                onUpdateApiServerPort = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateApiServerPort(it))
                                },
                                onRestartApiServer = {
                                    viewModel.processIntent(SettingsViewModel.Intent.RestartApiServer)
                                },
                                onUpdateGeminiApiKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateGeminiApiKey(it))
                                },
                            )
                        }
                        "importers" -> {
                            CustomScriptsSettingsPanel(onSelectFile = onSelectFile)
                        }
                    }
                }
            }
        }
    }
}

private data class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)
