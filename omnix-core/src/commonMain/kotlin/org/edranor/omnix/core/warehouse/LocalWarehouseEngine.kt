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

package org.edranor.omnix.core.warehouse

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemPriceRepositoryImpl
import org.edranor.omnix.feature.catalog.data.ThemeRepositoryImpl
import org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.catalog.domain.VariantNormalizer
import org.edranor.omnix.feature.catalog.domain.VisualMatchResult
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.notes.data.ItemNotesRepositoryImpl
import org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository
import org.edranor.omnix.feature.referencedata.data.CertificationServicesRepositoryImpl
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository
import org.edranor.omnix.feature.sync.data.SqliteSyncDeltaTracker
import org.edranor.omnix.feature.sync.domain.SyncDeltaTracker
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository
import org.edranor.omnix.importer.ColnectVariantNormalizer
import org.edranor.omnix.importer.CustomScriptRepository
import org.edranor.omnix.importer.ImportResult
import org.edranor.omnix.importer.OmnixCsvImporter
import org.edranor.omnix.importer.OmnixJsonImporter
import org.edranor.omnix.feature.catalog.data.CatalogSectionRepository as CatalogSectionRepositoryFactory
import org.edranor.omnix.feature.catalog.data.CollectibleSetRepository as CollectibleSetRepositoryFactory
import org.edranor.omnix.feature.catalog.data.ImageRepository as ImageRepositoryFactory
import org.edranor.omnix.feature.catalog.data.PublishersRepository as PublishersRepositoryFactory
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository as ReferenceItemsRepositoryFactory
import org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository as SavedDatasetsRepositoryFactory
import org.edranor.omnix.feature.catalog.data.TagRepository as TagRepositoryFactory
import org.edranor.omnix.feature.catalog.data.TransformationRulesRepository as TransformationRulesRepositoryFactory
import org.edranor.omnix.feature.catalog.data.VariantsRepository as VariantsRepositoryFactory
import org.edranor.omnix.feature.inventory.data.InventoryRepository as InventoryRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository as CategoriesRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository as ConditionsRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.CountriesRepository as CountriesRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.CountryGroupRepository as CountryGroupRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.CurrenciesRepository as CurrenciesRepositoryFactory
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository as DataSourcesRepositoryFactory
import org.edranor.omnix.feature.reports.data.PageSetRepository as PageSetRepositoryFactory

/**
 * Local-first [WarehouseEngine] implementation backed directly by SQLDelight [OmnixDatabase]
 * and local SQLite storage.
 */
@Suppress("LongParameterList")
class LocalWarehouseEngine(
    val database: OmnixDatabase,
    val driver: SqlDriver,
    private val settingsRepository: SettingsRepository,
    private val eventBus: OmnixEventBus? = null,
    private val appEventBus: AppEventBus = DatabaseSettingsEventBus.defaultInstance,
    private val syncDeltaTracker: SyncDeltaTracker? = SqliteSyncDeltaTracker(database),
    private val variantNormalizer: VariantNormalizer = ColnectVariantNormalizer(),
    private val databaseNameProvider: () -> String? = { null },
    override val workspace: WarehouseWorkspaceService? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : WarehouseEngine {
    override val mode: WarehouseMode = WarehouseMode.LOCAL

    private var isOpen: Boolean = true

    private val databaseSettingsRepo: DatabaseSettingsRepository by lazy {
        org.edranor.omnix.data.repository.DatabaseSettingsRepository(database)
    }

    private val customScriptsRepo: CustomScriptRepository by lazy {
        CustomScriptRepository(database)
    }

    private val publishersRepo: PublishersRepository by lazy {
        PublishersRepositoryFactory(database)
    }

    private val variantsRepo: VariantsRepository by lazy {
        VariantsRepositoryFactory(
            database = database,
            normalizer = variantNormalizer,
        )
    }

    private val transformationRulesRepo: TransformationRulesRepository by lazy {
        TransformationRulesRepositoryFactory(database, databaseSettingsRepo)
    }

    private val transformationRulesManager: TransformationRulesManager by lazy {
        TransformationRulesManager(databaseSettingsRepo)
    }

    private val categoryGradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager by lazy {
        org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(databaseSettingsRepo)
    }

    private val referenceItemsRepo: ReferenceItemsRepository by lazy {
        ReferenceItemsRepositoryFactory(
            database = database,
            driver = driver,
            variantsRepository = variantsRepo,
            publishersRepository = publishersRepo,
            transformationRulesRepository = transformationRulesRepo,
            eventBus = eventBus,
        )
    }

    private val savedDatasetsRepo: SavedDatasetsRepository by lazy {
        SavedDatasetsRepositoryFactory(database)
    }

    private val collectibleSetsRepo: CollectibleSetRepository by lazy {
        CollectibleSetRepositoryFactory(
            database = database,
            savedDatasetsRepository = savedDatasetsRepo,
            referenceItemsRepository = referenceItemsRepo,
        )
    }

    private val catalogSectionsRepo: CatalogSectionRepository by lazy {
        CatalogSectionRepositoryFactory(
            database = database,
            appEventBus = appEventBus,
        )
    }

    private val tagsRepo: TagRepository by lazy {
        TagRepositoryFactory(database)
    }

    private val themesRepo: ThemeRepository by lazy {
        ThemeRepositoryImpl(database)
    }

    private val pricesRepo: ReferenceItemPriceRepository by lazy {
        ReferenceItemPriceRepositoryImpl(database)
    }

    private val imagesRepo: ImageRepository by lazy {
        ImageRepositoryFactory(
            database = database,
            eventBus = eventBus,
        )
    }

    private val inventoryRepo: InventoryRepository by lazy {
        InventoryRepositoryFactory(
            database = database,
            driver = driver,
            eventBus = eventBus,
            appEventBus = appEventBus,
            syncDeltaTracker = syncDeltaTracker,
        )
    }

    private val categoriesRepo: CategoriesRepository by lazy {
        CategoriesRepositoryFactory(
            database = database,
            databaseSettingsRepository = databaseSettingsRepo,
            categoryGradingDefaultsManager = categoryGradingDefaultsManager,
            settingsRepository = settingsRepository,
            appEventBus = appEventBus,
        )
    }

    private val countriesRepo: CountriesRepository by lazy {
        CountriesRepositoryFactory(
            database = database,
            settingsRepository = settingsRepository,
        )
    }

    private val countryGroupsRepo: CountryGroupRepository by lazy {
        CountryGroupRepositoryFactory(database)
    }

    private val dataSourcesRepo: DataSourcesRepository by lazy {
        DataSourcesRepositoryFactory(database)
    }

    private val conditionsRepo: ConditionsRepository by lazy {
        ConditionsRepositoryFactory(database)
    }

    private val currenciesRepo: CurrenciesRepository by lazy {
        CurrenciesRepositoryFactory(
            database = database,
            settingsRepository = settingsRepository,
        )
    }

    private val certificationServicesRepo: CertificationServicesRepository by lazy {
        CertificationServicesRepositoryImpl(database)
    }

    private val itemNotesRepo: ItemNotesRepository by lazy {
        ItemNotesRepositoryImpl(database)
    }

    private val storefrontRepo: StorefrontRepository by lazy {
        StorefrontRepositoryImpl(database)
    }

    private val valuationRepo: ValuationRepository by lazy {
        ValuationRepositoryImpl(database, dispatcher)
    }

    private val reportsRepo: ReportsRepository by lazy {
        ReportsRepositoryImpl(database)
    }

    private val pageSetsRepo: PageSetRepository by lazy {
        PageSetRepositoryFactory(database)
    }

    private val similarityEngine: ImageSimilaritySearchEngine by lazy {
        ImageSimilaritySearchEngine(database)
    }

    override val catalog: CatalogPort =
        object : CatalogPort {
            override val referenceItems: ReferenceItemsRepository get() = referenceItemsRepo
            override val variants: VariantsRepository get() = variantsRepo
            override val publishers: PublishersRepository get() = publishersRepo
            override val savedDatasets: SavedDatasetsRepository get() = savedDatasetsRepo
            override val collectibleSets: CollectibleSetRepository get() = collectibleSetsRepo
            override val catalogSections: CatalogSectionRepository get() = catalogSectionsRepo
            override val tags: TagRepository get() = tagsRepo
            override val themes: ThemeRepository get() = themesRepo
            override val transformationRules: TransformationRulesRepository get() = transformationRulesRepo
            override val prices: ReferenceItemPriceRepository get() = pricesRepo
            override val valuation: ValuationRepository get() = valuationRepo
            override val images: ImageRepository get() = imagesRepo
        }

    override val inventory: InventoryPort =
        object : InventoryPort {
            override val inventory: InventoryRepository get() = inventoryRepo
        }

    override val referenceData: ReferenceDataPort =
        object : ReferenceDataPort {
            override val categories: CategoriesRepository get() = categoriesRepo
            override val countries: CountriesRepository get() = countriesRepo
            override val countryGroups: CountryGroupRepository get() = countryGroupsRepo
            override val dataSources: DataSourcesRepository get() = dataSourcesRepo
            override val conditions: ConditionsRepository get() = conditionsRepo
            override val currencies: CurrenciesRepository get() = currenciesRepo
            override val certificationServices: CertificationServicesRepository get() = certificationServicesRepo
        }

    override val notes: NotesPort =
        object : NotesPort {
            override val itemNotes: ItemNotesRepository get() = itemNotesRepo
        }

    override val storefront: StorefrontPort =
        object : StorefrontPort {
            override val storefront: StorefrontRepository get() = storefrontRepo
        }

    override val reports: ReportsPort =
        object : ReportsPort {
            override val reports: ReportsRepository get() = reportsRepo
            override val pageSets: PageSetRepository get() = pageSetsRepo
        }

    override val settings: WarehouseSettingsPort =
        object : WarehouseSettingsPort {
            override val databaseSettings: DatabaseSettingsRepository get() = databaseSettingsRepo
            override val customScripts: CustomScriptRepository get() = customScriptsRepo
        }

    override val commands: WarehouseBatchCommands =
        object : WarehouseBatchCommands {
            override suspend fun importJson(
                jsonContent: String,
                onProgress: ((current: Int, total: Int, status: String) -> Unit)?,
            ): ImportResult {
                val importer =
                    OmnixJsonImporter(
                        categoriesRepository = categoriesRepo,
                        countriesRepository = countriesRepo,
                        publishersRepository = publishersRepo,
                        referenceItemsRepository = referenceItemsRepo,
                        dataSourcesRepository = dataSourcesRepo,
                        inventoryRepository = inventoryRepo,
                        variantsRepository = variantsRepo,
                        imageRepository = imagesRepo,
                        settingsRepository = settingsRepository,
                        currenciesRepository = currenciesRepo,
                        certificationServicesRepository = certificationServicesRepo,
                        savedDatasetsRepository = savedDatasetsRepo,
                        appEventBus = appEventBus,
                        collectibleSetRepository = collectibleSetsRepo,
                        catalogSectionRepository = catalogSectionsRepo,
                        transformationRulesManager = transformationRulesManager,
                        conditionsRepository = conditionsRepo,
                        storefrontRepository = storefrontRepo,
                        valuationRepository = valuationRepo,
                    )
                return importer.importJson(jsonContent, onProgress = onProgress)
            }

            override suspend fun importCsv(
                csvContent: String,
                onProgress: ((current: Int, total: Int, status: String) -> Unit)?,
            ): ImportResult {
                val importer =
                    OmnixCsvImporter(
                        categoriesRepository = categoriesRepo,
                        countriesRepository = countriesRepo,
                        publishersRepository = publishersRepo,
                        referenceItemsRepository = referenceItemsRepo,
                        dataSourcesRepository = dataSourcesRepo,
                        variantsRepository = variantsRepo,
                    )
                return importer.importCsv(csvContent, onProgress = onProgress)
            }

            override suspend fun searchSimilarImages(
                queryPhash: Long,
                queryDhash: Long,
                queryAspectRatio: Double?,
                queryColorHist: ByteArray?,
                queryOrbDescriptors: ByteArray?,
                queryCartouchePhash: Long?,
                queryCartoucheDhash: Long?,
                queryText: String?,
                maxDistance: Int,
                limit: Int,
            ): List<VisualMatchResult> =
                withContext(dispatcher) {
                    similarityEngine.findSimilar(
                        queryPhash = queryPhash,
                        queryDhash = queryDhash,
                        queryAspectRatio = queryAspectRatio,
                        queryColorHist = queryColorHist,
                        queryOrbDescriptors = queryOrbDescriptors,
                        queryCartouchePhash = queryCartouchePhash,
                        queryCartoucheDhash = queryCartoucheDhash,
                        queryText = queryText,
                        maxDistance = maxDistance,
                        limit = limit,
                    )
                }
        }

    override suspend fun open() {
        isOpen = true
    }

    override suspend fun close() {
        isOpen = false
    }

    override suspend fun health(): WarehouseHealth =
        withContext(dispatcher) {
            if (!isOpen) {
                WarehouseHealth(
                    isHealthy = false,
                    mode = WarehouseMode.LOCAL,
                    databaseName = databaseNameProvider(),
                    schemaVersion = OmnixDatabase.Schema.version,
                    message = "Engine closed",
                )
            } else {
                try {
                    database.collectiblesQueries.getAllCategories(1L, 0L).executeAsList()
                    WarehouseHealth(
                        isHealthy = true,
                        mode = WarehouseMode.LOCAL,
                        databaseName = databaseNameProvider(),
                        schemaVersion = OmnixDatabase.Schema.version,
                    )
                } catch (e: Exception) {
                    WarehouseHealth(
                        isHealthy = false,
                        mode = WarehouseMode.LOCAL,
                        databaseName = databaseNameProvider(),
                        schemaVersion = OmnixDatabase.Schema.version,
                        message = e.message,
                    )
                }
            }
        }

    override suspend fun capabilities(): WarehouseCapabilities =
        WarehouseCapabilities(
            mode = WarehouseMode.LOCAL,
            supportsLocalFilePaths = true,
            supportsDirectSqliteAccess = true,
            supportsMultiWarehouse = workspace != null,
            supportsBatchImport = true,
            supportsVisualSearch = true,
        )
}
