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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.core.utils.getFormattedTimestamp
import org.edranor.omnix.core.utils.readClipboardImageBytes
import org.edranor.omnix.core.utils.readLocalImageFileBytes
import org.edranor.omnix.core.utils.rotateImage90Clockwise
import org.edranor.omnix.core.utils.supportsClipboardImagePaste
import org.edranor.omnix.feature.catalog.ui.CatalogLightbox
import org.edranor.omnix.feature.catalog.ui.GalleryLightboxItem
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Mutable form state for the Scan Page Image mode of [CatalogBaselineImportDialog]. */
internal data class CatalogPageScanFormState(
    val imageBase64: String? = null,
    val imagePath: String? = null,
    val imageLabel: String? = null,
    val imageExportBaseName: String? = null,
    val photoTimestamp: String? = null,
    val isFromPhone: Boolean = false,
    val mimeType: String = "image/jpeg",
    val aiProvider: String = BaselineExtractorRequest.PROVIDER_OLLAMA,
    val aiModel: String = BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
    val ollamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
    val opencodeUrl: String = BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
    val saveToFile: Boolean = false,
    val savePhoneImage: Boolean = false,
    val saveFormat: String = BaselineExtractorRequest.FORMAT_JSON,
    val showQrCode: Boolean = true,
    val isExtracting: Boolean = false,
    val errorMessage: String? = null,
    val apiReceivedCounter: Int = 0,
    val lastParentCode: String? = null,
) {
    val hasImage: Boolean get() = !imageBase64.isNullOrBlank() || !imagePath.isNullOrBlank()
}

/**
 * Step 1 alternative view inside [CatalogBaselineImportDialog] for capturing a catalog page photo
 * via phone `/camera` QR code, local image file, or desktop clipboard paste, then extracting
 * structured baselines through the bundled `catalog_page_extractor.py` plugin.
 */
@OptIn(ExperimentalEncodingApi::class, ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun CatalogPageScanStep(
    state: ValuationToolsUiState,
    scanForm: CatalogPageScanFormState,
    photoContextLabel: String = "Catalog",
    onUpdateScanForm: ((CatalogPageScanFormState) -> CatalogPageScanFormState) -> Unit,
    onBindPhotoBridge: (((bytes: ByteArray, filename: String) -> Unit) -> Unit)?,
    onUnbindPhotoBridge: (() -> Unit)?,
    onPickImageFile: (() -> Unit)?,
    onViewImage: () -> Unit,
    onFetchOpenCodeModels: (suspend (opencodeUrl: String) -> Result<List<String>>)? = null,
) {
    val scope = rememberCoroutineScope()
    val latestPhotoContext by rememberUpdatedState(photoContextLabel)
    var showApiReceivedFlash by remember { mutableStateOf(false) }

    LaunchedEffect(scanForm.apiReceivedCounter) {
        if (scanForm.apiReceivedCounter > 0) {
            showApiReceivedFlash = true
            delay(API_RECEIVED_FLASH_MILLIS)
            showApiReceivedFlash = false
        }
    }

    DisposableEffect(onBindPhotoBridge, onUnbindPhotoBridge) {
        onBindPhotoBridge?.invoke { bytes, filename ->
            val mime = if (filename.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            val encoded = Base64.encode(bytes)
            val timestamp = getFormattedTimestamp()
            onUpdateScanForm { current ->
                val prefix = latestPhotoContext.trim().ifEmpty { "Catalog" }
                val exportBase = "$prefix $timestamp"
                current.copy(
                    imageBase64 = encoded,
                    imagePath = null,
                    imageLabel = "$prefix — $timestamp (${bytes.size / 1024} KB)",
                    imageExportBaseName = exportBase,
                    photoTimestamp = timestamp,
                    isFromPhone = true,
                    mimeType = mime,
                    errorMessage = null,
                    apiReceivedCounter = current.apiReceivedCounter + 1,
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
                                val prefix = latestPhotoContext.trim().ifEmpty { "Catalog" }
                                current.copy(
                                    imageBase64 = encoded,
                                    imagePath = null,
                                    imageLabel = "Clipboard: $prefix (${bytes.size / 1024} KB)",
                                    imageExportBaseName = "$prefix Clipboard",
                                    isFromPhone = false,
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
            SelectedScanImageCard(
                scanForm = scanForm,
                label = label,
                showApiReceivedFlash = showApiReceivedFlash,
                onViewImage = onViewImage,
                onRotate90 = {
                    scope.launch {
                        val rotatedB64 =
                            withContext(Dispatchers.IO) {
                                val srcBytes =
                                    scanForm.imageBase64
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { runCatching { Base64.decode(it) }.getOrNull() }
                                        ?: scanForm.imagePath?.let { readLocalImageFileBytes(it) }
                                val rotated = srcBytes?.let { rotateImage90Clockwise(it) }
                                rotated?.let { Base64.encode(it) }
                            }
                        if (rotatedB64 != null) {
                            onUpdateScanForm { current ->
                                current.copy(
                                    imageBase64 = rotatedB64,
                                    imagePath = null,
                                    mimeType = "image/jpeg",
                                    errorMessage = null,
                                )
                            }
                        }
                    }
                },
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                                aiModel = state.defaultGeminiModel,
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
                                aiModel = state.defaultOllamaModel,
                                errorMessage = null,
                            )
                        }
                    },
                    label = { Text("Local Ollama") },
                )
                FilterChip(
                    selected = scanForm.aiProvider == BaselineExtractorRequest.PROVIDER_OPENCODE,
                    onClick = {
                        onUpdateScanForm {
                            it.copy(
                                aiProvider = BaselineExtractorRequest.PROVIDER_OPENCODE,
                                aiModel = state.defaultOpenCodeModel,
                                opencodeUrl = state.defaultOpenCodeUrl,
                                errorMessage = null,
                            )
                        }
                    },
                    label = { Text("OpenCode Go") },
                )
            }
            when (scanForm.aiProvider) {
                BaselineExtractorRequest.PROVIDER_OLLAMA ->
                    OllamaModelDropdownField(
                        value = scanForm.aiModel,
                        onValueChange = { value -> onUpdateScanForm { it.copy(aiModel = value) } },
                        ollamaUrl = scanForm.ollamaUrl,
                        label = "Model",
                        enabled = !scanForm.isExtracting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                BaselineExtractorRequest.PROVIDER_OPENCODE ->
                    OpenCodeModelDropdownField(
                        value = scanForm.aiModel,
                        onValueChange = { value -> onUpdateScanForm { it.copy(aiModel = value) } },
                        opencodeUrl = scanForm.opencodeUrl,
                        label = "Model",
                        enabled = !scanForm.isExtracting,
                        hasApiKey = state.hasOpenCodeApiKey,
                        onFetchModels = onFetchOpenCodeModels?.let { fetch -> { fetch(scanForm.opencodeUrl) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                else ->
                    OutlinedTextField(
                        value = scanForm.aiModel,
                        onValueChange = { value -> onUpdateScanForm { it.copy(aiModel = value) } },
                        label = { Text("Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = scanForm.saveToFile,
                    onCheckedChange = { checked -> onUpdateScanForm { it.copy(saveToFile = checked) } },
                )
                Text(
                    text = "Save extracted copy",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = scanForm.savePhoneImage,
                    onCheckedChange = { checked -> onUpdateScanForm { it.copy(savePhoneImage = checked) } },
                )
                Text(
                    text = "Save phone photo",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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

/** Lightbox preview for the currently selected, pasted, or phone-captured catalog page image. */
@OptIn(ExperimentalEncodingApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SelectedScanImageCard(
    scanForm: CatalogPageScanFormState,
    label: String,
    showApiReceivedFlash: Boolean,
    onViewImage: () -> Unit,
    onRotate90: () -> Unit,
) {
    var thumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    val thumbKey = scanForm.imageBase64?.hashCode() ?: scanForm.imagePath?.hashCode() ?: 0

    LaunchedEffect(thumbKey) {
        thumbnail =
            withContext(Dispatchers.IO) {
                val bytes =
                    scanForm.imageBase64
                        ?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { Base64.decode(it) }.getOrNull() }
                        ?: scanForm.imagePath?.let { readLocalImageFileBytes(it) }
                bytes?.let { decodeImageBitmap(it, targetSize = THUMBNAIL_DECODE_PX) }
            }
    }

    val containerColor =
        if (showApiReceivedFlash) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        }
    val border =
        if (showApiReceivedFlash) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = border,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(onClick = onViewImage),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Selected catalog page thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        Icons.Outlined.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AnimatedVisibility(
                    visible = showApiReceivedFlash,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Photo received from phone!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = "Ready to extract: $label",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            OutlinedButton(
                enabled = !scanForm.isExtracting,
                onClick = onRotate90,
            ) {
                Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rotate 90°")
            }
            OutlinedButton(onClick = onViewImage) {
                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("View Image")
            }
        }
    }
}

private const val API_RECEIVED_FLASH_MILLIS = 3_500L
private const val THUMBNAIL_DECODE_PX = 240

@OptIn(ExperimentalEncodingApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun ScanImageLightbox(
    scanForm: CatalogPageScanFormState,
    onDismiss: () -> Unit,
) {
    val encoded = scanForm.imageBase64?.takeIf { it.isNotBlank() }
    val localPath = scanForm.imagePath?.takeIf { it.isNotBlank() }
    val cacheKey =
        when {
            encoded != null -> "b64-${encoded.hashCode()}"
            localPath != null -> "file-${localPath.hashCode()}"
            else -> return
        }
    val previewUri = "db://image/scan-preview-$cacheKey"
    val lightboxCaption = scanForm.imageExportBaseName ?: scanForm.imageLabel
    val item =
        remember(previewUri, lightboxCaption) {
            GalleryLightboxItem(
                imagePath = previewUri,
                provenanceBadge = "Scanned Catalog Page",
                caption = lightboxCaption,
            )
        }
    CatalogLightbox(
        images = listOf(item),
        initialImageIndex = 0,
        onDismissRequest = onDismiss,
        onLoadImageBlob = {
            withContext(Dispatchers.IO) {
                when {
                    encoded != null -> runCatching { Base64.decode(encoded) }.getOrNull()
                    localPath != null -> readLocalImageFileBytes(localPath)
                    else -> null
                }
            }
        },
    )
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
