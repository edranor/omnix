package org.edranor.timbrix.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val storageType by viewModel.storageType.collectAsState()
    val isMigrating by viewModel.isMigrating.collectAsState()
    val migrationProgress by viewModel.migrationProgress.collectAsState()
    val showMigrationCompleteDialog by viewModel.showMigrationCompleteDialog.collectAsState()

    if (showMigrationCompleteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissMigrationCompleteDialog() },
            title = { Text("Migration Complete") },
            text = { Text("All images have been successfully migrated to $storageType.") },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissMigrationCompleteDialog() }) {
                    Text("OK")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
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
                elevation = CardDefaults.cardElevation(Dimens.cardElevation),
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.paddingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    Text(
                        text = "Image Storage Preference",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text =
                            "Choose how catalog images are stored. Database Blobs are best for mobile syncing, " +
                                "while File storage saves database size.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = storageType == "DATABASE_BLOB",
                            onClick = { viewModel.updateStorageType("DATABASE_BLOB") },
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        Text("Internal Database (BLOB)")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = storageType == "FILE",
                            onClick = { viewModel.updateStorageType("FILE") },
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        Text("Local File System")
                    }

                    Spacer(modifier = Modifier.padding(Dimens.paddingSmall))

                    Text(
                        text = "Font Scale",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = Dimens.paddingSmall)
                    )
                    
                    val fontScale by viewModel.fontScaleMultiplier.collectAsState()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("A", style = MaterialTheme.typography.bodySmall)
                        androidx.compose.material3.Slider(
                            value = fontScale,
                            onValueChange = { viewModel.updateFontScaleMultiplier(it) },
                            valueRange = 0.8f..1.5f,
                            steps = 6,
                            modifier = Modifier.weight(1f).padding(horizontal = Dimens.paddingMedium)
                        )
                        Text("A", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Current Scale: ${((fontScale * 10).roundToInt()) / 10f}x", 
                        style = MaterialTheme.typography.bodySmall, 
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.padding(Dimens.paddingSmall))

                    Button(
                        onClick = { viewModel.migrateImages(storageType) },
                        enabled = !isMigrating,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isMigrating) "Migrating..." else "Migrate Images to $storageType")
                    }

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
                elevation = CardDefaults.cardElevation(Dimens.cardElevation),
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
                        text = "Retroactively re-calculate computed fields (like Size) for all items in the database based on current import rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    
                    Button(
                        onClick = onManageRules,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text("Manage Transformation Rules")
                    }
                    
                    Spacer(modifier = Modifier.padding(Dimens.paddingSmall))

                    Button(
                        onClick = { viewModel.reapplyFormattingRules() },
                        enabled = !isMigrating,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Re-apply Formatting Rules")
                    }
                }
            }
        }
    }
}
