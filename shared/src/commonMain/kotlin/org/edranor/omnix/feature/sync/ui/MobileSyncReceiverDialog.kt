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

package org.edranor.omnix.feature.sync.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.getCurrentIsoDateTime
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.sync.data.MobileSyncClient
import org.edranor.omnix.feature.sync.domain.PlatformDatabaseRestorer
import org.edranor.omnix.feature.sync.domain.PlatformSnapshotSink
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.feature.sync.domain.SyncInfoResponse
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.PlatformKeepScreenOn
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.koin.compose.getKoin

private enum class SyncStep {
    CONFIG,
    READY_TO_DOWNLOAD,
    DOWNLOADING,
    APPLYING,
    COMPLETE,
    ERROR,
}

/**
 * Modal dialog on mobile (iPad/tablet/phone) allowing the user to pair with Omnix desktop,
 * preview server database details, and stream the active database snapshot over local Wi-Fi.
 *
 * @param onDismiss Callback invoked to close the dialog.
 * @param syncClient Injected or default [MobileSyncClient] instance.
 * @param settingsRepository Multiplatform settings repository used to store desktop address.
 * @param onDatabaseReloaded Callback invoked after restoring and reloading the database.
 * @param autoConnect Whether to automatically attempt connecting to the saved desktop address upon opening.
 */
@Composable
fun MobileSyncReceiverDialog(
    onDismiss: () -> Unit,
    syncClient: MobileSyncClient = remember { MobileSyncClient() },
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
    onDatabaseReloaded: () -> Unit = {},
    autoConnect: Boolean = false,
) {
    val scope = rememberCoroutineScope()

    val storedAddress = remember { settingsRepository?.syncDesktopAddress?.value ?: "" }
    val storedKey = remember { settingsRepository?.syncMobileKey?.value ?: "" }
    var addressInput by remember { mutableStateOf(storedAddress) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var tokenInput by remember { mutableStateOf(storedKey) }
    var currentStep by remember { mutableStateOf(SyncStep.CONFIG) }
    var isConnecting by remember { mutableStateOf(autoConnect && storedAddress.isNotBlank()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var serverInfo by remember { mutableStateOf<SyncInfoResponse?>(null) }

    var bytesDownloaded by remember { mutableLongStateOf(0L) }
    var totalBytesToDownload by remember { mutableLongStateOf(0L) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var isOpeningDatabase by remember { mutableStateOf(false) }

    var currentSink by remember { mutableStateOf<PlatformSnapshotSink?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val handleDismiss: () -> Unit = {
        downloadJob?.cancel()
        currentSink?.abort()
        currentSink = null
        downloadJob = null
        onDismiss()
    }

    // Keep mobile display awake and prevent screensaver while downloading or restoring
    PlatformKeepScreenOn(enabled = currentStep == SyncStep.DOWNLOADING || currentStep == SyncStep.APPLYING)

    fun parseConfig(): SyncConnectionConfig? {
        val parsed = SyncConnectionConfig.parse(addressInput) ?: return null
        return if (parsed.token.isNullOrBlank() && tokenInput.isNotBlank()) {
            parsed.copy(token = tokenInput.trim())
        } else {
            parsed
        }
    }

    fun startDownload(config: SyncConnectionConfig) {
        currentStep = SyncStep.DOWNLOADING
        bytesDownloaded = 0L
        totalBytesToDownload = serverInfo?.databaseSizeBytes ?: 0L
        downloadProgress = 0f

        downloadJob =
            scope.launch {
                try {
                    val sink = PlatformDatabaseRestorer.openStagingSink()
                    currentSink = sink
                    val downloadResult =
                        syncClient.downloadSnapshotToSink(config, sink) { downloaded, total ->
                            bytesDownloaded = downloaded
                            totalBytesToDownload = if (total > 0L) total else totalBytesToDownload
                            downloadProgress =
                                if (totalBytesToDownload > 0L) {
                                    (downloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                        }

                    if (downloadResult.isSuccess) {
                        settingsRepository?.updateSyncLastSyncedTimestamp(getCurrentIsoDateTime())
                        currentStep = SyncStep.COMPLETE
                    } else {
                        statusMessage = downloadResult.exceptionOrNull()?.message ?: "Download failed."
                        currentStep = SyncStep.ERROR
                    }
                } catch (_: CancellationException) {
                    currentSink?.abort()
                } catch (e: Exception) {
                    statusMessage = e.message ?: "Download failed."
                    currentStep = SyncStep.ERROR
                } finally {
                    currentSink = null
                    downloadJob = null
                }
            }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (autoConnect && storedAddress.isNotBlank()) {
            val config = parseConfig()
            if (config != null) {
                isConnecting = true
                statusMessage = null
                val result = syncClient.getSyncInfo(config)
                isConnecting = false
                if (result.isSuccess) {
                    serverInfo = result.getOrNull()
                    startDownload(config)
                } else {
                    statusMessage = result.exceptionOrNull()?.message ?: "Failed to connect to desktop server."
                    currentStep = SyncStep.ERROR
                }
            } else {
                isConnecting = false
            }
        }
    }

    Dialog(
        onDismissRequest = handleDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier = Modifier.width(480.dp).padding(Dimens.paddingLarge),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Pull from Desktop",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Pull collection snapshot directly over Wi-Fi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(onClick = handleDismiss) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                when (currentStep) {
                    SyncStep.CONFIG -> {
                        if (isConnecting) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(36.dp))
                                Text(
                                    text = "Connecting to desktop ($addressInput)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = {
                                        if (autoConnect) {
                                            handleDismiss()
                                        } else {
                                            isConnecting = false
                                        }
                                    },
                                ) {
                                    Text("Cancel")
                                }
                            }
                        } else {
                            if (PlatformQrScanner.isSupported) {
                                Button(
                                    onClick = {
                                        PlatformQrScanner.startScan(
                                            onScanned = { rawCode ->
                                                val parsed = SyncConnectionConfig.parse(rawCode)
                                                if (parsed != null) {
                                                    val cleanHostPort = "${parsed.host}:${parsed.port}"
                                                    addressInput = cleanHostPort
                                                    addressError = null
                                                    val parsedToken = parsed.token
                                                    if (!parsedToken.isNullOrBlank()) {
                                                        tokenInput = parsedToken
                                                        settingsRepository?.updateSyncMobileKey(parsedToken)
                                                    }
                                                    settingsRepository?.updateSyncDesktopAddress(cleanHostPort)

                                                    isConnecting = true
                                                    statusMessage = null
                                                    scope.launch {
                                                        val result = syncClient.getSyncInfo(parsed)
                                                        isConnecting = false
                                                        if (result.isSuccess) {
                                                            serverInfo = result.getOrNull()
                                                            currentStep = SyncStep.READY_TO_DOWNLOAD
                                                        } else {
                                                            statusMessage =
                                                                result.exceptionOrNull()?.message ?: "Failed to connect to desktop server."
                                                            currentStep = SyncStep.ERROR
                                                        }
                                                    }
                                                } else {
                                                    addressInput = rawCode.trim()
                                                }
                                            },
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan Desktop QR Code")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                    Text(
                                        text = "OR ENTER MANUALLY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = addressInput,
                                onValueChange = {
                                    addressInput = it
                                    addressError = null
                                    val parsedToken = SyncConnectionConfig.parse(it)?.token
                                    if (parsedToken != null && tokenInput.isBlank()) {
                                        tokenInput = parsedToken
                                    }
                                },
                                label = { Text("Desktop IP / Link (e.g. 192.168.1.100:8765)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                isError = addressError != null,
                                trailingIcon = {
                                    if (addressInput.isNotEmpty()) {
                                        IconButton(onClick = {
                                            addressInput = ""
                                            addressError = null
                                        }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear address",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                                supportingText = {
                                    val currentAddressError = addressError
                                    if (currentAddressError != null) {
                                        Text(
                                            text = currentAddressError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    } else if (storedAddress.isNotBlank() && addressInput == storedAddress) {
                                        Text(
                                            text = "Using saved desktop address",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                },
                            )

                            OutlinedTextField(
                                value = tokenInput,
                                onValueChange = { tokenInput = it },
                                label = { Text("Pairing Token / Security Key (optional if in link)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                trailingIcon = {
                                    if (tokenInput.isNotEmpty()) {
                                        IconButton(onClick = {
                                            tokenInput = ""
                                            settingsRepository?.updateSyncMobileKey("")
                                        }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear token",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                                supportingText = {
                                    if (storedKey.isNotBlank() && tokenInput == storedKey) {
                                        Text(
                                            text = "Using saved security key",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else if (tokenInput.isNotBlank()) {
                                        Text(
                                            text = "Key will be saved on this device",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = handleDismiss,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        val config = parseConfig()
                                        if (config == null) {
                                            addressError = "Please enter a valid IP address or pairing link."
                                            return@Button
                                        }

                                        // Persist the desktop address for future sync sessions on mobile/iPad
                                        val cleanAddressToStore =
                                            if (addressInput.startsWith("omnix://sync/") ||
                                                addressInput.startsWith("http://") ||
                                                addressInput.startsWith("https://")
                                            ) {
                                                "${config.host}:${config.port}"
                                            } else {
                                                addressInput.trim()
                                            }
                                        settingsRepository?.updateSyncDesktopAddress(cleanAddressToStore)
                                        if (tokenInput.isNotBlank()) {
                                            settingsRepository?.updateSyncMobileKey(tokenInput.trim())
                                        }

                                        isConnecting = true
                                        statusMessage = null
                                        scope.launch {
                                            val result = syncClient.getSyncInfo(config)
                                            isConnecting = false
                                            if (result.isSuccess) {
                                                serverInfo = result.getOrNull()
                                                currentStep = SyncStep.READY_TO_DOWNLOAD
                                            } else {
                                                statusMessage = result.exceptionOrNull()?.message ?: "Failed to connect to desktop server."
                                                currentStep = SyncStep.ERROR
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(2f),
                                ) {
                                    Text("Connect to Desktop")
                                }
                            }
                        }
                    }

                    SyncStep.READY_TO_DOWNLOAD -> {
                        val info = serverInfo
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.Computer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Desktop Server Connected",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "Active Database: ${info?.activeDatabase ?: "omnix.db"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                val sizeMb = (info?.databaseSizeBytes ?: 0L) / (1024.0 * 1024.0)
                                Text(
                                    text = "Database Size: ${formatOneDecimal(sizeMb)} MB (including all images)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Version: ${info?.appVersion ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { currentStep = SyncStep.CONFIG }) {
                                Text("Change IP")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = handleDismiss) {
                                    Text("Cancel")
                                }

                                Button(
                                    onClick = {
                                        val config = parseConfig() ?: return@Button
                                        startDownload(config)
                                    },
                                ) {
                                    Text("Pull")
                                }
                            }
                        }
                    }

                    SyncStep.DOWNLOADING -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Streaming collection from desktop...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )

                            if (totalBytesToDownload > 0L) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val currentMb = bytesDownloaded / (1024.0 * 1024.0)
                                val totalMb = totalBytesToDownload / (1024.0 * 1024.0)
                                val pct = (downloadProgress * 100).toInt()
                                Text(
                                    text = "${formatOneDecimal(currentMb)} MB / ${formatOneDecimal(totalMb)} MB ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                CircularProgressIndicator()
                                val currentMb = bytesDownloaded / (1024.0 * 1024.0)
                                Text(
                                    text = "${formatOneDecimal(currentMb)} MB downloaded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(onClick = handleDismiss) {
                                Text("Cancel")
                            }
                        }
                    }

                    SyncStep.APPLYING -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Verifying database integrity & replacing active file...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    SyncStep.COMPLETE -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column {
                                    Text(
                                        text = "Sync Complete!",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    val sizeMb = bytesDownloaded / (1024.0 * 1024.0)
                                    Text(
                                        text = "Successfully updated database (${formatOneDecimal(
                                            sizeMb,
                                        )} MB). Tap Open Database to load your collection.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (!isOpeningDatabase) {
                                    isOpeningDatabase = true
                                    scope.launch {
                                        kotlinx.coroutines.delay(100)
                                        onDatabaseReloaded()
                                        onDismiss()
                                    }
                                }
                            },
                            enabled = !isOpeningDatabase,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (isOpeningDatabase) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Opening Database...")
                            } else {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Database")
                            }
                        }
                    }

                    SyncStep.ERROR -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Sync / Connection Failed",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        text = statusMessage ?: "An error occurred while communicating with the desktop server.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    if (addressInput.isNotBlank()) {
                                        Text(
                                            text = "Target: $addressInput. Ensure Omnix Desktop is running and on the same Wi-Fi.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = handleDismiss,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel")
                            }
                            OutlinedButton(
                                onClick = {
                                    statusMessage = null
                                    currentStep = SyncStep.CONFIG
                                },
                                modifier = Modifier.weight(1.3f),
                            ) {
                                Text("Change IP")
                            }
                            Button(
                                onClick = {
                                    val config = parseConfig()
                                    if (config != null) {
                                        isConnecting = true
                                        statusMessage = null
                                        scope.launch {
                                            val result = syncClient.getSyncInfo(config)
                                            isConnecting = false
                                            if (result.isSuccess) {
                                                serverInfo = result.getOrNull()
                                                startDownload(config)
                                            } else {
                                                statusMessage = result.exceptionOrNull()?.message ?: "Failed to connect to desktop server."
                                                currentStep = SyncStep.ERROR
                                            }
                                        }
                                    } else {
                                        currentStep = SyncStep.CONFIG
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return rounded.toString()
}
