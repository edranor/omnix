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

package org.edranor.omnix.domain.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Domain interface for managing device-specific settings.
 */
@Suppress("TooManyFunctions")
interface SettingsRepository {
    /** Observable state of the UI font scaling factor. */
    val fontScaleMultiplier: StateFlow<Float>

    /** Observable state of the configured default currency code (e.g. "GBP", "USD", "EUR", or empty for system locale). */
    val defaultCurrency: StateFlow<String>

    /** Updates the default currency code. */
    fun updateDefaultCurrency(currency: String)

    /** Observable state of the primary online exchange rates API URL. */
    val exchangeRatesPrimaryUrl: StateFlow<String>

    /** Updates the primary online exchange rates API URL. */
    fun updateExchangeRatesPrimaryUrl(url: String)

    /** Observable state of the secondary/fallback online exchange rates API URL. */
    val exchangeRatesSecondaryUrl: StateFlow<String>

    /** Updates the secondary/fallback online exchange rates API URL. */
    fun updateExchangeRatesSecondaryUrl(url: String)

    /** Observable state of custom JavaScript exchange rate parser script (empty string indicates using built-in default). */
    val exchangeRatesCustomScript: StateFlow<String>

    /** Updates the custom JavaScript exchange rate parser script. */
    fun updateExchangeRatesCustomScript(script: String)

    /** Resets exchange rates URLs and custom script to defaults. */
    fun resetExchangeRatesSettings()

    /** Observable state of the online precious-metal spot rates API URL template. */
    val spotMetalRatesUrl: StateFlow<String>

    /** Updates the online precious-metal spot rates API URL template. */
    fun updateSpotMetalRatesUrl(url: String)

    /** Resets the precious-metal spot rates API URL template to default. */
    fun resetSpotMetalRatesUrl()

    /** Observable multiplier applied to resale value when deriving replacement/insurance value. */
    val replacementValueMultiplier: StateFlow<Double>

    /** Updates the multiplier applied to resale value when deriving replacement/insurance value. */
    fun updateReplacementValueMultiplier(multiplier: Double)

    /** Observable minimum retail floor used when deriving replacement/insurance value from resale. */
    val replacementValueFloor: StateFlow<Double>

    /** Updates the minimum retail floor used when deriving replacement/insurance value from resale. */
    fun updateReplacementValueFloor(floor: Double)

    /** Observable flag indicating whether matching catalog baselines should be used for replacement/insurance value. */
    val replacementUseCatalogBaseline: StateFlow<Boolean>

    /** Updates whether matching catalog baselines should be used for replacement/insurance value. */
    fun updateReplacementUseCatalogBaseline(enabled: Boolean)

    /** Observable percentage of catalog baseline applied when computing replacement/insurance value (e.g. 30.0 = 30%). */
    val replacementCatalogPercent: StateFlow<Double>

    /** Updates the percentage of catalog baseline applied when computing replacement/insurance value. */
    fun updateReplacementCatalogPercent(percent: Double)

    /** Observable flag indicating whether the minimum retail floor applies to catalog-% replacement values. */
    val replacementApplyFloorToCatalogBaseline: StateFlow<Boolean>

    /** Updates whether the minimum retail floor applies to catalog-% replacement values. */
    fun updateReplacementApplyFloorToCatalogBaseline(enabled: Boolean)

    /** Observable rounding increment for calculated valuation amounts (e.g. 0.05; 0.01 for exact cents). */
    val valuationRoundingStep: StateFlow<Double>

    /** Updates the rounding increment for calculated valuation amounts. */
    fun updateValuationRoundingStep(step: Double)

    /**
     * Observable value threshold (in base currency) separating common/low-value items from key items
     * for valuation confidence scoring, triage filtering, and bulk lot liquidation.
     */
    val keyItemThreshold: StateFlow<Double>

    /** Updates the low-value / key-item valuation threshold (0.0 disables low-value leniency). */
    fun updateKeyItemThreshold(threshold: Double)

    /** Resets replacement/insurance valuation defaults to built-in values. */
    fun resetReplacementValueDefaults()

    companion object {
        const val DEFAULT_EXCHANGE_RATES_PRIMARY_URL = "https://open.er-api.com/v6/latest/{base}"
        const val DEFAULT_EXCHANGE_RATES_SECONDARY_URL = "https://api.frankfurter.dev/v1/latest?base={base}"
        const val DEFAULT_SPOT_METAL_RATES_URL = "https://api.gold-api.com/price/{metal}"
        const val DEFAULT_ACQUISITION_LOCATION = "New Acquisitions"
        const val DEFAULT_REPLACEMENT_VALUE_MULTIPLIER =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_MULTIPLIER
        const val DEFAULT_REPLACEMENT_VALUE_FLOOR =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_FLOOR
        const val DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE
        const val DEFAULT_REPLACEMENT_CATALOG_PERCENT =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_CATALOG_PERCENT
        const val DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG
        const val DEFAULT_VALUATION_ROUNDING_STEP =
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_VALUATION_ROUNDING_STEP
        const val DEFAULT_KEY_ITEM_THRESHOLD =
            org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine.DEFAULT_KEY_ITEM_THRESHOLD
    }

    /** Observable state of the default storage location name for newly acquired items (e.g. "New Acquisitions"). */
    val defaultAcquisitionLocation: StateFlow<String>

    /** Updates the default storage location name for newly acquired items. */
    fun updateDefaultAcquisitionLocation(locationName: String)

    /** Observable state of the currently active database filename. */
    val activeDatabaseName: StateFlow<String>

    /** Updates the name of the active database. */
    fun updateActiveDatabaseName(name: String)

    /** Updates the font scale multiplier for UI text elements. */
    fun updateFontScaleMultiplier(scale: Float)

    /** Observable state of the default directory for database backups. */
    val defaultBackupLocation: StateFlow<String>

    /** Updates the default backup directory path. */
    fun updateDefaultBackupLocation(path: String)

    /** Observable state indicating whether a database backup should be automatically created on application close. */
    val backupOnExit: StateFlow<Boolean>

    /** Updates the setting determining whether to backup the database on application close. */
    fun updateBackupOnExit(enabled: Boolean)

    /** Observable state of the default directory for layout files. */
    val defaultLayoutsLocation: StateFlow<String>

    /** Updates the default layouts directory path. */
    fun updateDefaultLayoutsLocation(path: String)

    /** Observable state of the default directory for imported files. */
    val defaultImportLocation: StateFlow<String>

    /** Updates the default import directory path. */
    fun updateDefaultImportLocation(path: String)

    /** Observable state of the directory for saved catalog scan baselines and phone photos. */
    val catalogScansLocation: StateFlow<String>

    /** Updates the directory path for saved catalog scan baselines and phone photos. */
    fun updateCatalogScansLocation(path: String)

    /** Observable state of the directory for market comps downloads (eBay HTML/CSV, auction PDFs, OMC feeds). */
    val compsDownloadsLocation: StateFlow<String>

    /** Updates the directory path for market comps downloads and OMC feeds. */
    fun updateCompsDownloadsLocation(path: String)

    /** Observable state of the default directory for exported files. */
    val defaultExportLocation: StateFlow<String>

    /** Updates the default export directory path. */
    fun updateDefaultExportLocation(path: String)

    /** Observable state of the default directory for reference data overrides. */
    val referenceDataLocation: StateFlow<String>

    /** Updates the default reference data overrides directory path. */
    fun updateReferenceDataLocation(path: String)

    /** Observable state of the default directory for plugins. */
    val pluginsLocation: StateFlow<String>

    /** Updates the default plugins directory path. */
    fun updatePluginsLocation(path: String)

    /** Observable state of the directory used for editor documents. */
    val editorDocumentsLocation: StateFlow<String>

    /** Updates the editor documents directory path. */
    fun updateEditorDocumentsLocation(path: String)

    /** Observable state of the default database workspace directory. */
    val defaultDatabaseLocation: StateFlow<String>

    /** Updates the default database workspace directory path. */
    fun updateDefaultDatabaseLocation(path: String)

    /** Observable state of the last selected page set ID in the reports feature. */
    val lastSelectedPageSetId: StateFlow<String>

    /** Updates the last selected page set ID. */
    fun updateLastSelectedPageSetId(id: String)

    /** Observable state of the last selected page ID in the album editor. */
    val lastSelectedPageId: StateFlow<String>

    /** Updates the last selected album page ID. */
    fun updateLastSelectedPageId(id: String)

    /** Observable state of the file path to the external text editor binary. */
    val textEditorPath: StateFlow<String>

    /** Updates the file path to the external text editor executable. */
    fun updateTextEditorPath(path: String)

    /** Observable state of the directory path containing report and album templates. */
    val templatesLocation: StateFlow<String>

    /** Updates the templates directory path. */
    fun updateTemplatesLocation(path: String)

    /** Observable state of the output directory where generated AlbumEasy files are stored. */
    val albumEasyOutputLocation: StateFlow<String>

    /** Updates the AlbumEasy output directory path. */
    fun updateAlbumEasyOutputLocation(path: String)

    /** Observable state of custom TrueType fonts defined for AlbumEasy. */
    val albumEasyCustomFonts: StateFlow<List<org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont>>

    /** Updates the list of custom TrueType fonts defined for AlbumEasy. */
    fun updateAlbumEasyCustomFonts(fonts: List<org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont>)

    /** Observable state determining if tags should appear as a dedicated tab. */
    val showTagsAsTab: StateFlow<Boolean>

    /** Updates whether tags are displayed as a dedicated tab. */
    fun updateShowTagsAsTab(show: Boolean)

    /** Observable state determining if catalogs should appear as a dedicated tab. */
    val showCatalogsAsTab: StateFlow<Boolean>

    /** Updates whether catalogs are displayed as a dedicated tab. */
    fun updateShowCatalogsAsTab(show: Boolean)

    /** Observable state of the last active category ID selected in the catalog. */
    val lastActiveCategoryId: StateFlow<String>

    /** Updates the last active category ID. */
    fun updateLastActiveCategoryId(id: String)

    /** Observable state of the last search query string entered in the catalog search bar. */
    val lastSearchQuery: StateFlow<String>

    /** Updates the last search query string. */
    fun updateLastSearchQuery(query: String)

    /** Observable state of the last sort expression entered in the catalog. */
    val lastSortQuery: StateFlow<String>

    /** Updates the last sort query string. */
    fun updateLastSortQuery(query: String)

    /** Set of all setting keys currently persisted. */
    val keys: Set<String>

    /**
     * Retrieves the setting value for the given key, falling back to [defaultValue] if absent.
     *
     * @param key Setting key.
     * @param defaultValue Fallback string.
     * @return Setting string value.
     */
    fun getSetting(
        key: String,
        defaultValue: String = "",
    ): String

    /**
     * Removes the setting entry for the given key.
     *
     * @param key Setting key to delete.
     */
    fun removeSetting(key: String)

    /**
     * Stores or updates a setting key-value pair.
     *
     * @param key Setting key.
     * @param value Setting value.
     */
    fun upsertSetting(
        key: String,
        value: String,
    )

    /** Observable state of whether the embedded local API server is enabled. */
    val apiServerEnabled: StateFlow<Boolean>

    /** Updates the setting determining whether the embedded local API server is enabled. */
    fun updateApiServerEnabled(enabled: Boolean)

    /** Observable state of the port number the embedded local API server listens on. */
    val apiServerPort: StateFlow<Int>

    /** Updates the port number for the embedded local API server. */
    fun updateApiServerPort(port: Int)

    /** Observable state determining if the catalog sections navigation sidebar is visible. */
    val catalogSidebarVisible: StateFlow<Boolean>

    /** Updates the visibility state of the catalog sections navigation sidebar. */
    fun updateCatalogSidebarVisible(visible: Boolean)

    /** Observable state determining if the inventory sections navigation sidebar is visible. */
    val inventorySidebarVisible: StateFlow<Boolean>

    /** Updates the visibility state of the inventory sections navigation sidebar. */
    fun updateInventorySidebarVisible(visible: Boolean)

    /** Observable state of the last selected country ID in the catalog. */
    val lastSelectedCountryId: StateFlow<String>

    /** Updates the last selected country ID in the catalog. */
    fun updateLastSelectedCountryId(id: String)

    /** Observable state of the last selected country group ID in the catalog. */
    val lastSelectedCountryGroupId: StateFlow<String>

    /** Updates the last selected country group ID in the catalog. */
    fun updateLastSelectedCountryGroupId(id: String)

    /** Observable state of the last selected catalog section ID in the catalog. */
    val lastSelectedSectionId: StateFlow<String>

    /** Updates the last selected catalog section ID in the catalog. */
    fun updateLastSelectedSectionId(id: String)

    /** Observable state of the last selected catalog sidebar mode (GEOGRAPHIC or THEMATIC). */
    val lastCatalogSidebarMode: StateFlow<String>

    /** Updates the last selected catalog sidebar mode. */
    fun updateLastCatalogSidebarMode(mode: String)

    /** Observable state of the last selected theme ID in the catalog. */
    val lastSelectedThemeId: StateFlow<String>

    /** Updates the last selected theme ID in the catalog. */
    fun updateLastSelectedThemeId(id: String)

    /** Observable state of the last selected collectible set ID in the Sets screen. */
    val lastSelectedCollectibleSetId: StateFlow<String>

    /** Updates the last selected collectible set ID in the Sets screen. */
    fun updateLastSelectedCollectibleSetId(id: String)

    /** Observable state of the last selected set filter ID in the catalog. */
    val lastSelectedCatalogSetId: StateFlow<String>

    /** Updates the last selected set filter ID in the catalog. */
    fun updateLastSelectedCatalogSetId(id: String)

    /** Observable state determining if the active selection bar is visible in the catalog. */
    val catalogSelectionBarVisible: StateFlow<Boolean>

    /** Updates the visibility state of the catalog active selection bar. */
    fun updateCatalogSelectionBarVisible(visible: Boolean)

    /** Observable state of the navigation shortcuts mode (e.g. BOTH, STANDARD, FUNCTION_KEYS, DISABLED). */
    val navigationShortcutsMode: StateFlow<org.edranor.omnix.domain.model.NavigationShortcutsMode>

    /** Updates the navigation shortcuts mode. */
    fun updateNavigationShortcutsMode(mode: org.edranor.omnix.domain.model.NavigationShortcutsMode)

    /** Observable state of the stored desktop server address for mobile Wi-Fi synchronization. */
    val syncDesktopAddress: StateFlow<String>

    /** Updates the stored desktop server address for mobile Wi-Fi synchronization. */
    fun updateSyncDesktopAddress(address: String)

    /** Observable state of the stored persistent security key / token for mobile Wi-Fi synchronization. */
    val syncMobileKey: StateFlow<String>

    /** Updates the stored persistent security key / token for mobile Wi-Fi synchronization. */
    fun updateSyncMobileKey(key: String)

    /** Observable state of the timestamp of the last successful mobile sync snapshot download. */
    val syncLastSyncedTimestamp: StateFlow<String>

    /** Updates the timestamp of the last successful mobile sync snapshot download. */
    fun updateSyncLastSyncedTimestamp(timestamp: String)

    /** Observable state determining if a confirmation warning is shown before running large reports. */
    val largeReportWarningEnabled: StateFlow<Boolean>

    /** Updates the setting determining whether large report warnings are enabled. */
    fun updateLargeReportWarningEnabled(enabled: Boolean)

    /** Observable state of the item count threshold for large report warnings. */
    val largeReportThreshold: StateFlow<Int>

    /** Updates the item count threshold for large report warnings. */
    fun updateLargeReportThreshold(threshold: Int)

    /** Observable state of the default visual styling theme ID for reports. */
    val defaultReportTheme: StateFlow<String>

    /** Updates the default visual styling theme ID for reports. */
    fun updateDefaultReportTheme(themeId: String)

    /** Observable state of whether to override template-defined themes with the default theme. */
    val overrideReportTemplateTheme: StateFlow<Boolean>

    /** Updates whether to override template-defined themes with the default theme. */
    fun updateOverrideReportTemplateTheme(override: Boolean)

    /** Observable state of whether Omnix Storefront / Selling integration is actively enabled and configured. */
    val isStorefrontEnabled: StateFlow<Boolean>

    /** Observable state of whether Selling Integration is actively toggled on. */
    val isSellingEnabled: StateFlow<Boolean>

    /** Updates whether Selling Integration is toggled on. */
    fun updateSellingEnabled(enabled: Boolean)

    /** Observable state of the Omnix Storefront / BackOffice primary base URL (e.g. "http://127.0.0.1:8090"). */
    val storefrontUrl: StateFlow<String>

    /** Updates the Omnix Storefront / BackOffice primary base URL. */
    fun updateStorefrontUrl(url: String)

    /** Observable state of the alternate publish queue URL (e.g. "https://coins.example.co.uk"). */
    val storefrontAlternateUrl: StateFlow<String>

    /** Updates the alternate publish queue URL. */
    fun updateStorefrontAlternateUrl(url: String)

    /** Observable state of the Omnix Storefront API Bearer token. */
    val storefrontApiToken: StateFlow<String>

    /** Updates the Omnix Storefront API Bearer token. */
    fun updateStorefrontApiToken(token: String)

    /** Observable state of the Omnix Storefront sync interval in minutes (0 = Manual Only, 5, 15, 30, 60). */
    val storefrontSyncIntervalMinutes: StateFlow<Int>

    /** Updates the Omnix Storefront sync interval in minutes. */
    fun updateStorefrontSyncIntervalMinutes(interval: Int)

    /** Observable state of the Omnix Storefront last sync event cursor (e.g. "evt_01J90045"). */
    val storefrontLastSyncCursor: StateFlow<String>

    /** Updates the Omnix Storefront last sync event cursor. */
    fun updateStorefrontLastSyncCursor(cursor: String)

    /** Observable state of the cached StoreCapabilities JSON. */
    val storefrontCapabilitiesCacheJson: StateFlow<String>

    /** Updates the cached StoreCapabilities JSON. */
    fun updateStorefrontCapabilitiesCacheJson(json: String)

    /** Observable state of the timestamp of the last successful Storefront sync. */
    val storefrontLastSyncedTimestamp: StateFlow<String>

    /** Updates the timestamp of the last successful Storefront sync. */
    fun updateStorefrontLastSyncedTimestamp(timestamp: String)
}
