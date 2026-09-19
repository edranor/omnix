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
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.PublishersViewModel
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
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
        factory { org.edranor.omnix.exporter.JsonExporter(get(), get(), get(), get(), get(), get()) }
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
        factory { CatalogLayoutViewModel(getOrNull(), getOrNull(), getOrNull(), getOrNull(), getOrNull()) }
        factory {
            CatalogViewModel(
                repository = getOrNull(),
                categoriesRepository = getOrNull(),
                settingsRepository = getOrNull(),
                exportUseCases = getOrNull(),
                searchUseCases = getOrNull(),
                imageManagementUseCases = getOrNull(),
                toolExecutor = getOrNull(),
                customToolsManager = getOrNull(),
                coreSchemaManager = get(),
                inventoryRepository = getOrNull(),
                variantsRepository = getOrNull(),
                imageRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel(getOrNull()) }
        factory { org.edranor.omnix.feature.catalog.presentation.CategorySchemaViewModel(getOrNull()) }
        factory { org.edranor.omnix.feature.catalog.presentation.AddToPageSetViewModel(get(), get()) }
        factory { PublishersViewModel(getOrNull()) }
        factory { CategoriesViewModel(get(), get(), get(), coreSchemaManager = getOrNull()) }
        factory { org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel() }
        factory { ConditionsViewModel(getOrNull(), getOrNull()) }
        factory { org.edranor.omnix.feature.referencedata.presentation.SchemaEditorViewModel(get()) }
        factory { CountriesViewModel(getOrNull(), getOrNull(), getOrNull()) }
        // DataSourcesViewModel and DenominationsViewModel take non-nullable params — use get()
        factory { DataSourcesViewModel(get()) }
        factory { DenominationsViewModel(get(), get(), get()) }
        factory { SettingsViewModel(get(), get(), get()) }

        factory { org.edranor.omnix.feature.settings.presentation.CustomToolsViewModel(get()) }
        factory { org.edranor.omnix.feature.settings.presentation.CustomScriptsViewModel(get()) }
        factory { org.edranor.omnix.feature.catalog.domain.ToolExecutor(get()) }
        factory { org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel(get()) }
        factory { org.edranor.omnix.feature.catalog.presentation.BlueprintManagerViewModel(getOrNull(), getOrNull(), getOrNull()) }
        factory {
            org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel(
                referenceItemsRepository = get(),
                categoriesRepository = getOrNull(),
                dataSourcesRepository = getOrNull(),
                customToolsManager = getOrNull(),
                toolExecutor = getOrNull(),
                databaseSettingsRepository = getOrNull(),
                imageManagementUseCases = getOrNull(),
                searchUseCases = getOrNull(),
                coreSchemaManager = get(),
                inventoryRepository = getOrNull(),
                imageRepository = getOrNull(),
                tagRepository = getOrNull(),
                variantsRepository = getOrNull(),
                variantsUseCase = getOrNull(),
            )
        }
        factory { TransformationRulesViewModel(get(), get(), get(), get()) }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel(
                inventoryRepository = get(),
                conditionsRepository = get(),
                referenceItemsRepository = get(),
                categoriesRepository = get(),
                imageRepository = getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.inventory.presentation.LocationManagementViewModel(get()) }
        factory { org.edranor.omnix.exporter.InventoryExporter() }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel(
                repository = getOrNull(),
                categoriesRepository = getOrNull(),
                referenceItemsRepository = getOrNull(),
                exporter = getOrNull(),
                coreSchemaManager = getOrNull(),
                categorySchemaUseCases = getOrNull(),
                settingsRepository = getOrNull(),
                toolExecutor = getOrNull(),
                customToolsManager = getOrNull(),
                imageRepository = getOrNull(),
            )
        }
        factory {
            org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel(
                getOrNull(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
                getOrNull(),
            )
        }
        factory { org.edranor.omnix.feature.reports.domain.AlbumEasyRunner() }
        factory { org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator(get(), get()) }
        factory { org.edranor.omnix.feature.reports.presentation.TemplateManagementViewModel(get(), get(), get()) }
        factory { org.edranor.omnix.feature.reports.presentation.PageSetListViewModel(get(), getOrNull()) }
        factory { org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel(get(), get(), get(), get()) }
        factory { org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine(get()) }
        factory {
            org.edranor.omnix.feature.reports.presentation.PageEditorViewModel(
                pageSetRepository = get(),
                autoLayoutEngine = get(),
                referenceItemsRepository = get(),
                settingsRepository = get(),
                albumEasyGenerator = get(),
                albumEasyRunner = get(),
                categoriesRepository = get(),
                imageRepository = getOrNull(),
            )
        }
    }

/**
 * Koin module containing all repository factories.
 * Repositories depend on a platform-provided [org.edranor.omnix.database.OmnixDatabase]
 * and [com.russhwolf.settings.Settings] singleton, which must be provided by a platform module.
 */
val repositoryModule =
    module {
        factory<org.edranor.omnix.feature.reports.domain.repository.PageSetRepository> {
            org.edranor.omnix.feature.reports.data.PageSetRepository(get())
        }
        factory<ImageRepository> { org.edranor.omnix.feature.catalog.data.ImageRepository(get()) }
        factory<TagRepository> { org.edranor.omnix.feature.catalog.data.TagRepository(get()) }
        factory<org.edranor.omnix.feature.catalog.domain.VariantNormalizer> { org.edranor.omnix.importer.ColnectVariantNormalizer() }
        factory<VariantsRepository> {
            org.edranor.omnix.feature.catalog.data.VariantsRepository(
                database = get(),
                normalizer = get(),
            )
        }
        factory<PublishersRepository> { org.edranor.omnix.feature.catalog.data.PublishersRepository(get()) }
        factory<ReferenceItemsRepository> {
            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(
                database = get(),
                driver = get(),
                imageRepository = get(),
                tagRepository = get(),
                variantsRepository = get(),
                publishersRepository = get(),
            )
        }
        factory<InventoryRepository> { org.edranor.omnix.feature.inventory.data.InventoryRepository(get(), driver = get()) }
        single { org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(get()) }
        factory<CategoriesRepository> {
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(get(), get(), getOrNull<DatabaseSettingsRepository>())
        }
        factory<CountriesRepository> { org.edranor.omnix.feature.referencedata.data.CountriesRepository(get()) }
        factory<DataSourcesRepository> { org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(get()) }
        single<SettingsRepository> { org.edranor.omnix.data.repository.SettingsRepository(get()) }
        single<DatabaseSettingsRepository> { org.edranor.omnix.data.repository.DatabaseSettingsRepository(get()) }
        factory<ConditionsRepository> { org.edranor.omnix.feature.referencedata.data.ConditionsRepository(get()) }
        factory { org.edranor.omnix.feature.catalog.domain.BulkImageImportUseCase(get(), get()) }
        single { TransformationRulesManager(get()) }

        single<org.edranor.omnix.importer.CustomScriptRepository> { org.edranor.omnix.importer.CustomScriptRepository(get()) }
        single { org.edranor.omnix.core.domain.tools.CustomToolsManager(get()) }
        single { org.edranor.omnix.core.utils.ExternalToolsLauncher() }
        single { org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(get(), get()) }
    }
