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

package org.edranor.omnix.data.repository

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont

typealias SettingsRepository = org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Repository implementation for managing local, device-specific settings that should NOT travel with
 * the database. This includes properties like window size, default paths (backup, transfer),
 * and local font scales.
 *
 * Contrast with [DatabaseSettingsRepository] which holds data-driven settings.
 */
@Suppress("TooManyFunctions", "ktlint:standard:property-naming")
class SettingsRepositoryImpl(private val settings: Settings) : SettingsRepository {
    private val _fontScaleMultiplier = MutableStateFlow(getSetting("font_scale_multiplier", "1.0").toFloatOrNull() ?: 1.0f)
    override val fontScaleMultiplier: StateFlow<Float> = _fontScaleMultiplier.asStateFlow()

    private val _defaultCurrency = MutableStateFlow(getSetting("default_currency", ""))
    override val defaultCurrency: StateFlow<String> = _defaultCurrency.asStateFlow()

    override fun updateDefaultCurrency(currency: String) {
        val clean = currency.trim().uppercase()
        upsertSetting("default_currency", clean)
        _defaultCurrency.value = clean
    }

    private val _exchangeRatesPrimaryUrl =
        MutableStateFlow(getSetting("exchange_rates_primary_url", SettingsRepository.DEFAULT_EXCHANGE_RATES_PRIMARY_URL))
    override val exchangeRatesPrimaryUrl: StateFlow<String> = _exchangeRatesPrimaryUrl.asStateFlow()

    override fun updateExchangeRatesPrimaryUrl(url: String) {
        val clean = url.trim()
        upsertSetting("exchange_rates_primary_url", clean)
        _exchangeRatesPrimaryUrl.value = clean
    }

    private val _exchangeRatesSecondaryUrl =
        MutableStateFlow(getSetting("exchange_rates_secondary_url", SettingsRepository.DEFAULT_EXCHANGE_RATES_SECONDARY_URL))
    override val exchangeRatesSecondaryUrl: StateFlow<String> = _exchangeRatesSecondaryUrl.asStateFlow()

    override fun updateExchangeRatesSecondaryUrl(url: String) {
        val clean = url.trim()
        upsertSetting("exchange_rates_secondary_url", clean)
        _exchangeRatesSecondaryUrl.value = clean
    }

    private val _exchangeRatesCustomScript =
        MutableStateFlow(getSetting("exchange_rates_custom_script", ""))
    override val exchangeRatesCustomScript: StateFlow<String> = _exchangeRatesCustomScript.asStateFlow()

    override fun updateExchangeRatesCustomScript(script: String) {
        val clean = script.trim()
        upsertSetting("exchange_rates_custom_script", clean)
        _exchangeRatesCustomScript.value = clean
    }

    override fun resetExchangeRatesSettings() {
        updateExchangeRatesPrimaryUrl(SettingsRepository.DEFAULT_EXCHANGE_RATES_PRIMARY_URL)
        updateExchangeRatesSecondaryUrl(SettingsRepository.DEFAULT_EXCHANGE_RATES_SECONDARY_URL)
        updateExchangeRatesCustomScript("")
    }

    private val _spotMetalRatesUrl =
        MutableStateFlow(getSetting("spot_metal_rates_url", SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL))
    override val spotMetalRatesUrl: StateFlow<String> = _spotMetalRatesUrl.asStateFlow()

    override fun updateSpotMetalRatesUrl(url: String) {
        val clean = url.trim()
        upsertSetting("spot_metal_rates_url", clean)
        _spotMetalRatesUrl.value = clean
    }

    override fun resetSpotMetalRatesUrl() {
        updateSpotMetalRatesUrl(SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL)
    }

    private val _activeDatabaseName = MutableStateFlow(getSetting("active_database_name", "omnix.db"))
    override val activeDatabaseName: StateFlow<String> = _activeDatabaseName.asStateFlow()

    private fun getDbKey(suffix: String): String = "${_activeDatabaseName.value}.$suffix"

    private val _replacementValueMultiplier =
        MutableStateFlow(
            getSetting(
                org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_MULTIPLIER,
                SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER.toString(),
            ).toDoubleOrNull()?.takeIf { it >= 0.0 }
                ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
        )
    override val replacementValueMultiplier: StateFlow<Double> = _replacementValueMultiplier.asStateFlow()

    override fun updateReplacementValueMultiplier(multiplier: Double) {
        val safe = multiplier.coerceAtLeast(0.0)
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_MULTIPLIER,
            safe.toString(),
        )
        _replacementValueMultiplier.value = safe
    }

    private val _replacementValueFloor =
        MutableStateFlow(
            getSetting(
                org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_FLOOR,
                SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR.toString(),
            ).toDoubleOrNull()?.takeIf { it >= 0.0 }
                ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
        )
    override val replacementValueFloor: StateFlow<Double> = _replacementValueFloor.asStateFlow()

    override fun updateReplacementValueFloor(floor: Double) {
        val safe = floor.coerceAtLeast(0.0)
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_FLOOR,
            safe.toString(),
        )
        _replacementValueFloor.value = safe
    }

    private val _replacementUseCatalogBaseline =
        MutableStateFlow(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseBoolean(
                getSetting(
                    org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_USE_CATALOG_BASELINE,
                    SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE.toString(),
                ),
            ) ?: SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        )
    override val replacementUseCatalogBaseline: StateFlow<Boolean> = _replacementUseCatalogBaseline.asStateFlow()

    override fun updateReplacementUseCatalogBaseline(enabled: Boolean) {
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_USE_CATALOG_BASELINE,
            enabled.toString(),
        )
        _replacementUseCatalogBaseline.value = enabled
    }

    private val _replacementCatalogPercent =
        MutableStateFlow(
            getSetting(
                org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_CATALOG_PERCENT,
                SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT.toString(),
            ).toDoubleOrNull()?.takeIf { it >= 0.0 }
                ?: SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
        )
    override val replacementCatalogPercent: StateFlow<Double> = _replacementCatalogPercent.asStateFlow()

    override fun updateReplacementCatalogPercent(percent: Double) {
        val safe = percent.coerceAtLeast(0.0)
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_CATALOG_PERCENT,
            safe.toString(),
        )
        _replacementCatalogPercent.value = safe
    }

    private val _replacementApplyFloorToCatalogBaseline =
        MutableStateFlow(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseBoolean(
                getSetting(
                    org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_APPLY_FLOOR_TO_CATALOG,
                    SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG.toString(),
                ),
            ) ?: SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
        )
    override val replacementApplyFloorToCatalogBaseline: StateFlow<Boolean> =
        _replacementApplyFloorToCatalogBaseline.asStateFlow()

    override fun updateReplacementApplyFloorToCatalogBaseline(enabled: Boolean) {
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_APPLY_FLOOR_TO_CATALOG,
            enabled.toString(),
        )
        _replacementApplyFloorToCatalogBaseline.value = enabled
    }

    private val _valuationRoundingStep =
        MutableStateFlow(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parsePositiveDouble(
                getSetting(
                    org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_ROUNDING_STEP,
                    SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP.toString(),
                ),
            ) ?: SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
        )
    override val valuationRoundingStep: StateFlow<Double> = _valuationRoundingStep.asStateFlow()

    override fun updateValuationRoundingStep(step: Double) {
        val safe = if (step > 0.0) step else SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_ROUNDING_STEP,
            safe.toString(),
        )
        _valuationRoundingStep.value = safe
    }

    private val _keyItemThreshold =
        MutableStateFlow(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
                getSetting(
                    org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_KEY_ITEM_THRESHOLD,
                    SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD.toString(),
                ),
            ) ?: SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
        )
    override val keyItemThreshold: StateFlow<Double> = _keyItemThreshold.asStateFlow()

    override fun updateKeyItemThreshold(threshold: Double) {
        val safe = threshold.coerceAtLeast(0.0)
        upsertSetting(
            org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.KEY_KEY_ITEM_THRESHOLD,
            safe.toString(),
        )
        _keyItemThreshold.value = safe
    }

    override fun resetReplacementValueDefaults() {
        updateReplacementValueMultiplier(SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER)
        updateReplacementValueFloor(SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR)
        updateReplacementUseCatalogBaseline(SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE)
        updateReplacementCatalogPercent(SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT)
        updateReplacementApplyFloorToCatalogBaseline(SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG)
        updateValuationRoundingStep(SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP)
        updateKeyItemThreshold(SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD)
    }

    override fun updateActiveDatabaseName(name: String) {
        upsertSetting("active_database_name", name)
        _activeDatabaseName.value = name
        _lastSelectedPageSetId.value = getSetting(getDbKey("last_selected_page_set_id"), "")
        _lastSelectedPageId.value = getSetting(getDbKey("last_selected_page_id"), "")
        _lastActiveCategoryId.value = getSetting(getDbKey("last_active_category_id"), "")
        _lastSearchQuery.value = getSetting(getDbKey("last_search_query"), "")
        _lastSortQuery.value = getSetting(getDbKey("last_sort_query"), "")
        _lastSelectedCountryId.value = getSetting(getDbKey("last_selected_country_id"), "")
        _lastSelectedCountryGroupId.value = getSetting(getDbKey("last_selected_country_group_id"), "")
        _lastSelectedSectionId.value = getSetting(getDbKey("last_selected_section_id"), "")
        _lastCatalogSidebarMode.value = getSetting(getDbKey("last_catalog_sidebar_mode"), "")
        _lastSelectedThemeId.value = getSetting(getDbKey("last_selected_theme_id"), "")
        _lastSelectedCollectibleSetId.value = getSetting(getDbKey("last_selected_collectible_set_id"), "")
        _lastSelectedCatalogSetId.value = getSetting(getDbKey("last_selected_catalog_set_id"), "")
    }

    override fun updateFontScaleMultiplier(scale: Float) {
        upsertSetting("font_scale_multiplier", scale.toString())
        _fontScaleMultiplier.value = scale
    }

    private val _defaultBackupLocation = MutableStateFlow(getSetting("default_backup_location", ""))
    override val defaultBackupLocation: StateFlow<String> = _defaultBackupLocation.asStateFlow()

    override fun updateDefaultBackupLocation(path: String) {
        upsertSetting("default_backup_location", path)
        _defaultBackupLocation.value = path
    }

    private val _backupOnExit = MutableStateFlow(getSetting("backup_on_exit", "false").toBoolean())
    override val backupOnExit: StateFlow<Boolean> = _backupOnExit.asStateFlow()

    override fun updateBackupOnExit(enabled: Boolean) {
        upsertSetting("backup_on_exit", enabled.toString())
        _backupOnExit.value = enabled
    }

    private val _defaultLayoutsLocation = MutableStateFlow(getSetting("default_layouts_location", ""))
    override val defaultLayoutsLocation: StateFlow<String> = _defaultLayoutsLocation.asStateFlow()

    override fun updateDefaultLayoutsLocation(path: String) {
        upsertSetting("default_layouts_location", path)
        _defaultLayoutsLocation.value = path
    }

    private val _defaultImportLocation = MutableStateFlow(getSetting("default_import_location", ""))
    override val defaultImportLocation: StateFlow<String> = _defaultImportLocation.asStateFlow()

    override fun updateDefaultImportLocation(path: String) {
        upsertSetting("default_import_location", path)
        _defaultImportLocation.value = path
    }

    private val _catalogScansLocation = MutableStateFlow(getSetting("catalog_scans_location", ""))
    override val catalogScansLocation: StateFlow<String> = _catalogScansLocation.asStateFlow()

    override fun updateCatalogScansLocation(path: String) {
        upsertSetting("catalog_scans_location", path)
        _catalogScansLocation.value = path
    }

    private val _compsDownloadsLocation = MutableStateFlow(getSetting("comps_downloads_location", ""))
    override val compsDownloadsLocation: StateFlow<String> = _compsDownloadsLocation.asStateFlow()

    override fun updateCompsDownloadsLocation(path: String) {
        upsertSetting("comps_downloads_location", path)
        _compsDownloadsLocation.value = path
    }

    private val _defaultExportLocation = MutableStateFlow(getSetting("default_export_location", ""))
    override val defaultExportLocation: StateFlow<String> = _defaultExportLocation.asStateFlow()

    override fun updateDefaultExportLocation(path: String) {
        upsertSetting("default_export_location", path)
        _defaultExportLocation.value = path
    }

    private val _defaultAcquisitionLocation =
        MutableStateFlow(getSetting("default_acquisition_location", SettingsRepository.DEFAULT_ACQUISITION_LOCATION))
    override val defaultAcquisitionLocation: StateFlow<String> = _defaultAcquisitionLocation.asStateFlow()

    override fun updateDefaultAcquisitionLocation(locationName: String) {
        val clean = locationName.trim().ifEmpty { SettingsRepository.DEFAULT_ACQUISITION_LOCATION }
        upsertSetting("default_acquisition_location", clean)
        _defaultAcquisitionLocation.value = clean
    }

    private val _referenceDataLocation = MutableStateFlow(getSetting("reference_data_location", ""))
    override val referenceDataLocation: StateFlow<String> = _referenceDataLocation.asStateFlow()

    override fun updateReferenceDataLocation(path: String) {
        upsertSetting("reference_data_location", path)
        _referenceDataLocation.value = path
    }

    private val _pluginsLocation = MutableStateFlow(getSetting("plugins_location", ""))
    override val pluginsLocation: StateFlow<String> = _pluginsLocation.asStateFlow()

    override fun updatePluginsLocation(path: String) {
        upsertSetting("plugins_location", path)
        _pluginsLocation.value = path
    }

    private val _editorDocumentsLocation = MutableStateFlow(getSetting("editor_documents_location", ""))
    override val editorDocumentsLocation: StateFlow<String> = _editorDocumentsLocation.asStateFlow()

    override fun updateEditorDocumentsLocation(path: String) {
        upsertSetting("editor_documents_location", path)
        _editorDocumentsLocation.value = path
    }

    private val _defaultDatabaseLocation = MutableStateFlow(getSetting("database_workspace_dir", ""))
    override val defaultDatabaseLocation: StateFlow<String> = _defaultDatabaseLocation.asStateFlow()

    override fun updateDefaultDatabaseLocation(path: String) {
        upsertSetting("database_workspace_dir", path)
        _defaultDatabaseLocation.value = path
    }

    private val _lastSelectedPageSetId = MutableStateFlow(getSetting(getDbKey("last_selected_page_set_id"), ""))
    override val lastSelectedPageSetId: StateFlow<String> = _lastSelectedPageSetId.asStateFlow()

    override fun updateLastSelectedPageSetId(id: String) {
        upsertSetting(getDbKey("last_selected_page_set_id"), id)
        _lastSelectedPageSetId.value = id
    }

    private val _lastSelectedPageId = MutableStateFlow(getSetting(getDbKey("last_selected_page_id"), ""))
    override val lastSelectedPageId: StateFlow<String> = _lastSelectedPageId.asStateFlow()

    override fun updateLastSelectedPageId(id: String) {
        upsertSetting(getDbKey("last_selected_page_id"), id)
        _lastSelectedPageId.value = id
    }

    private val _textEditorPath = MutableStateFlow(getSetting("text_editor_path", ""))
    override val textEditorPath: StateFlow<String> = _textEditorPath.asStateFlow()

    override fun updateTextEditorPath(path: String) {
        upsertSetting("text_editor_path", path)
        _textEditorPath.value = path
    }

    private val _templatesLocation = MutableStateFlow(getSetting("templates_location", ""))
    override val templatesLocation: StateFlow<String> = _templatesLocation.asStateFlow()

    override fun updateTemplatesLocation(path: String) {
        upsertSetting("templates_location", path)
        _templatesLocation.value = path
    }

    private val _albumEasyOutputLocation = MutableStateFlow(getSetting("albumeasy_output_location", ""))
    override val albumEasyOutputLocation: StateFlow<String> = _albumEasyOutputLocation.asStateFlow()

    override fun updateAlbumEasyOutputLocation(path: String) {
        upsertSetting("albumeasy_output_location", path)
        _albumEasyOutputLocation.value = path
    }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private fun parseCustomFonts(raw: String): List<AlbumEasyCustomFont> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return try {
            json.decodeFromString<List<AlbumEasyCustomFont>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val _albumEasyCustomFonts =
        MutableStateFlow(parseCustomFonts(getSetting("albumeasy_custom_fonts", "[]")))
    override val albumEasyCustomFonts: StateFlow<List<AlbumEasyCustomFont>> = _albumEasyCustomFonts.asStateFlow()

    override fun updateAlbumEasyCustomFonts(fonts: List<AlbumEasyCustomFont>) {
        val serialized = json.encodeToString(fonts)
        upsertSetting("albumeasy_custom_fonts", serialized)
        _albumEasyCustomFonts.value = fonts
    }

    private val _showTagsAsTab = MutableStateFlow(getSetting("show_tags_as_tab", "true").toBooleanStrictOrNull() ?: true)
    override val showTagsAsTab: StateFlow<Boolean> = _showTagsAsTab.asStateFlow()

    override fun updateShowTagsAsTab(show: Boolean) {
        upsertSetting("show_tags_as_tab", show.toString())
        _showTagsAsTab.value = show
    }

    private val _showCatalogsAsTab = MutableStateFlow(getSetting("show_catalogs_as_tab", "true").toBooleanStrictOrNull() ?: true)
    override val showCatalogsAsTab: StateFlow<Boolean> = _showCatalogsAsTab.asStateFlow()

    override fun updateShowCatalogsAsTab(show: Boolean) {
        upsertSetting("show_catalogs_as_tab", show.toString())
        _showCatalogsAsTab.value = show
    }

    private val _lastActiveCategoryId = MutableStateFlow(getSetting(getDbKey("last_active_category_id"), ""))
    override val lastActiveCategoryId: StateFlow<String> = _lastActiveCategoryId.asStateFlow()

    override fun updateLastActiveCategoryId(id: String) {
        upsertSetting(getDbKey("last_active_category_id"), id)
        _lastActiveCategoryId.value = id
    }

    private val _lastSearchQuery = MutableStateFlow(getSetting(getDbKey("last_search_query"), ""))
    override val lastSearchQuery: StateFlow<String> = _lastSearchQuery.asStateFlow()

    override fun updateLastSearchQuery(query: String) {
        upsertSetting(getDbKey("last_search_query"), query)
        _lastSearchQuery.value = query
    }

    private val _lastSortQuery = MutableStateFlow(getSetting(getDbKey("last_sort_query"), ""))
    override val lastSortQuery: StateFlow<String> = _lastSortQuery.asStateFlow()

    override fun updateLastSortQuery(query: String) {
        upsertSetting(getDbKey("last_sort_query"), query)
        _lastSortQuery.value = query
    }

    override val keys: Set<String> get() = settings.keys

    override fun getSetting(
        key: String,
        defaultValue: String,
    ): String {
        return settings.getString(key, defaultValue)
    }

    override fun removeSetting(key: String) {
        settings.remove(key)
    }

    override fun upsertSetting(
        key: String,
        value: String,
    ) {
        settings.putString(key, value)
    }

    private val _apiServerEnabled = MutableStateFlow(getSetting("api_server_enabled", "true").toBooleanStrictOrNull() ?: true)
    override val apiServerEnabled: StateFlow<Boolean> = _apiServerEnabled.asStateFlow()

    private val _apiServerPort = MutableStateFlow(getSetting("api_server_port", "8765").toIntOrNull() ?: 8765)
    override val apiServerPort: StateFlow<Int> = _apiServerPort.asStateFlow()

    override fun updateApiServerEnabled(enabled: Boolean) {
        upsertSetting("api_server_enabled", enabled.toString())
        _apiServerEnabled.value = enabled
    }

    override fun updateApiServerPort(port: Int) {
        upsertSetting("api_server_port", port.toString())
        _apiServerPort.value = port
    }

    private val _catalogSidebarVisible = MutableStateFlow(getSetting("catalog_sidebar_visible", "true").toBooleanStrictOrNull() ?: true)
    override val catalogSidebarVisible: StateFlow<Boolean> = _catalogSidebarVisible.asStateFlow()

    override fun updateCatalogSidebarVisible(visible: Boolean) {
        upsertSetting("catalog_sidebar_visible", visible.toString())
        _catalogSidebarVisible.value = visible
    }

    private val _catalogSelectionBarVisible =
        MutableStateFlow(getSetting("catalog_selection_bar_visible", "true").toBooleanStrictOrNull() ?: true)
    override val catalogSelectionBarVisible: StateFlow<Boolean> = _catalogSelectionBarVisible.asStateFlow()

    override fun updateCatalogSelectionBarVisible(visible: Boolean) {
        upsertSetting("catalog_selection_bar_visible", visible.toString())
        _catalogSelectionBarVisible.value = visible
    }

    private val _inventorySidebarVisible = MutableStateFlow(getSetting("inventory_sidebar_visible", "true").toBooleanStrictOrNull() ?: true)
    override val inventorySidebarVisible: StateFlow<Boolean> = _inventorySidebarVisible.asStateFlow()

    override fun updateInventorySidebarVisible(visible: Boolean) {
        upsertSetting("inventory_sidebar_visible", visible.toString())
        _inventorySidebarVisible.value = visible
    }

    private val _lastSelectedCountryId = MutableStateFlow(getSetting(getDbKey("last_selected_country_id"), ""))
    override val lastSelectedCountryId: StateFlow<String> = _lastSelectedCountryId.asStateFlow()

    override fun updateLastSelectedCountryId(id: String) {
        upsertSetting(getDbKey("last_selected_country_id"), id)
        _lastSelectedCountryId.value = id
    }

    private val _lastSelectedCountryGroupId = MutableStateFlow(getSetting(getDbKey("last_selected_country_group_id"), ""))
    override val lastSelectedCountryGroupId: StateFlow<String> = _lastSelectedCountryGroupId.asStateFlow()

    override fun updateLastSelectedCountryGroupId(id: String) {
        upsertSetting(getDbKey("last_selected_country_group_id"), id)
        _lastSelectedCountryGroupId.value = id
    }

    private val _lastSelectedSectionId = MutableStateFlow(getSetting(getDbKey("last_selected_section_id"), ""))
    override val lastSelectedSectionId: StateFlow<String> = _lastSelectedSectionId.asStateFlow()

    override fun updateLastSelectedSectionId(id: String) {
        upsertSetting(getDbKey("last_selected_section_id"), id)
        _lastSelectedSectionId.value = id
    }

    private val _lastCatalogSidebarMode = MutableStateFlow(getSetting(getDbKey("last_catalog_sidebar_mode"), ""))
    override val lastCatalogSidebarMode: StateFlow<String> = _lastCatalogSidebarMode.asStateFlow()

    override fun updateLastCatalogSidebarMode(mode: String) {
        upsertSetting(getDbKey("last_catalog_sidebar_mode"), mode)
        _lastCatalogSidebarMode.value = mode
    }

    private val _lastSelectedThemeId = MutableStateFlow(getSetting(getDbKey("last_selected_theme_id"), ""))
    override val lastSelectedThemeId: StateFlow<String> = _lastSelectedThemeId.asStateFlow()

    override fun updateLastSelectedThemeId(id: String) {
        upsertSetting(getDbKey("last_selected_theme_id"), id)
        _lastSelectedThemeId.value = id
    }

    private val _lastSelectedCollectibleSetId =
        MutableStateFlow(getSetting(getDbKey("last_selected_collectible_set_id"), ""))
    override val lastSelectedCollectibleSetId: StateFlow<String> = _lastSelectedCollectibleSetId.asStateFlow()

    override fun updateLastSelectedCollectibleSetId(id: String) {
        upsertSetting(getDbKey("last_selected_collectible_set_id"), id)
        _lastSelectedCollectibleSetId.value = id
    }

    private val _lastSelectedCatalogSetId =
        MutableStateFlow(getSetting(getDbKey("last_selected_catalog_set_id"), ""))
    override val lastSelectedCatalogSetId: StateFlow<String> = _lastSelectedCatalogSetId.asStateFlow()

    override fun updateLastSelectedCatalogSetId(id: String) {
        upsertSetting(getDbKey("last_selected_catalog_set_id"), id)
        _lastSelectedCatalogSetId.value = id
    }

    private val _navigationShortcutsMode =
        MutableStateFlow(
            try {
                org.edranor.omnix.domain.model.NavigationShortcutsMode.valueOf(
                    getSetting("navigation_shortcuts_mode", org.edranor.omnix.domain.model.NavigationShortcutsMode.BOTH.name),
                )
            } catch (_: Exception) {
                org.edranor.omnix.domain.model.NavigationShortcutsMode.BOTH
            },
        )
    override val navigationShortcutsMode: StateFlow<org.edranor.omnix.domain.model.NavigationShortcutsMode> =
        _navigationShortcutsMode.asStateFlow()

    override fun updateNavigationShortcutsMode(mode: org.edranor.omnix.domain.model.NavigationShortcutsMode) {
        upsertSetting("navigation_shortcuts_mode", mode.name)
        _navigationShortcutsMode.value = mode
    }

    private val _syncDesktopAddress = MutableStateFlow(getSetting("sync_desktop_address", ""))
    override val syncDesktopAddress: StateFlow<String> = _syncDesktopAddress.asStateFlow()

    override fun updateSyncDesktopAddress(address: String) {
        val clean = address.trim()
        upsertSetting("sync_desktop_address", clean)
        _syncDesktopAddress.value = clean
    }

    private val _syncMobileKey = MutableStateFlow(getSetting("sync_mobile_key", ""))
    override val syncMobileKey: StateFlow<String> = _syncMobileKey.asStateFlow()

    override fun updateSyncMobileKey(key: String) {
        val clean = key.trim()
        upsertSetting("sync_mobile_key", clean)
        _syncMobileKey.value = clean
    }

    private val _syncLastSyncedTimestamp = MutableStateFlow(getSetting("sync_last_synced_timestamp", ""))
    override val syncLastSyncedTimestamp: StateFlow<String> = _syncLastSyncedTimestamp.asStateFlow()

    override fun updateSyncLastSyncedTimestamp(timestamp: String) {
        val clean = timestamp.trim()
        upsertSetting("sync_last_synced_timestamp", clean)
        _syncLastSyncedTimestamp.value = clean
    }

    private val _largeReportWarningEnabled = MutableStateFlow(getSetting("large_report_warning_enabled", "true").toBoolean())
    override val largeReportWarningEnabled: StateFlow<Boolean> = _largeReportWarningEnabled.asStateFlow()

    override fun updateLargeReportWarningEnabled(enabled: Boolean) {
        upsertSetting("large_report_warning_enabled", enabled.toString())
        _largeReportWarningEnabled.value = enabled
    }

    private val _largeReportThreshold = MutableStateFlow(getSetting("large_report_threshold", "500").toIntOrNull() ?: 500)
    override val largeReportThreshold: StateFlow<Int> = _largeReportThreshold.asStateFlow()

    override fun updateLargeReportThreshold(threshold: Int) {
        upsertSetting("large_report_threshold", threshold.toString())
        _largeReportThreshold.value = threshold
    }

    private val _defaultReportTheme = MutableStateFlow(getSetting("default_report_theme", "executive_navy"))
    override val defaultReportTheme: StateFlow<String> = _defaultReportTheme.asStateFlow()

    override fun updateDefaultReportTheme(themeId: String) {
        val clean = themeId.trim().lowercase().ifBlank { "executive_navy" }
        upsertSetting("default_report_theme", clean)
        _defaultReportTheme.value = clean
    }

    private val _overrideReportTemplateTheme = MutableStateFlow(getSetting("override_report_template_theme", "false").toBoolean())
    override val overrideReportTemplateTheme: StateFlow<Boolean> = _overrideReportTemplateTheme.asStateFlow()

    override fun updateOverrideReportTemplateTheme(override: Boolean) {
        upsertSetting("override_report_template_theme", override.toString())
        _overrideReportTemplateTheme.value = override
    }

    private val _sellingEnabled =
        MutableStateFlow(
            getSetting(
                "selling.enabled",
                if (getSetting("storefront.url", "").isNotBlank()) "true" else "false",
            ).toBoolean(),
        )
    override val isSellingEnabled: StateFlow<Boolean> = _sellingEnabled.asStateFlow()

    override fun updateSellingEnabled(enabled: Boolean) {
        upsertSetting("selling.enabled", enabled.toString())
        _sellingEnabled.value = enabled
        recomputeStorefrontEnabled()
    }

    private val _storefrontUrl = MutableStateFlow(getSetting("storefront.url", ""))
    override val storefrontUrl: StateFlow<String> = _storefrontUrl.asStateFlow()

    private val _storefrontAlternateUrl = MutableStateFlow(getSetting("storefront.alternate_url", ""))
    override val storefrontAlternateUrl: StateFlow<String> = _storefrontAlternateUrl.asStateFlow()

    override fun updateStorefrontAlternateUrl(url: String) {
        val clean = url.trim().removeSuffix("/")
        upsertSetting("storefront.alternate_url", clean)
        _storefrontAlternateUrl.value = clean
        recomputeStorefrontEnabled()
    }

    private val _storefrontApiToken = MutableStateFlow(getSetting("storefront.api_token", ""))
    override val storefrontApiToken: StateFlow<String> = _storefrontApiToken.asStateFlow()

    private val _isStorefrontEnabled =
        MutableStateFlow(
            _sellingEnabled.value && (_storefrontUrl.value.isNotBlank() || _storefrontAlternateUrl.value.isNotBlank()),
        )
    override val isStorefrontEnabled: StateFlow<Boolean> = _isStorefrontEnabled.asStateFlow()

    private fun recomputeStorefrontEnabled() {
        _isStorefrontEnabled.value =
            _sellingEnabled.value && (_storefrontUrl.value.isNotBlank() || _storefrontAlternateUrl.value.isNotBlank())
    }

    override fun updateStorefrontUrl(url: String) {
        val clean = url.trim().removeSuffix("/")
        upsertSetting("storefront.url", clean)
        _storefrontUrl.value = clean
        if (clean.isNotBlank() && getSetting("selling.enabled", "").isEmpty()) {
            _sellingEnabled.value = true
            upsertSetting("selling.enabled", "true")
        }
        recomputeStorefrontEnabled()
    }

    override fun updateStorefrontApiToken(token: String) {
        val clean = token.trim()
        upsertSetting("storefront.api_token", clean)
        _storefrontApiToken.value = clean
        recomputeStorefrontEnabled()
    }

    private val _storefrontSyncIntervalMinutes = MutableStateFlow(getSetting("storefront.sync_interval_minutes", "15").toIntOrNull() ?: 15)
    override val storefrontSyncIntervalMinutes: StateFlow<Int> = _storefrontSyncIntervalMinutes.asStateFlow()

    override fun updateStorefrontSyncIntervalMinutes(interval: Int) {
        upsertSetting("storefront.sync_interval_minutes", interval.toString())
        _storefrontSyncIntervalMinutes.value = interval
    }

    private val _storefrontLastSyncCursor = MutableStateFlow(getSetting("storefront.last_sync_cursor", ""))
    override val storefrontLastSyncCursor: StateFlow<String> = _storefrontLastSyncCursor.asStateFlow()

    override fun updateStorefrontLastSyncCursor(cursor: String) {
        val clean = cursor.trim()
        upsertSetting("storefront.last_sync_cursor", clean)
        _storefrontLastSyncCursor.value = clean
    }

    private val _storefrontCapabilitiesCacheJson = MutableStateFlow(getSetting("storefront.capabilities_cache_json", ""))
    override val storefrontCapabilitiesCacheJson: StateFlow<String> = _storefrontCapabilitiesCacheJson.asStateFlow()

    override fun updateStorefrontCapabilitiesCacheJson(json: String) {
        val clean = json.trim()
        upsertSetting("storefront.capabilities_cache_json", clean)
        _storefrontCapabilitiesCacheJson.value = clean
    }

    private val _storefrontLastSyncedTimestamp = MutableStateFlow(getSetting("storefront.last_synced_timestamp", ""))
    override val storefrontLastSyncedTimestamp: StateFlow<String> = _storefrontLastSyncedTimestamp.asStateFlow()

    override fun updateStorefrontLastSyncedTimestamp(timestamp: String) {
        val clean = timestamp.trim()
        upsertSetting("storefront.last_synced_timestamp", clean)
        _storefrontLastSyncedTimestamp.value = clean
    }
}

fun SettingsRepository(settings: Settings): SettingsRepository = SettingsRepositoryImpl(settings)
