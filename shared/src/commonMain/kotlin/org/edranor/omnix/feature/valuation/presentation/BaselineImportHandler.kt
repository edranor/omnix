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

package org.edranor.omnix.feature.valuation.presentation

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.valuation.data.OpenCodeModelsClient
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
import org.edranor.omnix.feature.valuation.domain.BaselineImportOptions
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportEngine
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportPreview
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel

/** Dependencies required by [BaselineImportHandler] for image extraction, photo bridge, and file I/O. */
internal data class BaselineImportDeps(
    val externalToolsLauncher: ExternalToolsLauncher? = null,
    val bundledPluginsManager: BundledPluginsManager? = null,
    val customToolsManager: CustomToolsManager? = null,
    val settingsRepository: SettingsRepository? = null,
    val activeItemTracker: ActiveItemTracker? = null,
    val apiServer: ApiServer? = null,
    val openCodeModelsFetcher: suspend (opencodeUrl: String, apiKey: String?) -> Result<List<String>> =
        { url, key -> OpenCodeModelsClient.fetchAvailableModels(url, key) },
)

/**
 * Delegate encapsulating CSV/JSON catalog baseline imports, catalog-page vision extraction,
 * mobile camera photo bridge binding, and on-demand OpenCode model discovery for
 * [ValuationToolsViewModel].
 */
class BaselineImportHandler internal constructor(
    private val scope: CoroutineScope,
    private val stateFlow: MutableStateFlow<ValuationToolsUiState>,
    private val deps: BaselineImportDeps,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onCommitBaselines: (List<CatalogBaselineModel>) -> Unit,
) {
    /** Persists the user's last-used Import Catalog Baselines / Scan Page Image selections. */
    fun savePreferences(prefs: BaselineImportPreferences) {
        stateFlow.update { it.copy(baselineImportPrefs = prefs) }
        ValuationPreferencesStore.saveBaselineImportPreferences(deps.settingsRepository, prefs)
    }

    /** Binds the transient mobile `/camera` receiver so phone photos route to the baseline import dialog. */
    fun bindPhotoBridge(onPhotoReceived: (bytes: ByteArray, filename: String) -> Unit) {
        deps.activeItemTracker?.setSpecimenPhotoReceiver { bytes, filename ->
            scope.launch(Dispatchers.Main) {
                onPhotoReceived(bytes, filename)
            }
        }
        stateFlow.update { it.copy(cameraBridgeUrl = resolveCameraBridgeUrlForServer(deps.apiServer)) }
    }

    /** Releases the transient mobile `/camera` receiver when the baseline import dialog closes or VM clears. */
    fun unbindPhotoBridge() {
        deps.activeItemTracker?.setSpecimenPhotoReceiver(null)
    }

    /**
     * Executes the active baseline extractor plugin on [ioDispatcher] with credentials resolved
     * on demand from [SettingsRepository].
     */
    suspend fun extractFromImage(request: BaselineExtractorRequest): BaselineExtractorResponse =
        executeBaselineExtractorPlugin(
            request = request,
            externalToolsLauncher = deps.externalToolsLauncher,
            bundledPluginsManager = deps.bundledPluginsManager,
            customToolsManager = deps.customToolsManager,
            settingsRepository = deps.settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )

    /**
     * Fetches available OpenCode models on demand, reading the API key directly from
     * [SettingsRepository] so raw secrets never live in [ValuationToolsUiState].
     */
    suspend fun fetchOpenCodeModels(opencodeUrl: String): Result<List<String>> =
        withContext(ioDispatcher) {
            val apiKey =
                deps.settingsRepository
                    ?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY)
                    ?.trim()
                    ?.ifBlank { null }
            deps.openCodeModelsFetcher(opencodeUrl, apiKey)
        }

    /** Reads a UTF-8 text file from disk on [ioDispatcher] for CSV/JSON catalog baseline imports. */
    suspend fun readImportTextFile(fullPath: String): String? =
        withContext(ioDispatcher) {
            val (dir, fileName) = splitImportFilePath(fullPath) ?: return@withContext null
            deps.externalToolsLauncher?.readTextFile(dir, fileName)
        }

    /** Parses CSV or JSON baseline content and matches rows off the main thread. */
    suspend fun preview(
        rawContent: String,
        options: BaselineImportOptions,
    ): CatalogBaselineImportPreview =
        withContext(computeDispatcher) {
            val currentState = stateFlow.value
            val allRefs = (currentState.referenceItems + currentState.quickPricingResults).distinctBy { it.id }
            val parsed = CatalogBaselineImportEngine.parseAuto(rawContent, options)
            CatalogBaselineImportEngine.buildPreview(
                parseResult = parsed,
                referenceItems = allRefs,
                baselinesByRefId = currentState.baselinesByRefId,
                options = options,
            )
        }

    /** Commits approved [rows] from a CSV/JSON baseline import preview and refreshes in place. */
    fun commit(rows: List<BaselineImportPreviewRow>) {
        if (rows.isEmpty()) return
        onCommitBaselines(mapPreviewRowsToBaselines(rows, stateFlow.value.baselinesByRefId))
    }
}

internal fun mapPreviewRowsToBaselines(
    rows: List<BaselineImportPreviewRow>,
    existingByRef: Map<String, List<CatalogBaselineModel>>,
): List<CatalogBaselineModel> =
    rows.map { row ->
        val existing =
            existingByRef[row.referenceItemId].orEmpty().firstOrNull { b ->
                b.marketState.equals(row.marketState, ignoreCase = true) &&
                    b.catalogSource.equals(row.catalogSource, ignoreCase = true)
            }
        CatalogBaselineModel(
            id = existing?.id ?: "",
            referenceItemId = row.referenceItemId,
            marketState = row.marketState,
            catalogValue = row.newValue,
            currencyCode = row.currencyCode,
            catalogSource = row.catalogSource,
        )
    }

internal fun splitImportFilePath(fullPath: String): Pair<String, String>? {
    val normalized = fullPath.trim()
    if (normalized.isEmpty()) return null
    val sepIdx = maxOf(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'))
    val dir =
        when {
            sepIdx == 0 -> normalized.substring(0, 1)
            sepIdx == 2 && normalized[1] == ':' -> normalized.substring(0, 3)
            sepIdx > 0 -> normalized.substring(0, sepIdx)
            else -> "."
        }
    val fileName = if (sepIdx >= 0) normalized.substring(sepIdx + 1) else normalized
    if (fileName.isEmpty()) return null
    return dir to fileName
}

internal fun resolveCameraBridgeUrlForServer(apiServer: ApiServer?): String? {
    val srv = apiServer ?: return null
    if (srv.status.value != ApiServerStatus.RUNNING) return null
    val ip =
        srv.availableLanIpAddresses.firstOrNull()
            ?: srv.localIpAddress?.takeIf { it.isNotBlank() }
            ?: "127.0.0.1"
    return "http://$ip:${srv.boundPort.value}/camera?mode=clip&itemId=__catalog_page__"
}
