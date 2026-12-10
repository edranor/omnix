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

package org.edranor.omnix.companion.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.getCurrentIsoDateTime
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.sync.data.MobileSyncClient
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.feature.sync.domain.SyncDeltaTracker
import org.edranor.omnix.feature.sync.ui.MobileSyncReceiverDialog
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Mobile sync dashboard tab displaying collection snapshot metrics, two-way sync, and Wi-Fi pairing.
 *
 * @param onDatabaseReloaded Callback invoked when a new database snapshot is downloaded and restored.
 * @param settingsRepository Multiplatform settings repository storing connection settings.
 * @param referenceItemsRepository Repository to query catalog count statistics.
 * @param inventoryRepository Repository to query inventory count statistics.
 * @param syncDeltaTracker Tracker storing offline field acquisitions awaiting merge to desktop.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionSyncTab(
    onDatabaseReloaded: () -> Unit,
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
    referenceItemsRepository: ReferenceItemsRepository? = getKoin().getOrNull(),
    inventoryRepository: InventoryRepository? = getKoin().getOrNull(),
    syncDeltaTracker: SyncDeltaTracker? = getKoin().getOrNull(),
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var showSyncDialog by remember { mutableStateOf(false) }
    var autoConnectSync by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showUnmergedWarningDialog by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var catalogCount by remember { mutableLongStateOf(0L) }
    var inventoryCount by remember { mutableLongStateOf(0L) }
    var pendingDeltaCount by remember { mutableLongStateOf(0L) }
    var isPushingDeltas by remember { mutableStateOf(false) }
    var pushStatusMessage by remember { mutableStateOf<String?>(null) }
    val syncClient = remember { MobileSyncClient() }

    val savedAddress by (settingsRepository?.syncDesktopAddress?.collectAsState() ?: remember { mutableStateOf("") })
    val savedKey by (settingsRepository?.syncMobileKey?.collectAsState() ?: remember { mutableStateOf("") })
    val activeDbName by (settingsRepository?.activeDatabaseName?.collectAsState() ?: remember { mutableStateOf("omnix.db") })
    val lastSynced by (settingsRepository?.syncLastSyncedTimestamp?.collectAsState() ?: remember { mutableStateOf("") })
    val defaultAcquisitionLoc by (settingsRepository?.defaultAcquisitionLocation ?: MutableStateFlow(SettingsRepository.DEFAULT_ACQUISITION_LOCATION)).collectAsState()
    var showLocationDialog by remember { mutableStateOf(false) }
    var locationInput by remember { mutableStateOf(defaultAcquisitionLoc) }

    // Refresh collection counts and pending deltas
    LaunchedEffect(referenceItemsRepository, inventoryRepository, syncDeltaTracker, refreshTrigger) {
        try {
            catalogCount = referenceItemsRepository?.getReferenceItemsCount(null)?.firstOrNull() ?: 0L
        } catch (_: Exception) {
            catalogCount = 0L
        }
        try {
            inventoryCount = inventoryRepository?.searchInventoryItemsCount("", null) ?: 0L
        } catch (_: Exception) {
            inventoryCount = 0L
        }
        try {
            pendingDeltaCount = syncDeltaTracker?.getPendingCount() ?: 0L
        } catch (_: Exception) {
            pendingDeltaCount = 0L
        }
    }

    val pushDeltasAction: () -> Unit = {
        if (savedAddress.isBlank()) {
            autoConnectSync = false
            showSyncDialog = true
        } else {
            val config =
                SyncConnectionConfig.parse(savedAddress)?.copy(
                    token = savedKey.ifBlank { null },
                )
            if (config == null) {
                autoConnectSync = false
                showSyncDialog = true
            } else {
                scope.launch {
                    isPushingDeltas = true
                    pushStatusMessage = "Pushing $pendingDeltaCount acquisition(s) to desktop..."
                    try {
                        val payload =
                            syncDeltaTracker?.buildPayload(
                                deviceId = "Omnix Companion",
                                token = config.token,
                            ) ?: org.edranor.omnix.feature.sync.domain.SyncDeltaPayload()
                        val result = syncClient.pushDeltas(config, payload)
                        if (result.isSuccess) {
                            val resp = result.getOrThrow()
                            syncDeltaTracker?.clearAllDeltas()
                            pendingDeltaCount = 0L
                            settingsRepository?.updateSyncLastSyncedTimestamp(getCurrentIsoDateTime())
                            refreshTrigger++
                            pushStatusMessage =
                                "Successfully merged ${resp.mergedRecords} record(s) into desktop master."
                        } else {
                            pushStatusMessage =
                                "Failed to push: ${result.exceptionOrNull()?.message}"
                        }
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        pushStatusMessage = "Error: ${e.message}"
                    } finally {
                        isPushingDeltas = false
                    }
                }
            }
        }
    }

    if (showSyncDialog) {
        MobileSyncReceiverDialog(
            onDismiss = {
                showSyncDialog = false
                refreshTrigger++
            },
            autoConnect = autoConnectSync,
            onDatabaseReloaded = {
                settingsRepository?.updateSyncLastSyncedTimestamp(getCurrentIsoDateTime())
                refreshTrigger++
                onDatabaseReloaded()
            },
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingMedium)
                .padding(top = Dimens.paddingMedium, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Pending Field Acquisitions Alert (Promoted to top when deltas > 0)
        if (pendingDeltaCount > 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Unmerged Field Acquisitions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "$pendingDeltaCount item(s) acquired offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = pendingDeltaCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (pushStatusMessage != null) {
                        Text(
                            text = pushStatusMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (pushStatusMessage?.startsWith("Failed") == true || pushStatusMessage?.startsWith("Error") == true) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    Color(0xFF2E7D32)
                                },
                        )
                    }

                    Button(
                        onClick = pushDeltasAction,
                        enabled = !isPushingDeltas,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (isPushingDeltas) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Merging into Desktop Master...")
                        } else {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Push to Desktop ($pendingDeltaCount)",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // 2. Primary Desktop Sync Action Card (Compact)
        val isPaired = savedAddress.isNotBlank()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (isPaired) {
                            if (pendingDeltaCount > 0) {
                                showUnmergedWarningDialog = true
                            } else {
                                autoConnectSync = true
                                showSyncDialog = true
                            }
                        } else {
                            autoConnectSync = false
                            showSyncDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = if (isPaired) Icons.Outlined.CloudDownload else Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPaired) "Pull from Desktop" else "Pair with Desktop",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (isPaired) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Computer,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Desktop: $savedAddress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = {
                                    autoConnectSync = false
                                    showSyncDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(24.dp),
                            ) {
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "No desktop paired — tap above to scan QR or enter IP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (lastSynced.isNotBlank()) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (lastSynced.isNotBlank()) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (lastSynced.isNotBlank()) "Last synced: $lastSynced" else "Never synced from desktop",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Sync Info",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 3. Local Database & Collection Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header with database name & sync status badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Database: ${activeDbName.ifBlank { "omnix.db" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    val isSynced = lastSynced.isNotBlank() && pendingDeltaCount == 0L
                    val badgeColor = if (isSynced) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                    val badgeText =
                        when {
                            isSynced -> "Synced"
                            catalogCount > 0L -> "Local Snapshot"
                            else -> "Empty"
                        }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor.copy(alpha = 0.15f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isSynced) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                            )
                        }
                    }
                }

                // Two-column symmetric stat tiles (no cramped single-line wrapping!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Catalog Items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = catalogCount.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Inventory Items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = inventoryCount.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                // Dedicated line for field acquisitions sync status (with its own icon and leading space!)
                if (pendingDeltaCount == 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Field acquisitions: All synced to desktop",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 4. Preferences & Info Row (Intake Location + About Modal)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Default Intake Location",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = defaultAcquisitionLoc,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            locationInput = defaultAcquisitionLoc
                            showLocationDialog = true
                        },
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Change", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About Offline Sync",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Dialog: Location Editor
    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("Default Intake Location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "New items acquired in the field will be allocated to this location by default (e.g. 'New Acquisitions', 'Acquisitions Stockbook', 'Show Box').",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = locationInput,
                        onValueChange = { locationInput = it },
                        label = { Text("Location Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = locationInput.trim().ifEmpty { SettingsRepository.DEFAULT_ACQUISITION_LOCATION }
                        settingsRepository?.updateDefaultAcquisitionLocation(clean)
                        showLocationDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Dialog: About Offline Mobility
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = { Text("Built for Offline Bourses") },
            text = {
                Text(
                    text = "Omnix Companion keeps your full collection and want list stored locally in SQLite on this device, including reference thumbnails.\n\nBefore heading to a bourse or show, sync with your desktop over Wi-Fi. You can then search, check ownership, and visually match specimens completely offline without needing cellular coverage.",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Got it")
                }
            },
        )
    }

    // Dialog: Warning before Pulling over Unmerged Deltas
    if (showUnmergedWarningDialog) {
        AlertDialog(
            onDismissRequest = { showUnmergedWarningDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = { Text("Unmerged Field Changes") },
            text = {
                Text(
                    text = "You have $pendingDeltaCount unmerged field acquisition(s). Pulling a desktop snapshot will download a fresh database and overwrite these offline purchases.\n\nWe recommend pushing your changes to the desktop first.",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnmergedWarningDialog = false
                        autoConnectSync = true
                        showSyncDialog = true
                    },
                ) {
                    Text("Pull Anyway")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUnmergedWarningDialog = false
                        pushDeltasAction()
                    },
                ) {
                    Text("Cancel & Push First")
                }
            },
        )
    }
}
