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
    val isMigrating by viewModel.isMigrating.collectAsState()
    val migrationProgress by viewModel.migrationProgress.collectAsState()
    val showMigrationCompleteDialog by viewModel.showMigrationCompleteDialog.collectAsState()

    if (showMigrationCompleteDialog) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissMigrationCompleteDialog() },
            title = { Text("Success") },
            text = { Text("Formatting rules applied.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.dismissMigrationCompleteDialog() },
                    modifier =
                        Modifier
                            .focusRequester(focusRequester)
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                    viewModel.dismissMigrationCompleteDialog()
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
    val tabs = if (onSelectDirectory != null) listOf("General", "Locations", "AlbumEasy", "Tools") else listOf("General", "Tools")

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

                                val fontScale by viewModel.fontScaleMultiplier.collectAsState()
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text("A", style = MaterialTheme.typography.bodySmall)
                                    androidx.compose.material3.Slider(
                                        value = fontScale,
                                        onValueChange = { viewModel.updateFontScaleMultiplier(it) },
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

                        // Layout Settings Card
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
                                    text = "Layout",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                                )
                                
                                val showCatalogsAsTab by viewModel.showCatalogsAsTab.collectAsState()
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Show Catalogs as Tab", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "If disabled, Catalogs will be shown at the bottom of the Details tab.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    androidx.compose.material3.Switch(
                                        checked = showCatalogsAsTab,
                                        onCheckedChange = { viewModel.updateShowCatalogsAsTab(it) }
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
                                    onClick = { viewModel.reapplyFormattingRules() },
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
                                    val textEditorPath by viewModel.textEditorPath.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = textEditorPath,
                                        onValueChange = { newValue ->
                                            viewModel.updateTextEditorPath(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectFile("Select Text Editor Executable", textEditorPath) { newPath ->
                                                        viewModel.updateTextEditorPath(newPath)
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
                                    val dbLocation by viewModel.defaultDatabaseLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = dbLocation.ifEmpty { "Default (Documents/Omnix/Databases)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateDefaultDatabaseLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Databases Location", dbLocation) { newPath ->
                                                        viewModel.updateDefaultDatabaseLocation(newPath)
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
                                    val backupLocation by viewModel.defaultBackupLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = backupLocation.ifEmpty { "Default (Documents/Omnix/Backups)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateDefaultBackupLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Backups Location", backupLocation) { newPath ->
                                                        viewModel.updateDefaultBackupLocation(newPath)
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
                                        text = "Transfer Location (Import/Export)",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    val defaultTransferLocation by viewModel.defaultTransferLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = defaultTransferLocation.ifEmpty { "Default (Documents/Omnix/Transfers)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateDefaultTransferLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select Default Transfer Location",
                                                        defaultTransferLocation,
                                                    ) { newPath ->
                                                        viewModel.updateDefaultTransferLocation(newPath)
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
                                    val editorDocumentsLocation by viewModel.editorDocumentsLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = editorDocumentsLocation.ifEmpty { "Default (Documents/Omnix/tmp)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateEditorDocumentsLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select Editor Documents Location",
                                                        editorDocumentsLocation,
                                                    ) { newPath ->
                                                        viewModel.updateEditorDocumentsLocation(newPath)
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
                                    val albumEasyPath by viewModel.albumEasyPath.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = albumEasyPath,
                                        onValueChange = { newValue ->
                                            viewModel.updateAlbumEasyPath(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectFile?.invoke("Select AlbumEasy Executable", albumEasyPath) { newPath ->
                                                        viewModel.updateAlbumEasyPath(newPath)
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
                                    val albumEasyOutputLocation by viewModel.albumEasyOutputLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = albumEasyOutputLocation.ifEmpty { "Default (Editor Documents Location)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateAlbumEasyOutputLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory(
                                                        "Select AlbumEasy Output Directory",
                                                        albumEasyOutputLocation,
                                                    ) { newPath ->
                                                        viewModel.updateAlbumEasyOutputLocation(newPath)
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
                                    val templatesLocation by viewModel.templatesLocation.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = templatesLocation.ifEmpty { "Default (Documents/Omnix/Templates)" },
                                        onValueChange = { newValue ->
                                            viewModel.updateTemplatesLocation(newValue)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onSelectDirectory("Select Templates Directory", templatesLocation) { newPath ->
                                                        viewModel.updateTemplatesLocation(newPath)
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
                                    val defaultAlbumTemplate by viewModel.defaultAlbumTemplate.collectAsState()
                                    androidx.compose.material3.OutlinedTextField(
                                        value = defaultAlbumTemplate,
                                        onValueChange = { newValue ->
                                            viewModel.updateDefaultAlbumTemplate(newValue)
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
                }
            }
        }
    }
}
