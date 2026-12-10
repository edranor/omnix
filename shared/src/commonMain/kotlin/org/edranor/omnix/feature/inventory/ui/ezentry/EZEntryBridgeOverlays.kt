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

package org.edranor.omnix.feature.inventory.ui.ezentry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Scanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.core.utils.ScannerDeviceInfo
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmitResult
import org.edranor.omnix.ui.components.OmnixDialogSurface

private val SCANNER_DPI_OPTIONS = listOf(300, 600, 1200)

/**
 * Renders a square QR matrix onto a white card using [QrCodeGenerator].
 */
@Composable
internal fun QrMatrixBox(
    content: String,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(content) { QrCodeGenerator.generate(content) }
    Box(
        modifier = modifier.background(Color.White, RoundedCornerShape(8.dp)).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val rows = matrix?.size ?: 0
        val cols = if (matrix != null && rows > 0) matrix[0].size else 0
        if (matrix != null && rows > 0 && cols > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / cols
                val cellH = size.height / rows
                for (y in 0 until rows) {
                    for (x in 0 until cols) {
                        if (matrix[y][x]) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f),
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "QR unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Black,
            )
        }
    }
}

/**
 * Modal overlay displaying the mobile camera clip-capture QR code, LAN interface switcher,
 * and server start/refresh controls inside the EZEntry dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CameraBridgeQrOverlay(
    cameraUrl: String?,
    availableLanIps: List<String>,
    selectedLanIp: String?,
    photoCount: Int,
    onSelectIp: (String) -> Unit,
    onStartServer: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    OverlayScrim(onDismiss = onDismiss) {
        OmnixDialogSurface(
            modifier = Modifier.widthIn(min = 360.dp, max = 500.dp).padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverlayHeader(
                    icon = Icons.Outlined.QrCode2,
                    title = "Wireless Phone Camera Bridge",
                    onDismiss = onDismiss,
                )
                if (cameraUrl != null) {
                    QrMatrixBox(content = cameraUrl, modifier = Modifier.size(204.dp))
                    Text(
                        text = "Scan to open Omnix Clip Capture and stream photos directly into this specimen buffer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (availableLanIps.size > 1) {
                        LanIpSelectorSection(
                            availableLanIps = availableLanIps,
                            selectedLanIp = selectedLanIp,
                            onSelectIp = onSelectIp,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = cameraUrl,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                    Text(
                        text = "Tip: Use a colon (:) before the port (never a dot). Both devices must be on the same Wi-Fi, with firewall allowing this TCP port.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(cameraUrl)) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        OutlinedButton(onClick = onRefresh) {
                            Text("Refresh")
                        }
                    }
                } else {
                    Text(
                        text = "The local API server is currently stopped or no LAN interface is active. Start the Phone Bridge server on this machine to generate the QR pairing link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        OutlinedButton(onClick = onRefresh) {
                            Text("Refresh")
                        }
                        Button(onClick = onStartServer) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Phone Bridge")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Captured in session: $photoCount photo(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                    Button(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanIpSelectorSection(
    availableLanIps: List<String>,
    selectedLanIp: String?,
    onSelectIp: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Network Adapter IP (switch if your phone cannot reach the default)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            availableLanIps.forEach { ip ->
                FilterChip(
                    selected = ip == selectedLanIp,
                    onClick = { onSelectIp(ip) },
                    label = {
                        Text(
                            text = ip,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    },
                )
            }
        }
    }
}

/**
 * Modal overlay displaying the inventory SKU / 2x2 flip QR label after an EZEntry commit.
 */
@Composable
internal fun FlipLabelQrOverlay(
    result: EZEntrySubmitResult,
    onDismiss: () -> Unit,
) {
    val payload = result.showcaseUrl ?: result.sku ?: result.inventoryItemId
    OverlayScrim(onDismiss = onDismiss) {
        OmnixDialogSurface(
            modifier = Modifier.widthIn(max = 340.dp).padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("2×2 Flip Label Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.Black),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QrMatrixBox(content = payload, modifier = Modifier.size(140.dp))
                        Text(
                            text = result.displaySummary,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                        )
                        result.sku?.let { sku ->
                            Text(
                                text = sku,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = Color.DarkGray,
                            )
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

/**
 * Modal overlay for selecting an attached SANE/WIA flatbed scanner, picking scan DPI,
 * and scanning directly into the EZEntry specimen photo buffer.
 */
@Composable
internal fun ScannerSelectorOverlay(
    availableScanners: List<ScannerDeviceInfo>,
    selectedScannerId: String?,
    scannerDpi: Int,
    isRefreshing: Boolean,
    isScanning: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onSelectScanner: (String) -> Unit,
    onSelectDpi: (Int) -> Unit,
    onScanNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayScrim(onDismiss = onDismiss) {
        OmnixDialogSurface(
            modifier = Modifier.widthIn(min = 380.dp, max = 520.dp).padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScannerOverlayHeader(
                    isRefreshing = isRefreshing,
                    isScanning = isScanning,
                    onRefresh = onRefresh,
                    onDismiss = onDismiss,
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                ScannerDeviceListSection(
                    availableScanners = availableScanners,
                    selectedScannerId = selectedScannerId,
                    isRefreshing = isRefreshing,
                    onSelectScanner = onSelectScanner,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Scan Resolution",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SCANNER_DPI_OPTIONS.forEach { dpi ->
                            FilterChip(
                                selected = scannerDpi == dpi,
                                onClick = { onSelectDpi(dpi) },
                                enabled = !isScanning,
                                label = { Text("$dpi DPI", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Button(
                        onClick = onScanNow,
                        enabled = !selectedScannerId.isNullOrBlank() && !isScanning && !isRefreshing,
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Scanning...")
                        } else {
                            Icon(Icons.Outlined.Scanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Specimen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerOverlayHeader(
    isRefreshing: Boolean,
    isScanning: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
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
            Icon(Icons.Outlined.Scanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "Flatbed / Document Scanner",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRefresh, enabled = !isRefreshing && !isScanning) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh scanners")
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = "Close scanner selector")
            }
        }
    }
}

@Composable
private fun ScannerDeviceListSection(
    availableScanners: List<ScannerDeviceInfo>,
    selectedScannerId: String?,
    isRefreshing: Boolean,
    onSelectScanner: (String) -> Unit,
) {
    when {
        isRefreshing && availableScanners.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxWidth().height(96.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Discovering connected SANE/WIA scanners...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        availableScanners.isEmpty() -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No hardware scanners detected. Connect a USB/network scanner, ensure SANE (`scanimage`) or Windows WIA drivers are installed, and click Refresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        else -> {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                availableScanners.forEach { scanner ->
                    val selected = scanner.id == selectedScannerId
                    Surface(
                        onClick = { onSelectScanner(scanner.id) },
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        border =
                            BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color =
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = scanner.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${scanner.backend} · ${scanner.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected scanner",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onDismiss: () -> Unit,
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
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = "Close overlay")
        }
    }
}

@Composable
private fun OverlayScrim(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            content()
        }
    }
}
