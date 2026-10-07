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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Modal dialog displaying the QR pairing code and local Wi-Fi link for the mobile camera bridge.
 *
 * @param itemId ID of the catalog item to attach captured photos to (optional in identify/visual-search mode).
 * @param itemTitle Optional display title of the target item.
 * @param mode Camera mode: "clip" (default) to attach photos to an item, "identify" to run AI identification, or "visual-search" for offline visual similarity search.
 * @param onDismiss Callback invoked when closing the dialog.
 * @param apiServer Injected local API server instance.
 * @param appEventBus Injected event bus to monitor incoming photo uploads.
 */
@Composable
fun MobileCameraDialog(
    itemId: String?,
    itemTitle: String? = null,
    mode: String = "clip",
    onDismiss: () -> Unit,
    apiServer: ApiServer? = getKoin().getOrNull(),
    appEventBus: AppEventBus? = getKoin().getOrNull(),
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedToClipboard by remember { mutableStateOf(false) }
    var uploadedCount by remember { mutableIntStateOf(0) }

    // Listen for live photo uploads, visual searches, or AI identifications while dialog is open
    LaunchedEffect(itemId, mode, appEventBus) {
        if (appEventBus != null) {
            when (mode) {
                "identify" -> {
                    appEventBus.aiIdentificationEvents.collect {
                        uploadedCount++
                        onDismiss()
                    }
                }
                "visual-search" -> {
                    appEventBus.visualSearchEvents.collect {
                        uploadedCount++
                        onDismiss()
                    }
                }
                else -> {
                    if (itemId != null) {
                        appEventBus.referenceItemEvents.collect { updatedId ->
                            if (updatedId == itemId) {
                                uploadedCount++
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.width(460.dp).padding(Dimens.paddingLarge),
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
                                    imageVector =
                                        when (mode) {
                                            "identify" -> Icons.Outlined.AutoAwesome
                                            "visual-search" -> Icons.Filled.ImageSearch
                                            else -> Icons.Outlined.PhotoCamera
                                        },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text =
                                    when (mode) {
                                        "identify" -> "AI Stamp Identification"
                                        "visual-search" -> "Visual Image Search"
                                        else -> "Mobile Camera Bridge"
                                    },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text =
                                    when (mode) {
                                        "identify" -> "Scan with phone to photograph and identify stamp"
                                        "visual-search" -> "Scan with phone to match stamp visually in catalog"
                                        else -> itemTitle?.takeIf { it.isNotBlank() } ?: "Capture Photo to Item"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                                text = "Local API Server is currently stopped. Please enable it in Settings > General to connect your smartphone camera.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Close")
                    }
                } else {
                    // Running State: Construct pairing URL
                    val cameraUrl =
                        when (mode) {
                            "identify" ->
                                if (!itemId.isNullOrBlank()) {
                                    "http://$lanIp:$boundPort/camera?mode=identify&itemId=$itemId"
                                } else {
                                    "http://$lanIp:$boundPort/camera?mode=identify"
                                }
                            "visual-search" -> "http://$lanIp:$boundPort/camera?mode=visual-search"
                            else ->
                                if (!itemId.isNullOrBlank()) {
                                    "http://$lanIp:$boundPort/camera?itemId=$itemId"
                                } else {
                                    "http://$lanIp:$boundPort/camera"
                                }
                        }

                    val qrMatrix = remember(cameraUrl) { QrCodeGenerator.generate(cameraUrl) }

                    // Success Feedback if photo was received
                    if (uploadedCount > 0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF064E3B),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "$uploadedCount photo(s) received and attached!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF6EE7B7),
                                )
                            }
                        }
                    }

                    // QR Code Display Container
                    Surface(
                        modifier = Modifier.size(230.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qrMatrix != null) {
                                QrCodeCanvas(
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
                            text = "Connect phone to same Wi-Fi, then scan with camera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                                text = cameraUrl,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(cameraUrl))
                                    copiedToClipboard = true
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector =
                                        if (copiedToClipboard) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.ContentCopy
                                        },
                                    contentDescription = "Copy Link",
                                    tint =
                                        if (copiedToClipboard) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(onClick = onDismiss) {
                            Text(if (uploadedCount > 0) "Done" else "Close")
                        }
                    }
                }
            }
        }
    }
}

/**
 * High-performance vector canvas for rendering a 2D QR matrix.
 */
@Composable
private fun QrCodeCanvas(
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

        // White background
        drawRect(Color.White)

        // Dark modules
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
