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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.valuation.domain.OmcImportOptions
import org.edranor.omnix.feature.valuation.domain.OmcImportPreview
import org.edranor.omnix.feature.valuation.domain.OmcInventoryApplyPreviewItem
import org.edranor.omnix.feature.valuation.domain.OmcSetMatchPreviewRow
import org.edranor.omnix.feature.valuation.domain.OmcSingleMatchPreviewRow
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.ui.components.OmnixDialogSurface

/**
 * Callbacks for [OmcImportDialog].
 */
internal data class OmcImportDialogCallbacks(
    val onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onReadFile: suspend (String) -> String?,
    val onPreviewOmc: suspend (String, OmcImportOptions) -> OmcImportPreview,
    val onPreviewInventoryApply: suspend (
        List<OmcSingleMatchPreviewRow>,
        List<OmcSetMatchPreviewRow>,
    ) -> List<OmcInventoryApplyPreviewItem>,
    val onCommitAndApply: (
        List<OmcSingleMatchPreviewRow>,
        List<OmcSetMatchPreviewRow>,
        List<OmcInventoryApplyPreviewItem>,
    ) -> Unit,
    val onDismiss: () -> Unit,
)

internal enum class OmcInputMode {
    OMC_FILE,
    PASTE_JSON,
}

/**
 * 3-step modal dialog for importing Omnix Market Comps (`.omc.json`) feeds,
 * reviewing single-item and complete-set matches, and selectively applying
 * updated valuations to owned inventory items.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod", "CyclomaticComplexMethod")
internal fun OmcImportDialog(
    state: ValuationToolsUiState,
    callbacks: OmcImportDialogCallbacks,
    initialOmcFilePath: String = "",
) {
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0 = Source, 1 = Review Matches, 2 = Apply Inventory
    var inputMode by remember { mutableStateOf(OmcInputMode.OMC_FILE) }
    var omcFilePath by remember(initialOmcFilePath) { mutableStateOf(initialOmcFilePath) }
    var pastedJson by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var includeSets by remember { mutableStateOf(true) }

    var isBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var preview by remember { mutableStateOf<OmcImportPreview?>(null) }
    var selectedSingleKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedSetKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var applyItems by remember { mutableStateOf<List<OmcInventoryApplyPreviewItem>>(emptyList()) }
    var selectedApplyIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun openPreviewFromJson(rawJson: String) {
        scope.launch {
            isBusy = true
            busyLabel = "Matching OMC entries against catalog..."
            errorMessage = null
            val result =
                callbacks.onPreviewOmc(
                    rawJson,
                    OmcImportOptions(
                        categoryId = selectedCategoryId,
                        includeSets = includeSets,
                    ),
                )
            isBusy = false
            busyLabel = ""
            if (result.error != null) {
                errorMessage = result.error
            } else {
                preview = result
                selectedSingleKeys = result.singleMatches.filter { it.defaultSelected }.map { it.rowKey }.toSet()
                selectedSetKeys = result.setMatches.filter { it.defaultSelected }.map { it.rowKey }.toSet()
                step = 1
            }
        }
    }

    fun runPreviewAction() {
        when (inputMode) {
            OmcInputMode.OMC_FILE -> {
                val path = omcFilePath.trim()
                if (path.isEmpty()) {
                    errorMessage = "Choose an OMC JSON file first."
                    return
                }
                scope.launch {
                    isBusy = true
                    busyLabel = "Reading OMC JSON file..."
                    errorMessage = null
                    val content = callbacks.onReadFile(path)
                    if (content.isNullOrBlank()) {
                        isBusy = false
                        busyLabel = ""
                        errorMessage = "Could not read file '$path'."
                    } else {
                        openPreviewFromJson(content)
                    }
                }
            }
            OmcInputMode.PASTE_JSON -> {
                if (pastedJson.isBlank()) {
                    errorMessage = "Paste an OMC JSON payload first."
                    return
                }
                openPreviewFromJson(pastedJson)
            }
        }
    }

    fun proceedToApplyStep() {
        val p = preview ?: return
        val singles = p.singleMatches.filter { it.rowKey in selectedSingleKeys }
        val sets = p.setMatches.filter { it.rowKey in selectedSetKeys }
        scope.launch {
            isBusy = true
            busyLabel = "Calculating inventory valuation updates..."
            val updates = callbacks.onPreviewInventoryApply(singles, sets)
            isBusy = false
            busyLabel = ""
            applyItems = updates
            selectedApplyIds = updates.filterNot { it.isLockedOrProtected }.map { it.inventoryItemId }.toSet()
            step = 2
        }
    }

    fun commitSelection(includeApply: Boolean) {
        val p = preview ?: return
        val singles = p.singleMatches.filter { it.rowKey in selectedSingleKeys }
        val sets = p.setMatches.filter { it.rowKey in selectedSetKeys }
        val toApply =
            if (includeApply) {
                applyItems.filter { it.inventoryItemId in selectedApplyIds && !it.isLockedOrProtected }
            } else {
                emptyList()
            }
        callbacks.onCommitAndApply(singles, sets, toApply)
        callbacks.onDismiss()
    }

    Dialog(
        onDismissRequest = { if (!isBusy) callbacks.onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .widthIn(min = 560.dp, max = 920.dp)
                    .heightIn(max = 760.dp)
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
                    Column {
                        Text(
                            text = "Import Sold Prices",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text =
                                when (step) {
                                    0 -> "Step 1 of 3 • Load or paste a sold-prices feed (.omc.json)"
                                    1 -> "Step 2 of 3 • Review matched single-item comps and complete sets"
                                    else -> "Step 3 of 3 • Apply updated valuations to owned inventory items"
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { if (!isBusy) callbacks.onDismiss() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(busyLabel.ifBlank { "Working..." }, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    when (step) {
                        0 ->
                            OmcSourceInputStep(
                                state = state,
                                inputMode = inputMode,
                                onInputModeChange = {
                                    inputMode = it
                                    errorMessage = null
                                },
                                omcFilePath = omcFilePath,
                                onOmcFilePathChange = { omcFilePath = it },
                                pastedJson = pastedJson,
                                onPastedJsonChange = { pastedJson = it },
                                selectedCategoryId = selectedCategoryId,
                                onSelectCategoryId = { selectedCategoryId = it },
                                includeSets = includeSets,
                                onIncludeSetsChange = { includeSets = it },
                                onSelectFile = callbacks.onSelectFile,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        1 ->
                            preview?.let { p ->
                                OmcReviewMatchesStep(
                                    preview = p,
                                    selectedSingleKeys = selectedSingleKeys,
                                    onToggleSingle = { key ->
                                        selectedSingleKeys =
                                            if (key in selectedSingleKeys) selectedSingleKeys - key else selectedSingleKeys + key
                                    },
                                    selectedSetKeys = selectedSetKeys,
                                    onToggleSet = { key ->
                                        selectedSetKeys =
                                            if (key in selectedSetKeys) selectedSetKeys - key else selectedSetKeys + key
                                    },
                                    onSelectCleanNew = {
                                        selectedSingleKeys = p.singleMatches.filter { it.defaultSelected }.map { it.rowKey }.toSet()
                                        selectedSetKeys = p.setMatches.filter { it.defaultSelected }.map { it.rowKey }.toSet()
                                    },
                                    onSelectAllNew = {
                                        selectedSingleKeys =
                                            p.singleMatches
                                                .filter { it.status == org.edranor.omnix.feature.valuation.domain.OmcMatchStatus.NEW }
                                                .map { it.rowKey }
                                                .toSet()
                                        selectedSetKeys =
                                            p.setMatches
                                                .filter { it.status == org.edranor.omnix.feature.valuation.domain.OmcMatchStatus.NEW }
                                                .map { it.rowKey }
                                                .toSet()
                                    },
                                    onClearAll = {
                                        selectedSingleKeys = emptySet()
                                        selectedSetKeys = emptySet()
                                    },
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        else ->
                            OmcApplyInventoryStep(
                                applyItems = applyItems,
                                selectedApplyIds = selectedApplyIds,
                                onToggleApplyId = { id ->
                                    selectedApplyIds =
                                        if (id in selectedApplyIds) selectedApplyIds - id else selectedApplyIds + id
                                },
                                onSelectAllActionable = {
                                    selectedApplyIds = applyItems.filterNot { it.isLockedOrProtected }.map { it.inventoryItemId }.toSet()
                                },
                                onClearAll = { selectedApplyIds = emptySet() },
                                modifier = Modifier.weight(1f, fill = false),
                            )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        TextButton(enabled = !isBusy, onClick = { step -= 1 }) {
                            Text("Back")
                        }
                    } else {
                        TextButton(enabled = !isBusy, onClick = callbacks.onDismiss) {
                            Text("Cancel")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (step) {
                            0 -> {
                                Button(enabled = !isBusy, onClick = ::runPreviewAction) {
                                    Text("Preview Matches")
                                }
                            }
                            1 -> {
                                val totalSelected = selectedSingleKeys.size + selectedSetKeys.size
                                OutlinedButton(
                                    enabled = !isBusy && totalSelected > 0,
                                    onClick = { commitSelection(includeApply = false) },
                                ) {
                                    Text("Save Comps Only ($totalSelected)")
                                }
                                Button(
                                    enabled = !isBusy && totalSelected > 0,
                                    onClick = ::proceedToApplyStep,
                                ) {
                                    Text("Next: Apply to Inventory")
                                }
                            }
                            else -> {
                                val totalComps = selectedSingleKeys.size + selectedSetKeys.size
                                val applyCount = selectedApplyIds.size
                                Button(
                                    enabled = !isBusy && (totalComps > 0 || applyCount > 0),
                                    onClick = { commitSelection(includeApply = true) },
                                ) {
                                    Text(
                                        if (applyCount > 0) {
                                            "Save & Apply ($applyCount)"
                                        } else {
                                            "Save Comps ($totalComps)"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
