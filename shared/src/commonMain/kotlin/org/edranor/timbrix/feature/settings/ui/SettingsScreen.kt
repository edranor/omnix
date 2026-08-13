package org.edranor.timbrix.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.remember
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
import org.edranor.timbrix.feature.settings.presentation.SettingsViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SettingsScreen(
    onBack: () -> Unit,
    onManageRules: () -> Unit = {},
    onSelectDirectory: ((current: String, onSelected: (String) -> Unit) -> Unit)? = null,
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
                    .padding(paddingValues)
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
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
                            modifier = Modifier.padding(end = Dimens.paddingSmall)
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
                            modifier = Modifier.padding(end = Dimens.paddingSmall)
                        )
                        Text("Re-apply Formatting Rules")
                    }
                }
            }

            // Location Settings (only show if onSelectDirectory is provided, i.e. Desktop)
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
                            text = "Location Settings",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Default locations for databases and backups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            text = "Database Location",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        val defaultDatabaseLocation by viewModel.defaultDatabaseLocation.collectAsState()
                        androidx.compose.material3.OutlinedTextField(
                            value = defaultDatabaseLocation.ifEmpty { "Default (Documents/Timbrix/Databases)" },
                            onValueChange = { newValue ->
                                viewModel.updateDefaultDatabaseLocation(newValue)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        onSelectDirectory(defaultDatabaseLocation) { newPath ->
                                            viewModel.updateDefaultDatabaseLocation(newPath)
                                        }
                                    }
                                ) {
                                    androidx.compose.material3.Icon(
                                        Icons.Outlined.Folder,
                                        contentDescription = "Browse Database Location"
                                    )
                                }
                            }
                        )

                        Text(
                            text = "Backup Location",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        val defaultBackupLocation by viewModel.defaultBackupLocation.collectAsState()
                        androidx.compose.material3.OutlinedTextField(
                            value = defaultBackupLocation.ifEmpty { "Default (Documents/Timbrix/Backups)" },
                            onValueChange = { newValue ->
                                viewModel.updateDefaultBackupLocation(newValue)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        onSelectDirectory(defaultBackupLocation) { newPath ->
                                            viewModel.updateDefaultBackupLocation(newPath)
                                        }
                                    }
                                ) {
                                    androidx.compose.material3.Icon(
                                        Icons.Outlined.Folder,
                                        contentDescription = "Browse Backup Location"
                                    )
                                }
                            }
                        )

                        Text(
                            text = "Transfer Location (Import/Export)",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        val defaultTransferLocation by viewModel.defaultTransferLocation.collectAsState()
                        androidx.compose.material3.OutlinedTextField(
                            value = defaultTransferLocation.ifEmpty { "Default (Documents/Timbrix/Transfers)" },
                            onValueChange = { newValue ->
                                viewModel.updateDefaultTransferLocation(newValue)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        onSelectDirectory(defaultTransferLocation) { newPath ->
                                            viewModel.updateDefaultTransferLocation(newPath)
                                        }
                                    }
                                ) {
                                    androidx.compose.material3.Icon(
                                        Icons.Outlined.Folder,
                                        contentDescription = "Browse Transfer Location"
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
