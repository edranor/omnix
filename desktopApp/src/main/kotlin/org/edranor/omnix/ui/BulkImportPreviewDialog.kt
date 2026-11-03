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

@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "CyclomaticComplexMethod",
    "MagicNumber",
    "MaxLineLength",
    "TooGenericExceptionCaught",
    "SwallowedException",
)

package org.edranor.omnix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.BulkImageImportUseCase
import org.edranor.omnix.feature.catalog.domain.ImageImportOutcome
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import org.edranor.omnix.feature.catalog.domain.ImportConflictResolution
import org.edranor.omnix.theme.SuccessGreen
import org.edranor.omnix.ui.components.pageUpDownScroll
import java.io.File

/**
 * Status of an individual file during bulk image import processing.
 */
enum class ImportStatus {
    /** The file is queued and waiting to be processed. */
    PENDING,

    /** The file is currently being processed and imported. */
    PROCESSING,

    /** The file was successfully imported into the catalog database as a new image. */
    IMPORTED,

    /** The file successfully replaced an existing image. */
    UPDATED,

    /** The image already exists and was skipped (conflict resolution is IGNORE). */
    SKIPPED_DUPLICATE,

    /** The image source reference could not be matched to an existing catalog item. */
    UNMATCHED_REF,

    /** The file failed to import due to a format or I/O error. */
    FAILED,
}

/**
 * Observable UI representation of a file being imported in the bulk import dialog.
 *
 * @property file The underlying file to import.
 * @param initialStatus Initial processing state of the file.
 * @param initialReason Optional error or status explanation.
 */
class ImportFile(
    val file: File,
    initialStatus: ImportStatus = ImportStatus.PENDING,
    initialReason: String? = null,
) {
    var status by mutableStateOf(initialStatus)
    var reason by mutableStateOf(initialReason)
}

/**
 * A dialog displaying a preview and progress of bulk image imports.
 * Provides real-time status updates as images are processed asynchronously.
 *
 * @param files The list of image files selected by the user for import.
 * @param useCase The use case containing the import business logic.
 * @param onDismiss Callback invoked when the dialog is closed. Passes true if any files were successfully processed.
 */
@Composable
fun BulkImportPreviewDialog(
    files: List<File>,
    useCase: BulkImageImportUseCase,
    onDismiss: (Boolean) -> Unit,
) {
    val importFiles = remember { files.map { ImportFile(it) } }
    val autoDetectedRights =
        remember(files) {
            val samplePaths = files.take(30).map { it.absolutePath.lowercase() }
            val hasThirdParty =
                samplePaths.any { path ->
                    path.contains("colnect") || path.contains("numista") || path.contains("web") || path.contains("scrape") || path.contains("catalog")
                }
            if (hasThirdParty) ImageRightsStatus.THIRD_PARTY_RESTRICTED else ImageRightsStatus.OWNED
        }
    var selectedRightsStatus by remember(files) { mutableStateOf(autoDetectedRights) }
    var isProcessing by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var hasProcessedAny by remember { mutableStateOf(false) }
    var conflictResolution by remember { mutableStateOf(ImportConflictResolution.IGNORE) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    Dialog(
        onDismissRequest = { onDismiss(hasProcessedAny) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.width(620.dp).height(590.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Text(
                    "Image files to import",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (isProcessing) {
                    val processedCount =
                        importFiles.count {
                            it.status != ImportStatus.PENDING && it.status != ImportStatus.PROCESSING
                        }
                    val progress = if (importFiles.isNotEmpty()) processedCount.toFloat() / importFiles.size else 0f
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Importing images: $processedCount of ${importFiles.size}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                    }
                }

                if (isFinished) {
                    val importedCount = importFiles.count { it.status == ImportStatus.IMPORTED }
                    val updatedCount = importFiles.count { it.status == ImportStatus.UPDATED }
                    val duplicateCount = importFiles.count { it.status == ImportStatus.SKIPPED_DUPLICATE }
                    val unmatchedCount = importFiles.count { it.status == ImportStatus.UNMATCHED_REF }
                    val failedCount = importFiles.count { it.status == ImportStatus.FAILED }

                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        val titleText =
                            if (failedCount > 0) {
                                "Import completed with $failedCount error${if (failedCount > 1) "s" else ""}."
                            } else {
                                "Import completed."
                            }
                        Text(
                            text = titleText,
                            color = if (failedCount > 0) MaterialTheme.colorScheme.error else org.edranor.omnix.theme.SuccessGreen,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val parts = mutableListOf<String>()
                        parts.add("$importedCount imported")
                        if (updatedCount > 0) parts.add("$updatedCount updated")
                        if (duplicateCount > 0) parts.add("$duplicateCount duplicate${if (duplicateCount > 1) "s" else ""} skipped")
                        if (unmatchedCount > 0) parts.add("$unmatchedCount unmatched")
                        if (failedCount > 0) parts.add("$failedCount failed")
                        Text(
                            text = "${importFiles.size} files processed (${parts.joinToString(", ")}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .pageUpDownScroll(listState),
                    ) {
                        items(importFiles) { importFile ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ImportStatusIcon(status = importFile.status)
                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(importFile.file.name, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                    importFile.reason?.let { reasonText ->
                                        val reasonColor =
                                            when (importFile.status) {
                                                ImportStatus.FAILED -> MaterialTheme.colorScheme.error
                                                ImportStatus.UPDATED -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        Text(reasonText, color = reasonColor, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!isProcessing && !isFinished) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    shape = MaterialTheme.shapes.small,
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Batch Image Rights / Provenance:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { selectedRightsStatus = ImageRightsStatus.OWNED },
                            ) {
                                RadioButton(
                                    selected = selectedRightsStatus == ImageRightsStatus.OWNED,
                                    onClick = { selectedRightsStatus = ImageRightsStatus.OWNED },
                                )
                                Text(
                                    text = "Seller-Owned (Clear for eBay & Storefront)",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { selectedRightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED },
                            ) {
                                RadioButton(
                                    selected = selectedRightsStatus == ImageRightsStatus.THIRD_PARTY_RESTRICTED,
                                    onClick = { selectedRightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED },
                                )
                                Text(
                                    text = "Third-Party (Colnect / Web)",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (!isProcessing && !isFinished) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isProcessing && !isFinished) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "If exists:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            RadioButton(
                                selected = conflictResolution == ImportConflictResolution.IGNORE,
                                onClick = { conflictResolution = ImportConflictResolution.IGNORE },
                            )
                            Text(
                                "Ignore",
                                modifier = Modifier.clickable { conflictResolution = ImportConflictResolution.IGNORE },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            RadioButton(
                                selected = conflictResolution == ImportConflictResolution.REPLACE,
                                onClick = { conflictResolution = ImportConflictResolution.REPLACE },
                            )
                            Text(
                                "Replace",
                                modifier = Modifier.clickable { conflictResolution = ImportConflictResolution.REPLACE },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }

                        Row {
                            TextButton(onClick = { onDismiss(false) }) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                isProcessing = true
                                coroutineScope.launch {
                                    for ((index, importFile) in importFiles.withIndex()) {
                                        importFile.status = ImportStatus.PROCESSING
                                        try {
                                            listState.scrollToItem(index)
                                        } catch (_: Exception) {
                                        }

                                        val ext = importFile.file.extension.lowercase()
                                        if (ext !in listOf("jpg", "jpeg", "png", "webp")) {
                                            importFile.status = ImportStatus.FAILED
                                            importFile.reason = "Unsupported file extension: $ext"
                                            continue
                                        }

                                        val bytes =
                                            withContext(Dispatchers.IO) {
                                                try {
                                                    importFile.file.readBytes()
                                                } catch (e: Exception) {
                                                    null
                                                }
                                            }

                                        if (bytes == null) {
                                            importFile.status = ImportStatus.FAILED
                                            importFile.reason = "Failed to read file"
                                            continue
                                        }

                                        val result =
                                            useCase.processImageWithResult(
                                                fileName = importFile.file.name,
                                                imageData = bytes,
                                                conflictResolution = conflictResolution,
                                                rightsStatus = selectedRightsStatus,
                                            )
                                        when (result.outcome) {
                                            ImageImportOutcome.IMPORTED -> {
                                                importFile.status = ImportStatus.IMPORTED
                                                importFile.reason = null
                                            }
                                            ImageImportOutcome.UPDATED -> {
                                                importFile.status = ImportStatus.UPDATED
                                                importFile.reason = "Updated"
                                            }
                                            ImageImportOutcome.SKIPPED_DUPLICATE -> {
                                                importFile.status = ImportStatus.SKIPPED_DUPLICATE
                                                importFile.reason = result.message ?: "Duplicate (already exists)"
                                            }
                                            ImageImportOutcome.UNMATCHED_REF -> {
                                                importFile.status = ImportStatus.UNMATCHED_REF
                                                importFile.reason = result.message ?: "Unmatched reference"
                                            }
                                            ImageImportOutcome.FAILED -> {
                                                importFile.status = ImportStatus.FAILED
                                                importFile.reason = result.message ?: "Failed"
                                            }
                                        }
                                    }
                                    val eventBus = org.koin.core.context.GlobalContext.getOrNull()?.getOrNull<org.edranor.omnix.core.events.OmnixEventBus>()
                                    val successCount =
                                        importFiles.count {
                                            it.status == ImportStatus.IMPORTED || it.status == ImportStatus.UPDATED
                                        }
                                    eventBus?.emit(
                                        org.edranor.omnix.core.events.OmnixEvent.BulkImagesImported(
                                            totalImagesCount = importFiles.size,
                                            matchedItemsCount = successCount,
                                        ),
                                    )
                                    if (successCount > 0) {
                                        hasProcessedAny = true
                                    }
                                    isProcessing = false
                                    isFinished = true
                                }
                            }) {
                                Text("Import")
                            }
                        }
                    } else if (isFinished) {
                        Button(onClick = { onDismiss(hasProcessedAny) }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders a consistent vector status icon for a file in the bulk import preview list.
 *
 * @param status The current import status of the file.
 * @param modifier Optional modifier for layout adjustments.
 */
@Composable
fun ImportStatusIcon(
    status: ImportStatus,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            ImportStatus.PENDING -> {
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .background(Color.Gray.copy(alpha = 0.5f), CircleShape),
                )
            }
            ImportStatus.PROCESSING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
            }
            ImportStatus.IMPORTED -> {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Imported",
                    tint = SuccessGreen,
                    modifier = Modifier.size(18.dp),
                )
            }
            ImportStatus.UPDATED -> {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = "Updated",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            ImportStatus.SKIPPED_DUPLICATE -> {
                Icon(
                    imageVector = Icons.Outlined.SkipNext,
                    contentDescription = "Skipped duplicate",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp),
                )
            }
            ImportStatus.UNMATCHED_REF -> {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Unmatched reference",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            ImportStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Outlined.Cancel,
                    contentDescription = "Failed",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
