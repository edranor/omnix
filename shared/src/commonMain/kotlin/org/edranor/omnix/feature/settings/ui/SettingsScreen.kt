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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.settings.ui.tabs.SettingsAlbumEasyTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsGeneralTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsLocationsTab
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SettingsScreen(
    onBack: () -> Unit,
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

    var selectedTabIndex by remember { androidx.compose.runtime.mutableStateOf(0) }
    val tabs =
        if (onSelectDirectory != null) {
            listOf(
                "General",
                "Locations",
                "AlbumEasy",
                "Tools",
                "Importers",
            )
        } else {
            listOf("General", "Tools", "Importers")
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                actions = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                    }
                },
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            if (tabs.size > 1) {
                androidx.compose.material3.PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    tabs.forEachIndexed { index, title ->
                        androidx.compose.material3.Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { Text(title) },
                        )
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(Dimens.paddingMedium)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                when (tabs[selectedTabIndex]) {
                    "General" -> {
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
                    "Locations" -> {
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
                    "AlbumEasy" -> {
                        val locationsTabIndex = tabs.indexOf("Locations")
                        SettingsAlbumEasyTab(
                            state = state,
                            onSelectFile = onSelectFile,
                            onSelectDirectory = onSelectDirectory,
                            onNavigateToLocations = {
                                if (locationsTabIndex >= 0) selectedTabIndex = locationsTabIndex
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
                    "Tools" -> {
                        CustomToolsSettingsPanel(
                            geminiApiKey = state.geminiApiKey,
                            onUpdateGeminiApiKey = {
                                viewModel.processIntent(SettingsViewModel.Intent.UpdateGeminiApiKey(it))
                            },
                        )
                    }
                    "Importers" -> {
                        CustomScriptsSettingsPanel(onSelectFile = onSelectFile)
                    }
                }
            }
        }
    }
}
