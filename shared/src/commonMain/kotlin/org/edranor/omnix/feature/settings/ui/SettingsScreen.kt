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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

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
                        // General Tab
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Column(
                                modifier = Modifier.padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Font Scale",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                                )

                                val fontScale = state.fontScaleMultiplier
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text("A", style = MaterialTheme.typography.bodySmall)
                                    androidx.compose.material3.Slider(
                                        value = fontScale,
                                        onValueChange = { viewModel.processIntent(SettingsViewModel.Intent.UpdateFontScaleMultiplier(it)) },
                                        valueRange = 0.8f..1.5f,
                                        steps = 6,
                                        modifier = Modifier.weight(1f).padding(horizontal = Dimens.paddingMedium),
                                    )
                                    Text("A", style = MaterialTheme.typography.titleLarge)
                                }
                                Text(
                                    text = "Current Scale: ${((fontScale * 10).roundToInt()) / 10f}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Spacer(modifier = Modifier.padding(Dimens.paddingSmall))

                                if (isMigrating || migrationProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { migrationProgress },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        // Data Transformation Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Column(
                                modifier = Modifier.padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                Text(
                                    text = "Data Formatting",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text =
                                        "Retroactively re-calculate computed fields (like Size) for all items " +
                                            "in the database based on current import rules.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                androidx.compose.material3.OutlinedButton(
                                    onClick = onManageRules,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    androidx.compose.material3.Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = "Manage Transformation Rules",
                                        modifier = Modifier.padding(end = Dimens.paddingSmall),
                                    )
                                    Text("Manage Transformation Rules")
                                }

                                androidx.compose.material3.OutlinedButton(
                                    onClick = { viewModel.processIntent(SettingsViewModel.Intent.ReapplyFormattingRules) },
                                    enabled = !isMigrating,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    androidx.compose.material3.Icon(
                                        Icons.Outlined.Refresh,
                                        contentDescription = "Re-apply Formatting Rules",
                                        modifier = Modifier.padding(end = Dimens.paddingSmall),
                                    )
                                    Text("Re-apply Formatting Rules")
                                }
                            }
                        }

                        // External Editors Card
                        if (onSelectFile != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.paddingMedium),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    Text(
                                        text = "External Editors",
                                        style = MaterialTheme.typography.titleMedium,
                                    )

                                    Text(
                                        text = "Text Editor Executable Path",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(top = Dimens.paddingSmall),
                                    )
                                    val textEditorPath = state.textEditorPath
                                    androidx.compose.material3.OutlinedTextField(
                                        value = textEditorPath,
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateTextEditorPath(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectFile("Select Text Editor Executable", textEditorPath) { newPath ->
                                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateTextEditorPath(newPath))
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Text Editor Location",
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    "Locations" -> {
                        // Locations Tab
                        if (onSelectDirectory != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.paddingMedium),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    Text(
                                        text = "Omnix Folder Locations",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "Default locations for databases and backups.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    Text(
                                        text = "Databases Location",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(top = Dimens.paddingSmall),
                                    )
                                    val dbLocation = state.defaultDatabaseLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = dbLocation.ifEmpty { "Default (Documents/Omnix/Databases)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultDatabaseLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Databases Location", dbLocation) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateDefaultDatabaseLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Databases Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Backups Location",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val backupLocation = state.defaultBackupLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = backupLocation.ifEmpty { "Default (Documents/Omnix/Backups)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultBackupLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Backups Location", backupLocation) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateDefaultBackupLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Backups Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Layout Blueprints Location",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val defaultLayoutsLocation = state.defaultLayoutsLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = defaultLayoutsLocation.ifEmpty { "Default (Documents/Omnix/Blueprints)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultLayoutsLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select Default Layout Blueprints Location",
                                                        defaultLayoutsLocation,
                                                    ) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateDefaultLayoutsLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Layout Blueprints Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Transfer Location (Import/Export)",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val defaultTransferLocation = state.defaultTransferLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = defaultTransferLocation.ifEmpty { "Default (Documents/Omnix/Transfers)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultTransferLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select Default Transfer Location",
                                                        defaultTransferLocation,
                                                    ) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateDefaultTransferLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Transfer Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Editor Documents Location",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val editorDocumentsLocation = state.editorDocumentsLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = editorDocumentsLocation.ifEmpty { "Default (Documents/Omnix/tmp)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateEditorDocumentsLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select Editor Documents Location",
                                                        editorDocumentsLocation,
                                                    ) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateEditorDocumentsLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Editor Documents Location",
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    "AlbumEasy" -> {
                        // External Tools Tab
                        if (onSelectDirectory != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.paddingMedium),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    Text(
                                        text = "AlbumEasy Settings",
                                        style = MaterialTheme.typography.titleMedium,
                                    )

                                    Text(
                                        text = "AlbumEasy Executable Path",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val albumEasyPath = state.albumEasyPath
                                    androidx.compose.material3.OutlinedTextField(
                                        value = albumEasyPath,
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyPath(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectFile?.invoke("Select AlbumEasy Executable", albumEasyPath) { newPath ->
                                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyPath(newPath))
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse AlbumEasy Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "AlbumEasy Output Directory",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val albumEasyOutputLocation = state.albumEasyOutputLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = albumEasyOutputLocation.ifEmpty { "Default (Editor Documents Location)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyOutputLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select AlbumEasy Output Directory",
                                                        albumEasyOutputLocation,
                                                    ) { newPath ->
                                                        viewModel.processIntent(
                                                            SettingsViewModel.Intent.UpdateAlbumEasyOutputLocation(newPath),
                                                        )
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse AlbumEasy Output Directory",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Templates Directory",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val templatesLocation = state.templatesLocation
                                    androidx.compose.material3.OutlinedTextField(
                                        value = templatesLocation.ifEmpty { "Default (Documents/Omnix/Templates)" },
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateTemplatesLocation(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Templates Directory", templatesLocation) { newPath ->
                                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateTemplatesLocation(newPath))
                                                    }
                                                },
                                            ) {
                                                androidx.compose.material3.Icon(
                                                    Icons.Outlined.Folder,
                                                    contentDescription = "Browse Templates Location",
                                                )
                                            }
                                        },
                                    )

                                    Text(
                                        text = "Default Album Template",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val defaultAlbumTemplate = state.defaultAlbumTemplate
                                    androidx.compose.material3.OutlinedTextField(
                                        value = defaultAlbumTemplate,
                                        onValueChange = { newValue ->
                                            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultAlbumTemplate(newValue))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("e.g. default.jinja") },
                                    )
                                }
                            }
                        }
                    }
                    "Tools" -> {
                        CustomToolsSettingsPanel()
                    }
                    "Importers" -> {
                        CustomScriptsSettingsPanel(onSelectFile = onSelectFile)
                    }
                }
            }
        }
    }
}
