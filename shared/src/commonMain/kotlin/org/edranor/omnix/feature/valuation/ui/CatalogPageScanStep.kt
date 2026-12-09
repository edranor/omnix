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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.core.utils.readClipboardImageBytes
import org.edranor.omnix.core.utils.supportsClipboardImagePaste
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Mutable form state for the Scan Page Image mode of [CatalogBaselineImportDialog]. */
internal data class CatalogPageScanFormState(
    val imageBase64: String? = null,
    val imagePath: String? = null,
    val imageLabel: String? = null,
    val mimeType: String = "image/jpeg",
    val aiProvider: String = BaselineExtractorRequest.PROVIDER_OLLAMA,
    val aiModel: String = BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
    val ollamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
    val saveToFile: Boolean = false,
    val saveFormat: String = BaselineExtractorRequest.FORMAT_JSON,
    val showQrCode: Boolean = true,
    val isExtracting: Boolean = false,
    val errorMessage: String? = null,
) {
    val hasImage: Boolean get() = !imageBase64.isNullOrBlank() || !imagePath.isNullOrBlank()
}

/**
 * Step 1 alternative view inside [CatalogBaselineImportDialog] for capturing a catalog page photo
 * via phone `/camera` QR code, local image file, or desktop clipboard paste, then extracting
 * structured baselines through the bundled `catalog_page_extractor.py` plugin.
 */
@OptIn(ExperimentalEncodingApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun CatalogPageScanStep(
    state: ValuationToolsUiState,
    scanForm: CatalogPageScanFormState,
    onUpdateScanForm: ((CatalogPageScanFormState) -> CatalogPageScanFormState) -> Unit,
    onBindPhotoBridge: (((bytes: ByteArray, filename: String) -> Unit) -> Unit)?,
    onUnbindPhotoBridge: (() -> Unit)?,
    onPickImageFile: (() -> Unit)?,
) {
    DisposableEffect(onBindPhotoBridge, onUnbindPhotoBridge) {
        onBindPhotoBridge?.invoke { bytes, filename ->
            val mime = if (filename.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            val encoded = Base64.encode(bytes)
            onUpdateScanForm { current ->
                current.copy(
                    imageBase64 = encoded,
                    imagePath = null,
                    imageLabel = "Phone photo: $filename (${bytes.size / 1024} KB)",
                    mimeType = mime,
                    errorMessage = null,
                )
            }
        }
        onDispose {
            onUnbindPhotoBridge?.invoke()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onPickImageFile != null) {
                OutlinedButton(
                    enabled = !scanForm.isExtracting,
                    onClick = onPickImageFile,
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose Image...")
                }
            }
            if (supportsClipboardImagePaste) {
                OutlinedButton(
                    enabled = !scanForm.isExtracting,
                    onClick = {
                        val bytes = readClipboardImageBytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val encoded = Base64.encode(bytes)
                            onUpdateScanForm { current ->
                                current.copy(
                                    imageBase64 = encoded,
                                    imagePath = null,
                                    imageLabel = "Clipboard image (${bytes.size / 1024} KB)",
                                    mimeType = "image/png",
                                    errorMessage = null,
                                )
                            }
                        } else {
                            onUpdateScanForm { it.copy(errorMessage = "No image found on the clipboard.") }
                        }
                    },
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste Image")
                }
            }
            FilterChip(
                selected = scanForm.showQrCode,
                onClick = { onUpdateScanForm { it.copy(showQrCode = !it.showQrCode) } },
                leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Phone Camera QR") },
            )
        }

        if (scanForm.showQrCode) {
            PhoneCameraQrCard(cameraBridgeUrl = state.cameraBridgeUrl)
        }

        scanForm.imageLabel?.let { label ->
            Text(
                text = "Ready to extract: $label",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AI Backend:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChip(
                selected = scanForm.aiProvider == BaselineExtractorRequest.PROVIDER_GEMINI,
                onClick = {
                    onUpdateScanForm {
                        it.copy(
                            aiProvider = BaselineExtractorRequest.PROVIDER_GEMINI,
                            aiModel = BaselineExtractorRequest.DEFAULT_GEMINI_MODEL,
                            errorMessage = null,
                        )
                    }
                },
                label = { Text("Google Gemini") },
            )
            FilterChip(
                selected = scanForm.aiProvider == BaselineExtractorRequest.PROVIDER_OLLAMA,
                onClick = {
                    onUpdateScanForm {
                        it.copy(
                            aiProvider = BaselineExtractorRequest.PROVIDER_OLLAMA,
                            aiModel = BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
                            errorMessage = null,
                        )
                    }
                },
                label = { Text("Local Ollama") },
            )
            OutlinedTextField(
                value = scanForm.aiModel,
                onValueChange = { value -> onUpdateScanForm { it.copy(aiModel = value) } },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = scanForm.saveToFile,
                onCheckedChange = { checked -> onUpdateScanForm { it.copy(saveToFile = checked) } },
            )
            Text(
                text = "Save extracted copy",
                style = MaterialTheme.typography.bodySmall,
            )
            FilterChip(
                selected = scanForm.saveFormat == BaselineExtractorRequest.FORMAT_JSON,
                enabled = scanForm.saveToFile,
                onClick = { onUpdateScanForm { it.copy(saveFormat = BaselineExtractorRequest.FORMAT_JSON) } },
                label = { Text("JSON") },
            )
            FilterChip(
                selected = scanForm.saveFormat == BaselineExtractorRequest.FORMAT_CSV,
                enabled = scanForm.saveToFile,
                onClick = { onUpdateScanForm { it.copy(saveFormat = BaselineExtractorRequest.FORMAT_CSV) } },
                label = { Text("CSV") },
            )
        }

        scanForm.errorMessage?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun PhoneCameraQrCard(cameraBridgeUrl: String?) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (cameraBridgeUrl.isNullOrBlank()) {
            Text(
                text = "Local API server is not running. Enable it in Settings > APIs to capture photos wirelessly from your phone, or use Choose Image / Paste Image above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            val matrix = remember(cameraBridgeUrl) { QrCodeGenerator.generate(cameraBridgeUrl) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (matrix != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        modifier = Modifier.size(116.dp),
                    ) {
                        Canvas(modifier = Modifier.size(116.dp).background(Color.White).padding(6.dp)) {
                            val rows = matrix.size
                            val cols = matrix.firstOrNull()?.size ?: 0
                            if (rows > 0 && cols > 0) {
                                val cellW = size.width / cols
                                val cellH = size.height / rows
                                for (r in 0 until rows) {
                                    for (c in 0 until cols) {
                                        if (matrix[r][c]) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(c * cellW, r * cellH),
                                                size = Size(cellW + 0.5f, cellH + 0.5f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Scan with your phone camera",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Tip: photograph one column (or 15–30 stamps) flat and square for highest accuracy. Captured photos appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = cameraBridgeUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
