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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
import org.edranor.omnix.feature.valuation.domain.BaselineImportOptions
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.BaselineImportRowStatus
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportPreview
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.ui.components.OmnixDialogSurface

/**
 * Callbacks for [CatalogBaselineImportDialog].
 */
internal data class BaselineImportDialogCallbacks(
    val onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onReadFile: suspend (String) -> String?,
    val onExtractFromImage: (suspend (BaselineExtractorRequest) -> BaselineExtractorResponse)? = null,
    val onFetchOpenCodeModels: (suspend (opencodeUrl: String) -> Result<List<String>>)? = null,
    val onBindPhotoBridge: (((bytes: ByteArray, filename: String) -> Unit) -> Unit)? = null,
    val onUnbindPhotoBridge: (() -> Unit)? = null,
    val onPreview: suspend (String, BaselineImportOptions) -> CatalogBaselineImportPreview,
    val onCommit: (List<BaselineImportPreviewRow>) -> Unit,
    val onSavePreferences: ((BaselineImportPreferences) -> Unit)? = null,
    val onDismiss: () -> Unit,
)

/**
 * Dialog for importing State Catalog Baselines from CSV or JSON files (or pasted text)
 * with a selective pre-flight matching preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun CatalogBaselineImportDialog(
    state: ValuationToolsUiState,
    initialCatalogSource: String,
    initialEditionYear: Int?,
    initialCurrency: String,
    callbacks: BaselineImportDialogCallbacks,
) {
    val scope = rememberCoroutineScope()
    val savedPrefs = state.baselineImportPrefs
    var scanMode by remember { mutableStateOf(savedPrefs.scanMode && callbacks.onExtractFromImage != null) }
    var rawText by remember { mutableStateOf("") }
    var loadedFileName by remember { mutableStateOf<String?>(null) }
    var fileLoadError by remember { mutableStateOf<String?>(null) }
    var savedArchivePath by remember { mutableStateOf<String?>(null) }
    var savedImageArchivePath by remember { mutableStateOf<String?>(null) }

    val initialCategoryId =
        savedPrefs.categoryId?.takeIf { id -> state.categories.any { it.id == id } }
            ?: state.quickPricingCategoryId
    val initialCountryId =
        savedPrefs.countryId?.takeIf { id -> state.countries.any { it.id == id } }
            ?: state.quickPricingCountryId
    val initialPublisherId =
        savedPrefs.publisherId?.takeIf { id -> state.publishers.any { it.id == id } }
            ?: state.quickPricingGrid.selectedPublisherId
    val initialCurrencyCode =
        savedPrefs.currencyCode?.takeIf { code -> state.currencies.isEmpty() || state.currencies.any { it.code == code } }
            ?: initialCurrency
    var categoryId by remember { mutableStateOf(initialCategoryId) }
    var countryId by remember { mutableStateOf(initialCountryId) }
    var publisherId by remember { mutableStateOf(initialPublisherId) }
    var editionYearText by remember { mutableStateOf(savedPrefs.editionYear ?: initialEditionYear?.toString().orEmpty()) }
    var currencyCode by remember { mutableStateOf(initialCurrencyCode) }
    var mintState by remember { mutableStateOf(savedPrefs.mintState ?: "mint_unhinged") }

    val defaultAiProvider =
        savedPrefs.aiProvider?.takeIf {
            it == BaselineExtractorRequest.PROVIDER_GEMINI ||
                it == BaselineExtractorRequest.PROVIDER_OLLAMA ||
                it == BaselineExtractorRequest.PROVIDER_OPENCODE
        } ?: state.defaultVisionProvider.takeIf {
            it == BaselineExtractorRequest.PROVIDER_GEMINI ||
                it == BaselineExtractorRequest.PROVIDER_OLLAMA ||
                it == BaselineExtractorRequest.PROVIDER_OPENCODE
        } ?: when {
            state.hasOpenCodeApiKey -> BaselineExtractorRequest.PROVIDER_OPENCODE
            state.hasGeminiApiKey -> BaselineExtractorRequest.PROVIDER_GEMINI
            else -> BaselineExtractorRequest.PROVIDER_OLLAMA
        }
    val defaultAiModel =
        when (defaultAiProvider) {
            BaselineExtractorRequest.PROVIDER_OPENCODE -> state.defaultOpenCodeModel
            BaselineExtractorRequest.PROVIDER_GEMINI -> state.defaultGeminiModel
            else -> state.defaultOllamaModel
        }
    var scanForm by remember {
        mutableStateOf(
            CatalogPageScanFormState(
                aiProvider = defaultAiProvider,
                aiModel = defaultAiModel,
                ollamaUrl = state.defaultOllamaUrl,
                opencodeUrl = state.defaultOpenCodeUrl,
                saveToFile = savedPrefs.saveToFile,
                savePhoneImage = savedPrefs.savePhoneImage,
                saveFormat = savedPrefs.saveFormat,
            ),
        )
    }

    fun persistCurrentPreferences() {
        callbacks.onSavePreferences?.invoke(
            BaselineImportPreferences(
                categoryId = categoryId,
                countryId = countryId,
                publisherId = publisherId,
                editionYear = editionYearText.trim().ifEmpty { null },
                currencyCode = currencyCode.trim().ifEmpty { null },
                mintState = mintState,
                scanMode = scanMode,
                saveToFile = scanForm.saveToFile,
                savePhoneImage = scanForm.savePhoneImage,
                saveFormat = scanForm.saveFormat,
                aiProvider = scanForm.aiProvider,
            ),
        )
    }

    val dismissWithSave = {
        persistCurrentPreferences()
        callbacks.onDismiss()
    }

    var preview by remember { mutableStateOf<CatalogBaselineImportPreview?>(null) }
    var selectedRowKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editedValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showImagePreview by remember { mutableStateOf(false) }
    var sessionImportedCount by remember { mutableStateOf(0) }
    var lastImportedCount by remember { mutableStateOf<Int?>(null) }

    val selectedPublisher = state.publishers.firstOrNull { it.id == publisherId }
    val selectedCountry = state.countries.firstOrNull { it.id == countryId }
    val resolvedEditionYear = editionYearText.trim().toIntOrNull()
    val photoContextLabel =
        listOfNotNull(
            selectedPublisher?.code?.takeIf { it.isNotBlank() } ?: selectedPublisher?.name?.takeIf { it.isNotBlank() },
            resolvedEditionYear?.toString(),
            selectedCountry?.shortName?.takeIf { it.isNotBlank() } ?: selectedCountry?.name?.takeIf { it.isNotBlank() },
        ).joinToString(" ").ifBlank { "Catalog" }
    val resolvedCatalogSource =
        if (selectedPublisher != null) {
            ValuationTriageEngine.formatCatalogSource(selectedPublisher.name, resolvedEditionYear)
        } else {
            initialCatalogSource
        }

    fun buildOptions(): BaselineImportOptions =
        BaselineImportOptions(
            categoryId = categoryId,
            countryId = countryId,
            publisherId = selectedPublisher?.id,
            publisherName = selectedPublisher?.name,
            publisherCode = selectedPublisher?.code,
            defaultCatalogSource = resolvedCatalogSource,
            defaultEditionYear = resolvedEditionYear,
            defaultCurrencyCode = currencyCode.ifBlank { state.baseCurrency },
            defaultMintMarketState = mintState,
        )

    Dialog(
        onDismissRequest = dismissWithSave,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .widthIn(min = 720.dp, max = 920.dp)
                    .heightIn(max = 900.dp)
                    .fillMaxWidth(0.78f)
                    .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Import Catalog Baselines (CSV / JSON / Image)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Import wide or long CSV/JSON files, or scan a catalog page image (phone camera, file, or clipboard).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = dismissWithSave) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()

                val activePreview = preview
                if (activePreview == null) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (callbacks.onExtractFromImage != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !scanMode,
                                    onClick = { scanMode = false },
                                    label = { Text("CSV / JSON File") },
                                )
                                FilterChip(
                                    selected = scanMode,
                                    onClick = { scanMode = true },
                                    label = { Text("Scan Page Image") },
                                )
                            }
                        }

                        lastImportedCount?.takeIf { it > 0 }?.let { imported ->
                            BaselineImportSessionBanner(
                                lastImportedCount = imported,
                                sessionImportedCount = sessionImportedCount,
                            )
                        }

                        BaselineImportScopeSelectors(
                            state = state,
                            form =
                                BaselineImportFormState(
                                    rawText = rawText,
                                    loadedFileName = loadedFileName,
                                    fileLoadError = fileLoadError,
                                    categoryId = categoryId,
                                    countryId = countryId,
                                    publisherId = publisherId,
                                    editionYearText = editionYearText,
                                    currencyCode = currencyCode,
                                    mintState = mintState,
                                ),
                            onFormChange = { updated ->
                                val publisherChanged = updated.publisherId != publisherId
                                rawText = updated.rawText
                                categoryId = updated.categoryId
                                countryId = updated.countryId
                                publisherId = updated.publisherId
                                editionYearText =
                                    if (publisherChanged) {
                                        val resolved =
                                            org.edranor.omnix.feature.valuation.presentation.ValuationPreferencesStore
                                                .resolveDefaultEditionYear(
                                                    publisherId = updated.publisherId,
                                                    categoryId = updated.categoryId,
                                                    countryId = updated.countryId,
                                                    publishers = state.publishers,
                                                    categories = state.categories,
                                                    countryDefaultCatalogs = state.countryDefaultCatalogs,
                                                    settingsDefaultYear = null,
                                                    fallbackYear = updated.editionYearText.toIntOrNull() ?: state.currentYear,
                                                )
                                        resolved.toString()
                                    } else {
                                        updated.editionYearText
                                    }
                                currencyCode = updated.currencyCode
                                mintState = updated.mintState
                            },
                            onPickFile =
                                if (!scanMode) {
                                    callbacks.onSelectFile?.let { selectFile ->
                                        {
                                            selectFile("Select Catalog Baselines CSV or JSON", "") { path ->
                                                scope.launch {
                                                    val content = callbacks.onReadFile(path)
                                                    if (content != null) {
                                                        rawText = content
                                                        loadedFileName = path.substringAfterLast('/').substringAfterLast('\\')
                                                        fileLoadError = null
                                                    } else {
                                                        fileLoadError = "Could not read file: $path"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    null
                                },
                        )

                        if (scanMode && callbacks.onExtractFromImage != null) {
                            CatalogPageScanStep(
                                state = state,
                                scanForm = scanForm,
                                photoContextLabel = photoContextLabel,
                                onUpdateScanForm = { transform -> scanForm = transform(scanForm) },
                                onBindPhotoBridge = callbacks.onBindPhotoBridge,
                                onUnbindPhotoBridge = callbacks.onUnbindPhotoBridge,
                                onPickImageFile =
                                    callbacks.onSelectFile?.let { selectFile ->
                                        {
                                            selectFile("Select Catalog Page Image", "") { path ->
                                                val name = path.substringAfterLast('/').substringAfterLast('\\')
                                                scanForm =
                                                    scanForm.copy(
                                                        imageBase64 = null,
                                                        imagePath = path,
                                                        imageLabel = "File: $name",
                                                        imageExportBaseName = name.substringBeforeLast('.').ifBlank { photoContextLabel },
                                                        photoTimestamp = null,
                                                        isFromPhone = false,
                                                        errorMessage = null,
                                                    )
                                            }
                                        }
                                    },
                                onViewImage = { showImagePreview = true },
                                onFetchOpenCodeModels = callbacks.onFetchOpenCodeModels,
                            )
                        } else {
                            BaselineImportTextStep(
                                loadedFileName = loadedFileName,
                                fileLoadError = fileLoadError,
                                rawText = rawText,
                                onRawTextChange = { rawText = it },
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = dismissWithSave) {
                            Text(if (sessionImportedCount > 0) "Done" else "Cancel")
                        }
                        Spacer(Modifier.width(8.dp))
                        if (scanMode && callbacks.onExtractFromImage != null) {
                            Button(
                                enabled = scanForm.hasImage && !scanForm.isExtracting,
                                onClick = {
                                    persistCurrentPreferences()
                                    lastImportedCount = null
                                    scope.launch {
                                        scanForm = scanForm.copy(isExtracting = true, errorMessage = null)
                                        val scanSaveDir = state.catalogScansDir.ifBlank { state.defaultImportDir }
                                        val savePath =
                                            if (scanForm.saveToFile) {
                                                buildBaselineSavePath(
                                                    dir = scanSaveDir,
                                                    publisher = selectedPublisher?.code ?: selectedPublisher?.name ?: "catalog",
                                                    year = resolvedEditionYear,
                                                    format = scanForm.saveFormat,
                                                )
                                            } else {
                                                null
                                            }
                                        val saveImgPath =
                                            if (scanForm.savePhoneImage && scanForm.isFromPhone) {
                                                buildBaselineImageSavePath(
                                                    dir = scanSaveDir,
                                                    publisher = selectedPublisher?.code ?: selectedPublisher?.name ?: "catalog",
                                                    country = selectedCountry?.shortName ?: selectedCountry?.name,
                                                    year = resolvedEditionYear,
                                                    timestamp = scanForm.photoTimestamp ?: org.edranor.omnix.core.utils.getFormattedTimestamp(),
                                                    mimeType = scanForm.mimeType,
                                                )
                                            } else {
                                                null
                                            }
                                        val req =
                                            BaselineExtractorRequest(
                                                imageBase64 = scanForm.imageBase64,
                                                imagePath = scanForm.imagePath,
                                                mimeType = scanForm.mimeType,
                                                publisherName = selectedPublisher?.name ?: initialCatalogSource,
                                                countryName = selectedCountry?.name,
                                                editionYear = resolvedEditionYear,
                                                currencyCode = currencyCode.ifBlank { state.baseCurrency },
                                                defaultMintState = mintState,
                                                outputFormat = scanForm.saveFormat,
                                                aiProvider = scanForm.aiProvider,
                                                aiModel = scanForm.aiModel.trim().ifBlank { null },
                                                ollamaUrl = scanForm.ollamaUrl,
                                                opencodeUrl = scanForm.opencodeUrl,
                                                saveOutputPath = savePath,
                                                saveImagePath = saveImgPath,
                                                continuationParentCode = scanForm.lastParentCode,
                                            )
                                        val response = callbacks.onExtractFromImage.invoke(req)
                                        val extractedContent = response.content
                                        if (response.isSuccess && extractedContent != null) {
                                            rawText = extractedContent
                                            savedArchivePath = response.savedPath
                                            savedImageArchivePath = response.savedImagePath
                                            val computed = callbacks.onPreview(extractedContent, buildOptions())
                                            preview =
                                                computed.copy(
                                                    parseWarnings = response.warnings + computed.parseWarnings,
                                                )
                                            selectedRowKeys =
                                                computed.matchedRows
                                                    .filter { it.status != BaselineImportRowStatus.UNCHANGED }
                                                    .map { it.rowKey }
                                                    .toSet()
                                            editedValues = emptyMap()
                                            val lastExtractedBaseCode =
                                                (computed.matchedRows.map { it.rawCatalogCode } + computed.unmatchedRows.map { it.rawCatalogCode })
                                                    .asReversed()
                                                    .firstNotNullOfOrNull { code ->
                                                        Regex("^([^0-9]*\\d+)").find(code.trim())?.groupValues?.getOrNull(1)
                                                    }
                                            scanForm =
                                                scanForm.copy(
                                                    isExtracting = false,
                                                    lastParentCode = lastExtractedBaseCode ?: scanForm.lastParentCode,
                                                )
                                        } else {
                                            scanForm =
                                                scanForm.copy(
                                                    isExtracting = false,
                                                    errorMessage = response.error ?: "Failed to extract baselines from image.",
                                                )
                                        }
                                    }
                                },
                            ) {
                                if (scanForm.isExtracting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Extracting...")
                                } else {
                                    Text("Extract & Preview")
                                }
                            }
                        } else {
                            Button(
                                enabled = rawText.isNotBlank(),
                                onClick = {
                                    persistCurrentPreferences()
                                    scope.launch {
                                        val computed = callbacks.onPreview(rawText, buildOptions())
                                        preview = computed
                                        selectedRowKeys =
                                            computed.matchedRows
                                                .filter { it.status != BaselineImportRowStatus.UNCHANGED }
                                                .map { it.rowKey }
                                                .toSet()
                                        editedValues = emptyMap()
                                    }
                                },
                            ) {
                                Text("Preview Import")
                            }
                        }
                    }
                } else {
                    savedArchivePath?.let { saved ->
                        Text(
                            text = "Saved extracted file: $saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    savedImageArchivePath?.let { savedImg ->
                        Text(
                            text = "Saved phone photo: $savedImg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    BaselineImportPreviewStep(
                        preview = activePreview,
                        selectedRowKeys = selectedRowKeys,
                        editedValues = editedValues,
                        onToggleRow = { key, checked ->
                            selectedRowKeys = if (checked) selectedRowKeys + key else selectedRowKeys - key
                        },
                        onEditRowValue = { key, text ->
                            editedValues = editedValues + (key to text)
                            if (key !in selectedRowKeys && parseNonNegativePrice(text) != null) {
                                selectedRowKeys = selectedRowKeys + key
                            }
                        },
                    )

                    HorizontalDivider()

                    val selectedRows = activePreview.matchedRows.filter { it.rowKey in selectedRowKeys }
                    val hasInvalidSelected =
                        selectedRows.any { row ->
                            val overrideText = editedValues[row.rowKey]
                            overrideText != null && parseNonNegativePrice(overrideText) == null
                        }
                    val rowsToCommit =
                        selectedRows.map { row ->
                            val overrideVal = editedValues[row.rowKey]?.let(::parseNonNegativePrice)
                            if (overrideVal != null) row.copy(newValue = overrideVal) else row
                        }
                    BaselineImportPreviewFooter(
                        scanMode = scanMode && callbacks.onExtractFromImage != null,
                        hasImage = scanForm.hasImage,
                        selectedCount = rowsToCommit.size,
                        canImport = rowsToCommit.isNotEmpty() && !hasInvalidSelected,
                        hasSessionImports = sessionImportedCount > 0,
                        onBack = { preview = null },
                        onViewImage = { showImagePreview = true },
                        onDismiss = dismissWithSave,
                        onImportAndClose = {
                            persistCurrentPreferences()
                            callbacks.onCommit(rowsToCommit)
                            callbacks.onDismiss()
                        },
                        onImportAndScanNext = {
                            persistCurrentPreferences()
                            callbacks.onCommit(rowsToCommit)
                            sessionImportedCount += rowsToCommit.size
                            lastImportedCount = rowsToCommit.size
                            preview = null
                            selectedRowKeys = emptySet()
                            editedValues = emptyMap()
                            rawText = ""
                            savedArchivePath = null
                            savedImageArchivePath = null
                            scanForm =
                                scanForm.copy(
                                    imageBase64 = null,
                                    imagePath = null,
                                    imageLabel = null,
                                    imageExportBaseName = null,
                                    photoTimestamp = null,
                                    isFromPhone = false,
                                    errorMessage = null,
                                )
                        },
                    )
                }
            }
        }
    }

    if (showImagePreview && scanForm.hasImage) {
        ScanImageLightbox(
            scanForm = scanForm,
            onDismiss = { showImagePreview = false },
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun BaselineImportSessionBanner(
    lastImportedCount: Int,
    sessionImportedCount: Int,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            val plural = if (lastImportedCount == 1) "" else "s"
            val totalSuffix =
                if (sessionImportedCount > lastImportedCount) {
                    " ($sessionImportedCount total this session)"
                } else {
                    ""
                }
            Text(
                text = "Imported $lastImportedCount baseline$plural$totalSuffix. Ready for the next page photo.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun BaselineImportPreviewFooter(
    scanMode: Boolean,
    hasImage: Boolean,
    selectedCount: Int,
    canImport: Boolean,
    hasSessionImports: Boolean,
    onBack: () -> Unit,
    onViewImage: () -> Unit,
    onDismiss: () -> Unit,
    onImportAndClose: () -> Unit,
    onImportAndScanNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) {
                Text(if (scanMode) "Back" else "Back to Input")
            }
            if (hasImage) {
                OutlinedButton(onClick = onViewImage) {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View Image")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDismiss) {
                Text(if (hasSessionImports) "Done" else "Cancel")
            }
            if (scanMode) {
                OutlinedButton(
                    enabled = canImport,
                    onClick = onImportAndClose,
                ) {
                    Text("Import & Close")
                }
                Button(
                    enabled = canImport,
                    onClick = onImportAndScanNext,
                ) {
                    Text("Import $selectedCount & Scan Next")
                }
            } else {
                Button(
                    enabled = canImport,
                    onClick = onImportAndClose,
                ) {
                    Text("Import $selectedCount Baseline${if (selectedCount == 1) "" else "s"}")
                }
            }
        }
    }
}

private fun parseNonNegativePrice(raw: String): Double? =
    raw.trim().replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

private data class BaselineImportFormState(
    val rawText: String,
    val loadedFileName: String?,
    val fileLoadError: String?,
    val categoryId: String?,
    val countryId: String?,
    val publisherId: String?,
    val editionYearText: String,
    val currencyCode: String,
    val mintState: String,
)

private fun buildBaselineSavePath(
    dir: String,
    publisher: String,
    year: Int?,
    format: String,
): String {
    val slug = publisher.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "catalog" }
    val yearPart = year?.let { "_$it" }.orEmpty()
    val ext = if (format.equals("csv", ignoreCase = true)) "csv" else "json"
    val fileName = "${slug}${yearPart}_baselines.$ext"
    val cleanDir = dir.trim().trimEnd('/', '\\')
    return if (cleanDir.isNotEmpty()) "$cleanDir/$fileName" else fileName
}

@Suppress("LongParameterList")
internal fun buildBaselineImageSavePath(
    dir: String,
    publisher: String,
    country: String?,
    year: Int?,
    timestamp: String,
    mimeType: String,
): String {
    val pubSlug = publisher.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "catalog" }
    val yearPart = year?.let { "_$it" }.orEmpty()
    val countryPart =
        country
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9]+"), "_")
            ?.trim('_')
            ?.takeIf { it.isNotEmpty() }
            ?.let { "_$it" }
            .orEmpty()
    val stampSlug = timestamp.trim().replace(Regex("[^0-9A-Za-z_]+"), "_").trim('_').ifEmpty { "scan" }
    val ext = if (mimeType.equals("image/png", ignoreCase = true)) "png" else "jpg"
    val fileName = "${pubSlug}${yearPart}${countryPart}_$stampSlug.$ext"
    val cleanDir = dir.trim().trimEnd('/', '\\')
    return if (cleanDir.isNotEmpty()) "$cleanDir/$fileName" else fileName
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun BaselineImportScopeSelectors(
    state: ValuationToolsUiState,
    form: BaselineImportFormState,
    onFormChange: (BaselineImportFormState) -> Unit,
    onPickFile: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val catName = state.categories.firstOrNull { it.id == form.categoryId }?.name ?: "All Categories"
            SelectableDropdownPill(
                buttonLabel = "Category: $catName",
                contentDescription = "Filter by category",
                options = listOf(DropdownOption<String?>(null, "All Categories")) + state.categories.map { DropdownOption(it.id, it.name) },
                selectedValue = form.categoryId,
                onSelect = { onFormChange(form.copy(categoryId = it)) },
            )
            val sortedCountries = remember(state.countries) { state.countries.sortedBy { it.name.lowercase() } }
            val countryName = sortedCountries.firstOrNull { it.id == form.countryId }?.name ?: "All Countries"
            SelectableDropdownPill(
                buttonLabel = "Country: $countryName",
                contentDescription = "Filter by country",
                options = listOf(DropdownOption<String?>(null, "All Countries")) + sortedCountries.map { DropdownOption(it.id, it.name) },
                selectedValue = form.countryId,
                onSelect = { onFormChange(form.copy(countryId = it)) },
            )
            val pubName = state.publishers.firstOrNull { it.id == form.publisherId }?.name ?: "Any Publisher"
            SelectableDropdownPill(
                buttonLabel = "Publisher: $pubName",
                contentDescription = "Select catalog publisher",
                options =
                    listOf(DropdownOption<String?>(null, "Any Publisher")) +
                        state.publishers.map { DropdownOption<String?>(it.id, it.name) },
                selectedValue = form.publisherId,
                onSelect = { onFormChange(form.copy(publisherId = it)) },
            )
            val currencies =
                remember(state.currencies, state.baseCurrency) {
                    state.currencies.map { it.code }.ifEmpty { listOf(state.baseCurrency) }
                }
            SelectableDropdownPill(
                buttonLabel = "Currency: ${form.currencyCode}",
                contentDescription = "Select baseline currency",
                options = currencies.map { DropdownOption(it, it) },
                selectedValue = form.currencyCode,
                onSelect = { onFormChange(form.copy(currencyCode = it)) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = form.editionYearText,
                onValueChange = { onFormChange(form.copy(editionYearText = it.filter(Char::isDigit).take(4))) },
                label = { Text("Edition Year") },
                singleLine = true,
                modifier = Modifier.width(120.dp),
            )
            Text(
                text = "'mint' column:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChip(
                selected = form.mintState == "mint_unhinged",
                onClick = { onFormChange(form.copy(mintState = "mint_unhinged")) },
                label = { Text("MNH") },
            )
            FilterChip(
                selected = form.mintState == "mint_hinged",
                onClick = { onFormChange(form.copy(mintState = "mint_hinged")) },
                label = { Text("MH") },
            )
            Spacer(Modifier.weight(1f))
            if (onPickFile != null) {
                OutlinedButton(onClick = onPickFile) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose File...")
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun BaselineImportTextStep(
    loadedFileName: String?,
    fileLoadError: String?,
    rawText: String,
    onRawTextChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        loadedFileName?.let { fileName ->
            Text(
                text = "Loaded file: $fileName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        fileLoadError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = onRawTextChange,
            label = { Text("CSV or JSON Content") },
            placeholder = { Text("catalog_code,mint,used\n465,0.40,0.20\n466,1.25,0.50") },
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun BaselineImportPreviewStep(
    preview: CatalogBaselineImportPreview,
    selectedRowKeys: Set<String>,
    editedValues: Map<String, String>,
    onToggleRow: (String, Boolean) -> Unit,
    onEditRowValue: (String, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text =
                "Matched: ${preview.matchedRows.size} " +
                    "(${preview.newCount} new, ${preview.updateCount} updates, ${preview.unchangedCount} unchanged) • " +
                    "Unmatched: ${preview.unmatchedRows.size} • Prices are editable inline",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )

        if (preview.parseWarnings.isNotEmpty()) {
            Text(
                text = "Warnings (${preview.parseWarnings.size}): ${preview.parseWarnings.take(2).joinToString(" | ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 340.dp)) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (preview.matchedRows.isNotEmpty()) {
                    items(preview.matchedRows, key = { it.rowKey }) { row ->
                        val checked = row.rowKey in selectedRowKeys
                        val valueText = editedValues[row.rowKey] ?: formatTwoDecimals(row.newValue)
                        val parsedValue = parseNonNegativePrice(valueText)
                        val isEdited = row.rowKey in editedValues && parsedValue != row.newValue
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleRow(row.rowKey, it) },
                            )
                            Text(
                                text = "[${row.matchedCatalogCode}] ${row.title} • ${MarketStates.displayName(row.marketState)}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            val oldStr = row.oldValue?.let { formatTwoDecimals(it) } ?: "—"
                            val badge =
                                when {
                                    isEdited -> "Edited"
                                    row.status == BaselineImportRowStatus.NEW -> "New"
                                    row.status == BaselineImportRowStatus.UPDATE -> "Update"
                                    else -> "Same"
                                }
                            Text(
                                text = "$oldStr → ${row.currencyCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = valueText,
                                onValueChange = { onEditRowValue(row.rowKey, it) },
                                isError = checked && parsedValue == null,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(96.dp),
                            )
                            Text(
                                text = "($badge)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color =
                                    if (!isEdited && row.status == BaselineImportRowStatus.UNCHANGED) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                modifier = Modifier.width(56.dp),
                            )
                        }
                    }
                }

                if (preview.unmatchedRows.isNotEmpty()) {
                    item(key = "unmatched_header") {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(
                            text = "Unmatched / Ambiguous (${preview.unmatchedRows.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(preview.unmatchedRows) { u ->
                        val stateLabel = MarketStates.displayName(u.marketState)
                        val valLabel = formatTwoDecimals(u.value)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Line ${u.lineNumber}: ${u.rawCatalogCode} ($stateLabel ${u.currencyCode} $valLabel)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = u.reason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}
