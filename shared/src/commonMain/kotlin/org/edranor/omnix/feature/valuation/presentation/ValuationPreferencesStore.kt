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

import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences

/**
 * Loads, resolves, and persists user preferences for the Valuation Assistant Quick-Pricing Grid
 * and Import Catalog Baselines / Scan Page Image dialog.
 */
internal object ValuationPreferencesStore {
    const val KEY_GETTING_STARTED_DISMISSED = "valuation_getting_started_dismissed"

    fun isGettingStartedDismissed(settingsRepository: SettingsRepository?): Boolean =
        settingsRepository?.getSetting(KEY_GETTING_STARTED_DISMISSED).equals("true", ignoreCase = true)

    fun setGettingStartedDismissed(
        settingsRepository: SettingsRepository?,
        dismissed: Boolean,
    ) {
        settingsRepository?.upsertSetting(KEY_GETTING_STARTED_DISMISSED, dismissed.toString())
    }

    /**
     * Resolves an optional workflow-specific directory override, falling back to the user's
     * default import directory and finally [fallbackDir] when blank or unset.
     */
    fun resolveWorkflowDirectory(
        overridePath: String?,
        defaultImportPath: String?,
        fallbackDir: String,
    ): String =
        overridePath?.trim()?.ifEmpty { null }
            ?: defaultImportPath?.trim()?.ifEmpty { null }
            ?: fallbackDir

    fun loadBaselineImportPreferences(settingsRepository: SettingsRepository?): BaselineImportPreferences {
        val repo = settingsRepository ?: return BaselineImportPreferences()

        fun readOpt(key: String): String? = repo.getSetting(key).trim().ifEmpty { null }
        return BaselineImportPreferences(
            categoryId = readOpt(BaselineImportPreferences.KEY_CATEGORY_ID),
            countryId = readOpt(BaselineImportPreferences.KEY_COUNTRY_ID),
            publisherId = readOpt(BaselineImportPreferences.KEY_PUBLISHER_ID),
            editionYear = readOpt(BaselineImportPreferences.KEY_EDITION_YEAR),
            currencyCode = readOpt(BaselineImportPreferences.KEY_CURRENCY),
            mintState = readOpt(BaselineImportPreferences.KEY_MINT_STATE),
            scanMode = repo.getSetting(BaselineImportPreferences.KEY_SCAN_MODE).equals("true", ignoreCase = true),
            saveToFile = repo.getSetting(BaselineImportPreferences.KEY_SAVE_TO_FILE).equals("true", ignoreCase = true),
            savePhoneImage = repo.getSetting(BaselineImportPreferences.KEY_SAVE_PHONE_IMAGE).equals("true", ignoreCase = true),
            saveFormat =
                readOpt(BaselineImportPreferences.KEY_SAVE_FORMAT)
                    ?: BaselineExtractorRequest.FORMAT_JSON,
            aiProvider = readOpt(BaselineImportPreferences.KEY_AI_PROVIDER),
        )
    }

    fun saveBaselineImportPreferences(
        settingsRepository: SettingsRepository?,
        prefs: BaselineImportPreferences,
    ) {
        val repo = settingsRepository ?: return
        repo.upsertSetting(BaselineImportPreferences.KEY_CATEGORY_ID, prefs.categoryId.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_COUNTRY_ID, prefs.countryId.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_PUBLISHER_ID, prefs.publisherId.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_EDITION_YEAR, prefs.editionYear.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_CURRENCY, prefs.currencyCode.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_MINT_STATE, prefs.mintState.orEmpty())
        repo.upsertSetting(BaselineImportPreferences.KEY_SCAN_MODE, prefs.scanMode.toString())
        repo.upsertSetting(BaselineImportPreferences.KEY_SAVE_TO_FILE, prefs.saveToFile.toString())
        repo.upsertSetting(BaselineImportPreferences.KEY_SAVE_PHONE_IMAGE, prefs.savePhoneImage.toString())
        repo.upsertSetting(BaselineImportPreferences.KEY_SAVE_FORMAT, prefs.saveFormat)
        repo.upsertSetting(BaselineImportPreferences.KEY_AI_PROVIDER, prefs.aiProvider.orEmpty())
    }

    fun persistQuickPricingSelections(
        settingsRepository: SettingsRepository?,
        previous: QuickPricingGridState,
        updated: QuickPricingGridState,
    ) {
        val repo = settingsRepository ?: return
        if (updated.selectedPublisherId != previous.selectedPublisherId) {
            repo.upsertSetting(BaselineImportPreferences.KEY_QP_PUBLISHER_ID, updated.selectedPublisherId.orEmpty())
        }
        if (updated.selectedEditionYear != previous.selectedEditionYear && updated.editionYearInitialized) {
            val encodedYear = updated.selectedEditionYear?.toString() ?: BaselineImportPreferences.EDITION_YEAR_NONE
            repo.upsertSetting(BaselineImportPreferences.KEY_QP_EDITION_YEAR, encodedYear)
        }
        if (updated.targetState != previous.targetState) {
            repo.upsertSetting(BaselineImportPreferences.KEY_QP_MARKET_STATE, updated.targetState)
        }
        if (updated.selectedCurrencyCode != previous.selectedCurrencyCode) {
            repo.upsertSetting(BaselineImportPreferences.KEY_QP_CURRENCY, updated.selectedCurrencyCode.orEmpty())
        }
    }

    /**
     * Resolves the effective default catalog publisher ID for a reference item:
     * 1. Country + Category override (`country_default_publisher.publisher_id`)
     * 2. Category default (`category_schema.default_catalog_id`)
     * 3. First available publisher in [publishers]
     */
    fun resolveDefaultPublisherId(
        categoryId: String?,
        countryId: String?,
        publishers: List<PublisherModel>,
        categories: List<CategoryModel>,
        countryDefaultCatalogs: List<CountryDefaultCatalog>,
    ): String? {
        val validPublisherIds = publishers.mapTo(mutableSetOf()) { it.id }
        if (validPublisherIds.isEmpty()) return null
        val countryDefaultPublisherId =
            if (countryId != null && categoryId != null) {
                countryDefaultCatalogs
                    .firstOrNull { it.countryId == countryId && it.categoryId == categoryId }
                    ?.publisherId
                    ?.takeIf { it in validPublisherIds }
            } else {
                null
            }
        val categoryDefaultPublisherId =
            if (categoryId != null) {
                categories
                    .firstOrNull { it.id == categoryId }
                    ?.defaultCatalogId
                    ?.takeIf { it in validPublisherIds }
            } else {
                null
            }
        return countryDefaultPublisherId
            ?: categoryDefaultPublisherId
            ?: publishers.firstOrNull()?.id
    }

    /**
     * Resolves preferred catalog publisher names/codes (e.g. `["Stanley Gibbons", "SG"]`) for an item
     * from explicit Country+Category or Category default catalog mappings. Returns an empty list when
     * no default catalog is configured so baseline selection ranks purely by edition year.
     */
    fun resolvePreferredCatalogNames(
        categoryId: String?,
        countryId: String?,
        publishers: List<PublisherModel>,
        categories: List<CategoryModel>,
        countryDefaultCatalogs: List<CountryDefaultCatalog>,
    ): List<String> {
        val publisherById = publishers.associateBy { it.id }
        val countryDefaultId =
            if (countryId != null && categoryId != null) {
                countryDefaultCatalogs
                    .firstOrNull { it.countryId == countryId && it.categoryId == categoryId }
                    ?.publisherId
            } else {
                null
            }
        val categoryDefaultId =
            if (categoryId != null) {
                categories.firstOrNull { it.id == categoryId }?.defaultCatalogId
            } else {
                null
            }
        val preferredPublisher =
            countryDefaultId?.let { publisherById[it] }
                ?: categoryDefaultId?.let { publisherById[it] }
                ?: return emptyList()
        return listOfNotNull(
            preferredPublisher.name.trim().takeIf { it.isNotEmpty() },
            preferredPublisher.code.trim().takeIf { it.isNotEmpty() },
        ).distinct()
    }

    /**
     * Resolves the effective default catalog edition year down the 5-level cascade:
     * 1. Country + Category override (`country_default_publisher.default_edition_year`)
     * 2. Category default (`category_schema.default_edition_year`, when matching [publisherId])
     * 3. Publisher default (`publisher.default_edition_year`)
     * 4. App-wide Settings default (`default_catalog_edition_year`)
     * 5. [fallbackYear] (typically the current calendar year)
     */
    @Suppress("LongParameterList")
    fun resolveDefaultEditionYear(
        publisherId: String?,
        categoryId: String?,
        countryId: String?,
        publishers: List<PublisherModel>,
        categories: List<CategoryModel>,
        countryDefaultCatalogs: List<CountryDefaultCatalog>,
        settingsDefaultYear: Int?,
        fallbackYear: Int,
    ): Int {
        val countryOverrideYear =
            if (countryId != null && categoryId != null) {
                countryDefaultCatalogs
                    .firstOrNull {
                        it.countryId == countryId &&
                            it.categoryId == categoryId &&
                            (publisherId == null || it.publisherId == publisherId)
                    }?.defaultEditionYear
            } else {
                null
            }
        val categoryDefaultYear =
            if (categoryId != null) {
                categories
                    .firstOrNull {
                        it.id == categoryId &&
                            (publisherId == null || it.defaultCatalogId == publisherId)
                    }?.defaultEditionYear
            } else {
                null
            }
        val publisherDefaultYear =
            publisherId?.let { id -> publishers.firstOrNull { it.id == id }?.defaultEditionYear }
        return countryOverrideYear
            ?: categoryDefaultYear
            ?: publisherDefaultYear
            ?: settingsDefaultYear
            ?: fallbackYear
    }

    @Suppress("LongParameterList")
    fun resolveQuickPricingDefaults(
        settingsRepository: SettingsRepository?,
        current: QuickPricingGridState,
        categories: List<CategoryModel>,
        activeCategoryId: String?,
        activeCountryId: String?,
        publishers: List<PublisherModel>,
        countryDefaultCatalogs: List<CountryDefaultCatalog>,
        currencies: List<CurrencyModel>,
        baseCurrency: String,
        currentYear: Int,
    ): QuickPricingGridState {
        val validPublisherIds = publishers.mapTo(mutableSetOf()) { it.id }
        val savedPublisherId =
            settingsRepository
                ?.getSetting(BaselineImportPreferences.KEY_QP_PUBLISHER_ID)
                ?.trim()
                ?.takeIf { it in validPublisherIds }
        val countryDefaultPublisherId =
            if (activeCountryId != null && activeCategoryId != null) {
                countryDefaultCatalogs
                    .firstOrNull { it.countryId == activeCountryId && it.categoryId == activeCategoryId }
                    ?.publisherId
                    ?.takeIf { it in validPublisherIds }
            } else {
                null
            }
        val defaultCatalogPublisherId =
            countryDefaultPublisherId
                ?: categories
                    .firstOrNull { it.id == activeCategoryId }
                    ?.defaultCatalogId
                    ?.takeIf { it in validPublisherIds }
                ?: categories.firstNotNullOfOrNull { cat -> cat.defaultCatalogId?.takeIf { it in validPublisherIds } }
        val resolvedPublisherId =
            current.selectedPublisherId?.takeIf { it in validPublisherIds }
                ?: savedPublisherId
                ?: defaultCatalogPublisherId
                ?: publishers.firstOrNull()?.id

        val settingsDefaultYear =
            settingsRepository
                ?.getSetting(BaselineImportPreferences.KEY_DEFAULT_EDITION_YEAR)
                ?.trim()
                ?.toIntOrNull()
        val cascadeYear =
            resolveDefaultEditionYear(
                publisherId = resolvedPublisherId,
                categoryId = activeCategoryId,
                countryId = activeCountryId,
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaultCatalogs,
                settingsDefaultYear = settingsDefaultYear,
                fallbackYear = currentYear,
            )
        val resolvedEditionYear =
            if (current.editionYearInitialized) {
                current.selectedEditionYear
            } else {
                val savedYearRaw = settingsRepository?.getSetting(BaselineImportPreferences.KEY_QP_EDITION_YEAR)?.trim().orEmpty()
                when {
                    savedYearRaw.equals(BaselineImportPreferences.EDITION_YEAR_NONE, ignoreCase = true) -> null
                    savedYearRaw.toIntOrNull() != null -> savedYearRaw.toInt()
                    else -> cascadeYear
                }
            }

        val savedState =
            settingsRepository
                ?.getSetting(BaselineImportPreferences.KEY_QP_MARKET_STATE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        val resolvedMarketState =
            if (current.editionYearInitialized) current.targetState else (savedState ?: current.targetState)

        val validCurrencies = currencies.mapTo(mutableSetOf()) { it.code }
        val savedCurrency =
            settingsRepository
                ?.getSetting(BaselineImportPreferences.KEY_QP_CURRENCY)
                ?.trim()
                ?.takeIf { it.isNotEmpty() && (validCurrencies.isEmpty() || it in validCurrencies) }
        val resolvedCurrency = current.selectedCurrencyCode ?: savedCurrency ?: baseCurrency

        return current.copy(
            selectedPublisherId = resolvedPublisherId,
            selectedEditionYear = resolvedEditionYear,
            editionYearInitialized = true,
            targetState = resolvedMarketState,
            selectedCurrencyCode = resolvedCurrency,
        )
    }
}
