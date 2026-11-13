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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Scanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.core.utils.supportsClipboardImagePaste
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.feature.catalog.ui.onExternalMultiImageDrop
import org.edranor.omnix.feature.catalog.ui.rememberImagePickerLauncher
import org.edranor.omnix.feature.catalog.ui.supportsExternalImageDrop
import org.edranor.omnix.feature.inventory.domain.ezentry.CatalogSource
import org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmitResult
import org.edranor.omnix.feature.inventory.domain.ezentry.IntakeMatchCandidate
import org.edranor.omnix.feature.inventory.domain.ezentry.SpecimenPhotoDraft
import org.edranor.omnix.feature.inventory.presentation.ezentry.EZEntryUiState
import org.edranor.omnix.feature.inventory.presentation.ezentry.EZEntryViewModel
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.koin.compose.viewmodel.koinViewModel

private val QUICK_CURRENCIES = listOf("EUR", "GBP", "USD", "CHF", "JPY", "CAD", "AUD")

/**
 * Rapid-fire modal workbench for Omnix EZEntry:
 * fast single-line parsing, local/GB-concordance/Numista lookup, high-res specimen photo drop & editing,
 * live Storefront Direct preview, and rapid-fire Save / Publish shortcuts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EZEntryDialog(
    onDismiss: () -> Unit,
    viewModel: EZEntryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val queryFocusRequester = remember { FocusRequester() }
    var showCameraQrDialog by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var qrFlipResult by remember { mutableStateOf<EZEntrySubmitResult?>(null) }

    DisposableEffect(viewModel) {
        viewModel.bindSpecimenPhotoBridge()
        onDispose { viewModel.unbindSpecimenPhotoBridge() }
    }

    LaunchedEffect(state.focusResetCounter) {
        try {
            queryFocusRequester.requestFocus()
        } catch (_: Exception) {
            // Ignore initial layout focus timing
        }
    }

    val pickImage =
        rememberImagePickerLauncher { bytes ->
            viewModel.appendPhoto(bytes, "picked-specimen.jpg")
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 1220.dp)
                    .heightIn(min = 520.dp, max = 880.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyUp) {
                            val isCtrlOrMeta = event.isCtrlPressed || event.isMetaPressed
                            if (isCtrlOrMeta && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
                                if (event.isShiftPressed) {
                                    if (state.canPublishDirect) viewModel.submit(publishToStorefront = true)
                                } else {
                                    viewModel.submit(publishToStorefront = false)
                                }
                                return@onPreviewKeyEvent true
                            }
                            if (event.key == Key.Escape) {
                                when {
                                    showCameraQrDialog -> showCameraQrDialog = false
                                    showScannerDialog -> showScannerDialog = false
                                    qrFlipResult != null -> qrFlipResult = null
                                    else -> onDismiss()
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        false
                    },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    EZEntryHeader(
                        state = state,
                        onShowCameraQr = {
                            viewModel.refreshCameraBridgeUrl()
                            showCameraQrDialog = true
                        },
                        onOpenScanner = {
                            viewModel.refreshScanners()
                            showScannerDialog = true
                        },
                        onDismiss = onDismiss,
                    )
                    HorizontalDivider()

                    // Main Content (Two columns on desktop, single scrollable column on mobile/narrow)
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val isWide = maxWidth >= 860.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .weight(1.15f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    EZEntryLeftColumn(
                                        state = state,
                                        viewModel = viewModel,
                                        queryFocusRequester = queryFocusRequester,
                                    )
                                }

                                Column(
                                    modifier =
                                        Modifier
                                            .weight(0.95f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    StorefrontCardPreview(state = state)
                                    SpecimenPhotoBufferPanel(
                                        state = state,
                                        onDroppedFiles = viewModel::addDroppedPhotos,
                                        onBrowseClick = pickImage,
                                        onPasteClick = { viewModel.pasteClipboardPhoto() },
                                        onOpenScanner = {
                                            viewModel.refreshScanners()
                                            showScannerDialog = true
                                        },
                                        onShowCameraQr = {
                                            viewModel.refreshCameraBridgeUrl()
                                            showCameraQrDialog = true
                                        },
                                        onRotatePhoto = viewModel::rotatePhotoClockwise,
                                        onCropSquare = viewModel::cropPhotoSquare,
                                        onSwapFirstTwo = viewModel::swapFirstTwoPhotos,
                                        onMakePrimary = viewModel::makePrimaryPhoto,
                                        onRemovePhoto = viewModel::removePhoto,
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                EZEntryLeftColumn(
                                    state = state,
                                    viewModel = viewModel,
                                    queryFocusRequester = queryFocusRequester,
                                )
                                SpecimenPhotoBufferPanel(
                                    state = state,
                                    onDroppedFiles = viewModel::addDroppedPhotos,
                                    onBrowseClick = pickImage,
                                    onPasteClick = { viewModel.pasteClipboardPhoto() },
                                    onOpenScanner = {
                                        viewModel.refreshScanners()
                                        showScannerDialog = true
                                    },
                                    onShowCameraQr = {
                                        viewModel.refreshCameraBridgeUrl()
                                        showCameraQrDialog = true
                                    },
                                    onRotatePhoto = viewModel::rotatePhotoClockwise,
                                    onCropSquare = viewModel::cropPhotoSquare,
                                    onSwapFirstTwo = viewModel::swapFirstTwoPhotos,
                                    onMakePrimary = viewModel::makePrimaryPhoto,
                                    onRemovePhoto = viewModel::removePhoto,
                                )
                                StorefrontCardPreview(state = state)
                            }
                        }
                    }

                    // Bottom Action & Feedback Footer
                    HorizontalDivider()
                    EZEntryFooter(
                        state = state,
                        onSaveOnly = { viewModel.submit(publishToStorefront = false) },
                        onSaveAndPublish = { viewModel.submit(publishToStorefront = true) },
                        onShowFlipQr = { qrFlipResult = it },
                    )
                }

                if (showCameraQrDialog) {
                    CameraBridgeQrOverlay(
                        cameraUrl = state.cameraBridgeUrl,
                        availableLanIps = state.availableLanIps,
                        selectedLanIp = state.selectedLanIp,
                        photoCount = state.specimenPhotos.size,
                        onSelectIp = viewModel::selectCameraBridgeIp,
                        onStartServer = viewModel::startCameraBridgeServer,
                        onRefresh = viewModel::refreshCameraBridgeUrl,
                        onDismiss = { showCameraQrDialog = false },
                    )
                }

                if (showScannerDialog) {
                    ScannerSelectorOverlay(
                        availableScanners = state.availableScanners,
                        selectedScannerId = state.selectedScannerId,
                        scannerDpi = state.scannerDpi,
                        isRefreshing = state.isRefreshingScanners,
                        isScanning = state.isScanningDocument,
                        errorMessage = state.errorMessage,
                        onRefresh = viewModel::refreshScanners,
                        onSelectScanner = viewModel::selectScanner,
                        onSelectDpi = viewModel::selectScannerDpi,
                        onScanNow = viewModel::scanSpecimenFromScanner,
                        onDismiss = { showScannerDialog = false },
                    )
                }

                qrFlipResult?.let { result ->
                    FlipLabelQrOverlay(
                        result = result,
                        onDismiss = { qrFlipResult = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun EZEntryHeader(
    state: EZEntryUiState,
    onShowCameraQr: () -> Unit,
    onOpenScanner: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column {
                Text(
                    text = "Omnix EZEntry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Rapid intake workbench · Ctrl+Enter Save · Ctrl+Shift+Enter Publish Direct",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.scannerSupported) {
                Surface(
                    onClick = onOpenScanner,
                    color =
                        if (state.selectedScannerId != null) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Scanner,
                            contentDescription = "Open Scanner Selector",
                            tint =
                                if (state.selectedScannerId != null) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (state.isScanningDocument) "Scanning..." else "Scanner",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color =
                                if (state.selectedScannerId != null) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                }
            }
            if (supportsLocalApiServer || state.cameraBridgeUrl != null) {
                val isReady = state.cameraBridgeUrl != null
                Surface(
                    onClick = onShowCameraQr,
                    color =
                        if (isReady) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    shape = RoundedCornerShape(6.dp),
                    border =
                        if (isReady) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "Open Phone Bridge QR",
                            tint =
                                if (isReady) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isReady) "Phone Bridge QR" else "Phone Bridge (Off)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color =
                                if (isReady) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = "Close EZEntry")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EZEntryLeftColumn(
    state: EZEntryUiState,
    viewModel: EZEntryViewModel,
    queryFocusRequester: FocusRequester,
) {
    // 1. Sticky Session Bar (Category, Location, Lot, Currency)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Sticky Session Defaults",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StickyDropdownField(
                    label = "Category",
                    selectedText = state.selectedCategory?.displayName ?: state.selectedCategory?.name ?: "Select...",
                    options = state.categories.map { it.id to (it.displayName ?: it.name) },
                    onSelect = viewModel::selectCategory,
                    modifier = Modifier.weight(1f),
                )
                StickyDropdownField(
                    label = "Location",
                    selectedText =
                        state.locations.firstOrNull { it.id == state.selectedLocationId }?.name
                            ?: "Default Acquisitions",
                    options = state.locations.map { it.id to (it.fullPath ?: it.name) },
                    onSelect = { viewModel.selectLocation(it) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.newLocationName,
                    onValueChange = viewModel::updateNewLocationName,
                    label = { Text("Or Create New Location") },
                    placeholder = { Text("e.g. Box 4") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                StickyDropdownField(
                    label = "Lot (Optional)",
                    selectedText =
                        state.lots.firstOrNull { it.id == state.selectedLotId }?.name ?: "None",
                    options = listOf("" to "None") + state.lots.map { it.id to it.name },
                    onSelect = { id -> viewModel.selectLot(id.takeIf { it.isNotEmpty() }) },
                    modifier = Modifier.weight(1f),
                )
                StickyDropdownField(
                    label = "Currency",
                    selectedText = state.currency,
                    options = QUICK_CURRENCIES.map { it to it },
                    onSelect = viewModel::updateCurrency,
                    modifier = Modifier.width(105.dp),
                )
            }
        }
    }

    // 2. Quick Search & Paste Bar + Live Sanitized Token Pills
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.rawQuery,
                onValueChange = viewModel::updateRawQuery,
                label = { Text("Quick Entry (e.g. \"UK 1942 2/6 VF\" or \"gv half crown\")") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.rawQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateRawQuery("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear Query")
                        }
                    }
                },
                modifier = Modifier.weight(1f).focusRequester(queryFocusRequester),
            )
            OutlinedButton(
                onClick = viewModel::searchNumista,
                enabled = !state.isSearchingNumista && state.rawQuery.isNotBlank(),
                modifier = Modifier.height(52.dp),
            ) {
                if (state.isSearchingNumista) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Numista")
                }
            }
        }

        // Live 0ms Sanitizer Parsed Pills
        val draft = state.sanitizedDraft
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            draft.countryName?.let { TokenPill("Country", it) }
            (draft.yearDisplay ?: draft.issueYear?.toString())?.let { TokenPill("Year", it) }
            draft.faceValue?.let { TokenPill("Face", it) }
            draft.catalogNumber?.let { TokenPill("Catalog", it) }
            draft.title?.let { TokenPill("Title", it) }
            draft.additionalText?.let { TokenPill("Variety", it) }
            draft.conditionCode?.let { TokenPill("Grade", it) }
        }
    }

    // 3. Match Candidates & Manual 3-Field Override
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Catalog Matches (${state.matchCandidates.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.isSearchingLocal) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                }
                TextButton(onClick = { viewModel.toggleManualMode(!state.isManualMode) }) {
                    Text(if (state.isManualMode) "Hide Manual Override" else "+ Custom / Override Fields")
                }
            }

            if (state.matchCandidates.isNotEmpty() && !state.isManualMode) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.matchCandidates.take(5).forEach { candidate ->
                        CandidateRow(
                            candidate = candidate,
                            selected = state.selectedCandidate?.id == candidate.id,
                            onClick = { viewModel.selectCandidate(candidate) },
                        )
                    }
                }
            } else if (!state.isManualMode && state.rawQuery.isBlank()) {
                Text(
                    text = "Type a coin or stamp shorthand above to search your local catalog and British concordance instantly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.isManualMode) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.manualCountry,
                            onValueChange = { viewModel.updateManualFields(country = it) },
                            label = { Text("Country") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.manualYear,
                            onValueChange = { viewModel.updateManualFields(year = it) },
                            label = { Text("Year") },
                            singleLine = true,
                            modifier = Modifier.width(100.dp),
                        )
                        OutlinedTextField(
                            value = state.manualFaceValue,
                            onValueChange = { viewModel.updateManualFields(faceValue = it) },
                            label = { Text("Face Value") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.manualTitle,
                            onValueChange = { viewModel.updateManualFields(title = it) },
                            label = { Text("Commemorative Title (Optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.manualAdditionalText,
                            onValueChange = { viewModel.updateManualFields(additionalText = it) },
                            label = { Text("Variety / Mintmark") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.manualCatalogNumber,
                            onValueChange = { viewModel.updateManualFields(catalogNumber = it) },
                            label = { Text("Catalog #") },
                            singleLine = true,
                            modifier = Modifier.width(120.dp),
                        )
                    }
                }
            }
        }
    }

    // 4. Condition Quick Chips & Collapsible Certification
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Condition Grade",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = viewModel::toggleCertificationRow) {
                Text(if (state.showCertification) "Hide Slab / Cert" else "+ Slab / Certification")
                Icon(
                    imageVector = if (state.showCertification) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.conditionOptions.take(10).forEach { cond ->
                val isSelected =
                    state.conditionId == cond.id ||
                        (state.conditionCode.isNotBlank() && state.conditionCode.equals(cond.code, ignoreCase = true))
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectCondition(cond) },
                    label = { Text(cond.code, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                )
            }
        }

        if (state.showCertification) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.certService,
                    onValueChange = { viewModel.updateCertification(service = it) },
                    label = { Text("Service") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp),
                )
                OutlinedTextField(
                    value = state.certNumber,
                    onValueChange = { viewModel.updateCertification(number = it) },
                    label = { Text("Cert #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.certGrade,
                    onValueChange = { viewModel.updateCertification(grade = it) },
                    label = { Text("Slab Grade") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp),
                )
            }
        }
    }

    // 5. Financial / Storefront Pricing & Notes
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = state.purchasePriceText,
            onValueChange = { viewModel.updatePricingAndNotes(purchasePriceText = it) },
            label = { Text("Cost (${state.currency})") },
            singleLine = true,
            modifier = Modifier.weight(0.9f),
        )
        OutlinedTextField(
            value = state.askingPriceText,
            onValueChange = { viewModel.updatePricingAndNotes(askingPriceText = it) },
            label = { Text("Asking Price (${state.currency})") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = state.sellerNotes,
            onValueChange = { viewModel.updatePricingAndNotes(sellerNotes = it) },
            label = { Text("Seller Notes / Attributes") },
            singleLine = true,
            modifier = Modifier.weight(1.4f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecimenPhotoBufferPanel(
    state: EZEntryUiState,
    onDroppedFiles: (List<org.edranor.omnix.feature.catalog.ui.DroppedImageFile>) -> Unit,
    onBrowseClick: () -> Unit,
    onPasteClick: () -> Unit,
    onOpenScanner: () -> Unit,
    onShowCameraQr: () -> Unit,
    onRotatePhoto: (String) -> Unit,
    onCropSquare: (String) -> Unit,
    onSwapFirstTwo: () -> Unit,
    onMakePrimary: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
) {
    var isDragHovering by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color =
            if (isDragHovering) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        border =
            BorderStroke(
                width = if (isDragHovering) 2.dp else 1.dp,
                color =
                    if (isDragHovering) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .onExternalMultiImageDrop(
                    maxDimensionPx = 2000,
                    onDragStateChanged = { isDragHovering = it },
                    onDrop = onDroppedFiles,
                ),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val compactPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Specimen Photos (${state.specimenPhotos.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedButton(
                        onClick = onBrowseClick,
                        contentPadding = compactPadding,
                        modifier = Modifier.height(32.dp),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Browse", style = MaterialTheme.typography.labelSmall)
                    }
                    if (supportsClipboardImagePaste) {
                        OutlinedButton(
                            onClick = onPasteClick,
                            contentPadding = compactPadding,
                            modifier = Modifier.height(32.dp),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (state.scannerSupported) {
                        OutlinedButton(
                            onClick = onOpenScanner,
                            contentPadding = compactPadding,
                            modifier = Modifier.height(32.dp),
                        ) {
                            Icon(Icons.Outlined.Scanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.isScanningDocument) "Scanning..." else "Scan", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = onShowCameraQr,
                        contentPadding = compactPadding,
                        modifier = Modifier.height(32.dp),
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Phone QR", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (state.specimenPhotos.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            if (supportsExternalImageDrop) {
                                "Drop one or more coin/stamp photos here (saved at up to 2000px JPEG)"
                            } else {
                                "Tap Browse or Camera to attach self-captured specimen photos"
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                if (state.specimenPhotos.size >= 2) {
                    TextButton(
                        onClick = onSwapFirstTwo,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Swap Obverse ↔ Reverse", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.specimenPhotos.forEachIndexed { idx, photo ->
                        SpecimenPhotoCard(
                            photo = photo,
                            isPrimary = idx == 0,
                            onRotate = { onRotatePhoto(photo.id) },
                            onCropSquare = { onCropSquare(photo.id) },
                            onMakePrimary = { onMakePrimary(photo.id) },
                            onRemove = { onRemovePhoto(photo.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecimenPhotoCard(
    photo: SpecimenPhotoDraft,
    isPrimary: Boolean,
    onRotate: () -> Unit,
    onCropSquare: () -> Unit,
    onMakePrimary: () -> Unit,
    onRemove: () -> Unit,
) {
    val bmp = remember(photo.id, photo.bytes.contentHashCode()) { decodeImageBitmap(photo.bytes, targetSize = 360) }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border =
            BorderStroke(
                width = if (isPrimary) 2.dp else 1.dp,
                color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier = Modifier.width(156.dp),
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = photo.filename,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (isPrimary) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    ) {
                        Text(
                            text = "PRIMARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onRotate, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = "Rotate 90°", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onCropSquare, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.CropSquare, contentDescription = "1:1 Crop", modifier = Modifier.size(16.dp))
                }
                if (!isPrimary) {
                    IconButton(onClick = onMakePrimary, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Star, contentDescription = "Make Primary", modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove Photo",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EZEntryFooter(
    state: EZEntryUiState,
    onSaveOnly: () -> Unit,
    onSaveAndPublish: () -> Unit,
    onShowFlipQr: (EZEntrySubmitResult) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.errorMessage?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium,
            )
        }
        state.statusMessage?.takeIf { state.errorMessage == null }?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Last Added Feedback Strip
            val last = state.lastAdded
            if (last != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "Last Added: ${last.displaySummary}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        last.sku?.let { sku ->
                            Text(
                                text = if (last.published) "$sku · Live Direct" else "$sku · Draft",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onShowFlipQr(last) },
                        modifier = Modifier.height(32.dp),
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flip Label", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onSaveOnly,
                    enabled = !state.isSubmitting,
                ) {
                    Text("Save Only (Ctrl+Enter)")
                }
                Button(
                    onClick = onSaveAndPublish,
                    enabled = state.canPublishDirect,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save & Publish Direct (Ctrl+Shift+Enter)")
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateRow(
    candidate: IntakeMatchCandidate,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val badgeLabel =
        when (candidate.source) {
            CatalogSource.LOCAL -> "LOCAL"
            CatalogSource.OFFLINE_CONCORDANCE -> "GB CONCORDANCE"
            CatalogSource.NUMISTA -> "NUMISTA"
        }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        border =
            BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val main =
                    listOfNotNull(
                        candidate.countryName,
                        candidate.issueYear?.toString(),
                        candidate.faceValue,
                        candidate.title,
                        candidate.additionalText,
                    ).joinToString(" · ")
                Text(
                    text = main.ifBlank { candidate.id },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(candidate.catalogCode, candidate.sectionName, candidate.composition).joinToString(" | ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun StickyDropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1) },
            trailingIcon = { Icon(Icons.Outlined.ExpandMore, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { (id, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun TokenPill(
    label: String,
    value: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}
