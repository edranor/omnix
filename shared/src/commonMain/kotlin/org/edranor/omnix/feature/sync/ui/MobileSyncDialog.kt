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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Dialog displaying QR code and connection details to stream the active database snapshot to an iPad or phone.
 *
 * @param onDismiss Callback invoked when closing the dialog.
 * @param apiServer Injected local API server instance.
 * @param settingsRepository Optional settings repository to persist permanent mobile sync keys.
 * @param appEventBus Optional event bus to observe incoming sync merge notifications from mobile clients.
 */
@Composable
fun MobileSyncDialog(
    onDismiss: () -> Unit,
    apiServer: ApiServer? = getKoin().getOrNull(),
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
    appEventBus: org.edranor.omnix.core.eventbus.AppEventBus? = getKoin().getOrNull(),
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedToClipboard by remember { mutableStateOf(false) }
    var lastMergeMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(appEventBus) {
        appEventBus?.syncMergeEvents?.collect { event ->
            lastMergeMessage = event.message
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.width(480.dp).padding(Dimens.paddingLarge),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                // Header Row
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
                                    imageVector = Icons.Outlined.Sync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Sync Collection to Mobile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Stream entire catalog and images to iPad over Wi-Fi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                val serverStatus = apiServer?.status?.collectAsState()?.value ?: ApiServerStatus.STOPPED
                val boundPort = apiServer?.boundPort?.collectAsState()?.value ?: 8765
                val lanIp = apiServer?.localIpAddress ?: "127.0.0.1"

                if (lastMergeMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF2E7D32).copy(alpha = 0.15f),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = lastMergeMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF2E7D32),
                            )
                        }
                    }
                }

                if (serverStatus != ApiServerStatus.RUNNING) {
                    // API Server Offline Warning
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = "Local API Server is currently stopped. Please start it in Settings > General or enable it below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }

                    Button(
                        onClick = { apiServer?.start(boundPort) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Start API Server")
                    }
                } else {
                    // Running: Generate or use permanent pairing token and URI
                    val savedKey by (settingsRepository?.syncMobileKey?.collectAsState() ?: remember { mutableStateOf("") })
                    var tempToken by remember { mutableStateOf<String?>(null) }
                    val pairingToken =
                        remember(savedKey, tempToken) {
                            if (savedKey.isNotBlank()) {
                                savedKey
                            } else {
                                tempToken ?: (apiServer?.generateSyncToken(600) ?: "").also { tempToken = it }
                            }
                        }
                    val pairingConfig =
                        remember(lanIp, boundPort, pairingToken) {
                            SyncConnectionConfig(
                                host = lanIp,
                                port = boundPort,
                                token = pairingToken,
                            )
                        }
                    val pairingUri = remember(pairingConfig) { pairingConfig.toUriString() }
                    val directUrl = remember(pairingConfig) { "${pairingConfig.baseUrl}/api/sync/download?token=$pairingToken" }

                    val qrMatrix = remember(pairingUri) { QrCodeGenerator.generate(pairingUri) }

                    // QR Code Display Container
                    Surface(
                        modifier = Modifier.size(230.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qrMatrix != null) {
                                SyncQrCanvas(
                                    matrix = qrMatrix,
                                    modifier = Modifier.size(200.dp),
                                )
                            } else {
                                Text(
                                    text = "Generating QR Code...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.DarkGray,
                                )
                            }
                        }
                    }

                    // Instructions
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Connect iPad to the same Wi-Fi, open Omnix, and select 'Sync with Desktop'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Sync Key Card (Permanent or Temporary)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (savedKey.isNotBlank()) "Permanent Sync Key" else "Temporary Token (10m)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color =
                                        if (savedKey.isNotBlank()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                                Text(
                                    text = pairingToken,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (savedKey.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                            val newKey = (1..8).map { chars.random() }.joinToString("")
                                            settingsRepository?.updateSyncMobileKey(newKey)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Text("Regenerate", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            settingsRepository?.updateSyncMobileKey("")
                                            tempToken = apiServer?.generateSyncToken(600) ?: ""
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                            val newKey = (1..8).map { chars.random() }.joinToString("")
                                            settingsRepository?.updateSyncMobileKey(newKey)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Text("Save Permanent Key", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // Direct Link Card with Copy Button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = directUrl,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(directUrl))
                                    copiedToClipboard = true
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = if (copiedToClipboard) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Link",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (copiedToClipboard) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncQrCanvas(
    matrix: Array<BooleanArray>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val rows = matrix.size
        val cols = if (rows > 0) matrix[0].size else 0
        if (rows == 0 || cols == 0) return@Canvas

        val cellWidth = size.width / cols
        val cellHeight = size.height / rows
        val cellSize = minOf(cellWidth, cellHeight)
        val offsetX = (size.width - cellSize * cols) / 2f
        val offsetY = (size.height - cellSize * rows) / 2f

        drawRect(Color.White)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                        size = Size(cellSize, cellSize),
                    )
                }
            }
        }
    }
}
