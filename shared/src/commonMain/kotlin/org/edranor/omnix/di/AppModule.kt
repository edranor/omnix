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

package org.edranor.omnix.di

import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.presentation.AddToThemeViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.PublishersViewModel
import org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.omnix.feature.inventory.domain.ezentry.getNumistaApiKey
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountryGroupsViewModel
import org.edranor.omnix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.omnix.feature.referencedata.presentation.SectionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.ThemesViewModel
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsOptionalRepos
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsPlatformDeps
import org.koin.dsl.module

/**
 * Koin module containing all ViewModel factories shared across platforms.
 *
 * We use explicit `factory { }` lambdas instead of `factoryOf(::ViewModel)` because on
 * Kotlin/Native (iOS), `factoryOf` generates `get<T?>()` calls for nullable constructor
 * parameters. Koin registers definitions under the non-nullable KType, so `get<T?>()` finds
 * no matching definition and throws `NoBeanDefFoundException`. On JVM/Android this is masked
 * by type erasure, but on Native it is a fatal unhandled exception.
 *
 * Fix: use `getOrNull<T>()` (non-nullable T) for nullable params — it resolves the
 * non-nullable registered factory and returns null only if the factory truly isn't registered.
 */
val appModule =
    module {
        factory { org.edranor.omnix.exporter.CsvExporter(get(), get(), get(), get(), get()) }
        factory {
            org.edranor.omnix.exporter.JsonExporter(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
                valuationRepository = getOrNull(),
                countryGroupRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases(
                get(),
                getOrNull<org.edranor.omnix.exporter.CsvExporter>(),
                getOrNull<org.edranor.omnix.exporter.JsonExporter>(),
            )
        }

        factory { org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases(get()) }
        factory { org.edranor.omnix.feature.catalog.domain.usecase.LoadItemVariantsUseCase(get()) }
        factory { org.edranor.omnix.feature.catalog.domain.usecase.SearchUseCases(get()) }
        single { org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine(get()) }
        factory<org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase?> {
            val calc = getOrNull<org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator>()
            if (calc != null) {
                org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase(
                    perceptualHashCalculator = calc,
                    imageSimilaritySearchEngine = get(),
                )
            } else {
                null
            }
        }
        single<ActiveItemTracker> { DefaultActiveItemTracker() }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(
                toolExecutor = get(),
                repository = get(),
                imageRepository = getOrNull(),
                reportsRepository = getOrNull(),
                generateReportUseCase = getOrNull(),
                imageSimilaritySearchEngine = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator(
                executeToolUseCase = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.presentation.QueryFilterCoordinator(
                settingsRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases(
                categoriesRepository = get(),
                coreSchemaManager = get(),
                referenceItemsRepository = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.DeleteCatalogItemsUseCase(
                repository = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase(
                repository = get(),
                inventoryRepository = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.catalog.domain.usecase.CreateReferenceItemUseCase(
                repository = get(),
                imageRepository = getOrNull(),
            )
        }
        factory { CatalogLayoutViewModel(get(), get(), get(), get(), get(), get()) }
        factory {
            CatalogViewModel(
                repository = get(),
                categoriesRepository = get(),
                settingsRepository = get(),
                exportUseCases = get(),
                searchUseCases = get(),
                imageManagementUseCases = get(),
                customToolsManager = getOrNull(),
                coreSchemaManager = get(),
                categorySchemaUseCases = get(),
                deleteCatalogItemsUseCase = get(),
                inventoryRepository = get(),
                conditionsRepository = getOrNull(),
                variantsRepository = get(),
                imageRepository = get(),
                queryFilterCoordinator = get(),
                bulkInventoryOperationsUseCase = get(),
                customToolActionCoordinator = get(),
                setRepository = getOrNull(),
                countriesRepository = getOrNull<CountriesRepository>(),
                catalogSectionRepository = getOrNull<CatalogSectionRepository>(),
                sectionResolutionEngine = get(),
                countryGroupRepository = getOrNull(),
                appEventBus = get(),
                geminiAiService = getOrNull(),
                nativeVisualSearchUseCase = getOrNull(),
                themeRepository = getOrNull(),
                createReferenceItemUseCase = get(),
            )
        }
        factory {
            SetsViewModel(
                setRepository = get(),
                categoriesRepository = get(),
                countriesRepository = get(),
                savedDatasetsRepository = getOrNull(),
                referenceItemsRepository = getOrNull(),
                currenciesRepository = getOrNull(),
                imageRepository = getOrNull(),
                catalogSectionRepository = getOrNull<CatalogSectionRepository>(),
                sectionResolutionEngine = get(),
                countryGroupRepository = getOrNull(),
                inventoryRepository = getOrNull(),
                conditionsRepository = getOrNull(),
                settingsRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.catalog.presentation.CategorySchemaViewModel(get()) }
        factory { org.edranor.omnix.feature.catalog.presentation.AddToPageSetViewModel(get(), get()) }
        factory { org.edranor.omnix.feature.catalog.presentation.AddToSetViewModel(get<CollectibleSetRepository>()) }
        factory { AddToThemeViewModel(get()) }
        factory { SavedDatasetsViewModel(get()) }
        factory { PublishersViewModel(get()) }
        factory { CategoriesViewModel(get(), get(), get(), coreSchemaManager = get()) }
        factory { org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel(get()) }
        factory { ConditionsViewModel(get(), get()) }
        factory { org.edranor.omnix.feature.referencedata.presentation.SchemaEditorViewModel(get()) }
        factory { CountriesViewModel(get(), get(), get(), getOrNull(), getOrNull(), getOrNull()) }
        // DataSourcesViewModel and DenominationsViewModel take non-nullable params — use get()
        factory { DataSourcesViewModel(get()) }
        factory { DenominationsViewModel(get(), get(), get()) }
        factory { SectionsViewModel(get(), get(), get(), getOrNull()) }
        factory { CountryGroupsViewModel(get(), get(), getOrNull()) }
        factory { ThemesViewModel(get()) }
        factory {
            org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel(
                valuationRepository = get(),
                currenciesRepository = getOrNull(),
                metalSpotRateService = getOrNull(),
                settingsRepository = getOrNull(),
                databaseSettingsRepository = getOrNull(),
                categoriesRepository = getOrNull(),
                publishersRepository = getOrNull(),
                countriesRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.valuation.presentation.ValuationToolsViewModel(
                valuationRepository = get(),
                inventoryRepository = get(),
                referenceItemsRepository = get(),
                categoriesRepository = get(),
                countriesRepository = get(),
                optionalRepos =
                    ValuationToolsOptionalRepos(
                        currenciesRepository = getOrNull(),
                        publishersRepository = getOrNull(),
                        imageRepository = getOrNull(),
                        conditionsRepository = getOrNull(),
                        collectibleSetRepository = getOrNull(),
                        settingsRepository = getOrNull(),
                        databaseSettingsRepository = getOrNull(),
                    ),
                platformDeps =
                    ValuationToolsPlatformDeps(
                        metalSpotRateService = getOrNull(),
                        externalToolsLauncher = getOrNull(),
                        customToolsManager = getOrNull(),
                        bundledPluginsManager = getOrNull(),
                        activeItemTracker = getOrNull(),
                        apiServer = getOrNull(),
                        processLauncher = getOrNull(),
                        fileSystemManager = getOrNull(),
                    ),
            )
        }
        factory { SettingsViewModel(get(), get(), get(), apiServer = getOrNull(), exchangeRateService = getOrNull()) }

        factory {
            org.edranor.omnix.feature.settings.presentation.CustomToolsViewModel(
                manager = get(),
                bundledPluginsManager = getOrNull(),
                processLauncher = getOrNull(),
                fileSystemManager = getOrNull(),
                settingsRepository = getOrNull(),
                categoriesRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.settings.presentation.CustomScriptsViewModel(get()) }
        factory {
            val dbPathProvider: () -> String? =
                getOrNull(org.koin.core.qualifier.named("activeDatabasePathProvider")) ?: { null }
            org.edranor.omnix.feature.catalog.domain.ToolExecutor(
                launcher = get(),
                settingsRepository = get(),
                imageRepository = getOrNull(),
                databasePathProvider = dbPathProvider,
            )
        }
        factory { org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel(get()) }
        factory { org.edranor.omnix.feature.catalog.presentation.BlueprintManagerViewModel(get(), get(), get()) }
        factory {
            org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel(
                referenceItemsRepository = get(),
                categoriesRepository = get(),
                dataSourcesRepository = get(),
                customToolsManager = getOrNull(),
                databaseSettingsRepository = getOrNull(),
                imageManagementUseCases = get(),
                searchUseCases = get(),
                coreSchemaManager = get(),
                categorySchemaUseCases = get(),
                executeToolUseCase = get(),
                variantsUseCase = get(),
                inventoryRepository = get(),
                imageRepository = get(),
                tagRepository = get(),
                setRepository = getOrNull(),
                valuationRepository = getOrNull(),
                conditionsRepository = getOrNull(),
                currenciesRepository = getOrNull(),
                itemNotesRepository = getOrNull(),
                catalogSectionRepository = getOrNull(),
                countryGroupRepository = getOrNull(),
                appEventBus = get(),
                activeItemTracker = getOrNull(),
                themeRepository = getOrNull(),
            )
        }
        factory {
            TransformationRulesViewModel(
                rulesManager = get(),
                dataSourcesRepository = get(),
                categoriesRepository = get(),
                transformationRulesRepository = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel(
                inventoryRepository = get(),
                conditionsRepository = get(),
                referenceItemsRepository = get(),
                categoriesRepository = get(),
                imageRepository = get(),
                currenciesRepository = getOrNull(),
                certificationServicesRepository = getOrNull(),
                itemNotesRepository = getOrNull(),
                valuationRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.presentation.LocationManagementViewModel(
                inventoryRepository = get(),
                categoriesRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.exporter.InventoryExporter() }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel(
                repository = get(),
                categoriesRepository = get(),
                referenceItemsRepository = get(),
                settingsRepository = get(),
                coreSchemaManager = get(),
                exporter = getOrNull(),
                categorySchemaUseCases = get(),
                customToolsManager = getOrNull(),
                imageRepository = get(),
                queryFilterCoordinator = get(),
                customToolActionCoordinator = get(),
                savedDatasetsRepository = get(),
                setRepository = getOrNull(),
                countriesRepository = getOrNull<CountriesRepository>(),
                catalogSectionRepository = getOrNull<CatalogSectionRepository>(),
                sectionResolutionEngine = get(),
                countryGroupRepository = getOrNull(),
                appEventBus = get(),
                themeRepository = getOrNull(),
                conditionsRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
            )
        }
        factory { org.edranor.omnix.feature.inventory.domain.ezentry.IntakeQueryTokenizer(get()) }
        single { org.edranor.omnix.feature.inventory.domain.ezentry.BritishCoinConcordanceResolver() }
        factory {
            org.edranor.omnix.feature.inventory.domain.ezentry.NumistaReferenceResolver(
                httpClient = io.ktor.client.HttpClient(),
                apiKeyProvider = { get<SettingsRepository>().getNumistaApiKey() },
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.domain.ezentry.EZEntrySubmitUseCase(
                database = get(),
                referenceItemsRepository = get(),
                publishersRepository = get(),
                imageRepository = get(),
                inventoryRepository = get(),
                storefrontRepository = get(),
                storefrontApiClient = get(),
                settingsRepository = get(),
                appEventBus = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.presentation.ezentry.EZEntryViewModel(
                categoriesRepository = get(),
                conditionsRepository = get(),
                gradingDefaultsManager = get(),
                inventoryRepository = get(),
                settingsRepository = get(),
                intakeQueryTokenizer = get(),
                britishCoinConcordanceResolver = get(),
                numistaReferenceResolver = get(),
                submitUseCase = get(),
                activeItemTracker = getOrNull(),
                apiServer = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.reports.domain.DirectPdfGenerator(getOrNull()) }
        factory { org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator(get(), getOrNull()) }
        factory { org.edranor.omnix.feature.reports.presentation.TemplateManagementViewModel(get(), get(), get()) }
        factory {
            org.edranor.omnix.importer.OmnixJsonImporter(
                categoriesRepository = get(),
                countriesRepository = get(),
                publishersRepository = get(),
                referenceItemsRepository = get(),
                dataSourcesRepository = get(),
                inventoryRepository = getOrNull(),
                variantsRepository = getOrNull(),
                imageRepository = getOrNull(),
                settingsRepository = getOrNull(),
                currenciesRepository = getOrNull(),
                certificationServicesRepository = getOrNull(),
                savedDatasetsRepository = getOrNull(),
                appEventBus = get(),
                collectibleSetRepository = getOrNull(),
                catalogSectionRepository = getOrNull(),
                transformationRulesManager = getOrNull(),
                conditionsRepository = getOrNull(),
                storefrontRepository = getOrNull(),
                countryGroupRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.domain.PageSetExporter(
                pageSetRepository = get(),
                referenceItemsRepository = get(),
                jsonExporter = get(),
                savedDatasetsRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.domain.PageSetImporter(
                pageSetRepository = get(),
                referenceItemsRepository = get(),
                omnixJsonImporter = get(),
                savedDatasetsRepository = getOrNull(),
                imageRepository = getOrNull(),
                appEventBus = get(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.presentation.PageSetListViewModel(
                pageSetRepository = get(),
                settingsRepository = get(),
                pageSetExporter = getOrNull(),
                pageSetImporter = getOrNull(),
                countriesRepository = getOrNull<CountriesRepository>(),
                countryGroupRepository = getOrNull(),
                catalogSectionRepository = getOrNull<CatalogSectionRepository>(),
                collectibleSetRepository = getOrNull<CollectibleSetRepository>(),
                themeRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel(
                pageSetRepository = get(),
                settingsRepository = get(),
                albumEasyGenerator = get(),
                directPdfGenerator = get(),
                imageRepository = getOrNull(),
                pageSetExporter = getOrNull(),
                collectibleSetRepository = getOrNull(),
                autoLayoutEngine = getOrNull(),
                referenceItemsRepository = getOrNull(),
                categoriesRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine(get()) }
        factory {
            org.edranor.omnix.feature.reports.presentation.PageEditorViewModel(
                pageSetRepository = get(),
                autoLayoutEngine = get(),
                referenceItemsRepository = get(),
                settingsRepository = get(),
                albumEasyGenerator = get(),
                directPdfGenerator = get(),
                categoriesRepository = get(),
                imageRepository = get(),
                savedDatasetsRepository = get(),
                collectibleSetRepository = getOrNull<CollectibleSetRepository>(),
                countriesRepository = getOrNull<CountriesRepository>(),
                countryGroupRepository = getOrNull<CountryGroupRepository>(),
                catalogSectionRepository = getOrNull<CatalogSectionRepository>(),
                themeRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.referencedata.presentation.CurrenciesViewModel(
                repository = get(),
                exchangeRateService = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.referencedata.presentation.CertificationServicesViewModel(get(), getOrNull())
        }
        factory {
            org.edranor.omnix.feature.referencedata.domain.ReferenceDataImporter(
                categoriesRepository = get(),
                countriesRepository = get(),
                publishersRepository = get(),
                inventoryRepository = get(),
                settingsRepository = getOrNull(),
                currenciesRepository = get(),
                certificationServicesRepository = getOrNull(),
                countryGroupRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.domain.GenerateReportUseCase(
                inventoryRepository = get(),
                referenceItemsRepository = get(),
                savedDatasetsRepository = getOrNull(),
                currenciesRepository = getOrNull(),
                imageRepository = getOrNull(),
                pageSetRepository = getOrNull(),
                collectibleSetRepository = getOrNull(),
                externalToolsLauncher = get(),
                customToolsManager = getOrNull(),
                bundledPluginsManager = getOrNull(),
                eventBus = getOrNull<org.edranor.omnix.core.events.OmnixEventBus>(),
                settingsRepository = getOrNull(),
                databaseSettingsRepository = getOrNull(),
                valuationRepository = getOrNull(),
                publishersRepository = getOrNull(),
                categoriesRepository = getOrNull(),
                countriesRepository = getOrNull(),
                conditionsRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.reports.presentation.ReportsViewModel(
                reportsRepository = get(),
                generateReportUseCase = get(),
                categoriesRepository = get(),
                externalToolsLauncher = get(),
                savedDatasetsRepository = getOrNull(),
                pageSetRepository = getOrNull(),
                collectibleSetRepository = getOrNull(),
                settingsRepository = getOrNull(),
                customToolsManager = getOrNull(),
                bundledPluginsManager = getOrNull(),
            )
        }
    }

/**
 * Koin module containing the active [org.edranor.omnix.core.warehouse.WarehouseEngine] and all
 * repository bindings resolved through it.
 *
 * By default, binds [org.edranor.omnix.core.warehouse.LocalWarehouseEngine] backed by a
 * platform-provided [org.edranor.omnix.database.OmnixDatabase] and [app.cash.sqldelight.db.SqlDriver].
 * A platform module may override `single<WarehouseEngine>` to plug in an alternative engine implementation.
 */
val repositoryModule =
    module {
        single<org.edranor.omnix.core.events.OmnixEventBus> { org.edranor.omnix.core.events.DefaultOmnixEventBus() }
        single<org.edranor.omnix.core.eventbus.AppEventBus> { org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance }
        single<SettingsRepository> { org.edranor.omnix.data.repository.SettingsRepository(get()) }
        factory<org.edranor.omnix.feature.catalog.domain.VariantNormalizer> { org.edranor.omnix.importer.ColnectVariantNormalizer() }
        single<org.edranor.omnix.feature.sync.domain.SyncDeltaTracker> {
            org.edranor.omnix.feature.sync.data.SqliteSyncDeltaTracker(get())
        }

        single<org.edranor.omnix.core.warehouse.WarehouseEngine> {
            val dbPathProvider: () -> String? =
                getOrNull(org.koin.core.qualifier.named("activeDatabasePathProvider")) ?: { null }
            org.edranor.omnix.core.warehouse.LocalWarehouseEngine(
                database = get(),
                driver = get(),
                settingsRepository = get(),
                eventBus = getOrNull<org.edranor.omnix.core.events.OmnixEventBus>(),
                appEventBus = get(),
                syncDeltaTracker = getOrNull<org.edranor.omnix.feature.sync.domain.SyncDeltaTracker>(),
                variantNormalizer = get(),
                databaseNameProvider = {
                    dbPathProvider()?.substringAfterLast('/')?.substringAfterLast('\\')
                },
                workspace = getOrNull<org.edranor.omnix.core.warehouse.WarehouseWorkspaceService>(),
            )
        }

        factory<org.edranor.omnix.feature.reports.data.ReportsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().reports.reports
        }
        factory<org.edranor.omnix.feature.reports.domain.repository.PageSetRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().reports.pageSets
        }
        factory<ImageRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.images
        }
        factory<TagRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.tags
        }
        factory<ThemeRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.themes
        }
        factory<VariantsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.variants
        }
        factory<SavedDatasetsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.savedDatasets
        }
        factory<CollectibleSetRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.collectibleSets
        }
        factory<CatalogSectionRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.catalogSections
        }
        factory<CountryGroupRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.countryGroups
        }
        single { SectionResolutionEngine() }
        factory<TransformationRulesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.transformationRules
        }
        factory<PublishersRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.publishers
        }
        factory<ReferenceItemsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.referenceItems
        }
        factory<InventoryRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().inventory.inventory
        }
        single { org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(get()) }
        factory<CategoriesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.categories
        }
        factory<CountriesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.countries
        }
        factory<DataSourcesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.dataSources
        }
        single<DatabaseSettingsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().settings.databaseSettings
        }
        factory<ConditionsRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.conditions
        }
        factory<org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.currencies
        }
        single { org.edranor.omnix.feature.referencedata.data.QuickJsExchangeRateParser() }
        single { org.edranor.omnix.feature.referencedata.data.ExchangeRateService(get(), get()) }
        single { org.edranor.omnix.feature.valuation.data.MetalSpotRateService(get()) }
        factory<org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().referenceData.certificationServices
        }
        factory<org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().notes.itemNotes
        }
        factory { org.edranor.omnix.feature.catalog.domain.BulkImageImportUseCase(get(), get()) }
        single { TransformationRulesManager(get()) }

        single<org.edranor.omnix.importer.CustomScriptRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().settings.customScripts
        }
        single<org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().catalog.valuation
        }
        single { org.edranor.omnix.core.domain.tools.CustomToolsManager(get()) }
        single { org.edranor.omnix.core.domain.tools.BundledPluginsManager(get()) }
        single { org.edranor.omnix.core.utils.ExternalToolsLauncher() }
        single<org.edranor.omnix.core.utils.FileSystemManager> { org.edranor.omnix.core.utils.DefaultFileSystemManager(get()) }
        single<org.edranor.omnix.core.utils.TemplateManager> { org.edranor.omnix.core.utils.DefaultTemplateManager(get()) }
        single<org.edranor.omnix.core.utils.PlatformProcessLauncher> { org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher(get()) }
        single { org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(get(), get()) }
        single { org.edranor.omnix.feature.storefront.data.StorefrontApiClient() }
        single { org.edranor.omnix.feature.storefront.domain.SalesChannelRegistry(get(), get()) }
        single<org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository> {
            get<org.edranor.omnix.core.warehouse.WarehouseEngine>().storefront.storefront
        }
        single {
            org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator(
                apiClient = get(),
                storefrontRepository = get(),
                inventoryRepository = get(),
                settingsRepository = get(),
                database = get(),
                coroutineScope =
                    kotlinx.coroutines.CoroutineScope(
                        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
                    ),
            )
        }
        single {
            org.edranor.omnix.feature.storefront.domain.BulkPublishStorefrontUseCase(
                apiClient = get(),
                storefrontRepository = get(),
                referenceItemsRepository = get(),
                inventoryRepository = get(),
                countriesRepository = get(),
                settingsRepository = get(),
                database = get(),
            )
        }
        single {
            val dbPathProvider: () -> String? =
                getOrNull(org.koin.core.qualifier.named("activeDatabasePathProvider")) ?: { null }
            org.edranor.omnix.core.domain.tools.PluginHookCoordinator(
                eventBus = get(),
                toolsManager = get(),
                processLauncher = get(),
                databasePathProvider = dbPathProvider,
            )
        }
        single { org.edranor.omnix.core.serialization.AppJson }
        single(org.koin.core.qualifier.named("prettyJson")) { org.edranor.omnix.core.serialization.AppPrettyJson }
        single {
            org.edranor.omnix.feature.reports.domain.ReportsAutomationCoordinator(
                eventBus = get(),
                reportsRepository = get(),
                generateReportUseCase = get(),
            )
        }
    }
