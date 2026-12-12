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

package org.edranor.omnix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest

/**
 * UI state holding configurable preferences, paths, font scaling, and data migration progress.
 */
data class SettingsViewState(
    val fontScaleMultiplier: Float = 1.0f,
    val defaultCurrency: String = "",
    val isMigrating: Boolean = false,
    val migrationProgress: Float = 0f,
    val showMigrationCompleteDialog: Boolean = false,
    val defaultBackupLocation: String = "",
    val backupOnExit: Boolean = false,
    val defaultLayoutsLocation: String = "",
    val defaultImportLocation: String = "",
    val catalogScansLocation: String = "",
    val compsDownloadsLocation: String = "",
    val defaultExportLocation: String = "",
    val referenceDataLocation: String = "",
    val pluginsLocation: String = "",
    val defaultDatabaseLocation: String = "",
    val textEditorPath: String = "",
    val templatesLocation: String = "",
    val editorDocumentsLocation: String = "",
    val albumEasyOutputLocation: String = "",
    val albumEasyCustomFonts: List<AlbumEasyCustomFont> = emptyList(),
    val showTagsAsTab: Boolean = true,
    val showCatalogsAsTab: Boolean = true,
    val defaultVisionProvider: String = "",
    val geminiApiKey: String = "",
    val geminiVisionModel: String = BaselineExtractorRequest.DEFAULT_GEMINI_MODEL,
    val ollamaVisionModel: String = BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
    val ollamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
    val opencodeApiKey: String = "",
    val opencodeVisionModel: String = BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL,
    val opencodeUrl: String = BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
    val numistaApiKey: String = "",
    val apiServerEnabled: Boolean = true,
    val apiServerPort: Int = 8765,
    val apiServerStatus: org.edranor.omnix.feature.api.ApiServerStatus = org.edranor.omnix.feature.api.ApiServerStatus.STOPPED,
    val apiServerBoundPort: Int = 8765,
    val apiServerLastError: String? = null,
    val navigationShortcutsMode: org.edranor.omnix.ui.navigation.NavigationShortcutsMode = org.edranor.omnix.ui.navigation.NavigationShortcutsMode.BOTH,
    val syncDesktopAddress: String = "",
    val syncMobileKey: String = "",
    val largeReportWarningEnabled: Boolean = true,
    val largeReportThreshold: Int = 500,
    val defaultReportTheme: String = "executive_navy",
    val overrideReportTemplateTheme: Boolean = false,
    val availableReportThemes: List<org.edranor.omnix.feature.reports.domain.dsl.ReportTheme> = org.edranor.omnix.feature.reports.domain.dsl.ReportTheme.BUILT_IN_THEMES,
    val themesDirectoryPath: String = "",
    val exchangeRatesPrimaryUrl: String = SettingsRepository.DEFAULT_EXCHANGE_RATES_PRIMARY_URL,
    val exchangeRatesSecondaryUrl: String = SettingsRepository.DEFAULT_EXCHANGE_RATES_SECONDARY_URL,
    val exchangeRatesCustomScript: String = "",
    val isTestingRatesScript: Boolean = false,
    val ratesScriptTestResult: String? = null,
    val ratesScriptTestError: String? = null,
)

/**
 * ViewModel managing application settings, file directories, display preferences, and migration workflows.
 *
 * @param settingsRepository Multiplatform settings persistence repository.
 * @param repository Repository for catalog items and database operations.
 * @param rulesManager Manager for data transformation rules.
 * @param dispatcher Coroutine dispatcher for background IO and migration tasks.
 * @param apiServer Local API server, optional.
 * @param reportPresentationManager Manager for resolving and listing report themes.
 * @param externalToolsLauncher Launcher for system file and folder operations.
 * @param exchangeRateService Service for testing and resolving exchange rate sources, optional.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: ReferenceItemsRepository,
    private val rulesManager: TransformationRulesManager,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
    private val apiServer: org.edranor.omnix.feature.api.ApiServer? = null,
    private val reportPresentationManager: org.edranor.omnix.feature.reports.domain.dsl.ReportPresentationManager = org.edranor.omnix.feature.reports.domain.dsl.ReportPresentationManager(),
    private val externalToolsLauncher: org.edranor.omnix.core.utils.ExternalToolsLauncher = org.edranor.omnix.core.utils.ExternalToolsLauncher(),
    private val exchangeRateService: org.edranor.omnix.feature.referencedata.data.ExchangeRateService? = null,
) : ViewModel() {
    /**
     * User intents for updating settings values or running migration actions.
     */
    sealed interface Intent {
        data class UpdateFontScaleMultiplier(val scale: Float) : Intent

        /** Updates the default currency code preference (or empty string for system locale default). */
        data class UpdateDefaultCurrency(val currency: String) : Intent

        /** Updates primary online exchange rates API URL. */
        data class UpdateExchangeRatesPrimaryUrl(val url: String) : Intent

        /** Updates secondary / fallback online exchange rates API URL. */
        data class UpdateExchangeRatesSecondaryUrl(val url: String) : Intent

        /** Updates custom JavaScript parser script for exchange rates. */
        data class UpdateExchangeRatesCustomScript(val script: String) : Intent

        /** Resets exchange rates URLs and script to built-in defaults. */
        data object ResetExchangeRatesSettings : Intent

        /** Tests the exchange rate URL and script. */
        data object TestExchangeRatesScript : Intent

        /** Clears test result or error message. */
        data object ClearRatesScriptTestResult : Intent

        data class UpdateDefaultBackupLocation(val path: String) : Intent

        /** Updates whether database backup is automatically performed on application exit. */
        data class UpdateBackupOnExit(val enabled: Boolean) : Intent

        data class UpdateDefaultLayoutsLocation(val path: String) : Intent

        /** Updates default directory for importing CSV or JSON data files. */
        data class UpdateDefaultImportLocation(val path: String) : Intent

        /** Updates directory for saved catalog scan baselines and phone photos. */
        data class UpdateCatalogScansLocation(val path: String) : Intent

        /** Updates directory for market comps downloads (eBay HTML/CSV, auction PDFs, OMC feeds). */
        data class UpdateCompsDownloadsLocation(val path: String) : Intent

        /** Updates default directory for exporting collection files. */
        data class UpdateDefaultExportLocation(val path: String) : Intent

        /** Updates directory path for reference data profiles and blueprints. */
        data class UpdateReferenceDataLocation(val path: String) : Intent

        /** Updates directory path where external tools and plugins are located. */
        data class UpdatePluginsLocation(val path: String) : Intent

        data class UpdateDefaultDatabaseLocation(val path: String) : Intent

        data class UpdateTextEditorPath(val path: String) : Intent

        data class UpdateTemplatesLocation(val path: String) : Intent

        data class UpdateEditorDocumentsLocation(val path: String) : Intent

        data class UpdateAlbumEasyOutputLocation(val path: String) : Intent

        /** Adds a new custom font definition for AlbumEasy. */
        data class AddAlbumEasyCustomFont(val font: AlbumEasyCustomFont) : Intent

        /** Updates an existing custom font definition for AlbumEasy. */
        data class UpdateAlbumEasyCustomFont(val oldAlias: String, val font: AlbumEasyCustomFont) : Intent

        /** Deletes a custom font definition for AlbumEasy by its alias. */
        data class DeleteAlbumEasyCustomFont(val alias: String) : Intent

        data class UpdateShowTagsAsTab(val show: Boolean) : Intent

        data class UpdateShowCatalogsAsTab(val show: Boolean) : Intent

        /** Updates the stored desktop server address for mobile Wi-Fi synchronization. */
        data class UpdateSyncDesktopAddress(val address: String) : Intent

        /** Updates the stored persistent security key / token for mobile Wi-Fi synchronization. */
        data class UpdateSyncMobileKey(val key: String) : Intent

        /** Generates and persists a new random persistent security key. */
        data object GenerateSyncMobileKey : Intent

        /** Updates the active default AI vision provider used by Item Image Search and Catalog Page Scanning. */
        data class UpdateDefaultVisionProvider(val providerId: String) : Intent

        /** Updates the Google Gemini AI API key. */
        data class UpdateGeminiApiKey(val key: String) : Intent

        /** Updates the OpenCode Go / Zen API key. */
        data class UpdateOpenCodeApiKey(val key: String) : Intent

        /** Updates the default AI vision models and server URLs for catalog page extraction. */
        data class UpdateAiVisionSettings(
            val geminiModel: String,
            val ollamaModel: String,
            val ollamaUrl: String,
            val opencodeModel: String = BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL,
            val opencodeUrl: String = BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
        ) : Intent

        /** Updates the Numista REST API v3 key for live coin catalog lookup. */
        data class UpdateNumistaApiKey(val key: String) : Intent

        /** Updates whether the local API server is enabled. */
        data class UpdateApiServerEnabled(val enabled: Boolean) : Intent

        /** Updates the port number for the local API server. */
        data class UpdateApiServerPort(val port: Int) : Intent

        /** Restarts the local API server. */
        data object RestartApiServer : Intent

        /** Updates the navigation keyboard shortcuts mode. */
        data class UpdateNavigationShortcutsMode(val mode: org.edranor.omnix.ui.navigation.NavigationShortcutsMode) : Intent

        /** Updates whether large report confirmation warnings are enabled. */
        data class UpdateLargeReportWarningEnabled(val enabled: Boolean) : Intent

        /** Updates the item count threshold for large report warnings. */
        data class UpdateLargeReportThreshold(val threshold: Int) : Intent

        /** Updates the default visual styling theme ID for reports. */
        data class UpdateDefaultReportTheme(val themeId: String) : Intent

        /** Updates whether to override template-defined themes with the default theme. */
        data class UpdateOverrideReportTemplateTheme(val override: Boolean) : Intent

        /** Opens the user's custom report themes directory on the host filesystem. */
        data object OpenThemesFolder : Intent

        /** Creates a starter custom theme in the custom themes directory if empty. */
        data object CreateSampleTheme : Intent

        data object DismissMigrationCompleteDialog : Intent

        data object ReapplyFormattingRules : Intent
    }

    sealed interface Action {
        data class SetMigrationState(val isMigrating: Boolean, val progress: Float) : Action

        data class SetShowMigrationCompleteDialog(val show: Boolean) : Action
    }

    private val _state = MutableStateFlow(SettingsViewState())
    val state: StateFlow<SettingsViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch(dispatcher) {
            settingsRepository.fontScaleMultiplier.collect {
                    v ->
                _state.update { it.copy(fontScaleMultiplier = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultCurrency.collect { v ->
                _state.update { it.copy(defaultCurrency = v) }
                val effectiveCode = v.trim().ifEmpty { getDefaultSystemCurrency() }
                repository.setBaseCurrency(effectiveCode)
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.exchangeRatesPrimaryUrl.collect { u ->
                _state.update { it.copy(exchangeRatesPrimaryUrl = u) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.exchangeRatesSecondaryUrl.collect { u ->
                _state.update { it.copy(exchangeRatesSecondaryUrl = u) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.exchangeRatesCustomScript.collect { s ->
                _state.update { it.copy(exchangeRatesCustomScript = s) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultBackupLocation.collect { v ->
                _state.update { it.copy(defaultBackupLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.backupOnExit.collect { v ->
                _state.update { it.copy(backupOnExit = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultLayoutsLocation.collect {
                    v ->
                _state.update { it.copy(defaultLayoutsLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultImportLocation.collect {
                    v ->
                _state.update { it.copy(defaultImportLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.catalogScansLocation.collect { v ->
                _state.update { it.copy(catalogScansLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.compsDownloadsLocation.collect { v ->
                _state.update { it.copy(compsDownloadsLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultExportLocation.collect {
                    v ->
                _state.update { it.copy(defaultExportLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.referenceDataLocation.collect {
                    v ->
                _state.update { it.copy(referenceDataLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.pluginsLocation.collect {
                    v ->
                _state.update { it.copy(pluginsLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultDatabaseLocation.collect {
                    v ->
                _state.update { it.copy(defaultDatabaseLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.textEditorPath.collect {
                    v ->
                _state.update { it.copy(textEditorPath = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.templatesLocation.collect {
                    v ->
                _state.update { it.copy(templatesLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.editorDocumentsLocation.collect {
                    v ->
                _state.update { it.copy(editorDocumentsLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.albumEasyOutputLocation.collect {
                    v ->
                _state.update { it.copy(albumEasyOutputLocation = v) }
            }
        }
        viewModelScope.launch(dispatcher) { settingsRepository.showTagsAsTab.collect { v -> _state.update { it.copy(showTagsAsTab = v) } } }
        viewModelScope.launch(dispatcher) {
            settingsRepository.showCatalogsAsTab.collect {
                    v ->
                _state.update { it.copy(showCatalogsAsTab = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.albumEasyCustomFonts.collect { v ->
                _state.update { it.copy(albumEasyCustomFonts = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.apiServerEnabled.collect { v ->
                _state.update { it.copy(apiServerEnabled = v) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.apiServerPort.collect { v ->
                _state.update { it.copy(apiServerPort = v) }
            }
        }
        if (apiServer != null) {
            viewModelScope.launch(dispatcher) {
                apiServer.status.collect { s ->
                    _state.update { it.copy(apiServerStatus = s) }
                }
            }
            viewModelScope.launch(dispatcher) {
                apiServer.boundPort.collect { p ->
                    _state.update { it.copy(apiServerBoundPort = p) }
                }
            }
            viewModelScope.launch(dispatcher) {
                apiServer.lastError.collect { err ->
                    _state.update { it.copy(apiServerLastError = err) }
                }
            }
            if (settingsRepository.apiServerEnabled.value && apiServer.status.value == org.edranor.omnix.feature.api.ApiServerStatus.STOPPED) {
                apiServer.start(settingsRepository.apiServerPort.value)
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.navigationShortcutsMode.collect { m ->
                _state.update { it.copy(navigationShortcutsMode = m) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.syncDesktopAddress.collect { addr ->
                _state.update { it.copy(syncDesktopAddress = addr) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.syncMobileKey.collect { key ->
                _state.update { it.copy(syncMobileKey = key) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.largeReportWarningEnabled.collect { enabled ->
                _state.update { it.copy(largeReportWarningEnabled = enabled) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.largeReportThreshold.collect { threshold ->
                _state.update { it.copy(largeReportThreshold = threshold) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.defaultReportTheme.collect { themeId ->
                _state.update { it.copy(defaultReportTheme = themeId) }
            }
        }
        viewModelScope.launch(dispatcher) {
            settingsRepository.overrideReportTemplateTheme.collect { override ->
                _state.update { it.copy(overrideReportTemplateTheme = override) }
            }
        }
        viewModelScope.launch(dispatcher) {
            val themes = reportPresentationManager.getAvailableThemes()
            val dirPath = reportPresentationManager.getThemesDirectoryPath()
            _state.update { it.copy(availableReportThemes = themes, themesDirectoryPath = dirPath) }
        }
        val initialDefaultVisionProvider =
            settingsRepository.getSetting(BaselineExtractorRequest.SETTING_DEFAULT_VISION_PROVIDER).trim()
        val initialGeminiKey = settingsRepository.getSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY)
        val initialOpenCodeKey = settingsRepository.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY)
        val initialNumistaKey = settingsRepository.getSetting("numista_api_key")
        val initialGeminiModel =
            settingsRepository
                .getSetting(BaselineExtractorRequest.SETTING_GEMINI_VISION_MODEL, BaselineExtractorRequest.DEFAULT_GEMINI_MODEL)
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_GEMINI_MODEL }
        val initialOllamaModel =
            settingsRepository
                .getSetting(BaselineExtractorRequest.SETTING_OLLAMA_VISION_MODEL, BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL)
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL }
        val initialOllamaUrl =
            settingsRepository
                .getSetting(BaselineExtractorRequest.SETTING_OLLAMA_URL, BaselineExtractorRequest.DEFAULT_OLLAMA_URL)
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }
        val initialOpenCodeModel =
            settingsRepository
                .getSetting(BaselineExtractorRequest.SETTING_OPENCODE_VISION_MODEL, BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL)
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL }
        val initialOpenCodeUrl =
            settingsRepository
                .getSetting(BaselineExtractorRequest.SETTING_OPENCODE_URL, BaselineExtractorRequest.DEFAULT_OPENCODE_URL)
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }
        _state.update {
            it.copy(
                defaultVisionProvider = initialDefaultVisionProvider,
                geminiApiKey = initialGeminiKey,
                geminiVisionModel = initialGeminiModel,
                ollamaVisionModel = initialOllamaModel,
                ollamaUrl = initialOllamaUrl,
                opencodeApiKey = initialOpenCodeKey,
                opencodeVisionModel = initialOpenCodeModel,
                opencodeUrl = initialOpenCodeUrl,
                numistaApiKey = initialNumistaKey,
            )
        }
    }

    /**
     * Dispatches settings update intents to persistence repositories or starts formatting rules reapplication.
     *
     * @param intent The [Intent] to process.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.UpdateFontScaleMultiplier -> settingsRepository.updateFontScaleMultiplier(intent.scale)
            is Intent.UpdateDefaultCurrency -> {
                settingsRepository.updateDefaultCurrency(intent.currency)
                val effectiveCode = intent.currency.trim().ifEmpty { getDefaultSystemCurrency() }
                viewModelScope.launch(dispatcher) {
                    repository.setBaseCurrency(effectiveCode)
                }
            }
            is Intent.UpdateExchangeRatesPrimaryUrl -> settingsRepository.updateExchangeRatesPrimaryUrl(intent.url)
            is Intent.UpdateExchangeRatesSecondaryUrl -> settingsRepository.updateExchangeRatesSecondaryUrl(intent.url)
            is Intent.UpdateExchangeRatesCustomScript -> settingsRepository.updateExchangeRatesCustomScript(intent.script)
            is Intent.ResetExchangeRatesSettings -> settingsRepository.resetExchangeRatesSettings()
            is Intent.TestExchangeRatesScript -> testExchangeRatesScript()
            is Intent.ClearRatesScriptTestResult -> _state.update { it.copy(ratesScriptTestResult = null, ratesScriptTestError = null) }
            is Intent.UpdateDefaultBackupLocation -> settingsRepository.updateDefaultBackupLocation(intent.path)
            is Intent.UpdateBackupOnExit -> settingsRepository.updateBackupOnExit(intent.enabled)
            is Intent.UpdateDefaultLayoutsLocation -> settingsRepository.updateDefaultLayoutsLocation(intent.path)
            is Intent.UpdateDefaultImportLocation -> settingsRepository.updateDefaultImportLocation(intent.path)
            is Intent.UpdateCatalogScansLocation -> settingsRepository.updateCatalogScansLocation(intent.path)
            is Intent.UpdateCompsDownloadsLocation -> settingsRepository.updateCompsDownloadsLocation(intent.path)
            is Intent.UpdateDefaultExportLocation -> settingsRepository.updateDefaultExportLocation(intent.path)
            is Intent.UpdateReferenceDataLocation -> settingsRepository.updateReferenceDataLocation(intent.path)
            is Intent.UpdatePluginsLocation -> settingsRepository.updatePluginsLocation(intent.path)
            is Intent.UpdateDefaultDatabaseLocation -> settingsRepository.updateDefaultDatabaseLocation(intent.path)
            is Intent.UpdateTextEditorPath -> settingsRepository.updateTextEditorPath(intent.path)
            is Intent.UpdateTemplatesLocation -> settingsRepository.updateTemplatesLocation(intent.path)
            is Intent.UpdateEditorDocumentsLocation -> settingsRepository.updateEditorDocumentsLocation(intent.path)
            is Intent.UpdateAlbumEasyOutputLocation -> settingsRepository.updateAlbumEasyOutputLocation(intent.path)
            is Intent.UpdateNavigationShortcutsMode -> settingsRepository.updateNavigationShortcutsMode(intent.mode)
            is Intent.UpdateLargeReportWarningEnabled -> settingsRepository.updateLargeReportWarningEnabled(intent.enabled)
            is Intent.UpdateLargeReportThreshold -> settingsRepository.updateLargeReportThreshold(intent.threshold)
            is Intent.UpdateDefaultReportTheme -> settingsRepository.updateDefaultReportTheme(intent.themeId)
            is Intent.UpdateOverrideReportTemplateTheme -> settingsRepository.updateOverrideReportTemplateTheme(intent.override)
            is Intent.OpenThemesFolder -> {
                val path = _state.value.themesDirectoryPath
                if (path.isNotBlank()) {
                    externalToolsLauncher.launchTextEditor("", path)
                }
            }
            is Intent.CreateSampleTheme -> {
                viewModelScope.launch(dispatcher) {
                    reportPresentationManager.createSampleThemeIfEmpty()
                    val themes = reportPresentationManager.getAvailableThemes()
                    _state.update { it.copy(availableReportThemes = themes) }
                }
            }
            is Intent.AddAlbumEasyCustomFont -> {
                val current = _state.value.albumEasyCustomFonts
                val updated = current.filterNot { it.alias.equals(intent.font.alias, ignoreCase = true) } + intent.font
                settingsRepository.updateAlbumEasyCustomFonts(updated)
            }
            is Intent.UpdateAlbumEasyCustomFont -> {
                val current = _state.value.albumEasyCustomFonts
                val updated = current.filterNot { it.alias.equals(intent.oldAlias, ignoreCase = true) } + intent.font
                settingsRepository.updateAlbumEasyCustomFonts(updated)
            }
            is Intent.DeleteAlbumEasyCustomFont -> {
                val current = _state.value.albumEasyCustomFonts
                val updated = current.filterNot { it.alias.equals(intent.alias, ignoreCase = true) }
                settingsRepository.updateAlbumEasyCustomFonts(updated)
            }
            is Intent.UpdateShowTagsAsTab -> settingsRepository.updateShowTagsAsTab(intent.show)
            is Intent.UpdateShowCatalogsAsTab -> settingsRepository.updateShowCatalogsAsTab(intent.show)
            is Intent.UpdateSyncDesktopAddress -> settingsRepository.updateSyncDesktopAddress(intent.address)
            is Intent.UpdateSyncMobileKey -> settingsRepository.updateSyncMobileKey(intent.key)
            is Intent.GenerateSyncMobileKey -> {
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                val randomKey = (1..8).map { chars.random() }.joinToString("")
                settingsRepository.updateSyncMobileKey(randomKey)
            }
            is Intent.UpdateDefaultVisionProvider -> {
                val normalized = intent.providerId.trim().lowercase()
                settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_DEFAULT_VISION_PROVIDER, normalized)
                _state.update { it.copy(defaultVisionProvider = normalized) }
            }
            is Intent.UpdateGeminiApiKey -> {
                settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY, intent.key)
                _state.update { it.copy(geminiApiKey = intent.key) }
            }
            is Intent.UpdateOpenCodeApiKey -> {
                settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY, intent.key)
                _state.update { it.copy(opencodeApiKey = intent.key) }
            }
            is Intent.UpdateAiVisionSettings -> updateAiVisionSettings(intent)
            is Intent.UpdateNumistaApiKey -> {
                settingsRepository.upsertSetting("numista_api_key", intent.key)
                _state.update { it.copy(numistaApiKey = intent.key) }
            }
            is Intent.UpdateApiServerEnabled,
            is Intent.UpdateApiServerPort,
            is Intent.RestartApiServer,
            -> handleApiServerIntent(intent)
            is Intent.DismissMigrationCompleteDialog -> updateState(Action.SetShowMigrationCompleteDialog(false))
            is Intent.ReapplyFormattingRules -> reapplyFormattingRules()
        }
    }

    private fun updateAiVisionSettings(intent: Intent.UpdateAiVisionSettings) {
        val resolvedGemini = intent.geminiModel.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_GEMINI_MODEL }
        val resolvedOllama = intent.ollamaModel.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL }
        val resolvedOllamaUrl = intent.ollamaUrl.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }
        val resolvedOpenCode = intent.opencodeModel.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL }
        val resolvedOpenCodeUrl = intent.opencodeUrl.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }
        settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_GEMINI_VISION_MODEL, resolvedGemini)
        settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_OLLAMA_VISION_MODEL, resolvedOllama)
        settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_OLLAMA_URL, resolvedOllamaUrl)
        settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_VISION_MODEL, resolvedOpenCode)
        settingsRepository.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_URL, resolvedOpenCodeUrl)
        _state.update {
            it.copy(
                geminiVisionModel = resolvedGemini,
                ollamaVisionModel = resolvedOllama,
                ollamaUrl = resolvedOllamaUrl,
                opencodeVisionModel = resolvedOpenCode,
                opencodeUrl = resolvedOpenCodeUrl,
            )
        }
    }

    private fun handleApiServerIntent(intent: Intent) {
        when (intent) {
            is Intent.UpdateApiServerEnabled -> {
                settingsRepository.updateApiServerEnabled(intent.enabled)
                if (intent.enabled) {
                    apiServer?.start(settingsRepository.apiServerPort.value)
                } else {
                    apiServer?.stop()
                }
            }
            is Intent.UpdateApiServerPort -> {
                settingsRepository.updateApiServerPort(intent.port)
                if (settingsRepository.apiServerEnabled.value) {
                    apiServer?.restart(intent.port)
                }
            }
            is Intent.RestartApiServer -> {
                if (settingsRepository.apiServerEnabled.value) {
                    apiServer?.restart(settingsRepository.apiServerPort.value)
                }
            }
            else -> Unit
        }
    }

    private fun reduce(
        state: SettingsViewState,
        action: Action,
    ): SettingsViewState {
        return when (action) {
            is Action.SetMigrationState -> state.copy(isMigrating = action.isMigrating, migrationProgress = action.progress)
            is Action.SetShowMigrationCompleteDialog -> state.copy(showMigrationCompleteDialog = action.show)
        }
    }

    private fun updateState(action: Action) {
        _state.update { reduce(it, action) }
    }

    private fun testExchangeRatesScript() {
        if (exchangeRateService == null) return
        viewModelScope.launch(dispatcher) {
            _state.update { it.copy(isTestingRatesScript = true, ratesScriptTestResult = null, ratesScriptTestError = null) }
            try {
                val effectiveCode = _state.value.defaultCurrency.trim().ifEmpty { getDefaultSystemCurrency() }
                val url = _state.value.exchangeRatesPrimaryUrl
                val script =
                    _state.value.exchangeRatesCustomScript.ifBlank {
                        org.edranor.omnix.feature.referencedata.data.DefaultExchangeRateScript.loadDefaultScript()
                    }
                val res = exchangeRateService.testScript(url, effectiveCode, script)
                if (res.isSuccess) {
                    val map = res.getOrThrow()
                    val sample = map.entries.take(8).joinToString(", ") { "${it.key}: ${it.value}" }
                    _state.update {
                        it.copy(
                            isTestingRatesScript = false,
                            ratesScriptTestResult = "Extracted ${map.size} exchange rates against $effectiveCode.\n\nSample:\n$sample",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            isTestingRatesScript = false,
                            ratesScriptTestError = res.exceptionOrNull()?.message ?: "Unknown test error",
                        )
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isTestingRatesScript = false,
                        ratesScriptTestError = e.message ?: "Unknown test error",
                    )
                }
            }
        }
    }

    private fun reapplyFormattingRules() {
        viewModelScope.launch(dispatcher) {
            updateState(Action.SetMigrationState(isMigrating = true, progress = 0f))
            try {
                val rules = rulesManager.getRules()
                repository.reapplyFormattingRules(rules)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("SettingsViewModel", "Failed to reapply formatting rules: ${e.message}", e)
            } finally {
                updateState(Action.SetMigrationState(isMigrating = false, progress = 1f))
                updateState(Action.SetShowMigrationCompleteDialog(true))
            }
        }
    }
}
